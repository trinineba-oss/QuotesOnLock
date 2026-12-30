package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.max

/**
 * The Starry Night on a phone: a tall part of the painting, whose paint runs along its own brushstrokes, round the
 * great swirl and every star, while light passes along the strokes. The hills, the village and the cypress keep still.
 * A wide screen keeps the whole painting ([SWIRL_SHADER]).
 */
internal class StarryArt(private val context: Context) {
    private var gpu: Any? = null
    private var gpuFailed = false
    private var still: Bitmap? = null

    /** Draws it [t] seconds in, [wake] seconds into the stars' waking (or -1), over a [w] x [h] canvas. */
    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, wake: Float, moving: Boolean) {
        val s = max(w / WIDE, h / TALL)
        val left = (w - WIDE * s) / 2f
        val g = if (!moving || gpuFailed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !SkyKit.shades(canvas)) null
        // A graphics driver that refuses the shader leaves the still painting, never a crash.
        else gpu as? Gpu ?: runCatching { Gpu(context) }.getOrNull().also { gpu = it; gpuFailed = it == null }
        val drawn = g != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && SkyKit.tried(canvas) { g.draw(canvas, w, h, left, s, t) }.also { gpuFailed = !it }
        if (!drawn) SkyKit.cover(canvas, still ?: SkyKit.picture(context, R.drawable.starry_tall).also { still = it }, w, h)
        if (wake >= 0f) {
            val p = whole(w, h)
            StarryStars.drawFlares(canvas, wake, p[0], p[1], p[2], p[3], w)
            StarryStars.drawRings(canvas, wake, p[0], p[1], p[2], p[3], w)
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private class Gpu(context: Context) {
        private val flow = RuntimeShader(FLOW).apply {
            setInputShader("image", SkyKit.sampled(SkyKit.picture(context, R.drawable.starry_tall)))
            setInputBuffer("flow", SkyKit.sampled(SkyKit.picture(context, R.drawable.starry_flow)))
            setInputBuffer("glow", SkyKit.sampled(SkyKit.picture(context, R.drawable.starry_glow)))
        }
        private val paint = Paint()

        fun draw(canvas: Canvas, w: Float, h: Float, left: Float, s: Float, t: Float) {
            flow.setFloatUniform("place", left, 0f, 1f / (WIDE * s), 1f / (TALL * s))
            flow.setFloatUniform("time", t % 3600f)
            paint.shader = flow
            canvas.drawRect(0f, 0f, w, h, paint)
        }
    }

    companion object {
        /** The size of the tall picture. */
        private const val WIDE = 1216f
        private const val TALL = 2162f

        /** Where the tall picture was cut from the painting, as fractions of its width and height. */
        const val CUT_LEFT = .222f
        const val CUT_TOP = .008f
        const val CUT_HIGH = .98f
        const val CUT_WIDE = CUT_HIGH * .5625f * 3041f / 3840f

        /** Whether a [w] x [h] screen shows the tall picture rather than the whole painting. */
        fun tall(w: Float, h: Float) = w < h * .72f

        /** Where the whole painting would lie (left, top, width, height) for the tall picture to be where it is on a [w] x [h] screen. */
        fun whole(w: Float, h: Float): FloatArray {
            val s = max(w / WIDE, h / TALL)
            val iw = WIDE * s / CUT_WIDE; val ih = TALL * s / CUT_HIGH
            return floatArrayOf((w - WIDE * s) / 2f - CUT_LEFT * iw, -CUT_TOP * ih, iw, ih)
        }
    }
}

/**
 * The paint carried along the brushstrokes: [flow] holds which way they run (red, green) and a slow unevenness (blue),
 * [glow] the light of the stars (red), light lying along the strokes (green) and where the sky is (blue). Two copies
 * take turns, each fading out before it has been carried too far.
 */
internal const val FLOW = """
uniform shader image;
uniform shader flow;
uniform shader glow;
uniform float4 place;
uniform float time;
const float2 IMAGE = float2(1216.0, 2162.0);
const float2 FLOW = float2(348.0, 619.0);
const float2 GLOW = float2(522.0, 928.0);
const float2 REACH = float2(0.172, 0.0967);
half4 main(float2 p) {
    float2 uv = (p - place.xy) * place.zw;
    float4 f = float4(flow.eval(uv * FLOW));
    float2 v = (f.rg - 0.502) * REACH;
    float a = fract(time / 6.0 + f.b * 2.0);
    float b = fract(a + 0.5);
    float w = abs(2.0 * a - 1.0);
    w = w * w * (3.0 - 2.0 * w);
    a -= 0.5;
    b -= 0.5;
    float2 va = (float4(flow.eval((uv - v * a * 0.5) * FLOW)).rg - 0.502) * REACH;
    float2 vb = (float4(flow.eval((uv - v * b * 0.5) * FLOW)).rg - 0.502) * REACH;
    float3 c = mix(float3(image.eval((uv - va * a) * IMAGE).rgb), float3(image.eval((uv - vb * b) * IMAGE).rgb), w);
    float3 g = float3(glow.eval(uv * GLOW).rgb);
    g.b *= 1.0 - 0.72 * g.r;
    float l = mix(float(glow.eval((uv - va * 1.5 * a) * GLOW).g), float(glow.eval((uv - vb * 1.5 * b) * GLOW).g), w) - 0.5;
    c *= 1.0 + g.b * l * 1.15;
    c += max(l - 0.14, 0.0) * g.b * float3(0.34, 0.36, 0.30);
    c *= 1.0 + g.r * (0.10 + 0.18 * sin(time * 1.1 + f.b * 40.0));
    return half4(half3(clamp(c, 0.0, 1.0)), 1.0);
}
"""
