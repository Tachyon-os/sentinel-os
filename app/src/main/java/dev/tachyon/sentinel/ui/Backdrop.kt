package dev.tachyon.sentinel.ui

import kotlin.random.Random
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.sin
import kotlin.math.cos
import dev.tachyon.sentinel.ui.theme.LocalAccent
import androidx.compose.ui.graphics.Path
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Backdrop
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Tokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Background color, wallpaper (pattern or image, dimmed and blurred), then the dotted or lined grid. */
@Composable
fun Backdrop(s: Settings, image: File?, version: Int, modifier: Modifier = Modifier) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val bitmap by produceState<ImageBitmap?>(null, image, version, s.wallpaper) {
        value = if (s.wallpaper == Wallpaper.CUSTOM && image != null) withContext(Dispatchers.IO) { decode(image) } else null
    }
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawRect(t.bg) }
        val blurred = if (s.wpBlur > 0) Modifier.fillMaxSize().blur(s.wpBlur.dp) else Modifier.fillMaxSize()
        val shown = bitmap
        when {
            shown != null -> Image(shown, null, blurred, contentScale = ContentScale.Crop)
            s.wallpaper != Wallpaper.NONE && s.wallpaper != Wallpaper.CUSTOM -> Canvas(blurred) { pattern(s.wallpaper, t, accent) }
        }
        Canvas(Modifier.fillMaxSize()) {
            if (s.wallpaper != Wallpaper.NONE) drawRect(t.bg.copy(alpha = s.wpDim))
            grid(s.backdrop, t)
        }
    }
}

private fun decode(f: File): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(f.path, it) }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 1440) sample *= 2
    BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}.getOrNull()

private fun DrawScope.pattern(w: Wallpaper, t: Tokens, accent: Color) {
    when (w) {
        Wallpaper.NEBULA -> {
            drawRect(Brush.radialGradient(listOf(t.line(.2f), Color.Transparent), Offset(size.width * .72f, size.height * .28f), size.width * .8f))
            drawRect(Brush.radialGradient(listOf(t.line(.12f), Color.Transparent), Offset(size.width * .18f, size.height * .82f), size.width * .6f))
        }
        Wallpaper.SCAN -> {
            val step = 4.dp.toPx(); var y = 0f
            while (y < size.height) { drawLine(t.line(.07f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx() / 2); y += step }
            drawRect(Brush.linearGradient(listOf(t.line(.14f), Color.Transparent), Offset.Zero, Offset(size.width * .6f, size.height * .6f)))
        }
        Wallpaper.RINGS -> {
            val c = Offset(size.width / 2, size.height * .32f); var r = 39.dp.toPx()
            while (r < size.height) { drawCircle(t.line(.1f), r, c, style = Stroke(1.dp.toPx())); r += 39.dp.toPx() }
        }
        Wallpaper.HEX -> {
            // flat-top honeycomb
            val r = 22.dp.toPx(); val w = r * 1.5f; val h = r * sqrt(3f); val line = Stroke(1.dp.toPx())
            var col = 0
            while (col * w < size.width + r) {
                var y = if (col % 2 == 0) 0f else h / 2
                while (y < size.height + h) {
                    drawPath(Path().apply {
                        for (k in 0..5) { val a = Math.toRadians(60.0 * k); val p = Offset(col * w + r * cos(a).toFloat(), y + r * sin(a).toFloat()); if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                        close()
                    }, t.line(.08f), style = line)
                    y += h
                }
                col++
            }
        }
        Wallpaper.TOPO -> {
            // contour lines around two hills
            val line = Stroke(1.dp.toPx())
            listOf(Offset(size.width * .25f, size.height * .3f), Offset(size.width * .8f, size.height * .72f)).forEach { c ->
                for (i in 1..14) {
                    val r = i * 26.dp.toPx()
                    drawPath(Path().apply {
                        for (k in 0..72) {
                            val a = k / 72.0 * 2 * Math.PI; val wobble = 1 + .08f * sin(a * 3 + i).toFloat() + .05f * cos(a * 5 - i).toFloat()
                            val p = Offset(c.x + r * wobble * cos(a).toFloat(), c.y + r * .8f * wobble * sin(a).toFloat())
                            if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                        }
                    }, t.line(if (i % 5 == 0) .14f else .07f), style = line)
                }
            }
        }
        Wallpaper.CIRCUIT -> {
            // board traces: straight runs with one 45° bend, ending in pads
            val rnd = Random(7); val step = 26.dp.toPx(); val w = 1.dp.toPx()
            repeat(46) {
                val x = (rnd.nextInt((size.width / step).toInt() + 1)) * step; val y = (rnd.nextInt((size.height / step).toInt() + 1)) * step
                val run = (2 + rnd.nextInt(6)) * step; val bend = (1 + rnd.nextInt(3)) * step * (if (rnd.nextBoolean()) 1 else -1)
                val a = Offset(x, y); val b = Offset(x, y + run); val c = Offset(x + bend, y + run + abs(bend))
                drawLine(t.line(.12f), a, b, w); drawLine(t.line(.12f), b, c, w)
                drawCircle(t.line(.18f), 3.dp.toPx(), c, style = Stroke(w)); drawCircle(t.line(.2f), 2.dp.toPx(), a)
            }
        }
        Wallpaper.STARS -> {
            val rnd = Random(11)
            repeat(260) {
                val big = rnd.nextFloat() < .06f
                drawCircle(t.line(if (big) .5f else .08f + rnd.nextFloat() * .2f), (if (big) 1.6f else .5f + rnd.nextFloat()).dp.toPx(),
                    Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height))
            }
        }
        Wallpaper.AURORA -> {
            // soft bands of the accent, the only wallpaper with color
            drawRect(Brush.radialGradient(listOf(accent.copy(alpha = .28f), Color.Transparent), Offset(size.width * .15f, size.height * .1f), size.width * 1.1f))
            drawRect(Brush.radialGradient(listOf(t.line(.14f), Color.Transparent), Offset(size.width * .95f, size.height * .55f), size.width * .9f))
            drawRect(Brush.radialGradient(listOf(accent.copy(alpha = .12f), Color.Transparent), Offset(size.width * .3f, size.height * .95f), size.width * .8f))
        }
        Wallpaper.NONE, Wallpaper.CUSTOM -> Unit
    }
}

private fun DrawScope.grid(b: Backdrop, t: Tokens) {
    val step = 20.dp.toPx()
    when (b) {
        Backdrop.DOTS -> {
            val (w, h) = size // inside buildList, `size` would mean the list's size
            val dots = buildList { var y = step / 2; while (y < h) { var x = step / 2; while (x < w) { add(Offset(x, y)); x += step }; y += step } }
            drawPoints(dots, PointMode.Points, t.line(.11f), 1.dp.toPx(), StrokeCap.Round)
        }
        Backdrop.LINES -> {
            var x = 0f; while (x < size.width) { drawLine(t.line(.05f), Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = 0f; while (y < size.height) { drawLine(t.line(.05f), Offset(0f, y), Offset(size.width, y), 1f); y += step }
        }
        Backdrop.OFF -> Unit
    }
}
