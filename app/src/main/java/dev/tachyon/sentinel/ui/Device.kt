package dev.tachyon.sentinel.ui

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.hypot
import kotlin.math.roundToInt

/** What the screen is, measured from the display itself rather than the app's window or its orientation. */
data class Device(val tablet: Boolean, val widthDp: Int, val heightDp: Int, val inches: Float, val why: String) {
    val line get() = "${if (tablet) "TABLET" else "PHONE"} · ${widthDp}×${heightDp} DP · ${"%.1f".format(inches)} IN"
}

/**
 * A tablet is any of: the whole display's short side is 600dp or more, Android files the screen as large or bigger,
 * or the glass measures 7 inches or more corner to corner. Each catches what the others miss: a big "display size"
 * setting pulls the dp count under 600 on a real tablet, and some tablets misreport their screen size class.
 */
fun deviceOf(context: Context): Device {
    val res = context.resources; val m = res.displayMetrics
    // the full display, not the app's window, so split screen or a locked orientation can't shrink it
    val (wPx, hPx) = if (Build.VERSION.SDK_INT >= 30) context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds.let { it.width() to it.height() }
        else m.widthPixels to m.heightPixels
    val wDp = (wPx / m.density).roundToInt(); val hDp = (hPx / m.density).roundToInt()
    val inches = hypot(wPx / m.xdpi, hPx / m.ydpi)
    val size = res.configuration.screenLayout and Configuration.SCREENLAYOUT_SIZE_MASK
    val why = listOfNotNull(
        "SHORT SIDE".takeIf { minOf(wDp, hDp) >= 600 },
        "SIZE CLASS".takeIf { size >= Configuration.SCREENLAYOUT_SIZE_LARGE },
        // some phones report a made-up dpi; the inches only count when the dpi roughly agrees with the density
        "DIAGONAL".takeIf { inches >= 7f && kotlin.math.abs(m.xdpi - m.densityDpi) < m.densityDpi * .5f },
    )
    return Device(why.isNotEmpty(), wDp, hDp, inches, why.joinToString(" + ").ifEmpty { "NONE" })
}

/** The measured device, or what its owner set it to be in SYSTEM > MOMENTS > DEVICE. */
fun Device.setTo(kind: dev.tachyon.sentinel.data.DeviceKind) = when (kind) {
    dev.tachyon.sentinel.data.DeviceKind.AUTO -> this
    dev.tachyon.sentinel.data.DeviceKind.PHONE -> copy(tablet = false, why = "SET TO PHONE")
    dev.tachyon.sentinel.data.DeviceKind.TABLET -> copy(tablet = true, why = "SET TO TABLET")
}

val LocalDevice = staticCompositionLocalOf { Device(false, 0, 0, 0f, "NONE") }

/** This is a tablet, upright or sideways. */
@Composable
fun isTablet() = LocalDevice.current.tablet
