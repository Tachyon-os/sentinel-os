package dev.tachyon.sentinel.data

import kotlinx.serialization.Serializable

/**
 * Each home's own options, set on the HOME page under that home's name. The defaults draw every home as it looked before
 * they existed. SENTINEL's parts (readouts, dock, next event, gesture hint, media player) stay where they were, in [Settings].
 */
@Serializable
data class HomeKnobs(
    /** How many favorite apps each home shows; missing means [favDefault]. */
    val favs: Map<HomeStyle, Int> = emptyMap(),
    // CLASSIC
    val classicNames: Boolean = true, val classicDots: Boolean = true,
    // SIGNAL
    val signalSecs: Boolean = true, val signalSlots: Boolean = true, val signalCard2: Boolean = true,
    // DECK
    val deckSoft: Boolean = true, val deckRail: Boolean = true, val deckRaised: Boolean = true, val deckSecs: Boolean = true,
    // POSTER
    val masthead: Boolean = true, val posterSlots: Int = 6,
    // BRIEF
    val briefHi: Boolean = true, val briefNext: Boolean = true, val briefSlots: Boolean = true,
    // BANDS
    val bandsSong: Boolean = true, val bandsLines: Int = 6,
    // SPLIT
    val splitBand: Boolean = true, val splitWidgets: Boolean = true, val splitLit: Boolean = true, val splitSecs: Boolean = true,
)

/** The counts FAVORITES offers on each home; the first of them is never more than the home has room for. */
fun favChoices(home: HomeStyle) = when (home) {
    HomeStyle.SENTINEL, HomeStyle.CLASSIC, HomeStyle.SIGNAL -> listOf(3, 4, 5)
    HomeStyle.DECK -> listOf(2, 4)
    HomeStyle.POSTER, HomeStyle.BRIEF, HomeStyle.BANDS -> listOf(0, 4, 5)
    HomeStyle.SPLIT -> listOf(3, 7, 11)
}

/** What each home showed before FAVORITES existed: a full dock, DECK's four, SPLIT's seven, none on the dockless ones. */
fun favDefault(home: HomeStyle) = when (home) {
    HomeStyle.SENTINEL, HomeStyle.CLASSIC, HomeStyle.SIGNAL -> MAX_DOCK
    HomeStyle.DECK -> 4
    HomeStyle.POSTER, HomeStyle.BRIEF, HomeStyle.BANDS -> 0
    HomeStyle.SPLIT -> 7
}

/** How many favorites [style] shows, kept to what it offers. */
fun Settings.favsOf(style: HomeStyle) = (home.favs[style] ?: favDefault(style)).let { n -> if (n in favChoices(style)) n else favDefault(style) }

fun Settings.withFavs(style: HomeStyle, n: Int) = copy(home = home.copy(favs = home.favs + (style to n)))
