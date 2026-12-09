package dev.tachyon.sentinel.data

/** One launchable activity. [key] is "package/activity#user" so work-profile copies stay distinct. */
data class AppEntry(val key: String, val pkg: String, val name: String, val userId: Int)

fun AppEntry.label(s: Settings): String = s.labels[key]?.takeIf { it.isNotBlank() } ?: name.uppercase()
