package dev.tachyon.sentinel.system

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Device admin with one policy, locking the screen. Bank apps accept it, unlike an accessibility service. */
class AdminLock : DeviceAdminReceiver() {
    companion object {
        private fun Context.dpm() = getSystemService(DevicePolicyManager::class.java)
        private fun Context.me() = ComponentName(this, AdminLock::class.java)

        fun active(ctx: Context) = ctx.dpm().isAdminActive(ctx.me())
        fun lock(ctx: Context) = active(ctx).also { if (it) ctx.dpm().lockNow() }
        fun remove(ctx: Context) = ctx.dpm().removeActiveAdmin(ctx.me())

        /** Android refuses this screen as a new task, so it is launched for a result from the activity. */
        fun request(ctx: Context) = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ctx.me())
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Only lets Sentinel lock the screen when you double-tap the home screen.")
    }
}
