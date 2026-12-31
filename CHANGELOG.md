# Changelog

All notable changes to kslides are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Entries for releases prior to 1.0.0 are reconstructed from the git history.

## [Unreleased]

## [1.6.1] — 2026-12-31

A maintenance release. kslides' behavior is unchanged and there are no API
changes: two dependencies move to their current versions, and the rest is
release tooling, CI, and the docs site.

### Changed

- Dependencies refreshed. On consumers' compile classpath (`api`): srcref
  2.5.0 → 2.5.1, whose library code is the same as 2.5.0's. At runtime only:
  common-utils 6.1.0 → 6.2.0. Every other library the published modules bring
  resolves to the version 1.6.0 did.

### Build / tooling

- `make release` tags the commit before it publishes, and `make release-tag`
  only pushes that tag, so finishing a release that stopped partway can't tag
  work merged since, nor move `master` and the docs site to it.
- `make release` lists merge commits among the commits to confirm, with the
  files each merge changed itself, and checks again just before publishing that
  `master` can fast-forward to the release.
- `make release-check` fails when GitHub already has the version's tag on
  another commit, and no longer counts a Base Branch failure, which a mistaken
  pull request from `develop` into `master` leaves on `develop`'s own commit.
- `make release-promote` no longer fails over an unrelated local tag that
  differs from GitHub's, or when `master` already holds the release.
- A pull request retargeted to another branch is built again, against its new
  base, and one into `develop` can't turn the Base Branch check green for the
  same commit's pull request into `master`.
- `make release` compares a release with the patch before it even when that patch
  was just merged back from `master`, prints the `gh release create` command
  before its last step rather than after, so a failure there doesn't lose it,
  and prints the command that checks the docs deploy it set off.
- The `[Unreleased]` link below compares with `develop`, where unreleased work
  is, and `make release-check` expects it to.
- The Base Branch check accepts the branch GitHub's Revert button makes to undo a
  hotfix.
- The weekly cleanup of old workflow runs keeps `master`'s newest ones apart from
  the rest, so the README's badges keep a status between releases.
- The docs site's view-source button opens the text its page was built from, on
  `master`, rather than `develop`'s.
- A new `ReleaseTargetsTest` runs the release targets in a throwaway repository.
- `make advisories` checks the libraries kslides ships against GitHub's advisory
  database and the security advisories in each library's own GitHub repository,
  which the database can lack. It runs the `com.pambrose.advisories` 1.3.0
  Gradle plugin. `make release` runs it once you confirm the commits, and a new
  Advisories workflow runs it every Monday on `master`.

## [1.6.0] — 2026-12-27

kslides' behavior is unchanged and there are no API changes. It is a minor
release rather than a patch because the published modules move to Kotlin
2.5.0, which raises the oldest Kotlin a project using kslides can be on from
2.3 to 2.4. Dependencies move onto current versions, the docs site moves to
kslides.com, coding agents get a kslides skill to install, and the build gains
a `make release` that checks a release before it publishes anything.

### Added

- A Claude Code plugin, `plugins/kslides`, with a skill for the coding agents
  of people who write presentations with kslides. The repository's
  `.claude-plugin/marketplace.json` lists it, so
  `/plugin install kslides --marketplace kslides/kslides` installs it. The
  skill, in the Agent Skills format that other coding agents read too, covers
  setting up a project, the three slide types and their escaping rules,
  include(), the extensions, the config cascade, themes and font sizes, asset
  paths, static and HTTP output, live reload, follow-along presenting, PDF
  export, and troubleshooting. Each of its Kotlin examples is a section of a
  docs snippet the build compiles, and `AgentSkillTest` fails an example that
  drifts from its section, a link that doesn't reach its page and heading, and
  a plugin version or coordinate other than the release the docs give.
- A [Using a coding agent](https://www.kslides.com/coding-agents/) page on the
  docs site, in the nav and linked from the home page and the README: how to
  install the skill in Claude Code or copy it for another coding agent, and a
  block of rules to paste into a presentation repository's `AGENTS.md`.
- `llms.txt` is published at the docs site's root,
  [www.kslides.com/llms.txt](https://www.kslides.com/llms.txt), where coding
  agents look for it.

### Fixed

- The Lets-Plot page's example didn't compile: it imported `letsPlot { }` from
  a `com.kslides.letsplot` package that doesn't exist (the import is
  `com.kslides.letsPlot`) and assigned a `figure` property the block doesn't
  have (the block returns the figure). It is now a snippet the build compiles,
  as is the page's `letsPlotJsVersion` example, which set the version outside
  the `kslidesConfig { }` block that holds it.
- `llms.txt` and the Configuration page put the Kroki endpoint in
  `diagramConfig { }`. It is `kslidesConfig { krokiUrl }`.
- The HTML slides page's escaping example and the Styling page's font-size and
  stylesheet-file examples are now compiled snippets too.
- The Styling page's kotlinx.css link went to a wiki page that doesn't exist. It
  goes to the README of kotlin-css, the library kslides uses.

### Changed

- Built with Kotlin 2.5.0 (was 2.4.21), so the published modules' POMs declare
  kotlin-stdlib 2.5.0. A Kotlin compiler reads metadata up to one minor version
  ahead of itself, so projects that use kslides need Kotlin 2.4 or newer.
- Dependencies refreshed. On consumers' compile classpath (`api`): kotlin-css
  2026.11.1 → 2026.12.5, srcref 2.4.0 → 2.5.0, and Ktor's
  `ktor-server-html-builder` 3.6.1 → 3.6.3. At runtime only: the rest of Ktor
  (server and client) 3.6.1 → 3.6.3, kotlinx.serialization 1.12.0 → 1.13.0,
  and common-utils 5.2.0 → 6.1.0. kotlinx.html, kotlin-logging and Lets-Plot
  Kotlin are unchanged.
- `kslides-export` moves to Playwright 1.66.1 (was 1.64.0). Playwright pins its
  browser builds per release, so the first export after upgrading downloads a
  new Chromium, once. A CI image that pre-installs Chromium needs its install
  step rerun.
- The documentation site moves to [kslides.com](https://kslides.com). The old
  `kslides.github.io/kslides` addresses redirect there, page for page, so
  existing links keep working. The README links to the new address, and the
  site's `site_url` names it, so its canonical links and sitemap do too.

### Build / tooling

- Pull requests go to a new `develop` branch, and `master` holds the last
  release. `master` moves only when `make release` fast-forwards it to a
  release, or when a `hotfix/` branch's pull request merges; a new Base Branch
  check fails any other pull request into it. The docs site deploys from
  `master` alone, so a release from `develop` shows there once it is published.
  CI runs on both branches, and Dependabot's version updates target `develop`.
- `make release` cuts a release in one command: it runs `make release-check`,
  then lists the commits since the previous release and the build files they
  changed and asks you to confirm them, since every Gradle run executes that
  code. It then runs the tests and the build, asks before publishing,
  publishes to Maven Central, tags the commit and pushes the tag
  (`make release-tag`), and fast-forwards `master` to the release
  (`make release-promote`), printing the `gh release create` command for the
  GitHub release last. `RELEASE_BRANCH=master` releases a hotfix.
  `make release-check` publishes nothing and fails, naming each problem, unless
  the version is final, the checkout is a clean `develop` that matches
  `origin/develop` and holds everything on `master`, `CHANGELOG.md` and `RELEASE_NOTES.md` carry the release's
  section under the same date, every file that carries the version names the
  new one and none still names the previous one, every CI check on the commit
  passed (and each required job ran), the tag is free or already on this
  commit, and no artifact is on Maven Central yet.
- `make docker-scan` lists the known CVEs in the example app's runtime
  dependencies with Docker Scout. kslides ships no container image, so it scans
  the dependency JARs that `installDist` copies, one per library, rather than
  the fat JAR, whose merged contents no longer name most of the packages in it.
- Gradle wrapper 9.9.1 → 9.9.4, Dokka 2.3.0 → 2.3.1, Detekt 2.0.0-alpha.6 →
  2.0.0-alpha.8, and the `com.pambrose.kotlinter` / `com.pambrose.testing`
  convention plugins 1.1.9 → 1.2.0, which moves linting to ktlint 2.0. Its
  `semicolon` rule is off for the example deck's `Slides.kt`, whose slides show
  parts of that file by line number. Kotest 6.2.6 → 6.3.0 and Logback 1.6.6 →
  1.6.10, used only by the tests and the example app.
- Kotlin 2.5 checks more of the standard library for discarded return values
  (the build runs `-Xreturn-value-checker=check` on production code), and
  flagged the follow-along server ignoring the `Result` of closing a superseded
  presenter's connection. That close is best-effort by design, so the result is
  now discarded explicitly with `val _ =`, keeping the compile warning-free.
- `make site` no longer deletes the committed example slides under
  `docs/kroki`, `docs/letsPlot` and `docs/playground`. Its `clean-site` step
  removed them, though the docs site isn't built from them, and nothing in
  `make site` put them back.
- Docs site: Zensical 0.1.1 → 0.1.8 (zensical-ui 0.0.42 → 0.0.47), with
  Python-Markdown 3.11.3 → 3.11.5 and pymdown-extensions 13.0 → 14.0.1.
- `make publish-snapshot` and `make publish-maven-central` read the Central
  Portal credentials (a central.sonatype.com user token's name and password)
  from the macOS keychain, as they already did the signing key's passphrase:
  the `maven-central-username` and `maven-central-password` entries, account
  `maven-central`. They pass them to Gradle as `mavenCentralUsername` and
  `mavenCentralPassword` for that command only, so the credentials no longer
  need to sit in `~/.gradle/gradle.properties`, where every Gradle build on the
  machine can read them. A new `_check-maven-central-env` prerequisite stops
  either target before Gradle starts if an entry is missing or empty, naming
  the entry (never its value) and the `security add-generic-password` command
  that adds it. That command, like the one the Makefile documents for the
  passphrase, passes `-T ""`, so macOS asks before every read of the entry.

## [1.5.2] — 2026-11-10

A maintenance release. kslides' behavior is unchanged and there are no API
changes. The published modules move onto current dependencies, and the build
gains Dependabot coverage, a `make slides` target, and a warning-free compile.

### Changed

- Dependencies refreshed. On consumers' compile classpath (`api`): kotlin-css
  2026.10.0 → 2026.11.1, srcref 2.3.0 → 2.4.0, and Ktor's
  `ktor-server-html-builder` 3.6.0 → 3.6.1. At runtime only: the rest of Ktor
  (server and client) 3.6.0 → 3.6.1, kotlinx.serialization 1.11.0 → 1.12.0,
  common-utils 5.1.1 → 5.2.0, and kotlin-logging 8.0.4 → 8.0.7. Kotlin
  (2.4.21), kotlinx.html and Lets-Plot Kotlin are unchanged.
- `kslides-export` moves to Playwright 1.64.0 (was 1.63.0). Playwright pins its
  browser builds per release, so the first export after upgrading downloads a
  new Chromium, once. A CI image that pre-installs Chromium needs its install
  step rerun.

### Build / tooling

- Gradle wrapper 9.8.1 → 9.9.1, and the `com.pambrose.kotlinter` /
  `com.pambrose.testing` convention plugins that buildSrc applies 1.0.14 →
  1.1.9. Dokka 2.2.0 → 2.3.0 and the Ben-Manes versions plugin 0.66.0 →
  0.67.0. Kotest 6.2.5 → 6.2.6 and Logback 1.6.5 → 1.6.6, used only by the
  tests and the example app.
- The Gradle wrapper pins the distribution's SHA-256 (`distributionSha256Sum`),
  so a download that does not match the checksum services.gradle.org publishes
  fails instead of running. `make upgrade-wrapper` fetches that checksum and
  passes it to both wrapper runs, which Gradle now requires: it will not change
  the version of a checksum-pinned wrapper without a new checksum.
- Test dependencies are declared once. `com.pambrose.testing` already adds
  Kotest and Logback to every module's tests, and the build also declared them
  from the version catalog, so the higher of two versions won. The convention
  plugin now passes the catalog's versions to `pambroseTesting {}` instead, and
  turns off the unused `kotlin-test` dependency the plugin added alongside them.
- The published-module convention no longer sets `isPreserveFileTimestamps` and
  `isReproducibleFileOrder` on archive tasks. Gradle 9 makes those the defaults,
  and the published jars come out byte-identical without the override.
- kslides-core compiles without warnings. kotlinx.html deprecates text inside
  `<script>` and `<style>` in favor of `unsafe {}`, but kslides writes those
  bodies as text nodes on purpose: `unsafe {}` would send them back through the
  XML parse that 1.5.0 moved them off. The seven `script {}` / `style {}`
  blocks behind the nine warnings now suppress the deprecation, each with a
  comment saying why. The warnings only showed on a
  fresh compile, since a build-cache hit does not replay them.
- Dependabot now opens weekly grouped version-update PRs for the Gradle build
  too, covering every version in `gradle/libs.versions.toml` (and through it
  buildSrc's plugins), with the same 7-day cooldown as the GitHub Actions and
  docs-site updates. The Gradle wrapper is excluded and stays with
  `make upgrade-wrapper`. The foojay toolchain plugin in `settings.gradle.kts`
  now uses the infix `version` form so Dependabot can see it; nothing tracked it
  before, since the versions plugin skips settings plugins.
- `make slides` (`./gradlew :kslides-examples:writeDocs`) regenerates the
  example output under `docs/` and exits. Running the example app writes the
  same files but then starts the HTTP server and never exits. The target
  checks for the local Kroki server first and stops before deleting anything if
  it is down. `make clean-docs`, which deletes that output, is renamed
  `make clean-slides` to match.
- Docs site: Zensical 0.0.68 → 0.1.1 (which adds zensical-ui 0.0.42), with
  Python-Markdown 3.11 → 3.11.3 and pymdown-extensions 12.1 → 13.0. Every page
  now loads the Context7 chat widget, added through a Zensical theme override
  (`website/kslides/overrides/main.html`).
- Heroku deployment support is removed from the repository: `Procfile`,
  `system.properties`, the root `stage` Gradle task, the `make stage` /
  `make build-all` targets, and the README's Heroku section. The library is
  unaffected. `OutputConfig` still honors the `PORT` environment variable, which
  other hosts use too.

## [1.5.1] — 2026-10-13

A maintenance release. kslides' own code is unchanged apart from KDoc, so there
are no API changes. The release documents how `fontSize` and `codeFontSize`
combine, moves the published modules onto current dependencies, and hardens the
project's CI.

### Changed

- Dependencies refreshed. On consumers' compile classpath (`api`): Ktor
  3.5.2 → 3.6.0 (through `ktor-server-html-builder`), kotlin-css 2026.8.0 →
  2026.10.0, and srcref 2.2.0 → 2.3.0. At runtime only: common-utils 3.2.2 →
  5.1.1. The modules are built with Kotlin 2.4.21 (was 2.4.10), so their POMs
  now declare kotlin-stdlib 2.4.21. kotlinx.html, kotlinx.serialization and
  Lets-Plot Kotlin are unchanged.
- `kslides-export` moves to Playwright 1.63.0 (was 1.62.0). Playwright pins its
  browser builds per release, so the first export after upgrading downloads a
  new Chromium, once. A CI image that pre-installs Chromium needs its install
  step rerun.

### Documentation

- `fontSize` and `codeFontSize` compound, and that is now documented. `fontSize`
  renders as an inline `font-size` on the slide's `<section>`, so an `em`
  `codeFontSize`, and reveal.js's own `0.55em` default, resolve against the
  scaled section and the two multiply: `fontSize = "0.65em"` with
  `codeFontSize = "0.60em"` renders code at `0.60 × 0.65` of the theme base.
  To size code independently, use an absolute unit (`codeFontSize = "23px"`).
  The KDoc for both properties, the README and the docs site's Styling page,
  which has a worked table, all cover it. This is how it always behaved; only
  the documentation is new.
- The Lets-Plot page on the docs site showed a 1.3.0 dependency snippet; it now
  shows the current release.

### Build / tooling

- Gradle wrapper 9.7.0 → 9.8.1, and the Ben-Manes versions plugin 0.60.0 →
  0.66.0. Kotest 6.2.3 → 6.2.5 and Logback 1.6.1 → 1.6.5, which are test and
  example-app dependencies only.
- `make versions` lists only the dependencies that are behind, plus any that
  could not be checked, merged across modules from the root
  `:dependencyUpdates` task. `make versions-all` prints the plugin's full
  report. The pre-release filter is now the plugin's built-in
  `rejectPreReleases` instead of a hand-written regex, and a dependency already
  on a pre-release line, like Detekt's alpha, is still offered newer
  pre-releases.
- GitHub Actions hardening: every action is pinned to a full commit SHA, each
  workflow defaults to `permissions: {}` and grants scopes per job, and checkout
  sets `persist-credentials: false`. `gradle/actions/setup-gradle` moves to v6.
  A new `zizmor` workflow audits the workflows on every PR and push and reports
  to code scanning. `make zizmor` runs the same audit locally.
- Dependabot opens weekly grouped version-update PRs for the action pins and the
  docs site's `uv.lock`, with a 7-day cooldown.
- A weekly `Cleanup` workflow deletes completed workflow runs older than 30
  days and always keeps each workflow's 5 newest, so the README status badges
  keep a result.
- `.gitattributes`: the `gradlew` and `*.bat` rules dropped a `binary` keyword
  that cancelled their line-ending normalization. `gradlew.bat` is now stored
  with LF and checked out with CRLF.
- Docs site: Zensical 0.0.53 → 0.0.68.

## [1.5.0] — 2026-08-09

A correctness release about one thing: text kslides emits on your behalf now
reaches the browser as you wrote it. An ampersand, an em dash, an `&nbsp;`, a
`]]>`, or a bare `<` in Markdown used to abort the render — every deck at once,
not just the offending slide — because the page passes through an XML parser on
its way into the DOM. Most of those no longer touch the parser at all, which
also made rendering substantially faster.

### Added

- `include()` gained destination-aware overloads, resolved by the receiver of the
  block it is called in rather than by the author remembering. Escaping is not a
  property of the file being included — it depends on where the text lands, and a
  `<code>` block, a `dslSlide`, and a Markdown `content{}` block each escape their
  own output. The bare `include()` keeps escaping on for `htmlSlide` content,
  which really is parsed as markup.
- `MarkdownSlide.include` and `HtmlSlide.include` join the existing `CODE` and
  `DslSlide` variants, so all four sinks are receiver-resolved. Resolution is
  lexical: factoring a `content{}` body into a helper moves the call out of the
  receiver and reselects the escaping form.

### Changed

- Decks render substantially faster, because most page text no longer passes
  through the XML parser at all. Measured on byte-identical output: a 60-slide
  Markdown deck renders 41% faster, and 3.1× faster when each slide carries an
  `include()`d code fence (6.7 ms → 2.1 ms per render). Roughly half comes from
  dropping the escape pass over included content and half from skipping the
  parse. HTTP mode re-renders per request under a global lock, so this is time
  the server was holding that lock.

### Fixed

- `customTheme` values can no longer break out of the stylesheet kslides builds
  around them. `customProperty("--r-x", "red; } .reveal h1 { color: lime")` used
  to close the generated rule and inject its own, silently restyling a page the
  author never edited — and `mainFont`/`headingFont`/`codeFont` had the same
  exposure. They are checked at the assignment site now, the same way
  `slideConfig`'s font sizes have been since 1.4.0. Colors, font stacks and
  `calc()` values are unaffected; what is rejected is a value carrying `;`, `{`,
  `}`, `<` or a comment delimiter, none of which a `--r-*` variable needs.

- A parse failure now says where it happened and what to do about it. The sinks
  still parsed as markup — `htmlSlide` bodies, `topLeftSvg`/`topRightSvg`, and
  `rawHtml()` — abort the *entire* render on one bad character, and the
  underlying error reported only a line and column into a document kslides
  synthesized and nobody has seen. The message now names the deck and the sink,
  quotes the offending line with a caret beneath it, and names the fix that
  actually applies: an unclosed `<br>` is told to close, a stray `<` in prose is
  told to escape. The raw coordinates are deliberately not printed — they index
  the synthesized document, which is the whole reason the message exists. The
  parser also logs its own terse `[Fatal Error]` line to stderr first; that comes
  from inside the XML library and cannot be suppressed from here.

- A bare `<` in Markdown slide content no longer aborts the render.
  `markdownSlide { content { "val x: List<String>" } }` used to take down every
  deck in the build with `The element type "String" must be terminated`, and
  fencing it as code did not help — likely the commonest thing to write in a
  Kotlin deck. Markdown is now emitted as a text node rather than parsed markup,
  so it reaches reveal.js exactly as typed. Two knock-on improvements:
  `slideBackground()` may be placed anywhere in the content, having previously
  been silently ignored unless appended to a line of body text; and `&nbsp;` /
  `&mdash;` written in Markdown now arrive as written, for the browser to decode,
  rather than being decoded at build time.
- An ampersand no longer aborts the render, wherever it appears. Page text is
  parsed as XML on its way into the DOM, which rejects both a bare `&` — "Tom &
  Jerry" — and a name only HTML declares, such as `&nbsp;` or `&mdash;`. Either
  took down *every* deck in the render rather than its own slide, since rendering
  is a single pass. Element content — slide bodies, `css {}`, `customTheme`'s
  `customProperty` passthrough, the corner `topLeftSvg`/`topRightSvg` blocks, and
  `rawHtml` itself — is repaired on the way in: a named entity becomes the
  character it stands for, and anything naming no entity is escaped, exactly as a
  browser renders it. A `]]>` run, which XML also forbids, is repaired the same
  way. Content cannot simply be escaped wholesale — that would turn an author's
  `<span>` into visible text. Numeric references and the five names XML declares
  were always legal and are untouched. Decoding is unconditional, so content
  *about* HTML entities needs `&amp;nbsp;` to show one. Script and style bodies
  need no repair at all: they are emitted as text nodes, which the parser never
  sees, so any character is fine there.
  **A bare `<` remains fatal** and is not repairable this way, since slide content
  legitimately carries tags: write `&lt;` or fence it as code.

- `include()` no longer breaks on non-ASCII characters. It escaped its content
  with HTML4 named entities, so an em dash became `&mdash;` — undefined in XML,
  and the page is parsed as XML on its way into the DOM. One em dash in one
  included file aborted the entire render with `The entity "mdash" was
  referenced, but not declared`, taking down every deck rather than the one
  slide. Escaping now emits only the five entities XML defines and carries every
  other character literally, which the UTF-8 document handles. Markup characters
  are still escaped, so included source still renders as text. This also covers
  `slideDefinition`/`smallSlideDefinition`, which read through `include()`.
  Generated pages are byte-identical for existing decks; `include()`'s own return
  value now escapes `'` and `"` as well, which the page decodes back on render.

## [1.4.0] — 2026-08-08

A path-resolution release. Every URL a generated page emits now reaches the
output root from wherever the deck sits, so decks below the root stop 404'ing
on their own assets. Along the way: a font-size knob for Kotlin Playground
slides, a configurable favicon, and a deck viewers can finally pinch-zoom.

Source-compatible, but **not binary-compatible**: `CssFile` and `JsFile` are
data classes that gained an `origin` parameter, which moves their constructor,
`copy()`, and `componentN()` signatures. Recompile against 1.4.0 rather than
dropping the jar in.

### Added

- `playgroundConfig { fontSize = "20px" }` sizes the code inside a Kotlin
  Playground iframe — globally, per presentation, or per `playground()` call,
  cascading like every other config value. Previously this meant hand-writing
  rules against Playground's internal selectors. One knob now sizes both the
  editor and the run-output pane; line spacing follows on its own, because
  CodeMirror's `line-height` is a unitless ratio. A `lineHeight` companion
  property changes that ratio when you want tighter or looser lines. Prefer
  absolute units — the Playground renders in its own iframe document, so `em`
  resolves against that document's root font size rather than the surrounding
  slide's. The generated rules are written to the iframe head ahead of any
  `css { }`, which remains the escape hatch and still wins at equal specificity.

- `presentationConfig { favicon = "images/icon.png" }` sets the browser tab icon,
  and **`favicon = ""` omits the `<link>` entirely**. kslides ships no icon of its
  own, so every page previously asked for a `favicon.ico` that may not exist, with
  no way to point elsewhere or opt out. A relative value resolves
  against the output root like any other author asset, so one path works from a
  deck at any depth; the `type` hint is derived from the filename rather than
  hardcoded to `image/x-icon`, and omitted when the name gives nothing to derive
  it from. The default, `"favicon.ico"`, emits exactly what it did before.
- `cssFiles += CssFile("css/site.css", origin = AssetOrigin.OUTPUT_ROOT)` puts a
  stylesheet or script of your own at the output root rather than inside the
  reveal.js asset directory. It resolves from whatever depth the deck sits at, so
  one path works everywhere and survives publishing under a path prefix —
  previously the only way out of the asset directory was a site-root-absolute
  `/…`, which does not. The default, `AssetOrigin.REVEAL_ASSETS`, is what every
  existing entry does today.

### Changed

- Viewers can pinch-zoom a deck. The viewport meta no longer sets
  `maximum-scale=1.0, user-scalable=no`, which blocked zoom and fails WCAG 2.1
  SC 1.4.4 — a deliberate divergence from reveal.js's template, which still
  ships it. The two `apple-mobile-web-app-*` metas go with it: reveal.js 3-era
  carry-over that upstream itself dropped, and inert without the web-app
  manifest kslides does not emit.
- Pages emit one favicon `<link>` instead of two. The `rel="shortcut icon"` that
  accompanied `rel="icon"` was an IE ≤10 alias — `shortcut` is not a registered
  link relation, so every browser since tokenizes it to plain `icon`, making the
  two elements the same link twice.
- Slide background assets — `slideConfig`'s `backgroundImage`, `backgroundIframe`,
  and `backgroundVideo` — now resolve against the output root, completing the
  change below. reveal.js resolves these against the page, so a relative value
  only found its file on a deck at the output root. `backgroundVideo` accepts a
  comma-separated list of sources and each one resolves. The `background`
  shorthand takes a color *or* an image, so it resolves only when the value names
  an image — decided by the same test reveal.js itself uses, so kslides resolves
  exactly what reveal.js treats as an image. A color name, `#hex`, or `rgb()` is
  emitted untouched. Prefer `backgroundImage` when you mean an image.
- Author-supplied asset paths — `customTheme { logo(...) }`, `topLeftSvgSrc`,
  and `topRightSvgSrc` — now resolve against the output root rather than against
  the page. A relative value such as `logo("images/logo.png")` was emitted
  verbatim, so it only found the file on a deck sitting at the output root; from
  `talks/deck.html` it resolved to `talks/images/logo.png` and 404'd. The same
  path now works from a deck at any depth. Absolute (`/img/x.png`), external
  (`https://...`), and `data:` values pass through untouched, as before.
  **If you hand-compensated for this with a `../` path on a nested deck, drop the
  compensation.** Decks at the output root are unaffected — their generated
  output is byte-identical. Still emitted verbatim, so a nested deck must walk up
  itself: corner *links* (`topLeftHref`, `topRightHref`) and `logo(href = )`,
  which are navigation targets and deliberately left alone; image paths written
  inside Markdown or HTML slide content, which kslides hands to reveal.js
  unparsed; and `menuConfig { themesPath }`, which kslides hands to the menu
  plugin verbatim rather than emitting as a URL itself. `cssFiles` and `jsFiles`
  are relative to the reveal.js asset directory unless given
  `origin = AssetOrigin.OUTPUT_ROOT`.
- Config properties whose values are interpolated verbatim into generated CSS —
  `slideConfig`'s `fontSize` and `codeFontSize`, plus the new playground
  properties — now reject malformed values at the assignment site instead of
  silently corrupting the rendered page. A value like `codeFontSize = "0.6em;}"`
  used to close the generated rule early and break every rule after it; it now
  throws `IllegalArgumentException` naming the property. Valid CSS lengths,
  including `calc()`/`var()` expressions and a blank "unset", are unaffected.
- `./gradlew build` now compiles the `export` source set in `kslides-examples`.
  Custom source sets are not wired into `check`, so a broken `Export.kt` stayed
  invisible until someone ran `make pdf` — CI never compiled it.

### Fixed

- Every path resolver now agrees on what counts as an already-anchored value:
  absolute or protocol-relative (`/foo`, `//cdn/foo`), an `http(s)` URL, or a
  `data:` URI. Three cases were wrong. An absolute `cssFiles += CssFile("/css/mine.css")`
  emitted `revealjs//css/mine.css` — a doubled separator under the wrong
  directory — and now emits `/css/mine.css`. An uppercase `HTTPS://…` was treated
  as relative and had a path prefix pasted in front of it. And a relative path
  that merely *starts with* the letters `http`, such as `http-icons/gh.svg`, was
  taken for a URL and left un-prefixed, so it 404'd from a nested deck.
- The `favicon.ico` link is no longer hardcoded to the site root. It was emitted
  as `href="/favicon.ico"` on every page, which misses on a site published under
  a path prefix (a GitHub Pages project site resolves it against the domain root)
  — the same class of bug as the iframe paths below. It now reaches the output
  root from wherever the deck sits: unchanged under HTTP, relative for filesystem
  output. Supply the file at the output root, or on the classpath under
  `defaultHttpRoot` for HTTP mode — or set `favicon = ""` (see Added) to stop
  asking for one. (HTTP decks have been picking up an icon incidentally, from a
  transitive dependency that happens to ship `public/favicon.ico`.)
- `playground { }`, `letsPlot { }`, and `diagram { }` content now loads on decks
  that are not at the output root. The iframe/image `src` was emitted relative to
  the output root (`playground/slide-1-1.html`) while the page referencing it
  could be nested, so a deck at `talks/` or `talks/deck.html` requested
  `<site>/talks/playground/…` and got a 404 — an empty iframe or a broken image.
  Filesystem output now walks back up from the deck's own depth, keeping the link
  relative so a site published under a path prefix still resolves; HTTP mode
  addresses the routes absolutely, which is where they are registered. Same depth
  bug as the reveal.js asset-link fix below — the example decks all sit at the
  output root, which is why neither surfaced there. Decks at the output root are
  unaffected: their generated output is byte-identical. Note that asset paths you
  supply yourself — `logo()`, the corner-link SVGs, image paths in slide content —
  are still emitted verbatim, so write them relative to the deck rather than to the
  output root.
- Decks whose `path` is a `.html` file inside a subdirectory now emit correct
  reveal.js asset links. The filesystem writer derived the `../` prefix only for
  directory-style paths, so a deck at `greattalk1/other.html` linked
  `revealjs/dist/reveal.css` and 404'd against `<site>/greattalk1/revealjs/…`,
  leaving the page unstyled with `Can't find variable: Reveal` in the console.
  The prefix is now derived from the deck's own path depth for every path style.
  Decks at the output root (`greattalk2.html`) and directory decks
  (`greattalk1`) are unaffected — their output is byte-identical.
- A `.html` deck nested in a subdirectory now creates its own parent directory.
  Previously it only wrote successfully if a directory-style deck declared
  earlier happened to create it first.
- The `../` prefix is derived from the deck path rather than from
  `outputDir`, so a multi-segment `outputDir` such as `build/docs` no longer
  produces too many `../` levels.
- The `followAlong` presenter no longer loses their role by following a link.
  The presenter token lives only in the `?present=` query parameter, and each
  page decides its role by reading that on load, so clicking a corner link (or
  any other in-deck link to another deck) arrived without it and silently
  demoted the presenter to a viewer. The injected client now carries the token
  across same-origin links. External links are skipped so the token cannot leak
  to another origin, and bare `#` navigation is skipped because it never
  reloads; viewers are untouched.
- The example decks' corner links are relative (`./`, `./#/features`) instead of
  absolute, so they resolve correctly when the decks are served under a path
  prefix. Previously the corner links on the GitHub Pages copy pointed at the
  site root rather than the deck. Note this is a fix to the bundled examples, not
  a library change: `topRightHref` is still emitted verbatim, so decks published
  under a subpath should use relative hrefs.
- The video-background example in the bundled deck points at a host that still
  exists. `clips.vorwaerts-gmbh.de`, an old reveal.js demo URL, stopped answering,
  so the slide rendered blank. It was also plain `http://`, which a deck published
  over https blocks as mixed content. Another fix to the examples, not the library.

## [1.3.0] — 2026-08-02

Three features aimed at what happens after a deck is written — follow-along
presenting, one-command PDF export, and a type-safe theming DSL — plus a third
published module, `kslides-export`.

### Added

- **`followAlong` — follow-along presenting** (F5). With `output { followAlong = true }`
  (HTTP mode), the presenter opens a deck with `?present=<token>` — the per-deck
  presenter URLs are logged at startup — and every other visitor's browser follows
  the presenter's slide and fragment position live over a `/kslides-follow`
  websocket. Viewers get a `● LIVE` badge, can break away by navigating on their
  own (`⏸ Paused — click to rejoin`), and late joiners land on the current slide
  immediately. Viewers are read-only by construction (the server ignores their
  frames); one presenter per deck, with a valid newcomer superseding the previous
  connection and the superseded tab demoting itself to a viewer. The client closes
  its socket on `pagehide` (so browsers that freeze navigated-away pages — bfcache —
  still surface `presenter offline`), and the server pings connections to reap dead
  ones. Set `presenterToken` for a fixed token instead of a random one per launch.
  The client script is never emitted into filesystem output or print/PDF views;
  it shares one injection point in `Page` with the dev-mode live-reload client.

- **`customTheme {}` — type-safe theming DSL** (F3). A new block inside
  `presentationConfig {}` (global or per presentation, cascading like every
  other config) that layers typed overrides on a stock reveal.js theme:
  brand colors, fonts, heading treatment (including
  `headingTextTransform = TextTransform.none` to disable the stock themes'
  UPPERCASE headings), per-level heading sizes, `baseTheme` selection, a
  `customProperty("--r-…", …)` passthrough for unmodeled theme variables,
  and `logo()` to pin a corner logo/watermark to every slide and exported
  PDF page. Only assigned properties are emitted, as a
  `<style id="custom-theme">` override block after the base theme's
  stylesheet — no SCSS compilation involved. See the styling docs page and
  the new `theme.html` example deck.

- **`kslides-export` module — one-command PDF export** (F2). `exportPdf()` builds
  the presentations, serves them from an ephemeral-port Ktor server, and prints
  each deck through headless Chromium (Playwright), waiting for reveal.js'
  `pdf-ready` event and any Mermaid diagrams before printing. Configured via the
  new `pdf {}` block in `output {}` (`PdfConfig`: output directory, explicit page
  size, per-presentation `exclude()`, optional first-slide `previewPng`, and
  `browserChannel` to drive an installed Chrome/Edge instead of downloading
  Chromium). In this repo: `./gradlew exportPdf [-Pdeck=<name>]` or
  `make pdf [DECK=<name>]` writes `build/pdf/<deck>.pdf`.
- `buildKSlides()` — evaluates and validates the kslides DSL without emitting
  any output, and `KSlides.startHttpServer()` — starts the HTTP-mode Ktor server
  programmatically (port `0` picks an ephemeral port) and returns a closeable
  `KSlidesHttpServer` handle. Both public for tooling such as kslides-export.
- Docs site: new **PDF export** and **Presenting** pages, a "Custom themes"
  section in Styling, and a nested-config-blocks table in Configuration.

### Changed

- `kslides-export` joins `kslides-core` and `kslides-letsplot` on Maven Central.
  It is a separate module so Playwright (which downloads a browser) never lands
  on a deck's runtime classpath.
- The websocket plugin is now installed unconditionally in HTTP mode; the
  `devMode` and `followAlong` routes are registered per flag. Previously the
  plugin install was itself conditional, which made the two flags an invariant
  that had to be maintained in two places.
- `kslidesTest { }` is built on `buildKSlides()` rather than `kslides { }`, so it
  no longer runs the output branch or logs a spurious "Set enableHttp or
  enableFileSystem" warning on every test.

### Fixed

- Generated `<style>` blocks (the inlined `slides.css`, `css {}` rules, and the
  per-render code-size/Mermaid rules) are no longer scoped to `media="screen"`,
  so custom styling now applies in reveal.js' `?print-pdf` view and exported
  PDFs. Previously the unstyled corner links rendered full-width in print,
  shifting every deck one page down and producing a blank leading PDF page.
- Mermaid diagrams now render in reveal.js' print view when a slide's fragments
  are expanded. The print view clones slides *after* reveal.js initializes, so
  the clones were never picked up by the initial render pass; the bundled
  runtime now re-runs its sweep on `pdf-ready`. This previously only affected
  `kslides-export`, which worked around it — a manual `?print-pdf` in the
  browser now gets the same handling.

## [1.2.0] — 2026-08-01

Adds native client-side Mermaid diagrams, a slide font-size API, and an
opt-in live-reload dev mode, plus two shell scripts for scaffolding and
local authoring.

### Added

- `slideConfig { }` gained three cascading font properties: `fontSize` (inline
  `font-size` on the slide's `<section>` — any CSS length), `codeFontSize`
  (font size for `<pre>` code blocks, emitted as a generated CSS class + head
  rule), and `codeWrap` (wrap long code lines instead of overflowing). All
  three resolve through the global → presentation → slide cascade, replacing
  the raw-CSS approach previously needed for code sizing.
- `slideDefinition()` (both overloads) gained a trailing
  `configBlock: SlideConfig.() -> Unit` parameter for per-slide configuration,
  e.g. `slideDefinition(source, token) { codeFontSize = "0.40em" }`.
- `DslSlide.mermaid(source)` — renders [Mermaid](https://mermaid.js.org)
  diagrams client-side from a bundled Mermaid 11.16.0 runtime, so decks work
  offline with no Kroki server. The runtime, its init snippet, and the head CSS
  are emitted only for presentations that actually contain a `mermaid()` block.
  Diagrams render as their slide becomes visible (hidden reveal.js sections are
  `display:none`, which breaks Mermaid's size calculation); print view renders
  the whole deck up front.
- `PresentationTheme.isDark` — exhaustive dark/light classification of the
  built-in reveal.js themes. Mermaid's dark theme is selected automatically for
  dark presentation themes.
- `OutputConfig.devMode` — opt-in live reload for local authoring. With
  `enableHttp`, each served page embeds a client that connects to a
  `/kslides-reload` websocket; the server sends a per-JVM boot epoch on connect,
  so a restarted app makes the reconnecting client reload, restoring the current
  slide and fragment from `sessionStorage`. The websocket plugin and route are
  installed only in `devMode`, and the client script is never injected for
  filesystem output or production HTTP. Adds a `ktor-server-websockets`
  dependency.
- `kslides-init.sh` — scaffolding script that clones
  [kslides-template](https://github.com/kslides/kslides-template), strips its
  git history, renames the project and presentation title, and initializes a
  fresh git repository. Runs on macOS bash 3.2 and modern Linux bash.
- `kslides-dev.sh` — supervisor that recompiles and restarts the app on source
  changes, driving the `devMode` reload loop. Takes `--task` / `--watch` /
  `--port` flags or positionals, defaulting to the root `run` task watching
  `src`.
- `make kroki-start` / `make kroki-stop` — bring the local Kroki diagram server
  (the `kroki/` docker-compose stack, port 8000) up and down. `make dev-server`
  runs the live-reload loop.
- Docs site: a Mermaid extensions page, a dev-mode section in Output modes, and
  slide font-size coverage in Styling.
- `FEATURE_IDEAS.md` — ranked product proposals (F1–F6) with status tracking for
  the ones that have shipped.

### Changed

- Kotlin 2.4.10, and refreshed version-catalog dependencies (kotlinx.css,
  Logback, Kotest, common-utils, srcref).
- The Ben-Manes versions plugin moved to its `io.github.ben-manes.versions`
  plugin id (0.57.0); the task class it provides is unchanged.
- `writeCssToHead` no longer emits `type="text/css"` on its `<style>` element —
  `text/css` is the HTML5 default.
- The Pages docs workflow is split into separate `build` and `deploy` jobs behind
  a `pages` concurrency group that queues rather than cancels an in-progress
  deployment.

### Fixed

- The `kslides-examples` `run` task now uses the repo root as its working
  directory, so `include()` / source paths and `docs` output resolve correctly.
  Previously `./gradlew :kslides-examples:run` doubled the repo-relative
  `include()` paths and threw `FileNotFoundException`.

## [1.1.1] — 2026-07-05

Expands the CopyCode plugin configuration and rebuilds it on a typed,
serializable model.

### Added

- `copyCodeConfig { }` gained `button` (`CopyCodeButton`: `ALWAYS` / `HOVER` /
  `FALSE`), `display` (`CopyCodeDisplay`: `TEXT` / `ICONS` / `BOTH`),
  `plaintextonly`, `copyborder` / `copiedborder`, `scale` / `offset` / `radius`,
  `window`, and `tooltip` — on top of the existing `copy` / `copied` / `timeout`
  and button-color options.
- `CopyCodeButton` and `CopyCodeDisplay` enums (in `com.kslides.config`) whose
  serialized form is the plugin's wire value (`"always"`, `"icons"`, …) rather
  than the enum constant name.

### Changed

- The `copycode: { … }` reveal.js block is now produced from a typed,
  `@Serializable` model via `kotlinx.serialization` instead of a hand-built
  string map. `scale` / `offset` / `radius` are `Double`, so fractional em/scale
  values work (the plugin's own default `scale` is `0.8`).
- `copyCodeConfig { }` no longer accepts the raw `revealjsOption(key, value)`
  escape hatch — it exposes every copycode option as a typed property, so a
  `revealjsOption(…)` call inside a `copyCodeConfig { }` block is now a
  compile-time error. Other config blocks are unaffected.

## [1.1.0] — 2026-07-03

Quality release from a full code-review pass: correctness and error-handling
fixes, thread-safe rendering, new type-safe DSL options, and a tightened public
API. Two breaking changes (config-cascade visibility, `VerticalSlide`) — see
below.

### Added

- `AbstractConfig.revealjsOption(key, value)` — set a raw
  [reveal.js option](https://revealjs.com/config/) that kslides does not model
  as a typed property (e.g. the menu plugin's `themes` array). It is emitted
  verbatim into `Reveal.initialize({…})` and participates in the config cascade.
  Replaces the previously-public map-mutation escape hatch.
- `DiagramType` enum (28 Kroki types) and a `diagram(DiagramType, …)` overload,
  so a mistyped diagram type is a compile error instead of a far-away Kroki 400.
  The raw-`String` overload is retained for types not in the enum.
- `letsPlot { … }` gained a `configBlock: LetsPlotIframeConfig.() -> Unit`
  overload, symmetric with `playground{}` / `diagram{}`.
- `slideDefinition(…)` gained optional `githubAccount` / `githubRepo` /
  `githubPath` / `githubBranch` parameters so the "GitHub Source" link points at
  a consumer's own repository (`githubPath` defaults to `source`).
- `CodeSnippetConfig.lineOffset` — canonical spelling of the starting line
  number.
- `KSlides` now implements `AutoCloseable`, closing the lazily-created Ktor
  `HttpClient`; usable with `kslides { … }.use { }`.
- Detekt static analysis wired into the `kslides.kotlin-module` convention
  plugin (Detekt `2.0.0-alpha.5`, group `dev.detekt`, plugin id `dev.detekt`).
  All Kotlin modules expose `detekt*` tasks; `make detekt` shortcut.

### Changed

- **BREAKING** — the config-cascade internals are no longer public:
  `AbstractConfig.revealjsManagedValues` / `kslidesManagedValues` and the
  `ConfigProperty` delegate are now `internal`. Configure options through the
  typed properties, and use `revealjsOption(…)` for un-modeled raw options.
  `AbstractConfig.merge(…)` remains public.
- **BREAKING** — `VerticalSlide` is now `abstract` (the marker base for the
  slides inside a `verticalSlides{}` block). The stack wrapper is a new concrete
  `VerticalSlideStack`; vertical child slides no longer allocate an unused
  `VerticalSlidesContext`. Rendered output is byte-identical.
- Page rendering is now thread-safe: `generatePage` holds a per-`KSlides`
  `renderLock`, so the concurrent renders a Ktor server performs can no longer
  interleave the shared per-render state (slide counter, reconstructed vertical
  stacks, iframe counters). Output is unchanged.
- Detekt now **fails the build on findings by default** (was non-fatal). Pass
  `-Pdetekt.ignoreFailures=true` to downgrade to report-only while iterating.
- `include()` now fails loudly on authoring errors (a missing begin/end token,
  a malformed `linePattern`, a bad token) instead of silently rendering a blank
  slide; only genuine I/O failures (missing file, unreachable URL) recover to
  `""` with a logged warning.
- `KSlidesConfig.letsPlotJsVersion` default is `4.10.1`, matching the Lets-Plot
  JS runtime the `letsPlot{}` DSL loads.
- Deduplicated the horizontal/vertical slide renderers into shared
  `renderMarkdownSlide` / `renderDslSlide` / `renderHtmlSlide` helpers; the
  `appModule` Ktor lambda was decomposed into `installPlugins` plus per-route
  functions. Output byte-identical.
- Published JARs are now reproducible (stable file order, zeroed timestamps) and
  no longer bundle ~5 MB of unused reveal.js demo media (`assets/video.mp4`,
  `beeping.*`).
- Centralized the Gradle wrapper version and JVM toolchain version in
  `gradle/libs.versions.toml` (new `gradle-wrapper` / `jvm` keys), read by the
  convention plugin and the `Makefile`'s `upgrade-wrapper` target.
- Bumped Kotlin to `2.4.0`, the Gradle wrapper to `9.6.1`, Ktor to `3.5.1`,
  Lets-Plot Kotlin to `4.15.0`, kotlin-css to `2026.7.0`, Detekt to
  `2.0.0-alpha.5`, logback to `1.5.37`, common-utils to `2.9.3`, srcref to
  `2.1.1`, and maven-publish to `0.37.0`.

### Deprecated

- `CodeSnippetConfig.lineOffSet` — use `lineOffset` (`@Deprecated` with
  `ReplaceWith`).
- The `letsPlot(iframeConfig = …)` overload — use the `configBlock` overload.

### Fixed

- The Google Analytics loader hardcoded the maintainer's property id
  (`?id=G-Z6YBNZS12K`) while only `gtag('config', …)` used the configured
  `gaPropertyId`; the loader now uses the consumer's id.
- `hidden` and `uncounted` both wrote `data-visibility`, so `uncounted`
  overwrote `hidden`; `hidden` now wins.
- `include()` compiled begin/end tokens as raw regex, so metacharacter tokens
  (`items[0]`, `foo(x)`) threw or mismatched; tokens are now matched literally.
- Single-level `mkdir()` no-op'd for nested output paths; switched to `mkdirs()`
  with a logged failure.
- `fromTo` threw an opaque `subList` exception when the begin token occurred
  after the end token; it now fails with a clear message naming both tokens.
- `toIntList` threw inconsistent exceptions on malformed ranges; unified on
  `IllegalArgumentException("Invalid line range: …")`.
- `diagram()` / `playground()` silently emitted empty embeds on blank source;
  they now warn and skip.
- `letsPlot{}` validates its `dimensions` (`require(width > 0 && height > 0)`),
  wraps render failures with the filename and resolved JS version, and warns
  when a dev/SNAPSHOT version resolves to a `127.0.0.1` script URL that would
  not load off the build machine.
- `generatePage`'s `<pre>`/`<code>` line merge could strip whitespace from an
  unrelated later `<code>`; the flag is now scoped to the adjacent line.
- Missing-`content{}` validation messages now name the offending slide by id.
- The lazily-created Ktor `HttpClient` was never closed in filesystem mode
  (leaked engine threads); `KSlides.close()` now releases it.
- `Page.kt`'s markdown-section attribute pass iterated `0..nodeList.length`
  (inclusive); converted to `for (i in 0..<nodeList.length)`.

### Build / tooling

- New `Makefile` targets for the docs site dependencies: `check-site`,
  `upgrade-site`, and a renamed `clean-site` that the `site` target depends on;
  all run under `env -u VIRTUAL_ENV`. `default` is now the `help` target; site
  paths factored into `WEBSITE_DIR` / `SITE_DIR` variables.
- Sharpened the stable-versions `dependencyUpdates` filter: a delimiter-anchored
  regex no longer misflags stable classifiers (`-jre`, `.Final`, `-macos`), and
  a pre-release candidate is rejected only when the current version is itself
  stable.
- Consolidated repeated build-script literals (`repoSlug` / `repoUrl` in the
  published-module plugin; an `examples` constant in the root build).

## [1.0.0] — 2026-04-29

First stable release. Ground-up modernization of the build, the
chart-embedding integration, and the test/CI story
([#32](https://github.com/kslides/kslides/pull/32)).

### Added

- `kslides-letsplot` module: new `letsPlot { ... }` DSL that embeds
  [Lets-Plot](https://lets-plot.org/kotlin/) figures via iframe,
  backed by `org.jetbrains.lets-plot:lets-plot-kotlin-jvm:4.13.0`.
- `KSlidesConfig.letsPlotJsVersion` (default `"4.9.0"`) controls the
  Lets-Plot JS runtime CDN version without requiring a library
  release.
- `LetsPlotIframeConfig` with the same three-level cascade
  (global → presentation → per-call) that `PlotlyIframeConfig` had.
- GitHub Actions CI workflow (`.github/workflows/ci.yml`) runs
  `./gradlew build` on every pull request and every push to `master`,
  with Gradle build/dependency caching and test-report uploads on
  failure.
- `buildSrc/` precompiled-script convention plugins
  (`kslides.kotlin-module`, `kslides.published-module`) centralize
  Kotlin/Dokka/Kotlinter/publishing config.
- Dokka 2.x HTML API documentation.
- `kslides-core` test coverage: `ConfigsTest`, `OutputConfigTest`,
  `CssValueTest`, `DiagramOutputTypeTest`, `EnumsTest`,
  `UtilFunctionsTest`, `ConfigPropertyTest`, `RecordIframeContentTest`.
- `kslides-letsplot` test suite: `LetsPlotTest` (renderer unit tests)
  and `LetsPlotDslTest` (full DSL → filesystem integration).
- Zensical-based documentation site under `website/kslides/` with
  dark mode as the default and curated navigation. Code examples
  live in `kslides-core/src/test/kotlin/website/` and are pulled
  into the markdown via `pymdownx.snippets` so the docs and the
  compilable sources stay in sync
  ([#33](https://github.com/kslides/kslides/pull/33)).
- `.github/workflows/docs.yml` — GitHub Actions docs workflow that
  generates Dokka HTML, runs the Zensical build, and publishes both
  the site and `api-docs/` to GitHub Pages.
- `Makefile`: `clean-docs`, `kdocs`, `site`, `serve` targets for the
  documentation site.
- `.gitignore` entries for Python and Zensical output.
- Example slides published to GitHub Pages
  ([#35](https://github.com/kslides/kslides/pull/35)).

### Changed

- **BREAKING**: `plotly { ... }` replaced by `letsPlot { ... }`.
  Existing presentations calling `plotly { ... }`, using
  `PlotlyIframeConfig`, `plotlyIframeConfig { }`, or importing
  `com.kslides.config.PlotlyIframeConfig` must migrate to the
  Lets-Plot equivalents. Lets-Plot uses algebraic plot composition
  (`letsPlot(data) + geomPoint { ... }`) rather than plotly-kt's
  lambda-receiver DSL, and has no 3D geoms — presentations using
  `"type": "surface"` / `"scatter3d"` need 2D replacements (e.g.
  `geomTile`, `geomRaster`).
- **BREAKING**: `kslides-plotly` Gradle module renamed to
  `kslides-letsplot`. Update consumer dependencies accordingly.
- **BREAKING**: `DslSlide.plotlyFilename()`,
  `DslSlide.globalPlotlyConfig`, `DslSlide.presentationPlotlyConfig`,
  and `OutputConfig.plotlyPath` renamed to the `letsPlot`-prefixed
  equivalents. `OutputConfig.letsPlotDir` defaults to `letsPlot` and
  the filesystem output directory is now `docs/letsPlot/`.
- **BREAKING**: Maven coordinates change from `com.github.kslides:*`
  (JitPack) to `com.kslides:*` (Maven Central). Publishing migrated
  to the
  [vanniktech maven-publish](https://github.com/vanniktech/gradle-maven-publish-plugin)
  plugin.
- `@KSlidesDslMarker` applied to the DSL receiver *types* rather
  than to function declarations (a no-op per
  [KT-81567](https://youtrack.jetbrains.com/issue/KT-81567)). Scope
  isolation now actually applies inside slide-content and config
  blocks. `VerticalSlidesContext` intentionally left unmarked so
  that `verticalSlides { markdownSlide { ... } }` etc. still resolve.
- `kslidesTest { ... }` changed from `internal` to `public`.
- Test source tree moved under package directories
  (`kslides-core/src/test/kotlin/com/kslides/`).
- `UtilsTest` and `PresentationTest` converted to
  `StringSpec() { init { ... } }` style.
- Build scripts migrated from Groovy DSL to Kotlin DSL
  (`*.gradle.kts`). Gradle wrapper bumped to 9.5.0.
- Kotlin bumped to 2.3.x; Ktor to 3.4.x; Kotest to 6.x.
- `kotlin-css` bumped to `2026.4.14`.
- `kslides-core` promotes the `srcref` dependency from
  `implementation` to `api`.
- README, `llms.txt`, and `CLAUDE.md` rewritten.

### Removed

- **BREAKING**: `kslides-plotly` module, `Plotly.kt`, `PlotlyDsl.kt`,
  `PlotlyIframeConfig`, `plotlyIframeConfig { ... }`,
  `plotlyFilename()`, and the `plotlykt-core` dependency.
- Redundant `@HtmlTagMarker` annotations on top-level helpers in
  `KSlidesDsl.kt`.
- Commented-out `KSlidesConfig.plotlyUrl` field.
- Legacy CI configs (`.travis.yml`, `jitpack.yml`).
- Stale `docs/plotly/` generated output; replaced by `docs/letsPlot/`.
- Duplicate Makefile targets.
- Unused plugin entries from `gradle/libs.versions.toml`
  (`dokka`, `kotlin-jvm`, `maven-publish`, and the `pambrose-*`
  convention plugins) — these are applied via `buildSrc` precompiled
  scripts and don't need version-catalog entries.

### Fixed

- `ConcurrentModificationException` during filesystem rendering that
  surfaced when an internal DSL qualifier resolved to the wrong
  `markdownSlide` overload and appended to the top-level `slides`
  list while it was being iterated.
- `PresentationConfig.assignDefaults` now initializes `topRightTitle`
  (it was overwriting `topLeftTitle`), so reads of `topRightTitle`
  no longer throw.
- `kslidesTest { }` now replays the user-supplied `output { }` block
  before forcing `enableFileSystem` / `enableHttp` to false, so user
  settings such as `outputDir` are preserved in tests.
- `include()` validates `"../"` before `runCatching`, so the
  documented `IllegalArgumentException` actually propagates instead
  of being silently demoted to an empty string.
- `KSlides` iframe / Kroki content maps switched to
  `ConcurrentHashMap` so Ktor handler reads are safe alongside
  DSL-time writes.

## [0.24.0] — 2024-12-11

### Changed

- Converted several `implementation`-scoped dependencies to `api`
  so downstream consumers get transitive access to types they
  already compile against.
- Updated shipped jars (reveal.js, supporting libs).

## [0.23.0] — 2024-12-11

### Changed

- Dependency jar updates.

## [0.22.0] — 2024-06-14

### Changed

- Release cut from a new `0.22.0` branch.
- Jar updates.

## [0.21.0] — 2023-11-01

### Changed

- Version bump; carries forward the accumulated post-0.20.1 work.

## [0.20.1] — 2023-10-30

### Added

- Picked up miscellaneous uncommitted fixes and release version
  alignment.

## [0.19.0] — 2023-05-23

### Changed

- Updated to reveal.js 4.5.0 ([#26](https://github.com/kslides/kslides/pull/26)).

## [0.18.2] — 2023-05-16

### Changed

- Jar updates.

## [0.18.1] — 2023-04-10

### Changed

- Updated the `srcref` jar.

## [0.18.0] — 2023-04-10

### Changed

- Updated to Kotlin 1.8.20.

## [0.17.0] — 2022-12-31

### Changed

- Upgraded to Kotlin 1.8.0 ([#25](https://github.com/kslides/kslides/pull/25)).

### Fixed

- GitHub language-type detection.

## [0.16.0] — 2022-12-03

### Changed

- Refreshed demo slides and embedded reveal.js static content.

## [0.15.3] — 2022-12-03

### Changed

- Release-maintenance bump ([#22](https://github.com/kslides/kslides/pull/22)).

## [0.15.2] — 2022-10-17

### Changed

- Jar updates.

## [0.15.1] — 2022-10-02

### Changed

- Reverted the plotly-kt jar to a previously known-good version.

## [0.15.0] — 2022-10-02

### Changed

- Version bump and demo-content refresh.

## [0.14.1] — 2022-09-19

### Changed

- **BREAKING**: `diagram.content` renamed to `diagram.source`.
- Refreshed demo content.

## [0.14.0] — 2022-09-18

### Changed

- Release cut ([#20](https://github.com/kslides/kslides/pull/20)).

## [0.13.3] — 2022-09-10

### Changed

- Release-maintenance bump ([#19](https://github.com/kslides/kslides/pull/19)).

## [0.13.2] — 2022-08-30

### Added

- `topLeftSvgClass`, `topLeftSvgStyle`, `topRightSvgClass`,
  `topRightSvgStyle` attributes for the corner-link SVGs
  ([#18](https://github.com/kslides/kslides/pull/18)).

## [0.13.1] — 2022-08-30

### Changed

- Release bump ([#17](https://github.com/kslides/kslides/pull/17)).

## [0.13.0] — 2022-08-30

### Changed

- Release cut ([#15](https://github.com/kslides/kslides/pull/15)).

## [0.12.2] — 2022-08-10

### Fixed

- ktlint issue.

## [0.12.1] — 2022-08-10

### Fixed

- Mermaid rendering: stripped leading/trailing newlines, which
  the Mermaid parser was rejecting.

## [0.12.0] — 2022-08-09

### Changed

- Split Plotly integration out into its own `kslides-plotly` library
  so it could be depended on independently
  ([#14](https://github.com/kslides/kslides/pull/14)).

## [0.11.0] — 2022-07-16

### Changed

- Version bump.

## [0.10.7] — 2022-07-16

### Fixed

- Version-metadata fix; tuned JitPack build args
  ([#11](https://github.com/kslides/kslides/pull/11)).

## [0.10.6] — 2022-06-11

### Fixed

- "peer not authenticated" TLS failure
  ([#10](https://github.com/kslides/kslides/pull/10)).

## [0.10.5] — 2022-06-11

### Changed

- Upgraded to Kotlin 1.7.0.

## [0.10.4] — 2022-06-05

### Fixed

- TLS protocol configuration adjustments
  ([#9](https://github.com/kslides/kslides/pull/9)).

## [0.10.3] — 2022-05-25

### Added

- `favicon.ico`.

## [0.10.2] — 2022-05-25

### Added

- GitHub source-link buttons on slide definitions via the `srcref`
  utility.

### Changed

- Upgraded `srcref`.
- README example-link cleanup.

## [0.10.1] — 2022-05-19

### Added

- Optional CSS for Kotlin Playground slides.
- `cssSrc` property on several enums.
- `id` applied to plotly slides in the demo.

### Fixed

- Theme path issue in the demo.

## [0.10.0] — 2022-05-18

### Added

- Plotly integration (`plotly { ... }` DSL)
  ([#8](https://github.com/kslides/kslides/pull/8)).
  _(Removed in 1.0.0 in favor of Lets-Plot.)_

## [0.9.0] — 2022-05-14

### Changed

- Refreshed example slides.

## [0.8.13] — 2022-05-14

### Changed

- README cleanup ([#7](https://github.com/kslides/kslides/pull/7)).

## [0.8.12] — 2022-05-11

### Fixed

- reveal.js content path under HTTP mode.

## [0.8.11] — 2022-05-10

### Changed

- `codeSnippet()` converted to a lambda-with-config shape.
- Cleaned up CSS handling.

### Fixed

- CSS ordering issue.

## [0.8.10] — 2022-05-07

### Added

- `target` attribute for top-corner links.

## [0.8.9] — 2022-05-07

### Changed

- Demo-content updates.

## [0.8.8] — 2022-05-06

### Fixed

- CopyCode plugin buttons not wiring up correctly.

## [0.8.7] — 2022-05-05

### Fixed

- `codeSnippet()` line-pattern handling.

## [0.8.6] — 2022-05-05

### Changed

- Combined `includeFile()` and `includeUrl()` into a single
  `include()` function that dispatches on URL shape.

## [0.8.5] — 2022-05-05

### Fixed

- Kotlin compiler receiver workaround
  ([#6](https://github.com/kslides/kslides/pull/6)).

## [0.8.4] — 2022-05-05

### Fixed

- Kotlin compiler compatibility issue.

## [0.8.3] — 2022-05-04

### Added

- Kotlin Playground slide support
  ([#5](https://github.com/kslides/kslides/pull/5)).

## [0.8.2] — 2022-05-02

### Added

- `codeSnippet()` DSL for syntax-highlighted code blocks.

### Changed

- README image refresh.

## [0.8.1] — 2022-05-02

### Added

- `slideConfig { }` block inside `verticalSlides { }`.

## [0.8.0] — 2022-05-01

### Added

- `topLeft*` and `topRight*` corner-link options.
- Layouts demo presentation.
- `include()` support inside `dslSlide { }` blocks.

### Changed

- Renamed `custom.css` to `slides.css`.
- CSS cleanup across the demo.

## [0.7.8] — 2022-04-29

### Added

- `linkHref()` helper.

## [0.7.7] — 2022-04-26

### Fixed

- Incorrect token-match regression (second pass).

## [0.7.6] — 2022-04-26

### Fixed

- Incorrect token-match in `include(beginToken, endToken)`.

## [0.7.5] — 2022-04-26

### Added

- HTML list helper functions.

### Changed

- Cleaner file sub-range handling in `include()`.

## [0.7.4] — 2022-04-19

### Changed

- Maintenance version bump.

## [0.7.3] — 2022-04-11

### Changed

- Renamed the `@DslMarker` annotation.
- Removed the global `KSlides` value.

## [0.7.2] — 2022-04-07

### Added

- Global CSS value support.

## [0.7.1] — 2022-04-07

### Changed

- Group ID changed to `com.github.kslides` (now `com.kslides` as of
  1.0.0).

### Fixed

- Test break.

## [0.7.0] — 2022-04-05

### Changed

- **BREAKING**: Repository moved to the `kslides` GitHub organization.

## [0.6.8] — 2022-04-05

### Added

- `slideSource()` for horizontal slide context.
- `NavigationMode` support.

### Fixed

- Intro-slide rendering; GitHub-URL generation.

## [0.6.7] — 2022-04-03

### Added

- `notes()` for DslSlides.
- Fragment support (multi-step iterations).
- `trimIndent` option on `includeFile()` / `includeURL()`.
- `lineNumbers()` helper.

### Changed

- Moved `include*` helpers to top level.
- README refresh.

## [0.6.6] — 2022-03-29

### Added

- `PORT` environment-variable support for Heroku.
- `includeUrl()` example.

## [0.6.5] — 2022-03-29

### Added

- netlify.toml and docs for static-content deployment
  ([#4](https://github.com/kslides/kslides/pull/4)).

### Fixed

- Unformatted `index.html` issue.
- Script-loading issue.
- Lint violations.

### Changed

- Converted some `println` calls to structured logging.

## [0.6.4] — 2022-03-21

### Changed

- Config-object structure reworked.

## [0.6.3] — 2022-03-18

### Fixed

- Enum `.toLower()` serialization issue.

## [0.6.2] — 2022-03-18

### Changed

- Cleaner `trimIndent` handling for markdown slides.

## [0.6.1] — 2022-03-18

### Changed

- Moved `title`, `theme`, and `highlight` into the presentation
  config.

## [0.6.0] — 2022-03-18

### Added

- Kotlin Playground slide support (first pass)
  ([#3](https://github.com/kslides/kslides/pull/3)).
- Menu-config options.

### Changed

- Consolidated and capitalized enum definitions.
- `markdownSlide` content now auto-`trimIndent`ed.

## [0.5.2] — 2022-03-13

### Added

- Multi-depth output path support.

## [0.5.1] — 2022-03-13

### Added

- `id` on CSS files.

### Fixed

- `maven-publish` configuration.

## [0.4.0] — 2022-03-13

### Added

- `trimIndentWithInclude()`.
- Copy-button for code snippets.

### Changed

- Reorganized package structure.
- CSS cleanup.

## [0.3.0] — 2022-03-10

### Changed

- **BREAKING**: `htmlSlide` content takes a lambda returning a
  string rather than a plain string.

## [0.2.0] — 2022-03-10

### Changed

- Upgraded to Ktor 2.0.
- Indented presentation-config options.
- Added `ConfigOptions.kt`.

## [0.1.0] — 2021-02-15

### Added

- Initial release. Core DSL: `kslides { presentation { markdownSlide
  { } / htmlSlide { } / dslSlide { } } }` with reveal.js rendering,
  filesystem and Ktor-server output modes, and configurable
  per-slide / per-presentation overrides.

[Unreleased]: https://github.com/kslides/kslides/compare/1.6.1...develop
[1.6.1]: https://github.com/kslides/kslides/releases/tag/1.6.1
[1.6.0]: https://github.com/kslides/kslides/releases/tag/1.6.0
[1.5.2]: https://github.com/kslides/kslides/releases/tag/1.5.2
[1.5.1]: https://github.com/kslides/kslides/releases/tag/1.5.1
[1.5.0]: https://github.com/kslides/kslides/releases/tag/1.5.0
[1.4.0]: https://github.com/kslides/kslides/releases/tag/1.4.0
[1.3.0]: https://github.com/kslides/kslides/releases/tag/1.3.0
[1.2.0]: https://github.com/kslides/kslides/releases/tag/1.2.0
[1.1.1]: https://github.com/kslides/kslides/releases/tag/1.1.1
[1.1.0]: https://github.com/kslides/kslides/releases/tag/1.1.0
[1.0.0]: https://github.com/kslides/kslides/releases/tag/1.0.0
[0.24.0]: https://github.com/kslides/kslides/releases/tag/0.24.0
[0.23.0]: https://github.com/kslides/kslides/releases/tag/0.23.0
[0.22.0]: https://github.com/kslides/kslides/releases/tag/0.22.0
[0.21.0]: https://github.com/kslides/kslides/releases/tag/0.21.0
[0.20.1]: https://github.com/kslides/kslides/releases/tag/0.20.1
[0.19.0]: https://github.com/kslides/kslides/releases/tag/0.19.0
[0.18.2]: https://github.com/kslides/kslides/releases/tag/0.18.2
[0.18.1]: https://github.com/kslides/kslides/releases/tag/0.18.1
[0.18.0]: https://github.com/kslides/kslides/releases/tag/0.18.0
[0.17.0]: https://github.com/kslides/kslides/releases/tag/0.17.0
[0.16.0]: https://github.com/kslides/kslides/releases/tag/0.16.0
[0.15.3]: https://github.com/kslides/kslides/releases/tag/0.15.3
[0.15.2]: https://github.com/kslides/kslides/releases/tag/0.15.2
[0.15.1]: https://github.com/kslides/kslides/releases/tag/0.15.1
[0.15.0]: https://github.com/kslides/kslides/releases/tag/0.15.0
[0.14.1]: https://github.com/kslides/kslides/releases/tag/0.14.1
[0.14.0]: https://github.com/kslides/kslides/releases/tag/0.14.0
[0.13.3]: https://github.com/kslides/kslides/releases/tag/0.13.3
[0.13.2]: https://github.com/kslides/kslides/releases/tag/0.13.2
[0.13.1]: https://github.com/kslides/kslides/releases/tag/0.13.1
[0.13.0]: https://github.com/kslides/kslides/releases/tag/0.13.0
[0.12.2]: https://github.com/kslides/kslides/releases/tag/0.12.2
[0.12.1]: https://github.com/kslides/kslides/releases/tag/0.12.1
[0.12.0]: https://github.com/kslides/kslides/releases/tag/0.12.0
[0.11.0]: https://github.com/kslides/kslides/releases/tag/0.11.0
[0.10.7]: https://github.com/kslides/kslides/releases/tag/0.10.7
[0.10.6]: https://github.com/kslides/kslides/releases/tag/0.10.6
[0.10.5]: https://github.com/kslides/kslides/releases/tag/0.10.5
[0.10.4]: https://github.com/kslides/kslides/releases/tag/0.10.4
[0.10.3]: https://github.com/kslides/kslides/releases/tag/0.10.3
[0.10.2]: https://github.com/kslides/kslides/releases/tag/0.10.2
[0.10.1]: https://github.com/kslides/kslides/releases/tag/0.10.1
[0.10.0]: https://github.com/kslides/kslides/releases/tag/0.10.0
[0.9.0]: https://github.com/kslides/kslides/releases/tag/0.9.0
[0.8.13]: https://github.com/kslides/kslides/releases/tag/0.8.13
[0.8.12]: https://github.com/kslides/kslides/releases/tag/0.8.12
[0.8.11]: https://github.com/kslides/kslides/releases/tag/0.8.11
[0.8.10]: https://github.com/kslides/kslides/releases/tag/0.8.10
[0.8.9]: https://github.com/kslides/kslides/releases/tag/0.8.9
[0.8.8]: https://github.com/kslides/kslides/releases/tag/0.8.8
[0.8.7]: https://github.com/kslides/kslides/releases/tag/0.8.7
[0.8.6]: https://github.com/kslides/kslides/releases/tag/0.8.6
[0.8.5]: https://github.com/kslides/kslides/releases/tag/0.8.5
[0.8.4]: https://github.com/kslides/kslides/releases/tag/0.8.4
[0.8.3]: https://github.com/kslides/kslides/releases/tag/0.8.3
[0.8.2]: https://github.com/kslides/kslides/releases/tag/0.8.2
[0.8.1]: https://github.com/kslides/kslides/releases/tag/0.8.1
[0.8.0]: https://github.com/kslides/kslides/releases/tag/0.8.0
[0.7.8]: https://github.com/kslides/kslides/releases/tag/0.7.8
[0.7.7]: https://github.com/kslides/kslides/releases/tag/0.7.7
[0.7.6]: https://github.com/kslides/kslides/releases/tag/0.7.6
[0.7.5]: https://github.com/kslides/kslides/releases/tag/0.7.5
[0.7.4]: https://github.com/kslides/kslides/releases/tag/0.7.4
[0.7.3]: https://github.com/kslides/kslides/releases/tag/0.7.3
[0.7.2]: https://github.com/kslides/kslides/releases/tag/0.7.2
[0.7.1]: https://github.com/kslides/kslides/releases/tag/0.7.1
[0.7.0]: https://github.com/kslides/kslides/releases/tag/0.7.0
[0.6.8]: https://github.com/kslides/kslides/releases/tag/0.6.8
[0.6.7]: https://github.com/kslides/kslides/releases/tag/0.6.7
[0.6.6]: https://github.com/kslides/kslides/releases/tag/0.6.6
[0.6.5]: https://github.com/kslides/kslides/releases/tag/0.6.5
[0.6.4]: https://github.com/kslides/kslides/releases/tag/0.6.4
[0.6.3]: https://github.com/kslides/kslides/releases/tag/0.6.3
[0.6.2]: https://github.com/kslides/kslides/releases/tag/0.6.2
[0.6.1]: https://github.com/kslides/kslides/releases/tag/0.6.1
[0.6.0]: https://github.com/kslides/kslides/releases/tag/0.6.0
[0.5.2]: https://github.com/kslides/kslides/releases/tag/0.5.2
[0.5.1]: https://github.com/kslides/kslides/releases/tag/0.5.1
[0.4.0]: https://github.com/kslides/kslides/releases/tag/0.4.0
[0.3.0]: https://github.com/kslides/kslides/releases/tag/0.3.0
[0.2.0]: https://github.com/kslides/kslides/releases/tag/0.2.0
[0.1.0]: https://github.com/kslides/kslides/releases/tag/0.1.0
