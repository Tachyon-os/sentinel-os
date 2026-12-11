package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class FaceTest {
    @Test fun onlyRoundFacesKeepTheSquare() =
        assertEquals(setOf(Face.ORBIT, Face.DIAL), Face.entries.filter { it.round }.toSet())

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

    @Test fun removedFacesLoadAsTheirReplacement() {
        val s = decodeSettings("""{"face":"MIN","faceSizes":{"ARCS":120,"SPLIT":90}}""")
        assertEquals(Face.SLAB, s.face)
        assertEquals(mapOf(Face.DIAL to 120, Face.SLAB to 90), s.faceSizes)
        assertEquals(Face.DIAL, decodeSettings("""{"face":"RADAR"}""").face)
    }
}
