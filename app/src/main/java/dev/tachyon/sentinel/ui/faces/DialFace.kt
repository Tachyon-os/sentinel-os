package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

@Composable
fun DialFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val turn by spin(24_000)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            ring(t.line(.25f), 147f)
            for (i in 0 until 60) drawLine(t.fg, polar(i * 6f, if (i % 5 == 0) 124f else 134f), polar(i * 6f, 141f), u)
            rotate(turn) { ring(t.line(.2f), 112f, dash = floatArrayOf(1f, 5f)) }
            drawLine(t.fg, center, polar(c.hourDeg, 68f), 3 * u)
            drawLine(t.fg, center, polar(c.minDeg, 116f), 1.5f * u)
            if (s.secs) drawLine(accent, polar(c.secDeg + 180f, 22f), polar(c.secDeg, 128f), u)
            drawCircle(t.bg, 4 * u, center)
            drawCircle(t.fg, 4 * u, center, style = Stroke(u))
        }
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 74.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HudText("${c.time} ${c.ampm}".trim(), size = 11.sp, spacing = 0.2.em)
            c.date?.let { HudText(it, size = 10.sp, color = t.dim, spacing = 0.2.em) }
        }
    }
}
