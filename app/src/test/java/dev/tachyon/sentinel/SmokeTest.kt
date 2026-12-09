package dev.tachyon.sentinel

import kotlin.test.Test
import kotlin.test.assertEquals

class SmokeTest {
    @Test fun packageNameIsSentinel() = assertEquals("dev.tachyon.sentinel", BuildConfig.APPLICATION_ID)
}
