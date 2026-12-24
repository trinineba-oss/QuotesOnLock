package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.hypot
import kotlin.math.max

/** What she is up to for most of the day. */
internal const val ASLEEP = "Fast asleep"

/**
 * "Evey": the developer's dog, a senior beagle mix, asleep in her brown corduroy bed with her spotted
 * blanket and her orange plush dog, on a slate floor in the evening.
 * She is painted in code from family photos (EveyPainter, with the tests) and shipped as pictures, a part at a time;
 * here they only move. She breathes slowly and an ear twitches now and then; once a minute she wiggles in a dream and lets out a huff,
 * and each minute has a moment of its own: digging at the bed, a dream, a yawn, a long hard look before she storms off, three
 * turns before lying down, watching her ball, seeing to her leg. Stroke her head and she pushes up into the hand; more than twice and she rolls
 * over for a belly rub (EveyPetting). Behind her are a wood-plank
 * wall with her plaid reindeer ribbon and a window at dusk; her ball has rolled to the front. She sits below where the quote card goes.
 */
internal class EveyScene : SketchScene() {
    override val still = 2f

    private val wx = 270f
    private val wy = 300f
    private val ww = 540f
    private val wh = 640f
    // everything near the floor sits this much higher than first drawn, so the app's bottom bar doesn't cover her
    private val LIFT = 210f
    private val floor = 1720f - LIFT

    private val stars = Rnd(3).let { r -> Array(40) { floatArrayOf(wx + r.f() * ww, wy + r.f() * wh * 0.5f, 0.3f + 0.5f * r.f(), 1.5f + r.f() * 2f) } }

    /** Evey and her bed are drawn a little larger than the sketch, about the bed's centre. */
    private fun big(k: Sk) { k.translate(0f, -LIFT); k.translate(540f, 1990f); k.scale(1.3f); k.translate(-540f, -1990f) }

    private fun pow(x: Float, n: Int): Float { var v = 1f; repeat(n) { v *= x }; return v }

    private fun path(f: SPath.() -> Unit) = SPath().apply(f)

    // ---- her pictures, and where each goes in the bed's space ----

    private class Part(val id: Int, val x: Float, val y: Float, val w: Float, val h: Float)

    private val back = Part(R.drawable.evey_back, 0f, 0f, 1080f, 2340f)
    private val body = Part(R.drawable.evey_body, 268f, 1785f, 590f, 330f)
    private val neck = Part(R.drawable.evey_neck, 296f, 1965f, 245f, 190f)
    private val front = Part(R.drawable.evey_front, 120f, 1950f, 840f, 270f)
    private val drape = Part(R.drawable.evey_drape, 520f, 1965f, 390f, 250f)
    private val tail = Part(R.drawable.evey_tail, 610f, 1935f, 260f, 210f)
    private val head = Part(R.drawable.evey_head, 305f, 1870f, 195f, 245f)
    private val hpaw = Part(R.drawable.evey_hpaw, 524f, 2057f, 144f, 88f)
    private val shank = Part(R.drawable.evey_shank, 610f, 1985f, 230f, 165f)
    private val bend = Part(R.drawable.evey_bend, 330f, 1880f, 250f, 230f)
    private val paw1 = Part(R.drawable.evey_paw1, 254f, 2058f, 136f, 98f)
    private val paw2 = Part(R.drawable.evey_paw2, 414f, 2070f, 136f, 98f)
    private val leg1 = Part(R.drawable.evey_leg1, 270f, 2026f, 146f, 114f)
    private val leg2 = Part(R.drawable.evey_leg2, 392f, 2030f, 142f, 122f)
    private val earFar = Part(R.drawable.evey_ear_far, 436f, 1885f, 110f, 235f)
    private val earNear = Part(R.drawable.evey_ear_near, 256f, 1885f, 110f, 235f)
    private val shade = Part(R.drawable.evey_shade, 300f, 1960f, 560f, 140f)
    private val tailUp = Part(R.drawable.evey_tail_up, 750f, 1710f, 120f, 210f)
    private val stand = Part(R.drawable.evey_stand, 310f, 1725f, 540f, 295f)
    private val hindFar = Part(R.drawable.evey_hind_far, 620f, 1876f, 160f, 201f)
    private val foreFar = Part(R.drawable.evey_fore_far, 408f, 1890f, 152f, 193f)
    private val hindNear = Part(R.drawable.evey_hind_near, 660f, 1866f, 200f, 229f)
    private val foreNear = Part(R.drawable.evey_fore_near, 332f, 1886f, 168f, 207f)

    private val ball = Part(R.drawable.evey_ball, -46f, -46f, 92f, 92f)
    private val ballLight = Part(R.drawable.evey_ball_light, -60f, -46f, 120f, 106f)
    private val reachP = Part(R.drawable.evey_reach, 215f, 1880f, 290f, 290f)


    // her body and legs at every few degrees of a turn, from going away (-90) through side on (0) to facing you (90)
    private val headTurns = arrayOf(
        Part(R.drawable.evey_head_turn0, 488f, 1880f, 184f, 235f),
        Part(R.drawable.evey_head_turn1, 473.22f, 1880f, 201.8f, 235f),
        Part(R.drawable.evey_head_turn2, 452.27f, 1880f, 232.16f, 235f),
        Part(R.drawable.evey_head_turn3, 433.51f, 1880f, 258.54f, 235f),
        Part(R.drawable.evey_head_turn4, 417.25f, 1880f, 280.49f, 235f),
        Part(R.drawable.evey_head_turn5, 403.78f, 1880f, 297.65f, 235f),
        Part(R.drawable.evey_head_turn6, 393.32f, 1880f, 309.71f, 235f),
        Part(R.drawable.evey_head_turn7, 386.06f, 1880f, 316.48f, 235f),
        Part(R.drawable.evey_head_turn8, 382.12f, 1880f, 317.83f, 235f),
        Part(R.drawable.evey_head_turn9, 381.56f, 1880f, 313.74f, 235f),
        Part(R.drawable.evey_head_turn10, 384.39f, 1880f, 304.28f, 235f),
        Part(R.drawable.evey_head_turn11, 390.58f, 1880f, 289.62f, 235f),
        Part(R.drawable.evey_head_turn12, 400f, 1880f, 272f, 235f),
        Part(R.drawable.evey_head_turn13, 390.58f, 1880f, 289.62f, 235f),
        Part(R.drawable.evey_head_turn14, 384.39f, 1880f, 304.28f, 235f),
        Part(R.drawable.evey_head_turn15, 381.56f, 1880f, 313.74f, 235f),
        Part(R.drawable.evey_head_turn16, 382.12f, 1880f, 317.83f, 235f),
        Part(R.drawable.evey_head_turn17, 386.06f, 1880f, 316.48f, 235f),
        Part(R.drawable.evey_head_turn18, 393.32f, 1880f, 309.71f, 235f),
        Part(R.drawable.evey_head_turn19, 403.78f, 1880f, 297.65f, 235f),
        Part(R.drawable.evey_head_turn20, 417.25f, 1880f, 280.49f, 235f),
        Part(R.drawable.evey_head_turn21, 433.51f, 1880f, 258.54f, 235f),
        Part(R.drawable.evey_head_turn22, 452.27f, 1880f, 232.16f, 235f),
        Part(R.drawable.evey_head_turn23, 473.22f, 1880f, 201.8f, 235f),
        Part(R.drawable.evey_head_turn24, 488f, 1880f, 184f, 235f),
    )
    private val upFore = Part(R.drawable.evey_up_fore, 520f, 1925f, 120f, 140f)
    private val upThigh = Part(R.drawable.evey_up_thigh, 500f, 1922f, 160f, 152f)
    private val upShank = Part(R.drawable.evey_up_shank, 500f, 1922f, 160f, 152f)
    // and rolling over, from her side (0) to her back (135 degrees)
    private val rolls = arrayOf(
        Part(R.drawable.evey_roll0, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll1, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll2, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll3, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll4, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll5, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll6, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll7, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll8, 316f, 1722f, 532f, 300f),
        Part(R.drawable.evey_roll9, 316f, 1722f, 532f, 300f),
    )
    private val turns = arrayOf(
        Part(R.drawable.evey_turn0, 464.74f, 1700f, 230.53f, 350f),
        Part(R.drawable.evey_turn1, 471.67f, 1700f, 249.92f, 350f),
        Part(R.drawable.evey_turn2, 449.29f, 1700f, 296f, 350f),
        Part(R.drawable.evey_turn3, 427.84f, 1700f, 341.02f, 350f),
        Part(R.drawable.evey_turn4, 407.74f, 1700f, 380.6f, 350f),
        Part(R.drawable.evey_turn5, 389.55f, 1700f, 414.06f, 350f),
        Part(R.drawable.evey_turn6, 372.55f, 1700f, 444.47f, 350f),
        Part(R.drawable.evey_turn7, 357.71f, 1700f, 469.5f, 350f),
        Part(R.drawable.evey_turn8, 341.84f, 1700f, 492.07f, 350f),
        Part(R.drawable.evey_turn9, 326.51f, 1700f, 512.5f, 350f),
        Part(R.drawable.evey_turn10, 314.79f, 1700f, 526.12f, 350f),
        Part(R.drawable.evey_turn11, 308.49f, 1700f, 531.37f, 350f),
        Part(R.drawable.evey_turn12, 308f, 1700f, 528f, 350f),
        Part(R.drawable.evey_turn13, 307.71f, 1700f, 532.85f, 350f),
        Part(R.drawable.evey_turn14, 310.38f, 1700f, 529.2f, 350f),
        Part(R.drawable.evey_turn15, 316.21f, 1700f, 516.98f, 350f),
        Part(R.drawable.evey_turn16, 325.56f, 1700f, 498.66f, 350f),
        Part(R.drawable.evey_turn17, 337.77f, 1700f, 473.07f, 350f),
        Part(R.drawable.evey_turn18, 352.74f, 1700f, 443.08f, 350f),
        Part(R.drawable.evey_turn19, 365.58f, 1700f, 412.74f, 350f),
        Part(R.drawable.evey_turn20, 381.3f, 1700f, 376.93f, 350f),
        Part(R.drawable.evey_turn21, 399.27f, 1700f, 337.81f, 350f),
        Part(R.drawable.evey_turn22, 420.63f, 1700f, 295.95f, 350f),
        Part(R.drawable.evey_turn23, 445.49f, 1700f, 249.54f, 350f),
        Part(R.drawable.evey_turn24, 473.33f, 1700f, 213.33f, 350f),
    )
    private val foreTurns = arrayOf(
        Part(R.drawable.evey_fore_turn0, 500f, 1896f, 160f, 187f),
        Part(R.drawable.evey_fore_turn1, 500f, 1896f, 160f, 187f),
        Part(R.drawable.evey_fore_turn2, 500f, 1896f, 160f, 187f),
        Part(R.drawable.evey_fore_turn3, 500f, 1896f, 160f, 187f),
        Part(R.drawable.evey_fore_turn4, 500f, 1896f, 160f, 187f),
    )
    private val hindTurns = arrayOf(
        Part(R.drawable.evey_hind_turn0, 500f, 1876f, 160f, 209f),
        Part(R.drawable.evey_hind_turn1, 500f, 1876f, 160f, 209f),
        Part(R.drawable.evey_hind_turn2, 500f, 1876f, 160f, 209f),
        Part(R.drawable.evey_hind_turn3, 500f, 1876f, 160f, 209f),
        Part(R.drawable.evey_hind_turn4, 500f, 1876f, 160f, 209f),
    )

    private fun put(k: Sk, p: Part) { picture(p.id, p.w, p.h)?.let { k.draw(it, p.x, p.y) } }

    // ---- up on her feet: she gets up to dig, to stretch or to turn round, and drops back into the bed ----

    /** Her on her feet, as [p] has her: her front end rises first, then her rump, and each foreleg reaches and drags. */
    private fun standing(k: Sk, t: Float, p: Pose, ph: Float, wag: Float) {
        k.saved {
            // still low, her body is a mound in the bed; standing, it is carried on her legs
            k.translate(790f, 1960f + 92f * (1f - p.rump)); k.rotate(.235f * (p.front - p.rump)); k.scale(1f, 1f + .10f * (1f - p.up)); k.translate(-790f, -1960f)
            k.translate(0f, 2050f); k.scale(1f + .02f * p.crouch, 1f - .045f * p.crouch); k.translate(0f, -2050f)
            if (p.up > .4f) k.saved { k.alpha *= min1((p.up - .4f) * 1.8f); put(k, shade) }
            val legs = 1f - p.circling // the ones she turns on take over from these
            fun foreleg(l: Part, sx: Float, sy: Float, u: Float) = k.saved {
                // reach forward with the paw lifted, then drag it back through the blanket
                val a = (sinf(u) * .46f + .04f) * p.dig; val lifted = (.5f + .5f * cosf(u)) * p.dig
                k.translate(sx + 6f * p.bow, sy + 8f * p.dig + 62f * p.bow); k.rotate(a + 1.22f * p.bow + (if (sx > 440f) -.10f * p.bow else 0f)); k.scale(1f, 1f - .20f * lifted); k.translate(-sx, -sy); k.alpha = legs; put(k, l)
            }
            k.saved { k.alpha = legs; put(k, hindFar) }
            foreleg(foreFar, 470f, 1945f, ph + PIF)
            k.saved {
                // shoulders go down into it, rump stays up and rocks with the work
                k.translate(790f + 3f * sinf(ph) * p.dig, 1960f); k.rotate(-.075f * p.dig - .165f * p.bow + sinf(ph * 2f) * .010f * p.dig); k.scale(1f, 1f + .01f * sinf(t * 3f) * (1f - p.stern) + .045f * wakeRamp(-p.nod, 0f, 9f)); k.translate(-790f, -1960f)
                k.saved { k.translate(800f, 1838f); k.rotate(wag); k.scale(1.3f, 1.15f); k.translate(-802f, -1890f); k.alpha = p.stand * legs; put(k, tailUp); k.alpha = 1f }
                put(k, stand)
            }
            k.saved { k.alpha = legs; put(k, hindNear) }
            foreleg(foreNear, 414f, 1950f, ph)
        }
    }

    /**
     * Her on her back: her body rolls over, her hind legs come up into the air, her front paws fold on
     * her chest, curled and limp, and while her belly is rubbed the near hind leg kicks and kicks, as if it were doing the scratching itself.
     */
    private fun bellyUp(k: Sk, t: Float, p: Pose) {
        val over = min1(p.over); val rho = 125f * p.over + 2.5f * sinf(t * 9f) * p.rub * over; val r = rho / 180f * PIF; val rc = cosf(r); val rs = sinf(r)
        val kick = petting.rubbing(t) * over; val y0 = 1950f - 22f * sinf(PIF * over); val sx = -4f * p.over; val thin = 1f - .06f * over // room for her hips inside the bed
        k.saved {
            // while she is still on her side the picture is stretched to the lying dog it takes over from
            k.translate(580f + sx, y0); k.scale(thin, 1.06f - .06f * over + .012f * sinf(t * 2.2f)); k.translate(-580f, -1850f)
            turned(k, rolls, rho / 135f * 180f - 90f, (1f - p.stand) * wakeRamp(over, 0f, .05f), true)
        }
        val out = wakeRamp(over, .30f, .85f); if (out <= 0f) return
        // each leg stands where it joins her as she rolls; the far pair is behind
        fun leg(x: Float, dy: Float, z: Float, tilt: Float, size: Float, draw: () -> Unit) = k.saved {
            k.translate(580f + (x - 580f) * thin + sx, y0 + (dy * rc - z * rs) * 1f); k.rotate(tilt * over); k.scale(size, size * (.35f + .65f * out)); k.translate(-580f, -2030f); k.alpha = min1(out * 2.5f); draw()
        }
        val sway = .05f * sinf(t * 1.9f); val bounce = .10f * kick * sinf(t * 21f + 1f)
        fun hind(x: Float, z: Float, tilt: Float, size: Float, shake: Float) = leg(x, 44f, z, tilt, size) {
            // the kick: her thigh jerks and her foot flies after it, about seven times a second
            val a = shake * sinf(t * 44f); val b = shake * sinf(t * 44f - .9f)
            k.saved { k.translate(580f, 2040f); k.rotate(.16f * a); k.translate(-580f, -2040f)
                k.saved { k.translate(580f, 1990f); k.rotate(-.10f + .42f * b); k.scale(1f, 1f - .16f * shake * (.5f + .5f * sinf(t * 44f - .4f))); k.translate(-580f, -2040f); put(k, upShank) }
                put(k, upThigh) }
        }
        // her front paws, folded on her chest: they tighten a little with each rub, and one twitches while she waits for more
        val beg = pow(max(0f, sinf(t * 1.3f)), 12) * sinf(t * 15f) * .10f * (1f - p.rub)
        hind(716f, 40f, .10f + sway * .6f, .92f, .12f * kick)
        leg(500f, 20f, 64f, -2.10f + sway * .4f - bounce * .5f, .94f) { put(k, upFore) }
        leg(506f, 20f, -72f, -.84f + sway * .5f + bounce * .5f + beg, 1f) { put(k, upFore) }
        hind(748f, -44f, .38f + sway * .5f, 1f, kick)
        k.alpha = 1f
    }

    /** Draws the picture of [set] for [deg] (-90 to 90), one blending into the next and stretched to the width between them. */
    private fun turned(k: Sk, set: Array<Part>, deg: Float, a: Float, fit: Boolean) {
        val f = clampf((deg + 90f) / 180f * (set.size - 1), 0f, set.size - 1.001f); val i = f.toInt(); val q = f - i; val l = set[i]; val m = set[i + 1]
        val x = lerp(l.x, m.x, q); val w = lerp(l.w, m.w, q)
        fun one(p: Part, al: Float) { picture(p.id, p.w, p.h)?.let { k.alpha = al; if (fit) k.draw(it, x, p.y, w, p.h) else k.draw(it, p.x, p.y) } }
        one(l, a); if (q > .02f) one(m, a * ease(q)); k.alpha = 1f
    }

    /**
     * Her going round in the bed before she lies down: [turn] in radians, 0 facing left, then toward you, right, and
     * away. [a] fades it in over her standing still. [head] draws her head where it falls.
     * Her feet stay where they are put: while a foot is down her body goes round over it ([spin], how far for each radian of
     * [step]) or past it ([pace], how far for each), and then it is picked up and set down ahead.
     */
    private fun turning(k: Sk, turn: Float, step: Float, spin: Float, pace: Float, a: Float, wag: Float, rise: (Float) -> Float, rim: (Float) -> Float, head: (Float, Float, Float) -> Unit) {
        val c = cosf(turn); val s = sinf(turn); val flip = if (c < 0f) -1f else 1f
        val deg = kotlin.math.atan2(s, kotlin.math.abs(c)) * 180f / PIF
        val going = min1(max(kotlin.math.abs(spin) * 7f, kotlin.math.abs(pace) / 16f))
        val bob = -3f * (1f - cosf(step * 2f)) * a * going; val sway = .010f * sinf(step) * a * going
        // stepping over the side of the bed, her front end goes up and over first, then her rump
        val foreUp = rise(580f - 140f * c); val hindUp = rise(580f + 150f * c); val climb = (foreUp + hindUp) / 2f
        // her body tips with the climb, and her hips, shoulders and tail go with it
        val tip = sway + (hindUp - foreUp) / 330f * c; val tc = cosf(tip); val ts = sinf(tip)
        fun onX(x: Float, y: Float) = 580f + (x - 580f) * tc - (y - 2050f) * ts
        fun onY(x: Float, y: Float) = 2050f + bob + climb + (x - 580f) * ts + (y - 2050f) * tc
        // her head comes round from behind her shoulder to in front of it
        val fore = clampf((s + .58f) / .07f, 0f, 1f)
        if (fore < 1f) k.saved { k.translate(0f, foreUp); head(c, s, 1f) }
        // each leg hangs from its place on her body and goes round with it, lifting and swinging through as it steps
        fun leg(set: Array<Part>, bx: Float, bz: Float, hip: Float, p: Float, front: Boolean) {
            val near = -bx * s + bz * c
            val al = if (front) clampf((near + 14f) / 28f, 0f, 1f) else 1f; if (al <= 0f) return
            // the foot: down and still for the longer part of each step, then up, through, and down ahead of her
            val u = fmod(p, 2f * PIF) / (2f * PIF); val down = .62f; val reach = down * PIF
            val ahead = if (u < down) lerp(reach, -reach, u / down) else lerp(-reach, reach, ease((u - down) / (1f - down)))
            val lifted = if (u < down) 0f else sinf(PIF * (u - down) / (1f - down)) * going
            val at = turn + spin * ahead; val fc = cosf(at); val fs = sinf(at)
            k.saved {
                val hx = 580f + bx * c + bz * s; val hy = hip + .12f * near; val x = onX(hx, hy); val y = onY(hx, hy)
                val fx = 580f + bx * fc + bz * fs - pace * ahead * c; val dx = fx - x; val dy = 2050f + .12f * (-bx * fs + bz * fc) + kotlin.math.min(rise(fx), rim(fx)) - y
                val long = 2050f - hip; val size = 1f + .10f * near / 230f
                k.translate(x, y); k.rotate(-kotlin.math.atan2(dx, dy)); k.scale(flip * size, clampf(hypot(dx, dy) / long, .72f, 1.3f) * (1f - .20f * lifted)); k.translate(-580f, -hip)
                turned(k, set, deg, a * al, false)
            }
        }
        fun legs(front: Boolean) {
            leg(hindTurns, 118f, -46f, 1920f, step, front); leg(foreTurns, -100f, -42f, 1940f, step + PIF, front)
            leg(hindTurns, 180f, 46f, 1920f, step + PIF, front); leg(foreTurns, -164f, 42f, 1940f, step, front)
        }
        fun tailNow() = k.saved { val tx = 580f + 208f * c; val ty = 1832f - 26f * s; k.translate(onX(tx, ty), onY(tx, ty)); k.rotate(tip + wag - .10f * s * flip); k.scale(1.3f * flip * (.7f + .3f * kotlin.math.abs(c)), 1.15f); k.translate(-802f, -1890f); k.alpha = a; put(k, tailUp); k.alpha = 1f }
        legs(false)
        if (s > -.15f) tailNow()
        k.saved { k.translate(580f, 2050f + bob + climb); k.rotate(tip); k.scale(flip, 1f); k.translate(-580f, -2050f); turned(k, turns, deg, a, true) }
        if (s <= -.15f) tailNow()
        legs(true)
        if (fore > 0f) k.saved { k.translate(0f, foreUp); head(c, s, ease(fore)) }
    }

    private val tufts = Rnd(19).let { r -> Array(9) { floatArrayOf(r.f(), 90f + r.f() * 190f, 60f + r.f() * 90f, 4f + r.f() * 5f, r.f() * 6f) } }

    /** Wisps of the blanket thrown up behind her paws, [strength] 0 to 1. */
    private fun fluff(k: Sk, t: Float, strength: Float) {
        if (strength <= .02f) return
        for (f in tufts) {
            val u = fmod(t * 1.5f + f[0], 1f)
            val x = 440f + f[1] * u; val y = 2046f - f[2] * 4f * u * (1f - u) * .9f + 10f * u
            k.fs(rgba(244, 235, 218, .85f * strength * sinf(PIF * u)))
            ell(k, x, y, f[3], f[3] * .7f, f[4] + u * 5f); ell(k, x + f[3] * .6f, y - f[3] * .4f, f[3] * .6f, f[3] * .5f, f[4])
        }
    }

    /** Her eyes, [open] from 0 (asleep) to 1. Drawn live so she can blink. */
    private fun eyes(k: Sk, open: Float, judge: Float, lx: Float, ly: Float, yaw: Float = 0f, bliss: Float = 0f) {
        k.cap = Paint.Cap.ROUND
        for ((ex, ey, s) in listOf(Triple(366f, 1974f, -1f), Triple(436f, 1974f, 1f))) {
            // as her head turns each eye goes round with it, narrowing, until the far one is behind the bridge of her nose
            val wide = cosf(yaw + s * .50f) / cosf(.50f); if (wide < .27f) continue
            k.save(); if (yaw != 0f) { k.alpha *= clampf((wide - .27f) / .14f, 0f, 1f); k.translate(402f + s * 35f * cosf(yaw) + 66f * sinf(yaw), ey - 7f + .12f * (66f * cosf(yaw) - s * 35f * sinf(yaw))); k.scale(min1(wide), 1f); k.translate(-ex, -ey) }
            if (open < .08f && bliss > .5f) {
                // shut in perfect happiness: two little arches
                k.ss(rgba(110, 80, 58, .30f)); k.lw = 7f; k.beginPath(); k.moveTo(ex - 14f, ey + 4f); k.quadTo(ex, ey - 13f, ex + 14f, ey + 4f); k.stroke()
                k.ss(rgba(52, 34, 26, .94f)); k.lw = 3.2f; k.beginPath(); k.moveTo(ex - 14f, ey + 4f); k.quadTo(ex, ey - 13f, ex + 14f, ey + 4f); k.stroke()
            } else if (open < .08f) {
                // asleep: a soft lid and its dark seam, sloping down and out
                k.ss(rgba(110, 80, 58, .35f)); k.lw = 6f; k.beginPath(); k.moveTo(ex - s * 13f, ey - 2f); k.quadTo(ex + s * 1f, ey + 7f, ex + s * 15f, ey + 4f); k.stroke()
                k.ss(rgba(52, 34, 26, .92f)); k.lw = 2.8f; k.beginPath(); k.moveTo(ex - s * 13f, ey - 2f); k.quadTo(ex + s * 1f, ey + 6.5f, ex + s * 15f, ey + 3.5f); k.stroke()
                k.ss(rgba(110, 80, 58, .32f)); k.lw = 1.6f; k.beginPath(); k.moveTo(ex - s * 11f, ey - 9f); k.quadTo(ex + s * 2f, ey - 9f, ex + s * 13f, ey - 3f); k.stroke()
            } else {
                val up = 19f * open; val dn = 13f * (.4f + .6f * open)
                val eye = path { moveTo(ex - s * 15f, ey + 3f); bezTo(ex - s * 9f, ey - up, ex + s * 9f, ey - up, ex + s * 16f, ey + 2f); bezTo(ex + s * 8f, ey + dn, ex - s * 7f, ey + dn, ex - s * 15f, ey + 3f); close() }
                k.fs(hex(0x1a0f0a)); k.fill(eye)
                k.saved {
                    k.clip(eye); k.translate(lx, ly)
                    k.fs(k.rad(ex, ey - 1f, 2f, 14f, 0f to hex(0x0a0504), .42f to hex(0x1d0f08), .8f to hex(0x5a341b), 1f to hex(0x2a170d))); k.dot(ex, ey - 1f, 14f)
                    k.fs(rgba(190, 140, 90, .30f)); ell(k, ex, ey + 6f, 8f, 3.5f)
                    k.translate(-lx * .6f, -ly * .6f); k.fs(rgba(20, 10, 6, .45f)); ell(k, ex + lx * -.4f, ey - up * .72f, 17f, 5f)
                    k.fs(rgba(255, 250, 242, .92f)); k.dot(ex + 4.5f, ey - 4.5f, 2.9f); k.fs(rgba(255, 250, 242, .35f)); k.dot(ex - 4f, ey + 3.5f, 1.6f)
                }
                k.ss(rgba(38, 24, 18, .95f)); k.lw = 2.8f; k.stroke(eye)
                if (judge > 0f) {
                    // a flat, heavy upper lid, lower toward her nose: the look
                    k.ss(rgba(52, 34, 26, judge)); k.lw = 4.5f; k.line(ex - s * 16f, ey - up * .40f + 3f, ex + s * 16f, ey - up * .55f - 2f)
                    k.ss(rgba(110, 80, 58, .5f * judge)); k.lw = 3f; k.line(ex - s * 14f, ey - 15f, ex + s * 15f, ey - 21f)
                }
                // worried brows, as beagles have
                k.ss(rgba(120, 86, 60, .40f)); k.lw = 2.2f; k.beginPath(); k.moveTo(ex - s * 14f, ey - 19f); k.quadTo(ex + s * 1f, ey - 24f, ex + s * 15f, ey - 13f); k.stroke()
            }
            k.restore()
        }
        k.cap = Paint.Cap.BUTT
    }

    /** One side of her lips, from under her nose back to the corner: how far forward, how high, and how far out. */
    private val lips = arrayOf(floatArrayOf(164f, 2056f, 0f), floatArrayOf(161.6f, 2058f, 9.6f), floatArrayOf(156.8f, 2059.7f, 17.9f), floatArrayOf(149.9f, 2061f, 24.4f), floatArrayOf(141.6f, 2061.7f, 28.2f), floatArrayOf(132.5f, 2061.6f, 29.5f), floatArrayOf(123.8f, 2060.8f, 28.8f), floatArrayOf(115f, 2059.3f, 28.5f), floatArrayOf(106.3f, 2057.3f, 28.5f), floatArrayOf(97.5f, 2054.8f, 29f), floatArrayOf(88.8f, 2053.3f, 28.5f), floatArrayOf(80f, 2053f, 26f))

    /** Her lips on her turned head: each stretch shows while that part of her muzzle faces you. */
    private fun mouth(k: Sk, yaw: Float, a: Float) {
        val c = cosf(yaw); val s = sinf(yaw); k.cap = Paint.Cap.ROUND
        for (d in floatArrayOf(-1f, 1f)) for (i in 1 until lips.size) {
            val p = lips[i - 1]; val q = lips[i]; val df = q[0] - p[0]; val dz = q[2] - p[2]; val n = kotlin.math.sqrt(df * df + dz * dz)
            val v = clampf(((dz * c + d * df * s) / n - .02f) / .25f, 0f, 1f) * a; if (v <= 0f) continue // which way it faces
            fun x(u: FloatArray) = 402f + u[0] * s + d * u[2] * c
            fun y(u: FloatArray) = u[1] + .12f * (u[0] * c - d * u[2] * s)
            k.ss(rgba(70, 50, 42, .16f * v)); k.lw = 6f; k.line(x(p), y(p), x(q), y(q)); k.ss(rgba(50, 34, 30, .84f * v)); k.lw = 2.1f; k.line(x(p), y(p), x(q), y(q))
        }
        k.cap = Paint.Cap.BUTT
    }

    /** Her nose on her turned head, a wet black button on the very end of it. */
    private fun nose(k: Sk, yaw: Float, a: Float) {
        val c = cosf(yaw); val s = sinf(yaw); val side = if (s < 0f) -1f else 1f; val e = kotlin.math.abs(s)
        fun x(f: Float, z: Float) = 402f + f * s + z * c
        val nx = x(152f, 0f); val ny = 2019f + .12f * 152f * c; val w = kotlin.math.sqrt(pow(25.5f * c, 2) + pow(17f * s, 2)); k.alpha = a; k.cap = Paint.Cap.ROUND
        if (c > .1f) { k.ss(rgba(50, 34, 30, .8f * min1((c - .1f) * 4f))); k.lw = 2f; k.line(x(163f, 0f), ny + 19f, x(lips[0][0], 0f), lips[0][1] + .12f * lips[0][0] * c) }
        // drawn as if she faced left, and mirrored
        k.translate(nx, ny); k.scale(-side, 1f)
        for (i in 0..2) { k.fs(rgba(70, 48, 38, .16f)); ell(k, 0f, 3f, w + 5f - i * 2f, 22f - i * 2f) }
        val n = path { moveTo(-w * .1f * e, -19f); bezTo(w * .75f, -20f, w * 1.08f, -9f, w, 0f); bezTo(w * .95f, 11f, w * .45f, 15f, w * (.22f - .2f * e), 20f); quadTo(-w * .25f * e, 23f, -w * (.22f + .3f * e), 19f); bezTo(-w * .6f, 14f, -w, 10f, -w, 0f); bezTo(-w * 1.06f, -12f, -w * .7f, -20f, -w * .1f * e, -19f); close() }
        k.fs(k.lin(0f, -20f, 0f, 22f, 0f to hex(0x57494a), .35f to hex(0x2c2323), 1f to hex(0x120d0d))); k.fill(n)
        k.clip(n)
        for (i in 0 until 46) { k.fs(rgba(255, 240, 235, .07f)); k.dot(w * (fmod(i * .618f, 1f) * 2f - 1f), -19f + fmod(i * .3819f + i * .017f, 1f) * 40f, 1.2f) }
        for (d in floatArrayOf(-1f, 1f)) {
            val face = c * .8f + d * e * .62f; if (face < .12f) continue
            val hx = -163f * e + d * 13f * c; val o = 152f * e
            k.fs(hex(0x050303)); ell(k, hx + o, 4f, 6.4f * face, 5f, d * .4f); k.ss(hex(0x050303)); k.lw = 2.4f
            k.beginPath(); k.moveTo(-160f * e + o + d * 17f * c, 5f); k.quadTo(-152f * e + o + d * 24f * c, 8f, -148f * e + o + d * 25f * c, 2f); k.stroke()
        }
        for (i in 0..2) { k.fs(rgba(255, 246, 240, .22f)); ell(k, -2f * e, -12f, w * (.56f - .1f * i), 4.4f - i) }
        k.cap = Paint.Cap.BUTT
    }

    /** Takes the smile off her face: fur over the turned-up corners of her mouth, and a flat line in their place. */
    private fun unsmiling(k: Sk, a: Float) {
        for (d in intArrayOf(-1, 1)) {
            k.blurred(2.2f) { k.cap = Paint.Cap.ROUND; k.ss(rgba(226, 219, 210, a)); k.lw = 9f; k.beginPath(); k.moveTo(402f + d * 7f, 2074f); k.quadTo(402f + d * 20f, 2080f, 402f + d * 37f, 2066f); k.stroke() }
            for (i in 0..11) { k.ss(rgba(if (i % 3 == 0) 190 else 246, if (i % 3 == 0) 180 else 242, if (i % 3 == 0) 170 else 236, .7f * a)); k.lw = 1f; val x = 402f + d * (6f + i * 2.8f); val y = 2068f + (i * 5 % 7); k.line(x, y, x + d * 1.6f, y + 7f) }
            k.ss(rgba(58, 42, 36, .9f * a)); k.lw = 2.4f; k.beginPath(); k.moveTo(402f, 2070f); k.quadTo(402f + d * 14f, 2073f, 402f + d * 33f, 2078f); k.stroke(); k.cap = Paint.Cap.BUTT
        }
    }

    /** Her head with her mouth [m] open, 0 to 1: the muzzle lifts, the jaw drops, and there is her tongue. */
    private fun yawning(k: Sk, m: Float) {
        if (m < .02f) { put(k, head); return }
        val cut = 2076f; val up = 12f * m; val drop = 50f * m
        k.saved {
            val mouth = path { moveTo(364f, cut - up - 10f); bezTo(362f, cut + drop * .5f, 370f, cut + drop + 4f, 402f, cut + drop + 8f); bezTo(434f, cut + drop + 4f, 442f, cut + drop * .5f, 440f, cut - up - 10f); close() }
            k.fs(k.lin(0f, cut - up, 0f, cut + drop, 0f to hex(0x2a0d10), .6f to hex(0x571f24), 1f to hex(0x7c3236))); k.fill(mouth)
            k.saved {
                k.clip(mouth)
                val ty = cut + drop - 10f * m
                k.fs(k.lin(0f, ty - 26f * m, 0f, ty + 12f, 0f to hex(0xc9777a), 1f to hex(0xe39b98))); ell(k, 402f, ty, 21f, 22f * m)
                k.ss(rgba(140, 60, 66, .55f)); k.lw = 2f; k.line(402f, ty - 17f * m, 402f, ty + 8f)
            }
        }
        // the jaw, then the rest of her head over it
        k.saved { k.beginPath(); k.rect(300f, cut + drop, 210f, 60f); k.clip(); k.translate(402f, drop); k.scale(1f - .10f * m, 1f); k.translate(-402f, 0f); put(k, head) }
        k.fs(rgba(244, 238, 226, .95f * m)); for (sd in floatArrayOf(-1f, 1f)) { k.fill(path { moveTo(402f + sd * 27f, cut - up - 6f); lineTo(402f + sd * 19f, cut - up - 6f); lineTo(402f + sd * 22f, cut - up + 5f * m); close() }) }
        k.saved { k.beginPath(); k.rect(300f, 1860f, 210f, cut - 1860f - up); k.clip(); k.translate(0f, -up); put(k, head) }
    }

    /** Her lower jaw as she nibbles, open by [a]: quick little bites with her front teeth. */
    private fun jaw(k: Sk, c: Float, s: Float, a: Float) = k.saved {
        k.translate(402f + 126f * s, 2058f + 12f * c + 8f * a); k.rotate(.04f + .12f * a)
        k.fs(hex(0xe6dccd)); ell(k, 0f, 4f, 27f, 12f); k.cap = Paint.Cap.ROUND
        for (i in 0..16) { val x = -22f + i * 2.7f; val y = 4f + 11f * kotlin.math.sqrt(max(0f, 1f - pow(x / 27f, 2))); k.ss(if (i % 3 == 0) rgba(196, 180, 162, .9f) else rgba(246, 240, 230, .95f)); k.lw = 1.5f; k.line(x + 4f, y - 6f, x - 1f, y + 2.5f) }
        k.fs(hex(0x5a282b)); ell(k, 5f, -2f, 21f, 6f); k.fs(rgba(246, 239, 226, .9f)); for (i in 0..2) ell(k, 15f + i * 3.6f, .5f, 1.6f, 2.4f); k.cap = Paint.Cap.BUTT
    }

    /** Her tongue, out by [a], from her lips at [x], [y] down onto her leg. */
    private fun licking(k: Sk, x: Float, y: Float, a: Float) = k.saved {
        k.translate(x, y); k.rotate(-.85f)
        val len = 34f * a; val t = path { moveTo(-13f, -8f); bezTo(-14f, len * .5f, -11f, len, 0f, len); bezTo(11f, len, 13f, len * .5f, 11f, -8f); close() }
        k.fs(k.lin(0f, -6f, 0f, len, 0f to hex(0xb9666a), 1f to hex(0xe8a19c))); k.fill(t)
        k.ss(rgba(140, 60, 66, .5f)); k.lw = 1.8f; k.line(-.5f, 0f, -.5f, len * .72f); k.fs(rgba(255, 240, 236, .35f)); ell(k, 4f, len * .72f, 3f, 4f * a)
    }

    /** Which of her seven moments belongs to [t], and the second of its minute: see [EveyPlan]. */
    private fun moment(t: Float) = EveyPlan.shared.moment(t)
    private fun second(t: Float) = EveyPlan.shared.second(t)

    /** Seconds since she was tapped, or -1. */
    var tapped = -1f

    /** When a tap on her back made her look up, or -1. */
    private var noticedAt = -1f

    private val petting = EveyPetting()

    /** A finger on the picture at [x], [y] (in the scene's measure) at [t], its clock. Returns whether it is on her. */
    override fun touched(t: Float, x: Float, y: Float): Boolean {
        val p = pose(t); if (p.stand > 0f || p.reach > .05f) return false // busy with something of her own
        val hx = (x - 540f) / 1.3f + 540f; val hy = (y + LIFT - 1990f) / 1.3f + 1990f
        val onHead = hypot((hx - lerp(402f, 330f, p.over)) / 105f, (hy - lerp(1985f - 60f * p.lift, 1985f, p.over)) / 120f) < 1f
        val onBelly = p.over > .6f && hypot((hx - 630f) / 260f, (hy - 1930f) / 130f) < 1f
        if (!onHead && !onBelly) {
            // anywhere else on her, she looks up to see who it is
            if (p.over == 0f && noticedAt < 0f && dozing(t) && dozing(t + 6f) && hypot((hx - 600f) / 230f, (hy - 1960f) / 130f) < 1f) { noticedAt = t; return true }
            return false
        }
        petting.touch(t, hx, hy, if (onBelly && !(onHead && hx < 400f)) EveyPetting.BELLY else EveyPetting.HEAD); return true
    }

    /** What she is up to at [t], in a few words. */
    fun doing(t: Float): String {
        val q = second(t); val g = q - DIG_AT; val over = petting.sinceRolled(t) >= 0f && petting.rolled
        if (petting.felt(t, EveyPetting.BELLY) > .4f && over) return "That's the spot"
        if (over) return "Hoping for a belly rub"
        if (petting.felt(t, EveyPetting.HEAD) > .3f) return "She likes that"
        if (tapped in 0f..5f) return "Wondering who that is"
        if (!petting.during(t, t)) when (moment(t)) {
            0 -> if (g in 0f..7f) return "Getting her bed just right"
            1 -> if (q in 18f..23.5f) return "Dreaming"
            2 -> if (g in 0f..7.4f) return "Having a good stretch"
            3 -> if (g in 0f..7f) return "Giving you a look" else if (g in 7f..14.5f) return "Storming off" else if (g in 14.5f..21f) return "Back, now that it suits her"
            4 -> if (g in 0f..7.6f) return "Turning round twice"
            5 -> if (g in 0f..12.5f) return "Watching her ball"
            6 -> if (g in 0f..12.5f) return "Seeing to her leg"
        }
        return if (q in 40.3f..54f) "Awake, having a look round" else ASLEEP
    }

    /** The finger has left the picture. */
    override fun untouched(t: Float) = petting.lift(t)

    override fun engaged(t: Float) = petting.during(t, t)

    /** Her ball: [x] across the floor, [roll] how far round it has turned. */
    private fun rolling(k: Sk, x: Float, roll: Float) = k.saved {
        k.translate(x, BALL_Y + 26f * sinf(PIF * clampf((x - BALL_X) / 760f, 0f, 1f)))
        k.saved { k.rotate(roll); put(k, ball) }
        put(k, ballLight)
    }

/** How she is at one moment: everything her drawing needs, worked out from the clock alone. */
    private class Pose {
        var lift = 0f; var open = 0f; var judge = 0f; var huff = -1f; var wig = 0f
        var front = 0f; var rump = 0f; var up = 0f; var stand = 0f; var crouch = 0f; var tuck = 0f; var thud = 0f
        var dig = 0f; var bow = 0f; var yawn = 0f; var turn = 0f; var circling = 0f; var reach = 0f; var push = 0f; var tilt = 0f
        var lookX = 0f; var lookY = 0f
        var petted = 0f; var nuzzleX = 0f; var nuzzleY = 0f; var over = 0f; var rub = 0f; var bliss = 0f // see [EveyPetting]
        var groom = 0f; var nibble = 0f; var lick = 0f; var caught = 0f; var tongue = 0f; var alongX = 0f; var alongY = 0f // seeing to her leg
        var stern = 0f; var nod = 0f; var settle = 0f; var glance = 0f; var awayX = 0f; var awayY = 0f

        /** Which way her head leans, and how high it is carried: her ears swing after these. */
        val lean get() = .0016f * nuzzleX + .09f * lift + .34f * reach - .10f * push + tilt - .10f * dig - .05f * yawn
        val high get() = 66f * lift + 122f * up - 84f * dig * up - 66f * bow * up - 104f * reach - 10f * thud - nuzzleY
    }

    /** From 0 to 1 between [a] and [b] the way a body moves: gathering, arriving a touch past, and settling. */
    private fun spring(u: Float, a: Float, b: Float): Float {
        val x = (u - a) / (b - a); if (x <= 0f) return 0f; if (x > 3f) return 1f
        return 1f - kotlin.math.exp(-4.4f * x) * (cosf(4.4f * x) + sinf(4.4f * x))
    }

    /** Two turns' worth of 0 to 1, setting off and stopping gently with an even pace between. */
    private fun cruise(u: Float): Float {
        val x = clampf(u, 0f, 1f); val a = .2f; val n = 2f * a * (1f - a)
        return if (x < a) x * x / n else if (x > 1f - a) 1f - (1f - x) * (1f - x) / n else (x - a / 2f) / (1f - a)
    }

    /** How she is at [t]; [ago] is how long before now that is, for the clock that runs from a tap. */
    private fun pose(t: Float, ago: Float = 0f): Pose = Pose().apply {
        // A minute in her evening: sleep, one moment of her own, more sleep, then a look round and a wag.
        // There are seven moments, shuffled: digging, a dream, a yawn and a stretch, the look, two turns, her ball, her leg.
        val q = second(t); val minute = moment(t); val dreams = minute == 1
        if (dreams && q in 18f..21.4f) { val u = (q - 18f) / 3.4f; wig = sinf(PIF * u) * (.75f + .25f * sinf(q * 5f)) }
        if (dreams && q in 21f..23.5f) huff = (q - 21f) / 2.5f
        // A new quote wakes her: her eyes open half-lidded, she looks straight at you, unimpressed, and huffs.
        val w = waking; if (w >= 0f) huff = if (w in 1.05f..2.55f) (w - 1.05f) / 1.5f else -1f
        lift = spring(q, 46f, 47.1f) * (1f - spring(q, 51f, 52.6f))
        open = wakeRamp(q, 40f, 40.7f) * (1f - wakeRamp(q, 53.6f, 54.8f)); lookX = 4f * (wakeRamp(q, 41.5f, 41.9f) - 2f * wakeRamp(q, 43.6f, 44.1f) + wakeRamp(q, 45.6f, 46f))
        if (w >= 0f) {
            // the head rises just enough to look at you, and the eyes stay half shut: a long, flat look
            lift = max(lift, .32f * spring(w, .1f, .6f) * (1f - wakeRamp(w, 2.0f, 2.7f)))
            open = max(open, .48f * wakeRamp(w, .15f, .5f) * (1f - wakeRamp(w, 2.15f, 2.5f)))
            judge = wakeRamp(w, .35f, .7f) * (1f - wakeRamp(w, 2.1f, 2.4f))
        }
        val g = q - DIG_AT; val falls = when (minute) { 0 -> 6.2f; 2 -> 6.6f; 3 -> 20.0f; 4 -> 7.0f; else -> 0f }
        val busy = petting.during(t - g, t - g + (if (minute >= 5) 14f else falls + 1f)) // she has company
        if (!busy && falls > 0f && g in 0f..falls + 3.3f && (w < 0f || g > .7f)) {
            // up: she looks, gathers herself, heaves up her front end and then her rump; down: the rump goes first
            fun drop(a: Float): Float { val u = clampf((g - falls - a) / .34f, 0f, 1f); return 1f - u * u }
            crouch = sinf(PIF * clampf((g - .3f) / .6f, 0f, 1f)) + .8f * sinf(PIF * clampf((g - falls + .34f) / .36f, 0f, 1f))
            front = spring(g, .62f, 1.25f) * drop(.05f); rump = spring(g, .86f, 1.55f) * drop(0f); up = (front + rump) / 2f
            stand = wakeRamp(g, .52f, .82f) * (1f - wakeRamp(g, falls + .27f, falls + .43f))
            val down = max(0f, g - falls - .36f)
            tuck = wakeRamp(g, .35f, .78f) * (1f - spring(down, 0f, .32f))
            thud = if (down > 0f) kotlin.math.exp(-4.2f * down) * cosf(12f * down) * min1(down * 30f) else 0f
            lift = if (g > falls + .2f) lerp(1f, .5f * (1f - wakeRamp(down, .25f, 1.15f)), wakeRamp(g, falls + .2f, falls + .5f)) else spring(g, .1f, .7f)
            open = wakeRamp(g, 0f, .3f) * (1f - wakeRamp(down, 1.2f, 2.1f)); judge = 0f; lookX = 0f
            huff = if (down in .6f..2.8f) (down - .6f) / 2.2f else -1f
            when (minute) {
                0 -> { dig = wakeRamp(g, 1.75f, 2.1f) * (1f - wakeRamp(g, 3.2f, 3.55f)) + wakeRamp(g, 4.2f, 4.5f) * (1f - wakeRamp(g, 5.55f, 5.9f)); open *= 1f - .5f * dig; lookY = 3f * dig }
                2 -> {
                    // the stretch goes in slowly, deepens with the yawn, and lets go
                    bow = spring(g, 1.7f, 2.75f) * (1f - wakeRamp(g, 4.95f, 5.85f)) + .07f * sinf(PIF * clampf((g - 2.9f) / 1.9f, 0f, 1f))
                    val m = wakeRamp(g, 2.3f, 3.35f) * (1f - wakeRamp(g, 4.3f, 4.85f)); yawn = m * (1f + .05f * sinf(g * 21f) * m)
                    open *= 1f - wakeRamp(g, 2.2f, 2.8f) * (1f - wakeRamp(g, 4.55f, 5.0f))
                }
                3 -> {
                    // the look: she stands and stares at you, quite still, for longer than is polite; huffs; turns her back
                    // and walks off over the side of the bed, with one look round as she goes; and is back when it suits her
                    stern = wakeRamp(g, 1.7f, 2.3f) * (1f - wakeRamp(g, 6.9f, 7.4f)); judge = wakeRamp(g, 1.9f, 2.5f) * (1f - wakeRamp(g, 7.1f, 7.5f)); open *= 1f - .14f * judge
                    if (g in 5.2f..7.0f) huff = (g - 5.2f) / 1.8f
                    nod = -9f * wakeRamp(g, 5.3f, 5.95f) * (1f - wakeRamp(g, 6.0f, 6.16f)) + 15f * wakeRamp(g, 6.0f, 6.16f) * (1f - spring(g, 6.3f, 6.9f)); tilt = -.05f * stern
                    circling = wakeRamp(g, 7.0f, 7.12f) * (1f - wakeRamp(g, 19.5f, 19.62f))
                    val off = clampf((g - 9.7f) / 3.1f, 0f, 1f); val home = 1f - clampf((g - 16.3f) / 2.7f, 0f, 1f)
                    fun go(u: Float) = (if (u < .4f) u * u / .8f else u - .2f) / .8f // setting off gently
                    val far = if (g < 14.5f) go(off) else go(home)
                    turn = if (g < 14.5f) -2.52f * wakeRamp(g, 7.05f, 8.75f) else .42f * (1f - wakeRamp(g, 18.3f, 19.4f))
                    settle = min1(kotlin.math.abs(turn) / 1.2f); glance = wakeRamp(g, 8.55f, 8.95f) * (1f - wakeRamp(g, 9.95f, 10.35f)); judge = max(judge, glance)
                    awayX = 740f * far; awayY = -34f * ease(min1(far * 3f))
                }
                else -> { circling = wakeRamp(g, 1.5f, 1.62f) * (1f - wakeRamp(g, 6.62f, 6.74f)); turn = 4f * PIF * cruise((g - 1.55f) / 5.05f); settle = ease(min1(turn / 1.3f)) * ease(min1((4f * PIF - turn) / 1.3f)) }
            }
        } else if (!busy && minute == 5 && g in 0f..14f && w < 0f) {
            // her ball: she leans out over the edge, noses it away, and watches it go and come back
            reach = spring(g, .8f, 1.75f) * (1f - spring(g, 2.55f, 3.5f)); push = -.5f * sinf(PIF * clampf((g - 1.55f) / .4f, 0f, 1f)) + spring(g, 1.92f, 2.12f) * (1f - wakeRamp(g, 2.25f, 2.75f))
            lift = max(lift, spring(g, .1f, .75f) * (1f - wakeRamp(g, 12.0f, 13.3f)) * (1f - .8f * reach))
            open = max(open, wakeRamp(g, 0f, .3f) * (1f - wakeRamp(g, 12.2f, 13.2f)))
            tilt = -.32f * spring(g, 4.1f, 4.75f) * (1f - spring(g, 7.2f, 8.0f)) + .22f * spring(g, 8.6f, 9.4f) * (1f - wakeRamp(g, 10.9f, 11.9f))
            val see = clampf((ballAt(t) - BALL_X) / 770f, 0f, 1f); val watch = wakeRamp(g, .2f, .6f) * (1f - wakeRamp(g, 11.6f, 12.3f))
            lookX = watch * lerp(-4f, 6.5f, see) * (1f - .7f * reach); lookY = watch * 3f
        } else if (!busy && minute == 6 && g in 0f..16f && w < 0f) {
            // her leg: her head comes right round to it, she nibbles along it, licks it, sees that you have seen,
            // has one more nibble all the same, and puts her chin back down with a sigh
            groom = spring(g, .55f, 1.65f) * (1f - spring(g, 11.5f, 12.7f)); caught = spring(g, 8.35f, 8.95f) * (1f - spring(g, 9.75f, 10.35f))
            fun bout(a: Float, b: Float) = wakeRamp(g, a, a + .18f) * (1f - wakeRamp(g, b - .15f, b))
            nibble = bout(1.75f, 3.1f) + bout(3.4f, 4.75f) + bout(10.35f, 11.45f); lick = bout(5.0f, 8.25f)
            // each lick starts low, tongue out, and is drawn up along the leg
            val u = fmod(max(0f, g - 5.0f), LICK) / LICK; val stroke = if (u < .62f) ease(u / .62f) else 1f - ease((u - .62f) / .38f)
            tongue = lick * wakeRamp(u, .0f, .12f) * (1f - wakeRamp(u, .55f, .70f))
            alongX = nibble * (9f * sinf(g * 2.6f) + 1.6f * sinf(g * 41f)) + lick * (20f * stroke - 12f); alongY = nibble * 2.8f * sinf(g * 46f) + lick * (9f - 17f * stroke)
            lift = max(lift, .30f * sinf(PIF * clampf((g - .1f) / 1.5f, 0f, 1f)) + .45f * caught + .30f * sinf(PIF * clampf((g - 11.5f) / 1.3f, 0f, 1f)))
            open = max(open, wakeRamp(g, 0f, .3f) * (1f - wakeRamp(g, 12.5f, 13.6f)) * (1f - .42f * nibble - .55f * lick))
            tilt = groom * (1f - .85f * caught) * (.40f + .016f * nibble * sinf(g * 46f + .8f) + lick * (.05f - .10f * stroke))
            // caught: she looks at you, at her leg, and back at you
            tilt += .13f * caught; lookX = caught * (7f * wakeRamp(g, 9.0f, 9.1f) * (1f - wakeRamp(g, 9.4f, 9.5f))); lookY = caught * 3f * wakeRamp(g, 9.0f, 9.1f) * (1f - wakeRamp(g, 9.4f, 9.5f))
            if (g in 13.4f..15.6f) huff = (g - 13.4f) / 2.2f
        }
        val p = if (tapped >= 0f) tapped - ago else -1f
        if (p >= 0f && stand == 0f) {
            // tapped: she looks up, tips her head one way, then the other, wags, and goes back to sleep
            lift = max(lift, .8f * spring(p, .05f, .6f) * (1f - wakeRamp(p, 4.4f, 5.6f))); judge = 0f
            open = max(open, wakeRamp(p, 0f, .28f) * (1f - wakeRamp(p, 4.6f, 5.5f)))
            tilt = -.42f * spring(p, .55f, 1.0f) * (1f - spring(p, 1.95f, 2.5f)) + .40f * spring(p, 2.0f, 2.55f) * (1f - spring(p, 3.6f, 4.3f))
        }
        // A hand on her head: she pushes up into it, wherever it is, and shuts her eyes. More than twice and she rolls over.
        val u = petting.sinceRolled(t); val back = petting.sinceBack(t)
        over = if (u < 0f) 0f else spring(u, .1f, 1.75f) * (1f - (if (back >= 0f) spring(back, .1f, 1.7f) else 0f)); over = clampf(over, 0f, 1.06f)
        petted = petting.felt(t, EveyPetting.HEAD); rub = petting.felt(t, EveyPetting.BELLY) * min1(over)
        if (petted > 0f || over > 0f || rub > 0f) {
            huff = -1f; judge = 0f; lookX = 0f; lookY = 0f; wig = 0f
            val near = petting.spot(t); val on = petted * (1f - .75f * min1(over))
            if (near != null) { nuzzleX = clampf((near.first - 402f) * .55f, -34f, 34f) * on; nuzzleY = (14f + clampf((1990f - near.second) * .12f, -6f, 10f)) * on; tilt = lerp(tilt, clampf((near.first - 402f) * .0042f, -.26f, .26f), on) }
            // up to look when it stops, hoping for more
            val hope = if (over > .5f) 1f else 0f
            lift = max(lift, .72f * petted) * (1f - min1(over)); bliss = max(petted, rub)
            open = if (hope > 0f) .82f * (1f - wakeRamp(bliss, .25f, .75f)) else max(open, .7f * wakeRamp(petted, .02f, .3f)) * (1f - wakeRamp(petted, .45f, .85f))
            if (over > 0f) tuck = max(tuck, wakeRamp(over, 0f, .22f))
        }
        // a blink now and then, but not while she is giving you the look
        if (open > 0f && yawn == 0f && judge == 0f && bliss < .05f) { val bl = fmod(q + .9f, 3.7f); if (bl < .24f) open *= 1f - sinf(PIF * bl / .24f) }
    }

    private fun evey(k: Sk, t: Float) {
        val p = pose(t); val g = second(t) - DIG_AT; val ph = g * 6.28f * 2.6f; var step = g * 8.2f
        // she stops to look round: her feet stay where they are until she is done
        if (moment(t) == 3) step = 8.2f * (g - (clampf(g, 8.75f, 9.75f) - 8.75f))
        // how fast she is going round, and along, for each radian of her stepping
        var spin = 0f; var pace = 0f
        if (p.circling > 0f) { val b = pose(t - .04f, .04f); if (moment(t) == 4) { step = p.turn * GAIT; spin = .78f / GAIT * min1(kotlin.math.abs(p.turn - b.turn) / .02f) } else { spin = clampf((p.turn - b.turn) / (.04f * 8.2f), -.3f, .3f); pace = clampf((p.awayX - b.awayX) / (.04f * 8.2f), -40f, 40f) * (if (cosf(p.turn) < 0f) -1f else 1f) } }
        // Her ears and tail follow what her head and body did a moment ago, swinging a little before they hang still.
        var swing = 0f; var flare = 0f; var trail = 0f; var last = p
        for (i in 1..8) {
            val e = pose(t - i * .06f, i * .06f); val s = (i - .5f) * .06f; val f = kotlin.math.exp(-5.5f * s) * cosf(9f * s)
            swing += (last.lean - e.lean) * f; flare += (last.high - e.high) * f; trail += (last.turn - e.turn) * f; last = e
        }
        val hang = .30f * p.lean + .95f * swing + .55f * p.groom * p.tilt; val spread = clampf(-.0052f * flare, -.12f, .55f)
        val huffU = p.huff
        val breath = if (huffU < 0f) 0f else if (huffU < .45f) .05f * ease(huffU / .45f) else .05f * (1f - ease(min1((huffU - .45f) / .25f)))
        val wagging = sinf(t * 9f + .5f * sinf(t * 2.3f))
        val wag = .3f * clampf(p.lift, 0f, 1f) * wagging + p.wig * sinf(t * 11f) * .12f + .20f * max(p.petted, max(p.rub, .5f * min1(p.over))) * sinf(t * 12f + .6f * sinf(t * 2.7f))
        val upWag = ((.10f + .12f * p.dig) * sinf(t * 10f + .4f * sinf(t * 2.1f)) - .10f * p.bow + .30f * (p.front - p.rump) + clampf(-.05f * trail, -.2f, .2f)) * (1f - .92f * p.stern)
        val br = 1f + .018f * sinf(t * 1.25f) + breath - .17f * p.thud - .04f * p.crouch * (1f - p.stand)
        val earFlick = pow(max(0f, sinf(t * .7f)), 40) * .25f + p.wig * sinf(t * 13f) * .06f + (if (huffU in .45f..1f) sinf(PIF * (huffU - .45f) / .55f) * .12f else 0f) + .12f * sinf(ph * 2f) * p.dig + .05f * sinf(step * 2f - .8f) * p.circling + spread + .16f * p.petted * (1f - min1(p.over))
        val jig = p.wig * sinf(t * 17f) * .012f

        k.saved {
            big(k)
            val over = min1(p.over); val lying = (1f - p.stand) * (1f - wakeRamp(over, .03f, .16f))
            // the head: chin on the edge of the bed, lifting now and then; as she turns, [dx], [dy] carry it round and [yaw] turns it
            fun drawHead(dx: Float, dy: Float, yaw: Float, al: Float) = k.saved {
                k.alpha = al
                k.translate(3f * p.lift + p.nuzzleX, 12f - 66f * p.lift + 10f * p.thud + p.nod - p.nuzzleY)
                // on her back her head lolls over, chin up, and rocks with the rubbing
                if (p.over > 0f) { k.translate(-66f * p.over, -8f * p.over - 34f * sinf(PIF * over)); k.translate(402f, 1992f); k.rotate(-2.30f * p.over + (.05f * sinf(t * 1.6f) + .05f * p.rub * sinf(t * 9f)) * over); k.translate(-402f, -1992f) }
                // on her feet her head is carried high in front of her, and goes down to the digging
                k.translate(-46f * p.front - 34f * p.dig - 26f * p.bow, p.front * (-122f + 84f * p.dig + 66f * p.bow) + 5f * sinf(ph * 2f) * p.dig)
                k.translate(-112f * p.reach - 22f * p.push + dx, 104f * p.reach + 10f * p.push + dy)
                if (p.dig > 0f) { k.translate(402f, 2000f); k.rotate(-.10f * p.dig + .03f * sinf(ph) * p.dig); k.scale(1f, 1f - .07f * p.dig); k.translate(-402f, -2000f) }
                k.translate(402f, 2060f); k.rotate(-.07f + .09f * p.lift + jig * 2f + .34f * p.reach - .10f * p.push); k.translate(-402f, -2060f)
                if (p.tilt != 0f) { k.translate(402f, 2030f); k.rotate(p.tilt); k.translate(-402f, -2030f) }
                if (p.lift < .98f && p.up == 0f && p.reach < .05f && p.over == 0f) { k.fs(rgba(60, 42, 28, .30f * clampf(1f - p.lift, 0f, 1f) * clampf(1f - 4f * p.groom, 0f, 1f))); ell(k, 402f, 2096f, 36f, 6f) }
                val c = cosf(yaw); val s = sinf(yaw)
                fun ear(l: Part, x: Float, side: Float) = k.saved {
                    // hung from the side of her skull, so it comes round with it
                    k.translate(402f + side * 56f * c - 16f * s, 1918f + 7f * side * -s); k.rotate(-side * earFlick * (if (c < 0f) -1f else 1f) - hang + (if (side < 0f) 1.75f else -1.45f) * over); k.scale((if (c < 0f) -1f else 1f) * (if (side * s > 0f) 1f - .72f * s * s else 1f + .28f * s * s), 1f); k.translate(-x, -1918f); put(k, l)
                }
                // the ear on the far side hangs behind her cheek as soon as she turns
                val aside = clampf((kotlin.math.abs(s) - .04f) / .16f, 0f, 1f)
                if (aside > 0f) { if (s > 0f) ear(earFar, 458f, 1f) else ear(earNear, 344f, -1f) }
                val round = wakeRamp(kotlin.math.abs(yaw), .03f, .14f)
                // turned from you it is her head in the round, from the pictures of it at every few degrees
                val seen = if (round < 1f) min1(round * 2f) * al else al
                if (round > 0f && c < 0f) k.saved { nose(k, yaw, seen) } // beyond her muzzle, as she looks away
                if (p.nibble > .02f && s > 0f) jaw(k, c, s, p.nibble * (.5f + .5f * sinf(g * 46f)))
                if (p.tongue > .02f && s > 0f) licking(k, 402f + 150f * s, 2060f + .12f * 150f * c, p.tongue)
                if (round > 0f) k.saved { k.translate(402f, 0f); k.scale(if (yaw > 0f) -1f else 1f, 1f); k.translate(-580f, 0f); turned(k, headTurns, 90f - kotlin.math.abs(yaw) * 180f / PIF, seen, true) }
                if (round > 0f) k.saved { mouth(k, yaw, seen); val near = clampf((c + .36f) / .08f, 0f, 1f); if (near > 0f) nose(k, yaw, seen * near) }
                k.alpha = al
                if (round < 1f) k.saved {
                    // on the huff her cheeks puff out a little
                    val puff = if (huffU in .4f..1f) sinf(PIF * (huffU - .4f) / .6f) * .035f else 0f
                    k.translate(402f + 110f * s, 2060f); k.scale((1f + puff) * c, 1f - puff * .3f); k.translate(-402f, -2060f)
                    if (round <= 0f) yawning(k, max(p.yawn, p.rub * (.34f + .07f * sinf(t * 15f)))) else { k.alpha = (1f - round) * al; put(k, head); k.alpha = al }
                    val grim = max(p.stern * p.judge, p.glance) * (1f - round); if (grim > 0f) unsmiling(k, grim)
                }
                k.saved { k.translate(0f, -12f * max(p.yawn, .34f * p.rub)); eyes(k, p.open, p.judge, p.lookX, p.lookY, yaw, p.bliss) }
                k.alpha = al * (if (s > 0f) 1f - aside else 1f); if (s <= 0f || aside < 1f) ear(earFar, 458f, 1f); k.alpha = al * (if (s < 0f) 1f - aside else 1f); if (s >= 0f || aside < 1f) ear(earNear, 344f, -1f); k.alpha = al
            }
            // she stays solid: the standing dog is whole underneath while the lying one fades away over her
            if (p.stand > 0f && p.circling < 1f) standing(k, t, p, ph, upWag)
            if (p.circling > 0f && p.awayX < 735f) k.saved {
                // going round, she keeps to the middle of the bed, so there is room for her nose
                k.translate(p.awayX + (if (moment(t) == 4) 36f * cosf(p.turn) * p.settle else 0f), p.awayY)
                if (p.circling >= 1f) { k.alpha = 1f - wakeRamp(p.awayX, 0f, 160f); put(k, shade); k.alpha = 1f }
                // the side of the bed is higher than its middle
                val rise = { x: Float -> -112f * wakeRamp(x + p.awayX, 690f, 830f) * ease(min1(p.awayX / 130f)) }
                // and a foot is either in the bed or up on its side
                val rim = { x: Float -> -104f * wakeRamp(x + p.awayX, 750f, 785f) * min1(p.awayX / 8f) }
                turning(k, p.turn, step, spin, pace, p.circling, upWag, rise, rim) { c, s, al ->
                // she watches you for as long as she can, then her head comes round with the rest of her
                val way = kotlin.math.atan2(-c, s); val far = kotlin.math.abs(way) / PIF
                val settle = p.settle
                val out = 34f * wakeRamp(-kotlin.math.abs(s + .30f), -.45f, -.05f) * settle * (if (c < 0f) 1f else -1f)
                // turned side on, her head is set back a little, so her muzzle has room
                val yaw = (if (way < 0f) -1f else 1f) * PIF * far * kotlin.math.sqrt(far) * settle * (1f - .62f * p.glance)
                // nearer to you it is a little larger; and going round she carries it low, nodding with her steps
                val low = if (moment(t) == 4) (13f + 3f * sinf(step * 2f + .6f)) * settle else 0f
                k.saved { val hx = 356f + 224f * (1f - c); k.translate(hx, 1840f); k.scale(1f + .09f * s * settle); k.translate(-hx, -1840f)
                drawHead(224f * (1f - c) + out + 46f * p.glance - (if (moment(t) == 4 || p.turn > 0f) 28f else 46f) * sinf(yaw), (if (s > 0f) 34f * s else 22f * s) - 12f * p.glance + low, yaw, al) }
                }
            }
            if (p.over > 0f && p.stand == 0f) bellyUp(k, t, p)
            if (lying > .02f) k.saved {
                k.alpha = lying
                k.translate(560f, 2090f - 34f * p.up); k.rotate(jig); k.scale(1f, br); k.translate(-560f, -2090f)
                put(k, body)
            }
            if (p.lift > .02f) k.saved { k.beginPath(); k.rect(0f, 1700f, SW, 440f); k.clip(); k.translate(3f * p.lift, 84f - 66f * p.lift - 1.3f * max(0f, p.nuzzleY)); k.alpha = min1(p.lift * 4f) * lying; put(k, neck); k.alpha = 1f }
            k.saved { k.translate(0f, 7f * p.thud); put(k, front); k.translate(2.5f * sinf(ph * 2f) * p.dig, 2f * sinf(ph) * p.dig); put(k, drape) }
            fluff(k, t, max(p.dig, .8f * max(0f, p.thud)))
            val paws = clampf(1.5f - 1.7f * p.tuck, 0f, 1f)
            // the leg she is seeing to comes up a little to meet her, and is tugged about
            fun hindLeg(l: Part) = k.saved { k.translate(p.wig * sinf(t * 15f) * 4f + 40f * p.tuck - 6f * p.groom + p.alongX * .20f, -34f * p.tuck - 6f * p.groom + p.alongY * .30f); k.translate(690f, 2090f); k.rotate(.05f * p.groom); k.translate(-690f, -2090f); put(k, l) }
            if (paws > 0f && lying > .02f) { k.alpha = paws * lying; hindLeg(shank); k.alpha = 1f }
            if (p.stand < .98f) {
                // her tail lies over the edge, and thumps it
                k.alpha = 1f - p.stand
                k.saved { k.translate(800f, 2000f - 20f * p.tuck); k.rotate(wag * .8f - .25f * p.tuck); k.translate(-800f, -2000f); put(k, tail) }
            }
            if (paws > 0f) {
                // her paws draw in under her as she gets up, slide out again as she lands, and paddle as she dreams
                k.alpha = paws; val inX = 40f * p.tuck; val inY = -34f * p.tuck
                hindLeg(hpaw)
                k.saved { k.translate(inX, inY); put(k, leg1); put(k, leg2) }
                fun paddle(l: Part, u: Float) = k.saved { k.translate(p.wig * sinf(u) * 6f + inX, -p.wig * (.5f + .5f * sinf(u)) * 5f + inY); put(k, l) }
                paddle(paw1, t * 12f); paddle(paw2, t * 12f + 2.2f)
            }
            k.alpha = 1f
            if (p.reach > .02f) k.saved { k.alpha = min1(p.reach * 4f); k.translate(430f, 1960f); k.scale(.45f + .55f * p.reach); k.translate(-430f, -1960f); put(k, reachP); k.alpha = 1f }
            if (p.circling == 0f && p.groom <= .001f) drawHead(0f, 0f, 0f, 1f)
            if (p.groom > .001f) {
                // her neck bends round over her shoulder after her head
                k.saved { k.alpha = wakeRamp(p.groom, .25f, .85f) * (1f - .55f * p.caught); k.translate(-40f * (1f - min1(p.groom)) + p.alongX * .4f, 12f * (1f - min1(p.groom)) - 10f * p.caught + p.alongY * .4f); put(k, bend); k.alpha = 1f }
                // round to her leg in an arc, up and over her shoulder; when she is caught it comes half way back
                val at = p.groom * (1f - .30f * p.caught); val arc = sinf(PIF * min1(p.groom))
                drawHead(130f * at + p.alongX * p.groom, -26f * arc - 45f * at + p.alongY * p.groom, max(0f, 1.18f * p.groom * (1f - p.caught)), 1f)
            }
            // the huff: a soft breath blown out of her nose
            if (p.huff > .45f) k.saved {
                k.translate(-46f * p.front, -170f * p.front)
                val u = (p.huff - .45f) / .55f
                for (i in 0 until 3) {
                    val uu = clampf(u * 1.3f - i * .15f, 0f, 1f)
                    if (uu <= 0f) continue
                    val a = .6f * sinf(PIF * uu)
                    k.ss(rgba(255, 250, 240, a)); k.lw = 3.5f; k.cap = Paint.Cap.ROUND
                    val x = 400f - i * 16f + uu * 18f
                    val y = 2078f + uu * 70f + i * 6f
                    k.ss(rgba(90, 80, 70, a * .35f)); k.lw = 6f
                    k.beginPath(); k.moveTo(x - 18f, y); k.quadTo(x, y - 10f - uu * 6f, x + 18f, y); k.stroke()
                    k.ss(rgba(255, 252, 245, a)); k.lw = 3.5f
                    k.beginPath(); k.moveTo(x - 18f, y); k.quadTo(x, y - 10f - uu * 6f, x + 18f, y); k.stroke()
                }
                k.cap = Paint.Cap.BUTT
            }
        }
    }

    private val DIG_AT = 12f
    /** How long one lick takes. */
    private val LICK = .65f
    /** How far her stepping runs for each radian she turns: seven short steps to a turn. */
    private val GAIT = 7f
    private val BALL_X = 150f
    private val BALL_Y = 2085f

    /** Where her ball is: it runs off across the floor when she noses it, slows, rolls gently back, and rocks to a stop. */
    private fun ballAt(t: Float): Float {
        if (moment(t) != 5) return BALL_X
        val b = second(t) - DIG_AT - 2.05f; if (b <= 0f) return BALL_X
        val out = 1f - kotlin.math.exp(-1.15f * min1(b / 5f) * 5f); val home = clampf((b - 4.0f) / 5.2f, 0f, 1f)
        val back = home * home * home * (home * (home * 6f - 15f) + 10f)
        return BALL_X + 770f * out * (1f - back) + (if (b > 8.6f) -7f * kotlin.math.exp(-1.6f * (b - 8.6f)) * sinf(4.2f * (b - 8.6f)) * min1((b - 8.6f) * 2f) else 0f)
    }

    /** Whether nothing has her up or looking about, so the z's may drift. */
    private fun dozing(t: Float): Boolean {
        val g = second(t) - DIG_AT
        return tapped < 0f && !petting.during(t, t) && when (moment(t)) { 0, 2 -> g !in 0f..9.3f; 3 -> g !in 0f..22.8f; 4 -> g !in 0f..10.2f; 5, 6 -> g !in 0f..13.6f; else -> true }
    }

    private fun min1(v: Float) = if (v > 1f) 1f else v

    override fun draw(k: Sk, t: Float) {
        put(k, back)
        for ((i, s) in stars.withIndex()) {
            if (kotlin.math.abs(s[0] - (wx + ww / 2f)) < 14f || kotlin.math.abs(s[1] - (wy + wh * .45f)) < 14f || s[0] > wx + ww - 12f || s[0] < wx + 12f) continue
            k.fs(rgba(255, 250, 235, s[2] * (0.6f + 0.4f * sinf(t * 1.5f + i)))); k.dot(s[0], s[1], s[3]) }
        if (noticedAt >= 0f) { tapped = t - noticedAt; if (tapped !in 0f..6f) { tapped = -1f; noticedAt = -1f } }
        petting.tick(t); evey(k, t)
        val x = ballAt(t); rolling(k, x, (x - BALL_X) / 42f)
        // three little z's drifting up, while she sleeps
        val q = second(t)
        if ((q < 38f || q > 57f) && waking < 0f && dozing(t)) {
        k.ss(rgba(255, 245, 225, 1f)); k.lw = 4f; k.cap = Paint.Cap.ROUND
        for (i in 0 until 3) {
            val p = fmod(t * 0.18f + i / 3f, 1f)
            val s = 14f + p * 12f
            val x = 250f - p * 60f + sinf(p * 6f) * 14f
            val y = 1820f - LIFT - p * 230f
            k.lw = 3f + p * 1.5f; k.ss(rgba(255, 240, 214, .62f * sinf(PIF * p)))
            k.beginPath(); k.moveTo(x - s, y - s); k.lineTo(x + s, y - s); k.lineTo(x - s, y + s); k.lineTo(x + s, y + s); k.stroke()
        }
        }
        k.cap = Paint.Cap.BUTT
        vignette(k, 0.45f)
    }
}
