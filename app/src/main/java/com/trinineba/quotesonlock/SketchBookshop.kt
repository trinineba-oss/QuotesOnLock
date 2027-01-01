package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.max

/**
 * "Bookshop after dark": a little bookshop on a rainy cobbled street, seen from outside. A ginger cat asleep in the
 * window, rain on the glass and in the puddles, a lantern, a bell that sways, someone reading upstairs and, now and
 * then, someone hurrying past under an umbrella.
 */
internal class BookshopScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = bookshopWake(k, u)

    override val still = 4f

    private val wx0 = 150f
    private val wx1 = 930f
    private val wy0 = 640f
    private val wy1 = 1520f
    private val pal = intArrayOf(hex(0x7a2a24), hex(0x2a5a40), hex(0x2a3a6a), hex(0x8a6a2a), hex(0x6a3a1a), hex(0x4a2a5a), hex(0xa0522d), hex(0x2f4f4f), hex(0xb08a3a))

    /** Where the shop meets the street: high enough that the sign, the bay tree and passers-by clear the app's tab bar. */
    private val street = 1900f

    private var r = Rnd(4)

    private fun back(k: Sk) {
        r = Rnd(4)
        k.fs(k.lin(0f, wy0, 0f, wy1, 0f to hex(0x3a2414), 0.5f to hex(0x5a3418), 1f to hex(0x2a180c))); k.fillRect(wx0, wy0, wx1 - wx0, wy1 - wy0)
        var sy = wy0 + 170f
        while (sy < wy1 - 120f) { bookSpines(k, wx0, wx1, sy, r, pal, 100f, 55f); k.fs(hex(0x2a1608)); k.fillRect(wx0, sy, wx1 - wx0, 14f); sy += 175f }
        k.fs(rgba(30, 16, 6, .85f))
        k.saved { k.translate(300f, wy0); k.rotate(0.16f); k.fillRect(0f, 0f, 12f, 900f); k.fillRect(70f, 0f, 12f, 900f); var y = 40f; while (y < 900f) { k.fillRect(0f, y, 82f, 8f); y += 70f } }
        // the window display: stacks of books and a cat asleep on a cushion
        k.fs(hex(0x3a200e)); k.fillRect(wx0, wy1 - 110f, wx1 - wx0, 110f)
        fun stack(x: Float, n: Int) {
            var y = wy1 - 20f
            for (i in 0 until n) {
                val w = 150f + r.f() * 40f
                val h = 26f + r.f() * 12f
                k.fs(pal[(r.f() * pal.size).toInt()]); k.fillRect(x - w / 2f + r.f() * 14f, y - h, w, h)
                k.fs(rgba(240, 225, 190, .75f)); k.fillRect(x + w / 2f - 6f, y - h + 4f, 4f, h - 8f)
                y -= h
            }
        }
        stack(260f, 6); stack(430f, 3); stack(860f, 5)
        k.fs(hex(0x7a2a30)); ell(k, 640f, wy1 - 50f, 130f, 34f)
        k.fs(hex(0x9a6a3a)); ell(k, 640f, wy1 - 92f, 100f, 50f); ell(k, 560f, wy1 - 108f, 40f, 34f)
        k.beginPath(); k.moveTo(535f, wy1 - 130f); k.lineTo(540f, wy1 - 162f); k.lineTo(558f, wy1 - 138f); k.moveTo(570f, wy1 - 138f); k.lineTo(588f, wy1 - 160f); k.lineTo(592f, wy1 - 128f); k.fill()
        k.ss(hex(0x9a6a3a)); k.lw = 16f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(730f, wy1 - 70f); k.quadTo(760f, wy1 - 40f, 690f, wy1 - 46f); k.stroke()
        k.ss(rgba(255, 200, 120, .4f)); k.lw = 2f; k.beginPath(); k.arc(560f, wy1 - 108f, 16f, 0.2f, 1.2f); k.stroke()
        // the lamp inside
        k.saved { k.op = Op.LIGHTER; glow(k, 540f, wy0 + 120f, 560f, rgb(255, 190, 110), 0.32f) }
        k.fs(hex(0x1a0e05)); k.fillRect(538f, wy0, 4f, 70f); k.fs(hex(0xc89a4a)); k.beginPath(); k.moveTo(490f, wy0 + 110f); k.lineTo(590f, wy0 + 110f); k.lineTo(560f, wy0 + 70f); k.lineTo(520f, wy0 + 70f); k.fill()
    }

    private fun front(f: Sk) {
        r = Rnd(104)
        f.fs(f.lin(0f, 0f, 0f, SH, 0f to hex(0x0b1020), 1f to hex(0x141a2a))); f.fillRect(0f, 0f, SW, SH)
        run { var y = 0f; var row = 0; while (y < 2000f) { var x = -(row % 2) * 60f; while (x < SW) { f.fs(rgba(120, 78, 72, 0.16f + r.f() * 0.14f)); f.fillRect(x + 3f, y + 3f, 114f, 54f); x += 120f }; y += 60f; row++ } }
        // two upstairs windows either side of the clock: one lit, with someone reading, one dark
        for ((x, lit) in listOf(56f to true, 824f to false)) {
            f.fs(if (lit) f.rad(x + 100f, 270f, 10f, 190f, 0f to hex(0xffdf9c), 1f to hex(0xb87236)) else f.lin(0f, 120f, 0f, 420f, 0f to hex(0x1c2438), 1f to hex(0x2c3448))); f.fillRect(x, 120f, 200f, 300f)
            f.fs(if (lit) hex(0x7a2a24) else hex(0x2c2430)); f.beginPath(); f.moveTo(x, 120f); f.lineTo(x + 84f, 120f); f.quadTo(x + 60f, 270f, x + 18f, 420f); f.lineTo(x, 420f); f.fill()
            if (lit) { f.fs(hex(0x3a2214)); f.dot(x + 142f, 322f, 20f); f.beginPath(); f.moveTo(x + 108f, 420f); f.quadTo(x + 112f, 344f, x + 144f, 344f); f.quadTo(x + 178f, 346f, x + 182f, 420f); f.fill(); f.fs(hex(0xf0e2c0)); f.beginPath(); f.moveTo(x + 84f, 366f); f.lineTo(x + 116f, 376f); f.lineTo(x + 112f, 402f); f.lineTo(x + 80f, 392f); f.fill() }
            f.fs(hex(0x2e2c34)); f.fillRect(x - 12f, 108f, 224f, 14f); f.fillRect(x - 20f, 418f, 240f, 18f); f.fillRect(x - 12f, 108f, 12f, 320f); f.fillRect(x + 200f, 108f, 12f, 320f); f.fillRect(x + 96f, 120f, 8f, 300f); f.fillRect(x, 262f, 200f, 8f)
        }
        // painted shop front
        f.fs(f.lin(0f, 0f, SW, 0f, 0f to hex(0x17402f), 0.5f to hex(0x22573f), 1f to hex(0x17402f))); f.fillRect(70f, 540f, SW - 140f, street - 540f)
        f.fs(hex(0x0a1c16)); f.fillRect(54f, 526f, SW - 108f, 22f); f.fillRect(70f, 560f, SW - 140f, 30f); f.fillRect(70f, street - 70f, SW - 140f, 70f)
        f.fs(hex(0x123426)); f.fillRect(90f, 1520f, SW - 180f, street - 60f - 1520f)
        f.ss(rgba(201, 165, 90, .35f)); f.lw = 3f; for (i in 0 until 3) f.strokeRect(130f + i * 280f, 1572f, 240f, 224f)
        f.clearRect(wx0, wy0, wx1 - wx0, wy1 - wy0)
        f.fs(hex(0x0d241c)); f.fillRect(wx0 - 24f, wy0 - 24f, wx1 - wx0 + 48f, 24f); f.fillRect(wx0 - 24f, wy1, wx1 - wx0 + 48f, 24f); f.fillRect(wx0 - 24f, wy0, 24f, wy1 - wy0); f.fillRect(wx1, wy0, 24f, wy1 - wy0)
        f.fillRect(wx0 + (wx1 - wx0) / 3f - 6f, wy0, 12f, wy1 - wy0); f.fillRect(wx0 + (wx1 - wx0) * 2f / 3f - 6f, wy0, 12f, wy1 - wy0); f.fillRect(wx0, wy0 + 300f, wx1 - wx0, 12f)
        // a striped awning over the window, with a scalloped edge
        for (i in 0 until 14) {
            val x0 = 120f + i * 60f
            val x1 = x0 + 60f
            val bx0 = 90f + i * 64.3f
            val bx1 = bx0 + 64.3f
            f.fs(if (i % 2 == 1) hex(0xe8dcc0) else hex(0x2a5a46)); f.beginPath(); f.moveTo(x0, 585f); f.lineTo(x1, 585f); f.lineTo(bx1, 700f); f.lineTo(bx0, 700f); f.fill()
            f.beginPath(); f.arc((bx0 + bx1) / 2f, 700f, 32f, 0f, PIF); f.fill()
        }
        f.fs(f.lin(0f, 585f, 0f, 732f, 0f to rgba(0, 0, 0, .35f), 1f to rgba(0, 0, 0, 0f))); f.fillRect(90f, 585f, 900f, 150f)
        f.fs(rgba(0, 0, 0, .35f)); f.fillRect(wx0, 732f, wx1 - wx0, 30f)
        // a wall lantern on a bracket
        f.ss(hex(0x111111)); f.lw = 8f; f.beginPath(); f.moveTo(70f, 820f); f.lineTo(30f, 820f); f.lineTo(30f, 860f); f.stroke()
        f.fs(hex(0x111111)); f.beginPath(); f.moveTo(0f, 870f); f.lineTo(60f, 870f); f.lineTo(52f, 840f); f.lineTo(8f, 840f); f.fill(); f.fillRect(4f, 870f, 52f, 8f); f.fillRect(4f, 960f, 52f, 10f)
        f.fs(rgba(255, 200, 120, .9f)); f.fillRect(10f, 878f, 40f, 82f); f.fs(hex(0x111111)); f.fillRect(27f, 878f, 6f, 82f)
        // wet cobbles
        f.fs(f.lin(0f, street, 0f, SH, 0f to hex(0x1a1a22), 1f to hex(0x0a0a10))); f.fillRect(0f, street, SW, SH - street)
        run { var y = street + 10f; var rw = 0; while (y < SH) { var x = -(rw % 2) * 40f; while (x < SW) { f.fs(rgba(120, 110, 120, 0.08f + r.f() * 0.08f)); ell(f, x, y, 36f + rw * 2f, 13f + rw); x += 80f + rw * 4f }; y += 34f + rw * 3f; rw++ } }
        // a chalkboard sign on the pavement and a potted bay tree by the door
        f.save(); f.translate(0f, -170f)
        f.fs(hex(0x5a3a20)); f.beginPath(); f.moveTo(170f, 2160f); f.lineTo(250f, 1830f); f.lineTo(330f, 2160f); f.lineTo(312f, 2160f); f.lineTo(250f, 1880f); f.lineTo(188f, 2160f); f.fill()
        f.fs(hex(0x1e2420)); f.beginPath(); f.moveTo(196f, 2120f); f.lineTo(250f, 1880f); f.lineTo(304f, 2120f); f.fill(); f.fs(hex(0x5a3a20)); f.fillRect(176f, 2110f, 148f, 14f); f.fillRect(196f, 1860f, 108f, 20f)
        f.fs(hex(0x5a3a20)); f.fillRect(180f, 1850f, 140f, 280f); f.fs(hex(0x20261f)); f.fillRect(194f, 1864f, 112f, 252f)
        f.fs(rgba(240, 235, 220, .85f)); f.text("Open late", 250f, 1920f, 24f, style = Typeface.ITALIC); f.text("poetry", 250f, 1970f, 18f); f.text("& tea", 250f, 1998f, 18f)
        f.ss(rgba(240, 235, 220, .6f)); f.lw = 2f; f.beginPath(); f.moveTo(210f, 2030f); f.quadTo(250f, 2010f, 290f, 2030f); f.stroke(); f.beginPath(); f.arc(250f, 2070f, 16f, 0f, 7f); f.stroke()
        f.fs(hex(0x8a4a2a)); f.beginPath(); f.moveTo(870f, 2060f); f.lineTo(990f, 2060f); f.lineTo(975f, 2160f); f.lineTo(885f, 2160f); f.fill(); f.fs(hex(0x3a2416)); f.fillRect(926f, 1900f, 8f, 160f)
        for (i in 0 until 140) {
            val a = r.f() * 6.28f
            val rr = kotlin.math.sqrt(r.f()) * 90f
            f.fs(rgbf(30f + r.f() * 30f, 70f + r.f() * 40f, 40f + r.f() * 20f)); ell(f, 930f + cosf(a) * rr, 1850f + sinf(a) * rr * 0.9f, 16f, 9f, a)
        }
        f.restore()
    }

    override fun draw(k: Sk, t: Float) {
        val b = cached("back", SW, SH) { back(it) }
        val f = cached("front", SW, SH) { front(it) }
        k.draw(b, 0f, 0f)
        // the lamp flickers a touch, and the cat breathes
        k.saved { k.op = Op.LIGHTER; glow(k, 540f, wy0 + 150f, 480f, rgb(255, 190, 110), 0.08f + 0.04f * sinf(t * 2.3f) * sinf(t * 3.7f)) }
        val br = 1f + 0.025f * sinf(t * 1.2f)
        k.fs(hex(0x9a6a3a)); ell(k, 640f, wy1 - 92f, 100f, 50f * br)
        k.ss(rgba(70, 40, 20, .6f)); k.lw = 6f; k.cap = Paint.Cap.BUTT; for (i in 0 until 5) { k.beginPath(); k.arc(660f + i * 18f, wy1 - 70f, 46f, 3.6f, 4.6f); k.stroke() }
        k.fs(k.rad(540f, wy0 + 300f, 200f, 700f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(10, 5, 0, .55f))); k.fillRect(wx0, wy0, wx1 - wx0, wy1 - wy0)
        // fog and drops on the glass
        k.fs(rgba(190, 200, 215, .10f)); k.fillRect(wx0, wy0, wx1 - wx0, wy1 - wy0)
        glassDrops(k, t, wx0, wy0, wx1 - wx0, wy1 - wy0, 8, 120)
        k.draw(f, 0f, 0f)
        // the name in gold leaf on the glass
        k.fs(rgba(20, 8, 2, .75f)); k.text("Old Books", 543f, 886f, 116f, style = Typeface.BOLD_ITALIC); k.fs(hex(0xf2cf82)); k.text("Old Books", 540f, 882f, 116f, style = Typeface.BOLD_ITALIC)
        // warm light spilling on the wet street, broken by ripples
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 26) { val y = street + 20f + i * 10f; val wob = sinf(t * 2f + i * 1.7f) * 10f; k.fs(rgba(255, 180, 100, 0.16f * (1f - i / 26f))); k.fillRect(wx0 + 30f + wob, y, wx1 - wx0 - 60f - wob, 5f) }
        }
        k.saved { k.op = Op.LIGHTER; glow(k, 30f, 920f, 320f, rgb(255, 190, 110), 0.35f + 0.05f * sinf(t * 6f) * sinf(t * 2.7f)) }
        // drips running off the awning's edge
        k.fs(rgba(200, 215, 240, .6f)); for (i in 0 until 14) { val x = 90f + i * 64.3f + 32f; val p = fmod(t * 0.9f + i * 0.37f, 1f); k.oval(x, 734f + p * p * 900f, 3f, 7f) }
        // a little bell on a bracket by the door, swaying now and then
        val sw = sinf(t * 2.4f) * 0.25f * max(0f, sinf(t * 0.35f))
        k.ss(hex(0x8a7040)); k.lw = 6f; k.beginPath(); k.moveTo(1010f, 790f); k.lineTo(975f, 790f); k.stroke()
        k.saved {
            k.translate(980f, 790f); k.rotate(sw); k.fs(hex(0xc9a55a)); k.beginPath(); k.moveTo(-22f, 60f); k.quadTo(-22f, 14f, 0f, 12f); k.quadTo(22f, 14f, 22f, 60f); k.closePath(); k.fill()
            k.fillRect(-2f, 0f, 4f, 14f); k.dot(0f, 64f, 6f)
        }
        walker(k, t)
        // rain and puddle splashes
        rainStreaks(k, t, 260, 3, rgba(180, 200, 230, .28f), 2400f, 70f, 0.1f)
        k.ss(rgba(200, 215, 240, .35f)); k.lw = 2f
        val rr = Rnd(12)
        for (i in 0 until 24) {
            val x = rr.f() * SW
            val y = street + 30f + rr.f() * 400f
            val p = fmod(t * 1.6f + rr.f(), 1f)
            k.alpha = 1f - p; k.beginPath(); k.ellipse(x, y, 4f + p * 26f, 1.5f + p * 7f, 0f, 0f, 7f); k.stroke()
        }
        k.alpha = 1f
        vignette(k, 0.45f)
    }

    /** Now and then someone hurries past under an umbrella. */
    private fun walker(k: Sk, t: Float) {
        val q = fmod(t, 22f)
        if (q >= 10f) return
        val x = lerp(-160f, SW + 160f, q / 10f)
        val st = sinf(q * 7f)
        val bob = abs(cosf(q * 7f)) * 6f
        val y = street + 96f
        k.saved {
            k.translate(x, y - bob); k.fs(hex(0x0c0c12)); k.ss(hex(0x0c0c12)); k.cap = Paint.Cap.ROUND
            k.lw = 22f; k.beginPath(); k.moveTo(0f, -150f); k.lineTo(st * 34f, 0f); k.moveTo(0f, -150f); k.lineTo(-st * 34f, 0f); k.stroke()
            k.beginPath(); k.moveTo(-34f, -150f); k.lineTo(-44f, -320f); k.quadTo(0f, -350f, 44f, -320f); k.lineTo(34f, -150f); k.closePath(); k.fill()
            k.beginPath(); k.moveTo(-40f, -110f); k.lineTo(-48f, -200f); k.lineTo(48f, -200f); k.lineTo(40f, -110f); k.fill()
            k.dot(0f, -360f, 30f); k.lw = 6f; k.beginPath(); k.moveTo(20f, -300f); k.lineTo(18f, -470f); k.stroke()
            k.beginPath(); k.moveTo(-150f, -440f); k.quadTo(18f, -560f, 186f, -440f); for (i in 0 until 4) k.quadTo(186f - i * 84f - 42f, -462f, 186f - (i + 1) * 84f, -440f); k.fill()
            k.op = Op.LIGHTER; k.fs(rgba(255, 180, 100, .18f)); k.beginPath(); k.moveTo(-150f, -440f); k.quadTo(18f, -560f, 186f, -440f); k.quadTo(18f, -520f, -150f, -440f); k.fill()
        }
        k.fs(rgba(0, 0, 0, .25f)); k.oval(x, y + 4f, 60f, 10f)
    }
}
