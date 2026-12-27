# Output, Presenting, and PDF Export

`kslides { output { } }` says where the decks go. By default kslides does both: it writes a static site under `docs/`
and serves the decks on port 8080. `output { }`, like `kslidesConfig { }` and the global `presentationConfig { }`,
keeps only its last block, so put all of a program's output settings in one.

## A Static Site

<!-- snippet: Output.kt:filesystem -->
```kotlin
fun staticOutput() {
  kslides {
    output {
      enableFileSystem = true
      enableHttp = false
      // outputDir defaults to "docs"
    }

    presentation {
      path = "index.html"
      markdownSlide { content { "# Static site" } }
    }
  }
}
```

- The decks land under `outputDir`, `docs/` by default, ready for GitHub Pages or any static host. Content in
  iframes goes beside them: `docs/playground/`, `docs/letsPlot/`, and `docs/kroki/`.
- The pages load reveal.js from `docs/revealjs/`, which kslides doesn't write. The template's `syncRevealJs` task
  unpacks it from the kslides-core JAR; run it again after upgrading kslides, and commit the changes.
- Static files the decks use, such as images and the favicon, go under `docs/`.
- GitHub Pages needs a `.nojekyll` file at the site's root, or it drops reveal.js's files whose names start with `_`.
- The template's `make docs` writes the decks and exits, where its `main()` also starts the server.

## An HTTP Server

<!-- snippet: Output.kt:http -->
```kotlin
fun httpOutput() {
  kslides {
    output {
      enableFileSystem = false
      enableHttp = true
      httpPort = 8080
    }

    presentation {
      path = "index.html"
      markdownSlide { content { "# Live server" } }
    }
  }
}
```

- The server is Ktor's, on `httpPort`, 8080 by default; the `PORT` environment variable overrides it.
- It serves reveal.js from the kslides-core JAR, and the decks' static files from `src/main/resources/public/`, not
  `docs/`.
- It generates iframe content on demand and caches it per session.

## Several Decks

<!-- snippet: Output.kt:multi -->
```kotlin
fun multiplePresentations() {
  kslides {
    presentation {
      path = "index.html"
      markdownSlide { content { "# Welcome" } }
    }

    presentation {
      path = "talks/2026.html"
      markdownSlide { content { "# 2026 talk" } }
    }
  }
}
```

Each `presentation { }` is a page at its `path`, and directories in the path become directories under `outputDir`.

## Live Reload

<!-- snippet: Output.kt:devmode -->
```kotlin
fun devModeOutput() {
  kslides {
    output {
      // Live-reload dev server: the page refreshes to the current slide when the app restarts.
      enableHttp = true
      devMode = true
      enableFileSystem = false // no need to write static files while authoring
    }

    presentation {
      path = "index.html"
      markdownSlide { content { "# Editing live" } }
    }
  }
}
```

With `devMode = true`, which needs `enableHttp`, each served page reloads when the server restarts, back on the slide
and fragment it showed. Slides are compiled Kotlin, so an edit needs that restart:

- [`kslides-dev.sh`](https://github.com/kslides/kslides/blob/master/kslides-dev.sh), from the kslides repository,
  watches the sources, then rebuilds and restarts the app on every save. Its `--task`, `--watch`, and `--port` options
  default to a single-module project's `run` task, `src`, and 8080.
- Running `main()` again from the IDE restarts it by hand, which also works on Windows.
- `./gradlew -t run` doesn't work: Gradle's continuous build can't restart a task that is still serving.

With `enableFileSystem` on as well, the static pages carry the reload client too, so turn `devMode` off for the run that
writes the `docs/` you publish.

## Follow-Along Presenting

<!-- snippet: Presenting.kt:follow-along -->
```kotlin
fun followAlongPresenting() {
  kslides {
    output {
      enableHttp = true
      followAlong = true // presenter URLs (with the token) are logged at startup
      // presenterToken = "my-talk" // optional: fixed token instead of a random one per launch
    }

    presentation {
      markdownSlide { content { "# Welcome" } }
    }
  }
}
```

- At startup the server logs a presenter URL for each deck, ending in `?present=<token>`. The presenter opens it, and
  everyone who opens the plain deck URL follows the presenter's slides and fragments live.
- A viewer can break away by navigating, then click the badge to rejoin. Viewers can't move the deck.
- The token is new on each start unless `presenterToken` sets one. It travels in the URL, so anyone who has it can
  present.
- It works only over HTTP, and never reaches the static pages or a PDF.

## PDF Export

The `com.kslides:kslides-export` module prints decks to PDF through headless Chromium. `exportPdf { }` takes the same
block as `kslides { }`, so define the deck once and call it from both:

<!-- snippet: PdfExport.kt:export -->
```kotlin
fun KSlides.myDeck() {
  presentation {
    markdownSlide { content { "# My Deck" } }
  }
}

fun exportAll() {
  exportPdf { myDeck() }         // every presentation -> one PDF each
}

fun exportOne() {
  exportPdf("demo") { myDeck() } // just the presentation at /demo.html
}
```

The template wires this up as `./gradlew exportPdf`, or `./gradlew exportPdf -Pdeck=demo` for one deck, writing to
`build/pdf/`. Its export entry point sits in a source set of its own, so Playwright stays out of the runnable JAR:
keep it there. Settings go in `output { pdf { } }`:

<!-- snippet: PdfExport.kt:config -->
```kotlin
fun pdfConfiguration() {
  kslides {
    output {
      enableFileSystem = true

      pdf {
        outputDir = "build/pdf"   // where the exported files land (default)
        previewPng = true         // also capture a first-slide PNG per deck
        browserChannel = "chrome" // use installed Chrome; skips the Chromium download
        exclude("scratch")        // leave a deck out of "export everything"
      }
    }

    presentation {
      markdownSlide { content { "# My Deck" } }
    }
  }
}
```

- Playwright downloads Chromium on first use, unless `browserChannel = "chrome"` or `"msedge"` uses an installed
  browser.
- The deck's print CSS sets the page size, unless `pageWidth` and `pageHeight` (such as `"11in"`) set one.
- Kroki diagrams need their server while exporting. `mermaid()` diagrams don't.
- `readyTimeoutMillis` (30 seconds) caps the wait for a deck to be ready to print, and `settleMillis` (1 second) is a
  pause after that for content such as Playgrounds to finish.

## Driving kslides From Code

`buildKSlides { }` evaluates a deck and writes nothing, and `startHttpServer(port = 0)` serves it on a free port:

<!-- snippet: Output.kt:programmatic -->
```kotlin
fun driveKslidesFromCode() {
  val deck =
    buildKSlides {
      presentation {
        markdownSlide { content { "# Hello" } }
      }
    }

  // port 0 picks a free one; the handle is AutoCloseable
  deck.startHttpServer(port = 0).use { server ->
    deck.presentationPaths.forEach { path ->
      println("http://localhost:${server.port}$path")
    }
  }
}
```

In tests, `kslidesTest { }` evaluates the DSL with both outputs off, so a test can build a deck and inspect it.
