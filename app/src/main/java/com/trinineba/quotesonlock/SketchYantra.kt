package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * "Sri Yantra": the yantra drawn in gold line by line, from the bindu outward, over about twenty seconds. It rests
 * while its triangles and petals fill softly and sparks travel the lines, then fades and is drawn again. A faint
 * reflection lies in a polished floor below the card, with gold dust rising. Drawn entirely in code.
 */
internal class YantraScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = yantraWake(k, u)

    override val still = 22f

    private val CX = 150f
    private val CY = 275f
    private val U = 56f
    private val T = arrayOf(
        floatArrayOf(.12f, -.02f, 0f), floatArrayOf(-.30f, .14f, 1f), floatArrayOf(.36f, -.16f, 0f), floatArrayOf(-.52f, .28f, 1f),
        floatArrayOf(.56f, -.34f, 0f), floatArrayOf(-.74f, .42f, 1f), floatArrayOf(.78f, -.50f, 0f), floatArrayOf(-.98f, .60f, 1f), floatArrayOf(.98f, -.62f, 0f),
    )

    /** The figure as polylines (x, y pairs), in the order the pen draws them. */
    private val lines: List<FloatArray> = buildList {
        fun P(out: ArrayList<Float>, x: Float, y: Float) { out.add(CX + x * U); out.add(CY + y * U) }
        for (tr in T) {
            val apex = tr[0]
            val base = tr[1]
            val half = min(sqrt(maxOf(0f, 1f - base * base)), abs(base - apex) * .62f)
            val o = ArrayList<Float>()
            P(o, 0f, apex); P(o, half, base); P(o, -half, base); P(o, 0f, apex)
            add(o.toFloatArray())
        }
        fun circ(r: Float, n: Int = 90) = ArrayList<Float>().also { o -> for (i in 0..n) P(o, cosf(i / n.toFloat() * TAU) * r, sinf(i / n.toFloat() * TAU) * r) }.toFloatArray()
        fun petals(n: Int, r0: Float, r1: Float, rot: Float) {
            for (i in 0 until n) {
                val a = i / n.toFloat() * TAU + rot
                val d = PIF / n * .96f
                val o = ArrayList<Float>()
                for (j in 0..16) {
                    val u = j / 16f
                    val aa = lerp(a - d, a + d, u)
                    val rr = if (j == 0 || j == 16) r0 else lerp(r0, r1, sinf(u * PIF).pow(.7f))
                    P(o, cosf(aa) * rr, sinf(aa) * rr)
                }
                add(o.toFloatArray())
            }
        }
        add(circ(1.04f))
        petals(8, 1.08f, 1.42f, -PIF / 2f)
        add(circ(1.08f))
        petals(16, 1.47f, 1.72f, -PIF / 2f + PIF / 16f)
        add(circ(1.47f)); add(circ(1.76f)); add(circ(1.81f)); add(circ(1.86f))
        // the square with its four gates, three lines nested
        for (s in floatArrayOf(1.98f, 2.06f, 2.14f)) {
            val gw = .34f + (s - 1.98f) * .6f
            val gd = .16f
            val o = ArrayList<Float>()
            for (q in 0 until 4) {
                val rot = q * PIF / 2f
                val c = cosf(rot)
                val sn = sinf(rot)
                val side = floatArrayOf(-s, -s, -gw, -s, -gw, -s - gd, gw, -s - gd, gw, -s, s, -s)
                for (j in 0 until 6) { val x = side[j * 2]; val y = side[j * 2 + 1]; P(o, x * c - y * sn, x * sn + y * c) }
            }
            o.add(o[0]); o.add(o[1])
            add(o.toFloatArray())
        }
    }
    private val total: Float = lines.sumOf { pl -> var l = 0.0; var i = 2; while (i < pl.size) { l += hypot(pl[i] - pl[i - 2], pl[i + 1] - pl[i - 1]).toDouble(); i += 2 }; l }.toFloat()
    private val trail = SPath()
    private val pt = FloatArray(2)

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    /** The lines drawn so far, up to [upTo] units of pen travel, as a path. */
    private fun trace(upTo: Float): SPath {
        trail.reset()
        var acc = 0f
        for (pl in lines) {
            if (acc >= upTo) break
            trail.moveTo(pl[0], pl[1])
            var i = 2
            while (i < pl.size) {
                val d = hypot(pl[i] - pl[i - 2], pl[i + 1] - pl[i - 1])
                if (acc + d > upTo) {
                    val f = (upTo - acc) / d
                    trail.lineTo(lerp(pl[i - 2], pl[i], f), lerp(pl[i - 1], pl[i + 1], f))
                    acc = upTo
                    break
                }
                acc += d
                trail.lineTo(pl[i], pl[i + 1])
                i += 2
            }
        }
        return trail
    }

    private fun pointAt(s: Float): FloatArray {
        var acc = 0f
        for (pl in lines) {
            var i = 2
            while (i < pl.size) {
                val d = hypot(pl[i] - pl[i - 2], pl[i + 1] - pl[i - 1])
                if (acc + d >= s) {
                    val f = (s - acc) / d
                    pt[0] = lerp(pl[i - 2], pl[i], f); pt[1] = lerp(pl[i - 1], pl[i + 1], f)
                    return pt
                }
                acc += d
                i += 2
            }
        }
        pt[0] = lines[0][0]; pt[1] = lines[0][1]
        return pt
    }

    private fun spark(k: Sk, x: Float, y: Float, r: Float, a: Float) {
        k.fs(k.rad(x, y, 0f, r, 0f to rgba(255, 245, 215, a), 1f to rgba(255, 200, 110, 0f))); k.fillRect(x - r, y - r, r * 2f, r * 2f)
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(back(), 0f, 0f, MW, MH)
        val c = fmod(t + 14f, 50f)
        val drawn = sstep(0f, 22f, c)
        val fade = 1f - sstep(44f, 49.5f, c)
        val rest = sstep(22f, 24f, c) * fade
        val upTo = total * drawn
        k.fs(k.rad(CX, CY, 0f, 140f, 0f to rgba(240, 190, 90, .05f + .08f * rest), 1f to rgba(240, 190, 90, 0f))); k.fillRect(0f, CY - 150f, MW, 300f)
        // at rest the figure fills softly: crimson triangles of Shakti, gold of Shiva, rose petals
        if (rest > 0f) k.saved {
            k.alpha = rest
            for (i in T.indices) {
                val p = lines[i]
                k.fs(if (T[i][2] > 0f) rgba(240, 190, 90, .07f) else rgba(200, 40, 70, .09f))
                k.beginPath(); k.moveTo(p[0], p[1]); k.lineTo(p[2], p[3]); k.lineTo(p[4], p[5]); k.closePath(); k.fill()
            }
            k.fs(rgba(230, 120, 140, .07f))
            for (i in T.size + 1 until lines.size - 7) {
                if (i == T.size + 9) continue
                val p = lines[i]
                k.beginPath(); k.moveTo(p[0], p[1])
                var j = 2
                while (j < p.size) { k.lineTo(p[j], p[j + 1]); j += 2 }
                k.closePath(); k.fill()
            }
        }
        k.saved {
            k.alpha = fade; k.join = Paint.Join.ROUND; k.cap = Paint.Cap.ROUND
            val path = trace(upTo)
            // a soft gold glow under the line, then the line, then a fine bright core
            k.ss(rgba(255, 190, 80, .10f + .06f * rest)); k.lw = 4.5f + 2f * rest; k.stroke(path)
            k.ss(rgba(255, 190, 80, .18f + .08f * rest)); k.lw = 2.4f; k.stroke(path)
            k.ss(rgba(240, 196, 100, .55f + .2f * rest)); k.lw = 1.1f; k.stroke(path)
            k.ss(rgba(255, 240, 200, .55f)); k.lw = .4f; k.stroke(path)
            // the pen's tip while it draws
            if (drawn > 0f && drawn < 1f) { val p = pointAt(upTo); spark(k, p[0], p[1], 8f, .95f) }
            // at rest a spark travels the lines and the bindu pulses
            if (rest > 0f) for (j in 0 until 3) { val p = pointAt(fmod((c - 22f) * 90f + j * total / 3f, total)); spark(k, p[0], p[1], 6f, .8f * rest) }
            val bp = if (drawn > .002f) (.6f + .4f * sinf(t * 1.6f)) * (if (rest > 0f) 1f else sstep(0f, .01f, drawn)) else 0f
            val by = CY + .05f * U
            k.fs(k.rad(CX, by, 0f, 10f, 0f to rgba(255, 240, 200, bp), .3f to rgba(255, 190, 90, .6f * bp), 1f to rgba(255, 190, 90, 0f))); k.fillRect(CX - 10f, CY - 8f, 20f, 20f)
            k.fs(rgba(255, 236, 190, bp)); k.dot(CX, by, 1.6f)
        }
        // a faint reflection in a polished floor below the card
        k.saved {
            k.beginPath(); k.rect(0f, 536f, MW, 114f); k.clip()
            k.translate(0f, 536f + 397f * .45f); k.scale(1f, -.45f)
            k.alpha = .16f * fade; k.ss(rgba(240, 196, 100, 1f)); k.lw = 1.4f; k.stroke(trace(upTo))
        }
        k.fs(k.lin(0f, 536f, 0f, 650f, 0f to rgba(4, 6, 15, 0f), 1f to rgba(4, 6, 15, .85f))); k.fillRect(0f, 536f, MW, 114f)
        k.fs(rgba(240, 196, 100, .18f)); k.fillRect(20f, 536f, MW - 40f, .6f)
        // gold dust in the dark below the card
        for (i in 0 until 40) {
            val sp = 3f + hash1(i.toFloat()) * 5f
            val run = hash1(i + 20f) * 130f + t * sp
            val cy = floor(run / 130f)
            val y = 650f - (run - cy * 130f)
            val x = hash1(i * 2.7f + cy) * MW + sinf(t * .3f + i) * 5f
            k.fs(rgba(250, 210, 130, sinf((run - cy * 130f) / 130f * PIF) * .5f)); k.fillRect(x, y, 1f, 1f)
        }
    }

    /** Deep indigo with faint stars. */
    private fun back(): Layer = cached("bg", MW, MH, MOCK) { g ->
        val r = Rnd(61)
        g.fs(g.rad(CX, CY + 30f, 10f, 480f, 0f to hex(0x16204a), .5f to hex(0x0b1030), 1f to hex(0x04060f))); g.fillRect(0f, 0f, MW, MH)
        for (i in 0 until 220) { g.fs(rgba(230, 225, 255, r.f() * .45f)); g.fillRect(r.f() * MW, r.f() * MH, .7f, .7f) }
    }
}
