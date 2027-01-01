package dev.tachyon.sentinel.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

// The window's real size: on tablets Android can ignore the app's orientation lock and still report
// a portrait configuration, so screenWidthDp isn't trusted for telling sideways from upright.

/** Sideways: the window is wider than it is tall. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun isWide(): Boolean = LocalWindowInfo.current.containerSize.let { it.width > it.height }

/** The window's height in dp. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun windowHeightDp(): Int = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp().value.toInt() }
