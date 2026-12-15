package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/**
 * "Night train": the window of a sleeper compartment. Hills, a lake holding the moon, villages and telegraph wires
 * slide past under the Milky Way; the tea trembles at each rail joint and station lamps sweep through every 15 s.
 * The table and the seats below it are the only things under the tab bar.
 */
internal class NightTrainScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = nightTrainWake(k, u)

    override val still = 3f

    private val x0 = 34f
    private val x1 = 266f
    private val y0 = 150f
    private val y1 = 438f
    private val stars = Array(70) { i -> floatArrayOf(x0 + hashD(i * 3.1f) * (x1 - x0), y0 + hashD(i * 7.7f) * 200f, .3f + hashD(i * 1.9f) * .8f, hashD(i * 5.3f) * TAU) }
    private val window = SPath()
    private val curtain = SPath()

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun hill(x: Float) = 352f + 16f * sinf(x * .011f) + 9f * sinf(x * .029f + 1.3f) + 4f * sinf(x * .07f)
    private fun mid(x: Float) = 404f + 6f * sinf(x * .045f) + 4f * sinf(x * .13f + 2f)
    private fun lake(x: Float) = sinf(x * .0045f + 1f) > .55f

    private fun wall(): Layer = cached("wall", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 650f, 0f to hex(0x2a170f), .6f to hex(0x22120c), 1f to hex(0x120906))); c.fillRect(0f, 0f, MW, MH)
        c.ss(rgba(255, 200, 150, .035f)); c.lw = 1f
        for (i in 0 until 90) { val x = hashI(i) * 300f; c.beginPath(); c.moveTo(x, 0f); c.bezTo(x + 4f, 200f, x - 4f, 400f, x + 2f, 650f); c.stroke() }
        for (x in floatArrayOf(40f, 160f)) {
            c.ss(rgba(0, 0, 0, .45f)); c.lw = 2f; c.strokeRect(x, 26f, 100f, 92f)
            c.ss(rgba(255, 190, 130, .07f)); c.lw = 1f; c.strokeRect(x + 2f, 28f, 96f, 88f)
        }
        c.ss(rgba(214, 170, 98, .55f)); c.lw = 1.2f; c.line(0f, 132f, 300f, 132f)
        // the valance over the window
        c.fs(hex(0x3a0b13)); c.beginPath(); c.moveTo(10f, 128f)
        for (i in 0..8) { val x = 10f + i * 35f; c.quadTo(x - 17f, 160f, x, 146f) }
        c.lineTo(290f, 128f); c.fill()
        c.ss(rgba(214, 170, 98, .5f)); c.lw = 1f; c.line(10f, 131f, 290f, 131f)
        // the table, and under it the seats and floor (ground only)
        c.fs(vlin(c, 440f, 470f, 0f to hex(0x8f816c), 1f to hex(0xb3a58c)))
        c.beginPath(); c.moveTo(44f, 442f); c.lineTo(256f, 442f); c.lineTo(266f, 468f); c.lineTo(34f, 468f); c.fill()
        c.fs(hex(0x4b3324)); c.fillRect(34f, 468f, 232f, 10f)
        c.fs(rgba(214, 170, 98, .6f)); c.fillRect(34f, 468f, 232f, 1.2f)
        c.fs(vlin(c, 478f, 650f, 0f to hex(0x140a06), 1f to hex(0x0a0503))); c.fillRect(0f, 478f, 300f, 172f)
        c.fs(hex(0x2a0a10))
        c.beginPath(); c.moveTo(0f, 520f); c.quadTo(60f, 512f, 70f, 540f); c.lineTo(70f, 650f); c.lineTo(0f, 650f); c.fill()
        c.beginPath(); c.moveTo(300f, 520f); c.quadTo(240f, 512f, 230f, 540f); c.lineTo(230f, 650f); c.lineTo(300f, 650f); c.fill()
        c.ss(rgba(214, 170, 98, .08f)); c.lw = 1f
        for (i in 0 until 6) c.line(70f, 560f + i * 16f, 230f, 560f + i * 16f)
        // a closed book with a ribbon
        c.fs(hex(0xe3d6b8)); c.beginPath(); c.moveTo(62f, 452f); c.lineTo(124f, 450f); c.lineTo(128f, 462f); c.lineTo(60f, 464f); c.fill()
        c.fs(hex(0x23402f)); c.beginPath(); c.moveTo(62f, 449f); c.lineTo(124f, 447f); c.lineTo(128f, 459f); c.lineTo(60f, 461f); c.fill()
        c.fs(rgba(214, 170, 98, .75f)); c.fillRect(92f, 448f, 1.4f, 12f); c.fs(hex(0x7a1a22)); c.fillRect(110f, 459f, 3f, 9f)
    }

    private fun paint(k: Sk, t: Float) {
        val jolt = exp(-fmod(t, 1.15f) * 9f) * .9f
        val sway = sinf(t * 1.7f) * .5f + jolt * .6f
        k.draw(wall(), 0f, 0f, MW, MH)

        // ---- outside, through the window
        k.saved {
            window.reset(); window.roundRect(x0, y0, x1 - x0, y1 - y0, 16f); k.clip(window)
            k.translate(0f, sway * .5f)
            k.fs(vlin(k, y0, y1, 0f to hex(0x070d22), .55f to hex(0x13204a), 1f to hex(0x283a66))); k.fillRect(x0, y0 - 4f, x1 - x0, y1 - y0 + 8f)
            // the Milky Way
            k.saved {
                k.translate(150f, 250f); k.rotate(-.5f)
                k.fs(k.lin(0f, -40f, 0f, 40f, 0f to rgba(150, 170, 230, 0f), .5f to rgba(150, 170, 230, .10f), 1f to rgba(150, 170, 230, 0f)))
                k.fillRect(-200f, -40f, 400f, 80f)
            }
            val cr = cosf(-.5f); val sr = sinf(-.5f)
            for (i in 0 until 120) {
                val u = hashD(i * 9.3f) * 2f - 1f; val v = (hashD(i * 4.1f) - .5f) * 50f
                k.fs(rgba(220, 228, 255, .15f + .2f * hashI(i))); k.fillRect(150f + u * 180f * cr - v * sr, 250f + u * 180f * sr + v * cr, .5f, .5f)
            }
            for (s in stars) { val tw = sinf(t * .6f + s[3]); k.fs(rgba(235, 240, 255, .35f + .35f * tw * tw)); k.fillRect(s[0], s[1], s[2], s[2]) }
            glowAt(k, 208f, 214f, 70f, 0xbecdff, .22f); glowAt(k, 208f, 214f, 26f, 0xfffae6, .5f)
            k.fs(hex(0xf4eed8)); k.dot(208f, 214f, 12f)
            k.fs(rgba(180, 170, 150, .35f)); k.dot(204f, 211f, 3f); k.dot(212f, 219f, 2.2f)
            // far hills
            var off = fmod(t * 5f, 100000f)
            k.fs(hex(0x16224a)); k.beginPath(); k.moveTo(x0, y1 + 5f)
            run { var x = x0 - 4f; while (x <= x1 + 4f) { k.lineTo(x, hill(x + off)); x += 3f } }
            k.lineTo(x1 + 4f, y1 + 5f); k.fill()
            // mid hills, a lake holding the moon, villages
            off = fmod(t * 22f, 100000f)
            k.fs(hex(0x0c1430)); k.beginPath(); k.moveTo(x0, y1 + 5f)
            run { var x = x0 - 4f; while (x <= x1 + 4f) { k.lineTo(x, mid(x + off)); x += 3f } }
            k.lineTo(x1 + 4f, y1 + 5f); k.fill()
            run {
                var x = x0
                val ft2 = floor(t * 2f); val ft4 = floor(t * 4f)
                while (x <= x1) {
                    val xx = x + off
                    if (lake(xx)) {
                        val m = mid(xx)
                        k.fs(hex(0x1c2c5a)); k.fillRect(x, m + 6f, 2f, 26f)
                        if (hashD(floor(xx / 6f) + ft2) > .7f) { k.fs(rgba(160, 180, 230, .25f)); k.fillRect(x, m + 8f + hashD(xx) * 12f, 2f, .6f) }
                        if (abs(x - 208f) < 7f) for (q in 0 until 6) if (hashD(q + ft4 * 3.3f + x) > .45f) { k.fs(rgba(245, 240, 215, .6f)); k.fillRect(x, m + 8f + q * 3.5f, 2f, 1f) }
                    }
                    x += 2f
                }
            }
            val s0 = floor((x0 + off) / 26f).toInt() - 1
            val s1 = floor((x1 + off) / 26f).toInt() + 1
            for (s in s0..s1) {
                if (hashD(s * 3.1f) < .62f || lake(s * 26f)) continue
                val x = s * 26f - off + hashI(s) * 8f
                val w = 9f + hashD(s * 2.3f) * 8f; val h = 7f + hashD(s * 4.7f) * 7f; val by = mid(x + off) + 2f
                k.fs(hex(0x0a1128)); k.fillRect(x, by - h, w, h)
                k.beginPath(); k.moveTo(x - 1.5f, by - h); k.lineTo(x + w / 2f, by - h - 5f); k.lineTo(x + w + 1.5f, by - h); k.fill()
                if (hashD(s * 9.1f) > .9f) {
                    k.fillRect(x + w / 2f - 1.5f, by - h - 16f, 3f, 12f)
                    k.beginPath(); k.moveTo(x + w / 2f - 2.5f, by - h - 15f); k.lineTo(x + w / 2f, by - h - 24f); k.lineTo(x + w / 2f + 2.5f, by - h - 15f); k.fill()
                }
                for (q in 0 until 3) if (hashD(s * 13f + q) > .35f) {
                    val wx = x + 2f + q * (w - 4f) / 3f; val wy = by - h + 2.5f + (q % 2) * 2f
                    glowAt(k, wx + 1f, wy + 1f, 6f, 0xffbe64, .35f); k.fs(hex(0xffd590)); k.fillRect(wx, wy, 1.8f, 2f)
                }
            }
            // the near embankment, lit by our own carriage windows
            off = fmod(t * 75f, 100000f)
            k.fs(hex(0x050916)); k.beginPath(); k.moveTo(x0, y1 + 5f)
            run {
                var x = x0 - 4f
                while (x <= x1 + 4f) {
                    val xx = x + off; val b = sinf(xx * .4f)
                    k.lineTo(x, 426f + 3f * sinf(xx * .09f) + 3f * max(0f, sinf(xx * .031f)) * b * b); x += 3f
                }
            }
            k.lineTo(x1 + 4f, y1 + 5f); k.fill()
            for (q in -1 until 8) {
                val x = x0 + fmod(fmod(q * 46f - off, 46f) + 46f, 46f) + q * 46f - 46f
                k.fs(rgba(255, 190, 110, .13f)); k.beginPath(); k.moveTo(x, 430f); k.lineTo(x + 26f, 430f); k.lineTo(x + 32f, 440f); k.lineTo(x + 4f, 440f); k.fill()
            }
            // a station: platform lamps sweep past every 15 s
            val sp = fmod(t, 15f)
            lampCount = 0
            if (sp < 4.5f) for (q in 0 until 4) {
                val x = x1 + 40f + q * 95f - (sp * 160f - 60f)
                if (x < x0 - 60f || x > x1 + 60f) continue
                lamps[lampCount++] = x
                glowAt(k, x, 330f, 60f, 0xffc878, .32f); k.fs(hex(0x04060c)); k.fillRect(x - 1.5f, 330f, 3f, 110f)
                k.fs(hex(0xfff1cf)); k.dot(x, 328f, 3.2f)
            }
            // telegraph poles and their sagging wires
            off = fmod(t * 135f, 230f * 400f)
            val ps = 230f
            k.ss(rgba(8, 10, 20, .9f)); k.lw = .8f
            for (wy in floatArrayOf(258f, 266f)) {
                k.beginPath()
                var x = x0 - 2f; var first = true
                while (x <= x1 + 2f) {
                    val xx = x + off; val u = xx / ps - floor(xx / ps); val y = wy + 26f * 4f * u * (1f - u)
                    if (first) { k.moveTo(x, y); first = false } else k.lineTo(x, y)
                    x += 2f
                }
                k.stroke()
            }
            for (q in floor((x0 + off) / ps).toInt()..floor((x1 + off) / ps).toInt() + 1) {
                val x = q * ps - off
                k.fs(hex(0x03050c)); k.fillRect(x - 2.2f, 250f, 4.4f, 200f); k.fillRect(x - 15f, 256f, 30f, 3f); k.fillRect(x - 11f, 264f, 22f, 2.5f)
            }
            // the glass: a faint reflection of the warm compartment and a sheen
            glowAt(k, 190f, 400f, 90f, 0xffaa5a, .07f)
            k.fs(k.lin(x0, y0, x1, y1, 0f to rgba(255, 255, 255, 0f), .42f to rgba(255, 255, 255, 0f), .47f to rgba(255, 255, 255, .05f), .55f to rgba(255, 255, 255, 0f), 1f to rgba(255, 255, 255, 0f)))
            k.fillRect(x0, y0, x1 - x0, y1 - y0)
        }
        // the window frame
        window.reset(); window.roundRect(x0, y0, x1 - x0, y1 - y0, 16f); k.lw = 6f; k.ss(hex(0x140a06)); k.stroke(window)
        window.reset(); window.roundRect(x0 - 4f, y0 - 4f, x1 - x0 + 8f, y1 - y0 + 8f, 19f); k.lw = 1.4f; k.ss(rgba(214, 170, 98, .7f)); k.stroke(window)
        // curtains, breathing a little with the draught
        for (side in 0..1) k.saved {
            if (side == 1) { k.translate(300f, 0f); k.scale(-1f, 1f) }
            val sw = sinf(t * .9f) * 1.2f
            curtain.reset(); curtain.moveTo(14f, 136f); curtain.lineTo(64f, 136f)
            curtain.quadTo(52f + sw, 250f, 40f, 330f); curtain.quadTo(52f, 400f, 62f + sw, 452f); curtain.lineTo(14f, 452f); curtain.close()
            val stops = Array(7) { i -> i / 6f to (if (i % 2 == 1) hex(0x5c1420) else hex(0x2c070d)) }
            k.fs(k.lin(14f, 0f, 64f, 0f, *stops)); k.fill(curtain)
            k.fs(rgba(214, 170, 98, .8f)); k.fillRect(30f, 326f, 16f, 4f)
            k.beginPath(); k.moveTo(44f, 330f); k.lineTo(41f, 346f + sw); k.lineTo(48f, 346f + sw); k.fill(); k.fillRect(42.5f, 329f, 4f, 3f)
        }
        // the brass table lamp with a fringed shade
        glowAt(k, 150f, 410f, 70f, 0xffb464, .22f)
        k.fs(hex(0x9a7a40)); k.oval(150f, 458f, 9f, 2.4f); k.fillRect(149f, 420f, 2f, 38f)
        k.fs(vlin(k, 400f, 422f, 0f to hex(0xf0c27a), 1f to hex(0xc0703a)))
        k.beginPath(); k.moveTo(141f, 402f); k.lineTo(159f, 402f); k.lineTo(166f, 421f); k.lineTo(134f, 421f); k.fill()
        k.ss(rgba(255, 220, 160, .6f)); k.lw = .5f
        for (i in 0 until 12) k.line(135f + i * 2.7f, 421f, 135f + i * 2.7f + sinf(t * 2f + i) * jolt, 424f)
        // the tea glass in its silver holder
        val gx = 192f + jolt * .4f
        val ripple = sinf(t * 23f) * jolt * 1.2f + sinf(t * 5f) * .3f
        glowAt(k, gx, 440f, 46f, 0xffa046, .16f)
        k.fs(rgba(190, 110, 40, .82f))
        k.beginPath(); k.moveTo(gx - 12f, 432f + ripple * .5f); k.lineTo(gx + 12f, 432f - ripple * .5f); k.lineTo(gx + 11f, 450f); k.lineTo(gx - 11f, 450f); k.fill()
        k.fs(rgba(255, 200, 120, .5f)); k.beginPath(); k.ellipse(gx, 432f, 12f, 2.4f + abs(ripple) * .4f, ripple * .04f, 0f, TAU); k.fill()
        k.fs(rgba(245, 210, 60, .85f)); k.oval(gx - 3f, 433f, 4.5f, 1.4f)
        k.ss(rgba(230, 240, 255, .55f)); k.lw = .8f
        k.line(gx - 13f, 422f, gx - 11f, 450f); k.line(gx + 13f, 422f, gx + 11f, 450f)
        k.beginPath(); k.ellipse(gx, 422f, 13f, 2.6f, 0f, 0f, TAU); k.stroke()
        val sa = .2f + jolt * .1f * sinf(t * 40f)
        k.ss(hex(0xd9dde4)); k.lw = 1.6f; k.line(gx + 3f, 446f, gx + 3f + sinf(sa) * 40f, 446f - cosf(sa) * 40f)
        k.fs(vlin(k, 446f, 468f, 0f to hex(0xd8dbe2), .5f to hex(0x8e939d), 1f to hex(0xc4c8d0)))
        k.beginPath(); k.moveTo(gx - 13f, 446f); k.lineTo(gx + 13f, 446f); k.lineTo(gx + 12f, 466f); k.lineTo(gx - 12f, 466f); k.fill()
        k.ss(rgba(60, 64, 72, .6f)); k.lw = .6f
        for (i in 0 until 4) { k.beginPath(); k.arc(gx - 8f + i * 5.4f, 456f, 2f, 0f, TAU); k.stroke() }
        k.ss(hex(0xb8bcc6)); k.lw = 2f; k.beginPath(); k.moveTo(gx + 13f, 449f); k.quadTo(gx + 24f, 451f, gx + 22f, 458f); k.quadTo(gx + 20f, 464f, gx + 12f, 463f); k.stroke()
        for (i in 0 until 2) {
            k.ss(rgba(255, 240, 220, .08f)); k.lw = 3f; k.beginPath()
            for (q in 0..10) { val y = 420f - q * 5f; val x = gx - 3f + i * 6f + sinf(t * 1.4f + q * .5f + i * 2f) * (q * .5f); if (q == 0) k.moveTo(x, y) else k.lineTo(x, y) }
            k.stroke()
        }
        // warm lamplight, and the station's light washing through
        k.op = Op.LIGHTER
        glowAt(k, 0f, 440f, 230f, 0xff9646, .10f); glowAt(k, 150f, 430f, 120f, 0xffaa5a, .10f)
        for (i in 0 until lampCount) glowAt(k, lamps[i], 420f, 150f, 0xffbe6e, .14f)
        k.op = Op.OVER
        mockVignette(k, .55f)
    }

    private val lamps = FloatArray(4)
    private var lampCount = 0
}
