package dev.tachyon.sentinel.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.tachyon.sentinel.data.Settings

/**
 * A named set of accent colors, shown as one collapsing list in DISPLAY. Themed palettes also carry dark and light
 * surfaces, and may swap each accent for its twin on the other side ([darkHex] / [lightHex], same order as [colors]).
 */
data class Palette(
    val name: String, val colors: List<Pair<String, Long>>, val dark: Tokens? = null, val light: Tokens? = null,
    val darkHex: List<Long>? = null, val lightHex: List<Long>? = null,
)

private fun surfaces(bg: Long, panel: Long, fg: Long, dim: Long, mute: Long, soft: Long) =
    Tokens(Color(bg), Color(panel), Color(fg), Color(dim), Color(mute), Color(soft), Color(fg))

private fun p(name: String, dark: Tokens, light: Tokens, vararg colors: Pair<String, Long>) = Palette(name, colors.toList(), dark, light)

private val flavorNames = listOf("ROSEWATER", "FLAMINGO", "PINK", "MAUVE", "RED", "MAROON", "PEACH", "YELLOW", "GREEN", "TEAL", "SKY", "SAPPHIRE", "BLUE", "LAVENDER")
private val mocha = listOf(0xFFF5E0DC, 0xFFF2CDCD, 0xFFF5C2E7, 0xFFCBA6F7, 0xFFF38BA8, 0xFFEBA0AC, 0xFFFAB387, 0xFFF9E2AF, 0xFFA6E3A1, 0xFF94E2D5, 0xFF89DCEB, 0xFF74C7EC, 0xFF89B4FA, 0xFFB4BEFE)
private val macchiato = listOf(0xFFF4DBD6, 0xFFF0C6C6, 0xFFF5BDE6, 0xFFC6A0F6, 0xFFED8796, 0xFFEE99A0, 0xFFF5A97F, 0xFFEED49F, 0xFFA6DA95, 0xFF8BD5CA, 0xFF91D7E3, 0xFF7DC4E4, 0xFF8AADF4, 0xFFB7BDF8)
private val frappe = listOf(0xFFF2D5CF, 0xFFEEBEBE, 0xFFF4B8E4, 0xFFCA9EE6, 0xFFE78284, 0xFFEA999C, 0xFFEF9F76, 0xFFE5C890, 0xFFA6D189, 0xFF81C8BE, 0xFF99D1DB, 0xFF85C1DC, 0xFF8CAAEE, 0xFFBABBF1)
private val latte = listOf(0xFFDC8A78, 0xFFDD7878, 0xFFEA76CB, 0xFF8839EF, 0xFFD20F39, 0xFFE64553, 0xFFFE640B, 0xFFDF8E1D, 0xFF40A02B, 0xFF179299, 0xFF04A5E5, 0xFF209FB5, 0xFF1E66F5, 0xFF7287FD)
private val mochaSurfaces = surfaces(0xFF1E1E2E, 0xFF181825, 0xFFCDD6F4, 0xFF9399B2, 0xFF8087A2, 0xFFBAC2DE)
private val latteSurfaces = surfaces(0xFFEFF1F5, 0xFFE6E9EF, 0xFF4C4F69, 0xFF6C6F85, 0xFF6C6F85, 0xFF5C5F77)

// the dark flavors turn into Latte on the light theme, and Latte into Mocha on the dark one
private fun catppuccin(flavor: String, dark: Tokens, hex: List<Long>) =
    Palette("CATPPUCCIN · $flavor", flavorNames.zip(hex), dark, latteSurfaces, lightHex = latte)

private val plain = listOf(
    Palette("SENTINEL", AccentPresets),
    catppuccin("MOCHA", mochaSurfaces, mocha),
    catppuccin("MACCHIATO", surfaces(0xFF24273A, 0xFF1E2030, 0xFFCAD3F5, 0xFF939AB7, 0xFF8890AD, 0xFFB8C0E0), macchiato),
    catppuccin("FRAPPÉ", surfaces(0xFF303446, 0xFF292C3C, 0xFFC6D0F5, 0xFF9AA2C1, 0xFF8F97B6, 0xFFB5BFE2), frappe),
    Palette("CATPPUCCIN · LATTE", flavorNames.zip(latte), mochaSurfaces, latteSurfaces, darkHex = mocha),
    p("DRACULA", surfaces(0xFF282A36, 0xFF21222C, 0xFFF8F8F2, 0xFFA2A7C4, 0xFF959BBA, 0xFFE0E0DA),
        surfaces(0xFFFFFBEB, 0xFFF4EFDA, 0xFF1F1F1F, 0xFF6C664B, 0xFF6F6A55, 0xFF3A3A3A),
        "PURPLE" to 0xFFBD93F9, "PINK" to 0xFFFF79C6, "GREEN" to 0xFF50FA7B, "CYAN" to 0xFF8BE9FD, "ORANGE" to 0xFFFFB86C, "RED" to 0xFFFF5555, "YELLOW" to 0xFFF1FA8C),
    p("NORD", surfaces(0xFF2E3440, 0xFF3B4252, 0xFFECEFF4, 0xFFA3ABBA, 0xFF97A0B0, 0xFFD8DEE9),
        surfaces(0xFFECEFF4, 0xFFE5E9F0, 0xFF2E3440, 0xFF4C566A, 0xFF5B6476, 0xFF3B4252),
        "FROST 1" to 0xFF8FBCBB, "FROST 2" to 0xFF88C0D0, "FROST 3" to 0xFF81A1C1, "FROST 4" to 0xFF5E81AC, "RED" to 0xFFBF616A, "ORANGE" to 0xFFD08770, "YELLOW" to 0xFFEBCB8B, "GREEN" to 0xFFA3BE8C, "PURPLE" to 0xFFB48EAD),
    p("GRUVBOX", surfaces(0xFF282828, 0xFF32302F, 0xFFEBDBB2, 0xFFA89984, 0xFF9D8F7C, 0xFFD5C4A1),
        surfaces(0xFFFBF1C7, 0xFFF2E5BC, 0xFF3C3836, 0xFF665C54, 0xFF6F655C, 0xFF504945),
        "RED" to 0xFFFB4934, "GREEN" to 0xFFB8BB26, "YELLOW" to 0xFFFABD2F, "BLUE" to 0xFF83A598, "PURPLE" to 0xFFD3869B, "AQUA" to 0xFF8EC07C, "ORANGE" to 0xFFFE8019),
    p("TOKYO NIGHT", surfaces(0xFF1A1B26, 0xFF16161E, 0xFFC0CAF5, 0xFF9AA5CE, 0xFF8A93BC, 0xFFA9B1D6),
        surfaces(0xFFE1E2E7, 0xFFD5D6DB, 0xFF343B58, 0xFF565A6E, 0xFF5F6273, 0xFF4C505E),
        "BLUE" to 0xFF7AA2F7, "MAGENTA" to 0xFFBB9AF7, "CYAN" to 0xFF7DCFFF, "GREEN" to 0xFF9ECE6A, "YELLOW" to 0xFFE0AF68, "RED" to 0xFFF7768E, "ORANGE" to 0xFFFF9E64),
    p("ROSÉ PINE", surfaces(0xFF191724, 0xFF1F1D2E, 0xFFE0DEF4, 0xFF9E9AB8, 0xFF908CAA, 0xFFC8C5DF),
        surfaces(0xFFFAF4ED, 0xFFF2E9E1, 0xFF575279, 0xFF6E6A86, 0xFF716D89, 0xFF5F5A7C),
        "LOVE" to 0xFFEB6F92, "GOLD" to 0xFFF6C177, "ROSE" to 0xFFEBBCBA, "PINE" to 0xFF31748F, "FOAM" to 0xFF9CCFD8, "IRIS" to 0xFFC4A7E7),
    p("SOLARIZED", surfaces(0xFF002B36, 0xFF073642, 0xFFEEE8D5, 0xFF93A1A1, 0xFF8A9A9C, 0xFFC9C6B8),
        surfaces(0xFFFDF6E3, 0xFFEEE8D5, 0xFF073642, 0xFF586E75, 0xFF5F7279, 0xFF2C4A52),
        "YELLOW" to 0xFFB58900, "ORANGE" to 0xFFCB4B16, "RED" to 0xFFDC322F, "MAGENTA" to 0xFFD33682, "VIOLET" to 0xFF6C71C4, "BLUE" to 0xFF268BD2, "CYAN" to 0xFF2AA198, "GREEN" to 0xFF859900),
    p("ONE DARK", surfaces(0xFF282C34, 0xFF21252B, 0xFFD7DAE0, 0xFF9BA2AE, 0xFF8E95A2, 0xFFABB2BF),
        surfaces(0xFFFAFAFA, 0xFFF0F0F1, 0xFF383A42, 0xFF696C77, 0xFF6C6E79, 0xFF4F525D),
        "RED" to 0xFFE06C75, "GREEN" to 0xFF98C379, "YELLOW" to 0xFFE5C07B, "BLUE" to 0xFF61AFEF, "MAGENTA" to 0xFFC678DD, "CYAN" to 0xFF56B6C2),
    p("EVERFOREST", surfaces(0xFF2D353B, 0xFF343F44, 0xFFD3C6AA, 0xFFA3AEA6, 0xFF97A29A, 0xFFC5B9A0),
        surfaces(0xFFFDF6E3, 0xFFF4F0D9, 0xFF4B565C, 0xFF6A767D, 0xFF6F7A80, 0xFF5C6A72),
        "RED" to 0xFFE67E80, "ORANGE" to 0xFFE69875, "YELLOW" to 0xFFDBBC7F, "GREEN" to 0xFFA7C080, "AQUA" to 0xFF83C092, "BLUE" to 0xFF7FBBB3, "PURPLE" to 0xFFD699B6),
)

/**
 * Each palette's signature hue (dark side, light side). Hairlines, frames, grids and the grey text lean towards it,
 * so palettes look like themselves instead of the same grey with a different accent.
 */
private val hues = mapOf(
    "CATPPUCCIN · MOCHA" to (0xFFB4BEFE to 0xFF7287FD), "CATPPUCCIN · MACCHIATO" to (0xFFC6A0F6 to 0xFF8839EF),
    "CATPPUCCIN · FRAPPÉ" to (0xFF8CAAEE to 0xFF1E66F5), "CATPPUCCIN · LATTE" to (0xFFCBA6F7 to 0xFF8839EF),
    "DRACULA" to (0xFFBD93F9 to 0xFF644AC9), "NORD" to (0xFF88C0D0 to 0xFF5E81AC), "GRUVBOX" to (0xFFFABD2F to 0xFFB57614),
    "TOKYO NIGHT" to (0xFF7AA2F7 to 0xFF2E7DE9), "ROSÉ PINE" to (0xFFC4A7E7 to 0xFF907AA9), "SOLARIZED" to (0xFF2AA198 to 0xFF2AA198),
    "ONE DARK" to (0xFF61AFEF to 0xFF4078F2), "EVERFOREST" to (0xFFA7C080 to 0xFF8DA101),
)

private fun Tokens.tinted(hue: Long) = Color(hue).let { h ->
    copy(ink = h, dim = lerp(dim, h, .3f), mute = lerp(mute, h, .3f), soft = lerp(soft, h, .2f))
}

val Palettes = plain.map { p ->
    hues[p.name]?.let { (dark, light) -> p.copy(dark = p.dark?.tinted(dark), light = p.light?.tinted(light)) } ?: p
}

/** The palette holding [accent], or null for a custom color. */
fun paletteOf(accent: Long): Palette? = Palettes.firstOrNull { p -> p.colors.any { it.second == accent } }

private fun themed(s: Settings) = Palettes.firstOrNull { it.name == s.palette && it.dark != null }

/** Surfaces for [s]: the themed palette's dark or light side, else Sentinel dark or light. */
fun tokensFor(s: Settings, light: Boolean): Tokens = themed(s)?.let { if (light) it.light else it.dark } ?: if (light) LightTokens else DarkTokens

/** A themed palette's accent on the current side: its twin when it has one, darkened on light surfaces until it reads. */
fun paletteAccent(s: Settings, light: Boolean): Color? {
    val p = themed(s) ?: return null
    val i = p.colors.indexOfFirst { it.second == s.accent }
    var c = Color(((if (light) p.lightHex else p.darkHex)?.getOrNull(i) ?: s.accent) or 0xFF000000)
    if (light) { val bg = tokensFor(s, true).bg; var step = 0; while (contrast(c, bg) < 3.0 && step++ < 12) c = lerp(c, Color.Black, .12f) }
    return c
}

/** Choosing a color: a themed palette takes over the surfaces, a Sentinel color goes back to black and white. */
fun pick(s: Settings, p: Palette, color: Long) = s.copy(accent = color, palette = if (p.dark == null) "" else p.name)
