package dev.tachyon.sentinel.data

import kotlinx.serialization.Serializable

/** How tall SENTINEL's rows are. */
enum class RowSize(val dp: Int) { COMPACT(46), NORMAL(58), ROOMY(72) }
/** How far back SIGNAL counts your opens. */
enum class UseRange(val days: Int) { TODAY(1), WEEK(7), ALL(0) }
/** What SIGNAL does with apps you didn't open in its range. */
enum class Unused { SHOW, FOLD, HIDE }
/** The line under DECK's title. */
enum class DeckLine { MOST_USED, NONE }
/** How big COLUMNS' and BANDS' names are. */
enum class NameSize { S, M, L }
/** The color of BANDS' sheet. */
enum class SheetColor { SOFT, INK, ACCENT }

/**
 * Each INDEX style's own options, set on the INDEX page under that style's name. The defaults draw every style as it looked
 * before they existed. SENTINEL's PACKAGES, RECENT ROW and APP ICONS stay where they were, in [Settings].
 */
@Serializable
data class IndexKnobs(
    // SENTINEL
    val rowSize: RowSize = RowSize.NORMAL, val letterHeads: Boolean = false, val dividers: Boolean = false, val signalCounts: Boolean = true,
    // CLASSIC
    /** APP ICONS for CLASSIC, SIGNAL, DECK and BRIEF (SENTINEL, COLUMNS and BANDS keep their own). */
    val gridIcons: Boolean = true,
    val classicCols: Int = 4, val tiles: Boolean = false, val twoLines: Boolean = false, val byKind: Boolean = false, val newUnits: Boolean = true,
    // SIGNAL
    val useRange: UseRange = UseRange.ALL, val letterWheel: Boolean = true, val useBars: Boolean = true, val unused: Unused = Unused.SHOW, val rankNumbers: Boolean = false,
    // DECK
    val pins: Int = 3, val deckLine: DeckLine = DeckLine.MOST_USED, val colorFilter: Boolean = true, val deckCols: Int = 5, val softGround: Boolean = true,
    // COLUMNS
    val twoColumns: Boolean = true, val columnsSize: NameSize = NameSize.M, val caps: Boolean = true, val columnsIcons: Boolean = true, val letters: Boolean = true, val accentLetters: Boolean = true,
    // BRIEF
    val greeting: Boolean = false, val mostUsed: Int = 4, val kindFilter: Boolean = true, val briefCols: Int = 4, val round: Boolean = true,
    // BANDS
    val bandsSize: NameSize = NameSize.M, val sheet: SheetColor = SheetColor.SOFT, val alignRight: Boolean = false, val bandsIcons: Boolean = false, val kinds: Boolean = true,
)

/** A day log key: the day (days since 1970) and the app, as the usage log stores them. */
fun dayKey(day: Long, app: String) = "$day|$app"

/** Opens per app over the last [range] days, from the day log; [ALL][UseRange.ALL] is the lifetime count, [all]. */
fun usesIn(range: UseRange, all: Map<String, Int>, log: Map<String, Int>, today: Long): Map<String, Int> {
    if (range == UseRange.ALL) return all
    val from = today - range.days + 1
    val out = HashMap<String, Int>()
    for ((k, n) in log) {
        val day = k.substringBefore('|').toLongOrNull() ?: continue
        if (day in from..today) out.merge(k.substringAfter('|'), n, Int::plus)
    }
    return out
}

/** APP ICONS for an INDEX style: each style keeps its own default (SENTINEL starts without icons). */
fun Settings.appIcons(style: IndexStyle) = when (style) { IndexStyle.SENTINEL -> indexIcons; IndexStyle.COLUMNS -> idx.columnsIcons; IndexStyle.BANDS -> idx.bandsIcons; else -> idx.gridIcons }

fun Settings.withAppIcons(style: IndexStyle, on: Boolean) = when (style) {
    IndexStyle.SENTINEL -> copy(indexIcons = on); IndexStyle.COLUMNS -> copy(idx = idx.copy(columnsIcons = on))
    IndexStyle.BANDS -> copy(idx = idx.copy(bandsIcons = on)); else -> copy(idx = idx.copy(gridIcons = on))
}
