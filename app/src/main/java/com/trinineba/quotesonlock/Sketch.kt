package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/*
 * A small drawing kit for the drawn themes ([SketchArt]). The themes were designed as HTML canvas sketches, so this
 * keeps the same vocabulary (paths with arcs and ellipses, fill and stroke styles, global alpha, compositing, soft
 * blur) on top of a plain Android canvas. Every scene is laid out in one design space, [SW] x [SH] units (a tall
 * phone), and scaled to cover the screen.
 */

/** Width and height of the design space the drawn themes are laid out in. */
internal const val SW = 1080f
internal const val SH = 2340f
internal const val TAU = (2.0 * PI).toFloat()
internal const val PIF = PI.toFloat()

internal fun rgb(r: Int, g: Int, b: Int): Int =
    (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

internal fun rgba(r: Int, g: Int, b: Int, a: Float): Int =
    ((a.coerceIn(0f, 1f) * 255f).roundToInt() shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

internal fun rgbf(r: Float, g: Float, b: Float): Int = rgb(r.roundToInt(), g.roundToInt(), b.roundToInt())

internal fun rgbaf(r: Float, g: Float, b: Float, a: Float): Int = rgba(r.roundToInt(), g.roundToInt(), b.roundToInt(), a)

/** An opaque colour from 0xRRGGBB. */
internal fun hex(c: Int): Int = c or (0xFF shl 24)

/** [c] (0xRRGGBB or opaque) with alpha [a]. */
internal fun hexa(c: Int, a: Float): Int = (c and 0xFFFFFF) or ((a.coerceIn(0f, 1f) * 255f).roundToInt() shl 24)

internal fun lerp(a: Float, b: Float, u: Float): Float = a + (b - a) * u

internal fun ease(u: Float): Float = u * u * (3f - 2f * u)

internal fun sinf(x: Float): Float = sin(x)

internal fun cosf(x: Float): Float = cos(x)

internal fun hypot(x: Float, y: Float): Float = sqrt(x * x + y * y)

/** Positive remainder, like the sketches' `%` on positive numbers. */
internal fun fmod(a: Float, b: Float): Float {
    val r = a % b
    return if (r < 0f) r + b else r
}

/** The sketches' seeded random numbers (Park–Miller), so a seed lays things out exactly as in the mockups. */
internal class Rnd(seed: Int) {
    private var s = seed.toLong()

    fun f(): Float {
        s = (s * 16807L) % 2147483647L
        return ((s - 1).toDouble() / 2147483646.0).toFloat()
    }
}

/** How a draw combines with what is already there. */
internal enum class Op { OVER, LIGHTER, SCREEN, MULTIPLY, DST_OUT, SRC_IN, CLEAR, SOFT_LIGHT, DST_IN, SRC_ATOP }

/** A bitmap laid out in design units: [w] x [h] units at [px] pixels per unit. */
internal class Layer(val bmp: Bitmap, val w: Float, val h: Float, val px: Float)

/** A path with the sketches' semantics: arcs and ellipses join the current point, angles in radians. */
internal class SPath {
    val p = Path()
    private var has = false

    fun reset() {
        p.reset()
        has = false
    }

    fun moveTo(x: Float, y: Float) {
        p.moveTo(x, y)
        has = true
    }

    fun lineTo(x: Float, y: Float) {
        if (has) p.lineTo(x, y) else moveTo(x, y)
    }

    fun quadTo(cx: Float, cy: Float, x: Float, y: Float) {
        if (!has) moveTo(cx, cy)
        p.quadTo(cx, cy, x, y)
    }

    fun bezTo(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) {
        if (!has) moveTo(c1x, c1y)
        p.cubicTo(c1x, c1y, c2x, c2y, x, y)
    }

    fun close() {
        p.close()
    }

    fun rect(x: Float, y: Float, w: Float, h: Float) {
        p.moveTo(x, y)
        p.lineTo(x + w, y)
        p.lineTo(x + w, y + h)
        p.lineTo(x, y + h)
        p.close()
        has = true
    }

    fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        p.addRoundRect(RectF(x, y, x + w, y + h), r, r, Path.Direction.CW)
        has = true
    }

    fun arc(x: Float, y: Float, r: Float, a0: Float, a1: Float, ccw: Boolean = false) = ellipse(x, y, r, r, 0f, a0, a1, ccw)

    /** A full circle as its own sub-path. */
    fun circle(x: Float, y: Float, r: Float) = blob(x, y, r, r, 0f)

    /** A full ellipse as its own sub-path (not joined to the last point). */
    fun blob(x: Float, y: Float, rx: Float, ry: Float, rot: Float = 0f) {
        has = false
        ellipse(x, y, rx, ry, rot, 0f, TAU)
        p.close()
    }

    /** An elliptical arc, as on an HTML canvas: a line joins the current point to its start. */
    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, rot: Float, a0: Float, a1: Float, ccw: Boolean = false) {
        val sweep = if (!ccw) {
            val d = a1 - a0
            if (d >= TAU) TAU else fmod(d, TAU)
        } else {
            val d = a0 - a1
            if (d >= TAU) -TAU else -fmod(d, TAU)
        }
        val cr = cos(rot)
        val sr = sin(rot)
        fun px(ux: Float, uy: Float) = cx + rx * ux * cr - ry * uy * sr
        fun py(ux: Float, uy: Float) = cy + rx * ux * sr + ry * uy * cr
        val sx = cos(a0)
        val sy = sin(a0)
        lineTo(px(sx, sy), py(sx, sy))
        if (sweep == 0f) return
        val n = max(1, ceil(abs(sweep) / (PIF / 2f) - 1e-4f).toInt())
        val step = sweep / n
        val k = 4f / 3f * tan(step / 4f)
        var a = a0
        for (i in 0 until n) {
            val b = a + step
            val ca = cos(a)
            val sa = sin(a)
            val cb = cos(b)
            val sb = sin(b)
            val x1 = ca - k * sa
            val y1 = sa + k * ca
            val x2 = cb + k * sb
            val y2 = sb - k * cb
            p.cubicTo(px(x1, y1), py(x1, y1), px(x2, y2), py(x2, y2), px(cb, sb), py(cb, sb))
            a = b
        }
    }
}

/**
 * A drawing context over an Android [Canvas], in design units. [target] is the bitmap being drawn into when this
 * is an offscreen layer (needed for [blurred]); null for the screen.
 */
internal class Sk(var cv: Canvas, var target: Bitmap? = null) {
    private class State(
        val fill: Int, val fillSh: Shader?, val stroke: Int, val strokeSh: Shader?, val lw: Float,
        val cap: Paint.Cap, val join: Paint.Join, val alpha: Float, val op: Op,
        val shadowColor: Int, val shadowBlur: Float, val shadowY: Float, val dash: FloatArray?,
    )

    private val fp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeMiter = 10f }
    private val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val stack = ArrayList<State>()
    private val dst = RectF()
    private val src = android.graphics.Rect()

    var fill = Color.BLACK
    var fillSh: Shader? = null
    var stroke = Color.BLACK
    var strokeSh: Shader? = null
    var lw = 1f
    var cap: Paint.Cap = Paint.Cap.BUTT
    var join: Paint.Join = Paint.Join.MITER
    var alpha = 1f
    var op = Op.OVER
    var shadowColor = 0
    var shadowBlur = 0f
    var shadowY = 0f
    var dash: FloatArray? = null
    /** How far along the dash pattern each stroke starts (the sketches' `lineDashOffset`); not saved with [save]. */
    var dashPhase = 0f
    val path = SPath()
    /** Whether a [save] is still waiting for its [restore]. */
    val pending: Boolean get() = stack.isNotEmpty()

    /** Starts a fresh frame on [canvas]: default styles, empty path. */
    fun reset(canvas: Canvas) {
        cv = canvas
        stack.clear()
        fill = Color.BLACK; fillSh = null; stroke = Color.BLACK; strokeSh = null; lw = 1f
        cap = Paint.Cap.BUTT; join = Paint.Join.MITER; alpha = 1f; op = Op.OVER
        shadowColor = 0; shadowBlur = 0f; shadowY = 0f; dash = null; dashPhase = 0f
        path.reset()
    }

    fun save() {
        stack.add(State(fill, fillSh, stroke, strokeSh, lw, cap, join, alpha, op, shadowColor, shadowBlur, shadowY, dash))
        cv.save()
    }

    fun restore() {
        if (stack.isEmpty()) return
        val s = stack.removeAt(stack.size - 1)
        fill = s.fill; fillSh = s.fillSh; stroke = s.stroke; strokeSh = s.strokeSh; lw = s.lw; cap = s.cap; join = s.join
        alpha = s.alpha; op = s.op; shadowColor = s.shadowColor; shadowBlur = s.shadowBlur; shadowY = s.shadowY; dash = s.dash
        cv.restore()
    }

    /**
     * Like [save], but what follows is drawn into a fresh transparent layer that is laid down, at [a] opacity and
     * with the current [op], at the matching [restore]. Cut-outs ([Op.DST_OUT]) inside only cut the layer.
     */
    fun saveLayer(a: Float = 1f) {
        stack.add(State(fill, fillSh, stroke, strokeSh, lw, cap, join, alpha, op, shadowColor, shadowBlur, shadowY, dash))
        val p = Paint()
        p.alpha = (a * alpha * 255f).roundToInt().coerceIn(0, 255)
        if (Build.VERSION.SDK_INT >= 29) Api29.mode(p, op) else p.xfermode = Modes.of(op)
        cv.saveLayer(null, p)
        alpha = 1f
        op = Op.OVER
    }

    inline fun saved(block: () -> Unit) {
        save()
        try {
            block()
        } finally {
            restore()
        }
    }

    fun fs(c: Int) { fill = c; fillSh = null }
    fun fs(s: Shader) { fillSh = s }
    fun ss(c: Int) { stroke = c; strokeSh = null }
    fun ss(s: Shader) { strokeSh = s }

    // ---- the current path ----
    fun beginPath() = path.reset()
    fun moveTo(x: Float, y: Float) = path.moveTo(x, y)
    fun lineTo(x: Float, y: Float) = path.lineTo(x, y)
    fun quadTo(cx: Float, cy: Float, x: Float, y: Float) = path.quadTo(cx, cy, x, y)
    fun bezTo(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) = path.bezTo(c1x, c1y, c2x, c2y, x, y)
    fun closePath() = path.close()
    fun rect(x: Float, y: Float, w: Float, h: Float) = path.rect(x, y, w, h)
    fun arc(x: Float, y: Float, r: Float, a0: Float, a1: Float, ccw: Boolean = false) = path.arc(x, y, r, a0, a1, ccw)
    fun ellipse(x: Float, y: Float, rx: Float, ry: Float, rot: Float, a0: Float, a1: Float, ccw: Boolean = false) = path.ellipse(x, y, rx, ry, rot, a0, a1, ccw)

    fun fill() = fillPath(path.p)
    fun fill(p: SPath) = fillPath(p.p)
    fun stroke() = strokePath(path.p)
    fun stroke(p: SPath) = strokePath(p.p)
    fun clip() { cv.clipPath(path.p) }
    fun clip(p: SPath) { cv.clipPath(p.p) }

    /** A filled circle, a common enough shape to have its own call. */
    fun dot(x: Float, y: Float, r: Float) {
        prepFill()
        cv.drawCircle(x, y, r, fp)
    }

    /** A filled, unrotated ellipse. */
    fun oval(x: Float, y: Float, rx: Float, ry: Float) {
        prepFill()
        dst.set(x - rx, y - ry, x + rx, y + ry)
        cv.drawOval(dst, fp)
    }

    /** One stroked straight line. */
    fun line(x0: Float, y0: Float, x1: Float, y1: Float) {
        prepStroke()
        cv.drawLine(x0, y0, x1, y1, sp)
    }

    fun fillRect(x: Float, y: Float, w: Float, h: Float) {
        prepFill()
        cv.drawRect(x, y, x + w, y + h, fp)
    }

    fun strokeRect(x: Float, y: Float, w: Float, h: Float) {
        prepStroke()
        cv.drawRect(x, y, x + w, y + h, sp)
    }

    fun clearRect(x: Float, y: Float, w: Float, h: Float) {
        val o = op
        op = Op.CLEAR
        prepFill()
        cv.drawRect(x, y, x + w, y + h, fp)
        op = o
    }

    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)

    /** Fills [s] at ([x], [y]) (the baseline) in the fill colour, [size] units high, like the sketches' `fillText`. */
    fun text(s: String, x: Float, y: Float, size: Float, align: Paint.Align = Paint.Align.CENTER, face: Typeface = Typeface.SERIF, style: Int = Typeface.NORMAL) {
        tp.textSize = size
        tp.typeface = Typeface.create(face, style)
        tp.textAlign = align
        tp.shader = null
        applyColor(tp, fill, false)
        cv.drawText(s, x, y, tp)
    }

    fun translate(x: Float, y: Float) { cv.translate(x, y) }
    fun rotate(a: Float) { cv.rotate(a * 180f / PIF) }
    fun scale(x: Float, y: Float = x) { cv.scale(x, y) }

    /** Draws [l] with its top-left at ([x], [y]), at its own size or stretched to [w] x [h]. */
    fun draw(l: Layer, x: Float, y: Float, w: Float = l.w, h: Float = l.h) {
        prepBitmap()
        dst.set(x, y, x + w, y + h)
        cv.drawBitmap(l.bmp, null, dst, bp)
    }

    /** Draws the part of [l] at ([sx], [sy], [sw], [sh]) (design units) into ([dx], [dy], [dw], [dh]). */
    fun drawPart(l: Layer, sx: Float, sy: Float, sw: Float, sh: Float, dx: Float, dy: Float, dw: Float, dh: Float) {
        prepBitmap()
        src.set((sx * l.px).toInt(), (sy * l.px).toInt(), ((sx + sw) * l.px).roundToInt(), ((sy + sh) * l.px).roundToInt())
        if (src.bottom <= 0 || src.top >= l.bmp.height) return
        if (src.top < 0) src.top = 0
        if (src.bottom > l.bmp.height) src.bottom = l.bmp.height
        dst.set(dx, dy, dx + dw, dy + dh)
        cv.drawBitmap(l.bmp, src, dst, bp)
    }

    /**
     * Draws what [body] draws, softened by a Gaussian blur of [radius] design units (the sketches' `filter = blur()`).
     * Only for offscreen layers: it needs [target].
     */
    @Suppress("DEPRECATION")
    fun blurred(radius: Float, body: () -> Unit) {
        val t = target ?: run { body(); return }
        val m = Matrix()
        cv.getMatrix(m)
        val sigma = m.mapRadius(radius)
        val tmp = Bitmap.createBitmap(t.width, t.height, Bitmap.Config.ARGB_8888)
        val tc = Canvas(tmp)
        tc.setMatrix(m)
        val oldCv = cv
        val oldTarget = target
        val a = alpha
        val o = op
        cv = tc
        target = tmp
        alpha = 1f
        op = Op.OVER
        try {
            body()
        } finally {
            cv = oldCv
            target = oldTarget
            alpha = a
            op = o
        }
        val soft = Blur.gaussian(tmp, sigma)
        cv.save()
        cv.setMatrix(Matrix())
        prepBitmap()
        dst.set(0f, 0f, t.width.toFloat(), t.height.toFloat())
        cv.drawBitmap(soft, null, dst, bp)
        cv.restore()
        if (soft !== tmp) soft.recycle()
        tmp.recycle()
    }

    // ---- gradients and patterns ----
    fun lin(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Int>): Shader {
        val (pos, col) = split(stops)
        return LinearGradient(x0, y0, x1, y1, col, pos, Shader.TileMode.CLAMP)
    }

    /** A radial gradient from radius [r0] to [r1] round ([x], [y]), stops measured between the two radii. */
    fun rad(x: Float, y: Float, r0: Float, r1: Float, vararg stops: Pair<Float, Int>): Shader {
        val (pos, col) = split(stops)
        val rr = max(r1, 0.01f)
        if (r0 > 0f) {
            val f = r0 / rr
            for (i in pos.indices) pos[i] = f + pos[i] * (1f - f)
            val p2 = FloatArray(pos.size + 1)
            val c2 = IntArray(col.size + 1)
            p2[0] = 0f
            c2[0] = col[0]
            System.arraycopy(pos, 0, p2, 1, pos.size)
            System.arraycopy(col, 0, c2, 1, col.size)
            return RadialGradient(x, y, rr, c2, p2, Shader.TileMode.CLAMP)
        }
        return RadialGradient(x, y, rr, col, pos, Shader.TileMode.CLAMP)
    }

    private fun split(stops: Array<out Pair<Float, Int>>): Pair<FloatArray, IntArray> {
        val pos = FloatArray(stops.size)
        val col = IntArray(stops.size)
        var last = 0f
        for (i in stops.indices) {
            last = max(last, stops[i].first.coerceIn(0f, 1f))
            pos[i] = last
            col[i] = stops[i].second
        }
        return pos to col
    }

    // ---- paint set-up ----
    private fun prepFill() {
        val p = fp
        p.shader = fillSh
        applyColor(p, fill, fillSh != null)
        if (shadowBlur > 0f && Color.alpha(shadowColor) > 0) p.setShadowLayer(shadowBlur * 0.6f, 0f, shadowY, shadowColor) else p.clearShadowLayer()
    }

    private fun prepStroke() {
        val p = sp
        p.shader = strokeSh
        applyColor(p, stroke, strokeSh != null)
        p.strokeWidth = lw
        p.strokeCap = cap
        p.strokeJoin = join
        p.pathEffect = dash?.let { DashPathEffect(it, dashPhase) }
    }

    private fun prepBitmap() {
        bp.shader = null
        applyColor(bp, Color.BLACK, true)
    }

    private fun applyColor(p: Paint, color: Int, shaded: Boolean) {
        if (op == Op.MULTIPLY && Build.VERSION.SDK_INT < 29) {
            // Before Android 10 there is no true multiply blend; a solid colour can be turned into the opaque
            // colour that multiplies to the same result.
            p.xfermode = Modes.multiply
            if (!shaded) {
                val a = Color.alpha(color) / 255f * alpha
                p.color = rgbf(
                    255f - a * (255f - Color.red(color)), 255f - a * (255f - Color.green(color)), 255f - a * (255f - Color.blue(color)),
                )
            } else {
                p.color = Color.BLACK
                p.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
            }
            return
        }
        if (shaded) {
            p.color = Color.BLACK
            p.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        } else {
            p.color = color
            if (alpha < 1f) p.alpha = (Color.alpha(color) * alpha).roundToInt().coerceIn(0, 255)
        }
        if (Build.VERSION.SDK_INT >= 29) Api29.mode(p, op) else p.xfermode = Modes.of(op)
    }

    private fun fillPath(path: Path) {
        prepFill()
        cv.drawPath(path, fp)
    }

    private fun strokePath(path: Path) {
        prepStroke()
        cv.drawPath(path, sp)
    }

    private object Modes {
        val add = PorterDuffXfermode(PorterDuff.Mode.ADD)
        val screen = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        val multiply = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        val dstOut = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        val srcIn = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val dstIn = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        val clear = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        val srcAtop = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        val overlay = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)

        fun of(op: Op): PorterDuffXfermode? = when (op) {
            Op.OVER -> null
            Op.LIGHTER -> add
            Op.SCREEN -> screen
            Op.MULTIPLY -> multiply
            Op.DST_OUT -> dstOut
            Op.SRC_IN -> srcIn
            Op.CLEAR -> clear
            Op.SOFT_LIGHT -> overlay
            Op.DST_IN -> dstIn
            Op.SRC_ATOP -> srcAtop
        }
    }

    @RequiresApi(29)
    private object Api29 {
        fun mode(p: Paint, op: Op) {
            p.blendMode = when (op) {
                Op.OVER -> null
                Op.LIGHTER -> BlendMode.PLUS
                Op.SCREEN -> BlendMode.SCREEN
                Op.MULTIPLY -> BlendMode.MULTIPLY
                Op.DST_OUT -> BlendMode.DST_OUT
                Op.SRC_IN -> BlendMode.SRC_IN
                Op.CLEAR -> BlendMode.CLEAR
                Op.SOFT_LIGHT -> BlendMode.SOFT_LIGHT
                Op.DST_IN -> BlendMode.DST_IN
                Op.SRC_ATOP -> BlendMode.SRC_ATOP
            }
        }
    }

    companion object {
        /** A new [w] x [h]-unit layer at [px] pixels per unit, drawn once by [body]. */
        fun layer(w: Float, h: Float, px: Float, body: (Sk) -> Unit): Layer {
            val bw = max(1, ceil(w * px).toInt())
            val bh = max(1, ceil(h * px).toInt())
            val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.scale(bw / w, bh / h)
            body(Sk(c, bmp))
            return Layer(bmp, w, h, px)
        }

        /** A repeating texture tile, [size] units square, laid out in design units. */
        fun tile(size: Int, body: (Sk) -> Unit): Bitmap {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            body(Sk(Canvas(bmp), bmp))
            return bmp
        }

        fun pattern(b: Bitmap): Shader = BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
}

/** Gaussian blur on the CPU (three box passes), for layers drawn once. */
internal object Blur {
    /** A blurred copy of [src] (possibly smaller, to be drawn stretched back to its size), or [src] if [sigma] is tiny. */
    fun gaussian(src: Bitmap, sigma: Float): Bitmap {
        if (sigma < 0.4f) return src
        // Large blurs work on a smaller copy: the result is just as soft and much quicker.
        val down = if (sigma > 4f) min(8f, sigma / 2f) else 1f
        val w = max(1, (src.width / down).roundToInt())
        val h = max(1, (src.height / down).roundToInt())
        val work = if (down > 1f) Bitmap.createScaledBitmap(src, w, h, true) else src.copy(Bitmap.Config.ARGB_8888, true)
        boxBlur(work, sigma / down)
        return work
    }

    private fun boxBlur(b: Bitmap, sigma: Float) {
        val w = b.width
        val h = b.height
        val n = w * h
        val px = IntArray(n)
        b.getPixels(px, 0, w, 0, 0, w, h)
        val ch = Array(4) { IntArray(n) }
        for (i in 0 until n) {
            val c = px[i]
            val a = c ushr 24
            ch[3][i] = a
            ch[0][i] = ((c shr 16) and 0xFF) * a / 255
            ch[1][i] = ((c shr 8) and 0xFF) * a / 255
            ch[2][i] = (c and 0xFF) * a / 255
        }
        val tmp = IntArray(n)
        for (r in boxes(sigma)) for (c in ch) {
            pass(c, tmp, w, h, r, horizontal = true)
            pass(tmp, c, w, h, r, horizontal = false)
        }
        for (i in 0 until n) {
            val a = ch[3][i].coerceIn(0, 255)
            if (a == 0) {
                px[i] = 0
                continue
            }
            val r = (ch[0][i] * 255 / a).coerceIn(0, 255)
            val g = (ch[1][i] * 255 / a).coerceIn(0, 255)
            val bl = (ch[2][i] * 255 / a).coerceIn(0, 255)
            px[i] = (a shl 24) or (r shl 16) or (g shl 8) or bl
        }
        b.setPixels(px, 0, w, 0, 0, w, h)
    }

    /** Radii of three box blurs that together approximate a Gaussian of [sigma]. */
    private fun boxes(sigma: Float): IntArray {
        val ideal = sqrt(12f * sigma * sigma / 3f + 1f)
        var wl = ideal.toInt()
        if (wl % 2 == 0) wl--
        val wu = wl + 2
        val mIdeal = (12f * sigma * sigma - 3 * wl * wl - 12 * wl - 9) / (-4f * wl - 4f)
        val m = mIdeal.roundToInt()
        return IntArray(3) { i -> ((if (i < m) wl else wu) - 1) / 2 }
    }

    private fun pass(s: IntArray, d: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        if (r <= 0) {
            System.arraycopy(s, 0, d, 0, s.size)
            return
        }
        val len = if (horizontal) w else h
        val lines = if (horizontal) h else w
        val stride = if (horizontal) 1 else w
        val div = 2 * r + 1
        for (l in 0 until lines) {
            val base = if (horizontal) l * w else l
            var sum = 0
            for (k in -r..r) sum += s[base + k.coerceIn(0, len - 1) * stride]
            for (i in 0 until len) {
                d[base + i * stride] = sum / div
                val add = (i + r + 1).coerceAtMost(len - 1)
                val sub = (i - r).coerceAtLeast(0)
                sum += s[base + add * stride] - s[base + sub * stride]
            }
        }
    }
}

/** The sketches' paper: speckles and short fibres on a 512-unit tile, laid over a page as a repeating pattern. */
internal fun paperTile(seed: Int, dark: Boolean, alphaMul: Float = 1f, specks: Int = 12000, fibres: Int = 320, speckA: Float = 0.015f, speckB: Float = 0.035f, fibreLight: Boolean = !dark): Bitmap =
    Sk.tile(512) { c ->
        val r = Rnd(seed)
        for (i in 0 until specks) {
            val v = if (r.f() < 0.5f) 0 else 255
            c.fs(rgba(v, v, v, (speckA + r.f() * speckB) * alphaMul))
            c.fillRect(r.f() * 512f, r.f() * 512f, 1f + r.f() * 2f, 1f)
        }
        c.lw = 0.8f
        for (i in 0 until fibres) {
            val x = r.f() * 512f
            val y = r.f() * 512f
            val a = r.f() * 6.28f
            val l = 8f + r.f() * 30f
            c.ss(if (!fibreLight) rgba(90, 70, 40, (0.05f + r.f() * 0.06f) * alphaMul) else rgba(255, 255, 255, (0.05f + r.f() * 0.07f) * alphaMul))
            c.beginPath()
            c.moveTo(x, y)
            c.quadTo(x + cos(a + 1f) * l * 0.5f, y + sin(a + 1f) * l * 0.5f, x + cos(a) * l, y + sin(a) * l)
            c.stroke()
        }
    }
