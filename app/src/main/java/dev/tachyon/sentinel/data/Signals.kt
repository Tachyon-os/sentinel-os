package dev.tachyon.sentinel.data

/** One notification, reduced to what the launcher shows. [userId] uses the same serial numbers as [AppEntry.userId]. */
data class Signal(
    val key: String, val pkg: String, val userId: Int, val title: String, val text: String,
    val time: Long, val ongoing: Boolean, val summary: Boolean, val media: Boolean = false, val app: String = "",
)

/** What the panel and counters show: no ongoing ones (downloads), no media (that is the player card) and no group summaries, newest first. */
fun relevant(all: List<Signal>): List<Signal> = all.filter { !it.ongoing && !it.summary && !it.media }.sortedByDescending { it.time }

/** The apps that have something waiting, matched by package and profile, with how many signals each has. */
fun alerted(apps: List<AppEntry>, signals: List<Signal>): Map<String, Int> {
    val waiting = signals.groupingBy { it.pkg to it.userId }.eachCount()
    return apps.mapNotNull { a -> waiting[a.pkg to a.userId]?.let { a.key to it } }.toMap()
}

/** System apps whose own label says little; everything else keeps its label. */
private val systemNames = mapOf("com.samsung.android.app.smartcapture" to "Screenshot", "com.android.systemui" to "System")

fun appName(pkg: String, label: String?): String = systemNames[pkg] ?: label ?: pkg
