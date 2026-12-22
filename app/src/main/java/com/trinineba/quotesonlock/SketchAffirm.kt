package com.trinineba.quotesonlock

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.os.Build
import kotlin.math.floor
import kotlin.math.max

/**
 * "Affirmations": a pastel sunrise over a calm sea and a breathing halo. Each 10 s affirmation follows one breath
 * (in 4 s, hold 2 s, out 4 s): the halo swells and settles, a bright point traces the breath round the ring and the
 * words come into focus one at a time. Petals and bokeh drift; the sea's swell and glitter fill the bottom.
 */
internal class AffirmScene : SketchScene() {
    override val still = 64.5f

    private val list = listOf(
        "I am enough," to "just as I am.", "I am allowed" to "to rest.", "I grow at" to "my own pace.",
        "I am worthy" to "of good things.", "My breath" to "is my anchor.", "Today," to "I choose peace.",
        "I am safe" to "in this moment.", "I trust myself" to "to find the way.", "I release what" to "I cannot control.",
        "I am proud of" to "how far I have come.", "My feelings" to "are welcome here.", "I deserve" to "my own kindness.",
        "I am becoming" to "who I am meant to be.", "Small steps" to "still carry me forward.", "I choose calm" to "over hurry.",
        "I am loved," to "and I am loving.", "I let go" to "of yesterday.", "I have done" to "hard things before.",
        "There is room" to "for joy today.", "I am at home" to "in myself.",
    )
    private val tints = intArrayOf(0xfffaf5, 0xffece4, 0xeefff6, 0xf6f0ff, 0xfff6e2)
    private val cy = 268f
    private val dur = 10f
    private val orbs = Array(18) { i -> floatArrayOf(hashD(i * 3.1f), hashD(i * 5.7f), 10f + hashD(i * 1.9f) * 26f, hashD(i * 8.3f)) }
    private val pen = Pen()
    private val cuePen = Pen()
    private val blurs = HashMap<Int, BlurMaskFilter>()

    override fun draw(k: Sk, t: Float) {
        // a new quote: the affirmation dissolves and the next one breathes in
        val now = warpedToNext(t, dur, 0f, 1.6f)
        k.saved {
            k.scale(MOCK)
            paint(k, now)
        }
    }

    private fun bg(): Layer = cached("bg", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 470f, 0f to hex(0xa99ad6), .4f to hex(0xd7b3d6), .75f to hex(0xf6c4b8), 1f to hex(0xfde0bf))); c.fillRect(0f, 0f, 300f, 470f)
        glowAt(c, 150f, 468f, 150f, 0xfff0d2, .8f)
        c.fs(vlin(c, 468f, 650f, 0f to hex(0xe8b9b6), .3f to hex(0xa98db8), 1f to hex(0x6c5a8c))); c.fillRect(0f, 468f, 300f, 182f)
    }

    /** A soft focus for a word still arriving; a mask blur where the hardware canvas supports one (Android 9+). */
    private fun blur(b: Float): BlurMaskFilter? {
        if (Build.VERSION.SDK_INT < 28 || b <= .2f) return null
        val key = (b * 4f).toInt().coerceAtLeast(1)
        return blurs.getOrPut(key) { BlurMaskFilter(key / 4f, BlurMaskFilter.Blur.NORMAL) }
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(bg(), 0f, 0f, MW, MH)
        // soft bokeh drifting upward
        k.saved {
            k.op = Op.LIGHTER
            for (o in orbs) {
                val x = o[0] * 300f + sinf(t * .2f + o[3] * 9f) * 12f; val y = fmod(o[1] * 520f - t * (3f + o[3] * 4f), 520f) - 30f
                val tw = sinf(t * .5f + o[3] * 7f)
                glowAt(k, x, y, o[2] * .8f, 0xfff5eb, .06f + .06f * tw * tw)
            }
        }
        // petals
        for (i in 0 until 7) {
            val life = 16f + hashI(i) * 8f; val a = fmod(t + hashD(i * 5f) * life, life) / life
            val x = hashD(i * 3f) * 300f + sinf(a * 9f + i) * 18f; val y = -10f + a * 480f; val r = a * 20f + i
            k.saved {
                k.translate(x, y); k.rotate(r); k.scale(1f, .5f + .5f * sinf(t * 1.3f + i))
                k.fs(rgba(255, 214, 222, .55f * sinf(a * PIF)))
                k.beginPath(); k.moveTo(0f, -3.5f); k.quadTo(3f, 0f, 0f, 3.5f); k.quadTo(-3f, 0f, 0f, -3.5f); k.fill()
            }
        }
        // the sun resting on the horizon
        k.saved { k.beginPath(); k.rect(0f, 0f, 300f, 468.5f); k.clip(); glowAt(k, 150f, 468f, 86f, 0xfff5e1, .6f) }
        softOval(k, 150f, 472f, 120f, 20f, 0xfff5e1, .4f)
        k.saved { k.beginPath(); k.rect(0f, 0f, 300f, 469f); k.clip(); k.fs(rgba(255, 248, 232, .95f)); k.dot(150f, 470f, 15f) }
        // two birds gliding far off
        k.ss(rgba(120, 90, 130, .5f)); k.lw = .8f
        for (i in 0 until 2) {
            val x = fmod(t * 5f + i * 26f, 380f) - 40f; val y = 410f + i * 9f + sinf(t * .5f + i) * 4f; val f = sinf(t * 3f + i * 2f) * 2f
            k.beginPath(); k.moveTo(x - 5f, y - f); k.quadTo(x - 2f, y - 2f, x, y); k.quadTo(x + 2f, y - 2f, x + 5f, y - f); k.stroke()
        }
        // the sea: swell bands, shimmer lines and the sun's path
        for (i in 0 until 7) {
            val y = 478f + i * i * 3.4f + sinf(t * .5f + i) * 1.5f
            k.fs(rgba(90, 60, 120, .05f + i * .012f)); k.fillRect(0f, y, 300f, 2f + i * .8f)
        }
        for (i in 0 until 30) {
            val v = i / 30f; val y = 470f + v * v * 180f; val w = 20f + v * 70f; val x = fmod(hashI(i) * 340f + t * (2f + v * 6f), 380f) - 40f
            k.ss(rgba(255, 240, 230, .1f + .12f * (1f - v))); k.lw = .6f + v; k.line(x, y, x + w, y)
        }
        val f25 = floor(t * 2.5f)
        k.fs(rgba(255, 248, 230, .5f))
        for (i in 0 until 24) {
            val y = 472f + i * 5f; val s = 4f + i * 1.4f
            if (hashD(i + f25 * 1.7f) > .4f) k.fillRect(150f - s / 2f + (hashD(i * 3f + f25) - .5f) * s, y, s * .6f, 1f)
        }
        // breathing: in 4 s, hold 2 s, out 4 s
        val n = list.size; val ki = (floor(t / dur).toInt() % n + n) % n; val l = fmod(t, dur)
        val breath = if (l < 4f) sstep(0f, 4f, l) else if (l < 6f) 1f else 1f - sstep(6f, 10f, l)
        val r = 74f + 30f * breath
        glowAt(k, 150f, cy, r * 1.5f, tints[ki % tints.size], .22f + .18f * breath)
        k.fs(k.rad(150f, cy - r * .3f, r * .1f, r * 1.1f, 0f to rgba(255, 255, 255, .16f + .1f * breath), 1f to rgba(255, 240, 245, .04f)))
        k.dot(150f, cy, r)
        // ripples leaving the halo as you breathe out
        if (l > 6f) for (j in 0 until 2) {
            val q = sstep(6f + j * 1.2f, 9.6f + j * .3f, l)
            if (q > 0f && q < 1f) { k.ss(rgba(255, 255, 255, .35f * (1f - q))); k.lw = .8f; k.beginPath(); k.arc(150f, cy, r + 10f + q * 46f, 0f, TAU); k.stroke() }
        }
        // the breath's progress traced round the ring
        val end = -PIF / 2f + TAU * (l / dur)
        k.saved {
            k.ss(rgba(255, 255, 255, .9f)); k.lw = 2f; k.cap = Paint.Cap.ROUND
            k.beginPath(); k.arc(150f, cy, r, -PIF / 2f, max(end, -PIF / 2f + .001f)); k.stroke()
        }
        glowAt(k, 150f + cosf(end) * r, cy + sinf(end) * r, 8f, 0xffffff, .9f)
        k.ss(rgba(255, 255, 255, .35f + .3f * breath)); k.lw = 1.2f; k.beginPath(); k.arc(150f, cy, r, 0f, TAU); k.stroke()
        k.ss(rgba(255, 255, 255, .12f + .1f * breath)); k.lw = .6f; k.beginPath(); k.arc(150f, cy, r + 8f + 4f * breath, 0f, TAU); k.stroke()
        // the affirmation, word by word
        val (l1, l2) = list[ki]; val out = 1f - sstep(7.2f, 9.4f, l)
        val face = MotionFonts.get(R.font.book_serif_italic, android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC))
        var fs = 27f
        pen.set(face, fs, hex(0x4a3350), Paint.Align.LEFT)
        while (max(pen.width(l1), pen.width(l2)) > 176f && fs > 18f) { fs -= 1f; pen.p.textSize = fs }
        val fm = pen.p.fontMetrics; val mid = -(fm.ascent + fm.descent) / 2f
        val space = pen.width(" ")
        var wi = 0
        for ((li, line) in listOf(l1, l2).withIndex()) {
            val ws = line.split(' ')
            val total = ws.sumOf { pen.width("$it ").toDouble() }.toFloat() - space
            var x = 150f - total / 2f; val y = cy - fs * .63f + li * fs * 1.33f
            for (w in ws) {
                val st = .5f + wi * .38f; val a = sstep(st, st + .9f, l) * out; val b = (1f - sstep(st, st + .9f, l)) * 6f + (1f - out) * 4f
                if (a > .01f) {
                    pen.p.color = hexa(0x4a3350, a)
                    pen.p.setShadowLayer(4.8f, 0f, 0f, rgba(255, 255, 255, .7f * a))
                    pen.p.maskFilter = blur(b)
                    pen.draw(k, w, x, y + (1f - a) * 5f + mid)
                }
                x += pen.width("$w "); wi++
            }
        }
        pen.p.maskFilter = null; pen.p.clearShadowLayer()
        val oa = sstep(2.6f, 3.6f, l) * out
        if (oa > 0f) {
            val y = cy + 44f; val col = hexa(0x6e5276, oa * .7f)
            k.ss(col); k.lw = .7f; k.line(132f, y, 146f, y); k.line(154f, y, 168f, y)
            k.fs(col); k.beginPath(); k.moveTo(150f, y - 2.6f); k.lineTo(152.6f, y); k.lineTo(150f, y + 2.6f); k.lineTo(147.4f, y); k.fill()
        }
        val cue = if (l < 4f) "breathe in" else if (l < 6f) "hold" else "breathe out"
        val ca = if (l < 4f) sstep(0f, .8f, l) * (1f - sstep(3.4f, 4f, l)) else if (l < 6f) sstep(4f, 4.4f, l) * (1f - sstep(5.5f, 6f, l)) else sstep(6f, 6.6f, l) * (1f - sstep(9.2f, 9.9f, l))
        if (ca > .01f) {
            cuePen.set(MotionFonts.get(R.font.ui_sans, android.graphics.Typeface.SANS_SERIF), 11f, hexa(0x5e4766, ca * .8f), spacing = 1.2f)
            val cm = cuePen.p.fontMetrics
            cuePen.draw(k, cue, 150f, cy + r + 22f - (cm.ascent + cm.descent) / 2f)
        }
    }
}
