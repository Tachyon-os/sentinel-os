package dev.tachyon.sentinel.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Single-line HUD text: mono body font by default, the display font with [display]. */
@Composable
fun HudText(
    text: String, modifier: Modifier = Modifier, size: TextUnit = 11.sp, color: Color = LocalTokens.current.fg,
    spacing: TextUnit = 0.12.em, display: Boolean = false, style: TextStyle = TextStyle.Default, maxLines: Int = 1,
) = Text(
    text, modifier, color = color, fontSize = size, letterSpacing = spacing, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    fontFamily = if (display) LocalDisplayFont.current else LocalTextFont.current, style = style, softWrap = maxLines > 1,
)

/** Small dim caption, e.g. "LOCAL TIME". */
@Composable
fun Caption(text: String, modifier: Modifier = Modifier, color: Color = LocalTokens.current.dim) =
    HudText(text, modifier, size = 10.sp, color = color, spacing = 0.3.em)

/** Endless rotation in degrees; frozen at 0 when motion is off. */
@Composable
fun spin(periodMs: Int, reverse: Boolean = false): State<Float> {
    if (!LocalMotion.current) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition("spin").animateFloat(
        0f, if (reverse) -360f else 360f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), "spin",
    )
}

/** Diagonal hatch strip, the mockup's "////////" bar. */
@Composable
fun Hatch(modifier: Modifier = Modifier, color: Color = LocalTokens.current.fg, height: Dp = 5.dp) =
    Canvas(modifier.height(height).clipToBounds()) {
        val gap = 5.dp.toPx(); var x = -size.height
        while (x < size.width) { drawLine(color, Offset(x, size.height), Offset(x + size.height, 0f), 2.dp.toPx() / 1.4f); x += gap }
    }
