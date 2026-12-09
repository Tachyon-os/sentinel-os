package dev.tachyon.sentinel.ui.sheets

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.QuickTab
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.MAX_FAVS
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.move
import dev.tachyon.sentinel.data.toggleFav
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.settings.Opt
import dev.tachyon.sentinel.ui.settings.OptionButton
import dev.tachyon.sentinel.ui.settings.OptionGroup
import dev.tachyon.sentinel.ui.settings.Pair2
import dev.tachyon.sentinel.ui.settings.choices
import dev.tachyon.sentinel.ui.settings.onOff
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens

typealias Update = ((Settings) -> Settings) -> Unit

val faceNames = Face.entries.map { it to it.name }

/** Quick config sheet: hold on home or tap the clock. */
@Composable
fun QuickConfig(tab: QuickTab, s: Settings, apps: List<AppEntry>, onTab: (QuickTab) -> Unit, onUpdate: Update, onFull: () -> Unit, onClose: () -> Unit) {
    val t = LocalTokens.current
    Sheet(onClose) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Row(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                QuickTab.entries.forEach { OptionButton(Opt(it.name, it == tab) { onTab(it) }, Modifier.weight(1f)) }
            }
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Done") { LineIcon(Icons.CHECK) }
        }
        Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            when (tab) {
                QuickTab.CHRONO -> ChronoGroups(s, onUpdate)
                QuickTab.VIEW -> {
                    OptionGroup("THEME", choices(s.theme, Theme.DARK to "DARK", Theme.LIGHT to "LIGHT", Theme.AUTO to "AUTO") { v -> onUpdate { it.copy(theme = v) } }, 3)
                    OptionGroup("WALLPAPER", choices(s.wallpaper, *Wallpaper.entries.filter { it != Wallpaper.CUSTOM }.map { it to it.name }.toTypedArray()) { v -> onUpdate { it.copy(wallpaper = v) } }, 4)
                }
                QuickTab.SLOTS -> {
                    Caption("READOUTS UNDER THE CLOCK")
                    s.slots.forEachIndexed { i, r ->
                        Cycler("SLOT 0${i + 1}", r.name, { d -> onUpdate { it.copy(slots = it.slots.toMutableList().apply { this[i] = Readout.entries[Math.floorMod(r.ordinal + d, Readout.entries.size)] }) } })
                    }
                }
                QuickTab.DOCK -> DockTab(s, apps, onUpdate)
            }
            HudButton(onFull, Modifier.fillMaxWidth().border(1.dp, t.line(.3f))) { HudText("FULL SYSTEM CONFIG →", size = 10.sp, color = t.soft, spacing = 0.25.em) }
        }
    }
}

@Composable
fun ChronoGroups(s: Settings, onUpdate: Update) {
    OptionGroup("FACE", choices(s.face, *faceNames.toTypedArray()) { v -> onUpdate { it.copy(face = v) } }, 4)
    if (s.face == Face.BLOCK) OptionGroup("BLOCK LAYOUT", choices(s.block, BlockLayout.STACK to "STACKED", BlockLayout.ROW to "HORIZONTAL") { v -> onUpdate { it.copy(block = v) } }, 2)
    Pair2(
        { OptionGroup("FORMAT", choices(s.h24, true to "24H", false to "12H") { v -> onUpdate { it.copy(h24 = v) } }, 2, it) },
        { OptionGroup("SECONDS", onOff(s.secs) { v -> onUpdate { it.copy(secs = v) } }, 2, it) },
    )
    Pair2(
        { OptionGroup("DATE", choices(s.date, DateFmt.DMY to "D.M.Y", DateFmt.ISO to "ISO", DateFmt.OFF to "OFF") { v -> onUpdate { it.copy(date = v) } }, 3, it) },
        { OptionGroup("MOTION", onOff(s.motion) { v -> onUpdate { it.copy(motion = v) } }, 2, it) },
    )
}

@Composable
private fun Cycler(label: String, value: String, step: (Int) -> Unit) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        Caption(label, Modifier.width(72.dp))
        HudButton({ step(-1) }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Previous") { LineIcon(Icons.LEFT, size = 14.dp) }
        Box(Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)), Alignment.Center) { HudText(value) }
        HudButton({ step(1) }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Next") { LineIcon(Icons.RIGHT, size = 14.dp) }
    }
}

@Composable
private fun DockTab(s: Settings, apps: List<AppEntry>, onUpdate: Update) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    val byKey = apps.associateBy { it.key }
    val favs = s.favs.mapNotNull { byKey[it] }
    Caption("FAVORITES // ${favs.size} OF $MAX_FAVS · LEFT TO RIGHT")
    favs.forEachIndexed { i, a ->
        val name = a.label(s)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            Caption("FAV 0${i + 1}", Modifier.width(56.dp))
            Box(Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.2f)).padding(start = 10.dp), Alignment.CenterStart) { HudText(name) }
            HudButton({ onUpdate { it.copy(favs = it.favs.move(a.key, -1)) } }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Move $name left") { LineIcon(Icons.LEFT, size = 14.dp) }
            HudButton({ onUpdate { it.toggleFav(a.key) } }, Modifier.size(44.dp).border(1.dp, accent), label = "Remove $name") { LineIcon(Icons.CLOSE, size = 14.dp, color = accent) }
        }
    }
    val candidates = apps.filter { it.key !in s.favs }.sortedBy { it.label(s) }
    if (favs.count { it.key !in s.hidden } < MAX_FAVS && candidates.isNotEmpty()) {
        var pick by remember { mutableIntStateOf(0) }
        val a = candidates[Math.floorMod(pick, candidates.size)]
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            HudButton({ pick-- }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Previous app") { LineIcon(Icons.LEFT, size = 14.dp) }
            Box(Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f)), Alignment.Center) { HudText(a.label(s)) }
            HudButton({ pick++ }, Modifier.size(44.dp).border(1.dp, t.line(.3f)), label = "Next app") { LineIcon(Icons.RIGHT, size = 14.dp) }
            OptionButton(Opt("+ ADD", true) { onUpdate { it.toggleFav(a.key) } }, Modifier.width(92.dp))
        }
    }
}
