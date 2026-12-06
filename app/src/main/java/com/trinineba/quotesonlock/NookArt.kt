package com.trinineba.quotesonlock

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The reading nook at night: a window streaming with rain over a city's lights, a cat asleep on the sill beside a
 * steaming mug, and one warm lamp. The scene behind the most-watched relaxation videos, drawn on a plain Android canvas
 * so the app background, the share picture and the live wallpaper share one picture. One slow main motion (the rain),
 * and small ones: drops sliding down the glass, steam, the cat breathing.
 *
 * Drawn in a 300 × 650 design space, scaled to cover the screen. Not thread-safe; call from one thread at a time.
 */
internal object NookArt {
    private const val W = 300f
    private const val H = 650f
    private const val WX = 40f
    private const val WY = 205f
    private const val WW = 220f
    private const val WH = 250f
    private const val SILL = WY + WH

    /** Night is slow: the rain and the steam move at a little over half speed. */
    private const val PACE = 0.55f

    private const val WARM_R = 255
    private const val WARM_G = 165
    private const val WARM_B = 85

    private class Block(val x: Float, val w: Float, val h: Float, val lit: BooleanArray)
    private class Drop(var x: Float, var y: Float, var r: Float, var v: Float, var hold: Float)

    private val rnd = Random(7)
    private val city = List(9) { i ->
        Block(i * 27f + rnd.nextFloat() * 8f, 20f + rnd.nextFloat() * 14f, 40f + rnd.nextFloat() * 70f, BooleanArray(12) { rnd.nextFloat() < 0.35f })
    }
    private val bokeh: List<RadialGradient> = List(10) {
        val x = WX + rnd.nextFloat() * WW
        val y = WY + (0.45f + rnd.nextFloat() * 0.4f) * WH
        val r = 4f + rnd.nextFloat() * 9f
        val warm = rnd.nextFloat() < 0.6f
        val c = if (warm) argb(140, 255, 200, 140) else argb(140, 170, 200, 255)
        RadialGradient(x, y, r * 2f, c, c and 0x00FFFFFF, Shader.TileMode.CLAMP)
    }
    private val drops = List(34) { Drop(rnd.nextFloat() * WW, rnd.nextFloat() * WH, 1f + rnd.nextFloat() * 2.2f, 0f, rnd.nextFloat() * 4f) }
    private var lastT = Float.NaN

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val oval = RectF()
    private val rain = FloatArray(80 * 4)

    private val wall = LinearGradient(0f, 0f, 0f, H, intArrayOf(0xFF0C0907.toInt(), 0xFF241A15.toInt(), 0xFF0C0907.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    private val sky = LinearGradient(0f, WY, 0f, SILL, 0xFF0A1124.toInt(), 0xFF1A2442.toInt(), Shader.TileMode.CLAMP)
    private val mist = LinearGradient(0f, SILL - 70f, 0f, SILL, 0x00C8D2E6, 0x1FC8D2E6, Shader.TileMode.CLAMP)
    private val sillWood = LinearGradient(0f, SILL, 0f, SILL + 20f, 0xFF6B4A33.toInt(), 0xFF2A1C13.toInt(), Shader.TileMode.CLAMP)
    private val lampGlow = RadialGradient(
        248f, SILL - 48f, 300f,
        intArrayOf(argb(105, WARM_R, WARM_G, WARM_B), argb(31, WARM_R, WARM_G, WARM_B), argb(0, WARM_R, WARM_G, WARM_B)),
        floatArrayOf(0f, 0.25f, 1f), Shader.TileMode.CLAMP,
    )
    private val vignette = RadialGradient(150f, 330f, 420f, intArrayOf(0x00000000, 0x00000000, 0x8C000000.toInt()), floatArrayOf(0f, 0.38f, 1f), Shader.TileMode.CLAMP)

    private fun argb(a: Int, r: Int, g: Int, b: Int): Int = (a shl 24) or (r shl 16) or (g shl 8) or b

    /** Draws the nook at [t] seconds; the same [t] twice draws the same still picture. */
    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, density: Float) {
        var dt = if (lastT.isNaN()) 0f else t - lastT
        if (dt < 0f || dt > 0.25f) dt = 1f / 30f
        lastT = t
        val s = max(w / W, h / H)
        canvas.save()
        canvas.translate((w - W * s) / 2f, (h - H * s) / 2f)
        canvas.scale(s, s)
        drawRoom(canvas, t, dt)
        canvas.restore()
    }

    private fun drawRoom(c: Canvas, t: Float, dt: Float) {
        paint.shader = wall
        c.drawRect(0f, 0f, W, H, paint)
        paint.shader = null

        // ---- outside the window --------------------------------------------------------------------------------
        c.save()
        c.clipRect(WX, WY, WX + WW, SILL)
        paint.shader = sky
        c.drawRect(WX, WY, WX + WW, SILL, paint)
        bokeh.forEach { g -> paint.shader = g; c.drawRect(WX, WY, WX + WW, SILL, paint) }
        paint.shader = null
        city.forEach { b ->
            val x = WX + b.x - 6f
            val y = SILL - b.h
            paint.color = 0xFF0A0D18.toInt()
            c.drawRect(x, y, x + b.w, SILL, paint)
            paint.color = argb(140, 255, 200, 120)
            b.lit.forEachIndexed { i, on ->
                if (on) {
                    val wx = x + 3f + (i % 3) * 6f
                    val wy = y + 5f + (i / 3) * 9f
                    c.drawRect(wx, wy, wx + 3f, wy + 4f, paint)
                }
            }
        }
        paint.color = 0xFF070A12.toInt()
        path.reset()
        path.moveTo(WX, SILL)
        var x = 0f
        while (x <= WW) {
            path.lineTo(WX + x, SILL - 22f - 14f * sin(x * 0.07f) - 8f * sin(x * 0.19f))
            x += 10f
        }
        path.lineTo(WX + WW, SILL)
        path.close()
        c.drawPath(path, paint)

        // Rain falling behind the glass.
        val fall = t * 450f * PACE
        for (i in 0 until 80) {
            val rx = WX + ((i * 47.3f) % WW)
            val ry = WY - 20f + ((fall + i * 61.7f) % (WH + 30f))
            rain[i * 4] = rx; rain[i * 4 + 1] = ry; rain[i * 4 + 2] = rx - 2f; rain[i * 4 + 3] = ry + 13f
        }
        stroke.color = argb(71, 190, 205, 235)
        stroke.strokeWidth = 0.8f
        c.drawLines(rain, stroke)

        // Drops on the glass: most cling, now and then one runs down and leaves a trail.
        drops.forEach { d ->
            d.hold -= dt
            if (d.hold < 0f) {
                d.v = min(d.v + dt * 40f, 60f * d.r)
                if (rnd.nextFloat() < dt * 0.6f) { d.hold = 0.5f + rnd.nextFloat() * 2f; d.v = 0f }
            }
            d.y += d.v * dt * PACE
            if (d.y > WH + 6f) { d.x = rnd.nextFloat() * WW; d.y = -5f; d.r = 1f + rnd.nextFloat() * 2.2f; d.v = 0f; d.hold = rnd.nextFloat() * 4f }
            val dx = WX + d.x
            val dy = WY + d.y
            if (d.v > 5f) {
                stroke.color = argb(33, 200, 215, 240)
                stroke.strokeWidth = d.r * 0.8f
                c.drawLine(dx, dy, dx, dy - d.v * 0.25f, stroke)
            }
            paint.color = argb(89, 205, 220, 245)
            c.drawCircle(dx, dy, d.r, paint)
            paint.color = argb(140, WARM_R, WARM_G, WARM_B)
            c.drawCircle(dx + d.r * 0.35f, dy - d.r * 0.35f, d.r * 0.35f, paint)
        }
        paint.shader = mist
        c.drawRect(WX, SILL - 70f, WX + WW, SILL, paint)
        paint.shader = null
        c.restore()

        // ---- the frame and sill --------------------------------------------------------------------------------
        stroke.color = 0xFF2B1D14.toInt()
        stroke.strokeCap = Paint.Cap.BUTT
        stroke.strokeWidth = 12f
        c.drawRect(WX - 6f, WY - 6f, WX + WW + 6f, SILL + 6f, stroke)
        stroke.strokeWidth = 6f
        c.drawLine(WX + WW / 2f, WY, WX + WW / 2f, SILL, stroke)
        c.drawLine(WX, WY + WH * 0.42f, WX + WW, WY + WH * 0.42f, stroke)
        stroke.strokeCap = Paint.Cap.ROUND
        paint.shader = sillWood
        c.drawRect(18f, SILL + 2f, 282f, SILL + 20f, paint)
        paint.shader = null

        // ---- the cat, curled up and breathing ------------------------------------------------------------------
        val br = 1f + 0.035f * sin(t * 1.6f)
        val catY = SILL - 13f * br + 2f
        paint.color = 0xFF100C0B.toInt()
        path.reset()
        oval.set(72f, catY - 16f * br, 152f, catY + 16f * br)
        path.arcTo(oval, 180f, 180f, true)
        path.lineTo(152f, SILL + 2f)
        path.lineTo(72f, SILL + 2f)
        path.close()
        c.drawPath(path, paint)
        c.drawCircle(80f, SILL - 12f, 13f, paint)
        path.reset()
        path.moveTo(70f, SILL - 20f); path.lineTo(69f, SILL - 33f); path.lineTo(79f, SILL - 24f); path.close()
        path.moveTo(84f, SILL - 24f); path.lineTo(92f, SILL - 33f); path.lineTo(93f, SILL - 20f); path.close()
        c.drawPath(path, paint)
        stroke.color = 0xFF100C0B.toInt()
        stroke.strokeWidth = 7f
        path.reset()
        path.moveTo(150f, SILL - 2f)
        path.quadTo(120f, SILL + 6f, 92f, SILL - 1f)
        c.drawPath(path, stroke)
        // lamplight along the cat's back
        stroke.color = argb(89, WARM_R, WARM_G, WARM_B)
        stroke.strokeWidth = 1.2f
        c.drawArc(oval, 308f, 46f, false, stroke)
        oval.set(67f, SILL - 25f, 93f, SILL + 1f)
        c.drawArc(oval, 280f, 70f, false, stroke)

        // ---- the mug and its steam -----------------------------------------------------------------------------
        paint.color = 0xFFC9B8A2.toInt()
        c.drawRoundRect(186f, SILL - 22f, 208f, SILL + 2f, 3f, 3f, paint)
        stroke.color = 0xFFC9B8A2.toInt()
        stroke.strokeWidth = 3f
        oval.set(204f, SILL - 17f, 216f, SILL - 5f)
        c.drawArc(oval, -80f, 160f, false, stroke)
        stroke.strokeWidth = 2f
        for (i in 0 until 3) {
            val ph = t * 1.2f * PACE + i * 2.1f
            val a = (0.18f + 0.1f * sin(ph)).coerceIn(0f, 1f)
            stroke.color = argb((a * 255).toInt(), 235, 230, 225)
            path.reset()
            path.moveTo(192f + i * 5f, SILL - 25f)
            path.cubicTo(
                186f + i * 5f + 8f * sin(ph), SILL - 45f,
                200f + i * 5f + 8f * cos(ph), SILL - 60f,
                193f + i * 5f + 6f * sin(ph * 1.3f), SILL - 80f,
            )
            c.drawPath(path, stroke)
        }

        // ---- night: the room darkens, then the lamp lights it --------------------------------------------------
        paint.color = argb(115, 2, 3, 10)
        c.drawRect(0f, 0f, W, H, paint)
        paint.shader = lampGlow
        c.drawRect(0f, 0f, W, H, paint)
        paint.shader = null
        paint.color = 0xFF3A2A1E.toInt()
        c.drawRect(246f, SILL - 34f, 250f, SILL, paint)
        c.drawRect(238f, SILL - 3f, 258f, SILL + 1f, paint)
        paint.color = 0xFFE8B878.toInt()
        path.reset()
        path.moveTo(232f, SILL - 34f); path.lineTo(264f, SILL - 34f); path.lineTo(256f, SILL - 66f); path.lineTo(240f, SILL - 66f); path.close()
        c.drawPath(path, paint)
        paint.shader = vignette
        c.drawRect(0f, 0f, W, H, paint)
        paint.shader = null
    }
}
