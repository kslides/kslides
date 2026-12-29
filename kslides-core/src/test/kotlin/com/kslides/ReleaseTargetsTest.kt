package com.kslides

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory

// Runs the Makefile's release targets against a throwaway repository (ReleaseSandbox), since a mistake in them shows
// only once a version is on Maven Central, where it can't be taken back. Each test is a way a release can go wrong:
// something merges while it runs, it stops partway, or a tag isn't where it should be.
class ReleaseTargetsTest : StringSpec() {
  private fun sandbox(block: ReleaseSandbox.() -> Unit) = ReleaseSandbox().use(block)

  init {
    "make release should publish, tag, and move master to the release" {
      sandbox {
        val released = head()
        val release = make("release", answers = YES_TWICE)
        withClue(release.output) { release.exitCode shouldBe 0 }
        published() shouldBe true
        onOrigin(TAG) shouldBe released
        onOrigin(MASTER) shouldBe released
        release.output shouldContain "gh release create $VERSION"
        withClue("nothing waits for the docs deploy that moving master sets off") {
          release.output shouldContain "gh run list --workflow docs.yml --branch $MASTER --commit $released"
        }
      }
    }

    // git describe follows only the first parent of HEAD^, so when HEAD is the merge of the patch into develop it misses
    // the patch's tag, and what the patch released would be reviewed, and credited to this version, again.
    "a release cut from the merge of a patch release should start at the patch" {
      sandbox {
        val patch = colleagueCommits(MASTER, "Hotfix.kt")
        colleaguePushes(MASTER)
        git("fetch", "-q", "origin")
        git("tag", "1.6.1", patch)
        git("merge", "-q", "--no-ff", "--no-edit", "origin/$MASTER")
        git("push", "-q", "origin", DEVELOP)

        val release = make("release", answers = YES_TWICE)
        withClue(release.output) { release.exitCode shouldBe 0 }
        release.output shouldContain "Commits since 1.6.1"
        release.output shouldContain "compare/1.6.1...$VERSION"
      }
    }

    // The publish step can fail after the upload, when Maven Central still publishes it, so the release is finished by
    // hand. A pull request merged and pulled in the meantime is not in what was published.
    "a release that stopped partway should be finished at the commit it published" {
      sandbox {
        val previous = onOrigin(MASTER)
        val released = head()
        whenGradleRuns(PUBLISH, "exit 1")
        make("release", answers = YES_TWICE).exitCode shouldNotBe 0
        published() shouldBe true

        colleagueCommits(DEVELOP, "Unreleased.kt")
        colleaguePushes(DEVELOP)
        git("pull", "-q", "--ff-only", "origin", DEVELOP)
        make("release-tag").exitCode shouldNotBe 0
        make("release-promote").exitCode shouldNotBe 0
        onOrigin(TAG).shouldBeNull()
        onOrigin(MASTER) shouldBe previous

        git("switch", "-q", "--detach", VERSION)
        val finished = listOf("release-tag", "release-promote").map { make(it) }
        finished.forEach { withClue(it.output) { it.exitCode shouldBe 0 } }
        finished.joinToString("\n") { it.output } shouldContain "gh release create $VERSION"
        onOrigin(TAG) shouldBe released
        onOrigin(MASTER) shouldBe released
      }
    }

    "release-tag should not tag a commit make release didn't publish" {
      sandbox {
        make("release-tag").exitCode shouldNotBe 0
        git("tag", "--list", VERSION) shouldBe ""
        onOrigin(TAG).shouldBeNull()
      }
    }

    // make release tags the commit before it publishes, so a local tag doesn't show that the version is published.
    "release-promote should not move master until the release's tag is on origin" {
      sandbox {
        val previous = onOrigin(MASTER)
        git("tag", VERSION)
        make("release-promote").exitCode shouldNotBe 0
        onOrigin(MASTER) shouldBe previous
      }
    }

    // A merge's conflict resolution can hold code no pull request showed.
    "the commits to review should include merges and what each merge itself changed" {
      sandbox {
        colleagueCommits(MASTER, "Slide.kt", "hotfix")
        colleaguePushes(MASTER)
        commit("Slide.kt", "develop")
        git("fetch", "-q", "origin")
        tryGit("merge", "-q", "origin/$MASTER") shouldNotBe 0
        write("Slide.kt", "resolved")
        write("OnlyInTheMerge.kt", "unseen")
        git("add", "-A")
        git("commit", "-q", "-m", "Merge the hotfix")

        val review = make("_review-release-changes", answers = "n\n")
        review.exitCode shouldNotBe 0
        review.output shouldContain "Merge the hotfix"
        review.output shouldContain "OnlyInTheMerge.kt"
      }
    }

    // release-check tests that master can fast-forward to the release, but the tests and the build run after it.
    "a hotfix that merges into master during a release should stop it before it publishes" {
      sandbox {
        val hotfix = colleagueCommits(MASTER, "Hotfix.kt")
        whenGradleRuns("cleanTest", colleaguePush(MASTER))
        val release = make("release", answers = YES_TWICE)
        release.exitCode shouldNotBe 0
        onOrigin(MASTER) shouldBe hotfix
        withClue(release.output) { published() shouldBe false }
        git("tag", "--list", VERSION) shouldBe ""
      }
    }

    // Too late to stop it, so the release is merged into master, as the end of CLAUDE.md's Hotfixes section says.
    "a hotfix that merges into master while the version publishes should leave a release that can be finished" {
      sandbox {
        val released = head()
        val hotfix = colleagueCommits(MASTER, "Hotfix.kt")
        whenGradleRuns(PUBLISH, colleaguePush(MASTER))
        val release = make("release", answers = YES_TWICE)
        release.exitCode shouldNotBe 0
        release.output shouldContain "gh release create $VERSION"
        onOrigin(TAG) shouldBe released
        onOrigin(MASTER) shouldBe hotfix

        git("switch", "-q", "--no-track", "-c", "hotfix/release-$VERSION", "origin/$MASTER")
        git("merge", "-q", "--no-ff", "--no-edit", VERSION)
        git("push", "-q", "origin", "HEAD:refs/heads/$MASTER")
        git("switch", "-q", DEVELOP)
        val promote = make("release-promote")
        withClue(promote.output) { promote.exitCode shouldBe 0 }
      }
    }

    "a local tag that differs from origin's should not stop another version's release" {
      sandbox {
        git("tag", "1.4.0")
        git("push", "-q", "origin", "refs/tags/1.4.0")
        git("tag", "--force", "1.4.0", "HEAD^")
        val release = make("release", answers = YES_TWICE)
        withClue(release.output) { release.exitCode shouldBe 0 }
        onOrigin(MASTER) shouldBe head()
      }
    }

    // Creating a GitHub release early tags the default branch's tip, and no fetch here brings that tag to the checkout.
    "release-check should fail when origin has the version's tag on another commit" {
      sandbox {
        git("push", "-q", "origin", "HEAD^:refs/tags/$VERSION")
        val check = make("release-check")
        check.exitCode shouldNotBe 0
        check.output shouldContain "tag $VERSION"
      }
    }

    "release-check should pass when origin already has the version's tag on this commit" {
      sandbox {
        git("push", "-q", "origin", "HEAD:refs/tags/$VERSION")
        val check = make("release-check")
        withClue(check.output) { check.exitCode shouldBe 0 }
      }
    }

    // A hotfix is released from master, which another hotfix can move on in the meantime.
    "a hotfix release should finish when master has moved past it" {
      sandbox {
        git("switch", "-q", "-c", MASTER, "origin/$MASTER")
        prepare("1.6.1")
        git("push", "-q", "origin", MASTER)
        val released = head()
        val nextHotfix = colleagueCommits(MASTER, "NextHotfix.kt")
        whenGradleRuns(PUBLISH, colleaguePush(MASTER))

        val release = make("release", "RELEASE_BRANCH=$MASTER", answers = YES_TWICE)
        withClue(release.output) { release.exitCode shouldBe 0 }
        onOrigin("refs/tags/1.6.1") shouldBe released
        onOrigin(MASTER) shouldBe nextHotfix
        release.output shouldContain "gh release create 1.6.1"
        release.output shouldContain "merge $MASTER into develop"
      }
    }

    // A pull request opened from develop into master by mistake fails Base branch on develop's own commit, for good.
    "release-check should not count a Base branch failure against the release commit" {
      sandbox {
        checkRuns("completed success Build", "completed failure Base branch")
        val check = make("release-check")
        withClue(check.output) { check.exitCode shouldBe 0 }

        checkRuns("completed failure Build", "completed failure Base branch")
        val failed = make("release-check")
        failed.exitCode shouldNotBe 0
        failed.output shouldContain "completed failure Build"
        failed.output shouldNotContain "Base branch"
      }
    }
  }

  companion object {
    private const val DEVELOP = "develop"
    private const val MASTER = "master"
    private const val VERSION = "1.7.0"
    private const val TAG = "refs/tags/$VERSION"
    private const val PUBLISH = "publishAndReleaseToMavenCentral"
    private const val YES_TWICE = "y\ny\n"
  }
}

// A checkout of develop, ready to release 1.7.0, with the repository's Makefile and an origin that is a bare repository
// beside it. master and tag 1.6.0 are one commit behind. Nothing here can reach GitHub, Maven Central, or the keychain:
// the environment is built from scratch, git is limited to the file protocol, stubs of gh, curl, gpg, and security come
// first on the PATH, and gradlew is a stub that logs its arguments.
private class ReleaseSandbox : AutoCloseable {
  class Result(
    val exitCode: Int,
    val output: String,
  )

  private val dir = createTempDirectory("kslides-release").toFile().canonicalFile
  private val origin = File(dir, "origin.git")
  private val checkout = File(dir, "checkout").apply { mkdir() }
  private val colleague = File(dir, "colleague")
  private val bin = File(dir, "bin").apply { mkdir() }
  private val gradleLog = File(dir, "gradle.log")
  private val checkRuns = File(dir, "check-runs")

  init {
    executable(
      File(bin, "gh"),
      """
      case "$2" in
        */check-runs) cat "$checkRuns" ;;
        *head_sha=*) echo "1 ci.yml" ;;
        */jobs*) echo "ci.yml/Build success" ;;
        *) echo "unexpected: gh $*" >&2; exit 1 ;;
      esac
      """,
    )
    executable(File(bin, "curl"), "printf 404")
    executable(File(bin, "gpg"), "echo stub")
    executable(File(bin, "security"), "echo stub")
    checkRuns("completed success Build")

    run(dir, "git", "init", "-q", "--bare", "-b", "master", origin.path).requireSuccess()
    git("init", "-q", "-b", "develop")
    git("remote", "add", "origin", origin.path)
    File(ROOT, "Makefile").copyTo(File(checkout, "Makefile"))
    write("gradle/libs.versions.toml", "")
    executable(
      File(checkout, "gradlew"),
      """
      echo "$*" >> "$gradleLog"
      for task in "$@"; do
        if [ -f "$dir/on-${'$'}task" ]; then . "$dir/on-${'$'}task"; fi
      done
      """,
    )
    prepare("1.6.0")
    git("tag", "1.6.0")
    git("push", "-q", "origin", "develop", "develop:master", "refs/tags/1.6.0")
    prepare("1.7.0")
    git("push", "-q", "origin", "develop")
    run(dir, "git", "clone", "-q", origin.path, colleague.path).requireSuccess()
  }

  // Commits a version bump, with the changelogs and versioned file release-check reads.
  fun prepare(version: String) {
    val sections = (listOf("1.6.0", version).distinct()).reversed()
    write("gradle.properties", "version=$version\n")
    write("VERSIONS.md", "com.kslides:kslides-core:$version\n")
    write("RELEASE_NOTES.md", sections.joinToString("\n") { "## $it — 2027-01-15\n" })
    write(
      "CHANGELOG.md",
      "## [Unreleased]\n\n" + sections.joinToString("\n") { "## [$it] — 2027-01-15\n" } +
        "\n[Unreleased]: $REPO_URL/compare/$version...develop\n" +
        sections.joinToString("") { "[$it]: $REPO_URL/releases/tag/$it\n" },
    )
    git("add", "-A")
    git("commit", "-q", "-m", "Prepare $version")
  }

  fun make(
    vararg args: String,
    answers: String = "",
  ): Result = run(checkout, "make", *args, *ONE_FILE_AND_JOB, input = answers)

  fun git(vararg args: String): String = run(checkout, "git", *args).requireSuccess()

  fun tryGit(vararg args: String): Int = run(checkout, "git", *args).exitCode

  fun head(): String = git("rev-parse", "HEAD")

  // The commit a branch or a full ref names on origin, or null when origin doesn't have it.
  fun onOrigin(ref: String): String? =
    run(origin, "git", "rev-parse", "--verify", "-q", if (ref.startsWith("refs/")) ref else "refs/heads/$ref")
      .takeIf { it.exitCode == 0 }
      ?.output

  fun published(): Boolean = gradleLog.isFile && "publishAndReleaseToMavenCentral" in gradleLog.readText()

  // HEAD's checks, as release-check's query prints them: status, conclusion, and name.
  fun checkRuns(vararg lines: String) = checkRuns.writeText(lines.joinToString("\n", postfix = "\n"))

  fun whenGradleRuns(
    task: String,
    script: String,
  ) = File(dir, "on-$task").writeText("$script\n")

  fun write(
    path: String,
    text: String,
  ) = File(checkout, path).run {
    parentFile.mkdirs()
    writeText(text)
  }

  fun commit(
    path: String,
    text: String,
  ) {
    write(path, text)
    git("add", "-A")
    git("commit", "-q", "-m", "Add $path")
  }

  // Someone else's commit on a branch, which reaches origin once it is pushed. Returns the commit.
  fun colleagueCommits(
    branch: String,
    path: String,
    text: String = path,
  ): String {
    listOf(
      listOf("fetch", "-q", "origin"),
      listOf("switch", "-q", "--no-track", "-C", "work", "origin/$branch"),
    ).forEach { run(colleague, "git", *it.toTypedArray()).requireSuccess() }
    File(colleague, path).writeText(text)
    run(colleague, "git", "add", "-A").requireSuccess()
    run(colleague, "git", "commit", "-q", "-m", "Add $path").requireSuccess()
    return run(colleague, "git", "rev-parse", "HEAD").requireSuccess()
  }

  fun colleaguePush(branch: String): String = "git -C '$colleague' push -q origin HEAD:refs/heads/$branch"

  fun colleaguePushes(branch: String) {
    run(dir, "sh", "-c", colleaguePush(branch)).requireSuccess()
  }

  override fun close() {
    dir.deleteRecursively()
  }

  private fun Result.requireSuccess(): String {
    check(exitCode == 0) { "Exit code $exitCode: $output" }
    return output
  }

  private fun executable(
    file: File,
    script: String,
  ) {
    file.writeText("#!/bin/sh\n${script.trimIndent()}\n")
    check(file.setExecutable(true)) { "Could not make $file executable" }
  }

  private fun run(
    directory: File,
    vararg command: String,
    input: String = "",
  ): Result {
    val stdin = File(dir, "stdin").apply { writeText(input) }
    val stdout = File(dir, "stdout")
    val process =
      ProcessBuilder(*command)
        .directory(directory)
        .redirectInput(stdin)
        .redirectErrorStream(true)
        .redirectOutput(stdout)
        .apply {
          val path = "$bin${File.pathSeparator}${System.getenv("PATH")}"
          environment().clear()
          environment().putAll(ENVIRONMENT + mapOf("PATH" to path, "HOME" to dir.path))
        }.start()
    if (!process.waitFor(TIMEOUT_SECS, TimeUnit.SECONDS)) {
      process.destroyForcibly()
      error("Timed out: ${command.joinToString(" ")}\n${stdout.readText()}")
    }
    return Result(process.exitValue(), stdout.readText().trim())
  }

  companion object {
    private const val TIMEOUT_SECS = 60L
    private const val REPO_URL = "https://github.com/kslides/kslides"

    private val ENVIRONMENT =
      mapOf(
        "GIT_ALLOW_PROTOCOL" to "file",
        "GIT_CONFIG_GLOBAL" to "/dev/null",
        "GIT_CONFIG_NOSYSTEM" to "1",
        "GIT_AUTHOR_NAME" to "Test",
        "GIT_AUTHOR_EMAIL" to "test@example.com",
        "GIT_COMMITTER_NAME" to "Test",
        "GIT_COMMITTER_EMAIL" to "test@example.com",
        "GPG_SIGNING_KEY_ID" to "TEST",
      )

    // The files a release bumps and the CI jobs it requires, cut down to one of each that the sandbox has.
    private val ONE_FILE_AND_JOB = arrayOf("RELEASE_VERSION_FILES=VERSIONS.md", "RELEASE_REQUIRED_JOBS=ci.yml/Build")

    private val ROOT: File =
      generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").isFile }
  }
}
