package dev.tachyon.sentinel.ui.sheets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.IconStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.tachyon.sentinel.ui.theme.Gap

private val mono = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** SIGNALS: the notification panel that drops from the top. */
@Composable
fun SignalsPanel(
    signals: List<Signal>, apps: List<AppEntry>, s: Settings, icon: (String) -> ImageBitmap?,
    onOpen: (Signal) -> Unit, onClear: () -> Unit, onClose: () -> Unit, onDismiss: (Signal) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val pm = LocalContext.current.packageManager
    val t = LocalTokens.current; val accent = LocalAccent.current
    val motion = LocalMotion.current
    val drop = remember { Animatable(if (motion) 1f else 0f) }
    LaunchedEffect(Unit) { drop.animateTo(0f, tween(400, easing = CubicBezierEasing(.2f, .8f, .2f, 1f))) }
    val appFor = remember(apps) { apps.associateBy { it.pkg to it.userId } }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close signals", onClick = onClose))
        Column(
            Modifier.fillMaxWidth().graphicsLayer { translationY = -size.height * drop.value }.background(t.panel)
                .pointerInput(Unit) { detectTapGestures { } }
                .drawBehind { drawLine(t.line(.35f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                .statusBarsPadding().padding(start = Gap.Page, end = Gap.Page, top = Gap.L, bottom = Gap.M),
            verticalArrangement = Arrangement.spacedBy(Gap.M),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                    HudText("SIGNALS", size = 18.sp, display = true, spacing = 0.08.em)
                    Caption("${signals.size.toString().padStart(2, '0')} ACTIVE", color = accent)
                }
                HudButton(onClear, Modifier.brackets(t.fg)) { HudText("CLEAR", Modifier.padding(horizontal = Gap.L), color = t.soft, spacing = 0.25.em) }
            }
            if (signals.isEmpty()) Caption("NO ACTIVE SIGNALS", Modifier.padding(vertical = Gap.L))
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(signals, key = { it.key }) { sig ->
                    val app = appFor[sig.pkg to sig.userId]
                    val name = app?.label(s) ?: sig.app.ifBlank { sig.pkg }.uppercase()
                    // swipe sideways past a third of the width to dismiss; a shorter swipe springs back
                    val dx = remember { Animatable(0f) }
                    HudButton({ onOpen(sig) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .graphicsLayer { translationX = dx.value; alpha = 1f - (abs(dx.value) / size.width).coerceIn(0f, 1f) }
                        .pointerInput(sig.key) {
                            detectHorizontalDragGestures(
                                onDragEnd = { scope.launch {
                                    if (abs(dx.value) > size.width / 3f) { dx.animateTo(sign(dx.value) * size.width); onDismiss(sig) } else dx.animateTo(0f)
                                } },
                                onDragCancel = { scope.launch { dx.animateTo(0f) } },
                            ) { change, d -> change.consume(); scope.launch { dx.snapTo(dx.value + d) } }
                        }
                        .drawBehind { drawLine(t.line(.1f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }) {
                        Row(Modifier.fillMaxWidth().padding(vertical = Gap.S), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).border(1.dp, accent), Alignment.Center) {
                                val bmp by produceState<ImageBitmap?>(null, app?.key, sig.pkg) { value = withContext(Dispatchers.IO) {
                                    // apps without a launcher entry (screenshots, system) still have an icon
                                    app?.let { icon(it.key) } ?: runCatching { pm.getApplicationIcon(sig.pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                                } }
                                bmp?.let { Image(it, null, Modifier.size(22.dp), colorFilter = if (s.iconStyle == IconStyle.MONO) mono else null) }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                                HudText(name, size = 12.sp, display = true, spacing = 0.06.em)
                                HudText(if (s.previews) listOf(sig.title, sig.text).filter { it.isNotBlank() }.joinToString(" — ") else "CONTENT HIDDEN",
                                    size = 11.sp, color = t.dim, spacing = 0.02.em, maxLines = 2)
                            }
                            HudButton({ onDismiss(sig) }, Modifier.size(44.dp), label = "Dismiss $name") { LineIcon(Icons.CLOSE, size = 14.dp, color = t.dim) }
                        }
                    }
                }
            }
            HudButton(onClose, Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                    LineIcon(Icons.UP, size = 14.dp, color = t.dim); Caption("CLOSE")
                }
            }
        }
    }
}

