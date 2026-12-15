package com.trinineba.quotesonlock

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

/**
 * "You are": compliments written in lipstick on a vanity mirror. Every 6 s "You are" appears and a new word is
 * written across the glass, signed with a drawn heart or, every third word, a kiss. The bulbs breathe, a sheen
 * crosses the mirror, small butterflies flutter (one rests on the peonies now and then) and glitter rises. The
 * vanity's marble top and skirt fill the bottom of the screen.
 */
internal class YouAreScene : SketchScene() {
    override val still = 3.4f

    private val list = listOf(
        "beautiful.", "amazing.", "radiant.", "unstoppable.", "magnetic.", "brilliant.", "stunning.", "fearless.", "glowing.",
        "a force.", "elegant.", "powerful.", "one of a kind.", "a masterpiece.", "inspiring.", "graceful.", "worth it.",
        "so strong.", "pure magic.", "enough.", "loved.", "unforgettable.", "divine.", "her.",
    )
    private val dur = 6f
    private val cx = 150f
    private val cy = 300f
    private val rx = 102f
    private val ry = 140f

    private val bulbs = Array(14) { i ->
        val a = -PIF / 2f + (i + .5f) / 14f * TAU
        floatArrayOf(cx + cosf(a) * (rx + 16f), cy + sinf(a) * (ry + 16f), hashD(i * 3.7f))
    }

    private class Fly(val cx: Float, val cy: Float, val ax: Float, val ay: Float, val w1: Float, val w2: Float, val p: Float,
                      val light: Int, val deep: Int, val s: Float, val lands: FloatArray? = null)

    private val flies = listOf(
        Fly(70f, 250f, 46f, 70f, .23f, .31f, 0f, 0xf7a8c0, 0xe0668e, 1f),
        Fly(235f, 220f, 40f, 60f, .27f, .19f, 2f, 0xcdb6f2, 0x8d6fd1, .85f),
        Fly(150f, 410f, 120f, 22f, .14f, .37f, 4f, 0xffe1a0, 0xe0a63c, .9f),
        Fly(240f, 330f, 30f, 90f, .21f, .17f, 5.5f, 0xbfe3f2, 0x5fa7c9, .75f, floatArrayOf(252f, 398f)),
        Fly(60f, 380f, 36f, 50f, .3f, .24f, 1.3f, 0xffc9d6, 0xf07f9b, .7f),
    )

    private val small = Pen()
    private val script = Pen()
    private val letters = Path()
    private val blurs = HashMap<Int, BlurMaskFilter>()
    private val mirror = SPath()

    override fun draw(k: Sk, t: Float) {
        // a new quote: the next compliment is written on the mirror
        val now = warpedToNext(t, dur, 0f, 2.6f)
        k.saved {
            k.scale(MOCK)
            paint(k, now)
        }
    }

    private fun bg(): Layer = cached("bg", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 470f, 0f to hex(0xe9c3c4), 1f to hex(0xf4d9d4))); c.fillRect(0f, 0f, 300f, 470f)
        // soft striped wallpaper
        var x = 0f
        while (x < 300f) { c.fs(rgba(255, 255, 255, .12f)); c.fillRect(x, 0f, 7f, 470f); c.fs(rgba(190, 120, 130, .05f)); c.fillRect(x + 9f, 0f, 1f, 470f); x += 18f }
        // the mirror: a soft reflection of the room behind you
        c.saved {
            c.beginPath(); c.ellipse(cx, cy, rx, ry, 0f, 0f, TAU); c.clip()
            c.fs(vlin(c, 160f, 440f, 0f to hex(0xf7ece9), .55f to hex(0xecd6d4), 1f to hex(0xd8b9b9))); c.fillRect(0f, 150f, 300f, 300f)
            c.blurred(10f) {
                c.fs(rgba(200, 150, 160, .22f)); c.oval(150f, 450f, 120f, 40f)
                c.fs(rgba(240, 170, 185, .25f)); c.oval(205f, 418f, 22f, 18f)
            }
            glowAt(c, 110f, 210f, 110f, 0xffffff, .5f)
        }
        // the gold frame
        for ((w, col) in listOf(11f to 0xa7793a, 7f to 0xe6c27a, 2.4f to 0xfff1c8)) {
            c.ss(hex(col)); c.lw = w; c.beginPath(); c.ellipse(cx, cy, rx + 6f, ry + 6f, 0f, 0f, TAU); c.stroke()
        }
        c.ss(rgba(120, 80, 30, .5f)); c.lw = 1f; c.beginPath(); c.ellipse(cx, cy, rx + 1f, ry + 1f, 0f, 0f, TAU); c.stroke()
        // the crest on top
        c.fs(hex(0xd9b066)); c.beginPath(); c.moveTo(150f, 146f); c.bezTo(138f, 140f, 132f, 150f, 140f, 156f); c.lineTo(160f, 156f); c.bezTo(168f, 150f, 162f, 140f, 150f, 146f); c.fill()
        // the vanity: a marble top and a fabric skirt
        c.fs(vlin(c, 466f, 488f, 0f to hex(0xfbf6f2), 1f to hex(0xe6dcd6))); c.fillRect(0f, 466f, 300f, 22f)
        c.ss(rgba(170, 150, 150, .35f)); c.lw = .6f
        for (i in 0 until 6) { c.beginPath(); c.moveTo(hashI(i) * 300f, 466f); c.bezTo(hashD(i * 2f) * 300f, 474f, hashD(i * 3f) * 300f, 480f, hashD(i * 4f) * 300f, 488f); c.stroke() }
        c.fs(hex(0xc9a25e)); c.fillRect(0f, 488f, 300f, 2.5f)
        c.fs(vlin(c, 490f, 650f, 0f to hex(0xd99aa3), 1f to hex(0xb97380))); c.fillRect(0f, 490f, 300f, 160f)
        for (i in 0 until 16) {
            val fx = i * 20f + 10f
            c.fs(c.lin(fx - 10f, 0f, fx + 10f, 0f, 0f to rgba(120, 40, 60, .15f), .5f to rgba(255, 230, 235, .12f), 1f to rgba(120, 40, 60, .15f)))
            c.fillRect(fx - 10f, 490f, 20f, 160f)
        }
        // a perfume bottle on the left
        c.fs(rgba(0, 0, 0, .08f)); c.oval(52f, 476f, 22f, 4f)
        c.fs(rgba(255, 190, 205, .65f)); roundRectPath(c, 34f, 424f, 36f, 50f, 8f); c.fill()
        c.fs(rgba(255, 255, 255, .55f)); c.fillRect(39f, 430f, 4f, 36f)
        c.ss(rgba(200, 120, 140, .6f)); c.lw = .8f; roundRectPath(c, 34f, 424f, 36f, 50f, 8f); c.stroke()
        c.fs(hex(0xd9b066)); c.fillRect(46f, 414f, 12f, 10f); c.oval(52f, 410f, 9f, 6f)
        c.fs(hex(0xfff1c8)); c.oval(50f, 408f, 3f, 2f)
        // peonies in a little vase on the right
        c.fs(rgba(0, 0, 0, .08f)); c.oval(250f, 476f, 20f, 4f)
        c.fs(hex(0xf6efe9)); c.beginPath(); c.moveTo(236f, 474f); c.quadTo(230f, 450f, 242f, 440f); c.lineTo(258f, 440f); c.quadTo(270f, 450f, 264f, 474f); c.fill()
        c.fs(hex(0x6f8c5a))
        for (lf in listOf(floatArrayOf(226f, 420f, -.7f), floatArrayOf(272f, 424f, .7f), floatArrayOf(250f, 398f, 0f))) {
            c.saved { c.translate(lf[0], lf[1]); c.rotate(lf[2]); c.oval(0f, 0f, 5f, 12f) }
        }
        for ((px, py, r, col) in listOf(Quad(238f, 420f, 15f, 0xf2a7b8), Quad(262f, 416f, 14f, 0xf7c4cf), Quad(250f, 404f, 12f, 0xec8fa6))) {
            c.fs(hex(col))
            for (j in 0 until 9) {
                val a = j / 9f * TAU; val rr = r * (.6f + .4f * hashD(j + px))
                c.beginPath(); c.ellipse(px + cosf(a) * rr * .45f, py + sinf(a) * rr * .4f, rr * .55f, rr * .42f, a, 0f, TAU); c.fill()
            }
            c.fs(rgba(255, 255, 255, .35f)); c.dot(px - 2f, py - 3f, r * .35f)
            c.fs(rgba(160, 60, 90, .3f)); c.dot(px, py, r * .2f)
        }
        // a lipstick, uncapped, lying on the marble, and its cap
        c.saved {
            c.translate(150f, 478f); c.rotate(-.12f)
            c.fs(hex(0xd9b066)); roundRectPath(c, -22f, -4f, 26f, 8f, 2f); c.fill(); c.fs(hex(0xfff1c8)); c.fillRect(-20f, -3f, 22f, 1.2f)
            c.fs(hex(0xb5223f)); c.beginPath(); c.moveTo(4f, -3.2f); c.lineTo(15f, -3.2f); c.lineTo(19f, 0f); c.lineTo(15f, 3.2f); c.lineTo(4f, 3.2f); c.fill()
            c.fs(rgba(255, 255, 255, .35f)); c.fillRect(5f, -2.4f, 10f, 1f)
        }
        c.saved {
            c.translate(120f, 476f); c.rotate(.3f)
            c.fs(hex(0x2b2b2f)); roundRectPath(c, -11f, -4f, 22f, 8f, 2f); c.fill(); c.fs(hex(0xd9b066)); c.fillRect(-11f, -4f, 3f, 8f)
        }
    }

    private data class Quad(val a: Float, val b: Float, val c: Float, val d: Int)

    private fun blur(b: Float): BlurMaskFilter? {
        if (Build.VERSION.SDK_INT < 28 || b <= .05f) return null
        val key = (b * 8f).toInt().coerceAtLeast(1)
        return blurs.getOrPut(key) { BlurMaskFilter(key / 8f, BlurMaskFilter.Blur.NORMAL) }
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(bg(), 0f, 0f, MW, MH)
        val n = list.size; val ki = (floor(t / dur).toInt() % n + n) % n; val l = fmod(t, dur)
        // vanity bulbs, breathing gently
        for (b in bulbs) {
            val x = b[0]; val y = b[1]
            if (y < 140f) continue
            val br = .8f + .2f * sinf(t * .9f + b[2] * 9f)
            k.saved { k.op = Op.LIGHTER; glowAt(k, x, y, 22f, 0xffdcaa, .28f * br) }
            k.fs(hex(0xc99a50)); k.dot(x, y + 1f, 5.2f)
            k.fs(k.rad(x - .6f, y - .7f, .5f, 4.6f, 0f to hex(0xffffff), .6f to hex(0xfff1d6), 1f to hex(0xf3cf92))); k.dot(x, y, 4.4f)
        }
        k.save()
        mirror.reset(); mirror.ellipse(cx, cy, rx, ry, 0f, 0f, TAU); k.clip(mirror)
        for (b in bulbs) {
            if (b[1] < 140f) continue
            glowAt(k, cx + (b[0] - cx) * .86f, cy + (b[1] - cy) * .9f, 9f, 0xffeccd, .35f + .1f * sinf(t * .9f + b[2] * 9f))
        }
        // a slow sheen crossing the glass
        run {
            val sx = lerp(-80f, 380f, fmod(t * .09f, 1.4f))
            k.fs(k.lin(sx - 40f, 160f, sx + 40f, 440f, 0f to rgba(255, 255, 255, 0f), .5f to rgba(255, 255, 255, .28f), 1f to rgba(255, 255, 255, 0f)))
            k.fillRect(0f, 150f, 300f, 300f)
        }
        // "You are", then the compliment written in lipstick
        val out = 1f - sstep(5f, 5.8f, l)
        val book = MotionFonts.get(R.font.book_serif)
        val vibes = MotionFonts.get(R.font.great_vibes, android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC))
        val ya = sstep(.1f, .7f, l) * out
        if (ya > .01f) { small.set(book, 13f, hexa(0x9a5a66, ya)); small.draw(k, "Y O U   A R E", cx, cy - 44f) }
        val word = list[ki]
        var fs = 54f
        script.set(vibes, fs, hex(0xa3203d))
        while (script.width(word) > 176f && fs > 30f) { fs -= 2f; script.p.textSize = fs }
        val w = script.width(word); val x0 = cx - w / 2f - 6f; val rev = sstep(.7f, 2.4f, l); val wx = x0 + (w + 14f) * rev
        if (rev > 0f) k.saved {
            k.beginPath(); k.rect(x0 - 10f, cy - 60f, wx - x0 + 10f, 110f); k.clip()
            script.p.color = hexa(0xa3203d, out)
            script.shadow(2f, rgba(90, 10, 30, .35f * out), 1f)
            script.p.maskFilter = blur((1f - out) * 3f)
            script.draw(k, word, cx, cy + 14f)
            script.p.maskFilter = null; script.p.clearShadowLayer()
            // the lipstick's texture: pale streaks and a sheen, only on the letters
            k.saved {
                k.cv.clipPath(script.outline(word, cx, cy + 14f, letters))
                for (i in 0 until 26) {
                    val yy = cy - 66f + 30f + hashD(i * 3.3f + ki) * 60f; val xx = hashD(i * 7.7f + ki) * 300f
                    k.ss(rgba(255, (180 + hashI(i) * 60f).toInt(), (200 + hashD(i * 2f) * 40f).toInt(), (.18f + hashD(i * 5f) * .25f) * out))
                    k.lw = .4f + hashD(i * 9f) * .8f; k.line(xx - 30f, yy + 4f, xx + 30f, yy - 4f)
                }
                k.fs(rgba(255, 200, 215, .35f * out)); k.fillRect(0f, cy - 66f + 40f, 300f, 6f)
            }
        }
        if (rev > 0f && rev < 1f) glowAt(k, wx, cy, 10f, 0xffe6eb, .8f)
        // a small lipstick heart, or a kiss, signs it off
        val hr = sstep(2.4f, 3.2f, l) * out; val kiss = ki % 3 == 2
        if (hr > 0f && kiss) k.saved {
            k.translate(cx + 2f, cy + 56f); k.rotate(-.15f); k.scale(.9f + .1f * hr, .9f + .1f * hr)
            k.fs(rgba(176, 36, 69, hr * .85f))
            k.beginPath(); k.moveTo(-14f, 0f); k.bezTo(-10f, -7f, -4f, -8f, 0f, -4f); k.bezTo(4f, -8f, 10f, -7f, 14f, 0f); k.bezTo(8f, -1f, 4f, -1f, 0f, 0f); k.bezTo(-4f, -1f, -8f, -1f, -14f, 0f); k.fill()
            k.beginPath(); k.moveTo(-14f, 1f); k.bezTo(-8f, 1f, -4f, 1f, 0f, 1.5f); k.bezTo(4f, 1f, 8f, 1f, 14f, 1f); k.bezTo(9f, 9f, -9f, 9f, -14f, 1f); k.fill()
            k.ss(rgba(255, 190, 205, .5f * hr * .85f)); k.lw = .4f
            var i = -10f
            while (i <= 10f) { k.line(i, 2f, i * .9f, 6f); i += 3f }
        }
        if (hr > 0f && !kiss) k.saved {
            k.ss(hexa(0xa3203d, hr)); k.lw = 2.2f; k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND
            val hx = cx; val hy = cy + 54f; val s = 10f; val p = sstep(2.4f, 3.2f, l)
            k.beginPath()
            var i = 0
            while (i <= 40f * p) {
                val a = i / 40f * TAU; val x = 16f * sinf(a).pow(3); val y = -(13f * cosf(a) - 5f * cosf(2f * a) - 2f * cosf(3f * a) - cosf(4f * a))
                if (i == 0) k.moveTo(hx + x * s / 16f, hy + y * s / 16f) else k.lineTo(hx + x * s / 16f, hy + y * s / 16f)
                i++
            }
            k.stroke()
        }
        k.restore()
        for (f in flies) fly(k, t, f)
        // glitter drifting in the warm light
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 40) {
                val life = 10f + hashI(i) * 8f; val a = fmod(t + hashD(i * 3f) * life, life) / life
                val x = hashD(i * 7f) * 300f + sinf(t * .5f + i) * 10f; val y = 470f - a * 330f
                val tw = max(0f, sinf(t * 3f + i * 1.7f)).pow(6)
                k.fs(rgba(255, 235, 215, ((.25f + .6f * tw) * sinf(a * PIF)).coerceIn(0f, 1f))); k.fillRect(x, y, 1f, 1f)
                if (tw > .6f) { k.fillRect(x - 2f, y + .4f, 5f, .3f); k.fillRect(x + .4f, y - 2f, .3f, 5f) }
            }
        }
        mockVignette(k, .2f)
    }

    private fun fly(k: Sk, t: Float, f: Fly) {
        var x = f.cx + f.ax * sinf(t * f.w1 + f.p) + 6f * sinf(t * 1.7f + f.p)
        var y = f.cy + f.ay * sinf(t * f.w2 + f.p * 1.3f) + 4f * sinf(t * 2.3f + f.p)
        val dx = f.ax * f.w1 * cosf(t * f.w1 + f.p); val dy = f.ay * f.w2 * cosf(t * f.w2 + f.p * 1.3f)
        var ang = atan2(dy, dx) + PIF / 2f; var open = abs(sinf(t * 11f + f.p * 3f))
        f.lands?.let { at ->
            val ph = fmod(t, 20f); val rest = sstep(4f, 6f, ph) * (1f - sstep(12f, 14f, ph))
            x = lerp(x, at[0], rest); y = lerp(y, at[1], rest); ang = lerp(ang, -.3f, rest)
            val s = sinf(t * 1.4f); open = lerp(open, .55f + .45f * s * s, rest)
        }
        butterfly(k, x + 5f, y + 8f, ang, open, f, true)
        butterfly(k, x, y, ang, open, f, false)
    }

    private fun butterfly(k: Sk, x: Float, y: Float, ang: Float, open: Float, f: Fly, shadow: Boolean) = k.saved {
        k.translate(x, y); k.rotate(ang); val s = 7.5f * f.s
        for (side in intArrayOf(-1, 1)) k.saved {
            k.scale(side * (.25f + .75f * open), 1f)
            if (shadow) k.fs(rgba(120, 60, 70, .12f))
            else k.fs(k.lin(0f, 0f, s * 1.6f, 0f, 0f to hex(f.deep), 1f to hex(f.light)))
            k.beginPath(); k.moveTo(0f, -s * .2f); k.bezTo(s * .6f, -s * 1.5f, s * 1.9f, -s * 1.3f, s * 1.5f, -s * .1f); k.bezTo(s * 1.3f, s * .2f, s * .5f, s * .2f, 0f, 0f); k.fill()
            k.beginPath(); k.moveTo(0f, 0f); k.bezTo(s * .8f, s * .1f, s * 1.2f, s * 1.1f, s * .5f, s * 1.1f); k.bezTo(s * .2f, s * 1.1f, 0f, s * .6f, 0f, s * .2f); k.fill()
            if (!shadow) { k.fs(rgba(255, 255, 255, .55f)); k.dot(s * 1.05f, -s * .65f, s * .16f) }
        }
        if (shadow) return@saved
        k.fs(hex(0x4a2a34)); k.oval(0f, s * .25f, s * .12f, s * .7f)
        k.ss(rgba(74, 42, 52, .8f)); k.lw = .4f
        k.beginPath(); k.moveTo(0f, -s * .4f); k.quadTo(-s * .2f, -s * .9f, -s * .4f, -s * 1.1f); k.moveTo(0f, -s * .4f); k.quadTo(s * .2f, -s * .9f, s * .4f, -s * 1.1f); k.stroke()
    }
}
