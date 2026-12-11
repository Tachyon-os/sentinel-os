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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DockLabel
import dev.tachyon.sentinel.data.DockStyle
import dev.tachyon.sentinel.data.IconStyle
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

private val mono = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun Dock(apps: List<AppEntry>, s: Settings, alerts: Set<String>, icon: (String) -> ImageBitmap?, onOpen: (String) -> Unit, onHold: (String) -> Unit) {
    val t = LocalTokens.current
    if (apps.isEmpty()) return
    val line = t.line(.3f)
    // BRACKETS: a framed tile per app · RAIL: one strip split by thin lines · MINIMAL: no frames at all
    val row = when (s.dockStyle) {
        DockStyle.RAIL -> Modifier.border(1.dp, line)
        else -> Modifier
    }
    Row(Modifier.fillMaxWidth().then(row), Arrangement.spacedBy(if (s.dockStyle == DockStyle.BRACKETS) Gap.S else 0.dp)) {
        apps.forEachIndexed { i, app ->
        // the cell grows with the icon so bigger icons never touch the frame
        val iconDp = if (s.dockLabel == DockLabel.NAME) 0 else s.iconSize.dp
        val tall = (iconDp + (if (s.dockLabel == DockLabel.ICON) 0 else 26) + if (s.dockStyle == DockStyle.BRACKETS) 30 else 22).coerceAtLeast(64).dp
        val cell = when (s.dockStyle) {
            DockStyle.BRACKETS -> Modifier.height(tall).brackets(t.fg)
            DockStyle.RAIL -> Modifier.height(tall).drawBehind { if (i > 0) drawLine(line, Offset.Zero, Offset(0f, size.height), 1.dp.toPx()) }
            DockStyle.MINIMAL -> Modifier.height(tall)
        }
        HudButton({ onOpen(app.key) }, Modifier.weight(1f).then(cell), label = app.label(s), onLongClick = { onHold(app.key) }) {
            if (app.key in alerts) Box(Modifier.align(Alignment.TopEnd).padding(Gap.S).size(6.dp).background(LocalAccent.current))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                if (s.dockLabel != DockLabel.NAME) AppIcon(app.key, s, icon, s.iconSize.dp.dp)
                if (s.dockLabel != DockLabel.ICON) HudText(app.label(s), Modifier.padding(horizontal = Gap.Xs), size = if (s.dockLabel == DockLabel.NAME) 12.sp else 10.sp, spacing = 0.06.em)
            }
        }
        }
    }
}

/** An app's icon as the dock shows it (icon pack, hand-picked icon, monochrome or color), loaded off the main thread. */
@Composable
fun AppIcon(key: String, s: Settings, icon: (String) -> ImageBitmap?, size: Dp, modifier: Modifier = Modifier) {
    val bmp by produceState<ImageBitmap?>(null, key, s.iconPack, s.customIcons[key]) { value = withContext(Dispatchers.IO) { icon(key) } }
    bmp?.let { Image(it, null, modifier.size(size), colorFilter = if (s.iconStyle == IconStyle.MONO) mono else null) }
}
