package com.trinineba.quotesonlock

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * "The stars wake": when a new quote arrives, the stars of The Starry Night light up one after
 * another across the sky. Each core flares, its halo turns a little, and two rings of short brush
 * dashes ripple out from it and fade. The flare and turn are done by [SWIRL_SHADER] (the `stars`
 * uniform); the rings are drawn on top by [drawRings]. Shared by the app and the live wallpaper.
 */
internal object StarryStars {
    /** Stars and the moon in the painting: centre x, centre y and halo radius, as fractions of its height (x of its width). */
    private val STARS = arrayOf(
        floatArrayOf(135f, 42f, 55f), floatArrayOf(297f, 33f, 30f), floatArrayOf(440f, 40f, 40f),
        floatArrayOf(522f, 65f, 32f), floatArrayOf(782f, 80f, 55f), floatArrayOf(303f, 175f, 45f),
        floatArrayOf(905f, 235f, 50f), floatArrayOf(418f, 325f, 35f), floatArrayOf(58f, 455f, 28f),
        floatArrayOf(168f, 480f, 40f), floatArrayOf(455f, 520f, 60f), floatArrayOf(1160f, 165f, 110f),
    ).sortedBy { it[0] + 0.5f * it[1] } // a wave from left to right, the top a little first

    private const val PAINT_W = 1280f
    private const val PAINT_H = 1014f

    /** The number of `float4` entries in the shader's `stars` array. */
    const val COUNT = 12

    /** Seconds between one star and the next. */
    private const val STEP = 0.14f

    /** How long the whole wake lasts, in seconds. */
    const val SECONDS = 2.5f

    /** Seconds into the wake at [now] for a wake that started at [start], or -1 when none is running. */
    fun progress(start: Long, now: Long = SystemClock.uptimeMillis()): Float {
        if (start == 0L) return -1f
        val u = (now - start) / 1000f
        return if (u in 0f..SECONDS) u else -1f
    }

    /** One star's brightness, 0–1, [u] seconds after its own turn began: a quick rise and a slow fade. */
    private fun envelope(u: Float): Float {
        if (u <= 0f || u >= 1.6f) return 0f
        if (u < 0.3f) { val x = u / 0.3f; return x * x * (3f - 2f * x) }
        val x = (u - 0.3f) / 1.3f
        return (1f - x) * (1f - x) * (1f + 2f * x)
    }

    private inline fun forVisible(
        left: Float, top: Float, iw: Float, ih: Float, width: Float,
        block: (index: Int, star: Int, x: Float, y: Float, r: Float) -> Unit,
    ) {
        var index = 0
        STARS.forEachIndexed { i, s ->
            val x = left + s[0] / PAINT_W * iw
            val y = top + s[1] / PAINT_H * ih
            val r = s[2] / PAINT_H * ih
            if (x > -r && x < width + r) { block(index, i, x, y, r); index++ }
        }
    }

    /**
     * The `stars` uniform for [u] seconds into a wake (or -1 for none), for the painting drawn at
     * [left], [top] and [iw] x [ih] on a screen [width] wide: x, y, radius and brightness per star.
     */
    fun uniform(u: Float, left: Float, top: Float, iw: Float, ih: Float, width: Float): FloatArray {
        val out = FloatArray(COUNT * 4)
        if (u < 0f) return out
        forVisible(left, top, iw, ih, width) { index, star, x, y, r ->
            val e = envelope(u - index * STEP)
            out[star * 4] = x
            out[star * 4 + 1] = y
            out[star * 4 + 2] = r
            out[star * 4 + 3] = e
        }
        return out
    }

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val oval = RectF()

    private val flare = SkyKit.Glow(android.graphics.PorterDuff.Mode.ADD)

    /** The stars' cores lighting up, [u] seconds into a wake, for a painting whose shader doesn't do it itself. */
    fun drawFlares(canvas: Canvas, u: Float, left: Float, top: Float, iw: Float, ih: Float, width: Float) {
        if (u < 0f) return
        forVisible(left, top, iw, ih, width) { index, _, x, y, r ->
            val e = envelope(u - index * STEP)
            flare.draw(canvas, x, y, r * 2.4f, 0x6E6430, e * .8f)
            flare.draw(canvas, x, y, r * 1.2f, 0xC8B45A, e * .55f)
        }
    }

    /** The rippling rings of brush dashes, [u] seconds into a wake, over the painting placed as in [uniform]. */
    fun drawRings(canvas: Canvas, u: Float, left: Float, top: Float, iw: Float, ih: Float, width: Float) {
        if (u < 0f) return
        forVisible(left, top, iw, ih, width) { index, star, x, y, r ->
            for (j in 0..1) {
                val v = u - index * STEP - 0.12f - j * 0.28f
                if (v < 0f || v > 1.1f) continue
                val p = v / 1.1f
                val rad = r * (0.9f + 1.4f * (1f - (1f - p) * (1f - p)))
                val alpha = (1f - p).pow(1.5f) * min(1f, v / 0.12f)
                // Each ring starts at its own angle and turns slowly, the second one the other way.
                val turn = (star * 137 + j * 71) % 360 + v * 40f * (if (j == 0) 1f else -1f)
                val dashes = max(10, (2f * Math.PI.toFloat() * rad / (0.041f * width)).toInt())
                val sweep = 360f / dashes
                val w = max(0.005f * width, r * 0.08f)
                oval.set(x - rad, y - rad, x + rad, y + rad)
                for (q in 0 until dashes) {
                    val warm = (q + j) % 3 != 0
                    val rgb = if (warm) 0xFFF0B4 else 0xC8E1FF
                    // A soft, wide stroke under a crisp one: the glow of fresh paint catching the light.
                    ring.strokeWidth = w * 3f
                    ring.color = (((alpha * 60f).toInt() shl 24) or rgb)
                    canvas.drawArc(oval, turn + q * sweep, sweep * 0.55f, false, ring)
                    ring.strokeWidth = w
                    ring.color = (((alpha * 245f).toInt() shl 24) or rgb)
                    canvas.drawArc(oval, turn + q * sweep, sweep * 0.55f, false, ring)
                }
            }
        }
    }
}
