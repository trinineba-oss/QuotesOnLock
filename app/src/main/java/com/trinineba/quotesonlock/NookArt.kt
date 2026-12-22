package com.trinineba.quotesonlock

import android.graphics.Canvas

/** The reading nook at night, drawn by [NookScene]; kept as the one door the app, the share picture and the wallpaper use. */
internal object NookArt {
    /** Draws the nook covering a [w] x [h] canvas at [t] seconds. */
    @Suppress("UNUSED_PARAMETER")
    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, d: Float) {
        if (w < 2f || h < 2f) return
        SketchArt.draw(AppTheme.NOOK, canvas, w, h, t)
    }
}
