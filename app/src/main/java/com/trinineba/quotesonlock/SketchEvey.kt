package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.max

/**
 * "Evey": the developer's dog, a senior beagle mix, asleep in her round fleece bed on a slate floor in the evening.
 * She breathes slowly, an ear twitches now and then, her tail thumps once in a while, and every so often she opens
 * one eye to check on you. Behind her are a wood-plank wall with her plaid reindeer ribbon, a window at dusk and her
 * ball by the bed. Drawn in code from family photos; she sits below where the quote card goes.
 */
internal class EveyScene : SketchScene() {
    override val still = 2f

    private val wx = 270f
    private val wy = 300f
    private val ww = 540f
    private val wh = 640f
    private val floor = 1720f

    private val stars = Rnd(3).let { r -> Array(40) { floatArrayOf(wx + r.f() * ww, wy + r.f() * wh * 0.5f, 0.3f + 0.5f * r.f(), 1.5f + r.f() * 2f) } }

    private fun back(k: Sk) {
        val r = Rnd(7)
        // a warm wood-plank wall
        var y = 0f
        while (y < floor) {
            val v = r.f()
            k.fs(rgbf(150f + v * 30f, 95f + v * 20f, 55f + v * 12f)); k.fillRect(0f, y, SW, 86f)
            k.fs(rgba(60, 30, 10, .35f)); k.fillRect(0f, y + 83f, SW, 3f)
            for (i in 0 until 5) {
                k.ss(rgba(90, 50, 20, .15f + r.f() * .15f)); k.lw = 2f
                val yy = y + 10f + r.f() * 66f
                k.beginPath(); k.moveTo(0f, yy)
                var x = 0f
                while (x <= SW) { k.lineTo(x, yy + sinf(x * .01f + i) * 6f); x += 60f }
                k.stroke()
            }
            if (r.f() < .5f) { k.fs(rgba(80, 40, 15, .5f)); ell(k, r.f() * SW, y + 43f, 18f, 9f) }
            y += 86f
        }
        // the window, a dusky evening outside
        k.fs(hex(0x5a3a22)); k.fillRect(wx - 30f, wy - 30f, ww + 60f, wh + 70f)
        k.fs(k.lin(0f, wy, 0f, wy + wh, 0f to hex(0x1c2546), .6f to hex(0x5b4a6e), 1f to hex(0xd89a78))); k.fillRect(wx, wy, ww, wh)
        k.fs(hex(0xfdf3d8)); ell(k, wx + ww * .72f, wy + 140f, 34f, 34f)
        k.fs(hex(0x2a2f52)); ell(k, wx + ww * .72f + 14f, wy + 130f, 30f, 30f)
        k.fs(hex(0x2b2236)); k.beginPath(); k.moveTo(wx, wy + wh)
        run { var x = 0f; while (x <= ww) { k.lineTo(wx + x, wy + wh - 70f - 30f * sinf(x * .03f) - 20f * sinf(x * .11f)); x += 20f } }
        k.lineTo(wx + ww, wy + wh); k.fill()
        k.fs(hex(0x5a3a22)); k.fillRect(wx + ww / 2f - 8f, wy, 16f, wh); k.fillRect(wx, wy + wh * .45f - 8f, ww, 16f)
        k.fs(hex(0x6b4528)); k.fillRect(wx - 50f, wy + wh + 30f, ww + 100f, 26f)
        // a plant on the sill
        k.fs(hex(0xa8583a)); k.beginPath(); k.moveTo(wx + 40f, wy + wh + 30f); k.lineTo(wx + 50f, wy + wh - 30f); k.lineTo(wx + 120f, wy + wh - 30f); k.lineTo(wx + 130f, wy + wh + 30f); k.fill()
        k.fs(hex(0x3f6b3a))
        for (i in 0 until 7) k.saved { k.translate(wx + 85f, wy + wh - 30f); k.rotate(-1.2f + i * .4f); ell(k, 0f, -60f, 16f, 60f) }
        // her plaid reindeer ribbon, hanging down the wall
        k.fs(hex(0xf2efe8)); k.fillRect(12f, 0f, 84f, floor); k.fs(rgba(0, 0, 0, .25f)); k.fillRect(96f, 0f, 6f, floor)
        val cx = 54f
        for (i in 0 until 14) {
            val top = 60f + i * 120f
            val col = if (i % 3 == 2) hex(0x1b1b1b) else if (i % 2 == 1) hex(0xc8262c) else hex(0x8e1b1f)
            k.fs(col)
            if (i % 3 == 1) {
                k.beginPath(); k.moveTo(cx, top); k.lineTo(cx + 26f, top + 60f); k.lineTo(cx - 26f, top + 60f); k.fill(); k.fillRect(cx - 4f, top + 60f, 8f, 10f)
            } else {
                ell(k, cx, top + 40f, 26f, 13f); k.fillRect(cx - 22f, top + 44f, 5f, 28f); k.fillRect(cx + 16f, top + 44f, 5f, 28f)
                k.fillRect(cx + 18f, top + 10f, 7f, 26f); ell(k, cx + 26f, top + 12f, 10f, 7f)
                k.ss(col); k.lw = 3f; k.beginPath()
                k.moveTo(cx + 24f, top + 6f); k.lineTo(cx + 18f, top - 14f); k.moveTo(cx + 28f, top + 6f); k.lineTo(cx + 36f, top - 14f); k.moveTo(cx + 19f, top - 6f); k.lineTo(cx + 12f, top - 10f)
                k.stroke()
            }
            if (i % 3 != 2) { k.ss(rgba(0, 0, 0, .35f)); k.lw = 1.5f; var q = -24f; while (q <= 24f) { k.line(cx + q, top, cx + q, top + 72f); q += 8f } }
        }
        // lamplight from the right
        glow(k, 980f, 1500f, 900f, rgb(255, 200, 130), .35f)
        // the slate floor
        k.fs(k.lin(0f, floor, 0f, SH, 0f to hex(0x4a4f54), 1f to hex(0x2c3034))); k.fillRect(0f, floor, SW, SH - floor)
        k.ss(rgba(20, 22, 25, .6f)); k.lw = 3f
        for (yy in floatArrayOf(floor, 1830f, 1990f, 2200f)) k.line(0f, yy, SW, yy)
        for (i in -6 until 8) k.line(540f + i * 150f, floor, 540f + i * 330f, SH)
        k.fs(rgba(30, 20, 10, .5f)); k.fillRect(0f, floor - 5f, SW, 10f)
        // her ball
        k.saved {
            k.translate(985f, 1775f); k.fs(rgba(0, 0, 0, .3f)); ell(k, 0f, 38f, 44f, 10f)
            val cols = intArrayOf(hex(0xe23a3a), hex(0xf2d23a), hex(0x2f7fd8), hex(0x3aa15a), hex(0xf28c2e))
            for (i in 0 until 5) { k.fs(cols[i]); k.beginPath(); k.moveTo(0f, 0f); k.arc(0f, 0f, 42f, i * 1.256f, (i + 1) * 1.256f); k.closePath(); k.fill() }
            k.fs(rgba(255, 255, 255, .35f)); ell(k, -12f, -14f, 12f, 8f, -.5f)
        }
        // the round bed: herringbone outside, fleece within
        k.saved {
            big(k)
            k.fs(rgba(0, 0, 0, .35f)); ell(k, 540f, 2085f, 450f, 120f)
            k.fs(k.lin(0f, 1760f, 0f, 2230f, 0f to hex(0xcdbfa6), 1f to hex(0x8f836f))); ell(k, 540f, 1990f, 430f, 250f)
            k.saved {
                k.beginPath(); k.ellipse(540f, 1990f, 430f, 250f, 0f, 0f, 7f); k.clip()
                k.ss(rgba(90, 78, 60, .25f)); k.lw = 2f; k.beginPath()
                var yy = 1740f
                while (yy < 2250f) { var x = 100f; while (x < 1000f) { k.moveTo(x, yy); k.lineTo(x + 12f, yy + if ((x / 24f).toInt() % 2 == 1) 6f else -6f); x += 24f }; yy += 12f }
                k.stroke()
            }
            k.ss(hex(0x5a5248)); k.lw = 6f; k.beginPath(); k.ellipse(540f, 1985f, 395f, 222f, 0f, 3.3f, 6.1f); k.stroke()
            k.fs(k.rad(545f, 1950f, 40f, 330f, 0f to hex(0xd8cfbd), 1f to hex(0xf1ebdf))); ell(k, 545f, 1950f, 310f, 170f)
            val rr = Rnd(11)
            k.fs(rgba(255, 255, 255, .35f))
            for (i in 0 until 160) { val a = rr.f() * 6.28f; val d = .9f + rr.f() * .12f; ell(k, 545f + cosf(a) * 310f * d, 1950f + sinf(a) * 172f * d, 5f, 3f) }
        }
    }

    /** Evey and her bed are drawn a little larger than the sketch, about the bed's centre. */
    private fun big(k: Sk) { k.translate(540f, 1990f); k.scale(1.3f); k.translate(-540f, -1990f) }

    private fun pow(x: Float, n: Int): Float { var v = 1f; repeat(n) { v *= x }; return v }

    private fun evey(k: Sk, t: Float) {
        val br = 1f + 0.022f * sinf(t * 1.25f)
        val tw = pow(max(0f, sinf(t * 0.7f)), 40)
        val eye = pow(max(0f, sinf(t * 0.29f + 0.5f)), 60)
        val thump = pow(max(0f, sinf(t * 0.45f)), 30)
        k.saved {
            big(k)
            // the curled body, rising and falling as she breathes
            k.saved {
                k.translate(600f, 1990f); k.scale(br); k.translate(-600f, -1990f)
                k.cap = Paint.Cap.ROUND
                k.ss(hex(0xb98d63)); k.lw = 38f; k.beginPath(); k.moveTo(800f, 1960f); k.quadTo(790f + thump * 10f, 2070f, 640f, 2075f); k.stroke()
                k.ss(hex(0x4b4440)); k.lw = 20f; k.beginPath(); k.moveTo(800f, 1950f); k.quadTo(785f + thump * 10f, 2055f, 650f, 2062f); k.stroke()
                k.fs(hex(0xc79e74)); ell(k, 610f, 1930f, 235f, 150f, -.08f)
                k.fs(hex(0xd4b086)); ell(k, 720f, 1955f, 118f, 100f, -.3f)
                k.ss(rgba(120, 85, 55, .5f)); k.lw = 4f; k.beginPath(); k.ellipse(720f, 1955f, 118f, 100f, -.3f, 2.3f, 5.2f); k.stroke()
                // the dark grey saddle across her back
                k.saved {
                    k.beginPath(); k.ellipse(610f, 1930f, 235f, 150f, -.08f, 0f, 7f); k.clip()
                    k.fs(k.rad(540f, 1860f, 20f, 260f, 0f to hex(0x3e3936), .7f to hex(0x57504a), 1f to rgba(87, 80, 74, 0f))); ell(k, 540f, 1860f, 260f, 150f, -.2f)
                }
                k.fs(hex(0xe6d6bd)); ell(k, 800f, 2030f, 40f, 24f, .3f)
            }
            // a dark ruff at the neck, then her pale head resting on the rim
            k.fs(hex(0x5b524b)); ell(k, 478f, 1985f, 85f, 62f, .6f)
            k.fs(hex(0xc49a70)); ell(k, 445f, 1990f, 80f, 55f, .5f)
            k.fs(hex(0xeadcc4)); ell(k, 505f, 2108f, 48f, 26f, -.2f)
            k.ss(rgba(120, 100, 80, .5f)); k.lw = 2f; for (q in floatArrayOf(-14f, 0f, 14f)) k.line(510f + q, 2096f, 512f + q, 2120f)
            // far ear, behind the head
            k.saved {
                k.translate(480f, 1975f); k.rotate(-.5f - tw * .35f); k.fs(hex(0xa87a50))
                k.beginPath(); k.moveTo(0f, 0f); k.quadTo(60f, 10f, 62f, 80f); k.quadTo(40f, 120f, 10f, 100f); k.quadTo(-10f, 60f, 0f, 0f); k.fill()
            }
            k.fs(k.rad(410f, 2000f, 10f, 120f, 0f to hex(0xf1e7d6), 1f to hex(0xd9c6a8))); ell(k, 415f, 2020f, 98f, 82f, -.15f)
            k.fs(hex(0xf3ebde)); ell(k, 400f, 2085f, 62f, 46f, -.1f)
            k.fs(rgba(110, 100, 95, .45f)); val fr = Rnd(5); for (i in 0 until 22) k.dot(370f + fr.f() * 65f, 2075f + fr.f() * 35f, 2.2f)
            k.fs(rgba(205, 180, 145, .45f)); ell(k, 420f, 1968f, 46f, 20f, -.1f)
            k.fs(hex(0x161212)); ell(k, 392f, 2118f, 25f, 17f, -.1f); k.fs(rgba(255, 255, 255, .35f)); ell(k, 384f, 2112f, 7f, 4f)
            k.ss(hex(0x5a4a40)); k.lw = 3f; k.beginPath(); k.moveTo(392f, 2134f); k.quadTo(380f, 2146f, 365f, 2142f); k.stroke()
            // eyes: sleepy arcs, and now and then one opens
            k.ss(hex(0x3a2c24)); k.lw = 5f; k.cap = Paint.Cap.ROUND
            k.beginPath(); k.arc(370f, 2022f, 18f, .25f, 2.9f); k.stroke()
            if (eye > .05f) {
                k.fs(hex(0xe9dcc6)); ell(k, 448f, 2018f, 20f, 15f * eye)
                k.fs(hex(0x1c1410)); ell(k, 448f, 2020f, 11f, 11f * eye)
                k.fs(rgba(255, 255, 255, .7f)); ell(k, 444f, 2016f, 3f, 3f * eye)
            }
            k.beginPath(); k.arc(448f, 2016f, 19f, .3f + eye * 1.2f, 2.85f - eye * 1.2f); k.stroke()
            // near ear over the rim, tan with a pale edge
            k.saved {
                k.translate(335f, 1985f); k.rotate(.15f + tw * .25f)
                k.fs(hex(0xb78756)); k.beginPath(); k.moveTo(0f, 0f); k.quadTo(-50f, 30f, -55f, 110f); k.quadTo(-40f, 150f, -10f, 140f); k.quadTo(20f, 80f, 22f, 10f); k.fill()
                k.ss(rgba(240, 225, 200, .8f)); k.lw = 4f; k.beginPath(); k.moveTo(-50f, 40f); k.quadTo(-56f, 110f, -40f, 142f); k.stroke()
            }
            k.cap = Paint.Cap.BUTT
        }
    }

    override fun draw(k: Sk, t: Float) {
        val b = cached("back", SW, SH) { back(it) }
        k.draw(b, 0f, 0f)
        for ((i, s) in stars.withIndex()) { k.fs(rgba(255, 250, 235, s[2] * (0.6f + 0.4f * sinf(t * 1.5f + i)))); k.dot(s[0], s[1], s[3]) }
        evey(k, t)
        // three little z's drifting up
        k.ss(rgba(255, 245, 225, 1f)); k.lw = 4f; k.cap = Paint.Cap.ROUND
        for (i in 0 until 3) {
            val p = fmod(t * 0.18f + i / 3f, 1f)
            val s = 14f + p * 12f
            val x = 250f - p * 60f + sinf(p * 6f) * 14f
            val y = 1820f - p * 230f
            k.ss(rgba(255, 245, 225, .7f * sinf(PIF * p)))
            k.beginPath(); k.moveTo(x - s, y - s); k.lineTo(x + s, y - s); k.lineTo(x - s, y + s); k.lineTo(x + s, y + s); k.stroke()
        }
        k.cap = Paint.Cap.BUTT
        vignette(k, 0.45f)
    }
}
