package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.max

/**
 * "Evey": the developer's dog, a senior beagle mix, asleep in her round fleece bed on a slate floor in the evening.
 * She breathes slowly and an ear twitches now and then; once a minute she wiggles in a dream and lets out a huff,
 * then later opens her eyes, lifts her head and wags her tail before settling back down. Behind her are a wood-plank wall with her plaid reindeer ribbon, a window at dusk and her
 * ball by the bed. Drawn in code from family photos; she sits below where the quote card goes.
 */
internal class EveyScene : SketchScene() {
    override val still = 2f

    private val wx = 270f
    private val wy = 300f
    private val ww = 540f
    private val wh = 640f
    // everything near the floor sits this much higher than first drawn, so the app's bottom bar doesn't cover her
    private val LIFT = 210f
    private val floor = 1720f - LIFT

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
        glow(k, wx + ww * .78f, wy + wh * .56f, 120f, rgb(253, 243, 216), 0.25f); k.fs(hex(0xfdf3d8)); crescent(k, wx + ww * .78f, wy + wh * .56f, 34f)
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
        for (yy in floatArrayOf(floor, floor + 110f, floor + 270f, floor + 480f, floor + 740f)) k.line(0f, yy, SW, yy)
        for (i in -6 until 8) k.line(540f + i * 150f, floor, 540f + i * 330f, SH)
        k.fs(rgba(30, 20, 10, .5f)); k.fillRect(0f, floor - 5f, SW, 10f)
        // her ball
        k.saved {
            k.translate(985f, 1775f - LIFT); k.fs(rgba(0, 0, 0, .3f)); ell(k, 0f, 38f, 44f, 10f)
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
            // the hollow Evey's weight presses into the fleece
            k.blurred(14f) { k.fs(rgba(70, 55, 40, .45f)); ell(k, 610f, 2050f, 270f, 45f) }
        }
    }

    /** Evey and her bed are drawn a little larger than the sketch, about the bed's centre. */
    private fun big(k: Sk) { k.translate(0f, -LIFT); k.translate(540f, 1990f); k.scale(1.3f); k.translate(-540f, -1990f) }

    private fun pow(x: Float, n: Int): Float { var v = 1f; repeat(n) { v *= x }; return v }

    // ---- Evey, painted once into layers (fur and all), then only moved ----

    private fun path(f: SPath.() -> Unit) = SPath().apply(f)
    private fun oval(x: Float, y: Float, rx: Float, ry: Float, rot: Float = 0f) = path { ellipse(x, y, rx, ry, rot, 0f, 7f, false); close() }

    /** Short fur strands inside [clip], each laid along [dir] at its spot. */
    private fun fur(k: Sk, clip: SPath, x0: Float, y0: Float, w: Float, h: Float, n: Int, seed: Int, len: Float, wid: Float, dir: (Float, Float) -> Float, col: (Float) -> Int) = k.saved {
        k.clip(clip); k.cap = Paint.Cap.ROUND
        val r = Rnd(seed)
        repeat(n) {
            val x = x0 + r.f() * w
            val y = y0 + r.f() * h
            val a = dir(x, y) + (r.f() - .5f) * .5f
            val l = len * (.6f + r.f() * .8f)
            k.ss(col(r.f())); k.lw = wid * (.6f + r.f() * .8f)
            k.beginPath(); k.moveTo(x, y); k.quadTo(x + cosf(a) * l * .5f + (r.f() - .5f) * l * .3f, y + sinf(a) * l * .5f, x + cosf(a) * l, y + sinf(a) * l); k.stroke()
        }
        k.cap = Paint.Cap.BUTT
    }

    /** A layer covering [x0, y0, w, h] of the bed's space, painted in that space. */
    private fun part(name: String, x0: Float, y0: Float, w: Float, h: Float, body: (Sk) -> Unit): Pair<Layer, FloatArray> =
        cached(name, w, h, 1.3f) { k -> k.translate(-x0, -y0); body(k) } to floatArrayOf(x0, y0)

    private fun put(k: Sk, p: Pair<Layer, FloatArray>) = k.draw(p.first, p.second[0], p.second[1])

    private val bodyP = path { moveTo(450f, 2045f); bezTo(440f, 1950f, 500f, 1850f, 620f, 1822f); bezTo(720f, 1805f, 820f, 1830f, 856f, 1900f); bezTo(885f, 1960f, 870f, 2030f, 820f, 2048f); close() }
    private val saddleP = path { moveTo(470f, 1905f); bezTo(540f, 1835f, 660f, 1805f, 760f, 1818f); bezTo(830f, 1830f, 866f, 1870f, 872f, 1925f); bezTo(820f, 1950f, 760f, 1935f, 700f, 1942f); bezTo(640f, 1950f, 580f, 1938f, 530f, 1950f); bezTo(500f, 1945f, 480f, 1930f, 470f, 1905f); close() }
    private val tailP = path { moveTo(835f, 1990f); bezTo(880f, 2040f, 820f, 2085f, 720f, 2080f); bezTo(690f, 2078f, 670f, 2070f, 660f, 2060f); bezTo(700f, 2062f, 790f, 2058f, 812f, 2010f); close() }
    private val legsP = path { moveTo(500f, 1935f); bezTo(440f, 1960f, 380f, 2010f, 330f, 2040f); bezTo(325f, 2070f, 350f, 2082f, 380f, 2080f); bezTo(440f, 2082f, 500f, 2078f, 560f, 2058f); bezTo(580f, 2010f, 560f, 1955f, 500f, 1935f); close() }
    private val headP = path {
        moveTo(330f, 1950f); bezTo(330f, 1900f, 370f, 1880f, 405f, 1880f); bezTo(445f, 1880f, 478f, 1905f, 478f, 1950f); bezTo(478f, 1985f, 462f, 2005f, 450f, 2020f)
        bezTo(440f, 2055f, 420f, 2075f, 395f, 2078f); bezTo(365f, 2078f, 345f, 2058f, 338f, 2025f); bezTo(330f, 2005f, 330f, 1975f, 330f, 1950f); close()
    }
    private val earNearP = path { moveTo(356f, 1915f); bezTo(305f, 1912f, 280f, 1975f, 286f, 2045f); bezTo(290f, 2092f, 318f, 2108f, 340f, 2092f); bezTo(362f, 2075f, 350f, 2030f, 356f, 1995f); bezTo(360f, 1970f, 372f, 1950f, 372f, 1935f); close() }
    private val earFarP = path { moveTo(448f, 1922f); bezTo(498f, 1925f, 516f, 1985f, 508f, 2045f); bezTo(504f, 2088f, 478f, 2098f, 460f, 2080f); bezTo(448f, 2060f, 456f, 2020f, 452f, 1990f); bezTo(450f, 1965f, 440f, 1945f, 436f, 1935f); close() }
    private val neckP = path { moveTo(362f, 2000f); bezTo(352f, 2050f, 368f, 2100f, 420f, 2112f); bezTo(468f, 2116f, 500f, 2096f, 506f, 2060f); bezTo(508f, 2025f, 492f, 1998f, 470f, 1985f); close() }
    private val noseP = path { moveTo(372f, 2040f); bezTo(372f, 2022f, 418f, 2020f, 420f, 2040f); bezTo(420f, 2058f, 404f, 2064f, 396f, 2064f); bezTo(386f, 2064f, 372f, 2058f, 372f, 2040f); close() }

    private fun tailL() = part("tail", 640f, 1970f, 260f, 130f) { k ->
        k.fs(k.lin(0f, 2000f, 0f, 2085f, 0f to hex(0x3a3330), .6f to hex(0x5a4a3c), 1f to hex(0xa77c55))); k.fill(tailP)
        fur(k, tailP, 650f, 1980f, 240f, 110f, 260, 21, 14f, 1.6f, { x, y -> kotlin.math.atan2(2080f - y, 700f - x) + .6f }) { v -> if (v < .5f) rgba(30, 26, 24, .5f) else rgba(150, 120, 90, .45f) }
    }

    private fun bodyL() = part("body", 420f, 1790f, 480f, 290f) { k ->
        k.fs(k.lin(0f, 1820f, 0f, 2050f, 0f to hex(0xcfa274), .55f to hex(0xb88654), 1f to hex(0x7f5636))); k.fill(bodyP)
        k.saved {
            k.clip(bodyP)
            k.blurred(10f) { k.fs(k.lin(0f, 1810f, 0f, 1950f, 0f to hex(0x2f2a27), .7f to hex(0x4a423c), 1f to hex(0x6a5a4a))); k.fill(saddleP) }
            k.fs(k.rad(800f, 1940f, 10f, 120f, 0f to rgba(226, 186, 140, .75f), 1f to rgba(180, 130, 85, 0f))); k.fill(oval(772f, 1978f, 96f, 74f, -.25f))
            k.ss(rgba(90, 60, 35, .35f)); k.lw = 5f; k.blurred(3f) { k.beginPath(); k.ellipse(772f, 1978f, 96f, 74f, -.25f, 2.6f, 5.4f); k.stroke() }
        }
        val hipDir = { x: Float, y: Float -> val dx = x - 772f; val dy = y - 1978f; if (hypot(dx, dy) < 95f) kotlin.math.atan2(dy, dx) + 1.57f else .2f + (y - 1900f) * .002f }
        val outside = SPath().apply { p.op(bodyP.p, saddleP.p, android.graphics.Path.Op.DIFFERENCE) }
        fur(k, outside, 440f, 1800f, 440f, 250f, 1500, 5, 10f, 1.4f, hipDir) { v -> if (v < .5f) rgba(120, 80, 45, .35f) else rgba(230, 195, 150, .35f) }
        val inside = SPath().apply { p.op(bodyP.p, saddleP.p, android.graphics.Path.Op.INTERSECT) }
        fur(k, inside, 440f, 1800f, 440f, 160f, 1300, 6, 10f, 1.4f, hipDir) { v -> if (v < .45f) rgba(25, 22, 20, .55f) else if (v < .8f) rgba(110, 100, 92, .45f) else rgba(170, 140, 105, .4f) }
        k.saved { k.clip(bodyP); k.blurred(12f) { k.fs(rgba(60, 40, 25, .45f)); k.fillRect(440f, 2025f, 450f, 40f) } }
    }

    private fun pawL(name: String, x: Float, y: Float, a: Float) = part(name, x - 60f, y - 32f, 120f, 64f) { k ->
        k.fs(k.lin(0f, y - 22f, 0f, y + 22f, 0f to hex(0xf3eadb), 1f to hex(0xcdbba0))); k.fill(oval(x, y, 50f, 23f, a))
        k.ss(rgba(110, 90, 70, .55f)); k.lw = 2.2f
        for (q in floatArrayOf(-18f, -3f, 12f)) { k.beginPath(); k.moveTo(x + q + 6f, y - 8f); k.quadTo(x + q + 4f, y + 6f, x + q + 2f, y + 20f); k.stroke() }
        k.fs(rgba(60, 45, 35, .8f)); for (q in floatArrayOf(-26f, -10f, 6f, 22f)) ell(k, x + q - 4f, y + 21f, 3.5f, 2f)
    }

    private fun legsL() = part("legs", 310f, 1880f, 280f, 220f) { k ->
        k.fs(k.lin(0f, 1940f, 0f, 2080f, 0f to hex(0xc39567), 1f to hex(0xe6d6bf))); k.fill(legsP)
        fur(k, legsP, 320f, 1930f, 250f, 160f, 700, 8, 12f, 1.4f, { _, _ -> 2.6f }) { v -> if (v < .5f) rgba(150, 110, 70, .35f) else rgba(245, 232, 212, .4f) }
        val ruff = oval(478f, 1958f, 66f, 52f, .5f)
        k.blurred(6f) { k.fs(hex(0x463d37)); k.fill(ruff) }
        fur(k, ruff, 400f, 1890f, 160f, 130f, 300, 9, 9f, 1.3f, { _, _ -> 2.4f }) { v -> if (v < .6f) rgba(30, 26, 24, .45f) else rgba(150, 125, 95, .4f) }
    }

    private fun neckL() = part("neck", 340f, 1975f, 185f, 175f) { k ->
        k.fs(k.lin(0f, 2000f, 0f, 2130f, 0f to hex(0xd9c6a8), 1f to hex(0xc19468))); k.fill(neckP)
        fur(k, neckP, 350f, 1990f, 160f, 150f, 500, 12, 13f, 1.4f, { _, _ -> 1.6f }) { v -> if (v < .5f) rgba(160, 120, 80, .4f) else rgba(240, 228, 210, .45f) }
    }

    private fun earL(name: String, ear: SPath, x0: Float, w: Float, near: Boolean) = part(name, x0, 1900f, w, 215f) { k ->
        if (near) k.fs(k.lin(285f, 0f, 370f, 0f, 0f to hex(0xa77a4c), .6f to hex(0xbf9264), 1f to hex(0x8e6440)))
        else k.fs(k.lin(440f, 0f, 515f, 0f, 0f to hex(0x8e6440), 1f to hex(0xb5895c)))
        k.fill(ear)
        fur(k, ear, x0, 1905f, w, 205f, if (near) 700 else 500, if (near) 17 else 13, 7f, 1f, { _, y -> (if (near) 1.65f else 1.55f) + sinf(y * .05f) * .25f }) { v ->
            if (v < .4f) rgba(90, 60, 35, .28f) else if (v < .8f) rgba(220, 185, 140, .3f) else rgba(240, 225, 200, .35f)
        }
        k.saved { k.clip(ear); k.blurred(5f) { k.ss(rgba(80, 52, 30, .45f)); k.lw = 10f; k.stroke(ear) } }
        if (near) { k.ss(rgba(235, 220, 195, .6f)); k.lw = 2.5f; k.beginPath(); k.moveTo(294f, 1990f); k.bezTo(290f, 2040f, 296f, 2080f, 320f, 2096f); k.stroke() }
    }

    private fun headL() = part("head", 320f, 1870f, 170f, 220f) { k ->
        k.fs(k.rad(400f, 1960f, 10f, 130f, 0f to hex(0xefe5d6), .7f to hex(0xdccbb2), 1f to hex(0xc4a684))); k.fill(headP)
        k.saved {
            k.clip(headP)
            k.blurred(12f) {
                k.fs(rgba(185, 140, 95, .55f)); k.fill(oval(345f, 1955f, 32f, 40f, .2f)); k.fill(oval(465f, 1950f, 30f, 40f, -.2f))
                k.fs(rgba(200, 165, 120, .35f)); k.fill(oval(405f, 1895f, 55f, 20f))
            }
        }
        fur(k, headP, 325f, 1875f, 160f, 210f, 1100, 14, 9f, 1.1f, { x, y -> kotlin.math.atan2(y - 1990f, x - 405f) * .3f + 1.57f + (x - 405f) * .004f }) { v ->
            if (v < .35f) rgba(255, 250, 240, .45f) else if (v < .7f) rgba(190, 170, 145, .35f) else rgba(150, 130, 110, .25f)
        }
        k.saved {
            k.clip(headP)
            k.blurred(8f) { k.fs(rgba(120, 100, 85, .18f)); k.fill(oval(395f, 2050f, 40f, 22f)) }
            val fr = Rnd(5); k.fs(rgba(110, 98, 92, .35f))
            for (i in 0 until 26) { val sd = if (i % 2 == 1) 1f else -1f; k.dot(395f + sd * (28f + fr.f() * 22f), 2022f + fr.f() * 30f, 1.1f + fr.f() * 1.1f) }
            k.blurred(10f) { k.fs(rgba(255, 252, 245, .55f)); k.fill(oval(398f, 1990f, 16f, 40f)); k.fs(rgba(110, 90, 70, .25f)); k.fill(oval(398f, 2080f, 48f, 10f)) }
        }
        k.fs(k.rad(390f, 2034f, 2f, 30f, 0f to hex(0x4a3c38), 1f to hex(0x141010))); k.fill(noseP)
        k.fs(hex(0x050404)); k.fill(oval(385f, 2047f, 6f, 4f, .4f)); k.fill(oval(408f, 2047f, 6f, 4f, -.4f))
        k.fs(rgba(255, 255, 255, .5f)); k.fill(oval(390f, 2030f, 8f, 3.5f, -.2f))
        k.ss(rgba(70, 55, 50, .75f)); k.lw = 2.5f; k.beginPath()
        k.moveTo(396f, 2064f); k.lineTo(396f, 2072f); k.quadTo(378f, 2082f, 362f, 2072f); k.moveTo(396f, 2072f); k.quadTo(414f, 2082f, 430f, 2070f); k.stroke()
    }

    /** Her eyes, [open] from 0 (asleep) to 1. Drawn live so she can blink. */
    /** How strongly her eyes judge you (0 to 1), during a new quote's wake. */
    private var judge = 0f

    private fun eyes(k: Sk, open: Float) {
        for ((ex, ey, s) in listOf(Triple(363f, 1975f, -1f), Triple(447f, 1972f, 1f))) {
            if (open < .08f) {
                k.fs(rgba(120, 95, 75, .35f)); ell(k, ex, ey, 18f, 9f, s * .15f)
                k.ss(hex(0x3a2a22)); k.lw = 3.2f; k.beginPath(); k.moveTo(ex - 17f, ey - 1f + s * 2f); k.quadTo(ex, ey + 8f, ex + 17f, ey - 1f - s * 2f); k.stroke()
                k.ss(rgba(60, 45, 35, .5f)); k.lw = 1.4f; var q = -10f; while (q <= 10f) { k.line(ex + q, ey + 5f, ex + q - 1f, ey + 9f); q += 5f }
            } else {
                val up = 15f * open
                val eye = path { moveTo(ex - 19f, ey + s); quadTo(ex, ey - up, ex + 19f, ey - s); quadTo(ex, ey + 14f * open, ex - 19f, ey + s); close() }
                k.fs(hex(0x2b1a10)); k.fill(eye)
                k.saved {
                    k.clip(eye)
                    k.fs(k.rad(ex, ey, 1f, 14f, 0f to hex(0x0b0705), .45f to hex(0x3d2414), 1f to hex(0x5a3820))); k.dot(ex + s, ey, 13f)
                    k.fs(rgba(120, 140, 170, .25f)); k.dot(ex, ey + 3f, 11f)
                    k.fs(rgba(255, 255, 255, .85f)); ell(k, ex - 4f, ey - 5f, 4f, 3f)
                }
                k.ss(hex(0x2a1c16)); k.lw = 2.6f; k.stroke(eye)
                if (judge > 0f) {
                    // a flat, heavy upper lid, lower toward her nose: the look
                    k.ss(rgba(42, 28, 22, judge)); k.lw = 4.5f; k.cap = Paint.Cap.ROUND
                    k.line(ex - 20f, ey - up * .55f - s * 3f, ex + 20f, ey - up * .55f + s * 3f)
                    k.ss(rgba(120, 95, 75, .6f * judge)); k.lw = 3f
                    k.line(ex - 18f, ey - 19f - s * 4f, ex + 18f, ey - 19f + s * 4f)
                    k.cap = Paint.Cap.BUTT
                }
                k.ss(rgba(170, 90, 80, .45f)); k.lw = 2f; k.beginPath(); k.moveTo(ex - 12f, ey + 9f); k.quadTo(ex, ey + 13f, ex + 12f, ey + 8f); k.stroke()
                k.ss(rgba(120, 95, 75, .5f)); k.beginPath(); k.moveTo(ex - 18f, ey - 12f); k.quadTo(ex, ey - 22f, ex + 18f, ey - 12f); k.stroke()
            }
        }
    }

    private fun evey(k: Sk, t: Float) {
        // A minute in her evening: sleep, a dreaming wiggle and a huff, more sleep, then a look round and a wag.
        val q = fmod(t, 60f)
        fun win(a: Float, b: Float) = if (q < a || q > b) 0f else sinf(PIF * (q - a) / (b - a))
        val wig = win(18f, 21f)
        var huffU = if (q in 21f..23.5f) (q - 21f) / 2.5f else -1f
        // A new quote wakes her: one eye opens half-lidded, she looks straight at you, unimpressed, and huffs.
        val w = waking
        if (w >= 0f) huffU = if (w in 1.05f..2.55f) (w - 1.05f) / 1.5f else -1f
        val huffBreath = when {
            huffU < 0f -> 0f
            huffU < .45f -> .05f * ease(huffU / .45f)
            else -> .05f * (1f - ease(min1((huffU - .45f) / .25f)))
        }
        var lift = ease(clampf((q - 46f) / 1.2f, 0f, 1f)) * (1f - ease(clampf((q - 51f) / 1.5f, 0f, 1f)))
        var open = clampf((q - 40f) / .5f, 0f, 1f) * (1f - clampf((q - 54f) / .6f, 0f, 1f))
        if (open > 0f) { val bl = fmod(q, 3.7f); if (bl < .2f) open *= 1f - sinf(PIF * bl / .2f) } // a blink now and then
        if (w >= 0f) {
            // the head rises just enough to look at you, and the eye stays half shut: a long, flat look
            val look = wakeRamp(w, 0.1f, 0.55f) * (1f - wakeRamp(w, 2.0f, 2.6f))
            lift = max(lift, 0.32f * look)
            open = max(open, 0.48f * wakeRamp(w, 0.15f, 0.5f) * (1f - wakeRamp(w, 2.15f, 2.5f)))
            judge = wakeRamp(w, 0.35f, 0.7f) * (1f - wakeRamp(w, 2.1f, 2.4f))
        } else {
            judge = 0f
        }
        val wag = if (lift > 0f) sinf(t * 9f) * .3f * lift else wig * sinf(t * 11f) * .12f
        val br = 1f + 0.018f * sinf(t * 1.25f) + huffBreath
        val earFlick = pow(max(0f, sinf(t * 0.7f)), 40) * .25f + wig * sinf(t * 13f) * .06f + (if (huffU in .45f..1f) sinf(PIF * (huffU - .45f) / .55f) * .12f else 0f)
        val jig = wig * sinf(t * 17f) * .012f

        k.saved {
            big(k)
            k.saved { k.translate(830f, 1995f); k.rotate(wag); k.translate(-830f, -1995f); put(k, tailL()) }
            k.saved {
                k.translate(640f, 2045f); k.rotate(jig); k.scale(1f, br); k.translate(-640f, -2045f)
                put(k, bodyL())
            }
            k.saved { k.translate(wig * sinf(t * 15f) * 5f, 0f); put(k, pawL("hpaw", 722f, 2052f, .05f)) }
            put(k, legsL())
            // front paws paddle as she dreams
            k.saved { k.translate(wig * sinf(t * 14f) * 7f, -wig * max(0f, sinf(t * 14f)) * 4f); put(k, pawL("paw1", 338f, 2060f, -.05f)) }
            k.saved { k.translate(wig * sinf(t * 14f + PIF) * 7f, -wig * max(0f, sinf(t * 14f + PIF)) * 4f); put(k, pawL("paw2", 452f, 2074f, .05f)) }
            // the head: resting on her paws, lifting now and then
            k.saved {
                k.translate(4f * lift, -62f * lift)
                k.translate(405f, 1985f); k.rotate(.1f - .16f * lift + jig * 2f); k.translate(-405f, -1985f)
                if (lift > .02f) k.saved { k.alpha = min1(lift * 3f); put(k, neckL()); k.alpha = 1f }
                k.saved { k.translate(450f, 1928f); k.rotate(-earFlick); k.translate(-450f, -1928f); put(k, earL("earFar", earFarP, 426f, 95f, false)) }
                // on the huff her cheeks puff out a little
                val puff = if (huffU in .4f..1f) sinf(PIF * (huffU - .4f) / .6f) * .04f else 0f
                k.saved { k.translate(398f, 2050f); k.scale(1f + puff, 1f - puff * .3f); k.translate(-398f, -2050f); put(k, headL()) }
                eyes(k, open)
                k.saved { k.translate(360f, 1925f); k.rotate(earFlick); k.translate(-360f, -1925f); put(k, earL("earNear", earNearP, 276f, 105f, true)) }
            }
            // the huff: a soft breath blown out of her nose
            if (huffU > .45f) {
                val u = (huffU - .45f) / .55f
                for (i in 0 until 3) {
                    val uu = clampf(u * 1.3f - i * .15f, 0f, 1f)
                    if (uu <= 0f) continue
                    val a = .6f * sinf(PIF * uu)
                    k.ss(rgba(255, 250, 240, a)); k.lw = 3.5f; k.cap = Paint.Cap.ROUND
                    val x = 400f - i * 16f + uu * 18f
                    val y = 2078f + uu * 70f + i * 6f
                    k.ss(rgba(90, 80, 70, a * .35f)); k.lw = 6f
                    k.beginPath(); k.moveTo(x - 18f, y); k.quadTo(x, y - 10f - uu * 6f, x + 18f, y); k.stroke()
                    k.ss(rgba(255, 252, 245, a)); k.lw = 3.5f
                    k.beginPath(); k.moveTo(x - 18f, y); k.quadTo(x, y - 10f - uu * 6f, x + 18f, y); k.stroke()
                }
                k.cap = Paint.Cap.BUTT
            }
        }
    }

    private fun min1(v: Float) = if (v > 1f) 1f else v

    override fun draw(k: Sk, t: Float) {
        val b = cached("back", SW, SH) { back(it) }
        k.draw(b, 0f, 0f)
        for ((i, s) in stars.withIndex()) { k.fs(rgba(255, 250, 235, s[2] * (0.6f + 0.4f * sinf(t * 1.5f + i)))); k.dot(s[0], s[1], s[3]) }
        evey(k, t)
        // three little z's drifting up, while she sleeps
        val q = fmod(t, 60f)
        if ((q < 38f || q > 57f) && waking < 0f) {
        k.ss(rgba(255, 245, 225, 1f)); k.lw = 4f; k.cap = Paint.Cap.ROUND
        for (i in 0 until 3) {
            val p = fmod(t * 0.18f + i / 3f, 1f)
            val s = 14f + p * 12f
            val x = 250f - p * 60f + sinf(p * 6f) * 14f
            val y = 1820f - LIFT - p * 230f
            k.ss(rgba(255, 245, 225, .7f * sinf(PIF * p)))
            k.beginPath(); k.moveTo(x - s, y - s); k.lineTo(x + s, y - s); k.lineTo(x - s, y + s); k.lineTo(x + s, y + s); k.stroke()
        }
        }
        k.cap = Paint.Cap.BUTT
        vignette(k, 0.45f)
    }
}
