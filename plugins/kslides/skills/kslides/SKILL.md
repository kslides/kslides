---
name: kslides
description: >-
  Writes reveal.js presentations with kslides, the Kotlin DSL (com.kslides:kslides-core). Use when creating or
  editing a deck in a kslides project (kslides { }, presentation { }, markdownSlide { }, htmlSlide { }, dslSlide { },
  verticalSlides { }), configuring presentationConfig { }, slideConfig { }, or customTheme { }, styling slides,
  embedding codeSnippet { }, playground(), mermaid(), diagram(), or letsPlot { }, writing decks to a static site or
  serving them over HTTP, live reload with devMode, follow-along presenting, exporting decks to PDF with
  kslides-export, or finding why a deck fails to build or renders wrong.
license: Apache-2.0
---

# kslides

kslides is a Kotlin DSL for [reveal.js](https://revealjs.com). A program calls `kslides { }`, and each
`presentation { }` inside it becomes one HTML deck at its `path`, `index.html` by default. By default kslides both
writes the decks as a static site under `docs/` and serves them from an embedded Ktor server on port 8080. These
instructions are for release 1.6.0, `com.kslides:kslides-core:1.6.0`.

<!-- snippet: HelloWorld.kt:hello -->
```kotlin
fun main() {
  kslides {
    presentation {
      markdownSlide {
        content {
          """
          # Hello, kslides!
          A Kotlin DSL for reveal.js.
          """
        }
      }
    }
  }
}
```

## Set Up a Project

- **A new deck** starts from the [kslides-template](https://github.com/kslides/kslides-template) repository, which
  has the Gradle build, a starter deck in `src/main/kotlin/Slides.kt`, PDF export, and a GitHub Pages workflow.
  `kslides-init.sh` clones it, renames the project and the deck's title, and starts a fresh git repository:

  ```bash
  curl -fsSL https://raw.githubusercontent.com/kslides/kslides/master/kslides-init.sh | bash -s -- my-talk --title "My Talk"
  ```

- **An existing Gradle build** depends on `com.kslides:kslides-core:1.6.0` from Maven Central. Add
  `com.kslides:kslides-letsplot:1.6.0` for `letsPlot { }`, and `com.kslides:kslides-export:1.6.0` for PDF export,
  always at the same version as kslides-core. kslides needs Java 17 or later, and a project that compiles against it
  needs Kotlin 2.4 or later.
- **A static site needs reveal.js's files beside the decks.** kslides writes the decks but not reveal.js itself: the
  pages load it from `docs/revealjs/`. The kslides-core JAR carries the files at `revealjs/**`, and the template's
  `syncRevealJs` Gradle task unpacks them there. Run it again after upgrading kslides, and commit what changes. The
  HTTP server serves them from the JAR, so it needs nothing on disk.

## Choose a Slide Type

| The slide holds                                     | Use                | Its content                                    |
|-----------------------------------------------------|--------------------|------------------------------------------------|
| Prose, bullets, fenced code, speaker notes          | `markdownSlide { }` | A Markdown string, taken as written            |
| Markup you write by hand, or media                  | `htmlSlide { }`     | An HTML string, parsed as XML                  |
| Content built from data, or a kslides extension     | `dslSlide { }`      | kotlinx.html builders: `h1 { }`, `ul { }`, ... |

`codeSnippet { }`, `playground()`, `mermaid()`, `diagram()`, and `letsPlot { }` work only inside
`dslSlide { content { } }`. Group slides under `verticalSlides { }` for a vertical stack.

Then read [references/slides.md](references/slides.md) to write slides and extensions,
[references/styling.md](references/styling.md) to configure and style decks, and
[references/output.md](references/output.md) to write, serve, present, or export them. When a build fails or a
slide renders wrong, read [references/troubleshooting.md](references/troubleshooting.md).

## Rules

- **`htmlSlide` content is parsed as XML.** Close every tag (`<br/>`, not `<br>`), and write a `<` that doesn't open
  a tag as `&lt;`: a bare `<` fails the whole build, naming the deck, the line, and the fix. `rawHtml()` is parsed the
  same way. Markdown and DSL slides take text as written, so `List<String>`, `&`, and `&nbsp;` need no escaping there.
- **Keep `include()` inside the slide block it fills.** kslides picks how `include()` escapes from the block it is
  written in, at compile time. Moving the call into a helper function picks the escaping form, and the slide shows
  `&quot;` and `&lt;` as text.
- **Configure before writing CSS.** Size text and code with `slideConfig { fontSize; codeFontSize; codeWrap }`, and
  brand a deck with `customTheme { }`, before writing raw CSS. Each length is checked where it is set, so a malformed
  one throws `IllegalArgumentException` naming the property.
- **Set a slide's settings on the slide, or deck-wide.** `fontSize`, `codeFontSize`, and `codeWrap` resolve per slide,
  so in `verticalSlides { slideConfig { } }` they do nothing: that block carries only reveal.js's `data-*` options.
  Set them on each slide in the stack, or in `presentationConfig { slideConfig { } }`.
- **Write asset paths relative to the output root,** such as `images/logo.png`, with no `../` and no leading `/`, which
  misses on a GitHub Pages project site. kslides resolves them from any deck's depth. Links are the exception:
  `topLeftHref`, `topRightHref`, `logo(href = )`, paths inside Markdown or HTML content, and `menuConfig { themesPath }`
  are written as given, so write those relative to the deck.
- **Static files live in two places.** The HTTP server serves them from `src/main/resources/public/`, and a static
  site from `docs/`. A file both outputs use goes in both.
- **Each slide `id` is unique in its deck;** reveal.js links to slides by it. Tag several slides with `classes` to
  style them alike.
- **Show code from real files.** `playground()` and `include()` take a path or a URL, so code on a slide can live in a
  source file the build compiles.
- **Prefer `mermaid()` to `diagram("mermaid")`.** `mermaid()` renders in the browser from a runtime kslides bundles, so
  it works offline. `diagram()` has a Kroki server render each image, `https://kroki.io` unless
  `kslidesConfig { krokiUrl }` names another, so generating the deck needs that server.
- **An edit needs a restart.** Slides are compiled Kotlin, so the JVM restarts to show a change. With
  `output { devMode = true }` the browser reloads onto the same slide when it does; `kslides-dev.sh` rebuilds and
  restarts on every save. `./gradlew -t run` can't restart the server. Turn `devMode` off for the run that writes the
  `docs/` you publish, since it writes its reload client into the static pages.
- **Define a deck once.** Write it as `fun KSlides.myDeck() { }`, or as the template's `templateSlides()`, so `main()`,
  PDF export, and any other entry point share it. Keep `kslides-export` in its own source set, as the template does,
  so Playwright stays out of the runnable JAR.
- **Test a deck with `kslidesTest { }`,** which evaluates the DSL with both outputs off.

## Check What You Wrote

1. **It builds.** Run the deck's `main()`, or `./gradlew run`. A malformed `htmlSlide` or a bad length stops the build
   with a message naming the deck and the cause.
2. **It looks right.** Open <http://localhost:8080/> while the server runs, and step through every slide you changed,
   including fragments and vertical stacks.
3. **It prints.** Add `?print-pdf` to a deck's URL to see its PDF layout, or run `./gradlew exportPdf` in a project
   wired for export.

## Docs

- [Installation](https://www.kslides.com/installation/) and [Quickstart](https://www.kslides.com/quickstart/)
- [Slides](https://www.kslides.com/slides/), [Configuration](https://www.kslides.com/configuration/), and
  [Styling](https://www.kslides.com/styling/)
- [Output modes](https://www.kslides.com/output/), [Presenting](https://www.kslides.com/presenting/), and
  [PDF export](https://www.kslides.com/pdf-export/)
- [API reference](https://www.kslides.com/api-docs/), generated from the source's KDoc
- [The example deck's source](https://github.com/kslides/kslides/blob/master/kslides-examples/src/main/kotlin/Slides.kt),
  which uses every feature
