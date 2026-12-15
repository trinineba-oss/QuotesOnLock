package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min

/**
 * "Wuthering moors": wind over the heather at dusk. Clouds race across, a gnarled tree and the grass lean with every
 * gust, birds ride the wind, sheep graze by a dry-stone wall, and smoke tears sideways from the chimney of a lonely
 * stone house with one lit window.
 */
internal class MoorsScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = moorsWake(k, u)

    override val still = 6f

    private fun ridge(base: Float, amp: Float, seed: Int, f: Float): SPath {
        val r = Rnd(seed)
        val ph0 = r.f() * 6f
        val ph1 = r.f() * 6f
        val p = SPath()
        p.moveTo(-50f, SH)
        var x = -50f
        while (x <= SW + 50f) { p.lineTo(x, base - amp * (0.6f * sinf(x * f + ph0) + 0.4f * sinf(x * f * 2.7f + ph1))); x += 12f }
        p.lineTo(SW + 50f, SH); p.close()
        return p
    }

    private class Cloud(val i: Int, val y: Float, val sp: Float, val ph: Float)

    private val clouds = listOf(Cloud(0, 180f, 70f, 0f), Cloud(1, 520f, 110f, 400f), Cloud(2, 620f, 50f, 800f))
    private val cloudTop = intArrayOf(rgba(80, 60, 90, .85f), rgba(110, 80, 100, .8f), rgba(60, 50, 80, .9f))
    private val cloudBot = intArrayOf(rgba(200, 120, 110, .75f), rgba(230, 150, 120, .7f), rgba(150, 90, 110, .8f))

    private fun cloud(i: Int): Layer = cached("cloud$i", 900f, 300f, 0.5f) { k ->
        val r = Rnd(40 + i)
        val w = 900f
        val h = 300f
        k.blurred(16f) {
            k.alpha = 0.6f
            for (j in 0 until 22) {
                val x = w * 0.22f + r.f() * w * 0.56f
                val y = h * 0.42f + r.f() * h * 0.16f
                val rr = h * (0.1f + r.f() * 0.1f)
                k.fs(k.lin(0f, y - rr * 0.7f, 0f, y + rr * 0.7f, 0f to cloudTop[i], 1f to cloudBot[i])); ell(k, x, y, rr * 2.4f, rr * 0.7f)
            }
        }
    }

    private class Grass(val x: Float, val y: Float, val h: Float, val ph: Float)

    private var grass: List<Grass> = emptyList()

    // the hills and the house sit high, above where the quote card goes; the tree stands low, below it
    private val R = 350f

    private fun back(k: Sk) {
        val r = Rnd(13)
        k.fs(k.lin(0f, 0f, 0f, 1400f - R, 0f to hex(0x1e1c34), 0.45f to hex(0x4a3a58), 0.75f to hex(0xa0606a), 1f to hex(0xe09a68))); k.fillRect(0f, 0f, SW, 1400f)
        glow(k, 300f, 1300f - R, 500f, rgb(255, 200, 140), 0.55f)
        for (i in 0 until 120) { val y = r.f() * 600f; k.fs(rgba(255, 250, 240, (1f - y / 600f) * (0.3f + r.f() * 0.6f))); val x = r.f() * SW; k.dot(x, y, r.f() * 1.8f + 0.4f) }
        k.saved { k.op = Op.LIGHTER; glow(k, 830f, 260f, 160f, rgb(255, 240, 210), 0.25f) }
        // a thin crescent moon
        val m = Sk.layer(120f, 120f, min(1f, px)) { mc -> mc.fs(hex(0xfbf0d6)); mc.dot(60f, 60f, 44f); mc.op = Op.DST_OUT; mc.dot(80f, 48f, 42f) }
        k.draw(m, 770f, 200f)
        k.save(); k.translate(0f, -R)
        val far = ridge(1300f, 60f, 3, 0.004f)
        val mid = ridge(1480f, 110f, 7, 0.003f)
        val near = ridge(1820f, 90f, 11, 0.0026f)
        k.fs(hex(0x4a4058)); k.fill(far); k.fs(k.lin(0f, 1250f, 0f, 1700f, 0f to hex(0x3a2e46), 1f to hex(0x2a2236))); k.fill(mid)
        // the house on the hill: dark stone, one lit window
        k.fs(hex(0x1e1824)); k.fillRect(700f, 1290f, 190f, 110f); k.beginPath(); k.moveTo(690f, 1295f); k.lineTo(795f, 1225f); k.lineTo(900f, 1295f); k.fill(); k.fillRect(850f, 1220f, 24f, 60f)
        k.fillRect(640f, 1340f, 70f, 60f); k.beginPath(); k.moveTo(634f, 1345f); k.lineTo(675f, 1315f); k.lineTo(716f, 1345f); k.fill()
        k.fs(hex(0xffc070)); k.fillRect(745f, 1325f, 22f, 28f); k.fs(rgba(255, 192, 112, .6f)); k.fillRect(820f, 1330f, 18f, 22f)
        k.saved { k.op = Op.LIGHTER; glow(k, 756f, 1340f, 60f, rgb(255, 190, 110), 0.4f) }
        // a dry-stone wall running down the hill, and a track winding up to the house
        k.ss(hex(0x1a1520)); k.lw = 8f; k.beginPath(); k.moveTo(0f, 1520f); k.bezTo(250f, 1480f, 450f, 1430f, 640f, 1395f); k.stroke()
        k.ss(rgba(150, 120, 110, .35f)); k.lw = 10f; k.beginPath(); k.moveTo(420f, 1560f); k.bezTo(520f, 1500f, 560f, 1450f, 700f, 1400f); k.stroke()
        k.restore()
        // heather on the near hill
        k.fs(k.lin(0f, 1700f, 0f, SH, 0f to hex(0x3a2440), 1f to hex(0x140c16))); k.fill(near)
        for (i in 0 until 2600) {
            val x = r.f() * SW
            val y = 1760f + r.f() * 580f
            k.fs(rgbaf(150f + r.f() * 60f, 70f + r.f() * 40f, 150f + r.f() * 50f, 0.25f + r.f() * 0.4f)); k.dot(x, y, 2f + r.f() * 4f * (y - 1700f) / 600f)
        }
        for (i in 0 until 60) {
            val x = r.f() * SW
            val y = 1860f + r.f() * 480f
            val s2 = 0.5f + (y - 1800f) / 500f
            for (j in 0 until 18) {
                k.fs(rgbaf(140f + r.f() * 70f, 60f + r.f() * 40f, 140f + r.f() * 60f, 0.5f + r.f() * 0.4f))
                val dx = (r.f() - 0.5f) * 70f * s2
                val dy = (r.f() - 0.5f) * 30f * s2
                k.dot(x + dx, y + dy, (3f + r.f() * 5f) * s2)
            }
        }
        // (the sketch made its cloud pictures here, from their own seeds, before laying out the grass)
        grass = List(220) { Grass(r.f() * SW, 1880f + r.f() * 470f, 40f + r.f() * 90f, r.f() * 6f) }
    }

    private val sheep = arrayOf(floatArrayOf(150f, 1466f, 0f, 0f), floatArrayOf(320f, 1498f, 2f, 0f), floatArrayOf(450f, 1404f, 4f, 1f), floatArrayOf(575f, 1436f, 1f, 0f), floatArrayOf(60f, 1540f, 3f, 0f))

    override fun draw(k: Sk, t: Float) {
        val b = cached("back", SW, SH) { back(it) }
        k.drawPart(b, 0f, 0f, SW, 1400f - R, 0f, 0f, SW, 1400f - R)
        // clouds racing across on the wind
        for (cl in clouds) { val l = cloud(cl.i); for (j in 0 until 2) { val x = fmod(t * cl.sp + cl.ph + j * 1000f, 2000f) - 900f; k.draw(l, x, cl.y) } }
        k.drawPart(b, 0f, 885f, SW, SH - 885f, 0f, 885f, SW, SH - 885f)
        // mist lying between the hills, drifting
        for (i in 0 until 5) {
            val x = fmod(t * (10f + i * 3f) + i * 330f, 1600f) - 400f
            val y = 1360f - R + (i % 3) * 70f
            k.saved {
                k.translate(x, y); k.scale(1f, 0.16f); k.translate(-x, -y)
                k.fs(k.rad(x, y, 10f, 420f, 0f to rgba(200, 170, 190, .22f), 1f to rgba(200, 170, 190, 0f))); k.dot(x, y, 420f)
            }
        }
        // the lit window flickers like a fire inside
        k.fs(rgba(255, 200, 120, 0.3f * sinf(t * 5f) * sinf(t * 2.3f))); k.fillRect(745f, 1325f - R, 22f, 28f)
        // smoke from the chimney, torn sideways by the wind
        for (i in 0 until 12) {
            val p = fmod(t * 0.35f + i / 12f, 1f)
            k.fs(rgba(150, 130, 150, 0.25f * (1f - p))); ell(k, 862f + p * 260f, 1215f - R - p * 90f + sinf(t * 2f + i) * 6f, 14f + p * 40f, 8f + p * 14f, -0.2f)
        }
        // birds riding the wind
        k.ss(rgba(20, 15, 25, .8f)); k.lw = 3f; k.cap = Paint.Cap.BUTT
        for (i in 0 until 4) {
            val x = fmod(t * 90f + i * 140f, 1500f) - 200f
            val y = 700f + i * 50f + sinf(t * 1.5f + i) * 20f
            val f = sinf(t * 7f + i) * 8f
            k.beginPath(); k.moveTo(x - 16f, y - f); k.quadTo(x - 6f, y - 4f, x, y); k.quadTo(x + 6f, y - 4f, x + 16f, y - f); k.stroke()
        }
        // a few sheep grazing up by the wall, heads dipping, one wandering
        for (s in sheep) {
            val wnd = s[3] > 0f
            val x = s[0] + (if (wnd) sinf(t * 0.05f) * 60f else 0f)
            val dir = if (wnd && cosf(t * 0.05f) < 0f) -1f else 1f
            val hd = max(0f, sinf(t * 0.7f + s[2])) * 8f
            k.saved {
                k.translate(x, s[1] - R); k.scale(dir, 1f); k.fs(hex(0x16121a)); k.fillRect(-14f, -4f, 4f, 12f); k.fillRect(10f, -4f, 4f, 12f); k.fillRect(-6f, -4f, 4f, 12f); k.fillRect(4f, -4f, 4f, 12f)
                k.fs(hex(0xb4a4a8)); k.oval(0f, -12f, 24f, 14f); k.fs(rgba(255, 190, 150, .35f)); k.oval(-4f, -18f, 16f, 6f)
                k.fs(hex(0x16121a)); ell(k, 26f, -16f + hd, 7f, 10f, 0.5f)
            }
        }
        // the windswept tree, leaning away from the wind
        val sw = sinf(t * 1.3f) * 0.03f + sinf(t * 3.1f) * 0.012f
        k.saved {
            k.translate(200f, 2080f); k.scale(0.8f); k.rotate(sw); k.ss(hex(0x120c14)); k.cap = Paint.Cap.ROUND
            val tr = Rnd(5)
            fun br(x: Float, y: Float, len: Float, a: Float, w: Float, d: Int) {
                if (d > 8 || len < 8f) return
                val bend = 0.25f * (d / 8f)
                val x2 = x + cosf(a + bend) * len
                val y2 = y + sinf(a + bend) * len
                k.lw = w; k.beginPath(); k.moveTo(x, y); k.quadTo(x + cosf(a) * len * 0.5f, y + sinf(a) * len * 0.5f, x2, y2); k.stroke()
                val k1 = 0.66f + tr.f() * 0.14f
                val k2 = 0.55f + tr.f() * 0.15f
                br(x2, y2, len * k1, a + 0.28f + tr.f() * 0.2f + sw * (2 + d), w * 0.7f, d + 1)
                br(x2, y2, len * k2, a - 0.32f - tr.f() * 0.2f + sw * (2 + d), w * 0.62f, d + 1)
                if (d > 2 && tr.f() < 0.5f) br(x2, y2, len * 0.45f, a + 0.05f, w * 0.5f, d + 2)
            }
            k.fs(hex(0x120c14)); k.beginPath(); k.moveTo(-30f, 10f); k.quadTo(-10f, -40f, 0f, 0f); k.quadTo(20f, -30f, 40f, 10f); k.fill()
            br(0f, 0f, 230f, -1.3f, 40f, 0)
        }
        // grass and heather stalks bending in the gusts
        val gust = 0.5f + 0.5f * sinf(t * 0.8f)
        k.ss(rgba(90, 70, 80, .9f)); k.lw = 3f; k.cap = Paint.Cap.BUTT; k.beginPath()
        for (g in grass) {
            val bend = (0.25f + 0.35f * gust) + 0.08f * sinf(t * 4f + g.ph + g.x * 0.01f)
            k.moveTo(g.x, g.y); k.quadTo(g.x + g.h * bend * 0.4f, g.y - g.h * 0.6f, g.x + g.h * bend, g.y - g.h * (1f - bend * 0.3f))
        }
        k.stroke()
        // tall heather sprigs right in front, swaying hard
        for (i in 0 until 9) {
            val x = 40f + i * 125f
            val base = SH + 20f
            val h = 300f + (i % 3) * 80f
            val bend = (0.25f + 0.3f * gust) + 0.06f * sinf(t * 3f + i)
            k.ss(hex(0x1e1220)); k.lw = 6f; k.beginPath(); k.moveTo(x, base); k.quadTo(x + h * bend * 0.3f, base - h * 0.6f, x + h * bend * 0.8f, base - h); k.stroke()
            for (j in 0 until 9) {
                val u = 0.45f + j / 16f
                val px = x + h * bend * 0.8f * u * u
                val py = base - h * u
                k.fs(if (j % 2 == 1) hex(0xa0509a) else hex(0xc070b0)); k.beginPath(); k.ellipse(px + 8f, py, 9f, 6f, 0.4f, 0f, 7f); k.ellipse(px - 8f, py + 6f, 8f, 5f, -0.4f, 0f, 7f); k.fill()
            }
        }
        vignette(k, 0.4f)
    }
}
