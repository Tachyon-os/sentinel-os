package dev.tachyon.sentinel.data

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MediaFilesTest {
    private val dir = Files.createTempDirectory("media").toFile()

    @Test fun replacesPreviousWallpaper() {
        val m = MediaFiles(dir) { true }
        m.saveWallpaper("first".byteInputStream(), "a.jpg")
        val second = m.saveWallpaper("second".byteInputStream(), "b.png")
        assertEquals("second", second.readText())
        assertEquals(second, m.wallpaper)
        assertEquals("b.png", m.wallpaperName)
        assertEquals(1, File(dir, "media").listFiles { f -> f.name.startsWith("wallpaper") }!!.size)
    }

    @Test fun invalidFontIsRejected() {
        val m = MediaFiles(dir) { it.readText() == "ok" }
        assertNotNull(m.saveFont("ok".byteInputStream(), "Good.ttf"))
        assertNull(m.saveFont("garbage".byteInputStream(), "Bad.ttf"))
        assertEquals("ok", m.font!!.readText())
        assertEquals("Good.ttf", m.fontName)
    }
}
