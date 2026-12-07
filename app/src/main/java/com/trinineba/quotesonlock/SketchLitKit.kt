package com.trinineba.quotesonlock

import kotlin.math.max
import kotlin.math.min

/*
 * Shared pieces of the literary themes (and the Wizard's library): soft glows, the dark corners, candle flames,
 * rows of book spines, and rain on the street and on glass. They mirror the helpers of the design sketches.
 */

internal fun clampf(v: Float, a: Float, b: Float): Float = max(a, min(b, v))

/** A colour with its alpha replaced; the sketches' `'rgba(r,g,b,' + a + ')'`. */
internal fun withA(c: Int, a: Float): Int = hexa(c, a)

/** A soft round glow of colour [c] (alpha ignored) at strength [a], fading out at radius [r]. */
internal fun glow(k: Sk, x: Float, y: Float, r: Float, c: Int, a: Float) {
    if (r <= 0f) return
    k.fs(k.rad(x, y, 0f, r, 0f to withA(c, a), 1f to withA(c, 0f)))
    k.fillRect(x - r, y - r, r * 2f, r * 2f)
}

/** Darker corners round the whole picture. */
internal fun vignette(k: Sk, a: Float) {
    k.fs(k.rad(SW / 2f, SH / 2f, SH * 0.3f, SH * 0.78f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(0, 0, 0, a)))
    k.fillRect(0f, 0f, SW, SH)
}

/** A candle flame at ([x], [y]) (the wick), size [s]; returns how bright it is this moment. */
internal fun flame(k: Sk, x: Float, y: Float, s: Float, t: Float, ph: Float): Float {
    val fl = 0.85f + 0.15f * sinf(t * 9f + ph) * sinf(t * 5.3f + ph * 2f)
    val fx = x + sinf(t * 3f + ph) * 1.5f * s
    val fh = 34f * s * fl
    k.saved {
        k.op = Op.LIGHTER
        glow(k, x, y - fh * 0.4f, 200f * s * fl, rgb(255, 180, 90), 0.3f)
        k.fs(rgba(255, 190, 110, .9f)); k.beginPath(); k.moveTo(fx, y - fh); k.quadTo(fx + 10f * s, y - fh * 0.3f, fx, y); k.quadTo(fx - 10f * s, y - fh * 0.3f, fx, y - fh); k.fill()
        k.fs(rgba(255, 250, 230, .95f)); k.oval(fx, y - fh * 0.32f, 3.2f * s, fh * 0.25f)
    }
    return fl
}

/** A row of book spines standing on [base] from [x0] to [x1]. */
internal fun bookSpines(k: Sk, x0: Float, x1: Float, base: Float, r: Rnd, pal: IntArray, hmin: Float = 120f, hvar: Float = 70f) {
    var x = x0
    while (x < x1 - 20f) {
        val bw = 20f + r.f() * 24f
        val bh = hmin + r.f() * hvar
        val col = pal[(r.f() * pal.size).toInt()]
        k.fs(col); k.fillRect(x, base - bh, bw, bh)
        k.fs(k.lin(x, 0f, x + bw, 0f, 0f to rgba(0, 0, 0, .45f), 0.35f to rgba(255, 255, 255, .08f), 1f to rgba(0, 0, 0, .4f))); k.fillRect(x, base - bh, bw, bh)
        k.fs(rgba(214, 170, 90, .7f)); k.fillRect(x + 2f, base - bh + 14f, bw - 4f, 2f); k.fillRect(x + 2f, base - 22f, bw - 4f, 2f)
        x += bw + 1.5f
    }
}

/** Rain falling over the whole picture as slanted streaks. */
internal fun rainStreaks(k: Sk, t: Float, n: Int, seed: Int, col: Int, speed: Float = 2600f, len: Float = 60f, ang: Float = 0.12f) {
    val r = Rnd(seed)
    k.ss(col); k.lw = 2f; k.beginPath()
    for (i in 0 until n) {
        val x0 = r.f() * (SW + 300f) - 150f
        val p = fmod(r.f() + t * speed / SH * (0.8f + r.f() * 0.4f), 1f)
        val y = p * (SH + 200f) - 100f
        val x = x0 - y * ang
        k.moveTo(x, y); k.lineTo(x - len * ang, y + len)
    }
    k.stroke()
}

/** Drops on glass: still beads, and a few that run down. */
internal fun glassDrops(k: Sk, t: Float, x0: Float, y0: Float, w: Float, h: Float, seed: Int, n: Int = 90) {
    val r = Rnd(seed)
    for (i in 0 until n) {
        val x = x0 + r.f() * w
        val ys = y0 + r.f() * h
        val rr = 2f + r.f() * 5f
        val run = r.f() < 0.25f
        val sp = 40f + r.f() * 120f
        val ph = r.f() * 10f
        var y = ys
        if (run) {
            val cyc = fmod(t * sp / h + ph, 1.4f)
            y = y0 + cyc * h
            if (cyc > 1f) continue
        }
        k.fs(rgba(200, 215, 235, .22f)); k.oval(x, y, rr, rr * 1.2f)
        k.fs(rgba(255, 255, 255, .45f)); k.dot(x - rr * 0.3f, y - rr * 0.4f, rr * 0.3f)
        if (run) { k.fs(rgba(200, 215, 235, .1f)); k.fillRect(x - 1.5f, max(y0, y - 160f), 3f, min(160f, y - y0)) }
    }
}

/** An ellipse path filled at once, the sketches' `beginPath(); ellipse(...); fill()`. */
internal fun ell(k: Sk, x: Float, y: Float, rx: Float, ry: Float, rot: Float = 0f) {
    k.beginPath(); k.ellipse(x, y, rx, ry, rot, 0f, 7f); k.fill()
}

/** A filled rounded rectangle. */
internal fun rrect(k: Sk, x: Float, y: Float, w: Float, h: Float, r: Float) {
    k.beginPath(); k.path.roundRect(x, y, w, h, r); k.fill()
}

/** A rounded rectangle path with its own radius at each corner: top-left, top-right, bottom-right, bottom-left. */
internal fun rrect4(k: Sk, x: Float, y: Float, w: Float, h: Float, tl: Float, tr: Float, br: Float, bl: Float) {
    k.beginPath()
    k.moveTo(x + tl, y); k.lineTo(x + w - tr, y); k.arc(x + w - tr, y + tr, tr, -PIF / 2f, 0f)
    k.lineTo(x + w, y + h - br); k.arc(x + w - br, y + h - br, br, 0f, PIF / 2f)
    k.lineTo(x + bl, y + h); k.arc(x + bl, y + h - bl, bl, PIF / 2f, PIF)
    k.lineTo(x, y + tl); k.arc(x + tl, y + tl, tl, PIF, PIF * 1.5f)
    k.closePath()
}
