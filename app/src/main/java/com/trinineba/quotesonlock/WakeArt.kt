package com.trinineba.quotesonlock

import android.graphics.Canvas
import kotlin.math.max

/**
 * The wake for a new quote (see [QuoteWake]) of the themes that are not drawn scenes: the painted, photographed and
 * shader themes. Each is drawn on top of its theme in the drawn scenes' [SW] x [SH] design space, laid over the
 * screen the way those scenes are (covering it, centred).
 */
internal object WakeArt {
    private val sk = Sk(Canvas())

    /** Whether [theme] has a wake drawn here. */
    fun has(theme: AppTheme): Boolean = moment(theme) != null

    /** Draws [theme]'s wake [u] seconds in, over a [w] x [h] canvas at scene time [t]. */
    @Synchronized
    fun draw(theme: AppTheme, canvas: Canvas, w: Float, h: Float, u: Float, t: Float, d: Float) {
        val m = moment(theme) ?: return
        if (w < 2f || h < 2f) return
        val s = max(w / SW, h / SH)
        sk.reset(canvas)
        canvas.save()
        canvas.translate((w - SW * s) / 2f, (h - SH * s) / 2f)
        canvas.scale(s, s)
        runCatching { m(sk, u, t) }
        canvas.restore()
    }

    private fun moment(theme: AppTheme): ((Sk, Float, Float) -> Unit)? = when (theme) {
        else -> null
    }
}
