package com.trinineba.quotesonlock

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.PathParser
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Every other day, on a quiet stretch of Deep space, Evey paddles by in a spacesuit after a lamb gyro. She catches it;
 * it bounces off her helmet. She is Haven's Evey ([HavenEvey]), some way off among the stars, and passes once in [ENDS]
 * seconds. When she comes is settled by [SpaceTrip] and [SpaceArt].
 */
internal class EveyInSpace {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path()
    private val box = RectF()
    private val paths = HashMap<String, Path>()
    private lateinit var c: Canvas

    // ---- the smallest shapes ----

    /** The colour of the gas lies a little over everything, because it is far off. */
    private fun far(rgb: Int, a: Float = 1f) = ((a.coerceIn(0f, 1f) * 255).toInt() shl 24) or mixRgb(rgb, HAZE, .165f)
    private fun shape(d: String) = paths.getOrPut(d) { PathParser.createPathFromPathData(d) }
    private fun fill(p: Path, rgb: Int, a: Float = 1f) { paint.style = Paint.Style.FILL; paint.color = far(rgb, a); c.drawPath(p, paint) }
    private fun fill(d: String, rgb: Int, a: Float = 1f) = fill(shape(d), rgb, a)
    private fun line(p: Path, rgb: Int, w: Float, a: Float = 1f, cap: Paint.Cap = Paint.Cap.ROUND) {
        paint.style = Paint.Style.STROKE; paint.strokeWidth = w; paint.strokeCap = cap; paint.color = far(rgb, a); c.drawPath(p, paint)
    }
    private fun line(d: String, rgb: Int, w: Float, a: Float = 1f) = line(shape(d), rgb, w, a)
    private fun oval(x: Float, y: Float, rx: Float, ry: Float, rgb: Int, a: Float = 1f) {
        paint.style = Paint.Style.FILL; paint.color = far(rgb, a); box.set(x - rx, y - ry, x + rx, y + ry); c.drawOval(box, paint)
    }
    private fun arc(x: Float, y: Float, r: Float, from: Float, sweep: Float, rgb: Int, w: Float, a: Float = 1f) {
        paint.style = Paint.Style.STROKE; paint.strokeWidth = w; paint.strokeCap = Paint.Cap.ROUND; paint.color = far(rgb, a); box.set(x - r, y - r, x + r, y + r); c.drawArc(box, from, sweep, false, paint)
    }
    private inline fun at(x: Float, y: Float, r: Float = 0f, sx: Float = 1f, sy: Float = sx, body: () -> Unit) {
        c.save(); c.translate(x, y); c.rotate(r * 180f / PI.toFloat()); c.scale(sx, sy); body(); c.restore()
    }
    private inline fun within(d: String, body: () -> Unit) { c.save(); c.clipPath(shape(d)); body(); c.restore() }
    private inline fun drawn(make: Path.() -> Unit): Path { path.rewind(); path.make(); return path }

    // ---- the chase ----

    /** How far along the way from [a] to [b] seconds, gently. */
    private fun ez(a: Float, b: Float, q: Float) = SpaceTrip.smoother((q - a) / (b - a))

    // where she is, and how large, on a picture 720 wide
    private fun eveyX(q: Float) = 1120f - 640f * ez(-1.5f, 6.3f, q) - 24f * max(0f, q - 4f) - 600f * ez(9.6f, 14.6f, q)
    private fun eveyY(q: Float) = 15f - 20f * ez(0f, 6f, q) - 105f * ez(9.4f, 14.6f, q) + 7f * sin(q * 1.1f)
    private fun eveySize(q: Float) = .43f - .03f * ez(0f, 6f, q) - .09f * ez(9.6f, 14.5f, q)

    /** Draws the moment [q] seconds into her visit, across a picture [w] wide, at the height [y]; [e] is a 720th of a phone's width. */
    fun draw(canvas: Canvas, w: Float, y: Float, e: Float, q: Float, alpha: Float = 1f) {
        if (q < 0f || q > ENDS || alpha <= .01f) return
        c = canvas
        canvas.save()
        if (alpha < 1f) canvas.saveLayerAlpha(0f, y - 300f * e, w, y + 300f * e, (alpha * 255).toInt())
        canvas.translate(0f, y); canvas.scale(e, e)
        // on a wide screen she has further to go, and is no larger
        val wide = w / e / 720f
        val x = eveyX(q) * wide; val ey = eveyY(q); val z = eveySize(q)
        val d = q - BONK; val hit = eveyX(BONK) * wide - 270f * eveySize(BONK); val hitY = eveyY(BONK) - 12f * eveySize(BONK)
        val gx: Float; val gy: Float; val gz: Float; val gr: Float
        if (d < 0f) {
            val lead = 1f - ez(1.2f, BONK, q); val near = .12f * sin(q * 1.7f) * (1f - ez(4.5f, 6f, q))
            gx = x - 270f * z - 85f * lead - 65f * near; gy = ey - 12f * z + 34f * lead * sin(q * 1.3f); gz = z * .98f; gr = -.5f + q * .55f
        } else {
            val g = 1f - exp(-1.5f * d); val off = ez(8.9f, 13.3f, q)
            gx = hit - 84f * g - 9f * d - 640f * wide * off; gy = hitY - 22f * g - 5f * d - 80f * off; gz = .39f - .09f * off; gr = -.5f + BONK * .55f - 2.1f * g - .42f * d
            // crumbs, sauce and a bit of lettuce, knocked loose
            for (i in 0 until 9) {
                val a = 2.2f + i * .37f; val r = (19f + i % 4 * 9f) * (1f - exp(-1.6f * d))
                oval(hit + cos(a) * r - 9f * d, hitY - sin(a) * r * 1.1f - 4f * d, 2f + .8f * (i % 3), 1.7f + .7f * (i % 2), CRUMBS[i % 4], max(0f, 1f - d / 5f))
            }
        }
        gyro(gx, gy, gr, gz)
        val bump = if (d >= 0f) exp(-5f * d) else 0f
        val stare = ez(8.3f, 8.8f, q) * (1f - ez(9.5f, 9.8f, q))
        val a = atan2(gy - ey, gx - (x - 122f * z))
        at(x + 5f * bump, ey, .05f * sin(q * .8f) + .09f * ez(9.6f, 10.4f, q) * (1f - ez(12f, 14f, q)), z) {
            evey(
                q, pace = 1f - .62f * ez(BONK - .1f, BONK + .4f, q) * (1f - ez(9.5f, 10.1f, q)),
                lookX = cos(a) * (1f - stare), lookY = .7f * sin(a) * (1f - stare),
                wide = max(.9f * ez(BONK - .05f, BONK + .05f, q) * (1f - ez(6.7f, 7f, q)), if (d < 0f) .45f * ez(4.8f, 5.6f, q) else 0f),
                shut = BLINKS.any { q > it && q < it + .15f }, lick = ez(6.7f, 7f, q) * (1f - ez(8f, 8.3f, q)),
                smile = max(if (d < -.1f) .8f * ez(3f, 4f, q) else 0f, .9f * ez(10f, 10.5f, q)), smear = ez(BONK, BONK + .05f, q),
                ears = .95f + .25f * sin(q * 1.3f) + .5f * bump, tilt = -.20f * stare + .04f * sin(q * 1.9f), push = bump + if (d < 0f) .5f * ez(5f, 6f, q) else 0f,
            )
        }
        if (alpha < 1f) canvas.restore()
        canvas.restore()
    }

    // ---- Evey ----

    /** A leg from the hip at [x], [y]: how far the upper and the lower part swing from straight down, forwards. */
    private fun leg(x: Float, y: Float, upper: Float, lower: Float, away: Boolean) {
        val kx = x - sin(upper) * 50f; val ky = y + cos(upper) * 50f
        val fx = kx - sin(lower) * 42f; val fy = ky + cos(lower) * 42f
        val suit = if (away) SHADE else SUIT
        line(drawn { moveTo(x, y); quadTo(kx, ky, fx, fy) }, suit, 42f)
        val n = hypot(fx - x, fy - y).coerceAtLeast(1f); val tx = (fx - x) / n; val ty = (fy - y) / n
        val mx = x * .25f + kx * .5f + fx * .25f; val my = y * .25f + ky * .5f + fy * .25f
        line(drawn { moveTo(mx - ty * 19f, my + tx * 19f); lineTo(mx + ty * 19f, my - tx * 19f) }, if (away) 0xA8483F else RED, 8f, cap = Paint.Cap.BUTT)
        at(fx, fy, atan2(-tx, ty)) {
            fill("M-24 -8L24 -8L24 6L-24 6Z", if (away) METAL2 else METAL)
            fill("M-26 4L26 4C30 26 22 40 0 40C-26 42 -36 30 -26 4Z", suit)
            line("M-10 28L-10 37M4 28L4 38", if (away) DEEP else SHADE, 3f)
        }
    }

    private fun evey(
        t: Float, pace: Float, lookX: Float, lookY: Float, wide: Float, shut: Boolean, lick: Float, smile: Float, smear: Float, ears: Float, tilt: Float, push: Float,
    ) {
        val w = t * 2f * PI.toFloat() * 1.05f
        val tx = 152f + 5f * sin(w * 2f); val ty = -80f + 3f * sin(w)
        line(drawn { moveTo(98f, -18f); quadTo(140f, -26f, tx, ty) }, SUIT, 20f)
        oval(tx, ty - 3f, 11f, 12f, RED)
        leg(78f, 22f, -.75f + .50f * pace * sin(w + 2.4f), -1.25f + .40f * pace * sin(w + 1.4f), true)
        leg(-52f, 36f, .62f + .50f * pace * sin(w + 3.3f), 1.15f + .40f * pace * sin(w + 2.3f), true)
        fill(BODY, SUIT)
        within(BODY) {
            fill("M-110 24C-50 44 60 30 130 -30L130 80L-110 80Z", SHADE)
            line("M14 -80Q26 -10 10 70", SHADE, 5f); line("M62 -80Q78 -10 58 70", RED, 9f)
        }
        // the pack on her back
        fill("M-34 -104C-34 -112 -28 -116 -20 -116L42 -116C50 -116 56 -112 56 -104L56 -62C36 -56 -14 -56 -34 -62Z", METAL)
        fill("M-34 -76L56 -76L56 -62C36 -56 -14 -56 -34 -62Z", METAL2); fill("M-18 -102L18 -102L18 -88L-18 -88Z", METAL2)
        oval(36f, -95f, 6f, 6f, 0xF0B55A)
        leg(74f, 26f, -.45f + .55f * pace * sin(w), -1f + .45f * pace * sin(w - 1f), false)
        // the glass, and her in it
        oval(HX, HY, HR, HR, 0x23274C)
        c.save()
        c.clipPath(drawn { addCircle(HX, HY, HR - 4f, Path.Direction.CW) })
        fill("M-90 60L-20 20L-20 -60L-86 -10Z", TAN)
        at(HX + 4f - 16f * push, HY + 4f, tilt - .10f) { head(t, lookX, lookY, wide, shut, lick, ears, smile) }
        if (lick > .02f) { // her tongue, flat against the inside of the glass
            val u = .5f + .5f * sin(t * 13f); val x = HX - 50f - 14f * u; val y = HY + 58f - 34f * u
            line(drawn { moveTo(HX - 14f, HY + 62f); quadTo(HX - 36f, HY + 76f, x, y) }, 0xE58E93, 20f * kotlin.math.min(1f, lick * 1.2f))
            oval(x, y, 12f * lick, 14f * lick, 0xEFA0A3)
        }
        c.restore()
        if (smear > 0f) {
            fill("M-216 -30C-222 -8 -206 18 -196 14C-184 10 -198 -6 -194 -18C-190 -34 -212 -48 -216 -30Z", SAUCE, smear * .85f)
            oval(-190f, 26f, 4f, 6f, SAUCE, smear * .8f); oval(-203f, -44f, 4f, 4f, 0x8DBB5A, smear)
        }
        arc(HX, HY, HR - 2f, 0f, 360f, 0xC9D2FF, 5f, .75f)
        arc(HX, HY, 82f, 205f, 42f, 0xFFFFFF, 13f, .62f); arc(HX, HY, 82f, 190f, 5f, 0xFFFFFF, 13f, .62f)
        arc(HX, HY, HR - 4f, -12f, 82f, METAL2, 15f); arc(HX, HY, HR - 2f, -12f, 82f, METAL, 8f)
        leg(-34f, 44f, .42f + .55f * pace * sin(w + .9f), .95f + .45f * pace * sin(w), false)
    }

    private fun head(t: Float, lookX: Float, lookY: Float, wide: Float, shut: Boolean, lick: Float, ears: Float, smile: Float) {
        for (s in SIDES) at(0f, 0f, 0f, s, 1f) {
            at(38f, -48f, -ears * (1f + .10f * sin(t * 2f + s))) { // weightless
                c.translate(-38f, 48f)
                fill("M34 -54C62 -64 83 -36 89 2C95 40 83 61 68 57C50 52 45 12 41 -16Z", EAR)
                fill("M62 -52C78 -40 86 -20 89 2C95 40 83 61 68 57C80 40 80 -10 62 -52Z", EAR2)
            }
        }
        val m = max(lick, smile * .7f)
        if (m > .02f) {
            fill(drawn { moveTo(-24f, 40f); cubicTo(-26f, 52f + 30f * m, -14f, 64f + 26f * m, 0f, 64f + 26f * m); cubicTo(14f, 64f + 26f * m, 26f, 52f + 30f * m, 24f, 40f); close() }, CREAM2)
            fill(drawn { moveTo(-17f, 44f); cubicTo(-18f, 50f + 26f * m, -8f, 58f + 24f * m, 0f, 58f + 24f * m); cubicTo(8f, 58f + 24f * m, 18f, 50f + 26f * m, 17f, 44f); close() }, 0x5D2329)
        }
        fill(HEAD, CREAM)
        within(HEAD) {
            fill("M20 -70L70 -70L70 80L-10 80C26 64 40 40 30 10Z", CREAM2)
            fill("M-62 12C-52 0 -50 -24 -32 -30C-18 -34 -9 -22 -5 -2Q0 6 5 -2C9 -22 18 -34 32 -30C50 -24 52 0 62 12L62 -72L-62 -72Z", 0xDCB98C)
            fill("M-62 -72L62 -72L62 -44C40 -34 26 -50 12 -42Q0 -36 -12 -42C-26 -50 -40 -34 -62 -44Z", 0xE9D6B9)
            fill("M0 -56C9 -44 8 -20 0 -2C-8 -20 -9 -44 0 -56Z", TAN3)
        }
        for (s in SIDES) {
            val x = 25f * s + lookX * 4f; val y = -2f + lookY * 3f
            if (shut) { line(drawn { moveTo(x - 10f, y); quadTo(x, y + 7f, x + 10f, y - 1f) }, INK, 3f); continue }
            if (wide > .02f) oval(x, y, 8f + 5f * wide, 9f + 6f * wide, 0xEEF0FA)
            val px = x + lookX * 4f * wide; val py = y + lookY * 3f * wide
            oval(px, py, 8f - 1.5f * wide, 9f - 2f * wide, INK); oval(px - 2.6f, py - 3f, 2.5f, 2.5f, 0xFFFFFF)
            line(drawn { moveTo(25f * s - 11f, -22f - 6f * wide); quadTo(25f * s, -29f - 8f * wide, 25f * s + 11f, -20f - 6f * wide) }, TAN3, 2.8f)
        }
        fill("M0 17C12 16 18 21 17 28C16 36 6 40 0 41C-6 40 -16 36 -17 28C-18 21 -12 16 0 17Z", INK)
        oval(-4f, 22f, 6f, 2.6f, 0xFFFFFF, .4f)
        line("M0 41L0 48Q-9 57 -21 49M0 48Q9 57 21 49", 0x5A4038, 2.6f)
    }

    // ---- the lamb gyro, in its paper ----

    private fun gyro(x: Float, y: Float, r: Float, z: Float) = at(x, y, r, z) {
        fill("M-50 -30C-62 -74 -30 -92 0 -92C34 -92 60 -72 50 -30Z", 0xDDB071)
        for (i in LEAVES.indices step 3) oval(LEAVES[i], LEAVES[i + 1], LEAVES[i + 2], LEAVES[i + 2] * .8f, if (i % 2 == 0) 0x79B356 else 0x92C76A)
        for (i in LAMB.indices step 3) at(LAMB[i], LAMB[i + 1], LAMB[i + 2]) {
            fill("M-17 -7C-8 -13 10 -11 17 -5C18 4 8 10 -4 8C-14 8 -20 2 -17 -7Z", when (i / 3 % 3) { 0 -> 0x8A4B2C; 1 -> 0x9C5A36; else -> 0x7E4327 })
            line("M-10 -3Q0 -7 10 -2", 0xC98A5C, 2.6f)
        }
        oval(-36f, -46f, 10f, 9f, 0xD9483B); oval(-36f, -46f, 5f, 4f, 0xF0897A); oval(34f, -66f, 9f, 8f, 0xD9483B) // tomato
        line("M-8 -80Q6 -92 18 -78", 0xB77BB5, 4f); line("M14 -74Q26 -84 34 -74", 0xB77BB5, 3.6f) // onion
        line("M-30 -70Q-20 -58 -8 -66Q4 -76 14 -62Q24 -52 36 -60", SAUCE, 7f)
        fill("M-56 -44C-40 -26 -10 -34 8 -30C30 -26 48 -30 56 -46C60 -16 44 20 26 46L-24 46C-46 18 -62 -14 -56 -44Z", 0xEBC68A)
        fill("M20 -28C36 -28 50 -34 56 -46C60 -16 44 20 26 46L8 46C28 20 30 -4 20 -28Z", 0xD6A765)
        oval(-30f, -14f, 5f, 3.5f, 0xB9803F, .75f); oval(-8f, -18f, 4f, 2.8f, 0xB9803F, .75f); oval(12f, -12f, 5f, 3.5f, 0xB9803F, .75f); oval(-20f, -2f, 3.5f, 2.5f, 0xB9803F, .75f)
        fill(PAPER, 0xF7F5F2)
        within(PAPER) {
            line(CHECKS, 0x5C8FD6, 5f, .75f); line(CHECKS2, 0x5C8FD6, 5f, .45f)
            fill("M24 -10L70 -20L40 110L0 110C22 70 28 30 24 -10Z", 0x6A6F9A, .28f)
        }
    }

    companion object {
        /** Seconds from the gyro coming in to her going out, and when the two meet. */
        const val ENDS = 14.6f
        const val BONK = 6f

        /** She comes every other day. */
        const val EVERY_DAYS = 2

        private const val HAZE = 0x2B3388
        private const val SUIT = 0xEFEDF6; private const val SHADE = 0xCBC8E2; private const val DEEP = 0xA9A5C9
        private const val RED = 0xD2574A; private const val METAL = 0x9297B5; private const val METAL2 = 0x5E6288
        private const val TAN = 0xC28E57; private const val TAN3 = 0xA87243; private const val CREAM = 0xF3EADB; private const val CREAM2 = 0xDFD0BA
        private const val EAR = 0x9C653A; private const val EAR2 = 0x80502D; private const val INK = 0x2A1F1C; private const val SAUCE = 0xFBF8EC

        // her helmet
        private const val HX = -122f; private const val HY = -44f; private const val HR = 104f

        private const val HEAD = "M0 -62C38 -64 59 -42 57 -12C56 9 45 20 39 34C35 57 20 67 0 67C-20 67 -35 57 -39 34C-45 20 -56 9 -57 -12C-59 -42 -38 -64 0 -62Z"
        private const val BODY = "M-96 -20C-96 -62 -50 -72 0 -66C40 -72 112 -62 116 -8C118 42 80 58 34 50C-10 62 -92 62 -96 -20Z"
        private const val PAPER = "M-50 4L52 -8C48 26 26 74 10 96C4 102 -8 102 -14 96C-32 70 -48 34 -50 4Z"
        private val CHECKS = (-4..5).joinToString("") { "M${it * 20 - 40} -12L${it * 20 + 30} 110" }
        private val CHECKS2 = (-4..5).joinToString("") { "M${it * 20 + 40} -12L${it * 20 - 30} 110" }

        private val SIDES = floatArrayOf(-1f, 1f)
        private val BLINKS = floatArrayOf(2.6f, 8.95f, 9.2f, 11.8f)
        private val CRUMBS = intArrayOf(0x79B356, 0xEBC68A, SAUCE, 0xD9483B)
        private val LEAVES = floatArrayOf(-34f, -62f, 15f, -14f, -72f, 16f, 8f, -70f, 17f, 30f, -60f, 15f, 42f, -48f, 11f, -44f, -48f, 11f)
        private val LAMB = floatArrayOf(-26f, -58f, -.4f, -4f, -66f, .2f, 20f, -60f, .5f, 6f, -52f, -.2f, -16f, -48f, .3f, 32f, -48f, -.5f)
    }
}
