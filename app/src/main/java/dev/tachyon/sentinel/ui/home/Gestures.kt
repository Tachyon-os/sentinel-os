package dev.tachyon.sentinel.ui.home

import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.Settings

enum class Gesture { SWIPE_UP, SWIPE_DOWN, DOUBLE_TAP, HOLD }

fun actionFor(g: Gesture, s: Settings): Action = when (g) {
    Gesture.SWIPE_UP -> s.swipeUp
    Gesture.SWIPE_DOWN -> s.swipeDown
    Gesture.DOUBLE_TAP -> s.doubleTap
    Gesture.HOLD -> s.hold
}

private val hintKeys = mapOf(Gesture.SWIPE_UP to "↑", Gesture.SWIPE_DOWN to "↓", Gesture.DOUBLE_TAP to "2×", Gesture.HOLD to "HOLD")
private val hintNames = mapOf(Action.INDEX to "INDEX", Action.SIGNALS to "SIGNALS", Action.LOCK to "LOCK", Action.QUICK to "CFG", Action.FULL to "SYS")

/** The home hint line, built from the current gesture settings. */
fun hintText(s: Settings): String = Gesture.entries
    .mapNotNull { g -> hintNames[actionFor(g, s)]?.let { "${hintKeys[g]} $it" } }
    .joinToString(" · ")
