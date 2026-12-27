# Slides and Extensions

Every slide type takes `id`, `classes`, `style`, `hidden`, `uncounted`, `autoAnimate`, and a `slideConfig { }` for its
background, transition, and font sizes. Its body goes in `content { }`.

## Markdown Slides

`markdownSlide { content { } }` takes a Markdown string, which kslides trims of its indent and hands to reveal.js's
Markdown plugin. Text reaches reveal.js as written: `<`, `&`, `List<String>`, and `&nbsp;` need no escaping, in prose
and in fenced code. A line starting with `Note:` begins the speaker notes, which the `S` key shows:

<!-- snippet: MarkdownSlides.kt:notes -->
```kotlin
fun markdownWithNotes() {
  kslides {
    presentation {
      markdownSlide {
        content {
          """
          # Slide with speaker notes
          Press `S` during the presentation.

          Note: These speaker notes only show in the speaker view.
          """
        }
      }
    }
  }
}
```

- **Fragments.** reveal.js's comment, `<!-- .element: class="fragment" -->`, at the end of a line reveals that line on
  a click; `fragment(Effect.FADE_UP)` writes one with an effect. The comment attaches to the last element on its line,
  so a line ending in a backtick span animates only the span: keep a fragment's line free of inline markup.
- **Code blocks** take reveal.js's line highlights after the language: ```` ```kotlin [1-2|4] ````.
- **`id`** makes a slide linkable as `#/<id>`. An id is unique in its deck.
- **`filename`** reads the slide's Markdown from a file instead of `content { }`.
- **`slideDefinition(source, token)`** adds a slide showing the code between the lines that contain `<token> begin`
  and `<token> end`, such as `// intro begin`, in the file at `source`: a deck can show its own source.

## HTML Slides

`htmlSlide { content { } }` takes HTML, which kslides parses as XML on its way into the page. Close every tag, and
escape a `<` that doesn't open one. Ampersands and named entities such as `&mdash;` are repaired for you:

<!-- snippet: HtmlSlides.kt:angle-brackets -->
```kotlin
htmlSlide {
  content {
    """
    <p>Write generics as List&lt;String&gt;, and close void elements: <br/></p>
    """
  }
}
```

A bare `<` fails the build for every deck, with a message naming the deck, the line, and the fix. `classes` puts
CSS classes on the slide's `<section>`.

## DSL Slides

`dslSlide { content { } }` builds the slide with [kotlinx.html](https://github.com/Kotlin/kotlinx.html): every tag
function, such as `h1 { }`, `p { }`, `ul { }`, and `img { }`, with `+"text"` for text, which is never parsed. Kotlin
code builds the slide from data:

<!-- snippet: DslSlides.kt:loop -->
```kotlin
fun dslLoop() {
  val items = listOf("Type-safe", "Refactorable", "Composable")
  kslides {
    presentation {
      dslSlide {
        content {
          h2 { +"Why DSL slides?" }
          ul {
            items.forEach { li { +it } }
          }
        }
      }
    }
  }
}
```

kslides adds `unorderedList()` and `orderedList()` for lists, `headRow()` and `bodyRow()` for tables, and
`rawHtml(html)`, which writes markup into the slide and is parsed as an `htmlSlide` is.

## Vertical Stacks

`verticalSlides { }` holds any mix of slides, which the down arrow steps through:

<!-- snippet: VerticalSlides.kt:basic -->
```kotlin
fun verticalBasic() {
  kslides {
    presentation {
      markdownSlide {
        content { "# Topic" }
      }

      verticalSlides {
        markdownSlide {
          content { "## Detail 1" }
        }
        markdownSlide {
          content { "## Detail 2" }
        }
        dslSlide {
          content { h1 { +"Wrap-up" } }
        }
      }
    }
  }
}
```

A `slideConfig { }` on the stack carries only reveal.js's `data-*` options, such as its transition. Font sizes set
there do nothing: set them on each slide in it.

## Including Content

`include(src)` reads a file, relative to the program's working directory, or a URL, and returns its text, so a slide's
content can live in a file of its own. It refuses a path containing `../`, and returns an empty string, logging a
warning, when it can't read the file or URL:

<!-- snippet: Include.kt:file -->
```kotlin
fun includeFromFile() {
  kslides {
    presentation {
      markdownSlide {
        content {
          include("src/main/resources/slides/intro.md")
        }
      }
    }
  }
}
```

`include()` escapes what it reads as the block it is called in needs: raw for a Markdown slide, a DSL slide, or a code
block, and escaped for an HTML slide. It picks that from the block that encloses the call in the source, so call it
there: from a helper function outside the block, it escapes, and an `htmlSlide`'s quotes show as `&quot;`.
`include(src, beginToken = "x begin", endToken = "x end")` takes only the lines between the two lines that contain
the tokens, failing the build when one is missing, and `include(src, linePattern = "1-3|5")` only those lines.
`githubRawUrl(username, repoName, path)` builds the raw URL of a file on GitHub.

## Code Snippets

`codeSnippet { }` shows syntax-highlighted code, with reveal.js's stepped line highlights:

<!-- snippet: CodeSnippets.kt:inline -->
```kotlin
fun codeSnippetInline() {
  kslides {
    presentation {
      dslSlide {
        content {
          codeSnippet {
            language = "kotlin"
            highlightPattern = "1-3"
            code =
              $$"""
              fun greet(name: String) {
                println("Hello, $name")
              }
              """.trimIndent()
          }
        }
      }
    }
  }
}
```

`highlightPattern` takes reveal.js's syntax: `"1-3"` highlights lines 1 to 3, and `"1|3-5|7"` steps through each group
on a click. Give `code` an `include()` to show a source file.

## Kotlin Playground

`playground(path)` embeds a [Kotlin Playground](https://play.kotlinlang.org/) the audience can edit and run, from a
path or URL to a Kotlin source file:

<!-- snippet: Playground.kt:configured -->
```kotlin
fun playgroundConfigured() {
  kslides {
    presentation {
      dslSlide {
        content {
          playground("src/main/kotlin/playground/HelloWorld.kt") {
            theme = PlaygroundTheme.DARCULA
            dataHighlightOnly = false
            from = 1
            to = 5
          }
        }
      }
    }
  }
}
```

- Files after the first, as in `playground("Main.kt", "Cat.kt")`, are hidden dependencies of the shown one.
- `from` and `to` show a range of lines, and `dataHighlightOnly = true` shows the code with no run button.
- `fontSize` sizes the editor and the output pane. Give it an absolute length, such as `"20px"`: the Playground is its
  own document in an iframe, so `em` is relative to that document, not the slide. Its defaults go in
  `presentationConfig { playgroundConfig { } }`.
- A static site writes each Playground to `docs/playground/`. Running it needs network access to Kotlin's servers.

## Mermaid

`mermaid(source)` draws a [Mermaid](https://mermaid.js.org) diagram in the browser, from a runtime bundled with kslides,
with no network access:

<!-- snippet: Mermaid.kt:basic -->
```kotlin
fun mermaidSlide() {
  kslides {
    presentation {
      dslSlide {
        content {
          mermaid(
            """
            sequenceDiagram
              Browser->>Ktor: GET /slides
              Ktor->>kslides: render()
              kslides-->>Browser: HTML
            """,
          )
        }
      }
    }
  }
}
```

The source is a string, so `mermaid(include("diagrams/flow.mmd"))` reads it from a file. Labels may hold `<`, `&`, and
quotes as written. Mermaid's dark theme follows a dark reveal.js theme. A diagram renders when its slide is shown,
and every diagram renders at once in the PDF view.

## Kroki Diagrams

`diagram(type) { }` renders a diagram of any format [Kroki](https://kroki.io) knows, such as `plantuml`, `graphviz`,
`c4plantuml`, `d2`, or `ditaa`, into an image:

<!-- snippet: Diagram.kt:plantuml -->
```kotlin
fun plantumlDiagram() {
  kslides {
    presentation {
      dslSlide {
        content {
          diagram("plantuml") {
            outputType = DiagramOutputType.SVG
            source =
              """
              @startuml
              Alice -> Bob: Hello
              Bob --> Alice: Hi back
              @enduml
              """.trimIndent()
          }
        }
      }
    }
  }
}
```

Generating the deck calls the Kroki server for each diagram: `https://kroki.io` by default, or a local one named in
`kslidesConfig { krokiUrl = "http://localhost:8000" }`. A static site writes the images to `docs/kroki/`. Prefer
`outputType = DiagramOutputType.SVG`, which scales with the slide; use `mermaid()` for Mermaid.

## Lets-Plot

`letsPlot { }`, from the `com.kslides:kslides-letsplot` module, embeds a
[Lets-Plot](https://lets-plot.org/kotlin/) figure in an iframe. Its block returns the figure:

<!-- snippet: LetsPlot.kt:basic -->
```kotlin
import com.kslides.kslides
import com.kslides.letsPlot
import org.jetbrains.letsPlot.geom.geomPoint
import org.jetbrains.letsPlot.letsPlot

fun letsPlotBasic() {
  kslides {
    presentation {
      dslSlide {
        content {
          // The block returns the Lets-Plot Figure to render.
          letsPlot {
            val data =
              mapOf(
                "x" to (1..10).toList(),
                "y" to (1..10).map { it * it },
              )
            letsPlot(data) +
              geomPoint {
                x = "x"
                y = "y"
              }
          }
        }
      }
    }
  }
}
```

Inside the block, `letsPlot(data)` is Lets-Plot's own function. `letsPlot(dimensions) { }` sets the figure's size, and
its `configBlock` sets the iframe's `width`, `height`, and `style`: keep the two in step, or the figure clips. A
border in the iframe's `style` while sizing them shows where it ends. A static site writes each figure to
`docs/letsPlot/`, and `kslidesConfig { letsPlotJsVersion }` picks the Lets-Plot JavaScript runtime the pages load.
