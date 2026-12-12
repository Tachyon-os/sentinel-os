package dev.tachyon.sentinel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Line icons as SVG path data on a 24-unit viewbox (same paths as the mockup). */
object Icons {
    const val SLIDERS = "M3 7h11M18 7h3M3 17h4M11 17h10M16 4v6M9 14v6"
    const val UP = "M5 15l7-7 7 7"
    const val DOWN = "M5 9l7 7 7-7"
    const val LEFT = "M15 5l-7 7 7 7"
    const val RIGHT = "M9 5l7 7-7 7"
    const val CHECK = "M5 12l5 5 9-10"
    const val CLOSE = "M6 6l12 12M18 6L6 18"
    const val UPLOAD = "M12 16V4M7 9l5-5 5 5M4 20h16"
    const val GEAR = "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6zM12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1"
    const val LOCK = "M7.5 11V8a4.5 4.5 0 0 1 9 0v3M5.5 11h13v10h-13z"
    const val UPDATE = "M12 4v11M7 10l5 5 5-5M5 20h16"
    const val PLAY = "M8 5v14l11-7z"
    const val PAUSE = "M7 5h4v14H7zM13 5h4v14h-4z"
    const val PREV = "M6 5v14M19 5L9 12l10 7z"
    const val NEXT = "M18 5v14M5 5l10 7-10 7z"
    const val APP = "M5 5h14v14H5zM9 9h6v6H9z"
}

@Composable
fun LineIcon(path: String, modifier: Modifier = Modifier, size: Dp = 16.dp, color: Color = LocalTokens.current.fg, stroke: Float = 1.5f, fill: Boolean = false) {
    val p = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            if (fill) drawPath(p, color) else drawPath(p, color, style = Stroke(stroke))
        }
    }
}
