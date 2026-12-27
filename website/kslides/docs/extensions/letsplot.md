---
icon: lucide/chart-line
---

# Lets-Plot

The optional `kslides-letsplot` module adds a `letsPlot { }` block that embeds [Lets-Plot Kotlin](https://github.com/JetBrains/lets-plot-kotlin) figures inside a slide.

## Setup

Add the module to your dependencies (see [Installation](../installation.md)):

```kotlin
dependencies {
  implementation("com.kslides:kslides-core:1.6.0")
  implementation("com.kslides:kslides-letsplot:1.6.0")
}
```

## A simple plot

```kotlin
--8<-- "LetsPlot.kt:basic"
```

`letsPlot { }` is kslides' block, imported from `com.kslides`; inside it, `letsPlot(data)` is
Lets-Plot's own function, which starts the figure the block returns.

## Output behavior

- **Static site mode** — each figure is written to `docs/letsPlot/<slug>.html` and embedded as an iframe.
- **HTTP mode** — figures are served per-session.

## Configuring the JS runtime

The Lets-Plot JS runtime version is configurable in `kslidesConfig { }`:

```kotlin
--8<-- "LetsPlot.kt:js-version"
```

The default tracks the matched runtime for the bundled `lets-plot-kotlin` version.
