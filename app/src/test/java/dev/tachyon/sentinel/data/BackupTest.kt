package dev.tachyon.sentinel.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BackupTest {
    @Test fun namesCountAndDate() {
        assertEquals("Sentinel-03-10-12-2026.zip", backupName(3, LocalDate.of(2026, 12, 10)))
        assertEquals(1, nextBackupNumber(emptyList()))
        assertEquals(8, nextBackupNumber(listOf("Sentinel-02-01-01-2026.zip", "Sentinel-07-03-04-2026.zip", "notes.txt")))
    }

    @Test fun aBackupComesBackWhole() {
        val wall = File.createTempFile("wall", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val out = ByteArrayOutputStream()
        writeBackup(out, encodeSettings(Settings(unitId = "ACE-07")), "sky.jpg" to wall, null)
        val back = readBackup(out.toByteArray().inputStream())!!
        assertEquals("ACE-07", decodeSettings(back.settings).unitId)
        assertEquals("sky.jpg", back.wallpaper?.first)
        assertContentEquals(byteArrayOf(1, 2, 3), back.wallpaper?.second)
        assertNull(back.font)
    }

    @Test fun otherZipsAreNotBackups() {
        val out = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(out).use { it.putNextEntry(java.util.zip.ZipEntry("photo.jpg")); it.write(1); it.closeEntry() }
        assertNull(readBackup(out.toByteArray().inputStream()))
    }

    @Test fun theBackupFolderBelongsToThePhone() = assertEquals("", Settings().backupFolder)
}
