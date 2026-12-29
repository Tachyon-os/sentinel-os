package dev.tachyon.sentinel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import dev.tachyon.sentinel.data.PanelStyle
import dev.tachyon.sentinel.data.AppLook
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Pin
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.ui.sheets.SignalsPanel
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SignalsFlowTest {
    @get:Rule val rule = createComposeRule()
    private val now = 10_000_000_000L
    private fun sig(k: String, pkg: String, app: String, ago: Long = 2) = Signal(k, pkg, 0, "Ana", "hi", now - ago * 60_000, ongoing = false, summary = false, app = app)

    @Test fun timelineStillDismissesAndStarsPeople() {
        val gone = mutableListOf<String>()
        val s = Settings(panelStyle = dev.tachyon.sentinel.data.PanelStyle.TIMELINE, vips = setOf("ANA"))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(listOf(sig("k1", "com.whatsapp", "WhatsApp")), emptyList(), s, { _, _ -> null }, {}, {}, {}, onDismiss = { gone += it.key }, now = now) } }
        rule.onNodeWithTag("bigCount").assertExists()
        rule.onNodeWithTag("vipMark", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("signal_k1").performTouchInput { swipeLeft() }
        rule.runOnIdle { assertEquals(listOf("k1"), gone) }
    }

    @Test fun cardsPutTheCodeUnderNow() {
        val s = Settings(panelStyle = dev.tachyon.sentinel.data.PanelStyle.CARDS)
        val code = sig("k1", "com.bank", "Bank").copy(code = "482913")
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(listOf(code), emptyList(), s, { _, _ -> null }, {}, {}, {}, now = now) } }
        rule.onNodeWithText("NOW").assertExists()
        rule.onNodeWithText("482 913").assertExists()
    }

    // STACKS: an app is one stack with its newest on top; a tap fans it open, FOLD closes it, × clears the whole stack
    @Test fun stacksFanOpenFoldAndClear() {
        val gone = mutableListOf<String>()
        val s = Settings(panelStyle = dev.tachyon.sentinel.data.PanelStyle.STACKS)
        val mail = listOf(sig("m1", "com.mail", "Mail", 1), sig("m2", "com.mail", "Mail", 5), sig("m3", "com.mail", "Mail", 9))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(mail + sig("c1", "com.chat", "Chat", 3), emptyList(), s, { _, _ -> null }, {}, {}, {}, onDismiss = { gone += it.key }, now = now) } }
        rule.onNodeWithTag("group_com.mail").assertExists()
        rule.onNodeWithTag("signal_m2").assertDoesNotExist()
        rule.onNodeWithTag("group_com.mail").performClick()
        rule.onNodeWithTag("stackTop").assertExists()
        rule.onNodeWithTag("signal_m2").assertExists()
        rule.onNodeWithTag("foldStack").performClick()
        rule.onNodeWithTag("signal_m2").assertDoesNotExist()
        rule.onNodeWithTag("clearStack_com.mail").performClick()
        rule.runOnIdle { assertEquals(listOf("m1", "m2", "m3"), gone) }
    }

    // TRIAGE: people, codes and calls under ACT; parcels and music on one line under KNOW; the rest folds into one QUIET line
    @Test fun triageSortsByWhatToDo() {
        val gone = mutableListOf<String>()
        val s = Settings(panelStyle = PanelStyle.TRIAGE)
        val list = listOf(sig("c1", "com.chat", "Chat").copy(replies = emptyList()), sig("b1", "com.bank", "Bank").copy(code = "482913"),
            sig("p1", "com.shop", "Shop", 4).copy(parcel = 2, title = "Headphones", text = "on the way"),
            sig("m1", "com.mail", "Mail", 30).copy(title = "Report"), sig("n1", "com.news", "News", 40).copy(title = "Briefing"))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(list, emptyList(), s, { _, _ -> null }, {}, {}, {}, onDismiss = { gone += it.key }, now = now) } }
        rule.onNodeWithText("ACT · 2").assertExists()
        rule.onNodeWithText("KNOW · 1").assertExists()
        rule.onNodeWithText("3 / 5").assertExists()
        rule.onNodeWithText("QUIET · 2").assertExists()
        rule.onNodeWithTag("signal_m1").assertDoesNotExist()
        rule.onNodeWithTag("quietRow").performClick()
        rule.onNodeWithTag("signal_m1").assertExists()
        rule.onNodeWithTag("clearQuiet").performClick()
        rule.runOnIdle { assertEquals(listOf("m1", "n1"), gone) }
    }

    private val sorted = listOf(sig("c1", "com.chat", "Chat").copy(replies = emptyList()), sig("b1", "com.bank", "Bank").copy(code = "482913"),
        sig("p1", "com.shop", "Shop", 4).copy(parcel = 2, title = "Headphones", text = "on the way"),
        sig("m1", "com.mail", "Mail", 30).copy(title = "Report"), sig("m2", "com.mail", "Mail", 35).copy(title = "Invoice"), sig("n1", "com.news", "News", 40).copy(title = "Briefing"))

    // TABS shows one band at a time; FOLDERS clears one app's quiet signals and leaves the rest; LADDER numbers its rungs
    @Test fun theTriageStylesSortTheSameWay() {
        val gone = mutableListOf<String>()
        var s by mutableStateOf(Settings(panelStyle = PanelStyle.TABS))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(sorted, emptyList(), s, { _, _ -> null }, {}, {}, {}, onDismiss = { gone += it.key }, now = now) } }
        rule.onNodeWithTag("signal_b1").assertExists()
        rule.onNodeWithTag("know_p1").assertDoesNotExist()
        rule.onNodeWithTag("band_KNOW").performClick()
        rule.onNodeWithTag("know_p1").assertExists()
        rule.onNodeWithTag("signal_b1").assertDoesNotExist()
        s = Settings(panelStyle = PanelStyle.FOLDERS)
        rule.onAllNodesWithTag("quietRow").assertCountEquals(2)
        rule.onAllNodesWithTag("clearQuiet")[0].performClick()
        rule.runOnIdle { assertEquals(listOf("m1", "m2"), gone) }
        s = Settings(panelStyle = PanelStyle.LADDER)
        rule.onNodeWithText("NEEDS YOU · 2").assertExists()
        rule.onNodeWithText("CAN WAIT · 3").assertExists()
        s = Settings(panelStyle = PanelStyle.SHELF)
        rule.onNodeWithTag("shelf").assertExists()
        rule.onNodeWithTag("ask_b1").assertExists()
        s = Settings(panelStyle = PanelStyle.SPLIT)
        rule.onNodeWithText("FOR YOU · 2").assertExists()
        rule.onNodeWithTag("mini_m1").assertExists()
    }

    @Test fun swipingLeftDismissesOneSignal() {
        val gone = mutableListOf<String>()
        rule.setContent { HudTheme(Settings(), 12, null) { SignalsPanel(listOf(sig("k1", "com.whatsapp", "WhatsApp")), emptyList(), Settings(), { _, _ -> null }, {}, {}, {}, onDismiss = { gone += it.key }, now = now) } }
        rule.onNodeWithTag("signal_k1").performTouchInput { swipeLeft() }
        rule.runOnIdle { assertEquals(listOf("k1"), gone) }
    }

    // CLEAR sits at the bottom right, beside the handle, and only shows when something unpinned is left
    @Test fun countTilesShowOneKindAtATime() {
        val list = listOf(sig("k1", "com.chat", "Chat"), sig("k2", "com.phone", "Phone").copy(missed = true, title = "Mom"),
            sig("k3", "com.shop", "Shop").copy(parcel = 1, title = "Order"), sig("k4", "com.shop", "Shop").copy(parcel = 2, title = "Keyboard"))
        rule.setContent { HudTheme(Settings(), 12, null) { SignalsPanel(list, emptyList(), Settings(), { _, _ -> null }, {}, {}, {}, now = now) } }
        rule.onNodeWithTag("countTiles").assertIsDisplayed()
        rule.onNodeWithTag("count_PARCELS").performClick()
        rule.onNodeWithText("Order", substring = true).assertExists()
        rule.onNodeWithText("Mom", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Ana", substring = true).assertDoesNotExist()
        rule.onNodeWithTag("count_PARCELS").performClick()
        rule.onNodeWithText("Mom", substring = true).assertExists()
        rule.onNodeWithText("Ana", substring = true).assertExists()
    }

    @Test fun everyPanelStyleHasOneTitle() {
        var s by mutableStateOf(Settings(panelStyle = PanelStyle.CARDS))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(emptyList(), emptyList(), s, { _, _ -> null }, {}, {}, {}, now = now) } }
        rule.onNodeWithTag("bigCount").assertExists()
        rule.onNodeWithText("00 ACTIVE").assertDoesNotExist()
        s = Settings(panelStyle = PanelStyle.STACKS)
        rule.onNodeWithText("00 ACTIVE").assertDoesNotExist()
        s = Settings(look = AppLook.CLASSIC)
        rule.onNodeWithText("00 ACTIVE").assertExists()
    }

    @Test fun countTilesAreOnlyForOriginalInTheSoftLook() {
        var s by mutableStateOf(Settings(look = AppLook.CLASSIC))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(listOf(sig("k1", "com.chat", "Chat")), emptyList(), s, { _, _ -> null }, {}, {}, {}, now = now) } }
        rule.onNodeWithTag("countTiles").assertDoesNotExist()
        s = Settings(panelStyle = PanelStyle.CARDS)
        rule.onNodeWithTag("countTiles").assertDoesNotExist()
        s = Settings()
        rule.onNodeWithTag("countTiles").assertExists()
    }

    @Test fun clearSitsAtTheBottomAndLeavesPins() {
        var cleared = 0
        var s by mutableStateOf(Settings())
        val list = listOf(sig("k1", "com.whatsapp", "WhatsApp"))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(list, emptyList(), s, { _, _ -> null }, {}, { cleared++ }, {}, now = now) } }
        val clear = rule.onNodeWithTag("clearSignals").getUnclippedBoundsInRoot()
        val close = rule.onNodeWithTag("closeSignals").getUnclippedBoundsInRoot()
        assertTrue(clear.top >= close.top - 30.dp && clear.left > close.left)
        rule.onNodeWithTag("clearSignals").performClick()
        rule.runOnIdle { assertEquals(1, cleared); s = Settings(pins = listOf(Pin("k1", "com.whatsapp", 0, "Ana", "hi", 0, "WhatsApp"))) }
        rule.onNodeWithTag("clearSignals").assertDoesNotExist()
    }

    @Test fun aPinMovesASignalUpUnderPinned() {
        var s by mutableStateOf(Settings())
        val list = listOf(sig("k1", "com.chat", "Chat"), sig("k2", "com.parcel", "Parcel", ago = 25))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(list, emptyList(), s, { _, _ -> null }, {}, {}, {}, now = now, onPins = { f -> s = s.copy(pins = f(s.pins)) }) } }
        rule.onNodeWithText("PINNED").assertDoesNotExist()
        rule.onNodeWithContentDescription("Pin PARCEL").performClick()
        rule.runOnIdle { assertEquals(listOf("k2"), s.pins.map { it.key }) }
        rule.onNodeWithText("PINNED").assertIsDisplayed()
        assertTrue(rule.onNodeWithTag("signal_k2").getUnclippedBoundsInRoot().top < rule.onNodeWithTag("signal_k1").getUnclippedBoundsInRoot().top)
        // swiping right on a pinned signal unpins it
        rule.onNodeWithTag("signal_k2").performTouchInput { swipeRight() }
        rule.runOnIdle { assertEquals(emptyList<Pin>(), s.pins) }
    }

    @Test fun aPinOutlivesItsNotification() {
        val s = Settings(pins = listOf(Pin("gone", "com.parcel", 0, "Out for delivery", "14:00 to 18:00", now, "Parcel")))
        rule.setContent { HudTheme(s, 12, null) { SignalsPanel(emptyList(), emptyList(), s, { _, _ -> null }, {}, {}, {}, now = now) } }
        rule.onNodeWithText("CLEARED BY THE APP · KEPT").assertIsDisplayed()
        rule.onNodeWithText("NO ACTIVE SIGNALS").assertDoesNotExist()
    }

    @Test fun aChipShowsOnlyThatApp() {
        val list = listOf(sig("k1", "com.chat", "Chat"), sig("k2", "com.mail", "Mail"))
        rule.setContent { HudTheme(Settings(), 12, null) { SignalsPanel(list, emptyList(), Settings(), { _, _ -> null }, {}, {}, {}, now = now) } }
        rule.onNodeWithTag("chip_com.mail/0").performClick()
        rule.onNodeWithTag("signal_k1").assertDoesNotExist()
        rule.onNodeWithTag("signal_k2").assertIsDisplayed()
        rule.onNodeWithTag("chip_all").performClick()
        rule.onNodeWithTag("signal_k1").assertIsDisplayed()
    }
}
