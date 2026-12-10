package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.spin
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

@Composable
fun RadarFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val sweep by spin(4_000)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            ring(t.line(.35f), 140f); ring(t.line(.18f), 100f); ring(t.line(.18f), 60f)
            drawLine(t.line(.12f), Offset(center.x, 6 * u), Offset(center.x, 294 * u), u)
            drawLine(t.line(.12f), Offset(6 * u, center.y), Offset(294 * u, center.y), u)
            rotate(sweep) {
                drawArc(t.line(.07f), -90f, 45f, true, Offset(10 * u, 10 * u), Size(280 * u, 280 * u))
                drawLine(t.fg, center, polar(45f, 140f), u)
            }
            drawCircle(t.fg, 5 * u, polar(c.hourDeg, 60f))
            drawCircle(t.fg, 3.5f * u, polar(c.minDeg, 100f))
            if (s.secs) drawCircle(accent, 3 * u, polar(c.secDeg, 140f))
        }
        Row(Modifier.fillMaxWidth().padding(6.dp, 10.dp).align(Alignment.TopCenter), Arrangement.SpaceBetween) {
            Caption("SWEEP // ${c.time}", color = t.fg)
            if (c.date != null) Caption(c.dateShort)
        }
        Row(Modifier.fillMaxWidth().padding(6.dp, 18.dp).align(Alignment.BottomCenter), Arrangement.SpaceBetween) {
            Caption("H ${c.hh}  M ${c.mm}")
            Caption(c.ampm)
        }
    }
}
