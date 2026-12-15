package com.trinineba.quotesonlock

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

/**
 * "Morning pour-over": a sunny kitchen table by the window. Coffee drips into the carafe, steam curls off the mug,
 * the sunbeam drifts across the wood, the plant on the sill sways and a sparrow drops by every 24 s. The carafe,
 * mug and notebook sit above the tab bar; below them there is only table.
 */
internal class MorningScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = morningWake(k, u)

    override val still = 20f

    private val motes = Array(50) { i -> floatArrayOf(hashD(i * 2.1f), hashD(i * 6.3f), hashD(i * 9.7f)) }

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun bg(): Layer = cached("bg", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 400f, 0f to hex(0xd9c4a8), 1f to hex(0xe9d8bf))); c.fillRect(0f, 0f, 300f, 400f)
        // the window
        c.saved {
            c.beginPath(); c.rect(56f, 64f, 188f, 262f); c.clip()
            c.fs(vlin(c, 64f, 326f, 0f to hex(0x8fb0cc), .45f to hex(0xe7c3a5), .8f to hex(0xf6c98a), 1f to hex(0xfbe0b0)))
            c.fillRect(56f, 64f, 188f, 262f)
            glowAt(c, 186f, 268f, 90f, 0xffe6b4, .7f)
            c.fs(hex(0xfff3d6)); c.dot(186f, 268f, 15f)
            c.fs(rgba(120, 130, 160, .55f)); c.beginPath(); c.moveTo(56f, 326f)
            var x = 56f
            while (x <= 244f) {
                c.lineTo(x, 300f - (floor(x / 18f).toInt() % 3) * 6f - (if (x > 100f && x < 108f) 14f else 0f)); x += 6f
            }
            c.lineTo(244f, 326f); c.fill()
            c.fs(rgba(90, 110, 120, .6f))
            for (i in 0 until 6) c.dot(66f + i * 34f, 318f, 14f + hashI(i) * 8f)
        }
        c.ss(hex(0xf6efe4)); c.lw = 8f; c.strokeRect(56f, 64f, 188f, 262f)
        c.lw = 5f; c.beginPath(); c.moveTo(150f, 64f); c.lineTo(150f, 326f); c.moveTo(56f, 196f); c.lineTo(244f, 196f); c.stroke()
        c.fs(hex(0xf2e9dc)); c.fillRect(44f, 326f, 212f, 12f); c.fs(rgba(0, 0, 0, .1f)); c.fillRect(44f, 338f, 212f, 3f)
        // the table
        c.fs(vlin(c, 398f, 650f, 0f to hex(0xa87b51), 1f to hex(0x7a5233))); c.fillRect(0f, 398f, 300f, 252f)
        c.ss(rgba(60, 35, 18, .35f)); c.lw = 1f
        for (i in -6..6) c.line(150f + i * 26f, 398f, 150f + i * 70f, 650f)
        c.ss(rgba(255, 230, 200, .07f))
        for (i in 0 until 70) {
            val y = 400f + hashI(i) * 250f; val x = hashD(i * 3f) * 300f
            c.beginPath(); c.moveTo(x, y); c.quadTo(x + 10f, y + 1f, x + 24f, y); c.stroke()
        }
        c.fs(rgba(60, 35, 18, .4f)); c.fillRect(0f, 398f, 300f, 2f)
        // the pot on the sill
        c.fs(hex(0xb8653d)); c.beginPath(); c.moveTo(66f, 296f); c.lineTo(102f, 296f); c.lineTo(98f, 326f); c.lineTo(70f, 326f); c.fill()
        c.fs(hex(0xa3552f)); c.fillRect(64f, 294f, 40f, 6f)
    }

    /** The soft shadows of the carafe and mug, and the notebook with its pencil. */
    private fun tableTop(): Layer = cached("top", MW, MH, MOCK) { c ->
        c.blurred(5f) {
            c.fs(rgba(70, 40, 15, .28f))
            c.beginPath(); c.moveTo(146f, 506f); c.lineTo(194f, 506f); c.lineTo(186f, 572f); c.lineTo(140f, 572f); c.fill()
            c.beginPath(); c.moveTo(66f, 500f); c.lineTo(108f, 500f); c.lineTo(100f, 560f); c.lineTo(60f, 560f); c.fill()
        }
        c.fs(rgba(0, 0, 0, .15f)); c.beginPath(); c.moveTo(222f, 476f); c.lineTo(292f, 470f); c.lineTo(300f, 522f); c.lineTo(226f, 528f); c.fill()
        c.fs(hex(0xf7f1e6)); c.beginPath(); c.moveTo(220f, 472f); c.lineTo(290f, 466f); c.lineTo(298f, 518f); c.lineTo(224f, 524f); c.fill()
        c.ss(rgba(120, 140, 170, .35f)); c.lw = .5f
        for (i in 1 until 8) c.line(221f + i * .5f, 472f + i * 6.5f, 291f + i, 466f + i * 6.5f)
        c.ss(rgba(80, 60, 50, .55f)); c.lw = .6f
        c.beginPath(); c.moveTo(232f, 484f); c.bezTo(244f, 480f, 250f, 486f, 262f, 481f)
        c.moveTo(232f, 491f); c.bezTo(240f, 488f, 252f, 492f, 270f, 487f); c.stroke()
        c.ss(hex(0xd9a441)); c.lw = 2.4f; c.line(240f, 512f, 286f, 494f)
        c.ss(hex(0x3a3a3a)); c.lw = 1f; c.line(286f, 494f, 290f, 492.5f)
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(bg(), 0f, 0f, MW, MH)
        // the plant on the sill, leaves swaying
        for (i in 0 until 6) {
            val bx = 84f; val by = 296f
            val ang = -PIF / 2f + (i - 2.5f) * .42f + sinf(t * .8f + i) * .05f; val len = 26f + hashI(i) * 18f
            val ex = bx + cosf(ang) * len; val ey = by + sinf(ang) * len
            k.ss(hex(0x4c6b3a)); k.lw = 1.2f; k.beginPath(); k.moveTo(bx, by); k.quadTo(bx, by - len * .5f, ex, ey); k.stroke()
            k.saved {
                k.translate(ex, ey); k.rotate(ang + PIF / 2f + sinf(t * 1.1f + i * 2f) * .1f)
                k.fs(hex(if (i % 2 == 1) 0x5f8a47 else 0x4d7a3b))
                k.beginPath(); k.moveTo(0f, 4f); k.quadTo(-11f, -6f, 0f, -16f); k.quadTo(11f, -6f, 0f, 4f); k.fill()
                k.ss(rgba(30, 50, 20, .4f)); k.lw = .5f; k.line(0f, 3f, 0f, -14f)
            }
        }
        sparrow(k, t)
        // the sunbeam on the table, drifting with the morning
        val d = sinf(t * .12f) * 8f
        fun beam() { k.beginPath(); k.moveTo(70f + d, 404f); k.lineTo(236f + d, 404f); k.lineTo(282f + d * 1.6f, 560f); k.lineTo(40f + d * 1.6f, 560f); k.fill() }
        k.saved { k.op = Op.SOFT_LIGHT; k.fs(rgba(255, 220, 150, .9f)); beam() }
        k.saved { k.op = Op.LIGHTER; k.fs(vlin(k, 404f, 560f, 0f to rgba(255, 200, 130, .2f), 1f to rgba(255, 200, 130, .04f))); beam() }
        k.fs(rgba(80, 50, 25, .22f))
        k.beginPath(); k.moveTo(151f + d, 404f); k.lineTo(156f + d, 404f); k.lineTo(166f + d * 1.6f, 560f); k.lineTo(158f + d * 1.6f, 560f); k.fill()
        k.beginPath(); k.moveTo(60f + d, 470f); k.lineTo(254f + d, 470f); k.lineTo(256f + d, 476f); k.lineTo(58f + d, 476f); k.fill()
        k.draw(tableTop(), 0f, 0f, MW, MH)
        // the carafe on the left
        val kx = 86f
        k.fs(rgba(0, 0, 0, .18f)); k.oval(kx + 8f, 506f, 28f, 6f)
        k.saved {
            k.beginPath(); k.moveTo(kx - 22f, 404f); k.lineTo(kx + 22f, 404f); k.lineTo(kx + 6f, 448f)
            k.quadTo(kx + 28f, 470f, kx + 24f, 498f); k.quadTo(kx, 508f, kx - 24f, 498f); k.quadTo(kx - 28f, 470f, kx - 6f, 448f); k.closePath()
            k.fs(rgba(230, 240, 245, .25f)); k.fill(); k.clip()
            k.fs(rgba(70, 35, 15, .85f)); k.fillRect(kx - 30f, 476f - sinf(t * .3f) * .4f, 60f, 40f)
            k.fs(rgba(255, 255, 255, .85f)); k.beginPath(); k.moveTo(kx - 22f, 404f); k.lineTo(kx + 22f, 404f); k.lineTo(kx + 4f, 440f); k.lineTo(kx - 4f, 440f); k.fill()
        }
        k.ss(rgba(255, 255, 255, .55f)); k.lw = .8f
        k.beginPath(); k.moveTo(kx - 22f, 404f); k.lineTo(kx - 6f, 448f); k.quadTo(kx - 28f, 470f, kx - 24f, 498f); k.stroke()
        k.fs(hex(0x7a4b2a)); k.beginPath(); k.moveTo(kx - 10f, 440f); k.lineTo(kx + 10f, 440f); k.lineTo(kx + 12f, 452f); k.lineTo(kx - 12f, 452f); k.fill()
        k.fs(hex(0xc9a072)); k.fillRect(kx - 2f, 444f, 4f, 4f)
        // the slow drip into the carafe
        val dp = fmod(t, 1.6f) / 1.6f
        if (dp < .6f) { k.fs(rgba(70, 35, 15, .8f)); k.dot(kx, 441f + dp * 56f, 1.2f) }
        // the mug on its saucer
        val mx = 168f
        k.fs(rgba(0, 0, 0, .2f)); k.oval(mx + 6f, 512f, 48f, 10f)
        k.fs(hex(0xefe7da)); k.oval(mx, 506f, 44f, 10f)
        k.fs(hex(0xd9cfbf)); k.oval(mx, 505f, 30f, 6f)
        k.fs(k.lin(mx - 28f, 0f, mx + 28f, 0f, 0f to hex(0xd2c6b3), .35f to hex(0xf8f2e8), 1f to hex(0xbcae98)))
        k.beginPath(); k.moveTo(mx - 27f, 450f); k.lineTo(mx - 24f, 500f); k.quadTo(mx, 508f, mx + 24f, 500f); k.lineTo(mx + 27f, 450f); k.fill()
        k.ss(hex(0xe8dfd1)); k.lw = 5f
        k.beginPath(); k.moveTo(mx + 26f, 462f); k.quadTo(mx + 44f, 464f, mx + 40f, 480f); k.quadTo(mx + 36f, 492f, mx + 24f, 490f); k.stroke()
        k.fs(hex(0xf4ede2)); k.oval(mx, 450f, 27f, 7f)
        k.fs(hex(0x4a2512)); k.oval(mx, 451f, 24f, 5.4f)
        k.fs(rgba(200, 150, 100, .5f)); k.oval(mx - 4f, 450f, 14f, 2.4f)
        k.fs(rgba(255, 255, 255, .7f)); k.oval(mx + 9f, 449.6f, 4f, 1f)
        // steam
        k.saved {
            k.cap = android.graphics.Paint.Cap.ROUND; k.join = android.graphics.Paint.Join.ROUND
            val sg = vlin(k, 444f, 294f, 0f to rgba(255, 255, 255, 0f), .15f to rgba(255, 255, 255, .3f), .7f to rgba(255, 250, 235, .22f), 1f to rgba(255, 255, 255, 0f))
            for (i in 0 until 3) {
                k.beginPath()
                for (j in 0..30) {
                    val y = 444f - j * 5f; val w = j * .8f
                    val x = mx - 10f + i * 10f + sinf(t * .9f + j * .22f + i * 2.1f) * w * .5f + sinf(t * .37f + i) * j * .3f
                    if (j == 0) k.moveTo(x, y) else k.lineTo(x, y)
                }
                k.ss(sg); k.lw = 5f - i; k.stroke()
            }
        }
        // a few warm motes in the beam
        k.saved {
            k.op = Op.LIGHTER
            for (m in motes) {
                val a = m[0]; val b = m[1]; val s = m[2]
                val y = 300f + fmod(b * 240f - t * (2f + s * 3f) + 2400f, 240f)
                val x = 60f + a * 190f + (y - 300f) * .3f + sinf(t * .6f + s * 9f) * 5f
                val tw = sinf(t * .8f + s * 12f)
                k.fs(rgba(255, 235, 190, .18f + .3f * tw * tw)); k.fillRect(x, y, .9f, .9f)
            }
        }
        mockVignette(k, .25f)
    }

    /** A sparrow lands on the far side of the glass, pecks a little and flies off, every 24 s. */
    private fun sparrow(k: Sk, t: Float) {
        val p = fmod(t, 24f)
        var bx: Float; var by: Float; var peck = 0f; var fly = false
        when {
            p < 1f -> { val u = sstep(0f, 1f, p); bx = lerp(262f, 206f, u); by = lerp(250f, 320f, u) - sinf(u * PIF) * 14f; fly = true }
            p < 9f -> {
                bx = 206f + (if (p > 4.5f) 8f * sstep(4.5f, 4.8f, p) else 0f)
                by = 320f - max(0f, sinf((p - 4.5f) * PIF / .3f)) * (if (p > 4.5f && p < 4.8f) 4f else 0f)
                peck = max(0f, sinf(p * 5f)).pow(6) * (if (fmod(p, 3f) < 1.2f) 1f else 0f)
            }
            p < 10f -> { val u = sstep(9f, 10f, p); bx = lerp(214f, 290f, u); by = lerp(320f, 220f, u); fly = true }
            else -> return
        }
        k.saved {
            k.beginPath(); k.rect(56f, 64f, 188f, 262f); k.clip(); k.translate(bx, by)
            k.fs(hex(0x6b4a32)); k.beginPath(); k.ellipse(0f, -5f, 7f, 4.5f, -.2f, 0f, TAU); k.fill()
            k.fs(hex(0xc9b49a)); k.beginPath(); k.ellipse(-1f, -3.5f, 5f, 2.6f, -.2f, 0f, PIF); k.fill()
            k.fs(hex(0x5a3b26)); k.dot(-6f, -9f + peck * 4f, 3.4f)
            k.fs(hex(0x2a2018)); k.beginPath(); k.moveTo(-9f, -9f + peck * 4f); k.lineTo(-12f, -8f + peck * 5f); k.lineTo(-9f, -7.6f + peck * 4f); k.fill()
            k.fs(hex(0x4a3020)); k.beginPath(); k.moveTo(6f, -6f); k.lineTo(13f, -9f); k.lineTo(12f, -5f); k.fill()
            if (fly) {
                val w = sinf(t * 30f) * 6f
                k.fs(hex(0x5a3b26)); k.beginPath(); k.moveTo(-2f, -7f); k.lineTo(4f, -12f - w); k.lineTo(6f, -6f); k.fill()
            } else {
                k.ss(hex(0x3a2a1a)); k.lw = .6f; k.line(-1f, -1f, -1f, 2f); k.line(2f, -1f, 2f, 2f)
            }
        }
    }
}
