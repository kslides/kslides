# Troubleshooting

Start from what the build printed, or what the browser shows.

## The Build Fails

| What it says                                                                   | Why, and the fix                                                                                                                                                                                |
|--------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| It names a deck, an `htmlSlide` or `rawHtml()`, and a line                     | The content isn't well-formed XML: a bare `<`, or an unclosed tag such as `<br>`. Write `&lt;`, and close every tag: `<br/>`. One bad slide stops every deck.                                    |
| `IllegalArgumentException` naming `fontSize`, `codeFontSize`, or `lineHeight` | The length is malformed. Give a number and a unit (`"0.6em"`, `"20px"`), a bare `0`, a `calc()`-style expression, or blank.                                                                    |
| `IllegalArgumentException: Illegal filename`                                   | An `include()` path contains `../`. Give a path relative to the program's working directory, the project's directory under Gradle, without `../`.                                               |
| An `include()` begin or end token isn't found                                  | The file has no line containing the token. Check the marker lines, such as `// intro begin` and `// intro end`.                                                                                  |
| `css calls must be made in a kslides{} or presentation{} block`               | A slide has no CSS of its own. Put the rule in the presentation's `css`, scoped by the slide's `id` or a class in its `classes`.                                                              |
| `playground()`, `mermaid()`, `diagram()`, or `letsPlot { }` doesn't compile    | They work only inside `dslSlide { content { } }`. `letsPlot { }` also needs the `com.kslides:kslides-letsplot` dependency and `import com.kslides.letsPlot`.                                     |
| `Address already in use`                                                       | Another process has port 8080, often the last run's server. Stop it, or set `output { httpPort }` or the `PORT` environment variable.                                                          |
| Generating a deck with `diagram()` hangs or fails                              | The Kroki server is unreachable, or `kroki.io` is limiting requests. Run Kroki locally, as with the kslides repository's `kroki/docker-compose.yml` on port 8000, and set `kslidesConfig { krokiUrl = "http://localhost:8000" }`. |

## A Deck Renders Wrong

| What you see                                                        | Why, and the fix                                                                                                                                                                                     |
|---------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| A static deck is blank or unstyled                                  | Its pages can't load reveal.js from `docs/revealjs/`. Run the template's `syncRevealJs` task, and commit `docs/revealjs/`.                                                                            |
| `&quot;`, `&lt;`, or `&amp;` show as text                           | An `include()` call sits outside the slide block it fills, as in a helper function, so it escaped what it read. Call it inside the slide's `content { }`.                                           |
| A slide is empty where `include()` should fill it                   | `include()` couldn't read the file or URL, and logged a warning. A relative path starts from the program's working directory, not the source file's.                                                  |
| An image or iframe is missing on GitHub Pages but not locally       | The path starts with `/` or `../`. Write asset paths relative to the output root, `docs/`, and links relative to the deck. See the asset paths in [styling.md](styling.md#asset-paths).               |
| An image shows in the static site but not over HTTP, or the reverse | The HTTP server serves static files from `src/main/resources/public/`, and the static site from `docs/`. Put the file in both.                                                                       |
| Font sizes set on a `verticalSlides { }` stack do nothing           | They resolve per slide. Set them on each slide in the stack, or in `presentationConfig { slideConfig { } }`.                                                                                       |
| Code is larger or smaller than `codeFontSize` says                  | `fontSize` scales code too, so in `em` the two multiply. Give `codeFontSize` an absolute length such as `"23px"`.                                                                                  |
| A CSS rule does nothing, or works only in one order                 | reveal.js's rule, such as `.reveal pre`, outranks or ties with it. Qualify it, as `.reveal .big pre`, or scope it to the slide's `id`.                                                               |
| Headings are in uppercase                                           | The stock theme sets them so. Set `customTheme { headingTextTransform = TextTransform.none }`.                                                                                                       |
| A setting in `kslides { }` was lost                                 | `output { }`, `kslidesConfig { }`, and the global `presentationConfig { }` each keep only their last block. Merge them into one.                                                                     |
| A fragment animates only part of its line                           | The fragment comment attaches to the last element on its line, such as a closing code span. Keep the line plain text.                                                                               |
| An edit doesn't show                                                | The JVM is still running the old code. Restart it: with `devMode = true` the browser reloads onto the same slide, and `kslides-dev.sh` restarts on every save. `./gradlew -t run` can't.              |
| A Lets-Plot figure is clipped, or has a margin                      | The figure's `dimensions` and its iframe's `width` and `height` disagree. Set them together.                                                                                                         |
| A Playground's code is too small or too large                       | Its `fontSize` is in `em`, relative to the iframe's document. Use `px`.                                                                                                                              |

## PDF Export Fails

- **Chromium won't download.** Set `output { pdf { browserChannel = "chrome" } }` to use an installed Chrome, or
  `"msedge"`.
- **A deck times out.** Raise `readyTimeoutMillis`, which defaults to 30 seconds, for a large deck.
- **A diagram is missing from the PDF.** `diagram()` needs its Kroki server while exporting.
- **The export drags Playwright into the app's JAR.** Keep the export entry point in its own source set, as the
  template does.
