package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

// stacked digits sit line to line, so the row under them fits inside the 300 dp face
private val tight = TextStyle(lineHeight = 1.em, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))
private val outline = tight.copy(drawStyle = Stroke(width = 2f))

@Composable
fun BlockFace(c: ClockState, s: Settings) {
    val accent = LocalAccent.current
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(if (s.block == BlockLayout.ROW) 10.dp else 6.dp)) {
            Caption("CHRONO // ${c.ampm}")
            if (s.block == BlockLayout.STACK) {
                HudText(c.hh, size = 88.sp, display = true, spacing = 0.em, style = tight)
                HudText(c.mm, size = 88.sp, display = true, spacing = 0.em, style = outline)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudText(c.hh, size = 66.sp, display = true, spacing = 0.em)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(2) { Box(Modifier.size(7.dp).background(accent)) }
                    }
                    HudText(c.mm, size = 66.sp, display = true, spacing = 0.em, style = outline)
                }
                Hatch(Modifier.fillMaxWidth(), color = LocalTokens.current.line(.5f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (s.secs) HudText(":${c.ss}", size = 12.sp, color = accent, spacing = 0.2.em)
                c.date?.let { HudText(it, size = 12.sp, spacing = 0.2.em) }
            }
        }
    }
}
