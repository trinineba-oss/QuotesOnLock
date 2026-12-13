package com.trinineba.quotesonlock

/*
 * Small shared bits for the yoga wallpapers (Chakra rise, Lotus pond at dawn, Om in breath, Himalayan ashram,
 * Sri Yantra). Like the other motion wallpapers they were designed as 300 x 650 phone mockups and draw in mockup
 * units ([MOCK]); every moving part is a function of the time alone.
 */

/** A colour as three floats 0..255, so it can be mixed. */
internal class C3(val r: Float, val g: Float, val b: Float) {
    constructor(r: Int, g: Int, b: Int) : this(r.toFloat(), g.toFloat(), b.toFloat())

    fun mix(o: C3, u: Float) = C3(r + (o.r - r) * u, g + (o.g - g) * u, b + (o.b - b) * u)
    fun times(s: Float) = C3(r * s, g * s, b * s)
    fun a(alpha: Float): Int = rgbaC(r, g, b, alpha)
    val solid: Int get() = rgbaC(r, g, b, 1f)
}

/** Lays down [mask] (white where it should show) coloured [col], at [a] opacity, over the whole [w] x [h] area. */
internal fun Sk.tinted(mask: Layer, col: Int, a: Float, w: Float = mask.w, h: Float = mask.h) {
    saveLayer(a)
    draw(mask, 0f, 0f, w, h)
    op = Op.SRC_IN
    fs(col); fillRect(0f, 0f, w, h)
    restore()
}

/** A closed polygon from x, y pairs into the current path. */
internal fun Sk.poly(pts: FloatArray) {
    beginPath(); moveTo(pts[0], pts[1])
    var i = 2
    while (i < pts.size) { lineTo(pts[i], pts[i + 1]); i += 2 }
    closePath()
}
