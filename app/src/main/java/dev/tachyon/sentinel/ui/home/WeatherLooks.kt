package dev.tachyon.sentinel.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.caverock.androidsvg.SVG
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.data.WxAsk
import dev.tachyon.sentinel.data.compass
import dev.tachyon.sentinel.data.question
import dev.tachyon.sentinel.data.skyWord
import dev.tachyon.sentinel.data.voiceSky
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.OnBlock
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.fill2
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import kotlin.math.sin

/** After dark: outside today's sunrise and sunset when the forecast has them, else before 06 or from 19. */
fun isNight(w: Weather, now: Long = System.currentTimeMillis()) =
    if (w.sunrise > 0 && w.sunset > w.sunrise) now !in w.sunrise..w.sunset else LocalTime.now().hour.let { it < 6 || it >= 19 }

/** The Meteocons drawing for a sky (MIT, Bas Milius). */
fun wxArt(cond: String, night: Boolean) = when (cond) {
    "CLEAR" -> if (night) "clear-night" else "clear-day"; "CLOUDY" -> if (night) "overcast-night" else "overcast-day"
    "FOG" -> if (night) "fog-night" else "fog-day"; "DRIZZLE" -> "drizzle"; "RAIN" -> "rain"; "SNOW" -> "snow"
    "STORM" -> if (night) "thunderstorms-night-rain" else "thunderstorms-day-rain"; else -> "cloudy"
}

private val pictures = HashMap<String, android.graphics.Picture?>()

/** A Meteocons drawing from the app's assets, floating a little when motion is on. */
@Composable
fun WxArt(name: String, size: Dp, modifier: Modifier = Modifier, float: Boolean = true) {
    val ctx = LocalContext.current
    val pic = remember(name) { pictures.getOrPut(name) { runCatching { SVG.getFromAsset(ctx.assets, "meteocons/$name.svg").renderToPicture(256, 256) }.getOrNull() } }
    val bob by loop(3600, float, reverse = true)
    Canvas(modifier.size(size)) {
        val p = pic ?: return@Canvas
        translate(top = (bob - .5f) * this.size.height * .05f) {
            scale(this.size.width / p.width, this.size.height / p.height, Offset.Zero) { drawIntoCanvas { it.nativeCanvas.drawPicture(p) } }
        }
    }
}

/** 0 to 1 over [ms], again and again; still at 0 when motion is off or [on] is false. */
@Composable
private fun loop(ms: Int, on: Boolean = true, reverse: Boolean = false): State<Float> {
    if (!on || !LocalMotion.current) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition("wx").animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = if (reverse) FastOutSlowInEasing else LinearEasing), if (reverse) RepeatMode.Reverse else RepeatMode.Restart), "wx")
}

private fun hue(c: Color): Float { val hsv = FloatArray(3); android.graphics.Color.colorToHSV(c.toArgb(), hsv); return if (hsv[1] < .08f) -1f else hsv[0] }
private fun coolness(c: Color) = hue(c).let { if (it < 0) 999f else abs(it - 210f) }

/** Of the palette's two accents, the one closer to blue: rain, storms and snow wear it. */
@Composable
fun wetAccent(): Color { val a = LocalAccent.current; val b = fill2(); return if (coolness(b) <= coolness(a)) b else a }

/**
 * The sky's colors from the palette, top and bottom: dry skies take the accent that isn't [wetAccent], wet ones that one,
 * strongest on a clear day, softest in fog, and darker at night. Light and dark both work, since it mixes into the background.
 */
@Composable
fun skyColors(cond: String, night: Boolean): Pair<Color, Color> {
    val t = LocalTokens.current; val a = LocalAccent.current; val b = fill2(); val wet = wetAccent(); val dry = if (wet == a) b else a
    val (k, isWet) = when (voiceSky(cond)) { "CLEAR" -> .9f to false; "RAIN" -> .6f to true; "STORM" -> .45f to true; "SNOW" -> .32f to true; "FOG" -> .18f to false; else -> .3f to false }
    val c = if (isWet) wet else dry; val n = if (night) .45f else 1f
    return lerp(t.bg, c, k * n) to lerp(t.bg, c, k * n * .3f)
}

/** Content drawn on the sky: the palette's ink or background, whichever reads on it, with soft tiles a step off the sky. */
@Composable
fun OnSky(sky: Pair<Color, Color>, content: @Composable () -> Unit) = OnBlock(lerp(sky.first, sky.second, .5f), content)

/** What Sentinel says; a tap brings the next line. */
@Composable
fun Quip(text: String, onNext: () -> Unit, modifier: Modifier = Modifier, big: Boolean = false) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    HudButton(onNext, modifier.fillMaxWidth().then(if (big) Modifier else Modifier.softPanel(20.dp)).testTag("wxQuip"), label = "Another line") {
        Column(Modifier.fillMaxWidth().padding(if (big) 0.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!big) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(accent))
                HudText("SENTINEL", Modifier.weight(1f), size = 7.sp, color = accent, spacing = 0.24.em)
                HudText("TAP", size = 6.5.sp, color = t.dim, spacing = 0.2.em)
            }
            HudText(text, size = if (big) 21.sp else 13.5.sp, display = big, spacing = 0.em, maxLines = 4, raw = true, style = TextStyle(lineHeight = if (big) 24.sp else 19.sp))
            if (big) HudText("SENTINEL · TAP FOR ANOTHER", Modifier.padding(top = 4.dp), size = 7.sp, color = t.dim, spacing = 0.22.em)
        }
    }
}

// ---------- SPEAK: the sky big beside the temperature, and Sentinel talking about it

@Composable
fun SpeakHero(w: Weather, night: Boolean, line: String, onNext: () -> Unit) {
    val t = LocalTokens.current; val panel = softFill()
    Column(Modifier.fillMaxWidth().testTag("wxSpeak")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            WxArt(wxArt(w.cond, night), 150.dp, Modifier.offset(x = (-8).dp))
            Column(Modifier.weight(1f)) {
                HudText("${w.temp}°", size = 76.sp, display = true, spacing = (-0.03).em)
                HudText("${w.cond} · ${w.lo}° / ${w.hi}°", Modifier.padding(top = 6.dp), size = 9.sp, spacing = 0.22.em)
                w.feels?.let { HudText("FEELS $it°", Modifier.padding(top = 4.dp), size = 7.5.sp, color = t.dim, spacing = 0.2.em) }
            }
        }
        // the bubble's tail points up at the sky
        Canvas(Modifier.padding(start = 56.dp).size(22.dp, 11.dp)) { drawPath(Path().apply { moveTo(0f, size.height); lineTo(size.width / 2, 0f); lineTo(size.width, size.height); close() }, panel) }
        Quip(line, onNext)
    }
}

// ---------- MOOD and POSTER: the page wears the sky, and says it big

@Composable
fun MoodHero(w: Weather, night: Boolean, line: String, onNext: () -> Unit) {
    val t = LocalTokens.current; val pt = LocalPt.current
    val word = skyWord(w.cond, night, pt)
    Column(Modifier.fillMaxWidth().testTag("wxMood")) {
        HudText(word, Modifier.padding(top = 12.dp), size = if (word.length > 8) 52.sp else 70.sp, display = true, spacing = (-0.02).em, maxLines = 2, raw = true, style = TextStyle(lineHeight = if (word.length > 8) 54.sp else 70.sp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            HudText("${w.temp}°", Modifier.weight(1f), size = 44.sp, display = true, spacing = 0.em)
            WxArt(wxArt(w.cond, night), 84.dp)
        }
        HudText("${w.lo}° / ${w.hi}°${w.feels?.let { " · FEELS $it°" } ?: ""}", Modifier.padding(bottom = 14.dp), size = 8.5.sp, color = t.dim, spacing = 0.22.em)
        Quip(line, onNext)
    }
}

@Composable
fun PosterHero(w: Weather, night: Boolean, place: String, line: String, onNext: () -> Unit) {
    Column(Modifier.fillMaxWidth().testTag("wxPoster")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HudText("${place.ifBlank { "HERE" }} · ${w.cond}", Modifier.weight(1f), size = 9.sp, spacing = 0.24.em)
            WxArt(wxArt(w.cond, night), 54.dp)
        }
        // as big as the width allows, whatever the display font
        androidx.compose.foundation.text.BasicText("${w.temp}°", Modifier.fillMaxWidth().height(190.dp).padding(top = 8.dp),
            style = TextStyle(color = LocalTokens.current.fg, fontFamily = LocalDisplayFont.current, letterSpacing = (-0.05).em, lineHeight = 1.em), maxLines = 1,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 72.sp, maxFontSize = 200.sp, stepSize = 4.sp))
        Row(Modifier.padding(bottom = 22.dp), Arrangement.spacedBy(16.dp)) {
            HudText("LOW ${w.lo}°", size = 9.sp, spacing = 0.2.em); HudText("HIGH ${w.hi}°", size = 9.sp, spacing = 0.2.em)
            w.feels?.let { HudText("FEELS $it°", size = 9.sp, spacing = 0.2.em) }
        }
        Quip(line, onNext, big = true)
    }
}

// ---------- SCENE: a little moving sky with the sun or moon where it really is

@Composable
fun SceneHero(w: Weather, night: Boolean, line: String, onNext: () -> Unit) {
    val t = LocalTokens.current
    val sky = skyColors(w.cond, night); val shape = RoundedCornerShape(28.dp)
    val sk = voiceSky(w.cond)
    val time by loop(9000)
    val fall by loop(if (sk == "SNOW") 5200 else 900)
    val flash by loop(5000, sk == "STORM")
    val now = System.currentTimeMillis()
    // where the sun is between sunrise and sunset, or the moon across the night
    val k = if (w.sunrise > 0 && w.sunset > w.sunrise) {
        if (!night) ((now - w.sunrise) / (w.sunset - w.sunrise).toFloat()) else ((now - w.sunset).mod(86_400_000L) / (86_400_000L - (w.sunset - w.sunrise)).toFloat())
    } else LocalTime.now().let { (it.hour * 60 + it.minute - 360) / 720f }.mod(1f)
    OnSky(sky) {
        val ink = LocalTokens.current.fg
        Column(Modifier.fillMaxWidth().testTag("wxScene")) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp).clip(shape).background(Brush.verticalGradient(listOf(sky.first, sky.second)))) {
                val wpx = maxWidth
                Canvas(Modifier.fillMaxSize()) {
                    val base = size.height * .74f
                    val arc = Path().apply { moveTo(size.width * .08f, base); quadraticTo(size.width / 2, -size.height * .35f, size.width * .92f, base) }
                    drawPath(arc, ink.copy(alpha = .25f), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))))
                    if (sk == "RAIN" || sk == "STORM") for (i in 0 until 46) {
                        val x = (i * 37f) % size.width; val len = (12 + i % 3 * 5).dp.toPx()
                        val y = ((fall + i * .13f) % 1f) * (size.height + 40.dp.toPx()) - 40.dp.toPx()
                        drawLine(ink.copy(alpha = .4f), Offset(x, y), Offset(x - 2.dp.toPx(), y + len), 1.5.dp.toPx(), StrokeCap.Round)
                    }
                    if (sk == "SNOW") for (i in 0 until 40) {
                        val x = (i * 41f) % size.width + sin((fall + i) * 2 * PI.toFloat()) * 6.dp.toPx()
                        val y = ((fall + i * .37f) % 1f) * (size.height + 20.dp.toPx()) - 10.dp.toPx()
                        drawCircle(ink.copy(alpha = .8f), 2.dp.toPx(), Offset(x, y))
                    }
                }
                // sun or moon on the arc
                if (night || sk == "CLEAR" || sk == "CLOUDY") {
                    val q = k.coerceIn(0f, 1f); val x = .08f + .84f * q; val y = .74f - sin(q * PI.toFloat()) * .52f
                    val d = if (night) 56.dp else 80.dp
                    WxArt(if (night) "clear-night" else "clear-day", d, Modifier.offset(x = wpx * x - d / 2, y = 300.dp * y - d / 2))
                }
                val clouds = when (sk) { "CLEAR" -> 1; "FOG" -> 0; else -> 4 }
                // the drifting clouds and the lightning read the clock while laying out and drawing, so the sky doesn't recompose every frame
                for (i in 0 until clouds) {
                    val d = (120 - i * 12).dp
                    WxArt(if (sk == "STORM") "thunderstorms" else "cloudy", d, Modifier.offset {
                        val p = (time * (1f - i * .18f) + i * .27f) % 1f
                        IntOffset(((wpx + d * 2) * p - d * 1.5f).roundToPx(), (36 + i * 38).dp.roundToPx())
                    }, float = false)
                }
                if (sk == "FOG") for (i in 0 until 4) {
                    val d = 170.dp
                    WxArt("fog", d, Modifier.offset { IntOffset(((wpx + d) * ((time * (1f - i * .15f) + i * .3f) % 1f) - d).roundToPx(), (60 + i * 48).dp.roundToPx()) }, float = false)
                }
                if (sk == "STORM") Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (flash in .88f..0.92f) 1f else 0f }.background(Color.White.copy(alpha = .5f)))
                Canvas(Modifier.fillMaxWidth().height(80.dp).align(Alignment.BottomCenter)) {
                    drawPath(Path().apply {
                        moveTo(0f, size.height * .62f); quadraticTo(size.width * .17f, size.height * .25f, size.width * .33f, size.height * .52f)
                        quadraticTo(size.width * .5f, size.height * .75f, size.width * .67f, size.height * .45f); quadraticTo(size.width * .83f, size.height * .2f, size.width, size.height * .38f)
                        lineTo(size.width, size.height); lineTo(0f, size.height); close()
                    }, t.bg)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 40.dp)) {
                    HudText("${w.temp}°", size = 60.sp, display = true, spacing = (-0.02).em)
                    HudText("${w.cond} · ${w.lo}° / ${w.hi}°", Modifier.padding(top = 4.dp), size = 8.5.sp, spacing = 0.22.em)
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Quip(line, onNext)
}

// ---------- DIAL: today's 24 hours around a ring; drag round it to read one

@Composable
fun DialHero(w: Weather, night: Boolean, line: String, onNext: () -> Unit) {
    // cold to warm: second accent to accent, or the dim ink to it on a one-accent palette
    val t = LocalTokens.current; val warm = LocalAccent.current; val cold = fill2().let { if (it == warm) t.dim else it }
    val now = LocalTime.now().hour
    var hour by remember { mutableIntStateOf(now) }
    var held by remember { mutableStateOf(false) }
    // let go and it eases back to now
    LaunchedEffect(held) { if (!held) { kotlinx.coroutines.delay(1200); hour = now } }
    val temps = w.hourTemps.take(24); val lo = temps.minOrNull() ?: 0; val hi = temps.maxOrNull() ?: 1; val span = (hi - lo).coerceAtLeast(1).toFloat()
    Column(Modifier.fillMaxWidth().testTag("wxDial"), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().testTag("dialRing").pointerInput(Unit) {
                fun pick(p: Offset) { val a = atan2(p.y - size.height / 2f, p.x - size.width / 2f) + PI / 2; hour = (((a / (2 * PI)) * 24 + 24) % 24).roundToInt() % 24 }
                detectDragGestures(onDragStart = { held = true; pick(it) }, onDragEnd = { held = false }, onDragCancel = { held = false }) { c, _ -> c.consume(); pick(c.position) }
            }) {
                val c = Offset(size.width / 2, size.height / 2); val r = size.minDimension / 2 - 22.dp.toPx()
                temps.forEachIndexed { i, v ->
                    val a = i / 24f * 2 * PI.toFloat() - PI.toFloat() / 2; val on = i == hour
                    val r1 = r - 6.dp.toPx(); val r2 = r + (14 + if (on) 8 else 0).dp.toPx()
                    drawLine(lerp(cold, warm, (v - lo) / span).copy(alpha = if (on) 1f else .8f), Offset(c.x + r1 * cos(a), c.y + r1 * sin(a)), Offset(c.x + r2 * cos(a), c.y + r2 * sin(a)), (if (on) 9 else 7).dp.toPx(), StrokeCap.Round)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WxArt(wxArt(w.cond, night), 56.dp)
                HudText("${temps.getOrElse(hour) { w.temp }}°", size = 52.sp, display = true, spacing = 0.em)
                HudText("%02d:00".format(hour) + (if (hour == now) " · NOW" else "") + " · ${w.hourRain.getOrElse(hour) { 0 }}% RAIN", size = 8.sp, color = t.dim, spacing = 0.2.em)
            }
            listOf(0, 6, 12, 18).forEach { h ->
                val a = h / 24.0 * 2 * PI - PI / 2
                HudText("%02d".format(h), Modifier.offset(x = (cos(a) * 98).dp, y = (sin(a) * 98).dp), size = 8.sp, color = t.dim, spacing = 0.1.em)
            }
        }
        Quip(line, onNext)
    }
}

// ---------- CHAT: the weather as a conversation

@Composable
private fun Bubble(mine: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val accent = LocalAccent.current
    val shape = if (mine) RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), if (mine) Arrangement.End else Arrangement.Start) {
        Box(modifier.widthIn(max = 290.dp).clip(shape).background(if (mine) accent else softFill()).padding(12.dp, 10.dp)) {
            if (mine) OnBlock(accent) { content() } else content()
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChatHero(w: Weather, night: Boolean, line: String, asked: List<WxAsk>, answers: (WxAsk) -> String, onAsk: (WxAsk?) -> Unit, hours: @Composable () -> Unit) {
    val t = LocalTokens.current; val pt = LocalPt.current
    Column(Modifier.fillMaxWidth().testTag("wxChat")) {
        HudText("TODAY · %s".format(LocalTime.now().let { "%02d:%02d".format(it.hour, it.minute) }), Modifier.padding(vertical = 6.dp), size = 6.5.sp, color = t.dim, spacing = 0.2.em)
        Bubble(false) { HudText(line, size = 13.5.sp, spacing = 0.em, maxLines = 4, raw = true, style = TextStyle(lineHeight = 19.sp)) }
        Bubble(false) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                WxArt(wxArt(w.cond, night), 58.dp)
                Column { HudText("${w.temp}°", size = 34.sp, display = true, spacing = 0.em); HudText("${w.cond} · ${w.lo}° / ${w.hi}°", size = 8.sp, color = t.dim, spacing = 0.2.em) }
            }
        }
        hours()
        Spacer(Modifier.height(6.dp))
        asked.forEach { a ->
            Bubble(true) { HudText(question(a, pt), size = 13.5.sp, spacing = 0.em, raw = true) }
            Bubble(false) { HudText(answers(a), size = 13.5.sp, spacing = 0.em, maxLines = 4, raw = true, style = TextStyle(lineHeight = 19.sp)) }
        }
        val left = WxAsk.entries - asked.toSet()
        androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) {
            if (left.isEmpty()) Reply("START OVER", "askReset") { onAsk(null) }
            left.forEach { a -> Reply(question(a, false).uppercase(), "ask_${a.name}") { onAsk(a) } }
        }
    }
}

@Composable
private fun Reply(text: String, tag: String, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(15.dp)
    HudButton(onClick, Modifier.height(30.dp).clip(shape).background(t.line(.08f)).testTag(tag), label = text) {
        HudText(text, Modifier.align(Alignment.Center).padding(horizontal = 12.dp), size = 8.sp, spacing = 0.14.em)
    }
}

// ---------- STACK: the sky on a card, then big tiles you pick

/** A STACK tile's icon, value and label. */
fun tileFace(key: String, w: Weather, aqi: Int?, speed: String): Triple<String, String, String> {
    val zone = ZoneId.systemDefault()
    return when (key) {
        "RAIN" -> Triple(Lucide.UMBRELLA, "${w.rain}%", "RAIN")
        "WIND" -> Triple(Lucide.WIND, "${w.wind}", "WIND · $speed${w.windFrom?.let { " · ${compass(it)}" } ?: ""}")
        "FEELS" -> Triple(Lucide.THERMOMETER, w.feels?.let { "$it°" } ?: "--", "FEELS LIKE")
        "UV" -> Triple(Lucide.SUN, w.uv?.let { "$it" } ?: "--", if ((w.uv ?: 0) > 5) "UV · HIGH" else "UV · LOW")
        "HUMIDITY" -> Triple(Lucide.DROPLETS, w.humidity?.let { "$it%" } ?: "--", "HUMIDITY")
        "AIR" -> Triple(Lucide.LEAF, aqi?.let { "$it" } ?: "--", aqi?.let { if (it <= 50) "AIR · GOOD" else if (it <= 100) "AIR · FAIR" else "AIR · POOR" } ?: "AIR")
        "SUNSET" -> Triple(Lucide.SUNSET, if (w.sunset > 0) Instant.ofEpochMilli(w.sunset).atZone(zone).toLocalTime().let { "%02d:%02d".format(it.hour, it.minute) } else "--", "SUNSET")
        else -> Triple(Lucide.GAUGE, "${w.lo}/${w.hi}", "LOW / HIGH")
    }
}

@Composable
fun StackHero(w: Weather, night: Boolean, line: String, onNext: () -> Unit, tiles: List<String>, aqi: Int?, speed: String, onTile: (Int) -> Unit) {
    val t = LocalTokens.current; val sky = skyColors(w.cond, night)
    Column(Modifier.fillMaxWidth().testTag("wxStack"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OnSky(sky) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(sky.first, sky.second))).padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                WxArt(wxArt(w.cond, night), 96.dp)
                Column(Modifier.weight(1f)) { HudText("${w.temp}°", size = 52.sp, display = true, spacing = 0.em); HudText("${w.cond} · ${w.lo}° / ${w.hi}°", size = 8.sp, spacing = 0.2.em) }
            }
        }
        Quip(line, onNext)
        tiles.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                pair.forEachIndexed { i, key ->
                    val (icon, value, label) = tileFace(key, w, aqi, speed)
                    HudButton({ onTile(row * 2 + i) }, Modifier.weight(1f).height(104.dp).softPanel(20.dp).testTag("wxTile_${row * 2 + i}"), label = "Change this tile") {
                        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { LitIcon(icon, 24.dp); HudText("TAP", size = 6.5.sp, color = t.dim, spacing = 0.2.em) }
                            Column { HudText(value, size = 28.sp, display = true, spacing = 0.em); HudText(label, size = 7.sp, color = t.dim, spacing = 0.18.em) }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
