package dev.tachyon.sentinel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Backdrop
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Background color plus the dotted or lined grid (wallpaper layers join in Task 9). */
@Composable
fun Backdrop(s: Settings, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    Canvas(modifier.fillMaxSize()) {
        drawRect(t.bg)
        val step = 20.dp.toPx()
        when (s.backdrop) {
            Backdrop.DOTS -> { var y = step / 2; while (y < size.height) { var x = step / 2; while (x < size.width) { drawCircle(t.line(.11f), 1.dp.toPx() / 2, Offset(x, y)); x += step }; y += step } }
            Backdrop.LINES -> {
                var x = 0f; while (x < size.width) { drawLine(t.line(.05f), Offset(x, 0f), Offset(x, size.height), 1f); x += step }
                var y = 0f; while (y < size.height) { drawLine(t.line(.05f), Offset(0f, y), Offset(size.width, y), 1f); y += step }
            }
            Backdrop.OFF -> Unit
        }
    }
}
