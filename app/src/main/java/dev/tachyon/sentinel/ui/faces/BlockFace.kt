package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

// stacked digits sit line to line
private val tight = TextStyle(lineHeight = 1.em, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))
private val outline = tight.copy(drawStyle = Stroke(width = 2f))

/** BLOCK: hours solid, minutes as an outline that fills from the bottom as the minute passes. Stacked, or in a row. */
@Composable
fun BlockFace(c: ClockState, s: Settings) {
    // the fill runs whether or not the seconds are shown
    val fill = c.second / 60f
    val date: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.L)) {
            c.date?.let { HudText(it, size = 12.sp, spacing = 0.2.em) }
            HudText(c.dayName.take(3), size = 12.sp, color = LocalTokens.current.dim, spacing = 0.2.em)
        }
    }
    if (s.block == BlockLayout.ROW) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Caption("CHRONO //"); HudText(c.ampm.ifEmpty { "24H" }, size = 10.sp, display = true) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
            HudText(c.hh, size = 74.sp, display = true, spacing = 0.em, style = tight)
            Column(verticalArrangement = Arrangement.spacedBy(Gap.M)) { repeat(2) { Box(Modifier.size(7.dp).background(LocalAccent.current)) } }
            Minutes(c.mm, 74.sp, fill)
        }
        if (s.secs) Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Gap.S)) { Rail(c.second, vertical = false); Seconds(c) }
        date()
    } else Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            Caption("CHRONO //")
            HudText(c.hh, Modifier.padding(top = Gap.Xs), size = 112.sp, display = true, spacing = 0.em, style = tight)
            Minutes(c.mm, 112.sp, fill)
            date()
        }
        Column(Modifier.padding(vertical = Gap.Xl), Arrangement.spacedBy(Gap.L), Alignment.End) {
            HudText(c.ampm.ifEmpty { "24H" }, size = 10.sp, display = true)
            if (s.secs) { Rail(c.second, vertical = true); Seconds(c) }
        }
    }
}

/** The minutes as an outline, with a solid copy clipped to fill from the bottom. */
@Composable
private fun Minutes(mm: String, fontSize: TextUnit, fill: Float) = Box {
    HudText(mm, size = fontSize, display = true, spacing = 0.em, style = outline)
    HudText(mm, Modifier.drawWithContent { clipRect(top = size.height * (1f - fill)) { this@drawWithContent.drawContent() } },
        size = fontSize, display = true, spacing = 0.em, style = tight)
}

/** 30 ticks, one per two seconds; every fifth is long. */
@Composable
private fun Rail(second: Int, vertical: Boolean) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val tick: @Composable (Int) -> Unit = { i ->
        val long = i % 5 == 0; val color = if (i < second / 2) accent else t.line(.15f)
        Box(if (vertical) Modifier.width(if (long) 14.dp else 8.dp).height(2.dp).background(color) else Modifier.height(if (long) 14.dp else 8.dp).width(2.dp).background(color))
    }
    if (vertical) Column(Modifier.width(14.dp), Arrangement.spacedBy(Gap.Xs), Alignment.End) { repeat(30) { tick(it) } }
    else Row(Modifier.height(14.dp), Arrangement.spacedBy(Gap.Xs), Alignment.Bottom) { repeat(30) { tick(it) } }
}

@Composable
private fun Seconds(c: ClockState) = HudText(c.ss, size = 12.sp, color = LocalAccent.current)
