package dev.tachyon.sentinel.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** One choice in a segmented group. [swatch] adds a color square, [font] previews a typeface. */
data class Opt(val text: String, val selected: Boolean, val swatch: Color? = null, val font: FontFamily? = null, val onClick: () -> Unit)

@Composable
fun OptionButton(o: Opt, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    HudButton(o.onClick, modifier.height(44.dp).background(if (o.selected) t.fg else Color.Transparent).border(1.dp, if (o.selected) t.fg else t.line(.3f)), label = o.text) {
        Row(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            o.swatch?.let { Box(Modifier.size(8.dp).background(it)) }
            HudText(o.text, size = 10.sp, color = if (o.selected) t.bg else t.soft, spacing = if (o.font != null) 0.02.em else 0.12.em,
                style = if (o.font != null) TextStyle(fontFamily = o.font) else TextStyle.Default)
        }
    }
}

/** Options laid out in rows of [columns] equal cells. */
@Composable
fun OptionGrid(options: List<Opt>, columns: Int, modifier: Modifier = Modifier) =
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in options.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.forEach { OptionButton(it, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

/** Block header: accent tick, label, hairline to the edge. */
@Composable
fun GroupLabel(text: String) {
    val t = LocalTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(2.dp, 10.dp).background(LocalAccent.current))
        Caption(text)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.12f)))
    }
}

@Composable
fun OptionGroup(label: String, options: List<Opt>, columns: Int, modifier: Modifier = Modifier) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) { GroupLabel(label); OptionGrid(options, columns) }

fun <T> choices(current: T, vararg options: Pair<T, String>, set: (T) -> Unit) = options.map { (v, text) -> Opt(text, current == v) { set(v) } }

fun onOff(current: Boolean, set: (Boolean) -> Unit) = choices(current, true to "ON", false to "OFF", set = set)

/** Numbered settings section: "01 DISPLAY", a description, then its blocks 24 dp apart. */
@Composable
fun Section(num: String, title: String, desc: String, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalTokens.current
    // closed by default so the page reads as a short index; tap the title to open
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().drawBehind { drawLine(t.line(.12f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }.padding(vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        HudButton({ open = !open }, Modifier.fillMaxWidth().testTag("section_$title"), label = "${if (open) "Close" else "Open"} $title") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HudText(num, size = 11.sp, color = LocalAccent.current)
                        HudText(title, size = 14.sp, display = true, spacing = 0.1.em)
                    }
                    HudText(desc, size = 10.sp, color = t.dim, maxLines = 3)
                }
                LineIcon(if (open) Icons.UP else Icons.DOWN, size = 16.dp, color = if (open) LocalAccent.current else t.dim)
            }
        }
        if (open) content()
    }
}

/** Two option groups side by side. */
@Composable
fun Pair2(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }
