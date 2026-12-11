package dev.tachyon.sentinel

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.WordsStyle
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.index.IndexScreen
import dev.tachyon.sentinel.ui.theme.HudTheme
import dev.tachyon.sentinel.ui.theme.LocalTokens
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDateTime

/**
 * Draws every face as it looks on the phone and saves the pictures with the test results (the CI run keeps them as
 * the "face-shots" artifact), so a face can be checked without a device. Doubles as a check that every face draws.
 */
class FaceShots {
    @get:Rule val rule = createComposeRule()

    private val base = Settings(font = FontId.TEKTUR)
    private val shots = Face.entries.map { it.name to base.copy(face = it) } + listOf(
        "BLOCK_ROW" to base.copy(face = Face.BLOCK, block = BlockLayout.ROW),
        "BLOCK_SECS" to base.copy(face = Face.BLOCK, secs = true),
        "BLOCK_ROW_SECS" to base.copy(face = Face.BLOCK, block = BlockLayout.ROW, secs = true),
        "BLOCK_MICHROMA" to Settings(face = Face.BLOCK, secs = true),
        "WORDS_POSTER" to base.copy(face = Face.WORDS, words = WordsStyle.POSTER),
        "WORDS_EXACT" to base.copy(face = Face.WORDS, words = WordsStyle.EXACT),
        "TAPE_SECS" to base.copy(face = Face.TAPE, secs = true),
        "ROLL_SECS" to base.copy(face = Face.ROLL, secs = true),
        "DIAL_SECS" to base.copy(face = Face.DIAL, secs = true),
        "TAPE_SECS_NO_DATE" to base.copy(face = Face.TAPE, secs = true, date = DateFmt.OFF),
        "BLOCK_SPACE_SECS_NO_DATE" to base.copy(face = Face.BLOCK, font = FontId.SPACE, secs = true, date = DateFmt.OFF),
        "BLOCK_PLEX_SECS_NO_DATE" to base.copy(face = Face.BLOCK, font = FontId.PLEX, secs = true, date = DateFmt.OFF),
        "WORDS_EXACT_NO_DATE" to base.copy(face = Face.WORDS, words = WordsStyle.EXACT, date = DateFmt.OFF),
    ) + Face.entries.map { "${it.name}_NO_DATE" to base.copy(face = it, date = DateFmt.OFF) }

    @Test fun everyFaceDraws() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first(), "additional_test_output").apply { mkdirs() }
        var s by mutableStateOf(base)
        rule.setContent {
            HudTheme(s, 12, null) {
                showIndex?.let { apps ->
                    Box(Modifier.size(392.dp, 760.dp).background(LocalTokens.current.bg).testTag("index")) { IndexScreen(apps, s, emptyMap(), { null }, {}, {}, {}, {}) }
                } ?: Box(Modifier.width(392.dp).background(LocalTokens.current.bg).padding(24.dp).testTag("shot")) {
                    ClockFace(clockState(LocalDateTime.of(2026, 12, 11, 13, 31, 27), s), s, {})
                }
            }
        }
        val apps = listOf("Arena", "Bank", "Browser", "Calendar", "Camera", "Chat", "Clock", "Files", "Gallery", "Mail", "Maps", "Music", "Notes", "Phone", "Podcasts", "Weather")
            .map { AppEntry("pkg.${it.lowercase()}/.Main#0", "pkg.${it.lowercase()}", it, 0) }
        showIndex = apps
        rule.waitForIdle()
        save(dir, "screen_INDEX", "index")
        showIndex = null
        for ((name, settings) in shots) {
            s = settings
            rule.waitForIdle()
            save(dir, "face_$name", "shot")
        }
    }

    private var showIndex by mutableStateOf<List<AppEntry>?>(null)

    private fun save(dir: File, name: String, tag: String) {
        val image = rule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
