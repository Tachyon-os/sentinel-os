package dev.tachyon.sentinel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tachyon.sentinel.HudViewModel
import dev.tachyon.sentinel.Nav
import dev.tachyon.sentinel.View
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.faces.tickerFlow
import dev.tachyon.sentinel.ui.home.HomeScreen
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@Composable
fun HudApp(vm: HudViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val s = ui.settings
    val needsSeconds by androidx.compose.runtime.rememberUpdatedState(s.secs || s.showHeader)
    val now by remember { tickerFlow { needsSeconds } }.collectAsStateWithLifecycle(LocalDateTime.now())
    val clock = remember(now, s) { clockState(now, s) }

    BackHandler(ui.nav != Nav()) { vm.close() }
    HudTheme(s, now.hour, customFont = null) {
        Box(Modifier.fillMaxSize()) {
            Backdrop(s)
            when (ui.nav.view) {
                View.HOME, View.LAUNCH -> HomeScreen(ui, clock, vm)
                View.INDEX -> Placeholder("INDEX // TASK 7") { vm.close() }
                View.SETTINGS -> Placeholder("SYSTEM CONFIG // TASK 8") { vm.close() }
            }
            ui.nav.toast?.let { text ->
                LaunchedEffect(text) { delay(2200); vm.toast(null) }
                Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 120.dp)
                    .background(LocalTokens.current.panel).brackets(LocalTokens.current.fg).padding(14.dp, 10.dp)) { HudText(text) }
            }
        }
    }
}

@Composable
private fun Placeholder(title: String, onBack: () -> Unit) =
    Box(Modifier.fillMaxSize(), Alignment.Center) { HudButton(onBack) { HudText(title) } }
