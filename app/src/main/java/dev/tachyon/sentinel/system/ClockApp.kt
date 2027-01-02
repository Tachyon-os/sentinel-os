package dev.tachyon.sentinel.system

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

/**
 * Opens the phone's clock app. Android's "show alarms" comes first, but not every clock answers it,
 * so after it come the clocks phones ship with, then any app named like a clock.
 */
object ClockApp {
    private val known = listOf("com.sec.android.app.clockpackage", "com.google.android.deskclock", "com.android.deskclock", "com.oneplus.deskclock",
        "com.coloros.alarmclock", "com.oplus.alarmclock", "com.miui.clock", "com.huawei.deskclock", "com.motorola.timeweatherwidget", "com.asus.deskclock")

    fun open(ctx: Context): Boolean {
        val pm = ctx.packageManager
        val launchers = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        val tries = listOf(Intent(AlarmClock.ACTION_SHOW_ALARMS)) + listOfNotNull(pickClock(launchers, known)?.let(pm::getLaunchIntentForPackage))
        return tries.any { runCatching { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
    }
}

/** Of the launchable apps (package, name), the clock: a known clock first, else the first named like one. */
fun pickClock(apps: List<Pair<String, String>>, known: List<String>): String? =
    known.firstOrNull { k -> apps.any { it.first == k } }
        ?: apps.firstOrNull { (_, name) -> name.lowercase().let { it == "clock" || it.endsWith(" clock") || it == "relógio" || it == "reloj" || it == "horloge" || it == "uhr" } }?.first
