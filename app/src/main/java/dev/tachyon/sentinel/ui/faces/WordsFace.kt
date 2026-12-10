package dev.tachyon.sentinel.ui.faces

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

private val linking = setOf("PAST", "TO", "O'CLOCK")

/** WORDS: the time spelled out, with one dot per minute past the last five. */
@Composable
fun WordsFace(c: ClockState, s: Settings) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val minute = c.mm.toInt()
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            wordTime(c.hh.toInt(), minute).replace("TWENTY FIVE", "TWENTY-FIVE").split(" ").forEach { w ->
                HudText(w, size = if (w in linking) 16.sp else 30.sp, display = true, spacing = 0.06.em, color = if (w in linking) t.dim else t.fg)
            }
            Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                repeat(4) { i -> Box(Modifier.size(6.dp).then(if (i < minute % 5) Modifier.background(accent) else Modifier.border(1.dp, t.line(.3f)))) }
                if (s.secs) HudText(c.ss, Modifier.padding(start = 6.dp), size = 11.sp, color = accent)
            }
            c.date?.let { HudText(it, size = 11.sp, color = t.dim, spacing = 0.2.em) }
        }
    }
}
