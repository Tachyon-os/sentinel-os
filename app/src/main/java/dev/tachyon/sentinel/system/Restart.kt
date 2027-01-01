package dev.tachyon.sentinel.system

import android.content.Context
import android.content.Intent

/** Closes Sentinel and opens it again from scratch. Settings, backups and everything saved stay as they are. */
fun restartLauncher(ctx: Context) {
    val start = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.component ?: return
    ctx.startActivity(Intent.makeRestartActivityTask(start))
    Runtime.getRuntime().exit(0)
}
