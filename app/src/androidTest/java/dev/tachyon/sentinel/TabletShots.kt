package dev.tachyon.sentinel

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.Device
import dev.tachyon.sentinel.ui.LocalDevice
import dev.tachyon.sentinel.ui.home.StyledHome
import dev.tachyon.sentinel.ui.home.previewKit
import dev.tachyon.sentinel.ui.settings.SystemConfig
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Every home and the settings on a tablet, upright and sideways, drawn at tablet size and saved to look at. */
@OptIn(ExperimentalComposeUiApi::class)
class TabletShots {
    @get:Rule val rule = createComposeRule()
    private val apps = listOf("Arena", "Bank", "Browser", "Calendar", "Camera", "Chat", "Clock", "Files", "Gallery", "Mail", "Maps", "Music", "Notes", "Phone")
        .map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
    private val icon = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also {
        android.graphics.Canvas(it).drawCircle(48f, 48f, 36f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3DDC84.toInt() })
    }.asImageBitmap()

    @Test fun tabletScreensDraw() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var side by mutableStateOf(false); var screen by mutableStateOf("home")
        var s by mutableStateOf(Settings(font = FontId.CHAKRA, homeStyle = HomeStyle.SPLIT))
        rule.setContent {
            val w = if (side) 1280 else 800; val h = if (side) 800 else 1280
            // isWide() reads the window, so the window says it is the tablet's size
            val window = object : WindowInfo {
                override val isWindowFocused = true
                override val containerSize = IntSize(w * 2, h * 2)
            }
            CompositionLocalProvider(LocalWindowInfo provides window, LocalDevice provides Device(true, w, h, 10.5f, "TEST")) {
                HudTheme(s, 12, null) {
                    // laid out at the tablet's full size, then shrunk to fit the test phone's screen
                    val k = if (side) .3f else .45f
                    Box(Modifier.size((w * k).dp, (h * k).dp).testTag("tablet").layout { m, _ ->
                        val p = m.measure(Constraints.fixed(w.dp.roundToPx(), h.dp.roundToPx()))
                        layout((w * k).dp.roundToPx(), (h * k).dp.roundToPx()) { p.placeWithLayer(0, 0) { scaleX = k; scaleY = k; transformOrigin = TransformOrigin(0f, 0f) } }
                    }) {
                        Box(Modifier.size(w.dp, h.dp).background(LocalTokens.current.bg)) {
                            when (screen) {
                                "home" -> StyledHome(previewKit(s, apps) { icon })
                                "settings" -> SystemConfig(s, apps, {}, {}, startAt = "HOME")
                            }
                        }
                    }
                }
            }
        }
        fun shot(name: String) { rule.mainClock.advanceTimeBy(2500); rule.waitForIdle(); save(dir, "tablet_$name") }
        for (sideways in listOf(false, true)) {
            side = sideways
            val o = if (sideways) "SIDEWAYS" else "UPRIGHT"
            screen = "home"
            for (h in HomeStyle.entries) { s = s.copy(homeStyle = h); shot("${h.name}_$o") }
            screen = "settings"; shot("settings_$o")
        }
    }

    private fun save(dir: File, name: String) {
        val image = rule.onNodeWithTag("tablet").captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
