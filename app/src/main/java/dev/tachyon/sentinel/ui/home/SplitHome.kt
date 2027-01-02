package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithContent
import dev.tachyon.sentinel.ui.softBorder
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.favsOf
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.slotsOf
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.OnBlock
import dev.tachyon.sentinel.ui.isWide
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlin.math.ceil

/**
 * SPLIT: the clock on a card in the accent, a band of three buttons under it, and a dark sheet of widgets and favorites.
 * They come in one after the other: the card drops, the band grows in, the sheet rises. Sideways the three stand in a row.
 */
@Composable
internal fun SplitHome(kit: HomeKit) {
    val accent = LocalAccent.current
    val drop = intro(0, 700); val band = intro(250, 500); val rise = intro(350, 750)
    // which widget is being changed: held, it opens the picker over the whole home
    var picking by remember { mutableStateOf<Int?>(null) }
    CompositionLocalProvider(LocalSplitAccent provides accent, LocalSplitSecs provides kit.s.home.splitSecs) { Box(Modifier.fillMaxSize()) {
        // a tablet on its side: the card across the top, the band under it, and the sheet split into widgets and favorites
        if (isWide() && dev.tachyon.sentinel.ui.isTablet()) Column(Modifier.fillMaxSize().testTag("home_SPLIT")) {
            TopCard(kit, Modifier.fillMaxWidth().graphicsLayer { translationY = -(1f - drop.value) * size.height }, RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            if (kit.s.home.splitBand) Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp).graphicsLayer { alpha = band.value; scaleX = .9f + .1f * band.value; scaleY = scaleX }, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                BandButtons(kit, tall = false)
            } else Spacer(Modifier.height(24.dp))
            Sheet(kit, Modifier.fillMaxWidth().weight(1f).graphicsLayer { translationY = (1f - rise.value) * size.height }, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), side = true) { picking = it }
        } else if (isWide()) Row(Modifier.fillMaxSize().testTag("home_SPLIT")) {
            TopCard(kit, Modifier.weight(.44f).fillMaxHeight().graphicsLayer { translationX = -(1f - drop.value) * size.width }, RoundedCornerShape(topEnd = 30.dp, bottomEnd = 30.dp))
            if (kit.s.home.splitBand) Column(Modifier.padding(horizontal = 12.dp).fillMaxHeight().graphicsLayer { alpha = band.value; scaleX = .9f + .1f * band.value; scaleY = scaleX }, Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                BandButtons(kit, tall = true)
            } else Spacer(Modifier.width(12.dp))
            Sheet(kit, Modifier.weight(.56f).fillMaxHeight().graphicsLayer { translationY = (1f - rise.value) * size.height }, RoundedCornerShape(topStart = 30.dp, bottomStart = 30.dp)) { picking = it }
        } else Column(Modifier.fillMaxSize().testTag("home_SPLIT")) {
            TopCard(kit, Modifier.fillMaxWidth().graphicsLayer { translationY = -(1f - drop.value) * size.height }, RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            // PHONE & CAMERA off drops the band: the sheet starts under the battery chip
            if (kit.s.home.splitBand) Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp).graphicsLayer { alpha = band.value; scaleX = .9f + .1f * band.value; scaleY = scaleX }, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                BandButtons(kit, tall = false)
            } else Spacer(Modifier.height(24.dp))
            Sheet(kit, Modifier.fillMaxWidth().weight(1f).graphicsLayer { translationY = (1f - rise.value) * size.height }, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) { picking = it }
        }
        picking?.let { slot -> WidgetPicker(kit, slot) { picking = null } }
    } }
}

private fun greeting(pt: Boolean, hour: Int) = when {
    hour < 5 || hour >= 18 -> if (pt) "Boa noite" else "Good evening"
    hour < 12 -> if (pt) "Bom dia" else "Good morning"
    else -> if (pt) "Boa tarde" else "Good afternoon"
}

@Composable
private fun TopCard(kit: HomeKit, modifier: Modifier, shape: RoundedCornerShape) {
    val accent = LocalAccent.current; val pt = LocalPt.current
    // LIT fills the card with the accent; OUTLINED leaves the background with an accent edge
    val lit = kit.s.home.splitLit; val ground = if (lit) accent else LocalTokens.current.bg
    Box(modifier) {
        OnBlock(ground) {
            val t = LocalTokens.current
            Column(Modifier.fillMaxWidth().clip(shape).background(ground).then(if (lit) Modifier else Modifier.border(2.dp, accent, shape)).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 26.dp)) {
                // HEADER off leaves the greeting and its buttons out
                if (kit.s.showHeader) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        HudText("${greeting(pt, kit.clock.value.hour24)}, ${kit.s.unitId}", size = 13.sp, spacing = 0.em, raw = true, style = androidx.compose.ui.text.TextStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                        Ticking(kit.clock, size = 11.sp, color = t.dim, spacing = 0.em) { it.date ?: it.dateShort }
                    }
                    RoundIcon(Lucide.GRID, "Open the INDEX") { kit.index(false) }
                    Spacer(Modifier.width(6.dp))
                    RoundIcon(Lucide.BELL, "Open signals", kit.openSignals)
                }
                ClockSpot(kit, HomeStyle.SPLIT, Modifier.padding(top = 6.dp))
            }
        }
        PowerChip(kit, Modifier.align(Alignment.BottomCenter).offset(y = 11.dp))
    }
}

@Composable
private fun RoundIcon(icon: String, label: String, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.size(34.dp).clip(CircleShape).background(t.fg.copy(alpha = .1f)), label = label) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(icon, size = 15.dp, color = t.fg, stroke = 2f) }
    }
}

/** The battery on a black chip hanging off the card's bottom edge. */
@Composable
private fun PowerChip(kit: HomeKit, modifier: Modifier) {
    val pt = LocalPt.current; val p = kit.power ?: return
    val state = if (p.charging) (if (pt) "CARREGANDO" else "CHARGING") else (if (pt) "BATERIA" else "BATTERY")
    HudButton({ kit.tapReadout(Readout.PWR) }, modifier.height(22.dp).clip(RoundedCornerShape(11.dp)).background(Night).then(if (dev.tachyon.sentinel.ui.inkOn()) Modifier.softBorder(RoundedCornerShape(11.dp)) else Modifier), label = "Battery") {
        Row(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            LineIcon(Lucide.BOLT, size = 10.dp, color = Chalk, stroke = 2f)
            HudText("${p.level}% · $state", size = 7.5.sp, color = Chalk, spacing = 0.14.em, raw = true)
        }
    }
}

/** PHONE, a round search button and CAMERA; stacked when sideways. */
@Composable
private fun BandButtons(kit: HomeKit, tall: Boolean) {
    val pt = LocalPt.current
    val phone = kit.apps.firstOrNull { "dialer" in it.pkg || it.pkg.endsWith(".phone") }
    val camera = kit.apps.firstOrNull { "camera" in it.pkg.lowercase() }
    @Composable fun Pill(icon: String, text: String, app: String?, iconFirst: Boolean) =
        HudButton({ app?.let(kit.launch) ?: kit.index(true) }, Modifier.width(140.dp).height(44.dp).then(if (dev.tachyon.sentinel.ui.inkOn()) Modifier.splitCard(RoundedCornerShape(22.dp)) else Modifier.clip(RoundedCornerShape(22.dp)).background(Chalk.copy(alpha = .1f).compositeOver(Night))), label = text) {
            // both pills the same width, so the search button sits right in the middle
            Row(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                if (iconFirst) LineIcon(icon, size = 14.dp, color = Chalk, stroke = 2f)
                HudText(text, size = 9.sp, color = Chalk, spacing = 0.2.em, raw = true)
                if (!iconFirst) LineIcon(icon, size = 14.dp, color = Chalk, stroke = 2f)
            }
        }
    Pill(Lucide.CALL, if (pt) "TELEFONE" else "PHONE", phone?.key, true)
    HudButton({ kit.index(true) }, Modifier.size(if (tall) 52.dp else 44.dp).clip(CircleShape).background(Chalk).testTag("splitSearch"), label = "Search") {
        Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Lucide.SEARCH, size = 20.dp, color = Night, stroke = 2f) }
    }
    Pill(Lucide.CAMERA, if (pt) "CÂMERA" else "CAMERA", camera?.key, false)
}

@Composable
private fun Sheet(kit: HomeKit, modifier: Modifier, shape: RoundedCornerShape, side: Boolean = false, onEdit: (Int) -> Unit) {
    val t = LocalTokens.current; val pt = LocalPt.current
    val ink = dev.tachyon.sentinel.ui.inkOn()
    val ground = if (ink) t.bg else t.fg.copy(alpha = .07f).compositeOver(t.bg)
    Box(modifier.then(if (ink) Modifier.notchEdge(shape, t.edgeTop) else Modifier).clip(shape).background(ground)) {
        // the notch, cut in the background color, with its handle
        Box(Modifier.align(Alignment.TopCenter).size(64.dp, 16.dp).clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)).background(t.bg), Alignment.Center) {
            Box(Modifier.size(26.dp, 3.dp).clip(CircleShape).background(t.fg.copy(alpha = .35f)))
        }
        // each widget is one of the home's two readouts; a hold picks another
        @Composable fun Widgets(modifier: Modifier) = Row(modifier.dealt(600), Arrangement.spacedBy(10.dp)) {
            kit.s.slotsOf(HomeStyle.SPLIT).forEachIndexed { i, r -> SplitWidget(kit, r, Modifier.weight(1f)) { onEdit(i) } }
        }
        // a tablet has room for six across
        val across = if (dev.tachyon.sentinel.ui.isTablet()) 6 else 4
        val room = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)
        if (side) Row(room.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 12.dp), Arrangement.spacedBy(24.dp)) {
            if (kit.s.home.splitWidgets) Widgets(Modifier.weight(1f))
            Column(Modifier.weight(1.25f).dealt(750)) { Favorites(kit, across) }
        // a tall tablet sheet starts at the top instead of floating its few rows in the middle
        } else Column(room.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp), verticalArrangement = if (across > 4) Arrangement.spacedBy(24.dp) else Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
            if (kit.s.home.splitWidgets) Widgets(Modifier.fillMaxWidth())
            Column(Modifier.dealt(750)) {
                Label(if (pt) "FAVORITOS" else "FAVORITES")
                Favorites(kit, across)
            }
        }
    }
}

/** Fades and lifts in [delay] ms after SPLIT shows. */
@Composable
private fun Modifier.dealt(delay: Int): Modifier {
    val a = intro(delay, 500)
    return graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 14.dp.toPx() }
}

@Composable
private fun Label(text: String) = HudText(text, Modifier.padding(bottom = 9.dp), size = 7.5.sp, color = LocalTokens.current.dim, spacing = 0.24.em, raw = true)

/** The sheet's edge on OLED black: one solid line round its corners, down into the notch and out again, and down both sides. */
internal fun Modifier.notchEdge(shape: RoundedCornerShape, lit: Color, notch: Boolean = true) = drawWithContent {
    drawContent()
    val w = size.width; val r = shape.topStart.toPx(size, this); val cx = w / 2
    val l = cx - 32.dp.toPx(); val rr = cx + 32.dp.toPx(); val nh = 16.dp.toPx(); val nr = 14.dp.toPx(); val sh = 4.dp.toPx(); val o = .5.dp.toPx()
    val fade = size.height
    val p = Path().apply {
        moveTo(o, fade); lineTo(o, r); quadraticTo(o, o, r, o)
        if (notch) { lineTo(l - sh, o); quadraticTo(l, o, l, sh); quadraticTo(l, nh, l + nr, nh); lineTo(rr - nr, nh); quadraticTo(rr, nh, rr, sh); quadraticTo(rr, o, rr + sh, o) }
        lineTo(w - r, o); quadraticTo(w - o, o, w - o, r); lineTo(w - o, fade)
    }
    drawPath(p, lit, style = Stroke(1.dp.toPx()))
}

@Composable
internal fun card() = if (dev.tachyon.sentinel.ui.inkOn()) dev.tachyon.sentinel.ui.softFill() else LocalTokens.current.let { t -> t.fg.copy(alpha = .06f).compositeOver(t.fg.copy(alpha = .07f).compositeOver(t.bg)) }

/** A SPLIT card in [shape]: its fill, and on OLED black the lit edge too. */
@Composable
internal fun Modifier.splitCard(shape: androidx.compose.ui.graphics.Shape) = clip(shape).background(card()).then(if (dev.tachyon.sentinel.ui.inkOn()) Modifier.softBorder(shape) else Modifier)

// ---------- the widgets

/** The battery as a battery: five cells light up one by one; charging, a bolt in the accent flashes over them. */
@Composable
internal fun BatteryCells(kit: HomeKit, modifier: Modifier, onHold: (() -> Unit)? = null) {
    val t = LocalTokens.current; val pt = LocalPt.current; val accent = batteryAccent(kit.s)
    val p = kit.power; val level = p?.level ?: 0
    val lit = ceil(level / 20f).toInt().coerceIn(0, 5)
    val show = intro(900, 700)
    HudButton({ kit.tapReadout(Readout.PWR) }, modifier.height(150.dp).splitCard(RoundedCornerShape(22.dp)).testTag("splitBattery"), label = "Battery", onLongClick = onHold) {
        Box(Modifier.fillMaxSize().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                HudText(if (pt) "BATERIA" else "BATTERY", size = 7.5.sp, color = t.dim, spacing = 0.24.em, raw = true)
                if (p?.charging == true) HudText(if (pt) "CARREGANDO" else "CHARGING", size = 7.5.sp, color = accent, spacing = 0.24.em, raw = true)
            }
            // with the time to full stacked over the percentage, the battery rises to make room
            Box(Modifier.align(if (p?.minutes != null) Alignment.TopStart else Alignment.CenterStart).padding(top = if (p?.minutes != null) 20.dp else 4.dp).fillMaxWidth().height(if (p?.minutes != null) 52.dp else 56.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val nub = 6.dp.toPx(); val body = Size(size.width - nub - 2.dp.toPx(), size.height); val line = 2.5.dp.toPx()
                    drawRoundRect(t.fg.copy(alpha = .2f), Offset(line / 2, line / 2), Size(body.width - line, body.height - line), CornerRadius(16.dp.toPx()), style = Stroke(line))
                    drawRoundRect(t.fg.copy(alpha = .2f), Offset(body.width + 1.dp.toPx(), size.height / 2 - 10.dp.toPx()), Size(nub, 20.dp.toPx()), CornerRadius(4.dp.toPx()))
                    val pad = 6.dp.toPx(); val gap = 4.dp.toPx(); val w = (body.width - pad * 2 - gap * 4) / 5; val h = size.height - pad * 2
                    repeat(5) { i ->
                        val at = Offset(pad + i * (w + gap), pad)
                        // the end cells follow the battery's round ends, like a battery icon
                        val end = CornerRadius(10.dp.toPx()); val mid = CornerRadius(4.dp.toPx())
                        val l = if (i == 0) end else mid; val r = if (i == 4) end else mid
                        fun cell(c: Color, k: Float) = drawPath(Path().apply {
                            addRoundRect(RoundRect(Rect(Offset(at.x + w * (1 - k) / 2, at.y + h * (1 - k) / 2), Size(w * k, h * k)), l, r, r, l))
                        }, c)
                        cell(t.fg.copy(alpha = .06f), 1f)
                        // each lit cell pops in after the one before it
                        val k = ((show.value * 5f) - i).coerceIn(0f, 1f)
                        if (i < lit && k > 0f) cell(accent.copy(alpha = k), k)
                    }
                }
                if (p?.charging == true) ChargeBolt(Modifier.align(Alignment.Center).offset(x = (-4).dp), accent)
            }
            val full = p?.minutes?.let { if (pt) "CHEIA EM ${spanOf(it)}" else "FULL IN ${spanOf(it)}" }
            // the time to full is too long to share a line with the percentage, so it sits above it; the cell count fits beside
            if (full != null) Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(full, size = 7.sp, color = t.dim, spacing = 0.2.em, raw = true)
                HudText("$level%", size = 20.sp, display = true, spacing = 0.em, raw = true)
            } else {
                HudText("$level%", Modifier.align(Alignment.BottomStart), size = 20.sp, display = true, spacing = 0.em, raw = true)
                HudText("$lit / 5", Modifier.align(Alignment.BottomEnd).padding(bottom = 3.dp), size = 7.sp, color = t.dim, spacing = 0.2.em, raw = true)
            }
        }
    }
}

internal fun spanOf(min: Long) = if (min >= 60) "${min / 60} H ${min % 60} MIN" else "$min MIN"

/** The charging bolt: the accent, outlined in the card color so it stands clear of the lit cells, with a flash every few seconds. */
/** The battery's color: the second accent, so it stands apart from the clock card; with TWO ACCENTS off, the palette's pair all the same. */
@Composable
internal fun batteryAccent(s: dev.tachyon.sentinel.data.Settings): Color {
    val light = dev.tachyon.sentinel.ui.theme.LocalLight.current
    return dev.tachyon.sentinel.ui.theme.LocalAccent2.current
        ?: remember(s.palette, s.accent, s.accent2, light) { dev.tachyon.sentinel.ui.theme.secondAccent(s.copy(twoAccents = true), light)?.let { if (s.oled && !light) dev.tachyon.sentinel.ui.theme.liftOnBlack(it) else it } }
        ?: LocalAccent.current
}

@Composable
private fun ChargeBolt(modifier: Modifier, accent: Color) {
    val b = beat(2600)
    // quiet most of the time, a quick swell near the end of each beat
    fun flash() = (b?.value ?: 0f).let { v -> if (v < .7f) 0f else if (v < .8f) (v - .7f) / .1f else 1f - (v - .8f) / .2f }
    Box(modifier.graphicsLayer { scaleX = 1f + .25f * flash(); scaleY = scaleX }, Alignment.Center) {
        Box(Modifier.size(40.dp).graphicsLayer { alpha = flash() * .5f }.clip(CircleShape).background(accent.copy(alpha = .35f)))
        LineIcon(Lucide.BOLT, size = 34.dp, color = card(), stroke = 5f)
        LineIcon(Lucide.BOLT, size = 30.dp, color = accent, fill = true)
    }
}

/** The weather, big: the temperature huge, the sky floating behind it. */
@Composable
internal fun BigWeather(kit: HomeKit, modifier: Modifier, onHold: (() -> Unit)? = null) {
    val t = LocalTokens.current; val w = kit.atmos?.weather
    HudButton(kit.tapWeather, modifier.height(150.dp).splitCard(RoundedCornerShape(22.dp)).testTag("splitWeather"), label = "Weather", onLongClick = onHold) {
        Box(Modifier.fillMaxSize()) {
            if (w != null) WxArt(wxArt(w.cond, isNight(w)), 100.dp, Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = (-8).dp))
            HudText(kit.atmos?.place?.uppercase() ?: "--", Modifier.padding(12.dp), size = 7.5.sp, color = t.dim, spacing = 0.24.em, raw = true)
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudText(kit.temp, size = 54.sp, display = true, spacing = (-0.04).em, raw = true)
                HudText(w?.let { "${it.cond} · ${it.lo}° / ${it.hi}°" } ?: "--", size = 7.5.sp, color = t.dim, spacing = 0.2.em)
            }
        }
    }
}

/** The favorites in rows of [across], the last spot opening the INDEX; signals live behind the bell. */
@Composable
private fun Favorites(kit: HomeKit, across: Int = 4) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    val t = LocalTokens.current
    // follows the dock's ICON SIZE, a step smaller so four fit a row
    val size = (kit.s.iconSize.dp - 2).dp
    @Composable fun RowScope.Spot(label: String, onClick: () -> Unit, onHold: (() -> Unit)?, art: @Composable () -> Unit) =
        HudButton(onClick, Modifier.weight(1f), label = label, onLongClick = onHold) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // the app's own icon shape, not cut to a circle
                Box(Modifier.size(size), Alignment.Center) { art() }
                HudText(label.uppercase(), size = 7.sp, color = t.dim, spacing = 0.18.em, raw = true, scroll = false)
            }
        }
    val apps = kit.favorites(kit.s.favsOf(HomeStyle.SPLIT))
    (apps + null).chunked(across).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { a ->
                if (a != null) Spot(a.name, { kit.launch(a.key) }, { kit.hold(a.key) }) { AppIcon(a.key, kit.s, kit.icon, size) }
                else Spot("APPS", { kit.index(false) }, null) {
                    Box(Modifier.fillMaxSize().splitCard(CircleShape), Alignment.Center) { LineIcon(Lucide.GRID, size = 16.dp, color = t.dim, stroke = 2f) }
                }
            }
            repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

