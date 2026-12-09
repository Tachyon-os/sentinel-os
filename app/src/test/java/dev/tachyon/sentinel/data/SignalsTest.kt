package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class SignalsTest {
    private fun sig(key: String, pkg: String, user: Int = 0, ongoing: Boolean = false, summary: Boolean = false, time: Long = 0) =
        Signal(key, pkg, user, "T", "x", time, ongoing, summary)

    @Test fun relevantSkipsOngoingAndSummariesNewestFirst() {
        val list = listOf(sig("a", "p", time = 1), sig("b", "p", ongoing = true), sig("c", "p", summary = true), sig("d", "q", time = 5))
        assertEquals(listOf("d", "a"), relevant(list).map { it.key })
    }

    @Test fun alertedAppsMatchPackageAndUser() {
        val personal = AppEntry("p/.M#0", "p", "P", 0); val work = AppEntry("p/.M#10", "p", "P", 10); val other = AppEntry("q/.M#0", "q", "Q", 0)
        assertEquals(setOf(work.key), alerted(listOf(personal, work, other), listOf(sig("a", "p", user = 10))))
    }
}
