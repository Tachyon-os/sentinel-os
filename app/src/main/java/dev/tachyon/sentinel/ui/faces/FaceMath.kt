package dev.tachyon.sentinel.ui.faces

private val hours = listOf("TWELVE", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN", "ELEVEN")
private val steps = listOf("", "FIVE", "TEN", "QUARTER", "TWENTY", "TWENTY FIVE", "HALF")

/** The time as a word clock says it, in five-minute steps: "TWENTY FIVE PAST NINE". */
fun wordTime(hour: Int, minute: Int): String {
    val five = minute / 5 * 5
    return when {
        five == 0 -> "${hours[hour % 12]} O'CLOCK"
        five <= 30 -> "${steps[five / 5]} PAST ${hours[hour % 12]}"
        else -> "${steps[(60 - five) / 5]} TO ${hours[(hour + 1) % 12]}"
    }
}

/** [n] as [width] bits, most significant first. */
fun bits(n: Int, width: Int): List<Boolean> = (width - 1 downTo 0).map { n shr it and 1 == 1 }

/** Lit segments of a seven-segment digit: 0 top, 1 top right, 2 bottom right, 3 bottom, 4 bottom left, 5 top left, 6 middle. */
fun segments(digit: Char): Set<Int> = when (digit) {
    '0' -> setOf(0, 1, 2, 3, 4, 5); '1' -> setOf(1, 2); '2' -> setOf(0, 1, 6, 4, 3); '3' -> setOf(0, 1, 6, 2, 3)
    '4' -> setOf(5, 6, 1, 2); '5' -> setOf(0, 5, 6, 2, 3); '6' -> setOf(0, 5, 6, 4, 3, 2); '7' -> setOf(0, 1, 2)
    '8' -> (0..6).toSet(); '9' -> setOf(0, 1, 2, 3, 5, 6); else -> emptySet()
}
