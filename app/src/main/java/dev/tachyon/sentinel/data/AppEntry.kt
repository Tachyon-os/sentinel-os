package dev.tachyon.sentinel.data

import android.content.pm.ApplicationInfo

enum class AppCategory { GAMES, AUDIO, VIDEO, IMAGE, SOCIAL, NEWS, MAPS, WORK, OTHER }

/** One launchable activity. [key] is "package/activity#user" so work-profile copies stay distinct. */
data class AppEntry(val key: String, val pkg: String, val name: String, val userId: Int, val category: AppCategory = AppCategory.OTHER)

private val hints = listOf(
    AppCategory.AUDIO to listOf("music", "spotify", "deezer", "soundcloud", "podcast", "radio", "audio", "tidal", "shazam"),
    AppCategory.VIDEO to listOf("youtube", "netflix", "primevideo", "video", "twitch", "disney", "hbo", "player", "f1tv"),
    AppCategory.SOCIAL to listOf("whatsapp", "instagram", "telegram", "discord", "twitter", "facebook", "messag", "snapchat", "tiktok", "reddit", "threads"),
    AppCategory.IMAGE to listOf("camera", "gallery", "photo", "lightroom", "snapseed"),
    AppCategory.MAPS to listOf("maps", "waze", "uber", "99app", "transit"),
    AppCategory.WORK to listOf("docs", "drive", "sheets", "slides", "office", "calendar", "mail", "notes", "notion", "figma", "github", "slack"),
    AppCategory.NEWS to listOf("news", "flipboard"),
)

/** The app's declared category when it has one, otherwise a guess from its package and name. */
fun categorize(pkg: String, name: String, declared: Int): AppCategory = when (declared) {
    ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
    ApplicationInfo.CATEGORY_AUDIO -> AppCategory.AUDIO
    ApplicationInfo.CATEGORY_VIDEO -> AppCategory.VIDEO
    ApplicationInfo.CATEGORY_IMAGE -> AppCategory.IMAGE
    ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
    ApplicationInfo.CATEGORY_NEWS -> AppCategory.NEWS
    ApplicationInfo.CATEGORY_MAPS -> AppCategory.MAPS
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.WORK
    else -> "$pkg ${name.replace(" ", "")}".lowercase().let { text -> hints.firstOrNull { (_, words) -> words.any { it in text } }?.first ?: AppCategory.OTHER }
}

/** Labels: A–Z, 0–9 and spaces, uppercase, at most 12 characters. */
fun cleanLabel(raw: String) = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' || it == ' ' }.take(12)

/** A blank label removes the custom one, so the app name shows again. */
fun Settings.withLabel(key: String, draft: String): Settings =
    copy(labels = cleanLabel(draft).trim().let { if (it.isEmpty()) labels - key else labels + (key to it) })

/** The type the user picked for this app, else the automatic one. */
fun AppEntry.type(s: Settings): AppCategory = s.categories[key] ?: category

fun AppEntry.label(s: Settings): String = s.labels[key]?.takeIf { it.isNotBlank() } ?: name.uppercase()
