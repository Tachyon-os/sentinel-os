package dev.tachyon.sentinel.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AutoBy
import dev.tachyon.sentinel.data.Backdrop
import dev.tachyon.sentinel.data.DockLabel
import dev.tachyon.sentinel.data.FontId
import dev.tachyon.sentinel.data.Fx
import dev.tachyon.sentinel.data.MAX_FAVS
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Sort
import dev.tachyon.sentinel.data.Theme
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.toggleFav
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.ChronoGroups
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.AccentPresets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.contrast
import dev.tachyon.sentinel.ui.theme.fontFamily
import dev.tachyon.sentinel.ui.theme.parseHex
import kotlinx.coroutines.delay
import java.io.File

private val displayFonts = listOf(FontId.MICHROMA to "MICHROMA", FontId.ORBITRON to "ORBITRON", FontId.CHAKRA to "CHAKRA", FontId.RAJDHANI to "RAJDHANI", FontId.INTER to "INTER", FontId.JET to "JB MONO", FontId.SYSTEM to "SYSTEM")
private val textFonts = listOf(FontId.SHARE to "SHARE MONO", FontId.JET to "JB MONO", FontId.INTER to "INTER", FontId.SYSTEM to "SYSTEM")
private val actions = mapOf(Action.INDEX to "INDEX", Action.SIGNALS to "SIGNALS", Action.LOCK to "LOCK", Action.QUICK to "QUICK CFG", Action.FULL to "FULL CFG", Action.NONE to "NONE")

/** The full SYSTEM CONFIG page, sections 01–13. */
@Composable
fun SystemConfig(
    s: Settings, apps: List<AppEntry>, onUpdate: Update, onClose: () -> Unit,
    onPickFont: () -> Unit = {}, onPickWallpaper: () -> Unit = {}, customFont: File? = null, wallpaperName: String? = null, isHome: Boolean = true, onSetHome: () -> Unit = {},
) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(22.dp, 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to home") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText("SYSTEM CONFIG", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("BUILD 0.1.0 // CHANGES APPLY LIVE")
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.line(.2f)))
        val dockRows = remember(apps, s.labels) { apps.sortedBy { it.label(s) }.chunked(3) }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 22.dp)) {
            item {
                Display(s, onUpdate, onPickFont, customFont)
            }
            item {
                Section("02", "CHRONO", "CLOCK FACE AND TIME FORMAT") { ChronoGroups(s, onUpdate) }
            }
            item {
                Section("03", "ATMOS", "WEATHER ON THE HOME SCREEN") { Caption("AVAILABLE IN v0.2") }
            }
            item {
                Section("04", "HOME", "WHAT THE HOME SCREEN SHOWS · THE SETTINGS BUTTON ALWAYS STAYS") {
                    Pair2({ OptionGroup("HEADER", onOff(s.showHeader) { v -> onUpdate { it.copy(showHeader = v) } }, 2, it) },
                        { OptionGroup("GESTURE HINT", onOff(s.showHint) { v -> onUpdate { it.copy(showHint = v) } }, 2, it) })
                    Pair2({ OptionGroup("READOUTS", onOff(s.showSlots) { v -> onUpdate { it.copy(showSlots = v) } }, 2, it) },
                        { OptionGroup("DOCK LABELS", choices(s.dockLabel, DockLabel.BOTH to "BOTH", DockLabel.ICON to "ICON", DockLabel.NAME to "NAME") { v -> onUpdate { it.copy(dockLabel = v) } }, 3, it) })
                }
            }
            item {
                Section("05", "READOUTS", "THE THREE SLOTS UNDER THE CLOCK") {
                    s.slots.forEachIndexed { i, cur ->
                        OptionGroup("SLOT 0${i + 1}", choices(cur, *Readout.entries.map { it to it.name }.toTypedArray()) { v ->
                            onUpdate { it.copy(slots = it.slots.toMutableList().apply { this[i] = v }) }
                        }, 4)
                    }
                }
            }
            item { SectionHeader("06", "DOCK", "THESE APPS ARE YOUR FAVORITES · UP TO $MAX_FAVS · REORDER IN QUICK CONFIG › DOCK") }
            item { GroupLabel("FAVORITES // ${s.favs.size} OF $MAX_FAVS") }
            // one lazy row of three per item keeps long app lists smooth
            items(dockRows, key = { row -> row.first().key }) { row ->
                OptionGrid(row.map { a -> Opt(a.label(s), a.key in s.favs) { onUpdate { it.toggleFav(a.key) } } }, 3, Modifier.padding(top = 4.dp))
            }
            item { SectionEnd() }
            item {
                Section("07", "GESTURES", "WHAT EACH MOVE ON THE HOME SCREEN DOES") {
                    @Composable fun gesture(label: String, current: Action, options: List<Action>, set: (Settings, Action) -> Settings) =
                        OptionGroup(label, options.map { a -> Opt(actions.getValue(a), current == a) { onUpdate { set(it, a) } } }, 3)
                    gesture("SWIPE UP", s.swipeUp, listOf(Action.INDEX, Action.SIGNALS, Action.NONE)) { st, a -> st.copy(swipeUp = a) }
                    gesture("SWIPE DOWN", s.swipeDown, listOf(Action.SIGNALS, Action.INDEX, Action.NONE)) { st, a -> st.copy(swipeDown = a) }
                    gesture("DOUBLE-TAP", s.doubleTap, listOf(Action.LOCK, Action.QUICK, Action.NONE)) { st, a -> st.copy(doubleTap = a) }
                    gesture("HOLD", s.hold, listOf(Action.QUICK, Action.FULL, Action.NONE)) { st, a -> st.copy(hold = a) }
                }
            }
            item {
                Section("08", "INDEX", "THE APP LIST AND ITS SEARCH") {
                    OptionGroup("SORT", choices(s.sort, Sort.AZ to "A–Z", Sort.ZA to "Z–A", Sort.USAGE to "USAGE", Sort.CUSTOM to "CUSTOM") { v -> onUpdate { it.copy(sort = v) } }, 4)
                    Pair2({ OptionGroup("PACKAGES", onOff(s.showPkg) { v -> onUpdate { it.copy(showPkg = v) } }, 2, it) },
                        { OptionGroup("FOCUS SEARCH", onOff(s.autoFocus) { v -> onUpdate { it.copy(autoFocus = v) } }, 2, it) })
                    OptionGroup("ENTER LAUNCHES 1ST", onOff(s.enterLaunch) { v -> onUpdate { it.copy(enterLaunch = v) } }, 2)
                }
            }
            item {
                Section("09", "HIDDEN UNITS", "HIDE APPS FROM THE HOLD MENU · ${s.hidden.size} HIDDEN · THEY LEAVE THE INDEX AND THE DOCK") {
                    val byKey = apps.associateBy { it.key }
                    val hidden = s.hidden.mapNotNull { byKey[it] }
                    if (hidden.isEmpty()) Caption("NOTHING HIDDEN // HOLD AN APP › HIDE")
                    else OptionGroup("TAP TO UNHIDE", hidden.map { a -> Opt(a.label(s), false) { onUpdate { it.copy(hidden = it.hidden - a.key) } } }, 3)
                    Pair2({ OptionGroup("FOUND BY SEARCH", onOff(s.hiddenSearch) { v -> onUpdate { it.copy(hiddenSearch = v) } }, 2, it) },
                        { OptionGroup("LIST IN INDEX", choices(s.listHidden, true to "DIMMED", false to "NEVER") { v -> onUpdate { it.copy(listHidden = v) } }, 2, it) })
                    if (hidden.isNotEmpty()) OptionGrid(listOf(Opt("UNHIDE ALL", false) { onUpdate { it.copy(hidden = emptyList()) } }), 1)
                }
            }
            item {
                Section("10", "SIGNALS", "NOTIFICATIONS ON HOME AND IN THE INDEX") { Caption("AVAILABLE IN v0.2") }
            }
            item {
                Section("11", "SYSTEM", "HOME APP, LAUNCH FEEL, TAP FEEDBACK AND SYSTEM BARS") {
                    OptionGrid(listOf(Opt(if (isHome) "HOME APP // ACTIVE" else "SET AS HOME APP", !isHome, onClick = onSetHome)), 1)
                    OptionGroup("LAUNCH FX", choices(s.fx, Fx.FULL to "FULL", Fx.FAST to "FAST", Fx.OFF to "OFF") { v -> onUpdate { it.copy(fx = v) } }, 3)
                    Pair2({ OptionGroup("HAPTICS", onOff(s.haptics) { v -> onUpdate { it.copy(haptics = v) } }, 2, it) },
                        { OptionGroup("TAP SOUND", onOff(s.sound) { v -> onUpdate { it.copy(sound = v) } }, 2, it) })
                    Pair2({ OptionGroup("STATUS BAR", choices(s.hideStatusBar, false to "SHOW", true to "HIDE") { v -> onUpdate { it.copy(hideStatusBar = v) } }, 2, it) },
                        { OptionGroup("NAV BAR", choices(s.hideNavBar, false to "SHOW", true to "HIDE") { v -> onUpdate { it.copy(hideNavBar = v) } }, 2, it) })
                    Caption("HIDDEN BARS COME BACK FOR A MOMENT WHEN YOU SWIPE FROM THE EDGE")
                }
            }
            item {
                Section("12", "WALLPAPER", "BUILT-IN PATTERNS OR YOUR OWN IMAGE, PLUS THE GRID ON TOP") {
                    UploadButton(wallpaperName?.let { "REPLACE // ${it.uppercase().take(18)}" } ?: "UPLOAD IMAGE", onPickWallpaper)
                    OptionGroup("SOURCE", choices(s.wallpaper, *Wallpaper.entries.filter { it != Wallpaper.CUSTOM || wallpaperName != null }.map { it to it.name }.toTypedArray()) { v -> onUpdate { it.copy(wallpaper = v) } }, 4)
                    Pair2({ OptionGroup("DIM", choices(s.wpDim, 0f to "0%", .4f to "40%", .7f to "70%") { v -> onUpdate { it.copy(wpDim = v) } }, 3, it) },
                        { OptionGroup("BLUR", choices(s.wpBlur, 0 to "OFF", 4 to "SOFT", 12 to "HEAVY") { v -> onUpdate { it.copy(wpBlur = v) } }, 3, it) })
                    OptionGroup("BACKDROP · OVER THE WALLPAPER", choices(s.backdrop, Backdrop.DOTS to "DOTS", Backdrop.LINES to "LINES", Backdrop.OFF to "OFF") { v -> onUpdate { it.copy(backdrop = v) } }, 3)
                }
            }
            item {
                Section("13", "IDENTITY", "THE NAME IN THE TOP LEFT, AND A CLEAN SLATE") {
                    Field("UNIT ID · SHOWN TOP LEFT", s.unitId, "unitField") { v -> onUpdate { it.copy(unitId = v.uppercase().take(14)) } }
                    val accent = LocalAccent.current
                    var armed by remember { mutableStateOf(false) }
                    LaunchedEffect(armed) { if (armed) { delay(3000); armed = false } }
                    HudButton({ if (armed) onUpdate { Settings() } else armed = true }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, accent)) {
                        HudText(if (armed) "TAP AGAIN TO RESET EVERYTHING" else "RESET ALL TO DEFAULTS", size = 10.sp, color = accent, spacing = 0.25.em)
                    }
                }
            }
        }
    }
}

@Composable
private fun Display(s: Settings, onUpdate: Update, onPickFont: () -> Unit, customFont: File?) =
    Section("01", "DISPLAY", "THEME, COLOR AND TYPE OF THE WHOLE HUD") {
        OptionGroup("THEME", choices(s.theme, Theme.DARK to "DARK", Theme.LIGHT to "LIGHT", Theme.AUTO to "AUTO") { v -> onUpdate { it.copy(theme = v) } }, 3)
        if (s.theme == Theme.AUTO) OptionGroup("AUTO FOLLOWS", choices(s.autoBy, AutoBy.SYSTEM to "SYSTEM", AutoBy.SCHEDULE to "LIGHT 07–19") { v -> onUpdate { it.copy(autoBy = v) } }, 2)
        val presets = AccentPresets.map { (name, c) -> Opt(name, s.accent == c, Color(c)) { onUpdate { it.copy(accent = c) } } }
        val custom = if (AccentPresets.none { it.second == s.accent }) listOf(Opt("CUSTOM", true, Color(s.accent)) {}) else emptyList()
        OptionGroup("ACCENT", presets + custom, 3)
        CustomAccent(s, onUpdate)
        val withCustom = { list: List<Pair<FontId, String>> -> if (customFont != null) list + (FontId.CUSTOM to "CUSTOM") else list }
        OptionGroup("DISPLAY TYPEFACE", withCustom(displayFonts).map { (id, n) -> Opt(n, s.font == id, font = fontFamily(id, customFont)) { onUpdate { it.copy(font = id) } } }, 3)
        OptionGroup("TEXT TYPEFACE", withCustom(textFonts).map { (id, n) -> Opt(n, s.body == id, font = fontFamily(id, customFont)) { onUpdate { it.copy(body = id) } } }, 3)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GroupLabel("CUSTOM FONT · TTF OTF WOFF")
            UploadButton(if (customFont != null) "REPLACE FONT FILE" else "UPLOAD FONT FILE", onPickFont)
        }
        OptionGroup("MOTION", onOff(s.motion) { v -> onUpdate { it.copy(motion = v) } }, 2)
    }

@Composable
private fun CustomAccent(s: Settings, onUpdate: Update) {
    val t = LocalTokens.current
    var draft by remember(s.accent) { mutableStateOf("#%06X".format(s.accent and 0xFFFFFF)) }
    var invalid by remember { mutableStateOf(false) }
    val low = contrast(LocalAccent.current, t.bg) < 3.0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupLabel("CUSTOM ACCENT")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.size(44.dp).border(1.dp, t.line(.3f)), Alignment.Center) { Box(Modifier.size(20.dp).background(LocalAccent.current)) }
            Field("HEX CODE", draft, "hexField", Modifier.weight(1f)) { draft = it.uppercase().take(7); invalid = false }
            OptionButton(Opt("APPLY", true) {
                val c = parseHex(draft)
                if (c == null) invalid = true else onUpdate { it.copy(accent = c) }
            }, Modifier.width(84.dp))
        }
        when {
            invalid -> Caption("INVALID // USE #RRGGBB")
            low -> Caption("LOW CONTRAST ON THIS THEME // HARD TO READ")
        }
    }
}

@Composable
private fun Field(label: String, value: String, tag: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val t = LocalTokens.current
    // typing edits local text right away; the saved value only replaces it when it changes from elsewhere (e.g. reset)
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (!value.equals(text, ignoreCase = true)) text = value }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Caption(label)
        BasicTextField(text, { text = it; onChange(it) }, Modifier.fillMaxWidth().height(32.dp).testTag(tag), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 15.sp, letterSpacing = 0.15.em, fontFamily = LocalTextFont.current),
            cursorBrush = SolidColor(t.fg), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters),
            decorationBox = { f -> Box(Modifier.fillMaxSize(), Alignment.CenterStart) { f(); Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(t.line(.35f))) } })
    }
}

@Composable
private fun UploadButton(text: String, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.35f))) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LineIcon(Icons.UPLOAD, size = 14.dp); HudText(text, size = 10.sp, spacing = 0.2.em)
        }
    }
}
