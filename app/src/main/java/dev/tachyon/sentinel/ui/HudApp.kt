package dev.tachyon.sentinel.ui

import androidx.compose.runtime.collectAsState
import dev.tachyon.sentinel.ui.settings.BackupUi
import android.net.Uri
import android.Manifest
import android.app.Activity
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import dev.tachyon.sentinel.system.AccessCard
import dev.tachyon.sentinel.system.AdminLock
import dev.tachyon.sentinel.system.openAccessibility
import dev.tachyon.sentinel.system.openNotificationAccess
import dev.tachyon.sentinel.system.openOwnAppInfo
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.ui.sheets.AccessSheet
import dev.tachyon.sentinel.ui.sheets.QuickConfig
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.sheets.IconPicker
import dev.tachyon.sentinel.data.WxMode
import dev.tachyon.sentinel.ui.home.PlayerSheet
import dev.tachyon.sentinel.data.AppCategory
import dev.tachyon.sentinel.data.type
import dev.tachyon.sentinel.ui.sheets.UnitMenu
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@Composable
fun HudApp(vm: HudViewModel, isHome: () -> Boolean, onSetHome: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val s = ui.settings
    val needsSeconds by androidx.compose.runtime.rememberUpdatedState(s.secs || s.showHeader)
    val now = remember { tickerFlow { needsSeconds } }.collectAsStateWithLifecycle(LocalDateTime.now())
    // only the views that show the time read these, so the rest of the screen does not redraw every second
    val clock = remember(s) { derivedStateOf { clockState(now.value, s) } }
    val hour by remember { derivedStateOf { now.value.hour } }

    val view = LocalView.current
    // a sheet opening over the INDEX search closes the keyboard; the window-level call works even after focus moved
    val sheetOpen = ui.nav.iconFor != null || ui.nav.menuKey != null || ui.nav.quick != null || ui.nav.card != null || ui.nav.player
    LaunchedEffect(sheetOpen) {
        val window = (view.context as? Activity)?.window
        if (sheetOpen && window != null) WindowCompat.getInsetsController(window, view).hide(WindowInsetsCompat.Type.ime())
    }

    // re-applied when the view changes: a pull from the top edge makes Android reveal the bars, and they should not stay
    LaunchedEffect(s.hideStatusBar, s.hideNavBar, ui.nav) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        fun apply() = bars.run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (s.hideStatusBar) hide(WindowInsetsCompat.Type.statusBars()) else show(WindowInsetsCompat.Type.statusBars())
            if (s.hideNavBar) hide(WindowInsetsCompat.Type.navigationBars()) else show(WindowInsetsCompat.Type.navigationBars())
        }
        apply(); delay(350); apply()
    }

    val version by vm.mediaVersion.collectAsStateWithLifecycle()
    val customFont = remember(version) { vm.media.font }
    val wallpaper = remember(version) { vm.media.wallpaper }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(vm::saveWallpaper) }
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::saveFont) }

    // the NEXT readout needs calendar access; ask once when it is on screen
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val ctx = LocalContext.current
    LaunchedEffect(Readout.NEXT in s.slots) {
        if (Readout.NEXT in s.slots && !ui.access.calendar) askCalendar.launch(Manifest.permission.READ_CALENDAR)
    }
    // weather by location asks for rough location once it is turned on without a city
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    LaunchedEffect(s.weather != WxMode.OFF || Readout.WX in s.slots, s.wxCity.isBlank()) {
        if ((s.weather != WxMode.OFF || Readout.WX in s.slots) && s.wxCity.isBlank() && !ui.access.location) askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    // backups: a folder picked once, and any zip to restore from
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let(vm::setBackupFolder) }
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::restoreBackup) }
    val backups by vm.backups.collectAsState()
    LaunchedEffect(ui.nav.view == View.SETTINGS) { if (ui.nav.view == View.SETTINGS && s.backupFolder.isNotEmpty()) vm.listBackups() }
    val askAdmin = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refreshAccess() }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val askPhone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshAccess() }
    val grants = Grants(
        isHome = isHome(), home = onSetHome,
        notifications = { openNotificationAccess(ctx) }, lock = { openAccessibility(ctx) },
        admin = { if (ui.access.admin) vm.dropAdmin() else askAdmin.launch(AdminLock.request(ctx)) },
        calendar = { askCalendar.launch(Manifest.permission.READ_CALENDAR) },
        phone = { askPhone.launch(Manifest.permission.READ_PHONE_STATE) },
        location = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        microphone = { askMic.launch(Manifest.permission.RECORD_AUDIO) },
    )

    BackHandler(ui.nav != Nav()) { vm.close() }
    HudTheme(s, hour, customFont) {
        val buzz = rememberFeedback()
        val inIndex = ui.nav.view == View.INDEX
        var seen by remember { mutableStateOf(inIndex) }
        LaunchedEffect(inIndex) { if (inIndex != seen) { buzz(false); seen = inIndex } }
        Box(Modifier.fillMaxSize()) {
            Backdrop(s, wallpaper, version)
            when (ui.nav.view) {
                View.HOME -> HomeScreen(ui, clock, vm)
                View.LAUNCH -> ui.nav.launching?.let { LaunchFx(it.label(s), it.pkg, s.fx) { vm.open(View.HOME) } }
                View.INDEX -> IndexScreen(ui.apps, s, ui.uses, { key: String -> vm.repo.icon(key, s.iconPack, s.customIcons[key]) }, vm::launch, vm::openMenu, vm::update, vm::close,
                    alerts = if (s.badges) dev.tachyon.sentinel.data.alerted(ui.apps, ui.signals) else emptySet())
                View.SETTINGS -> SystemConfig(
                    s, ui.apps, vm::update, vm::close,
                    onPickFont = { pickFont.launch(arrayOf("font/ttf", "font/otf", "font/woff", "font/woff2", "application/x-font-ttf", "application/octet-stream")) },
                    onPickWallpaper = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    customFont = customFont, wallpaperName = remember(version) { vm.media.wallpaperName }, access = ui.access, grants = grants,
                    backup = BackupUi(
                        s.backupFolder.takeIf { it.isNotEmpty() }?.let { Uri.parse(it).lastPathSegment?.substringAfterLast(':')?.ifEmpty { "STORAGE" }?.uppercase() },
                        backups, { pickFolder.launch(null) }, vm::exportBackup, vm::restoreBackup,
                        { pickBackup.launch(arrayOf("application/zip", "application/octet-stream")) },
                    ),
                )
            }
            if (ui.nav.signals) SignalsPanel(ui.signals, ui.apps, s, { key: String -> vm.repo.icon(key, s.iconPack, s.customIcons[key]) }, vm::openSignal, vm::clearSignals, vm::close, vm::dismissSignal)
            if (ui.nav.player) ui.track?.let { track ->
                PlayerSheet(track, dev.tachyon.sentinel.data.isVideoApp(track.pkg), vm::media, vm::openPlayer, vm::close, s)
            }
            ui.nav.card?.let { card ->
                AccessSheet(card, { if (card == AccessCard.SIGNALS) openNotificationAccess(ctx) else askAdmin.launch(AdminLock.request(ctx)); vm.showCard(null) }, { openOwnAppInfo(ctx) }, vm::close)
            }
            ui.nav.quick?.let { tab -> QuickConfig(tab, s, ui.apps, vm::openQuick, vm::update, { vm.open(View.SETTINGS) }, vm::close) }
            ui.nav.menuKey?.let { key -> ui.apps.firstOrNull { it.key == key } }?.let { app ->
                UnitMenu(app, s, vm::update, { vm.openInfo(app.key) }, { vm.uninstall(app.key) }, vm::close) { vm.pickIcon(app.key) }
            }
            ui.nav.iconFor?.let { key -> ui.apps.firstOrNull { it.key == key }?.let { app -> IconPicker(app, s, vm.repo, vm::update) { vm.pickIcon(null) } } }
            ui.nav.toast?.let { text ->
                LaunchedEffect(text) { delay(2200); vm.toast(null) }
                Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 120.dp)
                    .background(LocalTokens.current.panel).brackets(LocalTokens.current.fg).padding(14.dp, 10.dp)) { HudText(text) }
            }
        }
    }
}
