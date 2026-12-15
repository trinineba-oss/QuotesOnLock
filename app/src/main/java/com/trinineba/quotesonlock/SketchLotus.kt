package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max

/**
 * "Lotus pond at dawn": a still pond at sunrise. A lotus opens over about fifteen seconds, stays open, and closes
 * again; mist drifts over the water, drops ring the surface, koi turn slowly under it, dew glints on the pads and a
 * dragonfly darts across now and then. Drawn entirely in code.
 */
internal class LotusScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = lotusWake(k, u)

    override val still = 22f

    private val HOR = 300f
    private val SX = 212f

    private class Ring(val n: Int, val len: Float, val wid: Float, val lean: Float, val c0: Int, val c1: Int, val order: FloatArray)

    private fun ring(n: Int, len: Float, wid: Float, lean: Float, c0: Int, c1: Int): Ring {
        val a = FloatArray(n) { it / n.toFloat() * TAU + n * .3f }.sortedBy { sinf(it) }.toFloatArray()
        return Ring(n, len, wid, lean, hex(c0), hex(c1), a)
    }

    private val rings = arrayOf(
        ring(8, 26f, 11f, 1.25f, 0xf6c7d3, 0xe36d93),
        ring(7, 24f, 10f, .85f, 0xfbd9e2, 0xec88a8),
        ring(5, 21f, 9f, .42f, 0xfff0f3, 0xf39fb9),
    )
    private val ripples = arrayOf(floatArrayOf(0f, 112f, 398f, 9f), floatArrayOf(1f, 220f, 590f, 13f), floatArrayOf(2f, 70f, 360f, 17f), floatArrayOf(3f, 250f, 380f, 11f))
    private val dew = floatArrayOf(138f, 408f, 170f, 404f, 92f, 393f, 62f, 562f, 238f, 600f, 146f, 630f, 272f, 542f, 216f, 388f)
    private val wings = floatArrayOf(2f, -1f, 2f, 1f, -1f, -1f, -1f, 1f)

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(back(), 0f, 0f, MW, MH)
        // the sun's path glitters
        for (i in 0 until 40) {
            val y = HOR + 4f + hash1(i.toFloat()) * 120f
            val w = 2f + hash1(i + 9f) * 8f * (1f + (y - HOR) / 60f)
            val a = max(0f, sinf(t * (1.5f + hash1(i + 3f) * 2f) + i * 2.1f)) * .7f
            k.fs(rgba(255, 245, 220, a)); k.fillRect(SX + (hash1(i + 5f) - .5f) * (16f + (y - HOR) * .4f) - w / 2f, y, w, .8f)
        }
        // soft beams from the low sun, slowly breathing
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 7) {
                val a = PIF + .25f + i * .32f + sinf(t * .05f + i) * .03f
                val w = .05f + hash1(i.toFloat()) * .05f
                val al = .016f + .014f * sinf(t * .3f + i * 1.7f)
                k.fs(k.rad(SX, HOR - 4f, 10f, 260f, 0f to rgba(255, 230, 190, al * 2f), 1f to rgba(255, 230, 190, 0f)))
                k.beginPath(); k.moveTo(SX, HOR - 4f); k.arc(SX, HOR - 4f, 260f, a - w, a + w); k.closePath(); k.fill()
            }
        }
        val m = mist()
        k.saved { k.alpha = .9f; k.draw(m, -fmod(t * 3f, MW), HOR - 22f, MW * 2f, 60f) }
        k.saved { k.alpha = .7f; k.draw(m, -fmod(t * 5f + 140f, MW), 500f, MW * 2f, 60f) }
        // rings from falling drops
        k.lw = .8f
        for (r in ripples) {
            val q = fmod(t + r[0] * 3.3f, r[3])
            if (q > 5f) continue
            for (j in 0 until 3) {
                val u = q - j * .5f
                if (u < 0f) continue
                val rr = 2f + u * 9f
                val sy = .22f + (r[2] - HOR) / 400f * .3f
                k.ss(rgba(255, 240, 230, (1f - u / 5f) * .45f))
                k.beginPath(); k.ellipse(r[1], r[2], rr, rr * sy, 0f, 0f, TAU); k.stroke()
            }
        }
        // the lotus opens, stays, and closes again
        val c = fmod(t + 6f, 48f)
        val op = sstep(2f, 17f, c) * (1f - sstep(34f, 46f, c))
        k.saved { k.alpha = .25f; k.translate(150f, 725f); k.scale(1f, -.5f); lotus(k, 0f, 400f, 1.65f, op) }
        lotus(k, 150f + sinf(t * .6f) * .6f, 396f, 1.65f, op)
        k.fs(k.rad(150f, 372f, 0f, 64f, 0f to rgba(255, 220, 230, .15f + .2f * op), 1f to rgba(255, 220, 230, 0f))); k.fillRect(80f, 306f, 140f, 110f)
        // two koi turning slowly under the water below the card
        for (j in 0 until 2) {
            val a = t * (if (j == 1) -.11f else .085f) + j * 2.6f
            val x = 150f + cosf(a) * 95f
            val y = 522f + sinf(a) * 26f
            val dir = if (j == 1) -1f else 1f
            val hd = atan2(cosf(a) * 26f * dir, -sinf(a) * 95f * dir)
            val wag = sinf(t * 4f + j) * .35f
            k.saved {
                k.translate(x, y); k.scale(1f, .55f); k.rotate(hd); k.alpha = .55f
                k.fs(if (j == 1) hex(0xf4f0e8) else hex(0xf08a3a)); k.beginPath(); k.ellipse(0f, 0f, 13f, 4.5f, 0f, 0f, TAU); k.fill()
                k.saved {
                    k.translate(-12f, 0f); k.rotate(wag)
                    k.beginPath(); k.moveTo(0f, 0f); k.lineTo(-9f, -5f); k.lineTo(-7f, 0f); k.lineTo(-9f, 5f); k.closePath(); k.fill()
                }
                k.fs(if (j == 1) hex(0xe0482a) else hex(0xfff2e0)); k.beginPath(); k.ellipse(3f, -1f, 4f, 2f, .3f, 0f, TAU); k.fill()
            }
        }
        // a second bud below the card
        lotus(k, 108f, 512f, .62f, .08f + .06f * sinf(t * .3f))
        // dew on the pads, catching the light
        for (i in 0 until 8) {
            val x = dew[i * 2]
            val y = dew[i * 2 + 1]
            val tw = max(0f, sinf(t * (.8f + hash1(i.toFloat()) * .8f) + i * 2.3f))
            k.fs(rgba(255, 255, 250, .35f + .6f * tw)); k.dot(x, y, .9f)
            if (tw > .8f) { k.ss(rgba(255, 255, 250, (tw - .8f) * 2f)); k.lw = .4f; k.line(x - 3f, y, x + 3f, y); k.line(x, y - 3f, x, y + 3f) }
        }
        // pollen glinting over the open flower
        for (i in 0 until 14) {
            val q = fmod(t * .12f + hash1(i.toFloat()), 1f)
            val x = 150f + (hash1(i + 4f) - .5f) * 40f + sinf(t * .7f + i) * 4f
            k.fs(rgba(255, 230, 150, sinf(q * PIF) * .7f * op)); k.fillRect(x, 372f - q * 60f, 1f, 1f)
        }
        // a dragonfly darts across now and then, pausing to hover
        val dc = fmod(t + 8f, 26f)
        if (dc < 9f) {
            val qq = dc / 9f
            val e = if (qq < .4f) sstep(0f, .4f, qq) * .45f else if (qq < .6f) .45f + (qq - .4f) * .1f else .47f + sstep(.6f, 1f, qq) * .53f
            val x = -20f + e * 340f
            val y = 352f - sinf(qq * TAU) * 14f + sinf(t * 9f) * .8f
            k.saved {
                k.translate(x, y)
                k.ss(rgba(40, 60, 90, .9f)); k.lw = 1.3f; k.line(-9f, 0f, 5f, 0f)
                k.fs(rgba(40, 70, 110, 1f)); k.dot(6f, 0f, 1.6f)
                val fl = sinf(t * 60f) * .5f + .5f
                k.fs(rgba(230, 240, 255, .35f + .25f * fl))
                for (w in 0 until 4) {
                    val ox = wings[w * 2]
                    val sy = wings[w * 2 + 1]
                    k.beginPath(); k.ellipse(ox, sy * (3f + fl), 5.5f, 1.6f, sy * (.5f + fl * .3f), 0f, TAU); k.fill()
                }
            }
        }
        k.draw(overlay(), 0f, 0f, MW, MH)
    }

    private fun petal(k: Sk, x: Float, y: Float, len: Float, wid: Float, ang: Float, c0: Int, c1: Int, a: Float) {
        k.saved {
            k.translate(x, y); k.rotate(ang)
            k.alpha *= a
            k.fs(k.lin(0f, 0f, 0f, -len, 0f to c0, 1f to c1))
            k.beginPath(); k.moveTo(0f, 0f)
            k.bezTo(-wid, -len * .25f, -wid * .8f, -len * .8f, 0f, -len); k.bezTo(wid * .8f, -len * .8f, wid, -len * .25f, 0f, 0f); k.fill()
            k.ss(rgba(200, 80, 120, .35f)); k.lw = .5f; k.line(0f, -2f, 0f, -len * .85f)
        }
    }

    /** A ring of petals, each leaning out by the opening [o]; drawn back to front. */
    private fun lotus(k: Sk, x: Float, y: Float, s: Float, o: Float) {
        k.saved {
            k.translate(x, y); k.scale(s)
            for (rg in rings) for (a in rg.order) {
                val lean = rg.lean * o + .08f
                val side = cosf(a)
                val depth = sinf(a)
                val len = rg.len * (1f - abs(depth) * lean * .25f)
                petal(k, side * 2.5f * o, depth * 3f * o, len, rg.wid * (.7f + .3f * o), side * lean, rg.c0, rg.c1, if (depth < 0f) .92f else 1f)
            }
            if (o > .35f) k.saved {
                k.alpha *= sstep(.35f, .8f, o)
                k.fs(hex(0xf3c74a)); k.beginPath(); k.ellipse(0f, -7f, 6f, 3.2f, 0f, 0f, TAU); k.fill()
                k.fs(hex(0xc99a2a))
                for (i in 0 until 7) { val a = i / 7f * TAU; k.dot(cosf(a) * 3.4f, -7f + sinf(a) * 1.6f, .7f) }
                k.ss(rgba(255, 220, 120, .9f)); k.lw = .6f
                for (i in 0 until 18) { val a = i / 18f * TAU; k.line(cosf(a) * 6f, -7f + sinf(a) * 3f, cosf(a) * 8.5f, -9f + sinf(a) * 3.5f) }
            }
        }
    }

    private fun trees(g: Sk, base: Float, amp: Float, col: Int, seed: Int) {
        val r = Rnd(seed)
        g.fs(col); g.beginPath(); g.moveTo(0f, HOR + 1f)
        var x = 0f
        while (x <= MW) {
            val y = base - amp * (.5f + .5f * sinf(x / 31f + seed)) - r.f() * amp * .5f - (if (r.f() < .05f) amp * 1.3f else 0f)
            g.lineTo(x, y)
            x += 3f
        }
        g.lineTo(MW, HOR + 1f); g.fill()
    }

    private fun pad(g: Sk, x: Float, y: Float, r: Float, rot: Float, tone: Float) {
        val sy = .22f + (y - HOR) / 400f * .3f
        g.saved {
            g.translate(x, y); g.scale(1f, sy); g.rotate(rot)
            g.fs(rgba(20, 40, 30, .35f)); g.dot(1.5f, 3f, r)
            g.fs(g.rad(-r * .15f, -r * .15f, 0f, r, 0f to rgbaC(90f + tone, 140f + tone, 80f + tone * .5f, 1f), 1f to rgbaC(40f + tone, 85f + tone, 55f, 1f)))
            g.beginPath(); g.moveTo(0f, 0f); g.arc(0f, 0f, r, .18f, 6.1f); g.closePath(); g.fill()
            g.ss(rgba(200, 230, 170, .25f)); g.lw = .6f / sy * .4f
            for (j in 0 until 7) { val a = .5f + j * .8f; g.line(0f, 0f, cosf(a) * r * .9f, sinf(a) * r * .9f) }
            g.ss(rgba(255, 220, 200, .35f)); g.lw = 1f / sy * .5f
            g.beginPath(); g.arc(0f, 0f, r, 3.4f, 5.2f); g.stroke()
        }
    }

    /** Dawn sky, the low sun, the treeline, the pond and its lily pads. */
    private fun back(): Layer = cached("bg", MW, MH, MOCK) { g ->
        val r = Rnd(19)
        g.fs(g.lin(0f, 0f, 0f, HOR, 0f to hex(0x41406e), .35f to hex(0x8a6c96), .65f to hex(0xe39a9a), .88f to hex(0xffc79a), 1f to hex(0xffe1b0)))
        g.fillRect(0f, 0f, MW, HOR)
        g.fs(g.rad(SX, HOR - 6f, 0f, 150f, 0f to rgba(255, 245, 215, .95f), .08f to rgba(255, 230, 180, .7f), .4f to rgba(255, 190, 150, .18f), 1f to rgba(255, 190, 150, 0f)))
        g.fillRect(0f, 100f, MW, HOR - 100f)
        g.fs(hex(0xfff8e8)); g.beginPath(); g.arc(SX, HOR - 4f, 11f, PIF, TAU); g.fill()
        for (i in 0 until 14) {
            val y = 150f + r.f() * 120f
            val x = r.f() * MW
            val l = 50f + r.f() * 90f
            val a = .1f + r.f() * .18f
            g.fs(g.lin(x - l / 2f, 0f, x + l / 2f, 0f, 0f to rgba(255, 200, 180, 0f), .5f to rgba(255, 205, 180, a), 1f to rgba(255, 200, 180, 0f)))
            g.beginPath(); g.ellipse(x, y, l / 2f, 1.5f + r.f() * 2.5f, 0f, 0f, TAU); g.fill()
        }
        trees(g, HOR - 3f, 7f, rgba(150, 100, 120, .55f), 3)
        trees(g, HOR, 6f, rgba(90, 60, 85, .8f), 5)
        g.fs(g.lin(0f, HOR, 0f, MH, 0f to hex(0xf1b59a), .12f to hex(0xc98a96), .4f to hex(0x6f5a80), 1f to hex(0x232846)))
        g.fillRect(0f, HOR, MW, MH - HOR)
        g.saved { g.translate(0f, HOR * 2f + 2f); g.scale(1f, -1f); g.alpha = .35f; trees(g, HOR, 6f, rgba(70, 45, 70, 1f), 5) }
        g.fs(g.lin(SX - 30f, 0f, SX + 30f, 0f, 0f to rgba(255, 230, 190, 0f), .5f to rgba(255, 235, 200, .35f), 1f to rgba(255, 230, 190, 0f)))
        g.fillRect(SX - 30f, HOR, 60f, 200f)
        for (i in 0 until 90) {
            val p = r.f()
            val y = HOR + 4f + p * p * 330f
            g.ss(rgba(255, 235, 215, .05f + .08f * (1f - p))); g.lw = .5f + p
            val x = r.f() * MW
            val l = 10f + p * 50f
            g.line(x - l / 2f, y, x + l / 2f, y)
        }
        val pads = floatArrayOf(
            150f, 402f, 44f, .4f, 10f, 86f, 392f, 16f, 2f, 0f, 214f, 386f, 13f, 4f, -10f, 40f, 352f, 10f, 1f, -5f, 260f, 346f, 9f, 3f, 0f,
            118f, 330f, 7f, 5f, -5f, 190f, 322f, 6f, 2f, 0f, 60f, 560f, 30f, 1.2f, 5f, 230f, 596f, 34f, 3.5f, 0f, 140f, 628f, 26f, 5.2f, 8f,
            270f, 540f, 18f, 2.4f, -6f, 24f, 618f, 20f, .5f, 0f, 180f, 548f, 14f, 4.4f, 4f,
        )
        var i = 0
        while (i < pads.size) { pad(g, pads[i], pads[i + 1], pads[i + 2], pads[i + 3], pads[i + 4]); i += 5 }
    }

    /** A soft vignette. */
    private fun overlay(): Layer = cached("ov", MW, MH, MOCK * .5f) { o ->
        o.fs(o.rad(MW / 2f, MH * .48f, MH * .3f, MH * .78f, 0f to rgba(30, 10, 30, 0f), 1f to rgba(30, 10, 30, .35f))); o.fillRect(0f, 0f, MW, MH)
    }

    /** A wide strip of soft mist that slides across the water. */
    private fun mist(): Layer = cached("mist", MW * 2f, 60f, MOCK * .5f) { m ->
        val r = Rnd(23)
        for (i in 0 until 60) {
            val x = r.f() * MW * 2f
            val y = 20f + r.f() * 20f
            val rr = 14f + r.f() * 26f
            m.saved {
                m.translate(x, y); m.scale(2.8f, .45f)
                m.fs(m.rad(0f, 0f, 0f, rr, 0f to rgba(255, 236, 230, .16f), 1f to rgba(255, 236, 230, 0f))); m.fillRect(-rr, -rr, rr * 2f, rr * 2f)
            }
        }
    }
}
