package dev.tachyon.sentinel.ui.sheets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import dev.tachyon.sentinel.ui.inkSurface
import dev.tachyon.sentinel.ui.home.notchEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.agoText
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.OnBlock
import dev.tachyon.sentinel.ui.home.Chalk
import dev.tachyon.sentinel.ui.home.Night
import dev.tachyon.sentinel.ui.home.intro
import dev.tachyon.sentinel.ui.onColor
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalPt
import dev.tachyon.sentinel.ui.theme.LocalTokens

/**
 * SHEET, SIGNALS in the SPLIT home's look: the count on a card in the accent, PEOPLE and APPS either side of a round CLEAR ALL,
 * then a dark sheet with what needs you on cards (tap one for its action) and the rest one line per app.
 */
@Composable
internal fun SheetSignals(
    signals: List<Signal>, now: Long, nameOf: (Signal) -> String, iconOf: (Signal) -> ImageBitmap?, update: UpdateCard?,
    notes: List<String>, onOpen: (Signal) -> Unit, onDismiss: (Signal) -> Unit, onClear: () -> Unit, onClose: () -> Unit,
    onCopyCode: (Signal) -> Unit, onCallBack: (Signal) -> Unit, onNote: () -> Unit, onClearNote: (Int) -> Unit,
) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val pt = LocalPt.current
    var only by remember { mutableStateOf<Boolean?>(null) }  // true: people only, false: apps only
    var open by remember { mutableStateOf<String?>(null) }
    val live = signals.filter { !it.summary }
    val (need, rest) = live.partition { it.missed || it.code.isNotEmpty() || it.replies != null }
    val apps = rest.groupBy { "${it.pkg}/${it.userId}" }.values.map { it.sortedByDescending { s -> s.time } }
    val drop = intro(0, 600); val band = intro(200, 450); val rise = intro(300, 650)
    Column(Modifier.fillMaxSize().background(t.bg).testTag("sheetSignals")) {
        Box(Modifier.fillMaxWidth().graphicsLayer { translationY = -(1f - drop.value) * size.height }) {
            OnBlock(accent) {
                val ink = LocalTokens.current
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)).background(accent).statusBarsPadding()
                    .padding(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 26.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            HudText(if (pt) "Sinais" else "Signals", size = 13.sp, spacing = 0.em, raw = true, style = TextStyle(fontWeight = FontWeight.Bold))
                            HudText(if (pt) "Pelo que pedem de você" else "Sorted by what they need", size = 11.sp, color = ink.dim, spacing = 0.em, raw = true)
                        }
                        Round(Lucide.PENCIL, "Quick note", ink.fg, onNote)
                        Spacer(Modifier.width(6.dp))
                        Round(Icons.CLOSE, "Close signals", ink.fg, onClose)
                    }
                    HudText(if (pt) "ESPERANDO" else "WAITING", Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp), size = 7.5.sp, color = ink.dim, spacing = 0.2.em, raw = true)
                    Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
                        HudText("${live.size}".padStart(2, '0'), size = 64.sp, display = true, spacing = (-0.05).em, raw = true)
                        HudText(if (pt) " SINAIS" else " SIGNALS", Modifier.padding(bottom = 10.dp), size = 18.sp, color = ink.dim, display = true, spacing = 0.em, raw = true)
                    }
                }
            }
            Row(Modifier.align(Alignment.BottomCenter).offset(y = 11.dp).height(22.dp).clip(RoundedCornerShape(11.dp)).background(Night).padding(horizontal = 10.dp),
                Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                LineIcon(Lucide.USER, size = 10.dp, color = Chalk, stroke = 2f)
                HudText(if (pt) "${need.size} PRECISAM DE VOCÊ" else "${need.size} NEED YOU", size = 7.5.sp, color = Chalk, spacing = 0.14.em, raw = true)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp).graphicsLayer { alpha = band.value; scaleX = .9f + .1f * band.value; scaleY = scaleX },
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Pill(if (pt) "PESSOAS" else "PEOPLE", Lucide.USER, only == true) { only = if (only == true) null else true }
            HudButton(onClear, Modifier.size(44.dp).clip(CircleShape).background(Chalk).testTag("sheetClearAll"), label = "Clear all") {
                Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Icons.CHECK, size = 18.dp, color = Night, stroke = 2.5f) }
            }
            Pill(if (pt) "APPS" else "APPS", Lucide.INBOX, only == false) { only = if (only == false) null else false }
        }
        val black = dev.tachyon.sentinel.ui.inkOn()
        val ground = if (black) t.bg else t.fg.copy(alpha = .07f).compositeOver(t.bg); val card = if (black) dev.tachyon.sentinel.ui.softFill() else t.fg.copy(alpha = .06f).compositeOver(ground)
        Box(Modifier.fillMaxWidth().weight(1f).graphicsLayer { translationY = (1f - rise.value) * size.height }
            .then(if (black) Modifier.notchEdge(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), t.edgeTop) else Modifier)
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(ground)) {
            Box(Modifier.align(Alignment.TopCenter).size(64.dp, 16.dp).clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)).background(t.bg), Alignment.Center) {
                Box(Modifier.size(26.dp, 3.dp).clip(CircleShape).background(t.fg.copy(alpha = .35f)))
            }
            val people = only != false; val others = only != true
            val empty = live.isEmpty() && notes.isEmpty() && update == null
            if (empty) Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(accent), Alignment.Center) { LineIcon(Icons.CHECK, size = 26.dp, color = onColor(accent), stroke = 2.5f) }
                HudText(if (pt) "Tudo limpo" else "All clear", size = 18.sp, display = true, spacing = 0.em, raw = true)
                HudText(if (pt) "NADA ESPERANDO" else "NOTHING WAITING", size = 7.5.sp, color = t.dim, spacing = 0.22.em, raw = true)
            }
            else LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 16.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 26.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                update?.let { u -> item(key = "update") { UpdateLine(u, card) } }
                notes.forEachIndexed { i, note -> item(key = "note$i") { NoteLine(note, card) { onClearNote(i) } } }
                if (people && need.isNotEmpty()) {
                    item(key = "needHead") { Head(if (pt) "PRECISAM DE VOCÊ" else "NEEDS YOU", need.size) }
                    items(need, key = { "need:" + it.key }) { sig ->
                        NeedCard(sig, nameOf(sig), iconOf(sig), agoText(now, sig.time), sig.key == open, card, { open = if (open == sig.key) null else sig.key }, onOpen, onDismiss, onCopyCode, onCallBack)
                    }
                }
                if (others && apps.isNotEmpty()) {
                    item(key = "restHead") { Head(if (pt) "O RESTO" else "THE REST", apps.size) }
                    items(apps, key = { "app:" + it.first().key }) { group -> AppLine(group, nameOf(group.first()), iconOf(group.first()), card, onOpen) { group.forEach(onDismiss) } }
                }
            }
        }
    }
}

@Composable
private fun Round(icon: String, label: String, ink: Color, onClick: () -> Unit) =
    HudButton(onClick, Modifier.size(34.dp).clip(CircleShape).background(ink.copy(alpha = .1f)), label = label) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(icon, size = 15.dp, color = ink, stroke = 2f) }
    }

@Composable
private fun Pill(text: String, icon: String, on: Boolean, onClick: () -> Unit) =
    HudButton(onClick, Modifier.width(140.dp).height(44.dp).then(if (on) Modifier.clip(RoundedCornerShape(22.dp)).background(Chalk) else if (dev.tachyon.sentinel.ui.inkOn()) Modifier.inkSurface(RoundedCornerShape(22.dp), dev.tachyon.sentinel.ui.softFill()) else Modifier.clip(RoundedCornerShape(22.dp)).background(Chalk.copy(alpha = .1f).compositeOver(Night))), label = text) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            LineIcon(icon, size = 13.dp, color = if (on) Night else Chalk, stroke = 2f)
            HudText(text, size = 9.sp, color = if (on) Night else Chalk, spacing = 0.2.em, raw = true)
        }
    }

@Composable
private fun Head(text: String, n: Int) = Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) {
    HudText(text, size = 7.5.sp, color = LocalTokens.current.dim, spacing = 0.24.em, raw = true)
    HudText("$n", size = 7.5.sp, color = LocalTokens.current.dim, spacing = 0.24.em, raw = true)
}

@Composable
private fun Face(icon: ImageBitmap?, name: String, size: androidx.compose.ui.unit.Dp) =
    Box(Modifier.size(size).clip(CircleShape).background(LocalTokens.current.fg.copy(alpha = .1f)), Alignment.Center) {
        if (icon != null) Image(icon, name, Modifier.fillMaxSize())
        else HudText(name.take(1), size = (size.value * .34f).sp, display = true, spacing = 0.em, raw = true)
    }

/** What needs you: who, what and when; open, it shows its one action and a dismiss. */
@Composable
private fun NeedCard(
    sig: Signal, name: String, icon: ImageBitmap?, ago: String, opened: Boolean, card: Color, onToggle: () -> Unit,
    onOpen: (Signal) -> Unit, onDismiss: (Signal) -> Unit, onCopyCode: (Signal) -> Unit, onCallBack: (Signal) -> Unit,
) {
    val t = LocalTokens.current; val accent = LocalAccent.current; val pt = LocalPt.current
    val shape = RoundedCornerShape(22.dp)
    // open: a ring in the accent, the fill kept inside it so none shows past the corners
    val look = if (opened) Modifier.border(1.5.dp, accent, shape).padding(1.5.dp).clip(RoundedCornerShape(20.5.dp)).background(card) else Modifier.inkSurface(shape, card)
    HudButton(onToggle, Modifier.fillMaxWidth().then(look).testTag("need_${sig.key}"), label = sig.title.ifBlank { name }) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Face(icon, sig.title.ifBlank { name }, 40.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        HudText((sig.title.ifBlank { name }).uppercase() + if (sig.missed) (if (pt) " · PERDIDA" else " · MISSED") else "", Modifier.weight(1f), size = 8.5.sp, color = if (sig.missed) accent else t.fg, spacing = 0.18.em, raw = true)
                        HudText(ago, size = 7.sp, color = t.dim, spacing = 0.16.em, raw = true)
                    }
                    HudText(sig.text.ifBlank { name }, size = 11.5.sp, color = t.fg.copy(alpha = .8f), spacing = 0.em, raw = true, maxLines = if (opened) 4 else 1, scroll = false)
                }
            }
            if (opened) Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(6.dp)) {
                val (label, icon2, act) = when {
                    sig.code.isNotEmpty() -> Triple(if (pt) "COPIAR ${sig.code}" else "COPY ${sig.code}", Lucide.COPY, { onCopyCode(sig) })
                    sig.missed -> Triple(if (pt) "LIGAR DE VOLTA" else "CALL BACK", Lucide.CALL, { onCallBack(sig) })
                    else -> Triple(if (pt) "RESPONDER" else "REPLY", Lucide.REPLY, { onOpen(sig) })
                }
                HudButton(act, Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(18.dp)).background(accent).testTag("needAct"), label = label) {
                    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                        LineIcon(icon2, size = 13.dp, color = onColor(accent), stroke = 2f)
                        HudText(label, size = 8.sp, color = onColor(accent), spacing = 0.18.em, raw = true)
                    }
                }
                HudButton({ onDismiss(sig) }, Modifier.size(36.dp).clip(CircleShape).background(t.fg.copy(alpha = .08f)), label = "Dismiss") {
                    Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Icons.CLOSE, size = 13.dp, color = t.dim, stroke = 2f) }
                }
            }
        }
    }
}

/** One app's signals as one line: its newest, how many, and a dismiss for all of them. */
@Composable
private fun AppLine(group: List<Signal>, name: String, icon: ImageBitmap?, card: Color, onOpen: (Signal) -> Unit, onDismiss: () -> Unit) {
    val t = LocalTokens.current; val sig = group.first(); val n = group.sumOf { it.count }
    HudButton({ onOpen(sig) }, Modifier.fillMaxWidth().inkSurface(RoundedCornerShape(18.dp), card), label = name) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Face(icon, name, 30.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HudText(name.uppercase() + if (n > 1) " · $n" else "", size = 8.sp, spacing = 0.18.em, raw = true)
                HudText(sig.text.ifBlank { sig.title }, size = 10.5.sp, color = t.dim, spacing = 0.em, raw = true, scroll = false)
            }
            HudButton(onDismiss, Modifier.size(30.dp), label = "Dismiss") { Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Icons.CLOSE, size = 13.dp, color = t.dim, stroke = 2f) } }
        }
    }
}

@Composable
private fun NoteLine(note: String, card: Color, onClear: () -> Unit) {
    val t = LocalTokens.current; val pt = LocalPt.current
    Row(Modifier.fillMaxWidth().inkSurface(RoundedCornerShape(18.dp), card).padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            HudText(if (pt) "NOTA" else "NOTE", size = 7.sp, color = LocalAccent.current, spacing = 0.22.em, raw = true)
            HudText(note, size = 11.5.sp, spacing = 0.em, raw = true, maxLines = 3, scroll = false)
        }
        HudButton(onClear, Modifier.size(30.dp), label = "Clear note") { Box(Modifier.fillMaxSize(), Alignment.Center) { LineIcon(Icons.CLOSE, size = 13.dp, color = t.dim, stroke = 2f) } }
    }
}

@Composable
private fun UpdateLine(u: UpdateCard, card: Color) {
    val t = LocalTokens.current; val accent = LocalAccent.current
    Column(Modifier.fillMaxWidth().inkSurface(RoundedCornerShape(18.dp), card).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HudText(u.title ?: "SENTINEL ${u.version} · ${u.updated}", size = 8.sp, color = accent, spacing = 0.2.em, raw = u.title == null)
        u.lines.forEach { HudText(it, size = 9.sp, spacing = 0.14.em) }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(6.dp)) {
            HudButton(u.onChangelog, Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(17.dp)).background(accent), label = u.primary) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { HudText(u.primary, size = 8.sp, color = onColor(accent), spacing = 0.16.em) }
            }
            HudButton(u.onRead, Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(17.dp)).background(t.fg.copy(alpha = .08f)), label = u.secondary) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { HudText(u.secondary, size = 8.sp, spacing = 0.16.em) }
            }
        }
    }
}
