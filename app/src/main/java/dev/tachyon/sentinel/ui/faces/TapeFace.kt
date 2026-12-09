package dev.tachyon.sentinel.ui.faces

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.floor

/** Heading-tape style: a minute ruler slides under a fixed marker. */
@Composable
fun TapeFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = t.dim, fontSize = 10.sp, fontFamily = LocalTextFont.current)
    val target = c.mm.toInt() + c.ss.toInt() / 60f
    val minute by animateFloatAsState(target, tween(if (target < 1f) 0 else 1000, easing = LinearEasing), label = "tape")
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Caption("CHRONO // TAPE ${c.ampm}".trim())
            Row(verticalAlignment = Alignment.Bottom) {
                HudText(c.time, size = 44.sp, display = true, spacing = 0.em)
                if (s.secs) HudText(" ${c.ss}", size = 16.sp, color = accent)
            }
            Canvas(Modifier.size(300.dp, 46.dp).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
                val step = 20.dp.toPx()
                drawLine(t.line(.3f), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx())
                for (m in floor(minute).toInt() - 9..floor(minute).toInt() + 9) {
                    val x = center.x + (m - minute) * step
                    val major = Math.floorMod(m, 5) == 0
                    drawLine(t.fg, Offset(x, 0f), Offset(x, (if (major) 18 else 9).dp.toPx()), 1.dp.toPx())
                    if (major) {
                        val text = measurer.measure(Math.floorMod(m, 60).toString().padStart(2, '0'), labelStyle)
                        drawText(text, topLeft = Offset(x - text.size.width / 2f, 22.dp.toPx()))
                    }
                }
                drawLine(accent, Offset(center.x, 0f), Offset(center.x, 24.dp.toPx()), 2.dp.toPx())
                drawRect(Brush.horizontalGradient(0f to Color.Transparent, .22f to Color.Black, .78f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            }
            c.date?.let { HudText(it, size = 11.sp, spacing = 0.2.em) }
        }
    }
}
