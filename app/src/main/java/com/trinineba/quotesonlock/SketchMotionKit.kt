package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/*
 * Shared bits for the motion wallpapers designed as 300 x 650 phone mockups (Melting hours, Night drive, Terminal
 * glow, the Green Bartender). Those scenes draw in mockup units: the design space is exactly 3.6 times larger, so
 * each one scales by [MOCK] and keeps the mockup's numbers. Everything that moves is a function of the time alone.
 *
 * The tab bar rule: the app's floating tab bar covers roughly the bottom 13% of the screen (mockup y > 565 on a
 * 300 x 650 phone). Keep anything meant to be read or noticed (words, numbers, a focal object) above [BAR_SAFE_Y]
 * and give the bottom of every scene only ground, floor, water or texture.
 */

/** Design units per mockup unit (1080 / 300 = 2340 / 650). */
internal const val MOCK = 3.6f
internal const val MW = 300f
internal const val MH = 650f
/** Lowest mockup y for text and focal objects, so the tab bar never covers them. */
internal const val BAR_SAFE_Y = 530f

/** Smooth step from 0 at [a] to 1 at [b]. */
internal fun sstep(a: Float, b: Float, x: Float): Float {
    val u = clampf((x - a) / (b - a), 0f, 1f)
    return u * u * (3f - 2f * u)
}

/** A steady pseudo-random number in 0..1 for any [n] (the mockups' sine hash). */
internal fun hash1(n: Float): Float {
    val v = sinf(n * 127.1f + 311.7f) * 43758.5453f
    return v - floor(v)
}

/** rgba from floats, clamped. */
internal fun rgbaC(r: Float, g: Float, b: Float, a: Float): Int =
    rgba(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255), a.coerceIn(0f, 1f))

/**
 * Draws [bmp] bent over a soft [n] x [n] mesh: [map] gives where each point (u, v from -1 to 1) of the picture lands.
 * Cells that are stretched down get a little darker, squashed ones a little lighter, so the folds read.
 */
internal class MeshWarp(private val n: Int = 16) {
    private val verts = FloatArray((n + 1) * (n + 1) * 2)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shadeP = SPath()

    fun draw(k: Sk, bmp: Bitmap, size: Float, map: (Float, Float, FloatArray) -> Unit) {
        val p = FloatArray(2)
        var o = 0
        for (j in 0..n) for (i in 0..n) {
            map(i.toFloat() / n * 2f - 1f, j.toFloat() / n * 2f - 1f, p)
            verts[o++] = p[0]; verts[o++] = p[1]
        }
        val c: Canvas = k.cv
        // the mesh spreads the bitmap over the vertices; scale its pixels into mockup units first
        c.save()
        val s = size / bmp.width
        c.scale(s, s)
        for (q in verts.indices) verts[q] /= s
        c.drawBitmapMesh(bmp, n, n, verts, 0, null, 0, paint)
        c.restore()
        for (q in verts.indices) verts[q] *= s
        val h = size / n
        for (j in 0 until n) for (i in 0 until n) {
            val u0 = i.toFloat() / n * 2f - 1f
            val v0 = j.toFloat() / n * 2f - 1f
            val u1 = u0 + 2f / n
            val v1 = v0 + 2f / n
            val near = (if (u0 * u1 > 0) min(u0 * u0, u1 * u1) else 0f) + (if (v0 * v1 > 0) min(v0 * v0, v1 * v1) else 0f)
            if (near > 1f) continue
            val a = (j * (n + 1) + i) * 2
            val b = a + 2
            val cc = a + (n + 1) * 2
            val d = cc + 2
            val st = hypot(verts[cc] - verts[a], verts[cc + 1] - verts[a + 1]) / h
            val wd = hypot(verts[b] - verts[a], verts[b + 1] - verts[a + 1]) / h
            val kk = st / max(.3f, wd)
            val col = when {
                kk > 1.25f -> rgba(50, 25, 8, min(.3f, (kk - 1.25f) * .16f))
                wd < .75f -> rgba(255, 240, 200, min(.18f, (.75f - wd) * .4f))
                else -> continue
            }
            shadeP.reset()
            shadeP.moveTo(verts[a], verts[a + 1]); shadeP.lineTo(verts[b], verts[b + 1])
            shadeP.lineTo(verts[d], verts[d + 1]); shadeP.lineTo(verts[cc], verts[cc + 1]); shadeP.close()
            k.fs(col); k.fill(shadeP)
        }
    }
}
