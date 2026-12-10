package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class IconPackTest {
    @Test fun appfilterComponentsBecomeComponentKeys() {
        assertEquals("com.whatsapp/com.whatsapp.Main", componentOf("ComponentInfo{com.whatsapp/com.whatsapp.Main}"))
        assertEquals(null, componentOf(":LAUNCHER_ACTION_APP_DRAWER"))
    }

    @Test fun iconsStartMonochromeWithoutAPack() {
        assertEquals(IconStyle.MONO, Settings().iconStyle)
        assertEquals("", Settings().iconPack)
    }
}
