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
import dev.tachyon.sentinel.data.ScreenFilter

/** Screen filters need Android 13: before it, a layer can't run a shader over what it draws. */
val screenFiltersWork get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** Lays [filter] over everything inside, at [strength] (0 to 1). Does nothing for NONE or before Android 13. */
@Composable
fun Modifier.screenFilter(filter: ScreenFilter, strength: Float): Modifier =
    if (filter == ScreenFilter.NONE || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) this else filmLayer(strength)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.filmLayer(strength: Float): Modifier {
    val dp = LocalDensity.current.density
    // a phone whose shader compiler refuses it just shows no filter
    val shader = remember { runCatching { RuntimeShader(FILM) }.getOrNull() } ?: return this
    return graphicsLayer {
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("strength", strength)
        shader.setFloatUniform("dp", dp)
        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}

/**
 * FILM: a film photo. Blacks lift to a soft charcoal and whites stop short of white, with a green-grey cast, a little less color,
 * fine grain, a touch of softness and glow, red and blue drifting apart toward the edges, a warm light leak in the top-left corner
 * and gently darker sides. Measured from a screenshot of the look.
 */
internal const val FILM = """
uniform shader content;
uniform float2 size;
uniform float strength;
uniform float dp;

float hash(float2 p) { return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453); }
float3 at(float2 p) { return float3(content.eval(clamp(p, float2(0.5), size - float2(0.5))).rgb); }

half4 main(float2 xy) {
    half4 base = content.eval(xy);
    float2 c = xy / size - 0.5;
    float reach = pow(min(1.0, length(float2(c.x, c.y * size.y / size.x * 0.55)) / 0.6), 1.6) * 2.2 * dp;
    float2 o = (length(c) > 0.0 ? normalize(c) : float2(0.0)) * reach;
    float s = 0.7 * dp;
    float3 soft = (at(xy + float2(s, 0.0)) + at(xy - float2(s, 0.0)) + at(xy + float2(0.0, s)) + at(xy - float2(0.0, s))) * 0.25;
    float g = 5.0 * dp;
    float3 glow = (at(xy + float2(g, g)) + at(xy + float2(-g, g)) + at(xy + float2(g, -g)) + at(xy + float2(-g, -g))) * 0.25;
    float3 col = float3(at(xy + o).r, float(base.g), at(xy - o).b) * 0.65 + soft * 0.35;
    col = 1.0 - (1.0 - col) * (1.0 - glow * float3(0.14, 0.12, 0.10));
    float l = dot(col, float3(0.2126, 0.7152, 0.0722));
    col = mix(float3(l), col, 0.92);
    col = 0.043 + 0.877 * pow(max(col, float3(0.0)), float3(1.06));
    col *= float3(0.99, 1.02, 0.97);
    float2 uv = xy / size;
    float leak = max(0.0, 1.0 - length(float2(uv.x, uv.y * 1.3)) / 0.55);
    col += float3(0.11, 0.11, 0.06) * leak * leak;
    col *= 1.0 - min(0.25, pow(abs(c.x) * 2.0, 3.0) * 0.18 + pow(abs(c.y) * 2.0, 4.0) * 0.08);
    col += (hash(xy) + hash(xy.yx + 7.0) - 1.0) * 0.034;
    return half4(half3(mix(float3(base.rgb), clamp(col, 0.0, 1.0), strength)), base.a);
}
"""
