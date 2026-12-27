# Configuration and Styling

## The Cascade

A deck's settings come from three levels, each overriding the one above it, then reveal.js's defaults:

1. **Global:** `kslides { presentationConfig { } }`, for every presentation
2. **Presentation:** `presentation { presentationConfig { } }`
3. **Slide:** `slideConfig { }` in a `markdownSlide`, `htmlSlide`, or `dslSlide`

<!-- snippet: Configuration.kt:cascade -->
```kotlin
fun configCascade() {
  kslides {
    // 1. Global defaults — apply to every presentation
    presentationConfig {
      transition = Transition.SLIDE
      history = true
    }

    presentation {
      // 2. Presentation-level overrides
      presentationConfig {
        transition = Transition.FADE

        slideConfig {
          backgroundColor = "#1f1f1f"
        }
      }

      markdownSlide {
        // 3. Slide-level overrides
        slideConfig {
          backgroundColor = "#2A9EEE"
          transition = Transition.ZOOM
        }
        content { "# Cascading config" }
      }
    }
  }
}
```

`presentationConfig { }` holds reveal.js's options as typed properties, such as `transition` (a `Transition`),
`transitionSpeed`, `controls`, `progress`, `center`, `hash`, `slideNumber`, `width`, and `height`, and kslides' own:
`theme` (a `PresentationTheme`), `highlight`, `title`, `enableSpeakerNotes`, `enableMenu`, `enableCodeCopy`,
`topLeftHref` and `topRightHref` (the corner links; `""` hides one), and `favicon` (`""` writes no icon link). Some
settings sit in blocks of their own inside it:

| Block                      | Covers                                                                          |
|----------------------------|---------------------------------------------------------------------------------|
| `customTheme { }`          | Typed theme overrides: colors, fonts, headings, a corner logo                   |
| `slideConfig { }`          | Every slide's defaults: backgrounds, font sizes, reveal.js `data-*` options     |
| `menuConfig { }`           | The slide-menu plugin                                                           |
| `copyCodeConfig { }`       | The copy button on code blocks, shown when `enableCodeCopy = true`              |
| `playgroundConfig { }`     | Kotlin Playground defaults                                                      |
| `diagramConfig { }`        | Kroki diagram defaults                                                          |
| `letsPlotIframeConfig { }` | Lets-Plot iframe defaults                                                       |

`copyCodeConfig`'s `button` and `display` take `CopyCodeButton` and `CopyCodeDisplay`, imported from
`com.kslides.config`. Settings for kslides as a whole, such as `krokiUrl`, `letsPlotJsVersion`, `cssFiles`, and
`jsFiles`, go in `kslides { kslidesConfig { } }`, and where the decks go in `kslides { output { } }`.

## Themes

`customTheme { }`, in a `presentationConfig { }` at either level, layers typed values on a stock reveal.js theme, so
brand colors, fonts, and a logo need no CSS:

<!-- snippet: Styling.kt:custom-theme -->
```kotlin
fun customTheming() {
  kslides {
    presentationConfig {
      customTheme {
        baseTheme = PresentationTheme.WHITE // start from a stock theme
        backgroundColor = Color("#f5f5f5")
        mainColor = Color("#1a1a2e")
        headingColor = Color("#0f4c81")
        headingTextTransform = TextTransform.none // keep headings as written
        linkColor = Color("#0f4c81")
        headingFont = "Inter, sans-serif"
        codeFont = "JetBrains Mono, monospace"
        customProperty("--r-heading-letter-spacing", "0.02em") // unmodeled vars pass through
        logo("assets/logo.svg", position = LogoPosition.TOP_RIGHT, size = 80.px)
      }
    }

    presentation {
      markdownSlide { content { "# On brand" } }
    }
  }
}
```

- `baseTheme` is the stock theme to start from, and wins over `theme`. It also decides whether Mermaid diagrams are
  drawn dark.
- Eleven of the fourteen stock themes set headings in uppercase. `headingTextTransform = TextTransform.none` keeps them
  as written.
- `customProperty("--r-…", value)` sets a reveal.js theme variable the DSL doesn't model.
- `logo(src)` pins an image to a corner of every slide and every PDF page. Without an `href`, it lets clicks through.
- Colors and lengths are kotlinx.css values: `Color("#0f4c81")`, `80.px`.

The values are written after the base theme's stylesheet, so a deck's own CSS can still override them.

## Font Sizes

`fontSize`, `codeFontSize`, and `codeWrap` in `slideConfig { }` size a slide's text and code, and cascade like every
other setting:

<!-- snippet: Styling.kt:font-sizes -->
```kotlin
presentationConfig {
  slideConfig {
    codeFontSize = "0.60em"   // default for all slides
    codeWrap = true           // wrap long code lines
  }
}

markdownSlide {
  slideConfig {
    fontSize = "34px"         // this slide only
    codeFontSize = "0.40em"
  }
}
```

- `fontSize` scales everything on the slide, code included, and `codeFontSize` then applies to the code: in `em`, the
  two multiply. To size code apart from `fontSize`, give `codeFontSize` an absolute length such as `"23px"`, reveal.js's
  default code size. `codeFontSize = "0.55em"` is reveal.js's default, so setting it changes nothing.
- Each length is checked where it is set, and a malformed one throws `IllegalArgumentException` naming the property.
  A length is a number and a unit, a bare `0`, a `calc()`, `var()`, `clamp()`, `min()`, or `max()` expression, or
  blank for unset.
- They resolve per slide, so set them on a slide or in `presentationConfig { slideConfig { } }`, never on a
  `verticalSlides { }` stack.

## CSS

What config doesn't cover goes in CSS, as a string or with the [kotlinx.css](https://github.com/JetBrains/kotlin-wrappers/blob/master/kotlin-css/README.md)
DSL in `css { }`. At the `kslides { }` level it applies to every presentation, and at the `presentation { }` level to
one:

<!-- snippet: Styling.kt:string -->
```kotlin
fun stringCss() {
  kslides {
    presentation {
      css +=
        """
        h1 { color: gold; }
        .slides { font-family: "Inter", sans-serif; }
        """
      markdownSlide { content { "# Gold heading" } }
    }
  }
}
```

- Style one slide by its `id` (`#title h1`), and several by a class they share in `classes` (`.reveal .big pre`). A
  rule must outrank reveal.js's own, such as `.reveal pre`: `.reveal .big pre` does, where `.big pre` ties with it and
  wins or loses on the order of the rules.
- Whitespace in generated CSS matters: don't let a formatter rewrite the generated pages.
- `src/main/resources/slides.css`, when present, is embedded in every page.

A stylesheet or script file of your own joins `cssFiles` or `jsFiles`, published beside the decks:

<!-- snippet: Styling.kt:css-files -->
```kotlin
kslidesConfig {
  cssFiles += CssFile("css/site.css", origin = AssetOrigin.OUTPUT_ROOT)
  jsFiles += JsFile("js/site.js", origin = AssetOrigin.OUTPUT_ROOT)
}
```

Without `origin = AssetOrigin.OUTPUT_ROOT`, the path is looked up in kslides' bundled reveal.js directory.

## Asset Paths

Write every asset path relative to the output root, the directory the decks are written to (`docs/`), whatever the
deck's own depth: `logo("images/logo.png")` works the same in `index.html` and in `talks/2026/deck.html`. This covers the
favicon, the corner-link images (`topLeftSvgSrc` and `topRightSvgSrc`), `logo()`, slide backgrounds
(`backgroundImage`, `backgroundIframe`, `backgroundVideo`), and the Playground, Lets-Plot, and Kroki iframes. An
absolute path (`/img/x.png`), a URL, or a `data:` URI is used as written, but a leading `/` misses on a site published
under a path, as a GitHub Pages project site is.

These are written as given, so write them relative to the deck:

- the corner links, `topLeftHref` and `topRightHref`, and `logo(href = )`
- paths inside Markdown or HTML slide content, which reveal.js receives unparsed
- `menuConfig { themesPath }`
