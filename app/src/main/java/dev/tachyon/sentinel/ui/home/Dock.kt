package dev.tachyon.sentinel.ui.home

import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import dev.tachyon.sentinel.ui.theme.fill2
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.data.IconShape
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.abs
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import dev.tachyon.sentinel.ui.Badge

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import android.util.LruCache
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.DockLabel
import dev.tachyon.sentinel.data.DockStyle
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.soft
import dev.tachyon.sentinel.ui.softEdge
import dev.tachyon.sentinel.ui.softPanel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.iconFilter
import dev.tachyon.sentinel.ui.theme.themedTile
import dev.tachyon.sentinel.ui.theme.LocalNight
import dev.tachyon.sentinel.data.IconStyle
import androidx.compose.ui.graphics.ColorFilter
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.Gap

/** Loads an app's icon for a look; the activity provides the real one, so settings can draw the dock too. */
val LocalAppIcon = androidx.compose.runtime.staticCompositionLocalOf<(String, Settings) -> ImageBitmap?> { { _, _ -> null } }
/** An app's own monochrome icon, for THEMED; null when it ships none. */
val LocalMonoIcon = androidx.compose.runtime.staticCompositionLocalOf<(String) -> ImageBitmap?> { { null } }

/** The dock as it will look on home, for the DOCK page; taps do nothing. */
@Composable
fun DockPreview(apps: List<AppEntry>, s: Settings, modifier: Modifier = Modifier) {
    val load = LocalAppIcon.current; val t = LocalTokens.current
    if (apps.isEmpty()) return
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(t.bg, t.line(.06f)))).padding(14.dp).testTag("dockPreview")) {
        Dock(apps, s, emptyMap(), { load(it, s) }, {}, {})
    }
}

@Composable
fun Dock(apps: List<AppEntry>, s: Settings, alerts: Map<String, Int>, icon: (String) -> ImageBitmap?, onOpen: (String) -> Unit, onHold: (String) -> Unit,
         onSwap: ((String, String) -> Unit)? = null, onIndex: (() -> Unit)? = null) {
    val t = LocalTokens.current
    if (apps.isEmpty()) return
    // DRAG TO SWAP: a hold lifts the app; dragged onto another and let go, the two trade places; let go where it was, the hold menu opens
    val drag = remember { DockDrag() }
    val centers = remember { HashMap<String, Float>() }
    val line = t.line(.3f)
    // the 1.3 look: the same soft fill and hairline as the readouts; the strip's dividers in that hairline
    val soft = s.soft; val edge = softEdge()
    val style = s.dockStyle
    // TAB BAR marks the app opened last from the dock
    var last by remember { mutableStateOf<String?>(null) }
    val open: (String) -> Unit = { last = it; onOpen(it) }
    val swap = if (onSwap == null) Modifier else Modifier.pointerInput(apps) {
        // watches the finger before the apps do, so a lifted app follows it and the tap under it never fires
        awaitEachGesture {
            var from: Float? = null
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial); val c = e.changes.first()
                val key = drag.key
                if (key != null) {
                    val x = c.position.x; if (from == null) from = x
                    drag.dx = x - from!!
                    if (abs(drag.dx) > viewConfiguration.touchSlop) drag.moved = true
                    val mid = (centers[key] ?: 0f) + drag.dx
                    drag.over = centers.entries.filter { it.key != key }.minByOrNull { abs(it.value - mid) }?.takeIf { abs(it.value - mid) < size.width / apps.size / 2f }?.key
                    c.consume()
                }
                if (!c.pressed) {
                    if (key != null) { val over = drag.over; if (!drag.moved) onHold(key) else if (over != null) onSwap(key, over) }
                    drag.reset(); break
                }
            }
        }
    }
    val iconSize = (if (style == DockStyle.CHIPS) 30 else s.iconSize.dp).dp
    val names = s.dockLabel != DockLabel.ICON && style != DockStyle.ISLAND
    val icons = s.dockLabel != DockLabel.NAME || style == DockStyle.ISLAND || style == DockStyle.CHIPS

    /** One app: its icon with its badge (or FLOAT's dot), its name under it or, in CHIPS, beside it. */
    @Composable fun Cell(app: AppEntry, i: Int, modifier: Modifier) {
        val lifted = drag.key == app.key
        HudButton({ open(app.key) }, modifier.zIndex(if (lifted) 1f else 0f).onGloballyPositioned { c -> centers[app.key] = c.positionInRoot().x + c.size.width / 2f }
            .graphicsLayer { translationX = if (lifted) drag.dx else 0f; scaleX = if (lifted) 1.12f else 1f; scaleY = scaleX }
            .then(if (drag.over == app.key) Modifier.border(2.dp, t.fg, RoundedCornerShape(16.dp)) else Modifier).testTag("dock_${app.key}"),
            label = app.label(s), onLongClick = { if (onSwap == null) onHold(app.key) else drag.key = app.key }) {
            // with no icon, the badge sits in the corner of the cell
            if (!icons) alerts[app.key]?.let { Badge(it, Modifier.align(Alignment.TopEnd).padding(Gap.Xs)) }
            val parts = @Composable {
                // the badge sits on the icon's top corner, in front of it; the same icon size in every style but CHIPS
                if (icons) Box {
                    val round = style == DockStyle.ISLAND
                    AppIcon(app.key, s, icon, iconSize, if (round) Modifier.clip(CircleShape) else if (style == DockStyle.FLOAT) Modifier.shadow(10.dp, RoundedCornerShape(iconSize * .3f), clip = false) else Modifier, pin = true)
                    if (style != DockStyle.FLOAT) alerts[app.key]?.let { Badge(it, Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp)) }
                }
                if (names || style == DockStyle.CHIPS) HudText(app.label(s), Modifier.padding(horizontal = Gap.Xs), size = if (!icons) 12.sp else 10.sp, spacing = 0.06.em, raw = true,
                    color = if (style == DockStyle.TABBAR && last != app.key) t.dim else t.fg)
            }
            if (style == DockStyle.CHIPS) Row(Modifier.padding(start = 6.dp, end = 12.dp), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) { parts() }
            else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                parts()
                // FLOAT: a soft floor under the icon, and a dot for news in place of the count
                if (style == DockStyle.FLOAT) Box(Modifier.size(5.dp).clip(CircleShape).background(if (app.key in alerts) fill2() else Color.Transparent))
            }
        }
    }

    // the cell grows with the icon so bigger icons never touch the frame
    val tall = ((if (icons) s.iconSize.dp else 0) + (if (names) 26 else 0) + if (style == DockStyle.BRACKETS) 30 else 22).coerceAtLeast(64).dp
    when (style) {
        // ISLAND: a capsule that hugs round icons, in the middle; the names sit under it
        DockStyle.ISLAND -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Row((if (soft) Modifier.softPanel(99.dp) else RoundedCornerShape(99.dp).let { Modifier.clip(it).background(t.bg.copy(alpha = .6f)).border(1.dp, t.edgeOr(t.line(.12f)), it) })
                .then(swap).padding(horizontal = 10.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
                apps.forEachIndexed { i, a -> Cell(a, i, Modifier) }
            }
            if (s.dockLabel != DockLabel.ICON) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                apps.forEach { a -> Box(Modifier.width(iconSize), Alignment.Center) { HudText(a.label(s), size = 9.sp, spacing = 0.04.em, raw = true) } }
            }
        }
        // CHIPS: icon and name side by side as pills, in a row that scrolls
        DockStyle.CHIPS -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).then(swap), Arrangement.spacedBy(Gap.S)) {
            apps.forEachIndexed { i, a -> Cell(a, i, Modifier.height(44.dp).then(if (soft) Modifier.softPanel(16.dp) else Modifier.clip(RoundedCornerShape(16.dp)).background(t.line(.08f)))) }
        }
        // SPLIT: two islands with a round INDEX button between them, so the dock and the handle are one row
        DockStyle.SPLIT -> Row(Modifier.fillMaxWidth().height(tall).then(swap), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            val half = (apps.size + 1) / 2
            @Composable fun Half(list: List<IndexedValue<AppEntry>>) = Row(Modifier.weight(1f).fillMaxHeight().then(if (soft) Modifier.softPanel(24.dp) else Modifier.border(1.dp, line, RoundedCornerShape(24.dp))), verticalAlignment = Alignment.CenterVertically) {
                list.forEach { (i, a) -> Cell(a, i, Modifier.weight(1f)) }
            }
            Half(apps.withIndex().take(half))
            HudButton({ onIndex?.invoke() }, Modifier.size(iconSize + 12.dp).clip(CircleShape).background(t.fg).testTag("dockIndex"), label = "Open the INDEX") {
                LineIcon(Lucide.GRID, size = 18.dp, color = t.bg)
            }
            Half(apps.withIndex().drop(half))
        }
        // TAB BAR: edge to edge at the foot of the screen, its panel running down under the nav bar; the app opened last gets the bar on top
        DockStyle.TABBAR -> Row(Modifier.wider(Gap.Page).drawBehind {
            drawRect(t.panel, size = androidx.compose.ui.geometry.Size(size.width, size.height + 120.dp.toPx()))
            drawLine(t.line(.12f), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx())
        }.then(swap).padding(horizontal = 6.dp)) {
            val bar = fill2()
            apps.forEachIndexed { i, a ->
                Cell(a, i, Modifier.weight(1f).height(tall).drawBehind {
                    if (last == a.key) drawRoundRect(bar, Offset(size.width * .3f, 0f), androidx.compose.ui.geometry.Size(size.width * .4f, 3.dp.toPx()), CornerRadius(2.dp.toPx()))
                })
            }
        }
        // BRACKETS: a framed tile per app · RAIL: one strip split by thin lines · MINIMAL and FLOAT: no frames · TRAY: one rounded tray behind the apps
        else -> {
            val row = when (style) {
                DockStyle.RAIL -> if (soft) Modifier.softPanel(22.dp).padding(horizontal = 4.dp) else Modifier.border(1.dp, line)
                DockStyle.TRAY -> if (soft) Modifier.softPanel(26.dp).padding(12.dp)
                    else RoundedCornerShape(26.dp).let { Modifier.clip(it).background(t.bg.copy(alpha = .6f)).border(1.dp, t.edgeOr(t.line(.08f)), it).padding(12.dp) }
                else -> Modifier
            }
            Row(Modifier.fillMaxWidth().then(row).then(swap), Arrangement.spacedBy(when (style) { DockStyle.BRACKETS -> Gap.S; DockStyle.TRAY -> 6.dp; else -> 0.dp })) {
                apps.forEachIndexed { i, a ->
                    val cell = when (style) {
                        DockStyle.BRACKETS -> if (soft) Modifier.height(tall).softPanel(18.dp) else Modifier.height(tall).brackets(t.fg)
                        DockStyle.RAIL -> Modifier.height(tall).drawBehind {
                            val gap = if (soft) 12.dp.toPx() else 0f
                            if (i > 0) drawLine(if (soft) edge else line, Offset(0f, gap), Offset(0f, size.height - gap), 1.dp.toPx())
                        }
                        // like iOS: only the tray behind the apps, nothing round each one; it wraps its icons
                        DockStyle.TRAY -> Modifier
                        else -> Modifier.height(tall + if (style == DockStyle.FLOAT) 8.dp else 0.dp)
                    }
                    Cell(a, i, Modifier.weight(1f).then(cell))
                }
            }
        }
    }
}

/** Lays the content out [by] wider on each side than the space it gets, so a bar can run past the page's padding to the screen's edges. */
private fun Modifier.wider(by: Dp) = layout { m, c ->
    val extra = by.roundToPx() * 2
    val p = m.measure(c.copy(minWidth = c.maxWidth + extra, maxWidth = c.maxWidth + extra))
    layout(c.maxWidth, p.height) { p.place(-extra / 2, 0) }
}

/** Icons already loaded, by app and look: a row scrolled back into view shows its icon at once, with no trip off the main thread. */
// room for a big app list's icons twice over, so a fast scroll through the INDEX never reloads one
private val shown = object : LruCache<String, ImageBitmap>(40 shl 20) { override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4 }
private fun shownKey(key: String, s: Settings) = "${s.iconPack}|${s.customIcons[key]}|$key"

/** Loads [keys]' icons ahead, off the main thread, so a long list scrolls without loading any. */
suspend fun warmIcons(keys: List<String>, s: Settings, icon: (String) -> ImageBitmap?) = withContext(Dispatchers.IO) {
    keys.forEach { k -> if (shown[shownKey(k, s)] == null) icon(k)?.let { shown.put(shownKey(k, s), it) } }
}

/** Dock icons never leave memory, so coming home never waits on them. */
private val pinned = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

/** A dock icon saved as a small PNG, for the first frame after Android restarts the launcher. */
private fun diskFile(ctx: android.content.Context, k: String) = java.io.File(ctx.cacheDir, "dock/${k.hashCode().toUInt()}.png")

/**
 * An app's icon as the dock shows it (icon pack, hand-picked icon, monochrome or color), loaded off the main thread.
 * [pin] keeps it in memory for good and on disk, for the dock.
 */
@Composable
fun AppIcon(key: String, s: Settings, icon: (String) -> ImageBitmap?, size: Dp, modifier: Modifier = Modifier, pin: Boolean = false) {
    val k = shownKey(key, s); val ctx = LocalContext.current
    // keyed so a moved slot or a new icon starts fresh instead of keeping the last bitmap
    val bmp by key(k) { produceState(pinned[k] ?: shown[k], k) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            if (pin) runCatching { android.graphics.BitmapFactory.decodeFile(diskFile(ctx, k).path)?.asImageBitmap() }.getOrNull()?.let { return@withContext it }
            // right after a restart the app list may still be loading: try again for a moment
            var got: ImageBitmap? = null
            for (i in 0 until 8) { got = icon(key); if (got != null) break; delay(150) }
            got?.also { if (pin) runCatching { diskFile(ctx, k).apply { parentFile?.mkdirs() }.outputStream().use { o -> it.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) } } }
        }?.also { shown.put(k, it); if (pin) pinned[k] = it }
    } }
    // THEMED: the app's own monochrome icon in the accent on a tinted tile; apps without one, or icons from a pack, are recolored
    val monoOf = LocalMonoIcon.current
    val themed = s.iconStyle == IconStyle.THEMED && s.iconPack.isEmpty() && s.customIcons[key] == null && !LocalNight.current
    val mono by produceState<ImageBitmap?>(null, key, themed) { value = if (themed) withContext(Dispatchers.IO) { monoOf(key) } else null }
    val m = mono
    val tile = when (s.iconShape) { IconShape.ROUND -> CircleShape; IconShape.SQUIRCLE -> RoundedCornerShape(size * .3f); IconShape.SQUARE -> RoundedCornerShape(size * .18f) }
    if (m != null) Image(m, null, modifier.size(size).clip(tile).background(themedTile()), colorFilter = ColorFilter.tint(LocalAccent.current))
    else bmp?.let { Image(it, null, modifier.size(size).then(if (themed) Modifier.clip(tile) else Modifier), colorFilter = iconFilter(s.iconStyle)) }
}

/** The dock app being dragged, how far, and the app under it; read while drawing, so a drag only redraws the dock. */
private class DockDrag {
    var key by mutableStateOf<String?>(null)
    var dx by mutableFloatStateOf(0f)
    var over by mutableStateOf<String?>(null)
    var moved = false
    fun reset() { key = null; dx = 0f; over = null; moved = false }
}
