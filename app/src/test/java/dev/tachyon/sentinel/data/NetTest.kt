package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class NetTest {
    @Test fun speedReadsInTheLargestFittingUnit() {
        assertEquals("0 B/S", speedText(0))
        assertEquals("820 B/S", speedText(820))
        assertEquals("12 K/S", speedText(12 * 1024 + 300))
        assertEquals("1.5 M/S", speedText(1_572_864))
        assertEquals("48 M/S", speedText(48L * 1024 * 1024))
    }

    @Test fun rateIsBytesPerSecondAndNeverNegative() {
        assertEquals(500, rate(1_000, 2_000, 2_000))
        assertEquals(0, rate(5_000, 1_000, 2_000))
        assertEquals(0, rate(1_000, 2_000, 0))
    }
}
