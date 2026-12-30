package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.tachyon.sentinel.data.Day
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Weather
import dev.tachyon.sentinel.data.WeatherLook
import dev.tachyon.sentinel.data.WxVoice
import dev.tachyon.sentinel.system.Access
import dev.tachyon.sentinel.system.Atmos
import dev.tachyon.sentinel.ui.home.WeatherPage
import dev.tachyon.sentinel.ui.settings.AtmosPage
import dev.tachyon.sentinel.ui.settings.Grants
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The weather page swiped in from home, and its settings on ATMOS. */
class WeatherPageTest {
    @get:Rule val rule = createComposeRule()
    private val now = System.currentTimeMillis()
    private val sky = Atmos(
        Weather(24, "RAIN", 12, 27, 18, 70, now - 3_600_000, now + 3_600_000, List(12) { now + it * 900_000L to listOf(0, 10, 60, 80, 55, 20)[minOf(it, 5)] },
            List(24) { 18 + it % 9 }, List(24) { it * 3 }, uv = 4, days = List(7) { Day(17 + it % 2, 26 - it % 3, it * 10, "CLOUDY") }, feels = 25, humidity = 64, windFrom = 200),
        "SÃO PAULO", air = null,
    )

    @Test fun theLookIsTheUsersChoice() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WeatherPage(sky, s, {}, {}, {}) } }
        rule.onNodeWithTag("skyCard").assertExists()
        rule.onNodeWithText("RAIN IN 30 MIN · ABOUT 45 MIN").assertExists()
        rule.onNodeWithText("NEXT 7 DAYS").assertExists()
        s = s.copy(weatherLook = WeatherLook.BIG_SKY)
        rule.onNodeWithTag("bigSky").assertExists()
        rule.onNodeWithTag("skyCard").assertDoesNotExist()
    }

    @Test fun aTileOpensItsDetails() {
        var opened: Readout? = null
        rule.setContent { HudTheme(Settings(), 12, null) { WeatherPage(sky, Settings(), {}, { opened = it }, {}) } }
        rule.onNodeWithContentDescription("UV details").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(Readout.UV, opened) }
    }

    @Test fun atmosPicksThePagesLook() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { Column(Modifier.verticalScroll(rememberScrollState())) { AtmosPage(s, { f -> s = f(s) }, Access(), Grants()) } } }
        rule.onNodeWithTag("wxLook_BIG_SKY").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(WeatherLook.BIG_SKY, s.weatherLook) }
    }

    @Test fun everyLookDrawsAndTalks() {
        var s by mutableStateOf(Settings())
        rule.setContent { HudTheme(s, 12, null) { WeatherPage(sky, s, {}, {}, {}) } }
        for ((look, tag) in listOf(WeatherLook.SPEAK to "wxSpeak", WeatherLook.MOOD to "wxMood", WeatherLook.SCENE to "wxScene", WeatherLook.DIAL to "wxDial",
            WeatherLook.CHAT to "wxChat", WeatherLook.STACK to "wxStack", WeatherLook.POSTER to "wxPoster")) {
            s = s.copy(weatherLook = look)
            rule.onNodeWithTag(tag).assertExists()
            rule.onNodeWithTag("skyCard").assertDoesNotExist()
        }
    }

    @Test fun tappingSentinelBringsAnotherLine() {
        rule.setContent { HudTheme(Settings(), 12, null) { WeatherPage(sky, Settings(weatherLook = WeatherLook.SPEAK), {}, {}, {}) } }
        rule.onNodeWithText("Rain today. The umbrella you own is not the umbrella you have.").assertExists()
        rule.onNodeWithTag("wxQuip").performClick()
        rule.onNodeWithText("Wet out there. Skip the suede.").assertExists()
    }

    @Test fun voiceOffSaysItPlainly() {
        rule.setContent { HudTheme(Settings(), 12, null) { WeatherPage(sky, Settings(weatherLook = WeatherLook.SPEAK, wxVoice = WxVoice.OFF), {}, {}, {}) } }
        rule.onNodeWithText("Rain today. High 27°, low 18°, 70% chance of rain.").assertExists()
    }

    @Test fun chatAnswersAQuestion() {
        rule.setContent { HudTheme(Settings(), 12, null) { WeatherPage(sky, Settings(weatherLook = WeatherLook.CHAT), {}, {}, {}) } }
        rule.onNodeWithTag("ask_TOMORROW").performScrollTo().performClick()
        rule.onNodeWithText("Tomorrow?").assertExists()
        rule.onNodeWithText("Tomorrow: 18° to 25°, 10% chance of rain.", substring = true).assertExists()
        rule.onNodeWithTag("ask_TOMORROW").assertDoesNotExist()
    }

    @Test fun aStackTileChangesWhatItShows() {
        var s by mutableStateOf(Settings(weatherLook = WeatherLook.STACK))
        rule.setContent { HudTheme(s, 12, null) { WeatherPage(sky, s, {}, {}, {}, { f -> s = f(s) }) } }
        rule.onNodeWithTag("wxTile_0").performScrollTo().performClick()
        rule.runOnIdle { assertEquals("SUNSET", s.wxTiles[0]) }
    }

    @Test fun atmosPicksTheVoice() {
        var s by mutableStateOf(Settings(weatherLook = WeatherLook.SPEAK))
        rule.setContent { HudTheme(s, 12, null) { Column(Modifier.verticalScroll(rememberScrollState())) { AtmosPage(s, { f -> s = f(s) }, Access(), Grants()) } } }
        rule.onNodeWithText("SNARKY").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(WxVoice.SNARKY, s.wxVoice) }
    }
}
