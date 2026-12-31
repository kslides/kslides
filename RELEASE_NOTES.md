# Release Notes

This document collects narrative release notes for each published
kslides version. See [CHANGELOG.md](CHANGELOG.md) for the
structured, category-grouped log.

---

## 1.6.1 — 2026-12-31

A maintenance release. kslides' behavior and API are the same as 1.6.0's, so
upgrading is a version bump, and there is no hurry to do it. As with 1.6.0,
your project needs Kotlin 2.4 or newer.

### Dependencies

The published modules move to srcref 2.5.1 and common-utils 6.2.0. srcref is an
`api` dependency, so its new version reaches your compile classpath, but its
library code hasn't changed since 2.5.0. common-utils is used internally and
only changes at runtime. Every other library kslides brings is at the version
1.6.0 had.

### Under the hood

Before each release, and every Monday, a new `make advisories` checks the
libraries kslides ships against GitHub's advisory database and the security
advisories each library's own project has published, which the database can
lack.

The rest hardens the release process that 1.6.0 introduced. `make release` now
tags the commit before it publishes, so finishing a release that stopped partway
can't pick up work merged since, and it checks again, just before publishing,
that `master` can move to the release. New tests run the release targets in a
throwaway repository. On the docs site, a page's view-source button now opens
the text that page was built from.

---

## 1.6.0 — 2026-12-27

kslides' behavior is unchanged, so upgrading is a version bump, as long as
your project is on Kotlin 2.4 or newer. That requirement is new, and it is why
this is 1.6.0 rather than 1.5.3.

### A skill for your coding agent

If a coding agent, such as Claude Code or Codex, writes your slides, it can now
install a kslides skill:

```text
/plugin install kslides --marketplace kslides/kslides
```

The skill tells the agent how to set up a project, which slide type fits what,
how to configure and style a deck, how to write, serve, present, and export it,
and why a build fails or a slide renders wrong. It also carries the rules
agents tend to miss, such as escaping `<` in an `htmlSlide` and keeping
`include()` inside its slide block. Its Kotlin examples come from the docs,
which the kslides build compiles, so they are ones that work.
[Using a coding agent](https://www.kslides.com/coding-agents/) explains how to
install it, how to use it with other coding agents, and gives a block of rules
to paste into your presentation repository's `AGENTS.md`. `llms.txt` is now
published at [www.kslides.com/llms.txt](https://www.kslides.com/llms.txt) as
well.

The Lets-Plot page's example also works now: it imported `letsPlot { }` from
the wrong package and assigned a property the block doesn't have.

### Kotlin 2.5

kslides is now built with Kotlin 2.5.0, so it brings kotlin-stdlib 2.5.0 onto
your classpath. A Kotlin compiler can read libraries built up to one minor
version ahead of it, so a project on Kotlin 2.4 still compiles against kslides
1.6.0; one on Kotlin 2.3 or older needs to upgrade first.

### Dependencies

The published modules move to kotlin-css 2026.12.5, srcref 2.5.0, Ktor 3.6.3,
kotlinx.serialization 1.13.0 and common-utils 6.1.0. kotlin-css, srcref and
Ktor's HTML builder are `api` dependencies, so their newer versions reach your
compile classpath; the rest are used internally and only change at runtime.
kotlinx.html, kotlin-logging and Lets-Plot Kotlin are unchanged.

`kslides-export` moves to Playwright 1.66.1. Each Playwright release pins its
own browser builds, so the first `exportPdf()` after upgrading downloads a new
Chromium (once; it is cached per user after that). If your CI image bakes in
Chromium, rerun its install step.

### The docs have a new home

The documentation site now lives at [kslides.com](https://kslides.com). Links
to the old `kslides.github.io/kslides` pages redirect to the same page there,
so bookmarks keep working.

### Under the hood

Releases now go through `make release`, which first runs `make release-check`:
it refuses to publish unless the checkout is a clean, CI-green `develop`, the
changelogs and every versioned snippet agree on the new version, and nothing is
on Maven Central yet. It then lists the commits since the last release for you
to confirm, and only then does it test, build, ask, publish, and tag. Pull
requests now go to `develop`, while `master` holds the last release, and the
docs site is published from it. The
Maven Central credentials come from the macOS keychain instead of
`~/.gradle/gradle.properties`, a new `make docker-scan` lists the known CVEs in
the example app's dependencies, and the build is on Gradle 9.9.4 and the docs
site on Zensical 0.1.8.

---

## 1.5.2 — 2026-11-10

A maintenance release. kslides' behavior is unchanged, so upgrading is a
version bump.

### Dependencies

The published modules move to kotlin-css 2026.11.1, srcref 2.4.0, Ktor 3.6.1,
kotlinx.serialization 1.12.0, common-utils 5.2.0 and kotlin-logging 8.0.7.
kotlin-css, srcref and Ktor's HTML builder are `api` dependencies, so their
newer versions reach your compile classpath; the rest are used internally and
only change at runtime. Kotlin 2.4.21, kotlinx.html and Lets-Plot Kotlin are
unchanged.

`kslides-export` moves to Playwright 1.64.0. Each Playwright release pins its
own browser builds, so the first `exportPdf()` after upgrading downloads a new
Chromium (once; it is cached per user after that). If your CI image bakes in
Chromium, rerun its install step.

### Under the hood

Dependabot now watches the Gradle version catalog too, alongside the action
pins and the docs site's lockfile, with the same weekly grouped PRs and 7-day
cooldown. A new `make slides` target regenerates the example decks under
`docs/` and exits, where running the example app writes the same files and then
keeps serving them over HTTP; it checks for the local Kroki server before
deleting anything. The build is on Gradle 9.9.1, and the docs site on Zensical
0.1.1, with a Context7 chat assistant on every page. The repository's Heroku
deployment files and `stage` task are gone. The library never depended on them,
and the `PORT` override still works on any host that sets it.

---

## 1.5.1 — 2026-10-13

A maintenance release. kslides' own code is unchanged apart from KDoc, so
upgrading is a version bump.

### `fontSize` scales your code, too

The one thing worth knowing came out of documentation, not code. `fontSize` and
`codeFontSize` multiply. `fontSize` renders as an inline `font-size` on the
slide's `<section>`, and code blocks sit inside that section, so an `em` code
size resolves against the already-scaled section rather than the theme base:

```kotlin
slideConfig {
  fontSize = "0.65em"
  codeFontSize = "0.60em"   // code renders at 0.60 × 0.65 of the theme base
}
```

Shrinking a dense slide with `fontSize` therefore shrinks its code as well, even
with no `codeFontSize` set, because reveal.js's own `0.55em` default compounds
the same way. Setting `codeFontSize = "0.55em"` to "restore the default" does
nothing. To size code independently of `fontSize`, use an absolute unit:
`codeFontSize = "23px"` matches reveal.js's default on a 42px theme and still
scales with the deck, since reveal.js zooms the whole canvas with a transform.
The [Styling](https://kslides.github.io/kslides/styling/#fontsize-and-codefontsize-compound)
page has a worked table, and the KDoc on both properties says the same.

### Dependencies

The published modules move to Ktor 3.6.0, kotlin-css 2026.10.0, srcref 2.3.0
and common-utils 5.1.1, built with Kotlin 2.4.21. Ktor, kotlin-css and srcref
are `api` dependencies, so a project that declares an older Ktor will have it
resolved up to 3.6.0.

`kslides-export` moves to Playwright 1.63.0. Each Playwright release pins its
own browser builds, so the first `exportPdf()` after upgrading downloads a new
Chromium (once; it is cached per user after that). If your CI image bakes in
Chromium, rerun its install step.

### Under the hood

The rest is project infrastructure. The GitHub Actions workflows now pin every
action to a commit SHA, run with least-privilege permissions, and are audited by
[zizmor](https://docs.zizmor.sh) on every PR. Dependabot keeps those pins and
the docs site's Python lockfile current, and a weekly job prunes workflow runs
older than 30 days. The build is on Gradle 9.8.1, and `make versions` now prints
a single merged list of what is out of date, with `make versions-all` for the
full report.

---

## 1.5.0 — 2026-08-09

One theme: text you write reaches the browser as you wrote it.

Generated pages pass through an XML parser on their way into the DOM, and that
parser is stricter than HTML. An ampersand in "Tom & Jerry", an em dash in an
included file, an `&nbsp;`, a `]]>`, or a bare `<` in Markdown would abort the
render — and because rendering is a single pass, one character in one slide took
down *every* deck in the build, with an error citing a line and column in a
document you never see.

That is fixed from both directions: most page text no longer meets the parser at
all, and what still does gets repaired where it can be and diagnosed where it
cannot.

### `List<String>` in a Markdown slide

The headline case, because it is the likeliest thing to write in a Kotlin deck:

```kotlin
markdownSlide { content { "val x: List<String> = listOf()" } }
```

That used to kill the build, and fencing it as code did not help. Markdown
content is now emitted as a text node, which skips the parse entirely, so it
reaches reveal.js exactly as typed. Script and style bodies moved the same way.

Two knock-on improvements. `slideBackground()` can go anywhere in the content —
it was previously ignored unless appended to a line of body text, because
serialization re-indented the comment into a code block. And `&nbsp;` / `&mdash;`
written in Markdown now arrive as written for the browser to decode, rather than
being decoded at build time.

### Ampersands, everywhere

`css {}`, `customTheme`'s `customProperty`, the corner SVGs, author strings
interpolated into `Reveal.initialize`, `htmlSlide` bodies, and `rawHtml()` all
used to abort on a bare `&` or on a name only HTML declares. They are repaired
now, by treatment appropriate to where the text lands: in element content a
named entity becomes the character it names, while in `<script>`/`<style>` — where
HTML decodes nothing and a decoded `&&` would rewrite your JavaScript — it is
escaped instead, which serialization undoes on the way out. A `]]>` run, which
XML also forbids, is repaired the same way.

`include()` was part of the same problem: it escaped its content with HTML4
entity names, so a single em dash in an included file became `&mdash;` — undefined
in XML — and aborted the whole render.

### Escaping now follows the destination

Escaping is not a property of the file you include; it depends on where the text
lands, and only the sink knows. So `include()` has one overload per sink,
resolved by the block you call it from rather than by you remembering:

| Called inside | Escaping |
|---|---|
| `markdownSlide { content { } }` | off — reveal.js escapes its own output |
| `dslSlide { content { } }`, a `<code>` block | off — the tag escapes its own output |
| `htmlSlide { content { } }` | on — this content really is parsed as markup |

One caveat worth knowing: that resolution is lexical. If you factor a
`content{}` body out into a helper function, the call leaves the receiver and
reverts to the escaping form.

### When it does still fail

`htmlSlide` bodies, inline SVG and `rawHtml()` are still parsed as markup, and a
bare `<` there is genuinely unrepairable — telling a real tag from a stray one is
the judgement those sinks exist to avoid making. So the failure is diagnosed
instead:

```
Deck "talks/deck.html": htmlSlide content is not well-formed XML:
The element type "br" must be terminated by the matching end-tag "</br>".

  <p>one<br>two</p>
                 ^

This content is parsed as XML, so every tag must close — write '<br/>' rather
than '<br>'. If the '<' was not meant as a tag, escape it as '&lt;'.
```

It names the deck and the sink, quotes the line, and picks the advice that fits
the actual error — an unclosed tag is told to close, a stray `<` is told to
escape.

### Faster, as a side effect

Skipping the parse is not free to skip — it was costing real time on every
render. On byte-identical output, a 60-slide Markdown deck renders **41% faster**,
and **3.1× faster** when each slide carries an included code fence (6.7 ms → 2.1 ms).
HTTP mode re-renders per request under a global lock, so that is lock-held time.

### Also

The bundled example deck gained demonstrations of `slideConfig { fontSize }`,
`playgroundConfig { lineHeight }`, `backgroundInteractive`, `slideBackground()`,
`uncounted`, a favicon, and a stylesheet published at the output root — and its
two video-background slides now actually play, having been unmuted (and therefore
blocked by browser autoplay policy) since they were written.

---

## 1.4.0 — 2026-08-08

Mostly a path-resolution release. If every deck you publish sits at the output
root, this changes nothing for you — that output is byte-identical. If any deck
sits below it, this is the release where its assets stop 404'ing.

Upgrading is a recompile, not a drop-in: `CssFile` and `JsFile` gained an
`origin` parameter, and because they are data classes that moves their
constructor, `copy()`, and `componentN()` signatures. Your source does not
change — the parameter is defaulted — but anything built against 1.3.0 needs
rebuilding. That is why this is a minor bump rather than a patch.

### Decks below the output root now work

kslides emits a lot of URLs on your behalf: reveal.js assets, playground and
Lets-Plot and Kroki iframes, the favicon, corner-link images, the theme logo,
slide backgrounds. Each was built by whichever bit of code happened to need it,
and they disagreed about what "relative" meant. A deck at `talks/deck.html`
requested `talks/playground/slide-1-1.html` and got a 404 — an empty iframe, a
broken image, or an unstyled page reporting `Can't find variable: Reveal`.

They now go through one rule: a relative path resolves against the walk from the
page back to the output root, and a path you already anchored — absolute,
external, or a `data:` URI — is emitted as written. Filesystem output keeps the
link relative, so a site published under a path prefix still resolves; HTTP mode
addresses the routes absolutely, which is where they are registered.

Three anchoring cases were outright wrong and are fixed: `CssFile("/css/mine.css")`
emitted `revealjs//css/mine.css`, an uppercase `HTTPS://…` got a prefix pasted in
front of it, and a relative path merely *starting* with the letters `http` — say
`http-icons/gh.svg` — was mistaken for a URL and left alone.

**If you hand-compensated for any of this with a `../` on a nested deck, drop the
compensation.** A few things are still emitted verbatim, deliberately: corner
links and `logo(href = )` are navigation targets; image paths inside Markdown or
HTML slide content go to reveal.js unparsed; and `menuConfig { themesPath }` is
handed to the menu plugin, which resolves it itself.

### Sizing the code in a Playground slide

`playgroundConfig { fontSize = "20px" }` sizes the code in the editor and the
run-output pane together, cascading globally, per presentation, or per
`playground()` call like every other config value. Previously this meant
hand-writing CSS against Kotlin Playground's internal selectors.

Line spacing follows on its own, because CodeMirror's `line-height` is a unitless
ratio — a `lineHeight` companion property changes the ratio when you want tighter
or looser lines. Prefer absolute units: the Playground renders in its own iframe
document, so `em` resolves against that document's root font size, not the
surrounding slide's. `css { }` remains the escape hatch and still wins.

Worth knowing if you copied the old approach: rules written against
`.CodeMirror pre` never applied. The editor's own
`.CodeMirror pre.CodeMirror-line { line-height: inherit }` outranks them, so the
generated rules target `.CodeMirror` itself.

### A configurable favicon, and a way to turn it off

`presentationConfig { favicon = "images/icon.png" }` sets the browser tab icon,
and `favicon = ""` omits the `<link>` entirely. kslides ships no icon of its own,
so every page used to ask for a `favicon.ico` that may not exist, with no way to
point elsewhere or opt out. The `type` hint is now derived from the filename
rather than hardcoded to `image/x-icon`.

Pages also emit one favicon link instead of two — the `rel="shortcut icon"` that
accompanied it was an IE ≤10 alias that every browser since reads as plain
`icon`, making the pair the same link twice.

### Viewers can pinch-zoom

The viewport meta no longer sets `maximum-scale=1.0, user-scalable=no`. Blocking
zoom fails WCAG 2.1 SC 1.4.4, and it only ever bound on Android — iOS has ignored
the directive since iOS 10 — so the cost fell entirely on low-vision Android
viewers. reveal.js already scales slides to the viewport, so nothing needed zoom
disabled. This is a deliberate divergence from reveal.js' own template.

The two `apple-mobile-web-app-*` metas go with it: reveal.js 3-era carry-over that
upstream itself dropped, and inert without a web-app manifest kslides doesn't emit.

### Stylesheets and scripts of your own

`cssFiles += CssFile("css/site.css", origin = AssetOrigin.OUTPUT_ROOT)` publishes
a stylesheet or script alongside your decks rather than inside the reveal.js asset
directory, resolving from whatever depth the deck sits at. Previously the only way
out of the asset directory was a site-root-absolute `/…`, which breaks under a
path prefix. The default, `AssetOrigin.REVEAL_ASSETS`, is what every existing
entry already does.

### Malformed CSS lengths fail where you wrote them

`slideConfig`'s `fontSize` and `codeFontSize`, plus the new playground properties,
are interpolated verbatim into generated CSS. A value like `codeFontSize = "0.6em;}"`
used to close the rule early and break every rule after it, silently. It now
throws `IllegalArgumentException` naming the property. Valid lengths — including
`calc()`/`var()`/`clamp()` expressions and a blank "unset" — are unaffected.

### Also

The follow-along presenter no longer loses their role by clicking a link: the
injected client carries the presenter token across same-origin navigation, while
skipping external links so it cannot leak and `#` navigation because it never
reloads. A `.html` deck nested in a subdirectory creates its own parent directory
rather than depending on a directory deck declared earlier. And a multi-segment
`outputDir` such as `build/docs` no longer inflates the `../` walk.

---

## 1.3.0 — 2026-08-02

Three features, all aimed at what happens *after* a deck is written: getting it
to an audience, getting it into someone's inbox, and making it look like yours.
It also adds a third published module, `kslides-export`.

### Follow-along presenting

`output { followAlong = true }` turns the HTTP server into a lightweight
presentation platform. The presenter opens a deck with `?present=<token>` — the
per-deck presenter URLs are logged at startup — and everyone else just opens the
plain deck URL. Their browsers follow the presenter's slide and fragment position
live over a `/kslides-follow` websocket.

A badge at the bottom of the screen reads `● LIVE` while following. Click it to
break away and navigate freely, click again to snap back to wherever the
presenter is now. Late joiners land on the current slide rather than slide one,
because the server keeps each deck's last known position.

The audience is read-only by construction: the server ignores frames from anyone
who isn't the presenter, so a crafted message can't hijack the deck. There is one
presenter per deck — a newcomer with a valid token supersedes the previous
connection, and the superseded tab quietly demotes itself to a viewer. Set
`presenterToken` if you want a predictable URL you can type on a tablet instead of
a random token per launch.

The presenter token is deliberately lightweight auth: it travels in the URL, so it
gates control of a slide deck, not a security boundary.

### One-command PDF export

The new `kslides-export` module turns "send me the deck" into a build artifact:

```bash
./gradlew exportPdf                 # every presentation -> build/pdf/<deck>.pdf
./gradlew exportPdf -Pdeck=demo     # just one
```

`exportPdf()` builds the presentations, serves them from an ephemeral-port Ktor
server, and prints each deck through headless Chromium via Playwright — waiting
for reveal.js' `pdf-ready` event and any Mermaid diagrams before printing, so
pages are sized by the deck's own print stylesheet. The `pdf { }` block inside
`output { }` covers the output directory, an explicit page size, per-presentation
`exclude()`, an optional first-slide `previewPng` for social previews, and
`browserChannel` to drive an installed Chrome or Edge instead of downloading
Chromium.

Building this surfaced a long-standing print bug: every generated `<style>` block
was scoped `media="screen"`, so all custom styling silently vanished when
printing. That is fixed in core, which also fixes manual `?print-pdf` printing.

### Type-safe theming

`customTheme { }` inside `presentationConfig { }` replaces CSS archaeology with
typed properties and IDE completion:

```kotlin
customTheme {
  baseTheme = PresentationTheme.WHITE
  mainColor = Color("#1a1a2e")
  headingTextTransform = TextTransform.none  // kill reveal's default UPPERCASE
  codeFont = "JetBrains Mono, monospace"
  logo("assets/logo.svg", position = LogoPosition.TOP_RIGHT, size = 80.px)
}
```

Eighteen typed properties map to reveal.js' `--r-*` theme variables — brand
colors, fonts, heading treatment, per-level heading sizes, selection colors —
and `customProperty("--r-…", …)` covers anything the DSL doesn't model. Only
assigned properties are emitted, as a `<style id="custom-theme">` block layered
after the base theme's stylesheet, and the whole thing cascades global →
presentation like every other config. `logo()` pins a corner logo or watermark to
every slide and every exported PDF page. See the new `theme.html` example deck.

### Also in this release

`buildKSlides()` evaluates and validates the DSL without emitting output, and
`KSlides.startHttpServer()` starts the HTTP-mode server programmatically (port `0`
picks an ephemeral port), returning a closeable handle. Both are public for
tooling — `kslides-export` is built on them.

---

## 1.2.0 — 2026-08-01

A feature release with three additions worth a look — native Mermaid diagrams,
a slide font-size API, and a live-reload dev mode — plus two shell scripts that
cover the "new deck" and "author a deck" loops.

### Native Mermaid diagrams

`mermaid(source)` inside a `dslSlide { }` content block renders a
[Mermaid](https://mermaid.js.org) diagram client-side from a Mermaid 11.16.0
runtime bundled with kslides. Unlike `diagram("mermaid") { }`, which round-trips
through a Kroki server, this needs no network access, so decks keep working
offline and on a plane.

The runtime, its init snippet, and the head CSS are emitted only for
presentations that actually contain a `mermaid()` block, so decks that don't use
it pay nothing. Diagrams render as their slide becomes visible — hidden
reveal.js sections are `display:none`, which breaks Mermaid's size calculation —
and print view renders the whole deck up front. Mermaid's dark theme is selected
automatically for dark reveal.js themes, driven by a new exhaustive
`PresentationTheme.isDark` property.

### Slide font sizes

`slideConfig { }` gained three cascading font properties:

- `fontSize` — inline `font-size` on the slide's `<section>`, any CSS length;
- `codeFontSize` — font size for `<pre>` code blocks, emitted as a generated CSS
  class plus a head rule;
- `codeWrap` — wrap long code lines instead of letting them overflow.

All three resolve through the global → presentation → slide cascade, replacing
the raw-CSS workaround previously needed to shrink an oversized code listing.
`slideDefinition()` (both overloads) also gained a trailing
`configBlock: SlideConfig.() -> Unit` parameter, so a single generated slide can
be configured in place: `slideDefinition(source, token) { codeFontSize = "0.40em" }`.

### Live-reload dev mode

`outputConfig { }` gained an opt-in `devMode` flag that makes the browser follow
your code. With `enableHttp` on, each served page embeds a small client that
connects to a `/kslides-reload` websocket. The server sends a per-JVM boot epoch
on connect, so when you restart the app the reconnecting client sees a new epoch
and reloads — restoring the current slide and fragment from `sessionStorage` so
you land back where you were. The websocket plugin and route are installed only
in `devMode`, and the client script is never injected for filesystem output or
production HTTP.

`kslides-dev.sh` closes the loop: it recompiles and restarts the app on source
changes, taking `--task` / `--watch` / `--port` flags and defaulting to the root
`run` task watching `src`.

### Scaffolding a new deck

`kslides-init.sh` clones
[kslides-template](https://github.com/kslides/kslides-template), strips its git
history, renames the project and presentation title, and initializes a fresh git
repository:

```bash
curl -fsSL https://raw.githubusercontent.com/kslides/kslides/master/kslides-init.sh | bash -s -- my-talk --title "My Talk"
```

### Also in this release

- `make kroki-start` / `make kroki-stop` bring the local Kroki diagram server up
  and down without remembering the docker-compose invocation, and
  `make dev-server` runs the live-reload loop.
- The docs site gained a Mermaid extensions page, a dev-mode section under Output
  modes, and slide font-size coverage under Styling.
- `FEATURE_IDEAS.md` collects ranked product proposals (F1–F6); the three that
  shipped in this release carry a status block recording where the
  implementation diverged from the proposal.
- Kotlin 2.4.10 and refreshed version-catalog dependencies.
- `writeCssToHead` no longer emits `type="text/css"` (it's the HTML5 default).
- The `kslides-examples` `run` task now uses the repo root as its working
  directory, so `include()` / source paths and `docs` output resolve correctly —
  previously `./gradlew :kslides-examples:run` doubled the repo-relative
  `include()` paths and threw `FileNotFoundException`.
- The Pages docs workflow is split into `build` and `deploy` jobs behind a
  `pages` concurrency group that queues rather than cancels an in-progress
  deployment.

## 1.1.1 — 2026-07-05

A small feature release focused on the CopyCode plugin — the "Copy" button
kslides renders on code blocks when `enableCodeCopy` is on.

### CopyCode configuration

`copyCodeConfig { }` now exposes the plugin's full option surface. Alongside the
existing `copy` / `copied` labels, `timeout`, and button colors, you can now set:

- `button` — `CopyCodeButton.ALWAYS` (default), `HOVER` (show only on hover), or
  `FALSE` (disable the button);
- `display` — `CopyCodeDisplay.TEXT` (default), `ICONS`, or `BOTH`;
- `plaintextonly`, `copyborder` / `copiedborder`, `scale` / `offset` / `radius`,
  `window` (a macOS-style window frame), and `tooltip`.

`button` and `display` are typed enums, so a mistyped value is a compile error
instead of a silently-ignored string.

### Under the hood

The `copycode: { … }` block is now built from a typed, `@Serializable` model and
emitted with `kotlinx.serialization`, replacing the hand-assembled string map.
Two consequences are worth calling out:

- `scale`, `offset`, and `radius` are `Double` — the plugin forwards them
  straight into CSS variables and its default `scale` is `0.8`, which an `Int`
  couldn't express.
- The raw `revealjsOption(key, value)` escape hatch is no longer available
  inside `copyCodeConfig { }`: every option now has a typed property, so a
  `revealjsOption(…)` call there is a compile-time error. Other config blocks
  keep the escape hatch.

## 1.1.0 — 2026-07-03

A quality release from a full multi-agent code review. It fixes a batch of
correctness and error-handling issues, makes page rendering thread-safe, adds
type-safe DSL options, and tightens the public API — with two intentional
breaking changes. It also folds in the build-infrastructure work that had been
queued for an (unreleased) 1.0.1.

### Breaking changes

- **Config-cascade internals are now `internal`.** `AbstractConfig`'s two value
  maps (`revealjsManagedValues`, `kslidesManagedValues`) and the `ConfigProperty`
  delegate are no longer part of the public API. Configure options through the
  typed properties as before; for a reveal.js option kslides doesn't model, use
  the new `revealjsOption(key, value)` helper instead of poking the map. The
  documented `MenuConfig.themes` escape hatch now points at `revealjsOption`.
- **`VerticalSlide` is now abstract.** It was an `open` class doing double duty —
  the concrete wrapper for a whole vertical stack *and* the base class for the
  individual vertical child slides, so every child allocated a
  `VerticalSlidesContext` it never used. The wrapper is now a separate concrete
  `VerticalSlideStack`; children extend the abstract `VerticalSlide`. Rendered
  HTML is byte-identical. Both types are constructed internally, so the practical
  break is limited to code that instantiated `VerticalSlide` directly.

### Correctness & error handling

- **Google Analytics id leak.** The GA loader `<script src>` hardcoded the
  maintainer's property id (`G-Z6YBNZS12K`) while only the `gtag('config', …)`
  call used your configured `gaPropertyId`. Every generated deck now loads GA
  with your id.
- **`include()` no longer swallows authoring errors.** A missing begin/end token,
  a malformed `linePattern`, or a bad token used to collapse to an empty string
  and render a blank slide. Those now fail the build; only genuine I/O failures
  (missing file, unreachable URL, 404) recover to `""` with a logged warning.
  `include()` tokens are also matched literally now, so metacharacters like
  `items[0]` work instead of being compiled as a regex. **Behavior change** — a
  deck that was silently hiding a broken `include()` will now fail loudly.
- `hidden` + `uncounted` on the same slide both wrote `data-visibility`, so
  `hidden` now wins. Nested output directories are created with `mkdirs()`.
  `fromTo`, `toIntList`, `diagram()` / `playground()` (blank source), and
  `letsPlot{}` (non-positive dimensions, dev/localhost script URLs) now report
  clear errors or warnings instead of throwing opaque exceptions or emitting
  empty embeds.

### Thread-safe rendering

Page rendering mutates shared per-`KSlides` state (a slide-id counter,
reconstructed vertical stacks, per-slide iframe counters). A Ktor server renders
pages concurrently, so those mutations could interleave and corrupt output.
`generatePage` now holds a per-`KSlides` render lock for the duration of a
render; output is unchanged and iframe filenames are stable. `KSlides` also
implements `AutoCloseable` now, releasing the lazily-created Ktor `HttpClient`
(a filesystem-mode thread leak) — usable as `kslides { … }.use { }`.

### New DSL options

- `diagram(DiagramType.PLANTUML) { … }` — a type-safe enum overload of
  `diagram()`; a mistyped type is a compile error rather than a far-away Kroki
  400. The raw-`String` overload remains for types not in the enum.
- `letsPlot(configBlock = { … }) { … }` — a config-lambda overload symmetric with
  `playground{}` / `diagram{}`; the old `iframeConfig = …` overload is deprecated.
- `revealjsOption(key, value)` on any config — set a raw reveal.js option.
- `slideDefinition(…)` takes optional `githubAccount` / `githubRepo` /
  `githubPath` / `githubBranch`, so the "GitHub Source" link works for your own
  repository (previously hardcoded to `kslides/kslides`).
- `CodeSnippetConfig.lineOffset` replaces the misspelled `lineOffSet` (kept as a
  deprecated alias).

### Detekt

[Detekt](https://detekt.dev) `2.0.0-alpha.5` is now wired into the
`kslides.kotlin-module` convention plugin, so every Kotlin module
exposes `detekt`, `detektMain`, `detektTest`, and the
`detektBaseline*` tasks. Note that Detekt 2.x relocates to the
`dev.detekt` Maven group and uses the matching `dev.detekt` plugin
id (1.x lived under `io.gitlab.arturbosch.detekt`).

Detekt now **fails the build on findings by default** (the config is
valid and the tree is violation-free, so no baseline is needed). Pass
`-Pdetekt.ignoreFailures=true` to downgrade to report-only while
iterating. Line-length is left to Kotlinter/ktlint (Detekt's
`MaxLineLength` is disabled) to avoid the two formatters conflicting.
A `make detekt` shortcut wraps `./gradlew detekt`.

### Build hygiene

- The Gradle wrapper distribution version and the JVM toolchain
  version are now declared in `gradle/libs.versions.toml` as the
  `gradle-wrapper` and `jvm` version keys, alongside the rest of the
  version catalog. The `kslides.kotlin-module` convention plugin
  reads `jvm` via `VersionCatalogsExtension` for `jvmToolchain(...)`,
  and the `Makefile`'s `upgrade-wrapper` target reads `gradle-wrapper`
  from the catalog (with a missing-value guard mirroring the existing
  `VERSION` extraction). To roll the project forward to a new Gradle
  version, bump `gradle-wrapper` in `libs.versions.toml` and run
  `make upgrade-wrapper`.
- Repeated string literals in the build scripts were collapsed:
  `kslides.published-module` extracts `repoSlug` / `repoUrl` so the
  GitHub URL appears once across `pom.url`, `scm.url`,
  `scm.connection`, and `scm.developerConnection`; the root `stage`
  task uses a local `examples` constant for the `:kslides-examples`
  module path.

### Dependency bumps

The version catalog rolled forward to:

- Gradle wrapper `9.6.1`
- Kotlin `2.4.0`
- Ktor `3.5.1`
- Lets-Plot Kotlin `4.15.0`
- kotlin-css `2026.7.0`
- Detekt `2.0.0-alpha.5`
- logback `1.5.37`
- kotlin-logging `8.0.4`
- common-utils `2.9.3`, srcref `2.1.1`, maven-publish `0.37.0`

The Kotlin 2.4.0 bump prompted a sweep of `kslides-core` to
replace wildcard imports (`io.ktor.*`, `kotlinx.html.*`, stdlib
collection/text packages) with explicit per-symbol imports. IDEA's
project code style was updated to keep `io.ktor` out of the
star-import package list. No public DSL or runtime API changed.

### Bug fix

`Page.kt`'s markdown-section attribute escaping pass iterated the DOM
`NodeList` as `(0..nodeList.length).forEach`, which is **inclusive**
of `length` — one past the valid index range. A `node.isNotNull()`
guard was silently swallowing the final out-of-range iteration. The
loop is now `for (i in 0..<nodeList.length)` and the redundant null
guard is gone. The behavior change is invisible to users; it
eliminates a per-page no-op DOM lookup and also clears Detekt's
`ForEachOnRange` performance finding.

### Detekt hygiene

A handful of file- and declaration-level `@Suppress` annotations
were added where Detekt's default thresholds don't fit the shape of
the DSL surface (overload-heavy aggregator files such as
`KSlidesDsl.kt`, the `*Dsl.kt` helpers, and the config classes that
own many small properties). `CssValue.cssError`'s diagnostic
message was hoisted to a `const val` so the expression body fits
on one line — resolving a long-standing conflict between Detekt's
`MaxLineLength` (120 chars) and ktlint's `function-signature` rule.

### Makefile polish

New shortcuts for the docs site's `uv` lockfile:

- `make check-site` — `uv lock --upgrade --dry-run`
- `make upgrade-site` — `uv lock --upgrade`
- `make clean-site` — clears generated docs and the Zensical site
  cache (the old `clean-docs` target was renamed; `make site` now
  depends on it)

Each `uv` invocation runs under `env -u VIRTUAL_ENV` so a stale
workspace virtualenv doesn't shadow `website/.venv`. The default
target is now `make help` (printing a list of every documented
target); the previous `versioncheck` target was renamed to
`versions`. The `WEBSITE_DIR` / `SITE_DIR` variables factor the
docs paths so they appear once at the top of the file.

---

## 1.0.0 — 2026-04-29

First stable release. The project graduates from `0.x` after a
ground-up modernization of the build, the chart-embedding
integration, and the test/CI story. See PR
[#32](https://github.com/kslides/kslides/pull/32).

### Highlights

#### Lets-Plot replaces plotly-kt

The chart-embedding integration has been rewritten around
[Lets-Plot](https://lets-plot.org/kotlin/). The old `plotly { ... }`
DSL is gone; use `letsPlot { ... }` instead:

```kotlin
dslSlide {
  content {
    letsPlot(
      dimensions = 800 by 400,
      iframeConfig = LetsPlotIframeConfig {
        style = "width: 85%; border: 2px solid #586E75;"
        height = "415px"
      },
    ) {
      val data = mapOf("x" to (0..100).toList(), "y" to (0..100).map { it * it })
      letsPlot(data) +
        geomPoint { x = "x"; y = "y" } +
        labs(title = "Squared")
    }
  }
}
```

Key differences from plotly-kt:

- **Plot composition** is algebraic (`letsPlot(data) + geomPoint +
  labs`) rather than a lambda-receiver DSL. Each slide returns a
  `Figure`.
- **No 3D geoms** in Lets-Plot v4. Examples that used
  `"type": "surface"` / `"scatter3d"` were rewritten as 2D heatmaps
  (`geomTile`) and color-encoded scatters.
- **JS runtime** is loaded from the Lets-Plot CDN. The version is
  controlled by `KSlidesConfig.letsPlotJsVersion` (defaults to
  `4.9.0`, matching `lets-plot-kotlin-jvm:4.13.0`).

#### Stricter DSL scope

`@KSlidesDslMarker` now actually enforces DSL scope isolation. Prior
Kotlin versions silently ignored the marker when applied to
functions; Kotlin 2.3 (see
[KT-81567](https://youtrack.jetbrains.com/issue/KT-81567)) both
warns and makes function-level markers a no-op. The marker now
lives on the receiver *types* — `KSlides`, `Presentation`, `Slide`
(and its concrete subclasses), and every DSL-facing config class.

Practical impact: inside slide-content and config blocks, the outer
Presentation/KSlides receivers are no longer silently accessible.
If you have code reaching out from `dslSlide { content { ... } }`
to call presentation-level methods implicitly, you'll need either
to qualify with `this@Presentation.` / `this@kslides.` or
restructure. `verticalSlides { ... }` is intentionally left with
its surrounding `Presentation` receiver accessible, so common
patterns like `verticalSlides { markdownSlide { ... } }` continue
to work unchanged.

#### Build, tooling, CI

- Build scripts fully migrated from Groovy DSL to Kotlin DSL
  (`*.gradle.kts`).
- Shared build logic centralized in `buildSrc/` precompiled-script
  convention plugins (`kslides.kotlin-module`,
  `kslides.published-module`).
- Gradle wrapper bumped to 9.5.0.
- Kotlin 2.3.20+, Ktor 3.4.x, Kotest 6.x.
- `kotlin-css` bumped to `2026.4.14`.
- Dependency versions centralized in `gradle/libs.versions.toml`.
- Removed duplicate Makefile targets and unused plugin entries from
  `gradle/libs.versions.toml` (dokka, kotlin-jvm, maven-publish, and
  the `pambrose-*` convention plugins are now applied via `buildSrc`
  precompiled scripts and don't need version-catalog entries).
- New GitHub Actions CI (`.github/workflows/ci.yml`) runs
  `./gradlew build` on every PR and every push to `master`; failing
  runs upload a `test-reports` artifact.
- Publishing migrated to the
  [vanniktech maven-publish](https://github.com/vanniktech/gradle-maven-publish-plugin)
  plugin. Group ID is now `com.kslides` (Maven Central), replacing
  the old JitPack `com.github.kslides`.
- Dokka 2.x configured for HTML API docs.

#### Documentation

- New [Zensical](https://zensical.org/) documentation site under
  `website/kslides/`, with dark mode as the default and a curated
  navigation (Getting started, Slides, Configuration, Output, Styling,
  Include, Extensions, Markdown reference, KDocs). Code examples live
  in `kslides-core/src/test/kotlin/website/` and are pulled into the
  markdown via `pymdownx.snippets`, so the docs and the compilable
  sources stay in sync
  ([#33](https://github.com/kslides/kslides/pull/33)).
- New `.github/workflows/docs.yml` builds the Dokka HTML output and
  the Zensical site, then publishes both (site + `api-docs/`) to
  GitHub Pages.
- Example slides published to GitHub Pages
  ([#35](https://github.com/kslides/kslides/pull/35)).
- `kslides-core` promotes `srcref` from `implementation` to `api`;
  `Makefile` gains `clean-docs` / `site` targets; `.gitignore`
  covers Python + Zensical output.

#### Test coverage

- New suites in `kslides-core`: `ConfigsTest`, `OutputConfigTest`,
  `CssValueTest`, `DiagramOutputTypeTest`, `EnumsTest`,
  `UtilFunctionsTest`, `ConfigPropertyTest`,
  `RecordIframeContentTest`.
- New suites in `kslides-letsplot`: `LetsPlotTest` (renderer unit
  tests against `PlotHtmlExport`) and `LetsPlotDslTest` (full DSL →
  filesystem integration, writing to a temp `outputDir`).
- Existing tests converted to the `StringSpec() + init { ... }`
  style.

### Bug fixes

- `PresentationConfig.assignDefaults` now initializes
  `topRightTitle` (it was overwriting `topLeftTitle`), so reads of
  `topRightTitle` no longer throw.
- `kslidesTest { }` replays the user-supplied `output { }` block
  before forcing `enableFileSystem` / `enableHttp` to false, so
  settings like `outputDir` are preserved in tests.
- `include()` validates `"../"` before `runCatching`, so the
  documented `IllegalArgumentException` propagates instead of being
  silently demoted to an empty string.
- `KSlides` iframe / Kroki content maps switched to
  `ConcurrentHashMap` so Ktor handler reads are safe alongside
  DSL-time writes.
- Fixed a `ConcurrentModificationException` during filesystem
  rendering that surfaced when an internal DSL qualifier resolved
  to the wrong `markdownSlide` overload and appended to the
  top-level `slides` list while it was being iterated.

### Breaking changes

- `plotly { ... }` → `letsPlot { ... }` (different plot API shape).
- `PlotlyIframeConfig` → `LetsPlotIframeConfig`;
  `plotlyIframeConfig { }` → `letsPlotIframeConfig { }`.
- Gradle module `kslides-plotly` → `kslides-letsplot`.
- `OutputConfig.plotlyPath` → `OutputConfig.letsPlotPath`;
  `docs/plotly/` → `docs/letsPlot/`.
- `DslSlide.plotlyFilename()`, `globalPlotlyConfig`,
  `presentationPlotlyConfig` → `letsPlot`-prefixed equivalents.
- Maven coordinates change from `com.github.kslides:*` (JitPack) to
  `com.kslides:*` (Maven Central).
- Newly-enforced DSL scope may require `this@Presentation.`
  qualifiers in downstream code — see "Stricter DSL scope" above.

### Migration

```kotlin
// Before (plotly-kt)
plotly(dimensions = 800 by 400) {
  layout { title = "Demo" }
  scatter {
    x.numbers = 0..100
    y.numbers = x.numbers.map { it * 2.0 }
  }
}

// After (Lets-Plot)
letsPlot(dimensions = 800 by 400) {
  val data = mapOf("x" to (0..100).toList(), "y" to (0..100).map { it * 2.0 })
  letsPlot(data) +
    geomPoint { x = "x"; y = "y" } +
    ggtitle("Demo")
}
```

Gradle:

```kotlin
// Before
implementation("com.kslides:kslides-plotly:0.24.0")

// After
implementation("com.kslides:kslides-letsplot:1.0.0")
```

Full diff:
[`0.24.0...1.0.0`](https://github.com/kslides/kslides/compare/0.24.0...1.0.0).

---

## 0.24.0 — 2024-12-11

Dependency-maintenance release. Several internal dependencies
that consumers were already compiling against were re-exposed from
`implementation` to `api`, so downstream users no longer need to
re-declare them. Shipped jars refreshed.

## 0.23.0 — 2024-12-11

Jar-refresh release.

## 0.22.0 — 2024-06-14

Branch-rebase release cut from a new `0.22.0` branch, carrying the
accumulated jar updates
([#30](https://github.com/kslides/kslides/pull/30)).

## 0.21.0 — 2023-11-01

Version bump covering incremental upstream updates
([#29](https://github.com/kslides/kslides/pull/29)).

## 0.20.1 — 2023-10-30

Folded in several uncommitted fixes and re-aligned the published
version.

## 0.19.0 — 2023-05-23

Updated to reveal.js 4.5.0
([#26](https://github.com/kslides/kslides/pull/26)).

## 0.18.2 — 2023-05-16

Jar refresh.

## 0.18.1 — 2023-04-10

Updated the `srcref` utility jar.

## 0.18.0 — 2023-04-10

Bumped to Kotlin 1.8.20.

## 0.17.0 — 2022-12-31

Upgraded to Kotlin 1.8.0
([#25](https://github.com/kslides/kslides/pull/25)) and fixed a
GitHub language-detection issue.

## 0.16.0 — 2022-12-03

Refreshed the embedded reveal.js static content and the demo slides.

## 0.15.3 — 2022-12-03

Release-maintenance bump
([#22](https://github.com/kslides/kslides/pull/22)).

## 0.15.2 — 2022-10-17

Jar refresh.

## 0.15.1 — 2022-10-02

Reverted the plotly-kt jar to a previous known-good version after a
regression.

## 0.15.0 — 2022-10-02

Version bump and demo content refresh.

## 0.14.1 — 2022-09-19

**Breaking rename**: `diagram.content` → `diagram.source`. Plus demo
cleanup.

## 0.14.0 — 2022-09-18

Release cut ([#20](https://github.com/kslides/kslides/pull/20)).

## 0.13.3 — 2022-09-10

Release-maintenance bump
([#19](https://github.com/kslides/kslides/pull/19)).

## 0.13.2 — 2022-08-30

Added `topLeftSvgClass`, `topLeftSvgStyle`, `topRightSvgClass`, and
`topRightSvgStyle` attributes for the corner-link SVGs
([#18](https://github.com/kslides/kslides/pull/18)).

## 0.13.1 — 2022-08-30

Release bump ([#17](https://github.com/kslides/kslides/pull/17)).

## 0.13.0 — 2022-08-30

Release cut ([#15](https://github.com/kslides/kslides/pull/15)).

## 0.12.2 — 2022-08-10

Fixed a ktlint issue.

## 0.12.1 — 2022-08-10

Fixed Mermaid rendering by stripping leading/trailing newlines that
the Mermaid parser was rejecting.

## 0.12.0 — 2022-08-09

Split the Plotly integration out of `kslides-core` into its own
`kslides-plotly` library so users who don't want the plotly-kt
dependency can opt out
([#14](https://github.com/kslides/kslides/pull/14)).

## 0.11.0 — 2022-07-16

Version bump.

## 0.10.7 — 2022-07-16

Version-metadata fix; tuned JitPack build arguments
([#11](https://github.com/kslides/kslides/pull/11)).

## 0.10.6 — 2022-06-11

Fixed a "peer not authenticated" TLS failure
([#10](https://github.com/kslides/kslides/pull/10)).

## 0.10.5 — 2022-06-11

Upgraded to Kotlin 1.7.0.

## 0.10.4 — 2022-06-05

TLS protocol configuration adjustments
([#9](https://github.com/kslides/kslides/pull/9)).

## 0.10.3 — 2022-05-25

Added `favicon.ico`.

## 0.10.2 — 2022-05-25

Added GitHub source-link buttons on slide definitions (via the
`srcref` utility), upgraded `srcref`, cleaned up the README's
example links.

## 0.10.1 — 2022-05-19

Added optional CSS for Kotlin Playground slides, the `cssSrc`
property on several enums, and an `id` on plotly slides in the
demo. Fixed a theme-path issue.

## 0.10.0 — 2022-05-18

First Plotly integration — `plotly { ... }` DSL for embedding
plotly-kt charts
([#8](https://github.com/kslides/kslides/pull/8)). _(Deprecated
and removed in 1.0.0 in favor of Lets-Plot.)_

## 0.9.0 — 2022-05-14

Refreshed example slides.

## 0.8.13 — 2022-05-14

README cleanup
([#7](https://github.com/kslides/kslides/pull/7)).

## 0.8.12 — 2022-05-11

Fixed the reveal.js content path under HTTP mode.

## 0.8.11 — 2022-05-10

Converted `codeSnippet()` to a lambda-with-config shape and cleaned
up CSS handling.

## 0.8.10 — 2022-05-07

Added a `target` attribute for top-corner links.

## 0.8.9 — 2022-05-07

Demo content updates.

## 0.8.8 — 2022-05-06

Fixed the CopyCode plugin buttons not wiring up correctly.

## 0.8.7 — 2022-05-05

Fixed `codeSnippet()` line-pattern handling.

## 0.8.6 — 2022-05-05

Combined `includeFile()` and `includeUrl()` into a single
`include()` function that dispatches on URL shape.

## 0.8.5 — 2022-05-05

Kotlin compiler receiver workaround
([#6](https://github.com/kslides/kslides/pull/6)).

## 0.8.4 — 2022-05-05

Fixed a Kotlin compiler compatibility issue.

## 0.8.3 — 2022-05-04

Added Kotlin Playground slide support
([#5](https://github.com/kslides/kslides/pull/5)).

## 0.8.2 — 2022-05-02

Added the `codeSnippet()` DSL for syntax-highlighted code blocks;
refreshed the README image.

## 0.8.1 — 2022-05-02

Added a `slideConfig { }` block inside `verticalSlides { }`.

## 0.8.0 — 2022-05-01

Added `topLeft*` / `topRight*` corner-link options, a layouts demo
presentation, and `include()` support inside `dslSlide { }` blocks.
Renamed `custom.css` to `slides.css` and cleaned up the demo CSS.

## 0.7.8 — 2022-04-29

Added a `linkHref()` helper.

## 0.7.7 — 2022-04-26

Second-pass fix for an incorrect token match in `include()`.

## 0.7.6 — 2022-04-26

Fixed an incorrect token-match issue in
`include(beginToken, endToken)`.

## 0.7.5 — 2022-04-26

Added HTML list helper functions; cleaner file sub-range handling
in `include()`.

## 0.7.4 — 2022-04-19

Maintenance version bump.

## 0.7.3 — 2022-04-11

Renamed the `@DslMarker` annotation and removed the global
`KSlides` value.

## 0.7.2 — 2022-04-07

Added support for a global CSS value.

## 0.7.1 — 2022-04-07

Changed group ID to `com.github.kslides` (now `com.kslides` as of
1.0.0). Fixed a test break.

## 0.7.0 — 2022-04-05

**Breaking**: repository moved to the `kslides` GitHub organization.

## 0.6.8 — 2022-04-05

Added `slideSource()` for horizontal context, `NavigationMode`
support, and fixed intro-slide + GitHub-URL rendering.

## 0.6.7 — 2022-04-03

Added `notes()` for DslSlides, fragment support (multi-step
iterations), a `trimIndent` option on the include helpers, and a
`lineNumbers()` helper. Moved `include*` helpers to top level.

## 0.6.6 — 2022-03-29

Added `PORT` environment-variable support for Heroku, plus an
`includeUrl()` example.

## 0.6.5 — 2022-03-29

Added `netlify.toml` and docs for static-content deployment
([#4](https://github.com/kslides/kslides/pull/4)). Fixed unformatted
`index.html`, script-loading, and lint issues; converted some
`println` calls to structured logging.

## 0.6.4 — 2022-03-21

Reworked the config-object structure.

## 0.6.3 — 2022-03-18

Fixed an enum `.toLower()` serialization issue.

## 0.6.2 — 2022-03-18

Cleaner `trimIndent` handling for markdown slides.

## 0.6.1 — 2022-03-18

Moved `title`, `theme`, and `highlight` into the presentation
config.

## 0.6.0 — 2022-03-18

Added Kotlin Playground slide support (first pass)
([#3](https://github.com/kslides/kslides/pull/3)) and menu-config
options. Consolidated and capitalized enum definitions; made
`markdownSlide` content auto-`trimIndent`ed.

## 0.5.2 — 2022-03-13

Added multi-depth output path support.

## 0.5.1 — 2022-03-13

Added `id` on CSS files; fixed the `maven-publish` configuration.

## 0.4.0 — 2022-03-13

Added `trimIndentWithInclude()` and a copy button for code
snippets. Reorganized the package structure; CSS cleanup.

## 0.3.0 — 2022-03-10

**Breaking**: `htmlSlide` content takes a lambda returning a string
rather than a plain string.

## 0.2.0 — 2022-03-10

Upgraded to Ktor 2.0; indented presentation-config options; added
`ConfigOptions.kt`.

## 0.1.0 — 2021-02-15

Initial release. Core DSL
(`kslides { presentation { markdownSlide / htmlSlide / dslSlide } }`)
with reveal.js rendering, filesystem and Ktor-server output modes,
and configurable per-slide / per-presentation overrides.
