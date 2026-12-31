# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

kslides is a Kotlin DSL for the [reveal.js](https://revealjs.com) presentation framework. Presentations are authored in Markdown, HTML, or the Kotlin HTML DSL (kotlinx.html). Output can be static HTML files (for GitHub Pages or any static host) or a dynamic HTTP server (Ktor).

## Build Commands

```bash
./gradlew build -x test     # Build without tests
./gradlew test              # Run tests (Kotest + JUnit 5)
./gradlew buildFatJar       # Build executable fat JAR (kslides-examples)
./gradlew exportPdf         # Print the example decks to build/pdf (-Pdeck=<name> for one)
./gradlew writeDocs         # Write the example decks to docs/ and exit (no HTTP server)
./gradlew clean             # Clean build artifacts
./gradlew lintKotlin        # Lint with Kotlinter
./gradlew formatKotlin      # Auto-format with Kotlinter
./gradlew detekt            # Static analysis with Detekt
./gradlew :dependencyUpdates # Outdated dependencies, merged across all modules
```

Run a single test class:
```bash
./gradlew :kslides-core:test --tests "com.kslides.PresentationTest"
```

Run the example presentation locally:
```bash
java -jar build/libs/kslides.jar
```

### Makefile Shortcuts

Common wrappers in `Makefile`:

```bash
make help                  # list all targets (default target)
make build                 # clean + gradle build -x test
make lint                  # lintKotlinMain + lintKotlinTest
make detekt                # Detekt static analysis (fails on findings)
make tests                 # cleanTest test
make uber                  # fatjar + run the example jar
make slides                # regenerate the example slides under docs/ and exit (needs kroki-start)
make versions              # only the outdated (or uncheckable) dependencies, merged across modules
make versions-all          # the plugin's full plain report, up-to-date dependencies included
make dev-server            # live-reload dev loop (kslides-dev.sh: watch, rebuild, restart)
make kroki-start           # start the local Kroki diagram server (docker-compose, port 8000)
make kroki-stop            # stop the local Kroki diagram server
make pdf                   # export the example decks to build/pdf (DECK=<name> for one; kroki decks need kroki-start)
make clean-pdf             # remove build/pdf
make zizmor                # audit the GitHub Actions workflows with zizmor (fails on findings)
make advisories            # check the shipped libraries against their projects' security advisories (needs gh)
make docker-scan           # Docker Scout CVE scan of the example app's runtime dependency JARs (installDist lib/)
make check-site            # uv lock --upgrade --dry-run for the docs site
make upgrade-site          # uv lock --upgrade for the docs site
make site                  # clean-site + serve the Zensical docs site
make upgrade-wrapper       # upgrade the Gradle wrapper to the libs.versions.toml version, pinning its SHA-256
make publish-local         # publishToMavenLocal
make publish-snapshot      # publish -SNAPSHOT to Maven Central (signed)
make publish-maven-central # release to Maven Central (signed)
make release-check         # fail unless this checkout is fit to publish VERSION (publishes nothing)
make release               # release-check, confirm the commits since the last release, advisories, tests, build, confirm, publish, tag, promote
make release-tag           # push VERSION's tag, which make release puts on the commit it publishes (make release runs it after publishing)
make release-promote       # fast-forward master to the release, which deploys the docs site (make release runs it last)
```

The `publish-snapshot` and `publish-maven-central` targets sign via `GPG_ENV`, which exports three vanniktech-maven-publish env vars: `ORG_GRADLE_PROJECT_signingInMemoryKey` (armored secret key from `gpg --armor --export-secret-keys $GPG_SIGNING_KEY_ID`), `ORG_GRADLE_PROJECT_signingInMemoryKeyId` (the same key id, needed when a subkey is selected), and `ORG_GRADLE_PROJECT_signingInMemoryKeyPassword` (read from the macOS Keychain via `security find-generic-password -a gpg-signing -s gradle-signing-password`). They authenticate to the Central Portal via `MAVEN_CENTRAL_ENV`, which exports `ORG_GRADLE_PROJECT_mavenCentralUsername` and `ORG_GRADLE_PROJECT_mavenCentralPassword` — a central.sonatype.com user token's name and password, read from the macOS Keychain entries `maven-central-username` and `maven-central-password` (account `maven-central`, shared by every repository that publishes this way). The credentials reach only these two commands, so do not put `mavenCentralUsername` / `mavenCentralPassword` in `~/.gradle/gradle.properties`, which every Gradle build on the machine reads. Add the entries once with `security add-generic-password -a maven-central -s maven-central-username -T "" -w`, the same for `maven-central-password`, and `-a gpg-signing -s gradle-signing-password` for the passphrase; with no value after `-w`, `security` prompts for it, keeping it out of shell history. `-T ""` trusts no app with the entry, so macOS asks before every read: without it, the `security` command that added the entry can read it again silently, and so can any build script that runs it. All three entries are set up this way (each one's decrypt access lists no applications in `security dump-keychain -a`), so `make release` shows keychain dialogs at `release-check` and again at the publish step, and none between. Click Allow, never Always Allow, which would trust `security` from then on. To replace an entry, delete it with `security delete-generic-password` and add it again. Before publishing, `_check-gpg-env` and `_check-maven-central-env` stop the target if a key or keychain entry is missing (`_check-maven-central-env` also rejects an empty one), naming the entry but never printing its value. These publish targets only work on macOS with those credentials configured. Publishing uses the [vanniktech `maven-publish`](https://github.com/vanniktech/gradle-maven-publish-plugin) plugin; signing only runs when `signingInMemoryKey` is set, so `make publish-local` and `make publish-local-snapshot` work without the GPG or Maven Central env.

### Shell scripts

Two POSIX-ish bash scripts live at the repo root (both target macOS's default bash 3.2 as well as modern Linux bash, so no `declare -A`, no `${var^^}`, and no GNU-only `sed -i`):

- `kslides-init.sh` — scaffolds a new presentation project by cloning `kslides-template`, stripping its git history, renaming the project name and presentation title, and initializing a fresh repo. Renames are guarded so a drifted template warns instead of silently no-op'ing.
- `kslides-dev.sh` — the live-reload supervisor: recompiles and restarts the app on source changes. Takes `--task` / `--watch` / `--port` (or positionals, with env vars as fallback) and defaults to the root `run` task watching `src`, matching a single-module kslides-template project.

`code-reviews/FEATURE_IDEAS.md` holds ranked product proposals (F1–F7; F1–F6 are shipped or merged, F7 — arbitrary `<head>` content — is proposed). Shipped ones carry a Status block recording what actually landed and how the open questions resolved; check it before designing a feature that might already have a written design.

### Coding-agent plugin

`plugins/kslides` is a Claude Code plugin for the coding agents of people who write presentations with kslides. `.claude-plugin/marketplace.json` at the repository root lists it, so `/plugin install kslides --marketplace kslides/kslides` installs it (or `/plugin marketplace add kslides/kslides`, then `/plugin install kslides@kslides`). It sits in a subdirectory because a plugin at the root would copy the whole repository into each user's plugin cache. Its skill, `skills/kslides`, is in the [Agent Skills](https://agentskills.io/) format, so other coding agents can copy the directory as it is: `SKILL.md` sets the project up, routes, and holds the rules; `references/slides.md`, `styling.md`, `output.md`, and `troubleshooting.md` hold the detail. It is modeled on prometheus-proxy's plugin.

Each Kotlin block in the skill is a docs snippet section, named in a `<!-- snippet: File.kt:section -->` comment on the line above it, so the code an agent copies is code the build compiles. `AgentSkillTest` (kslides-core) fails a Kotlin block that isn't its section as it is, a link to the docs site or to the skill's own files that doesn't reach its page and heading, front matter outside the format's limits (a 64-character name matching the directory, a description of at most 1024 characters, a `SKILL.md` of at most 500 lines), and a plugin version or `com.kslides:*` coordinate other than the Installation page's. Changing a snippet section the skill uses means copying the new text into the skill's block too; the test names the block. kslides-core's `build.gradle.kts` declares the plugin, the docs pages, and the other modules' snippet directories as the test task's inputs, since they sit outside kslides-core.

The docs site's [Using a coding agent](https://www.kslides.com/coding-agents/) page (`website/kslides/docs/coding-agents.md`, "Coding agents" in the nav, linked from the home page) gives the install commands and a block of rules for a presentation repository's `AGENTS.md`. The block is the snippet section `CodingAgent.txt:agents-md` in kslides-core's `src/test/kotlin/website/`, and the same test checks that it opens with a `##` heading and holds no fence, no relative link, and no version number, since it is pasted into other repositories and would go stale. `docs.yml` copies the root `llms.txt` into the published site, so agents find it at `https://www.kslides.com/llms.txt`.

### Branches

Pull requests go to `develop`, never `master`: open them with `gh pr create --base develop`, since GitHub offers `master`, the default branch, as the base. Branch from and rebase onto `origin/develop`, and squash-merge into it, with one exception: the pull request that merges `master` back into `develop` after a hotfix is never rebased or squashed (Hotfixes, step 3). `master` holds the last release: GitHub shows visitors its README, the docs site deploys from it, and `kslides-init.sh` and the coding-agent plugin are installed from it. Two things move it: `make release`, which fast-forwards it to the release commit on `develop` (`make release-promote`, never forced), and a `hotfix/` branch's pull request (see Hotfixes). Never squash, merge, or rebase `develop` into it, which would leave the two histories apart. A version bump and its docs can therefore merge to `develop` ahead of the release without the live site naming a version nobody can download yet.

`.github/workflows/base-branch.yml` fails a pull request into `master` from any branch but a `hotfix/` one, or the `revert-<number>-hotfix/` one GitHub's Revert button makes, and `master`'s branch protection requires it. The check runs only for pull requests, so `make release-promote` can push a release to `master` only because the protection lets repository admins past it: whoever runs `make release` must be one, and "Do not allow bypassing the above settings" must stay off. GitHub keeps one result per commit, so a pull request into `develop` fails it too while the same commit is in an open one into `master`: close that one, then re-run the check. Dependabot's version updates go to `develop` (`target-branch`), but its security updates always open against `master`, whatever the config says: retarget each with `gh pr edit <number> --base develop`. A fix the last release can't wait for goes to `master` from a `hotfix/` branch (see Hotfixes). `BranchWorkflowTest` (kslides-core) pins the workflows' branches, Dependabot's target, the Base Branch check, the docs site's deploy, and the release's fast-forward, and `ReleaseTargetsTest` runs the release targets themselves (see Testing).

### CI

`.github/workflows/ci.yml` runs on every PR and on pushes to `develop` and `master`. Expect green CI before merging. It and `dokka.yml` also run on a pull request's `edited` event, the only one a new base sends, so one retargeted from `master` to `develop` is built against `develop`; editing a title or description reruns them too.

CodeQL code scanning (GitHub's default setup, not a workflow file in the repo) is turned off as of 2026-12-06. CodeQL 2.27.6 refuses Kotlin 2.5.0 ("CodeQL currently supports versions below 2.4.30"), so its Java/Kotlin analysis failed on every commit. Once a CodeQL release supports Kotlin 2.5, turn it back on with `gh api -X PATCH repos/kslides/kslides/code-scanning/default-setup -f state=configured -f 'languages[]=actions' -f 'languages[]=java-kotlin' -f query_suite=default` (the settings it had: weekly schedule, standard runner), and append `;codeql/Analyze (java-kotlin);codeql/Analyze (actions)` to `RELEASE_REQUIRED_JOBS` in the `Makefile` so `make release-check` waits for it again.

`.github/workflows/zizmor.yml` audits the workflows with [zizmor](https://docs.zizmor.sh) on the same triggers. It uploads SARIF to the repository's code-scanning tab rather than failing the job, so findings show up under Security, not as a red check. That tab shows only `master`'s alerts until you pick another branch, so check `develop`'s there or with `gh api 'repos/kslides/kslides/code-scanning/alerts?state=open&ref=refs/heads/develop'`. Pin new actions to a full commit SHA with a `# vX.Y.Z` comment, set `persist-credentials: false` on checkout, and give each workflow an explicit `permissions:` block.

`.github/dependabot.yml` opens weekly grouped version-update PRs (7-day cooldown) for the GitHub Actions pins, the Gradle version catalog (`gradle/libs.versions.toml`, which buildSrc also reads), and the docs site's `website/uv.lock`. A Gradle PR that bumps `kotlin` or `ktor` leaves the README's Kotlin badge and the Tech Stack versions below to update by hand. The Gradle wrapper is excluded: `make upgrade-wrapper` reads the catalog's `gradle-wrapper` key, which Dependabot would leave behind while bumping `gradle-wrapper.properties`. Dependabot also covers the foojay plugin that `settings.gradle.kts` pins inline. The versions plugin never checks settings plugins, so keep that line in the infix `id(...) version "x"` form, the only one Dependabot recognizes. `gradle/actions` is on v6, whose caching is a proprietary component governed by [Gradle's Terms of Use](https://gradle.com/legal/terms-of-use/) rather than the MIT license.

`.github/workflows/advisories.yml` runs `make advisories` every Monday on `master`, the last release. It checks the libraries every module ships against GitHub's advisory database and the advisories each library's own project published, which the database, and so Dependabot, can lack, with the `com.pambrose.advisories` Gradle plugin. The root `build.gradle.kts` applies it with its own catalog version (`advisories`), apart from the `gradle-plugins` that buildSrc uses. No pull request runs it, since a new advisory would fail them all. In the root build, `advisories { ignore("GHSA-…", "reason") }` leaves out an advisory that doesn't apply, and `repository("group:name", "owner/repository")` names the project of a library the plugin doesn't know, which otherwise fails the check.

`.github/workflows/cleanup.yml` runs weekly (Mondays 06:23 UTC) and deletes completed workflow runs, with their logs and artifacts, created more than 30 days ago, always sparing each workflow's 5 newest runs on `master`, which the README's status badges show, and its 5 newest elsewhere. The weekly run uses `master`'s copy of the file, so a change to it takes effect with the next release. Run it by hand with `gh workflow run cleanup.yml -f days=N -f keep=N -f dry-run=true`. Caches are left to GitHub, which evicts any cache unused for 7 days.

`.github/workflows/docs.yml` builds the Zensical docs site under `website/kslides/` plus the Dokka HTML and publishes them to GitHub Pages, split into a `build` job and a `deploy` job behind a per-branch `pages` concurrency group that queues rather than cancels an in-progress deployment. It deploys from `master` alone, so the live site describes the last release; a push to `develop` only builds the site. A page's edit button opens `develop`'s file, and its view-source button `master`'s, which the page was built from: `overrides/main.html` rewrites that link. The published layout is: root → Zensical site, `/api-docs/` → Dokka HTML, `/docs/` → example slides, `/llms.txt` → the root `llms.txt`.

### Releasing

The current version is `1.6.1` (tag `1.6.1`, GitHub release `v1.6.1`, published to Maven Central as `com.kslides:kslides-core`, `com.kslides:kslides-letsplot`, and — added in 1.3.0 — `com.kslides:kslides-export`); `1.0.0` was the first stable tag. To cut a new release: bump `version` in `gradle.properties`; date the release in `CHANGELOG.md` (`## [X.Y.Z] — YYYY-MM-DD`, plus its `[X.Y.Z]` link reference and an `[Unreleased]` link comparing X.Y.Z with `develop`) and in `RELEASE_NOTES.md` (`## X.Y.Z — YYYY-MM-DD`, the same date); and bump `README.md`, `llms.txt`, this paragraph's current version, the docs site's dependency snippets (`website/kslides/docs/installation.md` and `website/kslides/docs/extensions/letsplot.md`), and the coding-agent plugin's `version` (`plugins/kslides/.claude-plugin/plugin.json`) and the release its `SKILL.md` names (`AgentSkillTest` fails until both match the Installation page). Merge that to `develop`, wait for CI, then run `make release` from a clean `develop` checkout. It runs `make release-check`, which publishes nothing and fails unless the version is final, the checkout is clean and matches `origin/develop`, `origin/master` is an ancestor of it (so `master` can fast-forward to the release), both changelogs carry the dated section, every bumped file mentions the new version and none still has the previous one, neither this checkout nor `origin` has the version's tag on another commit, every CI check for HEAD passed (and each job in the Makefile's `RELEASE_REQUIRED_JOBS` ran; Base branch doesn't count, since it judges a pull request, not the commit), and no artifact is on Maven Central yet. Before any Gradle run, it lists the commits since the previous release tag, the files each merge among them changed itself (a conflict's resolution can hold code neither branch has), and the build-logic files they changed (`BUILD_LOGIC_PATHS`), and asks you to confirm you made or reviewed each one, since the tests, the build and the publish step all run that code, and the publish step hands it the signing key and the Maven Central token. It then runs `make advisories`, the tests and the build, asks before publishing, checks again that `master` can fast-forward, tags the commit in this checkout, publishes to Maven Central, pushes the tag (`make release-tag`), and fast-forwards `master` to the release (`make release-promote`), which deploys the docs site. Nothing waits for that deploy, so check it with the command `release-promote` prints. If the publish step fails, look the version up on central.sonatype.com, since a failure after the upload can still publish it. If it was published, finish with `make release-tag` and then `make release-promote`, from the tagged commit (`git switch --detach X.Y.Z` if `develop` has moved on). If it wasn't, run `make release` again, first deleting the tag (`git tag -d X.Y.Z`) if the fix is a new commit. Last, create the GitHub release, with the command `release-tag` prints: its tag matches the version (no `v` prefix on the tag, `v` prefix on the title). The Makefile's `RELEASE_VERSION_FILES` lists the bumped files, so keep it in step with this paragraph.

### Hotfixes

A fix the last release can't wait for goes to `master`, since `develop` holds work that isn't released:

1. Branch from `master` (`git switch --no-track -c hotfix/<name> origin/master`) and open the pull request with `gh pr create --base master`. A docs fix is live once it merges, since the docs site deploys from `master`.
2. For a patch release, make the version bump on the hotfix branch too (every file Releasing lists). Merging it puts the new version in the live docs, the README, and the plugin before anyone can download it, so release it right away, or revert the bump if you won't. Once CI has passed on `master`, run `make release RELEASE_BRANCH=master` from an up-to-date `master` checkout. `make release-promote` then has nothing to push.
3. Merge `master` into `develop`, through a branch of `develop`:

   ```bash
   git fetch origin
   git switch --no-track -c merge-master-into-develop origin/develop
   git merge --no-ff origin/master
   git push -u origin merge-master-into-develop
   gh pr create --base develop
   ```

   After a patch release, expect conflicts where `develop` has a newer version: keep `develop`'s version, and keep the patch's sections in both changelogs below `develop`'s, with the patch's `[X.Y.Z]` link reference in `CHANGELOG.md`. Once its checks pass, merge it with a merge commit, never a squash: `gh pr merge <number> --merge --delete-branch`. `develop` then holds everything `master` does, so the next release can fast-forward `master` again; `make release-check` fails one that couldn't. Don't open that pull request from `master` itself: updating its branch would merge `develop` into `master`.

If a `hotfix/` pull request merges into `master` while `make release` is publishing a release from `develop`, `make release-promote` fails, since `master` can no longer fast-forward to it. The version is already published and tagged, so merge its tag into `master`:

```bash
git fetch origin
git switch --no-track -c hotfix/release-X.Y.Z origin/master
git merge --no-ff X.Y.Z
git push -u origin hotfix/release-X.Y.Z
gh pr create --base master
```

Merge that pull request the same way (`gh pr merge <number> --merge --delete-branch`), which deploys the docs site. Then create the GitHub release, and merge `master` into `develop` (step 3). `make release` checks for this just before it publishes, so it takes a merge in the few minutes after that.

## Module Structure

Four Gradle modules defined in `settings.gradle.kts`:

- **kslides-core** — Core DSL library: slide types, configuration, page rendering, Ktor server, filesystem output. This is what consumers depend on.
- **kslides-examples** — Example presentations with `main()` entry point in `Slides.kt` (the deck definition lives in `exampleSlides()` so the PDF-export entry point `Export.kt` — in its own `export` source set, keeping Playwright out of the fat JAR — can reuse it, as can `Docs.kt`, which writes `docs/` with HTTP turned off and exits). Uses ShadowJar to build `kslides.jar`. Main class: `SlidesKt`; `./gradlew exportPdf [-Pdeck=<name>]` runs `ExportKt`, and `./gradlew writeDocs` (`make slides`) runs `DocsKt`. `SlidesKt` also writes `docs/` but then serves over HTTP and never exits. Regenerating rewrites the `docs/letsPlot/` pages every time, since their sample data is random; every other generated file comes out byte-identical.
- **kslides-export** — One-command PDF export (F2): `exportPdf()` serves the built presentations from an ephemeral-port Ktor server and prints each deck via headless Chromium (Playwright), waiting for reveal.js' `pdf-ready` event and Mermaid completion. Depends on kslides-core.
- **kslides-letsplot** — Lets-Plot visualization integration (JetBrains Lets-Plot). Depends on kslides-core.

### Build conventions

Shared build logic lives in `buildSrc/` as two precompiled-script convention plugins:

- `kslides.kotlin-module` — applies `kotlin("jvm")`, the JVM toolchain (read from `libs.versions.toml` via the `jvm` version key), Kotlinter, [Detekt](https://detekt.dev) (group `dev.detekt`, plugin id `dev.detekt`), the `kslides.stable-versions` convention plugin (which applies [Ben-Manes versions](https://github.com/ben-manes/gradle-versions-plugin), turns on its built-in `rejectPreReleases` check — a pre-release is offered only to a dependency already on one, like the Detekt alpha — and installs the concise `outputFormatter` behind `make versions`), and `com.pambrose.testing`, which it hands the catalog's `kotest` and `logback` versions through `pambroseTesting {}` (with `addKotlinTest` off) instead of declaring those test dependencies itself — a second declaration would resolve to whichever version is higher. Detekt fails the build on findings by default (the config is valid and the tree is violation-free); pass `-Pdetekt.ignoreFailures=true` to downgrade to report-only while iterating. Honors `-PoverrideVersion=...` so snapshot builds can override the gradle.properties version.
- `kslides.published-module` — extends `kslides.kotlin-module` with `java-library`, Dokka, and `com.vanniktech.maven.publish`. Sets up the POM, `KotlinJvm` artifact (sources + Dokka HTML javadoc jar), Maven Central publication, and conditional `signAllPublications()`.

`kslides-core` and `kslides-letsplot` apply `kslides.published-module`; `kslides-examples` applies `kslides.kotlin-module` plus the Ktor plugin (which provides `application{}` and `buildFatJar`).

## Architecture

### DSL Structure

The core DSL nests as: `kslides{}` → `presentation{}` → slide blocks. Slide blocks are `markdownSlide{}`, `htmlSlide{}`, or `dslSlide{}`, optionally grouped in `verticalSlides{}`.

The `@KSlidesDslMarker` annotation is applied to the DSL receiver types (not to functions — that's a no-op per [KT-81567](https://youtrack.jetbrains.com/issue/KT-81567)) to restrict scope and prevent incorrect nesting. `VerticalSlidesContext` is intentionally left unmarked so that `verticalSlides { markdownSlide { ... } }` / `dslSlide { ... }` / `slideDefinition(...)` resolve without needing `this@Presentation` qualifiers.

### Configuration Cascade

Configuration merges hierarchically: **global** (`kslides.presentationConfig{}`) → **presentation** (`presentation.presentationConfig{}`) → **slide** (`slideConfig{}`). Each level overrides the parent. This is implemented via `ConfigProperty` delegates in `AbstractConfig` with automatic caching and separate tracking of reveal.js vs kslides-managed values.

### Key Classes (kslides-core)

- `KSlides` — Root orchestrator. Manages presentations, output modes, and iframe content caching.
- `Presentation` — A single presentation, holds slides and config.
- `Slide` (abstract) → `MarkdownSlide`, `HtmlSlide`, `DslSlide` — Three slide types with unified interface.
- `Page` — HTML page generation and rendering for both filesystem and HTTP.
- `VerticalSlidesContext` — Context for vertically-grouped slides.
- `Mermaid` / `mermaid()` (`MermaidDsl.kt`) — Bundled-runtime Mermaid support: asset path, theme-aware init snippet, head CSS.
- `LiveReload` (`LiveReload.kt`) — `devMode` websocket route and the injected reload client.
- `FollowAlong` (`FollowAlong.kt`) — `followAlong` presenting: `/kslides-follow` websocket route (per-deck presenter/viewers/last-state, token auth, read-only viewers) and the injected presenter/viewer client with break-away/rejoin badge. Client scripts (live reload + follow-along) share one injection point in `Page`. Client scripts are emitted as text nodes, which the XML parser that serializes the page never sees, so their source carries no character restrictions.
- `buildKSlides()` / `KSlides.startHttpServer()` / `KSlidesHttpServer` — tooling entry points: evaluate the DSL without emitting output, then serve it programmatically (port `0` = ephemeral). Used by kslides-export.
- `PresentationTheme.isDark` (`Enums.kt`) — Exhaustive dark/light theme classification; adding a theme forces a dark/light decision at compile time.
- Config classes in `com.kslides.config.*`: `KSlidesConfig`, `PresentationConfig`, `SlideConfig`, `OutputConfig`, `PdfConfig`, `ThemeConfig` (the `customTheme {}` typed-theming block: `--r-*` overrides, `baseTheme`, corner `logo()`), `PlaygroundConfig`, `MenuConfig`, `CopyCodeConfig`, `LetsPlotIframeConfig`, `DiagramConfig`.

### Dual Output System

`KSlides` supports two output modes (configured in `output{}`):
1. **Filesystem** — Writes static HTML to `/docs` directory. Playground/letsPlot/kroki content generates separate HTML files in `docs/playground/`, `docs/letsPlot/`, `docs/kroki/`.
2. **HTTP** — Ktor server with session-based iframe caching for dynamic content.

`OutputConfig.devMode` (HTTP only) adds live reload for local authoring: a `/kslides-reload` websocket plus a client script injected per-render from `Page.generateBody`. The server sends a per-JVM boot epoch on connect, so a restarted app makes the reconnecting client reload, restoring slide/fragment position from `sessionStorage` (not the URL hash — it does not depend on `hash = true`). The route and script are never installed for filesystem output or non-devMode HTTP. `KSlides` warns if `devMode` is set without `enableHttp`.

Because slide content is compiled Kotlin, a content edit requires restarting the JVM. `./gradlew -t run` does **not** work for this — Gradle continuous build cannot restart a long-running blocking server task. Use `kslides-dev.sh` (or `make dev-server`), which recompiles and restarts on source changes.

### DSL Extension Points

- `playground{}` — Embeds Kotlin Playground iframes (kslides-core, `PlaygroundDsl.kt`)
- `diagram{}` — Embeds Kroki diagrams (kslides-core, `DiagramDsl.kt`)
- `mermaid()` — Client-side Mermaid diagrams from a bundled runtime, no external service (kslides-core, `MermaidDsl.kt`)
- `letsPlot{}` — Embeds Lets-Plot figures (kslides-letsplot, `LetsPlotDsl.kt`)
- `codeSnippet{}` — Syntax-highlighted code blocks
- `include()` — Loads content from files or URLs (preferred over inline code)
- Utility functions in `Utils.kt` and `KSlidesDsl.kt`

`mermaid()` and `diagram("mermaid")` coexist deliberately: `mermaid()` is the zero-dependency default (offline-safe, renders client-side), while Kroki covers the long tail of diagram formats. The bundled Mermaid version is a checked-in browser asset under `docs/revealjs/plugin/mermaid/`, recorded as a constant in `MermaidDsl.kt` rather than in `libs.versions.toml` — bumping it means re-downloading the UMD build.

Per-render assets (the Mermaid runtime, generated code font-size classes) are emitted only for presentations that actually use the feature, tracked with per-render flags on `Presentation`. Follow that pattern when adding a new asset-bearing extension.

### Testing

For testing, use `kslidesTest{}` instead of `kslides{}` — it suppresses filesystem and HTTP output. Test classes use Kotest 6 (`StringSpec()` + `init {}` block) with the JUnit 5 runner. Tests live under:

- `kslides-core/src/test/kotlin/com/kslides/` — `UtilsTest`, `PresentationTest`, `ConfigsTest`, `OutputConfigTest`, `MermaidTest`, `LiveReloadTest`, `FollowAlongTest`, `FollowAlongServerTest` (real websocket integration: presenter/viewer sync, token auth, takeover, abrupt disconnect, 40-viewer broadcast), `SlideFontSizeTest`, and others.
- `kslides-core/src/test/kotlin/website/` — compilable sources for the docs-site snippets, pulled into the Zensical pages via `--8<--` includes (e.g. `Mermaid.kt`, `Output.kt`, `Styling.kt`). Adding a docs snippet means adding it here so it stays compiler-checked. `CodingAgent.txt` holds the `AGENTS.md` block the Using a coding agent page includes, which is Markdown, not code.
- `kslides-core/src/test/kotlin/com/kslides/AgentSkillTest.kt` — checks the coding-agent plugin against the docs and their snippets (see Coding-agent plugin above).
- `kslides-core/src/test/kotlin/com/kslides/BranchWorkflowTest.kt` — pins the branch model in the workflows, Dependabot config, and Makefile (see Branches above).
- `kslides-core/src/test/kotlin/com/kslides/ReleaseTargetsTest.kt` — runs the Makefile's release targets in a throwaway repository, for the ways a release can go wrong: a merge while it runs, a stop partway, a tag on the wrong commit. Its `ReleaseSandbox` can't reach GitHub, Maven Central, or the keychain: git is limited to the `file` protocol, and `gh`, `curl`, `gpg`, `security`, and `gradlew` are stubs. Try a change to those targets there, never by running `make release` in a real checkout.
- `kslides-letsplot/src/test/kotlin/com/kslides/` — `LetsPlotTest` (renderer unit tests) and `LetsPlotDslTest` (full DSL → filesystem integration, writing to a temp `outputDir`). The letsplot test source set ships its own empty `src/test/resources/slides.css` so `Page.generateHead`'s classpath lookup succeeds without depending on kslides-core test resources, and `src/test/kotlin/website/` holds the Lets-Plot docs snippets, which need the module on the classpath.
- `kslides-export/src/test/kotlin/` — `PdfExportUtilsTest` (deck naming/filtering and PDF options) plus `PdfExportIntegrationTest`, an opt-in end-to-end browser test (`KSLIDES_EXPORT_TEST=true`; skipped by default since it needs a headless browser). Ships its own empty `src/test/resources/slides.css` (letsplot pattern), and `src/test/kotlin/website/` holds the PDF-export docs snippets (the Zensical snippets `base_path` lists this dir, kslides-core's, and kslides-letsplot's).

## Tech Stack

- Kotlin 2.5.0, JVM 17 toolchain
- Gradle Kotlin DSL (`*.gradle.kts`), wrapper 9.9.4. `gradle-wrapper.properties` pins `distributionSha256Sum`, so the wrapper refuses a distribution whose checksum differs. Upgrade with `make upgrade-wrapper`, which fetches the published checksum: hand-editing `distributionUrl` leaves the old checksum behind and the next download fails, and a bare `./gradlew wrapper --gradle-version=X` is refused, since Gradle will not change the version of a checksum-pinned wrapper without a new checksum.
- Ktor 3.6.3 (server + client)
- kotlinx.html / kotlinx.css for HTML/CSS DSL
- Lets-Plot Kotlin 4.15.0 for the `letsPlot{}` DSL (JS runtime version configurable via `KSlidesConfig.letsPlotJsVersion`, default `4.10.1`)
- Playwright Java (kslides-export only) for driving headless Chromium during PDF export
- Kotlinter for linting (ktlint-based) and Detekt 2.0.0-alpha.8 for static analysis (`dev.detekt`), fatal on findings by default (`-Pdetekt.ignoreFailures=true` to downgrade)
- reveal.js assets live at the repo root in `docs/revealjs/` (single source of truth, committed for GitHub Pages). `kslides-core/build.gradle.kts` grafts them onto the published JAR's classpath at `revealjs/**` via `processResources` so the Ktor static handler can serve them at runtime — there is no checked-in `kslides-core/src/main/resources/revealjs/` directory.
- All versions — including the JVM toolchain (`jvm`) and the Gradle wrapper distribution (`gradle-wrapper`) — are centralized in `gradle/libs.versions.toml`. The convention plugin reads `jvm` via `VersionCatalogsExtension`, and the `Makefile`'s `upgrade-wrapper` target reads `gradle-wrapper` from the same file.

## Important Notes

- CSS in presentation content is space-sensitive — do not auto-reformat generated HTML files.
- Rendered pages are serialized through an XML parser, which only knows the five XML entities, so text reaching it as raw markup must survive that — and a failure aborts the whole render, not just its own slide. Only `htmlSlide` bodies, inline SVG and the public `rawHtml` still take that path; `rawHtml` repairs what it can (`InternalUtils.xmlSafeAsMarkup`: an ampersand opening no declared reference, and a `]]>` run), but **a bare `<` there is fatal** and is not repairable, since that content legitimately carries tags — write `&lt;`. Everything else avoids the parser entirely by being emitted as a text node: script and style bodies, and Markdown slide content, which is why `markdownSlide { "val x: List<String>" }` works. Text nodes must not arrive pre-escaped, which is what the destination-aware `include` overloads in `IncludeVariants.kt` are for — one per sink (`CODE`, `DslSlide`, `MarkdownSlide`, `HtmlSlide`), resolved by the enclosing receiver. That binding is lexical: factoring a `content{}` body into a helper moves the call out of the receiver and silently reselects the escaping overload. The one sequence a raw-text element still forbids is its own `</script>`, which `processMarkdown` swaps for the placeholder reveal.js substitutes back.
- When one of those parsed sinks fails, `Page.generatePage` catches `XmlParseFailure` and rethrows naming the deck; the message names the sink, quotes the offending line and picks a fix by error kind (`InternalUtils.xmlParseFailure`). The parser's own line/column are not printed — they index the document kslides synthesizes, and for sinks that prepend a newline they are a line out.
- Static content: HTTP mode serves from `src/main/resources/public/`; filesystem mode uses `/docs`.
- Run `./gradlew clean build` after changing `slides.css` or files in `src/main/resources/public/`.
- Slide functions (`dslSlide{}`, `markdownSlide{}`, `htmlSlide{}`) have two variants depending on whether they're inside a `VerticalSlidesContext` — see `ExtensionExample.kt`.
