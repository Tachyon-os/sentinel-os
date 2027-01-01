package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.clockText
import dev.tachyon.sentinel.data.tr
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.fill2
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// The 1.4 looks: ORRERY, TICKET, WATERFALL, TYPE and VIAL. Each draws the live levels its own way through [Viz]'s draw hook.

private const val TAU = (2 * PI).toFloat()
private fun FloatArray.avg(from: Int, to: Int): Float { var s = 0f; for (i in from until min(to, size)) s += this[i]; return s / max(1, min(to, size) - from) }
private fun hash(n: Int): Float { val x = sin(n * 127.1 + 311.7) * 43758.5453; return (x - kotlin.math.floor(x)).toFloat() }
private fun now() = SystemClock.uptimeMillis().toFloat()

/** Text drawn on a canvas at [at] (its top left), [size] in sp. */
private fun DrawScope.label(m: TextMeasurer, text: String, at: Offset, color: Color, size: Float, font: FontFamily, alpha: Float = 1f, spacing: Float = .16f) {
    if (text.isEmpty() || alpha <= 0f) return
    drawText(m, text, at, TextStyle(color = color.copy(alpha = color.alpha * alpha.coerceIn(0f, 1f)), fontSize = size.sp, fontFamily = font, letterSpacing = spacing.em))
}

/** The cover clipped to a circle, or soft rings when the song has none. */
private fun DrawScope.disc(art: ImageBitmap?, c: Offset, r: Float, fallback: Color) {
    val circle = Path().apply { addOval(Rect(c, r)) }
    clipPath(circle) {
        if (art != null) drawImage(art, IntOffset.Zero, IntSize(art.width, art.height), IntOffset((c.x - r).toInt(), (c.y - r).toInt()), IntSize((2 * r).toInt(), (2 * r).toInt()), filterQuality = FilterQuality.Medium)
        else { drawCircle(fallback.copy(alpha = .25f), r, c); var k = r * .3f; while (k < r) { drawCircle(fallback.copy(alpha = .2f), k, c, style = Stroke(1.dp.toPx())); k += 8.dp.toPx() } }
    }
}

// ---------- ORRERY

/** The song is a planet going once round the sun, which is the cover; the next song orbits further out. Tap the sun to pause, drag the planet to seek, tap the outer planet to skip. */
@Composable
internal fun ColumnScope.OrreryPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val a = LocalAccent.current; val b = fill2()
    val at = rememberElapsed(track); val art = remember(track.art) { track.art?.asImageBitmap() }
    val m = rememberTextMeasurer(); val font = LocalTextFont.current
    var drag by remember { mutableStateOf<Float?>(null) }
    val p = drag ?: track.progress(at)
    val seek = track.seeker(preview); val media by rememberUpdatedState(onMedia)
    // where things were drawn last frame, for the taps: planet x, y; sun x, y, r; outer planet x, y
    val spots = remember { FloatArray(7) }
    LookHeader(track, onClose)
    fun ellipse(w: Float, h: Float) = Triple(Offset(w / 2, h * .46f), w * .36f, w * .36f * .42f)
    fun point(c: Offset, rx: Float, ry: Float, q: Float, k: Float = 1f): Offset {
        val an = -PI.toFloat() / 2 + q * TAU; val x = cos(an) * rx * k; val y = sin(an) * ry * k; val tl = -.18f
        return Offset(c.x + x * cos(tl) - y * sin(tl), c.y + x * sin(tl) + y * cos(tl))
    }
    Viz(s ?: Settings(), track.playing, Modifier.fillMaxWidth().height(330.dp).testTag("orrery")
        .pointerInput(seek) {
            detectDragGestures(onDragStart = { o -> if (seek != null && hypot(o.x - spots[0], o.y - spots[1]) < 28.dp.toPx()) drag = p },
                onDragEnd = { drag?.let { seek?.invoke(it) }; drag = null }, onDragCancel = { drag = null }) { change, _ ->
                if (drag == null) return@detectDragGestures
                val (c, rx, ry) = ellipse(size.width.toFloat(), size.height.toFloat()); val d = change.position - c; val tl = .18f
                val ux = d.x * cos(tl) - d.y * sin(tl); val uy = d.x * sin(tl) + d.y * cos(tl)
                var an = atan2(uy / ry, ux / rx) + PI.toFloat() / 2; if (an < 0) an += TAU; drag = an / TAU
            }
        }
        .pointerInput(Unit) {
            detectTapGestures { o ->
                if (hypot(o.x - spots[2], o.y - spots[3]) < spots[4]) media(MediaAction.TOGGLE)
                else if (hypot(o.x - spots[5], o.y - spots[6]) < 22.dp.toPx()) media(MediaAction.NEXT)
            }
        }, preview = preview, bands = 32) { l, _, _ ->
        val (c, rx, ry) = ellipse(size.width, size.height); val time = now(); val dp = 1.dp.toPx()
        for (i in 0 until 50) drawCircle(t.fg.copy(alpha = .12f + .12f * sin(time * .002f + i)), .7f * dp, Offset(hash(i) * size.width, hash(i + 9) * size.height * .9f))
        // the outer orbits; the first holds the next song
        listOf(1.55f, 1.95f, 2.35f).forEachIndexed { j, k ->
            withTransform({ translate(c.x, c.y); rotate(-.18f * 180 / PI.toFloat(), Offset.Zero) }) { drawOval(t.fg.copy(alpha = .1f), Offset(-rx * k * .62f, -ry * k * .62f), Size(2 * rx * k * .62f, 2 * ry * k * .62f), style = Stroke(dp)) }
            val q = (j * .31f + time * .00004f * (3 - j)) % 1f; val o = point(c, rx, ry, q, k * .62f)
            drawCircle(if (j == 0 && track.next.isNotBlank()) b else t.dim, (4 - j * .6f) * dp, o)
            if (j == 0) { spots[5] = o.x; spots[6] = o.y
                if (track.next.isNotBlank()) { val nm = track.next.uppercase().take(18); val left = o.x > size.width - 90 * dp
                    label(m, nm, Offset(if (left) o.x - 8 * dp - nm.length * 6 * dp else o.x + 8 * dp, o.y - 6 * dp), t.dim, 8f, font) } }
        }
        withTransform({ translate(c.x, c.y); rotate(-.18f * 180 / PI.toFloat(), Offset.Zero) }) {
            drawOval(t.fg.copy(alpha = .3f), Offset(-rx, -ry), Size(2 * rx, 2 * ry), style = Stroke(dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * dp, 4 * dp))))
            drawArc(a, -90f, 360f * p, false, Offset(-rx, -ry), Size(2 * rx, 2 * ry), style = Stroke(2.5f * dp, cap = StrokeCap.Round))
        }
        // a notch for every minute
        if (track.duration > 0) { var mn = 0
            while (mn * 60_000L < track.duration) { val q = mn * 60_000f / track.duration; drawLine(t.fg.copy(alpha = .45f), point(c, rx, ry, q), point(c, rx, ry, q, 1.08f), dp); mn++ } }
        val kick = l.avg(0, 4); val r = 46 * dp * (1 + kick * .06f)
        drawCircle(Brush.radialGradient(listOf(a.copy(alpha = .3f + kick * .3f), Color.Transparent), c, r * 2.2f), r * 2.2f, c)
        disc(art, c, r, t.fg); spots[2] = c.x; spots[3] = c.y; spots[4] = r
        if (!track.playing) { drawCircle(t.bg.copy(alpha = .55f), r, c); drawRect(t.fg, c + Offset(-8 * dp, -10 * dp), Size(5 * dp, 20 * dp)); drawRect(t.fg, c + Offset(3 * dp, -10 * dp), Size(5 * dp, 20 * dp)) }
        val o = point(c, rx, ry, p); spots[0] = o.x; spots[1] = o.y
        drawCircle(b.copy(alpha = .35f), 12 * dp, o); drawCircle(b, (7 + if (drag != null) 3 else 0) * dp, o)
        rotate(-23f, o) { drawOval(t.fg.copy(alpha = .7f), o - Offset(13 * dp, 4 * dp), Size(26 * dp, 8 * dp), style = Stroke(dp)) }
        label(m, clockText(if (drag != null) (p * track.duration).toLong() else at), o + Offset(14 * dp, -20 * dp), t.fg, 9f, font)
    }
    Title(track)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Control(MediaAction.PREV, track.playing, 52.dp, onMedia, round = true)
        Control(MediaAction.TOGGLE, track.playing, 52.dp, onMedia, filled = true, round = true)
        Control(MediaAction.NEXT, track.playing, 52.dp, onMedia, round = true)
    }
    Caption("TAP THE SUN TO PAUSE · DRAG THE PLANET TO SEEK")
    OpenApp(track, onOpen)
}

// ---------- TICKET

private val Ink = Color(0xFF111111)

/** The song as a boarding pass: the plane flies the route as it plays, the stub's barcode is the live sound, and tearing the stub skips. */
@Composable
internal fun ColumnScope.TicketPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val a = LocalAccent.current
    val at = rememberElapsed(track); val p = track.progress(at)
    val scope = rememberCoroutineScope(); val tear = remember { Animatable(0f) }
    fun code(x: String) = x.uppercase().filter { it in 'A'..'Z' }.take(3).ifBlank { "---" }
    LookHeader(track, onClose)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp, 22.dp, 6.dp, 6.dp)).background(Paper).padding(18.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            HudText("SENTINEL · TRANSIT", size = 9.sp, color = Ink.copy(alpha = .6f), spacing = .22.em)
            HudText(if (track.playing) "● BOARDING" else "■ HOLDING", size = 9.sp, color = if (track.playing) Ink else Color(0xFFAA3333), spacing = .22.em)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
            Column { HudText(code(track.artist), size = 34.sp, display = true, color = Ink, spacing = 0.em, raw = true); HudText("DEP 00:00", size = 9.sp, color = Ink.copy(alpha = .6f), spacing = .22.em) }
            HudText("GROUP A", Modifier.graphicsLayer { rotationZ = -8f }.border(1.5.dp, a, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp), size = 8.sp, color = a, spacing = .2.em)
            Column(horizontalAlignment = Alignment.End) { HudText(code(track.title), size = 34.sp, display = true, color = Ink, spacing = 0.em, raw = true)
                HudText("ARR ${if (track.duration > 0) clockText(track.duration) else "--:--"}", size = 9.sp, color = Ink.copy(alpha = .6f), spacing = .22.em) }
        }
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(52.dp)) {
            val y = size.height * .7f; val w = size.width; val dp = 1.dp.toPx()
            fun q(u: Float) = Offset(u * w, (1 - u) * (1 - u) * y + 2 * u * (1 - u) * (y - 38 * dp) + u * u * y)
            val all = Path().apply { moveTo(0f, y); quadraticTo(w / 2, y - 38 * dp, w, y) }
            drawPath(all, Color(0xFF999999), style = Stroke(dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * dp, 5 * dp))))
            val done = Path(); for (i in 0..(60 * p).toInt()) { val o = q(i / 60f); if (i == 0) done.moveTo(o.x, o.y) else done.lineTo(o.x, o.y) }
            drawPath(done, Ink, style = Stroke(2 * dp, cap = StrokeCap.Round))
            val o = q(p); val an = atan2(2 * (1 - p) * (-38 * dp) + 2 * p * 38 * dp, w) * 180 / PI.toFloat()
            withTransform({ translate(o.x, o.y); rotate(an, Offset.Zero); scale(dp, dp, Offset.Zero) }) {
                drawPath(Path().apply { moveTo(13f, 0f); lineTo(-2f, -2f); lineTo(-6f, -11f); lineTo(-9f, -11f); lineTo(-6f, -2f); lineTo(-11f, -2f); lineTo(-13f, -5f); lineTo(-15f, -5f); lineTo(-13f, 0f)
                    lineTo(-15f, 5f); lineTo(-13f, 5f); lineTo(-11f, 2f); lineTo(-6f, 2f); lineTo(-9f, 11f); lineTo(-6f, 11f); lineTo(-2f, 2f); close() }, Ink)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            for ((k, v) in listOf("FLIGHT" to track.title, "CARRIER" to track.artist, "FLOWN" to clockText(at))) Column(Modifier.weight(if (k == "FLOWN") .7f else 1.2f).padding(end = 8.dp)) {
                HudText(k, size = 8.sp, color = Ink.copy(alpha = .5f), spacing = .2.em); HudText(v.uppercase().ifBlank { "--" }, size = 11.sp, display = true, color = Ink, spacing = 0.em, raw = true, maxLines = 1)
            }
        }
    }
    // the stub, below a perforation with a punched notch at each end
    Box(Modifier.fillMaxWidth().offset(y = (-12).dp).graphicsLayer { translationX = tear.value * 40.dp.toPx(); translationY = tear.value * 160.dp.toPx(); rotationZ = tear.value * 18f; alpha = 1f - tear.value }) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp, 6.dp, 22.dp, 22.dp)).background(Paper).padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            Viz(s ?: Settings(), track.playing, Modifier.fillMaxWidth().height(52.dp), preview, bands = 32) { l, _, _ ->
                val n = 64; val step = size.width / n
                for (i in 0 until n) { val v = l[i % 32]; val h = size.height * (.12f + v * .38f); drawRect(Ink, Offset(i * step, size.height / 2 - h), Size(step * if (i % 3 == 0) .9f else .55f, h * 2)) }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                StubKey("◀ GATE", false, Modifier.weight(1f)) { onMedia(MediaAction.PREV) }
                StubKey(if (track.playing) "HOLD" else "BOARD", true, Modifier.weight(1f), label = if (track.playing) "Pause" else "Play") { onMedia(MediaAction.TOGGLE) }
                StubKey("TEAR · SKIP ▶", false, Modifier.weight(1.4f), label = "Next") {
                    scope.launch { tear.animateTo(1f, tween(420)); onMedia(MediaAction.NEXT); tear.snapTo(0f) }
                }
            }
        }
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(2.dp)) {
            drawLine(t.bg, Offset(14.dp.toPx(), 0f), Offset(size.width - 14.dp.toPx(), 0f), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
            drawCircle(t.bg, 11.dp.toPx(), Offset(0f, 0f)); drawCircle(t.bg, 11.dp.toPx(), Offset(size.width, 0f))
        }
    }
    OpenApp(track, onOpen)
}

@Composable
private fun StubKey(text: String, solid: Boolean, modifier: Modifier, label: String = text, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    HudButton(onClick, modifier.height(44.dp).clip(shape).then(if (solid) Modifier.background(Ink) else Modifier.border(1.5.dp, Ink, shape)), label = label) {
        HudText(text, size = 9.sp, color = if (solid) Paper else Ink, spacing = .2.em)
    }
}

// ---------- WATERFALL

/** The sound itself: a spectrogram pours down the tile, lows on the left and highs on the right, from the second accent into the first. A tap pauses. */
@Composable
internal fun ColumnScope.WaterfallPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val a = LocalAccent.current; val b = fill2()
    val at = rememberElapsed(track); val m = rememberTextMeasurer(); val font = LocalTextFont.current
    val media by rememberUpdatedState(onMedia)
    // 32 columns × 200 rows, one new row a frame at the top; the older ones slide down
    val rows = 200
    val pixels = remember { IntArray(32 * rows) }; val bmp = remember { Bitmap.createBitmap(32, rows, Bitmap.Config.ARGB_8888) }; val image = remember { bmp.asImageBitmap() }
    LookHeader(track, onClose)
    Box(Modifier.fillMaxWidth().height(470.dp).clip(RoundedCornerShape(22.dp)).background(t.panel)) {
        Viz(s ?: Settings(), track.playing, Modifier.fillMaxSize().testTag("waterfall").pointerInput(Unit) { detectTapGestures { media(MediaAction.TOGGLE) } }, preview, bands = 32) { l, _, _ ->
            System.arraycopy(pixels, 0, pixels, 32, 32 * (rows - 1))
            for (i in 0 until 32) {
                val k = ((l[i] - .22f) / .7f).coerceIn(0f, 1f)
                pixels[i] = when { k < .5f -> b.copy(alpha = k * 1.6f); k < .9f -> a.copy(alpha = .8f + k * .2f); else -> Color(0xFFFFF7E8) }.toArgb()
            }
            bmp.setPixels(pixels, 0, 32, 0, 0, 32, rows)
            drawImage(image, IntOffset.Zero, IntSize(32, rows), IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Low)
            drawRect(Brush.verticalGradient(.45f to Color.Transparent, 1f to t.bg.copy(alpha = .95f)))
            drawRect(t.fg, Offset(0f, size.height - 3.dp.toPx()), Size(size.width * track.progress(at), 3.dp.toPx()))
            label(m, "LOW", Offset(14.dp.toPx(), 12.dp.toPx()), t.fg, 8f, font, .55f); val hw = 32.dp.toPx(); label(m, "HIGH", Offset(size.width - 14.dp.toPx() - hw, 12.dp.toPx()), t.fg, 8f, font, .55f)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 34.sp, display = true, spacing = 0.em, maxLines = 2, raw = true)
            Caption("${track.artist.uppercase()} · ${clockText(at)}${if (track.duration > 0) " / " + clockText(track.duration) else ""}", color = t.soft)
            Row(Modifier.padding(top = Gap.M), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                for (act in listOf(MediaAction.PREV, MediaAction.TOGGLE, MediaAction.NEXT)) {
                    val (path, lab) = act.icon(track.playing); val main = act == MediaAction.TOGGLE
                    HudButton({ onMedia(act) }, Modifier.size(if (main) 72.dp else 52.dp, 52.dp).clip(RoundedCornerShape(26.dp)).background(if (main) t.fg else t.fg.copy(alpha = .12f)), label = lab) {
                        LineIcon(path, size = 18.dp, color = if (main) t.bg else t.fg, fill = true)
                    }
                }
            }
        }
    }
    OpenApp(track, onOpen)
}

// ---------- TYPE

/** Typography as the visualizer: the title fills the space, each word swelling with its part of the sound; the time is a huge outlined number. */
@Composable
internal fun ColumnScope.TypePlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val a = LocalAccent.current; val b = fill2()
    val at = rememberElapsed(track); val m = rememberTextMeasurer(); val display = LocalDisplayFont.current; val font = LocalTextFont.current
    val words = remember(track.title) { track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase().split(' ').filter { it.isNotBlank() }.take(4) }
    LookHeader(track, onClose)
    Viz(s ?: Settings(), track.playing, Modifier.fillMaxWidth().height(440.dp).testTag("type"), preview, bands = 32) { l, _, _ ->
        val longest = words.maxOf { it.length }.coerceAtLeast(3)
        val dp = density
        // sized so the longest word fills the width; each word grows up to 12% with its band
        // and the words stop above the time at the foot
        val base = minOf(96f, size.width / longest / dp * 1.45f, (size.height - 120 * dp) / words.size / dp)
        var y = 0f
        words.forEachIndexed { i, wd ->
            val e = when (i % 3) { 0 -> l.avg(0, 4); 1 -> l.avg(10, 18); else -> l.avg(20, 32) }
            val r = m.measure(wd, TextStyle(fontFamily = display, fontSize = base.sp, letterSpacing = 0.em))
            withTransform({ translate(0f, y + (l[(i * 5) % 32] - .3f) * 6 * dp); scale(1 + e * .12f, 1 + e * .12f, Offset(0f, r.size.height.toFloat())) }) {
                drawText(r, if (i % 2 == 1) b else t.fg)
            }
            y += r.size.height * .86f
        }
        withTransform({ translate(size.width - 8 * dp, size.height * .72f); rotate(-90f, Offset.Zero) }) { label(m, track.artist.uppercase(), Offset.Zero, t.dim, 11f, font) }
        val time = m.measure(clockText(at), TextStyle(fontFamily = display, fontSize = 80.sp, letterSpacing = 0.em))
        drawText(time, a, Offset(0f, size.height - time.size.height - 10 * density), drawStyle = Stroke(1.4f * density))
        drawRect(t.fg.copy(alpha = .15f), Offset(0f, size.height - 4 * density), Size(size.width, 2 * density))
        drawRect(a, Offset(0f, size.height - 4 * density), Size(size.width * track.progress(at), 2 * density))
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        for ((act, word) in listOf(MediaAction.PREV to "PREV", MediaAction.TOGGLE to (if (track.playing) "PAUSE" else "PLAY"), MediaAction.NEXT to "NEXT")) {
            val main = act == MediaAction.TOGGLE
            HudButton({ onMedia(act) }, Modifier.height(52.dp), label = act.icon(track.playing).second) {
                HudText(word, size = if (main) 28.sp else 18.sp, display = true, color = if (main) t.fg else t.dim, spacing = 0.em,
                    style = if (main) TextStyle(textDecoration = TextDecoration.Underline) else TextStyle.Default)
            }
        }
    }
    OpenApp(track, onOpen)
}

// ---------- VIAL

/** The song pours into a glass vial: the liquid rises as it plays, sloshes with the bass and fizzes with the highs. Drag the liquid to seek, tap the cork to pause. */
@Composable
internal fun ColumnScope.VialPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val a = LocalAccent.current; val b = fill2()
    val at = rememberElapsed(track); val m = rememberTextMeasurer(); val display = LocalDisplayFont.current; val font = LocalTextFont.current
    var drag by remember { mutableStateOf<Float?>(null) }
    val p = drag ?: track.progress(at)
    val seek = track.seeker(preview); val media by rememberUpdatedState(onMedia)
    // the glass's top and bottom, for the gestures
    val glass = remember { FloatArray(4) }
    fun level(y: Float) = ((glass[1] - y) / (glass[1] - glass[0] - 20.dp.value * glass[3])).coerceIn(0f, 1f)
    LookHeader(track, onClose)
    // sideways the glass stands at full height on the left, with the name and controls beside it
    val wide = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }; val tall = LocalConfiguration.current.screenHeightDp
    val glassView: @Composable (Modifier) -> Unit = { mod ->
    Viz(s ?: Settings(), track.playing, mod.testTag("vial")
        .pointerInput(seek) { detectDragGestures(onDragStart = { o -> if (seek != null && o.y > glass[0]) drag = level(o.y) }, onDragEnd = { drag?.let { seek?.invoke(it) }; drag = null }, onDragCancel = { drag = null }) { c, _ -> if (drag != null) drag = level(c.position.y) } }
        .pointerInput(Unit) { detectTapGestures { o -> if (o.y < glass[0] && o.y > glass[0] - 50.dp.toPx() && kotlin.math.abs(o.x - glass[2]) < 50.dp.toPx()) media(MediaAction.TOGGLE) } },
        preview, bands = 32) { l, _, _ ->
        val dp = density; val vw = 108 * dp; val vx = size.width / 2 - vw / 2; val vt = (if (wide) 64 else 124) * dp; val vb = size.height - 24 * dp; val time = now()
        glass[0] = vt; glass[1] = vb; glass[2] = size.width / 2; glass[3] = dp
        val lvl = vb - (vb - vt - 20 * dp) * p; val amp = (3 + l.avg(0, 4) * 14) * dp
        drawRoundRect(Color(0xFF8A6A4A), Offset(vx + 14 * dp, vt - 44 * dp), Size(vw - 28 * dp, 46 * dp), CornerRadius(8 * dp))
        for (i in 0 until 5) drawRect(Color.Black.copy(alpha = .25f), Offset(vx + 18 * dp, vt - 40 * dp + i * 9 * dp), Size(vw - 36 * dp, 2 * dp))
        val shape = Path().apply { addRoundRect(RoundRect(Rect(vx, vt, vx + vw, vb), CornerRadius(6 * dp), CornerRadius(6 * dp), CornerRadius(54 * dp), CornerRadius(54 * dp))) }
        clipPath(shape) {
            drawRect(t.fg.copy(alpha = .04f), Offset(vx, vt), Size(vw, vb - vt))
            val surf = Path(); surf.moveTo(vx, vb); var x = 0f
            while (x <= vw) { surf.lineTo(vx + x, lvl + sin(x / dp * .07f + time * .006f) * amp * sin(time * .002f + 1) + sin(x / dp * .13f - time * .009f) * amp * .4f); x += 3 * dp }
            surf.lineTo(vx + vw, vb); surf.close()
            drawPath(surf, Brush.verticalGradient(listOf(b.copy(alpha = .95f), a.copy(alpha = .95f)), lvl, vb))
            val hi = l.avg(20, 32)
            for (i in 0 until 26) { if (hash(i) > .3f + hi * 1.2f) continue; val span = max(1f, vb - lvl); val y = vb - ((time * .05f * (.3f + hash(i + 80)) * dp + hash(i + 90) * 400 * dp) % span)
                drawCircle(Color.White.copy(alpha = .6f), (1.5f + hash(i + 80) * 2) * dp, Offset(vx + 8 * dp + hash(i + 70) * (vw - 16 * dp), y), style = Stroke(dp)) }
            drawRect(Color.White.copy(alpha = .1f), Offset(vx + 12 * dp, vt), Size(8 * dp, vb - vt))
        }
        drawPath(shape, Color.White.copy(alpha = .35f), style = Stroke(2 * dp))
        // the name big over the cork, up to two lines; the paper label on the glass keeps the artist
        if (!wide) {
        val nameW = (size.width - 48 * dp).toInt()
        val name = m.measure(track.title.ifBlank { "--" }.uppercase(), TextStyle(fontFamily = display, fontSize = 20.sp, color = t.fg, textAlign = TextAlign.Center, lineHeight = 23.sp),
            TextOverflow.Ellipsis, maxLines = 2, constraints = Constraints.fixedWidth(nameW))
        drawText(name, topLeft = Offset(24 * dp, vt - 54 * dp - name.size.height))
        }
        drawRoundRect(Color(0xFFEFE9DD), Offset(vx + 10 * dp, vt + 40 * dp), Size(vw - 20 * dp, 30 * dp), CornerRadius(4 * dp))
        val by = m.measure(track.artist.uppercase().ifBlank { "--" }, TextStyle(fontFamily = font, fontSize = 7.sp, color = Color(0xFF555555), letterSpacing = .16.em),
            TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = (vw - 28 * dp).toInt()))
        drawText(by, topLeft = Offset(size.width / 2 - by.size.width / 2, vt + 55 * dp - by.size.height / 2))
        if (track.duration > 0) { var mn = 0
            while (mn * 60_000L <= track.duration) { val y = vb - (vb - vt - 20 * dp) * (mn * 60_000f / track.duration)
                drawLine(Color.White.copy(alpha = .4f), Offset(vx + vw - 16 * dp, y), Offset(vx + vw, y), dp); label(m, "$mn:00", Offset(vx + vw + 8 * dp, y - 6 * dp), t.dim, 8f, font); mn++ } }
        label(m, clockText(if (drag != null) (p * track.duration).toLong() else at), Offset(vx - 50 * dp, lvl - 7 * dp), t.fg, 10f, font)
        drawLine(a, Offset(vx - 8 * dp, lvl), Offset(vx - 2 * dp, lvl), dp)
        if (!track.playing) label(m, "PAUSED", Offset(size.width / 2 - 22 * dp, vt + 80 * dp), t.dim, 8f, font)
    }
    }
    val controls: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Control(MediaAction.PREV, track.playing, 52.dp, onMedia, round = true)
            Control(MediaAction.TOGGLE, track.playing, 52.dp, onMedia, filled = true, round = true)
            Control(MediaAction.NEXT, track.playing, 52.dp, onMedia, round = true)
        }
    }
    if (wide) Row(Modifier.fillMaxWidth().height((tall - 120).coerceIn(260, 480).dp), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
        glassView(Modifier.weight(1f).fillMaxHeight())
        Column(Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            HudText(track.title.ifBlank { "--" }.uppercase(), size = 22.sp, display = true, spacing = 0.em, maxLines = 2, raw = true, style = TextStyle(lineHeight = 25.sp))
            HudText(track.artist.uppercase(), size = 9.sp, color = t.dim, spacing = 0.2.em, raw = true)
            controls()
            Caption("TAP THE CORK TO PAUSE · DRAG TO SEEK")
            OpenApp(track, onOpen)
        }
    } else {
        glassView(Modifier.fillMaxWidth().height(480.dp))
        controls()
        Caption("TAP THE CORK TO PAUSE · DRAG TO SEEK")
        OpenApp(track, onOpen)
    }
}
