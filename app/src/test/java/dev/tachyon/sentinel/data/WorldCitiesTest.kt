package dev.tachyon.sentinel.data

import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class WorldCitiesTest {
    @Test fun everyCityHasARealZone() = WorldCities.values.forEach { ZoneId.of(it) }

    @Test fun pickingKeepsOneToFourInOrder() {
        val s = Settings()
        assertEquals(listOf("LONDON", "NEW YORK", "TOKYO", "SYDNEY"), s.rollCities)
        assertEquals(s, s.toggleCity("SEOUL")) // four already
        val three = s.toggleCity("TOKYO")
        assertEquals(listOf("LONDON", "NEW YORK", "SYDNEY", "SAO PAULO"), three.toggleCity("SAO PAULO").rollCities)
        val one = Settings(rollCities = listOf("LISBON"))
        assertEquals(one, one.toggleCity("LISBON")) // the last one stays
        assertEquals(one, one.toggleCity("ATLANTIS"))
    }
}
