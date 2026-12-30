package com.kslides

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.nulls.shouldNotBeNull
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

  // Each push and pull_request trigger in a workflow's on: block, with the branches it names (empty when none). Only
  // `branches: [a, b]` is read; a filter written another way comes back as its own line, which no test takes for a branch.
  private fun triggers(workflow: List<String>): Map<String, Set<String>> {
    val triggers = mutableMapOf<String, Set<String>>()
    var event = ""
    workflow.dropWhile { it != "on:" }.drop(1).takeWhile { it.isBlank() || it.startsWith(" ") }.forEach { line ->
      EVENT.matchEntire(line)?.let { match ->
        event = match.groupValues[1]
        if (event in BRANCH_EVENTS) triggers[event] = if (match.groupValues[2].isBlank()) emptySet() else setOf(line)
      }
      if (event in BRANCH_EVENTS && BRANCH_FILTER.containsMatchIn(line)) {
        triggers[event] = BRANCHES.matchEntire(line)?.run { groupValues[1].split(", ").toSet() } ?: setOf(line)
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

  // The script of a workflow's one run: step.
  private fun script(workflow: String): String {
    val text = File(workflowDir, workflow).readText()
    return text.substringAfter("        run: |\n").trimIndent()
  }

  // Runs a step's script in a directory of its own, as the workflow runs it, and returns whether it passed. Each stub is
  // a command that stands in for the real one, and its shell script, so nothing reaches GitHub.
  private fun passes(
    script: String,
    environment: Map<String, String>,
    stubs: Map<String, String>,
  ): Boolean {
    val dir = tempdir()
    stubs.forEach { (command, body) ->
      File(dir, command).run {
        writeText("#!/bin/sh\n$body\n")
        setExecutable(true) shouldBe true
      }
    }
    val process =
      ProcessBuilder("bash", "-e", "-c", script)
        .directory(dir)
        .redirectErrorStream(true)
        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
        .apply {
          environment()["PATH"] = "$dir${File.pathSeparator}${System.getenv("PATH")}"
          environment() += environment
        }.start()
    process.waitFor(SCRIPT_TIMEOUT_SECS, TimeUnit.SECONDS) shouldBe true
    return process.exitValue() == 0
  }

  // Whether the check passes pull request 7, whose commit is abc123. openIntoMaster is what its query prints for the
  // open pull requests into master: each one's commit, branch, and number.
  private fun passesBaseBranch(
    base: String,
    head: String,
    openIntoMaster: String = "",
  ): Boolean =
    passes(
      script("base-branch.yml"),
      mapOf(
        "BASE_REF" to base,
        "HEAD_REF" to head,
        "HEAD_SHA" to "abc123",
        "PR_NUMBER" to "7",
        "GH_REPO" to "kslides/kslides",
        "OPEN_INTO_MASTER" to openIntoMaster,
      ),
      mapOf("gh" to "printf '%s\\n' \"\$OPEN_INTO_MASTER\""),
    )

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

    // A list the test can't read would otherwise look like no list, which is fine for a pull request.
    "a trigger's branches should be reported when this test can't read them" {
      fun branches(filter: String) = triggers("on:\n  pull_request:$filter\npermissions: {}".lines())["pull_request"]

      branches("\n    branches: [develop, master]") shouldBe BOTH
      branches("\n    types: [opened]") shouldBe emptySet()
      listOf(
        "\n    branches:\n      - master",
        "\n    branches: [develop, master] # and why",
        "\n    branches-ignore: [develop]",
        " { branches: [master] }",
      ).forEach { filter ->
        withClue(filter) { (branches(filter).shouldNotBeNull() - BOTH).size shouldBe 1 }
      }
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
      steps.map { (name, _) -> name }.toSet() shouldBe setOf("advisories.yml", "ci.yml", "docs.yml", "dokka.yml")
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
    // develop replaces its failed run with a passing one. GitHub's Revert button puts revert-<number>- before the name of
    // the branch it reverts, and reverting a hotfix is one too.
    "the Base Branch check should let only a hotfix branch's pull request into master" {
      val workflow = File(workflowDir, "base-branch.yml").readText()
      workflow shouldContain "types: [opened, reopened, synchronize, edited]"
      withClue("the branch names are read from the environment, never expanded into the script") {
        script("base-branch.yml") shouldNotContain "\${{"
      }

      // Each case is a pull request's base, its branch, and whether the check passes it.
      listOf(
        Triple(DEVELOP, "add-a-slide-type", true),
        Triple(DEVELOP, "hotfix/broken-export", true),
        Triple(MASTER, "hotfix/broken-export", true),
        Triple(MASTER, "add-a-slide-type", false),
        Triple(MASTER, DEVELOP, false),
        Triple(MASTER, "dependabot/gradle/develop/gradle-759f3897cc", false),
        Triple(MASTER, "revert-12-hotfix/broken-export", true),
        Triple(MASTER, "revert-13-revert-12-hotfix/broken-export", true),
        Triple(MASTER, "revert-12-add-a-slide-type", false),
        Triple(MASTER, "revert-hotfix/broken-export", false),
        Triple(MASTER, "hotfix", false),
        Triple(MASTER, "fix/hotfix/broken-export", false),
      ).forEach { (base, head, passes) ->
        withClue("a pull request from $head into $base") {
          passesBaseBranch(base, head) shouldBe passes
        }
      }
    }

    // GitHub keeps a check's latest result for a commit, whichever pull request it ran for. So a pull request into
    // develop can't pass while the same commit is in one into master that the check fails, or it would turn that one
    // green too. The one being checked can still be listed, just after it is retargeted.
    "the Base Branch check should not pass a commit that is also in a pull request into master" {
      // Each case is the open pull requests into master, and whether the check passes the one into develop.
      listOf(
        "" to true,
        "abc123 add-a-slide-type 6" to false,
        "def456 fix-a-typo 5\nabc123 add-a-slide-type 6" to false,
        "def456 fix-a-typo 5" to true,
        "abc123 hotfix/broken-export 6" to true,
        "abc123 revert-12-hotfix/broken-export 6" to true,
        "abc123 add-a-slide-type 7" to true,
      ).forEach { (openIntoMaster, passes) ->
        withClue("open pull requests into master: $openIntoMaster") {
          passesBaseBranch(DEVELOP, "add-a-slide-type", openIntoMaster) shouldBe passes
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

    // The README's badges show master's latest run, and master gets one only at a release or a hotfix, while develop and
    // pull requests get them all the time. So master's newest runs are kept apart from the rest. A fork's pull request can
    // come from a branch named master too, and its runs don't count as master's.
    "the cleanup should keep master's newest runs, however many are newer elsewhere" {
      // Each run is its workflow, when it was created, its number, its branch, and its event, as the script's query
      // prints them.
      val runs =
        listOf(
          "1 2026-12-01T00:00:00Z 11 master push",
          "1 2026-12-02T00:00:00Z 12 master push",
          "1 2026-12-03T00:00:00Z 13 master push",
          "1 2026-12-04T00:00:00Z 14 develop push",
          "1 2026-12-05T00:00:00Z 15 add-a-slide-type pull_request",
          "1 2026-12-06T00:00:00Z 16 master pull_request",
          "1 2026-12-07T00:00:00Z 17 master pull_request",
          "2 2026-12-01T00:00:00Z 21 master schedule",
          "3 2027-01-05T00:00:00Z 31 develop push",
          "3 2027-01-06T00:00:00Z 32 develop push",
          "3 2027-01-07T00:00:00Z 33 develop push",
        )
      val deleted = File(tempdir(), "deleted")
      passes(
        script("cleanup.yml"),
        mapOf(
          "DAYS" to "30",
          "KEEP" to "2",
          "DRY_RUN" to "false",
          "GITHUB_REPOSITORY" to "kslides/kslides",
          "GITHUB_STEP_SUMMARY" to "/dev/null",
          "RUNS" to runs.joinToString("\n") { it.replace(' ', '\t') },
        ),
        mapOf(
          "date" to "echo 2027-01-01T00:00:00Z",
          "gh" to "if [ \"\$2\" = -X ]; then echo \"\${4##*/}\" >> '$deleted'; else printf '%s\\n' \"\$RUNS\"; fi",
        ),
      ) shouldBe true
      deleted.readLines() shouldContainExactlyInAnyOrder listOf("11", "14", "15")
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
    private val EVENT = Regex("""^ {2}([a-z_]+):(.*)""")
    private val BRANCH_FILTER = Regex("""^ {4}branches(-ignore)?:""")
    private val BRANCHES = Regex("""^ {4}branches: \[(.*)]\s*""")
  }
}
