package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

/**
 * "Motivational words": a dawn over layered ridges. Every 5 s a swarm of 900 sparks swirls out of one word and
 * settles into the next, which glows, takes a slow gleam and gains a short line beneath it. Birds cross now and
 * then, embers rise from the valley and someone on the far ridge watches the sun come up. The words sit at the top
 * third, the progress line under them; the ridges fill the bottom.
 */
internal class WordsScene : SketchScene() {
    override val still = 42.6f

    private val list = listOf(
        "BEGIN" to "every great thing starts small", "RISE" to "and meet the day", "PERSIST" to "one more step",
        "BREATHE" to "and let it go", "GROW" to "a little every day", "DARE" to "be brave enough to start",
        "FOCUS" to "on what matters", "KEEP GOING" to "you are closer than you think", "BELIEVE" to "in what you are building",
        "SHINE" to "let your light be seen", "TRUST" to "the timing of your life", "CREATE" to "make what only you can make",
        "LEARN" to "every day has a lesson", "HOPE" to "it costs nothing, and gives everything", "REST" to "rest is part of the work",
        "BLOOM" to "in your own season", "STEADY" to "slow is still forward", "COURAGE" to "do it, even if you are afraid",
        "KINDNESS" to "begins with yourself", "PATIENCE" to "good things take time", "GRATITUDE" to "notice what is already here",
        "RESILIENCE" to "bend, but do not break", "WONDER" to "stay curious", "NOW" to "the only moment there is",
    )
    private val count = 900
    private val cy = 262f
    private val dur = 5f

    private class Shape(val xs: FloatArray, val ys: FloatArray, val size: Float)

    private var shapes: List<Shape>? = null
    private val stars = Array(90) { i -> floatArrayOf(hashD(i * 2.3f) * 300f, hashD(i * 7.9f) * 330f, hashD(i * 4.4f)) }
    private val word = Pen()
    private val sub = Pen()

    override fun draw(k: Sk, t: Float) {
        // a new quote: the next word gathers out of the sparks
        val now = warpedToNext(t, dur, 0f, 1.9f)
        k.saved {
            k.scale(MOCK)
            paint(k, now)
        }
    }

    private fun semi() = MotionFonts.get(R.font.book_serif_semibold)
    private fun italic() = MotionFonts.get(R.font.book_serif_italic, android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC))

    /** Points on a 2-unit grid inside each word's letters, shuffled so the swarm mixes as it moves. */
    private fun sample(w: String): Shape {
        val bw = 300; val bh = 110
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = semi(); color = -1; textAlign = Paint.Align.CENTER }
        var s = 64f
        p.textSize = s
        while (p.measureText(w) > bw - 70 && s > 10f) { s -= 2f; p.textSize = s }
        val fm = p.fontMetrics
        c.drawText(w, bw / 2f, bh / 2f - (fm.ascent + fm.descent) / 2f, p)
        val px = IntArray(bw * bh)
        bmp.getPixels(px, 0, bw, 0, 0, bw, bh)
        bmp.recycle()
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
        for (y in 0 until bh step 2) for (x in 0 until bw step 2) if ((px[y * bw + x] ushr 24) > 140) { xs.add(x - bw / 2f); ys.add(y - bh / 2f) }
        val n = xs.size
        for (i in n - 1 downTo 1) {
            val j = floor(hashD(i * 1.37f + n) * (i + 1)).toInt().coerceIn(0, i)
            val tx = xs[i]; xs[i] = xs[j]; xs[j] = tx
            val ty = ys[i]; ys[i] = ys[j]; ys[j] = ty
        }
        if (n == 0) { xs.add(0f); ys.add(0f) }
        return Shape(xs.toFloatArray(), ys.toFloatArray(), s)
    }

    private fun bg(): Layer = cached("bg", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 470f, 0f to hex(0x090c22), .45f to hex(0x231d4a), .75f to hex(0x6b3a5e), .92f to hex(0xd77c58), 1f to hex(0xf2b06a)))
        c.fillRect(0f, 0f, 300f, 470f)
        glowAt(c, 150f, 470f, 200f, 0xffb46e, .45f)
        fun ridge(y0: Float, amp: Float, f: Float, ph: Float, col: Int) {
            c.fs(hex(col)); c.beginPath(); c.moveTo(0f, 650f)
            var x = 0f
            while (x <= 300f) { c.lineTo(x, y0 - amp * abs(sinf(x * f + ph)) - amp * .4f * sinf(x * f * 3.1f + ph * 2f)); x += 3f }
            c.lineTo(300f, 650f); c.fill()
        }
        ridge(452f, 26f, .012f, 1.1f, 0x4a2a4c); ridge(478f, 22f, .017f, 2.6f, 0x2e1a36)
        ridge(512f, 18f, .022f, .4f, 0x1b1124); ridge(552f, 12f, .03f, 3.3f, 0x0f0a16)
    }

    private fun paint(k: Sk, t: Float) {
        val shapes = shapes ?: list.map { sample(it.first) }.also { shapes = it }
        k.draw(bg(), 0f, 0f, MW, MH)
        for (s in stars) {
            val tw = sinf(t * .6f + s[2] * 9f)
            k.fs(rgba(240, 235, 255, (.2f + .4f * tw * tw) * (1f - s[1] / 380f))); k.fillRect(s[0], s[1], .8f, .8f)
        }
        // a shooting star every 13 s
        run {
            val p = fmod(t, 13f) / .9f
            if (p < 1f) {
                val x = 250f - p * 120f; val y = 70f + p * 50f
                k.ss(k.lin(x, y, x + 40f, y - 17f, 0f to rgba(255, 250, 235, .8f * sinf(p * PIF)), 1f to rgba(255, 250, 235, 0f)))
                k.lw = 1f; k.line(x, y, x + 40f, y - 17f)
            }
        }
        // birds crossing every 21 s
        run {
            val p = fmod(t, 21f) / 9f
            if (p < 1f) {
                k.ss(rgba(40, 24, 50, .7f)); k.lw = .7f
                for (i in 0 until 7) {
                    val d = abs(i - 3).toFloat()
                    val x = -20f + p * 340f - d * 7f; val y = 380f + (i - 3) * 3f + d * 4f + sinf(p * 4f) * 6f; val f = sinf(t * 6f + i) * 1.6f
                    k.beginPath(); k.moveTo(x - 3.5f, y - f); k.quadTo(x - 1.5f, y - 1.5f, x, y); k.quadTo(x + 1.5f, y - 1.5f, x + 3.5f, y - f); k.stroke()
                }
            }
        }
        // the horizon glow swells a little with each new word
        run { val l2 = fmod(t, dur); glowAt(k, 150f, 470f, 230f, 0xffaa64, .1f * sstep(0f, 1.6f, l2) * (1f - sstep(3f, 5f, l2))) }
        // mist drifting between the ridges
        for (i in 0 until 3) {
            val y = 470f + i * 34f; val x = fmod(t * (4f + i * 2f) + i * 90f, 500f) - 150f
            softOval(k, x, y, 170f, 15f, 0xffc8be, .2f); softOval(k, x + 260f, y + 6f, 150f, 13f, 0xffc8be, .17f)
        }
        // someone on the far ridge, watching the dawn
        k.fs(hex(0x2e1a36)); k.oval(222f, 455f, 2.2f, 2.4f)
        k.beginPath(); k.moveTo(219.6f, 458f); k.lineTo(224.4f, 458f); k.lineTo(225.5f, 470f); k.lineTo(218.5f, 470f); k.fill()
        k.fillRect(219.5f, 469f, 1.6f, 6f); k.fillRect(222.8f, 469f, 1.6f, 6f)
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 26) {
                val life = 9f + hashI(i) * 6f; val a = fmod(t + hashD(i * 3f) * life, life) / life
                val x = 30f + hashD(i * 7f) * 240f + sinf(t * .6f + i) * 8f * a; val y = 520f - a * 200f
                k.fs(rgba(255, 190, 120, .5f * sinf(a * PIF))); k.fillRect(x, y, 1.1f, 1.1f)
            }
        }
        // the swarm
        val n = list.size
        val ki = (floor(t / dur).toInt() % n + n) % n; val l = fmod(t, dur); val prev = (ki + n - 1) % n
        val sa = shapes[prev]; val sb = shapes[ki]
        val u = sstep(0f, 1.7f, l); val textA = sstep(1.2f, 1.9f, l) * (1f - sstep(4.2f, 4.9f, l))
        val lift = -14f * sstep(4.2f, 5f, l)
        glowAt(k, 150f, cy, 150f, 0xffc88c, .1f + .1f * textA)
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until count) {
                val ia = i * sa.xs.size / count; val ib = i * sb.xs.size / count
                val th = hashD(i * 3.3f) * TAU; val sw = sinf(u * PIF) * (20f + hashI(i) * 40f)
                val x: Float; val y: Float
                if (l < 1.7f) {
                    x = lerp(sa.xs[ia], sb.xs[ib], u) + cosf(th + u * 3f) * sw
                    y = lerp(sa.ys[ia] - 14f, sb.ys[ib], u) + sinf(th + u * 3f) * sw * .6f
                } else {
                    x = sb.xs[ib] + sinf(t * 2f + i) * .4f
                    y = sb.ys[ib] + lift * (.5f + hashD(i * 5f)) + cosf(t * 1.7f + i) * .4f - (if (l > 4.2f) hashD(i * 9f) * 10f * sstep(4.2f, 5f, l) else 0f)
                }
                val al = (.55f + .45f * hashD(i * 2f)) * (1f - .8f * textA) + (if (i % 23 == 0) textA * .7f * max(0f, sinf(t * 2.2f + i)).pow(8) else 0f)
                k.fs(rgba(255, 200 + floor(hashD(i * 4f) * 50f).toInt(), 140 + floor(hashD(i * 6f) * 60f).toInt(), al.coerceIn(0f, 1f)))
                k.fillRect(150f + x - .6f, cy + y - .6f, 1.2f, 1.2f)
                if (l < 1.7f && sw > 4f) {
                    val dx = -sinf(th + u * 3f) * sw * .12f; val dy = cosf(th + u * 3f) * sw * .07f
                    k.fs(rgba(255, 200, 150, (al * .35f).coerceIn(0f, 1f)))
                    k.fillRect(150f + x + dx - .5f, cy + y + dy - .5f, 1f, 1f)
                    k.fillRect(150f + x + dx * 2f - .4f, cy + y + dy * 2f - .4f, .8f, .8f)
                }
            }
        }
        if (textA > 0f) {
            val (w, s) = list[ki]
            k.saved {
                val sc = 1f + .035f * sstep(1.6f, 4.6f, l)
                k.translate(150f, cy); k.scale(sc, sc); k.translate(-150f, -cy)
                word.set(semi(), sb.size, rgba(255, 230, 194, textA)).shadow(16f, rgba(255, 170, 90, .6f * textA))
                val fm = word.p.fontMetrics; val base = cy - (fm.ascent + fm.descent) / 2f
                word.draw(k, w, 150f, base)
                // a slow gleam passing across the word
                val gx = lerp(-60f, 360f, sstep(1.9f, 3.6f, l))
                word.p.clearShadowLayer(); word.p.color = rgba(255, 255, 255, textA)
                word.p.shader = android.graphics.LinearGradient(gx - 30f, 0f, gx + 30f, 0f,
                    intArrayOf(rgba(255, 255, 255, 0f), rgba(255, 255, 255, .75f), rgba(255, 255, 255, 0f)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                word.draw(k, w, 150f, base)
                word.p.shader = null
                k.ss(rgba(255, 220, 180, .5f * textA * textA)); k.lw = .7f
                val lw = 30f * sstep(1.4f, 2.2f, l); k.line(150f - lw, cy + 40f, 150f + lw, cy + 40f)
                sub.set(italic(), 14f, rgba(242, 220, 196, textA * sstep(1.6f, 2.4f, l) * .9f))
                val fs = sub.p.fontMetrics
                sub.draw(k, s, 150f, cy + 60f - (fs.ascent + fs.descent) / 2f)
            }
        }
        run {
            val pw = 64f; val pf = (ki + l / dur) / n
            k.fs(rgba(255, 225, 190, .18f)); k.fillRect(150f - pw / 2f, cy + 86f, pw, .8f)
            k.fs(rgba(255, 225, 190, .8f)); k.fillRect(150f - pw / 2f, cy + 86f, pw * pf, .8f)
            glowAt(k, 150f - pw / 2f + pw * pf, cy + 86.4f, 4f, 0xffe6c8, .8f)
        }
        mockVignette(k, .35f)
    }
}
