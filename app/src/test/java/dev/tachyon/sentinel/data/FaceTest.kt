package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class FaceTest {
    @Test fun onlyRoundFacesKeepTheSquare() =
        assertEquals(setOf(Face.ORBIT, Face.DIAL, Face.ARCS, Face.RADAR), Face.entries.filter { it.round }.toSet())

    @Test fun eachFaceKeepsItsOwnSize() {
        val s = Settings(face = Face.SEGMENT, faceSizes = mapOf(Face.SEGMENT to 125))
        assertEquals(1.25f, s.faceScale)
        assertEquals(1f, s.copy(face = Face.ORBIT).faceScale)
    }

    @Test fun sizeStaysInRangeAndOnScreen() {
        assertEquals(1.3f, Settings(faceSizes = mapOf(Face.ORBIT to 400)).faceScale)
        assertEquals(.7f, Settings(faceSizes = mapOf(Face.ORBIT to 10)).faceScale)
        assertEquals(1.1f, fitScale(1.3f, 330))
        assertEquals(.8f, fitScale(.8f, 330))
    }
}
