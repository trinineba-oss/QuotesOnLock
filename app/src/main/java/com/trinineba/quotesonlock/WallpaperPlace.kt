package com.trinineba.quotesonlock

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader

/**
 * How each picture shares the lock screen with the clock and the quote: where the quote goes so it doesn't cover the
 * picture's subject, whether the picture already carries words of its own, and how much soft shade the clock needs.
 */
object WallpaperPlace {
    /** Pictures with a message of their own: the quote stays off them unless it is asked for. */
    fun hasWords(theme: AppTheme): Boolean = when (theme) {
        AppTheme.WORDS, AppTheme.AFFIRM, AppTheme.YOU_ARE, AppTheme.IRON_HOUR -> true
        else -> false
    }

    /** The middle of the quote card, as a fraction of the screen height, that leaves the picture's subject in view. */
    fun quoteSpot(theme: AppTheme): Float = when (theme) {
        // the subject hangs low, or the sky is the empty part
        AppTheme.JELLY -> 0.36f
        AppTheme.P_PLAINS -> 0.44f
        AppTheme.SECRET_GARDEN, AppTheme.BOOKSHOP, AppTheme.ATTIC -> 0.46f
        AppTheme.CANDLE -> 0.48f
        AppTheme.CLOUDS, AppTheme.SEA -> 0.51f
        // a clear band across the middle
        AppTheme.EVEY, AppTheme.WOODBLOCK -> 0.53f
        AppTheme.STUDY, AppTheme.MORNING -> 0.58f
        AppTheme.SPACE -> 0.68f
        AppTheme.AURORA, AppTheme.RISO, AppTheme.FIREFLY_SHAPES, AppTheme.LIGHTBOX, AppTheme.RABBIT_HOLE, AppTheme.SNOW,
        AppTheme.P_SNOW -> 0.6f
        AppTheme.WATER, AppTheme.MOORS, AppTheme.WIZARD, AppTheme.NIGHT_DRIVE, AppTheme.TERMINAL, AppTheme.LAVENDER, AppTheme.L_SPACE,
        AppTheme.L_KISS, AppTheme.LIBRARY -> 0.62f
        AppTheme.STARRY -> 0.60f
        AppTheme.MELTING -> 0.84f
        // the subject is in the upper half
        AppTheme.NEON, AppTheme.ASHRAM, AppTheme.MOUNTAINS -> 0.67f
        AppTheme.CYANOTYPE, AppTheme.ENGRAVING, AppTheme.WAVES -> 0.69f
        AppTheme.MANUSCRIPT -> 0.675f
        AppTheme.ONE_LINE, AppTheme.WOODCUT, AppTheme.PUPPETS, AppTheme.ZEN, AppTheme.L_BAR, AppTheme.P_LAKEDUSK -> 0.71f
        AppTheme.P_TETONS, AppTheme.P_MAROON, AppTheme.P_BIGSUR, AppTheme.P_AUTUMN, AppTheme.L_LANTERNS -> 0.73f
        AppTheme.DECO, AppTheme.CHAKRA, AppTheme.LOTUS, AppTheme.YANTRA, AppTheme.WHALE,
        AppTheme.P_MONUMENT -> 0.76f
        // the subject fills the middle, so the quote sits near the foot
        AppTheme.GLASS, AppTheme.DROP, AppTheme.LANTERNS, AppTheme.L_BLOSSOM, AppTheme.L_MEADOW, AppTheme.VITRUVIAN,
        AppTheme.WORDS, AppTheme.AFFIRM -> 0.8f
        AppTheme.BLOSSOM, AppTheme.OM, AppTheme.NOOK, AppTheme.SUNSET, AppTheme.INK_WASH, AppTheme.P_SUNFLOWERS, AppTheme.L_CANDLE, AppTheme.NIGHT_TRAIN,
        AppTheme.LIGHTHOUSE, AppTheme.ORRERY, AppTheme.CRANES, AppTheme.YOU_ARE, AppTheme.IRON_HOUR -> 0.83f
        // the figures stand low
        AppTheme.PAPA_BOIS, AppTheme.LA_DIABLESSE, AppTheme.SOUCOUYANT, AppTheme.DIVALI -> 0.84f
        else -> 0.55f
    }

    /** Whether the clock should be dark: on the pale pictures, except where the sky itself is deep. */
    fun darkClock(theme: AppTheme): Boolean = theme.isLight && theme != AppTheme.WOODBLOCK

    /** How strong the shade behind the clock is, 0 to 1: only as much as the clock needs, and none on most pictures. */
    fun clockShade(theme: AppTheme): Float = when (theme) {
        AppTheme.WAVES, AppTheme.P_MAROON, AppTheme.STUDY -> 0.08f
        AppTheme.STARRY, AppTheme.SPACE, AppTheme.PUPPETS, AppTheme.P_PLAINS -> 0.12f
        AppTheme.RISO, AppTheme.BAMBOO, AppTheme.L_KISS, AppTheme.P_SNOW, AppTheme.P_SUNFLOWERS -> 0.18f
        AppTheme.P_LAKEDUSK, AppTheme.L_MEADOW -> 0.24f
        AppTheme.LAVENDER, AppTheme.L_SPACE, AppTheme.AFFIRM, AppTheme.P_MONUMENT, AppTheme.MOUNTAINS, AppTheme.LIGHTBOX,
        AppTheme.L_BLOSSOM -> 0.28f
        AppTheme.WATER, AppTheme.YOU_ARE, AppTheme.LEAVES, AppTheme.RABBIT_HOLE, AppTheme.ENGRAVING,
        AppTheme.BOOKSHOP -> 0.36f
        AppTheme.MANUSCRIPT, AppTheme.P_TETONS, AppTheme.P_BIGSUR, AppTheme.P_AUTUMN -> 0.4f
        // the street's sky is pale only by daylight
        AppTheme.RAIN -> when (RainStreet.part()) { RainStreet.Part.DAWN -> 0.24f; RainStreet.Part.DAY -> 0.28f; else -> 0f }
        else -> 0f
    }

    private val paint = Paint()
    private var paintKey = ""

    /** Shades the top of a [w] x [h] picture behind the clock, dark under a light clock and pale under a dark one. */
    @Synchronized
    fun drawShade(canvas: Canvas, w: Int, h: Int, theme: AppTheme) {
        val a = clockShade(theme)
        if (a <= 0f || w > h) return
        val key = "${theme.key}:$h:$a:${theme.cardColor}"
        if (key != paintKey) {
            // the picture's own card colour, so the shade belongs to it
            val base = (theme.cardColor ?: 0x0A080C) and 0xFFFFFF
            fun tone(f: Float) = ((a * f * 255).toInt() shl 24) or base
            paint.shader = LinearGradient(
                0f, 0f, 0f, h * SHADE_END,
                intArrayOf(tone(1f), tone(1f), tone(0.5f), tone(0f)), floatArrayOf(0f, 0.5f, 0.75f, 1f), Shader.TileMode.CLAMP,
            )
            paintKey = key
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h * SHADE_END, paint)
    }

    /** The shade has faded out by here, as a fraction of the screen height. */
    private const val SHADE_END = 0.42f
}
