package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.max

/** What the three night skies ([SpaceArt], [StarryArt], [AuroraArt]) share. */
internal object SkyKit {
    /** Whether [canvas] can run the skies' shaders. */
    fun shades(canvas: Canvas) = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canvas.isHardwareAccelerated

    /** Whether [draw] went through; if a graphics driver refuses it part of the way, [canvas] is left as it was before. */
    inline fun tried(canvas: Canvas, draw: () -> Unit): Boolean {
        val at = canvas.save()
        return try { draw(); true } catch (e: Exception) { false } finally { canvas.restoreToCount(at) }
    }

    fun picture(context: Context, id: Int): Bitmap = BitmapFactory.decodeResource(context.resources, id)

    /** [id] drawn to cover a [w] x [h] canvas, held at the top. */
    fun cover(canvas: Canvas, b: Bitmap, w: Float, h: Float, paint: Paint? = null) {
        val s = max(w / b.width, h / b.height)
        canvas.drawBitmap(b, Matrix().apply { setScale(s, s); postTranslate((w - b.width * s) / 2f, 0f) }, paint ?: Paint(Paint.FILTER_BITMAP_FLAG))
    }

    /** A picture for a shader to read, smoothed between its points. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun sampled(b: Bitmap, tile: Shader.TileMode = Shader.TileMode.CLAMP) = BitmapShader(b, tile, tile).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }

    /** A shader's picture worked out small and shown large: soft light looks the same, at a fraction of the work. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    class Small(name: String) {
        private val node = RenderNode(name).apply { setUseCompositingLayer(true, null) }
        private val paint = Paint()

        /** Draws [shader] at [sw] x [sh] over a [w] x [h] part of [canvas]. */
        fun draw(canvas: Canvas, shader: RuntimeShader, sw: Int, sh: Int, w: Float, h: Float) {
            node.setPosition(0, 0, sw, sh)
            paint.shader = shader
            val c = node.beginRecording(sw, sh)
            try { c.drawRect(0f, 0f, sw.toFloat(), sh.toFloat(), paint) } finally { node.endRecording() }
            canvas.save()
            canvas.scale(w / sw, h / sh)
            canvas.drawRenderNode(node)
            canvas.restore()
        }
    }

    /** Soft round lights (or shades) that fade to nothing; [middle] is how much is left part of the way out. */
    class Glow(mode: PorterDuff.Mode = PorterDuff.Mode.SCREEN, private val middle: Float = .22f) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(mode) }
        private val ramps = HashMap<Int, RadialGradient>()
        private val place = Matrix()

        fun draw(canvas: Canvas, x: Float, y: Float, r: Float, rgb: Int, strength: Float) {
            if (r <= 0f || strength <= 0.004f) return
            val c = rgb and 0xFFFFFF
            val ramp = ramps.getOrPut(c) { RadialGradient(0f, 0f, 1f, intArrayOf((0xFF shl 24) or c, ((middle * 255).toInt() shl 24) or c, c), floatArrayOf(0f, if (middle > .5f) .6f else .35f, 1f), Shader.TileMode.CLAMP) }
            place.setScale(r, r); place.postTranslate(x, y); ramp.setLocalMatrix(place)
            paint.shader = ramp
            paint.alpha = (strength.coerceIn(0f, 1f) * 255).toInt()
            canvas.drawCircle(x, y, r, paint)
        }
    }
}
