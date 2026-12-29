package dev.tachyon.sentinel.ui.launch

import android.graphics.Matrix
import android.graphics.PathMeasure
import android.graphics.Region
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.StartStyle
import dev.tachyon.sentinel.data.StartStyle.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val InOut = CubicBezierEasing(.65f, 0f, .35f, 1f)
private val Out = CubicBezierEasing(.23f, 1f, .32f, 1f)
private val Land = CubicBezierEasing(.34f, 1.4f, .64f, 1f)
private val Rush = CubicBezierEasing(.55f, 0f, 1f, .45f)
private val Snap = CubicBezierEasing(.2f, 1f, .3f, 1f)
private val Burn = CubicBezierEasing(.45f, 0f, .55f, 1f)
private val Dawn = CubicBezierEasing(.4f, 0f, .2f, 1f)
private val Open = CubicBezierEasing(.5f, 0f, .3f, 1f)
private const val PIf = PI.toFloat()

/** How far one part has got at [t], from its [start] for its [length], through its curve. */
internal fun part(t: Float, start: Float, length: Float, curve: Easing = Out) = curve.transform(((t - start) / length).coerceIn(0f, 1f))
/** A steady random number from 0 to 1 for [n]: the same every frame and every start. */
private fun hash(n: Double): Float { val x = sin(n * 127.1 + 311.7) * 43758.5453; return (x - floor(x)).toFloat() }
private fun hash(n: Int) = hash(n.toDouble())
private fun Float.deg() = this * 180f / PIf
private fun al(x: Float) = x.coerceIn(0f, 1f)

/** A slice of the circle round the mark's middle, from [start] for [sweep] degrees: what has been drawn so far of a part. */
internal fun wedge(start: Float, sweep: Float) = Path().apply { moveTo(54f, 54f); arcTo(Rect(Offset(54f, 54f), 72f), start, sweep, false); close() }

/** The HORIZON mark on the 108 grid, worked out once: its three shapes, points spread inside them, points along their edges, and what each style keeps of them. */
class MarkKit(data: String) {
    class Seed(val x: Float, val y: Float, val band: Boolean, val i: Int)
    class Edge(val x: Float, val y: Float, val sub: Int)
    class Shard(val tri: Path, val c: Offset, val dx: Float, val dy: Float, val rot: Float, val d: Float)

    val band: Path; val top: Path; val low: Path
    val parts: List<Path>
    val all: Path
    val inside: List<Seed>
    val edges: List<Edge>
    /** For STARS: every few edge points, and which of them join up. */
    val nodes: List<Int>
    val links: List<Pair<Int, Int>>
    /** For VECTOR: the points the pen clicks. */
    val anchors: List<Int>
    /** For COMET: when the comet passes each inside point. */
    val passes: List<Float>
    val shards: List<Shard>

    init {
        val shapes = data.split('Z').filter { it.isNotBlank() }.map { PathParser().parsePathString(it + "Z").toPath().apply { fillType = PathFillType.EvenOdd } }
        band = shapes[0]; top = shapes[1]; low = shapes[2]; parts = listOf(top, low, band)
        all = Path().apply { fillType = PathFillType.EvenOdd; parts.forEach { addPath(it) } }
        // regions at 16× answer "is this point inside the mark?" closely enough
        val zoom = Matrix().apply { setScale(16f, 16f) }
        val clip = Region(0, 0, 108 * 16, 108 * 16)
        val areas = parts.map { p -> Region().apply { setPath(android.graphics.Path(p.asAndroidPath()).apply { transform(zoom) }, clip) } }
        fun hit(x: Float, y: Float) = areas.indexOfFirst { it.contains((x * 16).roundToInt(), (y * 16).roundToInt()) }
        val rnd = Random(7)
        inside = buildList { var n = 0; while (n < 9000 && size < 520) { n++; val x = 10 + rnd.nextFloat() * 88; val y = 20 + rnd.nextFloat() * 64; val h = hit(x, y); if (h >= 0) add(Seed(x, y, h == 2, size)) } }
        edges = buildList {
            var sub = 0; val pos = FloatArray(2)
            for (p in parts) { val m = PathMeasure(p.asAndroidPath(), false)
                do { var l = 0f; while (l <= m.length) { m.getPosTan(l, pos, null); add(Edge(pos[0], pos[1], sub)); l += .5f }; sub++ } while (m.nextContour()) }
        }
        val stride = ceil(edges.size / 74f).toInt()
        nodes = edges.indices.filter { it % stride == 0 }
        links = buildList {
            nodes.forEachIndexed { j, n ->
                val m = nodes.getOrNull(j + 1)
                if (m != null && edges[m].sub == edges[n].sub) add(j to j + 1)
                else { val f = nodes.indexOfFirst { edges[it].sub == edges[n].sub }; if (f < j && hypot(edges[nodes[f]].x - edges[n].x, edges[nodes[f]].y - edges[n].y) < 6) add(j to f) }
            }
        }
        anchors = buildSet { add(0); add(edges.size - 1); for (i in 1 until edges.size) if (edges[i].sub != edges[i - 1].sub) { add(i - 1); add(i) }; repeat(24) { add(it * edges.size / 24) } }.sorted()
        passes = inside.map { p ->
            if (p.band) { val dx = p.x - 54; val dy = p.y - 56; val lx = dx * cos(.3f) - dy * sin(.3f); val ly = dx * sin(.3f) + dy * cos(.3f)
                1250 + (((atan2(ly / 12, lx / 46) - PIf) / (2 * PIf)) % 1 + 1) % 1 * 600 }
            else 450 + (((atan2(p.y - 54, p.x - 54).deg() - 155) % 360 + 360) % 360) / 360 * 800
        }
        shards = buildList {
            val w = 11f; val h = 64f / 6
            for (c in 0 until 8) for (r in 0 until 6) {
                val x = 10 + c * w; val y = 20 + r * h; val q = listOf(Offset(x, y), Offset(x + w, y), Offset(x + w, y + h), Offset(x, y + h))
                val tris = if ((c + r) % 2 == 1) listOf(listOf(q[0], q[1], q[2]), listOf(q[0], q[2], q[3])) else listOf(listOf(q[0], q[1], q[3]), listOf(q[1], q[2], q[3]))
                for (tri in tris) {
                    val cen = Offset(tri.sumOf { it.x.toDouble() }.toFloat() / 3, tri.sumOf { it.y.toDouble() }.toFloat() / 3)
                    if ((tri + cen).none { v -> val i = lerp(v, cen, .25f); hit(i.x, i.y) >= 0 }) continue
                    val n = size; val a = atan2(cen.y - 54, cen.x - 54) + (hash(n) - .5f) * 1.2f; val d = 260 + hash(n + .5) * 260
                    add(Shard(Path().apply { moveTo(tri[0].x, tri[0].y); lineTo(tri[1].x, tri[1].y); lineTo(tri[2].x, tri[2].y); close() }, cen, cos(a) * d, sin(a) * d, (hash(n + .7) - .5f) * 5, hash(n + .9) * 650))
                }
            }
        }
    }

    private val penEnd get() = 350 + (anchors.size - 1) * (1450f / anchors.size)
    /** When SENTINEL starts coming in, and when the whole style has finished, in ms. */
    fun timing(style: StartStyle): Pair<Float, Float> = when (style) {
        GATHER, SHARDS -> 1950f to 3200f; STARS -> 2300f to 3600f; VORTEX -> 2000f to 3300f; COMET -> 2150f to 3400f
        BLUEPRINT, SKETCH -> 2150f to 3450f; LASER -> 2200f to 3400f; WIREFRAME -> 2000f to 3300f; VECTOR -> penEnd + 450 to penEnd + 1750
        ECLIPSE -> 2000f to 3300f; CORONA, PHASE -> 1950f to 3200f; FLARE -> 1900f to 3100f; SPOTLIGHT -> 2100f to 3300f; RANDOM -> 1950f to 3200f
    }
    /** A moment that shows what a style is about, for its still picture in settings. */
    fun still(style: StartStyle) = when (style) {
        GATHER -> 1000f; STARS -> 1500f; VORTEX -> 1000f; COMET -> 1250f; SHARDS -> 900f; BLUEPRINT -> 1650f; SKETCH -> 1250f; LASER -> 1250f
        WIREFRAME -> 1150f; VECTOR -> 1300f; ECLIPSE -> 1150f; CORONA -> 1250f; PHASE -> 1000f; FLARE -> 950f; SPOTLIGHT -> 950f; RANDOM -> 1e6f
    }
}

/**
 * One frame of a start-up style, in stage units: the mark is 240 wide, a little above the middle of a [w] × [h] screen.
 * Colors: [a] is the accent (the star, warm light), [b] the second accent (sparks, construction lines, cool light).
 */
class Stage(val kit: MarkKit, val w: Float, val h: Float, val fg: Color, val bg: Color, val dim: Color, val a: Color, val b: Color, val text: TextMeasurer? = null, val font: FontFamily = FontFamily.Monospace) {
    private val cy = h * .44f
    private val ox = w / 2 - 120; private val oy = cy - 87; private val s = 240f / 88
    private val cx = ox + 44 * s; private val cc = oy + 34 * s; private val star = Offset(ox + 18 * s, oy + 10 * s); private val r0 = 37 * s
    private val center = Offset(cx, cc)
    private val edges = kit.edges; private val n = edges.size
    private fun sc(x: Float, y: Float) = Offset(ox + (x - 10) * s, oy + (y - 20) * s)
    private fun ringAt(deg: Float) = sc(54 + 36 * cos(deg * PIf / 180), 54 + 36 * sin(deg * PIf / 180))
    private fun bandAt(th: Float): Offset { val lx = 46 * cos(th); val ly = 12 * sin(th); return sc(54 + lx * cos(-.3f) - ly * sin(-.3f), 56 + lx * sin(-.3f) + ly * cos(-.3f)) }

    fun DrawScope.scene(style: StartStyle, t: Float) = when (style) {
        GATHER, RANDOM -> gather(t); STARS -> stars(t); VORTEX -> vortex(t); COMET -> comet(t); SHARDS -> shards(t)
        BLUEPRINT -> blueprint(t); SKETCH -> sketch(t); LASER -> laser(t); WIREFRAME -> wire(t); VECTOR -> vector(t)
        ECLIPSE -> eclipse(t); CORONA -> corona(t); PHASE -> phase(t); FLARE -> flare(t); SPOTLIGHT -> spot(t)
    }

    // ---------- shared pieces

    private fun DrawScope.grid(block: DrawScope.() -> Unit) = withTransform({ translate(ox, oy); scale(s, s, Offset.Zero); translate(-10f, -20f) }, block)
    private fun DrawScope.dot(c: Color, o: Offset, r: Float, alpha: Float = 1f) { if (alpha > 0f) drawCircle(c, r, o, al(alpha)) }
    private fun DrawScope.ring(c: Color, o: Offset, r: Float, alpha: Float, width: Float = 1.5f) { if (alpha > 0f) drawCircle(c, r, o, al(alpha), style = Stroke(width)) }
    private fun DrawScope.glowAt(c: Color, o: Offset, r: Float, alpha: Float) { if (alpha > 0f) drawCircle(Brush.radialGradient(listOf(c.copy(alpha = al(alpha)), c.copy(alpha = 0f)), o, r), r, o) }
    private fun DrawScope.poly(from: Int, to: Int, c: Color, width: Float, alpha: Float) {
        if (alpha <= 0f || to <= from) return
        val p = Path(); for (i in max(0, from)..min(n - 1, to)) { val e = edges[i]; if (i == from || e.sub != edges[i - 1].sub) p.moveTo(e.x, e.y) else p.lineTo(e.x, e.y) }
        drawPath(p, c, al(alpha), Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    /** The mark in one color; [halo] (in stage units) draws a soft edge of [haloColor] round it, [dark] sinks it towards the background. */
    private fun DrawScope.mark(alpha: Float = 1f, color: Color = fg, halo: Float = 0f, haloColor: Color = b, dark: Float = 0f) {
        if (alpha <= 0f) return
        val c = if (dark > 0f) lerp(color, bg, dark) else color
        grid {
            // three soft strokes round the outline, kept thin: wide strokes of the mark's long outline are slow to draw
            if (halo > .5f) for (i in 1..3) for (p in kit.parts) drawPath(p, haloColor, al(.18f * alpha), Stroke(2 * min(halo, 10f) / s * i / 3, join = StrokeJoin.Round))
            for (p in kit.parts) drawPath(p, c, al(alpha))
        }
    }
    private fun DrawScope.landStar(t: Float, at: Float) {
        val st = part(t, at, 320f, Land); dot(a, star, 4 * s * st, min(1f, st))
        val rp = part(t, at, 700f); if (rp > 0f && rp < 1f) ring(a, star, 10 + 70 * rp, 1 - rp, 2f)
    }
    /** The sparks' mark turns solid with a pulse, and a shockwave rolls out. */
    private fun DrawScope.solidify(t: Float, at: Float) {
        mark(part(t, at, 450f), halo = 4 + 22 * (1 - part(t, at, 800f)))
        val sw = part(t, at + 30, 900f); if (sw > 0f && sw < 1f) ring(b, center, 40 + 300 * sw, (1 - sw) * .5f)
    }
    /** Draws [content], keeping only where [mask] is opaque. */
    private fun DrawScope.masked(mask: Brush, content: DrawScope.() -> Unit) {
        val box = Rect(0f, 0f, w, h)
        drawContext.canvas.saveLayer(box, Paint()); content(); drawRect(mask, box.topLeft, box.size, blendMode = BlendMode.DstIn); drawContext.canvas.restore()
    }
    private fun DrawScope.label(text: String, at: Offset, size: Float, c: Color, alpha: Float, center: Boolean = true) {
        val m = this@Stage.text ?: return; if (alpha <= 0f || text.isEmpty()) return
        val l = m.measure(text, TextStyle(color = c, fontSize = (size / (density * fontScale)).sp, fontFamily = font, letterSpacing = .16.em))
        drawText(l, topLeft = Offset(if (center) at.x - l.size.width / 2f else at.x, at.y - l.size.height * .78f), alpha = al(alpha))
    }
    private fun typed(text: String, p: Float) = text.take((text.length * p.coerceIn(0f, 1f)).roundToInt())

    // ---------- GATHER

    private fun fromEdge(i: Int): Offset { val u = hash(i + .3); return when ((hash(i) * 4).toInt()) { 0 -> Offset(u * w, -10f); 1 -> Offset(w + 10, u * h); 2 -> Offset(u * w, h + 10); else -> Offset(-10f, u * h) } }
    private fun DrawScope.streak(at: Offset, from: Offset, k: Float) {
        drawLine(b, from, at, 1.2f, alpha = al(min(1f, k / .08f) * .5f)); dot(b, at, 1.6f, min(1f, k / .08f))
    }
    private fun DrawScope.landed(t: Float, arrived: Float, at: Offset, fade: Float) {
        val a2 = t - arrived; val f = 1 - part(t, fade, 400f); if (f <= 0f) return
        if (a2 < 160) dot(b, at, 1.6f + 2 * (1 - a2 / 160), f) else dot(fg, at, 1.4f, f)
    }
    private fun delay(p: MarkKit.Seed) = (if (p.band) 450f else 0f) + hash(p.i + .6) * 650

    private fun DrawScope.gather(t: Float) {
        for (p in kit.inside) {
            val d = delay(p); val l = 550 + hash(p.i + .9) * 300; val k = (t - d) / l; if (k <= 0f) continue
            val to = sc(p.x, p.y)
            if (k < 1f) { val f = fromEdge(p.i); streak(lerp(f, to, Rush.transform(k)), lerp(f, to, Rush.transform(max(0f, k - .07f))), k) } else landed(t, d + l, to, 1550f)
        }
        solidify(t, 1350f); landStar(t, 1800f)
    }

    private fun DrawScope.stars(t: Float) {
        val lf = 1 - part(t, 2150f, 400f)
        fun move(j: Int) = 450 + hash(j * 7) * 300
        fun at(j: Int): Offset { val e = edges[kit.nodes[j]]; return lerp(Offset(20 + hash(j * 3 + 1) * (w - 40), 70 + hash(j * 3 + 2) * (h - 200)), sc(e.x, e.y), part(t, move(j), 650f, InOut)) }
        if (lf > 0f) {
            for ((i, j) in kit.links) { val lp = part(t, max(move(i), move(j)) + 650, 260f); if (lp <= 0f) continue; val p = at(i); drawLine(b, p, lerp(p, at(j), lp), 1f, alpha = .65f * lf) }
            for (j in kit.nodes.indices) {
                val settled = t > move(j) + 650; val o = at(j); val f = part(t, hash(j * 3 + 3) * 500, 300f) * (if (settled) 1f else .6f + .4f * sin(t * .012f + j)) * lf
                glowAt(b, o, 6f, .35f * f); dot(fg, o, if (settled) 1.5f else 1.2f, f)
            }
        }
        val fl = part(t, 1950f, 500f); mark(fl, halo = 10 * (1 - fl))
        landStar(t, 2150f)
        val tw = part(t, 2150f, 650f); if (tw > 0f && tw < 1f) { val l = 22 * (1 - tw) + 6
            drawLine(a, star - Offset(l, 0f), star + Offset(l, 0f), 1.2f, alpha = 1 - tw); drawLine(a, star - Offset(0f, l), star + Offset(0f, l), 1.2f, alpha = 1 - tw) }
    }

    private fun DrawScope.vortex(t: Float) {
        val sw = (1 - part(t, 1400f, 500f)) * part(t, 0f, 400f)
        if (sw > 0f) for (j in 0 until 4) { val r = 95f + j * 55; val st = t * .004f * (1.4f - j * .2f) + j * 1.7f
            drawArc(b, st.deg(), 1.8f.deg(), false, Offset(cx - r, cc - r), Size(2 * r, 2 * r), al(.08f * sw), Stroke(1.2f)) }
        for (p in kit.inside) {
            val d = delay(p) * .9f; val k = (t - d) / 950; if (k <= 0f) continue; val to = sc(p.x, p.y)
            if (k < 1f) {
                val rt = (to - center).getDistance(); val a0 = atan2(to.y - cc, to.x - cx); val r1 = 250 + hash(p.i + .2) * 150
                fun pos(e: Float): Offset { val an = a0 + (1 - e) * PIf * 2.4f; val r = rt + (r1 - rt) * (1 - e).coerceIn(0f, 1f).pow(1.3f); return Offset(cx + r * cos(an), cc + r * sin(an) * .92f) }
                streak(pos(Rush.transform(k)), pos(Rush.transform(max(0f, k - .07f))), k)
            } else landed(t, d + 950, to, 1650f)
        }
        solidify(t, 1450f); landStar(t, 1850f)
    }

    /** Where the comet is at [tm]: flying up from below, round the ring, then round the band. */
    private fun head(tm: Float): Offset = when {
        tm < 450 -> { val u = InOut.transform(max(0f, tm) / 450); val e = ringAt(155f); val st = Offset(cx + 40, h + 30); val q = Offset(cx + 170, cc + 170)
            st * ((1 - u) * (1 - u)) + q * (2 * u * (1 - u)) + e * (u * u) }
        tm < 1250 -> ringAt(155 + 360 * (tm - 450) / 800)
        else -> bandAt(PIf + 2 * PIf * min(1f, (tm - 1250) / 600))
    }
    private fun DrawScope.comet(t: Float) {
        kit.inside.forEachIndexed { i, p ->
            val ts = kit.passes[i]; val k = (t - ts) / 380; if (k <= 0f) return@forEachIndexed; val to = sc(p.x, p.y)
            if (k < 1f) { val from = head(ts) + Offset((hash(i + .4) - .5f) * 30, (hash(i + .8) - .5f) * 30); dot(b, lerp(from, to, Out.transform(k)), 1.5f, min(1f, k * 3)) }
            else landed(t, ts + 380, to, 1950f)
        }
        if (t < 1950) { val f = 1 - part(t, 1800f, 150f)
            for (i in 14 downTo 0) dot(b, head(t - i * 14), 4.5f * (1 - i / 15f), (1 - i / 15f) * .8f * f)
            glowAt(b, head(t), 16f, .8f * f); dot(Color.White, head(t), 2.6f, f) }
        solidify(t, 1800f); landStar(t, 2000f)
    }

    private fun DrawScope.shards(t: Float) {
        for (sh in kit.shards) {
            val k = part(t, sh.d, 800f, Snap); if (k <= 0f) continue; val u = 1 - k; val pivot = sc(sh.c.x, sh.c.y); val f = min(1f, (t - sh.d) / 150)
            withTransform({ translate(sh.dx * u, sh.dy * u); rotate((sh.rot * u).deg(), pivot) }) {
                grid {
                    clipPath(sh.tri) { for (p in kit.parts) drawPath(p, fg, al(f)) }
                    val fl = (t - sh.d - 800) / 220; if (fl > 0f && fl < 1f) clipPath(kit.all) { drawPath(sh.tri, b, al(1 - fl), Stroke(.7f)) }
                }
            }
        }
        mark(part(t, 1550f, 250f))
        val sw = part(t, 1560f, 900f); if (sw > 0f && sw < 1f) ring(b, center, 40 + 300 * sw, (1 - sw) * .4f)
        landStar(t, 1800f)
    }

    // ---------- BLUEPRINT

    private fun DrawScope.arrow(p1: Offset, p2: Offset, c: Color, alpha: Float) {
        drawLine(c, p1, p2, 1f, alpha = al(alpha)); val an = atan2(p2.y - p1.y, p2.x - p1.x)
        for ((p, base) in listOf(p1 to an, p2 to an + PIf)) for (side in listOf(.4f, -.4f)) drawLine(c, p, p + Offset(cos(base + side) * 5, sin(base + side) * 5), 1f, alpha = al(alpha))
    }
    private fun DrawScope.bandArc(p: Float, c: Color, alpha: Float, width: Float, from: Float = 180f, dash: PathEffect? = null, squash: Float = 1f) {
        val o = sc(54f, 56f)
        withTransform({ translate(o.x, o.y); rotate((-.3f).deg(), Offset.Zero) }) {
            drawArc(c, from, 360 * p, false, Offset(-46 * s, -12 * s * squash), Size(92 * s, 24 * s * squash + .01f), al(alpha), Stroke(width, pathEffect = dash))
        }
    }
    private fun DrawScope.blueprint(t: Float) {
        val fg2 = 1 - part(t, 2300f, 600f)
        if (fg2 > 0f) {
            var x = 6f; while (x < w) { val p = part(t, abs(x - cx) * 1.1f, 300f); if (p > 0f) drawLine(b, Offset(x, 0f), Offset(x, h), 1f, alpha = .13f * p * fg2); x += 12 }
            var y = 6f; while (y < h) { val p = part(t, abs(y - cc) * 1.1f, 300f); if (p > 0f) drawLine(b, Offset(0f, y), Offset(w, y), 1f, alpha = .13f * p * fg2); y += 12 }
            val c1 = part(t, 150f, 500f, InOut); val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
            if (c1 > 0f) { drawLine(b, Offset(cx - 165 * c1, cc), Offset(cx + 165 * c1, cc), 1f, alpha = .7f * fg2, pathEffect = dash); drawLine(b, Offset(cx, cc - 130 * c1), Offset(cx, cc + 130 * c1), 1f, alpha = .7f * fg2, pathEffect = dash) }
            // the compass: a leg from the pivot to the pencil, swinging the ring
            val a1 = part(t, 450f, 750f, InOut)
            if (a1 > 0f) {
                drawArc(b, 155f, 360 * a1, false, center - Offset(r0, r0), Size(2 * r0, 2 * r0), .9f * fg2, Stroke(1.2f))
                val tip = center + Offset(cos((155 + 360 * a1) * PIf / 180), sin((155 + 360 * a1) * PIf / 180)) * r0
                if (a1 < 1f) { drawLine(b, center, tip, 1.2f, alpha = .5f * fg2); dot(a, tip, 2.4f, fg2) }
                dot(b, center, 2.2f, fg2)
            }
            val a2 = part(t, 900f, 650f, InOut); if (a2 > 0f) bandArc(a2, b, .9f * fg2, 1.2f)
            // dimensions, typed in
            val da = part(t, 1150f, 300f) * fg2; val by = oy + 64 * s + 16; val rx = ox + 254
            if (da > 0f) {
                arrow(Offset(ox, by), Offset(ox + 240, by), b, da); arrow(Offset(rx, oy), Offset(rx, oy + 64 * s), b, da)
                drawLine(b, Offset(ox, oy + 64 * s + 4), Offset(ox, by + 4), 1f, alpha = da); drawLine(b, Offset(ox + 240, oy + 64 * s + 4), Offset(ox + 240, by + 4), 1f, alpha = da)
                val ra = -35 * PIf / 180; val lp = center + Offset(cos(ra), sin(ra)) * (r0 + 26)
                drawLine(b, center, lp, 1f, alpha = da); drawLine(b, lp, lp + Offset(26f, 0f), 1f, alpha = da)
                ring(b, star, 15f, da, 1f); drawLine(b, star - Offset(11f, 11f), star - Offset(30f, 30f), 1f, alpha = da); drawLine(b, star - Offset(30f, 30f), star - Offset(52f, 30f), 1f, alpha = da)
                val tp = part(t, 1250f, 350f) { it }
                label(typed("88.00", tp), Offset(cx, by - 5), 9f, b, da); label(typed("R 36", tp), lp + Offset(3f, -5f), 9f, b, da, false)
                label(typed("Ø 8", tp), star - Offset(52f, 35f), 9f, b, da, false)
                withTransform({ rotate(-90f, Offset(rx + 12, oy + 32 * s)) }) { label(typed("64.00", tp), Offset(rx + 12, oy + 32 * s + 4), 9f, b, da) }
            }
            // the title block
            val tb = part(t, 700f, 500f) * fg2; val x0 = 24f; val y0 = h - 174; val w0 = w - 48
            if (tb > 0f) {
                drawRect(b, Offset(x0, y0), Size(w0, 62f), al(tb), Stroke(1f))
                val ti = part(t, 900f, 400f) * fg2
                drawLine(b, Offset(x0, y0 + 34), Offset(x0 + w0, y0 + 34), 1f, alpha = ti); drawLine(b, Offset(x0 + w0 * .62f, y0), Offset(x0 + w0 * .62f, y0 + 62), 1f, alpha = ti)
                drawLine(b, Offset(x0 + w0 * .31f, y0 + 34), Offset(x0 + w0 * .31f, y0 + 62), 1f, alpha = ti)
                val tt = part(t, 1150f, 500f) { it }
                label(typed("SENTINEL OS", tt), Offset(x0 + 10, y0 + 23), 12f, fg, tb, false); label(typed("DWG 001", tt), Offset(x0 + w0 * .62f + 10, y0 + 23), 9f, b, tb, false)
                label(typed("SCALE 1:1", tt), Offset(x0 + 10, y0 + 52), 9f, b, tb, false); label(typed("REV 1.4", tt), Offset(x0 + w0 * .31f + 10, y0 + 52), 9f, b, tb, false)
                label(typed("USER-01", tt), Offset(x0 + w0 * .62f + 10, y0 + 52), 9f, b, tb, false)
            }
            // hatching
            val hp = part(t, 1450f, 500f) { it }
            if (hp > 0f) grid { clipPath(kit.all) { for (i in 0 until (130 * hp).toInt()) { val x1 = -60 + i * 1.25f; drawLine(b, Offset(x1, 84f), Offset(x1 + 64, 20f), .35f, alpha = .85f * fg2) } } }
        }
        mark(part(t, 1800f, 400f)); landStar(t, 2050f)
    }

    private val pencilPasses = listOf(
        floatArrayOf(0f, 0f, 650f, .5f, -.3f, .008f), floatArrayOf(0f, 150f, 650f, -.4f, .4f, -.01f), floatArrayOf(0f, 320f, 600f, .2f, .6f, .004f),
        floatArrayOf(1f, 520f, 600f, .4f, .3f, .006f), floatArrayOf(1f, 680f, 560f, -.5f, -.2f, -.008f), floatArrayOf(1f, 820f, 520f, .1f, -.5f, .01f))
    private fun DrawScope.wedgeStroke(band: Boolean, p: Float, c: Color, alpha: Float, width: Float) {
        if (band) clipPath(wedge(180 - 232 * p, 232 * p)) { drawPath(kit.band, c, al(alpha), Stroke(width)) }
        else clipPath(wedge(155f, 360 * p)) { drawPath(kit.top, c, al(alpha), Stroke(width)); drawPath(kit.low, c, al(alpha), Stroke(width)) }
    }
    private fun DrawScope.sketch(t: Float) {
        val pencil = lerp(fg, dim, .25f); val pf = 1 - part(t, 1950f, 400f)
        if (pf > 0f) {
            for (ps in pencilPasses) {
                val p = part(t, ps[1], ps[2], InOut); if (p <= 0f) continue; val band = ps[0] > 0
                grid { withTransform({ rotate(ps[5].deg(), Offset(54f, 54f)); translate(ps[3], ps[4]) }) { wedgeStroke(band, p, pencil, .5f * pf, .45f) } }
                if (p < 1f) dot(pencil, if (band) bandAt(PIf - 2 * PIf * p * 232 / 360) else ringAt(155 + 360 * p), 2f, .9f * pf)
            }
            val hp = part(t, 1050f, 400f) { it }
            if (hp > 0f) grid { clipPath(kit.all) {
                val k = (60 * hp).toInt()
                for (i in 0 until k) { val x = -60 + i * 2.6f + hash(i) * .8f; drawLine(pencil, Offset(x, 85f), Offset(x + 66, 19 + hash(i + .5) * 2), .3f, alpha = .35f * pf) }
                for (i in 0 until k step 2) { val x = 40 + i * 2.6f; drawLine(pencil, Offset(x, 85f), Offset(x - 66, 19f), .3f, alpha = .35f * pf) }
            } }
        }
        val ir = part(t, 1350f, 350f, InOut); val ib = part(t, 1600f, 300f, InOut)
        grid { if (ir > 0f) wedgeStroke(false, ir, fg, 1f, .8f); if (ib > 0f) wedgeStroke(true, ib, fg, 1f, .8f) }
        mark(part(t, 1800f, 350f)); landStar(t, 2000f)
    }

    private fun burnt(tm: Float) = min(n - 1, (part(tm, 200f, 1500f, Burn) * n).toInt())
    private fun burnAt(tm: Float) = edges[burnt(tm)].let { sc(it.x, it.y) }
    private fun DrawScope.laser(t: Float) {
        val k = burnt(t); val kw = burnt(t - 90); val kc = burnt(t - 450); val of = 1 - part(t, 2000f, 400f)
        if (t > 200 && of > 0f) grid {
            poly(0, kc, a, .55f, of)
            poly(kc, kw, b, 2f / s * 3, .25f * of); poly(kc, kw, b, .7f, of)
            poly(kw, k, b, 2f / s * 4, .35f * of); poly(kw, k, Color.White, .9f, of)
        }
        if (t > 200 && t < 1750) { val p = burnAt(t); glowAt(b, p, 22f, .7f); dot(Color.White, p, 2.4f) }
        var ts = ceil(max(200f, t - 520) / 10) * 10
        while (ts <= min(t, 1700f)) {
            val i = (ts / 10).toInt(); val p0 = burnAt(ts); val an = hash(i) * 2 * PIf; val v = 50 + hash(i + .5) * 150; val sec = (t - ts) / 1000
            dot(if (i % 3 != 0) b else a, p0 + Offset(cos(an) * v * sec, sin(an) * v * sec + 210 * sec * sec), 1.1f, 1 - (t - ts) / 520); ts += 10
        }
        mark(part(t, 1650f, 350f) * (1 - part(t, 1950f, 350f)), a, halo = 14f)
        val so = part(t, 1900f, 400f); mark(so, halo = 10 * (1 - so)); landStar(t, 2050f)
    }

    private val tilt = .38f; private val rw = 38 * s
    /** A point on the wireframe planet at latitude [phi] and longitude [lam]; z above 0 is the near side. */
    private fun proj(phi: Float, lam: Float): Triple<Float, Float, Float> {
        val x = rw * cos(phi) * sin(lam); val y = rw * sin(phi); val z = rw * cos(phi) * cos(lam)
        return Triple(cx + x, cc - (y * cos(tilt) - z * sin(tilt)), y * sin(tilt) + z * cos(tilt))
    }
    private fun curve(front: Path, back: Path, steps: Int, at: (Float) -> Triple<Float, Float, Float>) {
        var prev = at(0f); for (i in 1..steps) { val q = at(i / steps.toFloat()); val p = if (q.third + prev.third > 0) front else back; p.moveTo(prev.first, prev.second); p.lineTo(q.first, q.second); prev = q }
    }
    private fun DrawScope.wire(t: Float) {
        val wa = 1 - part(t, 1500f, 450f); val rot = t * .0012f
        if (wa > 0f) {
            val front = Path(); val back = Path(); val fr = Path(); val bk = Path()
            listOf(-60f, -30f, 0f, 30f, 60f).forEachIndexed { i, d -> if (part(t, 250f + i * 70, 400f) > 0f) curve(front, back, 60) { u -> proj(d * PIf / 180, u * 2 * PIf) } }
            val ma = part(t, 400f, 500f); if (ma > 0f) for (j in 0 until 6) curve(fr, bk, 40) { u -> proj(-PIf / 2 + u * PIf, j * PIf / 6 + rot) }
            drawPath(back, b, .15f * wa, Stroke(1f)); drawPath(bk, b, .15f * wa * ma, Stroke(1f)); drawPath(front, b, .55f * wa, Stroke(1f)); drawPath(fr, b, .55f * wa * ma, Stroke(1f))
            drawArc(b, -90f, 360 * part(t, 0f, 600f, InOut), false, center - Offset(rw, rw), Size(2 * rw, 2 * rw), wa, Stroke(1.3f))
            val na = part(t, 900f, 300f) * wa
            if (na > 0f) for (d in listOf(-30f, 0f, 30f)) for (j in 0 until 6) { val (x, y, z) = proj(d * PIf / 180, j * PIf / 6 + rot); if (z > 0) drawRect(fg, Offset(x - 1.5f, y - 1.5f), Size(3f, 3f), .7f * na) }
            val bt = part(t, 700f, 600f, InOut)
            if (bt > 0f) { bandArc(.5f, a, wa, 1.3f, 0f, squash = bt); bandArc(.5f, a, .5f * wa, 1.3f, 180f, PathEffect.dashPathEffect(floatArrayOf(3f, 4f)), bt) }
        }
        val sp = part(t, 1350f, 500f, InOut)
        if (sp > 0f) { val y = oy - 10 + (64 * s + 20) * sp
            clipRect(0f, 0f, w, y) { mark() }
            if (sp < 1f) { drawLine(b, Offset(ox - 20, y), Offset(ox + 260, y), 6f, alpha = .2f); drawLine(b, Offset(ox - 20, y), Offset(ox + 260, y), 1.5f) } }
        landStar(t, 1900f)
    }

    private fun DrawScope.cursor(o: Offset, alpha: Float) {
        val p = Path().apply { moveTo(0f, 0f); lineTo(0f, 15f); lineTo(4f, 11.5f); lineTo(7f, 17f); lineTo(9.5f, 16f); lineTo(6.5f, 10.5f); lineTo(11.5f, 10.5f); close(); translate(o) }
        drawPath(p, fg, al(alpha)); drawPath(p, bg, al(alpha), Stroke(1.2f))
    }
    private fun DrawScope.vector(t: Float) {
        val an = kit.anchors; val t0 = 350f; val step = 1450f / an.size; val te = t0 + (an.size - 1) * step
        val df = 1 - part(t, te + 200, 400f)
        if (df > 0f) { var x = 12f; while (x < w) { var y = 12f; while (y < h) { drawRect(dim, Offset(x, y), Size(1.2f, 1.2f), .12f * df); y += 24 }; x += 24 } }
        val j = ((t - t0) / step).toInt().coerceIn(0, an.size - 1); val f = InOut.transform(((t - t0) / step - j).coerceIn(0f, 1f))
        val at: Offset; val drawn: Int
        when {
            t < t0 -> { val u = InOut.transform(t / t0); at = lerp(Offset(w - 30, h - 90), sc(edges[0].x, edges[0].y), u); drawn = -1 }
            j >= an.size - 1 -> { at = sc(edges[n - 1].x, edges[n - 1].y); drawn = n - 1 }
            edges[an[j + 1]].sub == edges[an[j]].sub -> { val i = (an[j] + (an[j + 1] - an[j]) * f).roundToInt(); at = sc(edges[i].x, edges[i].y); drawn = i }
            else -> { at = lerp(sc(edges[an[j]].x, edges[an[j]].y), sc(edges[an[j + 1]].x, edges[an[j + 1]].y), f); drawn = an[j] }
        }
        val af = 1 - part(t, te + 150, 350f)
        if (drawn >= 0) grid { poly(0, drawn, b, .55f, af) }
        mark(part(t, te + 50, 300f)); mark((1 - part(t, te + 50, 500f)) * .8f * part(t, te + 50, 1f), b)
        if (t >= t0 && af > 0f) for (i in 0..j) {
            val e = edges[an[i]]; val o = sc(e.x, e.y)
            if (i == j && t < te + 150) {
                val q = edges[min(n - 1, an[i] + 3)]; val p = edges[max(0, an[i] - 3)]; val ang = atan2(q.y - p.y, q.x - p.x); val hd = Offset(cos(ang), sin(ang)) * 18f; val hv = part(t, t0 + i * step, 120f) * af
                drawLine(dim, o - hd, o + hd, 1f, alpha = al(hv)); dot(fg, o - hd, 2f, hv); dot(fg, o + hd, 2f, hv)
            }
            drawRect(bg, o - Offset(2.5f, 2.5f), Size(5f, 5f), al(af)); drawRect(fg, o - Offset(2.5f, 2.5f), Size(5f, 5f), al(af), Stroke(1f))
        }
        val cf = 1 - part(t, te + 100, 300f); val cm = part(t, te + 100, 400f)
        if (cf > 0f) { cursor(at + Offset(40 * cm, 60 * cm), cf); if (t > t0) label("${(at.x - ox).roundToInt()} , ${(at.y - oy).roundToInt()}", at + Offset(16f, 30f), 8f, dim, cf, false) }
        landStar(t, te + 300)
    }

    // ---------- ECLIPSE

    /** The dark planet with light rimming its edge from behind: a ring of glow just outside the planet, cheap to draw every frame. */
    private val stars = List(70) { Offset(hash(it + 200) * w, hash(it + 300) * h) }
    private fun DrawScope.silhouette(lit: Float, rim: Float) {
        val k = 1 - lit; val r = r0 + 2 * rim
        if (k > 0f && rim > 0f) drawCircle(Brush.radialGradient(0f to a.copy(alpha = 0f), (r0 * .82f / r) to a.copy(alpha = 0f), (r0 / r) to a.copy(alpha = al(.6f * k)), 1f to a.copy(alpha = 0f), center = center, radius = r), r, center)
        mark(1f, fg, dark = k)
    }
    private fun DrawScope.eclipse(t: Float) {
        val sky = part(t, 0f, 700f) * (1 - part(t, 1900f, 500f))
        if (sky > 0f) drawPoints(stars, PointMode.Points, fg, 1.4f, StrokeCap.Round, alpha = al(.25f * sky))
        val i0 = part(t, 250f, 1300f, Dawn); val lit = part(t, 1700f, 550f); val cf = 1 - part(t, 1900f, 700f)
        // the corona: a soft disc of light just bigger than the planet, drawn as a circle only as large as the glow
        if (i0 > 0f && cf > 0f) {
            val r1 = r0 * (1.25f + 1.1f * i0); val s0 = r0 * .85f / r1; val c = .9f * i0 * cf
            drawCircle(Brush.radialGradient(0f to a.copy(alpha = al(c)), s0 to a.copy(alpha = al(c)), (s0 + (1 - s0) * .3f) to a.copy(alpha = al(c / 3)), 1f to a.copy(alpha = 0f), center = center, radius = r1), r1, center)
        }
        silhouette(lit, 6 + 20 * i0)
        // the diamond ring: a burst of light where the star sits, just before daylight
        val f = part(t, 1400f, 250f) * (1 - part(t, 1650f, 550f))
        if (f > 0f) {
            val r = 10 + 55 * f
            drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = al(f)), .3f to a.copy(alpha = al(.6f * f)), 1f to a.copy(alpha = 0f), center = star, radius = r), r, star)
            for ((dx, dy) in listOf(150f to 0f, 0f to 150f, 60f to 60f, 60f to -60f)) { val k = if (abs(dx) == abs(dy)) .6f else 1f; val d = Offset(dx, dy) * (f * k)
                drawLine(Color.White, star - d, star + d, 1.2f, alpha = al(.8f * f)) }
        }
        val wash = part(t, 1650f, 200f) * (1 - part(t, 1850f, 600f)); if (wash > 0f) drawRect(a, size = Size(w, h), alpha = al(.08f * wash))
        landStar(t, 1700f)
    }

    private fun DrawScope.corona(t: Float) {
        val grow = part(t, 150f, 1100f); val k = grow * (1 - part(t, 1550f, 500f, InOut)); val rot = t * .00015f; val lit = part(t, 1650f, 450f)
        if (k > 0f) {
            val s0 = r0 * .9f / (r0 * 2.4f)
            drawRect(Brush.radialGradient(0f to a.copy(alpha = al(.5f * k)), s0 to a.copy(alpha = al(.5f * k)), 1f to a.copy(alpha = 0f), center = center, radius = r0 * 2.4f), size = Size(w, h))
            val rays = Path(); val ri = r0 * .92f
            for (i in 0 until 140) { val an = i / 140f * 2 * PIf + rot + hash(i) * .03f; val l = r0 * (.12f + .85f * hash(i + 9).pow(2)) * k * (1 + .08f * sin(t * .005f + i))
                rays.moveTo(cx + cos(an) * ri, cc + sin(an) * ri); rays.lineTo(cx + cos(an) * (ri + l), cc + sin(an) * (ri + l)) }
            drawPath(rays, a, .18f, Stroke(3f)); drawPath(rays, a, .5f, Stroke(1f))
            val long = Path(); val re = r0 * .95f
            for (i in 0 until 10) { val an = hash(i + 50) * 2 * PIf + rot * .6f; val l = r0 * (1 + 1.2f * hash(i + 60)) * k
                long.moveTo(cx + cos(an) * re, cc + sin(an) * re); long.lineTo(cx + cos(an) * (re + l), cc + sin(an) * (re + l)) }
            drawPath(long, b, .15f, Stroke(6f)); drawPath(long, b, .45f, Stroke(2.2f))
        }
        silhouette(lit, 14 * grow); landStar(t, 1800f)
    }

    private fun DrawScope.phase(t: Float) {
        val p = part(t, 150f, 1600f, InOut); val e = cx - 150 + 400 * p
        mark(dark = .93f)
        if (p >= 1f) mark() else if (p > 0f) masked(Brush.radialGradient(0f to Color.Black, (298f / 342) to Color.Black, 1f to Color.Transparent, center = Offset(e - 320, cc), radius = 342f)) { mark() }
        landStar(t, 1800f)
    }

    private fun DrawScope.flare(t: Float) {
        val sx = -60 + (w + 120) * part(t, 150f, 1500f, InOut); val sy = cc - 8; val fs = 1 - part(t, 1500f, 400f)
        if (t > 1650) mark() else masked(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), sx - 30, sx + 40)) { mark() }
        if (fs > 0f && t > 150) {
            masked(Brush.horizontalGradient(0f to Color.Transparent, .6f to Color.Black, 1f to Color.Transparent, startX = sx - 45, endX = sx + 30)) { mark(.9f, b) }
            drawRect(Brush.horizontalGradient(listOf(b.copy(alpha = 0f), b.copy(alpha = .85f), b.copy(alpha = 0f)), sx - 260, sx + 260), Offset(0f, sy - 1.2f), Size(w, 2.4f), al(fs))
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White, Color.Transparent), sx - 90, sx + 90), Offset(0f, sy - .5f), Size(w, 1f), al(fs))
            val src = Offset(sx, sy)
            drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = al(fs)), .3f to b.copy(alpha = al(.5f * fs)), 1f to b.copy(alpha = 0f), center = src, radius = 36f), 36f, src)
            val mirror = Offset(w - sx, h - sy)
            for ((k, r) in listOf(.6f to 10f, 1f to 22f, 1.3f to 7f)) { val o = lerp(src, mirror, k); dot(b, o, r, .12f * fs); ring(b, o, r, .2f * fs, 1f) }
        }
        landStar(t, 1750f)
    }

    private fun DrawScope.spot(t: Float) {
        val u = part(t, 150f, 1350f, InOut); val pts = listOf(Offset(30f, h - 90), Offset(330f / 360 * w, h * .72f), Offset(40f / 360 * w, h * .31f), center)
        val at = pts[0] * (1 - u).pow(3) + pts[1] * (3 * u * (1 - u).pow(2)) + pts[2] * (3 * u * u * (1 - u)) + pts[3] * u.pow(3)
        val r = 72 + 620 * part(t, 1550f, 550f, Open); val cone = 1 - part(t, 1550f, 400f)
        mark(dark = .95f)
        if (cone > 0f) {
            val top = Offset(cx, -40f); val dist = (at - top).getDistance(); val half = asin(min(.99f, r / dist)); val ang = atan2(at.y - top.y, at.x - top.x); val d = dist * cos(half)
            drawPath(Path().apply { moveTo(top.x, top.y); lineTo(top.x + cos(ang - half) * d, top.y + sin(ang - half) * d); lineTo(top.x + cos(ang + half) * d, top.y + sin(ang + half) * d); close() }, a, al(.05f * cone))
            drawRect(Brush.radialGradient(listOf(a.copy(alpha = al(.12f * cone)), a.copy(alpha = 0f)), at, r * 1.5f), size = Size(w, h))
        }
        if (r > 600) mark() else masked(Brush.radialGradient(0f to Color.Black, (max(0f, r - 22) / (r + 22)) to Color.Black, 1f to Color.Transparent, center = at, radius = r + 22)) {
            mark(); for (i in 0 until 50) dot(a, Offset(hash(i + 500) * w + sin(t * .0006f + i) * 18, hash(i + 600) * h - t * .012f * hash(i + 700)), 1f, .35f * cone)
        }
        landStar(t, 1950f)
    }
}
