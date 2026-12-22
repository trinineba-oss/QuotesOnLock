package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

/*
 * The calm places, drawn: the reading nook in the rain, the enchanted forest, lanterns over a lake and the autumn wood
 * (candles, blossoms and the reef are in SketchCalmTwo.kt). The still parts are painted once; rain, steam, fireflies,
 * lanterns and leaves are drawn over them. [CalmArt] and [NookArt] hand these themes over to [SketchArt].
 */

// ---- shared pieces -----------------------------------------------------------------------------------------------

/** A soft round light in [c], painted once and laid down many times (cheaper than a gradient for every little flame). */
internal fun softLight(c: Int): Layer = Sk.layer(200f, 200f, 0.5f) { k ->
    k.fs(k.rad(100f, 100f, 0f, 100f, 0f to hexa(c, 1f), 0.25f to hexa(c, 0.45f), 0.6f to hexa(c, 0.1f), 1f to hexa(c, 0f))); k.fillRect(0f, 0f, 200f, 200f)
}

/** Lays [l] down [r] units wide each way from ([x], [y]) at strength [a]. */
internal fun Sk.lay(l: Layer, x: Float, y: Float, r: Float, a: Float) {
    if (a <= 0.01f) return
    alpha = a.coerceIn(0f, 1f); draw(l, x - r, y - r, r * 2f, r * 2f); alpha = 1f
}

internal fun blend(a: Int, b: Int, u: Float): Int = rgbf(
    lerp(((a shr 16) and 255).toFloat(), ((b shr 16) and 255).toFloat(), u),
    lerp(((a shr 8) and 255).toFloat(), ((b shr 8) and 255).toFloat(), u),
    lerp((a and 255).toFloat(), (b and 255).toFloat(), u),
)

internal fun tone(c: Int, f: Float) = rgbf(((c shr 16) and 255) * f, ((c shr 8) and 255) * f, (c and 255) * f)

/** A soft bank of mist in [c], [rx] by [ry], strongest at its middle. */
internal fun fogBank(k: Sk, x: Float, y: Float, rx: Float, ry: Float, c: Int, a: Float) = k.saved {
    k.translate(x, y); k.scale(1f, ry / rx)
    k.fs(k.rad(0f, 0f, 0f, rx, 0f to hexa(c, a), 0.45f to hexa(c, a * 0.55f), 1f to hexa(c, 0f))); k.fillRect(-rx, -rx, rx * 2f, rx * 2f)
}

/** A crescent moon of radius [r], its horns turned to the right and up by [tilt]. */
internal fun crescent(k: Sk, x: Float, y: Float, r: Float, tilt: Float = -0.5f) = k.saved {
    k.translate(x, y); k.rotate(tilt)
    k.beginPath(); k.arc(0f, 0f, r, PIF / 3f, PIF * 5f / 3f); k.arc(r * 0.55f, 0f, r * 0.867f, -1.629f, 1.629f, true); k.closePath(); k.fill()
}

/** A leaf blade from ([x], [y]) along [a], folded along its rib: one half in [c], the other lighter by [lift]. */
internal fun blade(k: Sk, x: Float, y: Float, l: Float, w: Float, a: Float, c: Int, lift: Float = 1.3f) {
    val ex = x + cosf(a) * l
    val ey = y + sinf(a) * l
    val mx = (x + ex) / 2f
    val my = (y + ey) / 2f
    val nx = -sinf(a) * w
    val ny = cosf(a) * w
    k.fs(c); k.beginPath(); k.moveTo(x, y); k.quadTo(mx + nx, my + ny, ex, ey); k.quadTo(mx - nx, my - ny, x, y); k.fill()
    k.fs(tone(c, lift)); k.beginPath(); k.moveTo(x, y); k.quadTo(mx - nx, my - ny, ex, ey); k.closePath(); k.fill()
}

/** A fern frond arching up from ([x], [y]) and over by [lean], its leaflets shrinking to the tip. */
internal fun frond(k: Sk, x: Float, y: Float, h: Float, lean: Float, col: Int, n: Int = 24) {
    k.ss(tone(col, 0.8f)); k.cap = Paint.Cap.ROUND; k.lw = max(2.5f, h * 0.014f)
    val ex = x + lean
    val ey = y - h * 0.72f
    val mx = x + lean * 0.25f
    val my = y - h
    k.beginPath(); k.moveTo(x, y); k.quadTo(mx, my, ex, ey); k.stroke()
    for (j in 3 until n) {
        val u = j / n.toFloat()
        val qx = (1 - u) * (1 - u) * x + 2 * u * (1 - u) * mx + u * u * ex
        val qy = (1 - u) * (1 - u) * y + 2 * u * (1 - u) * my + u * u * ey
        val d = atan2(2 * (1 - u) * (my - y) + 2 * u * (ey - my), 2 * (1 - u) * (mx - x) + 2 * u * (ex - mx))
        val l = h * 0.24f * sinf(PIF * min(1f, 0.12f + u * 0.9f)) + 5f
        blade(k, qx, qy, l, l * 0.17f, d + 1.15f, tone(col, 0.85f)); blade(k, qx, qy, l, l * 0.17f, d - 1.15f, col)
    }
}

/** A trunk from [y1] up to [y0], [w] wide at the foot, bending a little, flaring into roots. */
private fun trunk(x: Float, y0: Float, y1: Float, w: Float, bend: Float, r: Rnd): SPath = SPath().apply {
    val n = 14
    val a = r.f() * 6f
    fun cx(u: Float) = x + bend * u * u + sinf(u * 5f + a) * w * 0.12f
    fun hw(u: Float) = w * 0.5f * (0.62f + 0.38f * (1f - u)) + w * 0.55f * (1f - u).let { it * it * it * it * it * it * it * it }
    moveTo(cx(0f) - hw(0f) - w * 0.2f, y1 + 14f)
    for (i in 0..n) { val u = i / n.toFloat(); lineTo(cx(u) - hw(u) - sinf(u * 17f + a) * w * 0.03f, lerp(y1, y0, u)) }
    for (i in n downTo 0) { val u = i / n.toFloat(); lineTo(cx(u) + hw(u) + sinf(u * 13f + a) * w * 0.03f, lerp(y1, y0, u)) }
    lineTo(cx(0f) + hw(0f) + w * 0.2f, y1 + 14f); close()
}

/** A bough along a curve, tapering to a twig, in the stroke colour. */
private fun bough(k: Sk, x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float, w: Float) {
    val n = 14
    for (i in 0 until n) {
        val u = i / n.toFloat()
        val v = (i + 1f) / n
        k.lw = max(1.2f, w * (1f - u * 0.88f))
        k.line((1 - u) * (1 - u) * x0 + 2 * u * (1 - u) * cx + u * u * x1, (1 - u) * (1 - u) * y0 + 2 * u * (1 - u) * cy + u * u * y1, (1 - v) * (1 - v) * x0 + 2 * v * (1 - v) * cx + v * v * x1, (1 - v) * (1 - v) * y0 + 2 * v * (1 - v) * cy + v * v * y1)
    }
}

// ================= The reading nook =================
/**
 * The window seat at night: rain on the glass over a blurred city, a ginger cat watching it, a mug steaming on two
 * books, and one warm lamp that lights the wood, the cushions and the curtains.
 */
internal class NookScene : SketchScene() {
    private val wx = 170f
    private val wy = 590f
    private val ww = 740f
    private val sill = 1470f
    private val warm by lazy { softLight(0xffb060) }
    private val steamy by lazy { softLight(0xfff0dc) }
    private val rain: Array<FloatArray>
    private val beads: Array<FloatArray>
    private val runs: Array<FloatArray>
    override val still = 4f

    init {
        val r = Rnd(27)
        rain = Array(90) { floatArrayOf(wx + r.f() * ww, r.f(), 24f + r.f() * 44f, 0.6f + r.f() * 0.6f) }
        beads = Array(150) { floatArrayOf(wx + r.f() * ww, wy + r.f() * (sill - wy), 1.6f + r.f() * r.f() * 6f) }
        runs = Array(11) { floatArrayOf(wx + 24f + r.f() * (ww - 48f), r.f(), 9f + r.f() * 13f, 4f + r.f() * 3f) }
    }

    /** The city beyond the glass, out of focus: dusk blue, two rows of buildings, windows melting into round lights. */
    private fun city() = cached("city", ww, sill - wy, 0.5f) { k ->
        val h = sill - wy
        k.fs(k.lin(0f, 0f, 0f, h, 0f to hex(0x16264c), 0.5f to hex(0x35507e), 0.82f to hex(0x7a7f9c), 1f to hex(0xb08a86))); k.fillRect(0f, 0f, ww, h)
        val r = Rnd(5)
        for (row in 0..1) k.blurred(if (row == 0) 7f else 4f) {
            var x = -30f
            while (x < ww) {
                val bw = 70f + r.f() * 80f
                val bh = (if (row == 0) 330f else 170f) + r.f() * 190f
                k.fs(if (row == 0) hex(0x33456f) else hex(0x1b2746)); k.fillRect(x, h - bh, bw - 6f, bh)
                if (r.f() < 0.4f) k.fillRect(x + bw * 0.4f, h - bh - 46f, 6f, 46f)
                var y = h - bh + 22f
                while (y < h) {
                    var q = x + 13f
                    while (q < x + bw - 24f) {
                        if (r.f() < 0.36f) { k.fs(if (r.f() < 0.8f) hexa(0xffcf86, 0.9f) else hexa(0xbfe0ff, 0.85f)); k.fillRect(q, y, 11f, 15f) }
                        q += 22f
                    }
                    y += 31f
                }
                x += bw
            }
        }
        // lights out of focus
        val cols = intArrayOf(0xffc070, 0xffdca0, 0xff8a5c, 0x9cc8ff, 0xffb8a0)
        for (i in 0 until 34) {
            val x = r.f() * ww
            val y = h * (0.5f + r.f() * 0.5f)
            val s = 12f + r.f() * 30f
            val c = cols[(r.f() * 5f).toInt().coerceAtMost(4)]
            val a = 0.16f + r.f() * 0.24f
            k.fs(k.rad(x, y, 0f, s, 0f to hexa(c, a), 0.82f to hexa(c, a * 1.1f), 1f to hexa(c, 0f))); k.dot(x, y, s)
        }
    }

    private fun wood(k: Sk, x: Float, y: Float, w: Float, h: Float, c: Int, r: Rnd, lines: Int) = k.saved {
        k.fs(k.lin(0f, y, 0f, y + h, 0f to tone(c, 1.25f), 0.25f to hex(c), 1f to tone(c, 0.62f))); k.fillRect(x, y, w, h)
        k.beginPath(); k.rect(x, y, w, h); k.clip()
        for (i in 0 until lines) {
            val yy = y + r.f() * h
            k.ss(hexa(0x1c0c05, 0.1f + r.f() * 0.16f)); k.lw = 1f + r.f() * 2f
            k.beginPath(); k.moveTo(x, yy); k.bezTo(x + w * 0.3f, yy + (r.f() - 0.5f) * 14f, x + w * 0.7f, yy + (r.f() - 0.5f) * 14f, x + w, yy); k.stroke()
        }
    }

    /** One curtain, gathered to the side: deep folds, the lamp catching their edges. */
    private fun curtain(k: Sk, left: Boolean) = k.saved {
        if (!left) { k.translate(SW, 0f); k.scale(-1f, 1f) }
        val p = SPath().apply {
            moveTo(20f, 530f); lineTo(292f, 530f)
            bezTo(300f, 800f, 262f, 1010f, 178f, 1140f); bezTo(206f, 1260f, 236f, 1380f, 242f, 1530f); lineTo(20f, 1530f); close()
        }
        k.fs(k.lin(20f, 0f, 292f, 0f, 0f to hex(0x47201d), 1f to hex(if (left) 0x7c3a2c else 0xa4533a))); k.fill(p)
        k.clip(p)
        for (i in 0 until 8) {
            val u = i / 7f
            val top = 34f + u * 250f
            val tie = 40f + u * 128f
            val foot = 34f + u * 200f
            k.beginPath(); k.moveTo(top, 520f); k.bezTo(top + 4f, 820f, tie + 34f, 1010f, tie, 1140f); k.bezTo(tie + 10f, 1260f, foot, 1380f, foot, 1540f)
            k.ss(hexa(0x1e0a0a, 0.42f)); k.lw = 17f; k.stroke()
            k.saved { k.translate(13f, 0f); k.ss(hexa(0xffa468, if (left) 0.13f else 0.3f)); k.lw = 6f; k.stroke() }
        }
        // the tie
        k.fs(hex(0xc08a44)); k.beginPath(); k.moveTo(14f, 1112f); k.quadTo(110f, 1168f, 190f, 1122f); k.lineTo(192f, 1150f); k.quadTo(108f, 1198f, 14f, 1142f); k.closePath(); k.fill()
    }

    /** A cushion: a plump square with a seam, a dent and a sheen. */
    private fun cushion(k: Sk, x: Float, y: Float, w: Float, h: Float, rot: Float, c: Int, stripe: Int) = k.saved {
        k.translate(x, y); k.rotate(rot)
        val a = w / 2f
        val b = h / 2f
        val p = SPath().apply { moveTo(-a, -b); quadTo(0f, -b * 0.76f, a, -b); quadTo(a * 0.86f, 0f, a, b); quadTo(0f, b * 0.8f, -a, b); quadTo(-a * 0.86f, 0f, -a, -b); close() }
        k.saved { k.translate(8f, 18f); k.blurred(14f) { k.fs(hexa(0x0a0302, 0.6f)); k.fill(p) } }
        k.fs(k.rad(a * 0.35f, -b * 0.4f, 0f, w * 0.85f, 0f to tone(c, 1.35f), 0.55f to hex(c), 1f to tone(c, 0.45f))); k.fill(p)
        k.saved {
            k.clip(p)
            k.ss(hexa(stripe, 0.5f)); k.lw = 5f
            for (i in -3..3) { val sx = i * w / 7.4f; k.beginPath(); k.moveTo(sx, -b); k.quadTo(sx * 1.12f, 0f, sx, b); k.stroke() }
            k.ss(hexa(0x000000, 0.16f)); k.lw = 9f; k.beginPath(); k.moveTo(-a * 0.2f, -b); k.quadTo(-a * 0.05f, -b * 0.2f, a * 0.1f, 0f); k.stroke()
        }
        k.ss(hexa(0xffd8a8, 0.28f)); k.lw = 3f; k.stroke(p)
    }

    /** The cat from behind, sitting on the sill: haunches, back, ears, a tail hanging down; ginger, striped, lit from the lamp. */
    private fun cat() = cached("cat", 340f, 420f) { k ->
        val body = SPath().apply {
            moveTo(66f, 330f)
            bezTo(28f, 330f, 26f, 254f, 62f, 206f); bezTo(80f, 178f, 92f, 160f, 98f, 138f)
            bezTo(84f, 112f, 84f, 84f, 94f, 62f); lineTo(88f, 12f); lineTo(126f, 38f); quadTo(144f, 34f, 162f, 38f); lineTo(200f, 12f); lineTo(194f, 62f)
            bezTo(204f, 84f, 204f, 112f, 190f, 138f); bezTo(198f, 162f, 212f, 180f, 228f, 208f); bezTo(262f, 256f, 260f, 330f, 222f, 330f); close()
        }
        val tail = SPath().apply { moveTo(206f, 300f); bezTo(270f, 306f, 282f, 330f, 262f, 372f); bezTo(256f, 392f, 266f, 402f, 280f, 396f) }
        k.cap = Paint.Cap.ROUND
        k.ss(hex(0x9a4f1e)); k.lw = 30f; k.stroke(tail); k.ss(hex(0xc8702c)); k.lw = 20f; k.saved { k.translate(2f, -3f); k.stroke(tail) }
        for (i in 0 until 4) { k.ss(hexa(0x6e3010, 0.7f)); k.lw = 6f; k.line(254f + i * 6f - (if (i > 1) 10f else 0f), 318f + i * 18f, 284f - (if (i > 2) 8f else 0f), 322f + i * 18f) }
        k.fs(k.lin(40f, 0f, 256f, 0f, 0f to hex(0x6a3312), 0.5f to hex(0xb4622a), 1f to hex(0xf0a052))); k.fill(body)
        k.saved {
            k.clip(body)
            // the hollow of the back and the shoulder blades
            k.blurred(9f) { k.ss(hexa(0x3c1806, 0.5f)); k.lw = 16f; k.beginPath(); k.moveTo(144f, 130f); k.quadTo(140f, 220f, 146f, 330f); k.stroke(); k.lw = 12f; k.beginPath(); k.arc(76f, 280f, 58f, -1.6f, 0.8f); k.stroke(); k.beginPath(); k.arc(214f, 280f, 58f, 2.3f, 4.7f); k.stroke() }
            // tabby stripes
            k.ss(hexa(0x6a2c0c, 0.62f))
            for (i in 0 until 6) for (s in intArrayOf(-1, 1)) { val y = 160f + i * 28f; k.lw = 8f - i * 0.4f; k.beginPath(); k.moveTo(144f + s * 14f, y); k.quadTo(144f + s * (40f + i * 5f), y - 6f, 144f + s * (62f + i * 11f), y + 20f); k.stroke() }
            for (s in intArrayOf(-1, 0, 1)) { k.lw = 6f; k.line(144f + s * 14f, 42f, 144f + s * 10f, 76f) }
            // inside the ears
            k.fs(hexa(0x5a2410, 0.6f)); for (s in intArrayOf(-1, 1)) { k.beginPath(); k.moveTo(144f + s * 50f, 22f); k.lineTo(144f + s * 30f, 40f); k.lineTo(144f + s * 47f, 58f); k.fill() }
            // fur along the lit side
            k.ss(hexa(0xffd296, 0.5f)); k.lw = 2f
            val r = Rnd(3)
            for (i in 0 until 90) { val y = 40f + r.f() * 285f; val x = 150f + r.f() * 100f; k.line(x, y, x + 6f, y + 13f) }
            k.ss(hexa(0xffdca4, 0.75f)); k.lw = 7f; k.saved { k.translate(-1f, 0f); k.beginPath(); k.moveTo(200f, 14f); k.lineTo(194f, 62f); k.bezTo(204f, 84f, 204f, 112f, 190f, 138f); k.bezTo(198f, 162f, 212f, 180f, 228f, 208f); k.bezTo(262f, 256f, 260f, 330f, 222f, 330f); k.stroke() }
        }
        // whiskers just show past the cheeks
        k.ss(hexa(0xffe6c8, 0.55f)); k.lw = 1.6f
        for (i in 0 until 3) { k.line(94f, 96f + i * 7f, 62f, 90f + i * 11f); k.line(194f, 96f + i * 7f, 226f, 90f + i * 11f) }
    }

    /** Everything in the room that never moves; the panes are left open. */
    private fun room() = cached("room", SW, SH) { k ->
        val r = Rnd(61)
        // a papered wall, brown going to plum in the corners, a small sprig printed on it
        k.fs(k.rad(800f, 1130f, 60f, 1500f, 0f to hex(0x9a5c38), 0.32f to hex(0x5e3428), 0.7f to hex(0x311c22), 1f to hex(0x1c1019))); k.fillRect(0f, 0f, SW, SH)
        for (j in 0 until 21) for (i in 0 until 10) {
            val x = 54f + i * 108f + (j % 2) * 54f
            val y = 30f + j * 74f
            val c = hexa(0xf0b078, 0.075f)
            for (q in -1..1) { k.fs(c); k.beginPath(); k.ellipse(x + q * 9f, y - (1 - abs(q)) * 8f, 5f, 12f, q * 0.7f, 0f, 7f); k.fill() }
            k.ss(c); k.lw = 2f; k.line(x, y + 4f, x, y + 20f)
        }
        // panes cut out
        k.saved { k.op = Op.CLEAR; k.fs(hex(0)); k.fillRect(wx, wy, ww, sill - wy) }
        // the frame: painted wood with a lit and a shaded side
        fun bar(x: Float, y: Float, w: Float, h: Float) {
            k.fs(hex(0x6b4631)); k.fillRect(x, y, w, h)
            if (w > h) { k.fs(hexa(0xffc890, 0.3f)); k.fillRect(x, y, w, 4f); k.fs(hexa(0x140806, 0.5f)); k.fillRect(x, y + h - 5f, w, 5f) }
            else { k.fs(hexa(0x140806, 0.45f)); k.fillRect(x, y, 5f, h); k.fs(hexa(0xffc890, 0.34f)); k.fillRect(x + w - 4f, y, 4f, h) }
        }
        bar(wx - 38f, wy - 38f, ww + 76f, 40f); bar(wx - 38f, wy - 30f, 40f, sill - wy + 30f); bar(wx + ww - 2f, wy - 30f, 40f, sill - wy + 30f)
        bar(SW / 2f - 11f, wy, 22f, sill - wy); bar(wx, wy + 300f, ww, 18f)
        // the rail and the curtains
        curtain(k, true); curtain(k, false)
        k.fs(k.lin(0f, 516f, 0f, 540f, 0f to hex(0xe0ac60), 0.5f to hex(0x9a6428), 1f to hex(0x4a2a12))); k.beginPath(); k.path.roundRect(10f, 518f, SW - 20f, 18f, 9f); k.fill()
        for (x in floatArrayOf(16f, SW - 16f)) { k.fs(k.rad(x - 4f, 522f, 0f, 24f, 0f to hex(0xffdc98), 1f to hex(0x7a4a1c))); k.dot(x, 527f, 19f) }
        // the sill, then the window seat under it
        k.blurred(14f) { k.fs(hexa(0x0a0402, 0.7f)); k.fillRect(0f, sill + 40f, SW, 50f) }
        wood(k, 0f, sill, SW, 62f, 0x9c6238, r, 16)
        k.fs(hexa(0xffdca8, 0.5f)); k.fillRect(0f, sill, SW, 3f)
        k.fs(k.lin(0f, sill + 62f, 0f, SH, 0f to hex(0x3a2220), 0.5f to hex(0x44282a), 1f to hex(0x1c1016))); k.fillRect(0f, sill + 62f, SW, SH)
        k.fs(k.rad(850f, sill + 90f, 0f, 700f, 0f to hexa(0xff9a50, 0.3f), 1f to hexa(0xff9a50, 0f))); k.fillRect(0f, sill + 62f, SW, 900f)
        // cushions along the back, a knitted throw over the seat
        cushion(k, 170f, 1690f, 330f, 270f, -0.12f, 0x2f5a5c, 0x7eb4a4); cushion(k, 905f, 1700f, 340f, 280f, 0.1f, 0xa8492c, 0xf0b468); cushion(k, 690f, 1722f, 260f, 220f, -0.06f, 0xc8984a, 0xf8dca0)
        val seat = SPath().apply { moveTo(-20f, 1815f); quadTo(540f, 1782f, SW + 20f, 1815f); lineTo(SW + 20f, SH + 20f); lineTo(-20f, SH + 20f); close() }
        k.saved { k.translate(0f, -14f); k.blurred(16f) { k.fs(hexa(0x0a0304, 0.6f)); k.fill(seat) } }
        k.fs(k.lin(0f, 1790f, 0f, SH, 0f to hex(0x6e4442), 0.35f to hex(0x4a2c32), 1f to hex(0x1e1118))); k.fill(seat)
        k.saved {
            k.clip(seat); k.cap = Paint.Cap.ROUND
            // cable knit: columns of paired stitches
            var x = 10f
            var col = 0
            while (x < SW) {
                var y = 1800f
                while (y < SH) {
                    val lit = (1f - (y - 1800f) / 620f).coerceIn(0.1f, 1f) * (0.35f + 0.65f * (x / SW))
                    k.ss(hexa(0xffc8a0, 0.2f * lit)); k.lw = 6f; k.line(x, y, x + 10f, y + 13f); k.line(x + 24f, y, x + 14f, y + 13f)
                    y += 17f
                }
                k.ss(hexa(0x100508, 0.34f)); k.lw = 7f; k.line(x + 36f, 1790f, x + 36f, SH)
                x += 48f; col++
            }
        }
        // the lamp: turned brass and a linen shade, glowing
        val lx = 862f
        k.saved { k.op = Op.LIGHTER; k.fs(k.rad(lx, 1210f, 0f, 620f, 0f to hexa(0xffa850, 0.5f), 0.3f to hexa(0xff9440, 0.2f), 1f to hexa(0xff8030, 0f))); k.fillRect(200f, 560f, 900f, 1300f) }
        k.fs(k.lin(lx - 30f, 0f, lx + 30f, 0f, 0f to hex(0x5a3412), 0.4f to hex(0xf2c678), 0.62f to hex(0xa8702c), 1f to hex(0x40220c)))
        k.beginPath(); k.path.ellipse(lx, sill - 2f, 62f, 13f, 0f, 0f, 7f); k.fill(); k.fillRect(lx - 7f, 1290f, 14f, 180f)
        k.beginPath(); k.path.ellipse(lx, 1400f, 26f, 44f, 0f, 0f, 7f); k.fill(); k.beginPath(); k.path.ellipse(lx, 1340f, 15f, 14f, 0f, 0f, 7f); k.fill()
        val sh = SPath().apply { moveTo(lx - 70f, 1080f); quadTo(lx, 1068f, lx + 70f, 1080f); quadTo(lx + 84f, 1210f, lx + 128f, 1300f); quadTo(lx, 1326f, lx - 128f, 1300f); quadTo(lx - 84f, 1210f, lx - 70f, 1080f); close() }
        k.fs(k.rad(lx, 1240f, 0f, 170f, 0f to hex(0xfff2c4), 0.5f to hex(0xffcf82), 1f to hex(0xe08c40))); k.fill(sh)
        k.saved { k.clip(sh); k.ss(hexa(0x9a4c14, 0.2f)); k.lw = 3f; for (i in -7..7) k.line(lx + i * 9.6f, 1070f, lx + i * 18f, 1320f) }
        k.ss(hexa(0xfff4d0, 0.7f)); k.lw = 4f; k.beginPath(); k.moveTo(lx - 127f, 1300f); k.quadTo(lx, 1326f, lx + 127f, 1300f); k.stroke()
        // two books and the mug
        k.saved { k.translate(0f, 6f); k.blurred(8f) { k.fs(hexa(0x120603, 0.6f)); k.fillRect(490f, sill - 8f, 240f, 18f) } }
        for ((x, y, w, c) in listOf(Book(498f, sill - 30f, 224f, 0x2f5860), Book(516f, sill - 58f, 196f, 0x9a3a2a))) {
            k.fs(k.lin(x, 0f, x + w, 0f, 0f to tone(c, 0.7f), 1f to tone(c, 1.5f))); k.beginPath(); k.path.roundRect(x, y, w, 29f, 5f); k.fill()
            k.fs(hex(0xf2dcb0)); k.fillRect(x + w - 16f, y + 5f, 16f, 19f)
            k.fs(hexa(0xf0c878, 0.9f)); k.fillRect(x + 22f, y + 4f, 5f, 21f); k.fillRect(x + 34f, y + 4f, 3f, 21f)
        }
        val my = sill - 58f
        k.ss(hex(0xd8c4a4)); k.lw = 12f; k.beginPath(); k.arc(660f, my - 38f, 24f, -1.3f, 1.4f); k.stroke()
        val mug = SPath().apply { moveTo(566f, my - 78f); lineTo(658f, my - 78f); lineTo(654f, my - 14f); quadTo(652f, my, 638f, my); lineTo(586f, my); quadTo(572f, my, 570f, my - 14f); close() }
        k.fs(k.lin(566f, 0f, 658f, 0f, 0f to hex(0x8a7664), 0.6f to hex(0xe8d6b8), 1f to hex(0xfff0d0))); k.fill(mug)
        k.saved { k.clip(mug); k.fs(hexa(0x2f6a70, 0.85f)); k.fillRect(560f, my - 50f, 110f, 14f); k.fs(hexa(0xc2603c, 0.85f)); k.fillRect(560f, my - 32f, 110f, 6f) }
        k.fs(hex(0xf6e6c8)); k.beginPath(); k.path.ellipse(612f, my - 78f, 46f, 9f, 0f, 0f, 7f); k.fill(); k.fs(hex(0x5a2c14)); k.beginPath(); k.path.ellipse(612f, my - 77f, 39f, 6.5f, 0f, 0f, 7f); k.fill()
        // the corners fall away into the dark
        k.fs(k.rad(620f, 1240f, 520f, 1600f, 0f to hexa(0x0a0408, 0f), 1f to hexa(0x0a0408, 0.72f))); k.fillRect(0f, 0f, SW, wy - 38f); k.fillRect(0f, sill + 62f, SW, SH)
    }

    private data class Book(val x: Float, val y: Float, val w: Float, val c: Int)

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.beginPath(); k.rect(wx, wy, ww, sill - wy); k.clip()
            k.draw(city(), wx, wy)
            // rain beyond the glass
            k.cap = Paint.Cap.ROUND
            for (d in rain) {
                val y = wy - 60f + fmod(d[1] * 1000f + t * 620f * d[3], sill - wy + 90f)
                k.ss(hexa(0xd4e2ff, 0.2f * d[3])); k.lw = 2.2f; k.line(d[0], y, d[0] - 7f, y + d[2])
            }
            // drops sitting on the glass, each with a bright rim below and a point of lamplight
            for (b in beads) {
                k.fs(hexa(0x0e1a38, 0.32f)); k.dot(b[0], b[1] - b[2] * 0.15f, b[2])
                k.fs(hexa(0xdce8ff, 0.5f)); k.dot(b[0], b[1] + b[2] * 0.3f, b[2] * 0.62f)
                if (b[2] > 3.4f) { k.fs(hexa(0xffe2b0, 0.9f)); k.dot(b[0] + b[2] * 0.36f, b[1] - b[2] * 0.36f, b[2] * 0.24f) }
            }
            // and the ones that let go: they creep, then run, leaving a wet line
            for (q in runs) {
                val p = fmod(t / q[2] + q[1], 1f)
                val fall = if (p < 0.35f) p * 0.25f else 0.0875f + (p - 0.35f) / 0.65f * 1.05f
                val y = wy + fall * (sill - wy)
                val y0 = max(wy, y - 260f)
                val x = q[0] + sinf(y * 0.02f + q[1] * 9f) * 5f
                k.ss(k.lin(0f, y0, 0f, y, 0f to hexa(0xdce8ff, 0f), 1f to hexa(0xdce8ff, 0.38f))); k.lw = q[3] * 0.9f; k.line(x, y0, x, y)
                k.fs(hexa(0x1a2a50, 0.4f)); k.beginPath(); k.ellipse(x, y, q[3], q[3] * 1.35f, 0f, 0f, 7f); k.fill()
                k.fs(hexa(0xe8f2ff, 0.8f)); k.beginPath(); k.ellipse(x, y + q[3] * 0.4f, q[3] * 0.66f, q[3] * 0.7f, 0f, 0f, 7f); k.fill()
                k.fs(hexa(0xffe6b8, 1f)); k.dot(x + 1.6f, y - q[3] * 0.5f, 1.7f)
            }
            // the lamp, mirrored faintly in the glass
            k.saved { k.op = Op.LIGHTER; k.lay(warm, 470f, 960f, 230f, 0.17f) }
        }
        k.draw(room(), 0f, 0f, SW, SH)
        // the cat breathes, and now and then flicks an ear of tail
        val br = 1f + 0.012f * sinf(t * 1.5f)
        k.saved { k.translate(368f, sill + 6f); k.scale(1.12f, 1.12f * br); k.rotate(sinf(t * 0.23f) * 0.012f); k.draw(cat(), -144f, -330f) }
        // steam
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 12) {
                val p = fmod(t * 0.11f + i / 12f, 1f)
                val y = 1322f - p * 250f
                val x = 612f + sinf(p * 5f + t * 0.5f + i * 0.4f) * (6f + 30f * p)
                k.lay(steamy, x, y, 22f + 46f * p, 0.24f * sinf(PIF * p))
            }
            k.lay(warm, 862f, 1220f, 520f, 0.14f + 0.015f * sinf(t * 1.7f))
        }
    }
}

// ================= The enchanted forest =================
/** Old trees in blue mist with moonlight falling between them, ferns and glowing mushrooms, and fireflies going about. */
internal class ForestScene : SketchScene() {
    private class Fly(val x: Float, val y: Float, val z: Float, val ph: Float, val sp: Float)

    private val flies: List<Fly>
    private val gold by lazy { softLight(0xe8ff8a) }
    private val teal by lazy { softLight(0x7af0d0) }
    override val still = 12.3f

    init {
        val r = Rnd(19)
        flies = List(58) { val z = r.f(); Fly(60f + r.f() * 960f, 760f + r.f() * 1300f, 0.5f + z * z * 0.9f, r.f() * 40f, 0.5f + r.f() * 0.7f) }
    }

    private fun bark(k: Sk, p: SPath, x: Float, w: Float, y0: Float, y1: Float, c: Int, rim: Float, r: Rnd) {
        k.fs(k.lin(x - w * 0.6f, 0f, x + w * 0.6f, 0f, 0f to tone(c, 0.55f), 0.55f to hex(c), 1f to tone(c, 0.6f))); k.fill(p)
        k.saved {
            k.clip(p)
            // long furrows
            for (i in 0 until (w / 7f).toInt()) {
                val fx = x + (r.f() - 0.5f) * w * 1.1f
                var y = y0 + r.f() * 200f
                k.lw = 1.5f + r.f() * w * 0.022f; k.ss(hexa(if (r.f() < 0.6f) 0x020a0c else 0x8fd8d0, 0.12f + r.f() * 0.2f))
                k.beginPath(); k.moveTo(fx, y)
                while (y < y1) { val n = y + 60f + r.f() * 120f; k.quadTo(fx + (r.f() - 0.5f) * w * 0.16f, (y + n) / 2f, fx + (r.f() - 0.5f) * w * 0.05f, n); y = n }
                k.stroke()
            }
            // moonlight down the side facing the clearing
            if (rim > 0f) k.blurred(w * 0.05f) { k.ss(hexa(0xa8f0e4, rim)); k.lw = w * 0.1f; k.stroke(p) }
        }
    }

    /** A mushroom at ([x], [y]) with a cap [s] wide each way: gills lit from inside, pale spots. */
    private fun mushroom(k: Sk, x: Float, y: Float, s: Float, lean: Float, c: Int) = k.saved {
        k.translate(x, y); k.rotate(lean)
        val h = s * 1.55f
        k.fs(k.lin(-s * 0.25f, 0f, s * 0.25f, 0f, 0f to hex(0x6e9a8c), 0.5f to hex(0xe8fff0), 1f to hex(0x8ab8a8)))
        k.beginPath(); k.moveTo(-s * 0.2f, 6f); k.quadTo(-s * 0.1f, -h * 0.5f, -s * 0.13f, -h); k.lineTo(s * 0.13f, -h); k.quadTo(s * 0.1f, -h * 0.5f, s * 0.22f, 6f); k.fill()
        k.fs(k.lin(0f, -h - s * 0.2f, 0f, -h + s * 0.2f, 0f to hex(0xfff6c8), 1f to hex(0xbfeec0))); k.beginPath(); k.ellipse(0f, -h, s * 0.95f, s * 0.24f, 0f, 0f, 7f); k.fill()
        k.ss(hexa(0x4a8a70, 0.6f)); k.lw = 1.8f; for (i in -7..7) k.line(i * s * 0.03f, -h - s * 0.05f, i * s * 0.12f, -h + s * 0.2f)
        val cap = SPath().apply { moveTo(-s, -h + 2f); bezTo(-s * 0.95f, -h - s * 0.75f, -s * 0.4f, -h - s * 1.02f, 0f, -h - s * 1.02f); bezTo(s * 0.4f, -h - s * 1.02f, s * 0.95f, -h - s * 0.75f, s, -h + 2f); quadTo(0f, -h + s * 0.16f - s * 0.34f, -s, -h + 2f); close() }
        k.fs(k.rad(-s * 0.2f, -h - s * 0.7f, 0f, s * 1.5f, 0f to tone(c, 1.5f), 0.5f to hex(c), 1f to tone(c, 0.45f))); k.fill(cap)
        k.saved { k.clip(cap); k.fs(hexa(0xf6ffe8, 0.85f)); for (p in SPOTS) { k.beginPath(); k.ellipse(p[0] * s, -h - p[1] * s, p[2] * s, p[2] * s * 0.72f, p[0] * 0.8f, 0f, 7f); k.fill() } }
    }

    /** A tuft of grass: a few tapered blades leaning apart. */
    private fun tuft(k: Sk, x: Float, y: Float, s: Float, c: Int, r: Rnd) {
        for (i in 0 until 4) {
            val lean = (i - 1.5f) * 13f * s + (r.f() - 0.5f) * 14f * s
            val h = (34f + r.f() * 30f) * s
            k.fs(tone(c, 0.75f + r.f() * 0.5f)); k.beginPath(); k.moveTo(x + i * 3f * s - 3f * s, y); k.quadTo(x + i * 3f * s + lean * 0.2f, y - h * 0.6f, x + lean, y - h); k.quadTo(x + i * 3f * s + lean * 0.2f + 4f * s, y - h * 0.5f, x + i * 3f * s + 3f * s, y); k.fill()
        }
    }

    private fun back() = cached("back", SW, SH, 0.6f) { k ->
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0x0c2a36), 0.3f to hex(0x1d5358), 0.52f to hex(0x4d9484), 0.7f to hex(0x1c4a48), 1f to hex(0x071a1c))); k.fillRect(0f, 0f, SW, SH)
        k.fs(k.rad(560f, 1090f, 0f, 760f, 0f to hexa(0xd6ffdc, 0.75f), 0.4f to hexa(0x9ae0c0, 0.35f), 1f to hexa(0x6ac0a8, 0f))); k.fillRect(0f, 300f, SW, 1600f)
        val r = Rnd(8)
        // three depths of trees, each darker and nearer, with mist between
        for (d in 0..2) {
            val c = intArrayOf(0x5c9c90, 0x2f6a68, 0x174448)[d]
            val n = intArrayOf(13, 9, 6)[d]
            k.blurred(floatArrayOf(5f, 2.6f, 1.2f)[d]) {
                for (i in 0 until n) {
                    val x = (i + 0.15f + r.f() * 0.7f) * SW / n
                    if (d == 2 && abs(x - 560f) < 190f) continue
                    val w = floatArrayOf(24f, 46f, 78f)[d] * (0.7f + r.f() * 0.6f)
                    val foot = floatArrayOf(1400f, 1500f, 1640f)[d] + r.f() * 40f
                    k.fs(hexa(c, 1f)); k.fill(trunk(x, -40f, foot, w, (r.f() - 0.5f) * 90f, r))
                    k.ss(hexa(c, 1f)); k.cap = Paint.Cap.ROUND
                    for (b in 0 until 4) {
                        val by = 120f + r.f() * 760f
                        val s = if (r.f() < 0.5f) -1f else 1f
                        bough(k, x, by, x + s * w * 1.4f, by - 40f, x + s * w * (2f + r.f() * 2f), by - 130f - r.f() * 90f, w * (0.1f + r.f() * 0.12f))
                    }
                }
            }
            // leaves overhead
            k.blurred(floatArrayOf(6f, 4f, 2f)[d]) {
                for (i in 0 until 240) { val x = r.f() * SW; val y = -40f + r.f() * r.f() * floatArrayOf(620f, 460f, 330f)[d] + abs(x - 560f) * 0.25f; k.fs(hexa(tone(c, 0.7f + r.f() * 0.4f), 0.55f)); k.beginPath(); k.ellipse(x, y, 34f + r.f() * 34f, 15f + r.f() * 14f, r.f() * 3f, 0f, 7f); k.fill() }
            }
            fogBank(k, 560f, 1440f + d * 90f, 900f, 230f, 0xb0ecd4, floatArrayOf(0.55f, 0.4f, 0.24f)[d])
        }
    }

    private fun front() = cached("front", SW, SH) { k ->
        val r = Rnd(23)
        // the forest floor and a path that catches the light
        val floor = SPath().apply { moveTo(-20f, 1650f); bezTo(260f, 1590f, 420f, 1640f, 560f, 1622f); bezTo(760f, 1600f, 900f, 1640f, SW + 20f, 1610f); lineTo(SW + 20f, SH + 20f); lineTo(-20f, SH + 20f); close() }
        k.fs(k.lin(0f, 1600f, 0f, SH, 0f to hex(0x1f4f48), 0.3f to hex(0x103330), 1f to hex(0x04100f))); k.fill(floor)
        k.saved {
            k.clip(floor)
            k.blurred(14f) {
                k.fs(k.lin(0f, 1620f, 0f, 2200f, 0f to hexa(0xc8ffd8, 0.7f), 0.4f to hexa(0x7ac8a4, 0.32f), 1f to hexa(0x4a9a80, 0.05f)))
                k.beginPath(); k.moveTo(520f, 1622f); k.bezTo(640f, 1720f, 330f, 1800f, 380f, 1950f); k.bezTo(420f, 2090f, 300f, 2230f, 240f, SH); k.lineTo(800f, SH); k.bezTo(790f, 2200f, 640f, 2080f, 610f, 1950f); k.bezTo(580f, 1820f, 740f, 1730f, 600f, 1622f); k.fill()
            }
            // grass and small leaves
for (i in 0 until 300) { val u = i / 300f; tuft(k, r.f() * SW, 1626f + u * u * 700f, 0.35f + u * 0.9f, blend(0x4f9c80, 0x12403a, min(1f, u * 1.25f)), r) }
        }
        // the two great trees that frame the clearing
        for ((x, w, b, foot) in listOf(floatArrayOf(66f, 250f, -60f, 1930f), floatArrayOf(1030f, 220f, 50f, 1880f))) {
            val p = trunk(x, -60f, foot, w, b, r)
            k.saved { k.blurred(12f) { k.fs(hexa(0x020a0a, 0.6f)); k.beginPath(); k.ellipse(x, foot + 8f, w * 1.2f, 30f, 0f, 0f, 7f); k.fill() } }
            bark(k, p, x + b * 0.3f, w, -60f, foot, 0x16393a, 0.4f, r)
            // roots reaching over the ground, and moss
            k.cap = Paint.Cap.ROUND
            for (i in 0 until 5) { val s = -1f + i * 0.5f; k.ss(hex(0x12302f)); for (j in 0 until 12) { val u = j / 12f; k.lw = w * 0.16f * (1f - u) + 5f; k.line(x + s * w * (0.42f + u * 0.7f), foot - 26f + u * 40f + sinf(u * 5f + i) * 8f, x + s * w * (0.42f + (u + 0.09f) * 0.7f), foot - 26f + (u + 0.09f) * 40f + sinf((u + 0.09f) * 5f + i) * 8f) } }
            for (i in 0 until 420) { val y = foot - r.f() * r.f() * 620f; val mx = x + b * 0.1f + (r.f() - 0.5f) * w * 0.74f; k.fs(hexa(if (r.f() < 0.5f) 0x4f9a5e else 0x86c878, 0.3f)); k.dot(mx, y, 1.5f + r.f() * 3.5f) }
        }
        for ((x, y) in listOf(60f to 1950f, 1020f to 1905f)) { k.blurred(26f) { k.fs(hexa(0x06201f, 0.85f)); k.beginPath(); k.ellipse(x, y + 26f, 330f, 46f, 0f, 0f, 7f); k.fill() }; for (i in 0 until 46) tuft(k, x + (r.f() - 0.5f) * 560f, y - 6f + r.f() * 60f, 1.1f + r.f() * 0.9f, blend(0x2c7a62, 0x0f3a34, r.f()), r) }
        fogBank(k, 560f, 1632f, 640f, 60f, 0x8fd8bc, 0.6f)
        // shelf fungus glowing on the left trunk
        for ((x, y, s) in listOf(Triple(150f, 1330f, 40f), Triple(166f, 1392f, 30f), Triple(138f, 1444f, 24f))) { k.fs(k.lin(0f, y - 12f, 0f, y + 14f, 0f to hex(0x2f8a80), 1f to hex(0xc8fff0))); k.beginPath(); k.moveTo(x - s, y - 4f); k.bezTo(x - s * 0.4f, y - s * 0.6f, x + s, y - s * 0.6f, x + s * 1.1f, y); k.quadTo(x, y + s * 0.5f, x - s, y - 4f); k.fill() }
        // hanging vines
        k.cap = Paint.Cap.ROUND
        for (i in 0 until 7) {
            val x = if (i < 4) 190f + i * 52f else 780f + (i - 4) * 62f
            val l = 640f + (i * 97) % 260 - (if (i in 2..4) 160f else 0f)
            k.ss(hex(0x0c2c2c)); k.lw = 3.5f; k.beginPath(); k.moveTo(x, -10f); k.quadTo(x + 22f, l * 0.5f, x + 6f, l); k.stroke()
            var y = 560f
            while (y < l) { val s = if (((y / 34f).toInt()) % 2 == 0) 1f else -1f; blade(k, x + 14f, y, 32f, 9f, PIF / 2f - s * 0.9f, hex(0x174a44), 1.5f); y += 34f }
        }
        // ferns
        for (f in FERNS) for (i in 0 until 7) { val s = -1f + i / 3f; frond(k, f[0] + s * 14f, f[1], f[2] * (1f - abs(s) * 0.22f), s * f[2] * 0.72f, blend(f[3].toInt(), 0x0c2c28, r.f() * 0.4f)) }
        for (f in FERNS) for (i in 0 until 16) tuft(k, f[0] + (r.f() - 0.5f) * f[2] * 0.7f, f[1] + 4f + r.f() * 26f, f[2] / 210f * (0.8f + r.f() * 0.5f), blend(0x276e58, 0x0e3530, r.f()), r)
        // mushrooms: a ring of three on the right, one by the left root, small ones about them
        for (m in SHROOMS) mushroom(k, m[0], m[1], m[2], m[3], m[4].toInt())
        k.fs(k.rad(560f, 1300f, 620f, 1500f, 0f to hexa(0x020c0e, 0f), 1f to hexa(0x020c0e, 0.7f))); k.fillRect(0f, 0f, SW, SH)
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(back(), 0f, 0f, SW, SH)
        // moonbeams between the trunks, slowly coming and going
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 5) {
                val x = 330f + i * 130f
                val a = 0.1f + 0.05f * sinf(t * 0.21f + i * 1.9f)
                k.fs(k.lin(x, 200f, x - 120f, 1600f, 0f to hexa(0xc8ffe8, 0f), 0.35f to hexa(0xc8ffe8, a), 0.7f to hexa(0xa8f0d0, a * 0.6f), 1f to hexa(0xa8f0d0, 0f)))
                k.beginPath(); k.moveTo(x, 150f); k.lineTo(x + 46f + i * 6f, 150f); k.lineTo(x - 60f, 1640f); k.lineTo(x - 210f, 1640f); k.fill()
            }
        }
        fogBank(k, 540f + sinf(t * 0.06f) * 260f, 1560f, 700f, 120f, 0xb8f0d8, 0.3f)
        k.draw(front(), 0f, 0f, SW, SH)
        k.saved {
            k.op = Op.LIGHTER
            for ((i, m) in SHROOMS.withIndex()) k.lay(teal, m[0], m[1] - m[2] * 1.5f, m[2] * 3.4f, 0.34f + 0.09f * sinf(t * 0.8f + i * 1.7f))
            k.lay(teal, 156f, 1390f, 150f, 0.25f + 0.06f * sinf(t * 0.6f))
            for (f in flies) {
                val x = f.x + sinf(t * 0.23f * f.sp + f.ph) * 110f * f.z + sinf(t * 0.7f * f.sp + f.ph * 2f) * 24f
                val y = f.y + cosf(t * 0.19f * f.sp + f.ph) * 80f * f.z + sinf(t * 0.5f + f.ph) * 18f
                val on = 0.25f + 0.75f * max(0f, sinf(t * (0.7f + f.sp * 0.6f) + f.ph * 3f)).let { ease(it) }
                k.lay(gold, x, y, 46f * f.z, 0.6f * on)
                k.alpha = on; k.fs(hex(0xfcffdc)); k.dot(x, y, 4.2f * f.z); k.alpha = 1f
            }
        }
    }

    private companion object {
        val SPOTS = arrayOf(floatArrayOf(-0.5f, 0.45f, 0.13f), floatArrayOf(-0.05f, 0.75f, 0.17f), floatArrayOf(0.42f, 0.5f, 0.12f), floatArrayOf(0.7f, 0.2f, 0.08f), floatArrayOf(-0.75f, 0.16f, 0.07f), floatArrayOf(0.1f, 0.34f, 0.08f))
        val FERNS = arrayOf(floatArrayOf(330f, 1900f, 210f, 0x2f7a62.toFloat()), floatArrayOf(770f, 1860f, 190f, 0x2f7a62.toFloat()), floatArrayOf(120f, 2230f, 400f, 0x246a50.toFloat()), floatArrayOf(985f, 2290f, 430f, 0x246a50.toFloat()))
        val SHROOMS = arrayOf(
            floatArrayOf(806f, 2070f, 74f, 0.06f, 0xc2503e.toFloat()), floatArrayOf(700f, 2110f, 48f, -0.14f, 0xc2503e.toFloat()), floatArrayOf(898f, 2120f, 40f, 0.2f, 0xd8704a.toFloat()),
            floatArrayOf(300f, 2010f, 52f, -0.08f, 0x3e8a9c.toFloat()), floatArrayOf(368f, 2040f, 32f, 0.16f, 0x3e8a9c.toFloat()), floatArrayOf(640f, 1790f, 22f, 0f, 0xc2503e.toFloat()), floatArrayOf(672f, 1800f, 15f, 0.1f, 0xc2503e.toFloat()),
        )
    }
}

// ================= Floating lanterns =================
/** Paper lanterns let go over a mountain lake, near ones large enough to see the flame, far ones a scatter of gold. */
internal class LanternLakeScene : SketchScene() {
    private class Lamp(val x: Float, val y: Float, val z: Float, val ph: Float)

    private val lamps: List<Lamp>
    private val glow by lazy { softLight(0xff9a40) }
    private val shore = 1560f
    override val still = 12.3f

    init {
        val r = Rnd(33)
        val far = List(44) { Lamp(r.f(), r.f(), 0.1f + r.f() * 0.16f, r.f() * 6.28f) }
        val mid = List(15) { Lamp(0.04f + (it * 0.381966f % 1f) * 0.92f, r.f(), 0.34f + r.f() * 0.2f, r.f() * 6.28f) }
        // the near ones keep to the sides, clear of the clock and the quote
        val near = listOf(Lamp(0.17f, 0.24f, 1f, 0.4f), Lamp(0.84f, 0.42f, 0.86f, 2.2f), Lamp(0.42f, 0.62f, 0.72f, 4f), Lamp(0.72f, 0.86f, 0.66f, 5.2f), Lamp(0.24f, 0.8f, 0.6f, 1.1f))
        lamps = far + mid + near.sortedBy { it.z }
    }

    private fun paper() = cached("paper", 220f, 300f) { k ->
        // a khom loi: a tall open-bottomed paper bag, brightest at the flame
        val p = SPath().apply { moveTo(52f, 268f); bezTo(30f, 180f, 14f, 110f, 34f, 62f); bezTo(50f, 26f, 80f, 14f, 110f, 14f); bezTo(140f, 14f, 170f, 26f, 186f, 62f); bezTo(206f, 110f, 190f, 180f, 168f, 268f); quadTo(110f, 286f, 52f, 268f); close() }
        k.fs(k.rad(110f, 250f, 0f, 250f, 0f to hex(0xfff6d2), 0.2f to hex(0xffd888), 0.55f to hex(0xf79a40), 1f to hex(0xb84e1c))); k.fill(p)
        k.saved {
            k.clip(p)
            // creases of the paper and its rounded sides
            k.ss(hexa(0x9a3c10, 0.2f)); k.lw = 3f
            for (s in floatArrayOf(-0.62f, -0.2f, 0.24f, 0.66f)) { k.beginPath(); k.moveTo(110f + s * 26f, 14f); k.quadTo(110f + s * 118f, 110f, 110f + s * 62f, 274f); k.stroke() }
            k.fs(k.lin(14f, 0f, 206f, 0f, 0f to hexa(0x7a2408, 0.5f), 0.25f to hexa(0x7a2408, 0f), 0.75f to hexa(0x7a2408, 0f), 1f to hexa(0x7a2408, 0.5f))); k.fillRect(0f, 0f, 220f, 300f)
            k.fs(k.lin(0f, 10f, 0f, 90f, 0f to hexa(0x6a2008, 0.42f), 1f to hexa(0x6a2008, 0f))); k.fillRect(0f, 0f, 220f, 100f)
        }
        k.ss(hex(0x7a3410)); k.lw = 4f; k.beginPath(); k.ellipse(110f, 268f, 58f, 9f, 0f, 0f, 7f); k.stroke()
        k.fs(hex(0xffffff)); k.beginPath(); k.moveTo(100f, 268f); k.quadTo(94f, 246f, 110f, 222f); k.quadTo(126f, 246f, 120f, 268f); k.fill()
    }

    private fun land() = cached("land", SW, SH, 0.7f) { k ->
        k.fs(k.lin(0f, 0f, 0f, shore, 0f to hex(0x070d28), 0.4f to hex(0x16224e), 0.75f to hex(0x3c3a70), 1f to hex(0x86588a))); k.fillRect(0f, 0f, SW, shore)
        val r = Rnd(12)
        for (i in 0 until 170) { val y = r.f() * 1150f; k.fs(hexa(0xe8ecff, (0.25f + r.f() * 0.6f) * (1f - y / 1300f))); k.dot(r.f() * SW, y, 0.8f + r.f() * 1.7f) }
        k.fs(k.rad(540f, shore, 0f, 760f, 0f to hexa(0xffa868, 0.55f), 0.5f to hexa(0xd87878, 0.2f), 1f to hexa(0xa86890, 0f))); k.fillRect(0f, 700f, SW, shore - 700f)
        for ((i, c) in intArrayOf(0x51507e, 0x34375f, 0x1c2142).withIndex()) {
            val p = SPath()
            val rr = Rnd(40 + i * 7)
            val a = rr.f() * 6f
            val b = rr.f() * 6f
            val base = shore - 110f + i * 44f
            val amp = floatArrayOf(300f, 200f, 84f)[i]
            p.moveTo(-10f, shore)
            var x = -10f
            while (x <= SW + 10f) { p.lineTo(x, base - amp * (0.5f + 0.32f * sinf(x * 0.0062f + a) + 0.16f * sinf(x * 0.017f + b) + 0.05f * sinf(x * 0.06f + a) + (rr.f() - 0.5f) * 0.03f)); x += 9f }
            p.lineTo(SW + 10f, shore); p.close()
            k.fs(k.lin(0f, base - amp, 0f, shore, 0f to hex(c), 1f to blend(c, 0xa86a86, 0.5f - i * 0.18f))); k.fill(p)
        }
        // the far shore: trees, a jetty of people's lights
        k.fs(hex(0x0c1026))
        var x = -10f
        while (x < SW) { val h = 26f + r.f() * 44f; k.beginPath(); k.moveTo(x - 13f, shore + 2f); k.lineTo(x, shore - h); k.lineTo(x + 13f, shore + 2f); k.fill(); x += 9f + r.f() * 14f }
        k.fillRect(0f, shore - 10f, SW, 14f)
        // the lake holds the sky, upside down and deeper
        k.fs(k.lin(0f, shore, 0f, SH, 0f to hex(0x6a4a7c), 0.22f to hex(0x2e305e), 0.6f to hex(0x111a3c), 1f to hex(0x060a1c))); k.fillRect(0f, shore + 2f, SW, SH)
        k.fs(k.rad(540f, shore, 0f, 560f, 0f to hexa(0xffa868, 0.4f), 1f to hexa(0xffa868, 0f))); k.fillRect(0f, shore + 2f, SW, 560f)
        for (i in 0 until 120) { val u = r.f(); val y = shore + 10f + u * u * 740f; val w = 20f + (y - shore) * 0.3f * r.f(); val cx = r.f() * SW; k.fs(hexa(if (r.f() < 0.5f) 0xffc8a0 else 0x060a1e, 0.05f + r.f() * 0.1f)); k.beginPath(); k.ellipse(cx, y, w, 1.6f + (y - shore) * 0.004f, 0f, 0f, 7f); k.fill() }
    }

    /** Reeds and a wooden boat with one lantern still in it, near the viewer. */
    private fun near() = cached("near", SW, 760f) { k ->
        k.translate(0f, -1580f)
        val r = Rnd(6)
        k.cap = Paint.Cap.ROUND
        for (side in 0..1) for (i in 0 until 34) {
            val x = if (side == 0) r.f() * 250f - 20f else SW - r.f() * 190f + 20f
            val h = (200f + r.f() * 330f) * (if (side == 0) 1f else 0.8f)
            val lean = (r.f() - 0.4f) * 90f * (if (side == 0) 1f else -1f)
            k.ss(hex(if (r.f() < 0.7f) 0x050818 else 0x1a1e3a)); k.lw = 4f + r.f() * 4f
            k.beginPath(); k.moveTo(x, SH + 10f); k.quadTo(x, SH - h * 0.6f, x + lean, SH - h); k.stroke()
            if (r.f() < 0.35f) { k.ss(hex(0x2a1c22)); k.lw = 15f; k.line(x + lean * 0.82f, SH - h * 0.9f, x + lean, SH - h) }
        }
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(land(), 0f, 0f, SW, SH)
        val g = glow
        val p = paper()
        for (l in lamps) {
            // the far ones hang nearly still; the near ones climb
            val span = lerp(880f, 1420f, l.z)
            val top = lerp(560f, 470f, l.z)
            val u = fmod(l.y + t * (0.003f + 0.008f * l.z), 1f)
            val y = top + span * (1f - u) * lerp(0.98f, 1f, l.z)
            if (y > shore + 60f * l.z) continue
            val x = l.x * SW + sinf(t * 0.22f + l.ph) * 26f * l.z + sinf(t * 0.13f + l.ph * 2f) * 12f
            val fl = 0.9f + 0.06f * sinf(t * 6.1f + l.ph) + 0.05f * sinf(t * 2.7f + l.ph * 3f)
            // fading in near the water and out near the clock
            val a = min(1f, u * 14f) * min(1f, (1f - u) * 7f)
            val s = 0.86f * l.z
            // its reflection, stretched and broken by the ripples
            val ry = shore + (shore - y) * 0.5f + 34f
            if (ry < SH) k.saved {
                k.op = Op.LIGHTER
                for (q in 0 until 4) { val o = q * 34f * (0.5f + l.z); k.alpha = (0.62f - q * 0.12f) * a * fl; k.draw(g, x - 62f * l.z - 16f + sinf(t * 1.7f + q * 2f + l.ph) * 8f, ry + o, 124f * l.z + 32f, 30f * l.z + 13f) }
                k.alpha = 1f
            }
            k.saved { k.op = Op.LIGHTER; k.lay(g, x, y + 30f * s, 330f * s + 14f, 0.5f * a * fl) }
            if (l.z < 0.3f) {
                k.alpha = a; k.fs(hex(0xffcf80)); k.beginPath(); k.path.roundRect(x - 60f * s, y - 80f * s, 120f * s, 160f * s, 44f * s); k.fill(); k.alpha = 1f
            } else k.saved {
                k.translate(x, y); k.rotate(sinf(t * 0.4f + l.ph) * 0.07f); k.alpha = a * min(1f, fl + 0.05f)
                k.draw(p, -110f * s, -150f * s, 220f * s, 300f * s)
            }
        }
        k.draw(near(), 0f, 1580f, SW, 760f)
    }
}

// ================= Autumn leaves =================
/** Maple leaves coming down through a golden wood, turning as they fall, onto a path already covered with them. */
internal class AutumnWoodScene : SketchScene() {
    private class Fall(val x: Float, val y: Float, val z: Float, val ph: Float, val sp: Float, val kind: Int)

    private val falls: List<Fall>
    private val cols = intArrayOf(0xd84a20, 0xf09028, 0xb42c1c, 0xf6bc3c, 0xc8641e)
    override val still = 12.3f

    init {
        val r = Rnd(59)
        falls = List(26) { i -> val z = if (i < 5) 1.25f + r.f() * 0.45f else 0.3f + r.f() * 0.6f; Fall(r.f(), (i * 0.618034f) % 1f, z, r.f() * 6.28f, 0.7f + r.f() * 0.6f, i % 5) }.sortedBy { it.z }
    }

    /** A maple leaf, 200 units across: five notched lobes, lighter toward the heart, with its veins and stalk. */
    private fun mapleLeaf(k: Sk, c: Int) {
        k.translate(100f, 108f)
        val p = SPath()
        for (i in MAPLE.indices) { val q = MAPLE[i]; if (i == 0) p.moveTo(q[0] * 96f, q[1] * 96f) else p.lineTo(q[0] * 96f, q[1] * 96f) }
        for (i in MAPLE.size - 1 downTo 0) p.lineTo(-MAPLE[i][0] * 96f, MAPLE[i][1] * 96f)
        p.close()
        k.join = Paint.Join.ROUND; k.cap = Paint.Cap.ROUND
        k.ss(tone(c, 0.7f)); k.lw = 6f; k.beginPath(); k.moveTo(0f, 36f); k.quadTo(4f, 62f, 14f, 88f); k.stroke()
        k.fs(k.rad(0f, 20f, 0f, 130f, 0f to blend(c, 0xffd878, 0.55f), 0.55f to hex(c), 1f to tone(c, 0.8f))); k.fill(p); k.ss(tone(c, 0.92f)); k.lw = 5f; k.stroke(p)
        k.saved {
            k.clip(p)
            k.ss(hexa(0xffe8b0, 0.6f))
            for (v in VEINS) { k.lw = 3.6f; k.line(0f, 36f, v[0] * 88f, v[1] * 88f); k.lw = 1.8f; for (q in 1..3) { val u = 0.3f + q * 0.17f; val vx = v[0] * 88f * u; val vy = lerp(36f, v[1] * 88f, u); for (s in intArrayOf(-1, 1)) { val a = atan2(v[1] * 88f - 36f, v[0] * 88f) + s * 0.75f; k.line(vx, vy, vx + cosf(a) * 20f, vy + sinf(a) * 20f) } } }
            k.fs(hexa(0x5a1408, 0.13f)); k.fillRect(0f, -120f, 120f, 240f)
        }
    }

    private fun leafSprite(i: Int) = cached("leaf$i", 200f, 220f, 0.9f) { mapleLeaf(it, cols[i]) }
    private fun leafSoft(i: Int) = cached("soft$i", 200f, 220f, 0.5f) { k -> k.blurred(7f) { mapleLeaf(k, cols[i]) } }

    private fun wood() = cached("wood", SW, SH, 0.75f) { k ->
        val r = Rnd(14)
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0xd9782c), 0.28f to hex(0xf2a848), 0.5f to hex(0xffe0a0), 0.62f to hex(0xf0b45c), 1f to hex(0x8a3c18))); k.fillRect(0f, 0f, SW, SH)
        k.fs(k.rad(560f, 1120f, 0f, 720f, 0f to hexa(0xfffbe0, 0.95f), 0.35f to hexa(0xffeeb0, 0.5f), 1f to hexa(0xffd880, 0f))); k.fillRect(0f, 300f, SW, 1500f)
        fun foliage(n: Int, y0: Float, y1: Float, s: Float, dark: Float, clear: Float, a: Float) {
            for (i in 0 until n) {
                val x = r.f() * (SW + 80f) - 40f
                val arch = 1f - min(1f, abs(x - 560f) / 540f)
                val y = y0 + r.f() * (y1 - y0) * (1f - clear * arch)
                val c = intArrayOf(0xd8581e, 0xf0962c, 0xb83a18, 0xf8c048, 0xe07a24)[(r.f() * 5f).toInt().coerceAtMost(4)]
                k.fs(hexa(tone(c, dark * (0.8f + r.f() * 0.4f)), a)); k.beginPath(); k.ellipse(x, y, s * (0.6f + r.f()), s * (0.35f + r.f() * 0.4f), r.f() * 3.1f, 0f, 7f); k.fill()
            }
        }
        for (d in 0..3) {
            val c = intArrayOf(0xe0a45c, 0xa86434, 0x6e381e, 0x3a1c12)[d]
            val foot = floatArrayOf(1400f, 1470f, 1590f, 1800f)[d]
            k.blurred(floatArrayOf(6f, 3f, 1.4f, 0.6f)[d]) {
                for (i in 0 until intArrayOf(16, 11, 6, 2)[d]) {
                    val n = intArrayOf(16, 11, 6, 2)[d]
                    val x = if (d == 3) (if (i == 0) 74f else 1000f) else (i + 0.2f + r.f() * 0.6f) * SW / n
                    if (d == 2 && abs(x - 560f) < 210f) continue
                    val w = floatArrayOf(18f, 34f, 66f, 170f)[d] * (0.75f + r.f() * 0.45f)
                    val p = trunk(x, -40f, foot + r.f() * 30f, w, (r.f() - 0.5f) * 80f, r)
                    k.fs(k.lin(x - w * 0.6f, 0f, x + w * 0.6f, 0f, 0f to (if (x < 560f) tone(c, 0.7f) else tone(c, 1.45f)), 1f to (if (x < 560f) tone(c, 1.45f) else tone(c, 0.7f)))); k.fill(p)
                    k.ss(hexa(c, 1f)); k.cap = Paint.Cap.ROUND
                    for (b in 0 until 5) { val by = 200f + r.f() * 700f; val s = if (r.f() < 0.5f) -1f else 1f; bough(k, x, by, x + s * w, by - 60f, x + s * w * (1.6f + r.f() * 2f), by - 160f - r.f() * 80f, w * (0.09f + r.f() * 0.14f)) }
                }
            }
            k.blurred(floatArrayOf(5f, 3f, 1.6f, 1f)[d]) { foliage(intArrayOf(420, 420, 460, 380)[d], -30f, floatArrayOf(1080f, 900f, 720f, 430f)[d], floatArrayOf(26f, 25f, 22f, 20f)[d], floatArrayOf(1.12f, 1f, 0.9f, 0.78f)[d], floatArrayOf(0.35f, 0.42f, 0.5f, 0.62f)[d], 0.72f) }
        }
        // the ground: a path running to the light, leaves lying smaller and closer with distance
        val ground = SPath().apply { moveTo(-10f, 1500f); bezTo(260f, 1448f, 420f, 1430f, 560f, 1430f); bezTo(720f, 1430f, 900f, 1452f, SW + 10f, 1496f); lineTo(SW + 10f, SH); lineTo(-10f, SH); close() }
        k.fs(k.lin(0f, 1430f, 0f, SH, 0f to hex(0xf6c468), 0.18f to hex(0xd88434), 0.55f to hex(0x984218), 1f to hex(0x4a1a0c))); k.fill(ground)
        k.saved {
            k.clip(ground)
            k.blurred(16f) { k.fs(k.lin(0f, 1430f, 0f, SH, 0f to hexa(0xfff0c0, 0.9f), 0.5f to hexa(0xf0b070, 0.42f), 1f to hexa(0xb06a3a, 0.2f))); k.beginPath(); k.moveTo(530f, 1424f); k.bezTo(470f, 1600f, 330f, 1900f, 150f, SH + 20f); k.lineTo(900f, SH + 20f); k.bezTo(790f, 1900f, 640f, 1600f, 592f, 1424f); k.fill() }
            // long shadows of the trees across it
            k.blurred(9f) { for ((x, w) in listOf(130f to 90f, 340f to 30f, 760f to 36f, 940f to 80f)) { val d = (x - 560f) * 1.5f; k.fs(k.lin(0f, 1460f, 0f, 2300f, 0f to hexa(0x5a1e0a, 0f), 0.16f to hexa(0x5a1e0a, 0.4f), 1f to hexa(0x5a1e0a, 0f))); k.beginPath(); k.moveTo(x - w * 0.4f, 1470f); k.lineTo(x + w * 0.4f, 1470f); k.lineTo(x + d + w * 1.6f, SH); k.lineTo(x + d - w * 1.6f, SH); k.fill() } }
            for (i in 0 until 900) {
                val u = i / 900f
                val y = 1445f + u * u * 930f
                val s = 0.045f + u * u * 0.3f
                k.saved {
                    k.translate(r.f() * SW, y); k.scale(s, s * (0.42f + 0.2f * r.f())); k.rotate(r.f() * 6.28f); k.translate(-100f, -108f)
                    val c = cols[(r.f() * 5f).toInt().coerceAtMost(4)]
                    if (s > 0.16f) k.draw(leafSprite((r.f() * 5f).toInt().coerceAtMost(4)), 0f, 0f, 200f, 220f)
                    else { k.fs(tone(c, 0.8f + r.f() * 0.4f)); k.beginPath(); k.ellipse(100f, 108f, 90f, 60f, 0f, 0f, 7f); k.fill() }
                }
            }
        }
        k.fs(k.lin(0f, 1900f, 0f, SH, 0f to hexa(0x2a0c06, 0f), 1f to hexa(0x2a0c06, 0.55f))); k.fillRect(0f, 1900f, SW, 440f)
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(wood(), 0f, 0f, SW, SH)
        // the sun through the branches
        k.saved {
            k.op = Op.SCREEN
            for (i in 0 until 7) {
                val a0 = 1.02f + i * 0.185f
                val w = 0.045f + 0.02f * sinf(i * 3.1f)
                val a = 0.2f + 0.1f * sinf(t * 0.23f + i * 1.7f)
                val l = 1200f
                k.fs(k.rad(560f, 1080f, 0f, l, 0f to hexa(0xfff2c0, 0f), 0.2f to hexa(0xfff2c0, a), 0.55f to hexa(0xffe0a0, a * 0.5f), 1f to hexa(0xffd080, 0f)))
                k.beginPath(); k.moveTo(560f, 1080f); k.lineTo(560f + cosf(a0 - w) * l, 1080f + sinf(a0 - w) * l); k.lineTo(560f + cosf(a0 + w) * l, 1080f + sinf(a0 + w) * l); k.fill()
            }
        }
        for (f in falls) {
            val near = f.z > 1.2f
            val y = -160f + fmod(f.y + t * 0.022f * (0.6f + f.z * 0.7f), 1f) * (SH + 320f)
            val sway = sinf(t * 0.7f * f.sp + f.ph)
            // the near, soft ones stay out at the edges
            val x = (if (near) (if (f.kind % 2 == 0) 0.02f + f.x * 0.1f else 0.88f + f.x * 0.1f) else 0.04f + f.x * 0.92f) * SW + sway * 60f * f.z
            // it tips as it swings, but never quite edge on
            val tip = 0.5f + 0.5f * abs(cosf(t * 0.9f * f.sp + f.ph))
            val s = 0.52f * f.z
            k.saved {
                k.translate(x, y); k.rotate(f.ph + sway * 0.8f + t * 0.12f * f.sp); k.scale(s, s * tip)
                k.alpha = if (near) 0.85f else 1f
                k.draw(if (near) leafSoft(f.kind) else leafSprite(f.kind), -100f, -108f, 200f, 220f)
            }
        }
    }

    private companion object {
        /** Half of a maple leaf's outline, tip to stalk. */
        val MAPLE = arrayOf(
            floatArrayOf(0f, -1f), floatArrayOf(0.07f, -0.8f), floatArrayOf(0.2f, -0.82f), floatArrayOf(0.17f, -0.62f), floatArrayOf(0.13f, -0.36f), floatArrayOf(0.34f, -0.52f), floatArrayOf(0.4f, -0.68f), floatArrayOf(0.52f, -0.62f), floatArrayOf(0.72f, -0.7f),
            floatArrayOf(0.7f, -0.5f), floatArrayOf(0.82f, -0.4f), floatArrayOf(0.64f, -0.3f), floatArrayOf(0.42f, -0.08f), floatArrayOf(0.64f, -0.1f), floatArrayOf(0.74f, -0.18f), floatArrayOf(0.82f, -0.04f), floatArrayOf(0.98f, 0.04f), floatArrayOf(0.8f, 0.14f),
            floatArrayOf(0.74f, 0.26f), floatArrayOf(0.5f, 0.24f), floatArrayOf(0.2f, 0.3f), floatArrayOf(0.26f, 0.46f), floatArrayOf(0.1f, 0.42f), floatArrayOf(0.02f, 0.4f),
        )
        val VEINS = arrayOf(floatArrayOf(0f, -0.92f), floatArrayOf(0.66f, -0.62f), floatArrayOf(-0.66f, -0.62f), floatArrayOf(0.86f, 0.04f), floatArrayOf(-0.86f, 0.04f))
    }
}
