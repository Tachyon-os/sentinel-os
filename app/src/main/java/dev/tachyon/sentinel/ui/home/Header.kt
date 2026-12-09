package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** Top row: unit id and live seconds (hideable), settings button (always there). */
@Composable
fun Header(unitId: String, seconds: () -> String, visible: Boolean, onSettings: () -> Unit) {
    val t = LocalTokens.current
    val shown = Modifier.alpha(if (visible) 1f else 0f)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
        Column(shown, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HudText("UNIT // $unitId")
            HudText("SEC_HOME RCN.002", color = t.dim)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(shown, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText("T+${seconds()}", color = t.dim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).alpha(blink()).background(LocalAccent.current))
                    HudText("LIVE", color = t.dim)
                }
            }
            HudButton(onSettings, Modifier.size(44.dp).brackets(t.fg), label = "System settings") { LineIcon(Icons.SLIDERS, size = 18.dp, stroke = 1.4f) }
        }
    }
}
