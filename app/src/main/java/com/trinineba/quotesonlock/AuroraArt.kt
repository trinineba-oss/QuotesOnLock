package com.trinineba.quotesonlock

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.Half
import androidx.annotation.RequiresApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The northern lights over a still lake: three curtains of light that hang in the sky in depth, over pines and far
 * hills, and lie again on the water. Where each curtain hangs and how bright it is at each distance is worked out once
 * a frame ([table]); the lights are then drawn at a third of the size, and the lake is the whole view seen again, rippled.
 */
internal class AuroraArt(private val context: Context) {
    private var gpu: Any? = null
    private var gpuFailed = false
    private var still: Bitmap? = null
    private val dim = Paint(Paint.FILTER_BITMAP_FLAG)

    /** Draws it [t] seconds in over a [w] x [h] canvas; [power] is the Lights setting, [wake] seconds into a new quote's swell (or -1). */
    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, power: Float, wake: Float, moving: Boolean) {
        val g = if (!moving || gpuFailed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !SkyKit.shades(canvas)) null
        // A graphics driver that refuses the shaders leaves the still picture, never a crash.
        else gpu as? Gpu ?: runCatching { Gpu(context) }.getOrNull().also { gpu = it; gpuFailed = it == null }
        val drawn = g != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && SkyKit.tried(canvas) {
            g.draw(canvas, w, h, t + 30f, power * (1f + .55f * wakeBell(wake, 0f, QuoteWake.SECONDS)))
        }.also { gpuFailed = !it }
        if (!drawn) {
            drawStill(canvas, w, h, power, still ?: SkyKit.picture(context, R.drawable.aurora_still).also { still = it }, dim)
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private class Gpu(context: Context) {
        private val lights = RuntimeShader(LIGHTS)
        private val scene = RuntimeShader(LAKE).apply {
            for ((name, id) in listOf("sky" to R.drawable.aurora_sky, "stars" to R.drawable.aurora_stars, "land" to R.drawable.aurora_land)) setInputShader(name, SkyKit.sampled(SkyKit.picture(context, id)))
            setInputBuffer("rip", SkyKit.sampled(SkyKit.picture(context, R.drawable.aurora_rip), Shader.TileMode.REPEAT))
        }
        private val small = SkyKit.Small("lights")
        private val whole = RenderNode("lake")
        private val values = FloatArray(COLUMNS * 3 * 4)
        private val bytes = ByteBuffer.allocateDirect(COLUMNS * 3 * 8).order(ByteOrder.nativeOrder())
        // Three, taken in turn, so one is never being read for the last picture while it is filled for the next.
        private val sheets = List(3) { Bitmap.createBitmap(COLUMNS, 3, Bitmap.Config.RGBA_F16) }
        private var turn = 0

        @SuppressLint("HalfFloat") // the half floats are only packed into the picture's bytes, never reckoned with
        fun draw(canvas: Canvas, w: Float, h: Float, t: Float, power: Float) {
            table(t, values)
            bytes.rewind()
            for (v in values) bytes.putShort(Half.toHalf(v))
            bytes.rewind()
            turn = (turn + 1) % sheets.size
            sheets[turn].copyPixelsFromBuffer(bytes)
            lights.setInputBuffer("sheets", SkyKit.sampled(sheets[turn]))
            val hz = HORIZON * h
            val sw = ceil(w / 3f).toInt(); val sh = ceil(hz / 3f).toInt()
            lights.setFloatUniform("res", sw.toFloat(), sh.toFloat())
            lights.setFloatUniform("aspect", hz / w)
            lights.setFloatUniform("power", power)
            val iw = ceil(w).toInt(); val ih = ceil(h).toInt()
            whole.setPosition(0, 0, iw, ih)
            val c = whole.beginRecording(iw, ih)
            try { small.draw(c, lights, sw, sh, w, hz) } finally { whole.endRecording() }
            scene.setFloatUniform("wide", w)
            scene.setFloatUniform("hz", hz)
            scene.setFloatUniform("time", t % 3600f)
            whole.setRenderEffect(RenderEffect.createRuntimeShaderEffect(scene, "lights"))
            canvas.drawRenderNode(whole)
        }
    }

    companion object {
        /** Where the water meets the far shore, down the screen. */
        const val HORIZON = .715f

        /** Distances in the table, nearest first (closer together near by). */
        const val COLUMNS = 512

        /** For each curtain: how far to one side it hangs, a number that makes it its own, and its pace. */
        private val SHEETS = arrayOf(floatArrayOf(-.06f, 1.3f, 1f), floatArrayOf(.62f, 4.1f, .9f), floatArrayOf(-.95f, 7.7f, 1.1f))

        /** The still picture, for pictures painted off the screen and phones that can't run the shaders, lighter or darker with [power]. */
        fun drawStill(canvas: Canvas, w: Float, h: Float, power: Float, b: Bitmap, paint: Paint = Paint(Paint.FILTER_BITMAP_FLAG)) {
            val k = (.72f + .28f * power).coerceIn(.6f, 1.3f)
            paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setScale(k, k, k, 1f) })
            SkyKit.cover(canvas, b, w, h, paint)
        }

        private fun hash(n0: Int): Float {
            var n = n0
            n = (n xor (n ushr 15)) * 0x2c1b3c6d
            n = (n xor (n ushr 12)) * 0x297a2d39
            return ((n xor (n ushr 15)).toLong() and 0xFFFFFFFFL) / 4294967296f
        }

        private fun noise(x: Float, s: Int): Float {
            val i = floor(x); val f = x - i; val u = f * f * (3f - 2f * f); val n = i.toInt() + s * 7919
            return hash(n) * (1f - u) + hash(n + 1) * u
        }

        private fun step(a: Float, b: Float, x: Float): Float { val v = ((x - a) / (b - a)).coerceIn(0f, 1f); return v * v * (3f - 2f * v) }

        /** Fills [out] with, for each curtain (row) and distance (column): where it hangs, how bright it is and how it slants. */
        fun table(time: Float, out: FloatArray) {
            for (r in 0 until 3) {
                val (off, s, pace) = SHEETS[r]
                val t = time * pace
                // Calmer and livelier spells, each curtain in its own time.
                val dance = .55f + .45f * step(.25f, .7f, noise(t * .11f + r * 3.7f, r + 41))
                val a1 = .55f * sin(t * .045f + s); val a2 = .8f * sin(t * .07f)
                val sway = off + .10f * sin(t * .21f + s * 2f)
                val back = .075f * (.6f + .4f * sin(t * .27f + s))
                // Broad folds run away along it, smaller ones come back, and its hem flutters.
                fun hang(z: Float) = sway + (.13f + .10f * min(z, 4f)) * sin(z * .8f + s + a1) + .17f * sin(z * 1.75f - s * 2f + a2) +
                    dance * (.15f * sin(z * 2.3f - t * .62f + s) + back * sin(z * 4.6f + t * .88f + s * 3f) + .026f * sin(z * 11f - t * 1.7f + s * 5f))
                for (i in 0 until COLUMNS) {
                    val e = (i + .5f) / COLUMNS; val z = e * e * 9f
                    val l = ln(z + .12f) + 4f
                    val a = noise(l * 19f + t * .364f, r + 1); val b = noise(l * 33f - t * .528f, r + 11); val d = noise(l * 6.5f + t * .18f, r + 21)
                    val ray = (.42f + (.08f + 1.5f * a * a * (.45f + .75f * b) * (.45f + .95f * d) - .42f) * step(.6f, 2.4f, z) * .92f) *
                        (1f + .28f * dance * sin(l * 26f + t * 3.1f) * step(.7f, 2.2f, z))
                    val swell = .25f + 1.1f * step(.08f, .85f, noise(z * .75f + t * .17f, r + 31))
                    // Bright waves race along it, one way and the other.
                    val pulse = 1f + dance * (.95f * exp(-((z * .9f - t * 1.25f + s * 3f).mod(9f) - 1.2f).pow(2) * 2.4f) + .55f * exp(-((z * 1.1f + t * .8f + s * 5f).mod(11f) - 1.2f).pow(2) * 3.2f))
                    val j = (r * COLUMNS + i) * 4
                    out[j] = hang(z); out[j + 1] = ray * swell * pulse; out[j + 2] = (hang(z + .01f) - hang(z - .01f)) / .02f; out[j + 3] = 1f
                }
            }
        }
    }
}

/** The curtains of light over a shore along the bottom of the picture; the square root of the light, so a small picture keeps the dark ones smooth. */
internal const val LIGHTS = """
uniform float2 res;
uniform float aspect;
uniform float power;
uniform shader sheets;
float one(float2 p, float row, float w, float dh) {
    float4 s = float4(sheets.eval(float2(sqrt(p.y / 9.0) * 512.0, row)));
    float k = (s.b * p.y - p.x) * dh * 1.05;
    float w2 = w * w + k * k;
    float d = p.x - s.r;
    return exp(-d * d / w2) * s.g * w / sqrt(w2);
}
half4 main(float2 at) {
    float2 q = float2(at.x / res.x - 0.5, (1.0 - at.y / res.y) * aspect);
    float3 rd = normalize(float3(q.x * 1.05, q.y * 0.95 + 0.05, 1.15));
    float3 c = float3(0.0);
    // Each spot starts its walk through the light a little further on than the next, so the steps don't show as rungs.
    float off = fract(52.98 * fract(dot(at, float2(0.0671, 0.00584))));
    for (int i = 0; i < 30; i++) {
        float n = (float(i) + off) / 30.0;
        float a = n * (0.55 + 0.45 * n);
        float da = 0.55 + 0.9 * n;
        float high = 1.0 + a * a * 1.30;
        float dh = 2.6 * a * da / (30.0 * high) + 0.004;
        float2 p = rd.xz * (high / rd.y);
        if (p.y < 9.0) {
            float s = one(p, 0.5, 0.046, dh) * 1.75 + one(p, 1.5, 0.056, dh) * 1.05 + one(p, 2.5, 0.070, dh) * 0.85;
            float fall = exp(-a * 2.7) + 0.24 * smoothstep(0.26, 0.62, a) * (1.0 - a);
            float3 k = mix(float3(0.14, 1.0, 0.47), float3(0.08, 0.76, 0.80), smoothstep(0.08, 0.38, a));
            k = mix(k, float3(0.50, 0.24, 1.0), smoothstep(0.28, 0.66, a));
            k = mix(float3(1.0, 0.42, 0.62), k, smoothstep(0.0, 0.05, a) * 0.6 + 0.4);
            c += k * (s * smoothstep(0.0, 0.03, a) * fall * da * exp(-p.y * 0.15) * (1.0 + a * 0.8));
        }
    }
    c *= 0.28 * power * mix(1.0, 0.36, smoothstep(0.62, 0.84, rd.y));
    c += float3(0.0035, 0.021, 0.016) * exp(-q.y * 2.4) * power;
    return half4(half3(clamp(sqrt(c / (1.0 + 0.42 * max(c.r, max(c.g, c.b))) * 0.92), 0.0, 1.0)), 1.0);
}
"""

/** The whole view: sky, lights, stars and land down to the shore at [hz], and under it the same again on the water. */
internal const val LAKE = """
uniform shader lights;
uniform shader sky;
uniform shader stars;
uniform shader land;
uniform shader rip;
uniform float wide;
uniform float hz;
uniform float time;
float3 view(float2 s) {
    float2 t = float2(s.x + 0.5, 1.0 - s.y / max(hz / wide, 1.549));
    float3 l = float3(lights.eval(float2(t.x * wide, clamp(hz - s.y * wide, 0.5, hz - 1.0))).rgb);
    l *= l;
    float3 k = float3(sky.eval(t * float2(540.0, 836.0)).rgb);
    k *= k;
    float3 st = float3(stars.eval(t * float2(1080.0, 1673.0)).rgb);
    float4 g = float4(land.eval(t * float2(1080.0, 1673.0)));
    float tw = 0.78 + 0.22 * sin(time * 1.4 + s.x * 91.0 + s.y * 57.0);
    float3 c = k + l + st * st * tw * (1.0 - 0.65 * clamp(l.g * 1.6, 0.0, 1.0));
    float3 e = g.rgb / max(g.a, 0.004);
    return mix(c, e * e, g.a);
}
half4 main(float2 at) {
    float2 p = at / wide;
    float y = hz / wide - p.y;
    float3 c;
    if (y >= 0.0) {
        c = view(float2(p.x - 0.5, y));
    } else {
        float d = -y;
        float r = float(rip.eval(float2(p.x * 0.55, 1.0 - (0.23 * log(d + 0.035) + time * 0.006)) * 256.0).r) - 0.5;
        r += 0.6 * (float(rip.eval(float2(p.x * 1.7 + 0.3, 1.0 - (0.61 * log(d + 0.05) - time * 0.011)) * 256.0).r) - 0.5);
        float2 s = float2(p.x - 0.5 + r * 0.030 * (0.10 + d * 1.7), d * 1.03 + r * 0.13 * (0.05 + d * 1.5));
        c = view(float2(clamp(s.x, -0.499, 0.499), max(s.y, 0.004)));
        c *= mix(0.66, 0.34, smoothstep(0.0, 0.60, d));
        c += float3(0.0012, 0.0052, 0.0085) + max(r, 0.0) * float3(0.006, 0.022, 0.022) * exp(-d * 5.0);
    }
    c = sqrt(c);
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.20);
    return half4(half3(clamp(c, 0.0, 1.0)), 1.0);
}
"""
