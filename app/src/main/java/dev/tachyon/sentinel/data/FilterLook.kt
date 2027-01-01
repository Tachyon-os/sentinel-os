package dev.tachyon.sentinel.data

/**
 * One recipe draws every screen filter, and a look is its numbers. Colors run from 0 to 1, in red, green, blue.
 * [fringe] is how far red and blue drift apart at the edges (dp), [soft] how much a slight blur mixes in, [glow] how much
 * each color glows around bright things, [lo] and [hi] where black and white end up, [leak] a light in the top-left corner,
 * [scan] how much every other line darkens and [aperture] how strongly the red, green and blue stripes of a tube show.
 */
data class FilterLook(
    val fringe: Float, val soft: Float, val glow: List<Float>, val sat: Float, val contrast: Float,
    val lo: List<Float>, val hi: List<Float>, val gamma: Float, val cast: List<Float>, val leak: List<Float>,
    val vignette: Float, val grain: Float, val scan: Float = 0f, val aperture: Float = 0f,
)

private fun rgb(r: Int, g: Int, b: Int) = listOf(r / 255f, g / 255f, b / 255f)
private val none = listOf(0f, 0f, 0f)
private val same = listOf(1f, 1f, 1f)

val ScreenFilter.look get() = when (this) {
    ScreenFilter.NONE -> null
    // measured from a screenshot of the look Ace wanted
    ScreenFilter.FILM -> FilterLook(2.2f, .35f, listOf(.14f, .12f, .10f), .92f, 0f, rgb(11, 11, 11), listOf(.92f, .92f, .92f), 1.06f,
        listOf(.99f, 1.02f, .97f), listOf(.11f, .11f, .06f), 1f, .034f)
    // cinema film shot at night: cool blues, and red halation around text, icons and the accent
    ScreenFilter.CINE -> FilterLook(1f, .3f, listOf(.45f, .1f, .06f), .9f, .1f, rgb(8, 12, 24), listOf(.93f, .94f, .97f), 1.05f,
        listOf(.97f, 1f, 1.04f), none, 1f, .03f)
    // a gentle tube: faint scanlines, a slight glow and darker edges, without the bulge
    ScreenFilter.CRT -> FilterLook(.8f, .2f, listOf(.15f, .15f, .15f), 1f, 0f, rgb(6, 6, 6), listOf(.97f, .97f, .97f), 1f,
        same, none, 1.4f, .012f, scan = .1f, aperture = .04f)
}
