package dev.tachyon.sentinel.system

import android.app.Notification
import android.app.PendingIntent
import android.os.UserManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.tachyon.sentinel.data.Signal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Mirrors the phone's notifications into [signals] while notification access is on. */
class SignalsListener : NotificationListenerService() {
    companion object {
        private val _signals = MutableStateFlow<List<Signal>>(emptyList())
        val signals: StateFlow<List<Signal>> = _signals
        private var instance: SignalsListener? = null

        fun dismiss(key: String) = runCatching { instance?.cancelNotification(key) }
        fun dismissAll() = runCatching { instance?.cancelAllNotifications() }
        fun find(key: String): StatusBarNotification? = runCatching { instance?.activeNotifications?.firstOrNull { it.key == key } }.getOrNull()
        fun intentFor(key: String): PendingIntent? = find(key)?.notification?.contentIntent
    }

    override fun onListenerConnected() { instance = this; publish() }
    override fun onListenerDisconnected() { instance = null; _signals.value = emptyList() }
    override fun onNotificationPosted(sbn: StatusBarNotification) = publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = publish()

    private fun publish() {
        val users = getSystemService(UserManager::class.java)
        _signals.value = runCatching { activeNotifications.orEmpty().filter { it.packageName != packageName }.map { it.toSignal(users) } }.getOrDefault(emptyList())
    }

    private fun StatusBarNotification.toSignal(users: UserManager): Signal {
        val extras = notification.extras
        val flags = notification.flags
        return Signal(
            key, packageName, users.getSerialNumberForUser(user).toInt(),
            extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
            postTime,
            ongoing = flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0,
            summary = flags and Notification.FLAG_GROUP_SUMMARY != 0,
        )
    }
}
