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
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import dev.tachyon.sentinel.ui.theme.LocalDisplayFont
import dev.tachyon.sentinel.data.DateFmt
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity

// stacked digits sit line to line
private val tight = TextStyle(lineHeight = 1.em, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))

/** BLOCK: hours solid, minutes as an outline that fills from the bottom as the minute passes. Stacked, or in a row. */
@Composable
fun BlockFace(c: ClockState, s: Settings) {
    // the fill runs whether or not the seconds are shown
    val fill = c.second / 60f
    val date: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.L)) {
            c.date?.let { HudText(it, size = 12.sp, spacing = 0.2.em) }
            // D.M.Y already starts with the day
            if (s.date == DateFmt.ISO) HudText(c.dayName.take(3), size = 12.sp, color = LocalTokens.current.dim, spacing = 0.2.em)
        }
    }
    // the digits sit as one group in the middle of the face, the rail right beside them; wide typefaces get smaller digits
    val stacked = fitDigits("88", 128.sp, 220.dp); val inRow = fitDigits("8888", 80.sp, 276.dp)
    if (s.block == BlockLayout.ROW) Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Column(Modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Caption("CHRONO //"); HudText(c.ampm.ifEmpty { "24H" }, size = 10.sp, display = true) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                Digits(c.hh, inRow)
                Column(verticalArrangement = Arrangement.spacedBy(Gap.M)) { repeat(2) { Box(Modifier.size(7.dp).background(LocalAccent.current)) } }
                Minutes(c.mm, inRow, fill)
            }
            if (s.secs) Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Gap.S)) { Rail(c.second, vertical = false); Seconds(c) }
            if (c.date != null) date()
        }
    } else Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Gap.L)) {
            Column {
                Caption("CHRONO //")
                Digits(c.hh, stacked, Modifier.padding(top = Gap.L))
                Minutes(c.mm, stacked, fill, Modifier.padding(top = Gap.M))
                if (c.date != null) Box(Modifier.padding(top = Gap.L)) { date() }
            }
            Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween, Alignment.End) {
                HudText(c.ampm.ifEmpty { "24H" }, size = 10.sp, display = true)
                if (s.secs) { Rail(c.second, vertical = true); Seconds(c) }
            }
        }
    }
}

/** The largest size up to [max] at which [sample] in the display typeface fits [width]. */
@Composable
private fun fitDigits(sample: String, max: TextUnit, width: Dp): TextUnit {
    val measurer = rememberTextMeasurer(); val font = LocalDisplayFont.current
    val w = measurer.measure(sample, TextStyle(fontFamily = font, fontSize = max, letterSpacing = 0.em)).size.width.coerceAtLeast(1)
    return with(LocalDensity.current) { (max.value * minOf(1f, width.toPx() / w)).sp }
}

/** Digits laid out only as tall as the digits themselves, so stacked lines sit close without the font's empty space. */
private fun Modifier.capHeight(fontSize: TextUnit) = layout { m, c ->
    // the line is measured at its full height, or a short slot would cut the digit's foot off
    val p = m.measure(c.copy(minHeight = 0, maxHeight = Constraints.Infinity)); val cap = (fontSize.toPx() * .72f).roundToInt()
    val base = p[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: (fontSize.toPx() * .95f).roundToInt()
    layout(p.width, cap) { p.place(0, cap - base) }
}

@Composable
private fun Digits(text: String, fontSize: TextUnit, modifier: Modifier = Modifier) =
    HudText(text, modifier.capHeight(fontSize), size = fontSize, display = true, spacing = 0.em, style = tight)

/** The minutes as an outline, with a solid copy clipped to fill from the bottom. */
@Composable
private fun Minutes(mm: String, fontSize: TextUnit, fill: Float, modifier: Modifier = Modifier) = Box(modifier) {
    // a stroke in dp, not pixels, so the outline stays clean on sharp screens
    val outline = tight.copy(drawStyle = Stroke(with(LocalDensity.current) { 1.5.dp.toPx() }))
    HudText(mm, Modifier.capHeight(fontSize), size = fontSize, display = true, spacing = 0.em, style = outline)
    // the clip is measured on the digit height, so the fill runs from the foot of the digits to their top
    HudText(mm, Modifier.drawWithContent { clipRect(top = size.height * (1f - fill)) { this@drawWithContent.drawContent() } }.capHeight(fontSize),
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
