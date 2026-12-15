package com.trinineba.quotesonlock

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * "Chakra rise": a figure sits in meditation by still water under a violet night. With each twelve-second breath
 * the seven lights climb the spine from root to crown, the two channels weave up round it, a halo opens over the
 * head at the top of the breath, and the lights go out again from the crown down. Drawn entirely in code.
 */
internal class ChakraScene : SketchScene() {
    override val still = 4.6f

    private val CX = 150f
    private val COLS = arrayOf(C3(255, 70, 70), C3(255, 140, 50), C3(255, 214, 70), C3(90, 220, 120), C3(80, 170, 255), C3(110, 100, 255), C3(200, 120, 255))
    private val YS = floatArrayOf(368f, 336f, 304f, 268f, 230f, 197f, 172f)
    private val PETALS = intArrayOf(4, 6, 10, 12, 16, 2, 20)

    /** The seated figure's outline. */
    private val body = SPath().apply {
        moveTo(150f, 177f)
        bezTo(162f, 177f, 168f, 186f, 168f, 196f); bezTo(168f, 207f, 162f, 214f, 158f, 216f)
        lineTo(158f, 224f); bezTo(176f, 228f, 192f, 232f, 197f, 246f)
        bezTo(202f, 262f, 204f, 292f, 212f, 322f); bezTo(218f, 342f, 226f, 352f, 222f, 360f)
        bezTo(246f, 364f, 262f, 376f, 258f, 390f); bezTo(254f, 402f, 214f, 404f, 150f, 402f)
        bezTo(86f, 404f, 46f, 402f, 42f, 390f); bezTo(38f, 376f, 54f, 364f, 78f, 360f)
        bezTo(74f, 352f, 82f, 342f, 88f, 322f); bezTo(96f, 292f, 98f, 262f, 103f, 246f)
        bezTo(108f, 232f, 124f, 228f, 142f, 224f); lineTo(142f, 216f)
        bezTo(138f, 214f, 132f, 207f, 132f, 196f); bezTo(132f, 186f, 138f, 177f, 150f, 177f); close()
    }
    private val arms = SPath().apply {
        moveTo(118f, 300f); bezTo(116f, 318f, 112f, 336f, 100f, 352f); lineTo(108f, 356f); bezTo(120f, 340f, 126f, 322f, 126f, 302f); close()
        moveTo(182f, 300f); bezTo(184f, 318f, 188f, 336f, 200f, 352f); lineTo(192f, 356f); bezTo(180f, 340f, 174f, 322f, 174f, 302f); close()
    }
    private val lv = FloatArray(7)

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(back(), 0f, 0f, MW, MH)
        val c = fmod(t, 12f)
        val b = if (c < 5f) sstep(0f, 5f, c) else if (c < 7f) 1f else 1f - sstep(7f, 12f, c)
        for (i in 0 until 7) {
            val up = sstep(i * .66f, i * .66f + .9f, if (c < 7f) c else 7f)
            val down = 1f - sstep(7f + (6 - i) * .55f, 7f + (6 - i) * .55f + 1.4f, c)
            lv[i] = if (c < 7f) up else min(1f, down)
            // a new quote: all seven lights climb once in a quick rising chain
            lv[i] = max(lv[i], wakeBell(waking, 0.1f + i * 0.2f, 0.85f + i * 0.2f))
        }
        var top = 0
        for (i in 0 until 7) if (lv[i] > .5f) top = i
        val ac = COLS[top]
        // aura
        k.fs(k.rad(CX, 290f, 20f, 120f + b * 40f, 0f to ac.a(.16f + b * .16f), .6f to ac.a(.06f + b * .06f), 1f to ac.a(0f)))
        k.fillRect(0f, 120f, MW, 290f)
        // a halo over the head at the top of the breath
        val hk = sstep(4.2f, 5.4f, c) * (1f - sstep(7.2f, 9f, c))
        if (hk > 0f) k.saved {
            k.translate(CX, 166f); k.alpha = hk
            k.ss(rgba(220, 180, 255, .35f)); k.lw = .7f
            for (i in 0 until 24) {
                val a = i / 24f * TAU + t * .05f
                val r = 30f + (i % 2) * 10f
                k.line(cosf(a) * 16f, sinf(a) * 8f, cosf(a) * r, sinf(a) * r * .5f)
            }
            k.fs(k.rad(0f, 0f, 0f, 40f, 0f to rgba(240, 210, 255, .5f), 1f to rgba(200, 140, 255, 0f))); k.fillRect(-40f, -40f, 80f, 80f)
        }
        k.draw(reflection(), 0f, 0f, MW, MH)
        // a lotus of light under the figure, lit from the root
        k.saved {
            k.op = Op.LIGHTER; k.lw = .8f
            val pc = COLS[0].mix(C3(255, 200, 160), .4f)
            for (j in 0 until 14) {
                val a = j / 14f * TAU + .1f
                k.ss(pc.a((if (sinf(a) < 0f) .12f else .22f) * (.5f + .5f * lv[0])))
                k.beginPath(); k.ellipse(CX + cosf(a) * 52f, 402f + sinf(a) * 6.5f, 22f, 6f, a, 0f, TAU); k.stroke()
            }
        }
        // the figure breathes: a slight rise through the chest and shoulders
        k.saved {
            k.translate(CX, 402f); k.scale(1f + b * .006f, 1f + b * .012f); k.translate(-CX, -402f)
            k.fs(hex(0x05041a)); k.fill(body)
            k.ss(rgba(25, 20, 60, .9f)); k.lw = 1f; k.stroke(arms)
            for (s in intArrayOf(-1, 1)) { k.fs(hex(0x06051c)); k.beginPath(); k.ellipse(CX + s * 50f, 357f, 9f, 5f, s * .3f, 0f, TAU); k.fill() }
            // rim light in the colour of the highest light
            k.saved { k.op = Op.LIGHTER; k.ss(ac.a(.18f + b * .25f)); k.lw = 1.2f; k.stroke(body) }
        }
        // the channel up the spine
        val reach = lerp(YS[0], YS[6], b)
        k.saved {
            k.beginPath(); k.rect(CX - 3f, reach, 6f, YS[0] - reach + 2f); k.clip()
            k.fs(k.lin(0f, YS[0], 0f, YS[6], *Array(7) { i -> i / 6f to COLS[i].a(.55f) }))
            k.alpha = .4f + .4f * b
            k.fillRect(CX - .7f, YS[6], 1.4f, YS[0] - YS[6])
        }
        // ida and pingala, weaving round the spine and crossing at each light
        k.saved {
            k.op = Op.LIGHTER; k.lw = 1f; k.dash = floatArrayOf(3f, 2.5f); k.dashPhase = fmod(-t * 12f, 5.5f)
            val uTop = b * 6f
            for (sg in intArrayOf(1, -1)) {
                k.ss(if (sg == 1) rgba(170, 210, 255, .55f) else rgba(255, 160, 110, .55f))
                k.beginPath()
                var u = 0f
                var first = true
                while (u <= uTop) {
                    val i = min(5, floor(u).toInt())
                    val y = lerp(YS[i], YS[i + 1], u - i)
                    val x = CX + sg * 11f * sinf(PIF * u) * (1f - u / 9f)
                    if (first) k.moveTo(x, y) else k.lineTo(x, y)
                    first = false
                    u += .05f
                }
                k.stroke()
            }
            k.dashPhase = 0f
        }
        // the seven lights
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 7) {
                val L = .12f + .88f * lv[i]
                val col = COLS[i]
                val y = YS[i]
                val r0 = 6f + 14f * L
                k.fs(k.rad(CX, y, 0f, r0 * 1.8f, 0f to col.a(.85f * L), .25f to col.a(.35f * L), 1f to col.a(0f)))
                k.fillRect(CX - r0 * 2f, y - r0 * 2f, r0 * 4f, r0 * 4f)
                k.fs(rgba(255, 250, 240, .3f + .7f * L)); k.dot(CX, y, 1.2f + 1.4f * L)
                if (L > .4f) {
                    val n = PETALS[i]
                    val pr = 7f + 4f * L
                    k.ss(col.a(.45f * (L - .4f) / .6f)); k.lw = .6f
                    for (j in 0 until n) {
                        val a = j / n.toFloat() * TAU + t * (if (i % 2 == 1) .3f else -.3f)
                        k.beginPath(); k.ellipse(CX + cosf(a) * pr * .55f, y + sinf(a) * pr * .55f * .9f, pr * .45f, pr * .16f, a, 0f, TAU); k.stroke()
                    }
                }
            }
        }
        // motes rising slowly through the aura
        val mc = C3(220, 200, 255).mix(ac, .5f)
        for (i in 0 until 30) {
            val sp = 6f + hash1(i.toFloat()) * 8f
            val run = hash1(i + 50f) * 260f + t * sp
            val cyc = floor(run / 260f)
            val y = 400f - (run - cyc * 260f)
            val x = 60f + hash1(i * 3f + cyc * 1.7f) * 180f + sinf(t * .4f + i) * 6f
            k.fs(mc.a(sinf((run - cyc * 260f) / 260f * PIF) * .45f)); k.fillRect(x, y, 1f, 1f)
        }
        // rings of light on the water below
        k.lw = 1f
        for (j in 0 until 4) {
            val q = fmod(t / 12f + j / 4f, 1f)
            val rr = 20f + q * 150f
            k.ss(ac.a((1f - q) * .22f * (.6f + .4f * b)))
            k.beginPath(); k.ellipse(CX, 600f, rr, rr * .14f, 0f, 0f, TAU); k.stroke()
        }
        k.saved {
            k.translate(CX, 600f); k.scale(1f, .2f); k.translate(-CX, -600f)
            k.fs(k.rad(CX, 600f, 0f, 60f, 0f to ac.a(.14f * b + .04f), 1f to ac.a(0f))); k.fillRect(CX - 60f, 540f, 120f, 120f)
        }
    }

    /** Night sky, nebula, stars and the dark shore. */
    private fun back(): Layer = cached("bg", MW, MH, MOCK) { g ->
        val r = Rnd(7)
        g.fs(g.lin(0f, 0f, 0f, MH, 0f to hex(0x07051a), .45f to hex(0x140d38), .62f to hex(0x1c1246), .63f to hex(0x0c0a24), 1f to hex(0x04030d)))
        g.fillRect(0f, 0f, MW, MH)
        g.fs(g.rad(CX, 290f, 10f, 230f, 0f to rgba(120, 80, 220, .28f), 1f to rgba(120, 80, 220, 0f))); g.fillRect(0f, 0f, MW, MH)
        for (i in 0 until 14) {
            val x = r.f() * MW
            val y = 40f + r.f() * 340f
            val rr = 40f + r.f() * 90f
            val col = if (r.f() < .5f) C3(90, 60, 200) else C3(170, 70, 190)
            g.fs(g.rad(x, y, 0f, rr, 0f to col.a(.05f + r.f() * .07f), 1f to col.a(0f))); g.fillRect(x - rr, y - rr, rr * 2f, rr * 2f)
        }
        for (i in 0 until 260) {
            val y = r.f() * 400f
            val bb = r.f()
            val s = if (bb > .95f) 1.1f else .6f
            g.fs(rgba(230, 225, 255, (.15f + bb * .6f) * (1f - y / 500f))); g.fillRect(r.f() * MW, y, s, s)
        }
        g.fs(g.lin(0f, 400f, 0f, 412f, 0f to hex(0x0d0a26), 1f to hex(0x06051a))); g.fillRect(0f, 404f, MW, 246f)
        g.fs(rgba(170, 140, 255, .12f)); g.fillRect(0f, 404f, MW, .8f)
    }

    /** The figure's faint reflection in the water, fading with depth. */
    private fun reflection(): Layer = cached("rf", MW, MH, MOCK) { g ->
        g.saved { g.translate(0f, 806f); g.scale(1f, -1f); g.fs(rgba(0, 0, 0, .35f)); g.fill(body) }
        g.op = Op.DST_OUT
        g.fs(g.lin(0f, 404f, 0f, 470f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(0, 0, 0, 1f))); g.fillRect(0f, 404f, MW, 246f)
        g.op = Op.OVER
    }
}
