package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.trinineba.quotesonlock.HowTales.at
import com.trinineba.quotesonlock.HowTales.man
import com.trinineba.quotesonlock.HowTales.mix
import com.trinineba.quotesonlock.HowTales.rnd
import com.trinineba.quotesonlock.HowTales.tree
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Hand-drawn moving pictures for more great ideas (see HowIdeas). */
internal object HowIdeas3 {
    private val gold = Color(0xFFE2B04A)
    private val red = Color(0xFFE5483A)
    private val water = Color(0xFF7FA9C4)

    // ---- Schrödinger's Cat ----

    /** A cat sitting up, facing right. */
    private fun HandPen.sitting(x: Float, y: Float, s: Float, t: Float, a: Float, col: Color = ink) {
        line(at(x, y, s, false, 6f, -34f, 13f, -20f, 13f, 0f, -14f, 0f, -17f, -12f, -10f, -28f, -4f, -36f), col, w = 2.1f, alpha = a)
        line(arc(x + 3f * s, y - 43f * s, 10f * s, n = 18), col, w = 2.1f, alpha = a)
        line(at(x, y, s, false, -5f, -49f, -6f, -61f, 1f, -53f), col, w = 2f, alpha = a, single = true); line(at(x, y, s, false, 5f, -53f, 12f, -61f, 12f, -48f), col, w = 2f, alpha = a, single = true)
        val blink = t % 3.1f > 2.9f
        for (e in 0..1) if (blink) line(at(x, y, s, false, -2f + e * 8f, -44f, 2f + e * 8f, -44f), col, w = 1.4f, alpha = a, single = true) else dot(x + e * 8f * s, y - 44f * s, 1.8f * s, acc, a)
        line(at(x, y, s, false, 2f, -40f, 4f, -38f, 6f, -40f), col, w = 1.3f, alpha = a, single = true)
        for (m in 0..1) for (j in 0..1) line(at(x, y, s, false, (if (m == 0) -4f else 10f), -40f + j * 2f, (if (m == 0) -15f else 21f), -42f + j * 5f), col, w = 1f, alpha = a * .7f, single = true, k = j)
        line(at(x, y, s, false, -13f, -2f, -25f, -3f, -31f, -13f, -26f + sin(t * 2.2f) * 4f, -22f), col, w = 2.3f, alpha = a, single = true)
        line(at(x, y, s, false, 5f, -22f, 6f, 0f), col, w = 1.4f, alpha = a, single = true)
    }

    /** The same cat, lying down. */
    private fun HandPen.lying(x: Float, y: Float, s: Float, a: Float, col: Color = ink) {
        line(at(x, y, s, false, -32f, 0f, -34f, -10f, -20f, -18f, 4f, -17f, 16f, -12f), col, w = 2.1f, alpha = a); line(at(x, y, s, false, -32f, 0f, 30f, 0f), col, w = 2f, alpha = a)
        line(arc(x + 24f * s, y - 10f * s, 9.5f * s, n = 18), col, w = 2f, alpha = a)
        line(at(x, y, s, false, 16f, -15f, 13f, -26f, 22f, -20f), col, w = 1.9f, alpha = a, single = true); line(at(x, y, s, false, 26f, -20f, 34f, -26f, 33f, -14f), col, w = 1.9f, alpha = a, single = true)
        for (e in 0..1) { val ex = 20f + e * 8f; line(at(x, y, s, false, ex - 2f, -13f, ex + 2f, -9f), acc, w = 1.4f, alpha = a, single = true); line(at(x, y, s, false, ex + 2f, -13f, ex - 2f, -9f), acc, w = 1.4f, alpha = a, single = true) }
        line(at(x, y, s, false, -32f, -4f, -44f, -3f, -52f, -1f), col, w = 2.3f, alpha = a, single = true)
    }

    val schrodingersCat = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 431
        val step = HowScenes.stepOf(t, 1.8f, 3.6f, 4); val u = HowScenes.inStep(t, 1.8f, 3.6f) / 3.6f
        val drawIn = t <= 1.8f
        val b = rect(46f, 78f, 240f, 138f)
        line(pts(4f, 217f, 328f, 216f), mut, w = 1.4f, frac = intro)
        val open = if (!drawIn && step == 3) seg(u, .05f, .3f) else 0f
        line(b, ink, w = 2.5f, frac = intro)
        // the lid
        val la = -open * 1.1f; line(pts(286f, 78f, 286f - cos(la) * 246f, 78f + sin(la) * 246f * .55f), ink, w = 2.6f, frac = intro)
        line(pts(286f - cos(la) * 246f, 78f + sin(la) * 135f, 286f - cos(la) * 246f, 70f + sin(la) * 135f, 286f, 70f), ink, w = 1.9f, frac = intro)
        // the works: an atom, a hammer on a catch, a flask
        fun works(a: Float, g: Float) {
            val ax = 232f; val ay = 108f
            for (j in 0..2) { val r = j * PF / 3f; line(List(25) { val q = it / 24f * 2 * PF; val ex = cos(q) * 17f; val ey = sin(q) * 6f; Offset(ax + ex * cos(r) - ey * sin(r), ay + ex * sin(r) + ey * cos(r)) }, if (g > 0f) acc else mut, w = 1.4f, alpha = a, single = true, k = j) }
            dot(ax, ay, 3.4f, acc, a); for (j in 0..2) { val q = t * 3f + j * 2.1f; val r = j * PF / 3f; val ex = cos(q) * 17f; val ey = sin(q) * 6f; dot(ax + ex * cos(r) - ey * sin(r), ay + ex * sin(r) + ey * cos(r), 1.8f, bright, a) }
            line(pts(254f, 142f, 268f, 142f), ink, w = 2f, alpha = a); line(pts(262f, 142f, 240f, 150f), ink, w = 2f, alpha = a, single = true); line(rect(230f, 146f, 11f, 9f), ink, w = 1.9f, alpha = a)
            line(pts(229f, 180f, 229f, 190f, 219f, 213f, 249f, 213f, 239f, 190f, 239f, 180f), acc, w = 1.9f, alpha = a); fill(pts(225f, 199f, 243f, 199f, 249f, 213f, 219f, 213f), acc, .4f * a); line(pts(227f, 180f, 241f, 180f), acc, w = 2f, alpha = a, single = true)
        }
        when {
            drawIn || step == 0 -> { works(intro, 0f); sitting(118f, 214f, 1.5f, t, intro); label("poison", 212f, 176f, mut, 14f, if (drawIn) 0f else seg(u, .2f, .35f), align = 1) }
            step == 1 -> {
                works(1f, 1f); sitting(118f, 214f, 1.5f, t, 1f)
                for (j in 0 until 3) { val g = (t * .8f + j / 3f) % 1f; line(arc(232f, 108f, 20f + g * 22f, n = 24), acc, w = 1.3f, alpha = (1f - g) * .8f, single = true, k = j) }
                label("yes?", 176f, 56f, acc, 22f, .45f + .55f * (sin(t * 3f) * .5f + .5f), align = 0); label("no?", 232f, 56f, acc, 22f, .45f + .55f * (.5f - sin(t * 3f) * .5f), align = 0)
            }
            step == 2 -> {
                // shut, with both cats inside at once
                fill(b, mut, .16f); hatch(48f, 80f, 236f, 134f, 15f, mut, .28f)
                val f = .5f + .22f * sin(t * 4f)
                sitting(160f, 212f, 1.55f, t, f, acc); lying(172f, 213f, 1.55f, 1f - f, ink)
                label("both?", 166f, 58f, acc, 22f, seg(u, .15f, .3f), align = 0)
            }
            else -> {
                works(1f, 0f)
                val g = seg(u, .32f, .62f); 
                sitting(118f, mix(214f, 79f, g) - sin(g * PF) * 10f, mix(1.5f, 1.08f, g), t, 1f)
                label("one cat", 190f, 50f, acc, 22f, seg(u, .5f, .7f), align = 0)
            }
        }
        if (drawIn) -1 else step
    }

    // ---- The Trolley Problem ----

    private fun HandPen.tram(x: Float, y: Float, s: Float, t: Float, a: Float, rot: Float = 0f) {
        val c = cos(rot); val q = sin(rot)
        fun p(vararg v: Float) = List(v.size / 2) { val px = v[it * 2] * s; val py = v[it * 2 + 1] * s; Offset(x + px * c - py * q, y + px * q + py * c) }
        line(p(-32f, -8f, -34f, -36f, 32f, -36f, 34f, -8f, -32f, -8f), acc, w = 2.3f, frac = a); line(p(-37f, -36f, 37f, -36f, 32f, -42f, -32f, -42f, -37f, -36f), acc, w = 1.9f, frac = a)
        for (j in 0 until 4) line(p(-28f + j * 15f, -31f, -17f + j * 15f, -31f, -17f + j * 15f, -20f, -28f + j * 15f, -20f, -28f + j * 15f, -31f), ink, w = 1.4f, frac = a, single = true, k = j)
        for (m in 0..1) { val o = p(-18f + m * 36f, -5f).first(); line(arc(o.x, o.y, 5.6f * s, t * 5f, t * 5f + 6.2f, 12), ink, w = 2f, frac = a, single = true, k = m) }
        val l = p(35f, -14f).first(); dot(l.x, l.y, 3f * s, bright, a); dot(l.x + 6f, l.y, 9f * s, bright, .15f * a)
    }

    private fun HandPen.folk(x: Float, y: Float, s: Float, a: Float, k: Int, t: Float, wave: Boolean = true) {
        line(arc(x, y - 23f * s, 4.4f * s, n = 10), ink, w = 1.7f, frac = a, single = true, k = k); line(pts(x, y - 18f * s, x, y - 8f * s), ink, w = 1.8f, frac = a, single = true, k = k)
        line(pts(x - 4f * s, y, x, y - 8f * s, x + 4f * s, y), ink, w = 1.7f, frac = a, single = true, k = k)
        val up = if (wave) abs(sin(t * 6f + k)) * 6f else -5f; line(pts(x - 7f * s, y - (14f + up) * s, x, y - 15f * s, x + 7f * s, y - (14f + up) * s), ink, w = 1.6f, frac = a, single = true, k = k)
    }

    val trolley = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 432
        val drawIn = t <= 1.8f; val loop = ((t - 1.8f).coerceAtLeast(0f)) % 13f; val pull = loop > 6.5f; val v = (loop % 6.5f) / 6.5f
        val main = pts(-30f, 178f, 120f, 178f, 180f, 178f, 340f, 178f); val side = pts(-30f, 178f, 120f, 178f, 176f, 140f, 226f, 104f, 340f, 96f)
        for (m in 0..1) { val p = if (m == 0) main else side; val on = !drawIn && (pull == (m == 1)) && v > .3f
            for (o in 0..1) line(p.map { Offset(it.x, it.y + o * 9f) }, if (on) acc else ink, w = 1.9f, frac = intro, k = m * 7 + o)
            for (j in 0 until 24) { val q = along(p, j / 24f); line(pts(q.x - 1f, q.y - 3f, q.x + 1f, q.y + 12f), mut, w = 1.4f, frac = intro, single = true, k = j) } }
        for (j in 0 until 5) folk(244f + j * 15f, 181f, .95f, intro, j, t, v < .75f)
        folk(274f, 102f, .95f, intro, 9, t, v < .75f)
        // you, and the lever
        val lv = if (drawIn) -.5f else mix(-.5f, .5f, if (pull) seg(v, .22f, .32f) else 0f)
        line(pts(116f, 232f, 116f + sin(lv) * 34f, 232f - cos(lv) * 34f), acc, w = 3f, frac = intro); dot(116f + sin(lv) * 34f, 232f - cos(lv) * 34f, 4f, acc, intro); line(pts(104f, 234f, 128f, 234f), ink, w = 2.4f, frac = intro)
        folk(84f, 238f, 1.7f, intro, 20, t, false); if (!drawIn) line(pts(84f, 212f, 116f + sin(lv) * 34f, 232f - cos(lv) * 34f), ink, w = 1.8f, single = true)
        label("?", 84f, 188f, acc, 25f, if (drawIn) 0f else (1f - seg(v, .3f, .45f)) * (.6f + .4f * sin(t * 4f)), align = 0)
        label("five", 274f, 214f, ink, 16f, intro, align = 0); label("one", 274f, 66f, ink, 16f, intro, align = 0)
        if (!drawIn) {
            // it stops short, whichever way it goes: the question is the choice
            val p = if (pull) side else main; val f = mix(.06f, if (pull) .625f else .565f, seg(v, 0f, .82f)); val o = along(p, f); val n = along(p, f + .02f)
            tram(o.x, o.y + 4f, .92f, t, 1f - seg(v, .94f, 1f), if (f > .38f) atan2(n.y - o.y, n.x - o.x) else 0f)
        } else tram(28f, 182f, .92f, t, intro)
        if (drawIn) -1 else 0
    }

    // ---- The Doppler Effect ----

    private fun HandPen.siren(x: Float, y: Float, s: Float, t: Float, a: Float) {
        line(at(x, y, s, false, -34f, -8f, -34f, -34f, 14f, -34f, 26f, -21f, 34f, -18f, 34f, -8f, -34f, -8f), ink, w = 2.2f, frac = a); line(at(x, y, s, false, 9f, -30f, 14f, -30f, 22f, -20f, 9f, -20f, 9f, -30f), ink, w = 1.5f, frac = a, single = true)
        line(at(x, y, s, false, -18f, -28f, -18f, -14f), red, w = 2.6f, frac = a, single = true); line(at(x, y, s, false, -25f, -21f, -11f, -21f), red, w = 2.6f, frac = a, single = true)
        for (m in 0..1) line(arc(x + (-20f + m * 40f) * s, y - 6f * s, 6f * s, t * 5f, t * 5f + 6.2f, 12), ink, w = 2f, frac = a, single = true, k = m)
        val on = sin(t * 9f) > 0f; line(at(x, y, s, false, -4f, -35f, -3f, -40f, 4f, -40f, 5f, -35f), acc, w = 2.2f, frac = a, single = true); dot(x, y - 38f * s, 11f * s, acc, a * (if (on) .35f else .08f))
    }

    val doppler = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 433
        val step = HowScenes.stepOf(t, 1.8f, 4f, 3); val u = HowScenes.inStep(t, 1.8f, 4f) / 4f; val drawIn = t <= 1.8f
        line(pts(4f, 186f, 328f, 185f), ink, w = 1.8f, frac = intro)
        val every = .11f
        when {
            drawIn || step == 0 -> {
                siren(166f, 184f, 1.05f, t, intro)
                for (j in 0 until 6) { val g = (t * .32f + j / 6f) % 1f; line(arc(166f, 146f, 12f + g * 140f, n = 44), acc, w = 1.8f, alpha = (1f - g) * intro, single = true, k = j) }
            }
            step == 1 -> {
                val sp = 210f; val x = 50f + u * sp
                // each ring stays centred where the siren was when it sent it
                for (j in 0 until 40) { val b = j * every - 1.5f; val age = u - b; if (age <= 0f || age > 1.4f) continue; val r = age * sp * 1.45f; line(arc(50f + b * sp, 146f, r, n = 44), acc, w = 1.8f, alpha = (1f - age / .55f).coerceIn(0f, 1f), single = true, k = j) }
                siren(x, 184f, 1.05f, t, 1f)
                label("squeezed", 284f, 226f, acc, 17f, seg(u, .2f, .4f), align = 0); label("stretched", 48f, 226f, ink, 17f, seg(u, .35f, .55f), align = 0)
            }
            else -> {
                val x = -30f + u * 396f; val near = 166f
                for (j in 0 until 40) { val b = j * .06f - .6f; val age = u - b; if (age <= 0f || age > .5f) continue; line(arc(-30f + b * 396f, 146f, age * 396f * 1.45f, n = 40), acc, w = 1.4f, alpha = (.8f - age / .32f).coerceIn(0f, 1f), single = true, k = j) }
                man(near, 236f, .95f, .35f); siren(x, 184f, 1.05f, t, 1f)
                // the note she hears, drawn as a line that drops as it passes
                val hi = 40f; val lo = 70f
                val tr = List(34) { val q = it / 33f; Offset(30f + q * 272f, mix(hi, lo, seg(q, .44f, .60f))) }; line(tr, mut, w = 1.3f, alpha = .6f, single = true); line(tr, acc, w = 2.6f, frac = u, single = true)
                val o = along(tr, u); dot(o.x, o.y, 5f, bright)
                label("high", 34f, 31f, acc, 17f, 1f); label("low", 300f, 61f, acc, 17f, seg(u, .55f, .7f), align = 1)
            }
        }
        if (drawIn) -1 else step
    }

    // ---- Murmurations ----

    private fun HandPen.bird(x: Float, y: Float, s: Float, ang: Float, flap: Float, col: Color, a: Float, k: Int) {
        val c = cos(ang); val q = sin(ang); fun p(px: Float, py: Float) = Offset(x + (px * c - py * q) * s, y + (px * q + py * c) * s)
        line(listOf(p(-3f, -8f - flap * 2f), p(2f, -1f), p(5f, 0f), p(2f, 1f), p(-3f, 8f + flap * 2f)), col, w = 1.5f * s.coerceAtMost(1.6f), amp = .7f, alpha = a, single = true, k = k)
        line(listOf(p(5f, 0f), p(-6f, 0f)), col, w = 1.5f * s.coerceAtMost(1.6f), amp = .5f, alpha = a, single = true, k = k)
    }

    /** Where bird [k] of the flock is at [t]: a slow swirl that folds over itself. */
    private fun flock(k: Int, t: Float): Offset {
        val r = kotlin.math.sqrt(rnd(k * 3.17f)); val a = rnd(k * 7.31f) * 2 * PF
        val x = r * cos(a); val y = r * sin(a)
        val fold = sin(x * 2.3f + t * .8f) * .8f + sin(y * 1.7f - t * .55f) * .4f
        return Offset(166f + x * 108f + cos(t * .5f) * 24f + y * 26f * sin(t * .6f), 86f + y * 34f * (1f + .35f * sin(t * .7f + x * 2f)) + fold * 25f)
    }

    val murmurations = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 434
        val step = HowScenes.stepOf(t, 1.8f, 4f, 3); val u = HowScenes.inStep(t, 1.8f, 4f) / 4f; val drawIn = t <= 1.8f
        if (drawIn || step != 1) {
            dot(284f, 212f, 30f, acc, .10f * intro); line(arc(284f, 224f, 19f, PF, 2 * PF, 16), acc, w = 2f, frac = intro); line(pts(4f, 226f, 120f, 224f, 230f, 227f, 328f, 224f), ink, w = 1.7f, frac = intro)
            for (j in 0 until 16) { val x = 12f + j * 20.5f; line(pts(x, 226f, x + sin(t * 1.4f + j) * 2f, 206f - rnd(j * 2.1f) * 13f), mut, w = 1.4f, frac = intro, single = true, k = j) }
            val wave = if (!drawIn && step == 2) u * 1.5f else -1f
            for (k in 0 until 330) {
                val p = flock(k, t); if (rnd(k * 1.93f) > intro * 1.02f) continue
                val q = flock(k, t + .06f); val lit = wave >= 0f && abs((p.x - 30f) / 270f - wave + .12f) < .13f
                val d = atan2(q.y - p.y, q.x - p.x); val z = 2.2f + rnd(k * 5.1f) * 1.4f
                if (k % 3 == 0) bird(p.x, p.y, .46f, d, sin(t * 11f + k), if (lit) acc else ink, .9f, k) else dot(p.x, p.y, z * (if (lit) .78f else .48f), if (lit) acc else ink, .85f)
            }
            for (j in 0..1) folk(38f + j * 15f, 227f, .8f, intro, j, t, false)
        } else {
            // close up: one bird, and the seven it watches
            val near = listOf(-62f to -40f, 8f to -62f, 70f to -28f, 62f to 34f, 0f to 54f, -66f to 30f, -98f to -6f)
            val sway = Offset(sin(t * .9f) * 12f, cos(t * 1.1f) * 7f); val turn = sin(t * .9f) * .45f
            for (j in 0 until 9) { val a = j / 9f * 2 * PF + .3f; bird(166f + cos(a) * 158f + sway.x * .7f, 122f + sin(a) * 104f + sway.y * .7f, 1.5f, turn, sin(t * 9f + j), mut, .45f, 40 + j) }
            val c = Offset(166f + sway.x, 122f + sway.y)
            near.forEachIndexed { j, (dx, dy) ->
                val g = seg(u, .06f + j * .055f, .18f + j * .055f); val o = Offset(166f + dx + sway.x * .85f + sin(t * 1.3f + j) * 3f, 122f + dy + sway.y * .85f + cos(t * 1.5f + j) * 3f)
                val l = hypot(o.x - c.x, o.y - c.y); line(listOf(Offset(c.x + (o.x - c.x) * 20f / l, c.y + (o.y - c.y) * 20f / l), Offset(o.x - (o.x - c.x) * 14f / l, o.y - (o.y - c.y) * 14f / l)), acc, w = 1.4f, frac = g, single = true, k = j)
                bird(o.x, o.y, 2f, turn * .9f, sin(t * 9f + j), ink, 1f, j); label("${j + 1}", o.x + 10f, o.y - 12f, acc, 14f, g)
            }
            bird(c.x, c.y, 2.7f, turn, sin(t * 9f), acc, 1f, 30)
        }
        if (drawIn) -1 else step
    }

    // ---- Kintsugi ----

    val kintsugi = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 435
        val drawIn = t <= 1.8f; val v = if (drawIn) 0f else ((t - 1.8f) % 12f) / 12f
        // a tea bowl, in five pieces that share their edges
        val rim = 44f; val a0 = 74f; val b0 = 258f
        val cracks = listOf(
            pts(118f, rim + 3f, 126f, 86f, 112f, 116f, 122f, 146f), pts(122f, 146f, 154f, 132f, 178f, 142f, 206f, 124f), pts(206f, 124f, 196f, 88f, 214f, 66f, 208f, rim + 4f), pts(154f, 132f, 146f, 172f, 156f, 202f), pts(206f, 124f, 228f, 142f, 236f, 152f),
        )
        val shards = listOf(
            pts(a0, rim, 118f, rim + 3f, 126f, 86f, 112f, 116f, 122f, 146f, 118f, 186f, 92f, 152f, 78f, 104f, a0, rim),
            pts(118f, rim + 3f, 166f, rim + 6f, 208f, rim + 4f, 214f, 66f, 196f, 88f, 206f, 124f, 178f, 142f, 154f, 132f, 122f, 146f, 112f, 116f, 126f, 86f, 118f, rim + 3f),
            pts(208f, rim + 4f, b0, rim, 254f, 104f, 236f, 152f, 228f, 142f, 206f, 124f, 196f, 88f, 214f, 66f, 208f, rim + 4f),
            pts(122f, 146f, 154f, 132f, 146f, 172f, 156f, 202f, 134f, 200f, 118f, 186f, 122f, 146f),
            pts(154f, 132f, 178f, 142f, 206f, 124f, 228f, 142f, 236f, 152f, 212f, 188f, 196f, 200f, 156f, 202f, 146f, 172f, 154f, 132f),
        )
        val far = listOf(Triple(-34f, 34f, -.5f), Triple(-6f, -14f, .25f), Triple(34f, 40f, .6f), Triple(-26f, 30f, .7f), Triple(20f, 26f, -.35f))
        line(pts(24f, 224f, 308f, 222f), mut, w = 1.4f, frac = intro)
        val fall = seg(v, .06f, .10f); val br = seg(v, .10f, .17f) - seg(v, .28f, .46f); val drop = if (v < .10f || drawIn) -10f + 10f * fall else 0f
        shards.forEachIndexed { i, p ->
            val (dx, dy, r) = far[i]; val cx = p.map { it.x }.average().toFloat(); val cy = p.map { it.y }.average().toFloat(); val c = cos(r * br); val q = sin(r * br)
            val m = p.map { val x = it.x - cx; val y = it.y - cy; Offset(cx + dx * br + x * c - y * q, (cy + dy * br + x * q + y * c + drop).coerceAtMost(222f)) }
            val apart = br > .01f
            fill(m, water, .20f * intro)
            if (apart) line(m, ink, w = 2f, k = i * 9)
        }
        if (br <= .01f) {
            val d = drop
            line(pts(a0, rim + d, 78f, 104f + d, 92f, 152f + d, 118f, 186f + d, 134f, 200f + d, 196f, 200f + d, 212f, 188f + d, 236f, 152f + d, 254f, 104f + d, b0, rim + d), ink, w = 2.6f, frac = intro)
            line(ellipse(166f, rim + d, 92f, 9f, n = 40), ink, w = 2.2f, frac = intro); line(pts(136f, 201f + d, 140f, 214f + d, 192f, 214f + d, 196f, 201f + d), ink, w = 2.2f, frac = intro)
            for (j in 0 until 6) line(pts(96f + j * 5f, 70f + j * 12f + d, 104f + j * 6f, 74f + j * 12f + d), water, w = 1.6f, frac = intro, single = true, k = j)
        }
        if (v in .095f..0.2f) label("crack", 262f, 76f, red, 24f, 1f - seg(v, .15f, .2f), align = 0, rot = 8f)
        if (v > .46f) {
            // the brush runs gold along every break
            val g = (v - .47f) / .28f * cracks.size
            cracks.forEachIndexed { j, c -> val f = (g - j).coerceIn(0f, 1f); line(c, gold, w = 7f, alpha = .25f, frac = f, single = true); line(c, gold, w = 3.8f, frac = f, k = j); line(c, bright, w = 1f, alpha = .8f, frac = f, single = true)
                if (f > 0f && f < 1f) { val o = along(c, f); line(pts(o.x, o.y, o.x + 5f, o.y - 11f), gold, w = 4.5f, single = true); line(pts(o.x + 5f, o.y - 11f, o.x + 28f, o.y - 54f), ink, w = 2.6f) } }
            val s = seg(v, .78f, .86f); for (j in 0 until 7) { val c = along(cracks[j % 5], .2f + rnd(j * 2.7f) * .6f); val tw = abs(sin(t * 3f + j * 1.9f)) * s; line(pts(c.x - 6f * tw, c.y, c.x + 6f * tw, c.y), bright, w = 1.4f, alpha = tw, single = true); line(pts(c.x, c.y - 6f * tw, c.x, c.y + 6f * tw), bright, w = 1.4f, alpha = tw, single = true) }
        }
        if (drawIn) -1 else 0
    }

    // ---- The Blind Men and the Elephant ----

    private fun HandPen.elephant(a: Float, t: Float, lit: Int) {
        fun c(i: Int) = if (lit == i) acc else ink
        fun w(i: Int) = if (lit == i) 3.2f else 2.2f
        line(pts(92f, 206f, 90f, 150f, 78f, 118f, 88f, 84f, 128f, 66f, 178f, 66f, 208f, 80f), c(0), w = w(0), frac = a)
        line(pts(118f, 206f, 120f, 172f, 176f, 172f, 178f, 206f), c(3), w = w(3), frac = a, k = 3); line(pts(92f, 206f, 118f, 206f), c(3), w = w(3), frac = a, single = true); line(pts(178f, 206f, 206f, 206f, 208f, 160f), c(3), w = w(3), frac = a, k = 7)
        line(pts(200f, 80f, 214f, 62f, 238f, 62f, 254f, 78f, 256f, 100f), ink, w = 2.2f, frac = a)
        val s = sin(t * 1.5f) * 5f
        line(pts(256f, 100f, 262f, 136f, 264f + s * .4f, 168f, 276f + s, 190f, 290f + s, 184f), c(1), w = w(1), frac = a); line(pts(240f, 112f, 246f, 142f, 249f + s * .4f, 174f, 268f + s, 203f, 295f + s, 194f), c(1), w = w(1), frac = a, k = 5)
        line(pts(236f, 116f, 252f, 132f, 280f, 126f), c(2), w = if (lit == 2) 4.6f else 3.6f, frac = a)
        val f = sin(t * 1.9f) * 4f
        line(pts(206f, 78f, 190f - f, 84f, 184f - f, 112f, 200f - f * .5f, 136f, 220f, 122f, 226f, 94f, 206f, 78f), c(4), w = w(4), frac = a)
        dot(238f, 88f, 2.3f, ink, a)
        line(pts(80f, 112f, 66f, 128f, 64f + s * .5f, 154f, 60f + s, 170f), c(5), w = w(5), frac = a); for (j in 0 until 3) line(pts(60f + s, 169f, 55f + s + j * 5f, 180f), c(5), w = 1.7f, frac = a, single = true, k = j)
    }

    val blindMen = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 436
        // the side, the trunk, the tusk, the leg, the ear, the tail
        val said = listOf(Triple("a wall!", 140f, 50f), Triple("a snake!", 292f, 98f), Triple("a spear!", 290f, 112f), Triple("a tree!", 148f, 196f), Triple("a fan!", 150f, 100f), Triple("a rope!", 34f, 196f))
        val men = listOf(56f to false, 320f to true, 304f to true, 148f to false, 176f to false, 34f to false)
        val drawIn = t <= 1.8f; val cyc = (t - 1.8f).coerceAtLeast(0f) % 15.6f
        val step = if (cyc < 2.4f) 0 else if (cyc < 11.4f) 1 else 2; val i = ((cyc - 2.4f) / 1.5f).toInt().coerceIn(0, 5)
        line(pts(4f, 207f, 328f, 206f), ink, w = 1.7f, frac = intro)
        elephant(intro, t, if (!drawIn && step == 1) i else -1)
        // six small men along the front, each with a stick and a hand out
        for (k in 0 until 6) {
            val x = 36f + k * 52f; val on = !drawIn && step == 1 && k == i; val col = if (on) acc else ink; val up = if (on) 8f else 0f; val f = if (men[k].second) -1f else 1f
            line(arc(x, 214f, 5.2f, n = 11), col, w = 1.8f, frac = intro, single = true, k = k); line(pts(x - 6f, 211f, x + 6f, 211f), col, w = 2.4f, frac = intro, single = true, k = k)
            line(pts(x - 6f, 243f, x - 4f, 221f, x + 4f, 221f, x + 6f, 243f), col, w = 1.8f, frac = intro, k = k)
            line(pts(x + 4f * f, 224f, x + 11f * f, 220f - up, x + 14f * f, 214f - up * 1.4f), col, w = 1.7f, frac = intro, single = true, k = k); line(pts(x - 7f * f, 226f, x - 12f * f, 245f), mut, w = 1.5f, frac = intro, single = true, k = k)
        }
        if (!drawIn && step == 1) { val (w, x, y) = said[i]; val g = (cyc - 2.4f) % 1.5f; label(w, x, y, acc, 23f, seg(g, 0f, .2f) * (1f - seg(g, 1.3f, 1.5f)), align = 0, rot = -5f) }
        if (!drawIn && step == 2) said.forEachIndexed { j, (w, x, y) -> label(w.dropLast(1), x, y, acc, 16f, seg(cyc - 11.4f, j * .15f, .4f + j * .15f), align = 0) }
        if (drawIn) -1 else step
    }

    // ---- The Bridges of Königsberg ----

    val konigsberg = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 437
        val step = HowScenes.stepOf(t, 1.8f, 4.2f, 4); val u = HowScenes.inStep(t, 1.8f, 4.2f) / 4.2f; val drawIn = t <= 1.8f
        // north bank, south bank, the island, the land to the east
        val dots = listOf(Offset(150f, 40f), Offset(150f, 210f), Offset(122f, 124f), Offset(270f, 124f))
        val bridge = listOf(pts(92f, 62f, 92f, 102f), pts(140f, 62f, 140f, 102f), pts(92f, 146f, 92f, 188f), pts(140f, 146f, 140f, 188f), pts(168f, 124f, 218f, 124f), pts(262f, 62f, 262f, 102f), pts(262f, 146f, 262f, 188f))
        val net = listOf(
            pts(150f, 40f, 76f, 62f, 122f, 124f), pts(150f, 40f, 184f, 100f, 122f, 124f), pts(150f, 210f, 76f, 188f, 122f, 124f), pts(150f, 210f, 184f, 150f, 122f, 124f), pts(122f, 124f, 196f, 120f, 270f, 124f), pts(150f, 40f, 226f, 68f, 270f, 124f), pts(150f, 210f, 226f, 182f, 270f, 124f),
        )
        val map = if (drawIn || step <= 1) 1f else if (step == 2) 1f - seg(u, .1f, .45f) else 0f
        if (map > 0f) {
            val a = map
            line(pts(4f, 60f, 90f, 64f, 200f, 60f, 328f, 63f), ink, w = 2f, frac = intro, alpha = a); line(pts(4f, 190f, 100f, 187f, 210f, 191f, 328f, 188f), ink, w = 2f, frac = intro, alpha = a)
            line(ellipse(118f, 124f, 52f, 23f, n = 32), ink, w = 2f, frac = intro, alpha = a); line(pts(330f, 104f, 240f, 102f, 217f, 124f, 240f, 147f, 330f, 145f), ink, w = 2f, frac = intro, alpha = a)
            for (r in 0 until 6) { val y = listOf(74f, 82f, 90f, 160f, 168f, 178f)[r]; val x0 = 8f + (t * 12f + r * 47f) % 60f; for (q in 0 until 5) { val x = x0 + q * 66f; if (x < 306f) line(pts(x, y, x + 9f, y - 2f, x + 18f, y), water, w = 1.3f, alpha = .75f * a * intro, single = true, k = r * 5 + q) } }
            for (j in 0 until 7) line(pts(16f + j * 48f, 44f, 16f + j * 48f, 30f, 25f + j * 48f, 22f, 34f + j * 48f, 30f, 34f + j * 48f, 44f, 16f + j * 48f, 44f), mut, w = 1.4f, frac = intro, alpha = a * .8f, k = j)
            line(pts(106f, 128f, 106f, 116f, 112f, 104f, 118f, 116f, 118f, 128f), mut, w = 1.4f, frac = intro, alpha = a)
        }
        // a walk that uses six and is stranded: the seventh is on the other bank
        val walk = pts(66f, 52f, 92f, 56f, 92f, 108f, 116f, 124f, 140f, 108f, 140f, 54f, 200f, 50f, 262f, 54f, 262f, 110f, 240f, 124f, 150f, 124f, 92f, 140f, 92f, 194f, 116f, 200f, 140f, 194f, 140f, 144f, 124f, 126f)
        val f = if (!drawIn && step == 1) seg(u, 0f, .82f) else 0f
        val used = listOf(.10f, .24f, .80f, .93f, .62f, .48f, 9f)
        bridge.forEachIndexed { j, b -> if (map > 0f) {
            val col = if (step == 1 && !drawIn && f >= used[j]) acc else ink; val dx = if (j == 4) 0f else 6f; val dy = if (j == 4) 6f else 0f
            line(b.map { Offset(it.x - dx, it.y - dy) }, col, w = 2.2f, frac = intro, alpha = map, k = j); line(b.map { Offset(it.x + dx, it.y + dy) }, col, w = 2.2f, frac = intro, alpha = map, k = j + 9)
            if (drawIn || step == 0) label("${j + 1}", b[0].x + (if (j == 4) 22f else 13f), if (j == 4) 113f else 88f + (if (j in listOf(2, 3, 6)) 86f else 0f), acc, 16f, if (drawIn) 0f else seg(u, .08f + j * .09f, .16f + j * .09f))
        } }
        if (!drawIn && step == 1) {
            line(walk, acc, w = 2f, frac = f, single = true); val o = along(walk, f); dot(o.x, o.y, 6f, bright); line(arc(o.x, o.y, 7f, n = 12), acc, w = 2f, single = true)
            label("stuck!", 188f, 116f, red, 22f, seg(u, .84f, .92f), align = 0, rot = -6f); line(arc(262f, 167f, 27f, n = 26), red, w = 2.2f, frac = seg(u, .86f, 1f))
        }
        if (!drawIn && step >= 2) {
            val g = if (step == 2) seg(u, .3f, .9f) else 1f
            net.forEachIndexed { j, n -> val c = List(17) { val q = it / 16f; Offset((1 - q) * (1 - q) * n[0].x + 2 * q * (1 - q) * n[1].x + q * q * n[2].x, (1 - q) * (1 - q) * n[0].y + 2 * q * (1 - q) * n[1].y + q * q * n[2].y) }; line(c, ink, w = 2.3f, frac = seg(g, j * .1f, .3f + j * .1f), k = j) }
            dots.forEachIndexed { j, d -> dot(d.x, d.y, 9f * seg(g, 0f, .2f), acc); if (step == 3) { val h = seg(u, .08f + j * .15f, .2f + j * .15f); line(arc(d.x, d.y, 16f, n = 20), acc, w = 1.8f, frac = h); label(if (j == 2) "5" else "3", d.x + (if (j == 3) 22f else if (j == 2) -36f else 22f), d.y + (if (j == 0) 0f else if (j == 1) 14f else 6f), acc, 25f, h) } }
            if (step == 3) label("all odd", 296f, 226f, ink, 20f, seg(u, .72f, .85f), align = 1)
        }
        if (drawIn) -1 else step
    }

    // ---- Sisyphus ----

    val sisyphus = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 438
        val step = HowScenes.stepOf(t, 1.8f, 4f, 3); val u = HowScenes.inStep(t, 1.8f, 4f) / 4f; val drawIn = t <= 1.8f
        val hill = pts(4f, 226f, 60f, 218f, 120f, 184f, 180f, 138f, 232f, 98f, 262f, 84f, 292f, 92f, 328f, 126f)
        line(hill, ink, w = 2.3f, frac = intro); for (j in 0 until 12) { val o = along(hill, .1f + j * .075f); line(pts(o.x, o.y + 8f, o.x + 9f, o.y + 20f), mut, w = 1.2f, frac = intro, single = true, k = j) }
        dot(52f, 46f, 14f, acc, .85f * intro); for (j in 0 until 10) { val a = j / 10f * 2 * PF + t * .1f; line(pts(52f + cos(a) * 20f, 46f + sin(a) * 20f, 52f + cos(a) * 27f, 46f + sin(a) * 27f), acc, w = 1.4f, frac = intro, single = true, k = j) }
        val top = .66f
        val sf = when { drawIn -> .30f; step == 0 -> mix(.30f, top, u) + sin(t * 5f) * .004f; step == 1 -> mix(top, .06f, seg(u, .22f, .8f).let { it * it }); else -> .06f }
        val r = 23f; val g = along(hill, sf); val n = along(hill, sf + .02f); val sl = atan2(n.y - g.y, n.x - g.x); val cx = g.x + sin(sl) * r; val cy = g.y - cos(sl) * r; val roll = sf * 14f
        line(arc(cx, cy, r, roll, roll + 6.4f, 16), acc, w = 2.6f); fill(arc(cx, cy, r, n = 16), acc, .16f); for (j in 0 until 4) { val a = roll + j * 1.7f; line(pts(cx + cos(a) * 6f, cy + sin(a) * 6f, cx + cos(a + .4f) * 14f, cy + sin(a + .4f) * 14f), acc, w = 1.5f, single = true, k = j) }
        // the man, bare-headed: pushing, watching it go, walking down
        val mf = when { drawIn || step == 0 -> sf - .095f; step == 1 -> top - .095f; else -> mix(top - .095f, .155f, u) }
        val m = along(hill, mf); val x = m.x; val y = m.y - (if (step == 1 && !drawIn) sin(((u - .26f) / .24f).coerceIn(0f, 1f) * PF) * 44f else 0f)
        val push = drawIn || step == 0 || (step == 1 && u < .22f)
        if (push) {
            val s = sin(t * 5f) * 5f
            line(pts(x - 4f, y - 26f, x - 11f + s, y - 13f, x - 17f + s, y + 5f), ink, w = 2.2f, frac = intro, single = true); line(pts(x - 4f, y - 26f, x + 4f - s, y - 14f, x - 3f - s, y + 1f), ink, w = 2.2f, frac = intro, single = true)
            line(pts(x - 4f, y - 26f, x + 10f, y - 46f), ink, w = 2.6f, frac = intro); line(arc(x + 13f, y - 53f, 6f, n = 14), ink, w = 2f, frac = intro)
            line(pts(x + 8f, y - 43f, cx - cos(.35f) * r, cy + 4f), ink, w = 2f, frac = intro, single = true); line(pts(x + 6f, y - 40f, cx - cos(.6f) * r, cy + 14f), ink, w = 2f, frac = intro, single = true)
            for (j in 0 until 3) { val q = (t * 1.1f + j / 3f) % 1f; dot(x + 4f - q * 12f, y - 60f + q * 16f, 1.4f, bright, (1f - q) * intro) }
        } else {
            val s = if (step == 2) sin(t * 5f) * 6f else if (u in .26f..0.5f) 9f else 3f; val face = -1f
            line(pts(x, y - 28f, x + s, y - 13f, x + s * 1.2f, y + 1f), ink, w = 2.2f, single = true); line(pts(x, y - 28f, x - s, y - 13f, x - s * 1.2f, y + 1f), ink, w = 2.2f, single = true)
            line(pts(x, y - 28f, x + 1f, y - 50f), ink, w = 2.6f); line(arc(x + face * 1f, y - 58f, 6f, n = 14), ink, w = 2f)
            if (step == 1) { line(pts(x + 1f, y - 46f, x - 8f, y - 38f, x - 4f, y - 28f), ink, w = 1.9f, single = true); line(pts(x + 1f, y - 46f, x + 11f, y - 38f, x + 5f, y - 28f), ink, w = 1.9f, single = true) }
            else { line(pts(x + 1f, y - 46f, x + 6f + s * .4f, y - 34f, x + 4f + s, y - 25f), ink, w = 1.9f, single = true); line(pts(x + 1f, y - 46f, x - 6f - s * .4f, y - 34f, x - 6f - s, y - 26f), ink, w = 1.9f, single = true)
                // whistling, perhaps
                for (j in 0 until 2) { val q = (t * .45f + j / 2f) % 1f; label(if (j == 0) "♪" else "♫", x - 16f - q * 22f, y - 62f - q * 24f, acc, 16f, sin(q * PF) * seg(u, .25f, .45f), align = 0) } }
        }
        if (step == 1 && u in .25f..0.85f) for (j in 0 until 3) line(pts(cx + 26f + j * 9f, cy - 8f - j * 8f, cx + 36f + j * 9f, cy - 15f - j * 8f), mut, w = 1.4f, single = true, k = j)
        if (drawIn) -1 else step
    }
}
