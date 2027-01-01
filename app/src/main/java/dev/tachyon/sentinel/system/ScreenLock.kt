package dev.tachyon.sentinel.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.Settings
import dev.tachyon.sentinel.data.LockWay
import dev.tachyon.sentinel.data.plusService
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

/**
 * Locks the screen the way the user picked. Bank apps refuse to open while an accessibility
 * service is on, so two ways avoid keeping one on: Shizuku presses the power key, and
 * ON_DEMAND turns the lock service on for the moment it locks, then it turns itself off.
 */
object ScreenLock {
    const val GRANT = "adb shell pm grant dev.tachyon.sentinel android.permission.WRITE_SECURE_SETTINGS"

    fun lock(ctx: Context, way: LockWay) = when (way) {
        LockWay.ACCESSIBILITY -> LockService.lock()
        LockWay.SHIZUKU -> shizukuReady() && run { shell("input", "keyevent", "223"); true }
        LockWay.ON_DEMAND -> canWriteSecure(ctx) && briefly(ctx)
    }

    fun ready(ctx: Context, way: LockWay) = when (way) {
        LockWay.ACCESSIBILITY -> LockService.enabled
        LockWay.SHIZUKU -> shizukuReady()
        LockWay.ON_DEMAND -> canWriteSecure(ctx)
    }

    fun shizukuRunning() = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
    fun shizukuReady() = shizukuRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED

    /** Shows Shizuku's own prompt; false when Shizuku isn't running. */
    fun askShizuku() = shizukuRunning() && run { if (!shizukuReady()) Shizuku.requestPermission(1); true }

    fun canWriteSecure(ctx: Context) = ctx.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED

    /** With Shizuku allowed, ON_DEMAND needs no computer: Shizuku runs the grant itself. */
    fun grantWithShizuku(ctx: Context, done: () -> Unit) = shell("pm", "grant", ctx.packageName, "android.permission.WRITE_SECURE_SETTINGS", then = done)

    private fun briefly(ctx: Context) = runCatching {
        val cr = ctx.contentResolver
        LockService.lockBy = SystemClock.uptimeMillis() + 3000
        Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            plusService(Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES), ComponentName(ctx, LockService::class.java).flattenToString()))
        Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
    }.isSuccess

    private fun shell(vararg cmd: String, then: () -> Unit = {}) = thread {
        runCatching { IShizukuService.Stub.asInterface(Shizuku.getBinder()).newProcess(arrayOf(*cmd), null, null).waitFor() }
        then()
    }
}
