package dev.tachyon.sentinel.ui.home

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.VideoLook
import dev.tachyon.sentinel.data.clockText
import dev.tachyon.sentinel.data.tr
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.blink
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.theme.LocalMotion
import dev.tachyon.sentinel.ui.theme.LocalTokens
import dev.tachyon.sentinel.ui.theme.fill2
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// The video players. Android doesn't let one app see another's moving picture, so each look frames the picture the
// video app shares for what's playing: its thumbnail, a new one for every video.

/** The video player in the look picked for video. */
@Composable
internal fun ColumnScope.VideoBody(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean, look: VideoLook) = when (look) {
    VideoLook.CLASSIC -> ClassicVideo(track, onMedia, onOpen, onClose, s, preview)
    VideoLook.TILES -> TilesPlayer(track, onMedia, onOpen, onClose, s, preview, video = true)
    VideoLook.DRIVE_IN -> DriveInPlayer(track, onMedia, onOpen, onClose, preview)
    VideoLook.CONTROL_ROOM -> ControlRoomPlayer(track, onMedia, onOpen, onClose, s, preview)
    VideoLook.HOLOGRAM -> HologramPlayer(track, onMedia, onOpen, onClose, preview)
    VideoLook.CRT -> CrtPlayer(track, onMedia, onOpen, onClose, preview)
    VideoLook.VIEWFINDER -> ViewfinderPlayer(track, onMedia, onOpen, onClose, s, preview)
}

private fun h(n: Int): Float { val x = sin(n * 127.1 + 311.7) * 43758.5453; return (x - floor(x)).toFloat() }
/** Hours, minutes, seconds and frames, like a camera's timecode. */
internal fun timecode(ms: Long) = "%02d:%02d:%02d:%02d".format(ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60, ms % 1000 * 24 / 1000)

/** A clock in ms that runs on every frame while the video plays (for flicker and stars), still when motion is off. */
@Composable
private fun frameClock(running: Boolean): Float {
    val go = running && LocalMotion.current
    val t by produceState(0f, go) { if (go) { val start = SystemClock.uptimeMillis(); while (true) withFrameNanos { value = (SystemClock.uptimeMillis() - start).toFloat() } } }
    return t
}

private fun DrawScope.picture(art: ImageBitmap?, x: Float, y: Float, w: Float, hh: Float, filter: ColorFilter? = null, alpha: Float = 1f) {
    if (art == null) { drawRect(Brush.linearGradient(listOf(Color(0xFF2B1D4A), Color(0xFFE3736B)), Offset(x, y), Offset(x + w, y + hh)), Offset(x, y), Size(w, hh), alpha); return }
    // cropped to fill, like ContentScale.Crop
    val k = max(w / art.width, hh / art.height); val sw = (w / k).toInt(); val sh = (hh / k).toInt()
    drawImage(art, IntOffset((art.width - sw) / 2, (art.height - sh) / 2), IntSize(sw, sh), IntOffset(x.toInt(), y.toInt()), IntSize(w.toInt(), hh.toInt()), alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.Medium)
}

@Composable
private fun SeekLine(track: Track, at: Long, preview: Boolean, color: Color, height: androidx.compose.ui.unit.Dp = 4.dp) {
    Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        Progress(track.progress(at), track.seeker(preview))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Caption(clockText(at)); if (track.duration > 0) Caption(clockText(track.duration)) }
    }
}

@Composable
private fun VideoTitle(track: Track, color: Color = LocalTokens.current.fg) = Column(verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
    HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 17.sp, display = true, color = color, spacing = 0.02.em, maxLines = 2, raw = true)
    if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = color.copy(alpha = .65f), spacing = 0.15.em, maxLines = 1, raw = true)
}

// ---------- CLASSIC, as it was

@Composable
private fun ColumnScope.ClassicVideo(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) =
    ClassicPlayer(track, true, onMedia, onOpen, onClose, s, preview)

// ---------- DRIVE-IN

/** A drive-in at night: the picture plays on the outdoor screen under the stars, and the car radio is the control panel. */
@Composable
private fun ColumnScope.DriveInPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, preview: Boolean) {
    val t = LocalTokens.current; val a = LocalAccent.current; val b = fill2()
    val at = rememberElapsed(track); val art = remember(track.art) { track.art?.asImageBitmap() }; val time = frameClock(track.playing)
    LookHeader(track, onClose)
    Canvas(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(22.dp)).testTag("driveIn")) {
        val w = size.width; val hh = size.height; val dp = density
        drawRect(Brush.verticalGradient(listOf(Color(0xFF05070F), Color(0xFF141020))))
        for (i in 0 until 70) drawCircle(Color.White.copy(alpha = .2f + .3f * kotlin.math.abs(sin(time * .001f + i))), .7f * dp, Offset(h(i) * w, h(i + 4) * hh * .45f))
        drawCircle(Color(0xFFE9E3D4), 8 * dp, Offset(w * .82f, 16 * dp))
        val sx = 24 * dp; val sw = w - 48 * dp; val sh = sw * 9 / 16; val sy = 30 * dp
        drawRect(Color(0xFF1B1A22), Offset(sx + 30 * dp, sy + sh), Size(6 * dp, 90 * dp)); drawRect(Color(0xFF1B1A22), Offset(sx + sw - 36 * dp, sy + sh), Size(6 * dp, 90 * dp))
        drawRect(Color(0xFFE8E4DC), Offset(sx - 5 * dp, sy - 5 * dp), Size(sw + 10 * dp, sh + 10 * dp))
        picture(art, sx, sy, sw, sh, alpha = if (track.playing) 1f else .55f)
        drawRect(Brush.radialGradient(listOf(Color(0x24F0C8AA), Color.Transparent), Offset(w / 2, sy + sh), w * .7f), Offset(0f, sy + sh), Size(w, hh))
        listOf(100f, 220f).forEach { x -> drawRect(Color(0xFF16151C), Offset(x / 360 * w, hh - 96 * dp), Size(3 * dp, 60 * dp)); drawRect(Color(0xFF16151C), Offset(x / 360 * w - 5 * dp, hh - 104 * dp), Size(13 * dp, 10 * dp)) }
        for ((x, y, cw) in listOf(Triple(14f, 66f, 96f), Triple(130f, 56f, 104f), Triple(252f, 68f, 96f))) {
            val k = w / 360
            drawRoundRect(Color(0xFF07070A), Offset(x * k, hh - y * dp), Size(cw * k, 40 * dp), CornerRadius(14 * dp))
            drawRoundRect(Color(0xFF07070A), Offset((x + 14) * k, hh - (y + 16) * dp), Size((cw - 34) * k, 24 * dp), CornerRadius(12 * dp))
        }
        drawPath(Path().apply { moveTo(0f, hh); lineTo(0f, hh - 30 * dp); quadraticTo(w / 2, hh - 54 * dp, w, hh - 30 * dp); lineTo(w, hh); close() }, Color(0xFF0C0B10))
    }
    // the car radio
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFF24201C), Color(0xFF161412)))).padding(16.dp), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF101A14)).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
            HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 13.sp, color = b, spacing = 0.06.em, raw = true)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                HudText(track.artist.uppercase(), size = 10.sp, color = b.copy(alpha = .8f), spacing = .06.em, raw = true)
                HudText("${clockText(at)}${if (track.duration > 0) " / " + clockText(track.duration) else ""}", size = 10.sp, color = b.copy(alpha = .8f), spacing = .06.em)
            }
        }
        Progress(track.progress(at), track.seeker(preview))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
            for (act in listOf(MediaAction.PREV, MediaAction.TOGGLE, MediaAction.NEXT)) {
                val (path, lab) = act.icon(track.playing)
                HudButton({ onMedia(act) }, Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(8.dp)).background(Brush.verticalGradient(listOf(Color(0xFF3A3530), Color(0xFF2A2622)))), label = lab) {
                    LineIcon(path, size = 16.dp, color = Color(0xFFD8D0C4), fill = true)
                }
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF4A443E), Color(0xFF24201C)))))
        }
    }
    OpenApp(track, onOpen)
}

// ---------- CONTROL ROOM

/** A broadcast control room: PROGRAM plays it with an ON AIR light, camera monitors show other crops; CUT skips, TAKE pauses and the T-bar seeks. */
@Composable
private fun ColumnScope.ControlRoomPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current
    val at = rememberElapsed(track); val art = remember(track.art) { track.art?.asImageBitmap() }
    LookHeader(track, onClose)
    Monitor(Modifier.fillMaxWidth().aspectRatio(16 / 9f), "PROGRAM · ${timecode(at)}") {
        Canvas(Modifier.fillMaxSize()) { picture(art, 0f, 0f, size.width, size.height) }
        HudText("ON AIR", Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(3.dp)).background(if (track.playing) Color(0xFFDD2222) else Color(0xFF333333)).padding(horizontal = 7.dp, vertical = 3.dp), size = 8.sp, color = Color.White, spacing = .2.em)
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Monitor(Modifier.weight(1.4f).aspectRatio(16 / 9f), if (track.next.isNotBlank()) "NEXT · ${track.next.uppercase()}" else "PREVIEW", Color(0xFF22AA66)) {
            Canvas(Modifier.fillMaxSize()) { picture(art, 0f, 0f, size.width, size.height, ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.3f) })) }
        }
        for ((i, lab) in listOf("CAM 2", "CAM 3").withIndex()) Monitor(Modifier.weight(1f).aspectRatio(16 / 9f), lab) {
            Canvas(Modifier.fillMaxSize()) {
                val k = 1.7f + i * .4f; val w = size.width * k; val hh = size.height * k
                picture(art, -(w - size.width) * (.3f + .4f * i), -(hh - size.height) * .4f, w, hh, if (i == 0) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null)
            }
        }
    }
    VideoTitle(track)
    Row(Modifier.fillMaxWidth().height(116.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1C1C1F)).padding(12.dp), Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                MixKey("BACK", Color(0xFF333333), Modifier.weight(1f), "Previous") { onMedia(MediaAction.PREV) }
                MixKey("CUT", Color(0xFFAA3333), Modifier.weight(1f), "Next") { onMedia(MediaAction.NEXT) }
            }
            Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                MixKey(if (track.playing) "TAKE · HOLD" else "TAKE · AIR", Color(0xFF22AA66), Modifier.weight(1f), if (track.playing) "Pause" else "Play") { onMedia(MediaAction.TOGGLE) }
                MixKey("OPEN APP", Color(0xFF333333), Modifier.weight(1f), "Open ${track.app}", onOpen)
            }
        }
        Viz(s ?: Settings(), track.playing, Modifier.width(22.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Color(0xFF111111)), preview, bands = 16) { l, _, _ ->
            for (c in 0 until 2) { var v = 0f; for (i in c * 2 until c * 2 + 8) v += l[i]; v = min(1f, v / 8 * 1.4f); val n = 14; val cell = (size.height - 12) / n
                for (i in 0 until n) drawRect(if (i.toFloat() / n < v) (if (i > 11) Color(0xFFEE4444) else if (i > 8) Color(0xFFEECC33) else Color(0xFF33CC66)) else Color(0xFF222222),
                    Offset(2f + c * size.width / 2, size.height - 6 - (i + 1) * cell), Size(size.width / 2 - 4, cell - 2)) }
        }
        // the T-bar: pull it down the slot to seek
        val seek = track.seeker(preview)
        Box(Modifier.width(46.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Color(0xFF111111)).testTag("tbar").pointerInput(seek) {
            detectVerticalDragGestures { c, _ -> seek?.invoke(((c.position.y - 8.dp.toPx()) / (size.height - 16.dp.toPx())).coerceIn(0f, 1f)) }
        }) {
            Box(Modifier.align(Alignment.Center).width(4.dp).fillMaxHeight().padding(vertical = 8.dp).background(Color(0xFF333333)))
            Canvas(Modifier.fillMaxSize()) {
                val y = 8.dp.toPx() + track.progress(at) * (size.height - 32.dp.toPx())
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFDDDDDD), Color(0xFF999999)), y, y + 16.dp.toPx()), Offset(5.dp.toPx(), y), Size(36.dp.toPx(), 16.dp.toPx()), CornerRadius(4.dp.toPx()))
            }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Caption(clockText(at)); Caption("T-BAR SEEKS"); if (track.duration > 0) Caption(clockText(track.duration)) }
}

@Composable
private fun Monitor(modifier: Modifier, label: String, edge: Color = Color(0xFF222222), content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) =
    Box(modifier.clip(RoundedCornerShape(4.dp)).background(Color.Black).border(2.dp, edge, RoundedCornerShape(4.dp))) {
        content()
        HudText(label, Modifier.align(Alignment.BottomStart).padding(5.dp).background(Color.Black.copy(alpha = .65f)).padding(horizontal = 4.dp, vertical = 1.dp), size = 7.sp, color = Color.White, spacing = .14.em, raw = true)
    }

@Composable
private fun MixKey(text: String, color: Color, modifier: Modifier, label: String, onClick: () -> Unit) =
    HudButton(onClick, modifier.fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(color), label = label) { HudText(text, size = 9.sp, color = Color.White, spacing = .14.em) }

// ---------- HOLOGRAM

/** The picture floats as a hologram over a glowing emitter, tinted in the second accent, made of scanlines, flickering now and then. */
@Composable
private fun ColumnScope.HologramPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, preview: Boolean) {
    val b = fill2(); val at = rememberElapsed(track); val art = remember(track.art) { track.art?.asImageBitmap() }; val time = frameClock(track.playing)
    LookHeader(track, onClose)
    Canvas(Modifier.fillMaxWidth().height(300.dp).testTag("hologram")) {
        val dp = density; val w = size.width; val hh = size.height; val ew = w * .7f; val ex = w / 2; val ey = hh - 26 * dp
        val iw = w - 60 * dp; val ih = iw * 9 / 16; val ix = 30 * dp; val iy = 24 * dp
        drawPath(Path().apply { moveTo(ex - ew / 2 + 20 * dp, ey); lineTo(ix, iy + ih); lineTo(ix + iw, iy + ih); lineTo(ex + ew / 2 - 20 * dp, ey); close() }, Brush.verticalGradient(listOf(Color.Transparent, b.copy(alpha = .35f)), iy + ih, ey))
        for (i in 0 until 40) { val k = (h(i) + time * .00012f * (1 + h(i + 2))) % 1f; drawRect(b.copy(alpha = (1 - k) * .8f), Offset(ex + (h(i + 5) - .5f) * ew * (1 - k * .2f), ey - k * (ey - iy - ih)), Size(1.5f * dp, 1.5f * dp)) }
        val flick = if (track.playing) .75f + .25f * h((time / 80).toInt()) else .45f
        val glitch = if (track.playing && h((time / 400).toInt() + 7) > .9f) (h(time.toInt()) - .5f) * 14 * dp else 0f
        picture(art, ix + glitch, iy, iw, ih, ColorFilter.tint(b, BlendMode.Modulate), flick)
        clipRect(ix, iy, ix + iw, iy + ih) { var y = iy; while (y < iy + ih) { drawRect(Color.Black.copy(alpha = .45f), Offset(ix, y), Size(iw, 1.4f * dp)); y += 3 * dp } }
        drawRect(b.copy(alpha = .8f), Offset(ix, iy), Size(iw, ih), style = Stroke(dp))
        drawRect(b.copy(alpha = .7f), Offset(ix, iy + (time * .08f * dp) % ih), Size(iw, 1.5f * dp))
        drawOval(b.copy(alpha = .9f), Offset(ex - ew / 2, ey - 14 * dp), Size(ew, 28 * dp)); drawOval(Color(0xFF0B0B0C), Offset(ex - ew / 2 + 10 * dp, ey - 7 * dp), Size(ew - 20 * dp, 20 * dp))
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Gap.Xs)) {
        HudText(timecode(at), size = 10.sp, color = b, spacing = .16.em)
        HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 17.sp, display = true, color = b, spacing = 0.02.em, maxLines = 2, raw = true)
        if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), color = b.copy(alpha = .7f), spacing = 0.15.em, raw = true)
    }
    Progress(track.progress(at), track.seeker(preview))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.L, Alignment.CenterHorizontally)) {
        for (act in listOf(MediaAction.PREV, MediaAction.TOGGLE, MediaAction.NEXT)) {
            val (path, lab) = act.icon(track.playing)
            HudButton({ onMedia(act) }, Modifier.size(58.dp).clip(CircleShape).background(b.copy(alpha = .08f)).border(1.5.dp, b, CircleShape), label = lab) { LineIcon(path, size = 18.dp, color = b, fill = true) }
        }
    }
    OpenApp(track, onOpen)
}

// ---------- CRT TV

/** An old television: the picture inside a rounded tube with scanlines and a green channel number. Turn CHANNEL to skip, POWER to pause. */
@Composable
private fun ColumnScope.CrtPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, preview: Boolean) {
    val t = LocalTokens.current; val at = rememberElapsed(track); val art = remember(track.art) { track.art?.asImageBitmap() }
    val green = Color(0xFF7DFF8A)
    LookHeader(track, onClose)
    Canvas(Modifier.fillMaxWidth().height(30.dp)) {
        val c = Offset(size.width / 2, size.height)
        for (deg in listOf(-32.0, 28.0)) { val r = Math.toRadians(deg - 90); drawLine(Color(0xFF7A7268), c, c + Offset((kotlin.math.cos(r) * 46 * density).toFloat(), (kotlin.math.sin(r) * 46 * density).toFloat()), 2 * density) }
        drawArc(Color(0xFF2A2622), 180f, 180f, true, c - Offset(17 * density, 14 * density), Size(34 * density, 28 * density))
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2A2622), Color(0xFF1A1714)))).padding(16.dp), verticalArrangement = Arrangement.spacedBy(Gap.M)) {
        Box(Modifier.fillMaxWidth().aspectRatio(4 / 3f).clip(RoundedCornerShape(36.dp)).background(Color.Black)) {
            Canvas(Modifier.fillMaxSize()) {
                picture(art, 0f, 0f, size.width, size.height, ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.25f) }), if (track.playing) 1f else .45f)
                var y = 0f; while (y < size.height) { drawRect(Color.Black.copy(alpha = .2f), Offset(0f, y), Size(size.width, density)); y += 3 * density }
                drawRect(Brush.radialGradient(.55f to Color.Transparent, 1f to Color.Black.copy(alpha = .65f), center = center, radius = size.maxDimension * .65f))
            }
            HudText("CH 03", Modifier.align(Alignment.TopEnd).padding(16.dp), size = 20.sp, color = green, spacing = 0.em)
            HudText(timecode(at), Modifier.align(Alignment.BottomStart).padding(16.dp), size = 11.sp, color = green, spacing = .06.em)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Knob("CHANNEL", 0f) { onMedia(MediaAction.NEXT) }
            Knob(if (track.playing) "POWER · ON" else "POWER · OFF", if (track.playing) 40f else -40f, if (track.playing) "Pause" else "Play") { onMedia(MediaAction.TOGGLE) }
            Canvas(Modifier.weight(1f).height(44.dp)) { var x = 0f; while (x < size.width) { drawRect(Color.Black.copy(alpha = .3f), Offset(x, 0f), Size(2 * density, size.height)); x += 5 * density } }
        }
    }
    VideoTitle(track)
    SeekLine(track, at, preview, t.fg)
    HudButton({ onMedia(MediaAction.PREV) }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.2f), RoundedCornerShape(12.dp)), label = "Previous") { HudText("◀ LAST CHANNEL", size = 9.sp, spacing = .2.em) }
    OpenApp(track, onOpen)
}

@Composable
private fun Knob(label: String, turn: Float, description: String = label, onClick: () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    HudButton(onClick, Modifier.size(48.dp).graphicsLayer { rotationZ = turn }.clip(CircleShape).background(Brush.sweepGradient(listOf(Color(0xFF4A443C), Color(0xFF2C2823), Color(0xFF4A443C)))), label = description) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(4.dp, 12.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFD8CFC2)))
    }
    HudText(label, size = 7.sp, color = LocalTokens.current.dim, spacing = .2.em)
}

// ---------- VIEWFINDER

/** A camcorder's viewfinder over the picture: corner marks, a centre cross, a blinking dot, timecode and live levels. The red button plays and pauses; the W/T rocker skips. */
@Composable
private fun ColumnScope.ViewfinderPlayer(track: Track, onMedia: (MediaAction) -> Unit, onOpen: () -> Unit, onClose: () -> Unit, s: Settings?, preview: Boolean) {
    val t = LocalTokens.current; val at = rememberElapsed(track); val art = remember(track.art) { track.art?.asImageBitmap() }
    val pulse = blink(); val rec = Color(0xFFE2463F)
    LookHeader(track, onClose)
    Box(Modifier.fillMaxWidth().aspectRatio(4 / 5f).clip(RoundedCornerShape(14.dp)).background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            picture(art, 0f, 0f, size.width, size.height)
            val dp = density; val w = size.width; val hh = size.height; val s2 = 1.5f * dp; val e = 14 * dp; val l = 26 * dp
            for ((x, y, dx, dy) in listOf(listOf(e, e, 1f, 1f), listOf(w - e, e, -1f, 1f), listOf(w - e, hh - e, -1f, -1f), listOf(e, hh - e, 1f, -1f))) {
                drawLine(Color.White, Offset(x, y), Offset(x + dx * l, y), s2); drawLine(Color.White, Offset(x, y), Offset(x, y + dy * l), s2)
            }
            drawLine(Color.White, center - Offset(10 * dp, 0f), center + Offset(10 * dp, 0f), s2); drawLine(Color.White, center - Offset(0f, 10 * dp), center + Offset(0f, 10 * dp), s2)
            for (k in 1..2) { drawLine(Color.White.copy(alpha = .18f), Offset(w * k / 3, 0f), Offset(w * k / 3, hh), dp); drawLine(Color.White.copy(alpha = .18f), Offset(0f, hh * k / 3), Offset(w, hh * k / 3), dp) }
        }
        Row(Modifier.align(Alignment.TopStart).padding(start = 26.dp, top = 28.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).graphicsLayer { alpha = if (track.playing) pulse else 1f }.clip(CircleShape).background(rec)); Caption(if (track.playing) "PLAY" else "STBY", color = Color.White)
        }
        Caption(timecode(at), Modifier.align(Alignment.TopEnd).padding(end = 26.dp, top = 28.dp), color = Color.White)
        Viz(s ?: Settings(), track.playing, Modifier.align(Alignment.TopStart).padding(start = 26.dp, top = 50.dp).size(44.dp, 24.dp), preview, bands = 16) { l, _, _ ->
            for (c in 0 until 2) { var v = 0f; for (i in c * 3 until c * 3 + 8) v += l[i]; v = min(1f, v / 8 * 1.4f)
                for (i in 0 until 10) drawRect(if (i / 10f < v) (if (i > 7) Color(0xFFEE4444) else Color.White) else Color.White.copy(alpha = .25f), Offset(i * size.width / 10, c * size.height / 2), Size(size.width / 10 * .7f, size.height / 2 * .7f)) }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = 26.dp, end = 26.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            HudText(track.title.ifBlank { tr("UNKNOWN TRACK") }.uppercase(), size = 10.sp, color = Color.White, spacing = .16.em, raw = true)
            if (track.artist.isNotBlank()) HudText(track.artist.uppercase(), size = 9.sp, color = Color.White.copy(alpha = .7f), spacing = .16.em, raw = true)
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 26.dp, end = 26.dp, bottom = 12.dp)) { Progress(track.progress(at), track.seeker(preview)) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(Modifier.clip(RoundedCornerShape(20.dp)).border(1.5.dp, t.line(.2f), RoundedCornerShape(20.dp))) {
            HudButton({ onMedia(MediaAction.PREV) }, Modifier.height(44.dp).padding(horizontal = 16.dp), label = "Previous") { Caption("W ◀", color = t.fg) }
            HudButton({ onMedia(MediaAction.NEXT) }, Modifier.height(44.dp).padding(horizontal = 16.dp), label = "Next") { Caption("▶ T", color = t.fg) }
        }
        HudButton({ onMedia(MediaAction.TOGGLE) }, Modifier.size(66.dp).clip(CircleShape).border(3.dp, t.fg, CircleShape), label = if (track.playing) "Pause" else "Play") {
            Box(Modifier.align(Alignment.Center).size(if (track.playing) 22.dp else 44.dp).clip(RoundedCornerShape(if (track.playing) 5.dp else 22.dp)).background(rec))
        }
        Column(horizontalAlignment = Alignment.End) { Caption(clockText(at)); if (track.duration > 0) Caption(clockText(track.duration)) }
    }
    OpenApp(track, onOpen)
}
