package dev.tachyon.sentinel.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.Backdrop
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Wallpaper
import dev.tachyon.sentinel.ui.Backdrop as BackdropView
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.sheets.Update
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.motion
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

/** Wallpapers new in 1.1, tagged in the picker. */
private val fresh = setOf(Wallpaper.HORIZON, Wallpaper.PILLS, Wallpaper.STRATA, Wallpaper.SLABS, Wallpaper.DITHER, Wallpaper.MIST, Wallpaper.TRACE)
private val CardW = 160.dp
private val CardH = 346.dp

/**
 * WALLPAPER as its own page: phone-shaped previews with the clock and dock on top, swiped sideways like a phone's wallpaper
 * picker. The middle one grows, a tap picks one, APPLY sets it. DIM, BLUR and BACKDROP change every preview live.
 */
@Composable
fun WallpaperPicker(s: Settings, onUpdate: Update, onUpload: () -> Unit, image: File?, imageName: String?, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val t = LocalTokens.current; val accent = LocalAccent.current
    // the upload card first, then every pattern, then your own image once there is one
    val walls = remember(imageName) { listOf<Wallpaper?>(null) + Wallpaper.entries.filter { it != Wallpaper.CUSTOM || imageName != null } }
    var pick by remember { mutableStateOf(s.wallpaper) }
    val rail = rememberLazyListState(walls.indexOf(s.wallpaper).coerceAtLeast(0))
    val middle by remember { derivedStateOf {
        val info = rail.layoutInfo; val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
        info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: 0
    } }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(t.bg).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(Gap.Page, Gap.L), Arrangement.spacedBy(Gap.L), Alignment.CenterVertically) {
            HudButton(onClose, Modifier.size(44.dp).brackets(t.fg), label = "Back to settings") { LineIcon(Icons.LEFT) }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
                HudText("WALLPAPER", size = 18.sp, display = true, spacing = 0.08.em)
                Caption("${Wallpaper.entries.size - 1} PATTERNS · ${s.wallpaper.name} IN USE")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val side = (maxWidth - CardW) / 2
                LazyRow(Modifier.fillMaxWidth().testTag("wallRail"), rail, PaddingValues(horizontal = side, vertical = Gap.M), horizontalArrangement = Arrangement.spacedBy(Gap.M),
                    flingBehavior = rememberSnapFlingBehavior(rail, SnapPosition.Center)) {
                    itemsIndexed(walls) { i, w ->
                        val near = i == middle
                        val scale by animateFloatAsState(if (near) 1f else .9f, motion(), label = "card")
                        Column(Modifier.width(CardW).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (near) 1f else .55f },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                            val shape = RoundedCornerShape(16.dp)
                            HudButton({
                                if (w == null) onUpload() else pick = w
                                scope.launch { rail.animateScrollToItem(i) }
                            }, Modifier.size(CardW, CardH).clip(shape).border(if (w != null && w == pick) 2.dp else 1.dp, if (w != null && w == pick) t.fg else t.line(.18f), shape).testTag("wall_${w?.name ?: "UPLOAD"}"),
                                label = w?.name ?: "Upload your image") {
                                if (w == null) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                                    LineIcon(Icons.UPLOAD, size = 22.dp, color = t.dim); Caption("YOUR IMAGE")
                                } else {
                                    BackdropView(s.copy(wallpaper = w), image, 0)
                                    MiniHome(s)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S)) {
                                HudText(w?.name ?: "UPLOAD", size = 11.sp, spacing = 0.25.em)
                                if (w in fresh) HudText("NEW", size = 11.sp, color = accent, spacing = 0.2.em)
                            }
                        }
                    }
                }
            }
            // one mark per card, the middle one long
            Row(Modifier.fillMaxWidth().padding(vertical = Gap.S), Arrangement.spacedBy(Gap.Xs, Alignment.CenterHorizontally)) {
                walls.indices.forEach { i -> Box(Modifier.size(if (i == middle) 12.dp else 4.dp, 4.dp).background(if (i == middle) t.fg else t.line(.25f))) }
            }
            Column(Modifier.padding(horizontal = Gap.Page, vertical = Gap.M), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
                Pair2({ OptionGroup("DIM", choices(s.wpDim, 0f to "0%", .4f to "40%", .7f to "70%") { v -> onUpdate { it.copy(wpDim = v) } }, 3, it) },
                    { OptionGroup("BLUR", choices(s.wpBlur, 0 to "OFF", 4 to "SOFT", 12 to "HEAVY") { v -> onUpdate { it.copy(wpBlur = v) } }, 3, it) })
                OptionGroup("BACKDROP · OVER THE WALLPAPER", choices(s.backdrop, Backdrop.DOTS to "DOTS", Backdrop.LINES to "LINES", Backdrop.OFF to "OFF") { v -> onUpdate { it.copy(backdrop = v) } }, 3)
            }
        }
        val inUse = pick == s.wallpaper
        HudButton({ if (!inUse) onUpdate { it.copy(wallpaper = pick) } }, Modifier.fillMaxWidth().padding(Gap.Page, Gap.M).height(48.dp)
            .then(if (inUse) Modifier.border(1.dp, t.line(.2f)) else Modifier.background(t.fg)).testTag("wallApply")) {
            HudText(if (inUse) "${pick.name} · IN USE" else "APPLY ${pick.name}", color = if (inUse) t.dim else t.bg, spacing = 0.2.em)
        }
    }
    // a new image lands as CUSTOM: pick it too, so APPLY doesn't undo it
    LaunchedEffect(s.wallpaper) { if (s.wallpaper == Wallpaper.CUSTOM) pick = Wallpaper.CUSTOM }
}

/** A small home screen drawn over each preview, so a pattern is judged with the clock and dock on it. */
@Composable
private fun MiniHome(s: Settings) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxSize().padding(start = Gap.M, end = Gap.M, top = 20.dp, bottom = Gap.M)) {
        HudText("UNIT // ${s.unitId}", size = 6.sp, display = true, spacing = 0.08.em)
        Box(Modifier.fillMaxWidth().padding(top = 48.dp), Alignment.Center) { HudText("19:28", size = 30.sp, display = true, spacing = 0.em) }
        Box(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.Xs)) {
            repeat(5) { Box(Modifier.weight(1f).height(26.dp).background(t.bg.copy(alpha = .5f)).border(1.dp, t.line(.22f))) }
        }
    }
}
