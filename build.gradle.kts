plugins {
    // Versions come from buildSrc — apply by id without a version to avoid classpath conflicts.
    id("org.jetbrains.dokka")
    id("kslides.stable-versions")
    // Not from buildSrc: only this project applies it, for every module, and it has no dependencies to conflict.
    alias(libs.plugins.pambrose.advisories)
}

// Note: -PoverrideVersion is handled per-module in the kslides.kotlin-module convention plugin,
// which sets each published project's version. The root project is not published, so it needs no
// version override of its own.

// Aggregate Dokka HTML across publishing modules into the root build/ output.
dependencies {
    dokka(projects.kslidesCore)
    dokka(projects.kslidesExport)
    dokka(projects.kslidesLetsplot)
}

dokka {
    moduleName.set("kslides")
    pluginsConfiguration.html {
        homepageLink.set("https://github.com/kslides/kslides")
        footerMessage.set("kslides")
    }
}
