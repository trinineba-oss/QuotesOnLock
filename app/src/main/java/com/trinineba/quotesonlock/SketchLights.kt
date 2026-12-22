package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/* Drawn themes about light at night: a neon sign in the rain, an art deco tower, a tropical sunset. See [SketchArt]. */

// ================= Neon in the rain =================
/** A neon moon and star buzzing on a wet brick wall, mirrored in the street, rain lit pink as it falls past. */
internal class NeonScene : SketchScene() {
    private val drops: Array<FloatArray>
    private val splash: Array<FloatArray>
    init {
        val r = Rnd(41)
        drops = Array(200) { floatArrayOf(r.f() * SW, r.f() * SH, 30f + r.f() * 60f, 0.35f + r.f() * 0.5f) }
        splash = Array(26) { floatArrayOf(r.f() * SW, 1760f + r.f() * 560f, r.f()) }
    }
    private val bricks by lazy {
        val bmp = Sk.tile(512) { k ->
            val r2 = Rnd(5)
            k.fs(hex(0x121016)); k.fillRect(0f, 0f, 512f, 512f)
            var y = 0
            while (y < 512) {
                var x = -((y / 64) % 2) * 64
                while (x < 512) {
                    val v = (24 + r2.f() * 16).toInt()
                    k.fs(k.lin(0f, y.toFloat(), 0f, y + 58f, 0f to rgb(v + 14, v + 4, v + 8), 1f to rgb(v, v - 4, v + 2)))
                    k.fillRect(x + 4f, y + 4f, 120f, 56f)
                    for (q in 0 until 30) { k.fs(rgba(0, 0, 0, r2.f() * 0.3f)); k.fillRect(x + 4f + r2.f() * 118f, y + 4f + r2.f() * 54f, 2f, 2f) }
                    x += 128
                }
                y += 64
            }
        }
        Sk.pattern(bmp)
    }
    private val moon = SPath().apply { arc(500f, 1000f, 260f, 0.55f, 2 * PIF - 0.55f, false); arc(610f, 935f, 225f, 2 * PIF - 0.95f, 0.95f, true); close() }
    private val star = SPath().apply {
        for (i in 0 until 5) {
            val a = -PIF / 2 + i * 4 * PIF / 5
            val x = 840f + cos(a) * 80f
            val y = 700f + sin(a) * 80f
            if (i > 0) lineTo(x, y) else moveTo(x, y)
        }
        close()
    }
    private val bar = SPath().apply { moveTo(260f, 1380f); lineTo(560f, 1380f); moveTo(620f, 1380f); lineTo(700f, 1380f) }
    private val tubes = listOf(Triple(moon, intArrayOf(255, 60, 170), "moon"), Triple(star, intArrayOf(90, 225, 255), "star"), Triple(bar, intArrayOf(255, 190, 80), "bar"))
    private var reflKey = -1
    private var refl: Layer? = null
    override val still = 9f

    /** A tube's glow at full strength, painted once; it is laid down fainter while the tube buzzes. */
    private fun glow(i: Int): Layer {
        val (p, c, name) = tubes[i]
        return cached("glow-$name", SW, 1740f, 0.5f) { k ->
            k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND
            for ((w, a, b) in listOf(Triple(110f, .14f, 50f), Triple(50f, .3f, 20f), Triple(22f, .6f, 6f))) {
                k.blurred(b) { k.ss(rgba(c[0], c[1], c[2], a)); k.lw = w; k.stroke(p) }
            }
        }
    }

    private fun sign(k: Sk, on: FloatArray, board: Boolean) {
        // a little smaller and higher than in the sketch, so the quote card sits below it
        k.save(); k.translate(540f, 470f); k.scale(0.75f); k.translate(-540f, -470f)
        if (board) {
            k.fs(rgba(10, 8, 14, .75f)); k.beginPath(); k.path.roundRect(180f, 560f, 760f, 900f, 30f); k.fill()
            k.fs(hex(0x3a3540)); for ((x, y) in listOf(210f to 590f, 910f to 590f, 210f to 1430f, 910f to 1430f)) k.dot(x, y, 9f)
        }
        for (i in tubes.indices) {
            val (p, c, _) = tubes[i]
            val o = on[i]
            k.saved { k.alpha = o; k.draw(glow(i), 0f, 0f) }
            k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND
            k.ss(rgba(c[0], c[1], c[2], 0.25f + 0.5f * o)); k.lw = 16f; k.stroke(p)
            k.ss(if (o > 0.5f) rgba(255, 245, 252, 0.95f * o) else rgba(c[0], c[1], c[2], .25f)); k.lw = 7f; k.stroke(p)
        }
        k.cap = Paint.Cap.BUTT; k.join = Paint.Join.MITER
        // painted-out "back" of the tube where it doubles back, and the electrodes at the tube ends
        k.ss(hex(0x120e16)); k.lw = 10f; k.line(560f, 1380f, 620f, 1380f)
        k.fs(hex(0x5a5560)); for (x in floatArrayOf(255f, 705f)) k.fillRect(x - 8f, 1380f - 9f, 16f, 18f)
        k.restore()
    }

    override fun draw(k: Sk, t: Float) {
        val b1 = if (sin(t * 0.7f) > 0.96f) (if (sin(t * 47f) > 0f) 0 else 1) else 2
        val b2 = if (sin(t * 0.41f + 2f) > 0.985f) 0 else 1
        val on = floatArrayOf(floatArrayOf(0.15f, 0.9f, 1f)[b1], if (b2 == 1) 1f else 0.1f, 1f)
        // a new quote: the tubes stutter off one after another, then buzz back on in turn
        val w = waking
        if (w >= 0f) for (i in on.indices) {
            val off0 = 0.05f + 0.15f * i
            val on0 = 0.8f + 0.3f * i
            on[i] = when {
                w < off0 -> on[i]
                w < off0 + 0.3f -> if (sin(w * 80f + i * 3f) > 0f) 0.12f else 0.9f
                w < on0 -> 0.08f
                w < on0 + 0.4f -> if (sin(w * 65f + i * 5f) > -0.3f) 1f else 0.1f
                else -> on[i]
            }
        }
        k.fs(bricks); k.fillRect(0f, 0f, SW, 1720f)
        val buzz = if (sin(t * 0.7f) > 0.96f) 0.3f else 1f
        k.fs(k.rad(540f, 870f, 50f, 1000f, 0f to rgba(255, 60, 170, 0.4f * buzz), .6f to rgba(120, 60, 200, 0.15f * buzz), 1f to rgba(0, 0, 0, 0f))); k.fillRect(0f, 0f, SW, 1720f)
        // wet streaks: water running down the bricks catching the pink light
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 18) {
                val x = 120f + i * 50f + sin(i * 3f) * 20f
                val y0 = 300f + (i * 137) % 600
                val yy = fmod(y0 + t * 40f * (0.5f + (i % 3) * 0.3f), 1700f)
                k.fs(k.lin(0f, yy - 200f, 0f, yy, 0f to rgba(255, 90, 190, 0f), 1f to rgba(255, 120, 200, 0.25f * buzz))); k.fillRect(x, yy - 200f, 3f, 200f)
            }
        }
        k.fs(rgba(5, 5, 15, .25f)); k.fillRect(0f, 0f, SW, 1720f)
        sign(k, on, true)
        // a drainpipe and the kerb
        k.fs(hex(0x1a181e)); k.fillRect(1000f, 0f, 34f, 1720f); k.fs(rgba(255, 90, 190, .15f)); k.fillRect(1000f, 0f, 6f, 1720f)
        k.fs(hex(0x18161c)); k.fillRect(0f, 1700f, SW, 40f)
        // the wet street: the sign (repainted only when its flicker changes), flipped and sliced into rippling strips
        k.fs(hex(0x0a0910)); k.fillRect(0f, 1740f, SW, SH - 1740f)
        val key = b1 * 2 + b2
        if (key != reflKey || refl == null) {
            refl = Sk.layer(SW, 1740f, min(1f, px) * 0.4f) { q -> sign(q, on, false) }
            reflKey = key
        }
        val rf = refl!!
        var y = 0f
        k.save()
        while (y < SH - 1740f) {
            val sy = 1740f - y * 1.7f
            val dx = sin(y * 0.09f + t * 4f) * (2f + y * 0.03f) + sin(y * 0.023f - t * 1.3f) * 6f
            k.alpha = max(0.12f, 0.7f - y / 900f)
            k.drawPart(rf, 0f, sy - 10f, SW, 10f, dx, 1740f + y, SW, 6f)
            y += 6f
        }
        k.restore()
        // rings where drops hit the puddles
        k.lw = 2f
        for (s in splash) {
            val p = fmod(t * 0.9f + s[2], 1f)
            k.ss(rgba(255, 200, 240, 0.35f * (1f - p)))
            k.beginPath(); k.ellipse(s[0], s[1], 10f + p * 70f, (10f + p * 70f) * 0.22f, 0f, 0f, 7f); k.stroke()
        }
        // rain, lit pink near the sign
        for (d in drops) {
            val yy = fmod(d[1] + t * 1700f * d[3], SH + 100f) - 50f
            val near = max(0f, 1f - hypot(d[0] - 540f, yy - 1000f) / 700f)
            k.ss(rgba((200 + 55 * near).roundToInt(), (210 - 120 * near).roundToInt(), 255, 0.18f + 0.35f * near)); k.lw = 2f
            k.line(d[0], yy, d[0] - 7f, yy + d[2])
        }
    }
}

// ================= Art deco =================
/** A gilded skyscraper at night: a sunburst fan, searchlights, chasing bulbs, windows lighting floor by floor. */
internal class DecoScene : SketchScene() {
    override val still = 12f

    override fun draw(k: Sk, t: Float) {
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0x05070d), .6f to hex(0x0c0f1a), 1f to hex(0x070706))); k.fillRect(0f, 0f, SW, SH)
        val p = fmod(t * 0.05f, 1.6f) - 0.3f
        val sh = k.lin(0f, 0f, SW, SH, 0f to hex(0x8a6a2a), max(0f, p - 0.15f) to hex(0xb8913f), min(1f, max(0f, p)) to hex(0xf8e09a), min(1f, max(0f, p + 0.15f)) to hex(0xb8913f), 1f to hex(0x7a5a20))
        // the skyline stands under the clock
        k.save(); k.translate(540f, 2150f); k.scale(0.84f); k.translate(-540f, -2150f)
        // two searchlights sweeping the sky from behind the tower
        k.saved {
            k.op = Op.LIGHTER
            for ((x0, ph) in listOf(360f to 0f, 720f to 2.2f)) {
                // a new quote: the two searchlights swing in and cross over the tower
                val cross = wakeBell(waking, 0.05f, 2.5f)
                val a = lerp(-PIF / 2 + sin(t * 0.3f + ph) * 0.5f, -PIF / 2 + (if (x0 < 540f) 0.42f else -0.42f), cross)
                val l = 2100f
                k.fs(k.lin(x0, 1700f, x0 + cos(a) * l, 1700f + sin(a) * l, 0f to rgba(255, 240, 200, .22f), 1f to rgba(255, 240, 200, 0f)))
                k.beginPath(); k.moveTo(x0, 1700f); k.lineTo(x0 + cos(a - 0.05f) * l, 1700f + sin(a - 0.05f) * l); k.lineTo(x0 + cos(a + 0.05f) * l, 1700f + sin(a + 0.05f) * l); k.closePath(); k.fill()
            }
        }
        // stars as small gold crosses
        k.ss(rgba(240, 210, 140, .6f)); k.lw = 2f
        for (i in 0 until 40) {
            val x = ((i * 263) % 1080).toFloat()
            val y = 120f + (i * 151) % 900
            val s = 4f + (i % 3) * 3f
            k.alpha = 0.4f + 0.6f * abs(sin(t * 0.8f + i))
            k.line(x - s, y, x + s, y); k.line(x, y - s, x, y + s)
        }
        k.alpha = 1f
        // the sunburst fan
        k.ss(sh)
        for (i in 0..36) {
            val a = PIF + i / 36f * PIF
            k.lw = if (i % 2 == 1) 1.5f else 3.5f
            k.line(540f + cos(a) * 160f, 1150f + sin(a) * 160f, 540f + cos(a) * 640f, 1150f + sin(a) * 640f)
        }
        for (r in floatArrayOf(160f, 186f, 640f, 662f)) { k.lw = 2f; k.beginPath(); k.arc(540f, 1150f, r, PIF, 0f); k.stroke() }
        // smaller towers either side
        for (s in intArrayOf(-1, 1)) for ((dx, hw, top) in listOf(Triple(330f, 70f, 1350f), Triple(430f, 50f, 1500f))) {
            val x = 540f + s * dx
            k.fs(hex(0x0b0c12)); k.fillRect(x - hw, top, hw * 2, 2000f - top); k.ss(sh); k.lw = 2f; k.strokeRect(x - hw, top, hw * 2, 2000f - top)
            var y = top + 30f
            while (y < 1990f) {
                for (kk in -1..1) {
                    val lit = ((y * 7 + x + kk * 13).roundToInt() % 5) == 0 || sin(t * 0.2f + y + x) > 0.85f
                    k.fs(if (lit) rgba(255, 214, 120, .85f) else rgba(255, 214, 120, .06f)); k.fillRect(x + kk * hw * 0.55f - 6f, y, 12f, 16f)
                }
                y += 34f
            }
        }
        // the main tower: setbacks with gold edges and pinstripes, a mast
        for ((hw, y0, y1) in STEPS) {
            k.fs(k.lin(540f - hw, 0f, 540f + hw, 0f, 0f to hex(0x15151c), .5f to hex(0x0a0a10), 1f to hex(0x1d1a14))); k.fillRect(540f - hw, y0, hw * 2, y1 - y0)
            k.ss(sh); k.lw = 3.5f; k.strokeRect(540f - hw, y0, hw * 2, y1 - y0); k.fs(sh); k.fillRect(540f - hw - 10f, y0 - 6f, hw * 2 + 20f, 6f)
        }
        k.ss(sh); k.lw = 4f; k.line(540f, 260f, 540f, 460f)
        k.fs(rgba(255, 80, 60, if (sin(t * 2.5f) > 0f) 1f else 0.2f)); k.dot(540f, 256f, 8f)
        k.lw = 1.2f
        var x = -150f
        while (x <= 150f) { k.line(540f + x, 1180f, 540f + x, 1980f); x += 25f }
        val lit = floor(t * 3f).toInt() % 66
        for (r in 0 until 21) for (kk in -2..2) {
            val idx = r * 3 + (kk + 2) % 3
            val on = idx <= lit || (idx * 7 + r) % 11 == 0
            k.fs(if (on) rgba(255, 214, 120, .92f) else rgba(255, 214, 120, .07f)); k.fillRect(540f + kk * 56f - 10f, 1950f - r * 37f, 20f, 22f)
        }
        // a chevron fountain at the foot
        k.ss(sh)
        for (kk in 0 until 6) { k.lw = 2.5f; k.beginPath(); k.moveTo(540f - 300f + kk * 30f, 2060f + kk * 22f); k.lineTo(540f, 2010f + kk * 22f); k.lineTo(540f + 300f - kk * 30f, 2060f + kk * 22f); k.stroke() }
        // bulbs round the arch, chasing
        for (i in 0..34) {
            val a = PIF + i / 34f * PIF
            val bx = 540f + cos(a) * 710f
            val by = 1150f + sin(a) * 710f
            // a new quote: the chase runs once round the arch, quickly, every bulb flaring as it passes
            val on = (floor(t * 7f + 70f * wakeRamp(waking, 0f, 2.4f)).toInt() - i) % 35
            val b = if (on in 0..8) 1f - on / 9f else 0.15f + 0.25f * wakeBell(waking, 0f, 2.6f)
            k.fs(k.rad(bx, by, 0f, 34f, 0f to rgba(255, 242, 205, b), .3f to rgba(255, 200, 110, b * 0.6f), 1f to rgba(255, 200, 110, 0f))); k.fillRect(bx - 34f, by - 34f, 68f, 68f)
        }
        k.restore()
        // a stepped (ziggurat) frame with corner fans
        k.ss(sh); k.lw = 4f; k.strokeRect(50f, 50f, SW - 100f, SH - 100f); k.lw = 1.5f; k.strokeRect(70f, 70f, SW - 140f, SH - 140f)
        for (c in CORNERS) for (kk in 1..4) {
            k.beginPath(); k.moveTo(c[0] + c[2] * kk * 26f, c[1]); k.lineTo(c[0] + c[2] * kk * 26f, c[1] + c[3] * kk * 26f); k.lineTo(c[0], c[1] + c[3] * kk * 26f); k.stroke()
        }
    }

    private companion object {
        val STEPS = listOf(Triple(160f, 1150f, 2000f), Triple(118f, 900f, 1150f), Triple(84f, 720f, 900f), Triple(56f, 580f, 720f), Triple(28f, 460f, 580f))
        val CORNERS = arrayOf(floatArrayOf(70f, 70f, 1f, 1f), floatArrayOf(SW - 70f, 70f, -1f, 1f), floatArrayOf(70f, SH - 70f, 1f, -1f), floatArrayOf(SW - 70f, SH - 70f, -1f, -1f))
    }
}

// ================= Sunset silhouettes =================
/** Palms, a heron and a sailboat black against a tropical sunset, the sky rippling in the water below. */
internal class SunsetScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = sunsetWake(k, u)

    private val blk = hex(0x0a0507)
    private val DROP = 260f
    private val reflection = SlowLayer(0.25f)
    override val still = 9f

    private fun palm(c: Sk, x: Float, y: Float, h: Float, lean: Float, t: Float, seed: Float, s: Float = 1f) {
        c.fs(blk); c.ss(blk); c.cap = Paint.Cap.BUTT
        val tx = x + lean
        val ty = y - h
        // a ringed, curving trunk, thicker at the base
        for (i in 0 until 40) {
            val u = i / 40f
            val u2 = (i + 1) / 40f
            c.lw = (30f - 14f * u) * s
            c.line(lerp(x, tx, u) + sin(u * PIF) * lean * 0.25f, lerp(y, ty, u), lerp(x, tx, u2) + sin(u2 * PIF) * lean * 0.25f, lerp(y, ty, u2))
        }
        // coconuts
        for (kk in 0 until 4) c.dot(tx - 18f + kk * 12f, ty + 20f + (kk % 2) * 10f, 13f * s)
        // fronds: a curved rib with many narrow leaflets that droop toward the tip
        for (kk in 0 until 11) {
            val a = -PIF / 2 + (kk - 5) * 0.36f + sin(t * 0.9f + kk * 0.7f + seed) * 0.05f
            val l = (280f + (kk % 3) * 50f) * s
            val droop = 0.5f + abs(kk - 5) * 0.13f
            val ex = tx + cos(a) * l
            val ey = ty + sin(a) * l * 0.45f + l * droop * 0.55f
            val mx = tx + cos(a) * l * 0.55f
            val my = ty + sin(a) * l * 0.85f
            c.lw = 6f * s; c.beginPath(); c.moveTo(tx, ty); c.quadTo(mx, my, ex, ey); c.stroke()
            val dir = kotlin.math.atan2(ey - ty, ex - tx)
            c.lw = 3.5f * s
            for (j in 2 until 22) {
                val u = j / 22f
                val px = (1 - u) * (1 - u) * tx + 2 * u * (1 - u) * mx + u * u * ex
                val py = (1 - u) * (1 - u) * ty + 2 * u * (1 - u) * my + u * u * ey
                val len = 80f * s * sin(PIF * min(1f, u * 1.1f))
                for (sd in intArrayOf(-1, 1)) {
                    val la = dir + sd * 1.1f + 0.5f
                    c.beginPath(); c.moveTo(px, py); c.quadTo(px + cos(la) * len * 0.5f, py + sin(la) * len * 0.5f - 6f, px + cos(la) * len, py + sin(la) * len + 18f); c.stroke()
                }
            }
        }
    }

    private fun sky(c: Sk, t: Float) {
        c.fs(c.lin(0f, 0f, 0f, 1460f, 0f to hex(0x1d0f3e), .3f to hex(0x6a2468), .55f to hex(0xd84a4a), .78f to hex(0xff9a3c), 1f to hex(0xffd77a))); c.fillRect(0f, 0f, SW, 1460f)
        // clouds, lit pink and gold from below
        for (cl in CLOUDS) {
            val (cx, cy, w, sp) = cl
            val x = fmod(cx + t * sp, SW + 700f) - 350f
            c.fs(c.lin(0f, cy - 40f, 0f, cy + 40f, 0f to rgba(70, 20, 70, .85f), .7f to rgba(200, 70, 90, .85f), 1f to rgba(255, 170, 90, .9f)))
            c.beginPath(); c.path.blob(x, cy, w * 0.5f, 26f); c.path.blob(x - w * 0.18f, cy - 16f, w * 0.22f, 22f); c.path.blob(x + w * 0.2f, cy - 10f, w * 0.26f, 20f); c.fill()
        }
        // the sun, half set, with heat bands
        c.fs(c.rad(560f, 1440f, 0f, 620f, 0f to rgba(255, 240, 180, .95f), 1f to rgba(255, 170, 80, 0f))); c.fillRect(0f, 800f, SW, 660f)
        c.fs(hex(0xfff3c0)); c.beginPath(); c.arc(560f, 1452f, 170f, PIF, 0f); c.fill()
        c.fs(rgba(255, 150, 70, .75f)); for (kk in 0 until 4) c.fillRect(380f, 1340f + kk * 26f, 360f, 5f + kk * 2f)
        // a far island and frigate birds
        c.fs(hex(0x3a1838)); c.beginPath(); c.moveTo(640f, 1460f); c.quadTo(820f, 1380f, 1100f, 1420f); c.lineTo(1100f, 1460f); c.fill()
        c.ss(blk); c.lw = 5f; c.cap = Paint.Cap.BUTT
        for (i in 0 until 4) {
            val x = fmod(t * 22f + i * 90f, SW + 300f) - 150f
            val y = 620f + i * 34f + sin(t + i) * 12f
            val f = sin(t * 3f + i) * 6f
            c.beginPath(); c.moveTo(x - 34f, y + 4f - f); c.lineTo(x - 14f, y - 6f); c.lineTo(x, y); c.lineTo(x + 14f, y - 6f); c.lineTo(x + 34f, y + 4f - f); c.stroke()
        }
        // a small sailboat on the horizon
        val bx = 860f - fmod(t * 4f, 900f)
        c.fs(blk); c.beginPath(); c.moveTo(bx - 40f, 1452f); c.lineTo(bx + 40f, 1452f); c.lineTo(bx + 30f, 1464f); c.lineTo(bx - 30f, 1464f); c.fill()
        c.beginPath(); c.moveTo(bx, 1452f); c.lineTo(bx, 1370f); c.lineTo(bx + 30f, 1446f); c.fill()
        palm(c, 140f, 1470f, 900f, 150f, t, 0f); palm(c, 320f, 1470f, 620f, -70f, t, 2f, 0.85f); palm(c, 980f, 1470f, 760f, -160f, t, 4f, 0.95f)
        // the heron in the shallows
        c.fs(blk); c.ss(blk); c.beginPath(); c.ellipse(700f, 1360f, 64f, 28f, -0.3f, 0f, 7f); c.fill()
        c.beginPath(); c.moveTo(650f, 1370f); c.lineTo(600f, 1400f); c.lineTo(660f, 1380f); c.fill()
        c.lw = 10f; c.beginPath(); c.moveTo(742f, 1340f); c.quadTo(790f, 1260f, 756f, 1206f); c.stroke(); c.beginPath(); c.ellipse(764f, 1196f, 17f, 11f, 0f, 0f, 7f); c.fill()
        c.lw = 5f; c.line(778f, 1196f, 836f, 1206f); c.lw = 2f; c.line(756f, 1192f, 720f, 1186f)
        c.lw = 4f; c.line(692f, 1382f, 696f, 1466f); c.line(712f, 1380f, 710f, 1466f)
        c.fs(blk); c.fillRect(0f, 1456f, SW, 10f)
    }

    override fun draw(k: Sk, t: Float) {
        // the horizon sits lower than in the sketch, so the sun and the heron are clear of the quote card
        k.fs(hex(0x1d0f3e)); k.fillRect(0f, 0f, SW, DROP)
        k.save(); k.translate(0f, DROP)
        k.saved { k.beginPath(); k.rect(0f, 0f, SW, 1470f); k.clip(); sky(k, t) }
        // water: the sky flipped and compressed, sliced into strips that ripple, darkening with depth
        k.fs(hex(0x160a18)); k.fillRect(0f, 1466f, SW, SH - 1466f)
        val off = reflection.get(t) {
            val l = Sk.layer(SW, 1470f, min(1f, px) * 0.5f) { q -> sky(q, t) }
            l
        }
        k.save()
        var y = 0f
        while (y < SH - 1466f - DROP) {
            val sy = 1460f - y * 0.8f
            val dx = sin(y * 0.07f + t * 2.2f) * (2f + y * 0.025f) + sin(y * 0.018f - t) * 5f
            k.alpha = max(0.12f, 0.8f - y / 1100f)
            k.drawPart(off, 0f, sy - 6f, SW, 6f, dx, 1466f + y, SW, 6f)
            y += 6f
        }
        k.restore()
        // the sun's path of glitter on the water
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 70) {
                val gy = 1480f + (i * 37) % 820
                val spread = 50f + (gy - 1480f) * 0.45f
                val x = 560f + sin(i * 7.13f) * spread
                if (sin(t * 3.4f + i * 1.7f) > 0.2f) { k.fs(rgba(255, 230, 170, 0.8f - (gy - 1480f) / 1400f)); k.fillRect(x - 18f, gy, 36f, 3f) }
            }
        }
        // gentle swell lines
        k.ss(rgba(10, 4, 10, .35f)); k.lw = 3f
        for (i in 0 until 10) {
            val sy = 1520f + i * 80f + i * i * 4f
            k.beginPath()
            var x = 0f
            while (x <= SW) { val yy = sy + sin(x * 0.01f + t * 0.8f + i) * 6f; if (x > 0f) k.lineTo(x, yy) else k.moveTo(x, yy); x += 30f }
            k.stroke()
        }
        k.restore()
    }

    private data class Cloud(val x: Float, val y: Float, val w: Float, val sp: Float)

    private companion object {
        val CLOUDS = listOf(Cloud(300f, 520f, 520f, 6f), Cloud(820f, 700f, 460f, 4f), Cloud(520f, 920f, 640f, 8f), Cloud(150f, 1080f, 360f, 5f))
    }
}
