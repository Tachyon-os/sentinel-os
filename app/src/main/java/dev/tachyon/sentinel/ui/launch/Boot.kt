package dev.tachyon.sentinel.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import dev.tachyon.sentinel.system.Sounds
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import dev.tachyon.sentinel.data.StartStyle
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.fill2
import kotlin.math.min
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.R
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Only the first start of the app's process boots; coming back to Sentinel later goes straight home. [replays] counts REPLAY THE START-UP taps. */
object Boot { var pending = true; val replays = mutableIntStateOf(0); var played = 0 }

/** The one status line under the name. */
fun bootStatus(signals: Int) = "CORE · SENSORS · SIGNALS ${signals.toString().padStart(2, '0')} · OK"

/**
 * The start-up, in the [style] set in SYSTEM › MOMENTS (RANDOM picks one for this start): the HORIZON mark arrives, the star lands,
 * then SENTINEL comes in letter by letter, the status and the unit. Then it fades to home as its [sound] settles. A tap skips to the end.
 * The mark is 240 dp wide (smaller on short screens) a little above the middle; the styles draw in those units, see [Stage].
 */
@Composable
fun BootSequence(unit: String, signals: Int, sound: Boolean = false, style: StartStyle = StartStyle.GATHER, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val energy = fill2()
    val data = stringResource(R.string.horizon_path)
    val kit = remember(data) { MarkKit(data) }
    val play = remember(style) { style.pick() }
    val (textAt, end) = kit.timing(play)
    val measurer = rememberTextMeasurer(); val font = LocalTextFont.current
    val time = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    var skip by remember { mutableStateOf(false) }
    var stream by remember { mutableIntStateOf(0) }
    LaunchedEffect(skip) {
        if (skip) { if (stream != 0) launch { Sounds.fadeOut(stream) }; time.snapTo(end) }
        else {
            // the sound is one file timed to the start-up: give it a moment to load on a cold start, then both begin together
            if (sound) { withTimeoutOrNull(400) { while (!Sounds.bootReady) delay(20) }; stream = Sounds.startUp() }
            time.animateTo(end, tween(end.toInt(), easing = LinearEasing))
        }
        fade.animateTo(0f, tween(340, easing = CubicBezierEasing(.23f, 1f, .32f, 1f)))
        onDone()
    }
    // read only while drawing, so the 3 s never recompose
    fun at(start: Float, length: Float) = part(time.value, start, length)
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(t.bg).testTag("boot").pointerInput(Unit) { detectTapGestures { skip = true } }) {
        val d = LocalDensity.current
        val wide = with(d) { maxWidth.toPx() }; val tall = with(d) { maxHeight.toPx() }
        // one stage unit in pixels: 1 dp, or less where 240 of them would crowd the screen
        val u = min(d.density, min(wide * .67f, tall * .36f) / 240)
        val stage = remember(kit, wide, tall, t, accent, energy, font) { Stage(kit, wide / u, tall / u, t.fg, t.bg, t.dim, accent, energy, measurer, font) }
        Canvas(Modifier.fillMaxSize()) { withTransform({ scale(u, u, Offset.Zero) }) { with(stage) { scene(play, time.value) } } }
        val sp = { v: Float -> with(d) { (v * u).toSp() } }; val dp = { v: Float -> with(d) { (v * u).toDp() } }
        Column(Modifier.align(Alignment.TopCenter).offset { IntOffset(0, ((tall / u * .44f + 118) * u).toInt()) }, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(dp(12f))) {
                "SENTINEL".forEachIndexed { i, c ->
                    HudText(c.toString(), Modifier.graphicsLayer { val p = at(textAt + i * 45f, 300f); alpha = p; translationY = (1f - p) * 8 * u },
                        size = sp(28f), display = true, spacing = 0.em)
                }
            }
            Spacer(Modifier.height(dp(16f)))
            HudText(bootStatus(signals), Modifier.graphicsLayer { alpha = at(textAt + 400f, 200f) }, size = sp(10f), color = t.dim, spacing = 0.16.em)
            Spacer(Modifier.height(dp(6f)))
            HudText("UNIT $unit ONLINE", Modifier.graphicsLayer { val p = at(textAt + 560f, 240f); alpha = p; translationY = (1f - p) * 4 * u }, size = sp(10f), color = accent, spacing = 0.16.em)
        }
        HudText("TAP TO SKIP", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp), size = 8.sp, color = t.line(.3f), spacing = 0.3.em)
    }
}

/** A small picture of a start-up style for settings: a moment that shows what it's about, or, when [live], the whole thing on a loop. */
@Composable
fun StartArt(style: StartStyle, live: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val energy = fill2()
    val data = stringResource(R.string.horizon_path)
    val kit = remember(data) { MarkKit(data) }
    val measurer = rememberTextMeasurer(); val font = LocalTextFont.current
    fun DrawScope.frame(s: StartStyle, at: Float) {
        drawRect(t.bg)
        val u = size.width / 360f
        withTransform({ scale(u, u, Offset.Zero) }) { with(Stage(kit, 360f, size.height / u, t.fg, t.bg, t.dim, accent, energy, measurer, font)) { scene(s, at) } }
    }
    val all = remember { StartStyle.entries.filter { it != StartStyle.RANDOM } }
    if (live && LocalMotion.current) {
        // RANDOM flicks through every style's picture; the others play from the start, hold the end a moment and go again
        val period = if (style == StartStyle.RANDOM) all.size * 1100f else kit.timing(style).second + 900f
        val clock by rememberInfiniteTransition(label = "start").animateFloat(0f, period, infiniteRepeatable(tween(period.toInt(), easing = LinearEasing)), label = "t")
        Canvas(Modifier.fillMaxSize()) {
            if (style == StartStyle.RANDOM) all[(clock / 1100).toInt().coerceIn(0, all.size - 1)].let { frame(it, kit.still(it)) } else frame(style, clock)
        }
    } else Canvas(Modifier.fillMaxSize()) { frame(style, kit.still(style)) }
}
