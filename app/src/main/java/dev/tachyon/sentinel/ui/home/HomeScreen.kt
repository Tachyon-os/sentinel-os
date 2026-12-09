package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.HudViewModel
import dev.tachyon.sentinel.QuickTab
import dev.tachyon.sentinel.View
import dev.tachyon.sentinel.UiState
import dev.tachyon.sentinel.data.dockApps
import dev.tachyon.sentinel.system.readout
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.faces.ClockState
import dev.tachyon.sentinel.ui.theme.LocalTokens

@Composable
fun HomeScreen(ui: UiState, clock: ClockState, vm: HudViewModel) {
    val s = ui.settings; val t = LocalTokens.current; val ctx = LocalContext.current
    val values by produceState(emptyMap<dev.tachyon.sentinel.data.Readout, String>(), s.slots, clock.mm) {
        value = s.slots.associateWith { readout(it, ctx) }
    }
    val dragged = remember { mutableStateOf(0f) }
    Box(Modifier.fillMaxSize()) {
        // gesture layer under the content: empty space receives the gestures, buttons keep their own
        Box(Modifier.fillMaxSize()
            .pointerInput(s.doubleTap, s.hold) {
                detectTapGestures(
                    onDoubleTap = { vm.act(actionFor(Gesture.DOUBLE_TAP, s)) },
                    onLongPress = { vm.act(actionFor(Gesture.HOLD, s)) },
                )
            }
            .pointerInput(s.swipeUp, s.swipeDown) {
                val threshold = 70.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = { dragged.value = 0f },
                    onVerticalDrag = { _, dy -> dragged.value += dy },
                    onDragEnd = {
                        val dy = dragged.value
                        if (dy < -threshold) vm.act(actionFor(Gesture.SWIPE_UP, s)) else if (dy > threshold) vm.act(actionFor(Gesture.SWIPE_DOWN, s))
                    },
                )
            })
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 16.dp)) {
            Header(s.unitId, clock.ss, s.showHeader) { vm.open(View.SETTINGS) }
            Hatch(Modifier.padding(top = 14.dp).width(90.dp), color = if (s.showHeader) t.fg else t.bg.copy(alpha = 0f), height = 6.dp)
            ClockFace(clock, s, { vm.openQuick(QuickTab.CHRONO) }, Modifier.align(Alignment.CenterHorizontally).padding(top = 26.dp))
            if (s.showSlots) Readouts(s.slots, values, Modifier.padding(top = 26.dp))
            Spacer(Modifier.weight(1f))
            if (s.showHint) HudText(hintText(s), Modifier.align(Alignment.CenterHorizontally), size = 10.sp, color = t.mute, spacing = 0.1.em)
            HudButton({ vm.open(View.INDEX) }, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) {
                Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(Icons.UP, size = 14.dp, color = t.soft)
                    HudText("ALL UNITS // ${ui.apps.size}", color = t.soft, spacing = 0.3.em)
                }
            }
            Spacer(Modifier.height(8.dp))
            Dock(dockApps(ui.apps, s), s, vm.repo::icon, vm::launch, vm::openMenu)
        }
    }
}
