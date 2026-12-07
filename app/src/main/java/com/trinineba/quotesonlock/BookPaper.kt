package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * The Old book's page: rag paper (a texture rendered once from a shader and shipped as an image), with a soft
 * tea-coloured edge, the top-left corner dog-eared, a smaller fold at the bottom right and a small tear in the
 * right-hand edge. The folds and the tear are drawn at the screen's real edges, so no screen shape crops them,
 * and only once: the theme keeps the result and redraws it as a single picture each frame.
 *
 * The top-right corner is left plain: it is the one that lifts in a draught every 24 seconds.
 */
object BookPaper {
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()

    /** Draws the whole page into [c] (size [w]×[h], [d] pixels per dp) from the shipped [texture]. */
    fun draw(c: Canvas, w: Float, h: Float, d: Float, texture: Bitmap) {
        // The paper, scaled to cover the screen.
        val scale = max(w / texture.width, h / texture.height)
        val pw = texture.width * scale
        val ph = texture.height * scale
        c.drawBitmap(texture, null, RectF((w - pw) / 2f, (h - ph) / 2f, (w + pw) / 2f, (h + ph) / 2f), bitmapPaint)

        // The tea-coloured edge, as in the shader: a multiplier from a small map, stretched smooth.
        c.drawBitmap(edgeMap(), null, RectF(0f, 0f, w, h), Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        })

        // The page beneath and the back of the paper are drawn from the clean texture.
        val paper = BitmapShader(texture, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR)
        dogEar(c, 38f * d, d, paper, Matrix(), 1f)
        c.save()
        c.translate(w, h)
        c.scale(-1f, -1f)
        dogEar(c, 28f * d, d, paper, Matrix().apply { setTranslate(-211f, -97f) }, -1f)
        c.restore()
        tear(c, w, h, d, paper)
        paint.shader = null; paint.colorFilter = null; paint.maskFilter = null
    }

    // ---- the edge ----------------------------------------------------------------------------------

    private var edge: Bitmap? = null

    /** 64×128 multipliers: mix(colour × (0.80, 0.70, 0.55), colour, (16·x(1−x)·y(1−y))^0.18). */
    private fun edgeMap(): Bitmap {
        edge?.let { return it }
        val ew = 64; val eh = 128
        val px = IntArray(ew * eh)
        for (j in 0 until eh) for (i in 0 until ew) {
            val x = (i + 0.5f) / ew; val y = (j + 0.5f) / eh
            val v = (16f * x * (1f - x) * y * (1f - y)).coerceIn(0f, 1f).pow(0.18f)
            fun ch(k: Float) = ((k + (1f - k) * v) * 255f).toInt().coerceIn(0, 255)
            px[j * ew + i] = (0xFF shl 24) or (ch(0.80f) shl 16) or (ch(0.70f) shl 8) or ch(0.55f)
        }
        return Bitmap.createBitmap(px, ew, eh, Bitmap.Config.ARGB_8888).also { edge = it }
    }

    // ---- a dog-eared corner, at the canvas origin --------------------------------------------------

    /**
     * The corner at (0, 0) folded over the line x + y = [s]. [shift] moves where the paper is sampled from; [light]
     * is −1 when the canvas is turned round for the bottom corner, so the flap's shadow still falls down and right.
     */
    private fun dogEar(c: Canvas, s: Float, d: Float, paper: BitmapShader, shift: Matrix, light: Float) {
        val r = 0.16f * s
        // The page beneath, where the corner has folded away: a touch darker, and shaded by the raised crease.
        path.reset(); path.moveTo(0f, 0f); path.lineTo(s, 0f); path.lineTo(0f, s); path.close()
        paper.setLocalMatrix(Matrix(shift).apply { postTranslate(311f, 97f) })
        paint.shader = paper
        paint.colorFilter = LightingColorFilter(0xDBD4C7, 0)
        c.drawPath(path, paint)
        paint.colorFilter = null
        val m = s / 2f
        val fall = 5f * d / 1.4142f
        paint.shader = LinearGradient(m, m, m - fall, m - fall, 0x2E000000, 0x00000000, Shader.TileMode.CLAMP)
        c.drawPath(path, paint)

        // The flap: the triangle (s, 0), (0, s), (s, s), its tip worn round.
        val flap = Path().apply {
            moveTo(s, 0f)
            lineTo(s, s - r)
            quadTo(s, s, s - r, s)
            lineTo(0f, s)
            close()
        }
        // Its soft shadow on the page, cast down and to the right.
        paint.shader = null
        paint.color = 0x2E3C2814
        paint.maskFilter = BlurMaskFilter(2.4f * d, BlurMaskFilter.Blur.NORMAL)
        c.save(); c.translate(light * 1.1f * d, light * 1.3f * d); c.drawPath(flap, paint); c.restore()
        paint.maskFilter = null
        paint.color = 0xFF000000.toInt()

        // The back of the paper, mirrored over the crease: less aged than the front.
        val mirror = Matrix().apply { setValues(floatArrayOf(0f, -1f, s, -1f, 0f, s, 0f, 0f, 1f)) }
        paper.setLocalMatrix(Matrix(shift).apply { postTranslate(57f, 233f); postConcat(mirror) })
        paint.shader = paper
        paint.colorFilter = LightingColorFilter(0xF4EEE2, 0)
        c.drawPath(flap, paint)
        paint.colorFilter = null
        // Darker by the fold, where the paper turns away from the light.
        paint.shader = LinearGradient(m, m, m + 0.42f * s, m + 0.42f * s, 0x1A000000, 0x00000000, Shader.TileMode.CLAMP)
        c.drawPath(flap, paint)
        paint.shader = null

        // The crease catches the light; the flap's free edges are a faint line.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.1f * d
        paint.color = 0x24FFF8E6
        c.drawLine(s, 0f, 0f, s, paint)
        paint.strokeWidth = 0.7f * d
        paint.color = 0x1E3C2814
        val edges = Path().apply { moveTo(s, 0f); lineTo(s, s - r); quadTo(s, s, s - r, s); lineTo(0f, s) }
        c.drawPath(edges, paint)
        paint.style = Paint.Style.FILL
        paint.color = 0xFF000000.toInt()
    }

    // ---- the tear ----------------------------------------------------------------------------------

    /** Smooth value noise in one dimension, the same every time. */
    private val lattice = FloatArray(64).also { a -> val rnd = java.util.Random(7); for (i in a.indices) a[i] = rnd.nextFloat() }
    private fun noise(x: Float): Float {
        val i = floor(x).toInt()
        val f = x - i
        val u = f * f * (3f - 2f * f)
        val a = lattice[Math.floorMod(i, 64)]; val b = lattice[Math.floorMod(i + 1, 64)]
        return a + (b - a) * u
    }

    /** A small tear in from the right-hand edge, about two-thirds down. Measured in dp from that edge. */
    private fun tear(c: Canvas, w: Float, h: Float, d: Float, paper: BitmapShader) {
        val depth = 24f
        val y0 = 0.64f * h / d
        fun cv(u: Float) = y0 + 0.30f * u + 1.3f * sin(u * 0.33f)
        fun open(u: Float) = 4.4f * max(0f, 1f - u / depth).pow(0.8f)
        fun top(u: Float) = cv(u) - open(u) - 0.9f * noise(u * 1.4f + 3f)
        fun bot(u: Float) = cv(u) + 0.7f * open(u) + 0.9f * noise(u * 1.4f + 31f)
        fun x(u: Float) = w - u * d
        val steps = 48
        val us = FloatArray(steps + 1) { it * depth / steps }
        val tip = depth - 0.5f
        val upper = Path().apply { moveTo(x(0f) + d, top(0f) * d); for (u in us) lineTo(x(u), top(u) * d); lineTo(x(tip), cv(tip) * d) }
        val lower = Path().apply { moveTo(x(0f) + d, bot(0f) * d); for (u in us) lineTo(x(u), bot(u) * d); lineTo(x(tip), cv(tip) * d) }
        val gap = Path().apply {
            moveTo(x(0f) + d, top(0f) * d)
            for (u in us) lineTo(x(u), top(u) * d)
            lineTo(x(tip), cv(tip) * d)
            for (i in steps downTo 0) lineTo(x(us[i]), bot(us[i]) * d)
            lineTo(x(0f) + d, bot(0f) * d)
            close()
        }

        // Through the gap, the page beneath, shaded under the upper lip.
        paper.setLocalMatrix(Matrix().apply { setTranslate(311f, 97f) })
        paint.shader = paper
        paint.colorFilter = LightingColorFilter(0xC9BFAE, 0)
        c.drawPath(gap, paint)
        paint.colorFilter = null; paint.shader = null
        c.save()
        c.clipPath(gap)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f * d
        paint.color = 0x38000000
        paint.maskFilter = BlurMaskFilter(1.2f * d, BlurMaskFilter.Blur.NORMAL)
        c.drawPath(upper, paint)
        paint.maskFilter = null
        c.restore()

        // A soft shadow under the lower lip, where it lifts a hair.
        c.save()
        c.translate(0f, 0.9f * d)
        paint.strokeWidth = 1.4f * d
        paint.color = 0x1A3C2814
        paint.maskFilter = BlurMaskFilter(1.2f * d, BlurMaskFilter.Blur.NORMAL)
        c.drawPath(lower, paint)
        paint.maskFilter = null
        c.restore()

        // The torn edges: a pale, furry fringe where the fibres pulled apart, with a few loose hairs reaching
        // into the gap. The fringe stays on the paper, outside the gap, so the opening still shows.
        c.save()
        c.clipOutPath(gap)
        paint.strokeWidth = 1.6f * d
        paint.color = 0x9EFBF4E5.toInt()
        paint.maskFilter = BlurMaskFilter(0.5f * d, BlurMaskFilter.Blur.NORMAL)
        c.drawPath(upper, paint)
        c.drawPath(lower, paint)
        paint.maskFilter = null
        c.restore()
        paint.strokeWidth = 0.35f * d
        paint.color = 0xA6FBF4E5.toInt()
        val rnd = java.util.Random(11)
        repeat(26) {
            val u = rnd.nextFloat() * depth * 0.9f
            val onTop = rnd.nextBoolean()
            val y = if (onTop) top(u) else bot(u)
            val len = 0.6f + 1.4f * rnd.nextFloat()
            val dy = if (onTop) len else -len
            c.drawLine(x(u), y * d, x(u + (rnd.nextFloat() - 0.5f) * 1.2f), (y + dy) * d, paint)
        }

        // Past the end, the tear goes on as a hairline that has not opened.
        val hair = Path().apply { moveTo(x(tip), cv(tip) * d); var u = tip; while (u <= depth + 7f) { lineTo(x(u), cv(u) * d); u += 0.5f } }
        paint.strokeWidth = 0.6f * d
        paint.shader = LinearGradient(x(tip), 0f, x(depth + 7f), 0f, 0x38281A0E, 0x00281A0E, Shader.TileMode.CLAMP)
        c.drawPath(hair, paint)
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = 0xFF000000.toInt()
    }
}
