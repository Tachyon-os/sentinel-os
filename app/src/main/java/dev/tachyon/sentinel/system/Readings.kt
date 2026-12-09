package dev.tachyon.sentinel.system

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import android.telephony.TelephonyManager
import dev.tachyon.sentinel.data.Readout
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val hhmm = DateTimeFormatter.ofPattern("HH:mm")
private fun Long.clock() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(hhmm)

/** Short value for a readout slot; "--" when unknown or not available yet. */
fun readout(r: Readout, ctx: Context): String = runCatching {
    when (r) {
        Readout.PWR -> "${ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
        Readout.NET -> network(ctx)
        Readout.STOR -> StatFs(Environment.getDataDirectory().path).run { "${100 - availableBytes * 100 / totalBytes}%" }
        Readout.ALARM -> ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime?.clock() ?: "--"
        Readout.NEXT -> nextEvent(ctx)
        Readout.NOTIF, Readout.STEPS, Readout.WX -> "--"
    }
}.getOrDefault("--")

private fun network(ctx: Context): String {
    val cm = ctx.getSystemService(ConnectivityManager::class.java)
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "OFF"
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
            if (ctx.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED &&
                ctx.getSystemService(TelephonyManager::class.java).dataNetworkType == TelephonyManager.NETWORK_TYPE_NR) "5G" else "CELL"
        else -> "NET"
    }
}

private fun nextEvent(ctx: Context): String {
    if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return "--"
    val now = System.currentTimeMillis()
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
        android.content.ContentUris.appendId(it, now); android.content.ContentUris.appendId(it, now + 7 * 86_400_000L)
    }.build()
    ctx.contentResolver.query(uri, arrayOf(CalendarContract.Instances.BEGIN), "${CalendarContract.Instances.BEGIN} >= ?", arrayOf("$now"), "${CalendarContract.Instances.BEGIN} ASC")
        ?.use { if (it.moveToFirst()) return it.getLong(0).clock() }
    return "--"
}
