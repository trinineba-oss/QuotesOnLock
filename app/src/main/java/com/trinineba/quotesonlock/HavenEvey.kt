package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.os.SystemClock
import androidx.core.graphics.PathParser
import kotlin.math.max
import kotlin.math.min

/**
 * Evey by Haven's lake: the same dog as in her own room ([EveyScene]), drawn in the lake's flat shapes, on a yoga mat on
 * the near bank. She only does things that suit the place. She rests and dozes, leans into a hand and rolls over for a
 * belly rub ([EveyPetting]), and every couple of minutes has a slow stretch. On a hard day she puts her head down and
 * stays close. At night she sleeps, and a hand never wakes her. Once in a while, asleep, she floats up off her mat,
 * wakes, sees where she is, and plops down.
 *
 * Drawn in her own units: about 400 wide, the ground at y = 0. [draw] is called with those in place.
 */
internal class HavenEvey {
    /** How the lake is around her: [night] and [dawn] tint her from 0 to 1. */
    class Around(val night: Float, val dawn: Float, val sleeping: Boolean, val hard: Boolean)

    private lateinit var k: Sk
    private var tint = 0
    private var tintBy = 0f
    private var dark = 0f
    private var lit = 0f

    // ---- where she is in her visit; all on the scene's clock ----

    private var last = Float.NaN
    private var since = 0f
    private var floatAt = -1f
    /** How high she was when a hand woke her in the air. */
    private var floatTop = 1f
    private var up = 1f
    private var lid = 0f
    private var close = 0f
    private var headX = -100f
    private var headY = -93f
    private val petting = EveyPetting()
    /** A hand on her while she sleeps: felt, but it never rolls her over. */
    private val hush = EveyPetting()
    private var hushed = false

    /** She has just come into view, or gone: everything starts afresh. */
    fun reset() { last = Float.NaN }

    private fun begin(t: Float, a: Around) {
        since = t; floatAt = -1f
        up = if (a.sleeping || a.hard) 0f else 1f; lid = if (a.sleeping) 1f else 0f; close = if (a.hard) 1f else 0f
    }

    /** Seconds into the stretch at [t], or -1. */
    private fun stretching(t: Float, a: Around): Float {
        if (a.sleeping || a.hard || floatAt >= 0f || petting.during(t - 1f, t)) return -1f
        val u = fmod(t - since, ROUND) - STRETCH_AT
        return if (u in 0f..STRETCH[5]) u else -1f
    }

    private fun dozing(t: Float, a: Around) = a.sleeping || (!a.hard && fmod(t - since, ROUND) in DOZE_AT..WAKE_AT)

    /** A finger at [x], [y] in her units. Returns whether it is on her. */
    fun touched(t: Float, x: Float, y: Float, a: Around): Boolean {
        val f = if (floatAt >= 0f) t - floatAt else -1f
        if (f >= 0f) {
            val on = hypot((x - 20f) / 200f, (y + 60f + HIGH * height(f)) / 100f) < 1f
            // a hand wakes her from it, and down she comes
            if (on && f > UP + .6f && f < SEE) { floatTop = min(1f, height(f)); floatAt = t - SEE }
            return on
        }
        val over = rolled(t)
        val onHead = hypot((x - headX) / 105f, (y - headY) / 95f) < 1f
        val onBelly = over > .6f && hypot((x - 50f) / 135f, (y + 55f) / 65f) < 1f
        val onHer = hypot((x - 30f) / 200f, (y + 60f) / 95f) < 1f
        if (!onHead && !onBelly && !onHer) return false
        if (stretching(t, a) >= 0f) return true // let her finish
        if (a.sleeping) { hushed = true; hush.touch(t, x, y, EveyPetting.BELLY); return true }
        if (onHead || onBelly) petting.touch(t, x, y, if (onBelly && !(onHead && x < -60f)) EveyPetting.BELLY else EveyPetting.HEAD)
        since = t // awake, and the stretch waits
        return true
    }

    fun untouched(t: Float) { petting.lift(t); hush.lift(t) }

    enum class Doing { RESTING, DOZING, STRETCHING, ROLLED, FLOATING }

    /** What she is up to at [t]. */
    fun doing(t: Float, a: Around): Doing = when {
        floatAt >= 0f -> Doing.FLOATING
        stretching(t, a) >= 0f -> Doing.STRETCHING
        rolled(t) > .5f -> Doing.ROLLED
        dozing(t, a) -> Doing.DOZING
        else -> Doing.RESTING
    }

    /** How far she has rolled onto her back, 0 to 1. */
    private fun rolled(t: Float): Float {
        val u = petting.sinceRolled(t); if (u <= 0f) return 0f
        val back = petting.sinceBack(t)
        return ease(sstep(0f, 1.8f, u)) * (1f - if (back > 0f) ease(sstep(0f, 1.8f, back)) else 0f)
    }

    /** Draws her at [t] on the scene's clock. */
    fun draw(k: Sk, t: Float, a: Around) {
        this.k = k
        if (last.isNaN() || t < last || t - last > 5f) begin(t, a)
        val dt = if (last.isNaN() || t < last) 0f else min(t - last, .1f)
        last = t
        petting.tick(t); hush.tick(t)
        val busy = petting.during(t, t)
        if (busy) since = t
        // now and then, asleep, she floats
        val round = t - since
        if (floatAt < 0f && !busy && dozing(t, a) && !hush.during(t - 6f, t) && !a.hard) {
            val ready = if (a.sleeping) round > FLOAT_NIGHT else fmod(round, ROUND) in FLOAT_DAY..FLOAT_DAY + 2f
            if (ready && mayFloat()) { floatAt = t; floatTop = 1f; floated() }
        }
        val f = if (floatAt >= 0f) t - floatAt else -1f
        if (f > FLOAT_ENDS) { floatAt = -1f; if (!a.sleeping) since = t - DOZE_AT - 4f }
        val doze = dozing(t, a)
        fun near(v: Float, to: Float, rate: Float) = v + (to - v) * (1f - kotlin.math.exp(-dt * rate))
        up = near(up, if (busy) 1f else if (doze || a.hard) 0f else 1f, 2.4f)
        lid = near(lid, if (doze && !busy && up < .35f) 1f else 0f, 3f)
        close = near(close, if (a.hard && !busy) 1f else 0f, 2f)

        dark = a.night
        lit = if (floatAt >= 0f) sstep(UP + .6f, TOP, f) * (1f - sstep(SEE - .1f, SEE + .12f, f)) * floatTop else 0f
        tint = if (a.night > .5f) 0x1b2450 else mixRgb(0x7d9488, 0x8f82ac, a.dawn)
        tintBy = if (a.night > .5f) .42f * (a.night * 2f - 1f) - .22f * lit * a.night else .07f * (1f - a.night * 2f) + .05f * a.dawn
        k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND

        val s = stretching(t, a)
        val over = rolled(t)
        when {
            floatAt >= 0f -> { mat(min(1f, height(f))); floating(t, f) }
            s >= 0f -> { mat(0f); stretch(t, s) }
            over > .001f -> { mat(0f); rollOver(t, over) }
            else -> { mat(0f); lying(t, a) }
        }
        zs(t, if (floatAt >= 0f) max(1f - sstep(UP, UP + 1f, f), sstep(REST + .8f, REST + 1.8f, f)) * lid else lid * lid)
    }

    // ---- colours and the smallest shapes ----

    /** One of her colours in the light there is. */
    private fun col(c: Int): Int {
        val v = mixRgb(c, tint, tintBy)
        return hex(if (lit > 0f) mixRgb(v, 0xffc987, .1f * lit * dark) else v)
    }

    private val paths = HashMap<String, SPath>()
    private fun shape(d: String): SPath = paths.getOrPut(d) { SPath().apply { p.addPath(PathParser.createPathFromPathData(d)!!) } }
    private fun fill(d: String, c: Int) { k.fs(col(c)); k.fill(shape(d)) }
    private fun fillRaw(d: String, c: Int) { k.fs(c); k.fill(shape(d)) }
    private fun oval(x: Float, y: Float, rx: Float, ry: Float, c: Int, rot: Float = 0f) { k.fs(col(c)); ell(k, x, y, rx, ry, rot) }
    private fun line(d: String, c: Int, w: Float) { k.ss(col(c)); k.lw = w; k.stroke(shape(d)) }
    private inline fun within(d: String, body: () -> Unit) = k.saved { k.clip(shape(d)); body() }
    private inline fun at(x: Float, y: Float, r: Float = 0f, sx: Float = 1f, sy: Float = sx, body: () -> Unit) = k.saved { k.translate(x, y); k.rotate(r); k.scale(sx, sy); body() }
    /** Draws [body] on both sides of her face: mirrored for -1, as it is for 1. */
    private inline fun both(body: (Float) -> Unit) { for (s in SIDES) { k.save(); k.scale(s, 1f); body(s); k.restore() } }

    private fun bump(t: Float, a: Float, b: Float, c: Float, d: Float) = sstep(a, b, t) * (1f - sstep(c, d, t))

    private fun paw(x: Float, y: Float, w: Float, h: Float, toes: Boolean) {
        k.fs(col(CREAM)); rrect(k, x - w / 2f, y - h, w, h, h * .5f)
        if (toes) { k.ss(col(CREAM2)); k.lw = 2.2f; for (i in -1..1) { val tx = x + i * w * .15f - w * .12f; k.line(tx, y - h * .42f, tx - w * .01f, y - h * .12f) } }
    }

    private fun tail(x: Float, y: Float, r: Float) = at(x, y, r) { line("M0 0C24 6 44 0 54 -20", BLACK, 15f) }

    // ---- her head ----

    /** Her face at one moment. Lids run from 0 (open) to 1 (shut). */
    private class Face(
        val lidL: Float = 0f, val lidR: Float = lidL, val bliss: Boolean = false, val wide: Float = 0f, val oh: Boolean = false,
        val yawn: Float = 0f, val soft: Float = 0f, val earL: Float = 0f, val earR: Float = 0f,
    )

    private fun head(x: Float, y: Float, r: Float, f: Face) {
        headX = x; headY = y
        at(x, y, r) {
            if (f.yawn > .02f) at(0f, 40f, 0f, 1f, f.yawn) {
                k.translate(0f, -40f)
                fill("M-30 30C-34 78 -22 104 0 106C22 104 34 78 30 30Z", MOUTH); oval(0f, 90f, 16f, 14f, 0xd98a88)
                fill("M-31 62C-32 98 -20 114 0 115C20 114 32 98 31 62C28 92 18 102 0 103C-18 102 -28 92 -31 62Z", CREAM)
            }
            fill(HEAD, CREAM)
            within(HEAD) {
                fill("M20 -70L70 -70L70 80L-10 80C26 64 40 40 30 10Z", CREAM2)
                // tan over her brows, silver at the crown, and the mark between her eyes
                fill("M-62 12C-52 0 -50 -24 -32 -30C-18 -34 -9 -22 -5 -2Q0 6 5 -2C9 -22 18 -34 32 -30C50 -24 52 0 62 12L62 -72L-62 -72Z", 0xdcb98c)
                fill("M-62 -72L62 -72L62 -44C40 -34 26 -50 12 -42Q0 -36 -12 -42C-26 -50 -40 -34 -62 -44Z", 0xe9d6b9)
                fill("M0 -56C9 -44 8 -20 0 -2C-8 -20 -9 -44 0 -56Z", TAN3)
            }
            both { s ->
                at(38f, -48f, if (s > 0f) f.earR else f.earL) {
                    k.translate(-38f, 48f)
                    fill("M34 -54C62 -64 83 -36 89 2C95 40 83 61 68 57C50 52 45 12 41 -16Z", EAR)
                    fill("M62 -52C78 -40 86 -20 89 2C95 40 83 61 68 57C80 40 80 -10 62 -52Z", EAR2)
                }
            }
            both { s -> eye(s, f) }
            if (f.soft > .02f) { k.alpha = f.soft; both { line("M14 -21Q24 -23 34 -14", TAN3, 2.6f) }; k.alpha = 1f }
            fill("M0 17C12 16 18 21 17 28C16 36 6 40 0 41C-6 40 -16 36 -17 28C-18 21 -12 16 0 17Z", INK)
            k.fs(rgba(255, 255, 255, .4f)); ell(k, -4f, 22f, 6f, 2.6f)
            if (f.oh) oval(0f, 55f, 6f, 7f, MOUTH)
            else if (f.yawn <= .12f) line("M0 41L0 48Q-9 57 -21 49M0 48Q9 57 21 49", 0x5a4038, 2.6f)
            both { oval(21f, 38f, 1.5f, 1.5f, FRECKLE); oval(27f, 42f, 1.5f, 1.5f, FRECKLE); oval(24f, 32f, 1.5f, 1.5f, FRECKLE) }
        }
    }

    private fun eye(s: Float, f: Face) {
        val lid = if (s > 0f) f.lidR else f.lidL
        when {
            f.bliss -> line("M15 3Q25 -10 35 3", INK, 3.4f)
            f.wide > .02f -> {
                val q = f.wide
                k.fs(rgba(238, 240, 250, 1f)); ell(k, 25f, -2f, 7.5f + 4.5f * q, 8.4f + 5.6f * q)
                oval(25f, -2f + 4f * q, 7.5f - 1.7f * q, 8.4f - 2.2f * q, INK); oval(23f, -4f + 4f * q, 2f, 2f, 0xffffff)
                line("M13 -23Q25 -31 36 -21", TAN3, 3f)
            }
            lid < .75f -> {
                val h = 8.4f * (1f - lid)
                oval(25f, -1f, 7.5f, h, INK); if (lid < .3f) oval(25f - s * 2.4f, -3.85f, 2.25f, 2.25f, 0xffffff)
                k.ss(col(INK)); k.lw = 2.4f; k.beginPath(); k.moveTo(15.6f, -1f - h * .72f); k.quadTo(25f, -1f - h * 1.55f, 35.1f, -1f - h * .3f); k.stroke()
            }
            else -> line("M15.25 -1Q25 6.1 34.75 -2", INK, 3f)
        }
    }

    /** Whether she is blinking at [t]: 0 to 1, every few seconds. */
    private fun blink(t: Float): Float { val b = fmod(t, 4.3f); val c = fmod(t, 11.7f); return max(bump(b, 3.6f, 3.76f, 3.84f, 4.1f), bump(c, 7.0f, 7.14f, 7.2f, 7.4f)) }

    // ---- her body: a few keyed poses, and any mix of them ----

    private fun points(d: String, n: Int): FloatArray {
        val m = PathMeasure(PathParser.createPathFromPathData(d)!!, false); val out = FloatArray(n * 2 + 2); val at = FloatArray(2)
        for (i in 0..n) { m.getPosTan(m.length * i / n, at, null); out[i * 2] = at[0]; out[i * 2 + 1] = at[1] }
        return out
    }

    /**
     * One pose: outlines ([top] and [bot] of her body, [sad]dle, [chest], [haunch]) as evenly spaced points, and numbers
     * for the rest: near and far hip, hind paw, shoulder and forepaw (x, y, width, height), then head and tail (x, y, turn).
     */
    private inner class Key(top: String, bot: String, sad: String, chest: String, haunch: String, vararg val n: Float) {
        val parts = arrayOf(points(top, 80), points(bot, 40), points(sad, 120), points(chest, 80), points(haunch, 80))
    }

    private val keys by lazy {
        arrayOf(
            // lying with her head up
            Key(BODY, "M178 0L-112 0", SADDLE, "M-54 -128C-34 -88 -28 -36 -44 0L-134 0C-144 -40 -140 -84 -124 -112Z", HAUNCH,
                128f, -22f, 92f, 0f, 58f, 21f, 116f, -22f, 100f, 0f, 40f, 16f, -50f, -16f, -62f, 4f, 66f, 24f, -110f, -14f, -140f, 2f, 66f, 24f, -100f, -93f, -.03f, 168f, -16f, 0f),
            // downward dog
            Key("M-96 -14C-100 -50 -66 -74 -20 -84C40 -100 62 -140 108 -142C150 -142 162 -108 146 -78", "M146 -78C120 -52 70 -58 30 -40C-10 -20 -50 -4 -96 -14",
                "M-70 -120L130 -170C146 -112 110 -96 80 -84C30 -60 -20 -40 -60 -52Z", "M-44 -84C-36 -62 -34 -40 -44 -22L-96 -12C-104 -30 -102 -60 -88 -80Z", "M113 -40C82 -60 82 -126 126 -130C162 -128 164 -78 146 -38Z",
                128f, -80f, 131f, 2f, 42f, 18f, 104f, -90f, 101f, -2f, 42f, 18f, -48f, -28f, -150f, 5f, 48f, 21f, -58f, -32f, -168f, 1f, 42f, 20f, -92f, -84f, -.1f, 146f, -126f, -.75f),
            // upward dog
            Key("M-74 -46C-98 -96 -74 -140 -34 -140C20 -132 60 -88 120 -70C160 -58 178 -30 172 0", "M172 0L70 0C20 -6 -34 -18 -74 -46",
                "M-60 -190L190 -110L176 -36C130 -34 80 -36 40 -56C0 -78 -30 -100 -60 -190Z", "M-36 -146C-30 -112 -36 -74 -52 -42L-78 -42C-100 -76 -106 -112 -94 -146Z", "M84 0C76 -38 98 -68 134 -68C172 -66 190 -36 180 0Z",
                150f, -20f, 196f, 3f, 56f, 18f, 150f, -18f, 184f, -3f, 50f, 16f, -56f, -58f, -68f, 4f, 50f, 22f, -74f, -60f, -100f, 0f, 48f, 21f, -78f, -166f, -.12f, 166f, -22f, .12f),
            // chin down between her paws
            Key(BODY, "M178 0L-112 0", SADDLE, "M-54 -64C-34 -44 -28 -18 -44 0L-134 0C-144 -20 -140 -42 -124 -56Z", HAUNCH,
                128f, -22f, 92f, 0f, 58f, 21f, 116f, -22f, 100f, 0f, 40f, 16f, -50f, -16f, -62f, 4f, 66f, 24f, -110f, -14f, -140f, 2f, 66f, 24f, -100f, -61f, -.05f, 168f, -16f, 0f),
            // afloat, everything hanging
            Key("M-108 -10C-124 -66 -84 -114 -22 -130C52 -150 134 -132 172 -82C192 -52 190 -28 176 -12", "M176 -12C150 20 60 25 20 20C-30 22 -90 14 -108 -10",
                SADDLE, "M-54 -64C-34 -40 -30 -8 -46 14L-112 6C-136 -12 -140 -42 -124 -56Z", "M80 6C58 -48 84 -100 128 -100C172 -98 192 -50 172 -2Z",
                126f, -14f, 112f, 34f, 46f, 20f, 142f, -12f, 138f, 27f, 40f, 17f, -58f, -4f, -64f, 42f, 46f, 22f, -98f, -8f, -108f, 34f, 44f, 20f, -100f, -72f, -.03f, 168f, -18f, .75f),
        )
    }

    private val outline = SPath()
    private val num = FloatArray(30)

    /** The outline of [parts], one after another, mixed from [keys] by [w]. */
    private fun mixed(w: FloatArray, br: Float, vararg parts: Int): SPath {
        outline.reset(); var first = true
        for (p in parts) for (i in 0 until keys[0].parts[p].size / 2) {
            var x = 0f; var y = 0f
            for (j in w.indices) if (w[j] != 0f) { val q = keys[j].parts[p]; x += w[j] * q[i * 2]; y += w[j] * q[i * 2 + 1] }
            if (first) outline.moveTo(x, y * br) else outline.lineTo(x, y * br); first = false
        }
        outline.close(); return outline
    }

    /** Her in a mix [w] of [keys]. [tilt] and [swing] move her head and ears; [lift] raises both ears from her head. */
    private fun posed(t: Float, w: FloatArray, tilt: Float = 0f, swing: Float = 0f, lift: Float = 0f, wag: Float = 0f, dx: Float = 0f, dy: Float = 0f, face: (Float, Float) -> Face) {
        for (i in num.indices) { var v = 0f; for (j in w.indices) v += w[j] * keys[j].n[i]; num[i] = v }
        val n = num; val down = w[0] + w[3]; val e = 1f - down; val b = sinf(t * 1.5f); val br = 1f + b * .012f * (down + .4f)
        fun limb(sx: Float, sy: Float, px: Float, py: Float, c: Int, lw: Float) {
            if (e < .02f) return
            k.alpha = min(1f, e * 3f); k.ss(col(c)); k.lw = lw; k.line(sx, sy * br, px - 1f, py - 17f); k.alpha = 1f
        }
        tail(n[27], n[28], n[29] + sinf(t * 3f) * (.05f + .1f * w[1]) + wag)
        limb(n[6], n[7], n[8], n[9], TAN3, 24f)
        val far = min(1f, e * 1.6f); if (far > .03f) at(n[8], n[9], 0f, far) { paw(0f, 0f, n[10], n[11], false) }
        limb(n[18], n[19], n[20], n[21], TAN3, 23f)
        k.fs(col(TAN)); k.fill(mixed(w, br, 0, 1))
        k.saved {
            k.clip(outline)
            k.fs(col(BLACK)); k.fill(mixed(w, br, 2))
            if (down > .02f) fillRaw(SHINE, if (dark > .5f) rgba(150, 170, 225, .16f * down) else rgba(255, 240, 205, .14f * down))
        }
        limb(n[0], n[1], n[2], n[3], TAN2, 29f)
        k.fs(col(TAN2)); k.fill(mixed(w, br, 4))
        if (down > .5f) k.saved { k.clip(outline); k.alpha = down * 2f - 1f; fill(HAUNCH_SHADE, TAN); k.alpha = 1f }
        paw(n[2], n[3], n[4], n[5], true)
        k.fs(col(CREAM)); k.fill(mixed(w, br, 3))
        paw(n[20], n[21], n[22], n[23], true)
        limb(n[12], n[13], n[14], n[15], TAN2, 25f)
        paw(n[14], n[15], n[16], n[17], true)
        val r = n[26]
        head(n[24] + dx, n[25] + b * 1.7f + dy, r + tilt, face(.1f * -w[2] + r * .6f - swing + lift, -.1f * w[2] - r * .6f + swing + lift))
    }

    // ---- what she does ----

    private val mix = FloatArray(5)
    private fun mix(lie: Float = 0f, dog: Float = 0f, cobra: Float = 0f, down: Float = 0f, float: Float = 0f): FloatArray { mix[0] = lie; mix[1] = dog; mix[2] = cobra; mix[3] = down; mix[4] = float; return mix }

    /** Resting: awake with her head up, chin down and close, or asleep; and leaning into a hand. */
    private fun lying(t: Float, a: Around) {
        val pet = petting.felt(t, EveyPetting.HEAD); val quiet = hush.felt(t, EveyPetting.BELLY)
        val any = max(pet, quiet * .35f)
        // a slow tip of the head now and then, while she is awake and nobody is petting her
        val u = fmod(t - since, 19f); val tip = (.2f * bump(u, 6f, 6.9f, 9f, 10f) - .13f * bump(u, 13f, 13.8f, 15.4f, 16.2f)) * up * (1f - pet) * (1f - close)
        val u2 = u - .16f; val late = (.2f * bump(u2, 6f, 6.9f, 9f, 10f) - .13f * bump(u2, 13f, 13.8f, 15.4f, 16.2f)) * up * (1f - pet) * (1f - close)
        val flick = .12f * bump(fmod(t, 23f), 17f, 17.12f, 17.18f, 17.45f) + if (hushed) .12f * quiet * bump(fmod(t, 3.1f), 1f, 1.14f, 1.2f, 1.5f) else 0f
        val lean = .10f * pet * sinf(t * 1.7f)
        posed(t, mix(lie = up, down = 1f - up), tip + lean, (tip - late) * 1.3f, -.15f * pet - flick, sinf(t * 3.2f) * .14f * any, tip * 10f, -6f * any) { l, r ->
            Face(lidL = max(max(lid, .1f * close), max(blink(t), sstep(0f, .4f, pet))), bliss = pet > .45f, soft = close * (1f - pet), earL = l, earR = r)
        }
    }

    /** Down dog with a yawn, through into up dog, and down again; [u] seconds in. */
    private fun stretch(t: Float, u: Float) {
        fun dog(u: Float) = ease(sstep(STRETCH[0], STRETCH[1], u)) * (1f - ease(sstep(STRETCH[2], STRETCH[3], u)))
        fun cobra(u: Float) = ease(sstep(STRETCH[2], STRETCH[3], u)) * (1f - ease(sstep(STRETCH[4], STRETCH[5], u)))
        val d = dog(u); val c = cobra(u); val yawn = .62f * bump(u, 2.4f, 3.4f, 4.6f, 5.4f)
        val shut = max(bump(u, .6f, 1.4f, 5.4f, 6f), bump(u, 7.4f, 8f, 10.6f, 11.4f))
        posed(t, mix(lie = 1f - d - c, dog = d, cobra = c), sinf(t * 9f) * .03f * yawn, (dog(u - .18f) - d) * 1.1f) { l, r ->
            Face(lidL = max(shut, if (u > 11.6f) blink(t) else 0f), bliss = u in 8.2f..10.4f, yawn = yawn, earL = l, earR = r)
        }
    }

    private val rolling = SPath()
    private val side by lazy { points(BODY, 120) }
    private val back by lazy { points("M-52 0C-62 0 -70 0 -76 -4C-104 -44 -62 -88 0 -92C74 -98 146 -88 164 -46C172 -18 154 0 132 0", 120) }

    /** Over onto her back for a belly rub: [u] from 0, lying, to 1. */
    private fun rollOver(t: Float, u: Float) {
        val pet = petting.felt(t, EveyPetting.HEAD) * (1f - u); val rub = petting.felt(t, EveyPetting.BELLY) * u
        val b = sinf(t * 1.5f); val br = 1f + b * .015f; val q = sstep(.3f, .95f, u)
        val sway = .05f * sinf(t * 1.3f); val kick = rub * sinf(t * 9f) * .09f
        tail(lerp(168f, 150f, u), lerp(-16f, -14f, u), sinf(t * 3.2f) * (.04f + .16f * max(pet, rub)) + .2f * u)
        fun leg(x: Float, y: Float, a: Float, bone: String, foot: String, c: Int, w: Float) {
            if (q > .38f) at(x, y, a - (1f - q) * .5f, q) { line(bone, c, w); line(foot, CREAM, w - 1f) }
        }
        leg(96f, -66f, sway + kick * .4f, "M0 0L26 -46L8 -76", "M11 -71L5 -81", TAN, 24f)
        rolling.reset()
        for (i in 0..120) { val x = lerp(side[i * 2], back[i * 2], u); val y = lerp(side[i * 2 + 1], back[i * 2 + 1], u) * br; if (i == 0) rolling.moveTo(x, y) else rolling.lineTo(x, y) }
        rolling.close()
        k.fs(col(TAN)); k.fill(rolling)
        k.saved {
            k.clip(rolling)
            at(0f, 126f * u) { fill(SADDLE, BLACK); val s = 1f - sstep(0f, .3f, u); if (s > 0f) fillRaw(SHINE, if (dark > .5f) rgba(150, 170, 225, .16f * s) else rgba(255, 240, 205, .14f * s)) }
            at(0f, -95f * (1f - u)) { fill("M-90 -110L180 -110L176 -70C130 -44 20 -36 -84 -48Z", CREAM) }
            if (u < .98f) at(0f, 70f * u) { fill(HAUNCH, TAN2); within(HAUNCH) { fill(HAUNCH_SHADE, TAN) } }
        }
        leg(128f, -58f, -sway * .7f + kick, "M0 0L22 -48L6 -76", "M9 -71L3 -81", TAN2, 26f)
        leg(-34f, -74f, sway * .6f, "M0 0L4 -38L26 -32", "M21 -33L28 -30", TAN, 22f)
        leg(2f, -76f, -sway * .6f - kick * .3f, "M0 0L8 -42L30 -32", "M25 -34L32 -31", TAN2, 22f)
        val left = 1f - sstep(0f, .45f, u)
        if (left > .01f) {
            at(92f, 0f, 0f, left) { paw(0f, 0f, 58f, 21f, true) }
            at(-85f, 0f, 0f, 1f, left) { fill("M31 -128C51 -88 57 -36 41 0L-49 0C-59 -40 -55 -84 -39 -112Z", CREAM) }
            at(-101f, 2f, 0f, left) { paw(-39f, 0f, 66f, 24f, true); paw(39f, 2f, 66f, 24f, true) }
        }
        head(
            lerp(-100f, -114f, u), lerp(-93f + b * 1.7f - 6f * pet, -70f + b * 1.2f, u) - 26f * sinf(PIF * u),
            lerp(-.03f + .10f * pet * sinf(t * 1.7f), 2.75f + .05f * sinf(t * 1.2f) + rub * .04f * sinf(t * 2.6f), u),
            // her ears hang from wherever her head is, and flop over with it
            Face(
                lidL = max(blink(t), sstep(0f, .4f, max(pet, rub))), bliss = max(pet, rub) > .45f,
                earR = max(-1.22f, -2.3f * u) - .15f * pet, earL = lerp(.12f * sstep(.05f, .4f, u) - .15f * pet, -1.62f, sstep(.55f, 1f, u)),
            ),
        )
    }

    /** How high she is, [u] seconds into floating: 0 on the mat, 1 at the top. */
    private fun height(u: Float): Float = floatTop * when {
        u < FALL -> ease(sstep(UP, TOP, u)) * (1f + .035f * sinf((u - TOP) * 1.5f) * sstep(TOP - 1f, TOP + .5f, u))
        u < LAND -> 1f - ((u - FALL) / (LAND - FALL)).let { it * it }
        else -> 0f
    }

    /** She drifts up in her sleep, glowing; opens an eye; sees where she is; and drops. */
    private fun floating(t: Float, u: Float) {
        val h = height(u); val d = u - LAND; val since = max(0f, d)
        val squash = if (d > 0f) kotlin.math.exp(-5.5f * since) * cosf(15f * since) else 0f
        val limp = if (u < FALL) sstep(UP, UP + 1.8f, u) else h
        if (lit > .01f) halo(t, h)
        val look = if (d > 0f) .8f * bump(u, LAND + .05f, LAND + .3f, REST - .6f, REST + .6f) else 0f
        val wide = bump(u, SEE, SEE + .14f, LAND + .5f, LAND + .9f)
        val falling = if (u > FALL && u < LAND) sstep(FALL, FALL + .14f, u) else 0f
        val flop = if (d > 0f) kotlin.math.exp(-4.5f * since) * cosf(10f * since) else 0f
        val peek = 1f - .55f * bump(u, PEEK, PEEK + .18f, SEE, SEE + .1f)
        val awake = if (d > 0f) 1f - sstep(REST - .2f, REST + .7f, u) else 0f
        // left, right: nothing happened
        val glance = .13f * bump(u, LAND + .9f, LAND + 1.2f, LAND + 1.7f, LAND + 2f) - .13f * bump(u, LAND + 1.7f, LAND + 2f, LAND + 2.5f, LAND + 2.85f)
        val alarm = if (u > SEE && d < 0f) -.06f * sinf((u - SEE) * 9f) * sstep(SEE + .2f, SEE + .4f, u) else 0f
        at(24f, -HIGH * h, .018f * sinf(t * 1.1f) * limp * (1f - falling), 1f + .13f * squash, 1f - .2f * squash) {
            k.translate(-24f, 0f)
            posed(t, mix(lie = look, down = (1f - limp) * (1f - look), float = limp * (1f - look)), glance + alarm, 0f, -.16f * limp * (1f + .3f * sinf(t * 1.4f)) - 1.25f * falling - 1.25f * flop) { l, r ->
                val shut = if (awake > .02f) max(1f - awake, blink(t)) else 1f
                Face(lidL = shut, lidR = if (awake > .02f) shut else peek, wide = wide, oh = wide > .3f && d < .4f, earL = l, earR = r)
            }
        }
        if (d > 0f && d < .85f) for (i in 0 until 12) {
            // a puff from under each end of the mat
            val s = if (i % 2 == 1) 1f else -1f; val p = d / .85f; val e = 1f - (1f - p) * (1f - p); val z = (7f + hash1(i * 5.7f) * 9f) * (.5f + e * .7f)
            k.fs(rgba(222, 222, 238, .5f * (1f - p))); ell(k, 20f + s * (150f + hash1(i * 2.3f) * 30f + e * (26f + hash1(i.toFloat()) * 52f)), 8f - e * hash1(i * 4.1f) * 34f, z, z * .8f)
        }
    }

    private fun halo(t: Float, h: Float) {
        val cy = -64f - HIGH * h
        k.saved {
            k.op = Op.LIGHTER
            val r = 250f + 8f * sinf(t * 1.2f); val a = lit * (.55f + .45f * dark)
            k.fs(k.rad(24f, cy, 10f, r, 0f to rgba(255, 214, 140, .42f * a), .45f to rgba(255, 196, 120, .17f * a), 1f to rgba(255, 190, 110, 0f))); k.fillRect(24f - r, cy - r, 2f * r, 2f * r)
            k.ss(rgba(255, 226, 165, .75f * lit)); k.lw = 3f
            k.beginPath(); k.path.circle(-100f, cy - 10f, 92f + 2f * sinf(t * 1.5f)); k.stroke()
            k.lw = 1.6f
            for (i in 0 until 24) {
                val v = i / 24f * TAU + t * .12f; val l = if (i % 2 == 1) 109f else 117f; val c = cosf(v); val s = sinf(v)
                k.line(-100f + c * 100f, cy - 10f + s * 100f, -100f + c * l, cy - 10f + s * l)
            }
        }
        for (i in 0 until 16) {
            val p = fmod(t * .14f + hash1(i * 3.1f), 1f); val z = 2.4f + hash1(i.toFloat()) * 2.6f
            k.fs(rgba(255, 230, 170, lit * .9f * sinf(PIF * p))); ell(k, -170f + hash1(i * 1.9f) * 380f + sinf(t * .9f + i) * 9f, 6f - p * (HIGH + 150f), z, z)
        }
    }

    /** Her mat; [h] is how high she is above it, for her shadow. */
    private fun mat(h: Float) {
        fill("M-206 14L234 14Q240 14 238 20L236 25L-208 25L-212 20Q-212 14 -206 14Z", 0x75638f)
        fill("M-184 -16L212 -16Q218 -16 221 -11L238 15Q240 20 234 20L-206 20Q-213 20 -210 15L-191 -11Q-188 -16 -184 -16Z", 0xa392bd)
        line("M-182 -9L212 -9L229 13L-201 13Z", 0xc0b2d3, 2f)
        oval(231f, 3f, 8f, 19f, 0x8b79a8, -.42f); oval(231f, 3f, 4.6f, 14f, 0x75638f, -.42f)
        k.fs(rgba(40, 28, 60, .16f + .12f * h - .1f * h * h)); ell(k, 18f - 10f * h, 2f, 200f - 70f * h, 9f - 3f * h)
    }

    /** Three small z's drifting up from her, while she sleeps. */
    private fun zs(t: Float, a: Float) {
        if (a < .02f) return
        k.lw = 3f
        for (i in 0 until 3) {
            val p = fmod(t * .16f + i / 3f, 1f); val z = 7.2f + p * 7.2f; val x = -155f - p * 36f + sinf(p * 6f) * 9f; val y = -137f - p * 119f
            k.ss(rgba(255, 245, 225, .7f * sinf(PIF * p) * a))
            k.beginPath(); k.moveTo(x - z, y - z); k.lineTo(x + z, y - z); k.lineTo(x - z, y + z); k.lineTo(x + z, y + z); k.stroke()
        }
    }

    companion object {
        private val SIDES = floatArrayOf(-1f, 1f)

        private const val TAN = 0xc28e57; private const val TAN2 = 0xd5a56c; private const val TAN3 = 0xa87243
        private const val BLACK = 0x3b3331; private const val CREAM = 0xf3eadb; private const val CREAM2 = 0xdfd0ba
        private const val EAR = 0x9c653a; private const val EAR2 = 0x80502d; private const val INK = 0x2a1f1c
        private const val MOUTH = 0x5d2329; private const val FRECKLE = 0xb39a86

        private const val BODY = "M-112 0C-122 -62 -84 -110 -22 -126C52 -146 132 -128 170 -78C191 -46 189 -14 178 0"
        private const val SADDLE = "M-78 -160L170 -160L168 -92C140 -108 104 -104 88 -78C76 -52 56 -30 22 -28C-16 -28 -44 -58 -52 -112Z"
        private const val HAUNCH = "M72 0C58 -52 84 -100 128 -100C172 -98 192 -50 180 0Z"
        private const val HAUNCH_SHADE = "M60 0C110 -20 160 -30 200 -70L200 0Z"
        private const val SHINE = "M-60 -160L190 -160L190 -60C150 -128 60 -138 -20 -112Z"
        private const val HEAD = "M0 -62C38 -64 59 -42 57 -12C56 9 45 20 39 34C35 57 20 67 0 67C-20 67 -35 57 -39 34C-45 20 -56 9 -57 -12C-59 -42 -38 -64 0 -62Z"

        // a round by day: awake, a stretch, a doze, and awake again
        private const val ROUND = 150f
        const val STRETCH_AT = 20f
        private const val DOZE_AT = 55f
        private const val WAKE_AT = 142f
        /** Into down dog, holding, through to up dog, holding, and down. */
        private val STRETCH = floatArrayOf(0f, 2f, 6f, 8f, 11f, 13.2f)

        // floating: when she leaves the mat, is at the top, peeks, sees, falls, lands, and settles
        const val FLOAT_DAY = 80f
        const val FLOAT_NIGHT = 30f
        private const val HIGH = 138f
        private const val UP = .6f
        private const val TOP = 5.6f
        private const val PEEK = 8.3f
        private const val SEE = 8.9f
        private const val FALL = 9.95f
        private const val LAND = 10.3f
        private const val REST = 13.4f
        private const val FLOAT_ENDS = 15.6f
        /** She floats at most this often, however many visits there are. */
        private const val FLOAT_EVERY_MS = 5 * 60_000L

        @Volatile private var lastFloat = 0L
        private fun mayFloat() = lastFloat == 0L || SystemClock.uptimeMillis() - lastFloat > FLOAT_EVERY_MS
        private fun floated() { lastFloat = SystemClock.uptimeMillis() }
        /** For tests: she has not floated yet. */
        internal fun forgetFloating() { lastFloat = 0L }
    }
}
