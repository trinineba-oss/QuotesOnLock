package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Drawn themes: an ink-wash landscape, fireflies that gather into shapes, wind lines, a stained-glass window,
 * a woodblock print in the rain, and a paper-cut lightbox. See [SketchArt].
 */

/** A hill profile across the width from a few sine waves, closed below the screen. */
internal fun ridgePath(base: Float, amp: Float, seed: Int, freq: Float, x0: Float = -80f, x1: Float = SW + 80f, step: Float = 10f): SPath {
    val r = Rnd(seed)
    val ph0 = r.f() * 6f
    val ph1 = r.f() * 6f
    val ph2 = r.f() * 6f
    return SPath().apply {
        moveTo(x0, SH + 50f); lineTo(x0, base)
        var x = x0
        while (x <= x1) {
            lineTo(x, base - amp * (0.55f * sin(x * 0.004f * freq + ph0) + 0.3f * sin(x * 0.011f * freq + ph1) + 0.15f * sin(x * 0.027f * freq + ph2)))
            x += step
        }
        lineTo(x1, SH + 50f); close()
    }
}

// ================= Ink wash =================
/** Grey ink on rice paper: misty peaks, pines on a bluff, mist drifting, a fisherman's boat, geese and one red seal. */
internal class InkWashScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = inkWashWake(k, u)

    private val paper by lazy { Sk.pattern(paperTile(5, true)) }

    private fun peak(cx: Float, base: Float, hgt: Float, wid: Float, seed: Int): SPath {
        val r = Rnd(seed)
        return SPath().apply {
            moveTo(cx - wid, base)
            val n = 40
            for (i in 0..n) {
                val u = i.toFloat() / n
                val x = cx - wid + 2 * wid * u
                val env = max(0f, sin(PIF * u)).pow(1.6f)
                lineTo(x, base - hgt * env * (0.85f + 0.15f * sin(u * 19f + seed)) - (r.f() - 0.5f) * 18f)
            }
            close()
        }
    }

    private val far = listOf(peak(260f, 1180f, 520f, 300f, 3), peak(720f, 1150f, 610f, 320f, 7), peak(980f, 1220f, 380f, 240f, 11))
    private val mid = listOf(peak(120f, 1560f, 420f, 260f, 13), peak(880f, 1600f, 360f, 300f, 17))
    private val pines: List<FloatArray>
    init {
        val r = Rnd(21)
        pines = List(3) { i -> floatArrayOf(70f + i * 80f + r.f() * 20f, 1380f - r.f() * 40f, 110f + r.f() * 70f) }
    }
    private val bluff = SPath().apply { moveTo(-50f, 1500f); quadTo(160f, 1330f, 320f, 1420f); quadTo(360f, 1480f, 300f, 1560f); lineTo(-50f, 1620f); close() }
    override val still = 12f

    /** The brush: dark at its edge and light inside (a boneless wash), bled into wet paper, fading into mist below. */
    private fun wash(c: Sk, p: SPath, tone: Float, blur: Float, edge: Float, top: Float, foot: Float) {
        c.saveLayer()
        c.blurred(blur * PREVIEW_BLUR) { c.fs(rgba(20, 20, 22, tone)); c.fill(p) }
        c.saved {
            c.clip(p)
            c.blurred((blur * 0.6f + 2f) * PREVIEW_BLUR) { c.lw = edge; c.ss(rgba(15, 15, 18, tone * 1.6f)); c.stroke(p) }
            c.fs(c.lin(0f, 900f, 0f, 1650f, 0f to rgba(242, 235, 219, 0f), 1f to rgba(242, 235, 219, .75f))); c.fillRect(-100f, 400f, SW + 200f, 1400f)
        }
        // the foot dissolves into the mist: no wash ends in a line
        c.op = Op.DST_OUT; c.fs(c.lin(0f, top, 0f, foot, 0f to rgba(0, 0, 0, 0f), .5f to rgba(0, 0, 0, .55f), .8f to rgba(0, 0, 0, .92f), 1f to rgba(0, 0, 0, 1f))); c.fillRect(-200f, top, SW + 400f, 1600f)
        c.op = Op.OVER; c.restore()
    }

    private fun farLayer() = cached("far", SW, SH, 0.5f) { c ->
        // a pale moon, left as paper
        c.blurred(6f * PREVIEW_BLUR) { c.ss(rgba(30, 30, 30, .12f)); c.lw = 6f; c.beginPath(); c.arc(850f, 590f, 66f, 0f, 7f); c.stroke() }
        far.forEachIndexed { i, p -> wash(c, p, 0.24f + i * 0.05f, 7f, 18f, 860f, 1130f) }
    }

    private fun midLayer() = cached("mid", SW, SH, 0.5f) { c ->
        mid.forEachIndexed { i, p -> wash(c, p, 0.42f + i * 0.08f, 4f, 24f, 1330f, 1540f) }
        wash(c, bluff, 0.55f, 3f, 26f, 1440f, 1545f)
        // pines on the near left bluff: trunk strokes and dabbed needles
        c.blurred(1.2f * PREVIEW_BLUR) {
            for (pn in pines) {
                val (x, y, h) = Triple(pn[0], pn[1], pn[2])
                c.ss(rgba(20, 20, 20, .8f)); c.lw = 6f; c.beginPath(); c.moveTo(x, y + 90f); c.quadTo(x + 10f, y + 30f, x - 4f, y - h); c.stroke()
                c.fs(rgba(20, 20, 20, .55f))
                for (q in 0 until 4) { c.beginPath(); c.ellipse(x + (if (q % 2 == 1) 20f else -18f), y - h + q * 30f, 30f, 9f, if (q % 2 == 1) 0.2f else -0.2f, 0f, 7f); c.fill() }
            }
        }
    }

    /** A bank of mist, blurred once; laid down drifting. */
    private fun mist() = cached("mist", 1600f, 760f, 0.25f) { c ->
        c.blurred(40f * PREVIEW_BLUR) { c.fs(rgba(242, 235, 219, .85f)); c.oval(800f, 380f, 480f, 70f) }
    }

    override fun draw(k: Sk, t: Float) {
        k.fs(hex(0xf2ebdb)); k.fillRect(0f, 0f, SW, SH)
        k.fs(paper); k.fillRect(0f, 0f, SW, SH)
        k.draw(farLayer(), 0f, 0f, SW, SH)
        // mist that drifts across the middle
        val m = mist()
        for (i in 0 until 3) {
            val y = 1100f + i * 160f
            val x = fmod(t * (8f + i * 4f) + i * 400f, SW + 900f) - 450f
            k.draw(m, x - 800f, y - 380f)
            k.draw(m, x + 700f - 800f * (380f / 480f), y + 40f - 380f * (60f / 70f), 1600f * (380f / 480f), 760f * (60f / 70f))
        }
        k.draw(midLayer(), 0f, 0f, SW, SH)
        // water: a few dry horizontal strokes
        k.ss(rgba(30, 30, 30, .22f)); k.lw = 3f; k.cap = Paint.Cap.ROUND
        for (i in 0 until 5) { val y = 1760f + i * 38f; val x = 320f + i * 70f + sin(t * 0.3f + i) * 20f; k.line(x, y, x + 120f + i * 30f, y + 2f) }
        k.cap = Paint.Cap.BUTT
        // a fisherman's boat gliding slowly across, with its reflection
        val bx = fmod(t * 6f + 500f, SW + 300f) - 150f
        val by = 1720f
        k.fs(rgba(15, 15, 15, .85f)); k.beginPath(); k.moveTo(bx - 60f, by); k.quadTo(bx, by + 18f, bx + 60f, by - 4f); k.lineTo(bx + 50f, by + 6f); k.quadTo(bx, by + 22f, bx - 52f, by + 6f); k.closePath(); k.fill()
        k.beginPath(); k.ellipse(bx - 10f, by - 16f, 9f, 14f, 0.2f, 0f, 7f); k.fill()
        k.lw = 2f; k.ss(rgba(15, 15, 15, .8f)); k.line(bx + 4f, by - 26f, bx + 70f, by - 90f)
        k.alpha = 0.15f; k.beginPath(); k.moveTo(bx - 50f, by + 14f); k.quadTo(bx, by + 34f, bx + 50f, by + 14f); k.fill(); k.alpha = 1f
        // geese, a few quick strokes far away
        val gx = fmod(t * 14f, SW + 400f) - 200f
        k.ss(rgba(25, 25, 25, .55f)); k.lw = 3f
        for ((ox, oy) in listOf(0f to 0f, -40f to 22f, -80f to 44f, -30f to -26f)) {
            val x = gx + ox
            val y = 620f + oy
            val f = sin(t * 4f + ox) * 5f
            k.beginPath(); k.moveTo(x - 14f, y - f); k.quadTo(x - 4f, y - 4f, x, y); k.quadTo(x + 4f, y - 4f, x + 14f, y - f); k.stroke()
        }
        // the vermilion seal
        k.fs(rgba(178, 34, 30, .88f)); k.beginPath(); k.path.roundRect(898f, 1562f, 78f, 78f, 9f); k.fill()
        // the character for "mountain", cut white
        k.ss(hex(0xf2ebdb)); k.lw = 7f; k.cap = Paint.Cap.ROUND; k.line(937f, 1577f, 937f, 1622f); k.line(914f, 1594f, 914f, 1622f); k.line(960f, 1594f, 960f, 1622f); k.line(914f, 1622f, 960f, 1622f); k.cap = Paint.Cap.BUTT
    }
}

// ================= Fireflies that gather into shapes =================
/** Hundreds of fireflies drift out of focus, then gather into a crescent moon, a tree or a butterfly, glow, and scatter. */
internal class FireflyShapesScene : SketchScene() {
    private val n = 520

    private class Fly(val x: Float, val y: Float, val ph: Float, val sp: Float, val depth: Float, val warm: Boolean)

    private val home: List<Fly>
    init {
        val r = Rnd(4)
        home = List(n) { Fly(r.f() * SW, 200f + r.f() * (SH - 300f), r.f() * 100f, 0.4f + r.f() * 0.8f, r.f(), r.f() >= 0.7f) }
    }

    /** Points spread over a shape drawn on a small canvas: mostly along its edge, some inside. */
    private fun sample(drawShape: (Sk) -> Unit): Array<FloatArray> {
        val bmp = Bitmap.createBitmap(270, 585, Bitmap.Config.ARGB_8888)
        val k = Sk(android.graphics.Canvas(bmp), bmp)
        k.fs(hex(0xffffff)); k.ss(hex(0xffffff))
        drawShape(k)
        val px = IntArray(270 * 585)
        bmp.getPixels(px, 0, 270, 0, 0, 270, 585)
        bmp.recycle()
        fun on(x: Int, y: Int) = x in 0 until 270 && y in 0 until 585 && (px[y * 270 + x] ushr 24) > 128
        val inside = ArrayList<FloatArray>()
        val edge = ArrayList<FloatArray>()
        for (y in 0 until 585 step 2) for (x in 0 until 270 step 2) if (on(x, y)) {
            val e = !on(x - 3, y) || !on(x + 3, y) || !on(x, y - 3) || !on(x, y + 3)
            // a little smaller and higher than in the sketch, so the shape forms between the clock and the quote card
            (if (e) edge else inside).add(floatArrayOf(540f + (x * 4f - 540f) * 0.66f, 905f + (y * 4f - 1050f) * 0.63f))
        }
        val r2 = Rnd(77)
        return Array(n) {
            val src = if (r2.f() < 0.72f && edge.isNotEmpty()) edge else if (inside.isNotEmpty()) inside else edge
            val p = src[floor(r2.f() * src.size).toInt().coerceIn(0, src.size - 1)]
            floatArrayOf(p[0] + (r2.f() - 0.5f) * 6f, p[1] + (r2.f() - 0.5f) * 6f)
        }
    }

    private val shapes by lazy {
        listOf(
            // a crescent moon
            sample { k -> k.dot(150f, 230f, 70f); k.op = Op.DST_OUT; k.dot(178f, 212f, 62f); k.op = Op.OVER },
            // a tree
            sample { k ->
                k.fillRect(130f, 280f, 12f, 120f)
                for (c in arrayOf(floatArrayOf(136f, 230f, 50f), floatArrayOf(100f, 260f, 36f), floatArrayOf(172f, 258f, 38f), floatArrayOf(118f, 196f, 34f), floatArrayOf(158f, 196f, 34f), floatArrayOf(136f, 168f, 30f))) k.dot(c[0], c[1], c[2])
            },
            // a butterfly
            sample { k ->
                k.translate(135f, 250f)
                for (s in floatArrayOf(1f, -1f)) k.saved {
                    k.scale(s, 1f)
                    k.beginPath(); k.moveTo(0f, -4f); k.bezTo(30f, -70f, 95f, -70f, 80f, -14f); k.bezTo(74f, 4f, 30f, 6f, 0f, 0f); k.fill()
                    k.beginPath(); k.moveTo(0f, 2f); k.bezTo(40f, 8f, 66f, 40f, 46f, 64f); k.bezTo(30f, 80f, 8f, 44f, 0f, 12f); k.fill()
                }
                k.fillRect(-3f, -30f, 6f, 70f)
            },
        )
    }

    /** A soft glow, painted once per colour and laid down at each firefly's size and brightness. */
    private fun glow(warm: Boolean): Layer = cached(if (warm) "gold" else "green", 64f, 64f, 1f / max(0.05f, min(1f, px))) { k ->
        val c = if (warm) intArrayOf(255, 214, 120) else intArrayOf(215, 255, 120)
        k.fs(k.rad(32f, 32f, 0f, 32f, 0f to rgba(c[0], c[1], c[2], 1f), .35f to rgba(c[0], c[1], c[2], .45f), 1f to rgba(c[0], c[1], c[2], 0f)))
        k.fillRect(0f, 0f, 64f, 64f)
    }
    override val still = 18f

    /** The last of the dusk over a meadow: stars, a line of trees, and ground mist. */
    private fun night() = cached("night", SW, SH, 0.7f) { k ->
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0x040a16), 0.45f to hex(0x0a1c2a), 0.72f to hex(0x17383c), 0.8f to hex(0x24504a), 0.86f to hex(0x0e2620), 1f to hex(0x04100c))); k.fillRect(0f, 0f, SW, SH)
        val r = Rnd(41)
        for (i in 0 until 170) { val y = r.f() * 1500f; k.fs(rgba(225, 235, 255, (0.15f + r.f() * 0.6f) * (1f - y / 1600f))); k.dot(r.f() * SW, y, 0.8f + r.f() * 1.7f) }
        for ((b, a, c) in listOf(Triple(1800f, 70f, 0x15353a), Triple(1850f, 100f, 0x0b2326))) {
            // round crowns of a far wood, each a few overlapping domes
            k.fs(hex(c)); k.fillRect(0f, b - a * 0.35f, SW, 200f)
            var x = -40f
            while (x < SW + 60f) {
                val h = a * (0.5f + r.f() * 0.8f) * (0.55f + 0.6f * abs(x / 540f - 1f))
                for (q in 0 until 9) { val u = r.f(); val rr = 10f + r.f() * 17f; k.oval(x + (r.f() - 0.5f) * 84f * (1f - u * 0.7f), b - h * u, rr * 1.25f, rr) }
                x += 26f + r.f() * 34f
            }
        }
        k.fs(k.lin(0f, 1840f, 0f, SH, 0f to hex(0x0b2326), 0.3f to hex(0x12342c), 1f to hex(0x04100c))); k.fillRect(0f, 1840f, SW, SH)
        for (i in 0 until 9) fogBank(k, r.f() * SW, 1850f + r.f() * 60f, 420f, 46f, 0x8fc4b4, 0.16f)
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(night(), 0f, 0f, SW, SH)
        // a 30-second cycle: wander, gather into a shape, hold and breathe, scatter
        // a new quote calls the fireflies together: the cycle runs on to the gathering, while their wander keeps its pace
        val cyc = warpedToNext(t, 30f, 10.5f, 6f) / 30f
        val which = floor(cyc).toInt() % shapes.size
        val u = fmod(cyc, 1f)
        val gather = if (u < 0.35f) 0f else if (u < 0.55f) ease((u - 0.35f) / 0.2f) else if (u < 0.85f) 1f else 1f - ease((u - 0.85f) / 0.15f)
        val pts = shapes[which]
        val green = glow(false)
        val gold = glow(true)
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until n) {
                val f = home[i]
                val wx = f.x + sin(t * 0.13f * f.sp + f.ph) * 120f + sin(t * 0.31f * f.sp + f.ph * 2) * 40f
                val wy = f.y + cos(t * 0.11f * f.sp + f.ph) * 90f + sin(t * 0.27f + f.ph) * 30f
                val lag = (gather * 1.3f - f.depth * 0.3f).coerceIn(0f, 1f)
                val x = wx + (pts[i][0] + sin(t * 1.3f + f.ph) * 3f - wx) * lag
                val y = wy + (pts[i][1] + cos(t * 1.1f + f.ph) * 3f - wy) * lag
                // out of focus while wandering (large, faint discs), sharp once gathered
                val focus = lag * 0.85f + (1f - f.depth) * 0.15f
                val size = 3f + (1f - focus) * 16f * f.depth
                val blink = 0.55f + 0.45f * sin(t * (1.2f + f.sp) + f.ph * 3)
                val a = (0.3f + 0.7f * focus) * blink * (0.5f + 0.5f * (1f - f.depth * (1f - lag)))
                k.alpha = a.coerceIn(0f, 1f)
                val s = size * 2.2f
                k.draw(if (f.warm) gold else green, x - s, y - s, s * 2, s * 2)
            }
        }
        // grass tips as dark silhouettes against the faint ground glow
        val r3 = Rnd(8)
        for (row in 0..2) {
            k.fs(hex(intArrayOf(0x0c2820, 0x071a14, 0x020b08)[row]))
            for (i in 0 until 75) {
                val x = r3.f() * (SW + 40f) - 20f
                val foot = SH - 130f + row * 80f
                val h = 90f + r3.f() * 170f
                val sw = sin(t * 0.8f + i + row) * 10f + (r3.f() - 0.5f) * 90f
                val w = 4f + r3.f() * 5f
                k.beginPath(); k.moveTo(x - w, foot + 60f); k.quadTo(x + sw * 0.2f - w * 0.6f, foot - h * 0.5f, x + sw, foot - h); k.quadTo(x + sw * 0.2f + w * 0.8f, foot - h * 0.45f, x + w, foot + 60f); k.fill()
                // a few in seed
                if (i % 9 == 0) for (q in 0..5) { k.beginPath(); k.ellipse(x + sw * (1f - q * 0.07f) + (if (q % 2 == 0) 5f else -5f), foot - h * (1f - q * 0.055f), 3.4f, 9f, sw * 0.006f, 0f, 7f); k.fill() }
            }
            k.fillRect(0f, SH - 85f + row * 80f, SW, 200f)
        }
    }
}

// ================= Wind lines =================
/** Fine ink streamlines on warm paper, like an old wind chart: strokes run along them, faster where the wind is strong. */
internal class WindScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = windWake(k, u)

    private val paper by lazy { Sk.pattern(paperTile(11, true)) }
    private val seeds: FloatArray
    init {
        val r = Rnd(6)
        seeds = FloatArray(70) { 120f + it * 31f + (r.f() - 0.5f) * 12f }
    }
    private val ptx = FloatArray(400)
    private val py = FloatArray(400)
    private val pm = FloatArray(400)
    override val still = 9f

    /** A steady breeze from the left with two slow eddies; returns the speed and leaves the direction in [dir]. */
    private val dir = FloatArray(2)
    private fun field(x: Float, y: Float, t: Float): Float {
        var vx = 1f
        var vy = 0.08f * sin(x * 0.004f + t * 0.2f)
        for (e in 0..1) {
            val ex = if (e == 0) 300f + sin(t * 0.05f) * 120f else 800f
            val ey = if (e == 0) 700f else 1850f + cos(t * 0.04f) * 80f // the lower eddy stays above the tab bar
            val s = if (e == 0) 1f else -1f
            val dx = x - ex
            val dy = y - ey
            val r2 = dx * dx + dy * dy + 9000f
            val k = s * 22000f / r2 * exp(-r2 / 400000f)
            vx += -dy * k / 100f
            vy += dx * k / 100f
        }
        val m = hypot(vx, vy).let { if (it == 0f) 1f else it }
        dir[0] = vx / m
        dir[1] = vy / m
        return m
    }

    override fun draw(k: Sk, t: Float) {
        k.fs(hex(0xefe4cc)); k.fillRect(0f, 0f, SW, SH); k.fs(paper); k.fillRect(0f, 0f, SW, SH)
        k.cap = Paint.Cap.ROUND
        for (si in seeds.indices) {
            var x = -20f
            var y = seeds[si]
            var n = 0
            ptx[0] = x; py[0] = y; pm[0] = 1f; n = 1
            var step = 0
            while (step < 360 && x < SW + 20f && y > -50f && y < SH + 50f) {
                val m = field(x, y, t)
                x += dir[0] * 4f
                y += dir[1] * 4f
                ptx[n] = x; py[n] = y; pm[n] = m; n++
                step++
            }
            // the fine engraved base line
            k.ss(rgba(28, 40, 62, .5f)); k.lw = 1.8f; k.beginPath()
            for (i in 0 until n) k.lineTo(ptx[i], py[i])
            k.stroke()
            // short tapered strokes running along it, faster where the wind is stronger
            val off = fmod(t * 40f + si * 37f, 60f)
            var j = floor(off).toInt()
            while (j < n - 10) {
                val m = pm[j]
                val len = min(14, floor(6f + m * 6f).toInt())
                val warm = max(0f, min(1f, (m - 0.7f) * 1.5f))
                k.ss(rgba((28 + 150 * warm).roundToInt(), (40 + 30 * warm).roundToInt(), (62 - 30 * warm).roundToInt(), .8f))
                var q = 0
                while (q < len && j + q + 1 < n) {
                    k.lw = 1f + 3.2f * sin(PIF * q / len)
                    k.line(ptx[j + q], py[j + q], ptx[j + q + 1], py[j + q + 1])
                    q++
                }
                j += 60
            }
        }
        // an engraver's double border
        k.cap = Paint.Cap.BUTT
        k.ss(rgba(28, 40, 62, .6f)); k.lw = 3f; k.strokeRect(44f, 44f, SW - 88f, SH - 88f); k.lw = 1.2f; k.strokeRect(60f, 60f, SW - 120f, SH - 120f)
    }
}

// ================= Woodblock print =================
/** A woodblock print in the rain: a bokashi sky, flat colour blocks a hair out of register, people crossing a bridge. */
internal class WoodblockScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = woodblockWake(k, u)

    private val paper by lazy { Sk.pattern(paperTile(23, true)) }
    private val rain: Array<FloatArray>
    init {
        val r = Rnd(31)
        rain = Array(220) { floatArrayOf(r.f() * (SW + 600f) - 300f, r.f() * SH, 40f + r.f() * 60f) }
    }
    private val hills = listOf(ridgePath(1100f, 180f, 2, 0.9f), ridgePath(1330f, 160f, 4, 1.2f), ridgePath(1560f, 120f, 9, 1.0f))
    private val river = SPath().apply { moveTo(-80f, 1700f); bezTo(300f, 1640f, 700f, 1760f, SW + 80f, 1680f); lineTo(SW + 80f, 2000f); bezTo(700f, 2080f, 300f, 1960f, -80f, 2040f); close() }
    private val bridge = SPath().apply {
        moveTo(80f, 1790f); quadTo(540f, 1560f, 1000f, 1790f); lineTo(1000f, 1815f); quadTo(540f, 1590f, 80f, 1815f); close()
        for (i in 0 until 9) { val x = 160f + i * 95f; val y = 1790f - 220f * sin(PIF * (x - 80f) / 920f) + 10f; rect(x - 5f, y, 10f, min(130f, 1760f - y + 60f)) }
    }
    // an old pine leaning in from the left: a bent trunk, three boughs, and needles in flat clouds
    private val pine = SPath().apply {
        moveTo(-60f, 2340f); bezTo(70f, 2060f, -30f, 1800f, 70f, 1560f); bezTo(130f, 1420f, 40f, 1290f, 130f, 1130f); lineTo(152f, 1138f); bezTo(96f, 1290f, 196f, 1420f, 136f, 1580f); bezTo(60f, 1800f, 190f, 2060f, 90f, 2340f); close()
        for (b in arrayOf(floatArrayOf(96f, 1330f, 290f, 1262f, 12f), floatArrayOf(110f, 1500f, 330f, 1452f, 14f), floatArrayOf(64f, 1690f, 250f, 1668f, 13f))) { moveTo(b[0], b[1] - b[4]); quadTo((b[0] + b[2]) / 2f, b[3] - 30f, b[2], b[3]); quadTo((b[0] + b[2]) / 2f, b[3] - 4f, b[0], b[1] + b[4]); close() }
    }
    private val pads = arrayOf(floatArrayOf(150f, 1130f, 130f, 62f), floatArrayOf(40f, 1230f, 110f, 54f), floatArrayOf(280f, 1256f, 118f, 52f), floatArrayOf(330f, 1444f, 128f, 54f), floatArrayOf(30f, 1420f, 104f, 48f), floatArrayOf(240f, 1660f, 112f, 48f))
    private val needles = SPath().apply {
        for (p in pads) {
            // a scalloped top over a flat foot
            val n = 6
            moveTo(p[0] - p[2], p[1])
            for (i in 0 until n) { val a = PIF + (i + 1) * PIF / n; val m = PIF + (i + 0.5f) * PIF / n; quadTo(p[0] + cos(m) * p[2] * 1.16f, p[1] + sin(m) * p[3] * 1.4f, p[0] + cos(a) * p[2], p[1] + sin(a) * p[3]) }
            quadTo(p[0], p[1] + 18f, p[0] - p[2], p[1]); close()
        }
    }
    override val still = 9f

    /** Each colour is its own block, printed a hair out of register with the black key line. */
    private fun block(c: Sk, p: SPath, col: Int, ox: Float, oy: Float) = c.saved { c.translate(ox, oy); c.fs(col); c.fill(p) }

    override fun draw(k: Sk, t: Float) {
        k.fs(hex(0xefe3c8)); k.fillRect(0f, 0f, SW, SH)
        // bokashi sky: Prussian blue fading to paper
        k.fs(k.lin(0f, 0f, 0f, 1100f, 0f to hex(0x22406b), .45f to hex(0x6d8eae), 1f to rgba(239, 227, 200, 0f))); k.fillRect(0f, 0f, SW, 1100f)
        k.fs(hex(0xf3e6c0)); crescent(k, 700f, 640f, 78f); k.ss(hex(0x1d1a17)); k.lw = 3.5f; k.stroke()
        block(k, hills[0], hex(0x7f9ca8), 2f, -1f); block(k, hills[1], hex(0x5f7d72), -2f, 1f); block(k, hills[2], hex(0x3f5b4a), 1f, 2f)
        // a mist band printed as plain paper
        k.fs(rgba(239, 227, 200, .85f)); k.fillRect(0f, 1180f, SW, 40f); k.fillRect(0f, 1420f, SW, 30f)
        block(k, river, hex(0x3d6c94), -2f, 0f)
        k.ss(rgba(239, 227, 200, .7f)); k.lw = 3f
        for (i in 0 until 14) { val y = 1730f + i * 22f; val x = fmod(i * 97f + t * 10f, 900f) - 50f; k.beginPath(); k.moveTo(x, y); k.quadTo(x + 40f, y - 10f, x + 80f, y); k.stroke() }
        block(k, bridge, hex(0x8a5a34), 2f, 1f)
        // little figures with umbrellas crossing the bridge
        for (i in 0 until 3) {
            val u = fmod(t * 0.012f + i * 0.33f, 1f)
            val x = 80f + u * 920f
            val y = 1790f - 220f * sin(PIF * u) - 6f
            k.fs(hex(0x1d1a17)); k.fillRect(x - 5f, y - 40f, 10f, 34f)
            k.fs(if (i == 1) hex(0xc0392b) else hex(0xd9b56a)); k.beginPath(); k.moveTo(x - 30f, y - 38f); k.quadTo(x, y - 70f, x + 30f, y - 38f); k.closePath(); k.fill()
        }
        block(k, pine, hex(0x4a2f1d), 1f, 0f); block(k, needles, hex(0x2f4a33), -2f, 2f)
        // the black key block on top
        k.lw = 4f; k.ss(hex(0x1d1a17)); hills.forEach { k.stroke(it) }; k.stroke(river); k.stroke(bridge); k.stroke(pine); k.stroke(needles)
        // the needles, cut as little fans, and the bark's scales
        k.lw = 2f
        for (p in pads) for (i in 0 until 9) { val x = p[0] - p[2] * 0.8f + i * p[2] * 0.2f; val y = p[1] - p[3] * (0.12f + 0.5f * (1f - ((x - p[0]) / p[2]).pow(2)) * (if (i % 2 == 0) 1f else 0.45f)); for (q in -2..2) k.line(x, y + 10f, x + q * 6f, y - 10f + abs(q) * 3f) }
        for (i in 0 until 14) { val y = 1360f + i * 66f; val x = 96f + 24f * sin(y * 0.011f); k.beginPath(); k.moveTo(x - 16f, y); k.quadTo(x, y + 20f, x + 14f, y - 4f); k.stroke() }
        // rain: fine slanted lines, falling
        k.ss(rgba(40, 45, 55, .45f)); k.lw = 2f
        for (d in rain) { val y = fmod(d[1] + t * 420f, SH + 200f) - 100f; val x = d[0] - (y - d[1]) * 0.18f; k.line(x, y, x - d[2] * 0.18f, y + d[2]) }
        // paper on top of the ink, a double border, a cartouche and a red seal
        k.alpha = 0.6f; k.fs(paper); k.fillRect(0f, 0f, SW, SH); k.alpha = 1f
        k.fs(hex(0xefe3c8)); k.fillRect(0f, 0f, SW, 36f); k.fillRect(0f, SH - 36f, SW, 36f); k.fillRect(0f, 0f, 36f, SH); k.fillRect(SW - 36f, 0f, 36f, SH)
        k.ss(hex(0x1d1a17)); k.lw = 4f; k.strokeRect(36f, 36f, SW - 72f, SH - 72f); k.lw = 1.5f; k.strokeRect(50f, 50f, SW - 100f, SH - 100f)
        k.fs(hex(0xe9d9a8)); k.fillRect(890f, 600f, 90f, 300f); k.strokeRect(890f, 600f, 90f, 300f)
        k.fs(rgba(29, 26, 23, .9f)); for ((i, ch) in listOf("橋", "の", "夜", "雨").withIndex()) k.text(ch, 935f, 664f + i * 68f, 54f)
        k.fs(rgba(176, 40, 32, .95f)); k.beginPath(); k.path.roundRect(903f, 920f, 64f, 64f, 7f); k.fill(); k.ss(hex(0xefe3c8)); k.lw = 5f; k.strokeRect(914f, 931f, 42f, 42f); k.line(935f, 931f, 935f, 973f); k.line(914f, 952f, 956f, 952f)
    }
}

// ================= Paper-cut lightbox =================
/** Layers of cut paper in a box lit from behind: a moon, hills, a pagoda, pines and houses, drifting a little apart. */
internal class LightboxScene : SketchScene() {
    private val fibre by lazy { Sk.pattern(paperTile(9, false, 1f, specks = 9000, fibres = 260, speckA = 0.02f, speckB = 0.04f, fibreLight = true)) }

    private class Sheet(val col: Int, val drift: Float, val shape: SPath, val moon: Boolean = false, val clouds: SPath? = null, val windows: List<FloatArray> = emptyList())

    private fun pineCut(p: SPath, x: Float, y: Float, h: Float) {
        val w = h * 0.36f
        p.moveTo(x - 3f, y); p.lineTo(x - 3f, y - h * 0.12f)
        for (i in 0 until 4) { val yy = y - h * 0.12f - i * h * 0.21f; val ww = w * (1f - i * 0.2f); p.lineTo(x - ww, yy); p.lineTo(x - ww * 0.35f, yy - h * 0.2f) }
        p.lineTo(x, y - h)
        for (i in 3 downTo 0) { val yy = y - h * 0.12f - i * h * 0.21f; val ww = w * (1f - i * 0.2f); p.lineTo(x + ww * 0.35f, yy - h * 0.2f); p.lineTo(x + ww, yy) }
        p.lineTo(x + 3f, y - h * 0.12f); p.lineTo(x + 3f, y); p.close()
    }

    private fun pagoda(p: SPath, x: Float, y: Float, s: Float) {
        var yy = y
        for (i in 0 until 5) {
            val bw = (70f - i * 9f) * s
            val bh = 46f * s
            val rw = (110f - i * 13f) * s
            p.rect(x - bw / 2, yy - bh, bw, bh)
            p.moveTo(x - rw, yy - bh); p.quadTo(x - rw * 0.6f, yy - bh - 4 * s, x - bw * 0.4f, yy - bh - 26 * s); p.lineTo(x + bw * 0.4f, yy - bh - 26 * s); p.quadTo(x + rw * 0.6f, yy - bh - 4 * s, x + rw, yy - bh); p.close()
            yy -= bh + 26 * s
        }
        p.rect(x - 3 * s, yy - 70 * s, 6 * s, 70 * s)
    }

    private val sheets: List<Sheet> = buildList {
        // 1: the sky sheet with the moon hole and drifting cloud bands
        val clouds = SPath()
        for (c in arrayOf(floatArrayOf(180f, 470f, 260f), floatArrayOf(760f, 860f, 300f), floatArrayOf(380f, 1000f, 220f))) for (i in 0 until 4) clouds.blob(c[0] + i * c[2] * 0.22f, c[1] - (i % 2) * 16f, c[2] * 0.16f, 26f)
        add(Sheet(hex(0xf7d9a6), 2f, SPath().apply { rect(-80f, -80f, SW + 160f, SH + 160f) }, moon = true, clouds = clouds))
        // the pagoda stands on a hilltop above where the quote card goes
        val (px, py, ps) = Triple(300f, 1060f, 0.85f)
        add(Sheet(hex(0xf0b878), 5f, ridgePath(1250f, 260f, 3, 0.8f, step = 12f)))
        add(Sheet(hex(0xdc9152), 9f, ridgePath(1420f, 200f, 5, 1.1f, step = 12f).also {
            it.moveTo(px - 340f, 1460f); it.bezTo(px - 200f, 1300f, px - 130f, py, px, py); it.bezTo(px + 130f, py, px + 200f, 1300f, px + 340f, 1460f); it.close()
            pagoda(it, px, py + 6f, ps)
        }, windows = listOf(floatArrayOf(px, py - 60f * ps), floatArrayOf(px, py - 132f * ps), floatArrayOf(px, py - 198f * ps))))
        add(Sheet(hex(0xb85f2c), 14f, ridgePath(1640f, 150f, 8, 1.4f, step = 12f).also { p -> val r = Rnd(12); for (i in 0 until 9) { val x = 560f + i * 60f + r.f() * 20f; pineCut(p, x, 1560f + sin(x * 0.01f) * 30f, 140f + r.f() * 90f) } }))
        // houses on the near hill with lit windows
        val wins = ArrayList<FloatArray>()
        val houses = ridgePath(1880f, 120f, 13, 1.0f, step = 12f)
        for ((x, w) in listOf(180f to 150f, 400f to 120f, 760f to 170f)) {
            val y = 1850f
            houses.rect(x - w / 2, y - 90f, w, 90f); houses.moveTo(x - w * 0.7f, y - 90f); houses.lineTo(x, y - 160f); houses.lineTo(x + w * 0.7f, y - 90f); houses.close()
            wins.add(floatArrayOf(x - w * 0.2f, y - 50f)); wins.add(floatArrayOf(x + w * 0.2f, y - 50f))
        }
        add(Sheet(hex(0x86391a), 20f, houses, windows = wins))
        add(Sheet(hex(0x4e1d0c), 28f, ridgePath(2120f, 90f, 21, 1.6f, step = 12f)))
        // the front frame: a dark sheet with branches cut along the top
        val f = SPath().apply { rect(-80f, -80f, SW + 160f, 132f); rect(-80f, -80f, 132f, SH + 160f); rect(SW - 52f, -80f, 132f, SH + 160f); rect(-80f, SH - 52f, SW + 160f, 132f) }
        fun br(x0: Float, y0: Float, x1: Float, y1: Float, w: Float) { f.moveTo(x0, y0 - w); f.quadTo((x0 + x1) / 2, (y0 + y1) / 2 - w - 30f, x1, y1); f.quadTo((x0 + x1) / 2, (y0 + y1) / 2 + w - 20f, x0, y0 + w); f.close() }
        br(-20f, 300f, 240f, 420f, 14f); br(120f, 350f, 170f, 520f, 7f); br(SW + 20f, 280f, 850f, 380f, 12f); br(960f, 320f, 920f, 490f, 6f)
        val r = Rnd(31)
        for (i in 0 until 26) {
            val x = if (r.f() < 0.55f) 50f + r.f() * 190f else 850f + r.f() * 190f
            val y = 320f + r.f() * 170f
            for (q in 0 until 5) { val a = q / 5f * 6.283f; f.blob(x + cos(a) * 10f, y + sin(a) * 10f, 9f, 6f, a) }
        }
        add(Sheet(hex(0x2a120a), 36f, f))
    }
    override val still = 8f

    /** Each sheet's soft shadow on the sheet behind, painted once. */
    private fun shadow(i: Int): Layer = cached("shadow$i", SW + 200f, SH + 300f, 0.25f) { c ->
        c.translate(100f, 100f)
        c.blurred((10f + i * 3f) * PREVIEW_BLUR) { c.fs(rgba(40, 12, 0, 0.35f + i * 0.03f)); c.fill(sheets[i].shape) }
    }

    override fun draw(k: Sk, t: Float) {
        val lamp = 0.92f + 0.05f * sin(t * 0.7f) + 0.02f * sin(t * 3.1f) + 0.01f * sin(t * 7.3f)
        // the lamp behind everything
        k.fs(k.rad(650f, 810f, 20f, 1500f, 0f to hex(0xfff6dc), .3f to hex(0xffcf80), 1f to hex(0xb8621f))); k.fillRect(-100f, -100f, SW + 200f, SH + 200f)
        // a new quote: the box tips a little and the layers slide apart in parallax, then settle
        val sway = sin(t * 0.21f) * 0.7f + sin(t * 0.13f + 1f) * 0.3f + 6f * wakeBell(waking, 0.05f, 2.5f)
        sheets.forEachIndexed { i, l ->
            val dx = sway * l.drift * 0.6f
            val dy = sin(t * 0.17f + i) * l.drift * 0.08f
            k.save(); k.translate(dx, dy)
            // soft shadow onto the sheet behind
            k.draw(shadow(i), -100f + 6f + i, -100f + 14f + i * 2f)
            // rim of light on the top edge: the shape nudged up in a pale colour
            k.saved { k.translate(0f, -3f); k.fs(rgba(255, 236, 190, .55f)); k.fill(l.shape) }
            // the sheet: light shows through it a little, more near the lamp
            k.saved {
                k.fs(l.col); k.fill(l.shape); k.clip(l.shape)
                k.fs(k.rad(700f, 620f, 0f, 1600f, 0f to rgba(255, 220, 150, 0.22f * lamp), 1f to rgba(255, 220, 150, 0f))); k.fillRect(-100f, -100f, SW + 200f, SH + 200f)
                // a darker band at the sheet's foot
                k.fs(k.lin(0f, 0f, 0f, SH, 0f to rgba(0, 0, 0, 0f), 1f to rgba(40, 10, 0, 0.1f + i * 0.03f))); k.fillRect(-100f, -100f, SW + 200f, SH + 200f)
                k.alpha = 0.45f; k.fs(fibre); k.fillRect(-100f, -100f, SW + 200f, SH + 200f); k.alpha = 1f
                l.clouds?.let { c -> k.fs(hex(0xf2c88a)); k.saved { k.translate(sin(t * 0.05f) * 30f, 0f); k.fill(c) } }
            }
            // holes that burn: the moon
            if (l.moon) {
                k.fs(k.rad(700f, 730f, 0f, 360f, 0f to hex(0xfffdf2), .34f to hex(0xfff3d2), .362f to rgba(255, 226, 160, 0.55f * lamp), .6f to rgba(255, 214, 140, 0.18f * lamp), 1f to rgba(255, 200, 120, 0f)))
                k.fillRect(300f, 330f, 800f, 800f)
            }
            for (w in l.windows) {
                val (x, y) = w[0] to w[1]
                val tw = lamp * (0.8f + 0.2f * sin(t * (1.3f + x * 0.001f) + y))
                k.fs(k.rad(x, y, 0f, 60f, 0f to rgba(255, 240, 190, tw), .25f to rgba(255, 210, 120, 0.6f * tw), 1f to rgba(255, 200, 110, 0f))); k.fillRect(x - 60f, y - 60f, 120f, 120f)
                k.fs(rgba(255, 248, 215, tw)); k.fillRect(x - 11f, y - 14f, 22f, 28f)
            }
            // two birds cross between the mid layers now and then
            if (i == 2) {
                val bp = fmod(t / 40f, 1f)
                if (bp < 0.5f) {
                    val bx = -100f + bp * 2 * (SW + 200f)
                    k.fs(hex(0x7a3a1c))
                    for ((ox, oy) in listOf(0f to 0f, 70f to 40f)) {
                        val fl = sin(t * 6f + ox) * 14f
                        val x = bx - ox
                        val y = 760f + oy + sin(bp * 12f) * 20f
                        k.beginPath(); k.moveTo(x - 30f, y - fl); k.quadTo(x - 12f, y - 6f, x, y + 4f); k.quadTo(x + 12f, y - 6f, x + 30f, y - fl); k.quadTo(x + 12f, y + 2f, x, y + 10f); k.quadTo(x - 12f, y + 2f, x - 30f, y - fl); k.fill()
                    }
                }
            }
            k.restore()
        }
        // the box's inner shadow and a faint vignette
        k.fs(k.rad(540f, 1100f, 330f, 1760f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(20, 6, 0, .45f))); k.fillRect(0f, 0f, SW, SH)
    }
}
