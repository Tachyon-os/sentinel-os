package dev.tachyon.sentinel.ui.index
import dev.tachyon.sentinel.ui.inkSurface
import dev.tachyon.sentinel.ui.home.notchEdge
import dev.tachyon.sentinel.ui.isWide
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import dev.tachyon.sentinel.data.SheetColor
import dev.tachyon.sentinel.data.NameSize
import dev.tachyon.sentinel.data.written
import dev.tachyon.sentinel.data.DeckLine
import androidx.compose.foundation.lazy.itemsIndexed
import dev.tachyon.sentinel.data.Unused
import dev.tachyon.sentinel.data.UseRange
import dev.tachyon.sentinel.ui.Caption
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import dev.tachyon.sentinel.data.letterIndex
import dev.tachyon.sentinel.ui.sheetColor
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.PaddingValues
import dev.tachyon.sentinel.ui.theme.motion
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animateDpAsState
import kotlin.math.roundToInt
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.mutableStateMapOf
import dev.tachyon.sentinel.ui.theme.fill2
import androidx.compose.ui.graphics.compositeOver
import dev.tachyon.sentinel.ui.OnBlock
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import dev.tachyon.sentinel.data.AlphaMode
import androidx.compose.foundation.lazy.rememberLazyListState
import dev.tachyon.sentinel.ui.softEdge
import dev.tachyon.sentinel.data.hueOf
import dev.tachyon.sentinel.data.IconHue
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import android.graphics.Bitmap
import dev.tachyon.sentinel.ui.softBorder

import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AUTO_LAUNCH_DELAY_MS
import dev.tachyon.sentinel.data.AppCategory
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.IndexStyle
import dev.tachyon.sentinel.data.MAX_DOCK
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.autoLaunchTarget
import dev.tachyon.sentinel.data.dockKeys
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.letterOf
import dev.tachyon.sentinel.data.lettersOf
import dev.tachyon.sentinel.data.mostUsed
import dev.tachyon.sentinel.data.toggleDock
import dev.tachyon.sentinel.data.type
import dev.tachyon.sentinel.data.visibleApps
import dev.tachyon.sentinel.ui.Badge
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.ui.home.SoftLabel
import dev.tachyon.sentinel.ui.home.deckGround
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** What every INDEX style of APPEARANCE (07) works from: the apps the search leaves, the search itself, and what a tap or a hold does. */
class IndexKit(
    val apps: List<AppEntry>, val list: List<AppEntry>, val s: Settings, val uses: Map<String, Int>, val alerts: Map<String, Int>,
    val icon: (String) -> ImageBitmap?, val query: String, val onQuery: (String) -> Unit, val launch: (String) -> Unit, val hold: (String) -> Unit,
    val close: () -> Unit, val settings: () -> Unit, val update: ((Settings) -> Settings) -> Unit, val focus: FocusRequester,
    /** Sideways: grids get about 7/4 as many columns. */
    val wide: Boolean = false,
    /** A tablet upright: grids get a column more for every four. */
    val tablet: Boolean = false,
)

/**
 * The INDEX in one of the APPEARANCE styles. Each keeps search (on top, or at the bottom with its filters when SEARCH AT THE BOTTOM is on),
 * a hold for an app's menu, and SYSTEM CONFIG one tap away. [preview] is APPEARANCE's thumbnail: nothing takes focus.
 */
@Composable
fun StyledIndex(
    style: IndexStyle, apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, icon: (String) -> ImageBitmap?, onLaunch: (String) -> Unit,
    onHold: (String) -> Unit, onUpdate: ((Settings) -> Settings) -> Unit, onClose: () -> Unit, alerts: Map<String, Int>, onSettings: () -> Unit, preview: Boolean,
) {
    val t = LocalTokens.current
    var query by rememberSaveable { mutableStateOf("") }
    var armed by remember { mutableStateOf(false) }
    val list = remember(apps, s, query, uses) { visibleApps(apps, s, query, unlocked = true, uses) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (s.autoFocus && !preview) focus.requestFocus() }
    val keyboard = LocalSoftwareKeyboardController.current; val focusManager = LocalFocusManager.current
    fun dismiss() { keyboard?.hide(); focusManager.clearFocus() }
    val launch = { key: String -> armed = false; dismiss(); onLaunch(key) }
    // AUTO LAUNCH: a typed name only one app matches opens it, after a short pause unless WAIT is off
    LaunchedEffect(armed, s.autoLaunch, query, list) {
        if (!armed || !s.autoLaunch) return@LaunchedEffect
        val target = autoLaunchTarget(list, s, query) ?: return@LaunchedEffect
        if (s.autoLaunchWait) delay(AUTO_LAUNCH_DELAY_MS)
        armed = false; launch(target.key)
    }
    val kit = IndexKit(apps, list, s, uses, alerts, icon, query, { query = it; armed = true }, launch, { dismiss(); onHold(it) }, onClose, onSettings, onUpdate, focus,
        isWide(), dev.tachyon.sentinel.ui.isTablet())
    Box(Modifier.fillMaxSize().background(t.bg.copy(alpha = .95f)).testTag("index_${style.name}")) {
        when (style) {
            IndexStyle.CLASSIC -> ClassicIndex(kit)
            IndexStyle.SIGNAL -> SignalIndex(kit)
            IndexStyle.DECK -> DeckIndex(kit)
            IndexStyle.COLUMNS -> ColumnsIndex(kit)
            IndexStyle.BRIEF -> BriefIndex(kit)
            IndexStyle.BANDS -> BandsIndex(kit)
            IndexStyle.SPLIT -> SplitIndex(kit)
            IndexStyle.SENTINEL -> Unit
        }
    }
}

// ---------- the parts the styles share

/** A slide sideways over the list steps through [pages]: to the left for the next, to the right for the one before; it stops at the ends. */
internal fun <T> Modifier.swipePages(pages: List<T>, at: T, pick: (T) -> Unit): Modifier = if (pages.size < 2) this else pointerInput(pages, at) {
    var dx = 0f
    detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
        val step = when { dx < -64.dp.toPx() -> 1; dx > 64.dp.toPx() -> -1; else -> 0 }
        // ALL is a null page, so go by place, not by getOrNull
        val to = pages.indexOf(at) + step
        if (step != 0 && to in pages.indices) pick(pages[to])
    }) { change, amount -> dx += amount; change.consume() }
}

/** The search field: [deco] is its look, [lead] what sits before the text, [trail] what after it. GO opens the first match. */
@Composable
private fun IndexKit.Field(
    placeholder: String, modifier: Modifier = Modifier, deco: Modifier = Modifier.softPanel(16.dp), height: Dp = 46.dp,
    lead: @Composable () -> Unit = { LineIcon(Lucide.SEARCH, size = 15.dp, color = LocalTokens.current.dim, stroke = 2f) },
    trail: @Composable RowScope.() -> Unit = {},
) {
    val t = LocalTokens.current
    BasicTextField(
        query, onQuery, modifier.fillMaxWidth().height(height).focusRequester(focus).testTag("query"), singleLine = true,
        textStyle = TextStyle(color = t.fg, fontSize = 11.sp, letterSpacing = 0.14.em, fontFamily = LocalTextFont.current),
        cursorBrush = SolidColor(t.fg),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { if (s.enterLaunch) list.firstOrNull()?.let { launch(it.key) } }),
        decorationBox = { field ->
            Row(Modifier.fillMaxSize().then(deco).padding(start = 14.dp, end = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                lead()
                Box(Modifier.weight(1f), Alignment.CenterStart) {
                    if (query.isEmpty()) HudText(placeholder, size = 11.sp, color = t.dim, spacing = 0.14.em)
                    field()
                }
                trail()
            }
        },
    )
}

/** The 1.3 HUD line on top of each style. */
@Composable
private fun IndexHud(s: Settings) {
    val t = LocalTokens.current
    if (!s.showHeader) return
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        HudText("UNIT //", size = 7.5.sp, color = t.dim, spacing = 0.22.em, raw = true)
        HudText(s.unitId, size = 7.5.sp, spacing = 0.22.em, raw = true)
        HudText("SEC_INDEX", size = 7.5.sp, color = t.dim, spacing = 0.22.em, raw = true)
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(6.dp).background(fill2()))
        HudText(s.statusWord, size = 7.5.sp, color = t.dim, spacing = 0.22.em)
    }
}

/** A title with the hatch, a short count, and SYSTEM CONFIG and close at its right. */
@Composable
private fun IndexKit.Title(text: String, sub: String, rawSub: Boolean = false) = SoftTitle(text, Modifier.padding(top = 10.dp, bottom = 12.dp)) {
    HudText(sub, size = 7.5.sp, color = LocalTokens.current.dim, spacing = 0.16.em, raw = rawSub)
    SoftSquare(Icons.GEAR, "System settings", settings, Modifier.testTag("indexSettings"))
    SoftSquare(Icons.CLOSE, "Close the INDEX", close)
}

/**
 * A style's page: the HUD line and its [title], then the list, with the search and the [filters] under the title, or together
 * at the bottom, in thumb reach and right above the keyboard, when SEARCH AT THE BOTTOM is on.
 */
@Composable
private fun IndexKit.Page(title: @Composable ColumnScope.() -> Unit, field: @Composable () -> Unit, filters: (@Composable () -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 10.dp)) {
        // the filters slide away with the finger as the list scrolls and come back on the way up, as on SENTINEL's INDEX
        val fold = remember { FilterFold() }
        IndexHud(s)
        title()
        if (!s.searchBottom) Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { field(); filters?.let { Box(Modifier.foldAway(fold)) { it() } } }
        // with the bar at the bottom the list fades out above it instead of being cut through its icons
        Column(Modifier.weight(1f).fillMaxWidth().nestedScroll(fold).fadeEdges(bottom = if (s.searchBottom) 24.dp else 0.dp)) { body() }
        if (s.searchBottom) Column(Modifier.imePadding().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { filters?.let { Box(Modifier.foldAway(fold)) { it() } }; field() }
    }

/** An app as its icon with the name under it, or the icon alone with ICONS ONLY; [tile] puts a soft square behind it, [lines] lets a long name wrap. */
@Composable
private fun IndexKit.Cell(a: AppEntry, size: Dp, modifier: Modifier = Modifier, label: Float = 8.5f, tile: Boolean = false, lines: Int = 1) {
    val t = LocalTokens.current
    HudButton({ launch(a.key) }, modifier.then(if (tile) Modifier.padding(3.dp).softPanel(16.dp) else Modifier), label = a.label(s), onLongClick = { hold(a.key) }) {
        Column(Modifier.padding(vertical = if (tile) 8.dp else 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (s.idx.gridIcons || s.iconsOnly) Box {
                AppIcon(a.key, s, icon, size)
                alerts[a.key]?.let { Badge(it, Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp)) }
            }
            // a little room either side, so two long names never run into each other
            // a name too long for one line slides along instead of being cut with "…"
            if (!s.iconsOnly) HudText(a.label(s), Modifier.padding(horizontal = 4.dp), size = label.sp, color = t.fg, spacing = 0.1.em, style = TextStyle(textAlign = TextAlign.Center), maxLines = lines, raw = true, scroll = lines == 1)
        }
    }
}

/** An app as one rounded row: icon, name, waiting signals, and [end]. */
@Composable
private fun IndexKit.Line(a: AppEntry, size: Dp = s.indexIconSize.dp.dp, lead: String? = null, end: @Composable RowScope.() -> Unit = {}) {
    HudButton({ launch(a.key) }, Modifier.fillMaxWidth().height(size + 14.dp), label = a.label(s), onLongClick = { hold(a.key) }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            if (lead != null) HudText(lead, Modifier.width(18.dp), size = 9.sp, color = LocalTokens.current.dim, display = true, raw = true)
            if (s.idx.gridIcons) AppIcon(a.key, s, icon, size)
            HudText(a.label(s), Modifier.weight(1f), size = 10.sp, spacing = 0.16.em, raw = true, scroll = false)
            alerts[a.key]?.let { Badge(it) }
            end()
        }
    }
}

/** Apps [columns] across in rows, for a lazy list. */
private fun androidx.compose.foundation.lazy.LazyListScope.grid(kit: IndexKit, apps: List<AppEntry>, cols: Int, size: Dp, label: Float = 8.5f, tag: String = "all", tile: Boolean = false, lines: Int = 1) =
    across(cols, kit.wide, kit.tablet).let { columns -> items(apps.chunked(columns), key = { row -> "$tag:${row.first().key}" }) { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            row.forEach { with(kit) { Cell(it, size, Modifier.weight(1f), label, tile, lines) } }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    } }

@Composable
private fun NoMatch(kit: IndexKit) = HudText(if (kit.query.isBlank()) "NO UNITS HERE" else "NO MATCH // REFINE QUERY", Modifier.padding(vertical = 24.dp), size = 8.sp, color = LocalAccent.current, spacing = 0.2.em)

// ---------- CLASSIC: NEW UNITS, then every app four across

@Composable
private fun ClassicIndex(kit: IndexKit) {
    val ctx = LocalContext.current
    // apps installed in the last week that aren't in the dock yet
    val fresh by produceState(emptyList<AppEntry>(), kit.apps, kit.s.dock) {
        val week = System.currentTimeMillis() - 7L * 24 * 3_600_000
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            kit.apps.filter { a -> a.key !in kit.s.dockKeys && a.key !in kit.s.hidden && a.key !in kit.s.privateApps &&
                runCatching { ctx.packageManager.getPackageInfo(a.pkg, 0).firstInstallTime > week }.getOrDefault(false) }.take(3)
        }
    }
    kit.Page({ kit.Title("UNITS", "${kit.list.size} APPS") }, { kit.Field("SEARCH") }) {
        LazyColumn(Modifier.fillMaxSize()) {
            val k = kit.s.idx
            if (k.newUnits && kit.query.isBlank() && fresh.isNotEmpty()) item(key = "new") { NewUnits(kit, fresh) }
            // fewer columns, bigger icons; more columns, smaller ones
            val size = (kit.s.indexIconSize.dp * 4 / k.classicCols).coerceIn(32, 72).dp
            if (k.byKind) kit.list.groupBy { it.type(kit.s) }.toSortedMap(compareBy { it.ordinal }).forEach { (kind, apps) ->
                item(key = "kind_${kind.name}") { Caption(kind.title, Modifier.padding(top = 10.dp, bottom = 6.dp)) }
                grid(kit, apps, k.classicCols, size, tag = kind.name, tile = k.tiles, lines = if (k.twoLines) 2 else 1)
            }
            else grid(kit, kit.list, k.classicCols, size, tile = k.tiles, lines = if (k.twoLines) 2 else 1)
            if (kit.list.isEmpty()) item { NoMatch(kit) }
        }
    }
}

@Composable
private fun NewUnits(kit: IndexKit, fresh: List<AppEntry>) {
    val t = LocalTokens.current; val full = kit.s.dockKeys.size >= MAX_DOCK
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).softPanel(22.dp).padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp).testTag("newUnits")) {
        SoftLabel("NEW UNITS", Modifier.padding(bottom = 4.dp))
        fresh.forEach { a ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                AppIcon(a.key, kit.s, kit.icon, kit.s.indexIconSize.dp.dp)
                HudText(a.label(kit.s), Modifier.weight(1f), size = 10.sp, spacing = 0.16.em, raw = true, scroll = false)
                HudButton({ kit.update { it.toggleDock(a.key) } }, Modifier.height(30.dp).clip(RoundedCornerShape(11.dp)).background(if (full) t.line(.08f) else t.fg), label = "Add ${a.label(kit.s)} to the dock") {
                    HudText(if (full) "DOCK FULL" else "ADD TO DOCK", Modifier.padding(horizontal = 11.dp), size = 7.5.sp, color = if (full) t.dim else t.bg, spacing = 0.16.em)
                }
            }
        }
    }
}

// ---------- SIGNAL: a letter wheel, then the apps by how much you open them

@Composable
private fun SignalIndex(kit: IndexKit) {
    val t = LocalTokens.current; val k = kit.s.idx
    var letter by rememberSaveable { mutableStateOf<Char?>(null) }
    var unfolded by rememberSaveable { mutableStateOf(false) }
    val shown = remember(kit.list, letter, kit.uses) { kit.list.filter { letter == null || letterOf(it.label(kit.s)) == letter }.sortedByDescending { kit.uses[it.key] ?: 0 } }
    // apps not opened in the range: listed, folded behind one line, or left out; a search always shows them
    val (used, unused) = shown.partition { (kit.uses[it.key] ?: 0) > 0 || kit.query.isNotBlank() }
    val top = (kit.uses.values.maxOrNull() ?: 0).coerceAtLeast(1)
    val range = when (k.useRange) { UseRange.TODAY -> "TODAY"; UseRange.WEEK -> "THIS WEEK"; UseRange.ALL -> "" }
    kit.Page({
        kit.Title("INDEX", listOf("BY USE", range).filter { it.isNotEmpty() }.joinToString(" · "))
        if (k.letterWheel) LetterWheel(kit, letter, shown.size) { letter = if (letter == it) null else it }
        Spacer(Modifier.height(10.dp))
    }, { kit.Field("SEARCH") }) {
        val rows = if (k.unused == Unused.SHOW || unfolded && k.unused == Unused.FOLD) shown.let { used + unused } else used
        LazyColumn(Modifier.fillMaxSize()) {
            if (kit.s.iconsOnly) grid(kit, rows, IconsPerRow, kit.s.indexIconSize.dp.dp)
            else itemsIndexed(rows, key = { _, a -> a.key }) { i, a ->
                kit.Line(a, lead = if (k.rankNumbers && (kit.uses[a.key] ?: 0) > 0) "${i + 1}".padStart(2, '0') else null) {
                    if (k.useBars) Column(Modifier.width(64.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        HudText("${kit.uses[a.key] ?: 0}×", size = 7.5.sp, color = t.dim, spacing = 0.1.em, raw = true)
                        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(t.line(.1f))) {
                            Box(Modifier.fillMaxWidth(((kit.uses[a.key] ?: 0).toFloat() / top).coerceAtLeast(.04f)).fillMaxHeight().background(fill2()))
                        }
                    }
                }
            }
            if (k.unused == Unused.FOLD && unused.isNotEmpty() && !unfolded) item(key = "unused") {
                HudButton({ unfolded = true }, Modifier.fillMaxWidth().padding(top = 8.dp).softPanel(16.dp).testTag("unusedFold"), label = "Show the apps you didn't open") {
                    HudText("${unused.size} NOT OPENED${if (range.isEmpty()) "" else " $range"} · TAP TO SEE", Modifier.padding(14.dp), size = 8.sp, color = t.dim, spacing = 0.18.em)
                }
            }
            if (shown.isEmpty()) item { NoMatch(kit) }
        }
    }
}

/** The alphabet round a soft card: drag to spin it, tap a letter for only its apps, tap it again for all. */
@Composable
private fun LetterWheel(kit: IndexKit, letter: Char?, count: Int, onPick: (Char) -> Unit) {
    val t = LocalTokens.current; val accent = fill2()
    val has = remember(kit.list) { lettersOf(kit.list, kit.s).toSet() }
    var spin by remember { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxWidth().softPanel(24.dp).padding(vertical = 8.dp), Alignment.Center) {
        Box(Modifier.size(220.dp).pointerInput(Unit) {
            detectDragGestures { c, _ ->
                val mid = Offset(size.width / 2f, size.height / 2f)
                val a0 = atan2(c.previousPosition.y - mid.y, c.previousPosition.x - mid.x); val a1 = atan2(c.position.y - mid.y, c.position.x - mid.x)
                c.consume(); spin += Math.toDegrees((a1 - a0).toDouble()).toFloat()
            }
        }.testTag("letterWheel"), Alignment.Center) {
            ('A'..'Z').forEachIndexed { i, c ->
                val a = Math.toRadians((i * 360.0 / 26) + spin); val on = c == letter; val live = c in has
                Box(Modifier.offset((sin(a) * 93).dp, (-cos(a) * 93).dp).size(28.dp).clip(RoundedCornerShape(9.dp)).background(if (on) accent else t.bg.copy(alpha = 0f))
                    .then(if (live) Modifier.clickable { onPick(c) } else Modifier), Alignment.Center) {
                    HudText("$c", size = 11.sp, color = if (on) onColor(accent) else if (live) t.fg else t.line(.22f), display = true, spacing = 0.em, raw = true)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText(letter?.toString() ?: "A–Z", size = 40.sp, display = true, spacing = 0.em, raw = true)
                HudText("$count UNITS", size = 7.5.sp, color = t.dim, spacing = 0.16.em)
            }
        }
    }
}

// ---------- DECK: a dark header card on the lighter ground, its round button and search pill at the bottom

@Composable
private fun DeckIndex(kit: IndexKit) {
    val t = LocalTokens.current
    var most by rememberSaveable { mutableStateOf(false) }
    var hue by rememberSaveable { mutableStateOf<IconHue?>(null) }
    val hues = rememberHues(kit)
    val counts = remember(hues, kit.list) { kit.list.groupingBy { hues[it.key] ?: IconHue.MONO }.eachCount() }
    val k = kit.s.idx
    val pinned = remember(kit.apps, kit.s, kit.uses) { (kit.s.favs.mapNotNull { k -> kit.apps.firstOrNull { it.key == k } } + mostUsed(kit.apps, kit.s, kit.uses, k.pins)).distinctBy { it.key }.take(k.pins) }
    val shown = remember(kit.list, most, kit.uses, pinned, kit.query, hue, hues) {
        // a color picked shows every app of that color, the pinned ones too
        val rest = if (kit.query.isBlank() && hue == null) kit.list.filter { a -> pinned.none { it.key == a.key } } else kit.list.filter { hue == null || hues[it.key] == hue }
        if (most) rest.sortedByDescending { kit.uses[it.key] ?: 0 } else rest
    }
    val topApp = remember(kit.apps, kit.uses) { mostUsed(kit.apps, kit.s, kit.uses, 1).firstOrNull() }
    Column(Modifier.fillMaxSize().background(if (k.softGround) deckGround() else t.bg)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(t.bg).softBorder(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                SoftSquare(Icons.LEFT, "Back", kit.close)
                HudText("UNIT // ${kit.s.unitId} · SEC_INDEX", Modifier.weight(1f), size = 9.sp, color = t.dim, spacing = 0.16.em, raw = true)
                SoftSquare(Icons.GEAR, "System settings", kit.settings, Modifier.testTag("indexSettings"))
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    HudText("INDEX", size = 38.sp, display = true, spacing = 0.em)
                    HudText(listOfNotNull("${kit.list.size} UNITS", if (most) "MOST USED FIRST" else "A–Z", hue?.name).joinToString(" · "), size = 9.sp, color = t.dim, spacing = 0.16.em)
                }
                topApp?.takeIf { k.deckLine == DeckLine.MOST_USED }?.let { a ->
                    Column(Modifier.softPanel(16.dp).padding(horizontal = 12.dp, vertical = 9.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudText("MOST USED", size = 8.5.sp, color = t.dim, spacing = 0.16.em)
                        HudText("${a.label(kit.s)} · ${kit.uses[a.key] ?: 0}×", size = 10.sp, spacing = 0.14.em, raw = true)
                    }
                }
            }
        }
        // the grid fades out above the bar instead of being cut through its icons
        val fold = remember { FilterFold() }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().nestedScroll(fold).swipePages(if (k.colorFilter) listOf<IconHue?>(null) + IconHue.entries.filter { (counts[it] ?: 0) > 0 } else emptyList(), hue) { hue = it }.fadeEdges(bottom = 28.dp).padding(horizontal = 14.dp)) {
            if (kit.query.isBlank() && hue == null && pinned.isNotEmpty()) item(key = "pinned") {
                Column {
                    SoftLabel("PINNED", Modifier.padding(top = 14.dp, bottom = 8.dp))
                    // pinned cards three to a row
                    pinned.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
                            row.forEach { a -> Box(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(t.bg).softBorder(RoundedCornerShape(20.dp)).padding(vertical = 8.dp), Alignment.Center) { kit.Cell(a, kit.s.indexIconSize.dp.dp, label = 9f) } }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    SoftLabel("ALL UNITS", Modifier.padding(top = 14.dp, bottom = 8.dp))
                }
            }
            else item(key = "gap") { Spacer(Modifier.height(14.dp)) }
            grid(kit, shown, k.deckCols, if (k.deckCols > 5) (kit.s.indexIconSize.dp * 5 / 6).dp else kit.s.indexIconSize.dp.dp, 8f)
            if (shown.isEmpty()) item { NoMatch(kit) }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // the order and the colors on one line; it scrolls sideways when the colors run past the edge, fading at the edge it can still go to
            val sideways = rememberScrollState()
            Row(Modifier.fillMaxWidth().foldAway(fold).sidewaysFade(sideways)
                .horizontalScroll(sideways), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                listOf("A–Z" to false, "MOST" to true).forEach { (word, pick) ->
                    val on = most == pick
                    HudButton({ most = pick }, Modifier.height(30.dp).clip(RoundedCornerShape(11.dp)).background(if (on) picked() else t.bg), label = word) {
                        HudText(word, Modifier.padding(horizontal = 12.dp), size = 9.5.sp, color = if (on) onPicked() else t.fg, spacing = 0.16.em)
                    }
                }
                if (k.colorFilter && counts.isNotEmpty()) Box(Modifier.padding(horizontal = 2.dp).size(1.dp, 18.dp).background(softEdge()))
                if (k.colorFilter) IconHue.entries.filter { (counts[it] ?: 0) > 0 }.forEach { h -> Swatch(h, counts[h] ?: 0, hue == h) { hue = if (hue == h) null else h } }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                HudButton(kit.close, Modifier.size(54.dp).clip(CircleShape).background(t.fg), label = "Home") { LineIcon(Lucide.GRID, size = 20.dp, color = t.bg, stroke = 2f) }
                kit.Field("SEARCH", Modifier.weight(1f), deco = Modifier.clip(RoundedCornerShape(27.dp)).background(t.bg).softBorder(RoundedCornerShape(27.dp)), height = 54.dp)
            }
        }
    }
}

/** A color in the filter: its dot, ringed in the accent while it's on; tap again to show every color. */
@Composable
internal fun Swatch(h: IconHue, count: Int, on: Boolean, onClick: () -> Unit) {
    val ring = if (on) LocalAccent.current else Color.Transparent
    HudButton(onClick, Modifier.size(30.dp).border(2.dp, ring, CircleShape).padding(5.dp).clip(CircleShape).background(Color(h.swatch)).testTag("hue_${h.name}"), label = "${h.name} · $count") {}
}

/** Each app's [IconHue], worked out from its icon off the main thread, again as more icons load. */
@Composable
private fun rememberHues(kit: IndexKit) = rememberHues(kit.apps, kit.icon)

@Composable
internal fun rememberHues(apps: List<AppEntry>, icon: (String) -> ImageBitmap?): Map<String, IconHue> {
    val loaded = apps.count { icon(it.key) != null }
    return produceState(emptyMap(), apps, loaded) {
        value = withContext(Dispatchers.Default) { apps.associate { a -> a.key to (icon(a.key)?.let(::iconHue) ?: IconHue.MONO) } }
    }.value
}

/** The color filter as its own row: a dot per color the apps have, tap one to show only it, again for all. */
@Composable
internal fun HueRow(counts: Map<IconHue, Int>, hue: IconHue?, modifier: Modifier = Modifier, pick: (IconHue?) -> Unit) {
    if (counts.size < 2) return
    val sideways = rememberScrollState()
    Row(modifier.fillMaxWidth().sidewaysFade(sideways).horizontalScroll(sideways),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        IconHue.entries.filter { (counts[it] ?: 0) > 0 }.forEach { h -> Swatch(h, counts[h] ?: 0, hue == h) { pick(if (hue == h) null else h) } }
    }
}

// a small copy is plenty to tell the main color, and fast
internal fun iconHue(img: ImageBitmap): IconHue = runCatching {
    val bmp = img.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
    val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
    hueOf(IntArray(24 * 24).also { small.getPixels(it, 0, 24, 0, 0, 24, 24) })
}.getOrDefault(IconHue.MONO)

// ---------- COLUMNS: POSTER's index, the names in two columns

@Composable
private fun ColumnsIndex(kit: IndexKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    // a letter heads each run of apps, two columns under it; a run never shares a row with the next letter's
    val groups = remember(kit.list, kit.s.labels) { kit.list.groupBy { letterOf(it.label(kit.s)) } }
    // where each letter's header sits in the list, for the A–Z strip: a header, then its rows of two
    val k = kit.s.idx
    // apps per row: two columns, one, or a row of icons with ICONS ONLY
    val perRow = across(if (kit.s.iconsOnly) IconsPerRow else if (k.twoColumns) 2 else 1, kit.wide, kit.tablet)
    val letters = remember(groups, perRow, k.letters) { var at = 0; groups.mapValues { (_, apps) -> at.also { at += (if (k.letters) 1 else 0) + (apps.size + perRow - 1) / perRow } } }
    val nameSize = when (k.columnsSize) { NameSize.S -> 9.sp; NameSize.M -> 10.5.sp; NameSize.L -> 13.sp }
    val listState = rememberLazyListState()
    kit.Page({
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            HudText("UNITS", Modifier.weight(1f), size = 52.sp, display = true, spacing = (-0.03).em)
            SoftSquare(Icons.GEAR, "System settings", kit.settings, Modifier.testTag("indexSettings"))
            SoftSquare(Icons.CLOSE, "Close the INDEX", kit.close)
        }
        Hatch(Modifier.padding(top = 8.dp, bottom = 10.dp).width(60.dp))
    }, {
        val line = t.fg
        kit.Field("SEARCH", deco = Modifier.drawBehind { drawRect(line, Offset(0f, size.height - 1.5.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 1.5.dp.toPx())) },
            trail = { HudText("${kit.list.size}", size = 7.5.sp, color = t.dim, spacing = 0.1.em, raw = true) })
    }) {
        Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(end = if (kit.s.alphabet != AlphaMode.OFF) stripRoom() else 0.dp), listState) {
            groups.forEach { (letter, apps) ->
                if (k.letters) item(key = "letter_$letter") {
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        HudText("$letter", size = 14.sp, color = if (k.accentLetters) accent else t.fg, display = true, spacing = 0.em, raw = true)
                        Box(Modifier.weight(1f).height(1.dp).background(t.line(.1f)))
                    }
                }
                if (kit.s.iconsOnly) grid(kit, apps, IconsPerRow, kit.s.indexIconSize.dp.dp, tag = "$letter")
                else items(apps.chunked(perRow), key = { it.first().key }) { pair ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                        pair.forEach { a ->
                            HudButton({ kit.launch(a.key) }, Modifier.weight(1f).height(56.dp), label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
                                    if (k.columnsIcons) Box { AppIcon(a.key, kit.s, kit.icon, kit.s.indexIconSize.dp.dp); kit.alerts[a.key]?.let { Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(fill2())) } }
                                    // long names wrap to a second line instead of scrolling
                                    HudText(if (k.caps) a.label(kit.s) else a.written(kit.s), Modifier.weight(1f), size = nameSize, display = true, spacing = 0.02.em, maxLines = 2, raw = true, style = TextStyle(lineHeight = nameSize * 1.24f))
                                }
                            }
                        }
                        repeat(perRow - pair.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (kit.list.isEmpty()) item { NoMatch(kit) }
        }
        if (kit.s.alphabet != AlphaMode.OFF && kit.list.size > 12) AlphabetBar(letters, listState, kit.s.alphabet)
        }
    }
}

// ---------- BRIEF: soft and round, like its home

@Composable
private fun BriefIndex(kit: IndexKit) {
    val t = LocalTokens.current; val pt = dev.tachyon.sentinel.ui.theme.LocalPt.current
    var kind by rememberSaveable { mutableStateOf<AppCategory?>(null) }
    val kinds = remember(kit.apps, kit.s) { kit.apps.filter { it.key !in kit.s.hidden }.map { it.type(kit.s) }.distinct().sortedBy { it.ordinal } }
    val shown = kit.list.filter { kind == null || it.type(kit.s) == kind }
    val k = kit.s.idx
    // CORNERS: ROUND is BRIEF's own pebbles, SOFT trims every corner down
    val r = if (k.round) 1f else .55f
    val most = if (kit.query.isBlank() && kind == null) mostUsed(kit.apps, kit.s, kit.uses, k.mostUsed) else emptyList()
    val bar = @Composable { kit.Field(if (pt) "Buscar ou abrir" else "Search or launch", deco = Modifier.clip(RoundedCornerShape(26.dp * r)).background(softFill()), height = 52.dp) }
    val fold = remember { FilterFold() }
    // where each filter sits in its row, so the picked one's pill can slide over to the next pick
    val spots = remember { mutableStateMapOf<AppCategory?, Pair<Int, Int>>() }
    val chips = @Composable {
        val sideways = rememberScrollState(); val density = LocalDensity.current; val at = spots[kind]
        LaunchedEffect(kind) { at?.let { sideways.animateScrollTo((it.first - 60).coerceAtLeast(0)) } }
        val x by animateDpAsState(with(density) { (at?.first ?: 0).toDp() }, motion(320), label = "pill")
        val w by animateDpAsState(with(density) { (at?.second ?: 0).toDp() }, motion(320), label = "pill")
        Box(Modifier.fillMaxWidth().foldAway(fold).padding(top = 10.dp).clip(RoundedCornerShape(24.dp * r)).background(softFill()).sidewaysFade(sideways).horizontalScroll(sideways).padding(4.dp)) {
            if (at != null) Box(Modifier.offset(x = x).width(w).height(36.dp).clip(RoundedCornerShape(18.dp * r)).background(t.fg))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                (listOf<AppCategory?>(null) + kinds).forEach { k ->
                    val on = kind == k; val name = k?.title?.substringBefore(' ')?.lowercase()?.replaceFirstChar { it.uppercase() } ?: if (pt) "Todos" else "All"
                    HudButton({ kind = k }, Modifier.height(36.dp).onPlaced { spots[k] = it.positionInParent().x.roundToInt() to it.size.width }, label = k?.title ?: "ALL") {
                        HudText(name, Modifier.padding(horizontal = 14.dp), size = 11.sp, color = if (on) t.bg else t.dim, spacing = 0.02.em, raw = true)
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(start = 18.dp, end = 18.dp, top = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            androidx.compose.material3.Text(if (k.greeting) greeting(pt) else if (pt) "Seus apps." else "Your apps.", Modifier.weight(1f), style = TextStyle(fontFamily = dev.tachyon.sentinel.ui.theme.InstrumentSerif, fontSize = 30.sp, color = t.fg))
            HudText("${kit.list.size} UNITS", size = 8.sp, color = t.dim, spacing = 0.2.em)
            SoftSquare(Icons.GEAR, "System settings", kit.settings, Modifier.testTag("indexSettings"))
            SoftSquare(Icons.CLOSE, "Close the INDEX", kit.close)
        }
        if (!kit.s.searchBottom) { bar(); if (k.kindFilter) chips() }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().nestedScroll(fold).swipePages(if (k.kindFilter) listOf<AppCategory?>(null) + kinds else emptyList(), kind) { kind = it }.fadeEdges(bottom = 28.dp), contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)) {
            // the four used most in one pebble on top
            if (most.isNotEmpty()) item(key = "most") {
                Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(32.dp * r)).background(softFill()).padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 4.dp)) {
                    SoftLabel("MOST USED", Modifier.padding(start = 10.dp, bottom = 10.dp))
                    most.chunked(4).forEach { row -> Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) { row.forEach { with(kit) { Cell(it, kit.s.indexIconSize.dp.dp, Modifier.weight(1f)) } }; repeat(4 - row.size) { Spacer(Modifier.weight(1f)) } } }
                }
            }
            grid(kit, shown, k.briefCols, if (k.briefCols > 4) (kit.s.indexIconSize.dp * 4 / 5).dp else kit.s.indexIconSize.dp.dp)
            if (shown.isEmpty()) item { NoMatch(kit) }
        }
        if (kit.s.searchBottom) Column(Modifier.imePadding().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { if (k.kindFilter) chips(); bar() }
    }
}

/** BRIEF's GREETING: good morning until noon, afternoon until six, evening after. */
private fun greeting(pt: Boolean): String {
    val h = java.time.LocalTime.now().hour
    return when { h < 5 || h >= 18 -> if (pt) "Boa noite." else "Good evening."; h < 12 -> if (pt) "Bom dia." else "Good morning."; else -> if (pt) "Boa tarde." else "Good afternoon." }
}

// ---------- BANDS: the search on the background, your apps A to Z on a sheet under it, like its home

@Composable
private fun BandsIndex(kit: IndexKit) {
    val t = LocalTokens.current
    var kind by rememberSaveable { mutableStateOf<AppCategory?>(null) }
    val kinds = remember(kit.apps, kit.s) { kit.apps.filter { it.key !in kit.s.hidden }.map { it.type(kit.s) }.distinct().sortedBy { it.ordinal } }
    val shown = kit.list.filter { kind == null || it.type(kit.s) == kind }.sortedBy { it.label(kit.s).lowercase() }
    val fold = remember { FilterFold() }
    val field = @Composable { kit.Field("SEARCH", deco = Modifier.clip(RoundedCornerShape(14.dp)).background(LocalTokens.current.line(.08f)), height = 48.dp) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        Column(Modifier.padding(start = 22.dp, end = 12.dp, top = 12.dp, bottom = 18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    HudText("${kit.list.size} UNITS", size = 8.sp, color = t.dim, spacing = 0.2.em)
                    HudText("INDEX", Modifier.padding(top = 10.dp), size = 52.sp, display = true, spacing = (-0.02).em)
                }
                HudButton(kit.settings, Modifier.testTag("indexSettings"), label = "System settings") { LineIcon(Icons.GEAR, size = 18.dp, color = t.dim, stroke = 2f) }
                HudButton(kit.close, label = "Close the INDEX") { LineIcon(Icons.CLOSE, size = 18.dp, color = t.dim, stroke = 2f) }
            }
            if (!kit.s.searchBottom) Box(Modifier.padding(top = 18.dp, end = 10.dp)) { field() }
        }
        val k = kit.s.idx
        val sheet = when (k.sheet) { SheetColor.SOFT -> sheetColor(); SheetColor.INK -> t.fg; SheetColor.ACCENT -> LocalAccent.current }
        OnBlock(sheet) {
            val ink = LocalTokens.current
            Column(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(sheet).windowInsetsPadding(WindowInsets.navigationBars)) {
                val sideways = rememberScrollState(); val spots = remember { mutableStateMapOf<AppCategory?, Int>() }
                LaunchedEffect(kind) { spots[kind]?.let { sideways.animateScrollTo((it - 60).coerceAtLeast(0)) } }
                Row(Modifier.fillMaxWidth().foldAway(fold).sidewaysFade(sideways).horizontalScroll(sideways).padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp), Arrangement.spacedBy(4.dp)) {
                    (listOf<AppCategory?>(null) + kinds).forEach { k ->
                        val on = kind == k
                        HudButton({ kind = k }, Modifier.height(32.dp).onPlaced { spots[k] = it.positionInParent().x.roundToInt() }.clip(RoundedCornerShape(10.dp)).background(if (on) ink.fg else Color.Transparent), label = k?.title ?: "ALL") {
                            HudText(k?.title?.substringBefore(' ') ?: "ALL", Modifier.padding(horizontal = 12.dp), size = 8.sp, color = if (on) ink.bg else ink.dim, spacing = 0.18.em)
                        }
                    }
                }
                // A to Z, with the strip down the edge to jump to a letter
                val listState = rememberLazyListState()
                val letters = remember(shown, kit.s.labels) { letterIndex(shown.map { it.label(kit.s) }) }
                val strip = kit.s.alphabet != AlphaMode.OFF && shown.size > 12
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(Modifier.fillMaxSize().nestedScroll(fold).swipePages(listOf<AppCategory?>(null) + kinds, kind) { kind = it }.fadeEdges(bottom = 26.dp).padding(start = 22.dp, end = if (strip) stripRoom() else 22.dp), listState, contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)) {
                        if (kit.s.iconsOnly) grid(kit, shown, IconsPerRow, kit.s.indexIconSize.dp.dp)
                        else items(shown, key = { it.key }) { NameRow(kit, it) }
                        if (shown.isEmpty()) item { NoMatch(kit) }
                    }
                    if (strip) AlphabetBar(letters, listState, kit.s.alphabet)
                }
                if (kit.s.searchBottom) Box(Modifier.imePadding().padding(start = 18.dp, end = 18.dp, bottom = 12.dp)) { field() }
            }
        }
    }
}

/** An app as its name in big type, BANDS' way, its kind at the end: a tap opens it, a hold its menu. */
@Composable
private fun NameRow(kit: IndexKit, a: AppEntry) {
    val t = LocalTokens.current; val k = kit.s.idx
    val size = when (k.bandsSize) { NameSize.S -> 17.sp; NameSize.M -> 22.sp; NameSize.L -> 28.sp }
    HudButton({ kit.launch(a.key) }, Modifier.fillMaxWidth(), label = a.label(kit.s), onLongClick = { kit.hold(a.key) }) {
        // ALIGN RIGHT mirrors the row: the name ends at the right edge, the kind and icon sit on the left
        CompositionLocalProvider(LocalLayoutDirection provides if (k.alignRight) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                if (k.bandsIcons) AppIcon(a.key, kit.s, kit.icon, with(LocalDensity.current) { size.toDp() } + 6.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    HudText(a.label(kit.s), Modifier.weight(1f), size = size, display = true, spacing = 0.em, raw = true, scroll = false, style = TextStyle(textAlign = if (k.alignRight) TextAlign.End else TextAlign.Start))
                }
                kit.alerts[a.key]?.takeIf { it > 0 }?.let { HudText("%02d".format(it), size = 9.sp, color = fill2(), spacing = 0.1.em, raw = true) }
                if (k.kinds) HudText(a.type(kit.s).title.substringBefore(' '), size = 7.5.sp, color = t.dim, spacing = 0.18.em, scroll = false)
            }
        }
    }
}

// ---------- SPLIT: the app count on a card in the accent, a band of buttons, and the apps on a dark sheet, like its home

@Composable
private fun SplitIndex(kit: IndexKit) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val pt = dev.tachyon.sentinel.ui.theme.LocalPt.current
    var kind by rememberSaveable { mutableStateOf<AppCategory?>(null) }
    var favs by rememberSaveable { mutableStateOf(false) }
    val kinds = remember(kit.apps, kit.s) { kit.apps.filter { it.key !in kit.s.hidden }.map { it.type(kit.s) }.distinct().sortedBy { it.ordinal } }
    val shown = kit.list.filter { (kind == null || it.type(kit.s) == kind) && (!favs || it.key in kit.s.favs) }
    val k = kit.s.idx
    val fold = remember { FilterFold() }
    val black = dev.tachyon.sentinel.ui.inkOn(); val well = if (black) dev.tachyon.sentinel.ui.softFill() else t.fg.copy(alpha = .08f)
    val ground = if (black) t.bg else t.fg.copy(alpha = .07f).compositeOver(t.bg); val chalk = Color(0xFFFBFAF2); val night = Color(0xFF0A0A0A)
    val field = @Composable { kit.Field(if (pt) "BUSCAR" else "SEARCH", deco = Modifier.inkSurface(RoundedCornerShape(20.dp), well), height = 44.dp) }
    val spots = remember { mutableStateMapOf<AppCategory?, Pair<Int, Int>>() }
    val chips = @Composable {
        val sideways = rememberScrollState(); val density = LocalDensity.current; val at = spots[kind]
        LaunchedEffect(kind) { at?.let { sideways.animateScrollTo((it.first - 60).coerceAtLeast(0)) } }
        val x by animateDpAsState(with(density) { (at?.first ?: 0).toDp() }, motion(450), label = "pill")
        val w by animateDpAsState(with(density) { (at?.second ?: 0).toDp() }, motion(450), label = "pill")
        Box(Modifier.fillMaxWidth().foldAway(fold).inkSurface(RoundedCornerShape(20.dp), well).sidewaysFade(sideways).horizontalScroll(sideways).padding(4.dp)) {
            if (at != null) Box(Modifier.offset(x = x).width(w).height(32.dp).clip(RoundedCornerShape(16.dp)).background(chalk))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                (listOf<AppCategory?>(null) + kinds).forEach { c ->
                    HudButton({ kind = c }, Modifier.height(32.dp).onPlaced { spots[c] = it.positionInParent().x.roundToInt() to it.size.width }, label = c?.title ?: "ALL") {
                        HudText(c?.title?.substringBefore(' ') ?: "ALL", Modifier.padding(horizontal = 14.dp), size = 7.5.sp, color = if (kind == c) night else t.dim, spacing = 0.16.em)
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        OnBlock(accent) {
            val ink = LocalTokens.current
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)).background(accent).statusBarsPadding().padding(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 20.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        HudText(if (pt) "Seus apps" else "Your apps", size = 13.sp, spacing = 0.em, raw = true, style = TextStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                        HudText(if (favs) (if (pt) "Só favoritos" else "Favorites only") else if (pt) "De A a Z" else "Sorted A–Z", size = 11.sp, color = ink.dim, spacing = 0.em, raw = true)
                    }
                    HudButton(kit.settings, Modifier.size(34.dp).clip(CircleShape).background(ink.fg.copy(alpha = .1f)).testTag("indexSettings"), label = "System settings") {
                        Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Icons.GEAR, size = 15.dp, color = ink.fg, stroke = 2f) }
                    }
                    Spacer(Modifier.width(6.dp))
                    HudButton(kit.close, Modifier.size(34.dp).clip(CircleShape).background(ink.fg.copy(alpha = .1f)), label = "Close the INDEX") {
                        Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Icons.CLOSE, size = 15.dp, color = ink.fg, stroke = 2f) }
                    }
                }
                HudText(if (pt) "INSTALADOS" else "INSTALLED", Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp), size = 7.5.sp, color = ink.dim, spacing = 0.2.em, raw = true)
                Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
                    HudText("${kit.list.size}", size = 64.sp, display = true, spacing = (-0.05).em, raw = true)
                    HudText(" APPS", Modifier.padding(bottom = 10.dp), size = 20.sp, color = ink.dim, display = true, spacing = 0.em, raw = true)
                }
            }
        }
        // ALL and FAVORITES either side of the search
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            @Composable fun Pill(text: String, icon: String, on: Boolean, onClick: () -> Unit) =
                HudButton(onClick, Modifier.height(44.dp).then(if (on) Modifier.clip(RoundedCornerShape(22.dp)).background(chalk) else if (black) Modifier.inkSurface(RoundedCornerShape(22.dp), well) else Modifier.clip(RoundedCornerShape(22.dp)).background(chalk.copy(alpha = .1f).compositeOver(night))), label = text) {
                    Row(Modifier.padding(horizontal = 18.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        LineIcon(icon, size = 13.dp, color = if (on) night else chalk, stroke = 2f)
                        HudText(text, size = 9.sp, color = if (on) night else chalk, spacing = 0.2.em, raw = true)
                    }
                }
            Pill(if (pt) "TODOS" else "ALL", Lucide.GRID, !favs) { favs = false }
            HudButton({ kit.focus.requestFocus() }, Modifier.size(44.dp).clip(CircleShape).background(accent), label = "Search") {
                Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Lucide.SEARCH, size = 17.dp, color = onColor(accent), stroke = 2f) }
            }
            Pill(if (pt) "FAVORITOS" else "FAVORITES", Lucide.STAR, favs) { favs = !favs }
        }
        Column(Modifier.fillMaxWidth().weight(1f).then(if (black) Modifier.notchEdge(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), t.edgeTop, notch = false) else Modifier).clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(ground).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 16.dp, end = 16.dp, top = 18.dp)) {
            if (!kit.s.searchBottom) Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { field(); if (k.kindFilter) chips() }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().nestedScroll(fold).swipePages(if (k.kindFilter) listOf<AppCategory?>(null) + kinds else emptyList(), kind) { kind = it }.fadeEdges(bottom = 26.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)) {
                item(key = "count") {
                    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), Arrangement.SpaceBetween) {
                        HudText(kind?.title ?: if (favs) "FAVORITES" else "ALL", size = 7.5.sp, color = t.dim, spacing = 0.24.em)
                        HudText("${shown.size}", size = 7.5.sp, color = t.dim, spacing = 0.24.em, raw = true)
                    }
                }
                grid(kit, shown, 4, kit.s.indexIconSize.dp.dp, tile = true)
                if (shown.isEmpty()) item { NoMatch(kit) }
            }
            if (kit.s.searchBottom) Column(Modifier.imePadding().padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { if (k.kindFilter) chips(); field() }
        }
    }
}

/** Fades content out over [start], [end] and [bottom] dp at those edges instead of cutting it off there. */
internal fun Modifier.fadeEdges(start: Dp = 0.dp, end: Dp = 0.dp, bottom: Dp = 0.dp) = if (start == 0.dp && end == 0.dp && bottom == 0.dp) this
else graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val clear = Color.Transparent; val solid = Color.Black
    if (start > 0.dp) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(clear, solid), 0f, start.toPx()), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    if (end > 0.dp) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(solid, clear), size.width - end.toPx(), size.width), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    if (bottom > 0.dp) drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(solid, clear), size.height - bottom.toPx(), size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
}

/** A row that scrolls sideways fades at each edge it can still scroll to, so nothing looks cut off. */
internal fun Modifier.sidewaysFade(state: androidx.compose.foundation.ScrollState) = fadeEdges(start = if (state.canScrollBackward) 24.dp else 0.dp, end = if (state.canScrollForward) 24.dp else 0.dp)
