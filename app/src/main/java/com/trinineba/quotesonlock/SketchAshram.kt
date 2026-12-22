package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.pow

private const val WALL_LIFT = 70f

/**
 * "Himalayan ashram": dawn over a high snow peak, seen from an ashram roof. Over two minutes the sky goes from
 * night to sunrise and back; the snow takes the first light, spindrift streams off the summit, cloud drifts in the
 * valley, prayer flags ripple in the gusts, brass prayer wheels turn in the wall, butter lamps flicker and a stick
 * of incense smokes. Drawn entirely in code.
 */
internal class AshramScene : SketchScene() {
    override val still = 45f

    private val main = floatArrayOf(-10f, 330f, 30f, 292f, 62f, 268f, 96f, 236f, 128f, 196f, 150f, 172f, 166f, 150f, 182f, 176f, 204f, 200f, 232f, 228f, 262f, 250f, 300f, 262f, 312f, 270f, 312f, 330f)
    private val far = floatArrayOf(-10f, 300f, 20f, 262f, 44f, 246f, 70f, 256f, 96f, 238f, 120f, 250f, 150f, 236f, 176f, 248f, 214f, 230f, 248f, 214f, 274f, 226f, 312f, 236f, 312f, 300f)
    private val near = floatArrayOf(-10f, 360f, 26f, 336f, 60f, 324f, 96f, 334f, 140f, 318f, 180f, 330f, 226f, 312f, 262f, 326f, 312f, 318f, 312f, 540f, -10f, 540f)
    private val crest = floatArrayOf(30f, 292f, 62f, 268f, 96f, 236f, 128f, 196f, 150f, 172f, 166f, 150f, 182f, 176f, 204f, 200f)
    private val FC = arrayOf(C3(50, 110, 200), C3(245, 245, 240), C3(205, 55, 50), C3(50, 160, 90), C3(240, 200, 60))

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        // sunrise comes and goes slowly, a minute each way
        val kk = .5f - .5f * cosf(t / 60f * PIF)
        k.fs(k.lin(0f, 0f, 0f, 420f,
            0f to C3(10, 14, 40).mix(C3(40, 70, 130), kk).solid, .45f to C3(40, 44, 86).mix(C3(150, 150, 200), kk).solid,
            .75f to C3(110, 80, 120).mix(C3(255, 190, 160), kk).solid, 1f to C3(140, 100, 120).mix(C3(255, 225, 180), kk).solid))
        k.fillRect(0f, 0f, MW, 420f)
        k.saved { k.alpha = 1f - kk * .9f; k.draw(stars(), 0f, 0f, MW, 300f) }
        // far range
        k.poly(far); k.fs(C3(70, 74, 110).mix(C3(210, 170, 190), kk).solid); k.fill()
        k.tinted(farLit(), C3(170, 176, 210).mix(C3(255, 205, 200), kk).solid, .75f)
        // the main peak: shade, then the lit snow coloured by the hour
        k.poly(main); k.fs(C3(50, 56, 92).mix(C3(130, 100, 150), kk).solid); k.fill()
        k.tinted(lit(), C3(150, 160, 200).mix(C3(255, 160, 180), sstep(0f, .6f, kk)).mix(C3(255, 220, 170), sstep(.55f, 1f, kk)).solid, .9f)
        // the crest catches the first light
        k.ss(C3(200, 205, 235).mix(C3(255, 236, 210), kk).a(.35f + .4f * kk)); k.lw = .9f
        k.beginPath(); k.moveTo(crest[0], crest[1])
        var i = 2
        while (i < crest.size) { k.lineTo(crest[i], crest[i + 1]); i += 2 }
        k.stroke()
        // spindrift streaming off the summit
        for (j in 0 until 40) {
            val q = fmod(t * .15f + hash1(j.toFloat()), 1f)
            val x = 166f + q * 70f + sinf(q * 6f + j) * 3f
            val y = 150f + q * 12f + (hash1(j + 7f) - .5f) * 8f * q
            k.fs(rgba(255, 245, 250, (1f - q) * .35f * (.5f + kk * .5f))); k.fillRect(x, y, 1.4f, .8f)
        }
        // cloud in the valley
        val cc = C3(120, 120, 160).mix(C3(255, 230, 230), kk)
        for (j in 0 until 9) {
            val x = fmod(hash1(j.toFloat()) * 400f + t * (2f + hash1(j + 3f) * 2f), 420f) - 60f
            val y = 296f + hash1(j + 9f) * 30f
            val r = 30f + hash1(j + 5f) * 30f
            k.saved {
                k.translate(x, y); k.scale(2.2f, .4f)
                k.fs(k.rad(0f, 0f, 0f, r, 0f to cc.a(.35f), 1f to rgba(255, 230, 230, 0f))); k.fillRect(-r, -r, r * 2f, r * 2f)
            }
        }
        k.fs(k.lin(0f, 312f, 0f, 540f, 0f to C3(34, 36, 62).mix(C3(96, 80, 104), kk).solid, 1f to C3(16, 16, 30).mix(C3(44, 36, 52), kk).solid))
        k.poly(near); k.fill()
        // a small gompa on the ridge, its windows lit
        val gx = 236f
        val gy = 318f
        k.fs(C3(150, 150, 175).mix(C3(250, 232, 220), kk).solid); k.fillRect(gx - 16f, gy - 12f, 32f, 14f)
        k.fs(hex(0x7a2a22)); k.fillRect(gx - 16f, gy - 15f, 32f, 4f)
        k.fs(C3(150, 120, 60).mix(C3(230, 180, 80), kk).solid)
        k.beginPath(); k.moveTo(gx - 19f, gy - 15f); k.lineTo(gx + 19f, gy - 15f); k.lineTo(gx + 12f, gy - 20f); k.lineTo(gx - 12f, gy - 20f); k.closePath(); k.fill()
        k.fillRect(gx - .6f, gy - 26f, 1.2f, 6f)
        for (j in 0 until 4) {
            val f = .6f + .4f * sinf(t * 2f + j * 1.7f)
            k.fs(rgba(255, 200, 110, (.5f + .4f * f) * (1f - kk * .5f))); k.fillRect(gx - 11f + j * 7f, gy - 7f, 2.4f, 3f)
        }
        // pines on the near ridge
        k.fs(C3(14, 16, 30).mix(C3(40, 36, 50), kk).solid)
        for (j in 0 until 26) {
            val x = hash1(j * 2.1f) * MW
            val y = 326f + hash1(j * 3.3f) * 18f
            val h = 8f + hash1(j * 5.7f) * 10f
            k.beginPath(); k.moveTo(x, y - h); k.lineTo(x + h * .32f, y); k.lineTo(x - h * .32f, y); k.closePath(); k.fill()
        }
        // birds gliding across
        k.ss(rgba(30, 24, 34, .8f)); k.lw = .9f
        for (j in 0 until 3) {
            val q = fmod(t / 40f + j * .13f, 1f)
            val x = -20f + q * 340f
            val y = 250f + j * 12f + sinf(t * .5f + j) * 5f
            val f = sinf(t * 6f + j * 2f) * 1.5f
            k.beginPath(); k.moveTo(x - 4f, y - f); k.quadTo(x - 2f, y - 1.5f, x, y); k.quadTo(x + 2f, y - 1.5f, x + 4f, y - f); k.stroke()
        }
        // when the sun is nearly up, beams break over the ridge
        if (kk > .55f) k.saved {
            val kb = sstep(.55f, .9f, kk)
            k.op = Op.LIGHTER
            for (j in 0 until 6) {
                val a = PIF * .62f + j * .13f + sinf(t * .04f + j) * .02f
                k.fs(k.rad(300f, 230f, 0f, 300f, 0f to rgba(255, 225, 180, .09f * kb), 1f to rgba(255, 225, 180, 0f)))
                k.beginPath(); k.moveTo(300f, 230f); k.arc(300f, 230f, 300f, a - .03f, a + .03f); k.closePath(); k.fill()
            }
        }
        // a new quote: a strong gust lifts the flags and the prayer wheels are set spinning
        val gust = .6f + .4f * sinf(t * .4f) + .2f * sinf(t * 1.3f) + 1.1f * wakeBell(waking, 0f, 2.6f)
        // poles and flag lines
        k.fs(hex(0x2a1e1a)); k.fillRect(14f, 320f, 2.5f, 100f); k.fillRect(284f, 300f, 2.5f, 120f)
        flags(k, t, 15f, 322f, 285f, 302f, 34f, 20, gust, 0f)
        flags(k, t, 15f, 352f, 285f, 336f, 26f, 18, gust * .9f, 2f)
        // the wall
        k.draw(wall(), 0f, 530f - WALL_LIFT, MW, 210f)
        // brass prayer wheels set into the wall, turning slowly
        for (j in 0 until 4) {
            val x = 34f + j * 77f
            val y = 588f - WALL_LIFT
            val w2 = 22f
            val h2 = 34f
            val sp = t * (.5f + j * .07f) + j + 9f * wakeRamp(waking, 0.1f + j * 0.12f, 2.5f)
            k.fs(rgba(0, 0, 0, .45f)); k.fillRect(x - w2 / 2f - 3f, y - 3f, w2 + 6f, h2 + 6f)
            k.fs(k.lin(x - w2 / 2f, 0f, x + w2 / 2f, 0f, 0f to hex(0x5a3a12), .35f to hex(0xe8c06a), .5f to hex(0xfff0c0), .65f to hex(0xd4a24a), 1f to hex(0x4a2e0e)))
            k.fillRect(x - w2 / 2f, y, w2, h2)
            k.saved {
                k.beginPath(); k.rect(x - w2 / 2f, y, w2, h2); k.clip()
                for (n in -2 until 6) {
                    val ph = fmod(n / 4f + sp * .25f, 1.5f) - .25f
                    val vis = cosf((ph - .5f) * PIF)
                    if (vis <= 0f) continue
                    val xx = x + sinf((ph - .5f) * PIF) * w2 / 2f
                    k.fs(rgba(90, 50, 10, .45f * vis))
                    for (r in 0 until 5) k.fillRect(xx - 1.6f * vis, y + 8f + r * 4f, (2f + (r % 2)) * vis, 1.1f)
                }
            }
            k.fs(hex(0x7a1e18)); k.fillRect(x - w2 / 2f - 1f, y - 2f, w2 + 2f, 3f); k.fillRect(x - w2 / 2f - 1f, y + h2 - 1f, w2 + 2f, 3f)
        }
        // a stick of incense on the ledge, its smoke curling up
        val ix = 124f
        val iy = 544f - WALL_LIFT
        k.ss(hex(0x5a2a1a)); k.lw = .8f; k.line(ix - 3f, iy, ix + 2f, iy - 14f)
        k.fs(rgba(255, 120, 60, .7f + .3f * sinf(t * 3f))); k.dot(ix + 2f, iy - 14f, .9f)
        k.saved {
            k.lw = 1.1f; k.cap = Paint.Cap.ROUND
            fun sx(q: Float) = ix + 2f + sinf(q * 7f - t * 1.4f) * q * 9f + sinf(q * 3f + t * .5f) * q * 6f
            fun sy(q: Float) = iy - 14f - q * 44f
            for (j in 0 until 22) {
                val q0 = j / 22f
                val q1 = (j + 1) / 22f
                k.ss(rgba(225, 215, 215, .35f * (1f - q0))); k.line(sx(q0), sy(q0), sx(q1), sy(q1))
            }
        }
        // butter lamps along the ledge
        for (j in 0 until 5) {
            val x = 46f + j * 52f
            val y = 546f - WALL_LIFT
            val f = .8f + .12f * sinf(t * 7.1f + j * 1.7f) + .08f * sinf(t * 13.3f + j * 2.9f)
            k.fs(k.rad(x, y - 6f, 0f, 34f * f, 0f to rgba(255, 190, 90, .32f * f), 1f to rgba(255, 170, 70, 0f))); k.fillRect(x - 40f, y - 46f, 80f, 70f)
            k.fs(k.lin(x - 7f, 0f, x + 7f, 0f, 0f to hex(0x7a5420), .4f to hex(0xf0c66a), 1f to hex(0x6a4416)))
            k.poly(floatArrayOf(x - 7f, y - 3f, x + 7f, y - 3f, x + 4f, y + 3f, x + 1.5f, y + 3f, x + 2.5f, y + 8f, x - 2.5f, y + 8f, x - 1.5f, y + 3f, x - 4f, y + 3f)); k.fill()
            k.fs(hex(0xf6e3b0)); k.beginPath(); k.ellipse(x, y - 3f, 7f, 1.4f, 0f, 0f, TAU); k.fill()
            val sw = sinf(t * 2.3f + j) * .8f * f
            val fh = 7f * f
            k.fs(k.rad(x, y - 5.5f, 0f, fh, 0f to hex(0xfffbe8), .5f to hex(0xffcf66), 1f to rgba(255, 130, 40, 0f)))
            k.beginPath(); k.moveTo(x - 2f, y - 3.5f); k.quadTo(x - 2.6f, y - 7f, x + sw, y - 4f - fh); k.quadTo(x + 2.6f, y - 7f, x + 2f, y - 3.5f); k.closePath(); k.fill()
        }
    }

    private fun flags(k: Sk, t: Float, x0: Float, y0: Float, x1: Float, y1: Float, sag: Float, n: Int, gust: Float, seed: Float) {
        fun ax(u: Float) = lerp(x0, x1, u)
        fun ay(u: Float) = lerp(y0, y1, u) + sinf(u * PIF) * sag
        k.ss(rgba(40, 30, 30, .7f)); k.lw = .6f
        k.beginPath(); k.moveTo(ax(0f), ay(0f))
        for (i in 1..30) k.lineTo(ax(i / 30f), ay(i / 30f))
        k.stroke()
        for (i in 0 until n) {
            val u = (i + .5f) / n
            val x = ax(u)
            val y = ay(u)
            val fw = (ax(u + .6f / n) - x) * 1.25f
            val fh = 12f
            val wv = sinf(t * 3.1f + i * .7f + seed) * gust
            val wv2 = sinf(t * 4.3f + i * 1.3f + seed) * gust * .6f
            val shade = .78f + .22f * sinf(t * 3.1f + i * .7f + seed + 1f)
            k.fs(FC[i % 5].times(shade).a(.92f))
            k.beginPath(); k.moveTo(x - fw / 2f, y); k.lineTo(x + fw / 2f, y)
            k.quadTo(x + fw / 2f + wv * 3f, y + fh * .5f, x + fw / 2f + wv * 6f, y + fh - abs(wv) * 2f)
            k.quadTo(x + wv2 * 3f, y + fh + wv2, x - fw / 2f + wv * 6f, y + fh - abs(wv) * 2f)
            k.quadTo(x - fw / 2f + wv * 3f, y + fh * .5f, x - fw / 2f, y); k.closePath(); k.fill()
            k.fs(rgba(30, 20, 20, .18f))
            for (j in 0 until 3) k.fillRect(x - fw * .3f + wv * (2f + j), y + 3f + j * 2.5f, fw * .6f, .5f)
        }
    }

    private fun stars(): Layer = cached("stars", MW, 300f, MOCK) { g ->
        val r = Rnd(43)
        for (i in 0 until 160) {
            val y = r.f().pow(1.4f) * 260f
            g.fs(rgba(240, 240, 255, (.3f + r.f() * .6f) * (1f - y / 280f))); g.fillRect(r.f() * MW, y, .8f, .8f)
        }
    }

    /** Snow ridges, couloirs and ribs on the main peak, as a white mask to be coloured by the hour. */
    private fun lit(): Layer = cached("lit", MW, 340f, MOCK) { l ->
        val r = Rnd(44)
        l.fs(hex(0xffffff))
        l.poly(floatArrayOf(166f, 150f, 150f, 172f, 128f, 196f, 96f, 236f, 62f, 268f, 30f, 292f, 70f, 300f, 110f, 270f, 132f, 246f, 150f, 214f, 162f, 186f)); l.fill()
        l.poly(floatArrayOf(182f, 176f, 204f, 200f, 232f, 228f, 220f, 240f, 200f, 222f)); l.fill()
        // couloirs: ribbons of snow running down from the crest on the shaded side, narrowing as they fall
        val ridge = floatArrayOf(166f, 150f, 182f, 176f, 204f, 200f, 232f, 228f, 262f, 250f, 300f, 262f)
        for (i in 0 until 19) {
            val u = (i + r.f() * 1.6f) / 21f * 5f
            val s = u.toInt().coerceAtMost(4)
            val f = u - s
            val x = lerp(ridge[s * 2], ridge[s * 2 + 2], f)
            val y = lerp(ridge[s * 2 + 1], ridge[s * 2 + 3], f)
            val h = (9f + 62f * r.f().pow(2.2f)) * (1f - i / 34f)
            val lean = -h * (.1f + r.f() * .22f)
            l.beginPath(); l.moveTo(x - 2.5f, y); l.lineTo(x + 3.5f, y + 3f)
            l.quadTo(x + lean * .3f + 2.5f, y + h * .5f, x + lean, y + h); l.quadTo(x + lean * .4f - 1f, y + h * .4f, x - 2.5f, y); l.fill()
        }
        l.op = Op.DST_OUT
        for (i in 0 until 40) {
            val x = 60f + r.f() * 200f
            val y = 200f + r.f() * 120f
            l.ss(rgba(0, 0, 0, .3f + r.f() * .5f)); l.lw = .8f + r.f() * 2f
            l.line(x, y, x + (r.f() - .5f) * 14f, y + 8f + r.f() * 24f)
        }
        l.op = Op.OVER
    }

    /** Snow on the far range, a white mask. */
    private fun farLit(): Layer = cached("farLit", MW, 340f, MOCK) { g ->
        g.fs(hex(0xffffff))
        val caps = floatArrayOf(20f, 262f, 22f, 96f, 238f, 20f, 150f, 236f, 18f, 248f, 214f, 30f, 214f, 230f, 18f)
        var i = 0
        while (i < caps.size) {
            val x0 = caps[i]
            val y0 = caps[i + 1]
            val w0 = caps[i + 2]
            g.poly(floatArrayOf(x0, y0, x0 - w0 * .7f, y0 + w0 * .55f, x0 - w0 * .3f, y0 + w0 * .45f, x0, y0 + w0 * .62f, x0 + w0 * .25f, y0 + w0 * .4f, x0 + w0 * .55f, y0 + w0 * .5f)); g.fill()
            i += 3
        }
    }

    /** The ashram's roof wall and ledge, with a red-and-gold painted band. */
    private fun wall(): Layer = cached("wall", MW, 210f, MOCK) { w ->
        val r = Rnd(45)
        w.fs(w.lin(0f, 0f, 0f, 210f, 0f to hex(0x6a4a3a), 1f to hex(0x2a1b16))); w.fillRect(0f, 20f, MW, 190f)
        w.ss(rgba(20, 10, 8, .5f)); w.lw = .7f
        var y = 24f
        var row = 0
        while (y < 210f) {
            var x = (row % 2) * 14f - 14f
            while (x < MW) {
                val bw = 20f + r.f() * 12f
                w.fs(if (r.f() < .5f) rgba(255, 220, 190, .04f + r.f() * .06f) else rgba(20, 10, 6, .04f + r.f() * .06f))
                w.fillRect(x + 1f, y + 1f, bw - 2f, 9f)
                w.strokeRect(x + .5f, y + .5f, bw - 1f, 10f)
                x += bw
            }
            y += 11f; row++
        }
        w.fs(hex(0x8a5a34)); w.fillRect(0f, 14f, MW, 8f)
        w.fs(rgba(255, 220, 170, .35f)); w.fillRect(0f, 14f, MW, 1f)
        w.fs(rgba(0, 0, 0, .35f)); w.fillRect(0f, 22f, MW, 3f)
        w.fs(hex(0x7a1e18)); w.fillRect(0f, 4f, MW, 10f)
        w.fs(hex(0xd9a43c))
        var x = 4f
        while (x < MW) { w.dot(x, 9f, 2f); x += 12f }
    }
}
