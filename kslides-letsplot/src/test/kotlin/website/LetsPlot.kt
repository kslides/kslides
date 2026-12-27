// Examples shown on the kslides documentation site. Not test code.
@file:Suppress("unused", "PackageDirectoryMismatch")

package website

// --8<-- [start:basic]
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
// --8<-- [end:basic]

fun letsPlotJsRuntime() {
  kslides {
    // --8<-- [start:js-version]
    kslidesConfig {
      letsPlotJsVersion = "4.9.0"
    }
    // --8<-- [end:js-version]
  }
}
