package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Theme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeTest {
    private val schedule = Settings(theme = Theme.AUTO, autoBy = AutoBy.SCHEDULE)

    @Test fun autoScheduleSwitchesAt7And19() {
        assertEquals(false, isLight(schedule, 6, systemDark = false))
        assertEquals(true, isLight(schedule, 7, systemDark = true))
        assertEquals(true, isLight(schedule, 18, systemDark = true))
        assertEquals(false, isLight(schedule, 19, systemDark = false))
    }

    @Test fun autoSystemFollowsDeviceSetting() {
        val s = Settings(theme = Theme.AUTO)
        assertEquals(false, isLight(s, 12, systemDark = true))
        assertEquals(true, isLight(s, 12, systemDark = false))
        assertEquals(false, isLight(Settings(theme = Theme.DARK), 12, systemDark = false))
        assertEquals(true, isLight(Settings(theme = Theme.LIGHT), 0, systemDark = true))
    }

    @Test fun whiteAccentFlipsInLight() {
        val white = Settings(accent = 0xFFE8E8E8)
        assertEquals(Color(0xFF111111), effectiveAccent(white, light = true))
        assertEquals(Color(0xFFE8E8E8), effectiveAccent(white, light = false))
        assertEquals(Color(0xFFE5322D), effectiveAccent(Settings(), light = true))
    }

    @Test fun contrastMatchesWcag() {
        assertEquals(21.0, contrast(Color.Black, Color.White), 0.01)
        assertTrue(contrast(Color(0xFFE5322D), Color(0xFF050505)) >= 4.5)
    }

    @Test fun presetPaletteIsReadable() {
        for (t in listOf(DarkTokens, LightTokens)) for (bg in listOf(t.bg, t.panel)) for (fg in listOf(t.fg, t.dim, t.mute, t.soft))
            assertTrue(contrast(fg, bg) >= 4.5, "$fg on $bg")
    }

    @Test fun missingCustomFontFallsBack() {
        assertEquals(FontId.MICHROMA, resolveFont(FontId.CUSTOM, File("gone.ttf"), { it.exists() }, FontId.MICHROMA))
        assertEquals(FontId.SHARE, resolveFont(FontId.CUSTOM, null, { true }, FontId.SHARE))
        assertEquals(FontId.CUSTOM, resolveFont(FontId.CUSTOM, File("x.ttf"), { true }, FontId.SHARE))
        assertEquals(FontId.INTER, resolveFont(FontId.INTER, null, { false }, FontId.SHARE))
    }
}

class PaletteTest {
    @Test fun sentinelPresetsComeFirstThenCatppuccin() {
        assertEquals("SENTINEL", Palettes.first().name)
        val mocha = Palettes.first { it.name == "CATPPUCCIN · MOCHA" }
        assertEquals(14, mocha.colors.size)
        assertEquals(0xFFCBA6F7, mocha.colors.first { it.first == "MAUVE" }.second)
        assertEquals(setOf("LATTE", "FRAPPÉ", "MACCHIATO", "MOCHA"), Palettes.filter { it.name.startsWith("CATPPUCCIN") }.map { it.name.substringAfter("· ") }.toSet())
    }

    @Test fun paletteOfFindsTheGroupHoldingTheAccent() {
        assertEquals("DRACULA", paletteOf(0xFFBD93F9)?.name)
        assertEquals(null, paletteOf(0xFF123456))
    }
}

class PaletteThemeTest {
    @Test fun themedPalettesRepaintTheSurfaces() {
        assertEquals(Color(0xFF2E3440), tokensFor(Settings(palette = "NORD"), light = false).bg)
        assertEquals(DarkTokens, tokensFor(Settings(), light = false))
        assertEquals(null, Palettes.first().tokens)
    }

    @Test fun lattePaletteIsLightWhateverTheThemeSays() {
        assertEquals(true, isLight(Settings(palette = "CATPPUCCIN · LATTE", theme = Theme.DARK), 12, systemDark = true))
        assertEquals(false, isLight(Settings(palette = "DRACULA", theme = Theme.LIGHT), 12, systemDark = false))
    }

    @Test fun pickingAColorSetsThePaletteOrClearsIt() {
        val nord = Palettes.first { it.name == "NORD" }
        assertEquals(Settings(accent = 0xFF88C0D0, palette = "NORD"), pick(Settings(), nord, 0xFF88C0D0))
        assertEquals(Settings(accent = 0xFFE5322D), pick(Settings(palette = "NORD"), Palettes.first(), 0xFFE5322D))
    }
}
