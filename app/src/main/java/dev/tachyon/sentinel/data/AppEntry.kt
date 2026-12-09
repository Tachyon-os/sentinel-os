package dev.tachyon.sentinel.data

/** One launchable activity. [key] is "package/activity#user" so work-profile copies stay distinct. */
data class AppEntry(val key: String, val pkg: String, val name: String, val userId: Int)

/** Labels: A–Z, 0–9 and spaces, uppercase, at most 12 characters. */
fun cleanLabel(raw: String) = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' || it == ' ' }.take(12)

/** A blank label removes the custom one, so the app name shows again. */
fun Settings.withLabel(key: String, draft: String): Settings =
    copy(labels = cleanLabel(draft).trim().let { if (it.isEmpty()) labels - key else labels + (key to it) })

fun AppEntry.label(s: Settings): String = s.labels[key]?.takeIf { it.isNotBlank() } ?: name.uppercase()
