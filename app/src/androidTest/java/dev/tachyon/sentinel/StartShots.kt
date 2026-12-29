package dev.tachyon.sentinel

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.StartStyle
import dev.tachyon.sentinel.data.StartStyle.*
import dev.tachyon.sentinel.ui.launch.BootSequence
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runners.MethodSorters
import java.io.File

/** Each start-up style at the moment that shows it best, one test each and in order, with two accents. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class StartShots {
    @get:Rule val rule = createComposeRule()

    private fun shoot(style: StartStyle, ms: Long) {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        rule.mainClock.autoAdvance = false
        rule.setContent { HudTheme(Settings(font = FontId.CHAKRA, twoAccents = true), 12, null) {
            Box(Modifier.size(360.dp, 780.dp).background(LocalTokens.current.bg).testTag("start")) { BootSequence("USER-01", 3, style = style) {} } } }
        rule.mainClock.advanceTimeBy(ms)
        val image = rule.onNodeWithTag("start").captureToImage().asAndroidBitmap()
        File(dir, "start_${style.name}_$ms.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    // ECLIPSE first: an early frame, then the one with the corona fully grown
    @Test fun s00aEclipseEarly() = shoot(ECLIPSE, 400)
    @Test fun s00bEclipse() = shoot(ECLIPSE, 1150)
    @Test fun s01Gather() = shoot(GATHER, 1000)
    @Test fun s02Stars() = shoot(STARS, 1500)
    @Test fun s03Vortex() = shoot(VORTEX, 1000)
    @Test fun s04Comet() = shoot(COMET, 1250)
    @Test fun s05Shards() = shoot(SHARDS, 900)
    @Test fun s06Blueprint() = shoot(BLUEPRINT, 1650)
    @Test fun s07Sketch() = shoot(SKETCH, 1250)
    @Test fun s08Laser() = shoot(LASER, 1250)
    @Test fun s09Wireframe() = shoot(WIREFRAME, 1150)
    @Test fun s10Vector() = shoot(VECTOR, 1300)
    @Test fun s12Corona() = shoot(CORONA, 1250)
    @Test fun s13Phase() = shoot(PHASE, 1000)
    @Test fun s14Flare() = shoot(FLARE, 950)
    @Test fun s15Spotlight() = shoot(SPOTLIGHT, 950)
}
