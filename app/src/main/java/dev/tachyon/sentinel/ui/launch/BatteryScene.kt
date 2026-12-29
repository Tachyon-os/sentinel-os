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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.saverLevelAt
import dev.tachyon.sentinel.data.tr
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.home.chargeEta
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.fill2
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val InOut = CubicBezierEasing(.65f, 0f, .35f, 1f)
private val Out = CubicBezierEasing(.23f, 1f, .32f, 1f)
private val Land = CubicBezierEasing(.34f, 1.4f, .64f, 1f)
private val Rush = CubicBezierEasing(.55f, 0f, 1f, .45f)
private val Fold = CubicBezierEasing(.5f, 0f, .75f, 0f)
private val Ink = Color(0xFF0B0B0C)

/**
 * The battery's moments, each a short scene in the start-up's style over black: SAVER when the stripped-down look takes
 * over (it drains to what is left), SAVER_OFF when charging ends it (sparks gather into the battery), CHARGING on
 * plugging in (it fills to the level) and FULL at 100% (the bolt folds into a check). [end] is in the timeline's ms,
 * played [pace] times slower.
 */
enum class BatteryMoment(val end: Float, val pace: Float, val fadeOut: Int) {
    SAVER(2050f, 1.6f, 340), SAVER_OFF(2300f, 1f, 450), CHARGING(2350f, 1.4f, 360), FULL(2700f, 1f, 450)
}

/**
 * Plays [moment] for a battery at [level], with [minutes] to full when charging. The battery fills in the accent and the
 * energy (bolt, sparks, light) runs in the second accent. A tap skips to the end; with [animate] off the last frame shows
 * for a moment.
 */
@Composable
fun BatteryScene(moment: BatteryMoment, level: Int, minutes: Long? = null, animate: Boolean = true, onDone: () -> Unit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val energy = fill2()
    val time = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    var skip by remember { mutableStateOf(false) }
    LaunchedEffect(skip) {
        if (!skip) fade.animateTo(1f, tween((220 * moment.pace).toInt(), easing = Out))
        if (skip || !animate) { fade.snapTo(1f); time.snapTo(moment.end); if (!skip) kotlinx.coroutines.delay(1400) }
        else time.animateTo(moment.end, tween((moment.end * moment.pace).toInt(), easing = LinearEasing))
        fade.animateTo(0f, tween(moment.fadeOut, easing = Out))
        onDone()
    }
    // how far one part has got, from its start for its length, through its curve
    fun part(start: Float, length: Float, curve: Easing = Out) = curve.transform(((time.value - start) / length).coerceIn(0f, 1f))
    val shown by remember(moment, level) {
        derivedStateOf {
            when (moment) {
                BatteryMoment.SAVER -> if (time.value < 700f) 100 else saverLevelAt(level, part(700f, 900f, InOut), filling = false)
                BatteryMoment.CHARGING -> (level * part(560f, 800f, InOut)).toInt()
                BatteryMoment.FULL -> 100
                BatteryMoment.SAVER_OFF -> level
            }
        }
    }
    // the sparks that gather into the battery when the saver ends: their edge, where along it, when, how long, how big
    val sparks = remember { Random(7).let { r -> List(46) { i -> Spark(i % 4, r.nextFloat(), 150f + r.nextFloat() * 900f, 520f + r.nextFloat() * 240f, 1.4f + r.nextFloat() * 1.8f) } } }
    val (title, line) = when (moment) {
        BatteryMoment.SAVER -> "BATTERY SAVER" to "NO WALLPAPER · NO ANIMATION · UNTIL YOU CHARGE"
        BatteryMoment.SAVER_OFF -> "CHARGING" to "WALLPAPER AND ANIMATION ARE BACK"
        BatteryMoment.CHARGING -> "CHARGING" to chargeEta(level, minutes)
        BatteryMoment.FULL -> "FULLY CHARGED" to "100% · UNPLUG WHENEVER YOU LIKE"
    }
    val (titleAt, lineAt) = when (moment) {
        BatteryMoment.SAVER -> 820f to 1250f
        BatteryMoment.SAVER_OFF -> 1250f to 1550f
        BatteryMoment.CHARGING -> 900f to 1300f
        BatteryMoment.FULL -> 1050f to 1550f
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(Color.Black).testTag("batteryScene").pointerInput(Unit) { detectTapGestures { skip = true } }) {
        // SAVER_OFF: sparks from every edge stream into the battery, faster as they go
        if (moment == BatteryMoment.SAVER_OFF) Canvas(Modifier.fillMaxSize()) {
            val to = Offset(size.width / 2, size.height * .55f - 40.dp.toPx())
            for (s in sparks) {
                val p = ((time.value - s.delay) / s.length).coerceIn(0f, 1f)
                if (p <= 0f || p >= 1f) continue
                val from = when (s.side) {
                    0 -> Offset(s.u * size.width, -10f); 1 -> Offset(size.width + 10f, s.u * size.height)
                    2 -> Offset(s.u * size.width, size.height + 10f); else -> Offset(-10f, s.u * size.height)
                }
                drawCircle(if (s.r > 2.6f) Color.White else energy, s.r.dp.toPx(), from + (to - from) * Rush.transform(p), alpha = (p / .08f).coerceAtMost(1f) * .95f)
            }
        }
        Column(Modifier.align(BiasAlignment(0f, .1f)).graphicsLayer {
            val g = when (moment) {
                BatteryMoment.SAVER, BatteryMoment.CHARGING -> .97f + .03f * part(0f, 700f)
                BatteryMoment.FULL -> 1f + .06f * bump(part(920f, 520f, LinearEasing))
                BatteryMoment.SAVER_OFF -> 1f
            }
            scaleX = g; scaleY = g
        }, horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(118.dp, 62.dp)) { drawBattery(this, moment, shown, ::part, t.fg, accent, energy) }
            Spacer(Modifier.height(18.dp))
            HudText("$shown%", Modifier.graphicsLayer { alpha = when (moment) { BatteryMoment.SAVER -> part(600f, 200f); BatteryMoment.CHARGING -> part(540f, 200f); else -> 1f } },
                size = 15.sp, display = true, color = accent, spacing = 0.02.em, raw = true)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                tr(title).forEachIndexed { i, c ->
                    HudText(c.toString(), Modifier.graphicsLayer { val p = part(titleAt + i * 35f, 300f); alpha = p; translationY = (1f - p) * 8.dp.toPx() },
                        size = 16.sp, display = true, spacing = 0.em, raw = true)
                }
            }
            Spacer(Modifier.height(16.dp))
            HudText(line, Modifier.graphicsLayer { alpha = part(lineAt, 200f) }, size = 10.sp, color = t.dim, spacing = 0.16.em, maxLines = 2)
        }
        // FULL: two rings of light and a ring of sparks open out from the battery
        if (moment == BatteryMoment.FULL) Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * .55f - 40.dp.toPx())
            for (i in 0..1) {
                val p = part(950f + i * 180f, 900f)
                if (p <= 0f || p >= 1f) continue
                val g = 1f + 2.2f * p; val w = 60.dp.toPx() * g; val h = 34.dp.toPx() * g
                drawRoundRect(energy, Offset(c.x - w, c.y - h), Size(w * 2, h * 2), CornerRadius(22.dp.toPx() * g), alpha = .9f * (1 - p), style = Stroke(2.dp.toPx()))
            }
            val p = part(1000f, 900f)
            if (p in .01f..0.99f) for (i in 0 until 14) {
                val a = i / 14f * 2 * PI.toFloat(); val d = (70f + 60f * p).dp.toPx()
                drawCircle(if (i % 2 == 0) accent else energy, 2.2.dp.toPx(), c + Offset(cos(a) * d, sin(a) * d * .7f), alpha = if (p < .2f) p / .2f else 1 - (p - .2f) / .8f)
            }
        }
        HudText("TAP TO SKIP", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp), size = 8.sp, color = t.line(.3f), spacing = 0.3.em)
    }
}

private class Spark(val side: Int, val u: Float, val delay: Float, val length: Float, val r: Float)

/** The battery: an outline that traces itself where the moment asks, the nub, the fill at [shown], then the bolt or the check. */
private fun drawBattery(d: DrawScope, moment: BatteryMoment, shown: Int, part: (Float, Float, Easing) -> Float, line: Color, fill: Color, energy: Color) = with(d) {
    fun p(start: Float, length: Float, curve: Easing = Out) = part(start, length, curve)
    val w = 3.2.dp.toPx(); val body = Size(size.width * 102f / 118f, size.height - w); val r = 14.dp.toPx()
    val outline = Path().apply { addRoundRect(RoundRect(w / 2, w / 2, body.width, body.height + w / 2, CornerRadius(r))) }
    // the outline glows as the gathered sparks arrive
    if (moment == BatteryMoment.SAVER_OFF) drawPath(outline, energy.copy(alpha = .35f * p(1100f, 500f)), style = Stroke(w * 3))
    val traced = when (moment) { BatteryMoment.SAVER -> p(80f, 520f, InOut); BatteryMoment.CHARGING -> p(60f, 480f, InOut); else -> 1f }
    if (traced > 0f) {
        val m = PathMeasure().apply { setPath(outline, false) }
        drawPath(Path().also { m.getSegment(0f, m.length * traced, it, true) }, line, style = Stroke(w, cap = StrokeCap.Round))
    }
    val nub = when (moment) { BatteryMoment.SAVER -> p(560f, 160f); BatteryMoment.CHARGING -> p(500f, 160f); else -> 1f }
    drawLine(line.copy(alpha = nub), Offset(size.width - w / 2, size.height * .35f), Offset(size.width - w / 2, size.height * .65f), w, StrokeCap.Round)
    val inset = 8.dp.toPx(); val full = body.width - inset * 2 + w / 2; val tall = body.height - inset * 2 + w / 2
    val pop = when (moment) { BatteryMoment.SAVER -> p(560f, 260f, Land); BatteryMoment.CHARGING -> p(520f, 120f); else -> 1f }
    // the fill brightens for a beat each time charge arrives
    val beat = if (moment == BatteryMoment.SAVER_OFF) (0..3).maxOf { i -> bump(p(500f + i * 240f, 380f, LinearEasing)) } else 0f
    val filled = full * (if (moment == BatteryMoment.FULL) .92f + .08f * p(250f, 500f, InOut) else shown / 100f)
    if (pop > 0f) {
        val h = tall * pop
        drawRoundRect(lighter(fill, beat * .5f).copy(alpha = pop.coerceAtMost(1f)), Offset(inset, inset + (tall - h) / 2), Size(filled, h), CornerRadius(7.dp.toPx()))
    }
    // a light sweeps once across the fill
    val sweepAt = when (moment) { BatteryMoment.SAVER_OFF -> 1260f; BatteryMoment.CHARGING -> 1500f; BatteryMoment.FULL -> 1250f; else -> -1f }
    val sweep = if (sweepAt < 0f) 0f else p(sweepAt, 700f, InOut)
    if (sweep in .01f..0.99f) clipPath(Path().apply { addRoundRect(RoundRect(inset, inset, inset + filled, inset + tall, CornerRadius(7.dp.toPx()))) }) {
        val x = -40.dp.toPx() + (full + 80.dp.toPx()) * sweep
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, energy.copy(alpha = .8f), Color.Transparent), x, x + 34.dp.toPx()), Offset(x, 0f), Size(34.dp.toPx(), size.height))
    }
    val k = size.width / 118f
    // the bolt: in the energy color with a dark edge, so it shows on the fill and on the empty part; at FULL it folds away
    val boltIn = when (moment) { BatteryMoment.SAVER_OFF -> p(200f, 340f, Land); BatteryMoment.CHARGING -> p(1200f, 340f, Land); BatteryMoment.FULL -> 1f; else -> 0f }
    val boltOut = if (moment == BatteryMoment.FULL) p(700f, 260f, Fold) else 0f
    if (boltIn > 0f && boltOut < 1f) translate(54f * k, 31f * k) {
        rotate(-40f * boltOut, Offset.Zero) {
            scale((.3f + .7f * boltIn) * (1 - .8f * boltOut), Offset.Zero) {
                val bolt = Path().apply { moveTo(3f * k, -18f * k); lineTo(-10f * k, 3f * k); lineTo(1f * k, 3f * k); lineTo(-3f * k, 18f * k); lineTo(11f * k, -4f * k); lineTo(0f, -4f * k); close() }
                val a = boltIn.coerceAtMost(1f) * (1 - boltOut)
                drawPath(bolt, energy.copy(alpha = a))
                drawPath(bolt, Ink.copy(alpha = a), style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
            }
        }
    }
    // FULL: a check draws itself where the bolt was
    val ck = if (moment == BatteryMoment.FULL) p(900f, 380f) else 0f
    if (ck > 0f) {
        val check = Path().apply { moveTo(38f * k, 31f * k); lineTo(49f * k, 42f * k); lineTo(71f * k, 20f * k) }
        val m = PathMeasure().apply { setPath(check, false) }
        drawPath(Path().also { m.getSegment(0f, m.length * ck, it, true) }, Ink, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** 0, up to 1 and back to 0 as [p] runs from 0 to 1. */
private fun bump(p: Float) = if (p <= 0f || p >= 1f) 0f else sin(PI.toFloat() * p)

private fun lighter(c: Color, k: Float) = Color(c.red + (1 - c.red) * k, c.green + (1 - c.green) * k, c.blue + (1 - c.blue) * k, c.alpha)
