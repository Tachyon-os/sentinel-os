package dev.tachyon.sentinel.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.HourChart
import dev.tachyon.sentinel.data.HomeStyle
import dev.tachyon.sentinel.data.Readout
import dev.tachyon.sentinel.data.pickHomeSlot
import dev.tachyon.sentinel.data.ringLevel
import dev.tachyon.sentinel.data.slotsOf
import dev.tachyon.sentinel.system.clockOf
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.readoutIcon
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTokens
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.sin

/** The readouts SPLIT draws a widget of its own for, in the picker's order; every other readout gets the plain one. */
private val Drawn = listOf(Readout.PWR, Readout.WX, Readout.STEPS, Readout.NEXT, Readout.ALARM, Readout.STOR, Readout.SCREEN, Readout.SUN, Readout.NET, Readout.RAIN)

/** One of SPLIT's two widgets: [r] drawn in the home's look. A tap opens its detail, a hold picks another. */
@Composable
internal fun SplitWidget(kit: HomeKit, r: Readout?, modifier: Modifier, onHold: (() -> Unit)? = null) = when (r) {
    Readout.PWR -> BatteryCells(kit, modifier, onHold)
    Readout.WX -> BigWeather(kit, modifier, onHold)
    null -> Frame(kit, null, "EMPTY", "", modifier, onHold) { Big("+") }
    else -> Frame(kit, r, title(r), side(kit, r), modifier, onHold) { Body(kit, r) }
}

private fun title(r: Readout) = when (r) {
    Readout.STOR -> "STORAGE"; Readout.SCREEN -> "SCREEN TIME"; Readout.NET -> "NETWORK"; Readout.NEXT -> "NEXT"; Readout.NOTIF -> "SIGNALS"
    Readout.TEMP -> "BATTERY HEAT"; Readout.RAM -> "MEMORY"; Readout.DATA -> "MOBILE DATA"; Readout.COUNT -> "COUNTDOWN"; Readout.HDG -> "HEADING"
    Readout.DEVS -> "DEVICES"; Readout.UV -> "UV INDEX"; Readout.AIR -> "AIR"; Readout.MOON -> "MOON"; else -> r.name
}

@Composable
private fun side(kit: HomeKit, r: Readout): String {
    val pt = LocalPt.current
    return when (r) {
        Readout.STEPS -> "${(ringLevel(r, kit.value(r)) * 100).toInt()}%"
        Readout.NEXT -> kit.next?.let { ((it.begin - System.currentTimeMillis()) / 60_000).coerceAtLeast(0) }?.let { (if (pt) "EM " else "IN ") + spanOf(it) } ?: ""
        Readout.SCREEN -> if (pt) "HOJE" else "TODAY"
        Readout.RAIN -> if (pt) "PRÓXIMAS 6 H" else "NEXT 6 H"
        else -> ""
    }
}

@Composable
private fun Frame(kit: HomeKit, r: Readout?, name: String, right: String, modifier: Modifier, onHold: (() -> Unit)?, body: @Composable () -> Unit) {
    val t = LocalTokens.current
    HudButton({ r?.let(kit.tapReadout) ?: onHold?.invoke() }, modifier.height(150.dp).clip(RoundedCornerShape(22.dp)).background(card()).testTag("splitWidget_${r?.name ?: "EMPTY"}"),
        label = name, onLongClick = onHold) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                HudText(name, size = 7.5.sp, color = t.dim, spacing = 0.24.em)
                if (right.isNotEmpty()) HudText(right, size = 7.5.sp, color = t.dim, spacing = 0.2.em, raw = true)
            }
            body()
        }
    }
}

@Composable
private fun Big(text: String, size: Int = 34) = HudText(text, Modifier.padding(top = 8.dp), size = size.sp, display = true, spacing = (-0.03).em, raw = true, scroll = false)

@Composable
private fun Small(text: String) = HudText(text, Modifier.padding(top = 3.dp), size = 7.sp, color = LocalTokens.current.dim, spacing = 0.2.em, raw = true)

@Composable
private fun Body(kit: HomeKit, r: Readout) {
    val t = LocalTokens.current; val pt = LocalPt.current; val accent = splitAccent(); val v = kit.value(r)
    val show = intro(900, 700)
    when (r) {
        Readout.STEPS -> { Big(v); Small(if (pt) "PASSOS HOJE" else "STEPS TODAY"); Cells(ringLevel(r, v), 10, Modifier.padding(top = 14.dp)) }
        Readout.NEXT -> {
            val n = kit.next
            Big(n?.let { clockOf(it.begin) } ?: "--")
            HudText(n?.title ?: if (pt) "Nada pela frente" else "Nothing ahead", Modifier.padding(top = 4.dp), size = 13.sp, display = true, spacing = 0.em, raw = true, scroll = false)
        }
        Readout.ALARM -> { Big(v, 40); Small(if (pt) "PRÓXIMO ALARME" else "NEXT ALARM") }
        Readout.STOR -> { Big(v, 40); Small(if (pt) "EM USO" else "IN USE"); Bar(ringLevel(r, v), Modifier.padding(top = 14.dp)) }
        Readout.SCREEN -> {
            Big(v)
            // today's screen time hour by hour, the last twelve hours, this one lit
            val hours = kit.hourly[HourChart.SCREEN].orEmpty(); val now = LocalTime.now().hour
            val last = (now - 11..now).map { h -> hours.getOrNull(h)?.coerceAtLeast(0) ?: 0 }
            Bars(last, Modifier.padding(top = 10.dp).height(44.dp), lit = last.lastIndex)
        }
        Readout.SUN -> {
            val w = kit.atmos?.weather
            fun minuteOf(ms: Long?, fallback: Int) = ms?.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).let { z -> z.hour * 60 + z.minute } } ?: fallback
            val rise = minuteOf(w?.sunrise, 360); val set = minuteOf(w?.sunset, 1080); val now = LocalTime.now().let { it.hour * 60 + it.minute }
            val f = ((now - rise).toFloat() / (set - rise).coerceAtLeast(1)).coerceIn(0f, 1f)
            Canvas(Modifier.padding(top = 6.dp).fillMaxWidth().height(76.dp)) {
                val W = size.width; val base = size.height - 10.dp.toPx()
                val arc = Path().apply { moveTo(6.dp.toPx(), base); quadraticTo(W / 2, -base * .55f, W - 6.dp.toPx(), base) }
                drawPath(arc, t.fg.copy(alpha = .2f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))))
                drawLine(t.fg.copy(alpha = .2f), Offset(0f, base), Offset(W, base), 1.dp.toPx())
                val x = 6.dp.toPx() + (W - 12.dp.toPx()) * f; val y = base - (base * .78f) * sin(PI * f).toFloat() * show.value
                drawCircle(accent.copy(alpha = .25f), 12.dp.toPx(), Offset(x, y)); drawCircle(Chalk, 6.dp.toPx(), Offset(x, y))
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Small("%02d:%02d".format(rise / 60, rise % 60)); Small("%02d:%02d".format(set / 60, set % 60)) }
        }
        Readout.NET -> { Big(v, 24); Bars(listOf(30, 50, 75, 100), Modifier.padding(top = 14.dp).height(44.dp), width = 14) }
        Readout.RAIN -> {
            Big(v)
            val hours = kit.atmos?.weather?.hourRain.orEmpty(); val now = LocalTime.now().hour
            Bars((now until now + 6).map { hours.getOrNull(it) ?: 0 }, Modifier.padding(top = 10.dp).height(40.dp), color = wetAccent())
        }
        else -> {
            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(t.fg.copy(alpha = .08f)), Alignment.Center) { LineIcon(readoutIcon(r), size = 13.dp, color = t.dim, stroke = 2f) }
            }
            Big(v, 30); Bar(ringLevel(r, v), Modifier.padding(top = 12.dp))
        }
    }
}

/** [n] cells lit up to [k], popping in one after the other, the end ones rounded off. */
@Composable
private fun Cells(k: Float, n: Int, modifier: Modifier) {
    val t = LocalTokens.current; val accent = splitAccent(); val show = intro(900, 700)
    val lit = (k * n + .001f).toInt().coerceIn(0, n)
    Canvas(modifier.fillMaxWidth().height(22.dp)) {
        val gap = 3.dp.toPx(); val w = (size.width - gap * (n - 1)) / n
        repeat(n) { i ->
            val p = ((show.value * n) - i).coerceIn(0f, 1f)
            drawRoundRect(if (i < lit) accent.copy(alpha = .15f + .85f * p) else t.fg.copy(alpha = .06f), Offset(i * (w + gap), 0f), Size(w, size.height), CornerRadius(if (i == 0 || i == n - 1) 8.dp.toPx() else 4.dp.toPx()))
        }
    }
}

@Composable
private fun Bar(k: Float, modifier: Modifier) {
    val t = LocalTokens.current; val accent = splitAccent(); val show = intro(900, 900)
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(t.fg.copy(alpha = .07f), cornerRadius = r)
        drawRoundRect(accent, size = Size(size.width * k.coerceIn(0f, 1f) * show.value, size.height), cornerRadius = r)
    }
}

/** Bars that grow in from the bottom, [lit] in the accent and the rest soft; [width] fixes their width instead of sharing the row. */
@Composable
private fun Bars(values: List<Int>, modifier: Modifier, lit: Int? = null, width: Int? = null, color: Color? = null) {
    val t = LocalTokens.current; val accent = splitAccent(); val show = intro(900, 700)
    val top = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Canvas(modifier.fillMaxWidth()) {
        val gap = if (width != null) 5.dp.toPx() else 3.dp.toPx()
        val w = width?.dp?.toPx() ?: ((size.width - gap * (values.size - 1)) / values.size.coerceAtLeast(1))
        values.forEachIndexed { i, v ->
            val h = size.height * (v.toFloat() / top).coerceAtLeast(.06f) * ((show.value * values.size) - i * .6f).coerceIn(0f, 1f)
            val c = color ?: if (lit == null || i == lit) accent else t.fg.copy(alpha = .16f)
            drawRoundRect(c, Offset(i * (w + gap), size.height - h), Size(w, h), CornerRadius(3.dp.toPx()))
        }
    }
}

/** The widget picker over SPLIT: every readout drawn as its widget; a tap puts it in [slot]. */
@Composable
internal fun WidgetPicker(kit: HomeKit, slot: Int, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val t = LocalTokens.current; val pt = LocalPt.current; val accent = splitAccent()
    val shown = kit.s.slotsOf(HomeStyle.SPLIT).getOrNull(slot)
    val choices = remember { Drawn + Readout.entries.filter { it !in Drawn } }
    val up = intro(0, 450)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = up.value }.background(Color.Black.copy(alpha = .6f))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close") { onDone() })
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { translationY = (1f - up.value) * size.height }
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(t.fg.copy(alpha = .09f).compositeOver(t.bg))
            .windowInsetsPadding(WindowInsets.navigationBars).padding(start = 16.dp, end = 16.dp, top = 12.dp).testTag("splitPicker")) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 4.dp).clip(CircleShape).background(t.fg.copy(alpha = .3f)))
            Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp), Arrangement.SpaceBetween) {
                HudText(if (slot == 0) (if (pt) "WIDGET DA ESQUERDA" else "LEFT WIDGET") else if (pt) "WIDGET DA DIREITA" else "RIGHT WIDGET", size = 7.5.sp, color = t.dim, spacing = 0.24.em, raw = true)
                HudText(if (pt) "TOQUE EM UM" else "TAP ONE", size = 7.5.sp, color = t.dim, spacing = 0.24.em, raw = true)
            }
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxWidth().height(460.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
                items(choices, key = { it.name }) { r ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.fillMaxWidth().then(if (r == shown) Modifier.clip(RoundedCornerShape(24.dp)).background(accent).padding(2.dp) else Modifier)) {
                            SplitWidget(kit, r, Modifier.fillMaxWidth())
                            // the sample only shows; the tap picks it
                            Tap("Show ${title(r)} here") { kit.update { it.pickHomeSlot(HomeStyle.SPLIT, slot, r) }; onDone() }
                        }
                        HudText(title(r), size = 7.sp, color = if (r == shown) accent else t.dim, spacing = 0.2.em)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.Tap(label: String, onClick: () -> Unit) = HudButton(onClick, Modifier.matchParentSize(), label = label) {}
