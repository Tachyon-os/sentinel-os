package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DockLabel
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

private val mono = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun Dock(apps: List<AppEntry>, s: Settings, alerts: Set<String>, icon: (String) -> ImageBitmap?, onOpen: (String) -> Unit, onHold: (String) -> Unit) {
    val t = LocalTokens.current
    if (apps.isEmpty()) return
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        for (app in apps) HudButton({ onOpen(app.key) }, Modifier.weight(1f).height(76.dp).brackets(t.fg), label = app.label(s), onLongClick = { onHold(app.key) }) {
            if (app.key in alerts) Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(6.dp).background(LocalAccent.current))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.dockLabel != DockLabel.NAME) {
                    val bmp by produceState<ImageBitmap?>(null, app.key) { value = withContext(Dispatchers.IO) { icon(app.key) } }
                    bmp?.let { Image(it, null, Modifier.size(24.dp), colorFilter = mono) }
                }
                if (s.dockLabel != DockLabel.ICON) HudText(app.label(s), Modifier.padding(horizontal = 4.dp), size = if (s.dockLabel == DockLabel.NAME) 12.sp else 10.sp, spacing = 0.06.em)
            }
        }
    }
}
