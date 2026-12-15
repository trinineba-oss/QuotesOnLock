package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sign

/**
 * "Iron hour": workout motivation in a quiet concrete gym at dawn. Every 5 s a phrase rises letter by letter out
 * of a mask, lands with a puff of chalk and pulses on a steady 64 bpm heartbeat traced beneath it; a shaft of
 * morning light full of chalk dust falls from the high window. The barbell, rack and dumbbells sit above the tab
 * bar; under it there are only rubber floor mats.
 */
internal class IronHourScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = ironHourWake(k, u)

    override val still = 2.5f

    private val list = listOf(
        "NO EXCUSES" to "just reps", "ONE MORE REP" to "then one more", "EARN IT" to "every single day", "STRONGER" to "than yesterday",
        "SWEAT NOW" to "shine later", "FOCUS" to "on the next set", "DISCIPLINE" to "beats motivation", "SHOW UP" to "that's the hard part",
        "PUSH" to "past the doubt", "BUILT" to "not born", "PROGRESS" to "not perfection", "STAY HUNGRY" to "stay humble",
        "LOCK IN" to "eyes on the goal", "BREATHE" to "brace, and lift", "NEVER QUIT" to "on yourself", "MIND OVER" to "muscle",
        "OWN IT" to "this hour is yours", "PAIN IS" to "temporary", "CONSISTENCY" to "is the secret", "KEEP COMING" to "back",
        "FINISH" to "what you started", "LEVEL UP" to "one set at a time", "YOU VS YOU" to "no one else", "DO THE WORK" to "the rest follows",
        "GRIND" to "quietly", "TRUST" to "the process", "GO AGAIN" to "reset and repeat", "NO SHORTCUTS" to "only the work",
        "HEAVY DAY" to "light mind", "STAY READY" to "so you never have to get ready", "HUSTLE" to "with purpose", "BE STRONG" to "not perfect",
        "SET THE PACE" to "don't chase it", "ONE PERCENT" to "better every day", "FALL" to "and get back up", "ALL IN" to "nothing held back",
        "SWEAT" to "is your receipt", "MOVE" to "your body will thank you", "NO ZERO DAYS" to "even one rep counts", "BEAST MODE" to "switched on",
        "QUIET MIND" to "loud effort", "FUEL. TRAIN. REST." to "repeat",
    )
    private val dur = 5f
    private val cy = 262f
    private val bpm = 64f
    private val dust = Array(120) { i -> floatArrayOf(hashD(i * 1.7f), hashD(i * 4.3f), hashD(i * 8.9f)) }
    private val big = Pen()
    private val small = Pen()

    override fun draw(k: Sk, t: Float) {
        // a new quote: the next phrase slams in on the beat
        val now = warpedToNext(t, dur, 0f, 1.0f)
        k.saved {
            k.scale(MOCK)
            paint(k, now)
        }
    }

    private fun bebas() = MotionFonts.get(R.font.bebas_neue, android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD))

    private fun bg(): Layer = cached("bg", MW, MH, MOCK) { c ->
        c.fs(vlin(c, 0f, 470f, 0f to hex(0x1b1c1f), 1f to hex(0x2a2a2c))); c.fillRect(0f, 0f, 300f, 470f)
        // concrete: speckle and form-work seams
        for (i in 0 until 2600) {
            val x = hashD(i * 1.3f) * 300f; val y = hashD(i * 2.9f) * 470f; val v = hashD(i * 5.1f)
            c.fs(if (v > .5f) rgba(255, 255, 255, .015f + v * .03f) else rgba(0, 0, 0, .05f + v * .08f)); c.fillRect(x, y, .8f, .8f)
        }
        c.ss(rgba(0, 0, 0, .35f)); c.lw = 1f
        for (y in floatArrayOf(150f, 310f)) c.line(0f, y, 300f, y)
        for (x in floatArrayOf(100f, 200f)) c.line(x, 0f, x, 470f)
        c.fs(rgba(0, 0, 0, .45f))
        for (y in floatArrayOf(75f, 230f, 390f)) for (x in floatArrayOf(50f, 150f, 250f)) c.dot(x, y, 1.6f)
        // the high window, top right
        c.fs(vlin(c, 0f, 30f, 0f to hex(0xf6d7a8), 1f to hex(0xe9a46a))); c.fillRect(232f, 0f, 70f, 28f)
        c.fs(hex(0x121214)); c.fillRect(254f, 0f, 3f, 28f); c.fillRect(278f, 0f, 3f, 28f)
        c.fs(hex(0x0c0c0e)); c.fillRect(230f, 28f, 72f, 4f)
        // the floor: rubber mats
        c.fs(vlin(c, 470f, 650f, 0f to hex(0x18181a), 1f to hex(0x0c0c0d))); c.fillRect(0f, 470f, 300f, 180f)
        c.ss(rgba(255, 255, 255, .05f)); c.lw = 1f
        for (i in -4..4) c.line(150f + i * 50f, 470f, 150f + i * 140f, 650f)
        for (y in floatArrayOf(500f, 548f, 620f)) c.line(0f, y, 300f, y)
        for (i in 0 until 900) { c.fs(rgba(255, 255, 255, .02f + hashI(i) * .03f)); c.fillRect(hashD(i * 3.3f) * 300f, 470f + hashD(i * 7.1f) * 180f, .7f, .7f) }
        c.fs(rgba(0, 0, 0, .5f)); c.fillRect(0f, 468f, 300f, 3f)
        // a power rack in the shadows on the left
        for (x in floatArrayOf(14f, 58f)) {
            c.fs(vlin(c, 170f, 470f, 0f to rgba(48, 50, 54, 0f), .25f to rgba(48, 50, 54, .55f), 1f to rgba(36, 38, 42, .9f))); c.fillRect(x, 170f, 7f, 300f)
            c.fs(rgba(0, 0, 0, .6f)); var y = 210f; while (y < 460f) { c.fillRect(x + 2.5f, y, 2f, 2f); y += 12f }
        }
        c.fs(rgba(40, 42, 46, .7f)); c.fillRect(14f, 380f, 51f, 4f)
        c.fs(rgba(232, 87, 46, .35f)); c.fillRect(21f, 300f, 5f, 3f); c.fillRect(53f, 300f, 5f, 3f)
        // a dumbbell rack low on the right wall
        c.fs(rgba(30, 31, 34, .9f)); c.fillRect(250f, 412f, 50f, 4f); c.fillRect(256f, 416f, 3f, 54f); c.fillRect(294f, 416f, 3f, 54f)
        for (i in 0 until 3) {
            val x = 256f + i * 16f
            c.fs(rgba(58, 60, 66, .9f)); roundRectPath(c, x, 400f - i, 6f, 12f + i, 2f); c.fill(); roundRectPath(c, x + 9f, 400f - i, 6f, 12f + i, 2f); c.fill()
            c.fs(rgba(160, 164, 170, .5f)); c.fillRect(x + 5f, 405f, 5f, 2f)
        }
        // the barbell resting on the floor, side on
        c.fs(rgba(0, 0, 0, .55f)); c.oval(150f, 500f, 140f, 7f)
        c.fs(vlin(c, 447f, 455f, 0f to hex(0xd4d6da), .5f to hex(0x8b8f96), 1f to hex(0x4a4d52))); c.fillRect(10f, 447f, 280f, 6f)
        c.fs(rgba(0, 0, 0, .25f)); run { var x = 92f; while (x < 208f) { c.fillRect(x, 447f, .8f, 6f); x += 2.4f } }
        for (pl in listOf(floatArrayOf(46f, 8f, 64f), floatArrayOf(54f, 10f, 84f), floatArrayOf(64f, 14f, 98f), floatArrayOf(222f, 14f, 98f), floatArrayOf(236f, 10f, 84f), floatArrayOf(246f, 8f, 64f))) {
            val x = pl[0]; val w = pl[1]; val h = pl[2]
            val col = when (h) { 64f -> 0x262a2f; 84f -> 0x22252a; else -> 0x1d1f22 }
            c.fs(vlin(c, 450f - h / 2f, 450f + h / 2f, 0f to hex(0x3a3d42), .5f to hex(col), 1f to hex(0x0e0f11))); roundRectPath(c, x, 450f - h / 2f, w, h, 3f); c.fill()
            c.fs(rgba(255, 255, 255, .12f)); c.fillRect(x + 1f, 450f - h / 2f + 3f, 1f, h - 6f)
        }
        c.fs(rgba(240, 238, 232, .55f))
        for ((x, w) in listOf(120f to 9f, 171f to 8f)) { c.fillRect(x, 447f, w, 2.4f); c.fillRect(x + 2f, 449.5f, w - 3f, 1.5f) }
        c.fs(hex(0xe8572e)); c.fillRect(64f, 401f, 14f, 1.4f); c.fillRect(222f, 401f, 14f, 1.4f)
        c.fs(vlin(c, 444f, 456f, 0f to hex(0xcfd2d6), 1f to hex(0x55585d))); c.fillRect(79f, 444f, 6f, 12f); c.fillRect(215f, 444f, 6f, 12f)
        // a chalk bowl on the right
        c.fs(hex(0x2b2c30)); c.beginPath(); c.moveTo(262f, 486f); c.lineTo(292f, 486f); c.lineTo(288f, 498f); c.lineTo(266f, 498f); c.fill()
        c.fs(hex(0xe9e6e0)); c.oval(277f, 486f, 15f, 3f)
        c.fs(rgba(240, 238, 232, .25f)); c.oval(277f, 499f, 24f, 3f)
    }

    private fun beat(t: Float): Float {
        val p = fmod(t * bpm / 60f, 1f)
        return exp(-p * 14f) + (if (p > .18f) .5f * exp(-max(0f, p - .18f) * 16f) else 0f)
    }

    /** One heartbeat trace, [p] in 0..1. */
    private fun ecg(p: Float): Float = when {
        p < .08f -> 0f
        p < .12f -> -.12f * sinf((p - .08f) / .04f * PIF)
        p < .16f -> 0f
        p < .18f -> .25f * (p - .16f) / .02f
        p < .21f -> .25f - 1.45f * (p - .18f) / .03f
        p < .24f -> -1.2f + 1.35f * (p - .21f) / .03f
        p < .26f -> .15f - .15f * (p - .24f) / .02f
        p < .36f -> 0f
        p < .46f -> -.28f * sinf((p - .36f) / .1f * PIF)
        else -> 0f
    }

    private fun paint(k: Sk, t: Float) {
        k.draw(bg(), 0f, 0f, MW, MH)
        // the morning shaft from the window, swaying very slightly
        val sw = sinf(t * .2f) * 6f; val cloud = .75f + .25f * (.5f + .5f * sinf(t * .13f)) * (.8f + .2f * sinf(t * .37f))
        k.saved {
            k.op = Op.LIGHTER
            k.fs(k.lin(266f, 28f, 100f + sw, 470f, 0f to rgba(255, 200, 140, .22f * cloud), 1f to rgba(255, 200, 140, .03f * cloud)))
            k.beginPath(); k.moveTo(232f, 28f); k.lineTo(300f, 28f); k.lineTo(176f + sw, 470f); k.lineTo(36f + sw, 470f); k.fill()
            glowAt(k, 110f + sw, 472f, 90f, 0xffbe82, .14f * cloud)
            softOval(k, 106f + sw, 488f, 80f, 80f * .18f, 0xffc896, .25f * cloud)
            // chalk dust turning in the light
            for (d in dust) {
                val a = d[0]; val b = d[1]; val s = d[2]
                val v = fmod(b + t * (.004f + s * .006f), 1f); val y = 60f + v * 410f; val w = (y - 40f) / 430f
                val x = lerp(266f, 106f + sw, w) + (a - .5f) * lerp(60f, 150f, w) + sinf(t * .5f + s * 20f) * 6f
                k.fs(rgba(255, 238, 215, ((.12f + .35f * s) * sinf(v * PIF) * cloud).coerceIn(0f, 1f))); k.fillRect(x, y, .6f + s * .8f, .6f + s * .8f)
            }
            for (i in 0 until 6) {
                val v = fmod(hashD(i * 3.9f) + t * .006f, 1f); val y = 80f + v * 360f
                val x = lerp(262f, 110f + sw, (y - 28f) / 440f) + (hashD(i * 9.1f) - .5f) * 90f
                glowAt(k, x, y, 5f + hashI(i) * 5f, 0xffe1be, .14f * sinf(v * PIF) * cloud)
            }
        }
        // the phrase: the big line rises out of a mask, the small line follows; both settle on the beat
        val n = list.size; val ki = (floor(t / dur).toInt() % n + n) % n; val l = fmod(t, dur); val (line, sub) = list[ki]
        val outA = sstep(4.35f, 4.85f, l); val bt = beat(t)
        glowAt(k, 150f, cy - 20f, 150f, 0xe8572e, .04f + .05f * bt * (1f - outA))
        var fs = 76f
        big.set(bebas(), fs, hex(0xf3efe8), Paint.Align.LEFT)
        while (big.width(line) > 240f && fs > 40f) { fs -= 2f; big.p.textSize = fs }
        big.shadow(12f, rgba(0, 0, 0, .6f))
        k.saveLayer()
        k.beginPath(); k.rect(0f, cy - fs * .82f, 300f, fs * .9f); k.clip()
        val sc = 1f + .012f * bt; val full = big.width(line)
        k.translate(150f, cy - fs * .18f); k.scale(sc, sc)
        val last = max(1, line.length - 1).toFloat()
        for (i in line.indices) {
            val f = i / last; val a = sstep(.12f + f * .38f, .55f + f * .38f, l); val b = sstep(4.3f + f * .25f, 4.62f + f * .25f, l)
            val x = -full / 2f + big.p.measureText(line, 0, i); val y = fs * .18f + (1f - a) * fs * .95f + b * fs * .95f
            k.cv.drawText(line, i, i + 1, x, y, big.p)
        }
        // chalky texture: tiny gaps in the letters
        k.op = Op.DST_OUT
        for (i in 0 until 160) {
            k.fs(rgba(0, 0, 0, .25f + hashD(i * 3f + ki) * .5f))
            k.fillRect((hashD(i * 7f + ki) - .5f) * 250f, (hashD(i * 11f + ki) - .9f) * fs * .8f, .7f + hashI(i) * 1.2f, .5f)
        }
        k.restore()
        // the accent rule and the small line
        val ra = sstep(.5f, 1f, l) * (1f - outA)
        k.fs(rgba(232, 87, 46, ra)); k.fillRect(150f - 22f * ra, cy + 10f, 44f * ra, 2f)
        val sa = sstep(.7f, 1.2f, l) * (1f - outA)
        if (sa > .01f) { small.set(bebas(), 15f, hexa(0xd9d3ca, sa), spacing = 3f); small.draw(k, sub.uppercase(), 150f, cy + 34f) }
        // a puff of chalk as the phrase lands
        if (l > .55f && l < 2.2f) k.saved {
            val q = (l - .55f) / 1.65f; k.op = Op.LIGHTER
            for (i in 0 until 46) {
                val sx = (hashD(i * 3.1f + ki) - .5f) * 220f; val dir = if (sx == 0f) 1f else sign(sx); val sp = 10f + hashD(i * 5.3f) * 26f
                val x = 150f + sx + dir * sp * q * .8f; val y = cy + 4f - hashD(i * 7.7f) * 10f - sp * q * .6f + q * q * 8f
                k.fs(rgba(245, 240, 230, (.35f * (1f - q) * (.4f + hashI(i))).coerceIn(0f, 1f))); k.dot(x, y, .5f + q * 2.2f * hashD(i * 2f))
            }
        }
        // the heartbeat line, steady at 64 bpm
        val y0 = cy + 82f; val span = 220f; val x0 = 40f; val onScreen = 2.2f
        val head = fmod(t * bpm / 60f, onScreen) / onScreen
        k.fs(rgba(232, 87, 46, .12f)); run { var x = x0; while (x <= x0 + span) { k.fillRect(x, y0, 1.2f, .6f); x += 4f } }
        k.saved {
            k.lw = 1.3f; k.join = Paint.Join.ROUND
            for (i in 1..220) {
                val u = i / 220f; val x = x0 + u * span; val age = fmod(head - u + 1f, 1f); val a = max(0f, 1f - age * 1.25f)
                if (a <= 0f) continue
                val u0 = (i - 1) / 220f
                val y1 = y0 + 16f * ecg(fmod(u0 * onScreen, 1f)); val y2 = y0 + 16f * ecg(fmod(u * onScreen, 1f))
                k.ss(rgba(232, 87, 46, a * .9f)); k.line(x - span / 220f, y1, x, y2)
            }
            val hx = x0 + head * span; val hy = y0 + 16f * ecg(fmod(head * onScreen, 1f))
            k.op = Op.LIGHTER; glowAt(k, hx, hy, 10f, 0xff7850, .8f)
        }
        mockVignette(k, .55f)
    }
}
