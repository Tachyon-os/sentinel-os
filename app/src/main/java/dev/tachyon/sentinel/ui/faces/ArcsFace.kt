package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

private fun DrawScope.arc(color: Color, r: Float, fraction: Float, width: Float) =
    drawArc(color, -90f, 360f * fraction, false, Offset((150 - r) * u, (150 - r) * u), Size(2 * r * u, 2 * r * u), style = Stroke(width * u))

@Composable
fun ArcsFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            ring(t.line(.12f), 136f, 6f); ring(t.line(.12f), 118f, 6f)
            arc(t.fg, 136f, c.dayFraction, 6f)
            arc(t.fg, 118f, (c.mm.toInt() + c.ss.toInt() / 60f) / 60f, 2f)
            if (s.secs) arc(accent, 102f, c.ss.toInt() / 60f, 2f)
            drawLine(t.fg, Offset(center.x, 4 * u), Offset(center.x, 24 * u), u)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Caption("DAY ${(c.dayFraction * 100).toInt()}% ${c.ampm}".trim())
            HudText(c.time, size = 36.sp, display = true, spacing = 0.em)
            c.date?.let { HudText(it, size = 11.sp, spacing = 0.2.em) }
        }
    }
}
