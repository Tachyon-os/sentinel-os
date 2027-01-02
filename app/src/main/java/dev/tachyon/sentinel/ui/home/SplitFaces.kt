package dev.tachyon.sentinel.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.StyleFace
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.faces.ClockState
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The palette's accent as it was outside SPLIT's accent card, where OnBlock turns the accent into the card's ink. */
internal val LocalSplitAccent = staticCompositionLocalOf { Color.Unspecified }

@Composable
internal fun splitAccent() = LocalSplitAccent.current.takeOrElse { LocalAccent.current }

/** A strong ease-out: quick to start, long to settle. */
internal val SplitOut = CubicBezierEasing(.23f, 1f, .32f, 1f)

internal val Chalk = Color(0xFFFBFAF2)
internal val Night = Color(0xFF0A0A0A)

/** 0 to 1 once, after [delay] ms, when this first shows; straight to 1 with motion off. Read it while drawing, so only the layer redraws. */
@Composable
internal fun intro(delay: Int = 0, ms: Int = 700): State<Float> {
    val motion = LocalMotion.current
    val a = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(ms, delay, SplitOut)) }
    return a.asState()
}

/** 0 to 1 over [ms], again and again while motion is on; null with it off. */
@Composable
internal fun beat(ms: Int, reverse: Boolean = false): State<Float>? = if (!LocalMotion.current) null
    else rememberInfiniteTransition("beat").animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing), if (reverse) RepeatMode.Reverse else RepeatMode.Restart), "beat")

private fun Int.pad() = toString().padStart(2, '0')

/** SPLIT's SECONDS: off, the faces leave the seconds out. */
val LocalSplitSecs = androidx.compose.runtime.compositionLocalOf { true }

/** SPLIT's six clocks, drawn at their own size on the accent card. */
@Composable
internal fun SplitFace(kit: HomeKit, face: StyleFace, c: ClockState) = when (face) {
    StyleFace.PILLS -> Pills(c)
    StyleFace.RINGS -> Rings(c)
    StyleFace.CARDS -> Cards(c)
    StyleFace.HORIZON -> Horizon(kit, c)
    StyleFace.STICKER -> Sticker(c)
    else -> Flaps(c)
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) =
    HudText(text, modifier, size = 7.5.sp, color = LocalTokens.current.dim, spacing = 0.24.em, raw = true)

private fun dayLine(c: ClockState) = "${c.dayName} · ${c.dayOfMonth.pad()} ${c.month}"

// ---------- FLAP: a split-flap board, each digit falling over in two steps

@Composable
private fun Flaps(c: ClockState) = Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    val accent = splitAccent()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(c.hh, c.mm).forEachIndexed { pair, digits ->
            if (pair == 1) Colon(14.dp)
            Box(Modifier.shadow(10.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Night).padding(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { digits.forEachIndexed { i, d -> Flap(d, 62.dp, 96.dp, 76.sp, (pair * 2 + i) * 90) } }
                // the hinge pins either side
                listOf(Alignment.CenterStart, Alignment.CenterEnd).forEach { Box(Modifier.align(it).size(6.dp).clip(CircleShape).background(accent)) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Caption(dayLine(c))
        if (LocalSplitSecs.current) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Caption("SEC")
            Row(Modifier.clip(RoundedCornerShape(7.dp)).background(Night).padding(3.dp), Arrangement.spacedBy(2.dp)) { c.ss.forEachIndexed { i, d -> Flap(d, 20.dp, 30.dp, 22.sp, i * 50) } }
        }
    }
}

/** One flap tile: on a change the old top half falls forward, then the new bottom half swings down over the old one. */
@Composable
internal fun Flap(d: Char, w: Dp, h: Dp, size: TextUnit, delay: Int) {
    val motion = LocalMotion.current
    // [shown] is the digit the tile shows whole; while [busy] it turns from [shown] to [d]
    var shown by remember { mutableStateOf(d) }
    var busy by remember { mutableStateOf(false) }
    val flip = remember { Animatable(0f) }
    LaunchedEffect(d) {
        if (d == shown) return@LaunchedEffect
        if (!motion) { shown = d; return@LaunchedEffect }
        // reset before turning busy, so the tile never draws a finished flip of the new digit first
        flip.snapTo(0f); busy = true
        flip.animateTo(1f, tween(520, delay, LinearEasing))
        shown = d; busy = false
    }
    val firstHalf by remember { derivedStateOf { flip.value < .5f } }
    Box(Modifier.size(w, h)) {
        if (!busy) { Half(shown, true, w, h, size); Half(shown, false, w, h, size) }
        else {
            // the new top waits behind the old top falling forward; then the new bottom swings down over the old one
            Half(d, true, w, h, size)
            Half(shown, false, w, h, size)
            if (firstHalf) Half(shown, true, w, h, size, Modifier.graphicsLayer { transformOrigin = TransformOrigin(.5f, 1f); rotationX = -180f * flip.value; cameraDistance = 14f * density })
            else Half(d, false, w, h, size, Modifier.graphicsLayer { transformOrigin = TransformOrigin(.5f, 0f); rotationX = 180f * (1f - flip.value); cameraDistance = 14f * density })
        }
    }
}

@Composable
private fun BoxScope.Half(d: Char, top: Boolean, w: Dp, h: Dp, size: TextUnit, modifier: Modifier = Modifier) {
    val r = w / 6
    val shape = if (top) RoundedCornerShape(r, r, 2.dp, 2.dp) else RoundedCornerShape(2.dp, 2.dp, r, r)
    Box(modifier.align(if (top) Alignment.TopCenter else Alignment.BottomCenter).size(w, h / 2 - .5.dp).clip(shape).background(if (top) Color(0xFF242424) else Color(0xFF1C1C1C))) {
        Box(Modifier.fillMaxWidth().wrapContentHeight(if (top) Alignment.Top else Alignment.Bottom, unbounded = true).height(h), Alignment.Center) {
            HudText("$d", size = size, color = Chalk, display = true, spacing = (-0.03).em, raw = true)
        }
    }
}

@Composable
private fun Colon(gap: Dp) = Column(verticalArrangement = Arrangement.spacedBy(gap)) {
    repeat(2) { Box(Modifier.size(12.dp).clip(CircleShape).background(LocalTokens.current.fg)) }
}

// ---------- PILLS: digits of pill-shaped channels pressed into the card, the ink flowing in and out

private val Segments = listOf("abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abcfgd")

/** Each segment's spot on a 50 × 86 digit, and whether it lies across (it fills left to right) or down (top to bottom). */
private val Spots = listOf(
    'a' to floatArrayOf(8f, 0f, 34f, 12f), 'b' to floatArrayOf(38f, 8f, 12f, 33f), 'c' to floatArrayOf(38f, 45f, 12f, 33f), 'd' to floatArrayOf(8f, 74f, 34f, 12f),
    'e' to floatArrayOf(0f, 45f, 12f, 33f), 'f' to floatArrayOf(0f, 8f, 12f, 33f), 'g' to floatArrayOf(8f, 37f, 34f, 12f),
)

@Composable
private fun Pills(c: ClockState) = Column(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        c.hh.forEach { PillDigit(it) }
        BreathingColon()
        c.mm.forEach { PillDigit(it) }
    }
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Caption(dayLine(c))
        if (LocalSplitSecs.current) { SecondsChannel(c.second, Modifier.weight(1f)); Caption("SEC ${c.ss}") } else Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun PillDigit(d: Char) {
    val ink = LocalTokens.current.fg
    val lit = Segments[d.digitToIntOrNull() ?: 8]
    val fills = Spots.mapIndexed { n, (s, _) -> animateFloatAsState(if (s in lit) 1f else 0f, tween(450, n * 35, SplitOut), label = "segment") }
    Canvas(Modifier.size(50.dp, 86.dp)) {
        val u = size.width / 50f
        Spots.forEachIndexed { n, (_, r) ->
            val k = fills[n].value
            val at = Offset(r[0] * u, r[1] * u); val full = Size(r[2] * u, r[3] * u); val corner = CornerRadius(6f * u)
            drawRoundRect(Color.Black.copy(alpha = .1f), at, full, corner)
            drawRoundRect(Color.Black.copy(alpha = .14f), at, Size(full.width, 1.5f * u), corner)
            val across = r[2] > r[3]
            val fill = if (across) Size(full.width * k, full.height) else Size(full.width, full.height * k)
            if (k > 0f) drawRoundRect(ink, at, fill, corner)
        }
    }
}

@Composable
private fun BreathingColon() {
    val ink = LocalTokens.current.fg
    val b = beat(2000)
    Column(Modifier.padding(horizontal = 3.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(2) { i ->
            Box(Modifier.size(12.dp).graphicsLayer {
                val k = .7f + .3f * cos(2 * PI * ((b?.value ?: 0f) + i * .5f)).toFloat()
                scaleX = k; scaleY = k; alpha = .4f + .6f * k
            }.clip(CircleShape).background(ink))
        }
    }
}

@Composable
private fun SecondsChannel(second: Int, modifier: Modifier) {
    val ink = LocalTokens.current.fg
    val fill = remember { Animatable(second / 60f) }
    LaunchedEffect(second) { if (second == 0) fill.snapTo(0f) else fill.animateTo(second / 60f, tween(1000, easing = LinearEasing)) }
    Canvas(modifier.height(8.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Color.Black.copy(alpha = .1f), cornerRadius = r)
        drawRoundRect(ink, size = Size(size.width * fill.value, size.height), cornerRadius = r)
    }
}

// ---------- RINGS: one ring through the day with the hour inside, one through the hour with the minutes

@Composable
private fun Rings(c: ClockState) = Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally)) {
    val pt = LocalPt.current
    Ring((c.hour24 * 60 + c.minute) / 1440f, c.hh, if (pt) "DO DIA" else "OF THE DAY")
    Ring((c.minute * 60 + c.second) / 3600f, c.mm, if (pt) "DA HORA" else "OF THE HOUR")
}

@Composable
private fun Ring(part: Float, text: String, label: String) = Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val ink = LocalTokens.current.fg
    val grow = intro(500, 1300)
    val k = animateFloatAsState(part, tween(if (part < .001f) 0 else 1000, easing = LinearEasing), label = "ring")
    Box(Modifier.size(116.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 16.dp.toPx(); val inset = w / 2 + 2.dp.toPx(); val box = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(Color.Black.copy(alpha = .12f), 0f, 360f, false, Offset(inset, inset), box, style = Stroke(w))
            val sweep = 360f * k.value * grow.value
            // a soft shadow a little under the arc, so it sits raised off the card
            drawArc(Color.Black.copy(alpha = .22f), -90f, sweep, false, Offset(inset, inset + 2.dp.toPx()), box, style = Stroke(w + 1.dp.toPx(), cap = StrokeCap.Round))
            drawArc(ink, -90f, sweep, false, Offset(inset, inset), box, style = Stroke(w, cap = StrokeCap.Round))
        }
        HudText(text, size = 38.sp, color = ink, display = true, spacing = (-0.04).em, raw = true)
    }
    Caption(label)
}

// ---------- CARDS: hours on a dark card, minutes on a light one, a new minute card sliding in

@Composable
private fun Cards(c: ClockState) = Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
    val pt = LocalPt.current
    NumberCard(c.hh, Night, Chalk, if (pt) "HORAS" else "HRS", dayLine(c))
    key(c.mm) {
        val a = intro(0, 700)
        Box(Modifier.graphicsLayer { translationX = (1f - a.value) * 60.dp.toPx(); alpha = a.value; scaleX = .92f + .08f * a.value; scaleY = scaleX }) {
            NumberCard(c.mm, Chalk, Night, "MIN", if (LocalSplitSecs.current) "SEC ${c.ss}" else "")
        }
    }
}

@Composable
private fun NumberCard(text: String, ground: Color, ink: Color, top: String, bottom: String) =
    Box(Modifier.size(152.dp, 138.dp).shadow(10.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp)).background(ground)) {
        HudText(text, Modifier.align(Alignment.Center), size = 88.sp, color = ink, display = true, spacing = (-0.05).em, raw = true)
        HudText(top, Modifier.align(Alignment.TopStart).padding(16.dp), size = 7.sp, color = ink.copy(alpha = .55f), spacing = 0.22.em, raw = true)
        HudText(bottom, Modifier.align(Alignment.BottomStart).padding(16.dp), size = 7.sp, color = ink.copy(alpha = .55f), spacing = 0.22.em, raw = true)
    }

// ---------- HORIZON: a little landscape in a dark window, the sun moving along its path through the day

@Composable
private fun Horizon(kit: HomeKit, c: ClockState) {
    val accent = splitAccent(); val pt = LocalPt.current
    val w = kit.atmos?.weather
    fun minuteOf(ms: Long?, fallback: Int) = ms?.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).let { z -> z.hour * 60 + z.minute } } ?: fallback
    val rise = minuteOf(w?.sunrise, 6 * 60); val set = minuteOf(w?.sunset, 18 * 60)
    val now = c.hour24 * 60 + c.minute
    // by day the sun crosses from sunrise to sunset; by night the moon crosses from sunset to the next sunrise
    val day = now in rise until set
    val f = if (day) (now - rise).toFloat() / (set - rise).coerceAtLeast(1) else ((now - set + 1440) % 1440).toFloat() / (1440 - (set - rise)).coerceAtLeast(1)
    val up = intro(400, 1200)
    val drift = beat(16000, reverse = true)
    val left = if (day) set - now else (rise - now + 1440) % 1440
    Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(136.dp).shadow(10.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(Night)) {
        Canvas(Modifier.fillMaxSize()) {
            val W = size.width; val H = size.height; val u = H / 136f
            listOf(.76f to 22f, .86f to 38f, .91f to 16f, .65f to 30f).forEach { (x, y) -> drawCircle(Chalk.copy(alpha = .45f), 1.2f * u, Offset(W * x, y * u)) }
            val sky = Path().apply { moveTo(24 * u, 104 * u); quadraticTo(W / 2, -28 * u, W - 24 * u, 104 * u) }
            drawPath(sky, Chalk.copy(alpha = .22f), style = Stroke(1.2f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * u, 5 * u))))
            // the sun on that curve, risen out of the hills as the face shows
            val x = 24 * u + (W - 48 * u) * f; val y = 104 * u - 66 * u * sin(PI * f).toFloat() + (1f - up.value) * 70 * u
            if (day) { drawCircle(accent.copy(alpha = .18f), 26 * u, Offset(x, y)); drawCircle(accent.copy(alpha = .3f), 17 * u, Offset(x, y)); drawCircle(Chalk, 10 * u, Offset(x, y)) }
            else { drawCircle(Chalk.copy(alpha = .08f), 20 * u, Offset(x, y)); drawCircle(Chalk, 9 * u, Offset(x, y)); drawCircle(Night, 8 * u, Offset(x + 4 * u, y - 2 * u)) }
            val dx = ((drift?.value ?: .5f) - .5f) * 40 * u
            drawRoundRect(Chalk.copy(alpha = .14f), Offset(60 * u + dx, 36 * u), Size(34 * u, 9 * u), CornerRadius(4.5f * u))
            drawRoundRect(Chalk.copy(alpha = .14f), Offset(72 * u + dx, 30 * u), Size(20 * u, 9 * u), CornerRadius(4.5f * u))
            drawRoundRect(Chalk.copy(alpha = .1f), Offset(W * .6f - dx, 58 * u), Size(26 * u, 7 * u), CornerRadius(3.5f * u))
            fun hill(y0: Float, a: Float, b: Float, alpha: Float) = drawPath(Path().apply {
                moveTo(0f, H); lineTo(0f, y0 * u); quadraticTo(W * .25f, (y0 - a) * u, W * .5f, (y0 - 2) * u); quadraticTo(W * .75f, (y0 + b) * u, W, (y0 - 6) * u); lineTo(W, H); close()
            }, accent.copy(alpha = alpha))
            hill(102f, 18f, 8f, .35f); hill(114f, 16f, 10f, .6f); hill(124f, 10f, 6f, 1f)
        }
        Column(Modifier.padding(start = 18.dp, top = 14.dp)) {
            HudText("${c.hh}:${c.mm}", size = 44.sp, color = Chalk, display = true, spacing = (-0.04).em, raw = true)
            HudText(if (day) (if (pt) "${left / 60} H ${left % 60} MIN DE LUZ" else "${left / 60} H ${left % 60} MIN OF LIGHT") else if (pt) "SOL EM ${left / 60} H ${left % 60} MIN" else "SUNRISE IN ${left / 60} H ${left % 60} MIN", Modifier.padding(top = 5.dp), size = 7.sp, color = Chalk.copy(alpha = .6f), spacing = 0.22.em, raw = true)
        }
        val under = dev.tachyon.sentinel.ui.onColor(accent)
        HudText("${(rise / 60).pad()}:${(rise % 60).pad()}", Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 6.dp), size = 6.5.sp, color = under, spacing = 0.2.em, raw = true)
        HudText("${(set / 60).pad()}:${(set % 60).pad()}", Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 6.dp), size = 6.5.sp, color = under, spacing = 0.2.em, raw = true)
    }
}

// ---------- STICKER: the time printed on a light sticker slapped onto the card

@Composable
private fun Sticker(c: ClockState) = Box(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), Alignment.Center) {
    val a = intro(300, 600); val pt = LocalPt.current
    Box(Modifier.width(252.dp).graphicsLayer { rotationZ = 8f - 12f * a.value; scaleX = 1.25f - .25f * a.value; scaleY = scaleX; alpha = a.value }
        .shadow(12.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Chalk)) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                HudText(if (pt) "HORA LOCAL" else "LOCAL TIME", size = 7.5.sp, color = Night.copy(alpha = .6f), spacing = 0.22.em, raw = true)
                HudText(dayLine(c), size = 7.5.sp, color = Night.copy(alpha = .6f), spacing = 0.22.em, raw = true)
            }
            HudText("${c.hh}:${c.mm}", Modifier.padding(top = 4.dp), size = 76.sp, color = Night, display = true, spacing = (-0.05).em, raw = true)
        }
        // the peeled corner
        Canvas(Modifier.align(Alignment.BottomEnd).size(30.dp)) {
            drawPath(Path().apply { moveTo(size.width, 0f); lineTo(0f, size.height); lineTo(0f, 0f); close() }, Color(0xFFD9D6CC))
            drawLine(Color.Black.copy(alpha = .12f), Offset(size.width, 0f), Offset(0f, size.height), 1.dp.toPx())
        }
    }
}
