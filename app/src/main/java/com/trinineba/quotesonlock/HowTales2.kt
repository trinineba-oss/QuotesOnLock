package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.trinineba.quotesonlock.HowTales.at
import com.trinineba.quotesonlock.HowTales.fire
import com.trinineba.quotesonlock.HowTales.hut
import com.trinineba.quotesonlock.HowTales.leaf
import com.trinineba.quotesonlock.HowTales.man
import com.trinineba.quotesonlock.HowTales.mix
import com.trinineba.quotesonlock.HowTales.moon
import com.trinineba.quotesonlock.HowTales.rnd
import com.trinineba.quotesonlock.HowTales.stars
import com.trinineba.quotesonlock.HowTales.tree
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** More hand-drawn folktales: the night people of the Caribbean, and Baba Yaga (see HowTales). */
internal object HowTales2 {
    private val ember = Color(0xFFE5483A)
    private val water = Color(0xFF7FA9C4)

    private fun HandPen.ground(a: Float = 1f, y: Float = 210f) = line(pts(4f, y, 110f, y - 2.5f, 220f, y + .5f, 328f, y - 2f), ink, w = 1.8f, frac = a)

    private fun HandPen.palm(x: Float, y: Float, h: Float, a: Float, k: Int, t: Float) {
        line(pts(x, y, x + 5f, y - h * .5f, x + 1f, y - h), mut, w = 2f, frac = a, k = k)
        for (j in 0 until 6) {
            val an = PF * (.02f + j * .19f); val r = 28f; val s = sin(t * 1.3f + j) * 1.6f
            line(pts(x + 1f, y - h, x + 1f - cos(an) * r * .6f, y - h - sin(an) * r * .55f - 6f + s, x + 1f - cos(an) * r, y - h + 8f - sin(an) * r * .45f + s * 2f), leaf, w = 1.7f, frac = a, single = true, k = j + k * 9)
        }
    }

    private fun HandPen.chain(p: List<Offset>, a: Float = 1f, col: Color = mut) {
        val n = p.size
        for (j in 0 until n) ring(p[j].x, p[j].y, 3.9f, if (j % 2 == 0) 2.6f else 1.3f, col, 1.5f, a)
    }

    /** A person in a head-tie and a long skirt. */
    private fun HandPen.woman(x: Float, y: Float, s: Float, flip: Boolean, col: Color = ink, tie: Color = acc, a: Float = 1f, armUp: Float = 0f) {
        line(at(x, y, s, flip, -4f, -44f, -9f, -24f, -13f, 0f, 13f, 0f, 9f, -24f, 5f, -44f, -4f, -44f), col, w = 2f, frac = a)
        line(arc(x, y - 52f * s, 6.2f * s, n = 14), col, w = 1.8f, frac = a, single = true)
        line(at(x, y, s, flip, -6.5f, -53f, -4f, -61f, 4f, -61f, 6.5f, -53f, -6.5f, -53f), tie, w = 2.2f, frac = a)
        line(at(x, y, s, flip, 4f, -41f, 12f, -33f - armUp * 8f, 18f, -30f - armUp * 22f), col, w = 1.8f, frac = a, single = true)
        line(at(x, y, s, flip, -4f, -41f, -10f, -32f, -6f, -25f), col, w = 1.8f, frac = a, single = true)
    }

    // ---- The Douens ----

    /** A douen's foot, with its heel where the toes should be. */
    private fun HandPen.foot(o: Offset, s: Float, flip: Boolean, a: Float, k: Int) {
        val f = if (flip) 1f else -1f
        line(pts(o.x - f * 1.5f * s, o.y - 3f * s, o.x + f * 9f * s, o.y - 2.6f * s, o.x + f * 12f * s, o.y + 1f * s, o.x - f * 2f * s, o.y + 1f * s, o.x - f * 1.5f * s, o.y - 3f * s), acc, w = 2f, amp = .8f, frac = a, single = true, k = k)
        for (j in 0 until 3) dot(o.x + f * (12.5f + j * .3f) * s, o.y + (-2.2f + j * 1.6f) * s, 1.2f * s, acc, a)
    }

    /** A douen: a big straw hat, no face but a mouth, and feet that point behind it. Faces right unless [flip]. */
    private fun HandPen.douen(x: Float, y: Float, s: Float, flip: Boolean, t: Float, a: Float = 1f, walk: Boolean = false, wave: Boolean = false, k: Int = 0) {
        val d = if (walk) sin(t * 8f + k) * 5f else 0f
        val b = y - (if (walk) abs(sin(t * 8f + k)) * 1.5f else 0f)
        // legs, with the toes behind
        line(at(x, b, s, flip, -4f, -15f, -4f + d, -2f), ink, w = 2f, frac = a, single = true, k = k); foot(at(x, b, s, flip, -3f + d, -1f).first(), s, flip, a, k)
        line(at(x, b, s, flip, 5f, -15f, 5f - d, -2f), ink, w = 2f, frac = a, single = true, k = k + 2); foot(at(x, b, s, flip, 6f - d, -1f).first(), s, flip, a, k + 2)
        line(at(x, b, s, flip, -5f, -34f, -10f, -14f, 10f, -14f, 5f, -34f), ink, w = 1.9f, frac = a, k = k)
        if (wave) line(at(x, b, s, flip, 5f, -31f, 15f, -33f, 19f + sin(t * 5f + k) * 3f, -44f), ink, w = 1.8f, frac = a, single = true, k = k)
        else line(at(x, b, s, flip, 5f, -31f, 12f, -24f, 11f, -16f), ink, w = 1.8f, frac = a, single = true, k = k)
        line(at(x, b, s, flip, -5f, -31f, -12f, -24f, -11f, -16f), ink, w = 1.8f, frac = a, single = true, k = k + 4)
        line(arc(x, b - 41f * s, 8.5f * s, -.2f, PF + .2f, 12), ink, w = 1.8f, frac = a, single = true, k = k)
        ring(x + (if (flip) -3f else 3f) * s, b - 37f * s, 2.5f * s, 2.1f * s, ink, 1.5f, a)
        val hat = at(x, b, s, flip, -25f, -42f, -16f, -51f, -6f, -60f, 0f, -63f, 6f, -60f, 16f, -51f, 25f, -42f, 12f, -45f, 0f, -46f, -12f, -45f, -25f, -42f)
        fill(hat, acc, .22f * a); line(hat, acc, w = 2f, frac = a, k = k)
        for (j in 0 until 4) line(at(x, b, s, flip, -1f + j * .7f, -61f, -15f + j * 10f, -46f), acc, w = 1f, alpha = .6f, frac = a, single = true, k = k + j)
    }

    val douens = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 421
        val step = HowScenes.stepOf(t, 1.8f, 3.5f, 4); val u = HowScenes.inStep(t, 1.8f, 3.5f) / 3.5f
        val drawIn = t <= 1.8f
        when {
            drawIn || step == 0 -> {
                stars(intro * .8f); ground(intro)
                tree(24f, 208f, 120f, intro, 3); tree(312f, 208f, 128f, intro, 40)
                douen(98f, 206f, 1.25f, false, t, intro, k = 1); douen(168f, 210f, 1.75f, false, t, intro, wave = true, k = 9); douen(246f, 206f, 1.15f, true, t, intro, k = 17)
                val g = if (drawIn) 0f else seg(u, .25f, .5f)
                label("feet on backwards", 166f, 234f, acc, 17f, g, align = 0)
            }
            step == 1 -> {
                wash(acc, .05f)
                stars(.6f, 8); ground()
                for (j in 0 until 3) tree(22f + j * 46f, 208f, 112f + j * 9f, 1f, 5 + j * 13)
                douen(47f, 208f, 1f, false, t, 1f, wave = true, k = 2); douen(92f, 210f, 1.05f, false, t, 1f, wave = true, k = 7)
                for (j in 0 until 3) { val g = (t * .5f + j / 3f) % 1f; line(arc(100f, 170f, 14f + g * 82f, -.55f, .35f, 12), acc, w = 1.6f, alpha = (1f - g) * .9f, single = true, k = j) }
                label("come and play", 124f, 132f + sin(t * 2f) * 2f, acc, 19f, seg(u, .1f, .3f), rot = -6f)
                hut(284f, 208f, 1.1f, 1f, 30, true)
                // the child, looking round
                man(mix(238f, 214f, seg(u, .35f, .9f)), 209f, .62f, if (u > .35f && u < .9f) t * 7f else .4f, flip = u > .25f)
            }
            step == 2 -> {
                ground(y = 196f); for (j in 0 until 2) tree(18f + j * 296f, 196f, 116f, 1f, 5 + j * 13)
                // the prints run right; the one who made them has gone left
                val p = List(9) { Offset(70f + it * 25f, 214f + (it % 2) * 9f) }
                p.forEachIndexed { j, o ->
                    val a = seg(u, .02f + (8 - j) * .02f, .12f + (8 - j) * .02f)
                    line(ellipse(o.x, o.y, 6.5f, 3f, n = 10), acc, w = 1.5f, alpha = a, single = true, k = j)
                    for (q in 0 until 3) dot(o.x + 9f, o.y - 2.6f + q * 2.6f, 1.1f, acc, a)
                }
                douen(mix(66f, 28f, seg(u, 0f, .5f)), 208f, 1.05f, true, t, 1f - seg(u, .45f, .6f), walk = true, k = 3)
                man(mix(96f, 272f, seg(u, .25f, 1f)), 208f, 1f, t * 7f)
                line(pts(120f, 118f, 92f, 118f), mut, w = 1.4f, alpha = 0f)
                label("they went", 58f, 104f, acc, 16f, seg(u, .3f, .45f), align = 0); arrow(84f, 116f, 36f, 116f, acc, seg(u, .3f, .45f))
                label("he goes", 214f, 104f, ink, 16f, seg(u, .4f, .55f), align = 0); arrow(188f, 116f, 240f, 116f, ink, seg(u, .4f, .55f))
            }
            else -> {
                stars(.8f, 10); ground(); moon(50f, 42f, 14f, 1f)
                hut(236f, 208f, 2.1f, 1f, 30, true)
                woman(196f, 188f, .86f, true, armUp = .5f + .3f * sin(t * 5f))
                label("You, inside!", 120f, 118f, acc, 21f, seg(u, .1f, .25f), align = 0, rot = -5f)
                man(mix(40f, 150f, seg(u, .3f, .9f)), 209f, .62f, t * 9f)
                douen(20f, 209f, .9f, false, t, 1f - seg(u, .5f, .9f), k = 3)
            }
        }
        if (drawIn) -1 else step
    }

    // ---- The Lagahoo ----

    private fun HandPen.lagahooNight(x: Float, y: Float, s: Float, t: Float, a: Float = 1f) {
        val d = sin(t * 4f) * 7f
        line(at(x, y, s, false, -2f, -28f, -2f + d, -14f, -4f + d * 1.3f, 0f, 3f + d * 1.3f, 0f), ink, w = 2.2f, frac = a, single = true)
        line(at(x, y, s, false, 3f, -28f, 3f - d, -14f, 1f - d * 1.3f, 0f, 8f - d * 1.3f, 0f), ink, w = 2.2f, frac = a, single = true, k = 4)
        line(at(x, y, s, false, -7f, -58f, 8f, -58f, 6f, -28f, -6f, -28f, -7f, -58f), ink, w = 2.1f, frac = a)
        line(at(x, y, s, false, -7f, -56f, -15f, -62f, -13f, -68f), ink, w = 2f, frac = a, single = true); line(at(x, y, s, false, 8f, -56f, 17f, -62f, 15f, -68f), ink, w = 2f, frac = a, single = true)
        // the coffin where a head should be, with three candles
        val c = at(x, y, s, false, -31f, -73f, -20f, -82f, 34f, -80f, 34f, -66f, -20f, -64f, -31f, -73f)
        fill(c, acc, .20f * a); line(c, acc, w = 2.2f, frac = a)
        for (j in 0 until 3) {
            val cx = x + (-14f + j * 19f) * s; val cy = y - 81f * s
            line(pts(cx, cy, cx, cy - 9f * s), bright, w = 2.4f, alpha = a, single = true, k = j)
            dot(cx, cy - 13f * s, 9f * s, fire, .16f * a); dot(cx + sin(t * 9f + j) * .7f, cy - 13f * s, 2.6f * s, fire, .95f * a); dot(cx, cy - 12f * s, 1.3f * s, bright, a)
        }
        chain(List(9) { Offset(x - (12f + it * 6.4f) * s, y - (if (it < 4) (26f - it * 7.5f) * s else 1f) + sin(t * 8f + it) * .8f) }, a)
    }

    val lagahoo = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 422
        val step = HowScenes.stepOf(t, 1.8f, 3.6f, 4); val u = HowScenes.inStep(t, 1.8f, 3.6f) / 3.6f
        val drawIn = t <= 1.8f
        when {
            drawIn || step == 0 -> {
                ground(intro)
                dot(294f, 40f, 14f, acc, .9f * intro); for (j in 0 until 10) { val a = j / 10f * 2 * PF + t * .1f; line(pts(294f + cos(a) * 20f, 40f + sin(a) * 20f, 294f + cos(a) * 27f, 40f + sin(a) * 27f), acc, w = 1.5f, frac = intro, single = true, k = j) }
                hut(58f, 208f, 1.4f, intro, 3, false)
                man(246f, 208f, 1.4f, .35f, a = intro)
                val b = sin(t * 2f) * 2f
                line(pts(269f + b, 134f, 265f, 208f), mut, w = 2.2f, frac = intro); line(pts(258f + b, 134f, 270f + b, 134f), mut, w = 2.4f, frac = intro, single = true)
                // but look at his shadow
                val g = if (drawIn) 0f else seg(u, .3f, .6f)
                val sh = at(166f, 208f, 1.3f, false, -14f, 0f, -11f, -30f, -20f, -56f, -14f, -72f, -4f, -76f, -7f, -93f, 1f, -84f, 7f, -95f, 10f, -83f, 26f, -76f, 28f, -70f, 13f, -67f, 13f, -59f, 22f, -40f, 29f, -33f, 26f, -28f, 18f, -32f, 12f, -42f, 11f, -28f, 16f, 0f, 6f, 0f, 1f, -24f, -4f, 0f, -14f, 0f)
                fill(sh, mut, .34f * g); line(sh, mut, w = 1.2f, alpha = .6f * g, single = true); dot(180f, 208f - 78f * 1.3f, 2.4f, ember, g)
            }
            step == 1 -> {
                stars(1f); moon(286f, 40f, 15f, 1f); ground()
                palm(28f, 208f, 92f, 1f, 3, t); palm(306f, 208f, 80f, 1f, 7, t)
                lagahooNight(mix(98f, 236f, u), 208f, 1.35f, t)
                label("clank", mix(56f, 170f, u), 232f, mut, 16f, .5f + .5f * sin(t * 8f), align = 0)
            }
            step == 2 -> {
                stars(.8f, 9); ground()
                val which = (u * 3f).toInt().coerceAtMost(2); val v = u * 3f - which
                val a = seg(v, 0f, .15f) * (1f - seg(v, .88f, 1f)); val x = 160f; val y = 208f
                if (v < .2f || v > .85f) for (j in 0 until 7) { val an = j / 7f * 2 * PF + which; line(arc(x + cos(an) * 46f, 160f + sin(an) * 30f, 10f, an, an + 3.6f, 8), mut, w = 1.5f, alpha = 1f - a, single = true, k = j) }
                when (which) {
                    0 -> {
                        line(at(x, y, 1.5f, false, -34f, -34f, -10f, -36f, 14f, -35f, 26f, -52f, 34f, -58f, 50f, -47f, 48f, -42f, 37f, -44f, 32f, -30f, 24f, -22f, -26f, -22f, -34f, -34f), ink, w = 2.2f, alpha = a)
                        for (j in 0 until 6) line(at(x, y, 1.5f, false, 14f + j * 3.4f, -36f - j * 3.6f, 7f + j * 3.4f, -40f - j * 4f + sin(t * 5f + j) * 2f), acc, w = 1.7f, alpha = a, single = true, k = j)
                        line(at(x, y, 1.5f, false, -34f, -32f, -44f, -24f + sin(t * 3f) * 2f, -43f, -10f), acc, w = 2.2f, alpha = a)
                        for (j in 0 until 4) { val fx = listOf(-30f, -22f, 16f, 25f)[j]; val q = sin(t * 7f + j * 1.7f) * 4f; line(at(x, y, 1.5f, false, fx, -22f, fx + q * .4f, -11f, fx + q, 0f), ink, w = 2f, alpha = a, single = true, k = j) }
                        dot(x + 36f * 1.5f, y - 50f * 1.5f, 2.2f, ember, a)
                    }
                    1 -> {
                        line(ellipse(x, y - 38f, 48f, 24f, n = 30), ink, w = 2.2f, alpha = a); line(arc(x + 52f, y - 42f, 17f, n = 18), ink, w = 2.1f, alpha = a)
                        line(ellipse(x + 69f, y - 40f, 5f, 7f, n = 12), acc, w = 2f, alpha = a); dot(x + 68f, y - 42f, 1f, ink, a); dot(x + 71f, y - 42f, 1f, ink, a)
                        line(pts(x + 40f, y - 55f, x + 43f, y - 68f, x + 53f, y - 59f), ink, w = 1.9f, alpha = a); dot(x + 57f, y - 48f, 2f, ember, a)
                        line(arc(x - 53f, y - 44f, 5f, 0f, 5.2f, 10), acc, w = 1.9f, alpha = a, single = true)
                        for (j in 0 until 4) { val fx = x + listOf(-32f, -20f, 18f, 30f)[j]; val q = sin(t * 8f + j * 1.7f) * 3f; line(pts(fx, y - 18f, fx + q, y), ink, w = 2.4f, alpha = a, single = true, k = j) }
                    }
                    else -> {
                        val seg = List(13) { Offset(x - 84f + it * 13f, y - 18f + sin(it * .9f + t * 5f) * 7f) }
                        seg.forEachIndexed { j, o -> line(arc(o.x, o.y, 8.5f, n = 12), if (j % 2 == 0) acc else ink, w = 1.9f, alpha = a, single = true, k = j); for (m in 0..1) line(pts(o.x, o.y + 7f, o.x - 4f + m * 8f + sin(t * 12f + j) * 3f, y), ink, w = 1.4f, alpha = a, single = true, k = j + m * 13) }
                        val h = seg.last(); dot(h.x + 3f, h.y - 3f, 2f, ember, a); line(pts(h.x + 6f, h.y - 6f, h.x + 18f, h.y - 18f), ink, w = 1.4f, alpha = a, single = true); line(pts(h.x + 8f, h.y - 3f, h.x + 23f, h.y - 9f), ink, w = 1.4f, alpha = a, single = true)
                    }
                }
                chain(List(8) { Offset(x - 92f - it * 9f, y - 3f + sin(t * 9f + it) * 1.2f) }, a)
            }
            else -> {
                // a door in the dark, and what goes by outside
                for (j in 0 until 7) line(pts(22f + j * 48f, 6f, 21f + j * 48f, 244f), mut, w = 1.3f, single = true, k = j, alpha = if (j in 2..4) 0f else 1f)
                val hole = arc(166f, 92f, 60f, PF * .72f, PF * 2.28f, 30) + pts(222f, 226f, 110f, 226f) + listOf(Offset(166f + cos(PF * .72f) * 60f, 92f + sin(PF * .72f) * 60f))
                fill(hole, bright, .07f)
                val x = mix(108f, 226f, u); val vis = seg(x, 126f, 144f) * (1f - seg(x, 188f, 206f))
                moon(196f, 62f, 8f, 1f); line(pts(124f, 208f, 208f, 207f), ink, w = 1.4f)
                lagahooNight(x, 206f, .86f, t, vis)
                line(hole, acc, w = 3f)
                label("12", 296f, 42f, mut, 26f, 1f, align = 0)
                line(arc(296f, 34f, 21f, n = 24), mut, w = 1.4f)
            }
        }
        if (drawIn) -1 else step
    }

    // ---- Mama Dlo ----

    /** Mama Dlo from the waist up, at the water's edge, combing her hair. */
    private fun HandPen.dlo(x: Float, y: Float, s: Float, t: Float, a: Float) {
        val c = sin(t * 1.8f)
        for (j in 0 until 5) line(at(x, y, s, false, -3f + j, -64f, -13f - j * 2f, -52f, -17f - j * 2.4f + c * 1.6f, -30f, -13f - j * 3f + c * 2.5f, -8f), acc, w = 1.7f, frac = a, single = true, k = j * 3)
        line(at(x, y, s, false, -6f, -42f, -9f, -22f, -10f, 0f), ink, w = 2f, frac = a); line(at(x, y, s, false, 7f, -42f, 9f, -22f, 11f, 0f), ink, w = 2f, frac = a)
        line(at(x, y, s, false, -6f, -42f, -2f, -45f, 3f, -45f, 7f, -42f), ink, w = 1.9f, frac = a, single = true)
        line(arc(x + 1f * s, y - 54f * s, 8f * s, n = 16), ink, w = 1.9f, frac = a)
        line(at(x, y, s, false, -7f, -57f, -4f, -64f, 4f, -64f, 9f, -56f), acc, w = 2.4f, frac = a, single = true)
        // the arm that combs
        line(at(x, y, s, false, 7f, -40f, 17f, -34f, 12f - c * 3f, -48f + c * 4f), ink, w = 1.9f, frac = a, single = true)
        val hx = x + (-13f - c * 3f) * s; val hy = y + (-46f + c * 9f) * s
        line(listOf(Offset(x - 6f * s, y - 40f * s), Offset(x - 16f * s, y - 33f * s), Offset(hx, hy)), ink, w = 1.9f, frac = a, single = true)
        for (j in 0 until 4) line(pts(hx - 5f + j * 3f, hy, hx - 5f + j * 3f, hy + 5f), bright, w = 1.4f, frac = a, single = true, k = j); line(pts(hx - 6f, hy, hx + 5f, hy), bright, w = 1.8f, frac = a, single = true)
        for (j in 0 until 3) line(at(x, y, s, false, -8f + j * 6f, -8f + (j % 2) * 3f, -5f + j * 6f, -4f + (j % 2) * 3f, -2f + j * 6f, -8f + (j % 2) * 3f), leaf, w = 1.4f, frac = a, single = true, k = j)
    }

    private fun HandPen.pool(a: Float, t: Float, big: Float = 0f, small: Boolean = false) {
        if (small) { line(ellipse(98f, 206f, 88f, 18f, n = 34), water, w = 2f, frac = a); return }
        line(ellipse(166f, 210f, 150f, 26f, n = 40), water, w = 2f, frac = a)
        for (j in 0 until 4) { val g = (t * .16f + j / 4f) % 1f; line(ellipse(200f, 212f, 20f + g * 100f, 4f + g * 17f, n = 30), water, w = 1.2f + big, alpha = a * (1f - g) * .8f, single = true, k = j) }
    }

    val mamaDlo = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 423
        val step = HowScenes.stepOf(t, 1.8f, 3.5f, 4); val u = HowScenes.inStep(t, 1.8f, 3.5f) / 3.5f
        val drawIn = t <= 1.8f
        for (k in 0 until 3) tree(listOf(20f, 270f, 312f)[k], 186f, 104f + k * 8f, intro, k * 11)
        when {
            drawIn || step <= 1 -> {
                pool(intro, t)
                dlo(140f, 206f, 1.7f, t, intro)
                if (!drawIn && step == 1) {
                    // the coils come up out of the water, one after another
                    for (j in 0 until 3) {
                        val g = seg(u, .05f + j * .18f, .35f + j * .18f); val cx = 194f + j * 38f; val r = 25f - j * 5f
                        val c = arc(cx, 212f + (1f - g) * 24f, r * (.35f + .65f * g), PF, 2 * PF, 14)
                        line(c, leaf, w = 9f - j * 1.6f, amp = 1f, alpha = g, single = true); line(c, bright, w = 1.3f, alpha = .6f * g, single = true)
                        c.forEachIndexed { q, o -> if (q % 3 == 1) dot(o.x, o.y, 1.7f, ink, .8f * g) }
                    }
                    val g = seg(u, .55f, .85f); val sw = sin(t * 3f) * 6f
                    line(pts(300f, 214f, 306f, 196f, 298f + sw, 176f, 306f + sw * 1.6f, 160f), leaf, w = 4f, frac = g, amp = 1f, single = true)
                }
            }
            step == 2 -> {
                pool(1f, t, .6f)
                dlo(92f, 206f, 1.35f, t, 1f)
                // the tail comes down on the water
                val v = (u * 2f) % 1f; val hit = seg(v, .25f, .42f); val an = mix(-1.45f, .02f, hit) - (if (v > .5f) seg(v, .5f, .95f) * 1.47f else 0f)
                val tail = List(16) { val f = it / 15f; val a = an - (1f - f) * .5f * (1f - hit); Offset(136f + cos(a) * f * 118f, 208f + sin(a) * f * 118f - sin(f * PF) * 10f) }
                line(tail, leaf, w = 7f, amp = 1f, single = true); line(tail, bright, w = 1.2f, alpha = .6f, single = true)
                val sp = if (v > .4f) seg(v, .4f, .8f) else 0f
                if (sp > 0f && sp < 1f) { for (j in 0 until 9) { val a = -PF * (.12f + j * .095f); line(pts(236f + cos(a) * (10f + sp * 30f), 206f + sin(a) * (10f + sp * 50f), 236f + cos(a) * (18f + sp * 40f), 206f + sin(a) * (18f + sp * 62f)), water, w = 2f, alpha = 1f - sp, single = true, k = j) } }
                label("CRACK", 236f, 132f, acc, 27f, if (v > .4f) 1f - seg(v, .75f, 1f) else 0f, align = 0, rot = -7f)
            }
            else -> {
                pool(1f, t, small = true); dlo(82f, 204f, 1.2f, t, 1f)
                // the left shoe, sole up, and somebody going home backwards
                line(pts(196f, 232f, 192f, 226f, 196f, 222f, 214f, 221f, 226f, 226f, 224f, 231f, 210f, 232f, 196f, 232f), acc, w = 2f, frac = seg(u, 0f, .2f)); line(pts(196f, 222f, 195f, 217f, 201f, 217f, 202f, 221f), acc, w = 1.8f, frac = seg(u, .05f, .2f), single = true)
                val x = mix(222f, 304f, seg(u, .15f, 1f)); man(x, 234f, 1.15f, -t * 5f, flip = true)
                arrow(248f, 138f, 300f, 138f, acc, seg(u, .3f, .5f)); label("backwards", 272f, 128f, acc, 17f, seg(u, .3f, .5f), align = 0)
            }
        }
        if (drawIn) -1 else step
    }

    // ---- The Moko Jumbie ----

    /** A stilt-walker [h] tall, in long striped trousers; [st] is his stride. */
    private fun HandPen.moko(x: Float, y: Float, h: Float, st: Float, a: Float, s: Float = 1f, look: Boolean = false, k: Int = 0, col: Color = acc, foot: Float = 0f) {
        val d = sin(st) * 17f * s; val lift = foot
        val hip = y - h
        for (m in 0..1) {
            val q = if (m == 0) d else -d; val fx = x + (if (m == 0) -5f else 5f) * s + q; val up = if (cos(st) * (if (m == 0) 1f else -1f) > 0f) abs(cos(st)) * 6f * s else 0f
            line(pts(x - 6f * s + m * 8f * s, hip, fx - 4f * s, y - up - lift), col, w = 1.8f, frac = a, k = k + m * 4); line(pts(x - 1f * s + m * 8f * s, hip, fx + 4f * s, y - up - lift), col, w = 1.8f, frac = a, k = k + m * 4 + 2)
            for (j in 1 until (h / (14f * s)).toInt()) { val f = j * 14f * s / h; val cx = mix(x - 3.5f * s + m * 8f * s, fx, f); val cy = mix(hip, y - up, f); line(pts(cx - 4f * s, cy, cx + 4f * s, cy + 1f), col, w = 1.2f, alpha = .7f * a, single = true, k = j) }
        }
        line(pts(x - 8f * s, hip, x - 7f * s, hip - 23f * s, x + 7f * s, hip - 23f * s, x + 8f * s, hip, x - 8f * s, hip), ink, w = 1.9f, frac = a, k = k)
        line(arc(x, hip - 31f * s, 6.3f * s, n = 14), ink, w = 1.8f, frac = a, single = true, k = k)
        line(pts(x - 14f * s, hip - 35f * s, x + 14f * s, hip - 35f * s), ink, w = 2f, frac = a, single = true); line(pts(x - 6f * s, hip - 35f * s, x, hip - 50f * s, x + 6f * s, hip - 35f * s), col, w = 2f, frac = a, k = k)
        if (look) line(pts(x + 7f * s, hip - 21f * s, x + 17f * s, hip - 25f * s, x + 8f * s, hip - 33f * s), ink, w = 1.8f, frac = a, single = true)
        else line(pts(x + 7f * s, hip - 21f * s, x + 21f * s, hip - (17f + 6f * cos(st)) * s), ink, w = 1.8f, frac = a, single = true)
        line(pts(x - 7f * s, hip - 21f * s, x - 21f * s, hip - (17f - 6f * cos(st)) * s), ink, w = 1.8f, frac = a, single = true)
    }

    val mokoJumbie = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 424
        val step = HowScenes.stepOf(t, 1.8f, 3.5f, 4); val u = HowScenes.inStep(t, 1.8f, 3.5f) / 3.5f
        val drawIn = t <= 1.8f
        when {
            drawIn || step == 0 -> {
                stars(intro * .7f, 10, 60f)
                moko(if (drawIn) 116f else mix(116f, 202f, u), 236f, 138f, t * 2.4f, intro, 1.25f)
                for (r in 0 until 5) line(List(30) { Offset(4f + it * 11.2f, 192f + r * 12f + sin(it * .8f + t * 1.6f + r * 1.9f) * 3.4f) }, water, w = 1.9f - r * .12f, frac = intro, single = true, k = r)
                line(pts(292f, 190f, 300f, 178f, 316f, 170f, 330f, 176f), leaf, w = 1.9f, frac = intro)
                line(pts(2f, 184f, 14f, 176f, 26f, 182f, 34f, 190f), mut, w = 1.6f, frac = intro)
            }
            step == 1 -> {
                stars(.8f); ground()
                for (j in 0 until 4) hut(38f + j * 86f, 208f, .95f, 1f, 5 + j * 9, j % 2 == 0)
                moko(134f, 208f, 118f, sin(t) * .5f, 1f, 1.25f, look = true)
                // trouble, a long way off
                val x = 298f - u * 14f; for (j in 0 until 4) line(arc(x + (j - 1.5f) * 13f, 74f - (j % 2) * 9f, 12f, PF * .9f, PF * 2.1f, 10), ember, w = 1.9f, alpha = .6f + .3f * sin(t * 3f), single = true, k = j)
                dot(x - 7f, 78f, 2f, ember); dot(x + 7f, 78f, 2f, ember)
                for (j in 0 until 9) if ((j + (t * 4f).toInt()) % 3 != 0) dot(160f + j * 13f, 59f + j * 1.6f, 1.2f, acc, seg(u, .1f, .3f))
            }
            step == 2 -> {
                ground()
                // a house with an upstairs window, flags across the street
                line(pts(236f, 208f, 236f, 62f, 328f, 62f, 328f, 208f), ink, w = 2f); line(pts(228f, 64f, 282f, 34f, 332f, 62f), ink, w = 2f)
                line(rect(252f, 86f, 32f, 34f), ink, w = 1.8f); fill(rect(252f, 86f, 32f, 34f), acc, .22f); line(rect(256f, 156f, 24f, 52f), ink, w = 1.7f)
                line(arc(268f, 104f, 6f, n = 12), ink, w = 1.7f, single = true); line(pts(262f, 118f, 268f, 111f, 274f, 118f), ink, w = 1.6f, single = true)
                val cord = List(14) { val f = it / 13f; Offset(f * 230f, 24f + sin(f * PF) * 16f) }; line(cord, mut, w = 1.2f, single = true)
                for (j in 1 until 13) { val o = cord[j]; fill(pts(o.x - 5f, o.y, o.x + 5f, o.y, o.x + sin(t * 4f + j) * 2f, o.y + 11f), listOf(acc, leaf, ember)[j % 3], .75f) }
                val x = 186f + sin(t * 1.6f) * 7f
                moko(x, 208f, 92f, t * 4f, 1f, 1.2f, foot = abs(sin(t * 4f)) * 3f)
                for (j in 0 until 3) { val g = ((t * .8f + j / 3f) % 1f); dot(mix(252f, x + 26f, g), mix(106f, 94f, g) - sin(g * PF) * 15f, 2.8f, bright, 1f - seg(g, .85f, 1f)) }
                for (j in 0 until 4) man(24f + j * 34f, 210f - abs(sin(t * 4f + j)) * 5f, .74f, sin(t * 4f + j) * 1.2f, flip = j % 2 == 1)
            }
            else -> {
                ground(); palm(20f, 208f, 96f, 1f, 3, t)
                dot(284f, 42f, 13f, acc, .85f)
                for (j in 0 until 4) { val g = seg(u, j * .14f, .2f + j * .14f); if (g > 0f) moko(72f + j * 66f, 209f, (26f + j * 25f) * mix(.75f, 1f, g), t * 3.4f + j * 1.3f, g, .74f + j * .09f, k = j * 11, col = listOf(leaf, ember, acc, leaf)[j]) }
            }
        }
        if (drawIn) -1 else step
    }

    // ---- The Rolling Calf ----

    /** The calf, facing left when [flip]: a heavy beast with eyes like coals. */
    private fun HandPen.calf(x: Float, y: Float, s: Float, t: Float, run: Boolean, flip: Boolean, a: Float = 1f, down: Boolean = false) {
        val hy = if (down) 20f else 0f
        line(at(x, y, s, flip, -36f, -40f, -14f, -46f, 10f, -47f, 24f, -44f, 32f, -30f, 24f, -18f, -26f, -18f, -38f, -24f, -36f, -40f), ink, w = 2.4f, alpha = a)
        line(at(x, y, s, flip, 22f, -45f, 34f, -54f + hy, 52f, -46f + hy, 58f, -36f + hy, 52f, -29f + hy, 40f, -29f + hy, 30f, -30f), ink, w = 2.3f, alpha = a)
        line(at(x, y, s, flip, 35f, -54f + hy, 30f, -66f + hy, 38f, -68f + hy), ink, w = 2f, alpha = a, single = true); line(at(x, y, s, flip, 42f, -52f + hy, 46f, -65f + hy, 52f, -63f + hy), ink, w = 2f, alpha = a, single = true)
        line(at(x, y, s, flip, -37f, -38f, -48f, -46f + sin(t * 4f) * 4f, -50f, -58f + sin(t * 4f) * 5f), ink, w = 1.9f, alpha = a, single = true)
        for (j in 0 until 4) { val fx = listOf(-30f, -21f, 14f, 23f)[j]; val q = if (run) sin(t * 11f + (if (j < 2) 0f else 2.2f) + j % 2 * .6f) * 13f else 0f; line(at(x, y, s, flip, fx, -19f, fx + q * .5f, -9f, fx + q, if (run) -abs(q) * .2f else 0f), ink, w = 2.4f, alpha = a, single = true, k = j * 5) }
        val f = if (flip) -1f else 1f
        for (e in 0..1) { val ex = x + (43f + e * 8f) * s * f; val ey = y + (-45f + e + hy) * s; dot(ex, ey, 8f * s, ember, .22f * a); dot(ex, ey, 3f * s, ember, a); dot(ex, ey, 1.2f * s, bright, a) }
        for (j in 0 until 3) { val g = (t * 1.4f + j / 3f) % 1f; dot(x + (58f + g * 20f) * s * f, y + (-36f + hy - g * 5f + sin(t * 6f + j) * 2f) * s, (3.4f - g * 2f) * s, fire, (1f - g) * .85f * a) }
        chain(List(10) { val dx = 28f - it * 7.4f; Offset(x + (if (it < 3) dx else dx) * s * f, y + (if (it < 4) -22f + it * 6.4f else 1f) * s + sin(t * 10f + it) * 1f) }, a)
    }

    val rollingCalf = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 425
        val step = HowScenes.stepOf(t, 1.8f, 3.5f, 4); val u = HowScenes.inStep(t, 1.8f, 3.5f) / 3.5f
        val drawIn = t <= 1.8f
        when {
            drawIn || step == 0 -> {
                stars(intro, 18)
                // a road going away into the dark, and something on it
                line(pts(40f, 246f, 128f, 122f, 150f, 96f), ink, w = 1.9f, frac = intro); line(pts(292f, 246f, 204f, 122f, 182f, 96f), ink, w = 1.9f, frac = intro)
                for (k in 0 until 3) { tree(22f + k * 30f, 214f - k * 38f, 84f - k * 22f, intro, k * 9); tree(310f - k * 30f, 214f - k * 38f, 84f - k * 22f, intro, 50 + k * 9) }
                val v = if (drawIn) 0f else u; val s = mix(.35f, 1.5f, v * v); val y = mix(104f, 176f, v * v)
                for (e in 0..1) { val x = 166f + (e * 2 - 1) * 14f * s; dot(x, y, 15f * s, ember, .2f * intro); dot(x, y, 5.4f * s, ember, intro); dot(x, y, 2f * s, bright, intro) }
                if (v > .45f) { val g = seg(v, .45f, .9f); line(pts(166f - 30f * s, y - 22f * s, 166f - 24f * s, y + 14f * s, 166f - 11f * s, y + 32f * s, 166f + 11f * s, y + 32f * s, 166f + 24f * s, y + 14f * s, 166f + 30f * s, y - 22f * s), ink, w = 2.2f, alpha = g); line(pts(166f - 22f * s, y - 10f * s, 166f - 34f * s, y - 26f * s, 166f - 24f * s, y - 34f * s), ink, w = 2f, alpha = g, single = true); line(pts(166f + 22f * s, y - 10f * s, 166f + 34f * s, y - 26f * s, 166f + 24f * s, y - 34f * s), ink, w = 2f, alpha = g, single = true) }
                for (j in 0 until 3) label("clink", 92f + j * 66f, 218f + (j % 2) * 16f, mut, 14f + v * 5f, if (drawIn) 0f else (.35f + .5f * sin(t * 7f + j * 2f)), align = 0)
            }
            step == 1 -> {
                stars(1f); ground()
                for (k in 0 until 5) { val x = ((k * 78f - t * 90f) % 390f + 390f) % 390f - 28f; tree(x, 207f, 90f + 18f * rnd(k * 4.1f), 1f, k * 11) }
                calf(98f + sin(t * 2f) * 7f, 209f - abs(sin(t * 6f)) * 5f, 1.2f, t, true, false)
                man(258f + sin(t * 1.4f) * 5f, 209f - abs(sin(t * 5f)) * 3f, 1.05f, t * 10f)
            }
            step == 2 -> {
                stars(1f); ground(y = 206f)
                calf(118f, 206f, 1.2f, t, false, false, down = true)
                val n = 16; val done = (u * 11f).toInt()
                for (k in 0 until n) { val gx = 176f + rnd(k * 2.9f) * 84f; val gy = 212f + rnd(k * 6.7f) * 26f; val a = rnd(k * 1.7f) * 2.4f; line(pts(gx - cos(a) * 5f, gy - sin(a) * 3.4f, gx + cos(a) * 5f, gy + sin(a) * 3.4f), if (k < done) acc else bright, w = 2f, amp = .5f, single = true, k = k) }
                label("${done + 1}…", 206f, 142f, ink, 24f)
                val g = seg(u, .1f, .9f); man(mix(262f, 350f, g), 206f, .95f, t * 9f)
                label("matches", 226f, 192f, mut, 15f, seg(u, .05f, .2f) * (1f - seg(u, .6f, .8f)), align = 0)
            }
            else -> {
                // the crossroads, the knife, and the moon coming out
                val m = seg(u, .3f, .7f)
                stars(1f - .4f * m); moon(166f, 44f, 20f, .25f + .75f * m)
                for (j in 0 until 3) line(arc(150f - m * 60f + j * 22f, 50f - (j % 2) * 7f, 15f, PF * .9f, PF * 2.1f, 10), mut, w = 1.7f, alpha = 1f - m * .7f, single = true, k = j)
                line(pts(4f, 178f, 138f, 182f, 116f, 246f), ink, w = 1.8f); line(pts(328f, 178f, 196f, 182f, 220f, 246f), ink, w = 1.8f); line(pts(4f, 160f, 146f, 162f, 156f, 132f), ink, w = 1.6f); line(pts(328f, 160f, 188f, 162f, 178f, 132f), ink, w = 1.6f)
                val k = seg(u, .05f, .2f); val ky = mix(150f, 196f, k)
                val bl = pts(167f, ky + 3f, 162f, ky - 10f, 162f, ky - 34f, 172f, ky - 34f, 172f, ky - 6f, 167f, ky + 3f); fill(bl, bright, .7f); line(bl, ink, w = 1.6f, amp = .8f); line(pts(163f, ky - 35f, 162f, ky - 62f, 172f, ky - 62f, 171f, ky - 35f, 163f, ky - 35f), acc, w = 3.2f, amp = .8f)
                man(216f, 236f, 1.1f, .4f, flip = true)
                val back = seg(u, .35f, 1f); calf(mix(74f, -40f, back), 176f, .82f, t, back > 0f && back < 1f, back > .06f, 1f - seg(u, .75f, 1f))
            }
        }
        if (drawIn) -1 else step
    }

    // ---- The Moongazer ----

    /** The giant, one foot each side of the road: [open] is how far apart his legs are. */
    private fun HandPen.gazer(x: Float, open: Float, t: Float, a: Float) {
        val hip = 104f; val b = sin(t * 1.1f) * .8f
        for (m in 0..1) { val q = if (m == 0) -1f else 1f; val fx = x + q * (6f + 60f * open)
            line(pts(x + q * 13f, hip, fx + q * 7f, 206f, fx + q * 13f, 212f), ink, w = 2.3f, frac = a, k = m * 5); line(pts(x + q * 2f, hip + 5f, fx - q * 5f, 212f, fx + q * 13f, 212f), ink, w = 2.3f, frac = a, k = m * 5 + 2) }
        line(pts(x - 13f, hip, x - 17f, 62f + b, x + 17f, 62f + b, x + 13f, hip), ink, w = 2.3f, frac = a)
        line(pts(x - 17f, 63f + b, x - 27f, 84f, x - 24f, 112f), ink, w = 2.1f, frac = a, single = true); line(pts(x + 17f, 63f + b, x + 27f, 84f, x + 24f, 112f), ink, w = 2.1f, frac = a, single = true)
        // his face is turned up to the moon
        line(pts(x + 3f, 61f + b, x + 5f, 55f + b), ink, w = 2.2f, frac = a, single = true)
        line(pts(x - 5f, 54f + b, x - 7f, 41f + b, x + 1f, 33f + b, x + 13f, 32f + b, x + 19f, 38f + b, x + 24f, 39f + b, x + 20f, 45f + b, x + 15f, 54f + b, x + 5f, 57f + b, x - 5f, 54f + b), ink, w = 2f, frac = a)
        dot(x + 13f, 39f + b, 2f, acc, a)
    }

    val moongazer = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 426
        val step = HowScenes.stepOf(t, 1.8f, 3.8f, 3); val u = HowScenes.inStep(t, 1.8f, 3.8f) / 3.8f
        val drawIn = t <= 1.8f
        stars(intro, 16); moon(272f, 38f, 23f, intro)
        line(pts(4f, 214f, 100f, 212f, 232f, 214f, 328f, 212f), mut, w = 1.4f, frac = intro)
        line(pts(96f, 246f, 126f, 204f, 141f, 176f), ink, w = 1.8f, frac = intro); line(pts(206f, 246f, 176f, 204f, 161f, 176f), ink, w = 1.8f, frac = intro)
        palm(30f, 210f, 98f, intro, 3, t); palm(300f, 210f, 84f, intro, 7, t)
        when {
            drawIn || step == 0 -> {
                gazer(151f, 1f, t, intro)
                if (!drawIn) for (j in 0 until 8) { val g = (j / 8f + t * .12f) % 1f; dot(mix(176f, 246f, g), 38f, 1.2f, bright, .8f * sin(g * PF) * seg(u, .1f, .3f)) }
            }
            step == 1 -> {
                // he shuts them; the walker jumps clear only just in time
                val shut = seg(u, .42f, .50f) - seg(u, .72f, .92f)
                gazer(151f, 1f - .82f * shut, t, 1f)
                val go = if (u < .42f) seg(u, 0f, .42f) else 1f - seg(u, .42f, .56f) * .9f
                val y = mix(247f, 224f, go) - (if (u in .42f..0.6f) sin((u - .42f) / .18f * PF) * 16f else 0f); val x = 151f + (if (u > .42f) seg(u, .42f, .56f) * 96f else 0f)
                man(x, y, mix(.95f, .74f, go), if (u < .42f || u > .8f) t * 7f else 1.6f)
                label("snap!", 151f, 170f, acc, 25f, if (u > .47f) 1f - seg(u, .68f, .8f) else 0f, align = 0, rot = -6f)
            }
            else -> {
                gazer(151f, 1f, t, 1f)
                val p = pts(151f, 246f, 216f, 238f, 262f, 218f, 254f, 200f, 212f, 192f); val o = along(p, seg(u, 0f, .95f))
                for (j in 0 until 14) { val f = j / 14f; if (f < u) { val d = along(p, f); dot(d.x, d.y, 1.5f, acc, .8f) } }
                man(o.x, o.y, mix(.95f, .55f, u), t * 6f, flip = u > .62f)
                label("goodnight", 224f, 148f, acc, 16f, seg(u, .35f, .5f) * (1f - seg(u, .85f, 1f)), align = 0)
            }
        }
        if (drawIn) -1 else step
    }

    // ---- Gang Gang Sara ----

    private fun HandPen.flying(x: Float, y: Float, s: Float, t: Float, a: Float, rot: Float = 0f) {
        val c = cos(rot); val q = sin(rot)
        fun p(vararg v: Float) = List(v.size / 2) { val px = v[it * 2] * s; val py = v[it * 2 + 1] * s; Offset(x + px * c - py * q, y + px * q + py * c) }
        val w = sin(t * 5f) * 3f
        line(p(14f, -4f, 0f, -7f, -20f, -10f + w, -46f, -9f - w, -52f, 0f + w, -42f, 7f - w, -20f, 5f, 0f, 4f, 13f, 3f, 14f, -4f), acc, w = 2.1f, frac = a)
        for (j in 0 until 3) line(p(2f, -4f + j * 3.4f, -24f, -6f + j * 5f + w * .5f, -46f, -6f + j * 6f - w), acc, w = 1f, alpha = .6f, frac = a, single = true, k = j)
        val h = p(23f, -5f).first(); line(arc(h.x, h.y, 6.4f * s, n = 14), ink, w = 1.9f, frac = a, single = true); line(p(18f, -9f, 14f, -13f, 21f, -14f, 27f, -11f, 18f, -9f), ember, w = 2.2f, frac = a)
        line(p(14f, -10f, 6f, -14f + w * .5f, -2f, -13f - w), ember, w = 1.7f, frac = a, single = true)
        line(p(11f, -2f, 26f, 3f, 40f, -1f + w * .4f), ink, w = 1.9f, frac = a, single = true); line(p(9f, 2f, 20f, 11f, 34f, 12f - w * .4f), ink, w = 1.9f, frac = a, single = true)
        line(p(-46f, -4f, -58f, -5f + w), ink, w = 1.8f, frac = a, single = true); line(p(-46f, 3f, -57f, 5f + w), ink, w = 1.8f, frac = a, single = true)
    }

    private fun HandPen.sea(a: Float, t: Float, from: Float = 206f, rows: Int = 3) {
        for (r in 0 until rows) line(List(30) { Offset(4f + it * 11.2f, from + r * 14f + sin(it * .8f + t * 1.6f + r * 1.9f) * 3.2f) }, water, w = 1.8f, frac = a, single = true, k = r)
    }

    /** The great silk cotton tree. */
    private fun HandPen.ceiba(x: Float, y: Float, a: Float) {
        line(pts(x - 44f, y, x - 22f, y - 14f, x - 14f, y - 42f, x - 12f, y - 120f), ink, w = 2.2f, frac = a); line(pts(x + 46f, y, x + 23f, y - 15f, x + 15f, y - 42f, x + 12f, y - 120f), ink, w = 2.2f, frac = a, k = 4)
        line(pts(x - 10f, y, x - 5f, y - 22f), mut, w = 1.5f, frac = a, single = true); line(pts(x + 14f, y, x + 7f, y - 24f), mut, w = 1.5f, frac = a, single = true)
        for (m in 0..1) { val q = m * 2 - 1f; line(pts(x + q * 10f, y - 112f, x + q * 48f, y - 134f, x + q * 84f, y - 136f), ink, w = 2f, frac = a, k = m) }
        for (j in 0 until 9) { val an = PF + j / 8f * PF; line(arc(x + cos(an) * 84f, y - 146f + sin(an) * 30f, 19f, an - 1.5f, an + 1.5f, 10), leaf, w = 1.8f, frac = a, single = true, k = j * 5) }
    }

    val gangGangSara = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 427
        val step = HowScenes.stepOf(t, 1.8f, 3.6f, 4); val u = HowScenes.inStep(t, 1.8f, 3.6f) / 3.6f
        val drawIn = t <= 1.8f
        when {
            drawIn || step == 0 -> {
                stars(intro, 16); moon(268f, 40f, 17f, intro); sea(intro, t)
                for (j in 0 until 4) { val x0 = ((t * 60f + j * 92f) % 380f) - 40f; line(pts(x0, 82f + j * 21f, x0 + 24f, 78f + j * 21f, x0 + 46f, 82f + j * 21f), mut, w = 1.3f, alpha = .7f * intro, single = true, k = j) }
                flying(if (drawIn) 148f else mix(148f, 206f, u), 122f + sin(t * 1.6f) * 7f, 1.5f, t, intro, -.10f)
            }
            step == 1 -> {
                ground(); palm(34f, 208f, 98f, 1f, 3, t); hut(236f, 208f, 1.7f, 1f, 9, true)
                dot(76f, 42f, 13f, acc, .85f)
                woman(150f, 209f, 1.35f, false, tie = ember)
                // a baby, bundled up
                val r = sin(t * 2f) * 1.5f; line(ellipse(172f, 163f + r, 13f, 7f, n = 14), bright, w = 2f); line(arc(183f, 160f + r, 5f, n = 10), ink, w = 1.7f, single = true); for (j in 0 until 2) line(pts(164f + j * 7f, 158f + r, 161f + j * 7f, 168f + r), bright, w = 1.2f, single = true, k = j)
                man(mix(-10f, 92f, seg(u, .15f, .7f)), 209f, 1.2f, if (u in .15f..0.7f) t * 6f else .4f)
            }
            step == 2 -> {
                stars(.7f, 9, 40f); ground(y = 224f); ceiba(166f, 224f, 1f)
                val g = seg(u, 0f, .8f); val y = mix(222f, 104f, g)
                woman(166f + 24f - 8f * g, y, .84f, true, tie = ember, armUp = .6f + .5f * sin(t * 7f))
                if (u > .72f) { val h = seg(u, .75f, .95f); for (j in 0 until 5) line(pts(200f + j * 7f, 68f - j * 7f, 206f + j * 7f, 62f - j * 7f), acc, w = 1.6f, alpha = h * (1f - j * .15f), single = true, k = j) }
            }
            else -> {
                // she comes down like a leaf, and stays
                sea(1f, t, 178f, 2); line(pts(4f, 212f, 150f, 206f, 328f, 212f), ink, w = 1.8f)
                val f = seg(u, 0f, .5f)
                if (u < .6f) woman(116f + sin(f * 7f) * 20f, mix(62f, 208f, f), .95f, false, tie = ember, a = 1f - seg(u, .5f, .6f), armUp = 1f)
                label("salt", 60f, 60f, mut, 17f, seg(u, .05f, .2f) * (1f - seg(u, .5f, .65f)), align = 0); for (j in 0 until 6) dot(46f + rnd(j * 3f) * 30f, 68f + rnd(j * 7f) * 12f, 1.4f, bright, seg(u, .05f, .2f) * (1f - seg(u, .5f, .65f)))
                val h = seg(u, .55f, .8f)
                for (m in 0..1) { val x = 146f + m * 52f; line(pts(x - 16f, 208f, x - 16f, 172f, x - 9f, 161f, x + 9f, 161f, x + 16f, 172f, x + 16f, 208f), if (m == 0) ink else acc, w = 2.1f, frac = h) }
                label("Tom", 146f, 188f, ink, 15f, h, align = 0); label("Sara", 198f, 188f, acc, 15f, h, align = 0)
                for (j in 0 until 5) { val x = 122f + j * 25f; line(pts(x, 210f, x + 1f, 199f), leaf, w = 1.4f, frac = seg(u, .7f, .9f), single = true, k = j); dot(x + 1f, 197f, 3f, listOf(ember, acc, bright)[j % 3], seg(u, .78f, .92f)) }
                for (j in 0 until 4) { val x = 190f + j * 24f + u * 30f; val y = 62f - j * 8f; val w = sin(t * 6f + j) * 5f; line(pts(x - 9f, y - w, x, y, x + 9f, y - w), ink, w = 1.6f, alpha = seg(u, .5f, .7f), single = true, k = j) }
            }
        }
        if (drawIn) -1 else step
    }

    // ---- Baba Yaga ----

    /** Her hut on hen's legs; [turn] goes from 0 (its back to us) to 1 (its door). */
    private fun HandPen.henHut(x: Float, y: Float, t: Float, a: Float, turn: Float) {
        val b = sin(t * 2.2f) * 2f; val w = abs(cos(turn * PF)).coerceAtLeast(.12f); val front = turn > .5f
        for (m in 0..1) { val q = m * 2 - 1f; val fx = x + q * 15f
            line(pts(x + q * 13f * w, y - 54f + b, fx + q * 7f, y - 30f + b * .5f, fx - q * 2f, y - 5f), acc, w = 2.6f, frac = a, k = m)
            for (j in 0 until 3) line(pts(fx - q * 2f, y - 5f, fx - 13f + j * 12f, y + 2f), acc, w = 2.1f, frac = a, single = true, k = j + m * 4) }
        line(pts(x - 37f * w, y - 54f + b, x - 34f * w, y - 104f + b, x + 34f * w, y - 104f + b, x + 37f * w, y - 54f + b, x - 37f * w, y - 54f + b), ink, w = 2.2f, frac = a)
        line(pts(x - 48f * w, y - 100f + b, x, y - 146f + b, x + 48f * w, y - 100f + b, x - 48f * w, y - 100f + b), ink, w = 2.2f, frac = a)
        for (j in 0 until 4) line(pts(x - 36f * w, y - 64f - j * 11f + b, x + 36f * w, y - 64f - j * 11f + b), mut, w = 1.1f, frac = a, alpha = .7f, single = true, k = j)
        line(pts(x + 18f * w, y - 126f + b, x + 18f * w, y - 145f + b, x + 27f * w, y - 145f + b, x + 27f * w, y - 119f + b), ink, w = 1.8f, frac = a, single = true)
        for (j in 0 until 3) { val g = (t * .3f + j / 3f) % 1f; line(arc(x + 22f * w + g * 14f, y - 152f + b - g * 26f, 4f + g * 5f, 0f, 4.8f, 9), mut, w = 1.4f, alpha = (1f - g) * a, single = true, k = j) }
        if (front) { val d = rect(x - 13f * w, y - 90f + b, 26f * w, 36f); fill(d, acc, .35f * a); line(d, ink, w = 2f, alpha = a); dot(x + 7f * w, y - 72f + b, 1.6f, bright, a); line(arc(x, y - 118f + b, 7f * w, n = 12), acc, w = 1.7f, alpha = a, single = true) }
    }

    private fun HandPen.pine(x: Float, y: Float, h: Float, a: Float, k: Int) {
        line(pts(x, y, x, y - h * .2f), mut, w = 2.2f, frac = a, single = true, k = k)
        for (j in 0 until 4) { val yy = y - h * (.18f + j * .2f); val w = h * (.24f - j * .05f); line(pts(x - w, yy, x, yy - h * .26f, x + w, yy, x - w, yy), leaf, w = 1.6f, frac = a, single = true, k = k + j * 3) }
    }

    val babaYaga = HowScene { t ->
        val intro = ez(t / 1.6f); seed = 428
        val step = HowScenes.stepOf(t, 1.8f, 3.7f, 4); val u = HowScenes.inStep(t, 1.8f, 3.7f) / 3.7f
        val drawIn = t <= 1.8f
        when {
            drawIn || step <= 1 -> {
                stars(intro * .8f, 10, 50f); moon(290f, 36f, 12f, intro)
                for (k in 0 until 5) pine(listOf(24f, 66f, 260f, 296f, 322f)[k], 214f, 104f + 30f * rnd(k * 3.3f), intro, k * 13)
                ground(intro, 216f)
                val turn = if (drawIn || step == 0) 0f else seg(u, .35f, .75f)
                henHut(164f, 214f, t, intro, turn)
                if (!drawIn && step == 1) {
                    woman(66f, 217f, .9f, false, armUp = .4f)
                    label("back to the forest,", 128f, 26f, acc, 16f, seg(u, .02f, .14f), align = 0); label("front to me", 128f, 43f, acc, 16f, seg(u, .12f, .24f), align = 0)
                }
            }
            step == 2 -> {
                stars(1f, 18); moon(60f, 44f, 17f, 1f)
                for (k in 0 until 6) { val x = ((k * 66f - t * 46f) % 396f + 396f) % 396f - 30f; pine(x, 244f, 66f + 18f * rnd(k * 3.3f), 1f, k * 13) }
                val x = 178f; val y = 146f + sin(t * 2.4f) * 6f
                // the mortar, with her in it
                line(pts(x - 28f, y - 6f, x - 21f, y + 27f, x - 8f, y + 33f, x - 14f, y + 41f, x + 14f, y + 41f, x + 8f, y + 33f, x + 21f, y + 27f, x + 28f, y - 6f), ink, w = 2.3f); line(ellipse(x, y - 6f, 28f, 7f), ink, w = 2f)
                line(pts(x - 12f, y - 8f, x - 11f, y - 34f, x + 2f, y - 42f, x + 13f, y - 30f, x + 13f, y - 8f), acc, w = 2.1f)
                line(arc(x + 13f, y - 47f, 8.5f, n = 14), ink, w = 1.9f); line(pts(x + 20f, y - 49f, x + 30f, y - 45f, x + 21f, y - 42f), ink, w = 1.8f, single = true); dot(x + 16f, y - 49f, 1.3f, ink)
                line(arc(x + 11f, y - 50f, 10.5f, PF * .75f, PF * 1.95f, 10), acc, w = 2.6f, single = true); for (j in 0 until 4) line(pts(x + 4f, y - 47f + j * 3f, x - 14f - j * 2f, y - 44f + j * 5f + sin(t * 7f + j) * 3f), mut, w = 1.4f, single = true, k = j)
                // the pestle in front, the broom behind
                val r = sin(t * 2.4f) * 4f; line(pts(x + 9f, y - 32f, x + 30f, y - 22f), ink, w = 1.9f, single = true); line(pts(x + 24f + r, y - 44f, x + 42f - r, y + 32f), bright, w = 3.2f); line(pts(x + 42f - r, y + 32f, x + 44f - r, y + 42f), bright, w = 6f, single = true)
                line(pts(x - 9f, y - 28f, x - 30f, y - 16f), ink, w = 1.9f, single = true); line(pts(x - 20f, y - 24f, x - 62f, y + 12f + r), mut, w = 2.2f); for (j in 0 until 5) line(pts(x - 60f, y + 10f + r, x - 82f - j, y + 12f + j * 6f + r * 1.5f), acc, w = 1.6f, single = true, k = j)
                for (j in 0 until 4) { val g = (t * .9f + j / 4f) % 1f; line(pts(x - 88f - g * 60f, y + 14f + j * 8f, x - 104f - g * 60f, y + 15f + j * 8f), mut, w = 1.3f, alpha = 1f - g, single = true, k = j) }
            }
            else -> {
                stars(.7f, 9, 40f); for (k in 0 until 6) pine(18f + k * 60f, 214f, 100f + 34f * rnd(k * 5.3f), 1f, k * 13)
                ground(y = 216f)
                val x = mix(70f, 236f, u); woman(x, 217f, 1.2f, false)
                val lx = x + 44f; val ly = 118f + sin(t * 3f) * 2f
                line(pts(x + 21f, 180f, lx, ly + 14f), mut, w = 2.4f)
                dot(lx, ly, 58f, bright, .06f); dot(lx, ly, 36f, bright, .10f)
                line(arc(lx, ly - 2f, 12f, PF * .82f, PF * 2.18f, 18), bright, w = 2.2f); line(pts(lx - 10f, ly + 5f, lx - 7f, ly + 14f, lx + 7f, ly + 14f, lx + 10f, ly + 5f), bright, w = 2f); for (j in 0 until 3) line(pts(lx - 3.5f + j * 3.5f, ly + 9f, lx - 3.5f + j * 3.5f, ly + 14f), bright, w = 1.1f, single = true, k = j)
                for (e in 0..1) { dot(lx - 4.6f + e * 9.2f, ly - 1f, 5.5f, fire, .3f); dot(lx - 4.6f + e * 9.2f, ly - 1f, 3f, fire, .8f + .2f * sin(t * 8f)) }
            }
        }
        if (drawIn) -1 else step
    }
}
