package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MinFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val turn by spin(24_000)
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Canvas(Modifier.size(110.dp)) { crosshair(t.fg, turn) }
            Row(verticalAlignment = Alignment.Bottom) {
                HudText(c.time, size = 28.sp, display = true, spacing = 0.2.em)
                if (s.secs) HudText(" ${c.ss}", size = 14.sp, color = accent)
            }
            HudText(listOfNotNull(c.ampm.ifEmpty { null }, c.date).joinToString(" "), size = 11.sp, color = t.dim, spacing = 0.25.em)
        }
    }
}

/** The CAUTION-style crosshair (150-unit viewbox drawn into any square), used here and on the launch screen. */
fun DrawScope.crosshair(color: Color, turn: Float) {
    val k = size.width / 150f
    fun pt(deg: Double, r: Float): Offset {
        val a = Math.toRadians(deg)
        return Offset(center.x + (r * k * sin(a)).toFloat(), center.y - (r * k * cos(a)).toFloat())
    }
    drawCircle(color, 2 * k, center)
    rotate(turn) {
        for (deg in 0 until 360 step 90) {
            drawLine(color, pt(deg.toDouble(), 53f), pt(deg.toDouble(), 67f), k)
            drawLine(color, pt(deg + 45.0, 51f), pt(deg + 45.0, 64f), 2 * k)
        }
    }
}
