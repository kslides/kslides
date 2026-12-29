package com.kslides

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import java.util.concurrent.TimeUnit

// Pull requests go to develop, and master holds the last release, which make release fast-forwards it to (Branches in
// CLAUDE.md). This pins what that rests on: the branches the workflows run on, Dependabot's target, the Base Branch
// check, the docs site's deploy, and the release's fast-forward. kslides-core's build.gradle.kts declares these files as
// the test task's inputs, since they are outside this module.
class BranchWorkflowTest : StringSpec() {
  private val root: File =
    generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").isFile }

  private val workflowDir = File(root, ".github/workflows")

  private val makefile: List<String> get() = File(root, "Makefile").readLines()

  private fun workflows(): List<File> =
    workflowDir
      .walk()
      .filter { it.extension in YAML }
      .sorted()
      .toList()

  // Each push and pull_request trigger in a workflow's on: block, with the branches it names (empty when none).
  private fun triggers(workflow: List<String>): Map<String, Set<String>> {
    val triggers = mutableMapOf<String, Set<String>>()
    var event = ""
    workflow.dropWhile { it != "on:" }.drop(1).takeWhile { it.startsWith(" ") }.forEach { line ->
      EVENT.matchEntire(line)?.let { match ->
        event = match.groupValues[1]
        if (event in BRANCH_EVENTS) triggers[event] = emptySet()
      }
      BRANCHES.matchEntire(line)?.let { match ->
        val branches = match.groupValues[1].split(", ").toSet()
        if (event in BRANCH_EVENTS) triggers[event] = branches
      }
    }
    return triggers
  }

  // A make target's recipe: its tab-indented lines, without the tabs.
  private fun recipe(target: String): List<String> =
    makefile
      .dropWhile { !it.startsWith("$target:") }
      .drop(1)
      .takeWhile { it.startsWith("\t") }
      .map { it.trim() }

  // Whether the check passes pull request 7, whose commit is abc123. openIntoMaster is what its query prints for the
  // open pull requests into master: each one's commit, branch, and number. gh is a stub, so nothing reaches GitHub.
  private fun passesBaseBranch(
    script: String,
    base: String,
    head: String,
    openIntoMaster: String = "",
  ): Boolean {
    val bin = tempdir()
    File(bin, "gh").run {
      writeText("#!/bin/sh\nprintf '%s\\n' \"\$OPEN_INTO_MASTER\"\n")
      setExecutable(true) shouldBe true
    }
    val process =
      ProcessBuilder("bash", "-e", "-c", script)
        .redirectErrorStream(true)
        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
        .apply {
          environment()["PATH"] = "$bin${File.pathSeparator}${System.getenv("PATH")}"
          environment()["BASE_REF"] = base
          environment()["HEAD_REF"] = head
          environment()["HEAD_SHA"] = "abc123"
          environment()["PR_NUMBER"] = "7"
          environment()["GH_REPO"] = "kslides/kslides"
          environment()["OPEN_INTO_MASTER"] = openIntoMaster
        }.start()
    process.waitFor(SCRIPT_TIMEOUT_SECS, TimeUnit.SECONDS) shouldBe true
    return process.exitValue() == 0
  }

  init {
    // One that left out develop would never check what is merged, nor the commit release-check reads, and one that left
    // out master would never check a hotfix. A pull_request trigger that names no branches runs for both.
    "every workflow a push or pull request runs should run on develop and master" {
      val triggers =
        workflows().flatMap { file ->
          triggers(file.readLines()).map { (event, on) -> Triple(file.name, event, on) }
        }
      triggers.map { (name, event, _) -> "$name $event" } shouldContainAll
        listOf(
          "base-branch.yml pull_request",
          "ci.yml push",
          "ci.yml pull_request",
          "docs.yml push",
          "dokka.yml push",
          "dokka.yml pull_request",
          "zizmor.yml push",
          "zizmor.yml pull_request",
        )

      triggers
        .filterNot { (_, event, on) -> on == BOTH || (event == "pull_request" && on.isEmpty()) }
        .shouldBeEmpty()
    }

    // The live site describes the last release, so a push to develop builds it and only master deploys it. Each branch
    // queues its own runs, so a push to develop can't take the place of a waiting master deployment.
    "the docs site should deploy from master alone" {
      val docs = File(workflowDir, "docs.yml").readText()
      val build = docs.substringBefore("\n  deploy:\n")
      val deploy = docs.substringAfter("\n  deploy:\n")
      deploy.lines() shouldContainAll listOf("    if: $ON_MASTER", "    needs: build")
      deploy shouldContain "uses: actions/deploy-pages@"
      build shouldNotContain "actions/deploy-pages@"
      build shouldContain Regex("""- if: ${Regex.escape(ON_MASTER)}\n +uses: actions/upload-pages-artifact@""")
      build shouldContain "  group: pages-\${{ github.ref }}\n"
    }

    // setup-gradle saves its cache on the default branch alone unless told otherwise, so pull requests to develop would
    // restore one as old as the last release.
    "every setup-gradle step should save its cache on develop and master" {
      val steps =
        workflows().flatMap { file ->
          file
            .readText()
            .split("uses: gradle/actions/setup-gradle@")
            .drop(1)
            .map { file.name to it.lines().take(3) }
        }
      steps.map { (name, _) -> name }.toSet() shouldBe setOf("ci.yml", "docs.yml", "dokka.yml")
      steps.filterNot { (_, lines) -> lines.last().trim() == CACHE_READ_ONLY }.map { (name, _) -> name }.shouldBeEmpty()
    }

    // Dependabot's version updates go where pull requests go. Its security updates ignore target-branch and always open
    // against master, where the Base Branch check fails them until they are retargeted.
    "every Dependabot update should go to develop" {
      val updates = File(root, ".github/dependabot.yml").readText().split("\n  - package-ecosystem: ").drop(1)
      updates.map { it.lines().first() } shouldContainAll listOf("github-actions", "gradle", "uv")
      updates.filterNot { "\n    target-branch: develop\n" in it }.map { it.lines().first() }.shouldBeEmpty()
    }

    // GitHub offers master as a new pull request's base, so the Base Branch check, which master's branch protection
    // requires, fails one into master unless it comes from a hotfix/ branch. Its script runs here as the workflow runs
    // it, with the event's branch names in its environment. It runs for an edit too, so retargeting a pull request to
    // develop replaces its failed run with a passing one.
    "the Base Branch check should let only a hotfix branch's pull request into master" {
      val workflow = File(workflowDir, "base-branch.yml").readText()
      workflow shouldContain "types: [opened, reopened, synchronize, edited]"
      val script = workflow.substringAfter("        run: |\n").trimIndent()
      withClue("the branch names are read from the environment, never expanded into the script") {
        script shouldNotContain "\${{"
      }

      // Each case is a pull request's base, its branch, and whether the check passes it.
      listOf(
        Triple(DEVELOP, "add-a-slide-type", true),
        Triple(DEVELOP, "hotfix/broken-export", true),
        Triple(MASTER, "hotfix/broken-export", true),
        Triple(MASTER, "add-a-slide-type", false),
        Triple(MASTER, DEVELOP, false),
        Triple(MASTER, "dependabot/gradle/develop/gradle-759f3897cc", false),
        Triple(MASTER, "hotfix", false),
        Triple(MASTER, "fix/hotfix/broken-export", false),
      ).forEach { (base, head, passes) ->
        withClue("a pull request from $head into $base") {
          passesBaseBranch(script, base, head) shouldBe passes
        }
      }
    }

    // GitHub keeps a check's latest result for a commit, whichever pull request it ran for. So a pull request into
    // develop can't pass while the same commit is in one into master that the check fails, or it would turn that one
    // green too. The one being checked can still be listed, just after it is retargeted.
    "the Base Branch check should not pass a commit that is also in a pull request into master" {
      val script =
        File(workflowDir, "base-branch.yml").readText().substringAfter("        run: |\n").trimIndent()

      // Each case is the open pull requests into master, and whether the check passes the one into develop.
      listOf(
        "" to true,
        "abc123 add-a-slide-type 6" to false,
        "def456 fix-a-typo 5\nabc123 add-a-slide-type 6" to false,
        "def456 fix-a-typo 5" to true,
        "abc123 hotfix/broken-export 6" to true,
        "abc123 add-a-slide-type 7" to true,
      ).forEach { (openIntoMaster, passes) ->
        withClue("open pull requests into master: $openIntoMaster") {
          passesBaseBranch(script, DEVELOP, "add-a-slide-type", openIntoMaster) shouldBe passes
        }
      }
    }

    // A pull request's results come from its merge with its base, and a new base sends only an edited event, which
    // pull_request leaves out unless types names it. Editing a merged pull request runs on the branch it merged into, so
    // a group without the event's name would let that run cancel the branch's own.
    "a pull request should be built again when its base changes" {
      listOf("ci.yml", "dokka.yml").forEach { name ->
        val workflow = File(workflowDir, name).readText()
        withClue(name) {
          workflow.substringAfter("\n  pull_request:\n").substringBefore("\npermissions:") shouldContain
            "    types: [opened, reopened, synchronize, edited]\n"
          workflow.lines().first { it.startsWith("  group: ") } shouldContain "\${{ github.event_name }}"
        }
      }
    }

    // make release cuts a release on develop and moves master to it only by a fast-forward: release-check fails a
    // release master couldn't fast-forward to, and release-promote's push is never forced, so it can't drop a hotfix.
    // It runs last, since master's push deploys the docs site, which tells readers to install the version. The deploy
    // can't be a check release-check waits for, since it doesn't run on develop.
    "a release should be cut from develop and fast-forward master to it" {
      makefile shouldContainInOrder listOf("RELEASE_BRANCH ?= develop", "RELEASED_BRANCH := master")
      makefile
        .dropWhile { !it.startsWith("RELEASE_REQUIRED_JOBS :=") }
        .take(2)
        .joinToString("")
        .let { jobs ->
          jobs shouldContain "docs.yml/Build site"
          jobs shouldNotContain "Deploy to GitHub Pages"
        }
      recipe("release-check").joinToString("\n") shouldContain
        "git merge-base --is-ancestor origin/$(RELEASED_BRANCH) HEAD"
      recipe("release").filter { it.startsWith("$(MAKE)") }.takeLast(3) shouldBe
        listOf("$(MAKE) publish-maven-central", "$(MAKE) release-tag", "$(MAKE) release-promote")
      recipe("release-promote").filter { "git push" in it } shouldBe
        listOf("""git push --quiet origin "HEAD:refs/heads/$(RELEASED_BRANCH)" \""")
    }
  }

  companion object {
    private const val DEVELOP = "develop"
    private const val MASTER = "master"
    private val BOTH = setOf(DEVELOP, MASTER)
    private const val ON_MASTER = "github.ref == 'refs/heads/master'"
    private const val CACHE_READ_ONLY =
      "cache-read-only: \${{ github.ref != 'refs/heads/develop' && github.ref != 'refs/heads/master' }}"
    private const val SCRIPT_TIMEOUT_SECS = 10L

    private val YAML = setOf("yml", "yaml")
    private val BRANCH_EVENTS = setOf("push", "pull_request", "pull_request_target")
    private val EVENT = Regex("""^ {2}([a-z_]+):.*""")
    private val BRANCHES = Regex("""^ {4}branches: \[(.*)]\s*""")
  }
}
