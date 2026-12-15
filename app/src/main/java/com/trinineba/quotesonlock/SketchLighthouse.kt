package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * "Lighthouse keeper": inside the lamp room. The Fresnel lens turns once every 32 s with four bull's-eyes, so the
 * light flashes toward you every 8 s while beams sweep out over the night sea; raindrops sit on the helical glazing,
 * whitecaps rise on the swell and a gull crosses now and then. The parapet and iron floor sit under the tab bar.
 */
internal class LighthouseScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = lighthouseWake(k, u)

    override val still = 4.5f

    private val stars = Array(60) { i -> floatArrayOf(hashD(i * 2.7f) * 300f, 40f + hashD(i * 6.1f) * 300f, .3f + hashI(i) * .7f) }
    private val panels = FloatArray(4)

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun room(): Layer = cached("room", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 466f, 520f, 0f to hex(0x3a201b), 1f to hex(0x24130f))); c.fillRect(0f, 466f, 300f, 54f)
        c.fs(rgba(0, 0, 0, .5f)); c.fillRect(0f, 466f, 300f, 3f)
        c.fs(rgba(255, 220, 180, .14f)); run { var x = 8f; while (x < 300f) { c.dot(x, 476f, 1.2f); c.dot(x, 510f, 1.2f); x += 22f } }
        c.fs(vlin(c, 520f, 650f, 0f to hex(0x14161b), 1f to hex(0x08090c))); c.fillRect(0f, 520f, 300f, 130f)
        c.ss(rgba(255, 255, 255, .04f)); c.lw = 1f
        for (i in 0 until 40) for (j in 0 until 8) {
            val y = 530f + j * 15f + (i % 2) * 7f; val x = ((i * 13 + j * 5) % 300).toFloat(); c.line(x, y, x + 5f, y - 2f)
        }
        c.fs(hex(0x0a0c11)); c.beginPath(); c.moveTo(0f, 0f); c.lineTo(300f, 0f); c.lineTo(300f, 34f); c.quadTo(150f, 56f, 0f, 34f); c.fill()
        c.ss(rgba(190, 150, 90, .35f)); c.lw = 1f; c.beginPath(); c.moveTo(0f, 36f); c.quadTo(150f, 58f, 300f, 36f); c.stroke()
        // the pedestal
        c.fs(vlin(c, 432f, 470f, 0f to hex(0x2a4a3f), 1f to hex(0x14261f)))
        c.beginPath(); c.moveTo(112f, 432f); c.lineTo(188f, 432f); c.lineTo(200f, 470f); c.lineTo(100f, 470f); c.fill()
        c.fs(rgba(214, 170, 98, .8f)); c.fillRect(104f, 466f, 92f, 2f); c.fillRect(110f, 432f, 80f, 2f)
        c.ss(rgba(214, 170, 98, .4f)); c.lw = .8f; c.beginPath(); c.arc(150f, 452f, 9f, 0f, TAU); c.stroke()
    }

    private fun paint(k: Sk, t: Float) {
        val a = fmod(t, 32f) * TAU / 32f
        var flash = 0f
        for (i in 0 until 4) { panels[i] = a + i * TAU / 4f; flash = max(flash, max(0f, cosf(panels[i])).pow(40)) }
        // sky, moon and clouds
        k.fs(vlin(k, 0f, 372f, 0f to hex(0x050b16), .7f to hex(0x0f1d33), 1f to hex(0x22344e))); k.fillRect(0f, 0f, 300f, 372f)
        for (s in stars) { val tw = sinf(t * .7f + s[0] * 3.1f); k.fs(rgba(220, 230, 255, .25f + .3f * tw * tw)); k.fillRect(s[0], s[1], s[2], s[2]) }
        glowAt(k, 240f, 196f, 80f, 0xaabee6, .18f)
        k.fs(hex(0xeef0e6)); k.dot(240f, 196f, 10f)
        for (i in 0 until 5) {
            val x = fmod(i * 97f + t * (3f + i), 420f) - 60f; val y = 90f + i * 38f
            k.fs(rgba(30, 42, 62, .55f)); k.oval(x, y, 60f + i * 8f, 9f); k.oval(x + 30f, y - 5f, 34f, 8f)
        }
        // the sea: swell, whitecaps, the moon's path, a ship far off
        k.fs(vlin(k, 372f, 470f, 0f to hex(0x132339), 1f to hex(0x050a12))); k.fillRect(0f, 372f, 300f, 98f)
        for (i in 0 until 26) {
            val u = fmod(i / 26f + t * .015f, 1f); val y = 372f + u * u * 98f; val w = 30f + u * 140f
            k.ss(rgba(150, 180, 210, .05f + .06f * u)); k.lw = .6f + u
            val x = fmod(hashI(i) * 300f + t * 4f * (1f + u), 360f) - 30f
            k.beginPath(); k.moveTo(x, y); k.quadTo(x + w / 2f, y - 1.5f, x + w, y); k.stroke()
            val cap = sinf(t * .8f + i * 2.3f)
            if (cap > .85f) { k.fs(rgba(230, 240, 250, (cap - .85f) * 2.5f * (.3f + u))); k.fillRect(x + w * .4f, y - 1f, w * .2f, 1f + u) }
        }
        val f3 = floor(t * 3f)
        for (i in 0 until 40) {
            val y = 374f + (i / 40f).pow(1.4f) * 94f; val sp = 3f + (y - 372f) * .35f
            if (hashD(i + f3 * 1.37f) > .55f) { k.fs(rgba(230, 235, 220, .25f + .3f * hashD(i * 3f))); k.fillRect(240f + (hashD(i * 7.1f) - .5f) * sp * 2f, y, 2f + sp * .4f, .9f) }
        }
        if (fmod(t, 3f) < .6f) glowAt(k, 52f, 370f, 8f, 0xff3c32, .7f)
        k.fs(hex(0xff6a5a)); k.fillRect(51f, 369f, 1.5f, 1.5f)
        // beams through the haze
        k.op = Op.LIGHTER
        for (p in panels) {
            val s = sinf(p); val co = cosf(p); val dir = if (s == 0f) 1f else sign(s); val len = abs(s) * 320f
            if (len < 10f) continue
            val al = .22f * sqrt(abs(s)) * (if (co > 0f) 1f else .45f); val sx = 150f + dir * 30f; val ex = sx + dir * len; val spread = 7f + len * .2f
            k.fs(k.lin(sx, 0f, ex, 0f, 0f to rgba(255, 240, 200, al), 1f to rgba(255, 240, 200, 0f)))
            k.beginPath(); k.moveTo(sx, 304f); k.lineTo(ex, 310f - spread); k.lineTo(ex, 310f + spread); k.lineTo(sx, 316f); k.fill()
        }
        glowAt(k, 150f, 420f, 140f, 0xfff0c8, .18f * flash)
        k.op = Op.OVER
        // a gull, now and then
        val gp = fmod(t, 18f) / 8f
        if (gp < 1f) {
            val x = -20f + gp * 340f; val y = 230f - 36f * sinf(gp * PIF); val fl = sinf(t * 8f) * 4f
            k.ss(rgba(225, 230, 240, .85f)); k.lw = 1.3f; k.beginPath()
            k.moveTo(x - 9f, y - fl); k.quadTo(x - 4f, y - 4f - fl * .3f, x, y); k.quadTo(x + 4f, y - 4f - fl * .3f, x + 9f, y - fl); k.stroke()
        }
        // the glazing: helical astragals, raindrops, darker toward the curved edges
        k.ss(hex(0x0c0f14)); k.lw = 3f
        for (q in -6 until 10) { k.line(q * 62f, 40f, q * 62f + 230f, 466f); k.line(q * 62f + 230f, 40f, q * 62f, 466f) }
        k.fs(hex(0x0c0f14)); k.fillRect(0f, 252f, 300f, 3f)
        for (i in 0 until 70) {
            val slide = hashD(i * 5.5f) > .85f; val x = hashD(i * 2.9f) * 300f
            val y = 44f + fmod(hashD(i * 7.3f) * 420f + (if (slide) t * (4f + hashI(i) * 6f) else 0f), 420f); val r = .6f + hashD(i * 1.3f) * 1.1f
            k.fs(rgba(200, 215, 230, .10f + .18f * flash)); k.dot(x, y, r)
            k.fs(rgba(255, 255, 255, .25f + .4f * flash)); k.fillRect(x - r * .4f, y - r * .5f, .5f, .5f)
            if (slide) { k.ss(rgba(200, 215, 230, .07f)); k.lw = r * .8f; k.line(x, y - 14f, x, y) }
        }
        k.fs(k.lin(0f, 0f, 300f, 0f, 0f to rgba(4, 6, 10, .75f), .25f to rgba(4, 6, 10, 0f), .75f to rgba(4, 6, 10, 0f), 1f to rgba(4, 6, 10, .75f)))
        k.fillRect(0f, 36f, 300f, 432f)
        k.draw(room(), 0f, 0f, MW, MH)
        // the lens
        val lx0 = 94f; val lx1 = 206f; val cx = 150f; val rr = 56f
        glowAt(k, cx, 310f, 150f, 0xffd28c, .16f + .25f * flash)
        k.fs(rgba(170, 215, 225, .10f)); k.fillRect(lx0, 196f, lx1 - lx0, 236f)
        for ((b0, b1) in arrayOf(198f to 270f, 352f to 430f)) {
            val n = 10
            val mid = rgba(255, 245, 215, .35f + .2f * flash)
            val sh = k.lin(lx0, 0f, lx1, 0f, 0f to rgba(120, 170, 185, .18f), .45f to mid, .55f to mid, 1f to rgba(120, 170, 185, .18f))
            for (i in 0 until n) {
                val y = b0 + (b1 - b0) * i / n; val h = (b1 - b0) / n
                val ya = y + h * .2f; val yb = y + h * .72f; val bow = (y - 310f) * -.04f
                k.fs(sh); k.beginPath(); k.moveTo(lx0, ya); k.quadTo(150f, ya + bow, lx1, ya); k.lineTo(lx1, yb); k.quadTo(150f, yb + bow, lx0, yb); k.fill()
                k.lw = .5f
                k.ss(rgba(255, 255, 255, .35f)); k.beginPath(); k.moveTo(lx0, ya); k.quadTo(150f, ya + bow, lx1, ya); k.stroke()
                k.ss(rgba(255, 130, 120, .18f)); k.beginPath(); k.moveTo(lx0 + 8f, yb); k.quadTo(122f, yb + bow, 130f, yb); k.stroke()
                k.ss(rgba(120, 190, 255, .18f)); k.beginPath(); k.moveTo(170f, yb); k.quadTo(178f, yb + bow, lx1 - 8f, yb); k.stroke()
            }
        }
        glowAt(k, cx, 310f, 34f, 0xffecbe, .85f)
        for (p in panels) {
            val co = cosf(p); if (co <= .02f) continue
            val x = cx + rr * sinf(p) * .9f; val w = 30f * co; val b = co.pow(6)
            for (r in 5 downTo 1) {
                k.fs(rgba(255, 235 + r * 3, 190 + r * 10, .08f + .14f * b + (if (r == 1) .4f * b else 0f)))
                k.oval(x, 311f, w * r / 5f, 32f * r / 5f)
            }
            k.ss(rgba(230, 190, 110, .3f + .4f * co)); k.lw = 1f; k.beginPath(); k.ellipse(x, 311f, w, 32f, 0f, 0f, TAU); k.stroke()
        }
        for (i in 0 until 8) {
            val p = a + i * TAU / 8f + TAU / 16f; val co = cosf(p); val x = cx + rr * sinf(p)
            k.fs(rgba(150, 110, 55, if (co > 0f) .85f else .3f)); k.fillRect(x - 1f, 198f, 2f, 232f)
        }
        k.fs(vlin(k, 180f, 200f, 0f to hex(0x6a5228), 1f to hex(0x2d2414))); k.oval(cx, 196f, 58f, 7f)
        k.beginPath(); k.moveTo(108f, 194f); k.quadTo(150f, 152f, 192f, 194f); k.fill()
        k.fs(hex(0xb48c46)); k.fillRect(146f, 160f, 8f, 14f)
        k.fs(vlin(k, 426f, 438f, 0f to hex(0x8a6a34), 1f to hex(0x3a2c18))); k.oval(cx, 432f, 58f, 6f)
        k.op = Op.LIGHTER
        glowAt(k, cx, 310f, 320f, 0xfff5d7, .5f * flash)
        k.op = Op.OVER
        mockVignette(k, .5f)
    }
}
