package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow

/**
 * "Whale at moonrise": under the sea, looking up at the moonlit surface. A humpback and her calf glide across once a
 * minute through slanting light, letting out a trail of bubbles every 9 s; a small school drifts the other way and
 * marine snow falls. Only the sea floor and its weed sit under the tab bar.
 */
internal class WhaleScene : SketchScene() {
    override val still = 30f

    private val snow = Array(90) { i -> floatArrayOf(hashD(i * 3.3f), hashD(i * 5.9f), hashD(i * 2.2f)) }
    private val fish = Array(28) { i -> floatArrayOf(hashD(i * 4.4f) * 60f - 30f, hashD(i * 7.2f) * 34f - 17f, hashD(i * 1.1f) * TAU) }
    private val n = 40
    private val tx = FloatArray(n + 1)
    private val ty = FloatArray(n + 1)
    private val bx = FloatArray(n + 1)
    private val by = FloatArray(n + 1)
    private val body = SPath()

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun und(u: Float, t: Float, ph: Float) = 6f * (1f - u).pow(2.2f) * sinf(t * 1.1f + ph - u * 2.2f)

    private fun thick(u: Float): Float =
        if (u < .12f) .025f + u * .2f
        else .05f + .075f * sinf(min(1f, (u - .12f) / .62f) * PIF / 2f).pow(.8f) * (if (u > .74f) 1f - ((u - .74f) / .26f).pow(1.6f) * .82f else 1f)

    private fun whale(k: Sk, x0: Float, y0: Float, len: Float, tIn: Float, ph: Float, alpha: Float, lit: Boolean) {
        val t = fmod(tIn, TAU * 400f)
        k.saved {
            k.translate(x0, y0); k.alpha = alpha
            for (i in 0..n) {
                val u = i.toFloat() / n; val x = (u - .5f) * len; val yc = und(u, t, ph) * len / 210f; val th = thick(u) * len
                tx[i] = x; ty[i] = yc - th * .9f; bx[i] = x; by[i] = yc + th * (if (u > .55f) 1.15f else 1f)
            }
            // flukes
            val fy = und(0f, t, ph) * len / 210f; val fa = sinf(t * 1.1f + ph) * .35f
            k.fs(hex(0x1b2838))
            k.saved {
                k.translate(-len / 2f, fy); k.rotate(fa)
                k.beginPath(); k.moveTo(4f, 0f); k.quadTo(-len * .06f, -len * .03f, -len * .13f, -len * .08f); k.quadTo(-len * .08f, -len * .005f, -len * .1f, 0f)
                k.quadTo(-len * .08f, len * .005f, -len * .13f, len * .07f); k.quadTo(-len * .06f, len * .03f, 4f, 0f); k.fill()
            }
            // the far flipper
            val fin = sinf(t * .5f + ph) * .15f
            val fx = len * .16f; val fyy = und(.66f, t, ph) * len / 210f + len * .06f
            k.saved {
                k.translate(fx, fyy); k.rotate(-.55f + fin * .6f); k.fs(hex(0x16212e))
                k.beginPath(); k.moveTo(0f, 0f); k.quadTo(-len * .12f, len * .03f, -len * .3f, len * .07f); k.quadTo(-len * .13f, len * .07f, 0f, len * .03f); k.fill()
            }
            // dorsal fin
            val dx = tx[13]; val dy = ty[13]
            k.fs(hex(0x243447)); k.beginPath(); k.moveTo(dx - len * .04f, dy + 1f); k.quadTo(dx - len * .01f, dy - len * .035f, dx - len * .035f, dy - len * .03f); k.lineTo(dx + len * .03f, dy + 1f); k.closePath(); k.fill()
            // body
            body.reset(); body.moveTo(tx[0], ty[0]); for (i in 1..n) body.lineTo(tx[i], ty[i])
            body.quadTo(tx[n] + len * .03f, (ty[n] + by[n]) / 2f, bx[n], by[n])
            for (i in n downTo 0) body.lineTo(bx[i], by[i]); body.close()
            k.fs(k.lin(0f, -len * .12f, 0f, len * .14f, 0f to hex(0x2a3b50), .55f to hex(0x1a2635), 1f to hex(0x3d5064))); k.fill(body)
            k.saved {
                k.clip(body)
                k.fs(rgba(190, 205, 215, .10f))
                for (i in 0 until 18) { val j = 8 + floor(hashI(i) * 26f).toInt(); k.oval(bx[j] + hashD(i * 3f) * 6f, by[j] - 2f - hashD(i * 5f) * 5f, 2f + hashD(i * 7f) * 4f, 1.2f) }
                // grooves along the throat, knobs on the head, light dappling the back
                k.ss(rgba(150, 175, 195, .25f)); k.lw = .6f
                for (q in 0 until 6) { k.beginPath(); for (i in 22..39) { val y = by[i] - 1.5f - q * 2.2f * (i - 20) / 19f; if (i == 22) k.moveTo(bx[i], y) else k.lineTo(bx[i], y) }; k.stroke() }
                k.fs(rgba(10, 16, 24, .6f)); for (i in 0 until 9) k.dot(tx[31 + i], ty[31 + i] + 2.5f, 1.1f)
                if (lit) {
                    k.op = Op.LIGHTER
                    for (i in 0 until 26) {
                        val u = hashD(i * 3.7f); val x = (u - .5f) * len + sinf(t * .8f + i) * 8f; val y = -len * .1f + sinf(t * 1.3f + i * 2f) * 4f
                        val s = sinf(t * 2f + i)
                        k.fs(rgba(140, 220, 235, (.03f + .05f * s * s) * alpha)); k.beginPath(); k.ellipse(x, y, 6f + hashI(i) * 6f, 1.6f, sinf(i.toFloat()) * .4f, 0f, TAU); k.fill()
                    }
                    k.op = Op.OVER
                }
            }
            // eye and the near flipper, pale-edged
            k.fs(rgba(5, 8, 12, .9f)); k.dot(bx[35] - 2f, by[35] - len * .04f, 1.3f)
            k.saved {
                k.translate(fx + 6f, fyy + len * .01f); k.rotate(-.35f - fin)
                k.fs(k.lin(0f, 0f, -len * .3f, len * .1f, 0f to hex(0x2c3d50), .7f to hex(0x6c8496), 1f to hex(0xc4d4dc)))
                k.beginPath(); k.moveTo(0f, -2f); k.quadTo(-len * .14f, len * .02f, -len * .32f, len * .1f)
                for (q in 0 until 4) k.quadTo(-len * (.28f - q * .07f), len * (.085f - q * .012f), -len * (.25f - q * .07f), len * (.075f - q * .015f))
                k.quadTo(-len * .06f, len * .05f, 0f, len * .03f); k.fill()
            }
        }
    }

    private fun paint(k: Sk, t: Float) {
        k.fs(vlin(k, 0f, 650f, 0f to hex(0x2f7590), .14f to hex(0x1a4d6c), .45f to hex(0x0c2a45), 1f to hex(0x020814))); k.fillRect(0f, 0f, MW, MH)
        // the moon through the surface, and its rippling light
        val mx = 196f + sinf(t * .7f) * 3f
        glowAt(k, mx, 30f, 120f, 0xc8f0fa, .35f); glowAt(k, mx, 30f, 26f, 0xf5ffff, .8f + .1f * sinf(t * 3f))
        k.lw = 1f
        for (i in 0 until 14) {
            val y = 6f + i * 5f + sinf(t + i) * 1.5f
            k.ss(rgba(210, 245, 255, .18f - i * .011f)); k.beginPath()
            var x = 0f
            while (x <= 300f) { val yy = y + 2.2f * sinf(x * .05f + t * 1.6f + i * 1.7f) + 1.4f * sinf(x * .13f - t * 2.1f); if (x == 0f) k.moveTo(x, yy) else k.lineTo(x, yy); x += 6f }
            k.stroke()
        }
        k.op = Op.LIGHTER
        for (i in 0 until 7) {
            val a = -.45f + i * .15f + sinf(t * .3f + i) * .03f; val w = 10f + hashI(i) * 14f; val s = sinf(t * .9f + i * 1.7f); val al = .05f + .04f * s * s
            val ex = mx + sinf(a) * 700f; val ey = 30f + cosf(a) * 700f
            k.fs(k.lin(mx, 30f, mx + sinf(a) * 520f, 30f + cosf(a) * 520f, 0f to rgba(190, 240, 250, 0f), .1f to rgba(190, 240, 250, al), 1f to rgba(190, 240, 250, 0f)))
            k.beginPath(); k.moveTo(mx - w * .3f, 30f); k.lineTo(mx + w * .3f, 30f); k.lineTo(ex + w * 2f, ey); k.lineTo(ex - w * 2f, ey); k.fill()
        }
        k.op = Op.OVER
        // the mother and calf cross once a minute
        val u = fmod(t, 60f) / 60f; val x = -170f + u * 640f; val y = 300f + sinf(t * .25f) * 10f
        softOval(k, x + (x - mx) * .35f, y + 120f, 130f, 30f, 0x00060e, .35f)
        // bubbles from the blowhole every 9 s
        val born = floor(t / 9f) * 9f
        for (i in 0 until 16) {
            val age = t - (born + i * .12f); if (age < 0f || age > 7f) continue
            val bxx = x + 70f - 10.7f * age + sinf(age * 3f + i) * 2.5f + (hashI(i) - .5f) * 6f
            val byy = y - 24f - age * 30f - hashD(i * 2f) * 8f; val r = .8f + hashD(i * 3f) * 1.6f + age * .12f
            k.ss(rgba(210, 240, 250, .55f * (1f - age / 7f))); k.lw = .5f; k.beginPath(); k.arc(bxx, byy, r, 0f, TAU); k.stroke()
            k.fs(rgba(255, 255, 255, .5f * (1f - age / 7f))); k.fillRect(bxx - r * .4f, byy - r * .5f, .6f, .6f)
        }
        // a new quote: the whale breathes out, a great burst of bubbles rising silver toward the moon
        if (waking >= 0f) for (i in 0 until 40) {
            val age = waking - i * .035f; if (age < 0f) continue
            val fade = 1f - wakeRamp(waking, 1.6f, 2.6f)
            val bxx = x + 70f - 14f * age + sinf(age * 4f + i) * 4f + (hashI(i + 50) - .5f) * 22f
            val byy = y - 24f - age * 70f * (0.7f + hashD(i * 5f) * .6f); val r = 1f + hashD(i * 3.3f) * 2.6f + age * .5f
            k.ss(rgba(220, 245, 255, .75f * fade)); k.lw = .6f; k.beginPath(); k.arc(bxx, byy, r, 0f, TAU); k.stroke()
            k.fs(rgba(255, 255, 255, .6f * fade)); k.fillRect(bxx - r * .4f, byy - r * .5f, .8f, .8f)
        }
        whale(k, x - 60f, y - 70f, 92f, t + .7f, 1.3f, .38f, false)
        whale(k, x, y, 212f, t, 0f, 1f, true)
        // a small school drifting the other way
        val sx = 330f - fmod(t * 9f, 420f); val sy = 430f + sinf(t * .4f) * 8f
        for (f in fish) {
            val fx = sx + f[0] + sinf(t * .9f + f[2]) * 3f; val fy = sy + f[1] + cosf(t * .7f + f[2]) * 2.5f; val s = sinf(t * 2f + f[2])
            k.fs(rgba(200, 225, 235, .35f + .4f * s * s))
            k.beginPath(); k.moveTo(fx - 3f, fy); k.quadTo(fx, fy - 1.3f, fx + 3f, fy); k.quadTo(fx, fy + 1.3f, fx - 3f, fy); k.fill()
            k.beginPath(); k.moveTo(fx + 2.6f, fy); k.lineTo(fx + 4.6f, fy - 1.2f); k.lineTo(fx + 4.6f, fy + 1.2f); k.fill()
        }
        // the sea floor and its weed (only texture under the tab bar)
        k.fs(hex(0x030a14)); k.beginPath(); k.moveTo(0f, 650f)
        run { var xx = 0f; while (xx <= 300f) { k.lineTo(xx, 560f + 10f * sinf(xx * .03f) + 6f * sinf(xx * .09f + 1f)); xx += 5f } }
        k.lineTo(300f, 650f); k.fill()
        for (i in 0 until 17) {
            val wx = -4f + i * 19f + hashI(i) * 12f; val edge = abs(wx - 150f) / 150f; val h = 34f + 74f * edge * (.55f + .45f * hashD(i * 2.7f)); val c = blend(hex(0x0c2c38), hex(0x174a52), hashD(i * 6.1f))
            val foot = 598f + hashD(i * 9.7f) * 44f
            fun bx(u: Float) = wx + sinf(t * .8f + u * 3.4f + i) * 7f * u
            k.ss(c); k.lw = 1.1f; k.beginPath(); k.moveTo(wx, foot); for (q in 1..10) k.lineTo(bx(q / 10f), foot - h * q / 10f); k.stroke()
            for (q in 2..10) { val u = q / 10f; val sd = if (q % 2 == 0) 1f else -1f; blade(k, bx(u), foot - h * u, 13f * (1.15f - u * .6f), 2.2f, -PIF / 2f + sd * (.75f + .15f * sinf(t + q)), c, 1.25f) }
        }
        // marine snow
        for (s in snow) {
            val sxx = s[0] * 300f + sinf(t * .3f + s[2] * 9f) * 6f; val syy = fmod(fmod(s[1] * 650f - t * (2f + s[2] * 3f), 650f) + 650f, 650f)
            k.fs(rgba(200, 230, 240, .15f + s[2] * .25f)); k.fillRect(sxx, syy, .6f + s[2] * .7f, .6f + s[2] * .7f)
        }
        mockVignette(k, .45f)
    }
}
