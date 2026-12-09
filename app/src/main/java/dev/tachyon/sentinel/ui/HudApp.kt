package dev.tachyon.sentinel.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Readout
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tachyon.sentinel.HudViewModel
import dev.tachyon.sentinel.Nav
import dev.tachyon.sentinel.View
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.faces.tickerFlow
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.home.HomeScreen
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.launch.LaunchFx
import dev.tachyon.sentinel.ui.sheets.QuickConfig
import dev.tachyon.sentinel.ui.sheets.UnitMenu
import dev.tachyon.sentinel.ui.settings.SystemConfig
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

    val version by vm.mediaVersion.collectAsStateWithLifecycle()
    val customFont = remember(version) { vm.media.font }
    val wallpaper = remember(version) { vm.media.wallpaper }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(vm::saveWallpaper) }
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::saveFont) }

    // the NEXT readout needs calendar access; ask once when it is on screen
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val ctx = LocalContext.current
    LaunchedEffect(Readout.NEXT in s.slots) {
        if (Readout.NEXT in s.slots && ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED)
            askCalendar.launch(Manifest.permission.READ_CALENDAR)
    }

    BackHandler(ui.nav != Nav()) { vm.close() }
    HudTheme(s, now.hour, customFont) {
        Box(Modifier.fillMaxSize()) {
            Backdrop(s, wallpaper, version)
            when (ui.nav.view) {
                View.HOME -> HomeScreen(ui, clock, vm)
                View.LAUNCH -> ui.nav.launching?.let { LaunchFx(it.label(s), it.pkg, s.fx) { vm.open(View.HOME) } }
                View.INDEX -> IndexScreen(ui.apps, s, ui.uses, vm.repo::icon, vm::launch, vm::openMenu, vm::update, vm::close)
                View.SETTINGS -> SystemConfig(
                    s, ui.apps, vm::update, vm::close,
                    onPickFont = { pickFont.launch(arrayOf("font/ttf", "font/otf", "font/woff", "font/woff2", "application/x-font-ttf", "application/octet-stream")) },
                    onPickWallpaper = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    customFont = customFont, wallpaperName = remember(version) { vm.media.wallpaperName },
                )
            }
            ui.nav.quick?.let { tab -> QuickConfig(tab, s, ui.apps, vm::openQuick, vm::update, { vm.open(View.SETTINGS) }, vm::close) }
            ui.nav.menuKey?.let { key -> ui.apps.firstOrNull { it.key == key } }?.let { app ->
                UnitMenu(app, s, vm::update, { vm.openInfo(app.key) }, { vm.uninstall(app.key) }, vm::close)
            }
            ui.nav.toast?.let { text ->
                LaunchedEffect(text) { delay(2200); vm.toast(null) }
                Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 120.dp)
                    .background(LocalTokens.current.panel).brackets(LocalTokens.current.fg).padding(14.dp, 10.dp)) { HudText(text) }
            }
        }
    }
}
