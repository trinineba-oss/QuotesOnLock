package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val DESK_LIFT = 140f

/**
 * "Wizard's library": a tall stone library at night. Floating candles drift and flicker, an owl on the sill turns
 * its head and blinks, potions glow and bubble on the desk, a page of the open spellbook turns, gold sparks rise from
 * it, and clouds pass the moon over a castle on a cliff beyond the arched window. An original scene, drawn in code.
 */
internal class WizardLibraryScene : SketchScene() {
    override val still = 5f

    private val wx = 540f
    private val wtop = 250f
    private val wbot = 1180f
    private val ww = 440f

    private fun archPath(cx: Float, top: Float, bot: Float, w: Float) = SPath().apply {
        moveTo(cx - w / 2f, bot); lineTo(cx - w / 2f, top + w * 0.55f)
        quadTo(cx - w / 2f, top + w * 0.12f, cx, top); quadTo(cx + w / 2f, top + w * 0.12f, cx + w / 2f, top + w * 0.55f); lineTo(cx + w / 2f, bot); close()
    }

    private val arch = archPath(wx, wtop, wbot, ww)
    private var skyL: Layer? = null
    private var farL: Layer? = null

    private fun sky(s: Sk, r: Rnd) {
        s.fs(s.lin(0f, wtop, 0f, wbot, 0f to hex(0x071029), 0.6f to hex(0x1a2f5c), 1f to hex(0x2f4a7c))); s.fillRect(wx - ww, wtop - 20f, ww * 2f, wbot - wtop + 40f)
        for (i in 0 until 160) { s.fs(rgba(230, 236, 255, 0.25f + r.f() * 0.65f)); val x = wx - ww / 2f + r.f() * ww; val y = wtop + r.f() * 620f; s.dot(x, y, r.f() * 1.8f + 0.4f) }
        s.fs(s.rad(632f, 650f, 50f, 330f, 0f to rgba(255, 246, 215, .55f), 0.4f to rgba(200, 215, 255, .16f), 1f to rgba(200, 215, 255, 0f))); s.fillRect(wx - ww, wtop, ww * 2f, 900f)
        s.fs(s.rad(618f, 636f, 8f, 60f, 0f to hex(0xfffbea), 1f to hex(0xefe3c0))); s.dot(632f, 650f, 58f)
        s.fs(rgba(180, 170, 140, .28f)); for ((x, y, rr) in listOf(Triple(615f, 638f, 12f), Triple(648f, 668f, 9f), Triple(626f, 680f, 6f), Triple(652f, 630f, 7f))) s.dot(x, y, rr)
    }

    private fun far(k: Sk, r: Rnd) {
        k.fs(hex(0x0e1b36)); k.beginPath(); k.moveTo(wx - ww, wbot); k.lineTo(wx - ww / 2f, 1000f); k.lineTo(wx - 120f, 960f); k.lineTo(wx - 20f, 985f); k.lineTo(wx + 80f, 1010f); k.lineTo(wx + ww / 2f, 1060f); k.lineTo(wx + ww, wbot); k.fill()
        fun tower(x: Float, base: Float, w: Float, h: Float, roof: Float) { k.fillRect(x - w / 2f, base - h, w, h); k.beginPath(); k.moveTo(x - w / 2f - 6f, base - h); k.lineTo(x, base - h - roof); k.lineTo(x + w / 2f + 6f, base - h); k.fill() }
        k.fs(hex(0x0a1428)); tower(wx - 150f, 975f, 34f, 120f, 60f); tower(wx - 95f, 965f, 46f, 190f, 80f); tower(wx - 40f, 975f, 30f, 110f, 50f); tower(wx + 10f, 990f, 40f, 150f, 70f); k.fillRect(wx - 170f, 900f, 200f, 80f)
        k.fs(rgba(120, 150, 210, .18f)); k.fillRect(wx - 96f, 770f, 3f, 195f); k.fillRect(wx + 9f, 850f, 3f, 140f)
        k.fs(k.lin(0f, 1060f, 0f, wbot, 0f to hex(0x13244a), 1f to hex(0x070e20))); k.fillRect(wx - ww, 1060f, ww * 2f, 200f)
        k.fs(rgba(255, 240, 200, .35f)); for (i in 0 until 9) { val x = 612f - i * 3f + r.f() * 30f; k.fillRect(x, 1070f + i * 12f, 20f + r.f() * 30f, 2f) }
    }

    private val books = intArrayOf(hex(0x6e1f22), hex(0x1f4a35), hex(0x1d2c55), hex(0x5a3a1e), hex(0x7a5a22), hex(0x3b1d40), hex(0x2d3a2a), hex(0x81402a), hex(0x233a4a), hex(0x4a1a2a))

    private fun room(k: Sk, r: Rnd) {
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0x191c2b), 0.6f to hex(0x11131e), 1f to hex(0x0a0b12))); k.fillRect(0f, 0f, SW, SH)
        run {
            var y = 0f; var row = 0
            while (y < SH) {
                var x = -(row % 2) * 90f
                while (x < SW) {
                    val w = 140f + r.f() * 90f
                    val v = r.f()
                    k.fs(rgbaf(140f + v * 40f, 145f + v * 40f, 185f + v * 30f, 0.03f + v * 0.035f)); k.fillRect(x + 3f, y + 3f, w - 6f, 68f)
                    k.fs(rgba(255, 255, 255, .035f)); k.fillRect(x + 3f, y + 3f, w - 6f, 4f); k.fs(rgba(0, 0, 0, .22f)); k.fillRect(x + 3f, y + 64f, w - 6f, 7f)
                    for (j in 0 until 6) { k.fs(rgba(0, 0, 0, 0.1f + r.f() * 0.15f)); val sx = x + r.f() * w; val sy = y + r.f() * 70f; k.fillRect(sx, sy, 2f + r.f() * 4f, 2f + r.f() * 3f) }
                    k.ss(rgba(0, 0, 0, .4f)); k.lw = 3f; k.strokeRect(x, y, w, 74f)
                    x += w
                }
                y += 74f; row++
            }
        }
        // cut the window out, then the glass: a faint tint and diamond leading
        k.saved { k.op = Op.DST_OUT; k.fs(hex(0x000000)); k.fill(arch) }
        k.saved {
            k.clip(arch); k.fs(rgba(120, 150, 210, .07f)); k.fillRect(wx - ww, wtop, ww * 2f, wbot - wtop)
            k.ss(rgba(12, 14, 22, .75f)); k.lw = 2.5f; k.beginPath()
            var d = -1400f
            while (d < 1400f) { k.moveTo(wx - ww + d, wtop); k.lineTo(wx - ww + d + 900f, wtop + 900f * 1.45f); k.moveTo(wx + ww - d, wtop); k.lineTo(wx + ww - d - 900f, wtop + 900f * 1.45f); d += 62f }
            k.stroke()
            k.ss(hex(0x2a2d3b)); k.lw = 14f; k.beginPath(); k.moveTo(wx, wtop + 268f); k.lineTo(wx, wbot); k.moveTo(wx - ww / 2f, 760f); k.lineTo(wx + ww / 2f, 760f); k.stroke()
            k.lw = 9f; k.beginPath(); k.arc(wx, wtop + 205f, 62f, 0f, 7f); k.stroke()
            k.beginPath(); for (i in 0 until 4) { val a = i * PIF / 2f + PIF / 4f; k.moveTo(wx + cosf(a) * 20f + 22f, wtop + 205f + sinf(a) * 20f); k.arc(wx + cosf(a) * 20f, wtop + 205f + sinf(a) * 20f, 22f, 0f, 7f) }; k.stroke()
        }
        k.ss(hex(0x3a3d4e)); k.lw = 38f; k.stroke(arch); k.ss(hex(0x555a70)); k.lw = 4f; k.stroke(arch); k.ss(rgba(0, 0, 0, .5f)); k.lw = 3f; k.stroke(archPath(wx, wtop - 18f, wbot, ww + 36f))
        k.fs(k.lin(0f, wbot, 0f, wbot + 40f, 0f to hex(0x4a4e63), 1f to hex(0x262836))); k.fillRect(wx - ww / 2f - 44f, wbot, ww + 88f, 40f)
        // shelves of books, with a few things that are not books
        fun jar(x: Float, y: Float, s: Rnd): Float {
            k.fs(rgba(160, 190, 170, .25f)); k.fillRect(x, y - 90f, 54f, 90f); k.fs(rgbaf(100f + s.f() * 100f, 80f + s.f() * 60f, 40f, .55f)); k.fillRect(x + 4f, y - 50f, 46f, 46f)
            k.fs(hex(0x5a3d22)); k.fillRect(x - 3f, y - 100f, 60f, 14f); k.fs(rgba(255, 255, 255, .18f)); k.fillRect(x + 8f, y - 84f, 5f, 60f); return 64f
        }
        fun glass(x: Float, y: Float): Float {
            k.fs(hex(0x6a4a26)); k.fillRect(x, y - 110f, 60f, 10f); k.fillRect(x, y - 10f, 60f, 10f); k.fillRect(x + 4f, y - 100f, 5f, 90f); k.fillRect(x + 51f, y - 100f, 5f, 90f)
            k.fs(rgba(200, 220, 240, .22f)); k.beginPath(); k.moveTo(x + 12f, y - 98f); k.lineTo(x + 48f, y - 98f); k.lineTo(x + 32f, y - 58f); k.lineTo(x + 48f, y - 12f); k.lineTo(x + 12f, y - 12f); k.lineTo(x + 28f, y - 58f); k.fill()
            k.fs(rgba(230, 200, 140, .8f)); k.beginPath(); k.moveTo(x + 16f, y - 12f); k.lineTo(x + 44f, y - 12f); k.lineTo(x + 30f, y - 40f); k.fill(); return 70f
        }
        fun scrolls(x: Float, y: Float): Float {
            val sc = intArrayOf(hex(0xd9c9a0), hex(0xcbb98c), hex(0xe2d4ae))
            for (i in 0 until 3) { k.fs(sc[i]); k.oval(x + 30f + (i % 2) * 24f, y - 18f - i * 26f, 30f, 15f); k.fs(rgba(90, 60, 30, .5f)); k.oval(x + 8f + (i % 2) * 24f, y - 18f - i * 26f, 6f, 13f) }
            return 90f
        }
        fun shelf(x0: Float, x1: Float, seed: Int) {
            val s = Rnd(seed)
            k.fs(hex(0x1e130b)); k.fillRect(x0, 160f, x1 - x0, 1800f)
            var sy = 400f
            while (sy <= 1900f) { k.fs(k.lin(0f, sy - 250f, 0f, sy, 0f to rgba(0, 0, 0, .6f), 0.3f to rgba(0, 0, 0, .1f), 1f to rgba(40, 24, 12, .3f))); k.fillRect(x0, sy - 228f, x1 - x0, 228f); sy += 250f }
            k.fs(hex(0x3a2516)); k.fillRect(x0 - 10f, 140f, x1 - x0 + 20f, 30f); k.fillRect(x0 - 6f, 160f, 22f, 1800f); k.fillRect(x1 - 16f, 160f, 22f, 1800f)
            sy = 400f
            while (sy <= 1900f) {
                var x = x0 + 18f
                while (x < x1 - 30f) {
                    val rr = s.f()
                    if (rr < 0.05f && x + 70f < x1 - 20f) { x += jar(x, sy, s); continue }
                    if (rr < 0.08f && x + 70f < x1 - 20f) { x += glass(x, sy); continue }
                    if (rr < 0.11f && x + 90f < x1 - 20f) { x += scrolls(x, sy); continue }
                    val flat = rr < 0.17f && x + 130f < x1 - 20f
                    val bw = 22f + s.f() * 26f
                    val bh = 140f + s.f() * 80f
                    val col = books[(s.f() * books.size).toInt()]
                    if (flat) {
                        val fh = 24f + s.f() * 12f
                        for (j in 0 until 3) { k.fs(books[(s.f() * books.size).toInt()]); k.fillRect(x + j * 4f, sy - fh * (j + 1), 116f, fh - 3f); k.fs(rgba(230, 215, 180, .5f)); k.fillRect(x + j * 4f + 110f, sy - fh * (j + 1) + 3f, 4f, fh - 9f) }
                        x += 128f; continue
                    }
                    val lean = if (s.f() < 0.08f && x + bw + 30f < x1 - 20f) 0.13f else 0f
                    k.saved {
                        k.translate(x, sy); k.rotate(lean)
                        k.fs(col); rrect4(k, 0f, -bh, bw, bh, 4f, 4f, 0f, 0f); k.fill()
                        k.fs(k.lin(0f, 0f, bw, 0f, 0f to rgba(0, 0, 0, .5f), 0.3f to rgba(255, 255, 255, .09f), 0.55f to rgba(255, 255, 255, .02f), 1f to rgba(0, 0, 0, .45f))); k.fill()
                        k.fs(rgba(0, 0, 0, .35f)); k.fillRect(0f, -bh + 40f, bw, 3f); k.fillRect(0f, -50f, bw, 3f)
                        k.fs(rgba(214, 170, 90, .8f)); k.fillRect(2f, -bh + 16f, bw - 4f, 2.5f); k.fillRect(2f, -bh + 24f, bw - 4f, 1.5f); k.fillRect(2f, -30f, bw - 4f, 2.5f)
                        val lab = s.f()
                        if (lab < 0.45f) { k.fs(rgba(20, 12, 8, .55f)); k.fillRect(4f, -bh * 0.62f, bw - 8f, 34f); k.fs(rgba(214, 170, 90, .7f)); k.fillRect(7f, -bh * 0.62f + 10f, bw - 14f, 2f); k.fillRect(7f, -bh * 0.62f + 18f, (bw - 14f) * 0.7f, 2f) }
                        else if (lab < 0.7f) { k.ss(rgba(214, 170, 90, .6f)); k.lw = 1.5f; k.beginPath(); k.moveTo(bw / 2f, -bh * 0.6f); k.lineTo(bw - 5f, -bh * 0.5f); k.lineTo(bw / 2f, -bh * 0.4f); k.lineTo(5f, -bh * 0.5f); k.closePath(); k.stroke() }
                    }
                    x += bw + (if (lean != 0f) 20f else 1.5f)
                }
                k.fs(k.lin(0f, sy, 0f, sy + 22f, 0f to hex(0x5a3a22), 1f to hex(0x3a2414))); k.fillRect(x0, sy, x1 - x0, 22f); k.fs(rgba(0, 0, 0, .5f)); k.fillRect(x0, sy + 22f, x1 - x0, 14f)
                sy += 250f
            }
        }
        shelf(-20f, 290f, 3); shelf(790f, 1100f, 9)
        k.fs(k.lin(0f, 0f, SW, 0f, 0f to rgba(0, 0, 0, .5f), 0.3f to rgba(0, 0, 0, 0f), 0.7f to rgba(0, 0, 0, 0f), 1f to rgba(0, 0, 0, .5f))); k.fillRect(0f, 0f, SW, SH)
        k.saved {
            k.translate(0f, -DESK_LIFT)
            // desk with the open book and inkpot (the quill and potions move, so they are drawn each frame)
            k.fs(k.lin(0f, 1960f, 0f, SH, 0f to hex(0x4f321c), 0.08f to hex(0x311e10), 1f to hex(0x130b05))); k.fillRect(0f, 1960f, SW, SH - 1960f + DESK_LIFT)
            k.ss(rgba(0, 0, 0, .25f)); k.lw = 2f
            for (i in 0 until 14) { val y = 1990f + i * 26f + r.f() * 10f; val c1 = y + r.f() * 16f - 8f; val c2 = y + r.f() * 16f - 8f; k.beginPath(); k.moveTo(0f, y); k.bezTo(300f, c1, 700f, c2, SW, y); k.stroke() }
            k.fs(rgba(255, 220, 160, .1f)); k.fillRect(0f, 1960f, SW, 5f)
            k.fs(rgba(0, 0, 0, .45f)); k.oval(540f, 2150f, 250f, 26f)
            k.fs(hex(0x5a1e1e)); k.beginPath(); k.moveTo(330f, 2140f); k.lineTo(380f, 1990f); k.lineTo(700f, 1990f); k.lineTo(750f, 2140f); k.closePath(); k.fill()
            k.fs(rgba(214, 170, 90, .6f)); k.fillRect(338f, 2128f, 404f, 4f)
            fun page(a: Float, b: Float) {
                k.fs(k.lin(a, 0f, 540f, 0f, 0f to hex(0xefe3c4), 0.85f to hex(0xe2d3ae), 1f to hex(0xbfae86)))
                k.beginPath(); k.moveTo(a, 2125f); k.quadTo((a + 540f) / 2f, 2105f, 540f, 2130f); k.lineTo(540f, 1985f); k.quadTo((b + 540f) / 2f, 1965f, b, 1980f); k.closePath(); k.fill()
            }
            page(350f, 395f); page(730f, 685f)
            k.ss(rgba(70, 50, 30, .45f)); k.lw = 3f; for (i in 0 until 7) { val y = 2010f + i * 16f; k.beginPath(); k.moveTo(410f - i * 4f, y); k.lineTo(520f, y + 3f); k.moveTo(560f, y + 3f); k.lineTo(670f + i * 4f, y); k.stroke() }
            k.ss(rgba(140, 40, 30, .75f)); k.lw = 2f; k.beginPath(); k.arc(460f, 2004f, 14f, 0f, 7f); k.moveTo(446f, 2004f); k.lineTo(474f, 2004f); k.stroke(); k.fs(rgba(140, 40, 30, .8f)); k.fillRect(420f, 2008f, 8f, 8f)
            k.fs(hex(0x10131c)); k.oval(830f, 2010f, 36f, 18f); k.fillRect(800f, 1970f, 60f, 40f); k.fs(hex(0x1b2030)); k.oval(830f, 1970f, 30f, 10f)
            k.fs(rgba(255, 255, 255, .12f)); k.fillRect(806f, 1976f, 6f, 30f)
        }
    }

    private class Candle(val x: Float, val y: Float, val d: Float, val ph: Float, val f: Float, val drips: List<Pair<Float, Float>>)
    private class Mote(val u: Float, val v: Float, val s: Float, val ph: Float)
    private class Cloud(val y: Float, val w: Float, val sp: Float, val ph: Float)

    private val candles: List<Candle>
    private val dust: List<Mote>
    private val sparks: List<Mote>
    private val clouds: List<Cloud>

    init {
        val c = Rnd(33)
        candles = List(16) {
            val d = 0.45f + c.f() * 0.7f; val x = 120f + c.f() * 840f; val y = 330f + c.f() * 1350f; val ph = c.f() * 6.28f; val f = c.f() * 6.28f
            val n = 1 + (c.f() * 3f).toInt()
            Candle(x, y, d, ph, f, List(n) { val a = c.f() - 0.5f; a to (0.15f + c.f() * 0.35f) })
        }.sortedBy { it.d }
        dust = List(70) { val u = c.f(); val v = c.f(); val s = 1f + c.f() * 2.5f; Mote(u, v, s, c.f() * 6.28f) }
        sparks = List(26) { val u = c.f(); val v = c.f(); val ph = c.f() * 6.28f; Mote(u, v, 1.5f + c.f() * 2.5f, ph) }
        clouds = List(5) { i -> val y = 520f + i * 70f + c.f() * 40f; val w = 180f + c.f() * 160f; val sp = 6f + c.f() * 6f; Cloud(y, w, sp, c.f() * 900f) }
    }

    private fun bottle(k: Sk, x: Float, y: Float, w: Float, h: Float, col: Int, glowC: Int, t: Float, ph: Float) {
        val p = 0.5f + 0.5f * sinf(t * 1.4f + ph)
        k.saved {
            k.op = Op.LIGHTER
            k.fs(k.rad(x, y - h * 0.3f, 4f, w * 2.6f, 0f to withA(glowC, 0.2f + 0.16f * p), 1f to withA(glowC, 0f))); k.fillRect(x - w * 3f, y - h * 1.4f, w * 6f, h * 2f)
            k.fs(k.rad(x, y + 6f, 2f, w * 1.8f, 0f to withA(glowC, 0.25f * p + 0.1f), 1f to withA(glowC, 0f))); k.oval(x, y + 6f, w * 1.8f, 14f)
        }
        k.fs(col); k.oval(x, y - h * 0.3f, w, h * 0.3f); k.fillRect(x - w * 0.22f, y - h, w * 0.44f, h * 0.5f)
        k.fs(withA(glowC, 0.55f + 0.3f * p)); k.oval(x, y - h * 0.22f, w * 0.82f, h * 0.2f)
        // bubbles rising in the potion
        k.fs(rgba(255, 255, 255, .55f))
        for (i in 0 until 5) { val q = fmod(t * 0.5f + i * 0.21f + ph, 1f); k.alpha = sinf(PIF * q); k.dot(x + sinf(i * 7f + t * 2f) * w * 0.45f, y - h * 0.08f - q * h * 0.32f, 2.2f + (i % 3)) }
        k.alpha = 1f
        k.fs(hex(0x6b4a2a)); k.fillRect(x - w * 0.26f, y - h - 14f, w * 0.52f, 18f); k.fs(rgba(255, 255, 255, .28f)); k.fillRect(x - w * 0.62f, y - h * 0.46f, 6f, h * 0.2f)
    }

    override fun draw(k: Sk, t: Float) {
        val rm = cached("room", SW, SH) { q ->
            val r = Rnd(7)
            val f = min(1f, px)
            skyL = Sk.layer(SW, 1260f, f) { sky(it, r) }
            farL = Sk.layer(SW, 1260f, f) { far(it, r) }
            room(q, r)
        }
        // the sky behind the glass, with clouds drifting over the moon and lights in the castle
        skyL?.let { k.draw(it, 0f, 0f) }
        k.saved {
            k.clip(arch)
            for (cl in clouds) {
                val x = fmod(cl.ph + t * cl.sp, 1100f) - 300f
                k.saved {
                    k.translate(x, cl.y); k.scale(1f, 0.28f); k.translate(-x, -cl.y)
                    k.fs(k.rad(x, cl.y, 10f, cl.w, 0f to rgba(120, 140, 190, .28f), 0.6f to rgba(90, 110, 160, .12f), 1f to rgba(90, 110, 160, 0f))); k.dot(x, cl.y, cl.w)
                }
            }
            farL?.let { k.draw(it, 0f, 0f) }
            for ((i, xy) in listOf(wx - 95f to 840f, wx - 95f to 880f, wx + 10f to 900f, wx - 150f to 920f, wx - 60f to 935f, wx - 120f to 945f).withIndex()) {
                val a = 0.55f + 0.45f * sinf(t * (0.7f + i * 0.13f) + i * 2f)
                k.fs(rgba(255, 200, 110, a)); k.fillRect(xy.first - 3f, xy.second, 6f, 10f)
            }
        }
        k.draw(rm, 0f, 0f)
        // moonlight shaft and dust
        k.saved {
            k.op = Op.LIGHTER
            val sh = SPath().apply { moveTo(wx - 170f, 760f); lineTo(wx + 220f, 760f); lineTo(wx + 120f, 2000f); lineTo(wx - 520f, 2000f); close() }
            k.fs(k.lin(0f, 760f, 0f, 2000f, 0f to rgba(150, 180, 255, 0.11f + 0.025f * sinf(t * 0.3f)), 1f to rgba(150, 180, 255, 0f))); k.fill(sh)
            k.clip(sh)
            for (d in dust) {
                val v = fmod(d.v + t * 0.012f, 1f)
                val y = 760f + v * 1240f
                val x = wx - 170f + d.u * 390f - v * 420f + sinf(t * 0.5f + d.ph) * 18f
                val a = 0.55f * sinf(PIF * v) * (0.6f + 0.4f * sinf(t * 1.7f + d.ph))
                k.fs(rgba(220, 230, 255, a)); k.dot(x, y, d.s)
            }
        }
        // floating candles, far ones first and a little dimmer; a new quote makes them all flare and bob up together
        val flare = wakeFlash(waking, 0.05f, 2.4f, 0.2f)
        for (c in candles) {
            val s = c.d
            val x = c.x + sinf(t * 0.23f + c.ph) * 10f
            val y = c.y + sinf(t * 0.55f + c.ph) * 16f * s - 26f * s * flare
            val w = 34f * s
            val h = 150f * s
            val dim = 0.55f + 0.45f * min(1f, (s - 0.45f) / 0.7f)
            val fl = 0.85f + 0.15f * sinf(t * 9f + c.f) * sinf(t * 5.3f + c.f * 2f) + 0.75f * flare
            k.saved {
                k.op = Op.LIGHTER
                k.fs(k.rad(x, y - h / 2f - 18f * s, 2f, 190f * s * fl, 0f to rgba(255, 190, 100, 0.3f * fl * dim), 0.4f to rgba(255, 160, 70, 0.08f * fl * dim), 1f to rgba(255, 170, 80, 0f)))
                k.fillRect(x - 220f * s, y - h / 2f - 220f * s, 440f * s, 440f * s)
            }
            k.alpha = dim
            k.fs(k.lin(x - w / 2f, 0f, x + w / 2f, 0f, 0f to hex(0xa8977a), 0.4f to hex(0xf6ecd6), 1f to hex(0x8e7e63))); k.fillRect(x - w / 2f, y - h / 2f, w, h)
            k.fs(k.lin(0f, y - h / 2f, 0f, y - h / 2f + 40f * s, 0f to rgba(255, 220, 160, .45f), 1f to rgba(255, 220, 160, 0f))); k.fillRect(x - w / 2f, y - h / 2f, w, 40f * s)
            k.fs(rgba(255, 240, 210, .95f)); k.oval(x, y - h / 2f, w / 2f, 4f * s)
            for ((dx, len) in c.drips) { k.fs(rgba(245, 235, 212, .95f)); rrect(k, x + dx * w * 0.9f - 3.5f * s, y - h / 2f, 7f * s, h * len, 3.5f * s) }
            k.fs(hex(0x2a1d10)); k.fillRect(x - 1.5f * s, y - h / 2f - 8f * s, 3f * s, 9f * s)
            val fx = x + sinf(t * 3f + c.f) * 1.5f * s
            val fy = y - h / 2f - 8f * s
            val fh = 32f * s * fl
            k.saved {
                k.op = Op.LIGHTER; k.fs(rgba(255, 190, 110, .9f)); k.beginPath(); k.moveTo(fx, fy - fh); k.quadTo(fx + 9f * s, fy - fh * 0.3f, fx, fy); k.quadTo(fx - 9f * s, fy - fh * 0.3f, fx, fy - fh); k.fill()
                k.fs(rgba(255, 250, 230, .95f)); k.oval(fx, fy - fh * 0.32f, 3f * s, fh * 0.25f)
                k.fs(rgba(120, 160, 255, .5f)); k.oval(fx, fy - 2f * s, 2.5f * s, 4f * s)
            }
            k.alpha = 1f
        }
        owl(k, t)
        k.saved {
            k.translate(0f, -DESK_LIFT)
            // potions and the quill, which sways a little as if a draught moves it
            bottle(k, 180f, 2040f, 46f, 120f, hex(0x163020), rgb(110, 255, 150), t, 0f); bottle(k, 270f, 2050f, 30f, 170f, hex(0x24163a), rgb(190, 120, 255), t, 2f); bottle(k, 960f, 2045f, 38f, 100f, hex(0x30160f), rgb(255, 140, 90), t, 4f)
            k.saved {
                k.translate(830f, 1968f); k.rotate(-0.45f + sinf(t * 0.7f) * 0.025f)
                k.fs(k.lin(-12f, 0f, 18f, 0f, 0f to hex(0xcfc7b6), 1f to hex(0xf4efe4))); k.beginPath(); k.moveTo(0f, 0f); k.quadTo(-24f, -110f, 6f, -232f); k.quadTo(22f, -110f, 0f, 0f); k.fill()
                k.ss(rgba(120, 110, 95, .6f)); k.lw = 2f; k.beginPath(); k.moveTo(0f, 0f); k.lineTo(4f, -225f)
                for (i in 1 until 12) { k.moveTo(2f, -i * 18f); k.lineTo(-10f, -i * 18f + 10f); k.moveTo(3f, -i * 18f); k.lineTo(13f, -i * 18f + 9f) }
                k.stroke()
            }
            // a page turns every twelve seconds
            val pt = fmod(t, 12f) / 1.8f
            if (pt < 1f) {
                val e = 0.5f - 0.5f * cosf(PIF * pt)
                val ex = 730f - e * 380f
                val lift = sinf(PIF * e) * 70f
                k.fs(k.lin(540f, 0f, if (abs(ex - 540f) < 0.5f) 541f else ex, 0f, 0f to hex(0xd8c89f), 1f to (if (e < 0.5f) hex(0xf3e8cc) else hex(0xe4d6b2))))
                k.beginPath(); k.moveTo(540f, 2130f); k.quadTo((540f + ex) / 2f, 2110f - lift, ex, 2125f - lift * 0.6f)
                k.lineTo(ex + (if (e < 0.5f) -45f else 45f) * (1f - abs(0.5f - e) * 2f) - (e - 0.5f) * 90f, 1980f - lift * 0.6f); k.quadTo((540f + ex) / 2f, 1965f - lift, 540f, 1985f); k.closePath(); k.fill()
                k.fs(rgba(0, 0, 0, .12f)); k.fill()
            }
            // gold sparks rising from the book, and its glow
            k.saved {
                k.op = Op.LIGHTER
                k.fs(k.rad(540f, 2050f, 10f, 280f, 0f to rgba(255, 215, 140, 0.2f + 0.06f * sinf(t * 0.9f)), 1f to rgba(255, 215, 140, 0f))); k.fillRect(260f, 1780f, 560f, 420f)
                for (p in sparks) {
                    val q = fmod(p.v + t * 0.07f, 1f)
                    val x = 420f + p.u * 240f + sinf(t * 0.8f + p.ph) * 30f * q
                    val y = 2040f - q * 520f
                    val a = sinf(PIF * q) * (0.5f + 0.5f * sinf(t * 4f + p.ph))
                    k.fs(rgba(255, 220, 140, a)); k.dot(x, y, p.s * (1f - q * 0.5f))
                }
            }
        }
        // light: warm from the candles below, cool from the moon above, darker corners
        k.saved { k.op = Op.SOFT_LIGHT; k.fs(k.lin(0f, 0f, 0f, SH, 0f to rgba(90, 120, 200, .35f), 0.55f to rgba(255, 190, 120, .18f), 1f to rgba(255, 170, 90, .35f))); k.fillRect(0f, 0f, SW, SH) }
        k.fs(k.rad(SW / 2f, SH * 0.5f, SH * 0.3f, SH * 0.75f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(0, 0, 0, .45f))); k.fillRect(0f, 0f, SW, SH)
    }

    /** The owl on the sill, with feathers, wings, a slow head turn and a blink. */
    private fun owl(k: Sk, t: Float) {
        val ox = 700f
        val oy = 1186f
        val sl = sinf(t * 0.21f)
        val look = max(if (sl > 0.8f) min(1f, (sl - 0.8f) * 8f) else 0f, wakeRamp(waking, 0.2f, 0.7f) * (1f - wakeRamp(waking, 2.0f, 2.5f)))
        val bl = fmod(t, 6.5f)
        // a new quote: the owl turns to look in and blinks, slowly, twice
        val wl = waking
        val blink = if (wl >= 0f) (wl > 0.9f && wl < 1.12f) || (wl > 1.35f && wl < 1.55f) else bl < 0.16f || (bl > 0.3f && bl < 0.42f)
        k.fs(k.lin(ox - 50f, 0f, ox + 50f, 0f, 0f to hex(0x16110c), 1f to hex(0x2a1f15))); k.oval(ox, oy - 70f, 52f, 80f)
        k.fs(hex(0x3a2c1d)); k.oval(ox + 4f, oy - 58f, 32f, 56f)
        k.ss(rgba(20, 14, 8, .8f)); k.lw = 2.5f
        for (r in 0 until 4) for (i in -1..1) { val x = ox + 4f + i * 14f + (r % 2) * 7f; val y = oy - 92f + r * 20f; k.beginPath(); k.moveTo(x - 5f, y); k.lineTo(x, y + 6f); k.lineTo(x + 5f, y); k.stroke() }
        k.fs(hex(0x120d08)); ell(k, ox - 40f, oy - 62f, 20f, 62f, 0.12f); ell(k, ox + 44f, oy - 62f, 18f, 60f, -0.12f)
        k.fs(rgba(150, 170, 220, .25f)); ell(k, ox - 48f, oy - 80f, 5f, 40f, 0.12f)
        k.fs(hex(0xc9a050)); for (dx in floatArrayOf(-12f, -2f, 12f, 22f)) k.fillRect(ox + dx, oy - 6f, 4f, 8f)
        k.saved {
            k.translate(ox - look * 12f, oy - 152f); k.rotate(-look * 0.12f); k.fs(hex(0x211910)); k.oval(0f, 0f, 48f, 42f)
            k.beginPath(); k.moveTo(-42f, -16f); k.lineTo(-36f, -62f); k.lineTo(-14f, -30f); k.moveTo(42f, -16f); k.lineTo(36f, -62f); k.lineTo(14f, -30f); k.fill()
            k.fs(hex(0x3d2e1e)); for (ex in floatArrayOf(-19f, 19f)) k.dot(ex, 0f, 19f)
            for (ex in floatArrayOf(-19f, 19f)) {
                if (blink) { k.ss(hex(0x8a6a30)); k.lw = 3f; k.beginPath(); k.moveTo(ex - 10f, 1f); k.quadTo(ex, 6f, ex + 10f, 1f); k.stroke(); continue }
                k.fs(k.rad(ex, 0f, 2f, 12f, 0f to hex(0xffd068), 1f to hex(0xd08a20))); k.dot(ex, 0f, 12f)
                k.fs(hex(0x0d0804)); k.dot(ex - look * 4f, 0f, 6f); k.fs(rgba(255, 255, 255, .85f)); k.dot(ex - look * 4f - 2f, -3f, 1.8f)
            }
            k.fs(hex(0x5a4428)); k.beginPath(); k.moveTo(-5f, 12f); k.lineTo(5f, 12f); k.lineTo(0f, 24f); k.fill()
        }
    }
}
