package dev.tachyon.sentinel.ui.theme

/** A named set of accent colors, shown as one collapsing list in DISPLAY. */
data class Palette(val name: String, val colors: List<Pair<String, Long>>)

private fun p(name: String, vararg colors: Pair<String, Long>) = Palette(name, colors.toList())

private fun catppuccin(flavor: String, vararg hex: Long) = Palette("CATPPUCCIN · $flavor",
    listOf("ROSEWATER", "FLAMINGO", "PINK", "MAUVE", "RED", "MAROON", "PEACH", "YELLOW", "GREEN", "TEAL", "SKY", "SAPPHIRE", "BLUE", "LAVENDER").zip(hex.toList()))

val Palettes = listOf(
    Palette("SENTINEL", AccentPresets),
    catppuccin("MOCHA", 0xFFF5E0DC, 0xFFF2CDCD, 0xFFF5C2E7, 0xFFCBA6F7, 0xFFF38BA8, 0xFFEBA0AC, 0xFFFAB387, 0xFFF9E2AF, 0xFFA6E3A1, 0xFF94E2D5, 0xFF89DCEB, 0xFF74C7EC, 0xFF89B4FA, 0xFFB4BEFE),
    catppuccin("MACCHIATO", 0xFFF4DBD6, 0xFFF0C6C6, 0xFFF5BDE6, 0xFFC6A0F6, 0xFFED8796, 0xFFEE99A0, 0xFFF5A97F, 0xFFEED49F, 0xFFA6DA95, 0xFF8BD5CA, 0xFF91D7E3, 0xFF7DC4E4, 0xFF8AADF4, 0xFFB7BDF8),
    catppuccin("FRAPPÉ", 0xFFF2D5CF, 0xFFEEBEBE, 0xFFF4B8E4, 0xFFCA9EE6, 0xFFE78284, 0xFFEA999C, 0xFFEF9F76, 0xFFE5C890, 0xFFA6D189, 0xFF81C8BE, 0xFF99D1DB, 0xFF85C1DC, 0xFF8CAAEE, 0xFFBABBF1),
    catppuccin("LATTE", 0xFFDC8A78, 0xFFDD7878, 0xFFEA76CB, 0xFF8839EF, 0xFFD20F39, 0xFFE64553, 0xFFFE640B, 0xFFDF8E1D, 0xFF40A02B, 0xFF179299, 0xFF04A5E5, 0xFF209FB5, 0xFF1E66F5, 0xFF7287FD),
    p("DRACULA", "PURPLE" to 0xFFBD93F9, "PINK" to 0xFFFF79C6, "GREEN" to 0xFF50FA7B, "CYAN" to 0xFF8BE9FD, "ORANGE" to 0xFFFFB86C, "RED" to 0xFFFF5555, "YELLOW" to 0xFFF1FA8C),
    p("NORD", "FROST 1" to 0xFF8FBCBB, "FROST 2" to 0xFF88C0D0, "FROST 3" to 0xFF81A1C1, "FROST 4" to 0xFF5E81AC,
        "RED" to 0xFFBF616A, "ORANGE" to 0xFFD08770, "YELLOW" to 0xFFEBCB8B, "GREEN" to 0xFFA3BE8C, "PURPLE" to 0xFFB48EAD),
    p("GRUVBOX", "RED" to 0xFFFB4934, "GREEN" to 0xFFB8BB26, "YELLOW" to 0xFFFABD2F, "BLUE" to 0xFF83A598, "PURPLE" to 0xFFD3869B, "AQUA" to 0xFF8EC07C, "ORANGE" to 0xFFFE8019),
    p("TOKYO NIGHT", "BLUE" to 0xFF7AA2F7, "MAGENTA" to 0xFFBB9AF7, "CYAN" to 0xFF7DCFFF, "GREEN" to 0xFF9ECE6A, "YELLOW" to 0xFFE0AF68, "RED" to 0xFFF7768E, "ORANGE" to 0xFFFF9E64),
    p("ROSÉ PINE", "LOVE" to 0xFFEB6F92, "GOLD" to 0xFFF6C177, "ROSE" to 0xFFEBBCBA, "PINE" to 0xFF31748F, "FOAM" to 0xFF9CCFD8, "IRIS" to 0xFFC4A7E7),
    p("SOLARIZED", "YELLOW" to 0xFFB58900, "ORANGE" to 0xFFCB4B16, "RED" to 0xFFDC322F, "MAGENTA" to 0xFFD33682, "VIOLET" to 0xFF6C71C4, "BLUE" to 0xFF268BD2, "CYAN" to 0xFF2AA198, "GREEN" to 0xFF859900),
    p("ONE DARK", "RED" to 0xFFE06C75, "GREEN" to 0xFF98C379, "YELLOW" to 0xFFE5C07B, "BLUE" to 0xFF61AFEF, "MAGENTA" to 0xFFC678DD, "CYAN" to 0xFF56B6C2),
    p("EVERFOREST", "RED" to 0xFFE67E80, "ORANGE" to 0xFFE69875, "YELLOW" to 0xFFDBBC7F, "GREEN" to 0xFFA7C080, "AQUA" to 0xFF83C092, "BLUE" to 0xFF7FBBB3, "PURPLE" to 0xFFD699B6),
)

/** The palette holding [accent], or null for a custom color. */
fun paletteOf(accent: Long): Palette? = Palettes.firstOrNull { p -> p.colors.any { it.second == accent } }
