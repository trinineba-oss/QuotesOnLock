package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/**
 * "Om in breath": a polished gold Om on deep red, paced to 4-7-8 breathing (in for four, hold for seven, out for
 * eight). The Om swells and glows on the in-breath, shimmers through the hold and settles on the out-breath; dust is
 * drawn in and let go, a ring traces the breath, and a mala of 108 beads moves on one bead with each full breath.
 * The Om itself is set in Tiro Devanagari Sanskrit and ships as a picture; everything else is drawn in code.
 */
internal class OmScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = omWake(k, u)

    override val still = 22f

    private val CX = 150f
    private val CY = 268f
    private val PH_NAME = arrayOf("breathe in", "hold", "breathe out")
    private val PH_A = floatArrayOf(0f, 4f, 11f)
    private val PH_B = floatArrayOf(4f, 11f, 19f)
    private val dust: FloatArray = Rnd(31).let { r -> FloatArray(70 * 4) { j -> when (j % 4) { 0 -> r.f() * TAU; 1 -> 50f + r.f() * 120f; 2 -> .5f + r.f() * 1.2f; else -> r.f() * TAU } } }

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(back(), 0f, 0f, MW, MH)
        val c = fmod(t, 19f)
        val b = if (c < 4f) sstep(0f, 4f, c) else if (c < 11f) 1f else 1f - sstep(11f, 19f, c)
        // a new quote: the Om glows up and shimmers (and a ring of light breathes out from it, in [wake])
        val shimmer = (if (c >= 4f && c < 11f) .05f * sinf((c - 4f) * 2.2f) else 0f) + .12f * wakeBell(waking, 0.05f, 1.6f)
        // a faint mandala, turning slowly
        k.saved { k.translate(CX, CY); k.rotate(t * .012f); k.alpha = .7f + .3f * b; k.draw(mandala(), -150f, -150f, 300f, 300f) }
        // slow rays behind
        k.saved {
            k.translate(CX, CY); k.rotate(-t * .02f); k.op = Op.LIGHTER
            for (i in 0 until 36) {
                val a = i / 36f * TAU
                k.fs(k.rad(0f, 0f, 30f, 150f, 0f to rgba(255, 190, 90, (.05f + .06f * b) * (if (i % 2 == 1) .6f else 1f)), 1f to rgba(255, 190, 90, 0f)))
                k.beginPath(); k.moveTo(0f, 0f); k.arc(0f, 0f, 150f, a - .03f, a + .03f); k.closePath(); k.fill()
            }
        }
        // glow behind
        k.fs(k.rad(CX, CY, 0f, 90f + 40f * b, 0f to rgba(255, 190, 90, .18f + .22f * b + shimmer), 1f to rgba(255, 170, 70, 0f))); k.fillRect(0f, CY - 140f, MW, 280f)
        // dust drawn in on the in-breath, let go on the out-breath
        for (i in 0 until 70) {
            val da = dust[i * 4]
            val dr = dust[i * 4 + 1]
            val ds = dust[i * 4 + 2]
            val dp = dust[i * 4 + 3]
            val rr = dr * (1.25f - .55f * b) + sinf(t * .5f + dp) * 4f
            val a = da + t * .02f * ds
            val y = CY + sinf(a) * rr * .95f
            if (y > 405f) continue
            val sn = sinf(t * ds + dp)
            k.fs(rgba(255, 215, 140, .25f + .35f * sn * sn)); k.fillRect(CX + cosf(a) * rr, y, 1.1f, 1.1f)
        }
        // the Om: polished gold, a warm glow round it, and a band of light that sweeps across now and then
        val s = 1f + .1f * b + shimmer * .3f
        val gold = picture(R.drawable.om_gold, 240f, 240f)
        val glow = picture(R.drawable.om_glow, 240f, 240f)
        k.saved {
            k.translate(CX, CY + 6f); k.scale(s)
            if (glow != null) k.saved { k.alpha = .5f + .4f * b; k.scale(1f + .08f * b); k.draw(glow, -120f, -120f, 240f, 240f) }
            if (gold != null) {
                k.draw(gold, -120f, -120f, 240f, 240f)
                k.saveLayer()
                val sw = fmod(t, 19f) / 19f * 2.4f - .7f
                val ox = -120f + sw * 240f
                k.fs(k.lin(ox, -86f, ox + 60f, 74f, 0f to rgba(255, 255, 240, 0f), .5f to rgba(255, 255, 240, .55f), 1f to rgba(255, 255, 240, 0f)))
                k.fillRect(-120f, -120f, 240f, 240f)
                for (i in 0 until 6) {
                    val ph = fmod(t * .35f + hash1(i.toFloat()), 1f)
                    val v = sinf(ph * PIF)
                    k.fs(rgba(255, 255, 250, v * v * v * v * v * v)); k.dot(-50f + hash1(i + 3f) * 100f, -51f + hash1(i + 6f) * 100f, 1.6f)
                }
                k.op = Op.DST_IN
                k.draw(gold, -120f, -120f, 240f, 240f)
                k.restore()
            }
        }
        // a thin ring tracing the breath
        var p = 0
        while (p < 2 && c >= PH_B[p]) p++
        val a0 = PH_A[p]
        val a1 = PH_B[p]
        val q = (c - a0) / (a1 - a0)
        val RR = 112f
        val start = -PIF / 2f
        k.ss(rgba(240, 190, 100, .16f)); k.lw = 1f; k.beginPath(); k.arc(CX, CY, RR, 0f, TAU); k.stroke()
        k.saved {
            k.ss(rgba(255, 215, 140, .75f)); k.lw = 1.4f; k.cap = Paint.Cap.ROUND
            k.beginPath(); k.arc(CX, CY, RR, start + a0 / 19f * TAU, start + (a0 + q * (a1 - a0)) / 19f * TAU); k.stroke()
        }
        k.fs(rgba(255, 215, 140, .8f))
        for (a in PH_A) { val an = start + a / 19f * TAU; k.dot(CX + cosf(an) * RR, CY + sinf(an) * RR, 1.8f) }
        val ea = start + c / 19f * TAU
        val ex = CX + cosf(ea) * RR
        val ey = CY + sinf(ea) * RR
        k.fs(k.rad(ex, ey, 0f, 7f, 0f to rgba(255, 240, 200, .9f), 1f to rgba(255, 200, 120, 0f))); k.fillRect(ex - 7f, ey - 7f, 14f, 14f)
        // a mala of 108 beads; one bead moves on with each full breath
        val bead = (floor(t / 19f).toInt() % 108 + 108) % 108
        for (i in 0 until 108) {
            val an = start + i / 108f * TAU
            val on = i == bead
            val past = (i - bead + 108) % 108 > 100
            k.fs(if (on) rgba(255, 236, 190, .7f + .3f * b) else rgba(200, 140, 70, if (past) .45f else .22f))
            k.dot(CX + cosf(an) * 128f, CY + sinf(an) * 128f, if (on) 2.2f else 1.3f)
        }
        // embers rising slowly
        for (i in 0 until 26) {
            val sp = 6f + hash1(i.toFloat()) * 8f
            val run = hash1(i + 30f) * 700f + t * sp
            val cy2 = floor(run / 700f)
            val y = 660f - (run - cy2 * 700f)
            if (y > 410f && y < 530f) continue
            val x = hash1(i * 1.9f + cy2) * MW + sinf(t * .6f + i) * 8f
            val sn = sinf(t * 2f + i)
            k.fs(rgba(255, 170, 80, .25f + .3f * sn * sn)); k.fillRect(x, y, 1.2f, 1.2f)
        }
        // the words and the count, quietly below the card and clear of the app's tab bar
        val fade = min(sstep(0f, .6f, c - a0), 1f - sstep(a1 - .5f, a1, c))
        k.fs(rgba(250, 220, 160, .75f * fade)); k.text(PH_NAME[p], CX, 470f, 20f, Paint.Align.CENTER, Typeface.SERIF, Typeface.ITALIC)
        k.fs(rgba(250, 220, 160, .5f * fade)); k.text(ceil(a1 - c).toInt().toString(), CX, 492f, 13f)
        val nums = arrayOf("4", "7", "8")
        for (i in 0 until 3) { k.fs(rgba(250, 220, 160, if (i == p) .7f else .22f)); k.text(nums[i], CX - 18f + i * 18f, 517f, 11f) }
    }

    /** Deep red ground with a fine grain. */
    private fun back(): Layer = cached("bg", MW, MH, MOCK) { g ->
        val r = Rnd(31)
        g.fs(g.rad(CX, CY + 20f, 10f, 520f, 0f to hex(0x4a1414), .45f to hex(0x260909), 1f to hex(0x0c0303))); g.fillRect(0f, 0f, MW, MH)
        for (i in 0 until 3000) {
            val warm = r.f() < .5f
            val a = r.f() * .04f
            g.fs(if (warm) rgba(255, 210, 150, a) else rgba(0, 0, 0, a)); g.fillRect(r.f() * MW, r.f() * MH, 1f, 1f)
        }
    }

    /** Rings of petals, faint gold lines. */
    private fun mandala(): Layer = cached("md", 300f, 300f, MOCK) { m ->
        m.translate(150f, 150f); m.ss(rgba(230, 170, 80, .11f)); m.lw = .7f
        for ((n, r0, r1) in listOf(Triple(12, 70f, 112f), Triple(24, 116f, 138f), Triple(36, 140f, 150f))) for (i in 0 until n) {
            val a = i / n.toFloat() * TAU
            val d = PIF / n
            m.beginPath(); m.moveTo(cosf(a - d) * r0, sinf(a - d) * r0)
            m.quadTo(cosf(a) * (r1 + 8f), sinf(a) * (r1 + 8f), cosf(a + d) * r0, sinf(a + d) * r0); m.stroke()
        }
        for (r in floatArrayOf(66f, 114f, 139f, 150f)) { m.beginPath(); m.arc(0f, 0f, r, 0f, TAU); m.stroke() }
    }
}
