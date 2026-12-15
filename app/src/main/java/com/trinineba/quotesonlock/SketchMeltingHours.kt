package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

private const val LOW_LIFT = 65f

/**
 * "Melting hours": an original surreal desert at a low sun, painted in brush strokes. A silver clock hangs over a
 * bare branch like warm wax and drips; a gold clock slumps off a stone slab; a pocket watch spreads into a puddle.
 * Now and then the hands spin backwards. An elephant on impossibly long legs crosses the horizon, a floating stone
 * opens a drawer and lets a small cloud go, and sand runs up the hourglass. The painted layers ship as pictures;
 * everything that moves is drawn here.
 */
internal class MeltingHoursScene : SketchScene() {
    override val still = 9f

    private val HOR = 372f
    private val SX = 88f
    private val EY = 566f - LOW_LIFT
    private val HX = 252f
    private val HY = 590f - LOW_LIFT
    private val hh = 64f
    private val S = 84f

    // the three painted clouds: width, x, y, speed, opacity (as laid out in the mockup)
    private val clouds = arrayOf(
        floatArrayOf(259.96f, 121.62f, 166.15f, 2.377f, .553f),
        floatArrayOf(259.07f, 30.05f, 207.95f, 1.146f, .693f),
        floatArrayOf(234.42f, 5.42f, 255.96f, 1.280f, .587f),
    )
    private val cloudIds = intArrayOf(R.drawable.mh_cloud0, R.drawable.mh_cloud1, R.drawable.mh_cloud2)

    private class Clock(val id: Int, val ink: Int) {
        var face: Bitmap? = null
        var bmp: Bitmap? = null
        var sk: Sk? = null
    }

    private val gold = Clock(R.drawable.mh_clock_gold, hex(0x2a1e14))
    private val silver = Clock(R.drawable.mh_clock_silver, hex(0x30241c))
    private val bronze = Clock(R.drawable.mh_clock_bronze, hex(0x2e1c10))
    private val mesh = MeshWarp(16)
    private val pt = FloatArray(2)

    /** The face with its hands at [hourA], [minA], ready to bend. */
    private fun handsOn(c: Clock, hourA: Float, minA: Float): Bitmap? {
        val face = c.face ?: picture(c.id, S, S)?.bmp?.also { c.face = it } ?: return null
        val b = c.bmp ?: Bitmap.createBitmap(face.width, face.height, Bitmap.Config.ARGB_8888).also { c.bmp = it }
        val k = c.sk ?: Sk(Canvas(b), b).also { c.sk = it }
        b.eraseColor(0)
        k.cv.drawBitmap(face, 0f, 0f, null)
        k.saved {
            k.scale(b.width / S)
            val r = S / 2
            fun hand(a: Float, l: Float, w: Float) = k.saved {
                k.translate(r, r); k.rotate(a)
                k.fs(c.ink); k.beginPath(); k.moveTo(-w, 4f); k.lineTo(-w * .6f, -l * .7f); k.lineTo(0f, -l); k.lineTo(w * .6f, -l * .7f); k.lineTo(w, 4f); k.fill()
                k.fs(rgba(255, 240, 210, .25f)); k.fillRect(-w * .3f, -l * .7f, w * .3f, l * .7f)
            }
            hand(hourA, r * .45f, 2f); hand(minA, r * .68f, 1.3f)
            k.fs(hex(0xb88a3a)); k.dot(r, r, 2.6f)
        }
        return b
    }

    /** Now and then the hands spin backwards for a moment; a new quote sends them spinning round twice. */
    private fun back(t: Float) = -TAU * sstep(0f, 1f, (fmod(t, 26f) - 20f) / 3.5f) + 2f * TAU * wakeRamp(waking, 0.05f, 2.4f)

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        val bg = picture(R.drawable.mh_bg, MW, MH)
        if (bg == null) { k.fs(hex(0x6f5a40)); k.fillRect(0f, 0f, MW, MH); return }
        k.draw(bg, 0f, 0f, MW, MH)
        // heat haze over the horizon
        var y = HOR - 22f
        while (y < HOR + 12f) {
            val a = sstep(HOR - 22f, HOR - 2f, y) * (1f - sstep(HOR + 2f, HOR + 12f, y))
            val dx = sinf(y * .9f + t * 2.2f) * .9f * a
            if (abs(dx) >= .05f) k.drawPart(bg, 0f, y, MW, 1f, dx, y, MW, 1f)
            y += 1f
        }
        val sb = .5f + .5f * sinf(t * .35f)
        k.fs(k.rad(SX, HOR, 0f, 120f + sb * 20f, 0f to rgba(255, 236, 196, .12f + sb * .1f), .3f to rgba(255, 222, 165, .1f + sb * .05f), 1f to rgba(255, 222, 165, 0f)))
        k.fillRect(0f, 200f, MW, HOR - 200f)
        // a pale moon, out in daylight
        k.fs(rgba(250, 246, 236, .42f)); k.dot(262f, 166f, 9f)
        k.fs(rgba(70, 110, 125, .28f)); k.dot(265f, 164f, 8f)
        val cl = Array(3) { picture(cloudIds[it], clouds[it][0], 34f) }
        for (i in 0 until 3) {
            val c = clouds[i]
            val l = cl[i] ?: continue
            val x = fmod(c[1] + t * c[3], MW + c[0]) - c[0]
            k.alpha = c[4]; k.draw(l, x, c[2], c[0], 34f)
        }
        k.alpha = 1f
        elephant(k, MW + 50f - fmod(t * 3.6f + 150f, MW + 110f), t)
        picture(R.drawable.mh_obj_top, 200f, 195f)?.let { k.draw(it, 60f, 210f) }
        picture(R.drawable.mh_obj_low, 275f, 105f)?.let { k.draw(it, 0f, 545f - LOW_LIFT) }

        // a pocket watch lying on the sand, slowly spreading into a puddle, its chain trailing
        handsOn(bronze, t * .02f + 2f, t * .24f)?.let { b ->
            val px = 168f
            val py = 397f
            val PR = 15f
            val m3 = .85f + .15f * sinf(t * .16f + 1f)
            k.fs(rgba(60, 34, 20, .25f)); k.oval(px + 6f, py + 4f, PR * 1.4f, PR * .3f)
            mesh.draw(k, b, S) { u, v, o ->
                val lobe = exp(-((u - .25f) / .35f).pow(2))
                val ooze = if (v > 0) v * v * PR * (.35f + .5f * lobe * m3) else 0f
                o[0] = px + u * PR * (1.15f + .1f * max(0f, v)) + sinf(v * 3f + t * .5f) * .4f
                o[1] = py + v * PR * .34f + ooze + sinf(u * 4f + t * .7f) * .25f
            }
            k.ss(rgba(214, 170, 90, .85f)); k.lw = .8f; k.dash = floatArrayOf(1.2f, .8f)
            k.beginPath(); k.moveTo(px - PR * 1.1f, py - 1f); k.bezTo(px - PR * 2f, py - 3f, px - PR * 2.2f, py + 6f, px - PR * 3.2f, py + 4f); k.stroke()
            k.dash = null
        }
        val bob = sinf(t * .7f) * 5f + sinf(t * .23f) * 2f
        k.fs(rgba(60, 34, 22, .2f + bob * .012f)); k.oval(102f, 404f, 22f - bob * .6f, 3.2f)
        val rock = picture(R.drawable.mh_rock, 76f, 76f)
        val bob2 = sinf(t * .5f + 2f) * 3f
        if (rock != null) { k.alpha = .7f; k.draw(rock, 118f - 11f, 316f + bob2 - 6f, 22f, 22f); k.alpha = 1f }
        k.fs(rgba(60, 34, 22, .12f)); k.oval(122f, 380f, 6f, 1f)
        val dc = fmod(t, 24f)
        val open = sstep(1f, 4f, dc) * (1f - sstep(13f, 16f, dc))
        k.saved {
            k.translate(54f, 192f + bob); k.rotate(sinf(t * .31f) * .025f)
            if (rock != null) k.draw(rock, -38f, -22f, 76f, 76f)
            // a drawer slides out of the stone, and lets a small cloud go
            if (open > .01f) {
                val ox = -open * 7f
                val oy = open * 3.5f
                k.fs(hex(0x2a1a12)); k.beginPath(); k.moveTo(-6f, 12f); k.lineTo(12f, 12f); k.lineTo(12f + ox, 12f + oy); k.lineTo(-6f + ox, 12f + oy); k.fill()
                k.fs(hex(0x6e4a30)); k.beginPath(); k.moveTo(-6f + ox, 12f + oy); k.lineTo(-6f, 12f); k.lineTo(-6f, 21f); k.lineTo(-6f + ox, 21f + oy); k.fill()
                k.fs(k.lin(0f, 12f + oy, 0f, 21f + oy, 0f to hex(0xc49466), 1f to hex(0x8a5e3a))); k.fillRect(-6f + ox, 12f + oy, 18f, 9f)
                k.fs(hex(0xd9b070)); k.dot(3f + ox, 16.5f + oy, 1.3f)
            } else {
                k.ss(rgba(40, 24, 14, .55f)); k.lw = .7f; k.strokeRect(-6f, 12f, 18f, 9f)
                k.fs(rgba(217, 176, 112, .7f)); k.dot(3f, 16.5f, 1.1f)
            }
        }
        val ct = dc - 4.5f
        val c0 = cl[0]
        if (ct > 0f && ct < 17f && c0 != null) {
            val q = ct / 17f
            val cw = 18f + q * 50f
            val chh = cw * .2f
            k.alpha = min(1f, ct * .8f) * (1f - sstep(.6f, 1f, q)) * .75f
            k.draw(c0, 50f - open * 7f + q * 70f - cw / 2f, 207f + bob * (1f - q) - q * 40f - chh / 2f, cw, chh)
            k.alpha = 1f
        }

        silverClock(k, t)
        goldClock(k, t)

        // sand in the hourglass, running up
        k.fs(hex(0xf2cf8c))
        for (i in 0 until 7) {
            val ph = fmod(t * .9f + i / 7f, 1f)
            val yy = HY + hh / 2f - 12f - ph * (hh / 2f + 4f)
            k.fillRect(HX - .6f + sinf(i * 7f + t) * .3f, yy, 1.2f, 1.6f)
        }
        k.draw(overlay(), 0f, 0f, MW, MH)
    }

    /** The silver clock, draped over the branch like warm wax, with a drip that falls and ripples the sand. */
    private fun silverClock(k: Sk, t: Float) {
        val b = handsOn(silver, -t * .0087f + 1.2f + back(t + 9f) / 12f, t * .104f + back(t + 9f)) ?: return
        val sway = sinf(t * .45f) * .9f + sinf(t * .17f) * .5f
        val bx = 186f
        val by = 249f
        val RS = 31f
        val m2 = .9f + .1f * sinf(t * .2f) + .04f * sinf(t * .53f)
        val l2 = .55f + .45f * sinf(t * .14f + 1f)
        k.fs(rgba(70, 40, 30, .16f)); k.oval(bx + 40f, 400f, 16f, 2.4f)
        val VB = -.5f
        val map: (Float, Float, FloatArray) -> Unit = { u, v, o ->
            if (v < VB) {
                val q = VB - v
                o[0] = bx + u * RS * (.92f - q * .2f); o[1] = by - q * RS * .32f - .5f + sinf(u * 3f + t * .4f) * .4f
            } else {
                val d = v - VB
                val la = exp(-((u + .12f) / .38f).pow(2))
                val lb = exp(-((u - .5f) / .2f).pow(2))
                val sag = 1f + .8f * la * m2 + 1.7f * lb * l2 * m2
                val ripple = sinf(d * 6f - t * .8f + u * 2.5f) * .035f * d
                o[1] = by + RS * .84f * (d * .7f * sag + d * d * .42f * sag * m2) + sinf(u * 5f + t * .6f) * .8f * d
                val pull = if (lb > la) .5f else -.1f
                val pw = max(la, lb)
                o[0] = bx + RS * (u * (1f - .3f * min(1f, d) * abs(u)) + (pull - u) * .62f * min(1f, d * .8f).pow(1.4f) * pw * m2 + ripple) + sway * d * d * 2.2f
            }
        }
        mesh.draw(k, b, S, map)
        // the branch over the fold
        k.ss(hex(0x3d2a20)); k.cap = Paint.Cap.ROUND; k.lw = 3.2f
        k.beginPath(); k.moveTo(210f, 254f); k.quadTo(188f, 248f, 160f, 250f); k.stroke()
        k.ss(rgba(214, 160, 104, .6f)); k.lw = 1f
        k.beginPath(); k.moveTo(206f, 252.5f); k.quadTo(188f, 247f, 162f, 249f); k.stroke()
        // a drop gathers on the drip, falls, and the sand ripples like water
        map(.5f, .86f, pt)
        val tipX = pt[0]
        val tipY = pt[1]
        val dropT = fmod(t + 4f, 14f)
        val grow = clampf(dropT / 5f, 0f, 1f)
        val fallT = dropT - 5.6f
        val groundY = 398f
        fun drop(x: Float, y: Float, rx: Float, ry: Float) {
            k.fs(hex(0xc9cbc6)); k.oval(x, y, rx, ry)
            k.fs(rgba(255, 255, 250, .85f)); k.dot(x - rx * .35f, y - ry * .3f, max(.4f, rx * .3f))
        }
        if (fallT < 0f) {
            val r = 1f + grow * 2.2f
            k.ss(hex(0xbfc0ba)); k.lw = r * .9f; k.line(tipX, tipY - 2f, tipX, tipY + r * .6f)
            drop(tipX, tipY + r * .9f, r * .8f, r * (1f + grow * .5f))
        } else {
            val y = tipY + 3f + 300f * fallT * fallT
            if (y < groundY) drop(tipX, y, 1.6f, 2.8f)
            else {
                val hitT = sqrt(max(0f, groundY - tipY - 3f) / 300f)
                val rt = fallT - hitT
                for (i in 0 until 3) {
                    val q = rt - i * .55f
                    if (q < 0f || q > 3.2f) continue
                    val rr = 3f + q * 16f
                    val al = (1f - q / 3.2f) * .5f
                    k.lw = 1.1f
                    k.ss(rgba(255, 238, 200, al)); k.beginPath(); k.ellipse(tipX, groundY, rr, rr * .16f, 0f, 0f, TAU); k.stroke()
                    k.ss(rgba(80, 45, 25, al * .6f)); k.beginPath(); k.ellipse(tipX, groundY + 1.2f, rr, rr * .16f, 0f, 0f, TAU); k.stroke()
                }
            }
        }
        k.cap = Paint.Cap.BUTT
    }

    /** The gold clock, slumping off the front of the slab, with a thin trickle of gold creeping down the stone. */
    private fun goldClock(k: Sk, t: Float) {
        val b = handsOn(gold, -t * .0145f + 4f + back(t) / 12f, -t * .174f + 2f + back(t)) ?: return
        val cx0 = 90f
        val RG = 38f
        val m1 = .88f + .12f * sinf(t * .17f) + .04f * sinf(t * .47f)
        val l1 = .5f + .5f * sinf(t * .11f + 2.5f)
        val E = -.22f
        val map: (Float, Float, FloatArray) -> Unit = { u, v, o ->
            if (v < E) {
                val q = E - v
                o[0] = cx0 + u * RG * (1f + .03f * sinf(t * .6f + v * 3f)); o[1] = EY - q * RG * .34f + sinf(u * 3.5f + t * .5f) * .7f * q
            } else {
                val d = v - E
                val la = exp(-((u + .32f) / .42f).pow(2))
                val lb = exp(-((u - .48f) / .19f).pow(2))
                val sag = 1f + .75f * la * m1 + 1.8f * lb * l1 * m1
                val ripple = sinf(d * 5.5f - t * .7f + u * 2f) * .03f * d
                val roll = min(d, .18f) * .5f
                o[1] = EY + RG * .88f * (roll * .2f + max(0f, d - .02f) * .66f * sag + d * d * .4f * sag * m1)
                val pull = if (lb > la) .48f else -.32f
                val pw = max(la, lb)
                o[0] = cx0 + RG * (u * (1f - .25f * min(1f, d) * abs(u)) + (pull - u) * .6f * min(1f, d * .8f).pow(1.4f) * pw * m1 + ripple + d * d * .06f)
            }
        }
        val gt = FloatArray(2).also { map(-.32f, .93f, it) }
        val gt2 = FloatArray(2).also { map(.48f, .86f, it) }
        k.fs(rgba(40, 18, 6, .3f)); k.beginPath(); k.moveTo(cx0 - RG + 4f, EY + 3f); k.quadTo(gt[0] + 4f, gt[1] + 10f, gt2[0] + 5f, gt2[1] + 6f); k.lineTo(cx0 + RG + 4f, EY + 3f); k.fill()
        mesh.draw(k, b, S, map)
        k.ss(rgba(255, 244, 210, .55f)); k.lw = 1.1f
        k.beginPath(); k.moveTo(cx0 - RG + 5f, EY + .5f); k.quadTo(cx0, EY + 2.5f, cx0 + RG - 5f, EY + .5f); k.stroke()
        val tr = fmod(t * .05f, 1f)
        val tl = sstep(0f, .7f, tr) * max(0f, 640f - LOW_LIFT - gt2[1]) * .9f
        val ta = 1f - sstep(.8f, 1f, tr)
        if (tl > 1f) {
            k.ss(rgba(214, 165, 66, .85f * ta)); k.lw = 1.8f; k.cap = Paint.Cap.ROUND
            k.beginPath(); k.moveTo(gt2[0], gt2[1] - 2f); k.quadTo(gt2[0] + 1.5f, gt2[1] + tl * .5f, gt2[0] + .5f, gt2[1] + tl); k.stroke()
            k.cap = Paint.Cap.BUTT
            k.fs(rgba(230, 185, 90, ta)); k.oval(gt2[0] + .5f, gt2[1] + tl + 1f, 1.6f, 2.2f)
        }
    }

    /** An elephant on impossibly long, thin legs, crossing the far horizon, with its long shadow. */
    private fun elephant(k: Sk, x: Float, t: Float) {
        val gy = HOR + 1f
        val legL = 62f
        val by = gy - legL
        val ph = t * 1.6f
        k.saved {
            k.translate(x, 0f)
            k.fs(rgba(70, 45, 40, .18f))
            k.beginPath(); k.moveTo(-10f, gy + 1f); k.lineTo(12f, gy + 1f); k.lineTo(78f, gy + 6f); k.lineTo(60f, gy + 7f); k.fill()
            k.beginPath(); k.path.blob(70f, gy + 6f, 13f, 1.6f, .06f); k.fill()
            k.ss(rgba(82, 66, 74, .78f)); k.cap = Paint.Cap.ROUND; k.lw = 1.1f
            val legs = floatArrayOf(-8f, 0f, -5f, PIF, 7f, PIF, 10f, 0f)
            for (i in 0 until 4) {
                val lx = legs[i * 2]
                val o = legs[i * 2 + 1]
                val sw = sinf(ph + o)
                val lift = max(0f, cosf(ph + o)) * 2.4f
                k.alpha = if (i % 2 == 1) .75f else 1f
                k.beginPath(); k.moveTo(lx, by + 4f); k.lineTo(lx + sw * 2f - 1.5f, by + legL * .5f); k.lineTo(lx + sw * 5f, gy - lift); k.stroke()
            }
            k.alpha = 1f
            val bb = sinf(ph * 2f) * .6f
            k.fs(rgba(86, 70, 78, .85f)); k.oval(1f, by + bb, 17f, 9.5f); k.oval(-14f, by - 2f + bb, 6.5f, 6f)
            k.fs(rgba(70, 56, 64, .9f)); k.beginPath(); k.path.blob(-10f, by + bb, 5f, 8f, .25f); k.fill()
            k.ss(rgba(240, 225, 200, .8f)); k.lw = 1f
            k.beginPath(); k.moveTo(-18f, by + 3f + bb); k.quadTo(-22f, by + 6f, -24f, by + 4f); k.stroke()
            k.ss(rgba(86, 70, 78, .85f)); k.lw = 2f
            k.beginPath(); k.moveTo(-19f, by + bb); k.quadTo(-23f, by + 10f, -20f + sinf(ph) * 1.5f, by + 17f); k.stroke()
            // a saddle cloth and an obelisk on its back
            k.fs(rgba(150, 70, 60, .7f)); k.fillRect(-4f, by - 8f + bb, 11f, 5f)
            k.fs(rgba(205, 170, 130, .85f)); k.beginPath(); k.moveTo(-1f, by - 8f + bb); k.lineTo(4f, by - 8f + bb); k.lineTo(1.5f, by - 34f + bb); k.fill()
            k.fs(rgba(255, 215, 160, .35f)); k.beginPath(); k.ellipse(-3f, by - 3f + bb, 9f, 3f, 0f, PIF, TAU); k.fill()
            k.cap = Paint.Cap.BUTT
        }
    }

    /** Linen weave and a soft vignette, laid over everything. */
    private fun overlay(): Layer = cached("ov", MW, MH, MOCK * .6f) { v ->
        v.fs(v.rad(MW / 2f, MH * .5f, MH * .3f, MH * .75f, 0f to rgba(30, 14, 6, 0f), 1f to rgba(30, 14, 6, .38f)))
        v.fillRect(0f, 0f, MW, MH)
        val r = Rnd(11)
        for (i in 0 until 9000) {
            val x = r.f() * MW
            val y = r.f() * MH
            val hz = r.f() < .5f
            v.fs(if (r.f() < .5f) rgba(255, 245, 225, .035f) else rgba(30, 18, 8, .035f))
            v.fillRect(x, y, if (hz) 2f + r.f() * 3f else .5f, if (hz) .5f else 2f + r.f() * 3f)
        }
        for (i in 0 until 2500) {
            v.fs(if (r.f() < .5f) rgba(255, 248, 230, r.f() * .07f) else rgba(20, 10, 4, r.f() * .07f))
            v.fillRect(r.f() * MW, r.f() * MH, 1f, 1f)
        }
    }
}
