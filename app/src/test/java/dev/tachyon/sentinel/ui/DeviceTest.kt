package dev.tachyon.sentinel.ui

import dev.tachyon.sentinel.data.DeviceKind
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceTest {
    private val phone = Device(false, 411, 914, 6.4f, "NONE")

    @Test fun autoKeepsWhatTheDisplaySaid() = assertEquals(phone, phone.setTo(DeviceKind.AUTO))

    @Test fun theOwnerCanCallItATablet() {
        val set = phone.setTo(DeviceKind.TABLET)
        assertEquals(true, set.tablet)
        assertEquals("SET TO TABLET", set.why)
    }

    @Test fun theOwnerCanCallItAPhone() = assertEquals(false, phone.copy(tablet = true).setTo(DeviceKind.PHONE).tablet)
}
