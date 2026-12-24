package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.max

/**
 * How Evey was painted, from family photos: every part of her and her room in code, down to the hairs. The app ships
 * the finished pictures (res/drawable-nodpi/evey_*.webp) and [EveyScene] only moves them, because painting them takes
 * seconds. To change how she looks, change this and run EveyPainterTest with EVEY_OUT set to a folder for the new ones.
 */
internal class EveyPainter : SketchScene() {
    /** Every picture painted, by name, with where it goes: x, y, width, height. */
    val made = linkedMapOf<String, Pair<Layer, FloatArray>>()

    private val wx = 270f
    private val wy = 300f
    private val ww = 540f
    private val wh = 640f
    // everything near the floor sits this much higher than first drawn, so the app's bottom bar doesn't cover her
    private val LIFT = 210f
    private val floor = 1720f - LIFT

    /** Her ribbon: reindeer and trees cut from red plaid, on white, hanging down the wall. */
    private fun ribbon(k: Sk) {
        k.blurred(8f) { k.fs(rgba(0, 0, 0, .4f)); k.fillRect(18f, 0f, 86f, floor) }
        k.fs(k.lin(12f, 0f, 98f, 0f, 0f to hex(0xcfc7b8), .5f to hex(0xece6da), 1f to hex(0xd6cebf))); k.fillRect(12f, 0f, 86f, floor)
        k.ss(rgba(150, 30, 34, .8f)); k.lw = 2.5f; k.line(17f, 0f, 17f, floor); k.line(93f, 0f, 93f, floor)
        for (i in 0 until 13) {
            val y = 40f + i * 118f
            val deer = i % 2 == 0
            val shape = path {
                if (deer) {
                    blob(50f, y + 46f, 22f, 11f)
                    moveTo(60f, y + 44f); lineTo(66f, y + 18f); lineTo(76f, y + 18f); lineTo(72f, y + 50f); close()
                    blob(74f, y + 18f, 9f, 6f, .25f)
                    for (lx in floatArrayOf(31f, 38f, 60f, 67f)) rect(lx, y + 48f, 4f, 32f)
                } else for (q in 0 until 3) { moveTo(55f, y - 2f + q * 20f); lineTo(55f + 15f + q * 6f, y + 28f + q * 22f); lineTo(55f - 15f - q * 6f, y + 28f + q * 22f); close() }
            }
            val col = if (i % 3 == 2) hex(0x2a2624) else hex(0xa8262b)
            k.fs(col); k.fill(shape)
            k.saved {
                k.clip(shape)
                k.fs(rgba(20, 6, 6, .38f)); var q = 14f; while (q < 100f) { k.fillRect(q, y - 20f, 6f, 120f); q += 14f }
                var r = y - 20f; while (r < y + 100f) { k.fillRect(10f, r, 90f, 6f); r += 14f }
                k.fs(rgba(255, 240, 230, .30f)); q = 23f; while (q < 100f) { k.fillRect(q, y - 20f, 1.4f, 120f); q += 14f }
            }
            if (deer) {
                k.ss(col); k.lw = 2.6f; k.cap = Paint.Cap.ROUND; k.beginPath()
                k.moveTo(70f, y + 14f); k.quadTo(62f, y + 4f, 64f, y - 8f); k.moveTo(64f, y + 4f); k.lineTo(56f, y - 1f); k.moveTo(75f, y + 13f); k.quadTo(84f, y + 4f, 82f, y - 8f); k.moveTo(82f, y + 4f); k.lineTo(89f, y - 1f); k.stroke(); k.cap = Paint.Cap.BUTT
            } else { k.fs(hex(0x5a3a22)); k.fillRect(52f, y + 72f, 6f, 9f) }
        }
    }

    private fun back(k: Sk) {
        val r = Rnd(7)
        // a warm wood-plank wall
        var y = 0f
        while (y < floor) {
            val v = r.f()
            k.fs(rgbf(116f + v * 20f, 74f + v * 14f, 47f + v * 9f)); k.fillRect(0f, y, SW, 86f)
            k.fs(k.lin(0f, y, 0f, y + 86f, 0f to rgba(255, 214, 160, .10f), .2f to rgba(255, 214, 160, .02f), 1f to rgba(30, 14, 4, .16f))); k.fillRect(0f, y, SW, 86f)
            k.fs(rgba(60, 30, 10, .35f)); k.fillRect(0f, y + 83f, SW, 3f)
            for (i in 0 until 8) {
                k.ss(rgba(62, 34, 16, .14f + r.f() * .16f)); k.lw = 1.6f
                val yy = y + 10f + r.f() * 66f
                k.beginPath(); k.moveTo(0f, yy)
                var x = 0f
                while (x <= SW) { k.lineTo(x, yy + sinf(x * .01f + i) * 6f); x += 60f }
                k.stroke()
            }
            if (r.f() < .34f) {
                val nx = r.f() * SW; k.blurred(3f) { k.fs(rgba(56, 28, 12, .55f)); ell(k, nx, y + 43f, 15f, 8f) }
                k.ss(rgba(56, 28, 12, .28f)); k.lw = 1.6f; for (q in 1..3) { k.beginPath(); k.ellipse(nx, y + 43f, 15f + q * 9f, 8f + q * 5f, 0f, 0f, 7f); k.stroke() }
            }
            y += 86f
        }
        // the window, a dusky evening outside
        k.blurred(18f) { k.fs(rgba(0, 0, 0, .45f)); k.fillRect(wx - 34f, wy - 20f, ww + 72f, wh + 70f) }
        k.fs(k.lin(wx - 30f, 0f, wx + ww + 30f, 0f, 0f to hex(0x4a2f1c), 1f to hex(0x6d472b))); k.fillRect(wx - 30f, wy - 30f, ww + 60f, wh + 70f)
        k.fs(k.lin(0f, wy, 0f, wy + wh, 0f to hex(0x161d3c), .55f to hex(0x4d4168), .82f to hex(0xa9707a), 1f to hex(0xdba07c))); k.fillRect(wx, wy, ww, wh)
        glow(k, wx + ww * .78f, wy + wh * .30f, 150f, rgb(253, 243, 216), 0.28f); k.fs(hex(0xfdf3d8)); crescent(k, wx + ww * .78f, wy + wh * .30f, 34f)
        k.saved {
            k.beginPath(); k.rect(wx, wy, ww, wh); k.clip()
            // far hills, then a soft line of trees
            for ((n, c) in listOf(hex(0x6a4c6c), hex(0x3d3050), hex(0x221c30)).withIndex()) {
                k.fs(c); k.beginPath(); k.moveTo(wx, wy + wh); var x = 0f
                while (x <= ww) { k.lineTo(wx + x, wy + wh - 150f + n * 42f - 26f * sinf(x * .009f + n * 2.1f) - 9f * sinf(x * .027f + n)); x += 12f }
                k.lineTo(wx + ww, wy + wh); k.fill()
            }
            val tr = Rnd(23); k.fs(hex(0x1b1626))
            for (i in 0 until 26) { val x = wx + ww * i / 25f; val h = 34f + tr.f() * 46f; for (q in 0 until 4) ell(k, x + (tr.f() - .5f) * 26f, wy + wh - h * (.35f + q * .22f), 22f - q * 3f, 18f - q * 2f) }
            // the room's warmth on the glass, and the shade of the frame
            k.fs(k.lin(wx, wy + wh, wx + ww, wy, 0f to rgba(255, 196, 120, .16f), .5f to rgba(255, 196, 120, 0f))); k.fillRect(wx, wy, ww, wh)
            k.blurred(9f) { k.ss(rgba(10, 8, 20, .6f)); k.lw = 22f; k.strokeRect(wx, wy, ww, wh) }
        }
        k.fs(hex(0x5a3a22)); k.fillRect(wx + ww / 2f - 8f, wy, 16f, wh); k.fillRect(wx, wy + wh * .45f - 8f, ww, 16f)
        k.fs(rgba(255, 205, 150, .22f)); k.fillRect(wx + ww / 2f + 5f, wy, 3f, wh); k.fillRect(wx, wy + wh * .45f - 8f, ww, 2.5f)
        k.fs(k.lin(0f, wy + wh + 26f, 0f, wy + wh + 60f, 0f to hex(0x8a5e3a), 1f to hex(0x4f331e))); k.fillRect(wx - 50f, wy + wh + 28f, ww + 100f, 30f)
        k.blurred(10f) { k.fs(rgba(20, 8, 2, .4f)); k.fillRect(wx - 46f, wy + wh + 60f, ww + 92f, 16f) }
        // a plant on the sill
        val px = wx + 85f; val py = wy + wh - 30f
        val lr = Rnd(4)
        for (i in 0 until 13) k.saved {
            k.translate(px, py); k.rotate(-1.25f + (i * 5 % 13) * .208f); val h = 96f + lr.f() * 44f; val w = 13f + lr.f() * 5f
            k.fs(k.lin(-w, 0f, w, 0f, 0f to lit(hex(0x35613a), .8f + lr.f() * .3f), .5f to hex(0x5b8a50), 1f to hex(0x2c5231)))
            k.beginPath(); k.moveTo(0f, 0f); k.bezTo(-w * 1.5f, -h * .4f, -w, -h * .8f, 0f, -h); k.bezTo(w, -h * .8f, w * 1.5f, -h * .4f, 0f, 0f); k.fill()
            k.ss(rgba(190, 220, 160, .35f)); k.lw = 1.8f; k.line(0f, -8f, 0f, -h * .88f)
        }
        k.fs(k.lin(wx + 40f, 0f, wx + 130f, 0f, 0f to hex(0x8a452c), .65f to hex(0xc27450), 1f to hex(0x9a5236)))
        k.beginPath(); k.moveTo(wx + 40f, py); k.lineTo(wx + 52f, wy + wh + 28f); k.lineTo(wx + 118f, wy + wh + 28f); k.lineTo(wx + 130f, py); k.fill()
        k.beginPath(); k.path.roundRect(wx + 34f, py - 8f, 102f, 18f, 4f); k.fill(); k.fs(rgba(40, 14, 6, .3f)); k.fillRect(wx + 41f, py + 10f, 88f, 5f)
        ribbon(k)
        // lamplight from the right
        glow(k, 1040f, 1330f, 1000f, rgb(255, 190, 112), .46f)
        // the slate floor
        k.fs(k.lin(0f, floor, 0f, SH, 0f to hex(0x43474b), 1f to hex(0x24282c))); k.fillRect(0f, floor, SW, SH - floor)
        glow(k, 900f, floor + 190f, 620f, rgb(255, 190, 120), .22f)
        k.ss(rgba(20, 22, 25, .6f)); k.lw = 3f
        for (yy in floatArrayOf(floor, floor + 110f, floor + 270f, floor + 480f, floor + 740f)) k.line(0f, yy, SW, yy)
        for (i in -6 until 8) k.line(540f + i * 150f, floor, 540f + i * 330f, SH)
        k.fs(rgba(30, 20, 10, .5f)); k.fillRect(0f, floor - 5f, SW, 10f)
        plush(k)
        // the round bed's back half; the front half is laid over her, so she lies in it
        k.saved { big(k); bed(k) }
    }

    /** Her orange plush dog, propped against the wall behind the bed, one long brown ear down. */
    private fun plush(k: Sk) = k.saved {
        k.translate(946f, 1440f)
        k.blurred(16f) { k.fs(rgba(0, 0, 0, .5f)); ell(k, 8f, 112f, 104f, 30f) }
        fun fluff(p: SPath, base: Int, seed: Int, n: Int, cx: Float, cy: Float, r0: Float) {
            k.fs(base); k.fill(p); val r = Rnd(seed); k.cap = Paint.Cap.ROUND
            val b = android.graphics.Region().apply { setPath(p.p, android.graphics.Region(-200, -200, 200, 240)) }
            repeat(n) {
                val x = -130f + r.f() * 260f; val y = -110f + r.f() * 270f
                if (b.contains(x.toInt(), y.toInt())) {
                    val m = 1.22f - .60f * clampf(hypot(x - cx - r0 * .3f, y - cy + r0 * .4f) / (r0 * 1.5f), 0f, 1f)
                    k.ss(lit(base, m * (.86f + .28f * r.f()), 170)); k.lw = 1.8f + r.f() * 1.8f
                    val q = r.f() * 6.28f; k.beginPath(); k.arc(x, y, 3f + r.f() * 3f, q, q + 2.2f); k.stroke()
                }
            }
            k.cap = Paint.Cap.BUTT
        }
        val orange = hex(0xb9602c); val brown = hex(0x43261f)
        fluff(path { blob(6f, 78f, 82f, 66f) }, lit(orange, .86f), 3, 9000, 6f, 78f, 72f)
        fluff(path { blob(-58f, 104f, 26f, 40f, .3f) }, lit(orange, .92f), 4, 5000, -58f, 104f, 34f)
        fluff(path { blob(66f, 104f, 26f, 40f, -.3f) }, lit(orange, .92f), 5, 5000, 66f, 104f, 34f)
        k.blurred(9f) { k.fs(rgba(40, 12, 4, .5f)); ell(k, 0f, 44f, 58f, 20f) }
        fluff(path { blob(48f, -18f, 24f, 48f, -.35f) }, brown, 6, 6000, 48f, -20f, 40f)
        fluff(path { blob(0f, -14f, 62f, 56f) }, orange, 7, 9000, 0f, -14f, 58f)
        fluff(path { blob(-8f, 16f, 36f, 27f) }, lit(orange, 1.12f), 8, 6000, -8f, 14f, 30f)
        k.blurred(5f) { k.fs(rgba(40, 12, 4, .45f)); ell(k, -46f, 8f, 22f, 52f, .22f) }
        fluff(path { blob(-52f, 2f, 21f, 54f, .22f) }, brown, 9, 7000, -52f, -6f, 40f)
        k.fs(hex(0x1c0f0b)); ell(k, -10f, 6f, 13f, 9f); k.dot(-22f, -20f, 5.5f); k.dot(14f, -21f, 5.5f)
        k.fs(rgba(255, 240, 225, .75f)); k.dot(-20.5f, -22f, 1.7f); k.dot(15.5f, -23f, 1.7f); k.blurred(1.5f) { k.fs(rgba(255, 240, 225, .4f)); ell(k, -8f, 2f, 6f, 2f) }
    }

    /** Her ball: the coloured segments, which turn as it rolls, and the light on it, which doesn't. */
    private fun ballL() {
        part("ball", -46f, -46f, 92f, 92f) { k ->
            val cols = intArrayOf(hex(0xe23a3a), hex(0xf2d23a), hex(0x2f7fd8), hex(0x3aa15a), hex(0xf28c2e))
            for (i in 0 until 5) { k.fs(cols[i]); k.beginPath(); k.moveTo(0f, 0f); k.arc(0f, 0f, 42f, i * 1.256f, (i + 1) * 1.256f); k.closePath(); k.fill() }
        }
        part("ballLight", -60f, -46f, 120f, 106f) { k ->
            k.blurred(6f) { k.fs(rgba(0, 0, 0, .5f)); k.saved { k.clip(path { rect(-60f, 34f, 120f, 30f) }); ell(k, -4f, 38f, 44f, 11f) } }
            k.fs(k.rad(12f, -14f, 4f, 58f, 0f to rgba(255, 240, 215, .45f), .35f to rgba(255, 240, 215, 0f), 1f to rgba(20, 8, 0, .55f))); k.dot(0f, 0f, 42f)
        }
    }

    /** Evey and her bed are drawn a little larger than the sketch, about the bed's centre. */
    private fun big(k: Sk) { k.translate(0f, -LIFT); k.translate(540f, 1990f); k.scale(1.3f); k.translate(-540f, -1990f) }

    private fun pow(x: Float, n: Int): Float { var v = 1f; repeat(n) { v *= x }; return v }

    // ---- Evey, painted once into layers (fur and all), then only moved ----

    private fun path(f: SPath.() -> Unit) = SPath().apply(f)
    private fun oval(x: Float, y: Float, rx: Float, ry: Float, rot: Float = 0f) = path { ellipse(x, y, rx, ry, rot, 0f, 7f, false); close() }

    /** A layer covering [x0, y0, w, h] of the bed's space, painted in that space. */
    private fun part(name: String, x0: Float, y0: Float, w: Float, h: Float, body: (Sk) -> Unit): Pair<Layer, FloatArray> =
        (cached(name, w, h, 1.3f) { k -> k.translate(-x0, -y0); body(k) } to floatArrayOf(x0, y0, w, h)).also { made[name] = it }

    private fun mixc(a: Int, b: Int, u: Float): Int {
        val v = clampf(u, 0f, 1f)
        fun ch(sh: Int) = ((a shr sh and 255) + ((b shr sh and 255) - (a shr sh and 255)) * v).toInt()
        return (255 shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun lit(c: Int, m: Float, a: Int = 255): Int {
        fun ch(sh: Int) = clampf((c shr sh and 255) * m, 0f, 255f).toInt()
        return (a shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun smooth(a: Float, b: Float, x: Float): Float = ease(clampf((x - a) / (b - a), 0f, 1f))

    /** How far (x, y) is from the middle of an oval: 0 at its centre, 1 on its edge. */
    private fun inOval(x: Float, y: Float, cx: Float, cy: Float, rx: Float, ry: Float): Float = hypot((x - cx) / rx, (y - cy) / ry)

    /**
     * A short, smooth coat: the colours of [tone] laid down softly, then thousands of fine hairs lying along [dir].
     * [odd] gives now and then a hair of another colour, as a greying coat has.
     */
    private fun coat(k: Sk, shape: SPath, n: Int, seed: Int, len: Float, dir: (Float, Float) -> Float, odd: ((Float, Float, Float) -> Int?)? = null, tone: (Float, Float) -> Int) {
        val b = android.graphics.RectF(); @Suppress("DEPRECATION") shape.p.computeBounds(b, true)
        val inside = android.graphics.Region().apply { setPath(shape.p, android.graphics.Region(b.left.toInt() - 1, b.top.toInt() - 1, b.right.toInt() + 2, b.bottom.toInt() + 2)) }
        k.saved {
            k.clip(shape); val st = 3f
            var y = b.top; while (y < b.bottom) { var x = b.left; while (x < b.right) { k.fs(tone(x + st / 2, y + st / 2)); k.fillRect(x, y, st + .6f, st + .6f); x += st }; y += st }
        }
        val r = Rnd(seed)
        k.saved {
            k.cap = Paint.Cap.ROUND
            for (pass in 0 until 2) {
                val count = if (pass == 0) n / 2 else n; val w = if (pass == 0) 2.4f else 1.05f
                var made = 0; var tries = 0
                while (made < count && tries < count * 4) {
                    tries++
                    val x = b.left + r.f() * b.width(); val y = b.top + r.f() * b.height()
                    if (!inside.contains(x.toInt(), y.toInt())) continue
                    made++
                    val a = dir(x, y) + (r.f() - .5f) * .5f
                    val h = len * (.6f + .8f * r.f())
                    val m = if (pass == 0) .93f + .14f * r.f() else .80f + .40f * r.f()
                    val c = (if (pass == 1) odd?.invoke(x, y, r.f()) else null) ?: tone(x, y)
                    k.ss(lit(c, m, if (pass == 0) 120 else 135)); k.lw = w * (.7f + .6f * r.f())
                    k.line(x, y, x + cosf(a) * h, y + sinf(a) * h)
                }
            }
            k.cap = Paint.Cap.BUTT
        }
    }

    // ---- the bed: a fat corduroy ring you could sink into ----

    private val BX = 540f
    private val BY = 1975f
    private fun tube(rx: Float, ry: Float, y: Float) = path { blob(BX, y, rx, ry) }
    private val outerP = tube(402f, 226f, BY + 12f)
    private val holeP = tube(296f, 128f, BY - 14f)
    private val ringP = SPath().apply { p.op(outerP.p, holeP.p, android.graphics.Path.Op.DIFFERENCE) }
    private val frontP = SPath().apply {
        val low = android.graphics.Path().apply { addRect(0f, BY - 14f, SW, 2600f, android.graphics.Path.Direction.CW) }
        p.op(ringP.p, low, android.graphics.Path.Op.INTERSECT)
    }

    private fun bed(k: Sk) {
        k.blurred(26f) { k.fs(rgba(0, 0, 0, .55f)); ell(k, BX + 6f, BY + 78f, 418f, 210f) }
        // the tweed side
        val side = path { blob(BX, BY + 46f, 396f, 228f) }
        k.fs(k.lin(140f, 0f, 940f, 0f, 0f to hex(0x24150f), .55f to hex(0x553a2e), 1f to hex(0x412a21))); k.fill(side)
        k.saved {
            k.clip(side); k.ss(rgba(60, 50, 38, .28f)); k.lw = 1.6f; k.beginPath()
            k.stroke()
            for (j in 0 until 9) { k.ss(rgba(14, 6, 3, .5f)); k.lw = 2.2f; k.beginPath(); k.ellipse(BX, BY + 10f + j * 5f, 396f, 228f, 0f, 0f, 7f); k.stroke(); k.ss(rgba(196, 150, 124, .14f)); k.lw = 1.4f; k.beginPath(); k.ellipse(BX, BY + 8f + j * 5f, 396f, 228f, 0f, 0f, 7f); k.stroke() }
            k.blurred(16f) { k.fs(rgba(20, 14, 10, .5f)); k.fillRect(100f, 2236f, 880f, 60f) }
        }
        // the hollow
        k.fs(k.rad(BX, BY - 40f, 40f, 330f, 0f to hex(0xcfc3ae), .75f to hex(0xb3a690), 1f to hex(0x8a7e6b))); k.fill(holeP)
        // her spotted blanket, tucked in under her
        val hole = android.graphics.Region().apply { setPath(holeP.p, android.graphics.Region(230, 1820, 850, 2100)) }
        pile(k, 26000, 77, 240f, 1828f, 600f, 268f, { x, y -> .96f + .06f * sinf(x * .04f + y * .06f) }) { x, y -> hole.contains(x.toInt(), y.toInt()) }
        ring(k, ringP)
        k.saved { k.clip(holeP); k.blurred(16f) { k.ss(rgba(24, 12, 6, .62f)); k.lw = 40f; k.stroke(holeP) } }
    }

    /** Her corduroy bed: a fat stuffed roll, ribbed along its length, with a seam piped round it. */
    private fun ring(k: Sk, part: SPath) = k.saved {
        k.clip(part)
        k.fs(hex(0x2a1a15)); k.fill(part)
        val steps = 18
        for (i in 0 until steps) {
            val u = i / (steps - 1f)
            k.ss(mixc(hex(0x33201a), hex(0x8a6250), ease(u))); k.lw = 100f * (1f - u) + 10f
            k.beginPath(); k.ellipse(BX + 2f, BY - 7f - 7f * u, 347f, 176f, 0f, 0f, 7f); k.stroke()
        }
        // the ribs: a dark furrow and a lit ridge, over and over, crowding together where the roll turns away
        val rows = 25
        for (j in 0 until rows) {
            val d = sinf((-1f + 2f * j / (rows - 1f)) * 1.45f)
            val rx = 349f + d * 53f; val ry = 177f + d * 49f; val cy = BY - 3f + 8f * d
            k.ss(rgba(24, 12, 8, .50f)); k.lw = 2.2f; k.beginPath(); k.ellipse(BX, cy, rx, ry, 0f, 0f, 7f); k.stroke()
            k.ss(rgba(214, 168, 140, .20f * (1f - .6f * d * d))); k.lw = 1.5f; k.beginPath(); k.ellipse(BX, cy - 2f, rx, ry, 0f, 0f, 7f); k.stroke()
        }
        // the nap, catching the light in patches, and creases where the stuffing gives
        val r = Rnd(8)
        k.blurred(9f) { for (i in 0 until 46) { val a = r.f() * TAU; val d = r.f() * 1.6f - .8f; k.fs(if (i % 2 == 0) rgba(20, 10, 6, .20f) else rgba(226, 180, 150, .10f)); ell(k, BX + cosf(a) * (349f + d * 48f), BY + sinf(a) * (177f + d * 44f), 26f, 10f, a) } }
        k.blurred(5f) { for (i in 0 until 13) { val a = i / 13f * TAU + r.f() * .3f; k.ss(rgba(16, 7, 4, .42f)); k.lw = 7f; k.beginPath(); k.moveTo(BX + cosf(a) * 300f, BY - 8f + sinf(a) * 132f); k.quadTo(BX + cosf(a + .05f) * 330f, BY - 4f + sinf(a + .05f) * 160f, BX + cosf(a + .03f) * 356f, BY + sinf(a + .03f) * 184f); k.stroke() } }
        k.ss(rgba(20, 10, 6, .6f)); k.lw = 6f; k.beginPath(); k.ellipse(BX, BY + 6f, 390f, 215f, 0f, 0f, 7f); k.stroke()
        k.ss(hex(0x6e4b3c)); k.lw = 3.4f; k.beginPath(); k.ellipse(BX, BY + 4.5f, 390f, 215f, 0f, 0f, 7f); k.stroke()
        // the lamp warms its right side
        k.fs(k.rad(900f, 1880f, 20f, 460f, 0f to rgba(255, 196, 130, .30f), 1f to rgba(255, 196, 130, 0f))); k.fill(part)
    }

    /** Deep white pile with black marks in it: her spotted blanket. [mark] says how black it is at a point. */
    private fun pile(k: Sk, n: Int, seed: Int, x0: Float, y0: Float, w: Float, h: Float, light: (Float, Float) -> Float, on: (Float, Float) -> Boolean) {
        val r = Rnd(seed); k.cap = Paint.Cap.ROUND
        repeat(n) {
            val x = x0 + r.f() * w; val y = y0 + r.f() * h
            if (on(x, y)) {
                val m = clampf((mark(x + (r.f() - .5f) * 7f, y + (r.f() - .5f) * 6f) - .22f) * 5f, 0f, 1f)
                k.ss(lit(mixc(hex(0xf3e9d6), hex(0x211d1b), m), light(x, y) * (.86f + .24f * r.f()), 165)); k.lw = 1.8f + r.f() * 1.8f
                val q = r.f() * 6.28f; k.beginPath(); k.arc(x, y, 3f + r.f() * 3.6f, q, q + 2.3f); k.stroke()
            }
        }
        k.cap = Paint.Cap.BUTT
    }

    private val marks = Rnd(41).let { r -> Array(74) { i -> floatArrayOf(225f + (i % 13) * 50f + r.f() * 34f, 1822f + (i / 13) * 66f + r.f() * 40f, 9f + r.f() * 8f, r.f() * 6.28f, r.f()) } }

    /** The blanket's black marks: small blots and broken rings, no two alike. */
    private fun mark(x: Float, y: Float): Float {
        var best = 0f
        for (m in marks) {
            val dx = x - m[0]; val dy = (y - m[1]) * 1.25f
            if (kotlin.math.abs(dx) > 24f || kotlin.math.abs(dy) > 24f) continue
            val d = hypot(dx, dy) / m[2]; val a = kotlin.math.atan2(dy, dx) - m[3]
            val v = if (m[4] < .5f) (if (cosf(a) > -.35f) 1f - kotlin.math.abs(d - 1f) * 1.9f else 0f) else 1f - d * (.75f + .25f * sinf(a * 3f))
            if (v > best) best = v
        }
        return best
    }

    private val drapeP = path {
        moveTo(548f, 2076f); bezTo(610f, 2080f, 690f, 2070f, 742f, 2046f); bezTo(780f, 2028f, 806f, 2010f, 822f, 1990f)
        bezTo(850f, 2010f, 878f, 2042f, 884f, 2074f); bezTo(862f, 2092f, 852f, 2120f, 822f, 2128f); bezTo(800f, 2150f, 770f, 2146f, 750f, 2166f)
        bezTo(724f, 2186f, 694f, 2172f, 670f, 2188f); bezTo(640f, 2204f, 612f, 2182f, 586f, 2192f); bezTo(566f, 2196f, 556f, 2170f, 560f, 2148f); bezTo(552f, 2122f, 556f, 2098f, 548f, 2076f); close()
    }

    /** The end of the blanket, hanging out over the front of the bed. */
    private fun drapeL() = part("drape", 520f, 1965f, 390f, 250f) { k ->
        k.blurred(9f) { k.fs(rgba(10, 4, 2, .55f)); k.saved { k.translate(-3f, 9f); k.fill(drapeP) } }
        k.fs(hex(0xd3c8b4)); k.fill(drapeP)
        val b = android.graphics.Region().apply { setPath(drapeP.p, android.graphics.Region(520, 1960, 910, 2220)) }
        pile(k, 24000, 61, 520f, 1965f, 390f, 245f, { x, y ->
            // over the roll: bright on top, falling into shade, with soft folds
            val u = hypot((x - BX) / 349f, (y - BY + 3f) / 177f)
            (1.04f - .42f * smooth(1.02f, 1.24f, u) - .22f * smooth(.95f, .82f, u)) * (1f + .09f * sinf(x * .055f + y * .02f))
        }) { x, y -> b.contains(x.toInt(), y.toInt()) }
    }

    private fun frontL() = part("front", 120f, 1950f, 840f, 270f) { k ->
        ring(k, frontP)
        // the lip she leans on is pressed in and shaded by her
        k.saved { k.clip(frontP); k.blurred(10f) { k.fs(rgba(70, 50, 34, .40f)); ell(k, 398f, 2082f, 150f, 20f); k.fs(rgba(70, 50, 34, .28f)); ell(k, 640f, 2084f, 170f, 14f) } }
    }

    // ---- her coat's colours ----

    private val black = hex(0x37322e)
    private val tan = hex(0xaa8158)
    private val gold = hex(0xc69d74)
    private val cream = hex(0xe2d2ba)
    private val white = hex(0xf1eadf)

    private val bodyP = path {
        moveTo(300f, 2100f); bezTo(286f, 1996f, 322f, 1912f, 420f, 1868f); bezTo(492f, 1834f, 556f, 1812f, 640f, 1806f)
        bezTo(744f, 1800f, 814f, 1846f, 830f, 1918f); bezTo(842f, 1972f, 836f, 2024f, 806f, 2100f); close()
    }

    /** How dark her saddle is here: all along her back and well down her ribs, stopping at the shoulder and the haunch. */
    private fun saddle(x: Float, y: Float): Float {
        val low = lerp(1916f, 2062f, smooth(420f, 540f, x)) + 9f * sinf(x * .05f)
        val ribs = 1f - smooth(low - 46f, low + 34f, y)
        val hip = inOval(x, y, 756f, 1992f, 112f, 132f)
        return ribs * smooth(.72f, 1.26f, hip + .05f * sinf(x * .06f + y * .04f) + .16f * smooth(1890f, 1840f, y)) * smooth(.75f, 1.35f, inOval(x, y, 436f, 1996f, 88f, 104f))
    }

    private fun bodyTone(x: Float, y: Float): Int {
        val sd = saddle(x, y)
        val hip = inOval(x, y, 756f, 1992f, 104f, 122f)
        var c = mixc(tan, gold, max(if (hip < 1f) 1f - hip * .7f else 0f, .8f * (1f - smooth(430f, 520f, x))))
        // cream under the belly and down the thigh
        c = mixc(c, cream, smooth(2040f, 2100f, y) * .5f)
        // the saddle greys and browns toward its edges
        c = mixc(c, mixc(hex(0x745840), black, smooth(.30f, 1f, sd)), smooth(0f, .6f, sd))
        // light from the lamp above and to the right; the body rolls under toward the bed
        val top = 1806f + (if (x < 640f) (640f - x) * .24f + pow(max(0f, 470f - x) / 60f, 2) * 5f else pow((x - 640f) / 60f, 2) * 8f)
        val v = clampf((y - top) / 230f, 0f, 1f)
        var m = (if (v < .16f) .80f + .42f * ease(v / .16f) else 1.22f - .62f * smooth(.16f, 1f, v)) + .08f * smooth(480f, 800f, x)
        // the haunch is a round thing of its own, lit on top, with a deep fold in front of it
        if (hip < 1.02f) m = lerp(m, 1.18f - .30f * hip * hip - .28f * smooth(1990f, 2100f, y), .75f * (1f - smooth(.8f, 1.02f, hip)))
        if (x < 770f) m *= 1f - .42f * kotlin.math.exp(-pow((hip - 1.07f) / .085f, 2)) * smooth(1880f, 1960f, y)
        // the shoulder, just behind her ear, and the hollow after it
        m *= 1f + .10f * kotlin.math.exp(-pow(inOval(x, y, 462f, 1965f, 46f, 60f), 2))
        m *= 1f - .20f * kotlin.math.exp(-pow((x - 540f - (y - 1950f) * .12f) / 24f, 2)) * smooth(1900f, 1990f, y)
        m *= .74f + .26f * smooth(300f, 390f, x)
        return lit(c, m)
    }

    private fun bodyL() = part("body", 268f, 1785f, 590f, 330f) { k ->
        coat(k, bodyP, 26000, 5, 8f, { x, y ->
            val hip = inOval(x, y, 756f, 1992f, 105f, 122f)
            // hair runs from her shoulders to her tail, then turns down over the haunch
            val along = -.12f + .75f * smooth(620f, 830f, x) + .5f * smooth(1880f, 2080f, y)
            if (hip < 1f) along + .7f * (1f - hip) else along
        }, { x, y, u -> // tan and grey hairs through the dark
            val sd = saddle(x, y)
            if (sd > .3f && u < .30f) lit(if (u < .15f) hex(0x857b70) else hex(0x80674c), .92f) else if (sd < .3f && u < .05f) hex(0xdcc4a2) else if (sd < .3f && u > .93f) hex(0x7a5636) else null
        }, ::bodyTone)
    }

    private val tailP = path { moveTo(806f, 1956f); bezTo(850f, 2000f, 846f, 2084f, 768f, 2112f); bezTo(722f, 2128f, 676f, 2126f, 652f, 2112f); bezTo(694f, 2108f, 738f, 2096f, 764f, 2072f); bezTo(784f, 2050f, 784f, 2014f, 772f, 1986f); close() }

    private fun tailL() = part("tail", 610f, 1935f, 260f, 210f) { k ->
        k.blurred(8f) { k.fs(rgba(50, 36, 24, .35f)); k.saved { k.translate(0f, 9f); k.clip(frontP); k.fill(tailP) } }
        coat(k, tailP, 5200, 21, 10f, { x, y -> kotlin.math.atan2(2116f - y + 10f, 652f - x) + .35f * smooth(720f, 800f, x) }, { x, y, u -> if (u < .14f) lit(hex(0xa07d55), .9f) else null }) { x, y ->
            val root = 1f - smooth(1968f, 2015f, y)
            // dark along the top, tan beneath
            val under = smooth(.25f, .95f, 1f - hypot(x - 740f, (y - 2020f) * 1.05f) / 100f + .35f)
            lit(mixc(mixc(hex(0x2b2523), tan, .06f + .62f * under * smooth(700f, 790f, x)), bodyTone(x, y), root), 1.06f - .34f * smooth(2070f, 2126f, y))
        }
    }

    /** One foot lying over the edge of the bed, toes at the left. */
    private fun pawL(name: String, cx: Float, cy: Float, w: Float, h: Float, base: Int) = part(name, cx - w - 22f, cy - h - 22f, w * 2f + 44f, h * 2f + 50f) { k ->
        val foot = path {
            moveTo(cx + w, cy - h * .7f); bezTo(cx + w * 1.05f, cy + h * .2f, cx + w * .8f, cy + h * .8f, cx + w * .35f, cy + h * .95f)
            bezTo(cx - w * .3f, cy + h * 1.12f, cx - w * .95f, cy + h * .95f, cx - w, cy + h * .25f); bezTo(cx - w * 1.02f, cy - h * .45f, cx - w * .45f, cy - h * .95f, cx + w * .2f, cy - h); close()
        }
        k.blurred(7f) { k.fs(rgba(50, 36, 24, .42f)); k.saved { k.translate(3f, 9f); k.fill(foot) } }
        coat(k, foot, 2600, 40 + cx.toInt() % 17, 5f, { _, _ -> 2.75f }) { x, y ->
            lit(mixc(base, hex(0xece4d8), smooth(cx + w * .9f, cx - w * .3f, x) * .92f), 1.02f - .30f * smooth(cy - h * .3f, cy + h, y))
        }
        // toes: soft clefts, not lines, and small dark nails
        for (i in 0 until 3) {
            val tx = cx - w * .62f + i * w * .40f; val ty = cy + h * (.10f - i * .04f)
            k.blurred(2.2f) { k.ss(rgba(96, 70, 50, .62f)); k.lw = 4.5f; k.beginPath(); k.moveTo(tx + 5f, ty - h * .15f); k.quadTo(tx, ty + h * .35f, tx - 1f, ty + h * .85f); k.stroke() }
        }
        for (i in 0 until 4) { val nx = cx - w * .86f + i * w * .40f; val ny = cy + h * (.74f + .22f * sinf(i * 1f)); k.fs(rgba(62, 46, 38, .92f)); ell(k, nx, ny, 3.4f, 5f, .5f); k.fs(rgba(214, 190, 160, .5f)); ell(k, nx + .8f, ny - 1.6f, 1.2f, 2f, .5f) }
    }

    /** A foreleg, from her chest over the edge of the bed to the paw at ([x1], [y1]). */
    private fun legL(name: String, x0: Float, y0: Float, x1: Float, y1: Float) { val l = part(name, kotlin.math.min(x0, x1) - 60f, y0 - 30f, kotlin.math.abs(x1 - x0) + 120f, y1 - y0 + 70f) { k ->
        val leg = path {
            moveTo(x0 - 30f, y0); bezTo(x0 - 32f, y0 + 26f, x1 - 24f, y1 - 34f, x1 - 24f, y1 - 6f); quadTo(x1, y1 + 14f, x1 + 26f, y1 - 6f)
            bezTo(x1 + 30f, y1 - 34f, x0 + 34f, y0 + 26f, x0 + 32f, y0); quadTo(x0, y0 - 14f, x0 - 30f, y0); close()
        }
        k.blurred(8f) { k.fs(rgba(50, 36, 24, .40f)); k.saved { k.translate(4f, 8f); k.clip(frontP); k.fill(leg) } }
        val a = kotlin.math.atan2(y1 - y0, x1 - x0)
        coat(k, leg, 3200, 50 + x0.toInt() % 13, 6f, { _, _ -> a }) { x, y ->
            val across = clampf((x - lerp(x0, x1, (y - y0) / (y1 - y0))) / 30f, -1f, 1f)
            lit(mixc(mixc(gold, cream, .35f), cream, smooth(y0, y1, y)), (1f - .22f * across * across) * (.80f + .22f * smooth(y0, y0 + 40f, y)))
        }
    }.first.bmp
        // its top fades into her chest
        val px = IntArray(l.width * l.height); l.getPixels(px, 0, l.width, 0, 0, l.width, l.height)
        for (p in px.indices) { val f = smooth(4f, 34f, (p / l.width) / 1.3f); px[p] = (((px[p] ushr 24) * f).toInt() shl 24) or (px[p] and 0xffffff) }
        l.setPixels(px, 0, l.width, 0, 0, l.width, l.height)
    }

    /** Her near hind leg from the knee to the foot, lying on the blanket: she draws it out to see to it. */
    private fun shankL() { val l = part("shank", 610f, 1985f, 230f, 165f) { k ->
        val leg = path {
            moveTo(630f, 2086f); bezTo(660f, 2076f, 688f, 2056f, 716f, 2024f); bezTo(738f, 1996f, 806f, 1994f, 818f, 2030f)
            bezTo(822f, 2070f, 760f, 2098f, 712f, 2108f); bezTo(684f, 2117f, 652f, 2120f, 632f, 2114f); quadTo(622f, 2100f, 630f, 2086f); close()
        }
        k.blurred(8f) { k.fs(rgba(50, 36, 24, .42f)); k.saved { k.translate(1f, 9f); k.fill(leg) } }
        coat(k, leg, 4200, 61, 7f, { x, _ -> 2.62f + .25f * smooth(700f, 780f, x) }) { x, y ->
            val top = lerp(2086f, 2012f, smooth(640f, 760f, x)); val v = clampf((y - top) / lerp(28f, 72f, smooth(640f, 740f, x)), 0f, 1f)
            lit(mixc(mixc(gold, cream, .30f * (1f - smooth(640f, 690f, x))), bodyTone(x, y), smooth(700f, 760f, x)), 1.08f - .34f * v * v)
        }
    }.first.bmp
        // its top fades into her thigh
        val px = IntArray(l.width * l.height); l.getPixels(px, 0, l.width, 0, 0, l.width, l.height)
        for (p in px.indices) { val x = 610f + p % l.width / 1.3f; val y = 1985f + p / l.width / 1.3f; val f = max(1f - smooth(706f, 730f, x), smooth(0f, 34f, y - lerp(1998f, 2016f, smooth(716f, 790f, x)))) * (1f - smooth(790f, 818f, x)); px[p] = (((px[p] ushr 24) * f).toInt() shl 24) or (px[p] and 0xffffff) }
        l.setPixels(px, 0, l.width, 0, 0, l.width, l.height)
    }

    /** Her neck bent round over her shoulder, while she sees to her leg: tan above, her pale throat below, gone at the edges. */
    private fun bendL() { val l = part("bend", 330f, 1880f, 250f, 230f) { k ->
        val neck = path { moveTo(344f, 1990f); bezTo(350f, 1920f, 410f, 1886f, 480f, 1890f); lineTo(566f, 1930f); lineTo(566f, 2060f); bezTo(520f, 2090f, 440f, 2106f, 380f, 2096f); bezTo(350f, 2070f, 338f, 2030f, 344f, 1990f); close() }
        coat(k, neck, 9000, 71, 9f, { x, y -> -.35f + .9f * smooth(1920f, 2080f, y) - .3f * smooth(420f, 540f, x) }) { x, y ->
            // the skin gathers into soft folds on the inside of the bend
            val fold = kotlin.math.exp(-pow((x - 452f - .35f * (y - 2010f)) / 9f, 2)) * smooth(1960f, 2030f, y)
            lit(mixc(mixc(gold, tan, .35f), hex(0xe9dfd0), .72f * smooth(1985f, 2070f, y + .12f * (x - 450f))), (1.04f - .24f * smooth(2030f, 2100f, y)) * (1f - .16f * fold))
        }
    }.first.bmp
        val px = IntArray(l.width * l.height); l.getPixels(px, 0, l.width, 0, 0, l.width, l.height)
        for (p in px.indices) { val x = p % l.width / 1.3f; val y = p / l.width / 1.3f; val f = smooth(14f, 96f, x) * smooth(8f, 60f, y) * smooth(222f, 160f, y) * smooth(238f, 186f, x); px[p] = (((px[p] ushr 24) * f).toInt() shl 24) or (px[p] and 0xffffff) }
        l.setPixels(px, 0, l.width, 0, 0, l.width, l.height)
    }

    private val neckP = path { moveTo(340f, 1985f); bezTo(322f, 2030f, 312f, 2080f, 316f, 2128f); lineTo(520f, 2128f); bezTo(520f, 2080f, 505f, 2030f, 474f, 1980f); close() }

    private fun neckL() { val l = part("neck", 296f, 1965f, 245f, 190f) { k ->
        coat(k, neckP, 7000, 12, 9f, { x, _ -> 1.57f + (x - 408f) * .003f }) { x, y ->
            lit(mixc(mixc(cream, white, .5f - .5f * clampf(kotlin.math.abs(x - 400f) / 50f, 0f, 1f)), tan, max(smooth(425f, 500f, x), .5f * (1f - smooth(316f, 350f, x)))), .70f + .30f * smooth(2030f, 2110f, y))
        }
    }.first.bmp
        // it fades into her chest at the top and sides, for when she holds her head up
        val px = IntArray(l.width * l.height); l.getPixels(px, 0, l.width, 0, 0, l.width, l.height)
        for (p in px.indices) { val x = p % l.width / 1.3f; val f = smooth(0f, 52f, p / l.width / 1.3f) * smooth(0f, 40f, x) * smooth(0f, 40f, 245f - x); px[p] = (((px[p] ushr 24) * f).toInt() shl 24) or (px[p] and 0xffffff) }
        l.setPixels(px, 0, l.width, 0, 0, l.width, l.height)
    }

    // ---- up on her feet: every other minute she gets up, digs at the bed, and drops back into it ----

    private val DEEP = 1.25f
    private val standP = path {
        moveTo(362f, 1988f); bezTo(332f, 1930f, 340f, 1858f, 394f, 1836f); bezTo(450f, 1816f, 520f, 1822f, 600f, 1820f)
        bezTo(700f, 1814f, 790f, 1812f, 816f, 1862f); bezTo(832f, 1904f, 822f, 1956f, 782f, 1980f); bezTo(742f, 1994f, 700f, 1980f, 670f, 1964f)
        bezTo(600f, 1972f, 530f, 1994f, 474f, 2006f); bezTo(430f, 2014f, 384f, 2012f, 362f, 1988f); close()
        // as deep through the body as she is curled up
        p.transform(android.graphics.Matrix().apply { setTranslate(0f, -1816f); postScale(1f, DEEP); postTranslate(0f, 1748f) })
    }

    private fun standTone(x: Float, y0: Float): Int {
        val y = 1816f + (y0 - 1748f) / DEEP
        val hip = inOval(x, y, 748f, 1922f, 98f, 88f)
        val shoulder = inOval(x, y, 426f, 1944f, 84f, 88f)
        val low = 1964f + 9f * sinf(x * .05f)
        val sd = (1f - smooth(low - 40f, low + 26f, y)) * smooth(.74f, 1.3f, hip + .12f * smooth(1870f, 1826f, y)) * smooth(.78f, 1.3f, shoulder + .2f * smooth(1880f, 1840f, y))
        var c = mixc(tan, gold, max(if (hip < 1f) 1f - hip * .7f else 0f, if (shoulder < 1f) .8f else 0f))
        c = mixc(c, cream, smooth(1950f, 2006f, y) * .6f)
        c = mixc(c, mixc(hex(0x745840), black, smooth(.30f, 1f, sd)), smooth(0f, .6f, sd))
        val v = clampf((y - 1816f) / 185f, 0f, 1f)
        var m = (if (v < .14f) .82f + .38f * ease(v / .14f) else 1.20f - .56f * smooth(.14f, 1f, v)) + .06f * smooth(480f, 800f, x)
        if (x < 780f) m *= 1f - .32f * kotlin.math.exp(-pow((hip - 1.08f) / .09f, 2)) * smooth(1850f, 1920f, y)
        m *= .84f + .16f * smooth(345f, 410f, x)
        return lit(c, m)
    }

    private fun standL() = part("stand", 310f, 1725f, 540f, 295f) { k ->
        coat(k, standP, 25000, 6, 8f, { x, y -> -.06f + .6f * smooth(680f, 830f, x) + .7f * smooth(1860f, 1975f, y) }, { x, y, u ->
            val c = standTone(x, y); val dark = (c shr 16 and 255) < 110
            if (dark && u < .24f) lit(if (u < .11f) hex(0x857b70) else hex(0x80674c), .92f) else if (!dark && u > .95f) hex(0xdcc4a2) else null
        }, ::standTone)
    }

    /** A leg she stands on: a limb through [pts] (x, y, half width), with a foot at its end. [dim] sets the far pair back. */
    private fun limbL(name: String, dim: Float, vararg pts: FloatArray): Pair<Layer, FloatArray> {
        val foot = pts.last(); val x0 = pts.minOf { it[0] - it[2] } - 40f; val x1 = pts.maxOf { it[0] + it[2] } + 40f; val y0 = pts.first()[1] - 50f
        return part(name, x0, y0, x1 - x0, foot[1] + 45f - y0) { k ->
            val leg = path {
                moveTo(pts[0][0] - pts[0][2], pts[0][1])
                for (i in 1 until pts.size) { val a = pts[i - 1]; val b = pts[i]; val my = (a[1] + b[1]) / 2; bezTo(a[0] - a[2], my, b[0] - b[2], my, b[0] - b[2], b[1]) }
                lineTo(foot[0] + foot[2], foot[1])
                for (i in pts.size - 2 downTo 0) { val a = pts[i + 1]; val b = pts[i]; val my = (a[1] + b[1]) / 2; bezTo(a[0] + a[2], my, b[0] + b[2], my, b[0] + b[2], b[1]) }
                quadTo(pts[0][0], pts[0][1] - pts[0][2] * 1.1f, pts[0][0] - pts[0][2], pts[0][1]); close()
            }
            val h = foot[1] - pts[0][1]
            val toneL = { x: Float, y: Float ->
                val u = clampf((y - pts[0][1]) / h, 0f, 1f)
                var i = 1; while (i < pts.size - 1 && y > pts[i][1]) i++
                val a = pts[i - 1]; val b = pts[i]; val q = clampf((y - a[1]) / (b[1] - a[1]), 0f, 1f)
                val across = clampf((x - lerp(a[0], b[0], q)) / lerp(a[2], b[2], q), -1f, 1f)
                val c = lit(mixc(gold, hex(0xe9dfd0), smooth(.15f, .85f, u)), dim * (1f + .06f * across - .26f * across * across) * (.92f + .08f * u))
                // where it joins her it is simply her side
                if (dim < 1f) c else mixc(standTone(x, y), c, smooth(.12f, .52f, u))
            }
            coat(k, leg, 3600, name.length * 7 + foot[0].toInt() % 11, 6f, { _, _ -> 1.65f }, null, toneL)
            val pad = path { moveTo(foot[0] + 17f, foot[1] - 12f); bezTo(foot[0] + 24f, foot[1] + 8f, foot[0] + 10f, foot[1] + 14f, foot[0] - 8f, foot[1] + 14f); bezTo(foot[0] - 34f, foot[1] + 14f, foot[0] - 38f, foot[1] - 2f, foot[0] - 16f, foot[1] - 14f); close() }
            coat(k, pad, 1300, 9, 4.5f, { _, _ -> 2.8f }) { _, y -> lit(hex(0xe9dfd0), dim * (1.04f - .30f * smooth(foot[1] - 8f, foot[1] + 14f, y))) }
            for (i in 0 until 3) {
                val tx = foot[0] - 26f + i * 11f
                k.blurred(1.6f) { k.ss(rgba(96, 70, 50, .6f)); k.lw = 3f; k.line(tx + 6f, foot[1] - 1f, tx + 2f, foot[1] + 11f) }
                k.fs(rgba(62, 46, 38, .9f)); ell(k, tx - 2f, foot[1] + 11f, 2.4f, 3.8f, .5f)
            }
        }
    }

    private val tailUpP = path { moveTo(778f, 1884f); bezTo(806f, 1844f, 818f, 1796f, 800f, 1742f); bezTo(798f, 1732f, 804f, 1730f, 810f, 1738f); bezTo(842f, 1784f, 848f, 1846f, 822f, 1902f); close() }
    private fun tailUpL() = part("tailUp", 750f, 1710f, 120f, 210f) { k ->
        coat(k, tailUpP, 4200, 22, 9f, { _, y -> -1.35f - .3f * smooth(1820f, 1740f, y) }, { _, _, u -> if (u < .14f) lit(hex(0xa07d55), .9f) else null }) { x, y ->
            lit(mixc(mixc(hex(0x2b2523), tan, .5f * smooth(808f, 780f, x - (y - 1800f) * .1f)), gold, smooth(1850f, 1890f, y)), 1.02f)
        }
    }

    // ---- seen from all round, for when she turns in circles: her body as a solid, painted at every few degrees ----

    private fun chestTone(x: Float, y: Float): Int {
        val dx = kotlin.math.abs(x - 580f)
        var c = mixc(white, tan, smooth(30f, 74f, dx)); c = mixc(black, c, smooth(1772f, 1812f, y - dx * .16f))
        return lit(c, (1.0f - .32f * smooth(60f, 112f, dx)) * (1f - .24f * smooth(1920f, 2000f, y)))
    }

    private fun rumpTone(x: Float, y: Float): Int {
        val dx = kotlin.math.abs(x - 580f)
        var c = mixc(gold, tan, smooth(70f, 110f, dx)); c = mixc(c, cream, (1f - smooth(8f, 30f, dx)) * smooth(1850f, 1890f, y) * .75f)
        c = mixc(black, c, smooth(1790f, 1834f, y + dx * .10f))
        val cleft = kotlin.math.exp(-pow(dx / 9f, 2)) * smooth(1900f, 1960f, y)
        return lit(c, (1.06f - .36f * smooth(66f, 112f, dx)) * (1f - .24f * smooth(1920f, 2000f, y)) * (1f - .30f * cleft))
    }

    /** Her standing body's top and bottom at each x from 320 on, measured from [standP]. */
    private val outline: Array<FloatArray> by lazy {
        val b = android.graphics.Bitmap.createBitmap(540, 320, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(b).apply { translate(-320f, -1730f); drawPath(standP.p, android.graphics.Paint().apply { color = -1 }) }
        Array(540) { x -> val ys = (0 until 320).filter { b.getPixel(x, it) != 0 }; if (ys.isEmpty()) floatArrayOf(0f, 0f) else floatArrayOf(1730f + ys.first(), 1731f + ys.last()) }
    }

    /** Her body as a solid: at each x an oval as tall as [outline] and about as wide as a dog is. Below 0 inside. */
    private fun solid(x: Float, y: Float, z: Float): Float {
        val i = x - 320f; if (i < 1f || i > 537f) return 1f
        val a = outline[i.toInt()]; val b = outline[i.toInt() + 1]; val q = i - i.toInt(); if (a[1] == 0f || b[1] == 0f) return 1f
        val top = lerp(a[0], b[0], q); val low = lerp(a[1], b[1], q); val hy = (low - top) / 2f; if (hy < 2f) return 1f
        val wide = (96f + 13f * smooth(620f, 740f, x)) * Math.pow(clampf(hy / 104f, 0f, 1f).toDouble(), .8).toFloat()
        val u = (y - top - hy) / hy; val v = z / wide
        return u * u + v * v - 1f
    }

    /**
     * Something solid seen from [turn] (0 her left side, a quarter turn and she faces you), drawn as fur. For each spot
     * it finds the surface behind it and asks [tone] for its colour there, given the place and which way it faces.
     */
    private fun turned(k: Sk, turn: Float, x0: Float, y0: Float, w: Float, h: Float, hairs: Int, len: Float, pitch: Float, across: Boolean, inside: (Float, Float, Float) -> Float,
                       flow: (Float, Float, Float) -> FloatArray, roll: Float = 0f, near: Float = 0f, tone: (Float, Float, Float, FloatArray) -> Int) {
        val rc = cosf(roll); val rs = sinf(roll) // or rolled over about her spine, her underside coming round to you
        val c = cosf(turn); val s = sinf(turn); val st = 2f; val nx = (w / st).toInt(); val ny = (h / st).toInt()
        val col = IntArray(nx * ny); val dirs = FloatArray(nx * ny)
        fun at(u: Float, v: Float, d: Float) = if (roll != 0f) floatArrayOf(580f + u, 1850f + (v - 1850f) * rc + d * rs, -(v - 1850f) * rs + d * rc) else { val g = 1f / (1f + near * d); val uu = u * g; floatArrayOf(580f + uu * c - d * s, 1880f + (v - 1880f) * g - pitch * d, uu * s + d * c) }
        for (iy in 0 until ny) for (ix in 0 until nx) {
            val u = x0 + (ix + .5f) * st - 580f; val v = y0 + (iy + .5f) * st
            var d = 300f; var hit = false
            while (d > -300f) { val p = at(u, v, d); if (inside(p[0], p[1], p[2]) < 0f) { hit = true; break }; d -= 4f }
            if (!hit) continue
            var lo = d; var hi = d + 4f; repeat(6) { val m = (lo + hi) / 2f; val p = at(u, v, m); if (inside(p[0], p[1], p[2]) < 0f) lo = m else hi = m }
            val p = at(u, v, lo); val e = 3f
            val g = floatArrayOf(inside(p[0] + e, p[1], p[2]) - inside(p[0] - e, p[1], p[2]), inside(p[0], p[1] + e, p[2]) - inside(p[0], p[1] - e, p[2]), inside(p[0], p[1], p[2] + e) - inside(p[0], p[1], p[2] - e))
            val l = kotlin.math.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]) + 1e-6f; for (q in 0..2) g[q] /= l
            val facing = clampf(if (roll != 0f) g[1] * rs + g[2] * rc else -g[0] * s + g[2] * c, 0f, 1f)
            col[iy * nx + ix] = lit(tone(p[0], p[1], p[2], g), 1f - .30f * (1f - smooth(0f, .55f, facing)) * max(kotlin.math.abs(s), kotlin.math.abs(rs)))
            val f = flow(p[0], p[1], g[0]); dirs[iy * nx + ix] = if (roll != 0f) kotlin.math.atan2(f[1] * rc - f[2] * rs, f[0]) else kotlin.math.atan2(f[1], f[0] * c + f[2] * s)
        }
        // its outline, column by column, so the edge is clean under the fur
        val up = ArrayList<FloatArray>(); val dn = ArrayList<FloatArray>()
        for (ix in 0 until nx) { val ys = (0 until ny).filter { col[it * nx + ix] != 0 }; if (ys.isNotEmpty()) { up += floatArrayOf(x0 + (ix + .5f) * st, y0 + ys.first() * st); dn += floatArrayOf(x0 + (ix + .5f) * st, y0 + (ys.last() + 1) * st) } }
        // a leg is read across, row by row, as the hollow above its foot would fill in otherwise
        val sides = (0 until ny).mapNotNull { iy -> val xs = (0 until nx).filter { col[iy * nx + it] != 0 }; if (xs.isEmpty()) null else floatArrayOf(y0 + (iy + .5f) * st, x0 + xs.first() * st, x0 + (xs.last() + 1) * st) }
        val edge = if (across) path { moveTo(sides[0][1], sides[0][0]); for (q in sides) lineTo(q[1], q[0]); for (q in sides.reversed()) lineTo(q[2], q[0]); close() } else path { moveTo(up[0][0] - 1f, up[0][1]); for (i in 1 until up.size - 1) lineTo(up[i][0], (up[i - 1][1] + up[i][1] + up[i + 1][1]) / 3f); lineTo(up.last()[0] + 1f, up.last()[1]); for (i in dn.size - 1 downTo 0) lineTo(dn[i][0], if (i in 1 until dn.size - 1) (dn[i - 1][1] + dn[i][1] + dn[i + 1][1]) / 3f else dn[i][1]); close() }
        fun near(x: Float, y: Float): Int {
            val ix = ((x - x0) / st).toInt().coerceIn(0, nx - 1); val iy = ((y - y0) / st).toInt().coerceIn(0, ny - 1)
            for (o in 0..6) for (sy in intArrayOf(-o, o)) for (sx in intArrayOf(-o, o)) { val a = ix + sx; val b = iy + sy; if (a in 0 until nx && b in 0 until ny && col[b * nx + a] != 0) return b * nx + a }
            return -1
        }
        coat(k, edge, hairs, 31, len, { x, y -> val i = near(x, y); if (i < 0) 1.57f else dirs[i] }, { x, y, u ->
            val i = near(x, y); val dark = i >= 0 && (col[i] shr 16 and 255) < 110
            if (dark && u < .24f) lit(if (u < .11f) hex(0x857b70) else hex(0x80674c), .92f) else if (!dark && u > .95f) hex(0xdcc4a2) else null
        }) { x, y -> val i = near(x, y); if (i < 0) hex(0x8a6a4c) else col[i] }
    }

    /**
     * Her standing body for the turns: [outline] from the side, but narrow as a dog is from in front, with a waist,
     * round haunches and shoulders at her sides, and a neck going up and forward to where her head is carried.
     */
    private fun figure(x: Float, y: Float, z: Float): Float {
        fun ball(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float): Float { val d = kotlin.math.sqrt(pow((x - cx) / rx, 2) + pow((y - cy) / ry, 2) + pow((z - cz) / rz, 2)); return (d - 1f) * kotlin.math.min(rx, kotlin.math.min(ry, rz)) }
        fun join(a: Float, b: Float, k: Float): Float { val h = clampf(.5f + .5f * (b - a) / k, 0f, 1f); return lerp(b, a, h) - k * h * (1f - h) }
        var d = 60f; val i = x - 320f
        if (i in 1f..537f) {
            val a = outline[i.toInt()]; val b = outline[i.toInt() + 1]; val q = i - i.toInt()
            if (a[1] != 0f && b[1] != 0f) {
                val top = lerp(a[0], b[0], q); val hy = (lerp(a[1], b[1], q) - top) / 2f
                val wide = (80f - 16f * kotlin.math.exp(-pow((x - 610f) / 70f, 2))) * Math.pow(clampf(hy / 104f, 0f, 1f).toDouble(), .7).toFloat()
                if (hy > 2f) d = (hypot((y - top - hy) / hy, z / wide) - 1f) * kotlin.math.min(hy, wide)
            }
        }
        val az = kotlin.math.abs(z)
        d = join(d, ball(748f, 1868f, 0f, 74f, 92f, 1f).let { val r = kotlin.math.sqrt(pow((x - 748f) / 74f, 2) + pow((y - 1872f) / 88f, 2) + pow((az - 44f) / 46f, 2)); (r - 1f) * 46f }, 22f)
        d = join(d, (kotlin.math.sqrt(pow((x - 424f) / 60f, 2) + pow((y - 1866f) / 80f, 2) + pow((az - 40f) / 40f, 2)) - 1f) * 40f, 24f)
        // the neck, thick at the shoulders and a little flat at the sides
        val nq = clampf(((x - 430f) * -56f + (y - 1846f) * -28f) / (56f * 56f + 28f * 28f), 0f, 1f)
        d = join(d, kotlin.math.sqrt(pow(x - lerp(430f, 374f, nq), 2) + pow(y - lerp(1846f, 1818f, nq), 2) + pow(z * 1.12f, 2)) - lerp(78f, 54f, nq), 30f)
        return d
    }

    private val FAR = 1500f

    /** Her body at 25 turns, from going away (-90 degrees) through side on to facing you (90): what is nearer is larger. */
    private fun bodyTurns() {
        for (i in 0..24) {
            val a = (-90f + 7.5f * i) / 180f * PIF; val c = cosf(a); val s = sinf(a); val near = kotlin.math.abs(s) / FAR
            var wide = 0f; var left = 0f
            for (x in 276..838 step 4) for (z in 0..104 step 8) for (y in 1750..1970 step 10) if (figure(x.toFloat(), y.toFloat(), z.toFloat()) < 0f) for (zz in floatArrayOf(z.toFloat(), -z.toFloat())) { val u = ((x - 580f) * c + zz * s) * (1f + near * (-(x - 580f) * s + zz * c)); wide = max(wide, u); left = kotlin.math.min(left, u) }
            part("turn$i", 580f + left - 16f, 1700f, wide - left + 32f, 350f) { k ->
                turned(k, a, 580f + left - 16f, 1700f, wide - left + 32f, 350f, (9000 + 15000 * c).toInt(), 8f, .12f * kotlin.math.abs(s), false, ::figure, { x, y, gx ->
                    val q = -.06f + .6f * smooth(680f, 830f, x) + .7f * smooth(1860f, 1975f, 1816f + (y - 1748f) / DEEP); val end = smooth(.45f, .85f, kotlin.math.abs(gx))
                    if (x < 392f) floatArrayOf(.8f, .55f, 0f) else floatArrayOf(cosf(q) * (1f - end), sinf(q) * (1f - end) + end, 0f)
                }, near = near) { x, y, z, n ->
                    val side = standTone(max(x, 346f), y)
                    var o = if (n[0] < 0f) lit(mixc(side, chestTone(580f + z * 1.25f, y), smooth(.42f, .88f, -n[0])), 1f - .07f * smooth(.42f, .88f, -n[0])) else mixc(side, rumpTone(580f + z * 1.25f, y), smooth(.42f, .88f, n[0]))
                    // her neck: brown over the nape, tan at the sides, and a pale throat
                    val throat = mixc(gold, hex(0xf0e8dc), smooth(-.05f, .8f, n[1]) * .85f); val nape = mixc(throat, hex(0x7d5a3e), smooth(.35f, .95f, -n[1]) * .8f)
                    o = mixc(o, nape, smooth(436f, 356f, x + .25f * (y - 1830f)))
                    // and a pale bib down her chest
                    o = mixc(o, hex(0xf0e8dc), smooth(46f, 14f, kotlin.math.abs(z)) * smooth(.25f, .7f, -n[0]) * smooth(1826f, 1880f, y) * .85f)
                    // soft shade behind the shoulder and in front of the thigh, so each stands out from the ribs
                    lit(o, 1f - .16f * kotlin.math.abs(n[2]).let { smooth(.2f, .7f, it) } * (kotlin.math.exp(-pow((x - 500f) / 17f, 2)) + kotlin.math.exp(-pow((x - 664f) / 17f, 2))) * smooth(1800f, 1880f, y) - .14f * smooth(.3f, .9f, n[1]))
                }
            }
        }
    }

    /**
     * Her head as a solid, turning about x 580 and looking toward smaller x: a domed skull, soft cheeks and a short
     * wedge of a muzzle, as in the photographs of her from the side. Seen from in front it matches [headP].
     */
    private fun headSolid(x: Float, y: Float, z: Float): Float {
        val f = 580f - x
        fun ball(cf: Float, cy: Float, rf: Float, ry: Float, rl: Float): Float { val d = kotlin.math.sqrt(pow((f - cf) / rf, 2) + pow((y - cy) / ry, 2) + pow(z / rl, 2)); return (d - 1f) * kotlin.math.min(rf, kotlin.math.min(ry, rl)) }
        fun join(a: Float, b: Float, k: Float): Float { val h = clampf(.5f + .5f * (b - a) / k, 0f, 1f); return lerp(b, a, h) - k * h * (1f - h) }
        var d = join(ball(-2f, 1950f, 80f, 53f, 74f), ball(14f, 1984f, 60f, 48f, 58f), 16f)
        // the muzzle, deep and square at the lips and narrowing to her nose
        val q = clampf(((f - 44f) * 96f + (y - 2004f) * 38f) / (96f * 96f + 38f * 38f), 0f, 1f)
        val r = lerp(45f, 33f, q); val m = kotlin.math.sqrt(pow(f - lerp(44f, 134f, q), 2) + pow(y - lerp(2004f, 2042f, q), 2) + pow(z * .90f, 2)) - r
        d = join(d, m, 20f)
        return d
    }

    /** Her head at 25 turns, like [bodyTurns]; her eyes, ears, nose and lips are left to the scene, which moves them. */
    private fun headTurns() {
        val pitch = .12f
        for (i in 0..24) {
            val a = (-90f + 7.5f * i) / 180f * PIF; val c = cosf(a); val s = sinf(a)
            val left = -(180f * c + 84f * kotlin.math.abs(s)).coerceAtLeast(92f); val right = (90f * c + 84f * kotlin.math.abs(s)).coerceAtLeast(92f)
            fun px(f: Float, z: Float) = 580f - f * c + z * s
            fun py(f: Float, y: Float, z: Float) = y + pitch * (f * s + z * c)
            fun seen(f: Float, y: Float, z: Float): Boolean { var q = 5f; while (q < 220f) { if (headSolid(580f - f - q * s, y - pitch * q, z + q * c) < -1.5f) return false; q += 4f }; return true }
            part("headTurn$i", 580f + left, 1880f, right - left, 235f) { k ->
                turned(k, a, 580f + left, 1880f, right - left, 235f, (9000 + 5000 * c).toInt(), 5.5f, pitch, false, ::headSolid, { x, y, gx ->
                    // hair runs back from her nose over the skull and down her cheeks
                    val f = 580f - x; if (f > 60f) floatArrayOf(.9f, .30f, 0f) else floatArrayOf(.8f, -.35f + .95f * smooth(1920f, 1975f, y) + kotlin.math.abs(gx) * .3f, 0f)
                }) { x, y, z, n ->
                    val f = 580f - x; val face = headTone(402f + z, y + pitch * f)
                    // the side of her face: cream along the muzzle and cheek, warming to tan by the ear, grey-brown at her nape
                    var side = mixc(hex(0xf0e8dc), hex(0xe2cfb4), smooth(75f, 25f, f)); side = mixc(side, hex(0xc99a6a), smooth(34f, -26f, f) * .85f)
                    side = mixc(side, hex(0xdccdb6), (1f - smooth(1900f, 1926f, y)) * .7f)
                    side = lit(side, 1.03f - .26f * smooth(2030f, 2078f, y) - .10f * smooth(2004f, 2040f, y) * smooth(70f, 30f, f))
                    val nape = mixc(mixc(hex(0xd8c3a4), hex(0xb98a5c), smooth(1905f, 1950f, y)), black, smooth(2000f, 2060f, y) * .6f)
                    val o = mixc(face, side, smooth(.35f, .85f, kotlin.math.abs(n[2])))
                    mixc(mixc(o, nape, smooth(.15f, .8f, n[0]) * smooth(10f, -40f, f)), nape, smooth(.45f, .95f, -s))
                }
                /** How far out her cheek or lip is at [f], [y]. */
                fun out(f: Float, y: Float): Float { var z = 90f; while (z > 0f && headSolid(580f - f, y, z) > 0f) z -= 1f; return z }
                k.cap = Paint.Cap.ROUND
                if (s > -.75f) for (sd in floatArrayOf(-1f, 1f)) {
                    // the hollow her eye sits in
                    val ez = sd * 36f
                    if (seen(64f, 1967f, ez)) { val w = max(.15f, cosf(kotlin.math.atan2(s, c) - PIF / 2f) * .85f + sd * c * .5f); k.blurred(4f) { k.fs(rgba(48, 34, 28, .42f)); ell(k, px(64f, ez), py(64f, 1967f, ez), 17f * w, 8f); k.fs(rgba(50, 36, 30, .42f)); ell(k, px(76f, sd * 24f), py(76f, 1974f, sd * 24f), 6f * w, 5f) } }
                    // freckles and whiskers
                    val fr = Rnd(6)
                    for (j in 0 until 26) { val f = 92f + fr.f() * 52f; val y = 2024f + fr.f() * 22f; val z = sd * out(f, y); if (seen(f, y, z)) { k.fs(rgba(104, 84, 74, .22f + fr.f() * .26f)); k.dot(px(f, z), py(f, y, z), .8f + fr.f()) } }
                    for (j in 0 until 5) { val f = 126f - j * 5f; val y = 2030f + j * 6f; val z = sd * out(f, y); if (!seen(f, y, z)) continue
                        k.ss(rgba(255, 250, 240, .42f)); k.lw = .9f; k.beginPath(); k.moveTo(px(f, z), py(f, y, z)); k.quadTo(px(f - 14f, z + sd * 30f), py(f, y, z) - 2f + j * 3f, px(f - 34f, z + sd * 46f), py(f, y, z) + 8f + j * 6f); k.stroke() }
                }
                k.cap = Paint.Cap.BUTT
            }
        }
    }

    /** Her body rolling over onto her back, in ten steps of 15 degrees: her side, then her chest and her pale belly. */
    private fun rollTurns() {
        for (i in 0..9) {
            val a = 15f * i / 180f * PIF
            part("roll$i", 316f, 1722f, 532f, 300f) { k ->
                turned(k, 0f, 316f, 1722f, 532f, 300f, 22000, 8f, 0f, false, ::solid, { x, y, gx ->
                    val q = .10f * sinf(x * .02f); val end = smooth(.45f, .85f, kotlin.math.abs(gx)); floatArrayOf(cosf(q) * (1f - end), sinf(q) * (1f - end) + end, .25f)
                }, a + .0001f) { x, y, z, n ->
                    val az = kotlin.math.abs(z)
                    // underneath: a white bib and chest, cream along her sides, and a warm, nearly bare belly between her hind legs
                    var under = mixc(hex(0xf3ede2), hex(0xe6d5bb), smooth(18f, 74f, az + 22f * smooth(470f, 640f, x)))
                    under = mixc(under, hex(0xe6b9a0), .72f * kotlin.math.exp(-pow(inOval(x, z, 664f, 0f, 78f, 44f), 4)))
                    under = mixc(under, hex(0xd2a274), .75f * smooth(44f, 88f, az) * smooth(640f, 720f, x))
                    // a soft line down the middle, and the shadow between her thighs
                    under = mixc(under, hex(0xb59a80), .30f * kotlin.math.exp(-pow(z / 8f, 2))); under = lit(under, 1f - .16f * kotlin.math.exp(-pow(inOval(x, z, 790f, 0f, 60f, 26f), 2)))
                    val side = standTone(x, y).let { if (n[0] < 0f) mixc(it, chestTone(580f + z, y), smooth(.42f, .88f, -n[0])) else mixc(it, rumpTone(580f + z, y), smooth(.42f, .88f, n[0])) }
                    // the light stays above her however she lies
                    val v = n[1] * cosf(a) - n[2] * sinf(a)
                    lit(mixc(side, under, smooth(.12f, .62f, n[1])), 1f - (.02f + .20f * sinf(a)) * v)
                }
            }
        }
    }

    /** A leg held up in the air as she lies on her back, fading into her at the hip: [up] is where it goes and how wide it is, from there to the top. */
    private fun upL(name: String, paw: Int, vararg up: FloatArray) {
        val top = up.last(); val y0 = top[1] - 62f; val h = up[0][1] + 24f - y0
        val l = part(name, 500f, y0, 160f, h) { k ->
            val leg = path {
                moveTo(up[0][0] - up[0][2], up[0][1] + 20f); lineTo(up[0][0] - up[0][2], up[0][1])
                for (i in 1 until up.size) { val a = up[i - 1]; val b = up[i]; val my = (a[1] + b[1]) / 2; bezTo(a[0] - a[2], my, b[0] - b[2], my, b[0] - b[2], b[1]) }
                bezTo(top[0] - top[2], top[1] - top[2] * 1.25f, top[0] + top[2], top[1] - top[2] * 1.25f, top[0] + top[2], top[1])
                for (i in up.size - 2 downTo 0) { val a = up[i + 1]; val b = up[i]; val my = (a[1] + b[1]) / 2; bezTo(a[0] + a[2], my, b[0] + b[2], my, b[0] + b[2], b[1]) }
                lineTo(up[0][0] + up[0][2], up[0][1] + 20f); close()
            }
            coat(k, leg, 4200, name.length * 5 + paw, 6f, { _, _ -> 1.5f }) { x, y ->
                var i = 1; while (i < up.size - 1 && y < up[i][1]) i++
                val a = up[i - 1]; val b = up[i]; val q = clampf((y - a[1]) / (b[1] - a[1]), 0f, 1f); val across = clampf((x - lerp(a[0], b[0], q)) / lerp(a[2], b[2], q), -1f, 1f)
                lit(mixc(mixc(hex(0xe6d3b6), gold, .5f * across * across), hex(0xf0e8db), smooth(up[0][1], top[1], y)), 1.05f + .06f * across - .24f * across * across)
            }
            val tx = top[0]; val ty = top[1]
            if (paw == 2) { // the sole of a hind foot, with its pads
                val p = path { moveTo(tx - 17f, ty + 16f); bezTo(tx - 24f, ty - 6f, tx - 25f, ty - 36f, tx, ty - 40f); bezTo(tx + 25f, ty - 36f, tx + 24f, ty - 6f, tx + 17f, ty + 16f); quadTo(tx, ty + 24f, tx - 17f, ty + 16f); close() }
                coat(k, p, 1500, 5, 5f, { _, _ -> -1.57f }) { x, _ -> lit(hex(0xf0e8db), 1.03f - .22f * pow((x - tx) / 24f, 2)) }
                fun pad(q: SPath) { k.blurred(2f) { k.fs(rgba(70, 48, 40, .45f)); k.fill(q) }; k.fs(k.lin(0f, ty - 40f, 0f, ty + 4f, 0f to hex(0x7a5a52), 1f to hex(0x4c3835))); k.fill(q) }
                pad(path { moveTo(tx, ty - 17f); bezTo(tx + 9f, ty - 17f, tx + 14f, ty - 5f, tx + 11f, ty); quadTo(tx, ty + 5f, tx - 11f, ty); bezTo(tx - 14f, ty - 5f, tx - 9f, ty - 17f, tx, ty - 17f); close() })
                pad(oval(tx - 15f, ty - 17f, 4.4f, 6.4f, -.3f)); pad(oval(tx - 6f, ty - 27f, 4.6f, 7f, -.1f)); pad(oval(tx + 6f, ty - 27f, 4.6f, 7f, .1f)); pad(oval(tx + 15f, ty - 17f, 4.4f, 6.4f, .3f))
            }
        }.first.bmp
        val px = IntArray(l.width * l.height); l.getPixels(px, 0, l.width, 0, 0, l.width, l.height)
        for (p in px.indices) { val y = y0 + (p / l.width) / 1.3f; val f = 1f - smooth(up[0][1] - 26f, up[0][1] + 14f, y); px[p] = (((px[p] ushr 24) * f).toInt() shl 24) or (px[p] and 0xffffff) }
        l.setPixels(px, 0, l.width, 0, 0, l.width, l.height)
    }

    /**
     * A front leg folded on her chest as she lies on her back: from the elbow at the bottom up to the wrist, and the paw
     * curled right over and hanging limp, the way a dog lies when it trusts you entirely.
     */
    private fun curlL() { val l = part("upFore", 520f, 1925f, 120f, 140f) { k ->
        val arm = path { moveTo(556f, 2030f); bezTo(552f, 2008f, 558f, 1984f, 562f, 1966f); bezTo(566f, 1948f, 596f, 1948f, 599f, 1966f); bezTo(602f, 1986f, 612f, 2008f, 607f, 2030f); bezTo(602f, 2052f, 562f, 2052f, 556f, 2030f); close() }
        k.blurred(7f) { k.fs(rgba(84, 58, 38, .50f)); k.saved { k.translate(3f, 5f); k.fill(arm) } }
        coat(k, arm, 4200, 41, 6f, { x, _ -> 1.57f + (x - 580f) * .012f }) { x, y ->
            val across = clampf((x - 580f) / 26f, -1f, 1f)
            lit(mixc(gold, hex(0xeadbc4), smooth(2022f, 1962f, y)), 1.06f - .26f * across * across - .14f * smooth(2024f, 2046f, y))
        }
        // the paw, bent back over from the wrist
        val paw = path { moveTo(561f, 1964f); bezTo(560f, 1940f, 600f, 1940f, 600f, 1964f); bezTo(607f, 1978f, 607f, 1996f, 599f, 2005f); bezTo(592f, 2012f, 570f, 2012f, 563f, 2005f); bezTo(554f, 1996f, 554f, 1978f, 561f, 1964f); close() }
        k.blurred(6f) { k.fs(rgba(74, 50, 34, .60f)); k.saved { k.translate(1f, 7f); k.fill(paw) } }
        coat(k, paw, 2000, 43, 5f, { x, _ -> 1.57f - (x - 580f) * .008f }) { x, y -> lit(hex(0xf3ece0), 1.06f - .18f * pow((x - 580.5f) / 25f, 2) - .16f * smooth(1990f, 2010f, y)) }
        for (i in -1..1) k.blurred(1.4f) { k.ss(rgba(96, 70, 50, .62f)); k.lw = 2.8f; k.line(580.5f + i * 9.5f, 1990f, 580.5f + i * 10.5f, 2007f) }
        for (i in 0..3) { k.fs(rgba(62, 46, 38, .85f)); ell(k, 564.5f + i * 10.6f, 2008f - (if (i == 0 || i == 3) 3.5f else 0f), 2.3f, 3.6f) }
    }.first.bmp
        // the elbow is tucked in against her ribs, and melts into them
        val px = IntArray(l.width * l.height); l.getPixels(px, 0, l.width, 0, 0, l.width, l.height)
        for (p in px.indices) { val f = 1f - smooth(2008f, 2046f, 1925f + (p / l.width) / 1.3f); px[p] = (((px[p] ushr 24) * f).toInt() shl 24) or (px[p] and 0xffffff) }
        l.setPixels(px, 0, l.width, 0, 0, l.width, l.height)
    }

    /** A leg on its own at five turns, its top fading into whatever it hangs from. Its hip is at x 580. */
    private fun legTurns(name: String, vararg pts: FloatArray) {
        val foot = pts.last()
        fun leg(x: Float, y: Float, z: Float): Float {
            var m = 9f
            for (i in 1 until pts.size) {
                val a = pts[i - 1]; val b = pts[i]; val q = clampf(((x - a[0]) * (b[0] - a[0]) + (y - a[1]) * (b[1] - a[1])) / (pow(b[0] - a[0], 2) + pow(b[1] - a[1], 2)), 0f, 1f)
                m = kotlin.math.min(m, hypot(hypot(x - lerp(a[0], b[0], q), y - lerp(a[1], b[1], q)), z * 1.12f) / lerp(a[2], b[2], ease(q)) - 1f)
            }
            return kotlin.math.min(m, hypot(hypot((x - foot[0] + 11f) / 30f, (y - foot[1] - 5f) / 15f), z / 22f) - 1f)
        }
        val y0 = pts[0][1] - 40f; val h = foot[1] + 35f - y0
        for (i in 0..4) {
            val l = part("$name$i", 500f, y0, 160f, h) { k ->
                turned(k, (-90f + 45f * i) / 180f * PIF, 500f, y0, 160f, h, 3600, 6f, .10f, true, ::leg, { _, _, _ -> floatArrayOf(0f, 1f, 0f) }) { _, y, _, n ->
                    lit(mixc(gold, hex(0xe9dfd0), smooth(.15f, .85f, (y - pts[0][1]) / (foot[1] - pts[0][1]))), (.80f + .24f * kotlin.math.abs(n[2]) + .06f * -n[1]) * (1f - .22f * smooth(foot[1] + 6f, foot[1] + 20f, y)))
                }
                val a = (-90f + 45f * i) / 180f * PIF; val fx = 580f + (foot[0] - 580f - 26f) * cosf(a)
                if (i >= 1) for (q in -1..1) k.blurred(1.3f) { k.ss(rgba(96, 70, 50, .55f)); k.lw = 2.6f; val x = fx + q * (6f + 3.5f * max(0f, sinf(a))); k.line(x + 2f * cosf(a), foot[1] + 4f + 2.4f * sinf(a), x, foot[1] + 16f + 2.4f * sinf(a)) }
            }.first.bmp
            val px = IntArray(l.width * l.height); l.getPixels(px, 0, l.width, 0, 0, l.width, l.height)
            for (p in px.indices) { val y = y0 + (p / l.width) / 1.3f; val f = smooth(pts[0][1] - 6f, pts[0][1] + 52f, y); px[p] = (((px[p] ushr 24) * f).toInt() shl 24) or (px[p] and 0xffffff) }
            l.setPixels(px, 0, l.width, 0, 0, l.width, l.height)
        }
    }

    /** Her neck, stretched out over the edge of the bed toward her ball. */
    private fun reachL() = part("reach", 215f, 1880f, 290f, 290f) { k ->
        val neck = path { moveTo(392f, 1902f); bezTo(330f, 1936f, 268f, 1990f, 236f, 2064f); quadTo(262f, 2140f, 330f, 2142f); bezTo(376f, 2100f, 432f, 2070f, 476f, 2040f); bezTo(500f, 1980f, 462f, 1900f, 392f, 1902f); close() }
        k.blurred(9f) { k.fs(rgba(40, 26, 16, .40f)); k.saved { k.translate(6f, 12f); k.clip(frontP); k.fill(neck) } }
        coat(k, neck, 9000, 41, 8f, { _, _ -> 2.35f }) { x, y ->
            val along = clampf(((430f - x) * .70f + (y - 1960f) * .71f) / 200f, 0f, 1f); val across = ((x - 430f) * .71f + (y - 1960f) * .70f) / 80f
            val c = lit(mixc(gold, cream, smooth(.15f, .9f, across)), 1.02f - .26f * smooth(.2f, 1.1f, kotlin.math.abs(across)))
            mixc(bodyTone(x, y), c, smooth(.08f, .42f, along))
        }
    }

    /** Her shade on the blanket while she stands over it. */
    private fun shadeL() = part("shade", 300f, 1960f, 560f, 140f) { k -> k.blurred(16f) { k.fs(rgba(30, 18, 10, .62f)); ell(k, 580f, 2036f, 230f, 26f) } }

    // ---- her head: a broad domed skull, a square senior's muzzle, ears hung low at the sides ----

    private val headP = path {
        moveTo(402f, 1899f); bezTo(446f, 1897f, 474f, 1916f, 477f, 1954f); bezTo(479f, 1982f, 464f, 2000f, 452f, 2016f)
        bezTo(446f, 2030f, 445f, 2052f, 440f, 2070f); bezTo(434f, 2090f, 420f, 2098f, 402f, 2098f); bezTo(384f, 2098f, 370f, 2090f, 364f, 2070f)
        bezTo(359f, 2052f, 358f, 2030f, 352f, 2016f); bezTo(340f, 2000f, 325f, 1982f, 327f, 1954f); bezTo(330f, 1916f, 358f, 1897f, 402f, 1899f); close()
    }

    private fun headTone(x: Float, y: Float): Int {
        val dx = kotlin.math.abs(x - 402f)
        fun near(cx: Float, cy: Float, rx: Float, ry: Float) = kotlin.math.exp(-pow(inOval(dx, y, cx, cy, rx, ry), 2))
        val pale = hex(0xe9dfd0)
        // a greying crown, tan over the brows and temples
        var c = mixc(pale, hex(0xc99a6a), clampf(near(38f, 1931f, 32f, 24f) * .62f + near(66f, 1965f, 14f, 34f) * .55f, 0f, .7f))
        c = mixc(c, hex(0xd8c9b4), (1f - smooth(1898f, 1918f, y)) * .65f)
        // the tan mark that runs down between her eyes, darkest at its heart
        c = mixc(c, hex(0xa8703f), near(0f, 1946f, 10f, 32f) * .42f)
        c = mixc(c, hex(0x6d4a34), near(0f, 1932f, 3.4f, 20f) * .62f)
        // white brows and cheeks
        c = mixc(c, hex(0xf6f1e8), clampf(near(33f, 1957f, 17f, 7f) * 1.1f, 0f, .95f))
        c = mixc(c, hex(0xf2ebe0), near(38f, 2004f, 26f, 18f) * .8f)
        val muzzle = 1f - smooth(.8f, 1.2f, inOval(x, y, 402f, 2052f, 48f, 52f))
        c = mixc(c, hex(0xeee6da), muzzle * .9f)
        // the grey smudge above her nose
        c = mixc(c, hex(0x6b5f59), clampf(near(9f, 2006f, 9f, 13f) * .62f + near(0f, 1992f, 7f, 16f) * .22f, 0f, .7f))
        var m = 1.07f - .20f * smooth(38f, 74f, dx)
        m *= .86f + .14f * smooth(1896f, 1912f, y)
        // the eyes sit back, the bridge of her nose stands forward, her cheeks fall away from it
        m *= 1f - .20f * near(35f, 1974f, 20f, 12f)
        m *= 1f - .20f * near(28f, 2016f, 9f, 24f)
        m *= 1f + .05f * near(0f, 1990f, 11f, 40f)
        m *= 1f - .18f * smooth(30f, 44f, dx) * smooth(2015f, 2035f, y)
        m *= 1f - .34f * smooth(2070f, 2099f, y)
        m *= 1f + .06f * smooth(402f, 470f, x)
        return lit(c, m)
    }

    private fun headL() = part("head", 305f, 1870f, 195f, 245f) { k ->
        coat(k, headP, 15000, 14, 5.5f, { x, y ->
            // hair parts at the nose: up and back over the skull, out over the cheeks, down the muzzle's sides
            val a = kotlin.math.atan2(y - 2028f, x - 401f)
            if (y < 1945f) lerp(a, if (x < 401f) -2.6f else -.55f, smooth(1945f, 1905f, y) * .85f) else if (y < 2028f) a else 1.57f - (x - 401f) * .012f
        }, { x, y, u -> // white hairs through the tan, dark ones over the brow
            if (y < 1960f && u < .20f) hex(0xeee6da) else if (y < 1950f && u > .94f) hex(0x6d5a4c) else null
        }, ::headTone)
        // her eyes are lined in black, smudged at the inner corners
        k.saved { k.clip(headP); for (sd in floatArrayOf(-1f, 1f)) {
            k.blurred(4f) { k.fs(rgba(48, 34, 28, .46f)); ell(k, 402f + sd * 35f, 1975f, 17f, 8f, sd * .12f); k.fs(rgba(50, 36, 30, .5f)); ell(k, 402f + sd * 21f, 1981f, 6f, 5f, sd * .7f) }
            k.blurred(3f) { k.fs(rgba(70, 54, 46, .4f)); ell(k, 402f + sd * 24f, 1950f, 5f, 2.6f, sd * .4f) }
        } }
        k.saved {
            k.clip(headP)
            // freckles, in loose rows where her whiskers grow
            val fr = Rnd(5)
            for (i in 0 until 44) {
                val sd = if (i % 2 == 1) 1f else -1f
                k.fs(rgba(104, 84, 74, .24f + fr.f() * .26f)); k.dot(402f + sd * (18f + fr.f() * 22f), 2042f + fr.f() * 26f, .8f + fr.f() * 1.1f)
            }
            k.fs(rgba(120, 92, 74, .28f)); for (i in 0 until 16) k.dot(388f + fr.f() * 26f, 1935f + fr.f() * 74f, .8f + fr.f())
        }
        // the lips: two soft folds meeting under her nose
        k.cap = Paint.Cap.ROUND
        val lips: () -> Unit = { k.beginPath(); k.moveTo(402f, 2058f); k.lineTo(402f, 2074f); k.quadTo(390f, 2084f, 367f, 2068f); k.moveTo(402f, 2074f); k.quadTo(414f, 2084f, 437f, 2068f); k.stroke() }
        k.blurred(3f) { k.ss(rgba(70, 50, 42, .5f)); k.lw = 5f; lips() }
        k.ss(rgba(50, 34, 30, .8f)); k.lw = 2f; lips()
        k.saved { k.translate(402f, 2036f); k.scale(.90f, .96f); k.translate(-401f, -2034f); nose(k) }
        // whiskers
        for (sd in floatArrayOf(-1f, 1f)) for (i in 0 until 5) {
            k.ss(rgba(255, 250, 240, .42f)); k.lw = .9f; k.beginPath()
            val y0 = 2042f + i * 8f; k.moveTo(401f + sd * 34f, y0); k.quadTo(401f + sd * 66f, y0 - 2f + i * 3f, 401f + sd * (84f - i * 4f), y0 + 6f + i * 7f); k.stroke()
        }
        k.cap = Paint.Cap.BUTT
    }

    private fun nose(k: Sk) {
        val n = path {
            moveTo(401f, 2016f); bezTo(420f, 2015f, 430f, 2023f, 429f, 2034f); bezTo(428f, 2046f, 414f, 2052f, 407f, 2056f); quadTo(401f, 2059f, 395f, 2056f)
            bezTo(388f, 2052f, 374f, 2046f, 373f, 2034f); bezTo(372f, 2023f, 382f, 2015f, 401f, 2016f); close()
        }
        k.blurred(4f) { k.fs(rgba(70, 48, 38, .45f)); k.saved { k.translate(0f, 4f); k.fill(n) } }
        k.fs(k.lin(0f, 2014f, 0f, 2058f, 0f to hex(0x57494a), .35f to hex(0x2c2323), 1f to hex(0x120d0d))); k.fill(n)
        k.saved {
            k.clip(n)
            val r = Rnd(9); repeat(260) { k.fs(rgba(255, 240, 235, .05f + .07f * r.f())); k.dot(372f + r.f() * 58f, 2015f + r.f() * 42f, 1.1f) }
            k.fs(hex(0x050303))
            for (sd in floatArrayOf(-1f, 1f)) { k.fill(oval(401f + sd * 14f, 2038f, 6.4f, 5f, sd * .5f)); k.ss(hex(0x050303)); k.lw = 2.6f; k.beginPath(); k.moveTo(401f + sd * 18f, 2040f); k.quadTo(401f + sd * 26f, 2042f, 401f + sd * 27f, 2036f); k.stroke() }
            k.ss(rgba(0, 0, 0, .6f)); k.lw = 1.8f; k.line(401f, 2040f, 401f, 2058f)
            k.blurred(2.5f) { k.fs(rgba(255, 246, 240, .62f)); ell(k, 404f, 2023f, 13f, 3.6f, .05f) }
        }
    }

    private val earNearP = path { moveTo(358f, 1912f); bezTo(338f, 1902f, 316f, 1914f, 306f, 1942f); bezTo(295f, 1974f, 285f, 2010f, 292f, 2036f); bezTo(298f, 2056f, 320f, 2056f, 332f, 2036f); bezTo(343f, 2016f, 341f, 1986f, 342f, 1964f); bezTo(343f, 1942f, 354f, 1932f, 358f, 1912f); close() }
    private val earFarP = path { moveTo(446f, 1912f); bezTo(466f, 1902f, 488f, 1914f, 498f, 1942f); bezTo(509f, 1974f, 519f, 2008f, 512f, 2034f); bezTo(506f, 2054f, 484f, 2054f, 472f, 2034f); bezTo(461f, 2014f, 463f, 1986f, 462f, 1964f); bezTo(461f, 1942f, 450f, 1932f, 446f, 1912f); close() }

    private fun earL(name: String, ear: SPath, x0: Float, near: Boolean) = part(name, x0, 1885f, 110f, 235f) { k ->
        val mid = if (near) 312f else 492f
        k.blurred(7f) { k.fs(rgba(60, 38, 22, .38f)); k.saved { k.translate(if (near) 6f else -5f, 5f); k.fill(ear) } }
        coat(k, ear, 6500, if (near) 17 else 13, 6f, { x, y -> 1.57f + (if (near) .22f else -.22f) * (1f - smooth(1930f, 2050f, y)) * 1.6f + (x - mid) * .004f }) { x, y ->
            // velvet: chocolate at the fold and the back, paler and greyer along the edge by her cheek
            val u = clampf(((if (near) x - 292f else 512f - x) + (y - 1960f) * .10f) / 48f, 0f, 1f)
            var c = mixc(hex(0x6e4a34), hex(0xa27a5c), smooth(.12f, .62f, u))
            c = mixc(c, hex(0xd6bfa8), smooth(.70f, 1f, u) * smooth(1935f, 1975f, y) * .8f)
            c = mixc(c, hex(0xd2b797), (1f - smooth(1908f, 1938f, y)) * .7f)
            // a soft fold where it turns over, and light along it
            val fold = kotlin.math.exp(-pow((u - .42f) / .16f, 2))
            lit(c, (if (near) .96f else 1.08f) * (.92f + .22f * fold) * (1f - .22f * smooth(2010f, 2056f, y)))
        }
    }

    override fun draw(k: Sk, t: Float) {
        made["back"] = cached("back", SW, SH) { back(it) } to floatArrayOf(0f, 0f, SW, SH)
        bodyL(); neckL(); frontL(); drapeL(); tailL(); headL()
        pawL("hpaw", 596f, 2098f, 50f, 19f, gold); pawL("paw1", 322f, 2104f, 46f, 24f, cream); pawL("paw2", 482f, 2116f, 46f, 24f, cream)
        legL("leg1", 356f, 2056f, 330f, 2100f); legL("leg2", 452f, 2060f, 474f, 2112f)
        shankL(); bendL()
        earL("earFar", earFarP, 436f, false); earL("earNear", earNearP, 256f, true)
        shadeL(); tailUpL(); standL(); ballL(); reachL(); bodyTurns(); headTurns(); rollTurns()
        curlL()
        upL("upThigh", 0, floatArrayOf(580f, 2050f, 46f), floatArrayOf(580f, 2010f, 36f), floatArrayOf(580f, 1984f, 23f))
        upL("upShank", 2, floatArrayOf(580f, 2050f, 21f), floatArrayOf(580f, 2010f, 16f), floatArrayOf(580f, 1984f, 15f))
        legTurns("foreTurn", floatArrayOf(580f, 1936f, 38f), floatArrayOf(590f, 2000f, 25f), floatArrayOf(572f, 2048f, 20f))
        legTurns("hindTurn", floatArrayOf(580f, 1916f, 54f), floatArrayOf(610f, 1994f, 25f), floatArrayOf(582f, 2050f, 19f))
        limbL("hindFar", .74f, floatArrayOf(700f, 1926f, 40f), floatArrayOf(716f, 1988f, 21f), floatArrayOf(694f, 2032f, 17f))
        limbL("foreFar", .78f, floatArrayOf(484f, 1940f, 36f), floatArrayOf(490f, 1994f, 23f), floatArrayOf(476f, 2038f, 19f))
        limbL("hindNear", 1f, floatArrayOf(760f, 1916f, 60f), floatArrayOf(790f, 1994f, 25f), floatArrayOf(762f, 2050f, 19f))
        limbL("foreNear", 1f, floatArrayOf(416f, 1936f, 44f), floatArrayOf(428f, 2000f, 25f), floatArrayOf(406f, 2048f, 21f))
    }
}
