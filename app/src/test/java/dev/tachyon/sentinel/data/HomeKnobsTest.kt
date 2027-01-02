package dev.tachyon.sentinel.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeKnobsTest {
    @Test fun everyHomeStartsWithTheFavoritesItShowedBefore() {
        val s = Settings()
        assertEquals(MAX_DOCK, s.favsOf(HomeStyle.SENTINEL))
        assertEquals(4, s.favsOf(HomeStyle.DECK))
        assertEquals(0, s.favsOf(HomeStyle.POSTER))
        assertEquals(7, s.favsOf(HomeStyle.SPLIT))
    }

    @Test fun eachHomeKeepsItsOwnCount() {
        val s = Settings().withFavs(HomeStyle.SPLIT, 11).withFavs(HomeStyle.BRIEF, 4)
        assertEquals(11, s.favsOf(HomeStyle.SPLIT))
        assertEquals(4, s.favsOf(HomeStyle.BRIEF))
        assertEquals(0, s.favsOf(HomeStyle.BANDS))
    }

    @Test fun aCountTheHomeDoesNotOfferFallsBackToItsDefault() =
        assertEquals(4, Settings().withFavs(HomeStyle.DECK, 3).favsOf(HomeStyle.DECK))

    @Test fun everyDefaultIsOneOfTheChoices() = HomeStyle.entries.forEach { assertTrue(it.name, favDefault(it) in favChoices(it)) }

    @Test fun optionsSurviveABackup() {
        val s = Settings().withFavs(HomeStyle.SPLIT, 3).let { it.copy(home = it.home.copy(deckRaised = false, masthead = false)) }
        val back = decodeSettings(encodeSettings(s))
        assertEquals(3, back.favsOf(HomeStyle.SPLIT))
        assertEquals(false, back.home.deckRaised)
        assertEquals(false, back.home.masthead)
    }
}
