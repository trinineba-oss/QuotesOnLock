package com.trinineba.quotesonlock

import android.graphics.BitmapShader
import android.graphics.ComposeShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow

/**
 * Discover's own place: a library without end, seen from its floor. Its two galleries of books wind upward and inward,
 * and near the top the shelves let go of their books and become the arms of a galaxy. Light streams along the arms,
 * loose books rise to join it, and one small person stands on a ledge with a lantern, looking up. Drawn in mockup units
 * (300 x 650, see SketchMotionKit.kt); everything low down is only shelves in shade.
 */
internal class CosmicLibraryScene : SketchScene() {
    override val still = 9f

    private val hues = intArrayOf(0x9a4434, 0x2f6468, 0xb9823c, 0x5b4680, 0x71824c, 0xb05c40, 0x2d5078, 0xcfa862, 0x6a3546, 0x3d5fa0)

    override fun draw(k: Sk, t: Float) = k.saved {
        k.scale(MOCK)
        // the tower stands still and is painted at the screen's own size: showing it is a plain copy
        k.draw(tower(), 0f, 0f, MW, MH)
        wave(k, t)
        k.saved {
            k.translate(CX, CY); k.scale(NEAR); k.translate(-CX, -CY)
            beams(k, t)
            wanderers(k, t)
            stream(k, t)
            rising(k, t)
            glints(k, t)
        }
        ledge(k, t)
    }

    /** How far out the arm is at angle [th] (it grows by [TURN] with every turn). */
    private fun rad(th: Float) = exp(th * GROW)
    private fun ang(r: Float) = ln(r) / GROW

    /** 0 where all is stars, 1 where all is library. */
    private fun wood(r: Float) = sstep(46f, 92f, r)

    private fun quad(g: Sk, a0: Float, a1: Float, q0: Float, q1: Float, turn: Float) {
        val r0 = rad(a0); val r1 = rad(a1); val c0 = cosf(a0 + turn); val s0 = sinf(a0 + turn); val c1 = cosf(a1 + turn); val s1 = sinf(a1 + turn)
        g.beginPath(); g.moveTo(CX + c0 * r0 * q0, CY + s0 * r0 * q0); g.lineTo(CX + c0 * r0 * q1, CY + s0 * r0 * q1)
        g.lineTo(CX + c1 * r1 * q1, CY + s1 * r1 * q1); g.lineTo(CX + c1 * r1 * q0, CY + s1 * r1 * q0); g.closePath()
    }

    /** The library; [bright] is the same shelves with the light on them, shown only where the wave of light passes. */
    private fun tower(bright: Boolean = false): Layer = cached(if (bright) "bright" else "tower", MW, MH, MOCK * (if (bright) .5f else 1f)) { g ->
        g.save(); g.translate(CX, CY); g.scale(NEAR); g.translate(-CX, -CY)
        g.fs(g.rad(CX, CY, 0f, 150f, 0f to hex(0x2b2154), .4f to hex(0x120f30), .7f to hex(0x0c0a1c), 1f to hex(0x0d0810))); g.fillRect(0f, 0f, MW, MH)
        val r = Rnd(31)
        for (i in 0 until 700) { val d = 100f * r.f().pow(.6f); val a = r.f() * TAU; val b = r.f().pow(4f); g.fs(hexa(if (i % 3 == 0) 0xffe4c0 else 0xdce6ff, (.2f + .7f * b) * (1f - wood(d)))); g.dot(CX + cosf(a) * d, CY + sinf(a) * d, .2f + .4f * b) }
        galaxy(g, r)
        val th0 = ang(44f); val th1 = ang(560f)
        for (arm in 0..1) {
            val turn = arm * PIF
            var a = th0; var i = 0
            while (a < th1) {
                val rr = rad(a)
                val w = .019f + .020f * hash1(i * 3.3f + arm * 91f)
                val a1 = a + w; val wd = wood(rr)
                // galaxy light falls on what is near the top; further down only the lamps reach
                val near = 1f - sstep(60f, 330f, rr)
                val lit = if (bright) 1f else .17f + .83f * near.pow(1.25f)
                if (wd > .01f) {
                    quad(g, a, a1 + .004f, 1f, SPLIT + .01f, turn); g.fs(hexa(mixRgb(0x0d0709, 0x2b1a20, near), wd)); g.fill()
                    quad(g, a, a1 + .004f, SPLIT, GAP, turn); g.fs(hexa(mixRgb(0x140c0a, 0x6a4430, lit * .9f), wd)); g.fill()
                    quad(g, a, a1 + .004f, SPLIT, SPLIT + .012f, turn); g.fs(hexa(mixRgb(0x4a2e18, 0xffe0a4, lit), wd)); g.fill()
                    quad(g, a, a1 + .004f, GAP - .012f, GAP, turn); g.fs(hexa(mixRgb(0x3a2412, 0xc79a6c, lit), wd * .6f)); g.fill()
                }
                val post = fmod(a, .62f) < w
                if (post) { if (wd > .01f) { quad(g, a, a1, 1.0f, SPLIT, turn); g.fs(hexa(mixRgb(0x1c0f0b, 0x855535, lit), wd)); g.fill() } }
                else if (hash1(i * 7.9f + arm * 13f) < .95f && hash1(i * 4.1f + arm * 37f) < .25f + .75f * sstep(48f, 98f, rr)) {
                    val top = 1.03f + .10f * hash1(i * 5.1f + arm)
                    val hue = hues[(hash1(i * 1.7f + arm * 5f) * hues.size).toInt().coerceIn(0, hues.size - 1)]
                    // one here and there is pulled out a little, or leans on its neighbour
                    val out = if (hash1(i * 6.7f + arm * 3f) > .93f) .035f else 0f
                    // the last books before the stars are already half light
                    val c = mixRgb(mixRgb(hue, 0xb9b4ff, .13f * near), 0xfff0d0, max(.55f * (1f - wd), if (bright) .38f else 0f))
                    val m = (a + a1) / 2f + turn; val cx = CX + cosf(m) * rr; val cy = CY + sinf(m) * rr
                    val ex = CX + cosf(m) * rr * SPLIT; val ey = CY + sinf(m) * rr * SPLIT
                    quad(g, a, a1 - w * .1f, top - out, SPLIT, turn)
                    val v = .35f + .65f * wd
                    g.fs(g.lin(cx, cy, ex, ey, 0f to hexa(mixRgb(0x0e0808, c, lit), v), 1f to hexa(mixRgb(0x0e0808, c, lit * .42f), v))); g.fill()
                    // round spines: a lit side and a shaded one; and the pages' pale top edge, turned to the light
                    quad(g, a + w * .10f, a + w * .30f, top - out, SPLIT, turn); g.fs(hexa(0xfff0dc, .13f * lit * v)); g.fill()
                    quad(g, a1 - w * .32f, a1 - w * .1f, top - out, SPLIT, turn); g.fs(hexa(0x08040a, .34f * v)); g.fill()
                    quad(g, a + w * .06f, a1 - w * .14f, top - out - .006f, top - out + .006f, turn); g.fs(hexa(mixRgb(0xf4dcb0, 0xcfc6ff, .4f * near), .75f * lit * v)); g.fill()
                    if (hash1(i * 2.9f) > .5f) for (q in floatArrayOf(.24f, .78f)) { val z = lerp(top, SPLIT, q); quad(g, a + w * .12f, a1 - w * .24f, z, z + .008f, turn); g.fs(hexa(0xf6d692, .5f * lit * v)); g.fill() }
                }
                // the shelf above throws its shadow on the books' feet
                if (wd > .01f) { quad(g, a, a1 + .004f, SPLIT - .035f, SPLIT, turn); g.fs(hexa(0x070308, .42f * wd)); g.fill() }
                // the gallery's underside: sunk panels edged in gold, and a bracket under every upright
                if (wd > .01f) {
                    val cell = fmod(a, .124f) / .124f
                    if (cell > .14f && cell < .86f) { quad(g, a, a1 + .003f, SPLIT + .035f, GAP - .035f, turn); g.fs(hexa(mixRgb(0x0d0709, 0x43291f, lit), .8f * wd)); g.fill(); quad(g, a, a1 + .003f, SPLIT + .035f, SPLIT + .042f, turn); g.fs(hexa(0x060307, .6f * wd)); g.fill(); quad(g, a, a1 + .003f, GAP - .042f, GAP - .035f, turn); g.fs(hexa(0xffd08a, .55f * lit * wd)); g.fill() }
                    if (post) { quad(g, a - w * .3f, a1 + w * .3f, SPLIT, GAP, turn); g.fs(hexa(mixRgb(0x22130d, 0xa9713f, lit), wd)); g.fill(); quad(g, a - w * .1f, a + w * .15f, SPLIT, GAP, turn); g.fs(hexa(0xffe0a6, .6f * lit * wd)); g.fill() }
                }
                // rail posts along the gallery
                if (wd > .01f) { quad(g, a, a + .005f, SPLIT - .03f, SPLIT + .012f, turn); g.fs(hexa(mixRgb(0x3a2412, 0xffdc9e, lit), .8f * wd)); g.fill() }
                a = a1; i++
            }
            for (q in 0 until 9) ladder(g, ang(96f) + 1.15f + q * 2.47f, turn, bright)
            // lamps on the galleries: the library's own stars
            var l = th0 + .8f; var n = 0
            while (l < th1) { val rr = rad(l) * (SPLIT + .10f); val x = CX + cosf(l + turn) * rr; val y = CY + sinf(l + turn) * rr; val s = (rr / 90f).coerceIn(.5f, 2.6f)
                glowAt(g, x, y, 24f * s, 0xffb35c, .34f * wood(rr)); glowAt(g, x, y, 6f * s, 0xffe3a6, .85f * wood(rr)); g.fs(hexa(0xfff4d6, wood(rr))); g.dot(x, y, .8f * s); l += .62f * 1.5f; n++ }
        }
        if (!bright) crumbs(g, r)
        g.op = Op.SCREEN; glowAt(g, CX, CY, 190f, 0x7d68e8, .25f); glowAt(g, CX, CY, 105f, 0xffb67a, .26f); g.op = Op.OVER
        g.restore()
        shade(g)
    }

    private fun ladder(g: Sk, a: Float, turn: Float, bright: Boolean) {
        val rr = rad(a); if (rr > 420f) return
        val near = if (bright) 1f else 1f - sstep(60f, 330f, rr); val o = .030f
        g.ss(hex(mixRgb(0x4a2d16, 0xf0bd78, .2f + .8f * near))); g.lw = rr * .009f; g.cap = Paint.Cap.ROUND
        fun x(q: Float, d: Float) = CX + cosf(a + turn + d) * rr * q
        fun y(q: Float, d: Float) = CY + sinf(a + turn + d) * rr * q
        for (d in floatArrayOf(-o, o)) g.line(x(1.0f, d * .9f + .03f), y(1.0f, d * .9f + .03f), x(1.31f, d - .02f), y(1.31f, d - .02f))
        for (n in 0..8) { val u = n / 8f; val q = lerp(1.03f, 1.28f, u); val l = lerp(.03f, -.02f, u); g.line(x(q, l - o), y(q, l - o), x(q, l + o), y(q, l + o)) }
    }

    /** Where the shelves let go: books, then scraps of them, then sparks, drawn out along the arms. */
    private fun crumbs(g: Sk, r: Rnd) {
        for (i in 0 until 420) {
            val u = r.f(); val rr = lerp(96f, 40f, u.pow(.8f)); val arm = i % 2
            val a = ang(rr) + arm * PIF + (r.f() - .5f) * .55f
            val q = lerp(1.04f, 1.24f, r.f()); val x = CX + cosf(a) * rr * q; val y = CY + sinf(a) * rr * q
            val s = lerp(1.9f, .35f, u) * (.6f + .7f * r.f())
            val c = mixRgb(hues[(r.f() * hues.size).toInt().coerceIn(0, hues.size - 1)], 0xfff2d6, .35f + .65f * u)
            if (i % 5 == 0) glowAt(g, x, y, 3f + s, 0xffd9a4, .45f)
            g.saved { g.translate(x, y); g.rotate(a + PIF / 2f + (r.f() - .5f) * (.4f + 3f * u)); g.fs(hexa(c, .55f + .4f * r.f())); g.fillRect(-s * .45f, -s, s * .9f, s * 2f); if (s > 1f) { g.fs(hexa(0xfff6e0, .8f)); g.fillRect(s * .25f, -s * .9f, s * .2f, s * 1.8f) } }
        }
    }

    /** The arms carried on past the last shelf: gas, dust and stars on the same spiral. */
    private fun galaxy(g: Sk, r: Rnd) {
        fun g4() = r.f() + r.f() + r.f() + r.f() - 2f
        fun put(rr: Float, off: Float, arm: Int): FloatArray { val a = ang(rr) + off + arm * PIF; return floatArrayOf(CX + cosf(a) * rr * 1.13f, CY + sinf(a) * rr * 1.13f) }
        for (i in 0 until 1300) { val u = r.f().pow(.7f); val rr = 5f + 88f * u; val p = put(rr, g4() * .33f, i % 2)
            val c = if (u < .25f) 0xffc286 else if (r.f() < .25f) 0xf083ac else if (r.f() < .5f) 0x6b95f5 else 0x9279ee
            glowAt(g, p[0], p[1], 3.5f + 8f * r.f() * (.4f + u), c, .17f * (1f - sstep(.62f, 1f, u))) }
        for (i in 0 until 560) { val rr = 13f + 62f * r.f(); val p = put(rr, .92f + g4() * .16f, i % 2); glowAt(g, p[0], p[1], 2.5f + rr * .07f, 0x0b0822, .30f) }
        for (i in 0 until 6800) { val u = r.f().pow(.62f); val rr = 3f + 92f * u; val b = r.f().pow(5f); val p = put(rr, if (r.f() < .2f) r.f() * TAU else g4() * .33f, i % 2)
            g.fs(hexa(if (u < .3f) 0xffe6bc else if (r.f() < .55f) 0xd5e2ff else if (r.f() < .6f) 0xffffff else 0xffcfe0, (.28f + .7f * b) * (1f - sstep(.7f, 1f, u)))); g.dot(p[0], p[1], .2f + .5f * b) }
        for (i in 0 until 26) { val p = put(20f + 55f * r.f(), g4() * .25f, i % 2); glowAt(g, p[0], p[1], 3.6f, if (i % 3 == 0) 0xff9dc0 else 0xa9c8ff, .7f); g.fs(hexa(0xffffff, .95f)); g.dot(p[0], p[1], .6f) }
        glowAt(g, CX, CY, 34f, 0xffb56c, .5f); glowAt(g, CX, CY, 21f, 0xffe6bb, 1f)
    }

    /** Beams from the galaxy falling down the tower: painted once, small and soft, and turned very slowly. */
    private fun beams(k: Sk, t: Float) {
        val fan = cached("fan", 2f * REACH, 2f * REACH, MOCK * .22f) { g ->
            g.op = Op.SCREEN
            for (i in 0 until 11) {
                val a = i * TAU / 11f + .25f * hash1(i * 3.3f); val h = .045f + .06f * hash1(i * 5.7f); val al = (.10f + .10f * hash1(i * 8.9f)) * (.45f + .4f * hash1(i * 4.1f))
                for (w in 0..6) { val e = h * 1.5f * (1f - w * .14f)
                    g.beginPath(); g.moveTo(REACH, REACH); g.lineTo(REACH + cosf(a - e) * REACH, REACH + sinf(a - e) * REACH); g.lineTo(REACH + cosf(a + e) * REACH, REACH + sinf(a + e) * REACH); g.closePath()
                    g.fs(g.rad(REACH, REACH, 0f, REACH, 0f to hexa(0xffdcae, 0f), .09f to hexa(0xffdcae, 0f), .36f to hexa(0xffd9b0, al * .36f), .68f to hexa(0xb7a2ff, al * .22f), 1f to hexa(0x9c8cf0, 0f))); g.fill() }
            }
        }
        k.saved { k.translate(CX, CY); k.rotate(t * .007f); k.op = Op.SCREEN; k.alpha = .82f + .18f * sinf(t * .16f); k.draw(fan, -REACH, -REACH) }
    }

    /** Lanterns carried along the far galleries: other people, looking for something too. */
    private fun wanderers(k: Sk, t: Float) {
        for (i in 0 until 5) {
            val a = ang(104f) + i * .83f + (if (i % 2 == 0) 1f else -1f) * t * .006f
            val rr = rad(a); if (rr < 84f) continue
            val q = rr * (SPLIT + .015f); val th = a + (i % 2) * PIF; val x = CX + cosf(th) * q; val y = CY + sinf(th) * q; val z = (rr / 110f).coerceIn(.8f, 2f) * 1.35f
            val f = .85f + .15f * sinf(t * 2.1f + i * 3f)
            k.saved { k.translate(x, y); k.rotate(th - PIF / 2f); k.scale(z); k.fs(hex(0x120b14)); k.beginPath(); k.moveTo(-1.1f, 0f); k.quadTo(-1f, -3.6f, 0f, -3.9f); k.quadTo(1f, -3.6f, 1.1f, 0f); k.closePath(); k.fill(); k.dot(0f, -4.6f, .85f) }
            val lx = x - sinf(th) * -1.7f * z; val ly = y - cosf(th) * 1.7f * z
            stamp(k, spot("warm", 0xffb65c), lx, ly, 9f * z, .75f * f); k.fs(hexa(0xfff0c8, f)); k.dot(lx, ly, .7f * z)
        }
    }

    /** A few stars bright enough to flare. */
    private fun glints(k: Sk, t: Float) {
        for (i in 0 until 9) {
            val rr = 17f + 50f * hash1(i * 4.3f); val a = ang(rr) + (i % 2) * PIF + .3f * (hash1(i * 7.7f) - .5f); val x = CX + cosf(a) * rr * 1.13f; val y = CY + sinf(a) * rr * 1.13f
            val b = max(0f, sinf(t * (.22f + .16f * hash1(i * 2.9f)) + i * 1.7f)).pow(3f); if (b < .02f) continue
            stamp(k, spot("cool", 0xc6d6ff), x, y, 6.5f, .8f * b); k.fs(hexa(0xffffff, b)); k.dot(x, y, .9f)
            k.lw = .35f; k.ss(hexa(0xffffff, .8f * b)); val l = 5.5f * b; k.line(x - l, y, x + l, y); k.line(x, y - l, x, y + l)
        }
    }

    /**
     * The galaxy's light runs down through the library, and the books it passes shine: once as Discover opens, and every
     * [EVERY] seconds after.
     */
    private fun wave(k: Sk, t: Float) {
        val u = fmod(t - .4f, EVERY) / LASTS
        if (u <= 0f || u >= 1f || t < .4f) return
        val r1 = 40f + 500f * u.pow(1.35f); val w = 40f + r1 * .40f; val out = r1 + w * .3f; val a = sstep(0f, .1f, u) * (1f - sstep(.62f, 1f, u))
        val i0 = max(0f, (r1 - w) / out); val m = r1 / out
        // the bright shelves through a soft ring, in one pass, and only over the square the ring has reached
        val l = tower(true)
        val shelves = BitmapShader(l.bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(Matrix().apply { setScale(MW / l.bmp.width, MH / l.bmp.height) }) }
        val ring = k.rad(CX, CY, 0f, out, 0f to 0, i0 to 0, m to hexa(0xffffff, .95f * a), 1f to 0)
        k.op = Op.SCREEN
        k.fs(ComposeShader(shelves, ring, PorterDuff.Mode.DST_IN))
        val y0 = max(0f, CY - out); k.fillRect(0f, y0, MW, kotlin.math.min(MH, CY + out) - y0)
        k.op = Op.OVER
    }

    /** Light flowing inward along both arms, from the lamps of the library to the heart of the galaxy. */
    private fun stream(k: Sk, t: Float) {
        val b = .9f + .1f * sinf(t * .3f)
        for (i in 0 until 120) {
            val u = fmod(hash1(i * 3.7f) - t * (.006f + .004f * hash1(i * 5.9f)), 1f)
            val rr = 4f + 120f * u.pow(1.25f)
            val a = ang(rr) + (i % 2) * PIF + (hash1(i * 9.1f) + hash1(i * 2.3f) - 1f) * .55f
            val br = hash1(i * 7.3f).pow(2f)
            val al = sstep(0f, .06f, u) * (1f - sstep(.74f, 1f, u)) * (.45f + .55f * br) * (.8f + .2f * sinf(t * (.6f + .5f * br) + i))
            val x = CX + cosf(a) * rr * 1.13f; val y = CY + sinf(a) * rr * 1.13f
            if (br > .72f) stamp(k, spot("cool", 0xc6d6ff), x, y, 3.4f, .5f * al)
            k.fs(hexa(if (rr < 26f) 0xffecca else if (i % 4 == 0) 0xffd3e2 else 0xeef3ff, al)); k.dot(x, y, .3f + .5f * br)
        }
        val heart = cached("heart", 148f, 148f, MOCK * .3f) { g -> g.op = Op.SCREEN; glowAt(g, 74f, 74f, 74f, 0xff9f6a, .33f); glowAt(g, 74f, 74f, 34f, 0xffd6a0, .66f) }
        k.saved { k.op = Op.SCREEN; k.alpha = b; k.draw(heart, CX - 74f, CY - 74f) }
        stamp(k, spot("white", 0xfffdf6), CX, CY, 11f, b)
    }

    /** Books that have left their shelves, opening as they climb, and gone to light by the time they reach the stars. */
    private fun rising(k: Sk, t: Float) {
        for (i in 0 until 9) {
            val u = fmod(t * .010f + i / 9f, 1f)
            val rr = lerp(82f, 13f, u.pow(.85f))
            val a = ang(rr) + (i % 2) * PIF + .25f * (hash1(i * 3.1f) - .5f)
            val x = CX + cosf(a) * rr * 1.1f; val y = CY + sinf(a) * rr * 1.1f
            val s = (rr / 62f) * .95f * sstep(0f, .07f, u) * (1f - .4f * sstep(.8f, .97f, u)); val al = 1f - sstep(.78f, .97f, u); if (s < .02f) continue; val gone = sstep(.45f, .9f, u)
            stamp(k, spot("warm", 0xffb65c), x, y, 11f * s + 3f, (.25f + .55f * gone) * al)
            k.saved {
                k.translate(x, y); k.rotate(a + PIF / 2f + .4f * sinf(t * .3f + i)); k.scale(s)
                val f = .72f + .28f * sinf(t * .9f + i * 1.9f)
                for (d in intArrayOf(-1, 1)) k.saved {
                    k.scale(d * f, 1f)
                    k.fs(hexa(mixRgb(hues[i % hues.size], 0xfff0cf, gone), al)); k.beginPath(); k.moveTo(0f, -3.6f); k.lineTo(6.6f, -5f); k.lineTo(6.6f, 4.2f); k.lineTo(0f, 5.4f); k.closePath(); k.fill()
                    k.fs(hexa(0xfff6e2, al)); k.beginPath(); k.moveTo(0f, -3.2f); k.quadTo(3f, -5.6f, 6f, -4.4f); k.lineTo(6f, 3.4f); k.quadTo(3f, 2.4f, 0f, 4.6f); k.closePath(); k.fill()
                    k.ss(hexa(0x9a8468, .55f * al * (1f - gone))); k.lw = .35f; for (q in 0..2) k.line(1.2f, -2.4f + q * 2f, 5f, -3f + q * 2f)
                }
            }
        }
    }

    /** Shade under the title and down the page, so words read; part of the painted tower, so it costs nothing to show. */
    private fun shade(g: Sk) {
        g.fs(g.lin(0f, 0f, 0f, 112f, 0f to hexa(0x0a0712, .78f), .65f to hexa(0x0a0712, .5f), 1f to hexa(0x0a0712, 0f))); g.fillRect(0f, 0f, MW, 112f)
        g.fs(g.lin(0f, 205f, 0f, MH, 0f to hexa(0x0a0610, 0f), .09f to hexa(0x0a0610, .40f), .3f to hexa(0x0a0610, .52f), 1f to hexa(0x0a0610, .76f))); g.fillRect(0f, 205f, MW, MH - 205f)
    }

    /** A soft round light, painted once and stamped wherever something glows. */
    private fun spot(name: String, c: Int): Layer = cached("spot-$name", 32f, 32f, MOCK * .6f) { g -> glowAt(g, 16f, 16f, 16f, c, 1f) }

    private fun stamp(k: Sk, l: Layer, x: Float, y: Float, r: Float, a: Float) {
        if (a <= .01f || r <= .1f) return
        val was = k.alpha; k.alpha = a.coerceAtMost(1f); k.draw(l, x - r, y - r, 2f * r, 2f * r); k.alpha = was
    }

    private fun stone(): Layer = cached("stone", 90f, 60f, MOCK) { g ->
        g.translate(-214f, -204f)
        g.beginPath(); g.moveTo(306f, 237f); g.lineTo(225f, 238.6f); g.quadTo(217.5f, 239f, 221f, 242f); g.lineTo(233f, 244.4f); g.quadTo(236f, 248f, 247f, 248.4f); g.quadTo(268f, 250f, 306f, 264f); g.closePath()
        g.fs(g.lin(214f, 236f, 260f, 262f, 0f to hex(0x3a2d50), .25f to hex(0x1b1428), 1f to hex(0x09060f))); g.fill()
        g.ss(hexa(0xe0ccff, .85f)); g.lw = .7f; g.line(222f, 238.6f, 304f, 237f); g.ss(hexa(0x9d86c8, .4f)); g.lw = .5f; g.line(224f, 241.6f, 304f, 241f)
        // a rail from there on, and books somebody has been reading
        g.ss(hex(0x120c1c)); g.lw = 1.3f; g.line(268f, 226.8f, 306f, 226f); g.lw = .9f; for (n in 0 until 9) g.line(269f + n * 4.4f, 227f, 269f + n * 4.4f, 238f)
        g.fs(hex(0x120c1c)); g.dot(268.6f, 225.6f, 1.5f); g.ss(hexa(0xe0ccff, .55f)); g.lw = .4f; g.line(268f, 226.1f, 306f, 225.3f)
        for ((n, c) in intArrayOf(0x6b3340, 0x31566c, 0x8a6a36, 0x4c3d70).withIndex()) { val by = 236f - n * 2.1f; g.saved { g.translate(258.5f + (n % 2) * .9f, by); g.rotate(.04f * (n % 3 - 1)); g.fs(hex(c)); g.fillRect(-4.6f, -.2f, 9f, 2f); g.fs(hexa(0xf2e2c4, .8f)); g.fillRect(-4.2f, .3f, 1.6f, 1f) } }
    }

    /** The ledge, and the one who came to look: from behind, coat and scarf stirring, lantern held out. */
    private fun ledge(k: Sk, t: Float) {
        k.draw(stone(), 214f, 204f)
        val f = .92f + .05f * sinf(t * 2.3f) + .03f * sinf(t * 5.1f); val sway = sinf(t * .7f)
        stamp(k, spot("warm", 0xffb65c), 231.4f, 230.4f, 24f, .55f * f); k.draw(cached("pool", 34f, 6f, MOCK * .5f) { g -> softOval(g, 17f, 3f, 17f, 2.4f, 0xffc878, .6f) }, 216f, 235.8f)
        k.saved {
            k.translate(239.5f, 238.2f); k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND
            val coat = hex(0x15101f)
            k.ss(coat); k.lw = 1.9f; k.line(-1.3f, -4f, -1.5f, -.7f); k.line(1.3f, -4f, 1.5f, -.7f)
            k.fs(coat); k.beginPath(); k.moveTo(-2.7f, -12.6f); k.quadTo(-3.6f, -7f, -3.9f + .2f * sway, -2.6f); k.quadTo(0f, -1.8f, 4.6f + .6f * sway, -2.9f); k.quadTo(3.6f, -8f, 2.7f, -12.6f); k.quadTo(0f, -14.4f, -2.7f, -12.6f); k.closePath(); k.fill()
            // the arm with the lantern
            k.lw = 1.5f; k.line(-2.1f, -11.8f, -5f, -9.8f); k.line(-5f, -9.8f, -8f, -10.4f)
            // head tipped back to the light, and the scarf
            k.fs(coat); k.dot(.3f, -16.2f, 2.45f)
            k.ss(hex(0xb4513f)); k.lw = 1.6f; k.line(-1.5f, -13.8f, 1.8f, -13.6f)
            k.lw = 1.3f; k.beginPath(); k.moveTo(1.8f, -13.5f); k.quadTo(4.8f, -13.8f + sway * .5f, 6.6f, -11.8f + sway); k.quadTo(8f, -10.6f + sway, 9.6f, -11.4f + sway * 1.5f); k.stroke()
            // the galaxy along their edge
            k.ss(hexa(0xe3d4ff, .9f)); k.lw = .5f; k.beginPath(); k.arc(.3f, -16.2f, 2.45f, PIF * .95f, PIF * 1.55f); k.stroke(); k.beginPath(); k.moveTo(-2.8f, -12.4f); k.quadTo(-3.7f, -7f, -4f + .2f * sway, -2.8f); k.stroke()
            // lantern
            k.ss(hex(0x2a1c18)); k.lw = .5f; k.line(-8f, -10.4f, -8f, -9.2f); k.fs(hex(0x2a1c18)); k.fillRect(-9.6f, -9.4f, 3.2f, .8f); k.fillRect(-9.6f, -5.8f, 3.2f, .8f)
            k.fs(hex(0xffe2a0)); k.fillRect(-9.2f, -8.6f, 2.4f, 2.8f)
        }
        stamp(k, spot("white", 0xfffdf6), 231.5f, 231f, 6f, .8f * f)
    }

    private companion object {
        /** Seconds from one wave of light to the next: slow, so it is waited for. */
        const val EVERY = 60f
        /** How long one takes to reach the lowest shelves. */
        const val LASTS = 15f
        /** How far the beams reach. */
        const val REACH = 190f
        /** The tower fills a little more than the picture. */
        const val NEAR = 1.045f
        const val CX = 150f
        const val CY = 176f
        /** How much wider an arm gets with each full turn; two arms, so shelves are the square root of this apart. */
        const val TURN = 2.05f
        val GROW = ln(TURN) / TAU
        /** Where the books end and the gallery floor begins, and where the next shelf starts, as multiples of the arm's radius. */
        const val SPLIT = 1.27f
        val GAP = TURN.pow(.5f)
    }
}
