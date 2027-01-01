package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * "Night drive": from the driver's seat of a right-hand-drive car keeping left, at car height, on an endless road
 * under a detailed Milky Way. Lines, posts, poles, trees and the odd green sign slide past; tail lights hang far
 * ahead, a car passes the other way now and then, and a shooting star crosses the sky every so often. The bends turn
 * the wheel, the radio scrolls, the dials glow. The painted sky ships as a picture; the rest is drawn here.
 */
internal class NightDriveScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = nightDriveWake(k, u)

    override val still = 14f

    private val HOR = 326f
    private val RH = 100f
    private val LANE = 290f
    private val speed = 10f
    private val EDGE_L = -.78f
    private val CL = .22f
    private val EDGE_R = 1.22f

    // twinkling stars from the mockup's sky: x, y, brightness, size, phase, speed
    private val stars = floatArrayOf(
        39.9f, 261.8f, 0.75f, 0.7f, 2.45f, 1.98f, 254.5f, 49.7f, 0.86f, 0.7f, 5.39f, 0.99f,
        254.2f, 184.4f, 0.07f, 0.7f, 5.53f, 1.78f, 221.1f, 300.3f, 0.36f, 0.7f, 2.08f, 1.70f,
        188.3f, 115.7f, 0.49f, 0.7f, 4.62f, 1.21f, 54.6f, 30.8f, 0.75f, 0.7f, 2.83f, 1.17f,
        246.1f, 246.1f, 0.40f, 0.7f, 4.21f, 1.27f, 274.4f, 23.4f, 0.13f, 0.7f, 1.61f, 1.89f,
        50.8f, 188.0f, 0.69f, 0.7f, 4.57f, 1.41f, 176.5f, 132.1f, 0.67f, 0.7f, 4.81f, 1.16f,
        232.6f, 305.7f, 0.34f, 0.7f, 0.37f, 0.96f, 165.9f, 106.4f, 0.55f, 0.7f, 3.48f, 0.72f,
        89.7f, 280.7f, 0.17f, 0.7f, 1.15f, 1.44f, 100.3f, 91.1f, 0.51f, 0.7f, 3.12f, 1.52f,
        85.3f, 41.8f, 0.52f, 0.7f, 5.95f, 1.54f, 155.2f, 260.9f, 0.91f, 0.7f, 0.94f, 1.84f,
        55.2f, 3.0f, 0.17f, 0.7f, 4.93f, 1.47f, 274.1f, 40.8f, 0.31f, 0.7f, 1.93f, 1.41f,
        65.4f, 111.7f, 0.19f, 0.7f, 2.76f, 1.75f, 148.0f, 232.1f, 0.63f, 0.7f, 3.70f, 0.79f,
        145.9f, 25.9f, 0.63f, 0.7f, 5.05f, 1.62f, 94.5f, 52.5f, 0.67f, 0.7f, 4.93f, 1.03f,
        266.6f, 197.9f, 0.14f, 0.7f, 0.87f, 1.52f, 138.2f, 6.7f, 0.81f, 0.7f, 0.58f, 0.97f,
        144.4f, 3.4f, 0.93f, 1.2f, 4.09f, 1.90f, 292.9f, 4.2f, 0.42f, 0.7f, 1.98f, 0.68f,
        273.3f, 112.7f, 0.73f, 0.7f, 2.24f, 1.23f, 170.6f, 129.4f, 0.39f, 0.7f, 4.79f, 0.87f,
        24.8f, 220.9f, 0.37f, 0.7f, 1.32f, 0.77f, 57.0f, 76.7f, 0.69f, 0.7f, 1.78f, 0.63f,
        28.8f, 214.0f, 0.01f, 0.7f, 6.16f, 1.69f, 154.0f, 262.3f, 0.54f, 0.7f, 5.26f, 1.70f,
        159.2f, 87.1f, 0.14f, 0.7f, 1.23f, 0.80f, 64.1f, 20.3f, 0.08f, 0.7f, 3.66f, 1.15f,
        14.7f, 163.3f, 0.30f, 0.7f, 5.70f, 0.50f, 119.5f, 238.1f, 0.44f, 0.7f, 4.25f, 1.49f,
        124.4f, 163.8f, 0.43f, 0.7f, 4.87f, 0.78f, 45.0f, 32.4f, 0.30f, 0.7f, 3.87f, 1.29f,
        15.8f, 99.4f, 0.30f, 0.7f, 5.23f, 0.88f, 171.0f, 270.0f, 0.66f, 0.7f, 3.14f, 1.58f,
        223.1f, 44.8f, 0.78f, 0.7f, 1.78f, 1.24f, 49.4f, 119.6f, 0.44f, 0.7f, 5.72f, 0.80f,
        277.0f, 263.0f, 0.09f, 0.7f, 0.69f, 1.81f, 46.1f, 197.1f, 0.06f, 0.7f, 0.31f, 1.99f,
        62.7f, 102.7f, 0.06f, 0.7f, 5.77f, 1.81f, 226.9f, 93.1f, 0.84f, 0.7f, 3.23f, 1.14f,
        274.2f, 214.5f, 0.53f, 0.7f, 1.77f, 1.81f, 185.4f, 141.4f, 0.41f, 0.7f, 4.34f, 1.89f,
        60.8f, 0.1f, 0.78f, 0.7f, 4.41f, 1.38f, 113.0f, 46.2f, 0.39f, 0.7f, 0.53f, 1.31f,
        285.7f, 225.3f, 0.85f, 0.7f, 2.25f, 0.82f, 257.6f, 262.0f, 0.43f, 0.7f, 5.45f, 1.31f,
        127.6f, 27.5f, 0.06f, 0.7f, 0.30f, 1.81f, 220.2f, 149.9f, 0.05f, 0.7f, 1.61f, 1.64f,
        2.2f, 38.6f, 0.74f, 0.7f, 5.40f, 1.04f, 258.5f, 30.4f, 0.82f, 0.7f, 4.38f, 1.85f,
        234.8f, 49.0f, 0.22f, 0.7f, 5.57f, 0.61f, 10.8f, 282.0f, 0.40f, 0.7f, 0.80f, 1.80f,
        80.2f, 31.1f, 0.27f, 0.7f, 3.79f, 1.29f, 118.1f, 218.3f, 0.73f, 0.7f, 0.57f, 1.49f,
        146.2f, 0.0f, 0.47f, 0.7f, 1.41f, 1.53f, 295.1f, 63.3f, 0.05f, 0.7f, 2.58f, 1.94f,
        63.8f, 205.9f, 0.28f, 0.7f, 0.74f, 1.66f, 182.5f, 82.9f, 0.76f, 0.7f, 4.63f, 1.09f,
        68.1f, 309.4f, 0.05f, 0.7f, 1.54f, 1.24f, 224.4f, 140.1f, 0.98f, 1.2f, 5.15f, 1.61f,
        141.9f, 12.8f, 0.76f, 0.7f, 4.74f, 0.96f, 203.8f, 32.6f, 0.78f, 0.7f, 0.63f, 0.54f,
        193.6f, 144.7f, 0.16f, 0.7f, 5.72f, 1.06f, 251.1f, 198.5f, 0.93f, 0.7f, 3.54f, 0.65f,
        136.7f, 148.7f, 0.00f, 0.7f, 1.47f, 1.21f, 169.8f, 166.8f, 0.74f, 0.7f, 4.54f, 1.67f,
    )

    /** The dashboard and wheel sit this much higher than in the sketch, so the dials show above the app's tab bar. */
    private val dash = 52f
    private val dials = floatArrayOf(190f, 586f, 22f, 258f, 586f, 22f)
    private val radio = "FM 98.1 · LATE NIGHT ON THE OPEN ROAD · "
    private val radioPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 7.5f; typeface = Typeface.MONOSPACE }
    private val radioW = radioPaint.measureText(radio)

    // the painted lines of each road row
    private val n = 260
    private val my = FloatArray(n)
    private val mxl = FloatArray(n)
    private val mxr = FloatArray(n)
    private val mxc = FloatArray(n)
    private val mlw = FloatArray(n)
    private val mlb = FloatArray(n)
    private val mdash = BooleanArray(n)

    private fun vp(p: Float, vx: Float): Float { val q = max(0f, 1f - p * .8f); return 150f + (vx - 150f) * q * q }
    private fun X(p: Float, vx: Float, lat: Float) = vp(p, vx) + lat * p * LANE
    private fun rowY(z: Float) = HOR + RH / z

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        // the road's distance wraps once an hour, so it stays precise
        val s = fmod(t, 3600f) * speed
        val sway = sinf(t * .045f) * .8f + sinf(t * .019f + 1f) * .5f
        val vx = 150f + sway * 46f
        val bt = fmod(t, 9.3f)
        val bmp = if (bt < .5f) sinf(bt / .5f * PIF * 2f) * 1.6f * (1f - bt / .5f) else 0f
        val bob = sinf(t * 7.3f) * .22f + sinf(t * 2.1f) * .35f + bmp
        k.saved {
            k.translate(0f, bob)
            val sky = picture(R.drawable.nd_sky, MW, HOR + 2f)
            if (sky != null) k.draw(sky, 0f, -2f, MW, HOR + 4f) else { k.fs(hex(0x0b1026)); k.fillRect(0f, -2f, MW, HOR + 4f) }
            var i = 0
            while (i < stars.size) {
                val a = (.3f + stars[i + 2] * .6f) * (.55f + .45f * sinf(t * stars[i + 5] + stars[i + 4]))
                k.fs(rgba(235, 238, 255, a)); k.fillRect(stars[i], stars[i + 1], stars[i + 3], stars[i + 3])
                i += 6
            }
            shootingStar(k, t)
            k.draw(hills("far", 5, 112f, 12f, hex(0x2a2244), .05f), -80f - sway * 12f, HOR - 118f, MW + 160f, 120f)
            k.draw(hills("near", 9, 118f, 7f, hex(0x120f22), .08f), -80f - sway * 26f, HOR - 118f, MW + 160f, 120f)
            k.fs(k.rad(vx, HOR, 0f, 90f, 0f to rgba(160, 110, 150, .18f), 1f to rgba(160, 110, 150, 0f))); k.fillRect(0f, HOR - 60f, MW, 70f)
            road(k, t, s, vx)
            objects(k, s, vx)
            oncoming(k, t, vx)
            // dust in the headlights
            k.fs(rgba(255, 240, 210, .35f))
            for (m in 0 until 12) {
                val z0 = 1f + hash1(m * 3.1f) * 16f
                val zz = z0 - t * speed * .5f
                val cyc = floor((zz - 1f) / 17f)
                val z = 1f + fmod(zz - 1f, 17f)
                val mx = (hash1(m * 7.7f + cyc * 1.3f) - .5f) * 1.2f - .2f
                val myy = hash1(m * 5.3f + cyc * 2.1f) * .6f
                val p = 1f / z
                val x = 150f + mx * p * LANE
                val y = HOR + RH * p * (.3f + myy)
                if (y < 540f) { val sz = min(2f, p * 1.2f); k.fillRect(x, y, sz, sz) }
            }
            // low mist lying on the plain
            k.alpha = .55f; k.draw(mist(), -fmod(t * 6f, MW), HOR - 10f, MW * 2f, 40f); k.alpha = 1f
        }
        // inside the car
        k.draw(cabin(), 0f, 0f, MW, MH)
        k.saved {
            // The station scrolls on a head-up display in the windscreen, just above the dashboard, so the app's
            // floating tab bar (over the dashboard) never hides it.
            k.translate(0f, -dash); k.beginPath(); k.rect(30f, 516f, 74f, 13f); k.clip()
            val ro = fmod(t * 12f, radioW)
            k.fs(rgba(120, 220, 230, .18f)); k.text(radio + radio, 32f - ro, 525.4f, 7.5f, Paint.Align.LEFT, Typeface.MONOSPACE)
            k.fs(rgba(130, 230, 240, .6f)); k.text(radio + radio, 32f - ro, 525f, 7.5f, Paint.Align.LEFT, Typeface.MONOSPACE)
        }
        // needles: speed holds steady, revs flicker a little
        val nd0 = PIF * .75f + PIF * 1.5f * (.52f + .01f * sinf(t * .3f))
        val nd1 = PIF * .75f + PIF * 1.5f * (.36f + .015f * sinf(t * 1.3f) + .01f * sinf(t * 2.9f))
        k.save(); k.translate(0f, -dash)
        k.cap = Paint.Cap.ROUND
        for (d in 0 until 2) {
            val dx = dials[d * 3]
            val dy = dials[d * 3 + 1]
            val dr = dials[d * 3 + 2]
            val a = if (d == 0) nd0 else nd1
            k.ss(rgba(255, 120, 70, .95f)); k.lw = 1.3f; k.line(dx, dy, dx + cosf(a) * (dr - 5f), dy + sinf(a) * (dr - 5f))
            k.fs(hex(0x1a1a22)); k.dot(dx, dy, 2.5f)
        }
        // the steering wheel turns gently into each bend
        k.saved {
            k.translate(224f, 722f); k.rotate((vx - 150f) / 46f * .07f)
            k.lw = 17f; k.ss(hex(0x121219)); k.beginPath(); k.ellipse(0f, 0f, 122f, 162f, 0f, 0f, TAU); k.stroke()
            k.lw = 2f; k.ss(rgba(170, 175, 220, .30f)); k.beginPath(); k.ellipse(0f, -2f, 128f, 168f, 0f, PIF * 1.2f, PIF * 1.8f); k.stroke()
            k.lw = 1f; k.ss(rgba(255, 170, 100, .18f)); k.beginPath(); k.ellipse(0f, 3f, 114f, 154f, 0f, PIF * 1.3f, PIF * 1.7f); k.stroke()
            k.dash = floatArrayOf(2f, 3f); k.ss(rgba(160, 160, 190, .10f)); k.beginPath(); k.ellipse(0f, 0f, 122f, 162f, 0f, PIF * 1.38f, PIF * 1.62f); k.stroke(); k.dash = null
        }
        k.restore()
        k.cap = Paint.Cap.BUTT
    }

    /** A shooting star now and then: one chance in each 15-second slot, at a steady random moment of it. */
    private fun shootingStar(k: Sk, t: Float) {
        val slot = floor(t / 15f)
        if (hash1(slot * 1.7f + .3f) < .25f) return
        val dur = .7f + hash1(slot * 2.3f) * .5f
        val start = slot * 15f + 1f + hash1(slot * 3.9f) * 12f
        val q = (t - start) / dur
        if (q < 0f || q > 1f) return
        val ang = .25f + hash1(slot * 5.1f) * .35f
        val dir = if (hash1(slot * 6.7f) < .7f) 1f else -1f
        val sx = 60f + hash1(slot * 8.3f) * 180f
        val sy = 40f + hash1(slot * 9.9f) * 150f
        val len = 70f + hash1(slot * 11.3f) * 60f
        val ddx = cosf(ang) * dir
        val ddy = sinf(ang)
        val x = sx + ddx * q * len * 1.6f
        val y = sy + ddy * q * len * 1.6f
        val br = sinf(min(1f, q * 1.2f) * 3.14f)
        val tl = len * (.4f + .6f * min(1f, q * 2f))
        val tx = x - ddx * tl
        val ty = y - ddy * tl
        k.ss(k.lin(tx, ty, x, y, 0f to rgba(180, 200, 255, 0f), .7f to rgba(210, 225, 255, .35f * br), 1f to rgba(255, 255, 255, .95f * br)))
        k.cap = Paint.Cap.ROUND; k.lw = 1.6f; k.line(tx, ty, x, y); k.cap = Paint.Cap.BUTT
        k.fs(k.rad(x, y, 0f, 5f, 0f to rgba(255, 255, 255, br), 1f to rgba(200, 220, 255, 0f))); k.fillRect(x - 5f, y - 5f, 10f, 10f)
    }

    private fun road(k: Sk, t: Float, s: Float, vx: Float) {
        var m = 0
        var y = HOR + 1f
        while (y < 566f && m < n) {
            val p = (y - HOR) / RH
            val z = 1f / p
            val L = sstep(.015f, .3f, p)
            val fade = sstep(0f, .04f, p)
            val zs = z + s
            val gl = 6f + L * (8f + hash1(floor(zs * .5f)) * 10f) + (1f - sstep(0f, .08f, p)) * 9f
            k.fs(rgbaC(gl * .78f, gl * .95f, gl * .72f, 1f)); k.fillRect(0f, y, MW, 1f)
            val xl = X(p, vx, EDGE_L)
            val xr = X(p, vx, EDGE_R)
            val xc = X(p, vx, CL)
            val gv = 8f + L * 30f
            val vw = p * LANE * .2f
            k.fs(rgbaC(gv * 1.05f, gv, gv * .9f, 1f)); k.fillRect(xl - vw, y, vw, 1f); k.fillRect(xr, y, vw, 1f)
            var a = 9f + L * (21f + hash1(floor(zs * .7f) + 7f) * 5f)
            if (fmod(zs / 24f, 1f) < .012f) a *= .55f
            k.fs(rgbaC(a * .95f, a * .95f, a, 1f)); k.fillRect(xl, y, xr - xl, 1f)
            k.fs(rgba(0, 0, 0, .12f * L)); k.fillRect(X(p, vx, -.62f), y, p * LANE * .22f, 1f); k.fillRect(X(p, vx, -.12f), y, p * LANE * .22f, 1f)
            if (L > 0f) { k.fs(rgba(255, 235, 200, L * .05f)); k.fillRect(xl, y, xc - xl, 1f) }
            val lw = max(.6f, p * LANE * .035f)
            my[m] = y; mxl[m] = xl + lw; mxr[m] = xr - lw; mxc[m] = xc; mlw[m] = lw; mlb[m] = (.18f + .82f * L) * fade
            mdash[m] = fmod((z + s) / 9f, 1f) < .32f
            val ce = fmod((z + s) / 9f + .66f, 1f)
            if (ce < .012f && p > .02f) { k.fs(rgba(255, 236, 190, .35f + .6f * L)); k.fillRect(xc - lw * .5f, y - lw * .15f, lw, max(1f, lw * .3f)) }
            m++
            y += 1f
        }
        // painted lines as joined strips, so they stay smooth where they run nearly flat
        fun strip(i: Int, c: FloatArray, half: Float, col: Int) {
            val h0 = mlw[i] * half
            val h1 = mlw[i + 1] * half
            k.fs(col); k.beginPath()
            k.moveTo(c[i] - h0, my[i]); k.lineTo(c[i] + h0, my[i]); k.lineTo(c[i + 1] + h1, my[i + 1] + 1f); k.lineTo(c[i + 1] - h1, my[i + 1] + 1f); k.fill()
        }
        for (i in 0 until m - 1) {
            val col = rgba(235, 232, 220, mlb[i])
            strip(i, mxl, .5f, col); strip(i, mxr, .5f, col)
            if (mdash[i] && mdash[i + 1]) strip(i, mxc, .55f, rgba(240, 236, 225, mlb[i]))
        }
        // tail lights far ahead, in our lane
        val tz = 150f + sinf(t * .05f) * 35f
        val tp = 1f / tz
        val ty = rowY(tz)
        val tx = X(tp, vx, -.28f)
        for (sg in intArrayOf(-1, 1)) {
            val x = tx + sg * .35f * tp * LANE
            k.fs(k.rad(x, ty - 1f, 0f, 3.5f, 0f to rgba(255, 60, 50, .9f), 1f to rgba(255, 60, 50, 0f))); k.fillRect(x - 4f, ty - 5f, 8f, 8f)
        }
    }

    // roadside things, nearest last: kind, z, lateral position, seed
    private val objK = IntArray(200)
    private val objZ = FloatArray(200)
    private val objL = FloatArray(200)
    private val objS = FloatArray(200)
    private val order = ArrayList<Int>(200)
    private var count = 0

    private fun add(kind: Int, z: Float, lat: Float, seed: Float = 0f) {
        if (count >= objK.size) return
        objK[count] = kind; objZ[count] = z; objL[count] = lat; objS[count] = seed; count++
    }

    private fun objects(k: Sk, s: Float, vx: Float) {
        count = 0
        val P = 22f
        val b0 = ceil((s + 1f) / P).toInt()
        for (i in b0 until b0 + 14) { val z = i * P - s; if (z > .9f) { add(POST, z, -1.15f); add(POST, z + 11f, 1.62f) } }
        val PP = 45f
        val c0 = ceil((s + .5f) / PP).toInt()
        val poles = ArrayList<Float>(9)
        for (i in c0 until c0 + 9) { val z = i * PP - s + 20f; if (z > .5f) { add(POLE, z, 2.4f); poles.add(z) } }
        val T = 5f
        val t0 = ceil((s + .6f) / T).toInt()
        for (i in t0 until t0 + 22) {
            val z = i * T - s
            if (z > .6f) for (side in intArrayOf(-1, 1)) {
                val hs = hash1(i * 3.7f + side)
                add(TUFT, z + hs * 2.5f, if (side < 0) EDGE_L - .3f - hs * 1.6f else EDGE_R + .3f + hs * 1.6f, (i * 2 + side).toFloat())
            }
        }
        val TR = 24f
        val r0 = ceil((s + .5f) / TR).toInt()
        for (i in r0 until r0 + 16) {
            if (hash1(i * 1.31f) < .5f) continue
            val z = i * TR - s
            if (z > .5f) { val side = if (hash1(i * 2.7f) < .5f) -1f else 1f; add(TREE, z, side * (3.2f + hash1(i * 5.1f) * 6f), i.toFloat()) }
        }
        val SG = 420f
        val g0 = ceil((s - 120f) / SG).toInt()
        for (i in g0 until g0 + 2) { val z = i * SG - s + 120f; if (z > .7f && z < 260f) add(SIGN, z, -1.5f) }
        order.clear()
        for (i in 0 until count) order.add(i)
        order.sortByDescending { objZ[it] }
        // wires between the poles
        k.ss(rgba(20, 18, 36, .9f))
        for (i in 0 until poles.size - 1) {
            val pa = 1f / poles[i]
            val pb = 1f / poles[i + 1]
            val ax = X(pa, vx, 2.4f)
            val ay0 = rowY(poles[i]) - pa * RH * 7f
            val bx = X(pb, vx, 2.4f)
            val by0 = rowY(poles[i + 1]) - pb * RH * 7f
            for (off in 0..1) {
                k.lw = max(.5f, pa * 1.2f)
                val ay = ay0 + off * pa * RH * .4f
                val by = by0 + off * pb * RH * .4f
                val sag = 2f + pa * RH * 1.2f
                k.beginPath(); k.moveTo(ax - off * pa * LANE * .3f, ay); k.quadTo((ax + bx) / 2f, (ay + by) / 2f + sag, bx - off * pb * LANE * .3f, by); k.stroke()
            }
        }
        for (o in order) {
            val z = objZ[o]
            val p = 1f / z
            val y = rowY(z)
            val x = X(p, vx, objL[o])
            val L = sstep(.015f, .3f, p)
            val fade = sstep(0f, .03f, p)
            when (objK[o]) {
                TUFT -> {
                    val kk = objS[o]
                    val cnt = 3 + (hash1(kk) * 4f).toInt()
                    val hgt = p * RH * (.25f + hash1(kk + 1f) * .35f)
                    val sp = p * LANE * .03f
                    k.ss(rgbaC(18f + L * 70f, 22f + L * 80f, 16f + L * 50f, fade)); k.lw = max(.5f, p * LANE * .01f)
                    k.beginPath()
                    for (i in 0 until cnt) {
                        val dx = (i - cnt / 2f) * sp * .5f
                        k.moveTo(x + dx, y); k.quadTo(x + dx, y - hgt * .6f, x + dx + (i - cnt / 2f) * sp * .6f, y - hgt * (.6f + hash1(kk + i) * .5f))
                    }
                    k.stroke()
                }
                TREE -> {
                    val th = p * RH * 6.5f
                    val tw = p * LANE * 1.3f
                    k.fs(hex(0x0b0a17)); k.fillRect(x - tw * .06f, y - th * .45f, tw * .12f, th * .45f)
                    k.beginPath()
                    for (i in 0 until 6) { val a2 = i / 6f * TAU; k.path.blob(x + cosf(a2) * tw * .28f, y - th * .62f + sinf(a2) * th * .14f, tw * .34f, th * .2f) }
                    k.path.blob(x, y - th * .78f, tw * .3f, th * .16f)
                    k.fill()
                    if (L > .05f) { k.fs(rgba(120, 130, 90, L * .25f)); k.fillRect(x - tw * .06f, y - th * .45f, tw * .04f, th * .45f) }
                }
                SIGN -> {
                    val bw = p * LANE * .75f
                    val bh = p * RH * 1.1f
                    val top = y - p * RH * 2.4f
                    k.fs(rgbaC(20f + L * 50f, 20f + L * 50f, 24f + L * 50f, 1f)); k.fillRect(x - p * LANE * .02f, top + bh, p * LANE * .04f, y - top - bh)
                    k.fs(rgbaC(12f + L * 25f, 50f + L * 110f, 34f + L * 70f, 1f)); k.fillRect(x - bw / 2f, top, bw, bh)
                    val bi = bw * .04f
                    k.ss(rgba(240, 245, 235, .25f + .7f * L)); k.lw = max(.5f, bi * .5f); k.strokeRect(x - bw / 2f + bi, top + bi, bw - bi * 2f, bh - bi * 2f)
                    k.fs(rgba(240, 245, 235, .25f + .7f * L))
                    k.fillRect(x - bw * .32f, top + bh * .3f, bw * .5f, max(.6f, bh * .09f)); k.fillRect(x - bw * .32f, top + bh * .58f, bw * .34f, max(.6f, bh * .09f))
                    k.beginPath(); k.moveTo(x + bw * .3f, top + bh * .25f); k.lineTo(x + bw * .38f, top + bh * .45f); k.lineTo(x + bw * .22f, top + bh * .45f); k.fill()
                    k.fillRect(x + bw * .28f, top + bh * .44f, bw * .04f, bh * .3f)
                }
                POST -> {
                    val h = p * RH * .9f
                    val w = max(.8f, p * LANE * .03f)
                    k.fs(rgbaC(40f + L * 110f, 40f + L * 106f, 44f + L * 100f, fade)); k.fillRect(x - w / 2f, y - h, w, h)
                    val a = (.25f + .75f * L) * fade
                    k.fs(if (objL[o] < 0f) rgba(255, 250, 235, a) else rgba(255, 190, 90, a))
                    k.fillRect(x - w / 2f, y - h + h * .06f, w, max(1f, h * .12f))
                }
                else -> {
                    val h = p * RH * 7f
                    val w = max(.8f, p * LANE * .06f)
                    k.fs(hex(0x0e0c1a)); k.fillRect(x - w / 2f, y - h, w, h)
                    k.fillRect(x + w / 2f - p * LANE * .35f, y - h + p * 2f, p * LANE * .35f, max(.8f, p * RH * .08f))
                }
            }
        }
    }

    /** A car passing the other way, for six seconds in every 33. */
    private fun oncoming(k: Sk, t: Float, vx: Float) {
        val c = fmod(t + 3f, 33f) - 27f
        if (c < 0f) return
        val q = c / 6f
        val z = 280f * Math.pow((1f - q).toDouble(), 2.4).toFloat() + .25f
        if (z <= .4f) return
        val p = 1f / z
        val y = rowY(z)
        val x = X(p, vx, .72f)
        val glow = min(1f, p * 3f) * .55f
        for (sg in intArrayOf(-1, 1)) {
            val lx = x + sg * .32f * p * LANE
            val ly = y - p * RH * .55f
            val r = 2.5f + p * LANE * .22f
            k.fs(k.rad(lx, ly, 0f, r, 0f to rgba(255, 250, 235, .9f), .15f to rgba(240, 240, 255, glow), 1f to rgba(240, 240, 255, 0f)))
            k.fillRect(lx - r, ly - r, r * 2f, r * 2f)
        }
    }

    private fun hills(name: String, seed: Int, base: Float, amp: Float, col: Int, rough: Float): Layer = cached(name, MW + 160f, 120f, MOCK * .5f) { x ->
        val r = Rnd(seed)
        val w = MW + 160f
        val a1 = r.f() * 6f
        val a2 = r.f() * 6f
        val a3 = r.f() * 6f
        x.fs(col); x.beginPath(); x.moveTo(0f, 120f)
        var i = 0f
        while (i <= w) { x.lineTo(i, base - amp * (.55f * sinf(i / 70f + a1) + .3f * sinf(i / 23f + a2) + rough * sinf(i / 7f + a3)) - amp * .6f); i += 2f }
        x.lineTo(w, 120f); x.fill()
    }

    private fun mist(): Layer = cached("mist", MW * 2f, 40f, MOCK * .4f) { m ->
        val r = Rnd(23)
        for (i in 0 until 70) {
            val x = r.f() * MW * 2f
            val y = 14f + r.f() * 18f
            val rr = 12f + r.f() * 26f
            m.saved {
                m.translate(x, y); m.scale(2.4f, .35f)
                m.fs(m.rad(0f, 0f, 0f, rr, 0f to rgba(150, 140, 190, .10f), 1f to rgba(150, 140, 190, 0f)))
                m.fillRect(-rr, -rr, rr * 2f, rr * 2f)
            }
        }
    }

    /** The car around us: roof, pillars, bonnet, dashboard with its dials, wipers, and faint reflections in the glass. */
    private fun cabin(): Layer = cached("cabin", MW, MH, MOCK) { c ->
        val r = Rnd(29)
        c.fs(hex(0x040407)); c.beginPath(); c.moveTo(0f, 0f); c.lineTo(MW, 0f); c.lineTo(MW, 22f); c.quadTo(150f, 36f, 0f, 24f); c.fill()
        c.ss(rgba(150, 150, 190, .12f)); c.lw = 1f; c.beginPath(); c.moveTo(0f, 24f); c.quadTo(150f, 36f, MW, 22f); c.stroke()
        c.fs(hex(0x050509))
        c.beginPath(); c.moveTo(0f, 20f); c.lineTo(12f, 26f); c.lineTo(6f, 560f); c.lineTo(0f, 560f); c.fill()
        c.beginPath(); c.moveTo(MW, 18f); c.lineTo(272f, 24f); c.lineTo(288f, 560f); c.lineTo(MW, 560f); c.fill()
        c.ss(rgba(170, 170, 210, .10f)); c.beginPath(); c.moveTo(12f, 26f); c.lineTo(6f, 560f); c.moveTo(272f, 24f); c.lineTo(288f, 560f); c.stroke()
        c.save(); c.translate(0f, -dash)
        c.fs(c.lin(0f, 532f, 0f, 562f, 0f to hex(0x15172a), 1f to hex(0x07070d)))
        c.beginPath(); c.moveTo(0f, 548f); c.quadTo(150f, 528f, MW, 546f); c.lineTo(MW, 580f); c.lineTo(0f, 580f); c.fill()
        c.saved {
            c.translate(205f, 538f); c.scale(1f, .12f); c.translate(-205f, -538f)
            c.fs(c.rad(205f, 538f, 0f, 70f, 0f to rgba(190, 200, 255, .12f), 1f to rgba(190, 200, 255, 0f))); c.fillRect(120f, 500f, 170f, 80f)
        }
        c.fs(c.lin(0f, 548f, 0f, MH, 0f to hex(0x0e0e15), .3f to hex(0x060609), 1f to hex(0x020203)))
        c.beginPath(); c.moveTo(0f, 566f); c.lineTo(132f, 562f); c.bezTo(150f, 562f, 152f, 546f, 178f, 545f); c.lineTo(270f, 545f); c.bezTo(292f, 546f, 296f, 556f, MW, 558f); c.lineTo(MW, MH + dash); c.lineTo(0f, MH + dash); c.fill()
        c.ss(rgba(160, 165, 210, .16f)); c.lw = 1f
        c.beginPath(); c.moveTo(0f, 566f); c.lineTo(132f, 562f); c.bezTo(150f, 562f, 152f, 546f, 178f, 545f); c.lineTo(270f, 545f); c.bezTo(292f, 546f, 296f, 556f, MW, 558f); c.stroke()
        for (d in 0 until 2) {
            val dx = dials[d * 3]
            val dy = dials[d * 3 + 1]
            val dr = dials[d * 3 + 2]
            c.fs(c.rad(dx, dy, 0f, dr + 8f, 0f to rgba(255, 170, 90, .10f), .8f to rgba(255, 170, 90, .05f), 1f to rgba(255, 170, 90, 0f))); c.dot(dx, dy, dr + 8f)
            c.fs(hex(0x07070b)); c.dot(dx, dy, dr)
            c.ss(rgba(255, 190, 120, .25f)); c.lw = .8f; c.beginPath(); c.arc(dx, dy, dr, 0f, TAU); c.stroke()
            for (i in 0..12) {
                val a = PIF * .75f + i / 12f * PIF * 1.5f
                val major = i % 3 == 0
                c.ss(rgba(255, 185, 110, if (major) .8f else .45f)); c.lw = if (major) 1.1f else .7f
                val r1 = dr - (if (major) 8f else 6f)
                c.line(dx + cosf(a) * (dr - 3f), dy + sinf(a) * (dr - 3f), dx + cosf(a) * r1, dy + sinf(a) * r1)
            }
        }
        c.fs(rgba(80, 190, 200, .16f)); c.fillRect(38f, 594f, 62f, 11f)
        c.fs(rgba(255, 255, 255, .035f)); for (i in 0 until 4) c.fillRect(36f, 575f + i * 4f, 66f, 1f)
        c.fs(c.lin(0f, 470f, 0f, 545f, 0f to rgba(255, 190, 130, 0f), 1f to rgba(255, 190, 130, .035f)))
        c.beginPath(); c.moveTo(150f, 545f); c.lineTo(290f, 545f); c.lineTo(270f, 470f); c.lineTo(180f, 470f); c.fill()
        c.cap = Paint.Cap.ROUND
        for (wp in arrayOf(floatArrayOf(34f, 546f, 146f, 538f), floatArrayOf(160f, 538f, 266f, 534f))) {
            c.lw = 3.2f; c.ss(hex(0x020204)); c.line(wp[0], wp[1], wp[2], wp[3])
            c.lw = .7f; c.ss(rgba(160, 160, 200, .18f)); c.line(wp[0], wp[1] - 1.4f, wp[2], wp[3] - 1.4f)
        }
        c.cap = Paint.Cap.BUTT
        c.restore()
        c.saved {
            c.translate(230f, 140f); c.rotate(-.5f)
            c.fs(c.lin(-30f, 0f, 30f, 0f, 0f to rgba(200, 205, 255, 0f), .5f to rgba(200, 205, 255, .035f), 1f to rgba(200, 205, 255, 0f))); c.fillRect(-30f, -200f, 60f, 420f)
        }
        for (i in 0 until 70) { c.fs(rgba(200, 200, 230, .03f + r.f() * .05f)); c.dot(14f + r.f() * 270f, 30f + r.f() * 510f, .4f + r.f() * .7f) }
    }

    private companion object {
        const val POST = 0
        const val POLE = 1
        const val TUFT = 2
        const val TREE = 3
        const val SIGN = 4
    }
}
