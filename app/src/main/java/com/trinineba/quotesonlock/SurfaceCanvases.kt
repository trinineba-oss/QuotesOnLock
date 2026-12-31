package com.trinineba.quotesonlock

import android.graphics.Canvas

/**
 * Hands out the canvas for each frame of the live wallpaper: the graphics chip's if the surface allows it, otherwise an
 * ordinary one. A surface keeps the kind it was first drawn with for as long as it lives. Android's renderer can abort
 * the whole process when the two kinds take turns on one surface, so a frame that can't be had is missed instead.
 */
internal class SurfaceCanvases {
    private enum class Kind { UNKNOWN, HARDWARE, SOFTWARE }

    private var kind = Kind.UNKNOWN

    /** Whether there is a surface to draw on. */
    var live = false
        private set

    fun renewed() { live = true; kind = Kind.UNKNOWN }

    fun gone() { live = false; kind = Kind.UNKNOWN }

    fun lock(usable: () -> Boolean, hardware: () -> Canvas?, software: () -> Canvas?): Canvas? {
        if (!live || !usable()) return null
        if (kind != Kind.SOFTWARE) {
            runCatching { hardware() }.getOrNull()?.let { kind = Kind.HARDWARE; return it }
            if (kind == Kind.HARDWARE) return null
        }
        return runCatching { software() }.getOrNull()?.also { kind = Kind.SOFTWARE }
    }
}
