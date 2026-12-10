package dev.tachyon.sentinel.ui.faces

import kotlin.test.Test
import kotlin.test.assertEquals

class FaceMathTest {
    @Test fun wordsReadTheTimeInFiveMinuteSteps() {
        assertEquals("TWENTY FIVE PAST NINE", wordTime(9, 25))
        assertEquals("NINE O'CLOCK", wordTime(21, 2))
        assertEquals("QUARTER TO TEN", wordTime(9, 47))
        assertEquals("TWENTY TO ONE", wordTime(12, 40))
        assertEquals("HALF PAST TWELVE", wordTime(0, 30))
        assertEquals("FIVE TO TWELVE", wordTime(23, 58))
    }

    @Test fun binaryColumnsAreMostSignificantFirst() {
        assertEquals(listOf(false, true, false, true), bits(5, 4))
        assertEquals(listOf(true, true), bits(3, 2))
    }

    @Test fun matrixDigitsAreFiveByseven() {
        assertEquals(listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"), glyph('1'))
        assertEquals(true, ('0'..'9').all { d -> glyph(d).size == 7 && glyph(d).all { it.length == 5 } })
    }

    @Test fun sevenSegmentDigits() {
        assertEquals(setOf(1, 2), segments('1'))
        assertEquals(7, segments('8').size)
        assertEquals(setOf(0, 1, 6, 4, 3), segments('2'))
    }
}
