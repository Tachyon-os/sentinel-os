package dev.tachyon.sentinel

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.IndexStyle
import dev.tachyon.sentinel.data.PanelStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.ui.home.PlayerSheet
import dev.tachyon.sentinel.ui.home.StyledHome
import dev.tachyon.sentinel.ui.home.previewKit
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Every main screen with OLED BLACK on, to check how black and how readable each one is. */
class OledShots {
    @get:Rule val rule = createComposeRule()
    private val base = Settings(font = FontId.CHAKRA, oled = true)
    private val apps = listOf("Arena", "Bank", "Browser", "Calendar", "Camera", "Chat", "Clock", "Files", "Gallery", "Mail", "Maps", "Music", "Notes", "Phone", "Podcasts", "Weather")
        .map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
    private val icon = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also {
        android.graphics.Canvas(it).drawCircle(48f, 48f, 36f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3DDC84.toInt() })
    }.asImageBitmap()

    @Test fun oledScreensDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        val now = 10_000_000_000L
        fun sig(k: String, pkg: String, app: String, title: String, text: String, ago: Long) = Signal(k, pkg, 0, title, text, now - ago * 60_000, ongoing = false, summary = false, app = app)
        val list = listOf(sig("c1", "pkg.chat", "Chat", "Ana", "are we still on for tonight?", 2), sig("g1", "pkg.github", "GitHub", "sentinel-os", "CI passed", 3),
            sig("a1", "pkg.agenda", "Agenda", "Standup in 10 min", "Room 2", 9), sig("p1", "pkg.parcel", "Parcel", "Out for delivery", "Arriving today, 14:00 to 18:00", 25))
        val art = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).also { android.graphics.Canvas(it).drawColor(0xFF6A3A2E.toInt()) }
        val track = Track("The Long Way Back", "Mira K.", art, playing = false, app = "Mochy", duration = 344_000, position = 102_000, updatedAt = 0)
        var s by mutableStateOf(base); var screen by mutableStateOf("home")
        rule.setContent {
            HudTheme(s, 12, null) {
                Box(Modifier.size(392.dp, 820.dp).background(LocalTokens.current.bg).testTag("oled")) {
                    when (screen) {
                        "home" -> StyledHome(previewKit(s, apps) { icon })
                        "index" -> IndexScreen(apps, s, emptyMap(), { icon }, {}, {}, {}, {})
                        "signals" -> SignalsPanel(list, emptyList(), s, { _, _ -> icon }, {}, {}, {}, now = now)
                        "settings" -> SystemConfig(s, apps, {}, {})
                        "display" -> SystemConfig(s, apps, {}, {}, startAt = "DISPLAY")
                        "player" -> PlayerSheet(track, false, {}, {}, {}, s)
                    }
                }
            }
        }
        fun shot(name: String) { rule.mainClock.advanceTimeBy(2500); rule.waitForIdle(); save(dir, "oled_$name") }
        for (h in HomeStyle.entries) { s = base.copy(homeStyle = h); shot("home_${h.name}") }
        screen = "index"
        for (i in listOf(IndexStyle.SPLIT, IndexStyle.SENTINEL, IndexStyle.DECK)) { s = base.copy(matchIndex = false, indexStyle = i); shot("index_${i.name}") }
        screen = "signals"
        for (p in listOf(PanelStyle.SHEET, PanelStyle.ORIGINAL, PanelStyle.TRIAGE)) { s = base.copy(panelStyle = p); shot("signals_${p.name}") }
        s = base
        screen = "settings"; shot("settings_LIST")
        screen = "display"; shot("settings_DISPLAY")
        screen = "player"; shot("player")
    }

    private fun save(dir: File, name: String) {
        val image = rule.onNodeWithTag("oled").captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
