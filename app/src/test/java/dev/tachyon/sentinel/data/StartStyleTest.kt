package dev.tachyon.sentinel.data

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StartStyleTest {
    @Test fun randomPicksAnyOfTheFifteenAndTheOthersPlayThemselves() {
        val rnd = Random(3)
        val picked = (1..400).map { StartStyle.RANDOM.pick(rnd) }.toSet()
        assertEquals(15, picked.size)
        assertTrue(StartStyle.RANDOM !in picked)
        StartStyle.entries.filter { it != StartStyle.RANDOM }.forEach { assertEquals(it, it.pick(rnd)) }
    }

    @Test fun threeFamiliesOfFive() = assertEquals(listOf(5, 5, 5), StartStyle.families.values.map { it.size })

    @Test fun aFreshInstallStartsWithGather() = assertEquals(StartStyle.GATHER, Settings().startStyle)
}
