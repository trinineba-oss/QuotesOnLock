package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * "The Green Bartender": a classy cocktail bar after hours, with the Green Bartender logo (a martini glass with a
 * butterfly-pea flower over a lotus) glowing as a neon sign on the fluted back wall. The sign hums, GREEN stutters
 * now and then and the whole sign blooms every so often. Brass lamps sway with dust in their beams, light sweeps the
 * bottles, and on the marble counter a coupe of butterfly-pea gin turns from blue to violet when a drop of lime
 * falls in, beside a candle, a jigger, a shaker and a flute with bubbles, all mirrored faintly in the marble.
 * The room and the neon (with its lettering) ship as pictures; everything that moves is drawn here.
 */
internal class GreenBartenderScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = barWake(k, u)

    override val still = 6f

    private val TOP = 558f
    private val motes = Rnd(57).let { r -> FloatArray(26 * 4) { r.f() } }
    private val bubbles = Rnd(58).let { r -> FloatArray(10 * 2) { r.f() } }

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        val bg = picture(R.drawable.gb_bg, MW, MH)
        if (bg == null) { k.fs(hex(0x0a150f)); k.fillRect(0f, 0f, MW, MH); return }
        k.draw(bg, 0f, 0f, MW, MH)
        // a slow sweep of light across the bottles
        val sx = fmod(t * 18f, 520f) - 110f
        k.saved {
            k.op = Op.LIGHTER
            k.fs(k.lin(sx - 30f, 0f, sx + 30f, 0f, 0f to rgba(255, 220, 170, 0f), .5f to rgba(255, 220, 170, .10f), 1f to rgba(255, 220, 170, 0f)))
            k.fillRect(0f, 122f, 58f, 296f); k.fillRect(242f, 122f, 58f, 296f)
        }
        // neon: a steady hum, and now and then GREEN stutters
        val slot = floor(t / 17f)
        val fs = slot * 17f + 4f + hash1(slot * 1.7f) * 10f
        val fl = t - fs
        // a new quote: GREEN stutters off and catches again
        val wl = waking
        val gOn = if ((fl in 0f..0.6f && sinf((.6f - fl) * 60f) <= .2f) || (wl in 0.1f..0.95f && sinf(wl * 47f) <= .1f)) .15f else 1f
        val hum = .9f + .06f * sinf(t * 9.7f) + .04f * sinf(t * 23f)
        k.fs(k.rad(150f, 270f, 10f, 170f, 0f to rgba(90, 220, 120, .10f * hum), 1f to rgba(90, 220, 120, 0f))); k.fillRect(0f, 100f, MW, 330f)
        val icon = picture(R.drawable.gb_icon, 145f, 165f)
        val green = picture(R.drawable.gb_green, 150f, 55f)
        val bart = picture(R.drawable.gb_bartender, 200f, 55f)
        fun sign(withGreen: Boolean) {
            icon?.let { k.draw(it, 80f, 115f) }
            bart?.let { k.draw(it, 50f, 340f) }
            if (withGreen) green?.let { k.draw(it, 75f, 300f) }
        }
        k.alpha = hum
        icon?.let { k.draw(it, 80f, 115f) }
        val b2 = fmod(t, 19f)
        val bloom = if (b2 > 14f) sinf((b2 - 14f) / 5f * PIF) else 0f
        if (bloom > 0f) k.saved { k.op = Op.LIGHTER; k.alpha = .45f * bloom; sign(true) }
        k.alpha = hum
        bart?.let { k.draw(it, 50f, 340f) }
        k.alpha = hum * gOn
        green?.let { k.draw(it, 75f, 300f) }
        k.alpha = 1f
        k.fs(k.lin(0f, TOP - 26f, 0f, TOP, 0f to rgba(110, 255, 150, 0f), 1f to rgba(110, 255, 150, .10f * hum))); k.fillRect(70f, TOP - 26f, 160f, 26f)
        lamp(k, 28f, t, 0f); lamp(k, 272f, t, 1f)
        // haze only shows where the beams are
        for (lx in floatArrayOf(28f, 272f)) k.saved {
            k.beginPath(); k.moveTo(lx - 13f, 74f); k.lineTo(lx + 13f, 74f); k.lineTo(lx + 60f, 430f); k.lineTo(lx - 60f, 430f); k.closePath(); k.clip()
            k.draw(haze(), -fmod(t * 4f + lx, MW), 70f, MW * 2f, 360f)
        }
        // the sign's green light catching the edges of the nearest bottles
        k.saved {
            k.op = Op.LIGHTER
            for (e in arrayOf(floatArrayOf(58f, 40f), floatArrayOf(242f, 260f))) {
                k.fs(k.lin(e[0], 0f, e[1], 0f, 0f to rgba(100, 255, 140, .14f * hum), 1f to rgba(100, 255, 140, 0f)))
                k.fillRect(min(e[0], e[1]), 122f, 18f, 296f)
            }
        }
        // dust drifting in the lamplight
        for (i in 0 until 26) {
            val v = .5f + motes[i * 4 + 1]
            val ph = motes[i * 4 + 2] * 6f
            val run = motes[i * 4 + 3] * 80f + t * v * 3f
            val cyc = floor(run / 80f)
            val y = 70f + (run - cyc * 80f)
            val left = hash1(i * 3.1f + cyc * 1.7f) < .5f
            val x = (if (left) 10f else 250f) + hash1(i * 5.9f + cyc * 2.3f) * 40f - 4f * cosf(t * .5f + ph)
            val near = max(0f, 1f - min(abs(x - 28f), abs(x - 272f)) / 40f)
            if (near > 0f) { k.fs(rgba(255, 225, 170, .5f * near)); k.fillRect(x, y, 1f, 1f) }
        }
        counter(k, t, hum)
        // a glint running along the brass edge and foot rail
        val gx = fmod(t * 55f, 700f) - 100f
        k.saved {
            k.op = Op.LIGHTER
            for (r in arrayOf(floatArrayOf(TOP, 3f), floatArrayOf(628f, 8f))) {
                k.fs(k.lin(gx - 24f, 0f, gx + 24f, 0f, 0f to rgba(255, 240, 200, 0f), .5f to rgba(255, 240, 200, .55f), 1f to rgba(255, 240, 200, 0f)))
                k.fillRect(gx - 24f, r[0], 48f, r[1])
            }
        }
        // everything on the counter, mirrored faintly in the polished marble
        k.saved {
            k.beginPath(); k.rect(0f, TOP - 24f, MW, 24f); k.clip()
            k.saveLayer(.22f)
            k.translate(0f, TOP - 4f); k.scale(1f, -.45f); k.translate(0f, -(TOP - 4f))
            k.drawPart(bg, 0f, TOP - 84f, MW, 80f, 0f, TOP - 84f, MW, 80f)
            counter(k, t, hum)
            k.restore()
        }
        k.fs(k.lin(0f, TOP - 24f, 0f, TOP, 0f to rgba(255, 255, 255, .04f), 1f to rgba(255, 255, 255, 0f))); k.fillRect(0f, TOP - 24f, MW, 24f)
    }

    private fun lamp(k: Sk, x: Float, t: Float, side: Float) = k.saved {
        k.translate(x, -4f); k.rotate(sinf(t * .6f + side) * .02f)
        k.ss(rgba(160, 130, 80, .7f)); k.lw = .8f; k.line(0f, 0f, 0f, 54f)
        k.fs(k.lin(-14f, 0f, 14f, 0f, 0f to hex(0x5a4218), .4f to hex(0xe7c27a), 1f to hex(0x4a3412)))
        k.beginPath(); k.moveTo(-5f, 54f); k.lineTo(5f, 54f); k.lineTo(15f, 74f); k.lineTo(-15f, 74f); k.fill()
        val fl = .9f + .1f * sinf(t * 3.1f + side * 2f)
        k.fs(k.rad(0f, 76f, 0f, 70f, 0f to rgba(255, 214, 150, .5f * fl), .3f to rgba(255, 190, 110, .14f * fl), 1f to rgba(255, 190, 110, 0f))); k.dot(0f, 76f, 70f)
        k.fs(hex(0xfff1d0)); k.oval(0f, 74f, 12f, 2.4f)
        k.fs(k.rad(0f, 77f, 0f, 6f, 0f to hex(0xfffaf0), .5f to rgba(255, 210, 140, .9f), 1f to rgba(255, 180, 90, 0f))); k.dot(0f, 77f, 6f)
        k.op = Op.LIGHTER
        k.fs(k.lin(0f, 74f, 0f, 430f, 0f to rgba(255, 205, 140, .10f * fl), 1f to rgba(255, 205, 140, 0f)))
        k.beginPath(); k.moveTo(-13f, 74f); k.lineTo(13f, 74f); k.lineTo(60f, 430f); k.lineTo(-60f, 430f); k.fill()
        k.op = Op.OVER
    }

    private fun coupePath(k: Sk) {
        k.beginPath(); k.moveTo(-17f, -40f); k.quadTo(-15f, -26f, 0f, -26f); k.quadTo(15f, -26f, 17f, -40f); k.closePath()
    }

    /** What stands on the counter: the coupe, a dish of flowers, a candle, a jigger, a flute and a shaker. */
    private fun counter(k: Sk, t: Float, hum: Float) {
        // a coupe of butterfly-pea gin, drifting from blue to violet and back
        val cyc = fmod(t + 20f, 28f)
        val q = sstep(2.4f, 6.5f, cyc) * (1f - sstep(16f, 27f, cyc))
        val cr = lerp(70f, 150f, q)
        val cg = lerp(110f, 70f, q)
        val cb = lerp(230f, 210f, q)
        k.saved {
            k.translate(74f, TOP - 6f)
            k.fs(rgba(0, 0, 0, .35f)); k.oval(2f, 1f, 13f, 2.5f)
            k.ss(rgba(230, 240, 245, .7f)); k.lw = .9f; k.beginPath(); k.ellipse(0f, 0f, 10f, 2f, 0f, 0f, TAU); k.stroke()
            k.line(0f, -1f, 0f, -26f)
            k.fs(k.lin(0f, -40f, 0f, -27f, 0f to rgbaC(cr, cg, cb, 1f), 1f to rgbaC(cr * .55f, cg * .55f, cb * .55f, 1f))); coupePath(k); k.fill()
            k.fs(rgbaC(cr + 60f, cg + 60f, cb + 60f, .9f)); k.oval(0f, -40f, 17f, 2.4f)
            k.ss(rgba(240, 248, 255, .8f)); k.lw = .9f
            k.beginPath(); k.moveTo(-19f, -44f); k.quadTo(-17f, -26f, 0f, -26f); k.quadTo(17f, -26f, 19f, -44f); k.stroke()
            k.ss(rgba(255, 255, 255, .5f)); k.beginPath(); k.moveTo(-15f, -42f); k.quadTo(-14f, -32f, -8f, -29f); k.stroke()
            k.fs(hex(0x9fd65a)); k.beginPath(); k.path.blob(15f, -44f, 3.5f, 2f, .6f); k.fill()
            if (cyc > 1.6f && cyc < 2.4f) { val f = (cyc - 1.6f) / .8f; k.fs(rgba(210, 240, 160, .95f)); k.oval(6f, -78f + f * f * 38f, 1.3f, 1.9f) }
            if (cyc > 2.4f && cyc < 5f) for (i in 0 until 2) {
                val r = (cyc - 2.4f - i * .5f) / 2f
                if (r < 0f || r > 1f) continue
                k.ss(rgba(255, 255, 255, .6f * (1f - r))); k.lw = .7f; k.beginPath(); k.ellipse(6f, -40f, 2f + r * 11f, .4f + r * 1.4f, 0f, 0f, TAU); k.stroke()
            }
            val sw = sstep(2.4f, 3f, cyc) * (1f - sstep(6f, 9f, cyc))
            if (sw > 0f) k.saved {
                coupePath(k); k.clip()
                k.ss(rgba(205, 90, 220, .7f * sw)); k.lw = 1.4f
                for (i in 0 until 3) {
                    val a0 = cyc * 2.2f + i * 2.1f
                    k.beginPath()
                    for (j in 0 until 14) {
                        val r = 2f + j * .9f
                        val a = a0 + j * .45f
                        val x = 6f + cosf(a) * r * 1.2f
                        val y = -36f + sinf(a) * r * .35f
                        if (j == 0) k.moveTo(x, y) else k.lineTo(x, y)
                    }
                    k.stroke()
                }
            }
        }
        // a little dish of butterfly-pea flowers and lime wedges
        run {
            val dx = 110f
            val dy = TOP - 6f
            k.fs(rgba(0, 0, 0, .35f)); k.oval(dx + 2f, dy + 1f, 13f, 2.4f)
            k.fs(hex(0xd8d2c4)); k.beginPath(); k.ellipse(dx, dy - 2f, 12f, 3.2f, 0f, 0f, PIF); k.fill()
            k.fs(hex(0xefe9dc)); k.oval(dx, dy - 3f, 12f, 2.4f)
            val bits = arrayOf(floatArrayOf(-6f, -5f), floatArrayOf(0f, -6f), floatArrayOf(5f, -5f), floatArrayOf(-2f, -4f), floatArrayOf(8f, -4f))
            val cols = intArrayOf(0x3b3fd1, 0x5b4fe0, 0x2f37b8, 0x9fd65a, 0x9fd65a)
            for (i in bits.indices) {
                val ox = bits[i][0]
                val oy = bits[i][1]
                k.fs(hex(cols[i])); k.beginPath(); k.path.blob(dx + ox, dy + oy, 3f, 1.8f, ox * .1f); k.fill()
                if (i < 3) { k.fs(rgba(255, 255, 255, .7f)); k.fillRect(dx + ox - .4f, dy + oy - .6f, .8f, .8f) }
            }
        }
        // a jigger and a steel shaker
        run {
            val jx = 190f
            val jy = TOP - 5f
            k.fs(k.lin(jx - 5f, 0f, jx + 5f, 0f, 0f to hex(0x6d7275), .4f to hex(0xe9eef0), 1f to hex(0x5a5f62)))
            k.beginPath(); k.moveTo(jx - 5f, jy - 18f); k.lineTo(jx + 5f, jy - 18f); k.lineTo(jx + 1f, jy - 9f); k.lineTo(jx + 5f, jy); k.lineTo(jx - 5f, jy); k.lineTo(jx - 1f, jy - 9f); k.fill()
            val sx = 262f
            val sy = TOP - 4f
            k.fs(rgba(0, 0, 0, .35f)); k.oval(sx + 3f, sy + 1f, 11f, 2.2f)
            k.fs(k.lin(sx - 9f, 0f, sx + 9f, 0f, 0f to hex(0x5d6265), .35f to hex(0xf2f6f7), .55f to hex(0xaab0b3), 1f to hex(0x4a4f52)))
            k.beginPath(); k.moveTo(sx - 8f, sy); k.lineTo(sx - 9f, sy - 30f); k.lineTo(sx - 6f, sy - 38f); k.lineTo(sx - 3f, sy - 46f); k.lineTo(sx + 3f, sy - 46f)
            k.lineTo(sx + 6f, sy - 38f); k.lineTo(sx + 9f, sy - 30f); k.lineTo(sx + 8f, sy); k.fill()
            k.fs(rgba(30, 32, 34, .6f)); k.fillRect(sx - 9f, sy - 31f, 18f, 1.2f); k.fillRect(sx - 6f, sy - 39f, 12f, 1f)
            k.fs(rgba(110, 255, 150, .12f * hum)); k.fillRect(sx - 8f, sy - 30f, 3f, 28f)
        }
        // a candle in a ribbed glass
        run {
            val fx = 150f
            val fy = TOP - 22f
            val fl = sinf(t * 7f) * .6f + sinf(t * 13.1f) * .4f
            k.fs(k.rad(fx, fy - 6f, 0f, 55f + fl * 3f, 0f to rgba(255, 190, 110, .32f + fl * .06f), 1f to rgba(255, 190, 110, 0f))); k.fillRect(fx - 55f, fy - 60f, 110f, 90f)
            k.fs(rgba(255, 200, 140, .18f)); k.fillRect(fx - 9f, fy - 4f, 18f, 26f)
            k.ss(rgba(255, 220, 180, .35f)); k.lw = .6f
            var i = -7f
            while (i <= 7f) { k.line(fx + i, fy - 4f, fx + i, fy + 22f); i += 3.5f }
            k.fs(hex(0xf3e6d0)); k.fillRect(fx - 6f, fy + 6f, 12f, 15f)
            k.fs(k.rad(fx, fy, 0f, 7f, 0f to hex(0xfffbe8), .5f to hex(0xffcf6a), 1f to rgba(255, 140, 40, 0f)))
            k.beginPath(); k.moveTo(fx - 2.6f, fy + 5f); k.quadTo(fx - 3f, fy, fx + fl, fy - 6f - abs(fl)); k.quadTo(fx + 3f, fy, fx + 2.6f, fy + 5f); k.fill()
        }
        // a flute of something sparkling
        k.saved {
            k.translate(226f, TOP - 4f)
            k.fs(rgba(0, 0, 0, .35f)); k.oval(2f, 1f, 9f, 2f)
            k.ss(rgba(230, 240, 245, .7f)); k.lw = .9f; k.beginPath(); k.ellipse(0f, 0f, 7f, 1.6f, 0f, 0f, TAU); k.stroke(); k.line(0f, 0f, 0f, -18f)
            k.fs(k.lin(0f, -52f, 0f, -18f, 0f to rgba(250, 225, 150, .85f), 1f to rgba(220, 170, 70, .9f)))
            k.beginPath(); k.moveTo(-5.5f, -50f); k.lineTo(5.5f, -50f); k.quadTo(6f, -24f, 0f, -18f); k.quadTo(-6f, -24f, -5.5f, -50f); k.fill()
            k.ss(rgba(240, 248, 255, .75f)); k.beginPath(); k.moveTo(-6.5f, -58f); k.quadTo(-6.5f, -22f, 0f, -18f); k.quadTo(6.5f, -22f, 6.5f, -58f); k.stroke()
            k.fs(rgba(255, 250, 230, .9f))
            for (i in 0 until 10) {
                val v = .25f + bubbles[i * 2] * .3f
                val run = bubbles[i * 2 + 1] + t * v
                val c = floor(run)
                val y = run - c
                val x = (hash1(i * 4.3f + c * 1.9f) - .5f) * .6f
                k.fillRect(x * 8f + sinf(t * 3f + v * 9f) * .4f, -20f - y * 30f, .9f, .9f)
            }
        }
    }

    /** Drifting haze, slid slowly through the lamp beams. */
    private fun haze(): Layer = cached("haze", MW * 2f, 360f, MOCK * .35f) { h ->
        val r = Rnd(59)
        for (i in 0 until 120) {
            val x = r.f() * MW * 2f
            val y = r.f() * 360f
            val rr = 10f + r.f() * 30f
            h.fs(h.rad(x, y, 0f, rr, 0f to rgba(255, 225, 180, .05f), 1f to rgba(255, 225, 180, 0f))); h.fillRect(x - rr, y - rr, rr * 2f, rr * 2f)
        }
    }
}
