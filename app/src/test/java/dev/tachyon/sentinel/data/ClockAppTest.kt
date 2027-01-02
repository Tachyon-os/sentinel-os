package dev.tachyon.sentinel.data

import dev.tachyon.sentinel.system.pickClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockAppTest {
    private val known = listOf("com.sec.android.app.clockpackage", "com.google.android.deskclock")

    @Test fun aKnownClockWins() =
        assertEquals("com.sec.android.app.clockpackage", pickClock(listOf("pkg.chat" to "Chat", "com.sec.android.app.clockpackage" to "Clock"), known))

    @Test fun otherwiseAnAppNamedClock() =
        assertEquals("pkg.myclock", pickClock(listOf("pkg.chat" to "Chat", "pkg.myclock" to "Clock"), known))

    @Test fun aClockWidgetAppIsNotTheClock() = assertNull(pickClock(listOf("pkg.widgets" to "Clock Widgets"), known))
}
