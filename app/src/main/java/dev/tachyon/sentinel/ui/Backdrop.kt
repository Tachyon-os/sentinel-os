package dev.tachyon.sentinel.ui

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
    val t = LocalTokens.current
    val bitmap by produceState<ImageBitmap?>(null, image, version, s.wallpaper) {
        value = if (s.wallpaper == Wallpaper.CUSTOM && image != null) withContext(Dispatchers.IO) { decode(image) } else null
    }
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawRect(t.bg) }
        val blurred = if (s.wpBlur > 0) Modifier.fillMaxSize().blur(s.wpBlur.dp) else Modifier.fillMaxSize()
        when {
            bitmap != null -> Image(bitmap!!, null, blurred, contentScale = ContentScale.Crop)
            s.wallpaper != Wallpaper.NONE && s.wallpaper != Wallpaper.CUSTOM -> Canvas(blurred) { pattern(s.wallpaper, t) }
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

private fun DrawScope.pattern(w: Wallpaper, t: Tokens) {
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
