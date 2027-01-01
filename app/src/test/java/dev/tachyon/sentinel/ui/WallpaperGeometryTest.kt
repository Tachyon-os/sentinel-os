package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.Wallpaper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WallpaperGeometryTest {
    // the still picture and the music layer must draw the same shapes, so the seeded layouts never change between calls
    @Test fun layoutsAreFixed() {
        assertEquals(Corners.grid.map { it.kind }, Corners.grid.map { it.kind })
        assertEquals(21, Corners.grid.size); assertEquals(listOf(7, 14), Corners.grid.filter { it.accent }.map { it.index })
        assertEquals(36, Blocks.city.size)
        assertTrue(Corners.grid.all { it.tone in listOf(.1f, .2f, .32f) }, "corners use three greys")
    }

    // seen from above, the squares stay inside their cells even at their loudest
    @Test fun blocksFitTheirCells() {
        assertTrue(Blocks.city.all { it.side(1f) <= Blocks.CELL && it.side(0f) > 0 })
        assertTrue(Blocks.city.any { it.hot })
    }

    // with music the accent moves to a random part on every beat, never staying on the one it's on
    @Test fun theAccentMovesEveryBeat() {
        for (parts in listOf(6, 7, 8, 21, 36)) {
            var at = 0; val seen = mutableSetOf<Int>()
            for (beat in 1..400) { val next = nextAccent(at, parts, beat); assertTrue(next != at && next in 0 until parts); at = next; seen += at }
            assertEquals(parts, seen.size, "every part gets its turn")
        }
        assertEquals(nextAccent(3, 8, 42), nextAccent(3, 8, 42))
    }

    // treble on the outer arch, bass on the inner one
    @Test fun archesFollowTheSongFromOutsideIn() {
        assertEquals(7, Arch.band(0)); assertEquals(0, Arch.band(Arch.N - 1))
    }

    // the line is flat when still; with music it moves most in the middle and stays put at the edges
    @Test fun theLineIsFlatUntilMusicPlays() {
        assertEquals(FineLine.Y, FineLine.y(180f, null, 1f))
        val loud = FloatArray(8) { 1f }
        assertTrue(kotlin.math.abs(FineLine.y(0f, loud, 1f) - FineLine.Y) < 1.5f)
        assertTrue((0..40).any { kotlin.math.abs(FineLine.y(180f, loud, it / 10f) - FineLine.Y) > 10 })
        // never further than the strip the music layer redraws
        assertTrue((0..360).all { x -> (0..40).all { kotlin.math.abs(FineLine.y(x.toFloat(), loud, it / 10f) - FineLine.Y) < FineLine.REACH - 3 } })
    }

    @Test fun theNewSetIsPaintedTintedAndReactive() {
        assertEquals(8, NewWallpapers.size)
        assertTrue(NewWallpapers.all { it in PaintedWallpapers && it in TintedWallpapers && it in ReactiveWallpapers && it != Wallpaper.CUSTOM })
    }

    @Test fun theLatestFiveArePaintedTintedAndTagged() {
        assertEquals(listOf(Wallpaper.ECLIPSE, Wallpaper.BEACON, Wallpaper.FIELD, Wallpaper.ASCII, Wallpaper.RIDGE), LatestWallpapers.toList())
        assertTrue(LatestWallpapers.all { it in PaintedWallpapers && it in TintedWallpapers && it !in NewWallpapers })
    }

    // ASCII: a planet low on the screen under a sparse sky, with a lit rim, the same every time it is drawn
    @Test fun asciiIsAPlanetUnderASparseSky() {
        val cells = (0 until Ascii.ROWS).flatMap { j -> (0 until Ascii.COLS).map { i -> Triple(i, j, Ascii.glyph(i, j)) } }
        assertEquals(cells.map { it.third }, cells.map { (i, j) -> Ascii.glyph(i, j) })
        val sky = cells.filter { it.second < Ascii.ROWS / 2 }
        assertTrue(sky.count { it.third != null } < sky.size * .12)
        assertTrue(sky.all { it.third?.rim != true })
        val rim = cells.mapNotNull { it.third }.filter { it.rim }
        assertTrue(rim.size >= 10 && rim.all { it.ch == '#' || it.ch == '%' })
        assertTrue(cells.mapNotNull { it.third }.all { it.ch in " .:-=+*#%@" && it.light in 0f..1f })
        // the lit side, upper left of the planet, is denser than the far side
        val bottom = Ascii.ROWS - 4
        fun dense(i: Int) = " .:-=+*#%@".indexOf(Ascii.glyph(i, bottom)?.ch ?: ' ')
        assertTrue(dense(6) > dense(Ascii.COLS - 3))
    }
}
