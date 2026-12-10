package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** SPLIT: hours above, minutes below, and a line between them that fills as the minute passes. */
@Composable
fun SplitFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HudText(c.hh, size = 96.sp, display = true, spacing = 0.em)
            Row(Modifier.width(240.dp).padding(vertical = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                HudText(c.ampm.ifEmpty { "H" }, size = 10.sp, color = t.dim, spacing = 0.2.em)
                Box(Modifier.weight(1f).height(2.dp).background(t.line(.15f))) {
                    Box(Modifier.fillMaxWidth(c.ss.toInt() / 59f).height(2.dp).background(accent))
                }
                HudText(if (s.secs) c.ss else "M", size = 10.sp, color = if (s.secs) accent else t.dim, spacing = 0.2.em)
            }
            HudText(c.mm, size = 96.sp, display = true, spacing = 0.em, color = t.soft)
            c.date?.let { HudText(it, Modifier.padding(top = 6.dp), size = 11.sp, color = t.dim, spacing = 0.2.em) }
        }
    }
}
