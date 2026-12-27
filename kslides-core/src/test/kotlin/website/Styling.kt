@file:Suppress("unused", "PackageDirectoryMismatch")

package website

import com.kslides.AssetOrigin
import com.kslides.CssFile
import com.kslides.JsFile
import com.kslides.PresentationTheme
import com.kslides.config.LogoPosition
import com.kslides.kslides
import kotlinx.css.Color
import kotlinx.css.FontWeight
import kotlinx.css.TextTransform
import kotlinx.css.color
import kotlinx.css.fontWeight
import kotlinx.css.px

// --8<-- [start:custom-theme]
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
// --8<-- [end:custom-theme]

// --8<-- [start:string]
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
// --8<-- [end:string]

// --8<-- [start:dsl]
fun dslCss() {
  kslides {
    presentation {
      css {
        rule("h1") {
          color = Color.deepPink
          fontWeight = FontWeight.bold
        }
      }
      markdownSlide { content { "# Pink heading" } }
    }
  }
}
// --8<-- [end:dsl]

// --8<-- [start:code-global]
fun globalCodeFont() {
  kslides {
    // Seeded into every presentation. reveal.js sizes code at 0.55em by default; lower
    // ".reveal pre" so long lines fit the slide, or raise it to enlarge all code blocks.
    css +=
      """
      .reveal pre { font-size: 0.4em; }
      """
    presentation {
      markdownSlide {
        content {
          """
          ```kotlin
          val answer = 42
          ```
          """
        }
      }
    }
  }
}
// --8<-- [end:code-global]

// --8<-- [start:code-slide]
fun perSlideCodeFont() {
  kslides {
    presentation {
      // "#bigcode pre" is an id selector, so it outranks the global ".reveal pre" rule and
      // only this slide's code is enlarged. No !important needed.
      css +=
        """
        #bigcode pre { font-size: 0.7em; }
        """
      markdownSlide {
        id = "bigcode"
        content {
          """
          ```kotlin
          val answer = 42
          ```
          """
        }
      }
    }
  }
}
// --8<-- [end:code-slide]

// --8<-- [start:code-shared]
fun sharedCodeFont() {
  kslides {
    // Shrink all code globally...
    css +=
      """
      .reveal pre { font-size: 0.4em; }
      """
    presentation {
      // ...then enlarge it on a subset of slides. An id must be unique, but a class can be reused.
      // ".reveal .big pre" has two classes, so it outranks the global ".reveal pre" on specificity
      // and wins no matter which rule is declared first.
      css +=
        """
        .reveal .big pre { font-size: 0.7em; }
        """
      markdownSlide {
        classes = "big"
        content {
          """
          ```kotlin
          val first = 1
          ```
          """
        }
      }
      markdownSlide {
        classes = "big"
        content {
          """
          ```kotlin
          val second = 2
          ```
          """
        }
      }
    }
  }
}
// --8<-- [end:code-shared]

fun fontSizes() {
  kslides {
    presentation {
      // --8<-- [start:font-sizes]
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
      // --8<-- [end:font-sizes]
    }
  }
}

fun ownStylesheet() {
  kslides {
    // --8<-- [start:css-files]
    kslidesConfig {
      cssFiles += CssFile("css/site.css", origin = AssetOrigin.OUTPUT_ROOT)
      jsFiles += JsFile("js/site.js", origin = AssetOrigin.OUTPUT_ROOT)
    }
    // --8<-- [end:css-files]
  }
}
