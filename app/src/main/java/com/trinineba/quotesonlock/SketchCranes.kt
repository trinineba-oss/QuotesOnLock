package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * "Paper cranes": folded cranes hang on threads in front of a bright, curtained window. Each turns slowly on its
 * thread, one at a time gives a flap of its wings, leaf shadows sway across the sheer curtain and dust turns in
 * the light. The lowest crane hangs well above the tab bar; under it there is only the sill and the floor.
 */
internal class PaperCranesScene : SketchScene() {
    override val still = 2f

    private class Bird(val x: Float, val y: Float, val s: Float, val col: IntArray, val ph: Float)

    private val birds = listOf(
        Bird(74f, 214f, 30f, intArrayOf(244, 236, 222), 0f),
        Bird(206f, 192f, 32f, intArrayOf(176, 198, 178), 1.7f),
        Bird(138f, 300f, 26f, intArrayOf(232, 186, 176), 3.1f),
        Bird(244f, 322f, 22f, intArrayOf(222, 186, 102), 4.4f),
        Bird(92f, 404f, 27f, intArrayOf(150, 172, 198), 2.2f),
        Bird(186f, 430f, 25f, intArrayOf(210, 130, 104), 5.3f),
        Bird(262f, 470f, 19f, intArrayOf(244, 236, 222), .8f),
    )
    private val far = listOf(
        Bird(44f, 300f, 13f, intArrayOf(236, 228, 216), 2.7f),
        Bird(168f, 196f, 12f, intArrayOf(214, 196, 210), 4.1f),
        Bird(226f, 400f, 12f, intArrayOf(200, 214, 200), 1.1f),
    )
    private val bySize = birds.sortedBy { it.s }

    // The crane's eleven paper faces, 3 points of x, y, z each; the wing tips move with the flap.
    private val model = Array(11) { FloatArray(9) }
    private val proj = Array(11) { FloatArray(9) }
    private val depth = FloatArray(11)
    private val shade = FloatArray(11)
    private val order = Array(11) { it }

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun bg(): Layer = cached("bg", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 650f, 0f to hex(0xf1ebe2), 1f to hex(0xe3d9cb))); c.fillRect(0f, 0f, 300f, 650f)
        c.fs(vlin(c, 30f, 520f, 0f to hex(0xfbf8f2), 1f to hex(0xf2ece2))); c.fillRect(22f, 30f, 256f, 490f)
        glowAt(c, 200f, 160f, 260f, 0xfffaeb, .7f)
        c.ss(rgba(160, 140, 120, .12f)); c.lw = 6f
        c.beginPath(); c.moveTo(150f, 30f); c.lineTo(150f, 520f); c.moveTo(22f, 270f); c.lineTo(278f, 270f); c.stroke()
        c.ss(hex(0xe7dfd3)); c.lw = 7f; c.strokeRect(22f, 30f, 256f, 490f)
        c.fs(hex(0xf5f0e7)); c.fillRect(12f, 520f, 276f, 12f); c.fs(rgba(80, 60, 40, .12f)); c.fillRect(12f, 532f, 276f, 4f)
        c.fs(vlin(c, 536f, 650f, 0f to hex(0xddd2c3), 1f to hex(0xcfc2b0))); c.fillRect(0f, 536f, 300f, 114f)
        c.ss(rgba(120, 100, 80, .12f)); c.lw = 1f
        for (i in 0 until 10) c.line(i * 32f, 548f, i * 32f, 650f)
    }

    private fun set(f: FloatArray, vararg v: Float) { for (i in v.indices) f[i] = v[i] }

    private fun build(flap: Float) {
        val wz = cosf(flap) * 1.15f; val wy = -sinf(flap) * 1.15f
        set(model[0], -.42f, 0f, 0f, 0f, .26f, 0f, 0f, .02f, .17f)
        set(model[1], 0f, .26f, 0f, .42f, 0f, 0f, 0f, .02f, .17f)
        set(model[2], -.42f, 0f, 0f, 0f, .26f, 0f, 0f, .02f, -.17f)
        set(model[3], 0f, .26f, 0f, .42f, 0f, 0f, 0f, .02f, -.17f)
        set(model[4], -.12f, .18f, 0f, -.4f, 0f, .07f, -1f, -.86f, 0f)
        set(model[5], -.12f, .18f, 0f, -.4f, 0f, -.07f, -1f, -.86f, 0f)
        set(model[6], -1f, -.86f, 0f, -1.16f, -.7f, 0f, -1f, -.78f, .04f)
        set(model[7], .12f, .18f, 0f, .4f, 0f, .07f, 1f, -.9f, 0f)
        set(model[8], .12f, .18f, 0f, .4f, 0f, -.07f, 1f, -.9f, 0f)
        set(model[9], -.36f, 0f, .03f, .36f, 0f, .03f, .12f, wy, wz)
        set(model[10], -.36f, 0f, -.03f, .36f, 0f, -.03f, .12f, wy, -wz)
    }

    private fun drawCrane(k: Sk, b: Bird, t: Float, shadow: Boolean) {
        // a new quote: every crane turns once round on its thread, beating its wings, one a moment after another
        val lag = fmod(b.ph * 0.37f, 0.5f)
        val yaw = b.ph + sinf(t * .22f + b.ph) * .9f + t * .05f + TAU * wakeRamp(waking, lag, 2.1f + lag * 0.5f); val pitch = .28f
        val cyc = 11f; val idx = (floor(t / cyc).toInt() % birds.size + birds.size) % birds.size; val fp = fmod(t, cyc)
        var flap = .32f + sinf(t * .5f + b.ph) * .04f
        if (birds[idx] === b && fp < 2.4f) flap += sinf(fp / 2.4f * TAU - PIF / 2f) * .45f + .45f * sinf(fp / 2.4f * PIF)
        val wf = waking - lag
        if (wf in 0f..2f) flap += .5f * sinf(wf / 2f * PIF) * (0.5f + 0.5f * sinf(wf * 7f))
        val cy = cosf(yaw); val sy = sinf(yaw); val cp = cosf(pitch); val sp = sinf(pitch)
        val sway = sinf(t * .6f + b.ph) * 2f
        k.save()
        if (shadow) k.translate(14f, 10f)
        // the thread
        k.ss(if (shadow) rgba(80, 60, 40, .1f) else rgba(110, 95, 80, .45f)); k.lw = .5f
        k.line(b.x + sway * .2f, 0f, b.x + sway, b.y - .05f * b.s)
        if (!shadow) { k.fs(rgba(190, 150, 90, .8f)); k.dot(b.x + sway * .97f, b.y - b.s * 1.1f, 1.3f) }
        build(flap)
        for (i in 0 until 11) {
            val f = model[i]; val p = proj[i]
            for (j in 0 until 3) {
                val x = f[j * 3]; val y = f[j * 3 + 1]; val z = f[j * 3 + 2]
                val x1 = x * cy + z * sy; val z1 = -x * sy + z * cy
                val y1 = y * cp - z1 * sp; val z2 = y * sp + z1 * cp
                p[j * 3] = b.x + sway + x1 * b.s * 1.35f; p[j * 3 + 1] = b.y + y1 * b.s * 1.35f; p[j * 3 + 2] = z2
            }
            depth[i] = (p[2] + p[5] + p[8]) / 3f
            val ux = f[3] - f[0]; val uy = f[4] - f[1]; val uz = f[5] - f[2]
            val vx = f[6] - f[0]; val vy = f[7] - f[1]; val vz = f[8] - f[2]
            var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
            val n = sqrt(nx * nx + ny * ny + nz * nz).let { if (it == 0f) 1f else it }
            nx /= n; ny /= n; nz /= n
            val rx = nx * cy + nz * sy; val rz = -nx * sy + nz * cy
            shade[i] = .62f + .4f * abs(rx * .45f - ny * .55f + rz * .7f)
        }
        order.sortBy { depth[it] }
        for (i in order) {
            val p = proj[i]
            k.beginPath(); k.moveTo(p[0], p[1]); k.lineTo(p[3], p[4]); k.lineTo(p[6], p[7]); k.closePath()
            if (shadow) {
                k.fs(rgba(90, 70, 50, .07f)); k.fill()
            } else {
                val s = shade[i]; val c = b.col
                fun ch(v: Int, m: Float) = min(255, (v * s * m).roundToInt())
                k.fs(k.lin(p[0], p[1], p[6], p[7], 0f to rgb(ch(c[0], 1.06f), ch(c[1], 1.06f), ch(c[2], 1.06f)), 1f to rgb(ch(c[0], .9f), ch(c[1], .9f), ch(c[2], .9f))))
                k.fill()
                k.ss(rgba(ch(c[0], .75f), ch(c[1], .75f), ch(c[2], .75f), .6f)); k.lw = .4f; k.stroke()
            }
        }
        k.restore()
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(bg(), 0f, 0f, MW, MH)
        // sheer curtain folds breathing in the draft
        for (i in 0 until 14) {
            val x = 26f + i * 19f + sinf(t * .4f + i * .7f) * 3f
            k.fs(k.lin(x - 8f, 0f, x + 8f, 0f, 0f to rgba(255, 255, 255, 0f), .5f to rgba(255, 255, 255, .35f), 1f to rgba(255, 255, 255, 0f)))
            k.fillRect(x - 8f, 34f, 16f, 484f)
        }
        // leaf shadows from a tree outside, swaying across the curtain (soft gradients stand in for the blur)
        k.saved {
            k.beginPath(); k.rect(22f, 30f, 256f, 490f); k.clip()
            for (i in 0 until 34) {
                val bx = 170f + hashD(i * 2.2f) * 140f + sinf(t * .5f + hashI(i) * 3f) * 6f
                val by = 40f + hashD(i * 5.1f) * 260f + sinf(t * .4f + i) * 4f
                val rx = 10f + hashD(i * 3f) * 10f; val ry = 5f + hashD(i * 4f) * 5f
                k.saved {
                    k.translate(bx, by); k.rotate(hashD(i * 9f) * 3f)
                    softOval(k, 0f, 0f, rx + 7f, ry + 7f, 0x6e785a, .13f)
                }
            }
            k.cap = android.graphics.Paint.Cap.ROUND
            val bend = sinf(t * .4f) * 3f
            for ((w, a) in listOf(16f to .025f, 9f to .035f, 4f to .04f)) {
                k.ss(rgba(100, 95, 80, a)); k.lw = w
                k.beginPath(); k.moveTo(300f, 120f); k.quadTo(240f, 150f + bend, 190f, 230f); k.stroke()
            }
        }
        for (b in birds) drawCrane(k, b, t, true)
        k.saveLayer(.55f)
        for (b in far) drawCrane(k, b, t, false)
        k.restore()
        for (b in bySize) drawCrane(k, b, t, false)
        // dust turning in the light
        for (i in 0 until 40) {
            val x = 30f + fmod(hashD(i * 3.1f) * 240f + t * (1.5f + hashI(i) * 2f), 240f)
            val y = 60f + fmod(hashD(i * 6.7f) * 440f - t * (1f + hashD(i * 2f) * 1.5f) + 4400f, 440f)
            val tw = sinf(t * .7f + i)
            k.fs(rgba(200, 170, 120, .15f + .2f * tw * tw)); k.fillRect(x, y, .8f, .8f)
        }
        glowAt(k, 210f, 140f, 200f, 0xfff8e6, .18f)
    }
}
