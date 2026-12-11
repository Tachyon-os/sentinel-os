package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.BlockLayout
import dev.tachyon.sentinel.data.DateFmt
import dev.tachyon.sentinel.data.Face
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.faces.ClockFace
import dev.tachyon.sentinel.ui.faces.clockState
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

/** The minutes on BLOCK are drawn whole in every typeface and layout, date or not. */
class BlockFaceTest {
    @get:Rule val rule = createComposeRule()

    @Test fun minutesAreNeverCut() {
        var s by mutableStateOf(Settings(face = Face.BLOCK))
        rule.setContent {
            HudTheme(s, 12, null) { Box(Modifier.width(344.dp)) { ClockFace(clockState(LocalDateTime.of(2026, 12, 11, 13, 31, 27), s), s, {}) } }
        }
        for (font in FontId.entries - FontId.CUSTOM) for (layout in BlockLayout.entries) for (date in listOf(DateFmt.OFF, DateFmt.ISO)) for (secs in listOf(true, false)) {
            s = Settings(face = Face.BLOCK, font = font, block = layout, date = date, secs = secs)
            rule.waitForIdle()
            val hours = rule.onNodeWithText("13").fetchSemanticsNode().size.height
            rule.onAllNodesWithText("31").fetchSemanticsNodes().forEach {
                assertEquals("$font $layout date=$date secs=$secs", hours, it.size.height)
            }
        }
    }
}
