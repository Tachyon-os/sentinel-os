package dev.tachyon.sentinel.ui.home

/** What the charging scene says under CHARGING: when charging will be done, or FULL. */
fun chargeEta(level: Int, minutes: Long?): String = when {
    level >= 100 -> "FULL"
    minutes == null || minutes <= 0 -> "CHARGING"
    minutes >= 60 -> "FULL IN ${minutes / 60}H ${minutes % 60}M"
    else -> "FULL IN ${minutes}M"
}
