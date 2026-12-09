package dev.tachyon.sentinel.data

/** One notification, reduced to what the launcher shows. [userId] uses the same serial numbers as [AppEntry.userId]. */
data class Signal(
    val key: String, val pkg: String, val userId: Int, val title: String, val text: String,
    val time: Long, val ongoing: Boolean, val summary: Boolean,
)

/** What the panel and counters show: no ongoing ones (music, downloads) and no group summaries, newest first. */
fun relevant(all: List<Signal>): List<Signal> = all.filter { !it.ongoing && !it.summary }.sortedByDescending { it.time }

/** Keys of the apps that have something waiting, matched by package and profile. */
fun alerted(apps: List<AppEntry>, signals: List<Signal>): Set<String> {
    val waiting = signals.mapTo(HashSet()) { it.pkg to it.userId }
    return apps.filter { (it.pkg to it.userId) in waiting }.mapTo(HashSet()) { it.key }
}
