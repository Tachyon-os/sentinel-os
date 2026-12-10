package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Settings
import kotlin.test.Test
import kotlin.test.assertEquals

class GesturesTest {
    @Test fun defaultGestures() {
        val s = Settings()
        assertEquals(Action.INDEX, actionFor(Gesture.SWIPE_UP, s))
        assertEquals(Action.SIGNALS, actionFor(Gesture.SWIPE_DOWN, s))
        assertEquals(Action.NONE, actionFor(Gesture.DOUBLE_TAP, s))
        assertEquals(Action.QUICK, actionFor(Gesture.HOLD, s))
    }

    @Test fun customGestureMapping() {
        val s = Settings(swipeUp = Action.SIGNALS, swipeDown = Action.INDEX, doubleTap = Action.LOCK, hold = Action.FULL)
        assertEquals(listOf(Action.SIGNALS, Action.INDEX, Action.LOCK, Action.FULL), Gesture.entries.map { actionFor(it, s) })
    }

    @Test fun hintSkipsNone() {
        assertEquals("↑ INDEX · ↓ SIGNALS · HOLD CFG", hintText(Settings()))
        assertEquals("2× LOCK · HOLD SYS", hintText(Settings(swipeUp = Action.NONE, swipeDown = Action.NONE, doubleTap = Action.LOCK, hold = Action.FULL)))
        assertEquals("", hintText(Settings(swipeUp = Action.NONE, swipeDown = Action.NONE, hold = Action.NONE)))
    }
}
