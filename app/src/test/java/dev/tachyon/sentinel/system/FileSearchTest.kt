package dev.tachyon.sentinel.system

import org.junit.Assert.assertEquals
import org.junit.Test

class FileSearchTest {
    @Test fun filesSortIntoTheirChips() {
        assertEquals(FileKind.PHOTO, kindOf("image/jpeg"))
        assertEquals(FileKind.VIDEO, kindOf("video/mp4"))
        assertEquals(FileKind.AUDIO, kindOf("audio/mpeg"))
        assertEquals(FileKind.DOCUMENT, kindOf("application/pdf"))
    }

    @Test fun sizesReadTheShortWay() {
        assertEquals("1 KB", sizeText(10))
        assertEquals("96 KB", sizeText(96L * 1024))
        assertEquals("2.5 MB", sizeText(5L * 1024 * 1024 / 2))
    }
}
