package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * "The writer's attic": a candlelit desk under the eaves. Rain on the skylight, a typewriter with a page half
 * written, notes pinned to the wall, fairy lights along the beam, a moth round the candle, and a loose page
 * drifting down now and then.
 */
internal class AtticScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = atticWake(k, u)

    override val still = 4f

    private val skx = floatArrayOf(300f, 820f, 880f, 240f)
    private val sky = floatArrayOf(260f, 260f, 900f, 900f)

    private fun skylight(k: Sk) {
        k.beginPath(); for (i in 0 until 4) if (i == 0) k.moveTo(skx[i], sky[i]) else k.lineTo(skx[i], sky[i]); k.closePath()
    }

    private var r = Rnd(21)

    private fun back(k: Sk) {
        r = Rnd(21)
        k.fs(k.lin(0f, 260f, 0f, 900f, 0f to hex(0x0c1428), 1f to hex(0x25365a))); k.fillRect(200f, 240f, 720f, 680f)
        for (i in 0 until 40) { k.fs(rgba(160, 175, 215, 0.04f + r.f() * 0.06f)); ell(k, 250f + r.f() * 620f, 280f + r.f() * 600f, 80f + r.f() * 120f, 20f + r.f() * 30f) }
    }

    private fun room(k: Sk) {
        // the room carries on the sky's run of random numbers, as in the sketch
        r = Rnd(21); repeat(200) { r.f() }
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0x2a1c14), 0.5f to hex(0x4a3222), 1f to hex(0x2a1a10))); k.fillRect(0f, 0f, SW, SH)
        for (i in 0 until 900) { val a = if (r.f() < 0.5f) 0 else 255; val b = if (r.f() < 0.5f) 0 else 230; k.fs(rgba(a, b, 200, 0.02f + r.f() * 0.03f)); k.fillRect(r.f() * SW, 1100f + r.f() * 700f, 2f + r.f() * 6f, 2f + r.f() * 6f) }
        k.fs(hex(0x21150d)); k.beginPath(); k.moveTo(0f, 0f); k.lineTo(SW, 0f); k.lineTo(SW, 1060f); k.lineTo(0f, 1180f); k.closePath(); k.fill()
        k.ss(rgba(0, 0, 0, .45f)); k.lw = 4f; run { var x = -200f; while (x < SW + 200f) { k.beginPath(); k.moveTo(x, 0f); k.lineTo(x + 40f, 1120f); k.stroke(); x += 70f } }
        // rafters
        fun beam(x0: Float, y0: Float, x1: Float, y1: Float, w: Float) = k.saved {
            k.cap = Paint.Cap.BUTT; k.ss(hex(0x3a2516)); k.lw = w; k.beginPath(); k.moveTo(x0, y0); k.lineTo(x1, y1); k.stroke()
            k.ss(rgba(255, 200, 140, .08f)); k.lw = 4f; k.beginPath(); k.moveTo(x0 - w / 2f + 4f, y0); k.lineTo(x1 - w / 2f + 4f, y1); k.stroke()
        }
        beam(110f, 0f, 150f, 1180f, 70f); beam(960f, 0f, 990f, 1070f, 70f); k.fs(hex(0x3a2516)); k.fillRect(0f, 1130f, SW, 60f); k.fs(rgba(0, 0, 0, .4f)); k.fillRect(0f, 1190f, SW, 20f)
        // cut the skylight and frame it
        k.saved { k.op = Op.DST_OUT; k.fs(hex(0x000000)); skylight(k); k.fill() }
        k.ss(hex(0x4a3020)); k.lw = 30f; skylight(k); k.stroke()
        k.lw = 12f; k.beginPath(); k.moveTo(560f, 260f); k.lineTo(560f, 900f); k.moveTo(270f, 580f); k.lineTo(850f, 580f); k.stroke()
        // a shelf with a few books and a globe
        k.fs(hex(0x3a2516)); k.fillRect(60f, 1440f, 330f, 18f); bookSpines(k, 70f, 300f, 1440f, r, intArrayOf(hex(0x6e2a24), hex(0x2a4a3a), hex(0x3a3060), hex(0x8a6a2a)), 110f, 50f)
        k.fs(hex(0x2a4a5a)); k.dot(345f, 1380f, 46f); k.ss(hex(0xc9a55a)); k.lw = 4f; k.beginPath(); k.arc(345f, 1380f, 54f, -2.4f, 0.8f); k.stroke(); k.fs(hex(0x8a7a4a)); k.fillRect(338f, 1428f, 14f, 14f)
        // pinned notes on the wall
        for ((x, y, a) in listOf(Triple(700f, 1300f, -0.08f), Triple(820f, 1340f, 0.06f), Triple(760f, 1450f, 0.03f))) k.saved {
            k.translate(x, y); k.rotate(a); k.fs(hex(0xe6d8b8)); k.fillRect(-55f, -70f, 110f, 140f); k.ss(rgba(60, 40, 20, .4f)); k.lw = 2f
            for (i in 0 until 7) { k.beginPath(); k.moveTo(-42f, -45f + i * 16f); k.lineTo(40f - (i % 3) * 14f, -45f + i * 16f); k.stroke() }
            k.fs(hex(0x8a2a20)); k.dot(0f, -62f, 6f)
        }
        // the desk, set low so the typewriter shows below the quote card
        k.saved {
            k.translate(0f, 20f)
            k.fs(k.lin(0f, 1720f, 0f, SH, 0f to hex(0x5a3a20), 0.06f to hex(0x3a2412), 1f to hex(0x140a04))); k.fillRect(0f, 1720f, SW, SH - 1720f)
            k.ss(rgba(0, 0, 0, .25f)); k.lw = 2f; for (i in 0 until 12) { val y = 1750f + i * 40f; k.beginPath(); k.moveTo(0f, y); k.bezTo(400f, y + 10f, 700f, y - 10f, SW, y); k.stroke() }
            // the typewriter
            k.fs(rgba(0, 0, 0, .5f)); ell(k, 560f, 2000f, 300f, 40f)
            k.fs(k.lin(0f, 1820f, 0f, 2000f, 0f to hex(0x24302a), 1f to hex(0x111814))); k.beginPath(); k.moveTo(330f, 2000f); k.lineTo(380f, 1830f); k.lineTo(740f, 1830f); k.lineTo(790f, 2000f); k.closePath(); k.fill()
            k.fs(hex(0x0c100e)); k.fillRect(340f, 1790f, 440f, 46f); k.fs(hex(0x6a6a60)); k.fillRect(320f, 1800f, 20f, 26f); k.fillRect(780f, 1800f, 20f, 26f)
            for (row in 0 until 4) for (i in 0 until 10 - (if (row == 3) 2 else 0)) { val x = 410f + row * 12f + i * 32f; val y = 1880f + row * 30f; k.fs(hex(0xd8d0b8)); k.dot(x, y, 11f); k.fs(hex(0x1a1a18)); k.dot(x, y, 8f) }
            // candle in a brass holder, a mug and a stack of manuscript
            k.fs(hex(0x8a6a30)); ell(k, 190f, 1900f, 70f, 18f); k.fs(hex(0xe8dcc0)); k.fillRect(172f, 1760f, 36f, 140f); k.fs(rgba(245, 235, 212, .95f)); k.fillRect(182f, 1760f, 7f, 50f)
            k.fs(hex(0x5a2a24)); rrect(k, 880f, 1850f, 80f, 96f, 10f); k.ss(hex(0x5a2a24)); k.lw = 12f; k.beginPath(); k.arc(965f, 1895f, 24f, -1.3f, 1.3f); k.stroke()
            for (i in 0 until 12) { k.fs(if (i % 2 == 1) hex(0xe6dabd) else hex(0xdccfae)); k.fillRect(820f + (i % 3) * 3f, 2010f - i * 6f, 210f, 6f) }
            // books stacked by the typewriter and an inkwell with a quill
            k.fs(hex(0x10131c)); ell(k, 290f, 1950f, 26f, 11f); k.fillRect(268f, 1920f, 44f, 30f)
            k.fs(hex(0xe8e2d4)); k.saved { k.translate(290f, 1920f); k.rotate(-0.4f); k.beginPath(); k.moveTo(0f, 0f); k.quadTo(-18f, -90f, 4f, -180f); k.quadTo(16f, -90f, 0f, 0f); k.fill() }
            val bc = intArrayOf(hex(0x5a2a24), hex(0x2a4a3a), hex(0x6a5a2a), hex(0x3a3060), hex(0x7a4a2a))
            for (i in 0 until 5) {
                k.fs(bc[i]); val w = 120f - i * 6f; k.fillRect(20f + i * 3f, 1940f - i * 30f, w, 28f)
                k.fs(rgba(230, 215, 180, .55f)); k.fillRect(20f + i * 3f + w - 5f, 1944f - i * 30f, 4f, 20f); k.fs(rgba(214, 170, 90, .6f)); k.fillRect(24f + i * 3f, 1952f - i * 30f, w - 12f, 2f)
            }
        }
        // crumpled pages on the floor
        for (i in 0 until 4) {
            val x = 420f + i * 170f + r.f() * 40f
            val y = 2290f + r.f() * 20f
            k.fs(hex(0xd8ccae)); k.beginPath(); var a = 0f; while (a < 6.28f) { k.lineTo(x + cosf(a) * (30f + r.f() * 12f), y + sinf(a) * (24f + r.f() * 10f)); a += 0.5f }; k.fill()
            k.ss(rgba(80, 60, 40, .5f)); k.lw = 2f; k.beginPath(); k.moveTo(x - 20f, y); k.lineTo(x + 10f, y - 8f); k.lineTo(x + 18f, y + 10f); k.stroke()
        }
    }

    private val lines = arrayOf("Chapter One", "", "The rain had not", "stopped for three", "days, and the house", "was full of its")

    override fun draw(k: Sk, t: Float) {
        val b = cached("back", SW, SH) { back(it) }
        val rm = cached("room", SW, SH) { room(it) }
        k.draw(b, 0f, 0f)
        // rain on the skylight
        k.saved { skylight(k); k.clip(); rainStreaks(k, t, 90, 5, rgba(180, 200, 230, .25f), 1800f, 50f, 0.05f); glassDrops(k, t, 240f, 260f, 640f, 640f, 31, 110) }
        k.draw(rm, 0f, 0f)
        // moonlight falling from the skylight
        k.saved {
            k.op = Op.LIGHTER; k.fs(k.lin(0f, 900f, 0f, 1900f, 0f to rgba(140, 170, 230, .10f), 1f to rgba(140, 170, 230, 0f)))
            k.beginPath(); k.moveTo(240f, 900f); k.lineTo(880f, 900f); k.lineTo(1000f, 1900f); k.lineTo(400f, 1900f); k.closePath(); k.fill()
        }
        // fairy lights strung along the beam, twinkling
        k.ss(rgba(30, 24, 18, .9f)); k.lw = 2f
        val pts = ArrayList<Pair<Float, Float>>()
        for ((a, bb) in listOf(0f to 260f, 260f to 540f, 540f to 820f, 820f to 1080f)) {
            k.beginPath()
            for (i in 0..20) { val u = i / 20f; val x = lerp(a, bb, u); val y = 1160f + sinf(PIF * u) * 70f; if (i == 0) k.moveTo(x, y) else k.lineTo(x, y); if (i % 4 == 2) pts.add(x to y) }
            k.stroke()
        }
        val bulbs = intArrayOf(rgb(255, 210, 130), rgb(255, 170, 120), rgb(255, 235, 180))
        k.saved {
            k.op = Op.LIGHTER
            pts.forEachIndexed { i, (x, y) ->
                val tw = 0.55f + 0.45f * sinf(t * (1.3f + (i % 3) * 0.4f) + i * 2.1f)
                val col = bulbs[i % 3]
                glow(k, x, y + 10f, 70f, col, 0.35f * tw); k.fs(withA(col, 0.6f + 0.4f * tw)); k.oval(x, y + 10f, 6f, 9f)
            }
        }
        // the page in the typewriter, lifting a little in the draught
        val lift = max(0f, sinf(t * 0.6f)) * 0.06f + sinf(t * 3f) * 0.008f
        k.saved {
            k.translate(560f, 1820f); k.cv.skew(-lift, 0f); k.fs(hex(0xefe6cf)); k.fillRect(-150f, -300f, 300f, 300f)
            k.fs(rgba(40, 30, 20, .75f))
            lines.forEachIndexed { i, l -> if (l.isNotEmpty()) k.text(l, -120f, -250f + i * 34f, 22f, Paint.Align.LEFT, Typeface.MONOSPACE) }
            val typed = (fmod(t * 3f, 24f)).toInt()
            val v = "voice".substring(0, min(5, typed))
            if (v.isNotEmpty()) k.text(v, -120f, -250f + 6 * 34f, 22f, Paint.Align.LEFT, Typeface.MONOSPACE)
        }
        // the top sheet of the manuscript lifts at its corner
        val cl = max(0f, sinf(t * 0.6f + 0.8f)) * 22f
        k.fs(hex(0xefe6cf)); k.beginPath(); k.moveTo(830f, 1960f); k.lineTo(1040f, 1960f); k.lineTo(1040f - cl * 0.4f, 1960f - cl); k.lineTo(830f, 1954f); k.closePath(); k.fill()
        // a loose page drifts down from the skylight now and then
        val p = fmod(t, 16f) / 7f
        if (p < 1f) {
            val x = lerp(300f, 900f, p) + sinf(p * 9f) * 60f
            val y = lerp(950f, 1760f, ease(p))
            val a = sinf(p * 7f) * 0.8f
            k.saved { k.translate(x, y); k.rotate(a); k.scale(1f, 0.5f + 0.5f * cosf(p * 8f)); k.fs(rgba(236, 226, 200, .95f)); k.fillRect(-50f, -66f, 100f, 132f) }
        }
        // the candle and its light, and steam from the mug
        val fl = flame(k, 190f, 1980f, 1.1f, t, 1f)
        k.saved { k.op = Op.LIGHTER; glow(k, 200f, 1940f, 900f * fl, rgb(255, 170, 90), 0.16f) }
        for (i in 0 until 8) {
            val q = fmod(t * 0.25f + i / 8f, 1f)
            k.fs(rgba(240, 230, 220, 0.07f * sinf(PIF * q))); ell(k, 920f + sinf(q * 6f + t) * 22f * q, 2060f - q * 220f, 14f + q * 26f, 16f + q * 14f, q)
        }
        // a moth circling the candle flame
        val an = t * 2.2f
        val mx = 190f + cosf(an) * (70f + 20f * sinf(t * 1.3f))
        val my = 1930f + sinf(an * 1.3f) * 50f
        val fl2 = abs(sinf(t * 30f))
        k.fs(rgba(230, 210, 170, .9f)); k.beginPath(); k.ellipse(mx - 6f, my, 9f, 4f + fl2 * 6f, -0.5f, 0f, 7f); k.ellipse(mx + 6f, my, 9f, 4f + fl2 * 6f, 0.5f, 0f, 7f); k.fill()
        k.fs(hex(0x6a5030)); k.oval(mx, my, 3f, 7f)
        vignette(k, 0.55f)
    }
}
