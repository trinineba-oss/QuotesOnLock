package com.trinineba.quotesonlock

import android.graphics.Canvas
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * One drawn theme: a picture in the [SW] x [SH] design space as a function of time. Slow, static parts are painted
 * once into [cached] layers; each frame lays those down and draws only what moves.
 */
internal abstract class SketchScene {
    /** Screen pixels per design unit at the current draw. */
    var px = 1f
        private set

    private val layers = HashMap<String, Layer>()

    /** The time used for still pictures (share image, still wallpaper). */
    open val still: Float = 9f

    abstract fun draw(k: Sk, t: Float)

    /**
     * A layer named [name], [w] x [h] units, painted by [body] the first time it is needed (and again only if the
     * screen's resolution changes a lot). [factor] is its resolution relative to the screen: soft layers can be smaller.
     */
    protected fun cached(name: String, w: Float, h: Float, factor: Float = 1f, body: (Sk) -> Unit): Layer {
        val want = max(0.05f, min(1f, px) * factor)
        val l = layers[name]
        if (l != null && abs(l.px - want) / want < 0.3f) return l
        val n = Sk.layer(w, h, want, body)
        layers[name] = n
        return n
    }

    /**
     * A picture shipped with the app ([id], a drawable-nodpi image), standing for a [w] x [h] area in the scene's units.
     * Decoded once; null until [SketchArt.attach] has given us the app's resources.
     */
    protected fun picture(id: Int, w: Float, h: Float): Layer? {
        val key = "pic:$id"
        layers[key]?.let { return it }
        val res = SketchArt.res ?: return null
        val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
        val b = android.graphics.BitmapFactory.decodeResource(res, id, opts) ?: return null
        val l = Layer(b, w, h, b.width / w)
        layers[key] = l
        return l
    }

    /** Throws away the layer [name], so the next [cached] call paints it afresh. */
    protected fun forget(name: String) {
        layers.remove(name)
    }

    /** Draws the scene at [t] seconds, covering a [w] x [h] canvas. */
    fun render(k: Sk, canvas: Canvas, w: Float, h: Float, t: Float) {
        val s = max(w / SW, h / SH)
        px = s
        k.reset(canvas)
        canvas.save()
        canvas.translate((w - SW * s) / 2f, (h - SH * s) / 2f)
        canvas.scale(s, s)
        draw(k, t)
        canvas.restore()
    }
}

/** A cached blurred copy of something that changes slowly, repainted at most every [every] seconds. */
internal class SlowLayer(private val every: Float) {
    private var at = Float.NaN
    var layer: Layer? = null
        private set

    /** Repaints with [paint] if [t] has moved on by [every] seconds (or back in time), then returns the layer. */
    fun get(t: Float, paint: () -> Layer): Layer {
        val l = layer
        if (l == null || at.isNaN() || t - at >= every || t < at) {
            layer = paint()
            at = t
        }
        return layer!!
    }
}

/** Blur radii in the sketches were in screen pixels of a small preview; this turns them into design units. */
internal const val PREVIEW_BLUR = 2.5f
