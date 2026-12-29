package dev.tachyon.sentinel.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.saverLevelAt
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

private const val PACE = 1.6f
private val InOut = CubicBezierEasing(.65f, 0f, .35f, 1f)
private val Out = CubicBezierEasing(.23f, 1f, .32f, 1f)
private val Land = CubicBezierEasing(.34f, 1.4f, .64f, 1f)

/**
 * BATTERY SAVER, in the style of the start-up: the screen goes black, a battery draws itself in the middle, fills and then
 * drains in the accent down to [level], BATTERY SAVER comes in letter by letter, then what it turns off; it fades to the
 * plain black home. With [back] (charging again) it plays short and backwards: the battery fills up as the wallpaper returns.
 * A tap skips to the end; with [animate] off it shows the last frame for a moment.
 */
@Composable
fun SaverScene(level: Int, back: Boolean, animate: Boolean = true, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val end = if (back) 900f else 2050f
    val time = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    var skip by remember { mutableStateOf(false) }
    LaunchedEffect(skip) {
        if (!skip) fade.animateTo(1f, tween(if (back) 200 else (220 * PACE).toInt(), easing = Out))
        if (skip || !animate) { fade.snapTo(1f); time.snapTo(end); if (!skip) kotlinx.coroutines.delay(1400) }
        else time.animateTo(end, tween((end * (if (back) 1f else PACE)).toInt(), easing = LinearEasing))
        fade.animateTo(0f, tween(if (back) 420 else 340, easing = Out))
        onDone()
    }
    // how far one part has got, from its start for its length, through its curve
    fun part(start: Float, length: Float, curve: Easing = Out) = curve.transform(((time.value - start) / length).coerceIn(0f, 1f))
    val shown by remember(level, back) {
        derivedStateOf { if (back) saverLevelAt(level, part(150f, 700f, InOut), filling = true) else if (time.value < 700f) 100 else saverLevelAt(level, part(700f, 900f, InOut), filling = false) }
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(Color.Black).testTag("saverScene").pointerInput(Unit) { detectTapGestures { skip = true } }) {
        Column(Modifier.align(BiasAlignment(0f, .1f)).graphicsLayer { val g = if (back) 1f else .97f + .03f * part(0f, 700f); scaleX = g; scaleY = g },
            horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(118.dp, 62.dp)) {
                val w = 3.2.dp.toPx(); val body = Size(size.width * 102f / 118f, size.height - w); val r = 14.dp.toPx()
                val outline = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(w / 2, w / 2, body.width, body.height + w / 2, CornerRadius(r))) }
                // the outline traces itself round, then the nub, then the fill lands
                val traced = if (back) 1f else part(80f, 520f, InOut)
                if (traced > 0f) {
                    val m = PathMeasure().apply { setPath(outline, false) }
                    val drawn = Path().also { m.getSegment(0f, m.length * traced, it, true) }
                    drawPath(drawn, t.fg, style = Stroke(w, cap = StrokeCap.Round))
                }
                val nubX = size.width - w / 2
                drawLine(t.fg.copy(alpha = if (back) 1f else part(560f, 160f)), Offset(nubX, size.height * .35f), Offset(nubX, size.height * .65f), w, StrokeCap.Round)
                val pop = if (back) 1f else part(560f, 260f, Land)
                val inset = 8.dp.toPx(); val full = body.width - inset * 2 + w / 2; val tall = body.height - inset * 2 + w / 2
                if (pop > 0f) { val h = tall * pop; drawRoundRect(accent.copy(alpha = pop.coerceAtMost(1f)), Offset(inset, inset + (tall - h) / 2), Size(full * shown / 100f, h), CornerRadius(7.dp.toPx())) }
            }
            Spacer(Modifier.height(18.dp))
            HudText("$shown%", Modifier.graphicsLayer { alpha = if (back) 1f else part(600f, 200f) }, size = 15.sp, display = true, color = accent, spacing = 0.02.em, raw = true)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                dev.tachyon.sentinel.data.tr("BATTERY SAVER").forEachIndexed { i, c ->
                    HudText(c.toString(), Modifier.graphicsLayer { val p = if (back) 1f else part(820f + i * 35f, 300f); alpha = p; translationY = (1f - p) * 8.dp.toPx() },
                        size = 16.sp, display = true, spacing = 0.em, raw = true)
                }
            }
            Spacer(Modifier.height(16.dp))
            HudText(if (back) "CHARGING · WALLPAPER AND ANIMATION ARE BACK" else "NO WALLPAPER · NO ANIMATION · UNTIL YOU CHARGE",
                Modifier.graphicsLayer { alpha = part(if (back) 100f else 1250f, 200f) }, size = 10.sp, color = t.dim, spacing = 0.16.em, maxLines = 2)
        }
        HudText("TAP TO SKIP", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp), size = 8.sp, color = t.line(.3f), spacing = 0.3.em)
    }
}
