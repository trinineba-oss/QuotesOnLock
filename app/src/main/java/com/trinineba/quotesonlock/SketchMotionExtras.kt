package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface

/*
 * Small helpers shared by the December motion wallpapers (Night train, Lighthouse keeper, Brass orrery, Whale at
 * moonrise, Morning pour-over, Paper cranes, Motivational words, Affirmations, You are, Iron hour). Like the other
 * mockup-scale scenes they draw in 300 x 650 mockup units (see [MOCK]) and keep text and focal objects above
 * [BAR_SAFE_Y], leaving the bottom of the screen to floors, water and texture.
 *
 * The live screen is a hardware canvas, where [Sk.blurred] can't blur; soft shapes there are radial gradients, and
 * anything that needs a true blur is painted once into a cached layer.
 */

/** The mockups' sine hash in double precision, so it stays random for large arguments (times, world positions). */
internal fun hashD(n: Float): Float {
    val v = kotlin.math.sin(n.toDouble() * 127.1 + 311.7) * 43758.5453
    return (v - kotlin.math.floor(v)).toFloat()
}

/** [hashD] for whole numbers. */
internal fun hashI(n: Int): Float = hashD(n.toFloat())

/** A soft round glow of colour [rgb] (0xRRGGBB) at [a] opacity, fading to nothing at radius [r]. */
internal fun glowAt(k: Sk, x: Float, y: Float, r: Float, rgb: Int, a: Float) {
    if (a <= 0.002f || r <= 0.1f) return
    k.fs(k.rad(x, y, 0f, r, 0f to hexa(rgb, a.coerceAtMost(1f)), 1f to hexa(rgb, 0f)))
    k.fillRect(x - r, y - r, 2f * r, 2f * r)
}

/** A soft elliptical shadow or glow: [glowAt] squashed to [rx] x [ry]. */
internal fun softOval(k: Sk, x: Float, y: Float, rx: Float, ry: Float, rgb: Int, a: Float) {
    if (a <= 0.002f || rx <= 0.1f || ry <= 0.1f) return
    k.saved {
        k.translate(x, y)
        k.scale(1f, ry / rx)
        glowAt(k, 0f, 0f, rx, rgb, a)
    }
}

/** A vertical gradient from [y0] to [y1]. */
internal fun vlin(k: Sk, y0: Float, y1: Float, vararg stops: Pair<Float, Int>) = k.lin(0f, y0, 0f, y1, *stops)

/** Darkens the corners of the mockup screen. */
internal fun mockVignette(k: Sk, a: Float) {
    k.fs(k.rad(150f, 330f, 160f, 420f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(0, 0, 0, a)))
    k.fillRect(0f, 0f, MW, MH)
}

/** Starts a new path holding one rounded rectangle. */
internal fun roundRectPath(k: Sk, x: Float, y: Float, w: Float, h: Float, r: Float) {
    k.beginPath()
    k.path.roundRect(x, y, w, h, r)
}

/** The app's bundled fonts for canvas text, by resource id; the system serif until the resources are attached. */
internal object MotionFonts {
    private val cache = HashMap<Int, Typeface>()

    @Synchronized
    fun get(id: Int, fallback: Typeface = Typeface.SERIF): Typeface {
        cache[id]?.let { return it }
        val res = SketchArt.res ?: return fallback
        val f = runCatching { res.getFont(id) }.getOrNull() ?: return fallback
        cache[id] = f
        return f
    }
}

/** A reusable text paint for the type-led scenes: typeface, size, colour, alignment, tracking and a soft shadow. */
internal class Pen {
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val tmp = Path()

    /** Sets up the pen; [spacing] is extra space between letters in mockup units. */
    fun set(face: Typeface, size: Float, color: Int, align: Paint.Align = Paint.Align.CENTER, spacing: Float = 0f): Pen {
        p.typeface = face
        p.textSize = size
        p.color = color
        p.textAlign = align
        p.letterSpacing = if (size > 0f) spacing / size else 0f
        p.shader = null
        p.clearShadowLayer()
        return this
    }

    fun shadow(blur: Float, color: Int, dy: Float = 0f): Pen {
        p.setShadowLayer(blur * .6f, 0f, dy, color)
        return this
    }

    fun width(s: String): Float = p.measureText(s)

    fun draw(k: Sk, s: String, x: Float, y: Float) = k.cv.drawText(s, x, y, p)

    /** The outline of [s] at ([x], [y]), for clipping to the letters. */
    fun outline(s: String, x: Float, y: Float, into: Path): Path {
        into.reset()
        p.getTextPath(s, 0, s.length, x, y, tmp)
        into.addPath(tmp)
        return into
    }
}
