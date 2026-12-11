package dev.tachyon.sentinel.data

/** Cities ROLL can show under the clock, with their time zones. */
val WorldCities = linkedMapOf(
    "LONDON" to "Europe/London", "NEW YORK" to "America/New_York", "TOKYO" to "Asia/Tokyo", "SYDNEY" to "Australia/Sydney",
    "SAO PAULO" to "America/Sao_Paulo", "BUENOS AIRES" to "America/Argentina/Buenos_Aires", "MEXICO CITY" to "America/Mexico_City",
    "LOS ANGELES" to "America/Los_Angeles", "CHICAGO" to "America/Chicago", "TORONTO" to "America/Toronto", "HONOLULU" to "Pacific/Honolulu",
    "LISBON" to "Europe/Lisbon", "PARIS" to "Europe/Paris", "BERLIN" to "Europe/Berlin", "ISTANBUL" to "Europe/Istanbul", "MOSCOW" to "Europe/Moscow",
    "CAIRO" to "Africa/Cairo", "JOHANNESBURG" to "Africa/Johannesburg", "DUBAI" to "Asia/Dubai", "MUMBAI" to "Asia/Kolkata",
    "SINGAPORE" to "Asia/Singapore", "HONG KONG" to "Asia/Hong_Kong", "SEOUL" to "Asia/Seoul", "AUCKLAND" to "Pacific/Auckland",
)

const val MAX_CITIES = 4

/** Adds a city at the end, up to four, or takes it off; the last one stays, so ROLL always shows one. */
fun Settings.toggleCity(name: String): Settings = when {
    name in rollCities -> if (rollCities.size > 1) copy(rollCities = rollCities - name) else this
    rollCities.size < MAX_CITIES && name in WorldCities -> copy(rollCities = rollCities + name)
    else -> this
}
