package me.ash.reader.brief.motion

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

/**
 * Lede (Batch E): the fluid picture morph, ported from Zenith's cover morph
 * (`FLUID_COVER_AGSL` in PlayerPlatformUi.android.kt, github.com/rezapranata089-bit/Zenith, GPL-3.0).
 * Two layers share one progress: the old picture's UVs are pushed around by organic noise that
 * grows stronger while a noise mask opens it from the middle out, so it melts away to show the new
 * one underneath; the new one starts warped and settles sharp. Android 13 and later (AGSL).
 */
class FluidMorph {
    private val impl: Any? = if (Build.VERSION.SDK_INT >= 33) runCatching { Impl() }.getOrNull() else null

    val supported: Boolean get() = impl != null

    fun effect(incoming: Boolean, progress: Float, direction: Float, seed: Float, width: Float, height: Float, punch: Float = 1f): RenderEffect? {
        if (Build.VERSION.SDK_INT < 33) return null
        return (impl as? Impl)?.effect(incoming, progress, direction, punch, seed, width, height)
    }

    @RequiresApi(33)
    private class Impl {
        private val shader = RuntimeShader(FLUID_AGSL)
        fun effect(incoming: Boolean, progress: Float, direction: Float, punch: Float, seed: Float, width: Float, height: Float): RenderEffect? {
            if (width <= 0f || height <= 0f) return null
            shader.setFloatUniform("size", width, height)
            shader.setFloatUniform("progress", progress)
            shader.setFloatUniform("incoming", if (incoming) 1f else 0f)
            shader.setFloatUniform("dir", direction)
            shader.setFloatUniform("amp", punch)
            shader.setFloatUniform("seed", seed)
            return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }
    }

    companion object {
        /** Zenith's figures: a one-second morph on its artwork easing. */
        const val DURATION_MS = 1_000
        val Easing = CubicBezierEasing(0.32f, 0.08f, 0.14f, 1f)
    }
}

private const val FLUID_AGSL = """
uniform shader content;
uniform float2 size;
uniform float progress;
uniform float incoming;
uniform float dir;
uniform float amp;
uniform float seed;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float vnoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(float2 p) {
    float v = 0.5 * vnoise(p);
    p = p * 2.03 + 17.1;
    v += 0.25 * vnoise(p);
    p = p * 2.03 + 17.1;
    v += 0.125 * vnoise(p);
    return v / 0.875;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / size;
    float2 p = (uv - 0.5) * float2(size.x / size.y, 1.0);
    float t = clamp(progress, 0.0, 1.0);
    float flow = seed + t * 1.4;

    float2 q = float2(
        fbm(p * 1.7 + float2(flow, -flow * 0.6)),
        fbm(p * 1.7 + float2(-flow * 0.7, flow) + 8.3)
    ) - 0.5;
    float r = length(p);
    float2 swirl = float2(-p.y, p.x) * (1.0 - smoothstep(0.0, 0.8, r));

    float e = t * t * (3.0 - 2.0 * t);
    float strength = mix(e, 1.0 - e, incoming);
    float2 disp = (q * 2.0 + swirl * 0.35) * (0.075 * amp * strength);
    float2 sc = clamp(fragCoord + disp * size.y, float2(0.5), size - 0.5);
    float4 col = float4(content.eval(sc));
    if (incoming > 0.5) {
        return half4(col);
    }

    float n = fbm(p * 1.3 + float2(seed * 1.7, -seed) + q * 1.2);
    float f = 0.55 * n + 0.45 * smoothstep(0.0, 0.85, r) + dir * p.x * 0.18;
    float th = mix(-0.4, 1.45, t);
    float a = smoothstep(th - 0.2, th + 0.2, f);

    float lift = 4.0 * a * (1.0 - a) * 0.14 * amp;
    float alpha = col.a * a;
    float3 rgb = col.rgb * a + float3(lift) * alpha;
    return half4(float4(min(rgb, float3(alpha)), alpha));
}
"""
