package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.data.litCells
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

@Composable
fun Readouts(slots: List<Readout>, values: Map<Readout, String>, notifAlert: Boolean, modifier: Modifier = Modifier, labels: Map<Readout, String> = emptyMap(), notes: Map<Readout, String> = emptyMap(),
    power: Power? = null,
) {
    val line = LocalTokens.current.line(.3f); val accent = LocalAccent.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        for (r in slots) Column(
            Modifier.weight(1f).drawBehind { drawLine(if (r == Readout.NOTIF && notifAlert) accent else line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (r == Readout.PWR && power?.charging == true) Caption("CHARGING", color = accent) else Caption(labels[r] ?: r.name)
            HudText(values[r] ?: "--", size = 16.sp, display = true, spacing = 0.em, color = if (r == Readout.NOTIF && notifAlert) accent else LocalTokens.current.fg)
            if (r == Readout.PWR && power != null) PowerBar(power)
            notes[r]?.let { HudText(it, size = 9.sp, color = LocalTokens.current.dim, spacing = 0.1.em) }
        }
    }
}

/** Battery level and whether it is charging, read live from the battery broadcast. */
data class Power(val level: Int, val charging: Boolean)

/** Ten cells under PWR. While charging, a sweep runs from the charge up to full; low battery turns the cells accent. */
@Composable
private fun PowerBar(p: Power) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val lit = litCells(p.level)
    val sweep by if (p.charging && LocalMotion.current) rememberInfiniteTransition("charge").animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), "sweep")
        else remember { mutableFloatStateOf(0f) }
    val filling = lit + ((10 - lit) * sweep).toInt()
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(2.dp)) {
        repeat(10) { i ->
            val c = when {
                i < lit -> if (p.charging || p.level <= 15) accent else t.fg
                p.charging && i < filling -> accent.copy(alpha = .35f)
                else -> t.line(.15f)
            }
            Box(Modifier.weight(1f).height(4.dp).background(c))
        }
    }
}
