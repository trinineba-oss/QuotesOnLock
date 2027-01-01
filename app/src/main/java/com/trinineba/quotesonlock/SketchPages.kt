package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/* Drawn themes from the page: an illuminated manuscript and a two-colour risograph print. See [SketchArt]. */

// ================= Illuminated manuscript =================
/** A page with a gilded frame and initial, a vine in the margins, and an arched picture: a tree, a deer and a bird. */
internal class ManuscriptScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = manuscriptWake(k, u)

    private val stars: Array<FloatArray>
    private val flowers: Array<FloatArray>
    init {
        val r = Rnd(61)
        stars = Array(70) { floatArrayOf(220f + r.f() * 640f, 260f + r.f() * 760f, 6f + r.f() * 7f) }
        flowers = Array(50) { floatArrayOf(220f + r.f() * 640f, 1260f + r.f() * 220f, r.f()) }
    }
    private val ink = hex(0x1b1410)
    private val PIC = 0.66f
    private val arch = SPath().apply { moveTo(220f, 1500f); lineTo(220f, 520f); quadTo(540f, 170f, 860f, 520f); lineTo(860f, 1500f); close() }
    override val still = 9f

    private fun lightX(t: Float) = 540f + sin(t * 0.25f) * 700f
    private fun lightY(t: Float) = 900f + cos(t * 0.18f) * 800f

    /** Gold leaf in squares, each catching the moving light; punched dots catch it too. */
    private fun gold(c: Sk, x: Float, y: Float, w: Float, h: Float, t: Float, punch: Boolean) {
        val lx = lightX(t)
        val ly = lightY(t)
        var yy = y
        while (yy < y + h) {
            var xx = x
            while (xx < x + w) {
                val d = hypot(xx + 18f - lx, yy + 18f - ly)
                val b = max(0f, 1f - d / 520f).pow(1.5f)
                val base = 148f + ((xx * 7 + yy * 3).roundToInt() % 22)
                c.fs(rgbf(min(255f, base + 40f + b * 95f), min(255f, base + 6f + b * 85f), 56f + b * 110f))
                c.fillRect(xx, yy, min(36f, x + w - xx), min(36f, y + h - yy))
                xx += 36f
            }
            yy += 36f
        }
        c.ss(rgba(100, 70, 20, .25f)); c.lw = 1f
        yy = y
        while (yy <= y + h) { c.line(x, yy, x + w, yy); yy += 36f }
        var xx = x
        while (xx <= x + w) { c.line(xx, y, xx, y + h); xx += 36f }
        if (punch) {
            c.fs(rgba(90, 60, 15, .45f))
            yy = y + 12f
            while (yy < y + h) {
                xx = x + 12f + (((yy / 24f).toInt()) % 2) * 12f
                while (xx < x + w) { c.dot(xx, yy, 2.4f); xx += 24f }
                yy += 24f
            }
        }
    }

    override fun draw(k: Sk, t: Float) {
        k.fs(hex(0xeee0bf)); k.fillRect(0f, 0f, SW, SH)
        k.fs(k.rad(540f, 1100f, 400f, 1500f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(110, 80, 30, .22f))); k.fillRect(0f, 0f, SW, SH)
        // a gold frame with punched dots
        gold(k, 60f, 60f, SW - 120f, 54f, t, true); gold(k, 60f, SH - 114f, SW - 120f, 54f, t, true)
        gold(k, 60f, 60f, 54f, SH - 120f, t, true); gold(k, SW - 114f, 60f, 54f, SH - 120f, t, true)
        k.ss(ink); k.lw = 4f; k.strokeRect(60f, 60f, SW - 120f, SH - 120f); k.strokeRect(114f, 114f, SW - 228f, SH - 228f)
        // a climbing vine in the margins: a wavy stem with leaves, buds and white-lead dots
        for (xm in floatArrayOf(160f, SW - 160f)) {
            k.ss(hex(0x2f6b3f)); k.lw = 5f; k.beginPath()
            var y = 140f
            while (y < SH - 140f) { val x = xm + sin(y * 0.02f) * 22f; if (y == 140f) k.moveTo(x, y) else k.lineTo(x, y); y += 10f }
            k.stroke()
            y = 180f
            var i = 0
            while (y < SH - 160f) {
                val x = xm + sin(y * 0.02f) * 22f
                val s = if (i % 2 == 1) 1f else -1f
                k.fs(if (i % 3 == 0) hex(0xb8352a) else if (i % 3 == 1) hex(0x2f6b3f) else hex(0x2d4f9a))
                k.beginPath(); k.ellipse(x + s * 22f, y, 22f, 10f, s * 0.6f, 0f, 7f); k.fill(); k.ss(ink); k.lw = 2.5f; k.stroke()
                k.fs(hex(0xfffaf0)); k.dot(x + s * 30f, y - 3f, 2.6f)
                y += 64f
                i++
            }
        }
        // the picture: arched, a blue ground with gold stars, a garden, a tree, a deer and a bird. It is drawn smaller,
        // under the clock, leaving the middle of the page plain for the quote: the quote becomes the page's text.
        k.save(); k.translate(540f, 535f); k.scale(PIC); k.translate(-540f, -160f)
        k.saved {
            k.clip(arch)
            k.fs(hex(0x1f3d8a)); k.fillRect(220f, 160f, 640f, 1340f)
            k.ss(rgba(255, 255, 255, .08f)); k.lw = 2f
            var y = 200f
            while (y < 1300f) {
                var x = 230f + ((y / 60f).toInt() % 2) * 30f
                while (x < 860f) { k.beginPath(); k.moveTo(x, y - 10f); k.lineTo(x + 10f, y); k.lineTo(x, y + 10f); k.lineTo(x - 10f, y); k.closePath(); k.stroke(); x += 60f }
                y += 60f
            }
            val lx = lightX(t)
            val ly = lightY(t)
            for (s in stars) {
                val (x, sy, r) = Triple(s[0], s[1], s[2])
                val b = max(0f, 1f - hypot(x - lx, sy - ly) / 500f)
                k.fs(rgbf(220f + 35f * b, 180f + 60f * b, 80f + 100f * b))
                k.beginPath()
                for (q in 0 until 8) { val a = q * PIF / 4; val rr = if (q % 2 == 1) r * 0.4f else r; k.lineTo(x + cos(a) * rr, sy + sin(a) * rr) }
                k.fill()
            }
            k.fs(hex(0x3d7a4a)); k.beginPath(); k.moveTo(220f, 1500f); k.lineTo(220f, 1260f); k.quadTo(540f, 1140f, 860f, 1260f); k.lineTo(860f, 1500f); k.fill(); k.ss(ink); k.lw = 5f; k.stroke()
            for (f in flowers) {
                k.fs(if (f[2] < 0.4f) hex(0xfffaf0) else if (f[2] < 0.7f) hex(0xb8352a) else hex(0xe9c45a))
                for (q in 0 until 5) { val a = q * 1.2566f; k.dot(f[0] + cos(a) * 5f, f[1] + sin(a) * 5f, 3.5f) }
            }
            k.fs(hex(0x6a4024)); k.beginPath(); k.moveTo(528f, 1240f); k.lineTo(536f, 960f); k.lineTo(548f, 960f); k.lineTo(556f, 1240f); k.fill(); k.ss(ink); k.lw = 3f; k.stroke()
            for (c in TREE) { k.fs(hex(0x2f6b3f)); k.beginPath(); k.arc(c[0], c[1], c[2], 0f, 7f); k.fill(); k.lw = 4f; k.stroke() }
            k.ss(rgba(255, 250, 235, .7f)); k.lw = 2.5f
            for (i in 0 until 40) {
                val a = i * 2.39f
                val r = 20f + (i * 47) % 170
                k.beginPath(); k.arc(540f + cos(a) * r, 880f + sin(a) * r * 0.75f, 9f, PIF * 1.1f, PIF * 1.9f); k.stroke()
            }
            for (i in 0 until 11) {
                val a = i * 2.1f
                val r = 40f + (i * 37) % 130
                k.fs(hex(0xd24a2a)); k.beginPath(); k.arc(540f + cos(a) * r, 890f + sin(a) * r * 0.75f, 12f, 0f, 7f); k.fill(); k.lw = 2f; k.ss(ink); k.stroke()
                k.fs(hex(0xfffaf0)); k.dot(540f + cos(a) * r - 4f, 886f + sin(a) * r * 0.75f, 3f)
            }
            // a deer grazing, lifting its head now and then
            // a new quote: the deer lifts its head and looks up
            val look = max(max(0f, sin(t * 0.25f)).pow(4), wakeBell(waking, 0.05f, 2.6f).let { min(1f, it * 1.5f) })
            k.saved {
                k.translate(700f, 1330f); k.fs(hex(0xc98b4e)); k.ss(ink); k.lw = 3f
                k.beginPath(); k.ellipse(0f, 0f, 70f, 32f, 0f, 0f, 7f); k.fill(); k.stroke()
                for (lx2 in floatArrayOf(-48f, -30f, 34f, 52f)) k.line(lx2, 20f, lx2 + 2f, 92f)
                k.saved {
                    k.translate(-58f, -10f); k.rotate(-0.9f + (1f - look) * 1.6f)
                    k.beginPath(); k.moveTo(0f, 0f); k.lineTo(-10f, -70f); k.lineTo(8f, -70f); k.lineTo(16f, 0f); k.fill(); k.stroke()
                    k.beginPath(); k.ellipse(-4f, -84f, 24f, 14f, -0.3f, 0f, 7f); k.fill(); k.stroke()
                    k.beginPath(); k.moveTo(4f, -94f); k.lineTo(14f, -130f); k.lineTo(28f, -140f); k.moveTo(14f, -130f); k.lineTo(6f, -146f); k.stroke()
                }
                k.fs(hex(0xfffaf0)); for (i in 0 until 6) k.dot(-20f + i * 14f, -10f + (i % 2) * 8f, 3f)
            }
            // a bird hopping on the hill
            val hop = abs(sin(t * 1.5f)) * 22f
            k.fs(hex(0xe9e2cf)); k.ss(ink); k.lw = 3f; k.beginPath(); k.ellipse(330f, 1300f - hop, 34f, 22f, -0.2f, 0f, 7f); k.fill(); k.stroke()
            k.beginPath(); k.arc(360f, 1280f - hop, 13f, 0f, 7f); k.fill(); k.stroke()
            k.fs(hex(0xe0a030)); k.beginPath(); k.moveTo(372f, 1278f - hop); k.lineTo(392f, 1282f - hop); k.lineTo(372f, 1287f - hop); k.fill()
        }
        k.ss(ink); k.lw = 7f; k.stroke(arch); gold(k, 220f, 1500f, 640f, 28f, t, false); k.ss(ink); k.lw = 7f; k.strokeRect(220f, 1500f, 640f, 28f)
        k.restore()
        // the text block: a decorated initial and lines of script with a red rubric
        k.save(); k.translate(0f, 150f)
        gold(k, 220f, 1580f, 128f, 128f, t, true); k.fs(hex(0x2d4f9a)); k.fillRect(234f, 1594f, 100f, 100f); k.ss(ink); k.lw = 3f; k.strokeRect(220f, 1580f, 128f, 128f)
        k.ss(hex(0xfffaf0)); k.lw = 3f; k.beginPath(); k.arc(284f, 1644f, 30f, 0f, 7f); k.moveTo(254f, 1644f); k.bezTo(270f, 1610f, 300f, 1680f, 314f, 1644f); k.stroke()
        val r2 = Rnd(5)
        var y = 1600f
        var row = 0
        while (y < 1850f) { // the script stops above the tab bar
            var x = if (y < 1720f) 370f else 230f
            k.fs(if (row == 4) rgba(170, 40, 30, .8f) else rgba(40, 30, 25, .6f))
            while (x < 850f) { val w = 26f + r2.f() * 80f; k.fillRect(x, y, min(w, 860f - x), 8f); x += w + 14f }
            y += 44f
            row++
        }
        k.restore()
    }

    private companion object {
        val TREE = arrayOf(floatArrayOf(540f, 880f, 140f), floatArrayOf(450f, 950f, 90f), floatArrayOf(630f, 950f, 90f), floatArrayOf(500f, 790f, 80f), floatArrayOf(590f, 790f, 80f))
    }
}

// ================= Risograph =================
/** A two-ink print, pink and blue a little out of register: a sun over mountains and a lake, leaves, three birds. */
internal class RisoScene : SketchScene() {
    private val paper by lazy { Sk.pattern(paperTile(71, true)) }
    private val grain by lazy {
        Sk.pattern(
            Sk.tile(256) { k -> val r = Rnd(73); for (i in 0 until 6000) { k.fs(rgba(255, 255, 255, r.f() * 0.3f)); k.fillRect(r.f() * 256f, r.f() * 256f, 1.5f, 1.5f) } },
        )
    }
    private val pink = hex(0xff4f8b)
    private val blue = hex(0x2f6fd6)
    private val mountains = listOf(Triple(1250f, 260f, 3), Triple(1380f, 200f, 7)).map { (b, a, s) ->
        val r = Rnd(s)
        val ph = r.f() * 6f
        SPath().apply {
            moveTo(-40f, 1600f)
            var x = -40f
            while (x <= SW + 40f) { lineTo(x, b - a * abs(sin(x * 0.004f + ph)) - 40f * sin(x * 0.013f + ph)); x += 20f }
            lineTo(SW + 40f, 1600f); close()
        }
    }
    // both leaves end above the app's tab bar
    private val leaf = SPath().apply { moveTo(80f, 2000f); bezTo(80f, 1714f, 300f, 1529f, 560f, 1500f); bezTo(480f, 1643f, 380f, 1857f, 80f, 2000f) }
    private val leaf2 = SPath().apply { moveTo(1000f, 2000f); bezTo(1000f, 1786f, 860f, 1643f, 640f, 1614f); bezTo(740f, 1757f, 820f, 1886f, 1000f, 2000f) }
    override val still = 9f

    /** Halftone: dots sized by [dens], on a grid turned by [ang]. */
    private fun dots(c: Sk, col: Int, ang: Float, step: Float, dens: (Float, Float) -> Float) = c.saved {
        c.op = Op.MULTIPLY; c.fs(col)
        val ca = cos(ang)
        val sa = sin(ang)
        for (i in -120 until 220) for (j in -120 until 140) {
            val x = j * step * ca - i * step * sa
            val y = j * step * sa + i * step * ca
            if (x < -20f || y < -20f || x > SW + 20f || y > SH + 20f) continue
            val d = dens(x, y)
            if (d <= 0.03f) continue
            c.dot(x, y, step * 0.6f * sqrt(min(1f, d)))
        }
    }

    /** A solid shape in one ink, slightly see-through like real riso ink. */
    private fun solid(c: Sk, col: Int, p: SPath, a: Float = 0.9f) = c.saved { c.op = Op.MULTIPLY; c.alpha = a; c.fs(col); c.fill(p) }

    // The plates are printed once; each frame lays them down (the blue a little out of register) and adds what moves.
    private fun pinkPlate() = cached("pink", SW, SH, 0.5f) { k ->
        k.fs(hex(0xffffff)); k.fillRect(0f, 0f, SW, SH)
        dots(k, pink, 0.26f, 16f) { _, y -> 0.75f - y / 1500f }
        solid(k, pink, SPath().apply { circle(540f, 820f, 230f) })
        solid(k, pink, mountains[1], 0.55f); solid(k, pink, leaf2)
    }

    private fun bluePlate() = cached("blue", SW, SH, 0.5f) { k ->
        k.fs(hex(0xffffff)); k.fillRect(0f, 0f, SW, SH)
        dots(k, blue, 0.79f, 16f) { _, y -> 0.55f - (1250f - y) / 1250f * 0.6f - (if (y > 1250f) 1f else 0f) }
        k.saved { k.op = Op.MULTIPLY; k.ss(blue); k.lw = 10f; k.beginPath(); k.arc(540f, 820f, 270f, 0f, 7f); k.stroke() }
        k.saved { k.clip(mountains[0]); dots(k, blue, 0.79f, 12f) { _, _ -> 0.5f } }
        solid(k, blue, mountains[1], 0.8f)
        solid(k, blue, SPath().apply { rect(0f, 1560f, SW, 300f) }, 0.35f)
        solid(k, blue, leaf)
    }

    override fun draw(k: Sk, t: Float) {
        val pl = pinkPlate()
        val bl = bluePlate()
        k.fs(hex(0xf4eddc)); k.fillRect(0f, 0f, SW, SH)
        // a new quote: the blue plate slips further out of register, snaps into place, holds, then drifts off again
        val out = wakeRamp(waking, 0f, 0.8f)
        val snap = wakeRamp(waking, 0.8f, 1.0f)
        val reg = (1f + 2f * out) * (1f - snap) + wakeRamp(waking, 1.9f, 2.6f)
        val mx = (sin(t * 0.3f) * 6f + 5f) * reg + 22f * out * (1f - snap)
        val my = (cos(t * 0.23f) * 5f - 2f) * reg - 14f * out * (1f - snap)
        k.saved {
            k.op = Op.MULTIPLY
            k.draw(pl, 0f, 0f, SW, SH); k.draw(bl, mx, my, SW, SH)
            // the sun's reflection broken into rolling pink bars, and three birds in blue
            k.fs(pink)
            for (i in 0 until 9) { val y = 1580f + i * 30f; val w = 360f - i * 30f + sin(t * 1.2f + i) * 30f; k.fillRect(540f - w / 2 + sin(t + i) * 12f, y, w, 12f) }
            k.ss(blue); k.lw = 7f; k.cap = Paint.Cap.ROUND
            for (i in 0 until 3) {
                val x = fmod(t * 20f + i * 90f, 1300f) - 100f
                val y = 420f + i * 40f
                val f = sin(t * 4f + i) * 10f
                k.beginPath(); k.moveTo(x - 26f, y - f); k.quadTo(x - 10f, y - 8f, x, y); k.quadTo(x + 10f, y - 8f, x + 26f, y - f); k.stroke()
            }
        }
        // veins knocked out of the leaves
        k.ss(hex(0xf4eddc)); k.lw = 6f; k.cap = Paint.Cap.BUTT
        k.beginPath(); k.moveTo(80f + mx, 2000f + my); k.quadTo(300f + mx, 1714f + my, 560f + mx, 1500f + my); k.stroke()
        k.beginPath(); k.moveTo(1000f, 2000f); k.quadTo(820f, 1786f, 640f, 1614f); k.stroke()
        k.fs(grain); k.fillRect(0f, 0f, SW, SH); k.fs(paper); k.fillRect(0f, 0f, SW, SH)
    }
}

