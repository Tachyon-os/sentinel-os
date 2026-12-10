package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class FaceTest {
    @Test fun onlyRoundFacesKeepTheSquare() =
        assertEquals(setOf(Face.ORBIT, Face.DIAL, Face.ARCS, Face.RADAR), Face.entries.filter { it.round }.toSet())
}
