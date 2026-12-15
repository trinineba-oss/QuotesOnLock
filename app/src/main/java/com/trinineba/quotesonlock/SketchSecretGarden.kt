package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * "The secret garden": an old brick wall thick with ivy and climbing roses, and a door in it that slowly swings open
 * onto a sunlit garden, rests, and drifts shut again. Trees beyond the wall, a robin hopping along the top, bees,
 * butterflies, a watering can and spade by the path, a sundial on the lawn and petals drifting down.
 */
internal class SecretGardenScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = secretGardenWake(k, u)

    override val still = 10f

    // the door sits low in the wall, below where the quote card goes; the whole garden is lifted by [LIFT] so the
    // lawn and what stands on it clear the tab bar
    private val LIFT = 110f
    private val dx0 = 390f
    private val dx1 = 690f
    private val dy0 = 1520f
    private val dy1 = 1990f

    private fun doorPath(k: Sk, x0: Float, x1: Float, y0: Float, y1: Float) {
        val r = (x1 - x0) / 2f
        k.beginPath(); k.moveTo(x0, y1); k.lineTo(x0, y0 + r); k.arc((x0 + x1) / 2f, y0 + r, r, PIF, 0f); k.lineTo(x1, y1); k.closePath()
    }

    private val roseCols = intArrayOf(hex(0xe8607a), hex(0xf4a0b4), hex(0xd8344a), hex(0xfff0f0))

    /** The garden beyond the door: sunlit roses and a path. */
    private fun beyond(b: Sk, r: Rnd) {
        b.fs(b.lin(0f, dy0, 0f, dy1, 0f to hex(0xfff6d8), 0.4f to hex(0xcfe6a0), 1f to hex(0x6a9a4a))); b.fillRect(dx0, dy0, dx1 - dx0, dy1 - dy0)
        b.fs(hex(0xe8d8b0)); b.beginPath(); b.moveTo(500f, dy1); b.lineTo(580f, dy1); b.lineTo(552f, 1700f); b.lineTo(530f, 1700f); b.fill()
        val greens = intArrayOf(hex(0x3a7a3a), hex(0x4a8a3a), hex(0x2a6a2a))
        for (i in 0 until 140) {
            val x = dx0 + r.f() * (dx1 - dx0)
            val y = 1660f + r.f() * 310f
            val sz = 6f + (y - 1660f) / 20f
            b.fs(greens[i % 3]); b.dot(x, y, sz * 1.4f)
            if (r.f() < 0.5f) { b.fs(roseCols[(r.f() * 4f).toInt()]); b.dot(x, y - sz, sz * 0.9f); b.fs(rgba(120, 20, 40, .35f)); b.dot(x, y - sz, sz * 0.35f) }
        }
    }

    private class Leaf(val x: Float, val y: Float, val s: Float, val a: Float, val v: Float)

    private var ivy: List<Leaf> = emptyList()

    private fun leaf(k: Sk, x: Float, y: Float, s: Float, a: Float) = k.saved {
        k.translate(x, y); k.rotate(a); k.scale(s, s)
        k.beginPath(); k.moveTo(0f, -14f); k.quadTo(12f, -12f, 14f, 0f); k.quadTo(6f, 4f, 0f, 14f); k.quadTo(-6f, 4f, -14f, 0f); k.quadTo(-12f, -12f, 0f, -14f); k.fill()
    }

    private fun front(k: Sk) {
        // the sketch drew the garden beyond first from the same run of random numbers: run through it again
        val r = Rnd(41)
        for (i in 0 until 140) { r.f(); r.f(); if (r.f() < 0.5f) r.f() }
        // sky
        k.fs(k.lin(0f, 0f, 0f, 800f, 0f to hex(0x9cc4e0), 1f to hex(0xf4e8cc))); k.fillRect(0f, 0f, SW, 800f)
        glow(k, 860f, 220f, 520f, rgb(255, 245, 210), 0.8f)
        k.blurred(14f) { k.fs(rgba(255, 255, 255, .5f)); for (i in 0 until 5) k.oval(150f + i * 220f, 300f + (i % 2) * 90f, 160f, 34f) }
        // trees beyond the wall: a hazy far row, two poplars, a broad oak and an apple tree in blossom
        fun blob(x: Float, y: Float, rad: Float, n: Int, cols: IntArray, sp: Float) {
            for (i in 0 until n) {
                val a = r.f() * 6.28f
                val d = sqrt(r.f()) * rad
                k.fs(cols[(r.f() * cols.size).toInt()]); k.dot(x + cosf(a) * d, y + sinf(a) * d * 0.8f, sp * (0.6f + r.f() * 0.6f))
            }
        }
        for (i in 0 until 12) blob(i * 100f, 660f + r.f() * 20f, 80f, 14, intArrayOf(hex(0x8aa890), hex(0x9ab4a0), hex(0x7e9e88)), 50f)
        val pop = intArrayOf(hex(0x4a7a40), hex(0x5a8a48), hex(0x3e6a36))
        for ((x, top) in listOf(140f to 330f, 1000f to 380f)) {
            k.fs(hex(0x3a2a1a)); k.fillRect(x - 6f, top + 200f, 12f, 500f)
            for (i in 0 until 70) {
                val yy = top + r.f() * (700f - top)
                val w = 50f * sinf(PIF * min(1f, (yy - top) / (700f - top) * 1.2f)) + 10f
                k.fs(pop[i % 3]); val ex = x + (r.f() - 0.5f) * w; k.oval(ex, yy, 18f + r.f() * 12f, 26f)
            }
        }
        k.fs(hex(0x4a3424)); k.beginPath(); k.moveTo(330f, 720f); k.quadTo(350f, 560f, 300f, 470f); k.lineTo(330f, 470f); k.quadTo(380f, 560f, 370f, 720f); k.fill()
        blob(340f, 470f, 170f, 120, intArrayOf(hex(0x4e7e3e), hex(0x5e9048), hex(0x406e34), hex(0x6e9e52)), 42f); blob(300f, 430f, 90f, 40, intArrayOf(hex(0x7eae5e), hex(0x8abe68)), 26f)
        k.fs(hex(0x5a4030)); k.fillRect(746f, 560f, 14f, 160f); blob(752f, 540f, 110f, 80, intArrayOf(hex(0x6e9a52), hex(0x5e8a46)), 34f); blob(752f, 530f, 110f, 70, intArrayOf(hex(0xf8e0e6), hex(0xf4c4d0), hex(0xfff4f6)), 10f)
        for (i in 0 until 10) blob(i * 120f + 40f, 700f, 60f, 10, intArrayOf(hex(0x5a8a4a), hex(0x4e7a40)), 40f)
        // the wall
        k.fs(hex(0x5a3a2c)); k.fillRect(0f, 730f, SW, 1280f) // mortar behind the bricks
        k.fs(hex(0x8a6a5a)); k.fillRect(0f, 690f, SW, 40f); k.fs(rgba(0, 0, 0, .2f)); k.fillRect(0f, 730f, SW, 10f)
        run {
            var y = 740f; var row = 0
            while (y < 2010f) {
                var x = -(row % 2) * 60f
                while (x < SW) { val v = r.f(); k.fs(rgbf(150f + v * 50f, 80f + v * 30f, 60f + v * 20f)); k.fillRect(x + 3f, y + 3f, 114f, 38f); k.fs(rgba(0, 0, 0, .08f)); k.fillRect(x + 3f, y + 32f, 114f, 9f); x += 120f }
                y += 44f; row++
            }
        }
        k.saved { k.op = Op.DST_OUT; k.fs(hex(0x000000)); doorPath(k, dx0, dx1, dy0, dy1); k.fill() }
        k.ss(hex(0xb8a888)); k.lw = 34f; doorPath(k, dx0 - 17f, dx1 + 17f, dy0 - 17f, dy1); k.stroke()
        k.ss(rgba(0, 0, 0, .25f)); k.lw = 2f
        run {
            val cx = (dx0 + dx1) / 2f; val rr = (dx1 - dx0) / 2f; val cy = dy0 + rr
            var a = PIF
            while (a <= 2f * PIF + 0.01f) { k.line(cx + cosf(a) * rr, cy + sinf(a) * rr, cx + cosf(a) * (rr + 34f), cy + sinf(a) * (rr + 34f)); a += PIF / 7f }
        }
        // ivy: falling in curtains from the top of the wall, thinner around the door
        val leaves = ArrayList<Leaf>()
        for (i in 0 until 24) {
            val x0 = r.f() * SW
            val len = 250f + r.f() * 1000f
            if (x0 > dx0 - 40f && x0 < dx1 + 40f) continue
            var x = x0
            var y = 710f
            while (y < 710f + len) {
                x += (r.f() - 0.5f) * 10f
                for (j in 0 until 2) { val lx = x + (r.f() - 0.5f) * 44f; val ly = y + (r.f() - 0.5f) * 20f; leaves.add(Leaf(lx, ly, 1f + r.f() * 1.1f, r.f() * 6.28f, r.f())) }
                y += 16f
            }
        }
        for (i in 0 until 160) leaves.add(Leaf(dx0 - 80f + r.f() * (dx1 - dx0 + 160f), 700f + r.f() * 300f, 1f + r.f(), r.f() * 6.28f, r.f()))
        for (l in leaves) { k.fs(rgbf(30f + l.v * 50f, 80f + l.v * 70f, 30f + l.v * 30f)); leaf(k, l.x, l.y, l.s, l.a) }
        ivy = leaves.filterIndexed { i, _ -> i % 9 == 0 }
        // climbing roses trained along the wall
        val climb = intArrayOf(hex(0xe8607a), hex(0xf4a0b4), hex(0xd8344a))
        for (sx in floatArrayOf(60f, 200f, 790f, 930f)) {
            var x = sx
            var y = 1990f
            k.ss(hex(0x4a3a24)); k.lw = 6f; k.beginPath(); k.moveTo(x, y)
            val pts = ArrayList<Pair<Float, Float>>()
            for (i in 0 until 14) { x += (r.f() - 0.5f) * 120f; x = clampf(x, sx - 120f, sx + 120f); y -= 70f + r.f() * 30f; k.lineTo(x, y); pts.add(x to y) }
            k.stroke()
            for ((px, py) in pts) for (j in 0 until 3) {
                val lx = px + (r.f() - 0.5f) * 80f
                val ly = py + (r.f() - 0.5f) * 60f
                k.fs(hex(0x3a6a30)); ell(k, lx, ly, 14f, 8f, r.f() * 3f)
                if (r.f() < 0.55f) {
                    val rr = 14f + r.f() * 10f
                    k.fs(climb[(r.f() * 3f).toInt()]); k.dot(lx, ly, rr)
                    k.ss(rgba(120, 20, 40, .35f)); k.lw = 2f; k.beginPath(); k.arc(lx, ly, rr * 0.55f, 0f, 5f); k.stroke(); k.beginPath(); k.arc(lx + 2f, ly - 1f, rr * 0.25f, 0f, 6f); k.stroke()
                }
            }
        }
        // grass, a stone path and flowers at the foot of the wall
        k.fs(k.lin(0f, 1990f, 0f, SH, 0f to hex(0x6a9a4a), 1f to hex(0x3a6a2a))); k.fillRect(0f, 1990f, SW, SH - 1990f)
        k.fs(hex(0xc8b898)); for (i in 0 until 6) { val y = 2010f + i * 56f; val w = 120f + i * 30f; k.oval(540f + sinf(i.toFloat()) * 20f, y, w / 2f, 18f + i * 3f) }
        k.lw = 2f
        for (i in 0 until 600) {
            val x = r.f() * SW
            val y = 1990f + r.f() * 350f
            if (abs(x - 540f) < 80f + (y - 1990f) * 0.3f) continue
            k.ss(rgbaf(40f + r.f() * 40f, 100f + r.f() * 60f, 40f, .8f)); val ex = x + (r.f() - 0.5f) * 10f; k.line(x, y, ex, y - 14f - r.f() * 24f)
        }
        for (i in 0 until 70) {
            val x = r.f() * SW
            val y = 2000f + r.f() * 330f
            if (abs(x - 540f) < 120f) continue
            k.fs(if (r.f() < 0.5f) hex(0xfff8e0) else hex(0x8aa0e0)); k.dot(x, y, 5f + r.f() * 4f); k.fs(hex(0xe8c040)); k.dot(x, y, 2f)
        }
        // a watering can and a spade, left by the path
        k.saved {
            k.translate(210f, 2030f); k.fs(hex(0x5a7a7a)); k.beginPath(); k.moveTo(-70f, 70f); k.lineTo(-60f, -40f); k.lineTo(60f, -40f); k.lineTo(70f, 70f); k.closePath(); k.fill(); k.fs(hex(0x6e9090)); k.fillRect(-60f, -46f, 120f, 12f)
            k.ss(hex(0x5a7a7a)); k.lw = 10f; k.beginPath(); k.arc(0f, -40f, 46f, PIF, 0f); k.stroke(); k.lw = 14f; k.line(60f, 40f, 150f, -50f); k.fs(hex(0x4a6a6a)); ell(k, 156f, -56f, 20f, 10f, -0.8f)
            k.fs(rgba(255, 255, 255, .18f)); k.fillRect(-48f, -30f, 12f, 90f); k.fs(rgba(0, 0, 0, .2f)); k.oval(10f, 74f, 90f, 12f)
        }
        k.saved {
            k.translate(900f, 2050f); k.rotate(0.12f); k.fs(hex(0x7a5a3a)); k.fillRect(-7f, -300f, 14f, 230f)
            k.ss(hex(0x7a5a3a)); k.lw = 10f; k.beginPath(); k.moveTo(-26f, -310f); k.lineTo(26f, -310f); k.moveTo(-20f, -310f); k.lineTo(-7f, -290f); k.moveTo(20f, -310f); k.lineTo(7f, -290f); k.stroke()
            k.fs(hex(0x8a8e90)); k.beginPath(); k.moveTo(-36f, -80f); k.lineTo(36f, -80f); k.lineTo(32f, 20f); k.quadTo(0f, 50f, -32f, 20f); k.closePath(); k.fill()
            k.fs(rgba(255, 255, 255, .25f)); k.fillRect(-28f, -74f, 8f, 80f); k.fs(hex(0x5a3a24)); k.oval(0f, 22f, 26f, 10f)
        }
        // a stone sundial on the lawn
        k.fs(rgba(0, 0, 0, .2f)); k.oval(780f, 2110f, 70f, 12f); k.fs(hex(0xb8ac98)); k.fillRect(730f, 2090f, 100f, 20f)
        k.beginPath(); k.moveTo(752f, 2090f); k.quadTo(764f, 2010f, 750f, 1950f); k.lineTo(810f, 1950f); k.quadTo(796f, 2010f, 808f, 2090f); k.fill()
        k.fs(hex(0xcfc4b0)); k.oval(780f, 1946f, 64f, 16f); k.fs(hex(0x9a8a5a)); k.beginPath(); k.moveTo(768f, 1946f); k.lineTo(792f, 1946f); k.lineTo(770f, 1914f); k.fill()
        k.fs(rgba(60, 50, 30, .5f)); for (i in 0 until 12) { val a = i / 12f * 6.28f; k.fillRect(780f + cosf(a) * 52f, 1946f + sinf(a) * 12f, 2f, 2f) }
    }

    private val spots = floatArrayOf(200f, 330f, 470f, 760f, 900f)
    private val bflyCols = intArrayOf(hex(0xf4b23a), hex(0xf8f0e0), hex(0x7aa8e8), hex(0xf4b23a))

    override fun draw(k: Sk, t: Float) {
        val bl = cached("beyond", SW, SH) { beyond(it, Rnd(41)) }
        val fr = cached("front", SW, SH) { front(it) }
        // the door opens slowly, rests open, then drifts shut again: a 24 second cycle
        val q = fmod(t, 24f)
        // a new quote: the door swings a little further open, then back
        val open = min(1f, (if (q < 7f) ease(q / 7f) else if (q < 17f) 1f else 1f - ease((q - 17f) / 7f)) + 0.45f * wakeBell(waking, 0.05f, 2.5f))
        val amt = open * 0.82f
        // the lawn carries on below the lifted garden
        k.fs(hex(0x3a6a2a)); k.fillRect(0f, SH - LIFT - 2f, SW, LIFT + 2f)
        k.saved {
            k.translate(0f, -LIFT)
            k.fs(hex(0x2a1a10)); k.fillRect(dx0, dy0, dx1 - dx0, dy1 - dy0)
            k.saved {
                doorPath(k, dx0, dx1, dy0, dy1); k.clip(); k.alpha = 0.25f + 0.75f * min(1f, open * 2f); k.draw(bl, 0f, 0f); k.alpha = 1f
                // sunlight pouring through the opening
                k.op = Op.LIGHTER; glow(k, 540f, 1720f, 420f, rgb(255, 240, 200), 0.35f * open)
            }
            // the door itself, hinged on the left, turning towards us as it opens
            val dw = (dx1 - dx0) * (1f - amt)
            val skew = 50f * amt
            k.saved {
                doorPath(k, dx0, dx1, dy0, dy1); k.clip()
                k.beginPath(); k.moveTo(dx0, dy1); k.lineTo(dx0, dy0 + 120f); k.quadTo(dx0 + dw * 0.1f, dy0 - 10f - skew, dx0 + dw * 0.5f, dy0 - skew * 0.6f); k.quadTo(dx0 + dw * 0.95f, dy0 - skew * 0.2f + 20f, dx0 + dw, dy0 + 160f - skew); k.lineTo(dx0 + dw, dy1 + skew * 0.6f); k.closePath()
                k.fs(k.lin(dx0, 0f, dx0 + max1(dw), 0f, 0f to hex(0x3a5a4a), 1f to (if (amt > 0.1f) hex(0x22382e) else hex(0x4a6a58)))); k.fill()
                k.ss(rgba(0, 0, 0, .35f)); k.lw = 3f; for (i in 1 until 6) { val x = dx0 + dw * i / 6f; k.line(x, dy0, x, dy1 + skew * 0.6f * i / 6f) }
                k.fs(hex(0x1a1a18)); for (y in floatArrayOf(dy0 + 170f, dy1 - 110f)) k.fillRect(dx0, y, dw * 0.8f, 16f)
                k.ss(hex(0x1a1a18)); k.lw = 6f; k.beginPath(); k.arc(dx0 + dw * 0.85f, (dy0 + dy1) / 2f + 40f, 22f * (1f - amt * 0.6f), 0f, 7f); k.stroke()
            }
            k.draw(fr, 0f, 0f)
            // sunlight spilling out of the open door across the path
            if (open > 0.05f) k.saved {
                k.op = Op.LIGHTER; k.fs(k.lin(0f, dy1, 0f, SH, 0f to rgba(255, 240, 190, 0.3f * open), 1f to rgba(255, 240, 190, 0f)))
                k.beginPath(); k.moveTo(dx0 + (dx1 - dx0) * (1f - amt), dy1); k.lineTo(dx1, dy1); k.lineTo(dx1 + 260f, SH); k.lineTo(dx0 + (dx1 - dx0) * (1f - amt) - 60f, SH); k.closePath(); k.fill()
            }
            // ivy stirring in the breeze
            for (l in ivy) {
                val sw = sinf(t * 1.4f + l.x * 0.02f + l.y * 0.01f) * 0.25f
                k.fs(rgbaf(60f + l.v * 60f, 120f + l.v * 70f, 50f + l.v * 30f, .9f)); leaf(k, l.x, l.y, l.s, l.a + sw)
            }
            robin(k, t)
            // bees working the climbing roses
            val bx0 = floatArrayOf(120f, 230f, 820f, 950f, 300f)
            val by0 = floatArrayOf(1200f, 900f, 1050f, 1350f, 1420f)
            for (i in 0 until 5) {
                val bx = bx0[i] + sinf(t * (1.1f + i * 0.2f) + i) * 60f + sinf(t * 7f + i) * 6f
                val by = by0[i] + sinf(t * (1.7f + i * 0.1f) + i * 2f) * 40f + cosf(t * 9f + i) * 5f
                val wf = abs(sinf(t * 40f + i))
                k.fs(rgba(255, 255, 255, .7f)); k.beginPath(); k.ellipse(bx - 3f, by - 8f, 6f, 3f + wf * 3f, -0.4f, 0f, 7f); k.ellipse(bx + 3f, by - 8f, 6f, 3f + wf * 3f, 0.4f, 0f, 7f); k.fill()
                k.fs(hex(0xe8b030)); k.oval(bx, by, 10f, 7f); k.fs(hex(0x2a2018)); k.fillRect(bx - 3f, by - 7f, 3f, 14f); k.fillRect(bx + 3f, by - 6f, 3f, 12f)
            }
            // butterflies flitting about the garden
            val fx = floatArrayOf(160f, 860f, 300f, 760f)
            val fy = floatArrayOf(1060f, 980f, 1980f, 2040f)
            for (i in 0 until 4) {
                val bx = fx[i] + sinf(t * 0.37f + i * 2f) * 140f + sinf(t * 1.3f + i) * 30f
                val by = fy[i] + cosf(t * 0.29f + i) * 90f + sinf(t * 1.7f + i * 3f) * 25f
                val fl = abs(sinf(t * 11f + i * 1.3f))
                val col = bflyCols[i]
                k.saved {
                    k.translate(bx, by); k.rotate(sinf(t * 0.8f + i) * 0.4f)
                    for (sd in floatArrayOf(-1f, 1f)) k.saved {
                        k.scale(sd * (0.25f + 0.75f * fl), 1f)
                        k.fs(col); ell(k, 12f, -8f, 14f, 11f, -0.5f); ell(k, 9f, 8f, 9f, 8f, 0.4f)
                        k.fs(rgba(40, 30, 20, .5f)); k.dot(16f, -10f, 3f)
                    }
                    k.fs(hex(0x2a2018)); k.fillRect(-2f, -12f, 4f, 24f)
                }
            }
        }
        // petals and light drifting down
        val r = Rnd(77)
        for (i in 0 until 30) {
            val x = r.f() * SW + sinf(t * 0.6f + i) * 40f
            val y = fmod(r.f() * SH + t * (30f + r.f() * 40f), SH)
            val a = t * 0.8f + i
            k.saved { k.translate(x, y); k.rotate(a); k.scale(cosf(t + i), 1f); k.fs(if (i % 3 != 0) rgba(248, 190, 205, .85f) else rgba(255, 250, 235, .8f)); k.oval(0f, 0f, 8f, 5f) }
        }
        k.saved { k.op = Op.SOFT_LIGHT; k.fs(k.lin(SW, 0f, 0f, SH, 0f to rgba(255, 230, 170, .5f), 1f to rgba(60, 80, 40, .3f))); k.fillRect(0f, 0f, SW, SH) }
        vignette(k, 0.3f)
    }

    private fun max1(v: Float) = if (v < 1f) 1f else v

    /** The robin hops along the top of the wall. */
    private fun robin(k: Sk, t: Float) {
        val hop = t / 3.2f
        val i0 = hop.toInt() % spots.size
        val i1 = (i0 + 1) % spots.size
        val f = hop % 1f
        val mv = if (f > 0.8f) ease((f - 0.8f) / 0.2f) else 0f
        val rx = lerp(spots[i0], spots[i1], mv)
        val ry = 690f - sinf(PIF * mv) * 50f
        val face = if (spots[i1] > spots[i0]) 1f else -1f
        val peck = if (f > 0.3f && f < 0.4f) 0.4f else 0f
        k.saved {
            k.translate(rx, ry); k.scale(face * 1.6f, 1.6f)
            k.fs(hex(0x5a4030)); k.oval(0f, -20f, 22f, 18f); k.beginPath(); k.moveTo(-18f, -18f); k.lineTo(-38f, -26f); k.lineTo(-34f, -14f); k.fill()
            k.saved {
                k.translate(14f, -34f); k.rotate(peck); k.dot(0f, 0f, 13f); k.fs(hex(0xd8582a)); k.dot(4f, 6f, 9f); k.fs(hex(0x111111)); k.dot(5f, -3f, 2.5f)
                k.fs(hex(0x3a2a1a)); k.beginPath(); k.moveTo(12f, -2f); k.lineTo(20f, 0f); k.lineTo(12f, 2f); k.fill()
            }
            k.fs(hex(0xe0602e)); k.oval(10f, -18f, 12f, 12f); k.fs(hex(0xf0e6d8)); k.oval(4f, -8f, 12f, 7f)
            k.ss(hex(0x3a2a1a)); k.lw = 2f; k.beginPath(); k.moveTo(-2f, -4f); k.lineTo(-4f, 4f); k.moveTo(6f, -4f); k.lineTo(6f, 4f); k.stroke()
        }
    }
}
