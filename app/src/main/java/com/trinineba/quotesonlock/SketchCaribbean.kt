package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

/*
 * The Caribbean set: Papa Bois in his forest, La Diablesse on the moonlit road, the soucouyant over the village, and
 * a Divali night of deyas. Each leaves the sky quiet for the clock and the ground quiet for the quote. Figures are
 * painted once with the light worked along their edges, and only what lives (eyes, flames, cane, mist) is redrawn.
 */

// ---- shared pieces -----------------------------------------------------------------------------------------------

/** A soft round light, painted once and laid down many times (cheaper than a gradient for every little flame). */
private fun lightSprite(c: Int): Layer = Sk.layer(200f, 200f, 0.5f) { k ->
    k.fs(k.rad(100f, 100f, 0f, 100f, 0f to withA(c, 1f), 0.25f to withA(c, 0.45f), 0.6f to withA(c, 0.1f), 1f to withA(c, 0f))); k.fillRect(0f, 0f, 200f, 200f)
}

private fun Sk.light(l: Layer, x: Float, y: Float, r: Float, a: Float) {
    if (a <= 0.01f) return
    alpha = a.coerceIn(0f, 1f); draw(l, x - r, y - r, r * 2f, r * 2f); alpha = 1f
}

/** Light caught along the edge of a figure: [c] at strength [a] on the side away from ([dx], [dy]), that many units deep. */
private class Rim(val dx: Float, val dy: Float, val c: Int, val a: Float)

/** A figure painted by [body] with [rims] of light worked along its edges. */
private fun litFigure(w: Float, h: Float, px: Float, rims: List<Rim>, body: (Sk) -> Unit): Layer {
    val f = Sk.layer(w, h, px, body)
    return Sk.layer(w, h, px) { k ->
        k.draw(f, 0f, 0f)
        for (r in rims) {
            val e = Sk.layer(w, h, px) { q ->
                q.draw(f, 0f, 0f)
                q.op = Op.SRC_IN; q.fs(r.c); q.fillRect(0f, 0f, w, h)
                q.op = Op.DST_OUT; q.draw(f, r.dx, r.dy)
            }
            k.alpha = r.a; k.draw(e, 0f, 0f); k.alpha = 1f
        }
    }
}

/** Light that fades inward from the edge over [depth] units. */
private fun softRim(sd: Float, depth: Float, c: Int, a: Float): List<Rim> = List(9) { i -> val u = (i + 1) / 9f; Rim(sd * depth * u, depth * 0.45f * u, c, a / 5f) }

private fun mix(a: Int, b: Int, u: Float): Int = rgbf(lerp(((a shr 16) and 255).toFloat(), ((b shr 16) and 255).toFloat(), u), lerp(((a shr 8) and 255).toFloat(), ((b shr 8) and 255).toFloat(), u), lerp((a and 255).toFloat(), (b and 255).toFloat(), u))

private fun shade(c: Int, f: Float) = rgbf(((c shr 16) and 255) * f, ((c shr 8) and 255) * f, (c and 255) * f)

/** A limb through [p] (x, y, half-width triples), smoothly tapering. */
private fun limb(k: Sk, vararg p: Float) {
    val n = p.size / 3
    for (i in 0 until n - 1) {
        val steps = max(2, (hypot(p[i * 3 + 3] - p[i * 3], p[i * 3 + 4] - p[i * 3 + 1]) / 2.5f).toInt())
        for (j in 0..steps) { val u = j / steps.toFloat(); k.dot(lerp(p[i * 3], p[i * 3 + 3], u), lerp(p[i * 3 + 1], p[i * 3 + 4], u), lerp(p[i * 3 + 2], p[i * 3 + 5], u)) }
    }
}

private fun ridge(base: Float, amp: Float, seed: Int, f: Float): SPath {
    val r = Rnd(seed)
    val a = r.f() * 6f
    val b = r.f() * 6f
    val c = r.f() * 6f
    val p = SPath()
    p.moveTo(-40f, SH)
    var x = -40f
    while (x <= SW + 40f) { p.lineTo(x, base - amp * (0.55f * sinf(x * f + a) + 0.3f * sinf(x * f * 2.3f + b) + 0.15f * sinf(x * f * 6.1f + c))); x += 10f }
    p.lineTo(SW + 40f, SH); p.close()
    return p
}

/** A leaf: a pointed oval from ([x], [y]) along [a]. */
private fun leaf(k: Sk, x: Float, y: Float, l: Float, w: Float, a: Float) {
    val ex = x + cosf(a) * l
    val ey = y + sinf(a) * l
    val mx = (x + ex) / 2f
    val my = (y + ey) / 2f
    val nx = -sinf(a) * w
    val ny = cosf(a) * w
    k.beginPath(); k.moveTo(x, y); k.quadTo(mx + nx, my + ny, ex, ey); k.quadTo(mx - nx, my - ny, x, y); k.fill()
}

/** A leaf folded along its rib: one half in [c], the other a little lighter. */
private fun folded(k: Sk, x: Float, y: Float, l: Float, w: Float, a: Float, c: Int, lift: Float = 1.35f) {
    k.fs(c); leaf(k, x, y, l, w, a)
    val ex = x + cosf(a) * l
    val ey = y + sinf(a) * l
    k.fs(shade(c, lift)); k.beginPath(); k.moveTo(x, y); k.quadTo((x + ex) / 2f + sinf(a) * w, (y + ey) / 2f - cosf(a) * w, ex, ey); k.closePath(); k.fill()
}

/** A coconut palm in silhouette: ten long fronds arching out of the crown, their leaflets hanging, all stirring. */
private fun palm(k: Sk, x: Float, y: Float, h: Float, lean: Float, t: Float, col: Int, s: Float) {
    k.fs(col); k.ss(col); k.cap = Paint.Cap.ROUND
    val tx = x + lean + sinf(t * 0.6f + x) * 4f * s
    val ty = y - h
    for (i in 0 until 20) {
        val u = i / 20f
        val v = (i + 1) / 20f
        k.lw = (22f - 11f * u) * s
        k.line(lerp(x, tx, u) + sinf(u * PIF) * lean * 0.3f, lerp(y, ty, u), lerp(x, tx, v) + sinf(v * PIF) * lean * 0.3f, lerp(y, ty, v))
    }
    for (i in 0 until 4) k.dot(tx - 17f * s + i * 11f * s, ty + (10f + (i % 2) * 9f) * s, 10f * s)
    for (i in 0 until 10) {
        val sd = if (i % 2 == 0) -1f else 1f
        val j = i / 2
        val l = 285f * s * (1f - (i % 3) * 0.06f)
        val stir = sinf(t * 0.8f + i * 1.3f + x) * 0.03f
        val ex = tx + sd * l * PALM[j][0]
        val ey = ty + l * (PALM[j][2] + stir)
        val mx = tx + sd * l * PALM[j][0] * 0.5f
        val my = ty - l * PALM[j][1]
        k.lw = 5f * s; k.beginPath(); k.moveTo(tx, ty); k.quadTo(mx, my, ex, ey); k.stroke()
        k.lw = 3.4f * s; k.beginPath()
        for (q in 2..24) {
            val u = q / 24f
            val qx = (1 - u) * (1 - u) * tx + 2 * u * (1 - u) * mx + u * u * ex
            val qy = (1 - u) * (1 - u) * ty + 2 * u * (1 - u) * my + u * u * ey
            val dx = (1 - u) * (mx - tx) + u * (ex - mx)
            val dy = (1 - u) * (my - ty) + u * (ey - my)
            val d = max(1f, hypot(dx, dy))
            val len = 84f * s * sinf(PIF * min(1f, 0.1f + u * 0.86f))
            // below the rib they hang, above it they lift a little
            k.moveTo(qx, qy); k.quadTo(qx + dx / d * len * 0.45f, qy + dy / d * len * 0.45f + len * 0.2f, qx + dx / d * len * 0.62f, qy + dy / d * len * 0.4f + len * 0.86f)
            k.moveTo(qx, qy); k.lineTo(qx + dx / d * len * 0.7f + dy / d * len * 0.22f * sd, qy + dy / d * len * 0.7f - abs(dx) / d * len * 0.24f)
        }
        k.stroke()
    }
}

/** Reach, height of the arch and where the tip ends (down is positive), for the five fronds of each side. */
private val PALM = arrayOf(floatArrayOf(0.42f, 0.98f, -0.42f), floatArrayOf(0.8f, 0.72f, -0.12f), floatArrayOf(1f, 0.42f, 0.2f), floatArrayOf(0.86f, 0.12f, 0.52f), floatArrayOf(0.48f, -0.06f, 0.74f))

/** A fern frond arching from ([x], [y]), leaning by [lean]. */
private fun fern(k: Sk, x: Float, y: Float, h: Float, lean: Float, col: Int) {
    k.ss(col); k.cap = Paint.Cap.ROUND; k.lw = 5f
    val ex = x + lean
    val ey = y - h * 0.72f
    val mx = x + lean * 0.25f
    val my = y - h
    k.beginPath(); k.moveTo(x, y); k.quadTo(mx, my, ex, ey); k.stroke()
    for (j in 3 until 24) {
        val u = j / 24f
        val qx = (1 - u) * (1 - u) * x + 2 * u * (1 - u) * mx + u * u * ex
        val qy = (1 - u) * (1 - u) * y + 2 * u * (1 - u) * my + u * u * ey
        val d = atan2(2 * (1 - u) * (my - y) + 2 * u * (ey - my), 2 * (1 - u) * (mx - x) + 2 * u * (ex - mx))
        val l = h * 0.24f * sinf(PIF * min(1f, 0.12f + u * 0.9f)) + 6f
        folded(k, qx, qy, l, l * 0.15f, d + 1.15f, col); folded(k, qx, qy, l, l * 0.15f, d - 1.15f, col)
    }
}

/** A banana plant (or, in the forest, a balisier): broad leaves arching from a short stem. */
private fun broadLeaves(k: Sk, x: Float, y: Float, s: Float, col: Int, r: Rnd, n: Int = 7) {
    k.fs(shade(col, 0.7f)); k.beginPath(); k.moveTo(x - 9f * s, y); k.lineTo(x - 5f * s, y - 80f * s); k.lineTo(x + 5f * s, y - 80f * s); k.lineTo(x + 9f * s, y); k.fill()
    for (i in 0 until n) {
        val a = -PIF / 2f + (i - (n - 1) / 2f) * (2.5f / n) + (r.f() - 0.5f) * 0.2f
        val l = (150f + r.f() * 60f) * s
        val bx = x
        val by = y - 74f * s
        val ex = bx + cosf(a) * l
        val ey = by + sinf(a) * l * 0.8f + abs(cosf(a)) * l * 0.5f
        val mx = bx + cosf(a) * l * 0.5f
        val my = by + sinf(a) * l * 0.95f
        val w = 25f * s
        for (half in 0..1) {
            val o = if (half == 0) w else -w
            k.fs(shade(col, if ((half == 0) == (cosf(a) > 0f)) 0.75f else 1.2f + r.f() * 0.2f))
            k.beginPath(); k.moveTo(bx, by); k.quadTo(mx, my, ex, ey); k.quadTo(mx + sinf(a) * o * 1.7f, my - cosf(a) * o * 1.7f, bx, by); k.fill()
        }
    }
}

private fun mist(k: Sk, x: Float, y: Float, r: Float, c: Int, a: Float) = k.saved {
    k.translate(x, y); k.scale(1f, 0.18f); k.fs(k.rad(0f, 0f, 10f, r, 0f to withA(c, a), 1f to withA(c, 0f))); k.dot(0f, 0f, r)
}

// ---- Papa Bois ---------------------------------------------------------------------------------------------------

/**
 * Papa Bois, the old guardian of the forest: a mantle of leaves, one hoof, his cow horn in his hand, and beside him a
 * little red brocket deer, where the light comes down behind them. Balisier burns red in the undergrowth, a blue
 * emperor butterfly goes by, mist drifts and fireflies wander. A new quote lifts the light and the deer's ears.
 */
internal class PapaBoisScene : SketchScene() {
    override val still = 7f
    private val warm by lazy { lightSprite(rgb(230, 240, 150)) }

    private fun trunk(k: Sk, x: Float, w: Float, base: Float, flare: Float, c: Int, lit: Float, r: Rnd) {
        val bend = (r.f() - 0.5f) * 70f
        k.fs(k.lin(x - w / 2f, 0f, x + w / 2f, 0f, 0f to mix(c, 0xb8e6a0, lit), 0.25f to c, 0.75f to shade(c, 0.8f), 1f to mix(c, 0xb8e6a0, lit * 0.6f)))
        k.beginPath(); k.moveTo(x - w / 2f + bend, -20f)
        k.quadTo(x - w * 0.42f, base * 0.5f, x - w * 0.55f, base - flare * 1.6f); k.quadTo(x - w * 0.6f, base - flare * 0.3f, x - w / 2f - flare, base + 20f)
        k.lineTo(x + w / 2f + flare, base + 20f)
        k.quadTo(x + w * 0.6f, base - flare * 0.3f, x + w * 0.55f, base - flare * 1.6f); k.quadTo(x + w * 0.42f, base * 0.5f, x + w / 2f + bend, -20f); k.fill()
        if (w > 44f) for (i in 0 until 26) {
            // bark, and pads of moss and wild pine
            val y = 420f + r.f() * (base - 480f)
            k.ss(rgba(3, 14, 9, .22f)); k.lw = 2f + r.f() * 2f; val bx = x + (r.f() - 0.5f) * w * 0.8f; k.beginPath(); k.moveTo(bx, y); k.quadTo(bx + 5f, y + 40f, bx - 2f, y + 80f + r.f() * 60f); k.stroke()
            if (i % 9 == 0) for (j in 0 until 9) folded(k, x + (if (i % 2 == 0) -w * 0.4f else w * 0.4f), y, 34f + r.f() * 26f, 5f, -PIF / 2f + (j - 4) * 0.33f, shade(c, 0.75f), 1.5f)
        }
    }

    private fun back(k: Sk) {
        val r = Rnd(21)
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0x06140f), 0.2f to hex(0x0d2c20), 0.4f to hex(0x47855f), 0.55f to hex(0x9ac98a), 0.66f to hex(0x2c5c40), 1f to hex(0x05100b))); k.fillRect(0f, 0f, SW, SH)
        k.saved { k.op = Op.LIGHTER; glow(k, 480f, 1060f, 640f, rgb(220, 240, 150), 0.55f); glow(k, 480f, 1010f, 300f, rgb(255, 250, 200), 0.4f) }
        // the farthest trees are only shapes in the haze
        k.blurred(7f) { for (i in 0 until 13) trunk(k, i * 88f + r.f() * 40f, 16f + r.f() * 22f, 1420f, 14f, hex(0x6da679), 0.3f, r) }
        for (d in 0..1) {
            val c = if (d == 0) hex(0x3a7253) else hex(0x173f2d)
            val n = if (d == 0) 7 else 5
            for (i in 0 until n) {
                val x = (i + 0.2f + r.f() * 0.6f) * SW / n
                if (d == 1 && x > 210f && x < 830f) continue
                trunk(k, x, 40f + d * 34f + r.f() * 16f, 1452f + d * 26f, 24f + d * 24f, c, 0.35f - d * 0.12f, r)
            }
            k.fs(shade(c, 0.85f)); for (i in 0 until 46) { val x = r.f() * SW; ell(k, x, 1470f + d * 34f + r.f() * 20f, 30f + r.f() * 50f, 12f + r.f() * 26f) }
            for (i in 0 until 9) broadLeaves(k, r.f() * SW, 1478f + d * 40f, 0.55f + d * 0.3f + r.f() * 0.2f, shade(c, 0.95f), r, 6)
        }
        // light coming down in shafts
        k.saved {
            k.op = Op.LIGHTER
            k.blurred(9f) {
                for (i in 0 until 6) {
                    val x = 300f + i * 92f
                    k.fs(k.lin(0f, 230f, 0f, 1520f, 0f to rgba(220, 245, 160, 0f), 0.4f to rgba(220, 245, 160, 0.12f + (i % 2) * 0.09f), 1f to rgba(220, 245, 160, 0f)))
                    k.beginPath(); k.moveTo(x, 180f); k.lineTo(x + 34f + i * 9f, 180f); k.lineTo(x + i * 34f - 110f, 1530f); k.lineTo(x - 210f + i * 14f, 1530f); k.fill()
                }
            }
        }
        // the canopy closing overhead
        for (i in 0 until 620) {
            val x = r.f() * SW
            val u = r.f()
            val side = abs(x - 500f) / 580f
            val y = u * (150f + side * side * 760f)
            folded(k, x, y, 52f + r.f() * 60f, 13f + r.f() * 12f, 0.6f + r.f() * 2f, rgbf(5f + u * 20f, 22f + u * 44f, 17f + u * 24f))
        }
        silkCotton(k, r)
        // lianas, with a leaf here and there
        k.cap = Paint.Cap.ROUND
        for (i in 0 until 8) {
            val x = 40f + i * 145f + r.f() * 50f
            val dip = 380f + r.f() * 330f
            k.ss(hex(0x0b1f15)); k.lw = 4f + r.f() * 5f; k.beginPath(); k.moveTo(x, 0f); k.quadTo(x + 60f, dip, x + 140f + r.f() * 50f, 80f); k.stroke()
            for (j in 1 until 7) { val u = j / 7f; folded(k, x + 130f * u, dip * 2f * u * (1 - u), 24f, 8f, PIF / 2f + (r.f() - 0.5f), hex(0x123a26)) }
        }
        // the mossy rise they stand on
        k.fs(k.lin(0f, 1470f, 0f, 1900f, 0f to hex(0x4c8148), 0.14f to hex(0x24502f), 0.5f to hex(0x102a1a), 1f to hex(0x06110b)))
        k.beginPath(); k.moveTo(-20f, 1600f); k.quadTo(300f, 1480f, 520f, 1494f); k.quadTo(820f, 1500f, 1100f, 1590f); k.lineTo(1100f, SH); k.lineTo(-20f, SH); k.fill()
        for (i in 0 until 1500) {
            val x = r.f() * SW
            val u = r.f() * r.f()
            val y = 1500f + abs(x - 520f) * 0.16f + u * 330f
            val a = (1f - u) * 0.5f
            k.ss(rgbaf(90f + r.f() * 90f, 140f + r.f() * 70f, 70f, a * (0.3f + r.f() * 0.7f))); k.lw = 2f; k.beginPath(); k.moveTo(x, y); k.quadTo(x + 2f, y - 10f, x + (r.f() - 0.5f) * 16f, y - 12f - r.f() * 18f); k.stroke()
        }
    }

    /** The great silk-cotton tree, with its walls of root. */
    private fun silkCotton(k: Sk, r: Rnd) {
        k.fs(k.lin(830f, 0f, 1080f, 0f, 0f to hex(0x6f9c62), 0.05f to hex(0x2f5a3c), 0.3f to hex(0x17362a), 1f to hex(0x0a1a13)))
        k.beginPath(); k.moveTo(862f, -20f); k.quadTo(880f, 640f, 866f, 1080f); k.bezTo(856f, 1330f, 800f, 1480f, 700f, 1594f); k.lineTo(1120f, 1640f); k.lineTo(1120f, -20f); k.fill()
        for (i in 0 until 60) { val x = 875f + r.f() * 210f; val y = r.f() * 1200f; k.ss(rgba(2, 10, 7, .28f)); k.lw = 3f; k.beginPath(); k.moveTo(x, y); k.quadTo(x + 6f, y + 60f, x - 3f, y + 130f); k.stroke() }
        val fin = arrayOf(floatArrayOf(1040f, 900f, 1130f), floatArrayOf(985f, 960f, 990f), floatArrayOf(930f, 1010f, 850f), floatArrayOf(880f, 1060f, 700f))
        for ((i, f) in fin.withIndex()) {
            // each root is a thin wall that peels away from the trunk and runs down into the ground, lit on its left edge
            val edge = SPath(); edge.moveTo(f[0], f[1]); edge.bezTo(f[0] - 26f, 1300f, f[0] - 80f, 1470f, f[2], 1592f)
            val wall = SPath(); wall.moveTo(f[0], f[1]); wall.bezTo(f[0] - 26f, 1300f, f[0] - 80f, 1470f, f[2], 1592f); wall.lineTo(1130f, 1640f); wall.lineTo(1130f, f[1] + 60f); wall.close()
            k.fs(k.lin(0f, f[1], 0f, 1600f, 0f to rgba(22, 52, 38, 0f), 0.5f to withA(shade(0x244d36, 1f - i * 0.1f), 0.9f), 1f to shade(0x1c3e2d, 1f - i * 0.12f))); k.fill(wall)
            k.ss(k.lin(0f, f[1], 0f, 1600f, 0f to rgba(150, 200, 120, 0f), 0.45f to rgba(150, 200, 120, .55f), 1f to rgba(150, 200, 120, .4f))); k.lw = 5f - i * 0.4f; k.cap = Paint.Cap.ROUND; k.stroke(edge)
            for (q in 0 until 3) { k.ss(rgba(2, 10, 7, .2f)); k.lw = 4f; k.beginPath(); k.moveTo(f[0] + 12f + q * 12f, f[1] + 130f + q * 60f); k.bezTo(f[0] - 2f + q * 12f, 1340f, f[0] - 40f + q * 22f, 1480f, f[2] + 70f + q * 44f, 1590f); k.stroke() }
        }
    }

    // ---- the old man ----

    private val man: Layer get() = cached("man", 560f, 780f) { k ->
        val gold = rgb(236, 250, 170)
        k.draw(litFigure(560f, 780f, min(1f, px), softRim(1f, 26f, rgb(170, 215, 120), 0.3f) + softRim(-1f, 26f, rgb(170, 215, 120), 0.24f) + listOf(Rim(2.6f, 2f, gold, 0.75f), Rim(-2.6f, 2f, gold, 0.6f))) { paintMan(it) }, 0f, 0f)
    }

    private fun mantle(k: Sk, r: Rnd, y0: Float, rows: Int, w0: Float, w1: Float, gap: Float, dark: Boolean) {
        for (row in rows - 1 downTo 0) {
            val u = row / max(1f, rows - 1f)
            val hw = lerp(w0, w1, u)
            val n = (hw / 9f).toInt()
            for (i in 0..n) {
                val s = i / n.toFloat() * 2f - 1f
                if (gap > 0f && abs(s) < gap) continue
                val g = r.f()
                val c = if (dark) rgbf(16f + g * 18f, 40f + g * 34f, 22f + g * 12f) else rgbf(34f + g * 58f, 74f + g * 62f, 28f + g * 26f)
                folded(k, 280f + s * hw, y0 + row * 40f + s * s * 26f, 64f + g * 26f, 14f + g * 5f, PIF / 2f - s * 0.42f + (g - 0.5f) * 0.3f, c)
            }
        }
    }

    private fun paintMan(k: Sk) {
        val r = Rnd(9)
        val skin = k.lin(160f, 0f, 400f, 0f, 0f to hex(0x7a5636), 0.4f to hex(0x54391f), 0.75f to hex(0x3b2716), 1f to hex(0x55391f))
        k.fs(hex(0x0d2415)); k.beginPath(); k.moveTo(222f, 240f); k.quadTo(140f, 270f, 106f, 600f); k.quadTo(280f, 650f, 454f, 600f); k.quadTo(420f, 270f, 338f, 240f); k.fill()
        mantle(k, r, 210f, 10, 118f, 178f, 0f, true)
        // a man's leg, and a goat's
        k.fs(skin); limb(k, 238f, 520f, 40f, 226f, 620f, 30f, 226f, 650f, 28f, 222f, 740f, 17f)
        k.beginPath(); k.moveTo(206f, 732f); k.quadTo(200f, 752f, 172f, 760f); k.quadTo(168f, 770f, 180f, 770f); k.lineTo(242f, 770f); k.quadTo(246f, 750f, 238f, 730f); k.fill()
        k.ss(rgba(20, 12, 6, .5f)); k.lw = 2f; for (i in 0 until 4) k.line(178f + i * 8f, 762f, 179f + i * 8f, 769f)
        k.fs(hex(0x33241a)); limb(k, 326f, 520f, 44f, 346f, 610f, 34f, 322f, 676f, 16f, 336f, 736f, 13f)
        for (i in 0 until 190) { val u = r.f(); val y = 520f + u * 205f; val cx = if (u < 0.45f) lerp(326f, 346f, u / 0.45f) else if (u < 0.76f) lerp(346f, 322f, (u - 0.45f) / 0.31f) else lerp(322f, 336f, (u - 0.76f) / 0.24f); val hw = if (u < 0.45f) lerp(44f, 34f, u / 0.45f) else if (u < 0.76f) lerp(34f, 17f, (u - 0.45f) / 0.31f) else 14f
            k.ss(rgbf(48f + r.f() * 60f, 34f + r.f() * 42f, 20f + r.f() * 24f)); k.lw = 3f; k.cap = Paint.Cap.ROUND; val x = cx + (r.f() * 2f - 1f) * hw; k.beginPath(); k.moveTo(x, y); k.quadTo(x + 1f, y + 14f, x + (r.f() - 0.5f) * 14f, y + 26f); k.stroke() }
        k.fs(hex(0x15100c)); k.beginPath(); k.moveTo(322f, 738f); k.lineTo(351f, 738f); k.quadTo(364f, 756f, 366f, 770f); k.lineTo(342f, 770f); k.lineTo(338f, 752f); k.lineTo(333f, 770f); k.lineTo(309f, 770f); k.quadTo(312f, 754f, 322f, 738f); k.fill()
        k.fs(rgba(210, 190, 140, .35f)); k.beginPath(); k.moveTo(322f, 740f); k.quadTo(314f, 756f, 313f, 766f); k.lineTo(320f, 766f); k.quadTo(322f, 752f, 328f, 742f); k.fill()
        // chest and belly
        k.fs(skin); k.beginPath(); k.moveTo(180f, 250f); k.quadTo(214f, 206f, 280f, 206f); k.quadTo(346f, 206f, 380f, 250f); k.quadTo(372f, 380f, 364f, 520f); k.lineTo(198f, 520f); k.quadTo(188f, 380f, 180f, 250f); k.fill()
        k.ss(rgba(18, 10, 5, .35f)); k.lw = 5f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(206f, 318f); k.quadTo(240f, 344f, 274f, 322f); k.moveTo(354f, 318f); k.quadTo(320f, 344f, 288f, 322f); k.moveTo(281f, 330f); k.lineTo(281f, 450f); k.stroke()
        // the staff, a gnarled branch still putting out leaves
        k.ss(k.lin(424f, 0f, 446f, 0f, 0f to hex(0x9a7a4c), 0.4f to hex(0x5a4326), 1f to hex(0x2c1f12))); k.lw = 17f; k.beginPath(); k.moveTo(446f, 768f); k.bezTo(424f, 560f, 450f, 380f, 434f, 180f); k.bezTo(430f, 110f, 470f, 70f, 440f, 44f); k.quadTo(412f, 26f, 402f, 58f); k.stroke()
        k.ss(rgba(20, 12, 6, .45f)); k.lw = 3f; for (i in 0 until 9) { val y = 120f + i * 70f; k.beginPath(); k.moveTo(432f, y); k.quadTo(440f, y + 14f, 436f, y + 34f); k.stroke() }
        for (i in 0 until 6) folded(k, 436f + (i % 2) * 8f, 74f + i * 17f, 34f, 9f, if (i % 2 == 0) -0.5f else PIF + 0.6f, rgbf(70f + i * 8f, 118f + i * 6f, 48f))
        // leaves about his waist
        for (row in 2 downTo 0) for (i in 0..15) { val g = r.f(); val s = i / 15f * 2f - 1f; folded(k, 281f + s * (92f + row * 7f), 480f + row * 34f, 66f + g * 24f, 15f, PIF / 2f - s * 0.24f + (g - 0.5f) * 0.3f, rgbf(30f + g * 62f, 66f + g * 64f, 26f + g * 22f)) }
        // arm on the staff
        k.fs(skin); limb(k, 366f, 262f, 34f, 404f, 372f, 26f, 408f, 380f, 25f, 432f, 318f, 17f)
        k.fs(hex(0x5c3f25)); k.oval(437f, 306f, 21f, 19f); k.ss(rgba(20, 11, 5, .7f)); k.lw = 3f; for (i in 0 until 4) k.line(426f, 296f + i * 7f, 448f, 293f + i * 7.5f)
        // arm across, with the horn he warns the animals with
        k.fs(skin); limb(k, 194f, 262f, 34f, 158f, 372f, 27f, 162f, 386f, 26f, 234f, 414f, 17f)
        k.fs(k.lin(210f, 400f, 372f, 340f, 0f to hex(0xf6ecc9), 0.55f to hex(0xcdb27c), 1f to hex(0x4d3a22))); k.beginPath(); k.moveTo(206f, 386f); k.bezTo(262f, 372f, 318f, 384f, 372f, 332f); k.quadTo(380f, 332f, 376f, 342f); k.bezTo(340f, 408f, 276f, 432f, 214f, 438f); k.quadTo(196f, 412f, 206f, 386f); k.fill()
        k.fs(hex(0x3a2a18)); ell(k, 209f, 412f, 9f, 26f, 0.1f)
        k.ss(rgba(80, 56, 28, .5f)); k.lw = 3f; for (i in 0 until 3) { k.beginPath(); k.moveTo(232f + i * 9f, 384f - i); k.quadTo(240f + i * 9f, 408f, 238f + i * 9f, 434f - i * 2f); k.stroke() }
        k.ss(hex(0x7a2c22)); k.lw = 4f; k.beginPath(); k.moveTo(246f, 382f); k.quadTo(230f, 300f, 250f, 214f); k.moveTo(352f, 356f); k.quadTo(362f, 290f, 318f, 214f); k.stroke()
        k.fs(hex(0x6b4a2c)); k.oval(254f, 416f, 22f, 19f); k.ss(rgba(20, 11, 5, .7f)); k.lw = 3f; for (i in 0 until 4) { k.beginPath(); k.moveTo(244f + i * 9f, 401f); k.quadTo(250f + i * 9f, 410f, 247f + i * 9f, 424f); k.stroke() }
        // the mantle over his shoulders
        mantle(k, r, 206f, 3, 96f, 136f, 0.42f, false)
        head(k, r, skin)
    }

    private fun head(k: Sk, r: Rnd, skin: android.graphics.Shader) {
        for (i in 0 until 44) { val a = PIF * (0.98f + r.f() * 1.04f); val g = r.f(); folded(k, 280f + cosf(a) * 34f, 124f + sinf(a) * 40f, 46f + g * 34f, 12f, a + (r.f() - 0.5f) * 0.9f, rgbf(26f + g * 40f, 62f + g * 50f, 26f + g * 18f)) }
        // horns, ridged
        for (sd in intArrayOf(-1, 1)) {
            k.fs(k.lin(280f + sd * 30f, 90f, 280f + sd * 92f, 20f, 0f to hex(0x6d5534), 0.6f to hex(0xd9c594), 1f to hex(0xf7efd2)))
            k.beginPath(); k.moveTo(280f + sd * 20f, 92f); k.bezTo(280f + sd * 50f, 84f, 280f + sd * 84f, 64f, 280f + sd * 74f, 8f); k.bezTo(280f + sd * 104f, 60f, 280f + sd * 86f, 106f, 280f + sd * 42f, 112f); k.fill()
            k.ss(rgba(70, 48, 24, .5f)); k.lw = 2.5f; for (j in 0 until 5) { val u = j / 5f; val hx = 280f + sd * lerp(36f, 82f, u); val hy = lerp(100f, 44f, u); k.line(hx - sd * 4f, hy - 9f, hx + sd * 9f, hy + 5f) }
        }
        k.fs(skin); k.beginPath(); k.moveTo(232f, 120f); k.quadTo(236f, 74f, 280f, 72f); k.quadTo(324f, 74f, 328f, 120f); k.quadTo(326f, 170f, 306f, 192f); k.lineTo(254f, 192f); k.quadTo(234f, 170f, 232f, 120f); k.fill()
        k.fs(hex(0x5a3d23)); leaf(k, 236f, 140f, 34f, 9f, PIF + 0.5f); leaf(k, 324f, 140f, 34f, 9f, -0.5f)
        // the planes of an old face: brow, sockets, cheeks, a broad nose
        k.blurred(3f) {
            k.fs(rgba(16, 8, 4, .6f)); k.oval(259f, 134f, 16f, 12f); k.oval(301f, 134f, 16f, 12f)
            k.fs(rgba(190, 140, 88, .4f)); k.oval(280f, 98f, 26f, 11f); k.oval(252f, 158f, 11f, 8f); k.oval(308f, 158f, 11f, 8f); k.beginPath(); k.moveTo(275f, 118f); k.lineTo(285f, 118f); k.lineTo(290f, 158f); k.lineTo(270f, 158f); k.fill()
        }
        k.fs(hex(0x4a3018)); k.beginPath(); k.moveTo(264f, 166f); k.quadTo(262f, 152f, 272f, 152f); k.quadTo(280f, 158f, 288f, 152f); k.quadTo(298f, 152f, 296f, 166f); k.quadTo(280f, 174f, 264f, 166f); k.fill()
        k.ss(rgba(16, 8, 4, .5f)); k.lw = 2f; k.beginPath(); k.moveTo(256f, 100f); k.quadTo(280f, 94f, 304f, 100f); k.moveTo(260f, 90f); k.quadTo(280f, 85f, 300f, 90f); k.moveTo(240f, 148f); k.quadTo(250f, 153f, 262f, 147f); k.moveTo(320f, 148f); k.quadTo(310f, 153f, 298f, 147f); k.stroke()
        // beard: long leaves, moss-green to silver
        for (i in 0 until 190) {
            val u = i / 190f
            val row = 1f - u
            val hw = 52f * (1f - row * row * 0.82f)
            val s = r.f() * 2f - 1f
            val g = r.f()
            val c = if (i % 3 == 0) rgbf(150f + g * 60f, 172f + g * 50f, 124f + g * 40f) else rgbf(52f + g * 56f, 96f + g * 56f, 42f + g * 26f)
            folded(k, 280f + s * hw, 176f + row * 150f + abs(s) * -22f, 40f + g * 30f, 7f + g * 3f, PIF / 2f - s * 0.3f, c, 1.2f)
        }
        for (sd in intArrayOf(-1, 1)) for (i in 0 until 7) { val g = r.f(); folded(k, 280f + sd * 3f, 172f + i * 2.4f, 54f - i * 4f, 8f, if (sd > 0) 0.24f + i * 0.17f else PIF - 0.24f - i * 0.17f, rgbf(166f + g * 40f, 186f + g * 34f, 142f), 1.15f) }
        for (sd in intArrayOf(-1, 1)) for (i in 0 until 7) { val g = r.f(); folded(k, 280f + sd * (9f + i * 5f), 119f - i * 0.6f + abs(i - 3) * 1.4f, 20f, 5f, if (sd > 0) -0.35f + i * 0.1f else PIF + 0.35f - i * 0.1f, rgbf(160f + g * 40f, 180f + g * 34f, 136f), 1.15f) }
        for (i in 0 until 12) { val s = i / 11f * 2f - 1f; val g = r.f(); folded(k, 280f + s * 44f, 84f + s * s * 26f, 34f + g * 12f, 10f, -PIF / 2f + s * 1.1f, rgbf(48f + g * 50f, 94f + g * 50f, 38f)) }
    }

    /** His eyes, alive over the painted face. */
    private fun eyes(k: Sk, t: Float, bright: Float) {
        val open = if (fmod(t, 5.3f) < 0.15f) 0.12f else 1f
        val look = sinf(t * 0.23f) * 2.4f
        for (x in floatArrayOf(259f, 301f)) {
            k.fs(hex(0x1a1008)); k.oval(x, 134f, 10f, 6.4f * open)
            k.fs(hex(0xe8dcc0)); k.oval(x, 134.5f, 8.4f, 4.8f * open)
            k.fs(hex(0x9c6a1c)); k.oval(x + look, 134f, 4.8f, 4.8f * open); k.fs(hex(0x1a0e06)); k.oval(x + look, 134f, 2.4f, 2.5f * open)
            k.fs(hex(0xffffff)); k.dot(x + look - 1.6f, 132.4f, 1.4f * open)
            k.ss(hex(0x24150a)); k.lw = 2.6f; k.beginPath(); k.moveTo(x - 11f, 134f); k.quadTo(x, 126f, x + 11f, 134f); k.stroke()
        }
        if (bright > 0f) k.saved { k.op = Op.LIGHTER; k.light(warm, 259f, 134f, 30f, bright * 0.6f); k.light(warm, 301f, 134f, 30f, bright * 0.6f) }
    }

    // ---- the brocket deer: small, red, short straight spikes, back higher than the shoulder ----

    private val deer: Layer get() = cached("deer", 420f, 460f) { k ->
        val gold = rgb(255, 238, 170)
        k.draw(litFigure(420f, 460f, min(1f, px), softRim(1f, 18f, rgb(240, 170, 100), 0.3f) + softRim(-1f, 16f, rgb(240, 170, 100), 0.22f) + listOf(Rim(2.4f, 2.2f, gold, 0.8f), Rim(-2.4f, 2.2f, gold, 0.55f))) { paintDeer(it) }, 0f, 0f)
    }

    private fun paintDeer(k: Sk) {
        val r = Rnd(4)
        val far = hex(0x3b1f12)
        k.fs(far); limb(k, 176f, 270f, 17f, 180f, 336f, 9f, 176f, 440f, 6f); limb(k, 312f, 250f, 26f, 338f, 342f, 9f, 324f, 440f, 6f)
        val coat = k.lin(0f, 150f, 0f, 320f, 0f to hex(0xa9532a), 0.45f to hex(0x86401f), 0.8f to hex(0x5a2a15), 1f to hex(0x9a6a44))
        k.fs(coat)
        // body, haunch and neck
        k.beginPath(); k.moveTo(122f, 226f); k.bezTo(130f, 190f, 168f, 180f, 200f, 184f); k.bezTo(250f, 178f, 300f, 158f, 340f, 190f); k.bezTo(372f, 216f, 362f, 268f, 340f, 294f); k.bezTo(300f, 300f, 240f, 312f, 190f, 306f); k.bezTo(150f, 304f, 120f, 280f, 122f, 226f); k.fill()
        limb(k, 158f, 232f, 40f, 132f, 176f, 27f, 122f, 118f, 20f)
        k.fs(k.lin(0f, 260f, 0f, 440f, 0f to hex(0x80401f), 0.4f to hex(0x6a321a), 1f to hex(0x2b1610)))
        // near legs, one lifted
        limb(k, 148f, 272f, 20f, 132f, 338f, 10f, 156f, 392f, 6.4f)
        limb(k, 336f, 240f, 34f, 334f, 292f, 20f, 354f, 350f, 9f, 342f, 440f, 6.6f)
        k.fs(hex(0x150d0a)); k.beginPath(); k.moveTo(149f, 390f); k.lineTo(163f, 388f); k.lineTo(172f, 404f); k.lineTo(156f, 408f); k.fill()
        for (x in floatArrayOf(176f, 324f, 342f)) { k.beginPath(); k.moveTo(x - 7f, 438f); k.lineTo(x + 7f, 438f); k.lineTo(x + 7f, 454f); k.lineTo(x - 13f, 454f); k.fill() }
        // head
        k.fs(coat); k.beginPath(); k.moveTo(140f, 118f); k.quadTo(140f, 84f, 110f, 82f); k.quadTo(86f, 88f, 70f, 106f); k.quadTo(44f, 118f, 36f, 130f); k.quadTo(34f, 144f, 48f, 146f); k.quadTo(84f, 150f, 108f, 146f); k.quadTo(136f, 142f, 140f, 118f); k.fill()
        k.fs(hex(0xc48a5c)); ell(k, 54f, 140f, 18f, 6f, -0.1f); leaf(k, 118f, 176f, 74f, 12f, 1.3f)
        k.fs(hex(0x130c08)); k.oval(39f, 129f, 7f, 6f); k.ss(hex(0x2a160c)); k.lw = 2f; k.beginPath(); k.moveTo(42f, 139f); k.quadTo(56f, 143f, 70f, 138f); k.stroke()
        k.fs(hex(0xd8a878)); k.oval(92f, 111f, 11f, 8f); k.fs(hex(0x120a06)); k.oval(92f, 112f, 8f, 7f); k.fs(hex(0xffffff)); k.dot(89.5f, 109f, 2f)
        // its short straight spikes
        k.fs(hex(0xd9c59a)); k.beginPath(); k.moveTo(100f, 86f); k.lineTo(92f, 40f); k.lineTo(109f, 84f); k.fill(); k.beginPath(); k.moveTo(112f, 86f); k.lineTo(114f, 38f); k.lineTo(121f, 88f); k.fill()
        // coat: fine strokes along the body
        for (i in 0 until 260) { val x = 130f + r.f() * 215f; val y = 192f + r.f() * 95f; k.ss(if (i % 2 == 0) rgba(230, 140, 84, .16f) else rgba(40, 16, 8, .18f)); k.lw = 1.8f; k.line(x, y, x + 9f, y + 3f) }
        k.fs(hex(0xefe0c4)); leaf(k, 352f, 214f, 46f, 13f, 1.35f); k.fs(hex(0x7a3a1c)); leaf(k, 350f, 210f, 40f, 11f, 1.15f)
    }

    private fun ears(k: Sk, t: Float, alert: Float) {
        val f = sinf(t * 1.7f) * max(0f, sinf(t * 0.6f)) * 0.3f - alert * 0.4f
        for ((i, x) in floatArrayOf(108f, 128f).withIndex()) k.saved { k.translate(x, 92f + i * 6f); k.rotate(if (i == 0) -f * 0.6f else f); k.fs(hex(0x8f4523)); leaf(k, 0f, 0f, 58f, 17f, if (i == 0) -2.2f else -0.55f); k.fs(hex(0xe0b48c)); leaf(k, 0f, -2f, 44f, 8f, if (i == 0) -2.2f else -0.55f) }
    }

    /** A balisier: red bracts zigzagging up a stem, among its broad leaves. */
    private fun balisier(k: Sk, x: Float, y: Float, s: Float, r: Rnd) {
        broadLeaves(k, x, y, 1.5f * s, hex(0x1c4a2e), r, 6)
        k.ss(hex(0x4a1a14)); k.lw = 7f * s; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(x, y - 60f * s); k.quadTo(x + 6f * s, y - 200f * s, x + 10f * s, y - 300f * s); k.stroke()
        for (i in 0 until 7) {
            val u = i / 7f
            val bx = x + (4f + 7f * u) * s
            val by = y - (150f + 150f * u) * s
            val sd = if (i % 2 == 0) 1f else -1f
            val l = (74f - 42f * u) * s
            val a = if (sd > 0f) -0.55f else PIF + 0.55f
            folded(k, bx, by, l, 15f * s * (1f - u * 0.4f), a, hex(0xb0241c), 1.35f)
            k.fs(hex(0xf2b33c)); leaf(k, bx + cosf(a) * l * 0.5f, by + sinf(a) * l * 0.5f - 3f * s, l * 0.5f, 3.4f * s, a)
        }
    }

    private fun front(k: Sk) {
        val r = Rnd(5)
        k.fs(k.lin(0f, 1700f, 0f, SH, 0f to rgba(4, 14, 9, 0f), 0.4f to rgba(4, 14, 9, .75f), 1f to hex(0x030a06))); k.fillRect(0f, 1700f, SW, SH - 1700f)
        for (i in 0 until 10) { val left = i % 2 == 0; val x = if (left) r.f() * 180f - 60f else SW - r.f() * 180f + 60f; fern(k, x, 1960f - r.f() * 260f, 240f + r.f() * 160f, (if (left) 1f else -1f) * (110f + r.f() * 130f), hex(0x143a24)) }
        balisier(k, 70f, 1800f, 1.1f, r); balisier(k, 1010f, 1790f, 1.15f, r); balisier(k, 190f, 1880f, 0.85f, r)
        for (i in 0 until 12) { val left = i % 2 == 0; val x = if (left) r.f() * 260f - 60f else SW - r.f() * 260f + 60f; fern(k, x, SH - 30f - r.f() * 260f, 270f + r.f() * 220f, (if (left) 1f else -1f) * (120f + r.f() * 170f), hex(0x0a2115)) }
        for (i in 0 until 9) fern(k, 60f + i * 120f, SH + 40f, 220f + r.f() * 120f, (r.f() - 0.5f) * 320f, hex(0x05110b))
    }

    /** A blue emperor going by, its wings opening and closing. */
    private fun emperor(k: Sk, t: Float) {
        val p = fmod(t * 0.05f + 0.25f, 1f)
        val x = lerp(-120f, 1200f, p)
        val y = 760f + 150f * sinf(p * 7f) + 24f * sinf(t * 2.1f)
        val open = 0.25f + 0.75f * abs(sinf(t * 3.4f))
        k.saved {
            k.translate(x, y); k.rotate(0.35f + 0.2f * sinf(t * 2.1f)); k.scale(1.15f)
            for (sd in intArrayOf(-1, 1)) k.saved {
                k.scale(sd * open, 1f)
                k.fs(hex(0x0a1430)); k.beginPath(); k.moveTo(0f, -4f); k.bezTo(20f, -50f, 62f, -52f, 64f, -26f); k.bezTo(62f, -4f, 34f, 6f, 0f, 4f); k.fill(); k.beginPath(); k.moveTo(0f, 0f); k.bezTo(30f, 6f, 50f, 22f, 40f, 40f); k.bezTo(24f, 50f, 6f, 26f, 0f, 8f); k.fill()
                k.fs(k.lin(0f, -40f, 50f, 30f, 0f to hex(0x9fe4ff), 0.5f to hex(0x2f8cff), 1f to hex(0x1a4fd0))); k.beginPath(); k.moveTo(2f, -5f); k.bezTo(20f, -40f, 50f, -42f, 53f, -25f); k.bezTo(50f, -8f, 30f, 1f, 2f, 2f); k.fill(); k.beginPath(); k.moveTo(2f, 4f); k.bezTo(26f, 9f, 42f, 21f, 34f, 34f); k.bezTo(22f, 40f, 8f, 22f, 2f, 9f); k.fill()
            }
            k.fs(hex(0x0a0c14)); k.oval(0f, 2f, 3.4f, 17f)
        }
    }

    override fun draw(k: Sk, t: Float) {
        val w = if (waking >= 0f) sinf(PIF * (waking / QuoteWake.SECONDS).coerceIn(0f, 1f)) else 0f
        k.draw(cached("back", SW, SH) { back(it) }, 0f, 0f)
        k.saved { k.op = Op.LIGHTER; k.light(warm, 480f, 1020f, 560f, 0.1f + 0.05f * sinf(t * 0.5f) + 0.3f * w) }
        for (i in 0 until 5) mist(k, fmod(t * (9f + i * 3f) + i * 340f, 1900f) - 420f, 1360f + (i % 3) * 56f, 430f, rgb(220, 244, 200), 0.26f)
        emperor(k, t)
        k.fs(rgba(4, 16, 9, .45f)); ell(k, 420f, 1524f, 170f, 15f); ell(k, 760f, 1522f, 130f, 12f)
        k.saved { k.translate(572f, 1108f); k.scale(0.92f); k.draw(deer, 0f, 0f); ears(k, t, w) }
        k.saved {
            // he breathes: the painting rises and falls by a hair
            k.translate(150f, 1528f); k.scale(0.98f, 0.98f * (1f + 0.004f * sinf(t * 1.1f))); k.translate(0f, -772f)
            k.draw(man, 0f, 0f); eyes(k, t, w)
        }
        mist(k, 300f + 60f * sinf(t * 0.1f), 1550f, 520f, rgb(200, 235, 180), 0.2f)
        for (i in 0 until 9) {
            val p = fmod(t * 0.045f + i * 0.137f, 1f)
            val x = 120f + i * 105f + sinf(t * 0.7f + i * 2f) * 50f
            k.alpha = sinf(p * PIF) * 0.85f; folded(k, x, 480f + p * 1150f, 26f, 8f, t * 0.8f + i, rgb(130, 165, 78)); k.alpha = 1f
        }
        k.draw(cached("front", SW, SH) { front(it) }, 0f, 0f)
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 24) {
                val x = 540f + 520f * sinf(t * 0.07f + i * 2.4f)
                val y = 1330f + (i * 37 % 620) + 60f * sinf(t * 0.23f + i * 1.3f)
                val a = max(w * 0.8f, max(0f, sinf(t * 1.3f + i * 1.9f)))
                k.light(warm, x, y, 34f, a * 0.7f); k.fs(rgba(245, 250, 190, a)); k.dot(x, y, 3.2f)
            }
        }
        vignette(k, 0.35f)
    }
}

// ---- La Diablesse ------------------------------------------------------------------------------------------------

/**
 * La Diablesse on a country road under a full moon: an old-time dress with a madras foulard, a wide hat that hides her
 * face, and the hem just lifted on a hoof. Behind her the prints go shoe, hoof, shoe, hoof. Cane in arrow whispers on
 * both sides. A new quote sends a gust through the cane and the moon brightens.
 */
internal class DiablesseScene : SketchScene() {
    override val still = 11f
    private val fly by lazy { lightSprite(rgb(190, 240, 160)) }
    private val moonlight by lazy { lightSprite(rgb(255, 246, 215)) }
    private val hz = 1360f

    private fun back(k: Sk) {
        val r = Rnd(31)
        k.fs(k.lin(0f, 0f, 0f, hz, 0f to hex(0x060a1c), 0.4f to hex(0x12204a), 0.75f to hex(0x32508a), 1f to hex(0x88a4c8))); k.fillRect(0f, 0f, SW, hz + 10f)
        for (i in 0 until 230) { val y = r.f() * 1000f; val b = r.f(); k.fs(rgba(225, 235, 255, (1f - y / 1000f) * (0.2f + b * 0.7f))); k.dot(r.f() * SW, y, 0.6f + b * b * 2f) }
        k.saved { k.op = Op.LIGHTER; glow(k, 540f, 890f, 780f, rgb(150, 180, 230), 0.42f); glow(k, 540f, 890f, 380f, rgb(255, 244, 210), 0.5f) }
        // the moon, its seas soft-edged
        k.fs(k.rad(500f, 850f, 20f, 250f, 0f to hex(0xfffdf0), 0.7f to hex(0xf8eecb), 1f to hex(0xe0cf9c))); k.dot(540f, 890f, 212f)
        k.saved {
            k.beginPath(); k.arc(540f, 890f, 212f, 0f, 2f * PIF); k.clip()
            k.blurred(12f) {
                k.fs(rgba(150, 134, 104, .34f)); for (m in arrayOf(floatArrayOf(455f, 815f, 62f, 50f), floatArrayOf(520f, 772f, 60f, 34f), floatArrayOf(600f, 800f, 46f, 40f), floatArrayOf(640f, 868f, 50f, 44f), floatArrayOf(424f, 900f, 46f, 64f), floatArrayOf(480f, 960f, 40f, 30f))) ell(k, m[0], m[1], m[2], m[3], 0.3f)
                k.fs(rgba(255, 255, 248, .4f)); k.dot(570f, 1010f, 16f); k.dot(470f, 880f, 9f); k.dot(610f, 940f, 9f)
            }
        }
        k.fs(hex(0x4a6592)); k.fill(ridge(1262f, 74f, 4, 0.005f)); k.fs(hex(0x263a62)); k.fill(ridge(1318f, 48f, 9, 0.008f))
        mist(k, 540f, 1330f, 760f, rgb(190, 210, 240), 0.5f)
        // the road, pale with moonlight, running back to the hills
        k.fs(k.lin(0f, hz - 20f, 0f, SH, 0f to hex(0x46608f), 0.09f to hex(0x22335c), 0.3f to hex(0x0d162c), 1f to hex(0x050912))); k.fillRect(0f, hz - 20f, SW, SH - hz + 20f)
        k.fs(k.lin(0f, hz, 0f, SH, 0f to hex(0xb3c3dc), 0.18f to hex(0x7f90b4), 0.45f to hex(0x46547c), 0.75f to hex(0x1c2643), 1f to hex(0x0c1222)))
        k.beginPath(); k.moveTo(590f, hz - 14f); k.bezTo(490f, hz + 70f, 440f, hz + 130f, 290f, hz + 330f); k.quadTo(110f, 1950f, -80f, SH); k.lineTo(1160f, SH); k.quadTo(970f, 1950f, 810f, hz + 330f); k.bezTo(690f, hz + 130f, 610f, hz + 60f, 614f, hz - 14f); k.fill()
        k.saved { k.op = Op.LIGHTER; k.translate(560f, 1560f); k.scale(0.42f, 1f); glow(k, 0f, 0f, 420f, rgb(200, 215, 245), 0.22f) }
        for (i in 0 until 700) {
            val u = r.f()
            val y = hz + 20f + u * u * 900f
            val s = 0.35f + (y - hz) / 700f
            val x = 545f + (r.f() - 0.5f) * 1.5f * (y - hz) * 0.8f
            val l = r.f()
            k.fs(if (i % 3 == 0) rgba(8, 12, 30, .16f + l * .14f) else rgba(205, 218, 245, .06f + l * .12f)); ell(k, x, y, (3f + l * 7f) * s, (1.2f + l * 1.6f) * s)
        }
        // grass on the verges
        for (i in 0 until 1100) {
            val u = r.f() * r.f()
            val y = hz + 26f + u * 900f
            val s = 0.25f + (y - hz) / 700f
            val sd = if (i % 2 == 0) -1f else 1f
            val x = 552f + sd * ((y - hz) * 0.76f + 14f + (r.f() - 0.35f) * 46f * s)
            k.ss(rgbf(lerp(96f, 14f, u) + r.f() * 20f, lerp(124f, 24f, u) + r.f() * 22f, lerp(160f, 46f, u) + r.f() * 20f)); k.lw = 2.6f * s; k.beginPath(); k.moveTo(x, y); k.quadTo(x - sd * 2f, y - 20f * s, x - sd * (4f + r.f() * 22f) * s, y - (24f + r.f() * 26f) * s); k.stroke()
        }
        // the farthest cane hardly stirs, so it is part of the picture
        k.saved { k.translate(0f, hz + 28f - BANK[0]); bank(k, 0, false); bank(k, 0, true) }
        mist(k, 540f, hz + 40f, 700f, rgb(170, 195, 235), 0.28f)
        shadow(k)
        // the prints she left: a shoe, a hoof, a shoe, a hoof
        for (i in 0 until 11) {
            val y = 1722f + i * 40f + i * i * 2.4f
            val s = 0.6f + i * 0.07f
            val left = i % 2 == 0
            val x = 552f + (if (left) -30f else 34f) * s + sinf(i * 0.5f) * 16f
            for (pass in 0..1) {
                k.fs(if (pass == 0) rgba(210, 222, 248, .24f) else rgba(5, 8, 22, .62f))
                val o = if (pass == 0) 3f else 0f
                if (left) { ell(k, x, y + o, 13f * s, 9f * s); ell(k, x + 1f, y + 17f * s + o, 6f * s, 4.4f * s) }
                else { ell(k, x - 8f * s, y + o, 6.6f * s, 12f * s, 0.18f); ell(k, x + 8f * s, y + o, 6.6f * s, 12f * s, -0.18f) }
            }
        }
    }

    // ---- the cane: banks painted once and swayed whole, with a few stalks near us bending on their own ----

    private fun stalk(k: Sk, x: Float, y: Float, h: Float, s: Float, near: Float, tone: Float, sway: Float, arrow: Boolean) {
        val col = rgbf(lerp(74f, 8f, near) + tone * 18f, lerp(102f, 17f, near) + tone * 20f, lerp(148f, 36f, near) + tone * 24f)
        k.ss(col); k.cap = Paint.Cap.BUTT; k.lw = 9f * s
        val tx = x + sway
        k.beginPath(); k.moveTo(x, y); k.quadTo(x + sway * 0.3f, y - h * 0.5f, tx, y - h); k.stroke()
        for (i in 0 until 6) {
            val u = 0.4f + i * 0.12f
            val bx = x + sway * u * u
            val by = y - h * u
            val sd = if (i % 2 == 0) 1f else -1f
            val l = h * (0.42f - i * 0.02f)
            k.fs(if (sd > 0f) col else mix(col, 0xb4c8ee, 0.10f + 0.22f * (1f - near)))
            k.beginPath(); k.moveTo(bx, by); k.quadTo(bx + sd * l * 0.35f, by - l * 0.55f, bx + sd * l * 0.85f + sway, by - l * 0.12f + i * 3f); k.quadTo(bx + sd * l * 0.35f, by - l * 0.42f, bx, by + 7f * s); k.fill()
        }
        if (arrow) {
            // cane in arrow: a silver plume
            val c = mix(col, 0xdfe8ff, 0.62f - near * 0.25f)
            k.ss(c); k.lw = 2.2f * s + 0.6f; k.beginPath(); k.moveTo(tx, y - h); k.lineTo(tx + sway * 0.4f + 6f * s, y - h * 1.42f)
            for (j in 0 until 15) { val u = j / 15f; val px = tx + (sway * 0.4f + 6f * s) * u; val py = y - h - h * 0.42f * u; val l = h * 0.13f * (1f - u * 0.75f); k.moveTo(px, py); k.quadTo(px + l * 0.5f, py - l * 0.9f, px + l * 0.9f, py - l * 0.5f); k.moveTo(px, py); k.quadTo(px - l * 0.4f, py - l * 0.9f, px - l * 0.8f, py - l * 0.55f) }
            k.stroke()
        }
    }

    /** One bank of cane, [b] from 0 (far) to 2 (near), on the left or the right. */
    private fun bank(k: Sk, b: Int, right: Boolean) {
        val r = Rnd(77 + b * 7 + if (right) 3 else 0)
        val y0 = hz + floatArrayOf(28f, 120f, 330f)[b]
        val y1 = hz + floatArrayOf(120f, 330f, 640f)[b]
        val n = intArrayOf(46, 40, 26)[b]
        for (i in 0 until n) {
            val u = i / (n - 1f)
            val y = lerp(y0, y1, u)
            val near = ((y - hz) / 760f).coerceIn(0f, 1f)
            val s = 0.25f + (y - hz) / 900f
            val x = 552f + (if (right) 1f else -1f) * ((y - hz) * 0.8f + 34f + 60f * s + r.f() * r.f() * 560f)
            val by = y - y0 + BANK[b]
            stalk(k, x, by, 120f + (y - hz) / 900f * 620f * (0.8f + r.f() * 0.4f), s, near, r.f(), 0f, r.f() < 0.34f)
            // trash and young shoots round the foot
            for (j in 0 until 9) { k.fs(rgbf(lerp(40f, 6f, near) + r.f() * 10f, lerp(58f, 12f, near) + r.f() * 12f, lerp(96f, 28f, near) + r.f() * 14f)); leaf(k, x + (r.f() - 0.5f) * 60f * s, by + 6f * s, (60f + r.f() * 70f) * s, 7f * s, -PIF / 2f + (r.f() - 0.5f) * 1.9f) }
        }
    }

    /** Both sides of bank [b], swaying together from the ground. */
    private fun drawBank(k: Sk, b: Int, t: Float, gust: Float) {
        val y0 = hz + floatArrayOf(28f, 120f, 330f)[b]
        val y1 = hz + floatArrayOf(120f, 330f, 640f)[b]
        val h = BANK[b] + y1 - y0 + 20f
        val lean = sinf(t * 0.8f + b * 0.9f) * 0.02f + sinf(t * 1.7f + b) * 0.007f + gust * 0.07f
        k.saved { k.translate(0f, y1 + 20f); k.cv.skew(-lean, 0f)
            // the two sides apart, so the empty road between them costs nothing
            for (sd in 0..1) { val x = if (sd == 0) -60f else 590f - (1 - b / 2) * 60f; val w = if (sd == 0) 570f else 1140f - x; k.draw(cached("bank$b$sd", w, h, 0.75f) { q -> q.translate(-x, 0f); bank(q, b, sd == 1) }, x, -h) }
        }
    }

    // ---- the lady ----

    private val lady: Layer get() = cached("lady", 620f, 800f) { k ->
        val silver = rgb(226, 236, 255)
        k.draw(litFigure(620f, 800f, min(1f, px), softRim(1f, 18f, rgb(140, 170, 235), 0.26f) + softRim(-1f, 18f, rgb(140, 170, 235), 0.2f) + listOf(Rim(2.2f, 1.8f, silver, 0.85f), Rim(-2.2f, 1.8f, silver, 0.65f))) { paintLady(it) }, 0f, 0f)
    }

    private fun fold(k: Sk, x0: Float, y0: Float, x1: Float, y1: Float, bow: Float, w: Float, c: Int) {
        k.fs(c); k.beginPath(); k.moveTo(x0, y0); k.quadTo((x0 + x1) / 2f + bow, (y0 + y1) / 2f, x1 - w, y1); k.lineTo(x1 + w, y1 - 2f); k.quadTo((x0 + x1) / 2f + bow + w * 0.5f, (y0 + y1) / 2f, x0, y0); k.fill()
    }

    /** Where the hem hangs at [u] (0 left to 1 right): low on the left, caught up on the right. */
    private fun hemX(u: Float) = lerp(92f, 500f, u)
    private fun hemY(u: Float) = 716f + sinf(u * PIF) * 26f - max(0f, u - 0.42f) * max(0f, u - 0.42f) * 590f

    private fun frill(k: Sk, dy: Float, r: Float, c: Int, c2: Int, dx: Float) {
        k.fs(c); k.beginPath(); k.moveTo(hemX(0f) + 30f, hemY(0f) - 90f); for (i in 0..30) { val u = i / 30f; k.lineTo(hemX(u) + dx * (0.5f - u), hemY(u) + dy) }; k.lineTo(hemX(1f) - 60f, hemY(1f) + 10f); k.fill()
        for (i in 0..34) { val u = i / 34f; val x = hemX(u) + dx * (0.5f - u); val y = hemY(u) + dy; k.fs(c); k.dot(x, y, r); k.fs(c2); k.dot(x, y + r * 0.15f, r * 0.32f) }
        k.ss(withA(c2, 0.6f)); k.lw = 2f; for (i in 0..38) { val u = i / 44f; val x = hemX(u) + dx * (0.5f - u); k.line(x, hemY(u) + dy - r, x + (0.5f - u) * 8f, hemY(u) + dy - 36f) }
    }

    private fun paintLady(k: Sk) {
        val r = Rnd(12)
        val skin = hex(0x5b3a34)
        // the foot in its shoe, and the other
        k.fs(hex(0x3a2622)); limb(k, 238f, 690f, 11f, 236f, 744f, 8f)
        k.fs(hex(0x14101c)); k.beginPath(); k.moveTo(226f, 736f); k.lineTo(248f, 736f); k.quadTo(252f, 756f, 250f, 776f); k.lineTo(243f, 776f); k.lineTo(242f, 762f); k.quadTo(222f, 776f, 196f, 777f); k.quadTo(190f, 768f, 204f, 762f); k.quadTo(222f, 754f, 226f, 736f); k.fill()
        k.fs(hex(0xd8b860)); k.dot(226f, 754f, 4.5f)
        k.fs(hex(0x4c3524)); limb(k, 402f, 560f, 27f, 420f, 636f, 19f, 398f, 692f, 10.5f, 412f, 742f, 10f)
        for (i in 0 until 170) { val u = r.f(); val y = 590f + u * 150f; val cx = if (y < 636f) lerp(410f, 420f, (y - 590f) / 46f) else if (y < 692f) lerp(420f, 398f, (y - 636f) / 56f) else lerp(398f, 412f, (y - 692f) / 50f); val hw = if (y < 636f) 20f else if (y < 692f) lerp(19f, 11f, (y - 636f) / 56f) else lerp(11f, 14f, (y - 692f) / 50f)
            k.ss(rgbf(86f + r.f() * 60f, 62f + r.f() * 42f, 42f + r.f() * 28f)); k.lw = 2.4f; k.cap = Paint.Cap.ROUND; val x = cx + (r.f() * 2f - 1f) * hw; k.line(x, y, x + (r.f() - 0.5f) * 8f, y + 16f) }
        k.fs(hex(0x17110f)); k.beginPath(); k.moveTo(397f, 742f); k.lineTo(427f, 742f); k.quadTo(440f, 760f, 443f, 778f); k.lineTo(418f, 778f); k.lineTo(413f, 758f); k.lineTo(407f, 778f); k.lineTo(382f, 778f); k.quadTo(386f, 758f, 397f, 742f); k.fill()
        k.fs(rgba(220, 200, 170, .4f)); k.beginPath(); k.moveTo(398f, 745f); k.quadTo(390f, 760f, 388f, 774f); k.lineTo(395f, 774f); k.quadTo(396f, 758f, 405f, 746f); k.fill()
        // petticoats: two frills of lace
        frill(k, 22f, 9f, hex(0xb4c2e6), hex(0x5a6a9c), 14f); frill(k, 6f, 8.5f, hex(0xe4ebfc), hex(0x8494c4), 4f)
        // the skirt: she has caught it up at the side
        val dress = k.lin(90f, 0f, 510f, 0f, 0f to hex(0x3a4a94), 0.3f to hex(0x2b3576), 0.6f to hex(0x1e2558), 1f to hex(0x2c3674))
        k.fs(dress); k.beginPath(); k.moveTo(272f, 372f); k.bezTo(236f, 450f, 120f, 560f, hemX(0f) - 2f, hemY(0f) - 6f)
        for (i in 0..40) { val u = i / 40f; k.lineTo(hemX(u), hemY(u) - 6f + sinf(u * 46f) * 3f) }
        k.bezTo(500f, 540f, 480f, 500f, 446f, 470f); k.quadTo(380f, 420f, 340f, 372f); k.fill()
        val hand = 444f
        for (i in 0 until 9) { val u = 0.03f + i * 0.085f; fold(k, 280f + i * 5f, 378f, hemX(u), hemY(u) - 8f, -26f + i * 5f, 9f, if (i % 2 == 0) rgba(10, 12, 40, .5f) else rgba(116, 138, 214, .3f)) }
        for (i in 0 until 7) { val u = 0.62f + i * 0.058f; fold(k, hand, 478f, hemX(u), hemY(u) - 8f, 10f - i * 2f, 6f, if (i % 2 == 0) rgba(10, 12, 40, .55f) else rgba(130, 152, 224, .34f)) }
        for (i in 0 until 5) { k.ss(if (i % 2 == 0) rgba(10, 12, 40, .4f) else rgba(130, 152, 224, .28f)); k.lw = 4f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(330f - i * 8f, 384f + i * 10f); k.quadTo(370f, 450f + i * 22f, hand - 2f, 480f + i * 3f); k.stroke() }
        // bodice
        k.fs(dress); k.beginPath(); k.moveTo(244f, 214f); k.quadTo(230f, 262f, 250f, 300f); k.quadTo(266f, 340f, 270f, 380f); k.lineTo(342f, 380f); k.quadTo(346f, 340f, 362f, 300f); k.quadTo(382f, 262f, 368f, 214f); k.quadTo(306f, 196f, 244f, 214f); k.fill()
        k.ss(rgba(130, 152, 224, .4f)); k.lw = 2.5f; k.beginPath(); k.moveTo(286f, 300f); k.quadTo(294f, 340f, 294f, 378f); k.moveTo(326f, 300f); k.quadTo(318f, 340f, 318f, 378f); k.stroke()
        k.fs(hex(0x8c2438)); k.beginPath(); k.moveTo(268f, 366f); k.quadTo(306f, 376f, 344f, 366f); k.lineTo(346f, 388f); k.quadTo(306f, 398f, 266f, 388f); k.fill()
        // arms: one hand to the brim, one holding up the skirt
        k.fs(skin); limb(k, 252f, 232f, 17f, 176f, 244f, 13.5f, 160f, 232f, 12f, 176f, 142f, 8f); limb(k, 360f, 232f, 17f, 410f, 338f, 13.5f, 442f, 456f, 8f)
        k.ss(skin); k.cap = Paint.Cap.ROUND; k.lw = 6f; for (i in 0 until 4) k.line(174f + i * 4f, 142f, 170f + i * 9f, 118f + i * 2f)
        k.oval(444f, 466f, 12f, 14f); k.lw = 5.5f; for (i in 0 until 4) k.line(438f + i * 5f, 470f, 434f + i * 6f, 488f)
        // sleeves, with a fall of lace at the elbow
        k.fs(dress); limb(k, 254f, 232f, 30f, 200f, 242f, 22f); limb(k, 358f, 232f, 30f, 392f, 306f, 21f)
        for (i in 0 until 6) { k.fs(hex(0xe4ebfc)); k.dot(193f - (i % 2) * 5f, 222f + i * 8f, 7f); k.dot(376f + i * 8f, 320f - i * 4f + (i % 2) * 5f, 7f) }
        // neck and what can be seen of her face
        k.fs(hex(0x4c302c)); limb(k, 306f, 218f, 15f, 306f, 168f, 12f); k.fs(skin); ell(k, 306f, 212f, 34f, 17f)
        k.fs(hex(0x12101a)); k.oval(330f, 142f, 24f, 32f); k.dot(346f, 160f, 13f)
        k.fs(k.lin(276f, 0f, 336f, 0f, 0f to hex(0x8a5c50), 0.5f to hex(0x5b3a34), 1f to hex(0x3c2624))); k.beginPath(); k.moveTo(276f, 116f); k.quadTo(272f, 152f, 284f, 170f); k.quadTo(298f, 186f, 312f, 178f); k.quadTo(334f, 164f, 334f, 116f); k.fill()
        k.fs(hex(0x3c2624)); k.beginPath(); k.moveTo(291f, 128f); k.quadTo(286f, 143f, 292f, 146f); k.quadTo(299f, 148f, 303f, 144f); k.fill()
        k.fs(hex(0xb02c40)); k.beginPath(); k.moveTo(284f, 157f); k.quadTo(290f, 152f, 296f, 155f); k.quadTo(302f, 152f, 311f, 155f); k.quadTo(300f, 167f, 284f, 157f); k.fill(); k.ss(hex(0x4a1420)); k.lw = 1.8f; k.beginPath(); k.moveTo(284f, 157f); k.quadTo(297f, 159f, 313f, 153f); k.stroke()
        k.ss(hex(0xf0cc6a)); k.lw = 3.6f; k.beginPath(); k.arc(335f, 164f, 11f, 0f, 2f * PIF); k.stroke()
        for (i in 0 until 9) { val u = i / 8f * 2f - 1f; k.fs(hex(0xf0cc6a)); k.dot(306f + u * 24f, 204f - u * u * 14f + 8f, 4f) }
        // the foulard: madras, crossed on the breast
        k.saved {
            k.beginPath(); k.moveTo(252f, 202f); k.quadTo(280f, 226f, 300f, 300f); k.lineTo(312f, 300f); k.quadTo(334f, 226f, 360f, 202f); k.quadTo(384f, 212f, 384f, 226f); k.quadTo(346f, 262f, 320f, 340f); k.lineTo(292f, 340f); k.quadTo(266f, 262f, 228f, 226f); k.quadTo(232f, 210f, 252f, 202f); k.clip()
            k.fs(hex(0xa82c30)); k.fillRect(220f, 190f, 180f, 160f)
            for (i in -6..12) { k.ss(rgba(240, 190, 80, .85f)); k.lw = 5f; k.line(220f + i * 24f, 190f, 300f + i * 24f, 350f); k.ss(rgba(28, 60, 110, .6f)); k.lw = 9f; k.line(232f + i * 24f, 190f, 152f + i * 24f, 350f); k.ss(rgba(250, 236, 200, .7f)); k.lw = 2f; k.line(226f + i * 24f, 190f, 146f + i * 24f, 350f) }
            k.fs(k.lin(228f, 0f, 384f, 0f, 0f to rgba(10, 10, 34, .1f), 0.5f to rgba(10, 10, 34, .5f), 1f to rgba(10, 10, 34, .35f))); k.fillRect(220f, 190f, 180f, 160f)
        }
        k.fs(hex(0xf0cc6a)); k.dot(306f, 318f, 7f)
        hat(k)
    }

    private fun hat(k: Sk) = k.saved {
        k.translate(304f, 116f); k.rotate(-0.11f)
        k.fs(hex(0x0d0a18)); ell(k, 0f, 4f, 178f, 33f)
        k.fs(k.lin(-178f, 0f, 178f, 0f, 0f to hex(0x54497a), 0.35f to hex(0x2e2650), 1f to hex(0x191430))); k.beginPath(); k.ellipse(0f, 0f, 178f, 33f, 0f, PIF, 2f * PIF); k.quadTo(150f, 14f, 0f, 16f); k.quadTo(-150f, 14f, -178f, 0f); k.fill()
        k.ss(rgba(160, 170, 220, .18f)); k.lw = 2f; for (i in 1..4) { k.beginPath(); k.ellipse(0f, 0f, 178f - i * 22f, 33f - i * 4f, 0f, PIF, 2f * PIF); k.stroke() }
        k.fs(k.lin(-70f, 0f, 70f, 0f, 0f to hex(0x4a406e), 0.4f to hex(0x292247), 1f to hex(0x151028))); k.beginPath(); k.moveTo(-70f, -8f); k.bezTo(-70f, -92f, -34f, -100f, 0f, -92f); k.bezTo(34f, -100f, 70f, -90f, 70f, -8f); k.quadTo(0f, 12f, -70f, -8f); k.fill()
        k.fs(hex(0xa02a3c)); k.beginPath(); k.moveTo(-70f, -12f); k.quadTo(0f, 8f, 70f, -12f); k.lineTo(70f, -36f); k.quadTo(0f, -16f, -70f, -36f); k.fill()
        // hibiscus at the band
        for (f in arrayOf(floatArrayOf(58f, -30f, 1f), floatArrayOf(86f, -14f, 0.72f))) { for (i in 0 until 5) { val a = i * 2f * PIF / 5f + 0.4f; folded(k, f[0], f[1], 30f * f[2], 14f * f[2], a, hex(0xc8303e), 1.3f) }; k.fs(hex(0x5a0f1c)); k.dot(f[0], f[1], 5f * f[2]); k.ss(hex(0xffd070)); k.lw = 2.6f; k.line(f[0], f[1], f[0] + 16f * f[2], f[1] - 12f * f[2]) }
        folded(k, 40f, -20f, 40f, 11f, PIF * 0.86f, hex(0x2c5a48)); folded(k, 98f, -8f, 34f, 9f, 0.2f, hex(0x2c5a48))
    }

    private fun shadow(k: Sk) = k.draw(cached("shadow", 640f, 620f, 0.3f) { q -> q.blurred(16f) {
        q.fs(q.lin(0f, 40f, 0f, 580f, 0f to rgba(8, 12, 34, .6f), 1f to rgba(5, 8, 22, 0f)))
        q.beginPath(); q.moveTo(120f, 50f); q.quadTo(210f, 230f, 282f, 330f); q.quadTo(250f, 400f, 270f, 450f); q.lineTo(80f, 490f); q.quadTo(300f, 540f, 540f, 490f); q.lineTo(366f, 450f); q.quadTo(390f, 400f, 356f, 330f); q.quadTo(440f, 230f, 520f, 50f); q.fill()
    } }, 232f, 1640f)

    /** A palm painted once and leaned whole from its foot, which costs far less than drawing its fronds every frame. */
    private fun swayingPalm(k: Sk, i: Int, x: Float, h: Float, lean: Float, col: Int, s: Float, t: Float, w: Float) = k.saved {
        k.translate(x, 1420f); k.cv.skew(-(sinf(t * 0.6f + x) * 0.012f + sinf(t * 1.3f + i) * 0.004f + w * 0.03f), 0f)
        val reach = 300f * s + abs(lean)
        val tall = h + 290f * s
        k.draw(cached("palm$i", reach * 2f, tall, 0.8f) { q -> palm(q, reach, tall, h, lean, 0f, col, s) }, -reach, -tall)
    }

    private fun cloud(i: Int): Layer = cached("cloud$i", 1000f, 200f, 0.4f) { k ->
        val r = Rnd(6 + i)
        k.blurred(12f) { for (j in 0 until 26) { val y = 70f + r.f() * 60f; k.fs(if (j % 3 == 0) rgba(150, 172, 214, .28f) else rgba(34, 48, 90, .42f)); ell(k, 180f + r.f() * 640f, y, 90f + r.f() * 130f, 5f + r.f() * 13f) } }
    }

    override fun draw(k: Sk, t: Float) {
        val w = if (waking >= 0f) sinf(PIF * (waking / QuoteWake.SECONDS).coerceIn(0f, 1f)) else 0f
        k.draw(cached("back", SW, SH) { back(it) }, 0f, 0f)
        k.saved { k.op = Op.LIGHTER; k.light(moonlight, 540f, 890f, 380f + 140f * w, 0.1f + 0.05f * sinf(t * 0.4f) + 0.35f * w) }
        for (i in 0 until 3) { val x = fmod(t * (12f + i * 5f) + i * 760f + 160f, 2300f) - 1050f; k.draw(cloud(i), x, 690f + i * 120f) }
        swayingPalm(k, 0, 100f, 610f, 70f, hex(0x101c3a), 0.88f, t, w); swayingPalm(k, 1, 1000f, 500f, -60f, hex(0x1b2a4e), 0.7f, t, w)
        drawBank(k, 1, t, w)
        for (i in 0 until 3) mist(k, fmod(t * (8f + i * 4f) + i * 600f, 1800f) - 360f, 1500f + i * 40f, 420f, rgb(190, 210, 245), 0.2f)
        k.saved { k.translate(545f, 1700f); k.scale(0.96f); k.translate(-306f, -778f); k.draw(lady, 0f, 0f) }
        drawBank(k, 2, t, w)
        for (i in 0 until 8) {
            val right = i % 2 == 1
            val h = 640f + (i * 53 % 160)
            stalk(k, if (right) 1010f + (i * 29 % 90) else 70f - (i * 31 % 90), 2060f + i * 22f, h, 0.95f, 1f, (i % 3) * 0.3f, (sinf(t * 0.8f + i) * 0.05f + sinf(t * 1.9f + i * 2f) * 0.012f + w * 0.1f) * h, i < 3)
        }
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 16) {
                val x = 540f + 500f * sinf(t * 0.06f + i * 2.1f)
                val y = 1420f + (i * 53 % 560) + 40f * sinf(t * 0.3f + i)
                val a = max(0f, sinf(t * 1.1f + i * 2.3f))
                k.light(fly, x, y, 26f, a * 0.6f); k.fs(rgba(220, 250, 190, a)); k.dot(x, y, 2.6f)
            }
        }
        // the dark at the foot and round the edges is soft, so a small painted-once copy does
        k.draw(cached("edges", SW, SH, 0.25f) { q ->
            q.fs(q.lin(0f, 1900f, 0f, SH, 0f to rgba(4, 7, 16, 0f), 1f to rgba(4, 7, 16, .8f))); q.fillRect(0f, 1900f, SW, SH - 1900f)
            vignette(q, 0.35f)
        }, 0f, 0f)
    }

    private companion object { /** Room above the ground for each bank of cane. */
        val BANK = floatArrayOf(330f, 580f, 960f) }
}

// ---- The soucouyant ----------------------------------------------------------------------------------------------

/**
 * The soucouyant abroad: a village of board houses on a hillside at nightfall, lamps in the jalousies, someone looking
 * out, rice scattered on the front steps to keep her counting, and over the rooftops a ball of fire, drifting, its
 * light sliding across the galvanise. A new quote makes her flare.
 */
internal class SoucouyantScene : SketchScene() {
    override val still = 21f
    private val ember by lazy { lightSprite(rgb(255, 112, 36)) }
    private val core by lazy { lightSprite(rgb(255, 232, 170)) }
    private val lampGlow by lazy { lightSprite(rgb(255, 176, 84)) }

    /** [kind] 0 has a gable to the front, 1 a hipped roof. [lit]: 1 left window, 2 right window, 4 someone looking out. */
    private class House(val x: Float, val y: Float, val s: Float, val wall: Int, val roof: Int, val lit: Int, val kind: Int)

    private val houses = listOf(
        House(170f, 1318f, 0.44f, 0x5a7090, 0x8a5a5a, 1, 1), House(420f, 1296f, 0.4f, 0x8a6a78, 0x5c6478, 2, 0), House(760f, 1302f, 0.42f, 0x4c7884, 0x8a6058, 3, 1), House(985f, 1330f, 0.46f, 0x94706a, 0x5a6278, 1, 0),
        House(290f, 1470f, 0.72f, 0xb07a56, 0x5c6a7c, 3, 0), House(800f, 1492f, 0.76f, 0x4c8a86, 0x94503e, 2, 1),
        House(80f, 1700f, 1.04f, 0x8a5068, 0x6a7080, 2, 1), House(610f, 1742f, 1.2f, 0x3c7f88, 0x9a4a38, 7, 0),
    )

    private fun house(k: Sk, h: House) = k.saved {
        k.translate(h.x, h.y); k.scale(h.s)
        val d = 0.5f
        k.fs(rgba(2, 2, 8, .5f)); ell(k, 0f, 14f, 190f, 16f)
        // tall posts, the dark under the house, and the steps
        k.fs(rgba(3, 3, 12, .7f)); k.fillRect(-126f, -46f, 252f, 58f)
        k.fs(shade(h.wall, 0.3f)); for (i in 0..4) k.fillRect(-128f + i * 61f, -46f, 11f, 62f)
        val wallShade = k.lin(-124f, 0f, 124f, 0f, 0f to shade(h.wall, d * 1.1f), 0.5f to shade(h.wall, d), 1f to shade(h.wall, d * 0.72f))
        k.fs(wallShade); k.fillRect(-122f, -196f, 246f, 152f)
        k.ss(rgba(0, 0, 12, .2f)); k.lw = 2f; for (i in 1..9) k.line(-122f, -196f + i * 15f, 124f, -196f + i * 15f)
        val lamp = k.lin(0f, -112f, 0f, -52f, 0f to hex(0xffe3a0), 1f to hex(0xf4a24a))
        if (h.kind == 0) {
            k.fs(shade(h.wall, d * 0.85f)); k.beginPath(); k.moveTo(-122f, -192f); k.lineTo(0f, -290f); k.lineTo(124f, -192f); k.fill()
            k.ss(rgba(0, 0, 12, .2f)); for (i in 0 until 5) { val u = i / 6f; k.line(-122f * (1 - u), -196f - 90f * u, 124f * (1 - u), -196f - 90f * u) }
            // the roof, and the cut-work board hanging from it
            k.fs(shade(h.roof, 0.72f)); k.beginPath(); k.moveTo(-158f, -176f); k.lineTo(0f, -308f); k.lineTo(160f, -176f); k.lineTo(150f, -164f); k.lineTo(0f, -288f); k.lineTo(-148f, -164f); k.fill()
            k.fs(hex(0xcfc6d6)); for (sd in intArrayOf(-1, 1)) for (i in 0 until 15) { val u = (i + 0.5f) / 15f; val x = sd * 148f * (1f - u); val y = -165f - 122f * u; k.beginPath(); k.moveTo(x - 6f, y + (if (sd < 0) 4f else -5f)); k.lineTo(x + 6f, y + (if (sd < 0) -5f else 4f)); k.lineTo(x, y + 13f); k.fill() }
            // a little louvred light in the gable
            k.fs(hex(0xcfc6d6)); k.beginPath(); k.arc(0f, -222f, 19f, PIF, 2f * PIF); k.lineTo(19f, -206f); k.lineTo(-19f, -206f); k.fill()
            k.fs(lamp); k.beginPath(); k.arc(0f, -222f, 14f, PIF, 2f * PIF); k.lineTo(14f, -210f); k.lineTo(-14f, -210f); k.fill(); k.fs(rgba(60, 26, 24, .7f)); for (i in 0 until 5) k.fillRect(-15f, -233f + i * 5f, 30f, 2f)
            k.fs(hex(0xcfc6d6)); k.beginPath(); k.moveTo(-4f, -304f); k.lineTo(0f, -340f); k.lineTo(4f, -304f); k.fill(); k.dot(0f, -322f, 5f)
        } else {
            k.fs(k.lin(0f, -286f, 0f, -180f, 0f to shade(h.roof, 0.86f), 1f to shade(h.roof, 0.5f))); k.beginPath(); k.moveTo(-58f, -286f); k.lineTo(58f, -286f); k.lineTo(156f, -180f); k.lineTo(-154f, -180f); k.fill()
            k.ss(rgba(0, 0, 12, .26f)); k.lw = 2.4f; for (i in 0..14) { val u = i / 14f; k.line(lerp(-56f, 56f, u), -286f, lerp(-150f, 152f, u), -180f) }
            k.ss(shade(h.roof, 1.05f)); k.lw = 5f; k.line(-60f, -287f, 60f, -287f)
            k.fs(hex(0xcfc6d6)); for (i in 0 until 24) { val x = -148f + i * 12.9f; k.beginPath(); k.moveTo(x - 6f, -181f); k.lineTo(x + 6f, -181f); k.lineTo(x, -167f); k.fill() }
        }
        // the gallery roof of ridged galvanise, with lace-work under it
        k.fs(k.lin(0f, -156f, 0f, -122f, 0f to shade(h.roof, 0.9f), 1f to shade(h.roof, 0.5f))); k.beginPath(); k.moveTo(-130f, -156f); k.lineTo(132f, -156f); k.lineTo(156f, -122f); k.lineTo(-154f, -122f); k.fill()
        k.ss(rgba(0, 0, 12, .3f)); k.lw = 2f; for (i in 0..18) k.line(-128f + i * 14.4f, -156f, -152f + i * 17f, -122f)
        k.fs(hex(0xcfc6d6)); k.fillRect(-150f, -123f, 302f, 4f); for (i in 0 until 25) { val x = -146f + i * 12.2f; k.beginPath(); k.moveTo(x - 6f, -120f); k.lineTo(x + 6f, -120f); k.lineTo(x, -109f); k.fill() }
        // door, and jalousies with the lamp behind them
        k.fs(shade(h.wall, 0.26f)); k.fillRect(-21f, -114f, 42f, 70f); k.ss(rgba(207, 198, 214, .5f)); k.lw = 3f; k.strokeRect(-21f, -114f, 42f, 70f)
        for ((i, x) in floatArrayOf(-94f, 52f).withIndex()) {
            val on = h.lit and (i + 1) != 0
            if (on) k.fs(lamp) else k.fs(hex(0x141626)); k.fillRect(x, -108f, 42f, 50f)
            val open = i == 1 && h.lit and 4 != 0
            if (open) { k.fs(hex(0x2a1418)); k.dot(x + 22f, -82f, 9.5f); k.beginPath(); k.moveTo(x + 6f, -58f); k.quadTo(x + 8f, -73f, x + 22f, -73f); k.quadTo(x + 36f, -73f, x + 38f, -58f); k.fill(); k.fs(hex(0x7a3040)); k.beginPath(); k.arc(x + 22f, -84f, 10f, PIF, 2f * PIF); k.fill() }
            else { k.fs(rgba(50, 22, 24, if (on) .62f else .3f)); for (j in 0 until 8) k.fillRect(x, -106f + j * 6.4f, 42f, 2.6f); k.fillRect(x + 19.5f, -108f, 3f, 50f) }
            k.ss(hex(0xcfc6d6)); k.lw = 3f; k.strokeRect(x, -108f, 42f, 50f)
            // shutters folded back
            k.fs(shade(h.roof, 0.62f)); if (open || !on) { k.fillRect(x - 15f, -108f, 13f, 50f); k.fillRect(x + 44f, -108f, 13f, 50f) }
        }
        k.fs(hex(0xb7aec2)); for (x in floatArrayOf(-140f, -34f, 30f, 136f)) k.fillRect(x, -122f, 6f, 78f); k.fillRect(-138f, -76f, 112f, 4f); k.fillRect(26f, -76f, 112f, 4f)
        for (i in 0 until 10) { k.fillRect(-132f + i * 11f, -74f, 2.6f, 28f); k.fillRect(30f + i * 11f, -74f, 2.6f, 28f) }
        k.fs(shade(h.wall, 0.42f)); k.fillRect(-144f, -47f, 290f, 8f); for (i in 0 until 5) { k.fs(shade(h.wall, 0.44f - i * 0.03f)); k.fillRect(-25f - i * 3f, -39f + i * 12f, 50f + i * 6f, 6f) }
        k.op = Op.LIGHTER
        for ((i, x) in floatArrayOf(-73f, 73f).withIndex()) if (h.lit and (i + 1) != 0) { k.light(lampGlow, x, -82f, 120f, 0.5f); k.saved { k.translate(x, 6f); k.scale(1f, 0.22f); k.light(lampGlow, 0f, 0f, 120f, 0.35f) } }
    }

    private fun hedge(k: Sk, r: Rnd, x: Float, y: Float, s: Float, c: Int, n: Int) {
        for (i in 0 until n) { val a = -PIF / 2f + (r.f() - 0.5f) * 2.7f; folded(k, x + (r.f() - 0.5f) * 70f * s, y - r.f() * 26f * s, (22f + r.f() * 26f) * s, 7f * s, a, shade(c, 0.6f + r.f() * 0.6f)) }
    }

    private fun hibiscus(k: Sk, x: Float, y: Float, s: Float) {
        for (i in 0 until 5) folded(k, x, y, 19f * s, 9f * s, i * 2f * PIF / 5f + x, hex(0xa8303c), 1.3f)
        k.fs(hex(0xf2c060)); k.dot(x, y, 3f * s)
    }

    private fun sky(k: Sk) {
        val r = Rnd(51)
        k.fs(k.lin(0f, 0f, 0f, 1330f, 0f to hex(0x0a0920), 0.35f to hex(0x22194a), 0.6f to hex(0x542e66), 0.8f to hex(0xa04c56), 0.93f to hex(0xe2855a), 1f to hex(0xf3b070))); k.fillRect(0f, 0f, SW, 1400f)
        for (i in 0 until 210) { val y = r.f() * 860f; val b = r.f(); k.fs(rgba(255, 240, 225, (1f - y / 860f) * (0.2f + b * 0.7f))); k.dot(r.f() * SW, y, 0.6f + b * b * 2f) }
        k.blurred(9f) { for (i in 0 until 20) { val y = 900f + r.f() * 280f; k.fs(if (i % 3 == 0) rgba(255, 170, 120, .3f) else rgba(58, 26, 70, .42f)); ell(k, r.f() * SW, y, 150f + r.f() * 200f, 4f + r.f() * 11f) } }
        k.fs(hex(0x5e3258)); k.fill(ridge(1176f, 90f, 8, 0.004f)); mist(k, 540f, 1230f, 800f, rgb(255, 176, 130), 0.3f); k.fs(hex(0x331f44)); k.fill(ridge(1250f, 60f, 15, 0.006f))
    }

    private fun ground(k: Sk, y: Float, seed: Int, c: Int, r: Rnd) {
        k.fs(k.lin(0f, y - 40f, 0f, y + 340f, 0f to c, 1f to hex(0x07070f))); k.fill(ridge(y, 18f, seed, 0.005f))
        for (i in 0 until 420) { val x = r.f() * SW; val yy = y + 6f + r.f() * r.f() * 190f; k.ss(withA(shade(c, 1.5f + r.f()), 0.35f)); k.lw = 2f; k.line(x, yy, x + (r.f() - 0.5f) * 8f, yy - 7f - r.f() * 9f) }
    }

    private fun village(k: Sk) {
        val r = Rnd(52)
        ground(k, 1312f, 3, hex(0x2c2140), r)
        for (i in 0..3) { broadLeaves(k, houses[i].x + 105f * (if (i % 2 == 0) 1f else -1f), houses[i].y + 8f, 0.5f, hex(0x2c4450), r); house(k, houses[i]) }
        mist(k, 540f, 1372f, 760f, rgb(220, 150, 150), 0.16f)
        ground(k, 1452f, 61, hex(0x221c38), r)
        for (i in 4..5) { hedge(k, r, houses[i].x - 150f, houses[i].y + 6f, 1.3f, 0x24474a, 40); broadLeaves(k, houses[i].x + (if (i == 4) 160f else -168f), houses[i].y + 8f, 0.85f, hex(0x2a5450), r); house(k, houses[i]) }
        // a breadfruit tree between the rows
        k.fs(hex(0x17131f)); limb(k, 1040f, 1700f, 16f, 1030f, 1590f, 11f); for (i in 0 until 90) { val a = r.f() * 2f * PIF; val d = r.f() * 96f; folded(k, 1032f + cosf(a) * d, 1530f + sinf(a) * d * 0.8f, 44f, 15f, a, shade(0x1c3a3c, 0.6f + r.f() * 0.7f)) }
        mist(k, 400f, 1560f, 700f, rgb(180, 130, 160), 0.13f)
        ground(k, 1690f, 62, hex(0x191630), r)
        // the lane, coming down past the front steps
        k.blurred(6f) { k.fs(k.lin(0f, 1540f, 0f, 1800f, 0f to rgba(190, 150, 150, .14f), 0.6f to rgba(190, 150, 150, 0f), 1f to rgba(190, 150, 150, 0f))); k.beginPath(); k.moveTo(430f, 1540f); k.bezTo(410f, 1640f, 370f, 1720f, 400f, 1800f); k.quadTo(440f, 1850f, 520f, 1870f); k.lineTo(600f, 1800f); k.bezTo(480f, 1780f, 440f, 1660f, 462f, 1540f); k.fill() }
        hedge(k, r, 260f, 1708f, 1.6f, 0x274a4c, 46); house(k, houses[6]); broadLeaves(k, 300f, 1716f, 1.15f, hex(0x2c5a50), r, 8)
        broadLeaves(k, 846f, 1752f, 1.35f, hex(0x2c5a50), r, 8); house(k, houses[7]); hedge(k, r, 420f, 1756f, 1.5f, 0x2a4e4c, 44); hedge(k, r, 812f, 1760f, 1.6f, 0x2a4e4c, 50)
        for (p in arrayOf(floatArrayOf(392f, 1726f), floatArrayOf(438f, 1742f), floatArrayOf(800f, 1728f), floatArrayOf(842f, 1746f), floatArrayOf(250f, 1690f))) hibiscus(k, p[0], p[1], 1f)
        // rice on the steps: she must stop and pick up every grain
        fence(k, r)
        for (i in 0 until 95) {
            val st = (r.f() * 6f).toInt()
            val hw = (25f + st * 3f) * 1.2f
            k.fs(rgba(250, 240, 222, .6f + r.f() * .4f))
            if (st < 5) ell(k, 606f + (r.f() * 2f - 1f) * hw * 0.92f, 1742f + (-38f + st * 12f) * 1.2f + r.f() * 3f, 2.7f, 1.4f, r.f() * 3f)
            else { val u = r.f(); ell(k, 606f + (r.f() * 2f - 1f) * (44f + u * 34f), 1772f + u * 26f, 2.7f, 1.4f, r.f() * 3f) }
        }
    }

    /** A picket fence and its gate across the foot of the picture, with crotons growing through. */
    private fun fence(k: Sk, r: Rnd) {
        k.fs(k.lin(0f, 1840f, 0f, SH, 0f to rgba(8, 7, 18, 0f), 0.12f to hex(0x0c0b1a), 1f to hex(0x040409))); k.fill(ridge(1880f, 10f, 71, 0.004f))
        // the yard path, from the gate to the front steps
        k.blurred(5f) { k.fs(k.lin(0f, 1764f, 0f, 2010f, 0f to rgba(214, 172, 156, .34f), 0.6f to rgba(190, 150, 150, .22f), 1f to rgba(190, 150, 150, 0f))); k.beginPath(); k.moveTo(556f, 1766f); k.bezTo(540f, 1840f, 470f, 1900f, 424f, 2010f); k.lineTo(770f, 2010f); k.bezTo(740f, 1900f, 672f, 1840f, 658f, 1766f); k.fill() }
        for (side in 0..1) for (i in 0 until 13) {
            val x = if (side == 0) 392f - i * 34f else 800f + i * 34f
            val y = 1912f + sinf(i * 0.6f) * 4f
            k.fs(k.lin(0f, y - 112f, 0f, y, 0f to hex(0x6a6480), 1f to hex(0x24213a))); k.beginPath(); k.moveTo(x - 9f, y); k.lineTo(x - 9f, y - 96f); k.lineTo(x, y - 112f); k.lineTo(x + 9f, y - 96f); k.lineTo(x + 9f, y); k.fill()
        }
        k.fs(hex(0x3e3a56)); k.fillRect(-20f, 1838f, 424f, 9f); k.fillRect(-20f, 1880f, 424f, 9f); k.fillRect(790f, 1838f, 320f, 9f); k.fillRect(790f, 1880f, 320f, 9f)
        for (x in floatArrayOf(410f, 782f)) { k.fs(hex(0x4c4766)); k.fillRect(x - 13f, 1780f, 26f, 140f); k.fs(hex(0x7a7494)); k.beginPath(); k.moveTo(x - 17f, 1782f); k.lineTo(x, 1758f); k.lineTo(x + 17f, 1782f); k.fill() }
        val croton = intArrayOf(0x6a3a2c, 0x7a5a2a, 0x2c4a40, 0x5a2434)
        for (i in 0 until 9) { val x = if (i % 2 == 0) r.f() * 360f else 820f + r.f() * 260f; hedge(k, r, x, 1938f, 2f, croton[i % 4], 26) }
        for (i in 0 until 14) hedge(k, r, i * 84f, 2010f + r.f() * 40f, 1.9f, 0x141c28, 16)
    }

    /** Where the ball of fire is at [t]: a slow swing to and fro above the roofs. */
    private fun fx(t: Float) = 540f + 340f * sinf(t * 0.16f)
    private fun fy(t: Float) = 800f + 60f * sinf(t * 0.37f) + 16f * sinf(t * 1.3f)

    override fun draw(k: Sk, t: Float) {
        val w = if (waking >= 0f) sinf(PIF * (waking / QuoteWake.SECONDS).coerceIn(0f, 1f)) else 0f
        k.draw(cached("sky", SW, 1400f, 0.8f) { sky(it) }, 0f, 0f)
        val x = fx(t)
        val y = fy(t)
        k.saved { k.op = Op.LIGHTER; k.light(ember, x, y, 560f + 220f * w, 0.4f + 0.25f * w) }
        palm(k, 50f, 1420f, 500f, 50f, t, hex(0x150f26), 0.8f); palm(k, 600f, 1340f, 330f, -40f, t, hex(0x2c1c40), 0.46f); palm(k, 1020f, 1440f, 600f, -100f, t, hex(0x150f26), 0.86f)
        k.draw(cached("village", SW, SH) { village(it) }, 0f, 0f)
        // smoke from a coal-pot
        for (i in 0 until 9) { val p = fmod(t * 0.09f + i / 9f, 1f); k.fs(rgba(190, 160, 180, 0.13f * sinf(p * PIF))); ell(k, 902f + p * 70f + sinf(t * 0.6f + i) * 8f, 1330f - p * 250f, 10f + p * 34f, 9f + p * 20f) }
        k.saved {
            k.op = Op.LIGHTER
            // her light sliding over the roofs below
            for (h in houses) {
                val dx = (h.x - x) / 340f
                val dy = (h.y - 260f * h.s - y) / 640f
                val a = (1f - dx * dx - dy * dy).coerceIn(0f, 1f) * (0.8f + 0.2f * sinf(t * 7f)) * (1f + w * 0.6f)
                if (a <= 0.02f) continue
                k.saved {
                    k.translate(h.x, h.y); k.scale(h.s); k.fs(rgba(255, 126, 50, (.5f * a).coerceAtMost(0.9f)))
                    k.beginPath(); if (h.kind == 0) { k.moveTo(-158f, -176f); k.lineTo(0f, -308f); k.lineTo(160f, -176f); k.lineTo(150f, -164f); k.lineTo(0f, -288f); k.lineTo(-148f, -164f) } else { k.moveTo(-58f, -286f); k.lineTo(58f, -286f); k.lineTo(156f, -180f); k.lineTo(-154f, -180f) }; k.fill()
                    k.beginPath(); k.moveTo(-130f, -156f); k.lineTo(132f, -156f); k.lineTo(156f, -122f); k.lineTo(-154f, -122f); k.fill()
                }
            }
            // the tail: flames left behind along the way she came
            for (i in 34 downTo 1) {
                val u = i / 34f
                val tt = t - u * 5f
                k.light(ember, fx(tt), fy(tt) - u * 40f + sinf(t * 6f - i * 0.6f) * 16f * u, 30f + 86f * (1f - u), 0.32f * (1f - u))
            }
            for (i in 0 until 16) { val p = fmod(t * 0.55f + i / 16f, 1f); val tt = t - p * 4.5f; k.fs(rgba(255, 170, 80, (1f - p) * 0.9f)); k.dot(fx(tt) + sinf(i * 9f + p * 4f) * 40f, fy(tt) + p * 130f + cosf(i * 5f) * 26f, 3.6f * (1f - p) + 1f) }
            k.light(ember, x, y, 215f + 60f * w, 0.95f)
            // tongues of flame, streaming up and back
            val back = if (cosf(t * 0.16f) > 0f) -1f else 1f
            for (i in 0 until 30) {
                val p = fmod(t * (0.9f + (i % 4) * 0.17f) + i * 0.381f, 1f)
                val rise = p * (100f + (i % 5) * 22f) * (1f + w * 0.5f)
                val size = (52f + (i % 3) * 14f) * (1f - p * 0.75f)
                k.fs(withA(rgbf(255f, lerp(140f, 50f, p), lerp(50f, 14f, p)), 0.42f * (1f - p)))
                leaf(k, x + sinf(i * 12.9f) * 36f * (1f - p * 0.4f) + back * rise * 0.55f, y + cosf(i * 7.3f) * 22f + 22f - rise * 0.7f, size * 1.7f, size * 0.56f, -PIF / 2f + back * 0.65f + sinf(t * 5f + i) * 0.25f)
            }
            k.light(core, x, y, 104f, 0.95f); k.light(core, x, y, 54f + 6f * sinf(t * 9f), 1f)
        }
        k.fs(k.lin(0f, 1930f, 0f, SH, 0f to rgba(4, 4, 10, 0f), 1f to rgba(4, 4, 10, .7f))); k.fillRect(0f, 1930f, SW, SH - 1930f)
        vignette(k, 0.3f)
    }
}

// ---- Divali night ------------------------------------------------------------------------------------------------

/**
 * Divali night: the darkest night of the month, an avenue of bent bamboo set with deyas leading to the mandir, jhandi
 * flags beside it, a mother and child lighting a deya between them, and three clay deyas burning close by round a
 * rangoli. Far fireworks open now and then. A new quote lifts every flame.
 */
internal class DivaliScene : SketchScene() {
    override val still = 8f
    private val gold by lazy { lightSprite(rgb(255, 160, 62)) }
    private val spark by lazy { arrayOf(rgb(255, 196, 110), rgb(255, 130, 150), rgb(150, 210, 255)).map { lightSprite(it) } }
    private val hz = 1096f

    private val flameSprite: Layer by lazy {
        Sk.layer(40f, 80f, 1.5f) { k ->
            k.fs(k.lin(0f, 4f, 0f, 78f, 0f to hex(0xff9a34), 0.4f to hex(0xffcf72), 0.75f to hex(0xffe9b0), 1f to hex(0xf08a2c))); k.beginPath(); k.moveTo(20f, 2f); k.bezTo(24f, 24f, 37f, 44f, 29f, 66f); k.quadTo(20f, 80f, 11f, 66f); k.bezTo(3f, 44f, 17f, 26f, 20f, 2f); k.fill()
            k.fs(hex(0xfffbec)); k.beginPath(); k.moveTo(20f, 30f); k.quadTo(29f, 54f, 24f, 66f); k.quadTo(20f, 71f, 16f, 66f); k.quadTo(11f, 54f, 20f, 30f); k.fill()
        }
    }

    private class Lamp(val x: Float, val y: Float, val s: Float, val ph: Float)
    private class Arch(val x: Float, val y: Float, val w: Float, val h: Float, val s: Float)

    /** The avenue: pairs of arches, each nearer and larger, opening away from the way to the mandir. */
    private val arches: List<Arch> = floatArrayOf(0.2f, 0.3f, 0.44f, 0.65f, 0.98f).flatMap { s ->
        listOf(-1f, 1f).map { sd -> Arch(540f + sd * (74f + 366f * s), hz + 24f + 380f * s, 176f * s, 470f * s, s) }
    }

    private fun ax(a: Arch, u: Float) = a.x + (u * 2f - 1f) * a.w
    private fun ay(a: Arch, u: Float): Float { val v = u * 2f - 1f; return a.y - a.h * (1f - v * v * v * v * 0.55f - v * v * 0.45f) }

    private val lamps: List<Lamp> = arches.flatMapIndexed { j, a -> val n = if (a.s > 0.6f) 11 else if (a.s > 0.4f) 9 else 7; List(n) { i -> val u = 0.07f + 0.86f * i / (n - 1f); Lamp(ax(a, u), ay(a, u), a.s * 1.05f, j * 1.7f + i * 2.3f) } }

    /** Deyas lining the way on both sides. */
    private val way: List<Lamp> = List(28) { i -> val u = (i / 2) / 13f; val s = 0.16f + u * u * 0.8f; val sd = if (i % 2 == 0) -1f else 1f; Lamp(540f + sd * (46f + 330f * s), hz + 22f + 400f * s, s, i * 1.9f) }

    private fun clay(k: Sk, x: Float, y: Float, s: Float) {
        k.fs(k.lin(x, y, x, y + 24f * s, 0f to hex(0xa8582c), 1f to hex(0x4a2010))); k.beginPath(); k.moveTo(x - 30f * s, y); k.quadTo(x - 22f * s, y + 24f * s, x, y + 24f * s); k.quadTo(x + 22f * s, y + 24f * s, x + 30f * s, y); k.fill()
        k.fs(hex(0xd98446)); ell(k, x, y, 30f * s, 6f * s); k.fs(hex(0xffce78)); ell(k, x, y + 0.6f * s, 22f * s, 3.6f * s)
    }

    private fun mandir(k: Sk) = k.saved {
        k.translate(540f, hz + 18f); k.scale(1.12f)
        k.op = Op.LIGHTER; glow(k, 0f, -60f, 260f, rgb(255, 160, 80), 0.5f); k.op = Op.OVER
        val wall = k.lin(0f, -150f, 0f, 10f, 0f to hex(0x6a4a70), 1f to hex(0xf0b070))
        k.fs(wall); k.fillRect(-104f, -52f, 208f, 60f); k.fillRect(-46f, -78f, 92f, 86f)
        for (d in arrayOf(floatArrayOf(0f, -78f, 1.35f), floatArrayOf(-78f, -52f, 0.72f), floatArrayOf(78f, -52f, 0.72f))) {
            val s = d[2]
            k.fs(k.lin(d[0] - 30f * s, 0f, d[0] + 30f * s, 0f, 0f to hex(0xb0708a), 0.45f to hex(0xf2c0a0), 1f to hex(0x6a4470)))
            k.beginPath(); k.moveTo(d[0] - 26f * s, d[1]); k.bezTo(d[0] - 44f * s, d[1] - 36f * s, d[0] - 12f * s, d[1] - 48f * s, d[0], d[1] - 72f * s); k.bezTo(d[0] + 12f * s, d[1] - 48f * s, d[0] + 44f * s, d[1] - 36f * s, d[0] + 26f * s, d[1]); k.fill()
            k.fs(hex(0xffd27a)); k.fillRect(d[0] - 1.4f, d[1] - 94f * s, 2.8f, 24f * s); k.dot(d[0], d[1] - 82f * s, 3.4f * s); k.fillRect(d[0] - 30f * s, d[1] - 2f, 60f * s, 4f)
        }
        k.fs(hex(0xfff0be)); for (i in -4..4) { val x = i * 22f; val h = if (i == 0) 34f else 22f; k.beginPath(); k.moveTo(x - 7f, 6f); k.lineTo(x - 7f, 6f - h * 0.7f); k.quadTo(x, 6f - h * 1.3f, x + 7f, 6f - h * 0.7f); k.lineTo(x + 7f, 6f); k.fill() }
        k.fs(hex(0x7a4a50)); k.fillRect(-118f, 6f, 236f, 5f); k.fillRect(-128f, 11f, 256f, 5f)
    }

    private fun back(k: Sk) {
        val r = Rnd(41)
        k.fs(k.lin(0f, 0f, 0f, hz, 0f to hex(0x04051a), 0.5f to hex(0x0b1036), 0.82f to hex(0x261d50), 1f to hex(0x6a3a58))); k.fillRect(0f, 0f, SW, hz + 60f)
        for (i in 0 until 480) { val y = r.f() * hz; val b = r.f(); k.fs(rgba(235, 238, 255, (1f - y / (hz + 100f)) * (0.2f + b * 0.75f))); k.dot(r.f() * SW, y, 0.6f + b * b * 2.2f) }
        k.saved { k.op = Op.LIGHTER; k.translate(540f, hz + 20f); k.scale(1f, 0.36f); glow(k, 0f, 0f, 760f, rgb(255, 140, 70), 0.55f) }
        k.fs(hex(0x1d1840)); k.fill(ridge(hz - 60f, 62f, 12, 0.005f)); k.fs(hex(0x140f2c)); k.fill(ridge(hz - 6f, 16f, 19, 0.012f))
        k.fs(k.lin(0f, hz, 0f, SH, 0f to hex(0x4a2a3c), 0.1f to hex(0x42262e), 0.38f to hex(0x23141d), 0.75f to hex(0x0c070c), 1f to hex(0x060407))); k.fillRect(0f, hz + 8f, SW, SH)
        // the way up to the mandir, swept and lit
        k.fs(k.lin(0f, hz, 0f, 1700f, 0f to rgba(255, 190, 120, .5f), 0.4f to rgba(220, 140, 90, .26f), 1f to rgba(200, 120, 80, 0f))); k.blurred(8f) { k.beginPath(); k.moveTo(500f, hz + 24f); k.lineTo(580f, hz + 24f); k.bezTo(660f, 1260f, 820f, 1440f, 960f, 1700f); k.lineTo(120f, 1700f); k.bezTo(260f, 1440f, 420f, 1260f, 500f, hz + 24f); k.fill() }
        mandir(k)
        // jhandi: prayer flags on their bamboo poles
        for ((i, x) in floatArrayOf(348f, 376f, 404f, 676f, 704f, 732f).withIndex()) {
            val top = hz - 190f - (i % 3) * 26f
            k.ss(hex(0x8a6a48)); k.lw = 3f; k.line(x, hz + 24f, x + 2f, top)
            k.fs(intArrayOf(hex(0xd83a3a), hex(0xf2b43c), hex(0xe8e0e4), hex(0xf2b43c), hex(0xd83a3a), hex(0xd86aa0))[i]); k.beginPath(); k.moveTo(x + 2f, top); k.quadTo(x + 22f, top - 4f, x + 44f, top + 14f); k.quadTo(x + 22f, top + 18f, x + 2f, top + 30f); k.fill()
        }
        for (i in 0 until 900) { val u = r.f(); val y = hz + 30f + u * u * 1100f; val s = 0.3f + u; k.fs(if (i % 3 == 0) rgba(10, 4, 8, .22f) else rgba(255, 176, 116, (.13f * (1f - u)).coerceAtLeast(.02f))); ell(k, r.f() * SW, y, (5f + r.f() * 20f) * s, 1.4f * s + 0.4f) }
        rangoli(k)
        // the bent bamboo, split and jointed
        k.cap = Paint.Cap.ROUND
        for (a in arches) {
            for (pass in 0..1) {
                k.ss(if (pass == 0) hex(0x3a2a14) else hex(0xc89c52)); k.lw = (if (pass == 0) 13f else 7f) * a.s
                k.beginPath(); for (i in 0..36) { val u = i / 36f; val o = if (pass == 0) 0f else -2f * a.s; if (i == 0) k.moveTo(ax(a, u), ay(a, u) + o) else k.lineTo(ax(a, u), ay(a, u) + o) }; k.stroke()
            }
            k.fs(hex(0x4a3418)); for (i in 1 until 12) k.dot(ax(a, i / 12f), ay(a, i / 12f), 5f * a.s)
        }
        for (l in way) clay(k, l.x, l.y, l.s * 0.9f); for (l in lamps) clay(k, l.x, l.y, l.s * 0.74f)
    }

    /** Coloured powder laid out in petals on the ground, seen at a slant. */
    private fun rangoli(k: Sk) = k.saved {
        k.translate(540f, 1652f); k.scale(1f, 0.27f)
        val cols = intArrayOf(0xd83a5a, 0xf2a83c, 0xe86a2c, 0x3aa08a, 0xf4e6d0, 0x8a4ab0)
        for ((j, ring) in arrayOf(floatArrayOf(330f, 24f, 74f, 0f), floatArrayOf(262f, 16f, 92f, 1f), floatArrayOf(176f, 12f, 88f, 2f)).withIndex()) {
            val n = ring[1].toInt()
            for (i in 0 until n) { val a = i * 2f * PIF / n + j * 0.13f; val c = cols[(j * 2 + i % 2) % 6]; k.saved { k.rotate(a); k.fs(withA(hex(c), 0.62f)); leaf(k, ring[0] - ring[2], 0f, ring[2], ring[0] * PIF / n * 1.55f, 0f); k.fs(withA(hex(0xfff0d8), 0.5f)); leaf(k, ring[0] - ring[2] * 0.8f, 0f, ring[2] * 0.5f, 6f, 0f) } }
            k.ss(withA(hex(0xfff0d8), 0.6f)); k.lw = 5f; k.beginPath(); k.arc(0f, 0f, ring[0] - ring[2] - 4f, 0f, 2f * PIF); k.stroke()
        }
        for (i in 0 until 48) { val a = i * 2f * PIF / 48f; k.fs(withA(hex(if (i % 2 == 0) 0xfff0d8 else 0xf2a83c), 0.7f)); k.dot(cosf(a) * 350f, sinf(a) * 350f, 7f) }
    }

    // ---- the mother and child, lit by the flame between them ----

    private val family: Layer get() = cached("family", 640f, 380f) { k ->
        val warm = rgb(255, 206, 130)
        k.draw(litFigure(640f, 380f, min(1f, px), listOf(Rim(0f, 6f, rgb(255, 150, 90), 0.3f), Rim(0f, 2.4f, warm, 0.55f))) { paintFamily(it) }, 0f, 0f)
    }

    private fun paintFamily(k: Sk) {
        val fx = 330f
        val fy = 250f
        fun cloth(a: Int, b: Int, c: Int) = k.rad(fx, fy, 20f, 330f, 0f to hex(a), 0.4f to hex(b), 1f to hex(c))
        val skin = k.rad(fx, fy, 10f, 260f, 0f to hex(0xf0a868), 0.45f to hex(0xa86440), 1f to hex(0x4a281e))
        val sari = cloth(0xff7a88, 0xc02c58, 0x4a1032)
        val dark = hex(0x170c14)
        // she sits back on her heels, the sari spreading round her
        k.fs(sari); k.beginPath(); k.moveTo(128f, 132f); k.bezTo(88f, 160f, 74f, 220f, 72f, 268f); k.bezTo(60f, 310f, 24f, 336f, 14f, 362f); k.quadTo(150f, 374f, 290f, 362f); k.bezTo(300f, 340f, 286f, 312f, 250f, 300f); k.bezTo(214f, 284f, 206f, 240f, 206f, 196f); k.bezTo(204f, 150f, 180f, 126f, 160f, 122f); k.fill()
        for (i in 0 until 7) { k.ss(if (i % 2 == 0) rgba(40, 6, 26, .4f) else rgba(255, 150, 150, .22f)); k.lw = 5f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(118f + i * 14f, 262f + i * 5f); k.quadTo(90f + i * 26f, 318f, 50f + i * 34f, 358f); k.stroke() }
        k.ss(hex(0xf4bc58)); k.lw = 7f; k.beginPath(); k.moveTo(18f, 358f); k.quadTo(150f, 369f, 288f, 358f); k.stroke()
        // neck and face in profile, looking down at the light
        k.fs(skin); limb(k, 164f, 146f, 15f, 172f, 116f, 12f)
        k.beginPath(); k.moveTo(150f, 62f); k.quadTo(184f, 48f, 202f, 70f); k.quadTo(206f, 82f, 207f, 88f); k.lineTo(217f, 102f); k.quadTo(216f, 107f, 208f, 107f); k.quadTo(212f, 113f, 207f, 117f); k.quadTo(208f, 126f, 196f, 128f); k.quadTo(172f, 128f, 160f, 110f); k.fill()
        k.fs(dark); k.beginPath(); k.moveTo(200f, 66f); k.quadTo(172f, 62f, 168f, 92f); k.quadTo(166f, 112f, 152f, 120f); k.quadTo(126f, 100f, 138f, 64f); k.quadTo(166f, 34f, 200f, 66f); k.fill(); k.dot(136f, 114f, 21f)
        k.ss(dark); k.lw = 2.6f; k.beginPath(); k.moveTo(190f, 91f); k.quadTo(197f, 95f, 203f, 92f); k.moveTo(188f, 80f); k.quadTo(196f, 76f, 203f, 80f); k.stroke(); k.fs(hex(0xd02840)); k.dot(203f, 73f, 2.6f); k.ss(hex(0x9a2c38)); k.lw = 3f; k.line(201f, 113f, 208f, 111f)
        k.fs(hex(0xffd070)); k.dot(168f, 112f, 4.5f); k.dot(168f, 121f, 3f)
        // jasmine in her hair
        for (i in 0 until 7) { val a = 0.6f + i * 0.5f; k.fs(hex(0xfff2dc)); k.dot(136f + cosf(a) * 20f, 114f + sinf(a) * 20f, 4.6f) }
        // the end of the sari over her shoulder
        k.fs(cloth(0xff98a0, 0xd8406a, 0x6a1840)); k.beginPath(); k.moveTo(186f, 140f); k.bezTo(150f, 128f, 118f, 140f, 104f, 176f); k.bezTo(84f, 230f, 70f, 280f, 52f, 330f); k.lineTo(94f, 338f); k.bezTo(110f, 280f, 130f, 220f, 204f, 214f); k.fill()
        k.ss(hex(0xf4bc58)); k.lw = 5f; k.beginPath(); k.moveTo(204f, 212f); k.bezTo(130f, 220f, 112f, 280f, 95f, 336f); k.lineTo(54f, 328f); k.stroke()
        // blouse sleeve, arm and hand with bangles
        k.fs(cloth(0xffd080, 0xc87830, 0x6a3018)); limb(k, 182f, 164f, 20f, 208f, 204f, 16f)
        k.fs(skin); limb(k, 208f, 206f, 12.5f, 232f, 246f, 10f, 294f, 262f, 7f); limb(k, 290f, 262f, 7.5f, 312f, 268f, 5f)
        k.ss(hex(0xffdc88)); k.lw = 3.4f; for (i in 0 until 3) k.line(270f + i * 7f, 247f + i * 2f, 268f + i * 7f, 267f + i * 2f)
        // the child, kneeling up, both hands round the flame
        k.fs(cloth(0xfff0b0, 0xe8a838, 0x7a4418)); k.beginPath(); k.moveTo(446f, 194f); k.bezTo(486f, 196f, 502f, 230f, 500f, 270f); k.bezTo(504f, 310f, 520f, 340f, 522f, 362f); k.lineTo(404f, 362f); k.bezTo(396f, 320f, 412f, 260f, 420f, 214f); k.quadTo(428f, 196f, 446f, 194f); k.fill()
        k.ss(rgba(120, 60, 16, .5f)); k.lw = 4f; k.beginPath(); k.moveTo(470f, 240f); k.quadTo(476f, 300f, 492f, 356f); k.moveTo(446f, 260f); k.quadTo(440f, 310f, 444f, 358f); k.stroke(); k.ss(hex(0xd8405a)); k.lw = 5f; k.beginPath(); k.moveTo(405f, 358f); k.lineTo(521f, 358f); k.stroke()
        k.fs(cloth(0xfff4dc, 0xd8bc94, 0x6a4a3c)); limb(k, 424f, 350f, 15f, 500f, 348f, 16f, 548f, 356f, 9f); k.fs(skin); limb(k, 552f, 358f, 7f, 574f, 361f, 4.5f)
        k.fs(skin); limb(k, 446f, 200f, 10f, 444f, 180f, 9f)
        k.beginPath(); k.moveTo(470f, 132f); k.quadTo(440f, 112f, 420f, 136f); k.quadTo(414f, 148f, 414f, 154f); k.lineTo(405f, 165f); k.quadTo(406f, 169f, 413f, 169f); k.quadTo(410f, 175f, 414f, 179f); k.quadTo(414f, 188f, 426f, 189f); k.quadTo(452f, 190f, 466f, 172f); k.fill()
        k.fs(dark); k.beginPath(); k.moveTo(420f, 138f); k.quadTo(446f, 136f, 450f, 158f); k.quadTo(454f, 176f, 466f, 180f); k.quadTo(490f, 162f, 480f, 128f); k.quadTo(450f, 98f, 420f, 138f); k.fill()
        k.fs(skin); k.oval(454f, 164f, 6f, 8f); k.ss(dark); k.lw = 2.6f; k.beginPath(); k.moveTo(418f, 155f); k.quadTo(424f, 159f, 431f, 156f); k.stroke(); k.ss(hex(0x8a3428)); k.lw = 2.6f; k.beginPath(); k.moveTo(414f, 174f); k.quadTo(419f, 178f, 425f, 175f); k.stroke()
        k.fs(cloth(0xfff0b0, 0xe8a838, 0x7a4418)); limb(k, 438f, 220f, 17f, 414f, 256f, 13f)
        k.fs(skin); limb(k, 412f, 258f, 9f, 392f, 272f, 7.5f, 352f, 268f, 5.5f)
    }

    /** One clay deya up close: a bowl pinched to a lip where the wick lies, painted dots, ghee shining inside. */
    private fun big(k: Sk) {
        k.fs(k.lin(0f, 20f, 0f, 134f, 0f to hex(0xe08a50), 0.35f to hex(0xa85228), 0.75f to hex(0x6a2e16), 1f to hex(0x32140c)))
        k.beginPath(); k.moveTo(18f, 40f); k.bezTo(30f, 110f, 80f, 136f, 124f, 136f); k.lineTo(196f, 136f); k.bezTo(236f, 132f, 270f, 96f, 306f, 30f); k.quadTo(160f, 76f, 18f, 40f); k.fill()
        k.fs(rgba(255, 190, 130, .25f)); k.beginPath(); k.moveTo(34f, 58f); k.bezTo(44f, 100f, 80f, 122f, 104f, 126f); k.bezTo(76f, 104f, 62f, 82f, 58f, 62f); k.fill()
        // the rim, drawn out to its lip on the right
        k.fs(hex(0xf0a464)); k.beginPath(); k.moveTo(18f, 40f); k.bezTo(20f, 14f, 120f, 6f, 200f, 14f); k.bezTo(250f, 18f, 286f, 22f, 306f, 28f); k.bezTo(284f, 46f, 240f, 64f, 170f, 68f); k.bezTo(90f, 70f, 22f, 62f, 18f, 40f); k.fill()
        k.fs(hex(0x5a2412)); k.beginPath(); k.moveTo(34f, 40f); k.bezTo(38f, 22f, 120f, 15f, 196f, 22f); k.bezTo(242f, 26f, 270f, 27f, 288f, 30f); k.bezTo(266f, 44f, 230f, 57f, 168f, 60f); k.bezTo(96f, 62f, 38f, 56f, 34f, 40f); k.fill()
        k.fs(k.rad(270f, 32f, 4f, 230f, 0f to hex(0xfff0b8), 0.35f to hex(0xf0a040), 1f to hex(0x8a4018))); k.beginPath(); k.moveTo(48f, 43f); k.bezTo(54f, 30f, 120f, 25f, 192f, 29f); k.bezTo(238f, 30f, 262f, 31f, 276f, 33f); k.bezTo(252f, 44f, 226f, 52f, 166f, 55f); k.bezTo(100f, 57f, 52f, 54f, 48f, 43f); k.fill()
        k.ss(hex(0xf4ead2)); k.lw = 7f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(176f, 42f); k.quadTo(230f, 44f, 278f, 27f); k.stroke(); k.fs(hex(0x24140c)); k.dot(281f, 25f, 5f)
        for (i in 0 until 12) { val u = i / 11f; val x = 50f + u * 210f; val y = 84f + sinf(u * PIF) * 9f - u * 8f; k.fs(if (i % 2 == 0) hex(0xfff0c8) else hex(0xf0b040)); k.dot(x, y, 5.4f) }
        k.ss(hex(0xf6d9a0)); k.lw = 3.2f; k.beginPath(); for (i in 0..44) { val u = i / 44f; val x = 70f + u * 170f; val y = 106f + sinf(u * PIF) * 6f - u * 6f + sinf(u * PIF * 12f) * 4f; if (i == 0) k.moveTo(x, y) else k.lineTo(x, y) }; k.stroke()
    }

    private fun lit(k: Sk, l: Lamp, t: Float, size: Float, lift: Float) {
        val f = (0.84f + 0.16f * sinf(t * 8f + l.ph) * sinf(t * 5.1f + l.ph * 2f)) * (1f + 0.45f * lift)
        val h = 48f * l.s * size * f
        k.draw(flameSprite, l.x - h * 0.24f + sinf(t * 2.4f + l.ph) * l.s * 2f, l.y - h * 0.94f, h * 0.48f, h)
    }

    /** A firework far off over the hills: [i] of three, each opening in its turn. */
    private fun firework(k: Sk, t: Float, i: Int) {
        val c = fmod(t + i * 4.3f, 13f)
        if (c > 3.4f) return
        val n = ((t + i * 4.3f) / 13f).toInt()
        val x = 200f + fmod(n * 337f + i * 260f, 700f)
        val y = 690f + fmod(n * 91f + i * 70f, 150f)
        val l = spark[(i + n) % 3]
        if (c < 0.8f) { val u = c / 0.8f; k.light(l, x, lerp(hz - 60f, y, ease(u)), 12f, 0.7f); return }
        val u = (c - 0.8f) / 2.6f
        val spread = 120f * (1f - (1f - u) * (1f - u) * (1f - u))
        val c2 = intArrayOf(rgb(255, 206, 130), rgb(255, 150, 170), rgb(170, 220, 255))[(i + n) % 3]
        k.light(l, x, y, 190f * (1f - u * 0.3f), 0.6f * (1f - u) * (1f - u))
        k.cap = Paint.Cap.ROUND
        for (j in 0 until 42) {
            val ring = floatArrayOf(1f, 0.68f, 0.36f)[j % 3]
            val a = j * 2f * PIF / 42f + (j % 3) * 0.05f
            val d = spread * ring
            val tail = d * (0.62f + 0.34f * u)
            val fall = u * u * 46f
            k.ss(withA(c2, (1f - u) * 0.75f)); k.lw = 2.6f; k.line(x + cosf(a) * tail, y + sinf(a) * tail * 0.95f + fall * 0.6f, x + cosf(a) * d, y + sinf(a) * d * 0.95f + fall)
            k.light(l, x + cosf(a) * d, y + sinf(a) * d * 0.95f + fall, 12f, (1f - u) * (0.75f + 0.25f * sinf(t * 20f + j)))
        }
    }

    override fun draw(k: Sk, t: Float) {
        val w = if (waking >= 0f) sinf(PIF * (waking / QuoteWake.SECONDS).coerceIn(0f, 1f)) else 0f
        k.draw(cached("back", SW, SH) { back(it) }, 0f, 0f)
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 3) firework(k, t, i)
            for (l in way) k.light(gold, l.x, l.y - 8f * l.s, 96f * l.s, 0.45f + 0.2f * w)
            for (l in lamps) k.light(gold, l.x, l.y - 12f * l.s, 92f * l.s, 0.38f + 0.07f * sinf(t * 6f + l.ph) + 0.25f * w)
        }
        for (l in way) lit(k, l, t, 0.85f, w)
        for (l in lamps) lit(k, l, t, 0.78f, w)
        // the two of them, and the flame between their hands
        val f = 0.9f + 0.1f * sinf(t * 7f) * sinf(t * 4.7f)
        k.saved { k.op = Op.LIGHTER; k.translate(546f, 1520f); k.scale(1f, 0.3f); k.light(gold, 0f, 0f, 460f * f, 0.55f + 0.2f * w) }
        k.saved {
            k.translate(546f, 1530f); k.scale(0.86f); k.translate(-330f, -366f)
            k.fs(rgba(6, 2, 6, .5f)); ell(k, 300f, 364f, 300f, 12f)
            k.draw(family, 0f, 0f)
            clay(k, 332f, 262f, 0.95f)
            k.op = Op.LIGHTER; k.light(gold, 332f, 236f, 210f * f, 0.7f + 0.2f * w); k.op = Op.OVER
            val h = 56f * f * (1f + 0.4f * w); k.draw(flameSprite, 332f - h * 0.25f + sinf(t * 2.3f) * 1.5f, 262f - h * 0.95f, h * 0.5f, h)
        }
        // the three deyas nearest us, and their light on the ground
        for ((i, d) in NEAR.withIndex()) {
            val g = (0.9f + 0.1f * sinf(t * 7f + i * 2f) * sinf(t * 4.3f + i)) * (1f + 0.3f * w)
            val s = d[2]
            k.saved { k.op = Op.LIGHTER; k.translate(d[0], d[1] + 100f * s); k.scale(1f, 0.26f); glow(k, 0f, 0f, 380f * s * g, rgb(255, 140, 50), 0.42f) }
            k.fs(rgba(8, 3, 6, .5f)); ell(k, d[0], d[1] + 102f * s, 110f * s, 9f * s)
            k.saved {
                k.translate(d[0], d[1]); k.scale(s * d[3], s); k.translate(-160f, -30f); k.draw(cached("deya", 330f, 150f, 1.2f) { big(it) }, 0f, 0f)
                k.op = Op.LIGHTER; k.light(gold, 280f, -20f, 230f * g, 0.6f); k.op = Op.OVER
                val h = 118f * g; k.draw(flameSprite, 281f - h * 0.25f + sinf(t * 2.2f + i) * 3f, 26f - h * 0.93f, h * 0.5f, h)
            }
        }
        k.saved { k.op = Op.LIGHTER; for (i in 0 until 18) { val p = fmod(t * 0.05f + i * 0.061f, 1f); k.light(gold, fmod(i * 197f + sinf(t * 0.3f + i) * 40f, SW), 1300f - p * 700f, 9f, sinf(p * PIF) * 0.7f) } }
        vignette(k, 0.35f)
    }

    private companion object {
        /** Where the near deyas sit: x, y, size, and which way the lip points. */
        val NEAR = arrayOf(floatArrayOf(196f, 1610f, 0.72f, -1f), floatArrayOf(884f, 1610f, 0.72f, 1f), floatArrayOf(540f, 1652f, 0.86f, 1f))
    }
}
