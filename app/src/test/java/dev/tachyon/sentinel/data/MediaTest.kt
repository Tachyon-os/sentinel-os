package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class MediaTest {
    private val track = Track("Song", "Band", null, playing = true, app = "Spotify", duration = 200_000, position = 10_000, updatedAt = 1_000)

    @Test fun elapsedRunsWhilePlayingAndStopsAtTheEnd() {
        assertEquals(15_000, track.elapsed(6_000))
        assertEquals(200_000, track.elapsed(900_000))
        assertEquals(10_000, track.copy(playing = false).elapsed(6_000))
    }

    @Test fun timesReadAsMinutesAndSeconds() {
        assertEquals("03:20", clockText(200_000))
        assertEquals("00:07", clockText(7_400))
    }

    @Test fun dismissedPlayerReturnsForTheNextTrack() {
        assertEquals(false, track.visible(dismissed = track.id))
        assertEquals(true, track.copy(title = "Next").visible(dismissed = track.id))
        assertEquals(true, track.visible(dismissed = null))
    }
}
