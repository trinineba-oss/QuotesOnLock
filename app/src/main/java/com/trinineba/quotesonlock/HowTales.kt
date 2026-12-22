package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Hand-drawn moving pictures for myths and folktales (see HowScenes): each tells the story in a few drawings. */
internal object HowTales {
    private val fire = Color(0xFFF0803C)
    private val leaf = Color(0xFF7DB48A)

    private fun rnd(n: Float): Float = (sin(n) * 43758.547f).let { it - floor(it) }
    private fun mix(a: Float, b: Float, f: Float) = a + (b - a) * f

    /** Points given around ([x], [y]), scaled by [s] and turned to face left when [flip]. */
    private fun at(x: Float, y: Float, s: Float, flip: Boolean, vararg p: Float): List<Offset> =
        List(p.size / 2) { Offset(x + p[it * 2] * s * (if (flip) -1f else 1f), y + p[it * 2 + 1] * s) }

    private fun HandPen.moon(x: Float, y: Float, r: Float, a: Float) {
        dot(x, y, r * 1.9f, bright, .07f * a); dot(x, y, r * 1.4f, bright, .10f * a); dot(x, y, r, bright, .85f * a)
        dot(x - r * .3f, y - r * .2f, r * .22f, mut, .35f * a); dot(x + r * .35f, y + r * .3f, r * .16f, mut, .3f * a)
    }

    private fun HandPen.stars(a: Float, n: Int = 14, below: Float = 90f) {
        for (k in 0 until n) dot(rnd(k * 3.7f) * 325f + 4f, rnd(k * 8.1f) * below + 6f, .8f + rnd(k * 1.3f), bright, a * (.35f + .4f * rnd(k * 5.9f)))
    }

    /** A forest tree: trunk, buttress roots and a loose crown. */
    private fun HandPen.tree(x: Float, y: Float, h: Float, a: Float, k: Int, crown: Color = leaf) {
        line(pts(x - 9f, y, x - 4f, y - 12f, x - 4f, y - h), mut, w = 1.6f, frac = a, k = k, single = true)
        line(pts(x + 10f, y, x + 4f, y - 13f, x + 4f, y - h), mut, w = 1.6f, frac = a, k = k + 3, single = true)
        for (j in 0 until 5) {
            val ang = PF + j / 4f * PF
            val cx = x + cos(ang) * 17f; val cy = y - h - 6f + sin(ang) * 13f
            line(arc(cx, cy, 13f, ang - 1.4f, ang + 1.4f, 10), crown, w = 1.7f, frac = a, k = k + j * 7, single = true)
        }
    }

    /** A person in ink: [walk] swings the legs, [hat] is a straw hat, [gun] a hunter's. */
    private fun HandPen.man(x: Float, y: Float, s: Float, walk: Float, flip: Boolean = false, a: Float = 1f, gun: Boolean = false, look: Float = 0f) {
        val d = sin(walk) * 7f
        line(at(x, y, s, flip, 0f, -26f, d, -13f, d * 1.3f - 1f, 0f, d * 1.3f + 4f, 0f), ink, alpha = a, w = 1.9f, single = true)
        line(at(x, y, s, flip, 0f, -26f, -d, -13f, -d * 1.3f - 1f, 0f, -d * 1.3f + 4f, 0f), ink, alpha = a, w = 1.9f, single = true, k = 5)
        line(at(x, y, s, flip, -4f, -47f, 5f, -47f, 5f, -26f, -5f, -26f, -4f, -47f), ink, alpha = a, w = 1.7f, single = true, k = 9)
        val hx = x + look * s
        line(arc(hx, y - 54f * s, 5f * s, n = 12), ink, alpha = a, w = 1.7f, single = true)
        line(at(hx, y, s, flip, -10f, -57f, 10f, -57f), ink, alpha = a, w = 1.9f, single = true); line(at(hx, y, s, flip, -5f, -57f, -4f, -63f, 4f, -63f, 5f, -57f), ink, alpha = a, w = 1.7f, single = true)
        if (gun) { line(at(x, y, s, flip, -7f, -36f, 24f, -44f), mut, alpha = a, w = 2.4f, single = true); line(at(x, y, s, flip, 4f, -44f, 9f, -36f, 13f, -41f), ink, alpha = a, w = 1.7f, single = true) }
        else line(at(x, y, s, flip, 4f, -44f, 7f + d * .3f, -34f, 6f + d * .8f, -26f), ink, alpha = a, w = 1.7f, single = true)
    }

    /** A stag facing right; [run] moves its legs, [col] its colour. */
    private fun HandPen.stag(x: Float, y: Float, s: Float, run: Float, moving: Boolean, col: Color, a: Float = 1f, antlers: Boolean = true) {
        line(at(x, y, s, false, -22f, -31f, -12f, -35f, 6f, -34f, 15f, -39f, 20f, -52f, 26f, -58f, 38f, -52f, 37f, -49f, 28f, -48f, 24f, -40f, 20f, -28f, 12f, -21f, -4f, -22f, -16f, -20f, -22f, -26f, -22f, -31f), col, alpha = a, w = 2f)
        line(at(x, y, s, false, -22f, -31f, -27f, -35f, -24f, -29f), col, alpha = a, w = 1.7f, single = true)
        line(at(x, y, s, false, 23f, -56f, 16f, -60f, 21f, -52f), col, alpha = a, w = 1.5f, single = true)
        dot(x + 29f * s, y - 54f * s, 1.3f * s, col, a)
        if (antlers) for (m in 0..1) {
            val o = m * 5f
            line(at(x, y, s, false, 25f + o * .4f, -58f, 20f + o * 2f, -70f, 24f + o * 2.6f, -82f), col, alpha = a, w = 1.6f, single = true, k = m)
            line(at(x, y, s, false, 21f + o * 1.8f, -68f, 13f + o * 3f, -74f), col, alpha = a, w = 1.4f, single = true, k = m + 4)
            line(at(x, y, s, false, 22f + o * 2.2f, -75f, 30f + o * 2.4f, -79f), col, alpha = a, w = 1.4f, single = true, k = m + 8)
        }
        for (j in 0 until 4) {
            val fx = if (j < 2) -17f + j * 5f else 9f + (j - 2) * 6f
            val sw = if (moving) sin(run + (if (j < 2) 0f else PF * .8f) + j % 2 * .5f) * 13f else 0f
            line(at(x, y, s, false, fx, -22f, fx + sw * .5f - 1f, -11f, fx + sw, if (moving) -abs(sw) * .25f else 0f), col, alpha = a, w = 1.8f, single = true, k = j * 6)
        }
    }

    /** A ball of fire at ([x], [y]). */
    private fun HandPen.flame(x: Float, y: Float, r: Float, t: Float, a: Float = 1f, dx: Float = 0f) {
        dot(x, y, r * 2.6f, fire, .10f * a); dot(x, y, r * 1.8f, fire, .18f * a)
        val n = 11
        val tongue = List(n * 2 + 1) { j ->
            val ang = j / (n * 2f) * 2 * PF
            val rr = if (j % 2 == 0) r * .95f else r * (1.35f + .35f * sin(t * 9f + j * 2.1f)) * (1f + .35f * -sin(ang))
            Offset(x + cos(ang) * rr - dx * (if (j % 2 == 1) 1f else 0f) * (.5f + rnd(j * 2f)), y + sin(ang) * rr)
        }
        fill(tongue, fire, .85f * a); dot(x, y, r * .75f, acc, .9f * a); dot(x, y + r * .1f, r * .4f, bright, a)
    }

    // ---- Papa Bois ----

    val papaBois = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 401
        val step = HowScenes.stepOf(t, 1.8f, 3.4f, 4)
        val u = HowScenes.inStep(t, 1.8f, 3.4f) / 3.4f
        val drawIn = t <= 1.8f
        // the forest, always there; it slides past while the hunter is led along
        val slide = if (!drawIn && step == 2) u * 150f else 0f
        for (k in 0 until 6) {
            val x = ((18f + k * 66f - slide) % 396f + 396f) % 396f - 30f
            tree(x, 206f, 104f + 22f * rnd(k * 4.3f), intro, k * 11)
        }
        line(pts(4f, 207f, 90f, 205f, 200f, 208f, 328f, 205f), ink, w = 1.8f, frac = intro)
        for (k in 0 until 9) { val x = ((k * 39f + 10f - slide) % 340f + 340f) % 340f; line(pts(x, 207f, x - 4f, 198f), leaf, w = 1.3f, frac = intro, single = true, k = k); line(pts(x, 207f, x + 4f, 197f), leaf, w = 1.3f, frac = intro, single = true, k = k + 2) }
        if (drawIn || step <= 1) {
            // Papa Bois: hair and beard of leaves, small horns, one hoof, a cow's horn at his lips
            val x = 122f; val y = 205f; val c = acc
            val blow = !drawIn && step == 1
            line(at(x, y, 1.15f, false, -5f, -62f, -12f, -44f, -14f, -22f, -8f, -20f, 8f, -20f, 14f, -23f, 11f, -46f, 5f, -62f), c, w = 2.2f, frac = intro)
            for (r in 0 until 4) for (j in 0 until 4) { val lx = x - 10f + j * 7f + r % 2 * 3f; val ly = y - 62f + r * 11f; line(pts(lx, ly, lx + 2f, ly + 5f, lx + 5f, ly), leaf, w = 1.4f, frac = intro, single = true, k = r * 4 + j) }
            line(at(x, y, 1.15f, false, -6f, -20f, -7f, -8f, -8f, 0f, -2f, 0f), c, w = 2f, frac = intro)
            line(at(x, y, 1.15f, false, 6f, -20f, 9f, -10f, 7f, -4f), c, w = 2f, frac = intro); line(at(x, y, 1.15f, false, 4f, -4f, 3f, 0f, 7f, 0f, 7f, -3f, 8f, 0f, 12f, 0f, 10f, -4f, 4f, -4f), c, w = 1.8f, frac = intro, single = true)
            line(arc(x, y - 80f, 9f, n = 16), c, w = 2f, frac = intro)
            line(at(x, y, 1.15f, false, -7f, -66f, -5f, -55f, 0f, -48f, 5f, -55f, 7f, -66f), c, w = 1.8f, frac = intro)
            line(pts(x - 6f, y - 87f, x - 11f, y - 97f), c, w = 2f, frac = intro); line(pts(x + 6f, y - 87f, x + 11f, y - 97f), c, w = 2f, frac = intro)
            dot(x - 3f, y - 81f, 1.3f, c, intro); dot(x + 4f, y - 81f, 1.3f, c, intro)
            if (blow) {
                line(at(x, y, 1f, false, 12f, -58f, 20f, -66f, 9f, -72f), c, w = 1.9f)
                line(at(x, y, 1f, false, 8f, -73f, 20f, -74f, 32f, -84f, 36f, -78f, 22f, -68f, 8f, -71f), bright, w = 1.8f, single = true)
                for (j in 0 until 3) { val g = (t * .9f + j / 3f) % 1f; line(arc(x + 36f, y - 82f, 8f + g * 60f, -1.0f, .45f, 14), bright, w = 1.6f, alpha = 1f - g, single = true, k = j) }
            } else { line(at(x, y, 1.15f, false, 11f, -48f, 20f, -40f, 24f, -44f), c, w = 1.9f, frac = intro); line(pts(x + 28f, y, x + 27f, y - 78f), mut, w = 2.2f, frac = intro) }
            // the animals: calm, then away
            val go = if (blow) seg(u, .15f, .8f) else 0f
            stag(222f + go * 150f, 205f - abs(sin(go * 9f)) * 12f, .8f, t * 9f, go > 0f && go < 1f, ink, intro, antlers = false)
            for (j in 0 until 3) { val bx = 190f + j * 22f + go * (60f + j * 20f); val by = 84f + j * 9f - go * 70f; val f = if (go > 0f) sin(t * 14f + j) * 5f else 2f; line(pts(bx - 7f, by - f, bx, by, bx + 7f, by - f), ink, w = 1.6f, alpha = intro, single = true, k = j) }
            if (blow) man(mix(-20f, 26f, seg(u, 0f, .5f)), 206f, .95f, if (u < .5f) t * 6f else .6f, gun = true)
        } else if (step == 2) {
            stag(218f + sin(t * 2f) * 8f, 203f - abs(sin(t * 4.5f)) * 14f, 1f, t * 9f, true, acc)
            man(70f + sin(t * 1.3f) * 5f, 206f, .95f, t * 8f, gun = true)
        } else {
            for (k in 0 until 2) tree(64f + k * 196f, 232f, 142f, seg(u, 0f, .3f), 80 + k * 9)
            man(166f, 216f, .95f, .5f, flip = sin(t * 2.2f) > 0f, look = 0f)
            label("?", 178f, 146f, acc, 26f, .6f + .4f * sin(t * 3f)); label("?", 146f, 138f, acc, 19f, .6f + .4f * cos(t * 3f))
        }
        if (drawIn) -1 else step
    }

    // ---- La Diablesse ----

    /** The lady of the road: wide hat, long dress. */
    private fun HandPen.lady(x: Float, y: Float, s: Float, sway: Float, a: Float) {
        val h = sin(sway) * 2.5f
        line(at(x, y, s, false, -4f, -50f, -8f, -34f, -17f + h, -14f, -24f + h, 0f, -10f + h, 3f, 4f + h, 0f, 16f + h, 3f, 24f + h, 0f, 15f + h, -16f, 7f, -34f, 4f, -50f), acc, w = 2.1f, frac = a)
        for (j in 0 until 4) line(at(x, y, s, false, -3f + j * 2f, -46f, -7f + j * 5f, -26f, -14f + j * 10f + h, -2f), acc, w = 1.1f, alpha = .65f, frac = a, single = true, k = j * 4)
        line(at(x, y, s, false, -4f, -50f, -5f, -62f, -7f, -68f, 7f, -68f, 5f, -62f, 4f, -50f), acc, w = 1.8f, frac = a)
        line(at(x, y, s, false, 6f, -66f, 14f, -56f, 9f, -47f), ink, w = 1.7f, frac = a, single = true); line(at(x, y, s, false, -6f, -66f, -13f, -55f, -8f, -48f), ink, w = 1.7f, frac = a, single = true)
        line(at(x, y, s, false, -2f, -68f, -2f, -72f), ink, w = 1.7f, frac = a, single = true)
        line(arc(x, y - 77f * s, 5.4f * s, n = 14), ink, w = 1.7f, frac = a, single = true)
        fill(ellipse(x, y - 81f * s, 21f * s, 5f * s), acc, .30f * a); line(ellipse(x, y - 81f * s, 21f * s, 5f * s), acc, w = 1.9f, frac = a)
        line(at(x, y, s, false, -8f, -83f, -6f, -91f, 6f, -91f, 8f, -83f), acc, w = 1.9f, frac = a, single = true)
    }

    val diablesse = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 402
        val step = HowScenes.stepOf(t, 1.8f, 3.2f, 4)
        val u = HowScenes.inStep(t, 1.8f, 3.2f) / 3.2f
        val drawIn = t <= 1.8f
        stars(intro)
        if (!drawIn && step == 2) {
            // close: the hem of the dress, a fine shoe, and a hoof
            val lift = seg(u, .15f, .5f) * 34f
            line(pts(4f, 214f, 328f, 212f), ink, w = 1.8f)
            val hem = List(19) { j -> Offset(52f + j * 12.7f, 176f - lift + sin(j * 1.05f + t) * 5f + (if (j in 9..14) -lift * .35f else 0f)) }
            line(listOf(Offset(112f, 4f)) + hem + listOf(Offset(222f, 4f)), acc, w = 2.4f)
            for (j in 1 until 18 step 2) line(listOf(Offset(118f + j * 5.4f, 8f), Offset(hem[j].x * .5f + (118f + j * 5.4f) * .5f, 84f), hem[j]), acc, w = 1.2f, alpha = .6f, single = true, k = j)
            // the shoe
            line(pts(122f, 172f - lift, 120f, 196f, 112f, 212f, 146f, 212f, 160f, 207f, 144f, 198f, 136f, 190f, 137f, 172f - lift), ink, w = 2f)
            line(pts(114f, 212f, 114f, 203f), ink, w = 1.6f, single = true)
            // the hoof
            val g = seg(u, .35f, .7f)
            line(pts(192f, 166f - lift, 188f, 182f, 193f, 193f), bright, w = 2.2f, alpha = g); line(pts(214f, 162f - lift, 216f, 180f, 211f, 193f), bright, w = 2.2f, alpha = g)
            for (j in 0 until 5) line(pts(192f + j * 5f, 186f, 190f + j * 5f, 195f), bright, w = 1.3f, alpha = g, single = true, k = j)
            fill(pts(190f, 194f, 202f, 196f, 201f, 212f, 182f, 212f), acc, .55f * g); fill(pts(203f, 196f, 214f, 194f, 223f, 212f, 205f, 212f), acc, .55f * g)
            line(pts(190f, 194f, 202f, 196f, 201f, 212f, 182f, 212f, 190f, 194f), bright, w = 2f, alpha = g); line(pts(203f, 196f, 214f, 194f, 223f, 212f, 205f, 212f, 203f, 196f), bright, w = 2f, alpha = g)
            label("a cow's hoof", 236f, 190f, acc, 18f, seg(u, .5f, .8f))
            return@HowScene step
        }
        moon(276f, 44f, 19f, intro)
        line(pts(4f, 208f, 120f, 205f, 220f, 208f, 328f, 204f), ink, w = 1.8f, frac = intro)
        line(pts(4f, 232f, 130f, 228f, 328f, 231f), mut, w = 1.2f, frac = intro)
        // palms by the road
        for (k in 0 until 2) {
            val x = 36f + k * 262f
            line(pts(x, 206f, x + 5f, 160f, x + 1f, 118f), mut, w = 2f, frac = intro, k = k)
            for (j in 0 until 6) { val a = PF * (.02f + j * .19f); val r = 30f; line(pts(x + 1f, 118f, x + 1f - cos(a) * r * .6f, 118f - sin(a) * r * .55f - 6f, x + 1f - cos(a) * r, 126f - sin(a) * r * .45f), leaf, w = 1.7f, frac = intro, single = true, k = j + k * 9) }
        }
        when {
            drawIn || step == 0 -> lady(if (drawIn) 120f else mix(120f, 176f, u), 206f, 1.15f, t * 3.4f, intro)
            step == 1 -> { lady(mix(176f, 226f, u), 206f, 1.15f, t * 3.4f, 1f); man(mix(-14f, 142f, seg(u, 0f, .95f)), 206f, 1.05f, t * 7f) }
            else -> {
                for (k in 0 until 5) tree(44f + k * 62f, 222f, 100f + 18f * rnd(k * 2.2f), seg(u, 0f, .35f), 60 + k * 9)
                man(150f, 214f, 1.05f, .5f, flip = sin(t * 2f) > 0f)
                // only her hat, and a laugh somewhere among the trees
                for (j in 0 until 3) label("ha", 118f + j * 32f, 74f - j * 12f + sin(t * 3f + j) * 3f, acc, 15f + j * 2f, seg(u, .3f + j * .12f, .5f + j * .12f), rot = -10f)
            }
        }
        if (drawIn) -1 else step
    }

    // ---- The Soucouyant ----

    private fun HandPen.hut(x: Float, y: Float, s: Float, a: Float, k: Int, lit: Boolean) {
        line(at(x, y, s, false, -24f, -10f, -24f, -40f, 24f, -40f, 24f, -10f, -24f, -10f), ink, w = 1.7f, frac = a, k = k)
        line(at(x, y, s, false, -31f, -38f, 0f, -62f, 31f, -38f, -31f, -38f), ink, w = 1.8f, frac = a, k = k + 3)
        for (j in 0 until 3) line(at(x, y, s, false, -20f + j * 20f, -10f, -20f + j * 20f, 0f), mut, w = 1.7f, frac = a, single = true, k = k + j)
        if (lit) fill(at(x, y, s, false, 6f, -33f, 17f, -33f, 17f, -23f, 6f, -23f), acc, .55f * a)
        line(at(x, y, s, false, 6f, -33f, 17f, -33f, 17f, -23f, 6f, -23f, 6f, -33f), ink, w = 1.2f, frac = a, single = true)
        line(at(x, y, s, false, -15f, -10f, -15f, -32f, -4f, -32f, -4f, -10f), ink, w = 1.4f, frac = a, single = true)
    }

    val soucouyant = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 403
        val step = HowScenes.stepOf(t, 1.8f, 3.4f, 4)
        val u = HowScenes.inStep(t, 1.8f, 3.4f) / 3.4f
        val drawIn = t <= 1.8f
        if (drawIn || step == 0) {
            line(pts(4f, 208f, 160f, 205f, 328f, 208f), ink, w = 1.8f, frac = intro)
            dot(60f, 50f, 15f, acc, .9f * intro); for (j in 0 until 10) { val a = j / 10f * 2 * PF + t * .1f; line(pts(60f + cos(a) * 21f, 50f + sin(a) * 21f, 60f + cos(a) * 28f, 50f + sin(a) * 28f), acc, w = 1.5f, frac = intro, single = true, k = j) }
            hut(226f, 206f, 1.7f, intro, 3, false)
            // an old woman, bent over a stick, sweeping her yard
            val b = sin(t * 2.4f) * 3f
            val x = 118f; val y = 206f
            line(pts(x - 4f, y - 42f, x - 13f, y - 24f, x - 15f, y, x + 9f, y, x + 8f, y - 22f, x + 9f, y - 42f, x - 4f, y - 42f), ink, w = 2f, frac = intro)
            line(arc(x + 11f, y - 51f, 7f, n = 14), ink, w = 1.8f, frac = intro); line(arc(x + 9f, y - 54f, 8f, PF * .9f, PF * 1.95f, 10), acc, w = 2.4f, frac = intro, single = true)
            line(pts(x + 7f, y - 38f, x + 18f, y - 29f, x + 25f, y - 34f), ink, w = 1.8f, frac = intro)
            line(pts(x + 27f - b * .4f, y - 46f, x + 30f + b, y - 6f), mut, w = 2f, frac = intro)
            for (j in 0 until 4) line(pts(x + 30f + b, y - 8f, x + 25f + b * 1.6f + j * 4f, y), mut, w = 1.3f, frac = intro, single = true, k = j)
            return@HowScene if (drawIn) -1 else step
        }
        if (step < 3) { stars(1f); moon(44f, 40f, 14f, 1f) }
        when (step) {
            1 -> {
                line(pts(4f, 212f, 328f, 212f), ink, w = 1.8f)
                // the mortar, and the empty skin folded into it
                line(pts(96f, 150f, 104f, 184f, 116f, 192f, 106f, 211f, 166f, 211f, 156f, 192f, 168f, 184f, 176f, 150f), ink, w = 2.2f); line(ellipse(136f, 150f, 40f, 9f), ink, w = 2f)
                val sk = seg(u, 0f, .35f)
                val dy = mix(-54f, 0f, sk)
                line(pts(120f, 150f + dy, 114f, 132f + dy, 122f, 118f + dy, 131f, 112f + dy, 142f, 113f + dy, 150f, 122f + dy, 160f, 136f + dy, 156f, 150f + dy), mut, w = 2f)
                line(pts(114f, 133f + dy, 98f, 146f + dy, 93f, 168f + dy, 97f, 172f + dy, 103f, 152f + dy), mut, w = 1.8f)
                line(arc(136f, 124f + dy, 3f, .2f, PF - .2f, 6), mut, w = 1.2f, single = true); line(pts(128f, 119f + dy, 132f, 119f + dy), mut, w = 1.2f, single = true); line(pts(140f, 119f + dy, 144f, 119f + dy), mut, w = 1.2f, single = true)
                val g = seg(u, .3f, 1f)
                flame(mix(150f, 262f, g), mix(110f, 48f, g) + sin(t * 5f) * 3f, mix(5f, 14f, seg(u, .3f, .6f)), t, seg(u, .28f, .4f))
            }
            2 -> {
                line(pts(4f, 214f, 160f, 211f, 328f, 214f), ink, w = 1.8f)
                hut(56f, 212f, 1.15f, 1f, 5, true); hut(166f, 212f, 1.3f, 1f, 15, true); hut(280f, 212f, 1.1f, 1f, 25, true)
                val path = List(24) { val f = it / 23f; Offset(-20f + f * 372f, 96f - sin(f * PF) * 34f + sin(f * 9f) * 9f) }
                for (j in 1..12) { val f = u * 1.05f - j * .022f; if (f > 0f) { val p = along(path, f); dot(p.x, p.y + rnd(j * 3f + floor(t * 8f)) * 6f - 3f, 6f - j * .4f, fire, .5f * (1f - j / 13f)) } }
                val p = along(path, u * 1.05f); flame(p.x, p.y, 14f, t, 1f, dx = 9f)
            }
            else -> {
                // the doorstep: rice, and dawn coming up behind
                val dawn = seg(u, .35f, 1f)
                fill(pts(0f, 0f, 332f, 0f, 332f, 178f, 0f, 178f), acc, .22f * dawn)
                line(pts(4f, 178f, 328f, 178f), ink, w = 1.6f); line(pts(30f, 178f, 30f, 14f, 126f, 14f, 126f, 178f), ink, w = 2.2f)
                for (j in 1 until 4) line(pts(30f + j * 24f, 16f, 30f + j * 24f, 176f), mut, w = 1.1f, single = true, k = j); dot(116f, 100f, 3f, acc)
                line(arc(272f, 178f, 30f * dawn, PF, 2 * PF, 14), acc, w = 2f, alpha = dawn)
                val n = 46; val done = (u * 21f).toInt()
                for (k in 0 until n) { val gx = 46f + rnd(k * 2.9f) * 236f; val gy = 188f + rnd(k * 6.7f) * 42f; line(pts(gx - 2.5f, gy, gx + 2.5f, gy - 1.5f), if (k < done) acc else bright, w = 2.4f, amp = .5f, single = true, k = k) }
                val k = done.coerceAtMost(n - 1); val x = 46f + rnd(k * 2.9f) * 236f
                val fx = x; val y = 156f + sin(t * 6f) * 3f
                flame(fx, y, mix(13f, 9f, dawn), t, 1f - .3f * dawn)
                label("${done + 1}…", fx + 20f, y - 10f, ink, 19f)
            }
        }
        step
    }

    // ---- How Anansi Got the Stories ----

    /** Anansi, hanging or standing: a round body, a clever face and eight legs. */
    private fun HandPen.anansi(x: Float, y: Float, s: Float, t: Float, a: Float = 1f) {
        for (side in 0..1) for (j in 0 until 4) {
            val m = if (side == 0) -1f else 1f
            val w = sin(t * 4f + j * 1.4f + side) * 1.8f
            line(at(x, y, s, false, m * 5f, -2f + j * 2.4f, m * (17f + j), -14f + j * 8f + w, m * (24f - j * 1.5f), 2f + j * 7f + w), ink, w = 1.8f, alpha = a, single = true, k = side * 10 + j)
        }
        dot(x, y + 7f * s, 10f * s, acc, .85f * a); line(arc(x, y + 7f * s, 10.5f * s, n = 16), ink, w = 1.6f, alpha = a, single = true)
        line(pts(x - 5f * s, y + 5f * s, x, y + 9f * s, x + 5f * s, y + 5f * s), ink, w = 1.2f, alpha = a, single = true); line(pts(x - 5f * s, y + 10f * s, x, y + 14f * s, x + 5f * s, y + 10f * s), ink, w = 1.2f, alpha = a, single = true)
        dot(x, y - 6f * s, 6.5f * s, acc, a); line(arc(x, y - 6f * s, 7f * s, n = 14), ink, w = 1.6f, alpha = a, single = true)
        dot(x - 2.6f * s, y - 7.5f * s, 1.7f * s, bright, a); dot(x + 2.6f * s, y - 7.5f * s, 1.7f * s, bright, a)
        dot(x - 2.3f * s, y - 7.8f * s, .8f * s, Color.Black, a); dot(x + 2.9f * s, y - 7.8f * s, .8f * s, Color.Black, a)
        line(arc(x, y - 5.5f * s, 3.2f * s, .3f, PF - .3f, 6), Color.Black, w = 1.1f, amp = .4f, alpha = a, single = true)
    }

    private fun HandPen.cloud(a: Float, y: Float = 48f) {
        val c = listOf(118f to 14f, 142f to 20f, 170f to 23f, 198f to 19f, 220f to 13f)
        c.forEachIndexed { k, (x, r) -> line(arc(x, y - 6f, r, PF * 1.02f, PF * 1.98f, 12), ink, w = 1.9f, frac = a, single = true, k = k * 5) }
        line(pts(104f, y - 5f, 110f, y + 3f, 170f, y + 5f, 228f, y + 3f, 233f, y - 6f), ink, w = 1.9f, frac = a)
    }

    private fun HandPen.box(x: Float, y: Float, a: Float, open: Float) {
        line(pts(x - 17f, y - 18f, x + 17f, y - 18f, x + 17f, y, x - 17f, y, x - 17f, y - 18f), acc, w = 2f, frac = a)
        val o = open * 15f
        line(pts(x - 17f, y - 18f, x - 15f + o * .2f, y - 25f - o, x + 19f, y - 25f - o * .4f, x + 17f, y - 18f), acc, w = 2f, frac = a)
        dot(x, y - 12f, 2f, acc, a); if (open > 0f) dot(x, y - 20f, 20f, bright, .16f * open)
    }

    val anansiStories = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 404
        val step = HowScenes.stepOf(t, 1.8f, 3.2f, 5)
        val u = HowScenes.inStep(t, 1.8f, 3.2f) / 3.2f
        val drawIn = t <= 1.8f
        when {
            drawIn || step == 0 -> {
                cloud(intro); box(170f, 44f, intro, 0f)
                val ay = if (drawIn) 180f else mix(180f, 116f, seg(u, .1f, .8f)) + sin(t * 2f) * 2f
                line(pts(170f, 54f, 170f, ay - 12f), mut, w = 1.2f, frac = intro)
                anansi(170f, ay, 1.35f, t, intro)
            }
            step == 1 -> {
                // the bees fly into the gourd to show how many they are
                line(pts(150f, 116f, 146f, 134f, 122f, 154f, 116f, 184f, 134f, 210f, 168f, 214f, 200f, 208f, 214f, 182f, 206f, 154f, 184f, 134f, 180f, 116f), ink, w = 2.2f); line(ellipse(165f, 116f, 15f, 4f), ink, w = 1.9f)
                for (k in 0 until 16) {
                    val f = (seg(u, k * .035f, .4f + k * .035f))
                    val a0 = k * .9f + t * 3f
                    val r = (1f - f) * (58f + 26f * rnd(k * 3f))
                    val bx = 165f + cos(a0) * r; val by = mix(58f, 114f, f) + sin(a0) * r * .4f + (if (f >= 1f) 10f + rnd(k * 1.7f) * 76f else 0f)
                    val inn = f >= 1f
                    dot(if (inn) 140f + rnd(k * 9f) * 50f else bx, by, 3f, acc, if (inn) .5f else 1f)
                    if (!inn) line(pts(bx - 4f, by - 4f - sin(t * 30f + k) * 2f, bx, by, bx + 4f, by - 4f + sin(t * 30f + k) * 2f), ink, w = 1f, amp = .5f, single = true, k = k)
                }
                anansi(262f, 176f, 1.3f, t); label("so many of you?", 262f, 142f, acc, 15f, seg(u, .05f, .2f), align = 0)
            }
            step == 2 -> {
                // the python stretches along a stick to be measured, and is tied to it
                val f = seg(u, 0f, .45f); val tie = seg(u, .5f, .95f)
                line(pts(38f, 176f, 300f, 172f), mut, w = 3f)
                val snake = List(34) { j -> val q = j / 33f; Offset(mix(90f + q * 130f, 46f + q * 234f, f), mix(150f + sin(q * 12f + t * 2f) * 24f, 163f + sin(q * 14f) * 1.5f, f)) }
                line(snake, acc, w = 7f, amp = 1f, single = true); line(snake, bright, w = 1.4f, alpha = .7f, single = true)
                val h = snake.last(); line(ellipse(h.x + 7f, h.y - 1f, 10f, 6f, n = 12), acc, w = 2.4f); dot(h.x + 10f, h.y - 3f, 1.4f, ink)
                line(pts(h.x + 17f, h.y, h.x + 24f, h.y - 2f + sin(t * 9f) * 2f), fire, w = 1.3f, single = true)
                for (j in 0 until (tie * 7.01f).toInt()) { val x = 64f + j * 32f; line(pts(x, 153f, x + 8f, 182f), ink, w = 2f, k = j); line(pts(x + 8f, 153f, x, 182f), ink, w = 2f, k = j + 3) }
                val ax = if (tie > 0f) 66f + tie * 200f else 170f
                anansi(ax, 104f, 1.3f, t); line(pts(ax, 122f, ax, 154f), mut, w = 1f, single = true)
            }
            step == 3 -> {
                // the leopard, wrapped in thread
                line(pts(4f, 214f, 328f, 212f), ink, w = 1.8f)
                val x = 140f; val y = 212f
                line(at(x, y, 1.5f, false, -34f, -34f, -20f, -40f, 8f, -40f, 22f, -46f, 26f, -52f, 30f, -47f, 36f, -47f, 40f, -52f, 43f, -45f, 45f, -38f, 40f, -31f, 30f, -30f, 24f, -22f, 18f, -20f, -26f, -20f, -34f, -26f, -34f, -34f), ink, w = 2.2f)
                for (j in 0 until 4) { val fx = listOf(-30f, -22f, 12f, 20f)[j]; line(at(x, y, 1.5f, false, fx, -21f, fx - 1f, -8f, fx, 0f, fx + 6f, 0f), ink, w = 2.1f, single = true, k = j) }
                line(at(x, y, 1.5f, false, -34f, -32f, -46f, -28f + sin(t * 2f) * 2f, -50f, -40f, -44f, -46f + sin(t * 2f) * 3f), ink, w = 2f, single = true)
                for (k in 0 until 15) line(arc(x - 44f + (k % 5) * 18f + (k / 5) * 5f, y - 54f + (k / 5) * 9f, 2.6f, k.toFloat(), k + 4.6f, 7), acc, w = 1.6f, amp = .6f, single = true, k = k)
                dot(x + 49f, y - 61f, 1.6f, ink); dot(x + 59f, y - 61f, 1.6f, ink); line(pts(x + 63f, y - 54f, x + 57f, y - 50f), ink, w = 1.4f, single = true)
                val g = seg(u, .1f, .9f)
                for (j in 0 until (g * 10f).toInt()) line(pts(x - 48f + j * 9.5f, y - 66f, x - 56f + j * 10.5f, y - 24f), bright, w = 1.3f, single = true, k = j)
                val ax = mix(x - 50f, x + 110f, g); anansi(ax.coerceAtMost(270f), 104f + 34f * seg(g, .7f, 1f), 1.3f, t); if (g < .9f) line(pts(ax, 122f, x - 48f + g * 95f, y - 66f), bright, w = 1.1f, single = true)
            }
            else -> {
                cloud(1f); val o = seg(u, 0f, .25f); box(170f, 44f, 1f, o)
                line(pts(170f, 54f, 170f, 138f), mut, w = 1.2f); anansi(170f, 150f, 1.45f, t)
                // stories drifting down into the world as small open books
                for (k in 0 until 11) {
                    val f = ((u * 1.1f - .12f - k * .045f) / .75f).coerceIn(0f, 1f); if (f <= 0f) continue
                    val side = if (k % 2 == 0) -1f else 1f
                    val x = 170f + side * (18f + f * (40f + k * 11f)) + sin(t * 2f + k) * 4f; val y = 30f + f * (120f + rnd(k * 3.3f) * 62f)
                    val w = 8f; val fl = sin(t * 4f + k) * 2f
                    line(pts(x, y, x - w, y - 4f - fl, x - w, y + 4f - fl, x, y + 8f, x + w, y + 4f - fl, x + w, y - 4f - fl, x, y, x, y + 8f), if (k % 3 == 0) bright else acc, w = 1.6f, amp = 1f, alpha = seg(f, 0f, .15f), single = true, k = k)
                }
                line(pts(4f, 232f, 160f, 228f, 328f, 232f), ink, w = 1.8f)
            }
        }
        if (drawIn) -1 else step
    }
}
