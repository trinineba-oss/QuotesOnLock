package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Drawn themes in the manner of old printing and drawing: one continuous line, a cyanotype, shadow puppets, a woodcut,
 * a copper engraving, an illuminated manuscript and a risograph. See [SketchArt].
 */

/** Smooths a list of points (Catmull–Rom) and resamples it to [n] points evenly spaced along its length. */
internal fun resample(pts: Array<FloatArray>, n: Int): Pair<FloatArray, FloatArray> {
    val dx = ArrayList<Float>()
    val dy = ArrayList<Float>()
    for (i in 0 until pts.size - 1) {
        val p0 = pts[max(0, i - 1)]
        val p1 = pts[i]
        val p2 = pts[i + 1]
        val p3 = pts[min(pts.size - 1, i + 2)]
        for (k in 0 until 20) {
            val u = k / 20f
            val u2 = u * u
            val u3 = u2 * u
            for (j in 0..1) {
                val v = 0.5f * (2 * p1[j] + (-p0[j] + p2[j]) * u + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * u2 + (-p0[j] + 3 * p1[j] - 3 * p2[j] + p3[j]) * u3)
                if (j == 0) dx.add(v) else dy.add(v)
            }
        }
    }
    dx.add(pts.last()[0])
    dy.add(pts.last()[1])
    val len = FloatArray(dx.size)
    for (i in 1 until dx.size) len[i] = len[i - 1] + hypot(dx[i] - dx[i - 1], dy[i] - dy[i - 1])
    val ox = FloatArray(n)
    val oy = FloatArray(n)
    var j = 0
    for (i in 0 until n) {
        val d = len.last() * i / (n - 1)
        while (j < len.size - 2 && len[j + 1] < d) j++
        val span = len[j + 1] - len[j]
        val u = (d - len[j]) / (if (span == 0f) 1f else span)
        ox[i] = lerp(dx[j], dx[j + 1], u)
        oy[i] = lerp(dy[j], dy[j + 1], u)
    }
    return ox to oy
}

private fun pts(vararg v: Int): Array<FloatArray> = Array(v.size / 2) { floatArrayOf(v[it * 2].toFloat(), v[it * 2 + 1].toFloat()) }

// ================= One line =================
/** One unbroken ink line drawing a face, a swallow, then a mountain with a river and the sun, flowing from one to the next. */
internal class OneLineScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = oneLineWake(k, u)

    private val paper by lazy { Sk.pattern(paperTile(3, true)) }
    private val n = 900
    private val shapes = listOf(
        pts(150, 1400, 300, 1360, 390, 1200, 370, 1040, 330, 880, 370, 720, 470, 610, 600, 580, 690, 640, 730, 740, 718, 820, 760, 900, 800, 968, 748, 990, 744, 1024, 770, 1046, 738, 1066, 752, 1100, 730, 1160, 660, 1190, 640, 1280, 720, 1350, 930, 1400),
        pts(150, 1400, 260, 1300, 330, 1150, 250, 980, 140, 860, 330, 900, 470, 990, 560, 930, 700, 760, 900, 640, 780, 840, 620, 1000, 600, 1060, 680, 1120, 800, 1240, 700, 1200, 640, 1150, 720, 1290, 930, 1400),
        pts(150, 1400, 280, 1220, 360, 1120, 430, 1180, 540, 960, 620, 840, 700, 960, 750, 920, 820, 1080, 700, 1130, 600, 1200, 700, 1280, 600, 1330, 520, 1300, 600, 1250, 760, 1180, 800, 760, 720, 620, 790, 520, 890, 560, 900, 680, 820, 740, 800, 760, 860, 1200, 930, 1400),
    ).map { resample(it, n) }
    private val xs = FloatArray(n)
    private val ys = FloatArray(n)
    override val still = 5f
    private val FIT = 0.85f

    override fun draw(k: Sk, t: Float) {
        k.fs(hex(0xf5f0e6)); k.fillRect(0f, 0f, SW, SH)
        k.fs(paper); k.fillRect(0f, 0f, SW, SH)
        k.fs(k.rad(560f, 760f, 100f, 1300f, 0f to rgba(255, 255, 255, .35f), 1f to rgba(120, 100, 70, .12f))); k.fillRect(0f, 0f, SW, SH)
        // 14 s per shape: the pen draws it, it rests, then the line flows into the next shape
        val cyc = t / 14f
        val a = floor(cyc).toInt() % 3
        val b = (a + 1) % 3
        val u = fmod(cyc, 1f)
        val drawn = (n * min(1f, u / 0.3f)).toInt()
        val m = if (u < 0.75f) 0f else ease((u - 0.75f) / 0.25f)
        val show = if (m > 0f) n else drawn
        val (ax, ay) = shapes[a]
        val (bx, by) = shapes[b]
        for (i in 0 until n) {
            // drawn a little smaller and higher, between the clock and the quote card
            xs[i] = 540f + (lerp(ax[i], bx[i], m) - 540f) * FIT + sin(i * 0.05f + t * 0.6f) * 2f
            ys[i] = 440f + (lerp(ay[i], by[i], m) - 520f) * FIT + cos(i * 0.043f + t * 0.5f) * 2f
        }
        k.cap = Paint.Cap.ROUND
        // a broad nib held at an angle: thick on down-strokes, thin across
        for (pass in 0..1) for (i in 1 until show) {
            val th = atan2(ys[i] - ys[i - 1], xs[i] - xs[i - 1])
            val w = 2.5f + 7.5f * abs(sin(th - 0.7f))
            k.ss(if (pass == 1) hex(0x1e1b18) else rgba(40, 30, 20, .08f))
            k.lw = if (pass == 1) w else w + 8f
            k.line(xs[i - 1], ys[i - 1], xs[i], ys[i])
        }
        // the pen's nib travels with the line while it draws
        val e = max(0, show - 1)
        k.fs(hex(0x1e1b18)); k.dot(xs[e], ys[e], 8f)
        if (u < 0.3f) {
            k.ss(rgba(30, 25, 20, .55f)); k.lw = 6f
            k.line(xs[e], ys[e], xs[e] + 120f, ys[e] - 260f)
        }
    }
}

// ================= Cyanotype =================
/** A sun print: ferns, ginkgo leaves and a dandelion left white on Prussian blue, swaying a little; one seed drifts away. */
internal class CyanotypeScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = cyanotypeWake(k, u)

    private val paper by lazy { Sk.pattern(paperTile(17, false, 1.6f)) }
    private val halo = SlowLayer(0.5f)
    override val still = 9f

    private fun blue(): Layer = cached("blue", SW, SH, 0.5f) { b ->
        b.fs(b.lin(0f, 0f, SW, SH, 0f to hex(0x0f3570), .5f to hex(0x1b4f92), 1f to hex(0x0d2c5e))); b.fillRect(0f, 0f, SW, SH)
        // mottled where the light fell unevenly
        val r = Rnd(91)
        b.saved {
            b.scale(2f)
            for (i in 0 until 90) {
                val x = r.f() * 540f
                val y = r.f() * 1170f
                val rr = 40f + r.f() * 160f
                val d = r.f() < 0.5f
                b.fs(b.rad(x, y, 0f, rr, 0f to (if (d) rgba(5, 20, 60, .25f) else rgba(80, 130, 200, .18f)), 1f to rgba(0, 0, 0, 0f)))
                b.fillRect(x - rr, y - rr, 2 * rr, 2 * rr)
            }
        }
        // the sensitised edge: brush strokes of emulsion that stop short of the paper's edge
        val edge = Sk.layer(SW, SH, b.target!!.width / SW) { e ->
            e.fs(hex(0x000000)); e.fillRect(0f, 0f, SW, SH)
            e.op = Op.DST_OUT
            val r2 = Rnd(5)
            e.cap = Paint.Cap.ROUND
            e.ss(hex(0x000000))
            for (i in 0 until 70) {
                val y = 70f + i * 32f + r2.f() * 10f
                val x0 = 50f + r2.f() * 110f
                val x1 = SW - 50f - r2.f() * 110f
                e.lw = 40f + r2.f() * 14f
                e.beginPath(); e.moveTo(x0, y); e.lineTo(x1, y + (r2.f() - 0.5f) * 16f); e.stroke()
            }
        }
        b.op = Op.DST_OUT
        b.draw(edge, 0f, 0f)
        b.op = Op.OVER
        edge.bmp.recycle()
    }

    private fun frond(k: Sk, x: Float, y: Float, len: Float, ang: Float, sway: Float, sc: Float) {
        var px = x
        var py = y
        var a = ang
        val steps = 30
        for (i in 0 until steps) {
            val u = i.toFloat() / steps
            val seg = len / steps
            a += 0.022f + sway * 0.012f
            val nx = px + cos(a) * seg
            val ny = py + sin(a) * seg
            k.lw = 6f * sc * (1f - u * 0.75f)
            k.line(px, py, nx, ny)
            if (i > 2) {
                val pl = 140f * sc * sin(PI.toFloat() * min(1f, u + 0.12f)) * (1f - u * 0.45f)
                for (s in intArrayOf(-1, 1)) {
                    val pa = a + s * (1.15f - u * 0.35f) + sway * 0.03f
                    // each pinna is itself lobed: a row of small round lobes
                    for (q in 0 until 6) {
                        val v = q / 6f
                        k.beginPath()
                        k.ellipse(nx + cos(pa) * pl * v, ny + sin(pa) * pl * v, pl * 0.1f * (1f - v * 0.5f), pl * 0.07f, pa, 0f, 7f)
                        k.fill()
                    }
                    k.lw = 1.5f
                    k.line(nx, ny, nx + cos(pa) * pl, ny + sin(pa) * pl)
                }
            }
            px = nx
            py = ny
        }
    }

    private fun ginkgo(k: Sk, x: Float, y: Float, s: Float, ang: Float) {
        k.saved {
            k.translate(x, y); k.rotate(ang)
            k.lw = 4f
            k.line(0f, 0f, 0f, 140f * s)
            k.beginPath(); k.moveTo(0f, 0f); k.bezTo(-60 * s, -40 * s, -170 * s, -110 * s, -150 * s, -170 * s); k.quadTo(-70 * s, -215 * s, -6 * s, -170 * s); k.lineTo(0f, -150 * s); k.lineTo(6 * s, -170 * s); k.quadTo(70 * s, -215 * s, 150 * s, -170 * s); k.bezTo(170 * s, -110 * s, 60 * s, -40 * s, 0f, 0f); k.fill()
            k.saved {
                k.op = Op.DST_OUT; k.lw = 1.6f
                for (i in -9..9) {
                    val a = -PI.toFloat() / 2f + i * 0.12f
                    k.line(0f, -8 * s, cos(a) * 190 * s, -8 * s + sin(a) * 175 * s)
                }
            }
        }
    }

    private fun dandelion(k: Sk, x: Float, y: Float, s: Float, sway: Float, t: Float) {
        k.lw = 4f
        k.beginPath(); k.moveTo(x, 2290f); k.quadTo(x + sway * 20f, (y + 2290f) / 2f, x, y); k.stroke()
        k.lw = 1.6f
        for (i in 0 until 70) {
            val a = i * 2.39996f
            val r = 120f * s
            val ex = x + cos(a) * r
            val ey = y + sin(a) * r * 0.95f
            k.line(x, y, ex, ey)
            for (q in 0 until 5) {
                val qa = a + (q - 2) * 0.25f
                k.line(ex, ey, ex + cos(qa) * 18f * s, ey + sin(qa) * 18f * s)
            }
        }
        k.dot(x, y, 14f * s)
        // one seed lets go and drifts up and away
        val p = fmod(t / 16f, 1f)
        val sx = x + p * 520f + sin(p * 9f) * 40f
        val sy = y - 60f - p * 900f
        val oa = k.alpha
        k.alpha = oa * sin(PI.toFloat() * p)
        k.line(sx, sy + 40f, sx, sy)
        for (q in 0 until 7) {
            val qa = -PI.toFloat() / 2f + (q - 3) * 0.3f
            k.line(sx, sy, sx + cos(qa) * 22f, sy + sin(qa) * 22f)
        }
        k.alpha = oa
    }

    /** The plants, in white, as they lay on the paper. */
    private fun plants(k: Sk, t: Float) {
        k.fs(hex(0xffffff)); k.ss(hex(0xffffff)); k.cap = Paint.Cap.ROUND
        val sw = sin(t * 0.45f)
        val sw2 = sin(t * 0.38f + 1f)
        frond(k, 140f, 2280f, 1400f, -1.4f, sw, 1.0f); frond(k, 960f, 2300f, 1100f, -1.9f, sw2, 0.8f)
        ginkgo(k, 820f, 470f, 1.1f, 0.5f + sw2 * 0.03f); ginkgo(k, 260f, 640f, 0.75f, -0.6f + sw * 0.03f); ginkgo(k, 640f, 300f, 0.55f, 0.2f)
        dandelion(k, 560f, 800f, 1.0f, sw, t)
        for (i in 0 until 9) {
            val x = 300f + i * 60f
            val s = sin(t * 0.7f + i) * 10f
            k.lw = 5f - (i % 3)
            k.beginPath(); k.moveTo(x, 2280f); k.quadTo(x + s, 2040f, x + s * 2 + (i - 4) * 14f, 1840f - (i % 4) * 50f); k.stroke()
        }
    }

    override fun draw(k: Sk, t: Float) {
        k.fs(hex(0xeeeadf)); k.fillRect(0f, 0f, SW, SH)
        k.draw(blue(), 0f, 0f)
        // a halo where light crept under the plants' edges (repainted now and then: it moves very little)
        val h = halo.get(t) {
            val l = Sk.layer(SW, SH, min(1f, px) * 0.25f) { q -> q.blurred(12f * PREVIEW_BLUR) { plants(q, t) } }
            l
        }
        k.saved { k.alpha = 0.3f; k.draw(h, 0f, 0f, SW, SH) }
        k.saveLayer(0.93f)
        plants(k, t)
        k.restore()
        k.fs(paper); k.fillRect(0f, 0f, SW, SH)
    }
}

// ================= Shadow puppets =================
/** A crane puppet of dyed hide with carved lace, under a willow and a paper moon, lit by an oil lamp behind the screen. */
internal class PuppetScene : SketchScene() {
    private val cloth by lazy { Sk.pattern(paperTile(29, true, 1.4f)) }
    private val shadow = SlowLayer(0.3f)
    private val ink = rgba(30, 14, 6, .95f)
    override val still = 9f

    private fun laceRow(k: Sk, x0: Float, y0: Float, x1: Float, y1: Float, n: Int, r: Float) = k.saved {
        k.op = Op.DST_OUT
        for (i in 0 until n) {
            val u = (i + 0.5f) / n
            val x = lerp(x0, x1, u)
            val y = lerp(y0, y1, u)
            k.beginPath(); k.moveTo(x, y - r); k.lineTo(x + r * 0.6f, y); k.lineTo(x, y + r); k.lineTo(x - r * 0.6f, y); k.closePath(); k.fill()
        }
    }

    private fun rosette(k: Sk, x: Float, y: Float, r: Float) = k.saved {
        k.op = Op.DST_OUT
        for (i in 0 until 8) {
            val a = i * PI.toFloat() / 4f
            k.beginPath(); k.ellipse(x + cos(a) * r * 0.55f, y + sin(a) * r * 0.55f, r * 0.32f, r * 0.13f, a, 0f, 7f); k.fill()
        }
        k.dot(x, y, r * 0.18f)
    }

    private fun pin(k: Sk, x: Float, y: Float) {
        k.fs(hex(0xc89a4a)); k.beginPath(); k.arc(x, y, 9f, 0f, 7f); k.fill()
        k.ss(rgba(30, 15, 8, .9f)); k.lw = 2f; k.stroke()
    }

    private fun figure(k: Sk, t: Float) {
        // willow: hanging fronds of translucent leaves
        for (i in 0 until 10) {
            val x0 = 70f + i * 104f
            val len = 520f + (i % 3) * 170f
            val sw = sin(t * 0.55f + i * 0.7f) * 34f
            k.ss(ink); k.lw = 4f
            k.beginPath(); k.moveTo(x0, 0f); k.quadTo(x0 + sw * 0.5f, len * 0.5f, x0 + sw, len); k.stroke()
            for (j in 1 until 14) {
                val u = j / 14f
                val x = x0 + sw * u * u
                val y = len * u
                for (s in intArrayOf(-1, 1)) {
                    k.fs(rgba(80, 140, 60, .6f)); k.beginPath(); k.ellipse(x + s * 20f, y + 4f, 24f, 7f, s * 0.95f, 0f, 7f); k.fill()
                    k.ss(ink); k.lw = 2f; k.stroke()
                }
            }
        }
        // a paper moon hanging on a thread
        k.ss(ink); k.lw = 2f; k.line(860f, 0f, 860f, 300f)
        k.fs(rgba(250, 235, 170, .85f)); k.beginPath(); k.arc(860f, 380f, 85f, 0f, 7f); k.fill(); k.lw = 5f; k.stroke(); rosette(k, 860f, 380f, 50f)
        // the crane: dyed hide body with carved lace, a jointed neck, split pins
        val bob = sin(t * 0.7f) * 0.14f
        // a new quote: the crane spreads its wing and beats it, once big and once small
        val flap = 0.75f * wakeBell(waking, 0.1f, 1.15f) + 0.4f * wakeBell(waking, 1.05f, 1.9f) + 0.15f * wakeBell(waking, 1.8f, 2.5f)
        k.saved {
            // raised above the quote card, standing on long legs in the water
            k.translate(540f, 1000f)
            k.fs(rgba(175, 45, 32, .8f)); k.beginPath(); k.moveTo(-200f, 10f); k.bezTo(-150f, -110f, 120f, -120f, 190f, -30f); k.bezTo(170f, 60f, -60f, 110f, -200f, 10f); k.fill(); k.ss(ink); k.lw = 7f; k.stroke()
            laceRow(k, -150f, -10f, 140f, -50f, 11, 14f); laceRow(k, -120f, 30f, 120f, -5f, 9, 11f); rosette(k, 40f, -50f, 36f)
            // the wing, dyed green, raised a little in time with the head
            k.saved {
                k.translate(-40f, -50f); k.rotate(-0.2f - bob * 0.6f + flap); k.fs(rgba(40, 105, 70, .82f))
                k.beginPath(); k.moveTo(0f, 0f); k.bezTo(-120f, -120f, -300f, -120f, -380f, -20f); k.lineTo(-330f, -10f); k.lineTo(-360f, 20f); k.lineTo(-300f, 20f); k.lineTo(-320f, 50f); k.bezTo(-200f, 60f, -80f, 40f, 0f, 0f); k.fill(); k.ss(ink); k.lw = 6f; k.stroke()
                for (q in 0 until 6) k.saved {
                    k.op = Op.DST_OUT; k.lw = 6f
                    k.beginPath(); k.moveTo(-40f - q * 50f, 0f); k.quadTo(-60f - q * 50f, -40f, -40f - q * 56f, -70f + q * 8f); k.stroke()
                }
            }
            pin(k, -40f, -50f)
            // jointed neck in three pieces
            k.saved {
                k.translate(170f, -50f); k.rotate(-0.35f + bob); pin(k, 0f, 0f)
                k.fs(rgba(240, 225, 200, .85f)); k.beginPath(); k.moveTo(-14f, 0f); k.lineTo(14f, 0f); k.lineTo(20f, -150f); k.lineTo(-4f, -150f); k.closePath(); k.fill(); k.lw = 5f; k.ss(ink); k.stroke()
                k.translate(8f, -150f); k.rotate(0.3f - bob * 1.4f); pin(k, 0f, 0f)
                k.fs(rgba(240, 225, 200, .85f)); k.ss(ink); k.lw = 5f
                k.beginPath(); k.moveTo(-12f, 0f); k.lineTo(12f, 0f); k.lineTo(8f, -150f); k.lineTo(-12f, -150f); k.closePath(); k.fill(); k.stroke()
                k.translate(-2f, -160f); k.fs(ink); k.beginPath(); k.ellipse(0f, 0f, 32f, 24f, 0f, 0f, 7f); k.fill()
                k.fs(rgba(210, 40, 30, .95f)); k.dot(0f, -12f, 11f)
                k.fs(rgba(250, 240, 200, 1f)); k.dot(10f, -2f, 5f)
                k.fs(ink); k.beginPath(); k.moveTo(26f, -6f); k.lineTo(140f, 6f); k.lineTo(26f, 8f); k.closePath(); k.fill()
            }
            // legs as thin rods, one tucked
            k.ss(ink); k.lw = 7f; k.beginPath(); k.moveTo(0f, 60f); k.lineTo(10f, 880f); k.lineTo(60f, 890f); k.stroke()
            k.beginPath(); k.moveTo(-30f, 60f); k.lineTo(-80f, 200f); k.lineTo(-10f, 240f); k.stroke(); pin(k, 0f, 60f)
            // control rods out of the frame
            k.ss(rgba(30, 14, 6, .45f)); k.lw = 4f; k.beginPath(); k.moveTo(0f, 0f); k.lineTo(-60f, 1400f); k.moveTo(170f, -50f); k.lineTo(240f, 1400f); k.stroke()
        }
        // lotus flowers and pads on the water, reeds, ripples
        for ((x, y, s) in listOf(Triple(230f, 1930f, 1f), Triple(820f, 1960f, 0.8f), Triple(660f, 2010f, 0.6f))) {
            k.fs(rgba(60, 110, 60, .7f)); k.beginPath(); k.ellipse(x, y + 30 * s, 110 * s, 24 * s, 0f, 0.3f, PI.toFloat() * 2 - 0.3f); k.lineTo(x, y + 30 * s); k.fill(); k.ss(ink); k.lw = 4f; k.stroke()
            for (p in -2..2) {
                k.fs(rgba(235, 120, 150, .75f)); k.beginPath(); k.moveTo(x, y)
                k.quadTo(x + p * 30 * s - 30 * s, y - 60 * s, x + p * 26 * s, y - 100 * s + abs(p) * 20 * s)
                k.quadTo(x + p * 30 * s + 30 * s, y - 60 * s, x, y); k.fill(); k.lw = 3f; k.stroke()
            }
        }
        k.ss(ink); k.lw = 6f
        for (i in 0 until 8) {
            val x = 60f + i * 36f
            val h = 300f + (i % 3) * 110f
            val s = sin(t * 0.8f + i) * 14f
            k.beginPath(); k.moveTo(x, 1990f); k.quadTo(x + s, 1990f - h / 2, x + s * 2, 1990f - h); k.stroke()
        }
        k.ss(rgba(30, 40, 60, .45f)); k.lw = 4f
        for (i in 0 until 5) {
            val y = 1890f + i * 26f
            val x = 360f + sin(t + i) * 24f
            k.beginPath(); k.moveTo(x, y); k.quadTo(x + 180f, y - 14f, x + 360f, y); k.stroke()
        }
    }

    override fun draw(k: Sk, t: Float) {
        val fl = 0.9f + 0.06f * sin(t * 5.1f) + 0.04f * sin(t * 11.7f) + 0.03f * sin(t * 2.3f)
        val hx = 540f + sin(t * 3.3f) * 14f
        k.fs(k.rad(hx, 1150f, 40f, 1500f, 0f to rgbf(255 * fl, 220 * fl, 160 * fl), .45f to hex(0xdf9346), 1f to hex(0x4a2410))); k.fillRect(0f, 0f, SW, SH)
        k.fs(cloth); k.fillRect(0f, 0f, SW, SH)
        // two oil lamps behind the screen give every puppet a faint double shadow
        val sh = shadow.get(t) {
            val l = Sk.layer(SW, SH, min(1f, px) * 0.25f) { q -> q.blurred(10f * PREVIEW_BLUR) { figure(q, t) } }
            l
        }
        k.saved {
            k.alpha = 0.22f
            k.draw(sh, -22f + sin(t * 4f) * 3f, 6f, SW, SH)
            k.draw(sh, 22f, 6f, SW, SH)
        }
        k.saveLayer()
        figure(k, t)
        k.restore()
        k.ss(hex(0x2a140a)); k.lw = 80f; k.strokeRect(0f, 0f, SW, SH)
        k.ss(rgba(255, 200, 120, .25f)); k.lw = 3f; k.strokeRect(42f, 42f, SW - 84f, SH - 84f)
        k.fs(rgba(200, 150, 80, .5f))
        for ((x, y) in listOf(40f to 40f, SW - 40f to 40f, 40f to SH - 40f, SW - 40f to SH - 40f)) k.dot(x, y, 12f)
    }
}

// ================= Woodcut =================
/** A lighthouse on a rock, cut in black and white wood, its one colour the turning beam. */
internal class WoodcutScene : SketchScene() {
    private val paperCol = hex(0xecdfc4)
    private val inkCol = hex(0x14100d)
    private val grain by lazy {
        val bmp = android.graphics.Bitmap.createBitmap(512, 1024, android.graphics.Bitmap.Config.ARGB_8888)
        val c = Sk(android.graphics.Canvas(bmp), bmp)
        val r = Rnd(8)
        for (i in 0 until 70) {
            c.ss(rgba(80, 60, 40, 0.05f + r.f() * 0.07f)); c.lw = 1f + r.f() * 2f
            c.beginPath()
            var x = r.f() * 512f
            c.moveTo(x, 0f)
            var y = 0
            while (y <= 1024) {
                x += sin(y * 0.01f + i) * 3f
                c.lineTo(x, y.toFloat())
                y += 32
            }
            c.stroke()
        }
        Sk.pattern(bmp)
    }
    private val clouds = arrayOf(floatArrayOf(200f, 420f, 380f), floatArrayOf(780f, 330f, 300f), floatArrayOf(560f, 620f, 420f), floatArrayOf(130f, 760f, 260f))
    override val still = 9f

    /** How far the island, the lighthouse and the sea are raised above where the sketch had them. */
    private val RAISE = 450f

    /** A gouge: a narrow lens from ([x0], [y0]) to ([x1], [y1]), [w] wide at its middle. */
    private fun cut(k: Sk, x0: Float, y0: Float, x1: Float, y1: Float, w: Float) {
        val dx = x1 - x0
        val dy = y1 - y0
        val l = hypot(dx, dy).let { if (it == 0f) 1f else it }
        val nx = -dy / l
        val ny = dx / l
        k.beginPath(); k.moveTo(x0, y0)
        k.quadTo((x0 + x1) / 2 + nx * w, (y0 + y1) / 2 + ny * w, x1, y1)
        k.quadTo((x0 + x1) / 2 - nx * w, (y0 + y1) / 2 - ny * w, x0, y0); k.fill()
    }

    /** The still sky: horizontal gouges, closer together low down where the sky is lighter. */
    private fun sky(): Layer = cached("sky", SW, 1520f) { c ->
        c.fs(inkCol); c.fillRect(0f, 0f, SW, 1520f)
        c.fs(paperCol)
        var y = 80f
        while (y < 1500f) {
            val gap = 34f - 22f * (y / 1500f)
            val w = 1.2f + 3.6f * (y / 1500f)
            var x = 60f
            while (x < SW - 60f) {
                val l = 60f + ((x * 13 + y * 7) % 140f)
                cut(c, x, y, min(SW - 60f, x + l), y + 1f, w)
                x += l + 14f
            }
            y += gap
        }
        // the moon, carved round with rings
        c.fs(paperCol); c.dot(860f, 220f, 60f)
        c.fs(inkCol); for (q in 0 until 4) cut(c, 810f, 190f + q * 20f, 900f, 192f + q * 20f, 2f)
    }

    override fun draw(k: Sk, t: Float) {
        k.fs(inkCol); k.fillRect(0f, 0f, SW, SH)
        // the sky's top part only: the horizon sits higher, so the lighthouse stands clear of the quote card
        k.drawPart(sky(), 0f, 0f, SW, 1520f - RAISE, 0f, 0f, SW, 1520f - RAISE)
        // clouds: bands cut away cleanly, with a dark rim
        for ((cx, cy, wd) in clouds.map { Triple(it[0], it[1], it[2]) }) {
            val x = cx + sin(t * 0.03f + cx) * 40f
            k.fs(paperCol); for (q in 0 until 5) cut(k, x - wd * 0.5f + q * 12f, cy + q * 12f - 20f, x + wd * 0.5f - q * 20f, cy + q * 12f - 20f, 8f - q)
            k.fs(inkCol); for (q in 0 until 4) cut(k, x - wd * 0.4f + q * wd * 0.2f, cy + 10f, x - wd * 0.3f + q * wd * 0.2f, cy + 30f, 3f)
        }
        k.save(); k.translate(0f, -RAISE)
        val lx = 700f
        val ly = 990f
        // a new quote: the beam swings once round, fast, across the viewer
        val a = t * 0.35f + 2f * PIF * wakeRamp(waking, 0.05f, 2.5f)
        val bx = cos(a)
        val by = sin(a) * 0.32f
        // the beam: the one colour, a soft cone
        k.saved {
            k.op = Op.MULTIPLY
            k.fs(k.lin(lx, ly, lx + bx * 1300f, ly + by * 1300f, 0f to rgba(240, 160, 40, .95f), 1f to rgba(240, 160, 40, 0f)))
            k.beginPath(); k.moveTo(lx, ly); k.lineTo(lx + bx * 1400f - by * 300f, ly + by * 1400f + abs(bx) * 110f); k.lineTo(lx + bx * 1400f + by * 300f, ly + by * 1400f - abs(bx) * 110f); k.closePath(); k.fill()
        }
        k.saved {
            k.op = Op.LIGHTER
            k.fs(k.rad(lx, ly, 0f, 160f, 0f to rgba(255, 200, 90, .9f), 1f to rgba(255, 200, 90, 0f))); k.fillRect(lx - 160f, ly - 160f, 320f, 320f)
        }
        // the island: a rock carved with diagonal cuts, a keeper's house and the tower
        k.fs(inkCol); k.beginPath(); k.moveTo(380f, 1640f); k.quadTo(470f, 1500f, 600f, 1520f); k.lineTo(640f, 1480f); k.quadTo(820f, 1470f, 900f, 1560f); k.quadTo(960f, 1600f, 1000f, 1660f); k.closePath(); k.fill()
        k.fs(paperCol); for (i in 0 until 30) { val x = 440f + i * 18f; val y = 1560f + (i % 5) * 14f; cut(k, x, y, x + 24f, y - 30f, 2.5f) }
        k.fs(inkCol); k.fillRect(780f, 1420f, 140f, 90f); k.beginPath(); k.moveTo(770f, 1420f); k.lineTo(850f, 1360f); k.lineTo(930f, 1420f); k.fill()
        k.fs(rgba(240, 170, 60, 1f)); k.fillRect(805f, 1445f, 24f, 30f)
        k.fs(paperCol); for (q in 0 until 5) cut(k, 790f, 1380f + q * 8f + 40f, 900f, 1382f + q * 8f + 40f, 1.2f)
        k.fs(paperCol); k.beginPath(); k.moveTo(645f, 1500f); k.lineTo(668f, 1030f); k.lineTo(732f, 1030f); k.lineTo(755f, 1500f); k.closePath(); k.fill()
        k.fs(inkCol); for (y in floatArrayOf(1110f, 1260f, 1410f)) { k.beginPath(); k.moveTo(600f, y); k.lineTo(800f, y); k.lineTo(800f, y + 66f); k.lineTo(600f, y + 66f); k.fill() }
        k.saved {
            k.beginPath(); k.moveTo(700f, 1030f); k.lineTo(732f, 1030f); k.lineTo(755f, 1500f); k.lineTo(700f, 1500f); k.clip()
            var y = 1036f
            while (y < 1500f) { k.fillRect(700f, y, 80f, 5f); y += 12f }
        }
        k.fs(rgba(255, 200, 80, 1f)); k.fillRect(674f, 958f, 52f, 56f)
        k.fs(inkCol); for (x in floatArrayOf(690f, 708f)) k.fillRect(x, 958f, 4f, 56f)
        k.fillRect(658f, 940f, 84f, 16f); k.beginPath(); k.moveTo(658f, 940f); k.lineTo(700f, 892f); k.lineTo(742f, 940f); k.fill(); k.fillRect(658f, 1014f, 84f, 16f)
        k.fs(paperCol); for (q in 0 until 9) cut(k, 660f + q * 9f, 1022f, 664f + q * 9f, 1022f, 2f)
        // the sea: rolling crests, each a curved gouge with a dark hollow below
        k.fs(paperCol)
        for (row in 0 until 31) {
            val y = 1640f + row * 25f + row * row * 0.5f
            val kk = row / 31f
            val sp = 70f + kk * 110f
            var x = -sp + fmod(t * (10f + kk * 24f) + row * 37f, sp)
            while (x < SW + sp) {
                val yy = y + sin(x * 0.01f + t * 0.9f + row) * (3f + kk * 8f)
                cut(k, x, yy, x + sp * 0.75f, yy - 8f - kk * 14f, 2f + kk * 6f)
                x += sp
            }
        }
        // foam where the sea meets the rock
        for (i in 0 until 26) k.dot(400f + i * 23f, 1650f + sin(t * 2f + i) * 6f, 4f + (i % 3) * 2f)
        // the beam on the water
        k.saved {
            k.op = Op.MULTIPLY; k.fs(rgba(240, 160, 40, 0.6f + 0.3f * max(0f, bx)))
            for (i in 0 until 18) { val y = 1700f + i * 30f; val x = lx + bx * (220f + i * 44f) + sin(t * 3f + i) * 12f; cut(k, x - 50f, y, x + 50f, y, 4f) }
        }
        k.restore()
        // the print: wood grain in the black, a ragged paper margin
        k.saved { k.op = Op.SCREEN; k.alpha = 0.6f; k.fs(grain); k.fillRect(0f, 0f, SW, SH) }
        k.ss(paperCol); k.lw = 70f; k.strokeRect(0f, 0f, SW, SH)
    }
}

// ================= Copper engraving =================
/** A moonlit sea in swelling engraved lines: a ship, a far lighthouse, clouds drifting, glitter on the water. */
internal class EngravingScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = engravingWake(k, u)

    private val craters: Array<FloatArray>
    init {
        val r = Rnd(83)
        craters = Array(70) { val a = r.f() * 6.28f; val rr = sqrt(r.f()) * 110f; floatArrayOf(700f + cos(a) * rr, 560f + sin(a) * rr, r.f()) }
    }
    private val top = FloatArray(220)
    private val bot = FloatArray(220)
    override val still = 9f

    // the horizon and the ship sit high, above where the quote card goes, with open sea below
    private val H = 1060f

    private fun tone(x: Float, y: Float, t: Float, sx: Float, sy: Float): Float {
        val moon = hypot(x - 700f, y - 560f)
        if (moon < 125f) return 0.02f
        val halo = max(0f, 1f - max(0f, moon - 125f) / 420f)
        var v = 0.66f - 0.4f * halo - 0.14f * (y / 1300f)
        if (y < H - 160f) {
            for (c in 0 until 3) {
                val cy = CY[c]
                val sp = SP[c]
                val ph = PH[c]
                val cl = sin(x * sp + t * 0.04f + ph) * 60f + sin(x * sp * 2.7f - t * 0.03f + ph) * 25f
                val d = y - (cy + cl)
                if (d > -60f && d < 40f) v -= 0.18f * (1f - abs(d + 10f) / 50f)
            }
        }
        if (y > H) {
            v = 0.5f + 0.35f * ((y - H) / 1300f)
            val half = 30f + (y - H) * 0.22f
            if (abs(x - 700f) < half && y < 2000f) v -= 0.5f * (1f - abs(x - 700f) / half) * (0.5f + 0.5f * sin(y * 0.21f + x * 0.05f + t * 2f))
        }
        // a lighthouse far off on the right, a ship on the left
        if (x > 934f && x < 956f && y > H - 145f && y < H + 2f) return 0.95f
        if (y > H - 26f && y < H + 2f && x > 890f && x < 1010f) return 0.92f
        if (y < sy && y > sy - 280f && abs(x - sx) < (sy - y) * 0.4f && x > sx - 4f) return 0.9f
        if (y < sy - 30f && y > sy - 225f && x < sx - 6f && x > sx - (sy - y) * 0.36f - 6f) return 0.88f
        if (y >= sy - 8f && y < sy + 34f && abs(x - sx) < 132f - (y - sy) * 1.3f) return 0.97f
        return v.coerceIn(0f, 1f)
    }

    override fun draw(k: Sk, t: Float) {
        val sx = 330f + sin(t * 0.04f) * 40f
        val sy = H - 8f + sin(t * 0.8f) * 5f
        k.fs(hex(0xf2e9d5)); k.fillRect(0f, 0f, SW, SH)
        // plate tone: a faint film of ink left on the wiped plate
        k.fs(k.rad(540f, 1100f, 300f, 1500f, 0f to rgba(120, 90, 60, 0f), 1f to rgba(120, 90, 60, .12f))); k.fillRect(60f, 60f, SW - 120f, SH - 120f)
        k.fs(hex(0x21180f))
        // the main lines: horizontal, swelling with shade, tapering where they fade
        var y = 74f
        while (y < SH - 74f) {
            var n = 0
            var x = 74f
            while (x <= SW - 74f) {
                val w = max(0f, tone(x, y, t, sx, sy) - 0.05f) * 3.2f
                val wave = if (y > H) sin(x * 0.02f + y * 0.3f + t * 0.7f) * 2f else 0f
                top[n] = y - w + wave
                bot[n] = y + w + wave
                n++
                x += 5f
            }
            k.beginPath()
            for (i in 0 until n) k.lineTo(74f + i * 5f, top[i])
            for (i in n - 1 downTo 0) k.lineTo(74f + i * 5f, bot[i])
            k.closePath(); k.fill()
            y += 7f
        }
        // cross-hatching in the deepest shade, at 60 degrees
        k.ss(rgba(33, 24, 15, .7f)); k.lw = 1.3f
        var kk = -2400f
        while (kk < 1400f) {
            k.beginPath()
            var on = false
            var s = 0f
            while (s < 2800f) {
                val x = 74f + s * 0.5f
                val yy = kk + s * 0.866f
                if (x > SW - 74f || yy < 74f || yy > SH - 74f) { on = false; s += 12f; continue }
                if (tone(x, yy, t, sx, sy) > 0.72f) { if (!on) k.moveTo(x, yy) else k.lineTo(x, yy); on = true } else on = false
                s += 12f
            }
            k.stroke()
            kk += 11f
        }
        // stipple for the moon's seas
        k.fs(rgba(33, 24, 15, .55f)); for (c in craters) k.dot(c[0], c[1], 1.2f + c[2] * 2.2f)
        // rigging, and the lighthouse's beam as a few fine lines
        k.ss(hex(0x21180f)); k.lw = 1.5f
        k.beginPath(); k.moveTo(sx, sy - 280f); k.lineTo(sx + 132f, sy); k.moveTo(sx, sy - 280f); k.lineTo(sx - 124f, sy); k.moveTo(sx, sy - 296f); k.lineTo(sx, sy - 280f); k.stroke()
        val ba = sin(t * 0.5f) * 0.4f
        k.ss(rgba(33, 24, 15, .4f))
        for (q in -3..3) k.line(945f, H - 140f, 945f - 600f * cos(ba + q * 0.01f), H - 140f + 600f * sin(ba + q * 0.01f) * 0.2f)
        // birds
        k.lw = 2.5f
        for (i in 0 until 3) {
            val x = fmod(t * 16f + i * 60f, 1200f) - 60f
            val by = 300f + i * 26f
            val f = sin(t * 4f + i) * 6f
            k.beginPath(); k.moveTo(x - 16f, by - f); k.quadTo(x - 6f, by - 4f, x, by); k.quadTo(x + 6f, by - 4f, x + 16f, by - f); k.stroke()
        }
        // the plate mark, a ruled border and an empty cartouche for the title
        k.ss(hex(0x21180f)); k.lw = 3f; k.strokeRect(60f, 60f, SW - 120f, SH - 120f); k.lw = 1f; k.strokeRect(48f, 48f, SW - 96f, SH - 96f)
        k.fs(hex(0xf2e9d5)); k.beginPath(); k.ellipse(540f, 1880f, 200f, 50f, 0f, 0f, 7f); k.fill(); k.lw = 2f; k.stroke()
        k.beginPath(); k.ellipse(540f, 1880f, 186f, 40f, 0f, 0f, 7f); k.stroke()
        k.fs(rgba(33, 24, 15, .6f)); k.fillRect(440f, 1876f, 200f, 6f)
    }

    private companion object {
        val CY = floatArrayOf(740f, 840f, 380f)
        val SP = floatArrayOf(0.004f, 0.006f, 0.005f)
        val PH = floatArrayOf(0f, 2f, 4f)
    }
}
