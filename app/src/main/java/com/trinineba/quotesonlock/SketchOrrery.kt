package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.floor

/**
 * "Brass orrery": a study at dusk. Five planets circle a glowing brass sun at their own speeds (one with a moon, one
 * with rings) over a calendar ring; a crescent moon shows in the arched window, a candle flickers on the books and
 * dust drifts in the lamplight. The desk front is all that sits under the tab bar.
 */
internal class OrreryScene : SketchScene() {
    override val still = 6f

    private class Planet(val rr: Float, val h: Float, val r: Float, val w: Float, val p: Float, val col: Int, val moon: Boolean = false, val ring: Boolean = false)

    private val planets = arrayOf(
        Planet(40f, 58f, 4f, .55f, 1f, 0xaaa096),
        Planet(60f, 62f, 5.5f, .36f, 3f, 0xe1be82),
        Planet(84f, 68f, 6.5f, .24f, 5f, 0x5a8cc8, moon = true),
        Planet(106f, 66f, 5f, .16f, 2f, 0xc86446),
        Planet(128f, 74f, 9f, .1f, 4.2f, 0xd7af78, ring = true),
    )
    private val motes = Array(40) { i -> floatArrayOf(hashD(i * 4.1f), hashD(i * 8.3f), hashD(i * 1.7f)) }
    private val order = IntArray(5)
    private val z = FloatArray(5)
    private val arch = SPath()

    override fun draw(k: Sk, t: Float) {
        // a new quote: the planets spin one quick orbit (the Earth's year) and settle back to their pace
        val now = warped(t, 26.2f)
        k.saved {
            k.scale(MOCK)
            paint(k, now)
        }
    }

    private fun archPath(): SPath {
        arch.reset(); arch.moveTo(84f, 330f); arch.lineTo(84f, 150f); arch.arc(150f, 150f, 66f, PIF, TAU); arch.lineTo(216f, 330f)
        return arch
    }

    private fun room(): Layer = cached("room", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 650f, 0f to hex(0x1d1a14), 1f to hex(0x110f0b))); c.fillRect(0f, 0f, MW, MH)
        // the arched window with the dusk, a crescent moon and the first stars
        c.saved {
            val p = archPath(); p.close(); c.clip(p)
            c.fs(vlin(c, 84f, 330f, 0f to hex(0x231c45), .45f to hex(0x5b3561), .8f to hex(0xb5605a), 1f to hex(0xe89a5e))); c.fillRect(80f, 80f, 140f, 260f)
            c.fs(hex(0x1a1220)); c.beginPath(); c.moveTo(84f, 330f)
            var x = 84f
            while (x <= 216f) { c.lineTo(x, 318f - 6f * abs(sinf(x * .2f)) - (if (x > 150f && x < 160f) 18f else 0f) - (if (x > 120f && x < 132f) 9f else 0f)); x += 4f }
            c.lineTo(216f, 330f); c.fill()
            c.fs(rgba(255, 245, 220, .8f)); for (i in 0 until 14) c.fillRect(88f + hashD(i * 3.3f) * 124f, 150f + hashD(i * 8.1f) * 90f, .7f, .7f)
            c.fs(hex(0xf6ead0)); c.dot(116f, 178f, 7f)
            c.fs(hex(0x2f2350)); c.dot(119f, 176f, 6.4f)
        }
        c.ss(hex(0x0d0a07)); c.lw = 3f; c.line(150f, 84f, 150f, 330f); c.line(84f, 210f, 216f, 210f); c.line(84f, 270f, 216f, 270f)
        c.lw = 6f; c.stroke(archPath())
        c.fs(hex(0x2a2016)); c.fillRect(76f, 330f, 148f, 8f)
        // shelves of books on both sides
        val hues = intArrayOf(0x5c2822, 0x283a2c, 0x564228, 0x2c2e46, 0x6e5232)
        for ((x0, x1) in arrayOf(0f to 58f, 242f to 300f)) {
            c.fs(hex(0x16110c)); c.fillRect(x0, 30f, x1 - x0, 440f)
            for (s in 0 until 6) {
                val y = 98f + s * 64f; var x = x0 + 3f
                c.fs(hex(0x2b2015)); c.fillRect(x0, y, x1 - x0, 5f)
                while (x < x1 - 4f) {
                    val w = 4f + hashD(x * 1.3f + s) * 5f; val h = 34f + hashD(x * 2.1f + s * 3f) * 20f
                    val hue = hues[floor(hashD(x + s * 7f) * 5f).toInt().coerceIn(0, 4)]
                    c.fs(hex((((hue shr 16 and 255) * 4 / 5) shl 16) or (((hue shr 8 and 255) * 4 / 5) shl 8) or ((hue and 255) * 4 / 5))); c.fillRect(x, y - h, w - .6f, h)
                    c.fs(rgba(214, 170, 98, .35f)); c.fillRect(x, y - h + 6f, w - .6f, .8f)
                    x += w
                }
            }
        }
        // the desk
        c.fs(vlin(c, 462f, 486f, 0f to hex(0x4a2f1d), 1f to hex(0x2e1c11))); c.fillRect(0f, 462f, 300f, 22f)
        c.fs(rgba(255, 210, 150, .18f)); c.fillRect(0f, 462f, 300f, 1f)
        c.fs(vlin(c, 484f, 650f, 0f to hex(0x24150d), 1f to hex(0x120a06))); c.fillRect(0f, 484f, 300f, 166f)
        c.ss(rgba(0, 0, 0, .5f)); c.lw = 2f; c.strokeRect(20f, 500f, 120f, 70f); c.strokeRect(160f, 500f, 120f, 70f)
        c.fs(rgba(214, 170, 98, .6f)); c.fillRect(74f, 532f, 12f, 3f); c.fillRect(214f, 532f, 12f, 3f)
        // banker's lamp on the left, books on the right
        c.fs(hex(0x3a2a18)); c.fillRect(34f, 456f, 44f, 7f); c.fillRect(54f, 424f, 3f, 34f)
        c.fs(vlin(c, 408f, 428f, 0f to hex(0x2f6a4a), 1f to hex(0x173a28))); c.beginPath(); c.moveTo(30f, 428f); c.quadTo(56f, 400f, 82f, 428f); c.fill()
        c.fs(rgba(255, 230, 170, .9f)); c.fillRect(34f, 427f, 44f, 2f)
        val bc = intArrayOf(0x5a2420, 0x263a52, 0x6a5a30)
        for (i in 0 until 3) { c.fs(hex(bc[i])); c.fillRect(232f + i * 2f, 452f - i * 9f, 50f - i * 6f, 9f); c.fs(hex(0xe8dcbc)); c.fillRect(232f + i * 2f + 48f - i * 6f, 453f - i * 9f, 2f, 7f) }
        // the orrery's soft shadow on the desk
        c.blurred(4f) { c.fs(rgba(0, 0, 0, .35f)); c.oval(158f, 468f, 60f, 6f) }
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(room(), 0f, 0f, MW, MH)
        val cx = 150f; val hy = 410f; val sunY = 334f
        for (i in planets.indices) { z[i] = sinf(planets[i].p + fmod(t * planets[i].w, TAU * 1000f)); order[i] = i }
        // sort back to front
        for (i in 1 until 5) { var j = i; while (j > 0 && z[order[j - 1]] > z[order[j]]) { val s = order[j]; order[j] = order[j - 1]; order[j - 1] = s; j-- } }
        k.ss(rgba(214, 170, 98, .12f)); k.lw = .7f
        for (p in planets) { k.beginPath(); k.ellipse(cx, hy - p.h, p.rr, p.rr * .26f, 0f, 0f, TAU); k.stroke() }
        for (i in order) if (z[i] < 0f) planet(k, planets[i], t)
        // column, base, calendar ring, hub and sun
        k.fs(vlin(k, hy, 470f, 0f to hex(0xa8823e), 1f to hex(0x5e4520))); k.fillRect(cx - 3f, hy - 4f, 6f, 64f)
        k.fs(hex(0x6e5126)); k.oval(cx, 466f, 34f, 6f)
        k.fs(hex(0xb8924a)); k.oval(cx, 463f, 30f, 5f)
        k.ss(hex(0x8a6a32)); k.lw = 2f
        for (i in 0 until 3) { val th = i * TAU / 3f + .4f; k.line(cx, 452f, cx + 30f * cosf(th), 466f + 5f * sinf(th)) }
        k.ss(hex(0xb8924a)); k.lw = 2.4f; k.beginPath(); k.ellipse(cx, 452f, 46f, 9f, 0f, 0f, TAU); k.stroke()
        k.ss(rgba(60, 40, 15, .8f)); k.lw = .5f
        for (i in 0 until 48) { val th = i / 48f * TAU; k.line(cx + 44f * cosf(th), 452f + 8.6f * sinf(th), cx + 48f * cosf(th), 452f + 9.4f * sinf(th)) }
        k.ss(hex(0x8a6a32)); k.lw = 1f
        for (th in floatArrayOf(.6f, 2.6f, 4.6f)) k.line(cx, 446f, cx + 46f * cosf(th), 452f + 9f * sinf(th))
        k.fs(hex(0xc8a050)); k.oval(cx, hy, 16f, 4.5f)
        k.ss(rgba(80, 55, 20, .8f)); k.lw = .6f
        val gear = fmod(t * .3f, TAU)
        for (i in 0 until 20) { val th = i / 20f * TAU + gear; k.line(cx + 13f * cosf(th), hy + 3.6f * sinf(th), cx + 16f * cosf(th), hy + 4.5f * sinf(th)) }
        k.fs(hex(0x9a7838)); k.fillRect(cx - 1.5f, sunY, 3f, hy - sunY)
        k.op = Op.LIGHTER
        glowAt(k, cx, sunY, 110f, 0xffbe5a, .22f + .03f * sinf(t * 2.3f))
        k.op = Op.OVER
        k.ss(rgba(214, 170, 98, .75f)); k.lw = 1.2f; k.beginPath(); k.ellipse(cx, sunY, 28f, 28f, .45f, 0f, TAU); k.stroke()
        k.fs(k.rad(cx - 4f, sunY - 5f, 0f, 22f, 0f to hex(0xfff3c8), .45f to hex(0xf2b544), 1f to hex(0xa0601c))); k.dot(cx, sunY, 17f)
        k.ss(rgba(214, 170, 98, .75f)); k.beginPath(); k.ellipse(cx, sunY, 28f, 9f, 0f, 0f, PIF); k.stroke()
        for (i in order) if (z[i] >= 0f) planet(k, planets[i], t)
        // the candle on the books, flickering
        val fl = 1f + .08f * sinf(t * 9f) + .05f * sinf(t * 13.7f)
        k.fs(hex(0xefe4cc)); k.fillRect(252f, 412f, 8f, 20f); k.fs(rgba(0, 0, 0, .15f)); k.fillRect(257f, 412f, 3f, 20f)
        k.op = Op.LIGHTER; glowAt(k, 256f, 404f, 50f * fl, 0xffb45a, .22f); k.op = Op.OVER
        k.fs(hex(0xfff1c4)); k.oval(256f + sinf(t * 3f) * .5f, 405f, 2.2f, 5.5f * fl)
        // lamplight and drifting dust
        k.op = Op.LIGHTER
        glowAt(k, 56f, 440f, 120f, 0xffc878, .16f)
        for (m in motes) {
            val x = 20f + fmod(m[0] * 260f + t * (2f + m[2] * 3f), 260f)
            val y = 200f + fmod(fmod(m[1] * 260f - t * (1f + m[2] * 2f), 260f) + 260f, 260f)
            val s = sinf(t + m[2] * 9f)
            k.fs(rgba(255, 220, 160, .12f + .25f * s * s)); k.fillRect(x, y, .9f, .9f)
        }
        k.op = Op.OVER
        mockVignette(k, .55f)
    }

    private fun planet(k: Sk, p: Planet, t: Float) {
        val th = p.p + fmod(t * p.w, TAU * 1000f)
        val x = 150f + p.rr * cosf(th); val y = 410f + p.rr * .26f * sinf(th); val py = y - p.h
        k.ss(hex(0xa07c3c)); k.lw = 1.2f; k.line(150f, 410f, x, y)
        k.lw = 1f; k.line(x, y, x, py)
        k.fs(hex(0xc8a050)); k.oval(x, y, 2.5f, 1f)
        val dx = 150f - x; val dy = 334f - py; val d = hypot(dx, dy).coerceAtLeast(1f)
        if (p.ring) { k.ss(rgba(230, 200, 150, .7f)); k.lw = 1.6f; k.beginPath(); k.ellipse(x, py, p.r * 1.9f, p.r * .5f, -.2f, PIF, TAU); k.stroke() }
        k.fs(k.rad(x + dx / d * p.r * .5f, py + dy / d * p.r * .5f, 0f, p.r * 1.6f, 0f to hex(p.col), .7f to hex(0x140e08), 1f to hex(0x140e08)))
        k.dot(x, py, p.r)
        if (p.ring) { k.ss(rgba(230, 200, 150, .8f)); k.beginPath(); k.ellipse(x, py, p.r * 1.9f, p.r * .5f, -.2f, 0f, PIF); k.stroke() }
        if (p.moon) {
            val m = fmod(t * 1.4f, TAU); val mx = x + 13f * cosf(m); val my = py + 4f * sinf(m)
            k.ss(rgba(214, 170, 98, .5f)); k.lw = .6f; k.line(x, py, mx, my)
            k.fs(hex(0xd8d4cc)); k.dot(mx, my, 1.8f)
        }
    }
}
