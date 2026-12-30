package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeatherVoiceTest {
    private val rain = Weather(18, "RAIN", 22, 20, 15, 90, hourRain = List(24) { if (it in 12..17) 80 else 10 }, days = listOf(Day(15, 20, 90, "RAIN"), Day(16, 22, 40, "CLOUDY")))

    @Test fun offStatesTheDayPlainly() {
        assertEquals(listOf("Rain today. High 20°, low 15°, 90% chance of rain."), voiceLines(rain, WxVoice.OFF, false, false))
        assertEquals("Chuva hoje. Máxima 20°, mínima 15°, 90% de chance de chuva.", voiceLines(rain, WxVoice.OFF, false, true).single())
    }

    @Test fun nightHasItsOwnLinesAndDrizzleTalksLikeRain() {
        assertTrue(voiceLines(rain, WxVoice.DRY, true, false).single().contains("night"))
        assertEquals(voiceLines(rain, WxVoice.SNARKY, false, false), voiceLines(rain.copy(cond = "DRIZZLE"), WxVoice.SNARKY, false, false))
        assertEquals("CLOUDY", voiceSky("--"))
    }

    @Test fun everyVoiceHasPortugueseToo() {
        for (cond in listOf("CLEAR", "CLOUDY", "RAIN", "STORM", "SNOW", "FOG")) for (v in listOf(WxVoice.DRY, WxVoice.SNARKY)) for (night in listOf(false, true))
            assertEquals(voiceLines(rain.copy(cond = cond), v, night, false).size, voiceLines(rain.copy(cond = cond), v, night, true).size)
    }

    @Test fun chatFindsWhenTheRainStops() {
        assertEquals("Around 18:00 it drops below 30%.", answer(WxAsk.STOPS, rain, 14, "KM/H", WxVoice.OFF, false))
        assertTrue(answer(WxAsk.TOMORROW, rain, 14, "KM/H", WxVoice.OFF, false).startsWith("Tomorrow: 16° to 22°, 40% chance of rain."))
    }

    @Test fun aStackTileMovesToTheNextFreeOne() {
        assertEquals("SUNSET", nextTile(WxTiles.take(6), 0)[0])
        assertEquals("RANGE", nextTile(WxTiles.take(6) + "SUNSET", 6).let { it[6] })
    }
}
