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

private val matrix = mapOf(
    '0' to "01110 10001 10011 10101 11001 10001 01110", '1' to "00100 01100 00100 00100 00100 00100 01110",
    '2' to "01110 10001 00001 00010 00100 01000 11111", '3' to "11111 00010 00100 00010 00001 10001 01110",
    '4' to "00010 00110 01010 10010 11111 00010 00010", '5' to "11111 10000 11110 00001 00001 10001 01110",
    '6' to "00110 01000 10000 11110 10001 10001 01110", '7' to "11111 00001 00010 00100 01000 01000 01000",
    '8' to "01110 10001 10001 01110 10001 10001 01110", '9' to "01110 10001 10001 01111 00001 00010 01100",
)

/** A digit as seven rows of five dots, for the MATRIX face. */
fun glyph(digit: Char): List<String> = matrix[digit]?.split(" ") ?: List(7) { "00000" }
