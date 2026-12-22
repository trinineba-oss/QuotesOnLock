package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.max

/**
 * "Evey": the developer's dog, a senior beagle mix, asleep in her brown corduroy bed with her spotted
 * blanket and her orange plush dog, on a slate floor in the evening.
 * She is painted in code from family photos (EveyPainter, with the tests) and shipped as pictures, a part at a time;
 * here they only move. She breathes slowly and an ear twitches now and then; once a minute she wiggles in a dream and lets out a huff,
 * then later opens her eyes, lifts her head and wags her tail before settling back down. Behind her are a wood-plank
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

    private fun put(k: Sk, p: Part) { picture(p.id, p.w, p.h)?.let { k.draw(it, p.x, p.y) } }

    // ---- up on her feet: every other minute she gets up, digs at the bed, and drops back into it ----

    /** Her on her feet: [up] from 0 (still down in the bed) to 1, [dig] how hard she is digging, [ph] the stroke. */
    private fun standing(k: Sk, t: Float, up: Float, dig: Float, ph: Float, tail: Float) {
        k.saved {
            // still low, her body is a mound in the bed; standing, it is carried on her legs
            k.translate(0f, 92f * (1f - up)); k.translate(0f, 1990f); k.scale(1f, 1f + .12f * (1f - up)); k.translate(0f, -1990f)
            if (up > .5f) k.saved { k.alpha *= (up - .5f) * 2f; put(k, shade) }
            fun foreleg(l: Part, sx: Float, sy: Float, p: Float) = k.saved {
                // reach forward with the paw lifted, then drag it back through the blanket
                val a = (sinf(p) * .46f + .04f) * dig; val lifted = max(0f, cosf(p)) * dig
                k.translate(sx, sy + 8f * dig); k.rotate(a); k.scale(1f, 1f - .20f * lifted); k.translate(-sx, -sy); put(k, l)
            }
            put(k, hindFar)
            foreleg(foreFar, 470f, 1945f, ph + PIF)
            k.saved {
                // shoulders go down into it, rump stays up
                k.translate(790f, 1960f); k.rotate(-.075f * dig + sinf(ph * 2f) * .010f * dig); k.scale(1f, 1f + .01f * sinf(t * 3f)); k.translate(-790f, -1960f)
                k.saved { k.translate(800f, 1838f); k.rotate(sinf(t * 11f) * (.10f + .12f * dig)); k.scale(1.3f, 1.15f); k.translate(-802f, -1890f); k.alpha = tail; put(k, tailUp); k.alpha = 1f }
                put(k, stand)
            }
            put(k, hindNear)
            foreleg(foreNear, 414f, 1950f, ph)
        }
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

    /** How strongly her eyes judge you (0 to 1), during a new quote's wake. */
    private var judge = 0f

    /** Her eyes, [open] from 0 (asleep) to 1. Drawn live so she can blink. */
    private fun eyes(k: Sk, open: Float) {
        k.cap = Paint.Cap.ROUND
        for ((ex, ey, s) in listOf(Triple(366f, 1974f, -1f), Triple(436f, 1974f, 1f))) {
            if (open < .08f) {
                // asleep: a soft lid and its dark seam, sloping down and out
                k.ss(rgba(110, 80, 58, .35f)); k.lw = 6f; k.beginPath(); k.moveTo(ex - s * 13f, ey - 2f); k.quadTo(ex + s * 1f, ey + 7f, ex + s * 15f, ey + 4f); k.stroke()
                k.ss(rgba(52, 34, 26, .92f)); k.lw = 2.8f; k.beginPath(); k.moveTo(ex - s * 13f, ey - 2f); k.quadTo(ex + s * 1f, ey + 6.5f, ex + s * 15f, ey + 3.5f); k.stroke()
                k.ss(rgba(110, 80, 58, .32f)); k.lw = 1.6f; k.beginPath(); k.moveTo(ex - s * 11f, ey - 9f); k.quadTo(ex + s * 2f, ey - 9f, ex + s * 13f, ey - 3f); k.stroke()
            } else {
                val up = 19f * open; val dn = 13f * (.4f + .6f * open)
                val eye = path { moveTo(ex - s * 15f, ey + 3f); bezTo(ex - s * 9f, ey - up, ex + s * 9f, ey - up, ex + s * 16f, ey + 2f); bezTo(ex + s * 8f, ey + dn, ex - s * 7f, ey + dn, ex - s * 15f, ey + 3f); close() }
                k.fs(hex(0x1a0f0a)); k.fill(eye)
                k.saved {
                    k.clip(eye)
                    k.fs(k.rad(ex, ey - 1f, 2f, 14f, 0f to hex(0x0a0504), .42f to hex(0x1d0f08), .8f to hex(0x5a341b), 1f to hex(0x2a170d))); k.dot(ex, ey - 1f, 14f)
                    k.fs(rgba(190, 140, 90, .30f)); ell(k, ex, ey + 6f, 8f, 3.5f)
                    k.fs(rgba(20, 10, 6, .45f)); ell(k, ex, ey - up * .72f, 17f, 5f)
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
        }
        k.cap = Paint.Cap.BUTT
    }

    private fun evey(k: Sk, t: Float) {
        // A minute in her evening: sleep, a dreaming wiggle and a huff, more sleep, then a look round and a wag.
        val q = fmod(t, 60f)
        fun win(a: Float, b: Float) = if (q < a || q > b) 0f else sinf(PIF * (q - a) / (b - a))
        val wig = if (fmod(t, 120f) < 60f) 0f else win(18f, 21f)
        var huffU = if (q in 21f..23.5f && fmod(t, 120f) >= 60f) (q - 21f) / 2.5f else -1f
        // A new quote wakes her: one eye opens half-lidded, she looks straight at you, unimpressed, and huffs.
        val w = waking
        if (w >= 0f) huffU = if (w in 1.05f..2.55f) (w - 1.05f) / 1.5f else -1f
        fun huffBreath() = when {
            huffU < 0f -> 0f
            huffU < .45f -> .05f * ease(huffU / .45f)
            else -> .05f * (1f - ease(min1((huffU - .45f) / .25f)))
        }
        var lift = ease(clampf((q - 46f) / 1.2f, 0f, 1f)) * (1f - ease(clampf((q - 51f) / 1.5f, 0f, 1f)))
        var open = clampf((q - 40f) / .5f, 0f, 1f) * (1f - clampf((q - 54f) / .6f, 0f, 1f))
        if (open > 0f) { val bl = fmod(q, 3.7f); if (bl < .2f) open *= 1f - sinf(PIF * bl / .2f) } // a blink now and then
        if (w >= 0f) {
            // the head rises just enough to look at you, and the eye stays half shut: a long, flat look
            val look = wakeRamp(w, 0.1f, 0.55f) * (1f - wakeRamp(w, 2.0f, 2.6f))
            lift = max(lift, 0.32f * look)
            open = max(open, 0.48f * wakeRamp(w, 0.15f, 0.5f) * (1f - wakeRamp(w, 2.15f, 2.5f)))
            judge = wakeRamp(w, 0.35f, 0.7f) * (1f - wakeRamp(w, 2.1f, 2.4f))
        } else {
            judge = 0f
        }
        // Every other minute she gets up, digs at the bed (stopping halfway to look at you), and plops back down.
        val g = fmod(t, 120f) - DIG_AT
        val up: Float; val dig: Float; val stand: Float; val landed: Float
        if (g in 0f..DIG_FOR && (w < 0f || g > .7f)) {
            val fall = clampf((g - 6.15f) / .32f, 0f, 1f)
            up = wakeRamp(g, .7f, 1.45f) * (1f - fall * fall)
            stand = wakeRamp(g, .62f, .80f) * (1f - clampf((g - 6.45f) / .07f, 0f, 1f))
            dig = wakeRamp(g, 1.7f, 1.95f) * (1f - wakeRamp(g, 3.2f, 3.4f)) + wakeRamp(g, 4.15f, 4.35f) * (1f - wakeRamp(g, 5.6f, 5.8f))
            landed = max(0f, g - 6.47f)
            lift = if (landed > 0f) .55f * (1f - wakeRamp(g, 6.55f, 7.1f)) else wakeRamp(g, .15f, .65f)
            open = wakeRamp(g, 0f, .25f) * (1f - .52f * dig) * (1f - wakeRamp(g, 7.6f, 8.3f)); judge = 0f
            huffU = if (g in 7.0f..9.2f) (g - 7.0f) / 2.2f else -1f
        } else { up = 0f; dig = 0f; stand = 0f; landed = 0f }
        val ph = g * 6.28f * 2.9f
        val thud = if (landed > 0f) kotlin.math.exp(-4.5f * landed) * cosf(13f * landed) else 0f
        val wag = if (lift > 0f) sinf(t * 9f) * .3f * lift else wig * sinf(t * 11f) * .12f
        val br = 1f + 0.018f * sinf(t * 1.25f) + huffBreath() - .17f * thud
        val earFlick = pow(max(0f, sinf(t * 0.7f)), 40) * .25f + wig * sinf(t * 13f) * .06f + (if (huffU in .45f..1f) sinf(PIF * (huffU - .45f) / .55f) * .12f else 0f) + .32f * thud + .16f * sinf(ph * 2f) * dig
        val jig = wig * sinf(t * 17f) * .012f

        k.saved {
            big(k)
            val lying = 1f - stand
            // she stays solid: the standing dog is whole underneath while the lying one fades away over her
            if (stand > 0f) standing(k, t, up, dig, ph, stand)
            if (lying > .02f) k.saved {
                k.alpha = lying
                k.translate(560f, 2090f); k.rotate(jig); k.scale(1f, br); k.translate(-560f, -2090f)
                put(k, body)
            }
            if (lift > .02f) k.saved { k.beginPath(); k.rect(0f, 1700f, SW, 440f); k.clip(); k.translate(3f * lift, 96f - 66f * lift); k.alpha = min1(lift * 4f) * lying; put(k, neck); k.alpha = 1f }
            k.saved { k.translate(0f, 7f * thud); put(k, front); k.translate(2.5f * sinf(ph * 2f) * dig, 2f * sinf(ph) * dig); put(k, drape) }
            fluff(k, t, max(dig, .8f * max(0f, thud)))
            k.alpha = lying
            if (lying > .02f) {
            // her tail lies over the edge, and thumps it
            k.saved { k.translate(800f, 2000f); k.rotate(wag * .8f); k.translate(-800f, -2000f); put(k, tail) }
            k.saved { k.translate(wig * sinf(t * 15f) * 4f, 0f); put(k, hpaw) }
            put(k, leg1); put(k, leg2)
            // front paws paddle as she dreams
            k.saved { k.translate(wig * sinf(t * 14f) * 6f, -wig * max(0f, sinf(t * 14f)) * 4f); put(k, paw1) }
            k.saved { k.translate(wig * sinf(t * 14f + PIF) * 6f, -wig * max(0f, sinf(t * 14f + PIF)) * 4f); put(k, paw2) }
            }
            k.alpha = 1f
            // the head: chin on the edge of the bed, lifting now and then
            k.saved {
                k.translate(3f * lift, 12f - 66f * lift + 10f * thud)
                // on her feet her head is carried high in front of her, and goes down to the digging
                k.translate(lerp(0f, -46f, up) - 34f * dig, up * (-122f + 84f * dig) + 5f * sinf(ph * 2f) * dig)
                if (dig > 0f) { k.translate(402f, 2000f); k.rotate(-.10f * dig + .03f * sinf(ph)); k.scale(1f, 1f - .07f * dig); k.translate(-402f, -2000f) }
                k.translate(402f, 2060f); k.rotate(-.07f + .09f * lift + jig * 2f); k.translate(-402f, -2060f)
                if (lift < .98f && up == 0f) { k.fs(rgba(60, 42, 28, .30f * (1f - lift))); ell(k, 402f, 2096f, 36f, 6f) }
                // on the huff her cheeks puff out a little
                val puff = if (huffU in .4f..1f) sinf(PIF * (huffU - .4f) / .6f) * .035f else 0f
                k.saved { k.translate(401f, 2060f); k.scale(1f + puff, 1f - puff * .3f); k.translate(-401f, -2060f); put(k, head) }
                eyes(k, open)
                k.saved { k.translate(458f, 1918f); k.rotate(-earFlick); k.translate(-458f, -1918f); put(k, earFar) }
                k.saved { k.translate(344f, 1918f); k.rotate(earFlick); k.translate(-344f, -1918f); put(k, earNear) }
            }
            // the huff: a soft breath blown out of her nose
            if (huffU > .45f) {
                val u = (huffU - .45f) / .55f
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
    private val DIG_FOR = 9.3f

    private fun min1(v: Float) = if (v > 1f) 1f else v

    override fun draw(k: Sk, t: Float) {
        put(k, back)
        for ((i, s) in stars.withIndex()) {
            if (kotlin.math.abs(s[0] - (wx + ww / 2f)) < 14f || kotlin.math.abs(s[1] - (wy + wh * .45f)) < 14f || s[0] > wx + ww - 12f || s[0] < wx + 12f) continue
            k.fs(rgba(255, 250, 235, s[2] * (0.6f + 0.4f * sinf(t * 1.5f + i)))); k.dot(s[0], s[1], s[3]) }
        evey(k, t)
        // three little z's drifting up, while she sleeps
        val q = fmod(t, 60f)
        if ((q < 38f || q > 57f) && waking < 0f && fmod(t, 120f) !in DIG_AT..DIG_AT + DIG_FOR) {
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
