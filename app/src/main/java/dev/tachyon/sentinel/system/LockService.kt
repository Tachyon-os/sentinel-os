package dev.tachyon.sentinel.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/** Only job: lock the screen on the double-tap gesture. It reads nothing on screen. */
class LockService : AccessibilityService() {
    companion object {
        private var instance: LockService? = null
        /** Set by ON_DEMAND: until this moment, connecting means lock now, then turn off again. */
        var lockBy = 0L
        val enabled get() = instance != null
        fun lock(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true
    }

    override fun onServiceConnected() {
        instance = this
        if (android.os.SystemClock.uptimeMillis() < lockBy) { lockBy = 0; performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN); disableSelf() }
    }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
}
