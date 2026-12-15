package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.max

/**
 * "Down the rabbit hole": falling slowly down the well past cupboards, bookshelves, maps and lamps set in the earth,
 * as Carroll's book tells it (not any film). A pocket watch, a teacup, playing cards, a key, a DRINK ME bottle, an
 * open book, a top hat, a half-painted rose and a jar of orange marmalade drift alongside.
 */
internal class RabbitHoleScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = rabbitHoleWake(k, u)

    override val still = 6f

    private val th = 1400f
    private val lamps = arrayOf(170f to 620f, 940f to 980f)

    private fun tile(k: Sk) {
        val r = Rnd(17)
        k.fs(k.lin(0f, 0f, SW, 0f, 0f to hex(0x3a2414), 0.5f to hex(0x1a0f08), 1f to hex(0x3a2414))); k.fillRect(0f, 0f, SW, th)
        for (i in 0 until 260) {
            val x = if (r.f() < 0.5f) r.f() * 300f else SW - r.f() * 300f
            val y = r.f() * th
            k.fs(rgbaf(90f + r.f() * 40f, 60f + r.f() * 30f, 40f + r.f() * 20f, 0.3f + r.f() * 0.4f))
            val rx = 6f + r.f() * 22f
            val ry = 4f + r.f() * 14f
            ell(k, x, y, rx, ry, r.f() * 3f)
        }
        k.ss(rgba(30, 18, 10, .8f)); k.cap = Paint.Cap.ROUND
        for (i in 0 until 14) {
            val left = i % 2 == 0
            val x0 = if (left) 0f else SW
            val y0 = r.f() * th
            val s = if (left) 1f else -1f
            k.lw = 3f + r.f() * 5f
            k.beginPath(); k.moveTo(x0, y0); k.bezTo(x0 + 120f * s, y0 + 40f, x0 + 160f * s, y0 + 140f, x0 + 230f * s, y0 + 120f + r.f() * 80f); k.stroke()
        }
        // things set in the walls: cupboards, a bookshelf, maps and lamps
        fun cupboard(x: Float, y: Float) {
            k.fs(hex(0x5a3418)); k.fillRect(x, y, 200f, 260f); k.fs(hex(0x2a160a)); k.fillRect(x + 14f, y + 14f, 172f, 232f); k.fs(hex(0x6a4020)); k.fillRect(x + 14f, y + 126f, 172f, 10f)
            intArrayOf(hex(0xd8c8a8), hex(0x8a2a2a), hex(0x3a5a8a)).forEachIndexed { i, col -> k.fs(col); k.fillRect(x + 30f + i * 52f, y + 70f, 36f, 56f); k.fs(rgba(255, 255, 255, .2f)); k.fillRect(x + 34f + i * 52f, y + 76f, 5f, 40f) }
            k.fs(hex(0xe8dcc0)); ell(k, x + 100f, y + 236f, 60f, 10f)
        }
        fun shelf(x: Float, y: Float) {
            k.fs(hex(0x4a2a14)); k.fillRect(x, y, 230f, 320f); k.fs(hex(0x1e1008)); k.fillRect(x + 12f, y + 12f, 206f, 296f)
            for (s in 0 until 2) { bookSpines(k, x + 14f, x + 214f, y + 150f + s * 148f, r, intArrayOf(hex(0x7a2a24), hex(0x2a4a6a), hex(0x6a5a20), hex(0x3a5a3a), hex(0x5a2a5a)), 90f, 40f); k.fs(hex(0x4a2a14)); k.fillRect(x + 12f, y + 150f + s * 148f, 206f, 10f) }
        }
        fun map(x: Float, y: Float) = k.saved {
            k.translate(x, y); k.rotate(-0.06f); k.fs(hex(0xd8c39a)); k.fillRect(0f, 0f, 200f, 150f)
            k.ss(rgba(90, 60, 30, .6f)); k.lw = 3f; k.beginPath(); k.moveTo(20f, 100f); k.bezTo(60f, 30f, 110f, 130f, 180f, 50f); k.stroke(); k.beginPath(); k.arc(150f, 110f, 18f, 0f, 7f); k.stroke()
            k.ss(rgba(120, 40, 30, .6f)); k.beginPath(); k.moveTo(30f, 30f); k.lineTo(40f, 40f); k.moveTo(40f, 30f); k.lineTo(30f, 40f); k.stroke()
        }
        fun lamp(x: Float, y: Float) {
            k.fs(hex(0x8a6a30)); k.fillRect(x - 4f, y, 8f, 50f); k.beginPath(); k.moveTo(x - 30f, y); k.lineTo(x + 30f, y); k.lineTo(x + 18f, y - 40f); k.lineTo(x - 18f, y - 40f); k.fill()
            k.fs(rgba(255, 210, 130, .95f)); k.fillRect(x - 16f, y - 36f, 32f, 32f)
        }
        cupboard(20f, 120f); map(860f, 200f); shelf(830f, 560f); lamp(170f, 640f); map(40f, 960f); cupboard(860f, 1050f); lamp(940f, 1000f)
    }

    private class Item(val kind: Char, val x: Float, val y: Float, val s: Float, val sp: Float, val ph: Float, val suit: Char = ' ')

    private val items = listOf(
        Item('w', 420f, 760f, 1f, 0.04f, 0f), Item('u', 720f, 1250f, 0.9f, 0.03f, 1f), Item('j', 360f, 1760f, 0.9f, 0.035f, 2f),
        Item('c', 640f, 560f, 1f, 0.05f, 3f, 'h'), Item('c', 300f, 1200f, 0.8f, 0.045f, 4f, 's'), Item('c', 760f, 1900f, 0.9f, 0.055f, 5f, 'd'),
        Item('k', 600f, 2140f, 1f, 0.04f, 6f), Item('b', 760f, 900f, 1f, 0.032f, 8f), Item('c', 520f, 300f, 0.7f, 0.06f, 7f, 'c'),
        Item('o', 560f, 1480f, 1f, 0.028f, 9f), Item('t', 250f, 2000f, 1f, 0.036f, 10f), Item('r', 820f, 360f, 1f, 0.042f, 11f),
    )

    private class Root(val x: Float, val len: Float, val w: Float, val ph: Float, val kinks: FloatArray, val tw: List<FloatArray>)

    private val roots: List<Root> = run {
        val rr = Rnd(23)
        List(16) {
            val x = 40f + rr.f() * (SW - 80f)
            val len = 120f + rr.f() * 260f
            val w = 3f + rr.f() * 7f
            val ph = rr.f() * 6f
            val kinks = floatArrayOf(rr.f() - 0.5f, rr.f() - 0.5f, rr.f() - 0.5f)
            val tw = List(3) { floatArrayOf(0.3f + rr.f() * 0.6f, (rr.f() - 0.5f) * 2f, 20f + rr.f() * 50f) }
            Root(x, len, w, ph, kinks, tw)
        }
    }

    private fun suit(k: Sk, s: Char, x: Float, y: Float, r: Float) {
        k.beginPath()
        when (s) {
            'h' -> { k.moveTo(x, y + r); k.bezTo(x - r * 1.6f, y - r * 0.2f, x - r * 0.6f, y - r * 1.3f, x, y - r * 0.4f); k.bezTo(x + r * 0.6f, y - r * 1.3f, x + r * 1.6f, y - r * 0.2f, x, y + r) }
            'd' -> { k.moveTo(x, y - r); k.lineTo(x + r * 0.7f, y); k.lineTo(x, y + r); k.lineTo(x - r * 0.7f, y) }
            's' -> { k.moveTo(x, y - r); k.bezTo(x + r * 1.6f, y + r * 0.3f, x + r * 0.5f, y + r * 1.2f, x, y + r * 0.4f); k.bezTo(x - r * 0.5f, y + r * 1.2f, x - r * 1.6f, y + r * 0.3f, x, y - r); k.rect(x - r * 0.12f, y + r * 0.3f, r * 0.24f, r * 0.8f) }
            else -> {
                for ((dx, dy) in listOf(0f to -0.5f, -0.5f to 0.2f, 0.5f to 0.2f)) { k.moveTo(x + dx * r + r * 0.45f, y + dy * r); k.arc(x + dx * r, y + dy * r, r * 0.45f, 0f, 7f) }
                k.rect(x - r * 0.12f, y, r * 0.24f, r)
            }
        }
        k.fill()
    }

    private fun item(k: Sk, it: Item, t: Float) {
        val y = fmod(it.y - t * 120f * it.sp * 10f, SH + 400f) - 200f
        val x = it.x + sinf(t * 0.4f + it.ph) * 40f
        val a = sinf(t * 0.3f + it.ph) * 0.5f + t * it.sp * (if (it.kind == 'c') 4f else 1f)
        k.saved {
            k.translate(x, y); k.rotate(a); k.scale(it.s, it.s)
            when (it.kind) {
                'w' -> {
                    k.ss(hex(0xc9a050)); k.lw = 6f; k.beginPath(); k.arc(0f, -150f, 22f, 0f, 7f); k.stroke()
                    k.beginPath(); k.moveTo(0f, -128f); for (i in 0 until 8) k.arc(sinf(i.toFloat()) * 6f, -170f - i * 26f, 8f, 0f, 7f); k.stroke()
                    k.fs(k.rad(-30f, -30f, 10f, 120f, 0f to hex(0xf6d98a), 1f to hex(0xa07428))); k.dot(0f, 0f, 120f); k.fs(hex(0xb08a3a)); k.fillRect(-16f, -138f, 32f, 24f)
                    k.fs(hex(0xf6efe0)); k.dot(0f, 0f, 98f); k.fs(hex(0x2a2218))
                    for (i in 0 until 12) { val an = i / 12f * 6.283f; k.fillRect(sinf(an) * 84f - 2f, -cosf(an) * 84f - 6f, 4f, 12f) }
                    val tt = t * 2f
                    k.ss(hex(0x2a2218)); k.lw = 7f; k.cap = Paint.Cap.ROUND; k.line(0f, 0f, sinf(tt / 12f) * 50f, -cosf(tt / 12f) * 50f); k.lw = 4f; k.line(0f, 0f, sinf(tt) * 76f, -cosf(tt) * 76f)
                    k.fs(hex(0x8a2a20)); k.dot(0f, 0f, 7f)
                }
                'u' -> {
                    k.fs(hex(0xf2ecdf)); k.oval(0f, 70f, 140f, 26f); k.beginPath(); k.moveTo(-90f, -40f); k.quadTo(-90f, 64f, 0f, 64f); k.quadTo(90f, 64f, 90f, -40f); k.closePath(); k.fill()
                    k.ss(hex(0xf2ecdf)); k.lw = 16f; k.beginPath(); k.arc(100f, 5f, 32f, -1.3f, 1.3f); k.stroke(); k.fs(hex(0x6a3a20)); k.oval(0f, -40f, 90f, 18f)
                    k.ss(hex(0x3a6aa0)); k.lw = 5f; k.beginPath(); k.moveTo(-80f, 0f); k.quadTo(0f, 20f, 80f, 0f); k.stroke(); k.fs(hex(0x3a6aa0)); for (cx in floatArrayOf(-50f, 0f, 50f)) k.dot(cx, 22f, 7f)
                }
                'j' -> {
                    k.fs(rgba(230, 140, 40, .85f)); rrect(k, -70f, -90f, 140f, 180f, 20f); k.fs(hex(0xf0e6cf)); k.fillRect(-80f, -110f, 160f, 30f)
                    k.ss(hex(0xb0453a)); k.lw = 3f; var lx = -76f; while (lx < 80f) { k.line(lx, -110f, lx + 6f, -80f); lx += 12f }
                    k.fs(hex(0xf6efe0)); k.fillRect(-56f, -30f, 112f, 70f); k.fs(hex(0x5a2a14)); k.text("ORANGE", 0f, -4f, 14f, style = Typeface.BOLD); k.text("MARMALADE", 0f, 18f, 14f, style = Typeface.BOLD)
                    k.fs(rgba(255, 255, 255, .3f)); k.fillRect(-58f, -84f, 10f, 150f)
                }
                'c' -> {
                    k.fs(hex(0xf8f4ea)); k.beginPath(); k.path.roundRect(-70f, -100f, 140f, 200f, 12f); k.fill(); k.ss(rgba(0, 0, 0, .15f)); k.lw = 2f; k.stroke()
                    k.fs(if (it.suit == 'h' || it.suit == 'd') hex(0xb0283a) else hex(0x1a1a1a)); suit(k, it.suit, 0f, 0f, 34f); suit(k, it.suit, -44f, -66f, 12f); suit(k, it.suit, 44f, 66f, 12f)
                }
                'b' -> {
                    k.fs(k.rad(-20f, 10f, 6f, 80f, 0f to rgba(150, 200, 230, .9f), 1f to rgba(60, 110, 150, .85f))); k.beginPath(); k.arc(0f, 30f, 70f, 0f, 7f); k.fill(); k.fillRect(-18f, -80f, 36f, 60f)
                    k.fs(hex(0x8a6a40)); k.fillRect(-22f, -104f, 44f, 26f); k.fs(rgba(255, 255, 255, .4f)); ell(k, -30f, 6f, 10f, 26f, 0.4f)
                    k.ss(hex(0xd8c8a0)); k.lw = 2f; k.line(0f, -60f, 40f, -40f)
                    k.saved { k.translate(70f, -30f); k.rotate(0.25f); k.fs(hex(0xefe4c8)); k.fillRect(-46f, -20f, 92f, 40f); k.fs(hex(0x3a2414)); k.text("DRINK ME", 0f, 6f, 15f, style = Typeface.BOLD) }
                }
                'o' -> {
                    val fl = sinf(t * 2.2f + it.ph)
                    k.fs(hex(0x6a2418)); k.beginPath(); k.moveTo(0f, 10f); k.lineTo(-150f, -10f + fl * 18f); k.lineTo(-150f, 90f + fl * 18f); k.lineTo(0f, 110f); k.lineTo(150f, 90f - fl * 18f); k.lineTo(150f, -10f - fl * 18f); k.closePath(); k.fill()
                    for (sd in floatArrayOf(-1f, 1f)) {
                        k.fs(hex(0xf1e7d0)); k.beginPath(); k.moveTo(0f, 4f); k.quadTo(sd * 70f, -18f + sd * fl * 6f, sd * 140f, -4f - sd * fl * 16f); k.lineTo(sd * 140f, 82f - sd * fl * 16f); k.quadTo(sd * 70f, 70f, 0f, 100f); k.closePath(); k.fill()
                        k.ss(rgba(80, 60, 40, .35f)); k.lw = 2f; for (l in 0 until 6) k.line(sd * 16f, 18f + l * 12f, sd * 124f, 12f + l * 12f - sd * fl * 12f)
                    }
                    // a page caught mid-turn
                    val pa = sinf(t * 1.3f + it.ph) * 0.9f
                    val c = cosf(pa)
                    val s = abs(sinf(pa))
                    k.fs(rgba(250, 244, 228, .95f)); k.beginPath(); k.moveTo(0f, 4f); k.quadTo(60f * c, -40f - 30f * s, 130f * c, -10f - 70f * s); k.lineTo(130f * c, 70f - 70f * s); k.quadTo(60f * c, 60f, 0f, 100f); k.closePath(); k.fill()
                    k.ss(rgba(0, 0, 0, .12f)); k.stroke()
                }
                't' -> {
                    k.fs(hex(0x2a2430)); k.oval(0f, 70f, 120f, 26f); k.beginPath(); k.moveTo(-70f, 70f); k.lineTo(-84f, -90f); k.quadTo(0f, -110f, 84f, -90f); k.lineTo(70f, 70f); k.closePath(); k.fill()
                    k.fs(hex(0x3a3242)); k.oval(0f, -92f, 84f, 16f); k.fs(hex(0x7a2a3a)); k.beginPath(); k.moveTo(-74f, 26f); k.lineTo(74f, 26f); k.lineTo(72f, 50f); k.lineTo(-72f, 50f); k.fill()
                    k.saved { k.translate(40f, 20f); k.rotate(-0.2f); k.fs(hex(0xefe4c8)); k.fillRect(-26f, -38f, 52f, 34f); k.fs(hex(0x3a2414)); k.text("10/6", 0f, -14f, 18f, style = Typeface.BOLD) }
                    k.fs(rgba(255, 255, 255, .08f)); k.fillRect(-60f, -80f, 14f, 140f)
                }
                'r' -> {
                    k.ss(hex(0x3a6a30)); k.lw = 7f; k.beginPath(); k.moveTo(0f, 30f); k.quadTo(14f, 110f, -6f, 190f); k.stroke(); k.fs(hex(0x3a6a30)); ell(k, 22f, 110f, 26f, 11f, -0.5f)
                    for (i in 0 until 7) { val an = i / 7f * 6.283f; k.fs(if (cosf(an) > 0f) hex(0xc8203a) else hex(0xf6f0ea)); ell(k, cosf(an) * 30f, sinf(an) * 26f, 30f, 22f, an) }
                    k.fs(hex(0xd82a44)); k.beginPath(); k.arc(8f, 0f, 22f, -1.6f, 1.6f); k.fill(); k.fs(hex(0xece4dc)); k.beginPath(); k.arc(4f, 0f, 22f, 1.6f, 4.7f); k.fill()
                    k.ss(rgba(120, 20, 30, .4f)); k.lw = 3f; k.beginPath(); k.arc(4f, 0f, 11f, 0f, 5f); k.stroke()
                    k.fs(rgba(200, 30, 50, .85f)); for (i in 0 until 3) k.oval(-4f + i * 3f, 44f + i * 16f, 3f, 5f)
                }
                'k' -> {
                    k.ss(hex(0xd8b050)); k.lw = 12f; k.beginPath(); k.arc(-80f, 0f, 34f, 0f, 7f); k.stroke(); k.beginPath(); k.moveTo(-46f, 0f); k.lineTo(90f, 0f); k.moveTo(60f, 0f); k.lineTo(60f, 30f); k.moveTo(84f, 0f); k.lineTo(84f, 24f); k.stroke()
                    k.fs(rgba(255, 240, 200, .6f)); k.dot(-80f, -26f, 6f)
                }
            }
        }
    }

    override fun draw(k: Sk, t: Float) {
        val tl = cached("tile", SW, th) { tile(it) }
        // the walls slide up past us as we fall, very slowly
        val off = fmod(t * 120f, th)
        run { var y = -off; while (y < SH) { k.draw(tl, 0f, y); y += th } }
        k.saved {
            k.op = Op.LIGHTER
            var y = -off
            while (y < SH) { for ((lx, ly) in lamps) glow(k, lx, y + ly - 20f, 320f, rgb(255, 190, 110), 0.22f + 0.04f * sinf(t * 3f + lx)); y += th }
        }
        // the far depths of the hole, darker in the middle
        k.fs(k.rad(SW / 2f, SH / 2f, 50f, 700f, 0f to rgba(10, 5, 2, .6f), 1f to rgba(10, 5, 2, 0f))); k.fillRect(0f, 0f, SW, SH)
        // rings of earth receding below, to give the fall some depth
        k.saved {
            k.op = Op.MULTIPLY
            for (i in 0 until 6) {
                val p = fmod(t * 0.08f + i / 6f, 1f)
                val r = 60f + p * p * 900f
                k.ss(rgba(60, 35, 20, 0.5f * sinf(PIF * p))); k.lw = 6f + p * 40f; k.beginPath(); k.ellipse(SW / 2f, SH / 2f, r * 0.7f, r, 0f, 0f, 7f); k.stroke()
            }
        }
        // daylight from the opening far above, with shafts reaching down
        k.saved {
            k.op = Op.LIGHTER; glow(k, SW / 2f, -120f, 900f, rgb(255, 240, 205), 0.45f)
            k.fs(k.lin(0f, 0f, 0f, 1300f, 0f to rgba(255, 240, 200, .16f), 1f to rgba(255, 240, 200, 0f)))
            for (i in 0 until 5) {
                val x0 = SW / 2f + (i - 2) * 70f
                val sw = sinf(t * 0.3f + i) * 40f
                k.beginPath(); k.moveTo(x0 - 30f, 0f); k.lineTo(x0 + 30f, 0f); k.lineTo(x0 * 1.6f - SW * 0.3f + sw + 120f, 1300f); k.lineTo(x0 * 1.6f - SW * 0.3f + sw - 120f, 1300f); k.closePath(); k.fill()
            }
        }
        // roots dangling from the top, swaying
        k.saved {
            k.cap = Paint.Cap.ROUND; k.ss(hex(0x2a170b))
            for (r in roots) {
                val sw = sinf(t * 0.8f + r.ph) * 18f
                k.lw = r.w; k.beginPath(); k.moveTo(r.x, -10f)
                val p3x = r.x + r.kinks[2] * 60f + sw
                k.bezTo(r.x + r.kinks[0] * 60f + sw * 0.3f, r.len * 0.35f, r.x + r.kinks[1] * 80f + sw * 0.7f, r.len * 0.7f, p3x, r.len); k.stroke()
                k.lw = max(1f, r.w * 0.4f)
                for (tw in r.tw) {
                    val f = tw[0]; val d = tw[1]; val l = tw[2]
                    val bx = r.x + (p3x - r.x) * f
                    val by = r.len * f
                    k.beginPath(); k.moveTo(bx, by); k.quadTo(bx + d * l * 0.6f, by + l * 0.4f, bx + d * l + sw * 0.4f, by + l); k.stroke()
                }
            }
        }
        for (it in items) item(k, it, t)
        // a dreamy shimmer of dust
        k.saved {
            k.op = Op.LIGHTER
            val r = Rnd(99)
            for (i in 0 until 50) {
                val x = r.f() * SW
                val y = fmod(r.f() * SH - t * (40f + r.f() * 80f), SH)
                k.fs(rgba(255, 230, 180, 0.2f + 0.3f * sinf(t * 2f + i))); k.dot(x, y, 1.5f + r.f() * 2.5f)
            }
        }
        vignette(k, 0.6f)
    }
}
