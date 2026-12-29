package dev.tachyon.sentinel.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import dev.tachyon.sentinel.data.FilterLook
import dev.tachyon.sentinel.data.ScreenFilter
import dev.tachyon.sentinel.data.look

/** Screen filters need Android 13: before it, a layer can't run a shader over what it draws. */
val screenFiltersWork get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * Lays [filter] over everything inside, at [strength] (0 to 1). Does nothing for NONE or before Android 13.
 * The layer stays in place when the filter is NONE, with no effect on it: taking the layer away and putting it back
 * as the filter went off and on left the painted wallpapers undrawn.
 */
@Composable
fun Modifier.screenFilter(filter: ScreenFilter, strength: Float): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    val dp = LocalDensity.current.density
    // a phone whose shader compiler refuses it just shows no filter
    val shader = remember { runCatching { RuntimeShader(RECIPE) }.getOrNull() } ?: return this
    val look = filter.look
    return graphicsLayer {
        clip = true
        renderEffect = look?.let { lookEffect(shader, it, strength, dp, size.width, size.height) }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lookEffect(shader: RuntimeShader, look: FilterLook, strength: Float, dp: Float, w: Float, h: Float) = with(shader) {
    setFloatUniform("size", w, h)
    setFloatUniform("strength", strength)
    setFloatUniform("dp", dp)
    for ((name, v) in listOf("fringe" to look.fringe, "soft" to look.soft, "sat" to look.sat, "contrast" to look.contrast, "gamma" to look.gamma,
        "vignette" to look.vignette, "grain" to look.grain, "scan" to look.scan, "aperture" to look.aperture)) setFloatUniform(name, v)
    for ((name, v) in listOf("glow" to look.glow, "lo" to look.lo, "hi" to look.hi, "tint" to look.cast, "leak" to look.leak)) setFloatUniform(name, v[0], v[1], v[2])
    RenderEffect.createRuntimeShaderEffect(this, "content").asComposeRenderEffect()
}

/**
 * The one recipe behind every filter, in order: red and blue drift apart toward the edges, a slight blur and a glow mix in,
 * color and contrast change, black and white move to [lo] and [hi] with a gamma and a color cast, a light leaks in at the top left,
 * the sides darken, then scanlines, tube stripes and grain. The numbers come from a [FilterLook].
 */
internal const val RECIPE = """
uniform shader content;
uniform float2 size;
uniform float strength;
uniform float dp;
uniform float fringe;
uniform float soft;
uniform float sat;
uniform float contrast;
uniform float gamma;
uniform float vignette;
uniform float grain;
uniform float scan;
uniform float aperture;
uniform float3 glow;
uniform float3 lo;
uniform float3 hi;
uniform float3 tint;
uniform float3 leak;

float hash(float2 p) { return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453); }
float3 at(float2 p) { return float3(content.eval(clamp(p, float2(0.5), size - float2(0.5))).rgb); }

half4 main(float2 xy) {
    half4 base = content.eval(xy);
    float2 c = xy / size - 0.5;
    float reach = pow(min(1.0, length(float2(c.x, c.y * size.y / size.x * 0.55)) / 0.6), 1.6) * fringe * dp;
    float2 o = (length(c) > 0.0 ? normalize(c) : float2(0.0)) * reach;
    float s = 0.7 * dp;
    float3 blur = (at(xy + float2(s, 0.0)) + at(xy - float2(s, 0.0)) + at(xy + float2(0.0, s)) + at(xy - float2(0.0, s))) * 0.25;
    float g = 5.0 * dp;
    float3 halo = (at(xy + float2(g, g)) + at(xy + float2(-g, g)) + at(xy + float2(g, -g)) + at(xy + float2(-g, -g))) * 0.25;
    float3 col = float3(at(xy + o).r, float(base.g), at(xy - o).b) * (1.0 - soft) + blur * soft;
    col = 1.0 - (1.0 - col) * (1.0 - halo * glow);
    float l = dot(col, float3(0.2126, 0.7152, 0.0722));
    col = clamp(mix(float3(l), col, sat), 0.0, 1.0);
    col = contrast >= 0.0 ? col + (col * col * (3.0 - 2.0 * col) - col) * contrast : col + (0.5 - col) * -contrast;
    col = (lo + (hi - lo) * pow(col, float3(gamma))) * tint;
    float2 uv = xy / size;
    float corner = max(0.0, 1.0 - length(float2(uv.x, uv.y * 1.3)) / 0.55);
    col += leak * corner * corner;
    col *= 1.0 - min(0.25 * vignette, (pow(abs(c.x) * 2.0, 3.0) * 0.18 + pow(abs(c.y) * 2.0, 4.0) * 0.08) * vignette);
    if (mod(floor(xy.y / dp), 2.0) < 0.5) col *= 1.0 - scan;
    float stripe = mod(floor(xy.x), 3.0);
    col *= float3(stripe < 0.5 ? 1.0 + aperture : 1.0 - aperture * 0.5, stripe >= 0.5 && stripe < 1.5 ? 1.0 + aperture : 1.0 - aperture * 0.5,
        stripe >= 1.5 ? 1.0 + aperture : 1.0 - aperture * 0.5);
    col += (hash(xy) + hash(xy.yx + 7.0) - 1.0) * grain;
    return half4(half3(mix(float3(base.rgb), clamp(col, 0.0, 1.0), strength)), base.a);
}
"""
