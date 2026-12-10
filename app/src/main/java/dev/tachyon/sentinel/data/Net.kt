package dev.tachyon.sentinel.data

/** Bytes per second between two counter readings [ms] apart; 0 when the counter reset or no time passed. */
fun rate(before: Long, now: Long, ms: Long): Long = if (ms <= 0 || now < before) 0 else (now - before) * 1000 / ms

/** "820 B/S", "12 K/S", "1.5 M/S", "48 M/S". */
fun speedText(bytesPerSec: Long): String {
    val k = 1024.0; val b = bytesPerSec.toDouble()
    return when {
        b < k -> "${bytesPerSec} B/S"
        b < k * k -> "${(b / k).toInt()} K/S"
        b < 10 * k * k -> "%.1f M/S".format(java.util.Locale.ROOT, b / k / k)
        else -> "${(b / k / k).toInt()} M/S"
    }
}
