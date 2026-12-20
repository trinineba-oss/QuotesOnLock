package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** How things work motion pictures: the body, the sky and the planet (see HowScenes). */
internal object HowNature {

    private fun HandPen.germ(x: Float, y: Float, r: Float, rot: Float, col: androidx.compose.ui.graphics.Color, alpha: Float, k: Int, spikes: Int = 8) {
        line(arc(x, y, r, n = 18), col, w = 1.8f, alpha = alpha, k = k)
        for (i in 0 until spikes) {
            val a = rot + i / spikes.toFloat() * 2 * PF
            line(x + cos(a) * r, y + sin(a) * r, x + cos(a) * (r + 7f), y + sin(a) * (r + 7f), col = col, w = 1.4f, alpha = alpha, single = true, k = k + i)
            dot(x + cos(a) * (r + 8f), y + sin(a) * (r + 8f), 2f, col, alpha)
        }
    }

    private fun HandPen.antibody(x: Float, y: Float, a: Float, alpha: Float) {
        val dx = cos(a); val dy = sin(a)
        line(x, y, x - dx * 10f, y - dy * 10f, col = acc, w = 1.6f, alpha = alpha, single = true)
        line(x, y, x + cos(a + .6f) * 7f, y + sin(a + .6f) * 7f, col = acc, w = 1.6f, alpha = alpha, single = true)
        line(x, y, x + cos(a - .6f) * 7f, y + sin(a - .6f) * 7f, col = acc, w = 1.6f, alpha = alpha, single = true)
    }

    val vaccines = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 71
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the immune cell
        val cellA = when (step) { 2, 3, 4 -> .35f; else -> 1f } * intro
        line(ellipse(176f, 112f, 50f, 40f), if (step == 1) acc else ink, w = 2f, alpha = cellA)
        label("immune cell", 140f, 172f, mut, 15f, cellA)
        // the harmless piece
        if (step <= 1) {
            val px = if (step == 0) lerpF(20f, 80f, seg(u, 0f, 2f)) else 80f
            line(arc(px, 100f, 14f, PF * .2f, PF * 1.1f, 10), ink, w = 1.8f, alpha = intro)
            for (i in 0 until 3) { val a = PF * .4f + i * .3f; line(px + cos(a) * 14f, 100f + sin(a) * 14f, px + cos(a) * 21f, 100f + sin(a) * 21f, col = ink, w = 1.4f, alpha = intro, single = true) }
            if (step == 0) label("harmless piece", 10f, 70f, acc, 17f)
        }
        if (step == 1) {
            val f = seg(u, .2f, 1.4f)
            for (i in 0 until 3) { val a = PF + (i - 1) * .3f; line(126f + cos(a) * 2f, 112f + i * 10f - 10f, 126f - 10f * f, 112f + i * 10f - 10f, col = acc, w = 2f) }
            label("learns its shape", 196f, 40f, acc, 17f)
        }
        // memory cells, which stay
        if (step >= 2) {
            val a = if (step == 2) seg(u, 0f, .8f) else 1f
            for (i in 0 until 3) {
                val mx = 56f + i * 34f; val my = 214f
                line(arc(mx, my, 12f, n = 16), acc, w = 1.8f, alpha = a, k = i)
                line(mx - 4f, my - 4f, mx + 4f, my - 4f, col = acc, w = 1.4f, alpha = a, single = true)
                if (step == 4) for (k in 0 until 3) {
                    val g = ((u * 1.2f + k / 3f + i * .2f) % 1f)
                    val tx = lerpF(mx, 250f, g); val ty = lerpF(my, 110f + (k - 1) * 30f, g)
                    antibody(tx, ty, -PF / 4, 1f - g * .3f)
                }
            }
            if (step == 2) label("memory cells stay", 160f, 222f, acc, 17f)
        }
        // the real germ, multiplying until the defence arrives
        if (step >= 3) {
            val n = if (step == 3) 1 + (u * 2f).toInt() else 4
            val fade = if (step == 4) 1f - seg(u, .8f, 2f) else 1f
            for (i in 0 until n) {
                val gx = 250f + (i % 2) * 40f; val gy = 90f + (i / 2) * 44f
                germ(gx, gy, 12f, t * .4f + i, ink, fade, i * 5)
            }
            label(if (step == 3) "the real germ" else "fast, strong defence", 196f, 40f, acc, 17f)
        }
        step
    }

    val muscles = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 72
        val each = 2.2f
        val step = HowScenes.stepOf(t, 1.8f, each, 4)
        val u = HowScenes.inStep(t, 1.8f, each)
        val cycles = if (t > 1.8f) ((t - 1.8f) / (4 * each)).toInt() else 0
        val slide = cycles * 16f + (when (step) { 1 -> seg(u, 0f, 1.2f); 2, 3 -> 1f; else -> 0f }) * 16f
        // actin: a chain of beads, pulled along
        val ay = 70f
        for (i in -2 until 16) {
            val x = ((i * 22f - slide) % 352f + 352f) % 352f - 10f
            line(arc(x, ay, 9f, n = 12), if (step == 1) acc else ink, w = 1.6f, alpha = intro, k = i)
        }
        label("actin", 6f, 44f, mut, 16f, intro)
        // myosin and its heads
        line(rect(20f, 170f, 292f, 18f), ink, w = 2f, frac = intro)
        label("myosin", 6f, 212f, mut, 16f, intro)
        val (ang, reach) = when (step) {
            0 -> lerpF(-1.1f, -1.1f, u) to lerpF(.6f, 1f, seg(u, 0f, 1f))
            1 -> lerpF(-1.1f, -2.0f, seg(u, 0f, 1.2f)) to 1f
            2 -> -2.0f to lerpF(1f, .6f, seg(u, .4f, 1.4f))
            3 -> lerpF(-2.0f, -1.1f, seg(u, 0f, 1.4f)) to .6f
            else -> -1.1f to .6f
        }
        for (h in 0 until 4) {
            val bx = 70f + h * 64f; val by = 170f
            val len = 100f * reach
            val tip = Offset(bx + cos(ang) * len * .9f, by + sin(ang) * len)
            val col = if (step == 1) acc else ink
            line(listOf(Offset(bx, by), tip), col, w = 2.6f, alpha = intro, k = h)
            line(arc(tip.x, tip.y, 7f, n = 12), col, w = 2f, alpha = intro, k = h + 9)
            if (step == 2 && u > .2f) { dot(tip.x + 10f, tip.y + 8f, 4f, acc); label("ATP", tip.x + 14f, tip.y + 24f, acc, 14f) }
        }
        if (step == 1) arrow(250f, 30f, 200f, 30f, acc)
        step
    }

    val hearing = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 73
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val buzz = if (t > 1.8f) sin(t * 30f) * 2.5f else 0f
        // the ear canal and the eardrum
        line(pts(6f, 70f, 60f, 104f, 104f, 106f), ink, w = 1.8f, frac = intro)
        line(pts(6f, 180f, 60f, 146f, 104f, 144f), ink, w = 1.8f, frac = intro)
        val dCol = if (step == 0) acc else ink
        line(List(9) { i -> Offset(108f + buzz * sin(i / 8f * PF), 102f + i * 6f) }, dCol, w = 2.4f, frac = intro)
        label("eardrum", 76f, 96f, dCol, 15f, intro)
        if (t > 1.8f) for (k in 0 until 3) { val g = ((t - 1.8f) * .9f + k / 3f) % 1f; line(arc(10f + g * 60f, 125f, 20f, -.6f, .6f, 8), if (step == 0) acc else mut, w = 1.4f, alpha = 1f - g, single = true, k = k) }
        // the three tiny bones
        val bCol = if (step == 1) acc else ink
        val m = buzz * .6f
        line(ellipse(124f + m, 116f, 10f, 6f), bCol, w = 1.8f, frac = intro)
        line(ellipse(144f + m, 108f, 9f, 5f), bCol, w = 1.8f, frac = intro)
        line(pts(154f + m, 112f, 166f, 124f, 172f + m, 124f), bCol, w = 2f, frac = intro)
        label("three bones", 112f, 86f, bCol, 15f, intro)
        // the cochlea, unrolled: fluid and hair cells along its length
        val cCol = if (step == 2) acc else ink
        line(rect(176f, 108f, 142f, 36f), cCol, w = 2f, frac = intro)
        label("cochlea (unrolled)", 188f, 100f, mut, 15f, intro)
        val peak = 210f + (sin(t * .5f) * .5f + .5f) * 90f
        if (t > 1.8f && step >= 2) {
            val wave = List(36) { i -> val x = 178f + i * 4f; val env = exp(-((x - peak) / 18f).let { it * it }); Offset(x, 126f + env * 10f * sin(x * .3f - t * 12f)) }
            line(wave, acc, w = 1.6f, single = true, amp = .6f)
        }
        for (i in 0 until 14) {
            val x = 182f + i * 10f
            val lit = step >= 3 && abs(x - peak) < 14f
            line(x, 146f, x, 156f, col = if (lit) acc else mut, w = if (lit) 2.4f else 1.2f, alpha = intro, single = true, k = i)
        }
        if (step == 3) label("each place, its pitch", 178f, 178f, acc, 16f)
        // the nerve to the brain
        val nerve = pts(246f, 158f, 250f, 200f, 300f, 220f)
        line(nerve, if (step == 4) acc else mut, w = 1.6f, frac = intro)
        label("to the brain", 236f, 244f, if (step == 4) acc else mut, 16f, intro)
        if (step == 4) for (k in 0 until 3) { val p = along(nerve, ((t - 1.8f) * .8f + k / 3f) % 1f); dot(p.x, p.y, 3f, acc) }
        step
    }

    val spectacles = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 74
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the eye: cornea, lens and retina
        val ex = 210f; val ey = 125f
        line(arc(ex, ey, 70f, -PF * .78f, PF * .78f, 30), ink, w = 2f, frac = intro)
        line(arc(ex - 40f, ey, 42f, PF * .72f, PF * 1.28f, 12), ink, w = 1.8f, frac = intro)
        line(ellipse(ex - 46f, ey, 8f, 26f), if (step == 1) acc else ink, w = 1.8f, frac = intro)
        val retina = ex + 66f
        line(arc(ex, ey, 66f, -PF * .25f, PF * .25f, 10), if (step == 4) acc else mut, w = 3f, frac = intro)
        label("retina", retina - 6f, 70f, mut, 15f, intro)
        // the glasses lens, thinner in the middle
        val glasses = step >= 3
        if (glasses) {
            val a = if (step == 3) seg(u, 0f, .6f) else 1f
            line(pts(70f, 92f, 78f, 125f, 70f, 158f), acc, w = 2f, alpha = a)
            line(pts(90f, 92f, 82f, 125f, 90f, 158f), acc, w = 2f, alpha = a)
            line(pts(70f, 92f, 90f, 92f), acc, w = 2f, alpha = a); line(pts(70f, 158f, 90f, 158f), acc, w = 2f, alpha = a)
        }
        if (t <= 1.8f) return@HowScene -1
        // three rays of light: in, bent, and to a focus that lands short, or on the retina
        val focus = if (glasses && (step == 4 || step == 3 && u > .8f)) retina else ex + 20f
        val enter = if (step == 0) seg(u, 0f, 1.6f) else 1f
        for (k in -1..1) {
            val y0 = ey + k * 22f
            val yAtLens = if (glasses) y0 + k * 6f else y0
            val ray = if (glasses) pts(6f, y0, 80f, y0, ex - 46f, yAtLens, focus, ey, focus + 20f, ey - (yAtLens - ey) * 20f / (focus - ex + 46f))
            else pts(6f, y0, ex - 46f, y0, focus, ey, retina, ey - (y0 - ey) * (retina - focus) / (focus - ex + 46f))
            line(ray, acc, w = 1.4f, frac = enter, alpha = .9f, single = true, k = k + 3)
        }
        when (step) {
            1 -> label("bent to a focus", 140f, 36f, acc, 17f)
            2 -> { dot(ex + 20f, ey, 4f, acc); label("focus too soon: blur", 120f, 226f, acc, 17f) }
            3 -> label("spreads it a little", 40f, 226f, acc, 17f)
            4 -> label("sharp", retina - 40f, 226f, acc, 20f)
        }
        step
    }

    val clouds = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 75
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the sun, the ground, and a height scale
        line(arc(34f, 34f, 16f), acc, w = 2f, frac = intro)
        for (i in 0 until 8) { val a = i / 8f * 2 * PF; line(34f + cos(a) * 20f, 34f + sin(a) * 20f, 34f + cos(a) * 26f, 34f + sin(a) * 26f, col = acc, w = 1.4f, single = true, alpha = intro, k = i) }
        line(6f, 226f, 326f, 226f, col = ink, w = 1.6f, frac = intro)
        if (step == 0) hatch(6f, 228f, 320f, 16f, gap = 8f, col = acc, alpha = .7f)
        line(300f, 40f, 300f, 220f, col = mut, w = 1f, frac = intro)
        label("25 °C", 262f, 214f, mut, 15f, intro)
        label("5 °C", 268f, 72f, mut, 15f, intro)
        if (t <= 1.8f) return@HowScene -1
        // a bubble of moist air rising and cooling
        val rise = when (step) { 0 -> 0f; 1 -> seg(u, 0f, 2.4f) * .5f; 2 -> .5f + seg(u, 0f, 2.4f) * .4f; else -> .9f }
        val py = 206f - rise * 150f
        val warm = 1f - rise
        val parcelCol = if (warm > .5f) acc else ink
        if (step <= 2) {
            line(arc(150f, py, 18f + rise * 8f), parcelCol, w = 1.8f)
            for (k in 0 until 5) dot(150f + cos(k * 1.3f + t) * 10f, py + sin(k * 1.7f + t) * 8f, 1.6f, mut)
            if (step >= 1) arrow(150f, py + 40f, 150f, py + 26f, mut)
            if (step == 2) label("cooling", 176f, py, acc, 17f)
            if (step == 1) label("moist air rises", 176f, py, acc, 17f)
        }
        // condensing on specks, and the cloud
        if (step == 3) {
            line(arc(150f, 76f, 44f), ink, w = 1.6f)
            dot(150f, 76f, 3f, ink)
            val g = seg(u, .2f, 2f)
            line(arc(150f, 76f, 6f + g * 16f, n = 16), acc, w = 2f)
            label("vapour on a speck", 196f, 80f, acc, 17f)
            label("dust", 120f, 140f, mut, 15f)
        }
        if (step == 4) {
            val g = seg(u, 0f, 1.2f)
            listOf(Triple(110f, 70f, 24f), Triple(144f, 56f, 30f), Triple(184f, 62f, 26f), Triple(214f, 76f, 18f)).forEachIndexed { i, (x, y, r) ->
                line(arc(x, y, r * g, PF * .95f, PF * 2.05f, 14), ink, w = 2f, k = i * 7)
            }
            line(90f, 82f, 230f, 82f, col = ink, w = 2f, frac = g)
            label("tiny droplets: a cloud", 100f, 120f, acc, 17f, g)
        }
        step
    }

    val wind = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 76
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // land on the left, sea on the right
        line(6f, 200f, 160f, 200f, col = ink, w = 2f, frac = intro)
        line(sineLine(160f, 326f, 204f, 2f, 5f, t * .3f, 30), mut, w = 1.6f, frac = intro)
        if (step == 0) hatch(6f, 202f, 152f, 18f, gap = 8f, col = acc, alpha = .7f)
        label("land", 30f, 230f, mut, 16f, intro)
        label("sea", 240f, 230f, mut, 16f, intro)
        line(arc(80f, 34f, 14f), acc, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // the loop: up over the land, out high, down over the sea, and in low across the ground
        if (step >= 1) {
            arrow(80f, 180f, 80f, 90f, if (step == 1) acc else mut)
            label("L", 96f, 180f, if (step == 1) acc else ink, 20f)
            label("H", 250f, 180f, if (step == 2) acc else ink, 20f)
            if (step >= 2) {
                arrow(100f, 76f, 230f, 76f, mut)
                arrow(250f, 90f, 250f, 160f, mut)
                for (k in 0 until 3) { val g = (u * .7f + k / 3f) % 1f; arrow(240f - g * 140f, 180f, 220f - g * 140f, 180f, acc, 1f - g * .5f) }
            }
        }
        if (step == 3) {
            line(arc(272f, 60f, 32f), ink, w = 1.6f)
            line(arc(272f, 60f, 40f, -PF * .9f, -PF * .4f, 10), acc, w = 1.6f)
            line(pts(256f, 80f, 270f, 60f, 290f, 52f), acc, w = 2f)
            label("the spin curves it", 160f, 130f, acc, 17f)
        }
        if (step == 4) {
            line(pts(40f, 200f, 40f, 130f), ink, w = 2f)
            val flap = sin(t * 8f) * 4f
            line(pts(40f, 130f, 70f, 136f + flap, 66f, 150f + flap, 40f, 146f), acc, w = 1.8f)
            label("wind", 84f, 150f, acc, 20f)
        }
        step
    }

    val hurricane = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 77
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val cx = 150f; val cy = 125f
        // warm sea below
        for (k in 0 until 4) line(sineLine(6f, 300f, 40f + k * 56f, 2f, 7f, t * .2f + k * .3f, 40), if (step == 0) acc else mut, w = 1f, alpha = .3f * intro, single = true, k = k)
        if (step == 0) label("sea above 26.5 °C", 20f, 236f, acc, 17f)
        if (t <= 1.8f) return@HowScene -1
        // rising, condensing air: cloud bands appearing
        val bands = if (step == 1) seg(u, 0f, 2f) else if (step >= 2) 1f else 0f
        val spin = if (step >= 3) (t - 1.8f) * .8f else 0f
        val twist = if (step >= 3) 1f else if (step == 2) .3f else .15f
        for (arm in 0 until 4) {
            val a0 = arm * PF / 2 + spin
            val p = List(30) { i -> val f = i / 29f; val r = 24f + f * 92f; val a = a0 - twist * f * 3.2f; Offset(cx + cos(a) * r, cy + sin(a) * r * .9f) }
            line(p, if (step == 1 || step == 3) acc else ink, w = 2f, frac = bands, alpha = .9f, k = arm * 4)
        }
        if (step == 2) for (k in 0 until 6) { val a = k / 6f * 2 * PF; val g = (u * .8f + k / 6f) % 1f; val r = 110f - g * 70f; arrow(cx + cos(a) * r, cy + sin(a) * r, cx + cos(a) * (r - 14f), cy + sin(a) * (r - 14f), acc, 1f - g * .4f) }
        if (step == 2) label("low pressure: air rushes in", 150f, 240f, acc, 16f, align = 0)
        val eye = if (step == 4) seg(u, 0f, 1f) else 0f
        if (eye > 0f) { line(arc(cx, cy, 16f), acc, w = 2f, alpha = eye); label("calm eye", cx + 22f, cy - 18f, acc, 17f, eye) }
        if (step == 1) label("rising air: clouds and heat", 150f, 240f, acc, 16f, align = 0)
        if (step == 3) label("the spin twists it", 150f, 240f, acc, 16f, align = 0)
        step
    }

    val eclipses = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 78
        val step = HowScenes.stepOf(t, 1.8f, 2.8f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.8f)
        // the Sun and the Earth
        line(arc(30f, 110f, 40f), acc, w = 2f, frac = intro)
        val ex = 250f; val ey = 110f
        line(arc(ex, ey, 22f), ink, w = 2f, frac = intro)
        fill(arc(ex, ey, 22f, PF / 2, PF * 1.5f, 12), acc, .3f * intro)
        line(arc(ex, ey, 58f, n = 40), mut, w = 1f, frac = intro, single = true)
        if (t <= 1.8f) return@HowScene -1
        val mAng = when (step) { 0 -> PF + sin(u) * .1f; 1 -> PF; 2 -> 0f; else -> PF + (u / 2.8f - .5f) * .8f }
        val tilt = if (step == 3) -18f else 0f
        val mx = ex + cos(mAng) * 58f; val my = ey + sin(mAng) * 58f + tilt
        when (step) {
            0 -> { line(pts(30f, 110f, 300f, 110f), acc, w = 1.2f, alpha = .7f, single = true); label("all in a line", 100f, 220f, acc, 17f) }
            1 -> {
                fill(pts(mx, my - 9f, mx, my + 9f, ex - 20f, ey + 2f, ex - 20f, ey - 2f), mut, .7f)
                dot(ex - 21f, ey, 3f, ink)
                label("solar eclipse: the Moon's shadow", 40f, 220f, acc, 16f)
            }
            2 -> {
                fill(pts(ex, ey - 22f, ex, ey + 22f, 330f, ey + 14f, 330f, ey - 14f), mut, .5f)
                label("lunar eclipse: Earth's shadow", 40f, 220f, acc, 16f)
            }
            3 -> { line(ellipse(ex, ey - 4f, 60f, 22f), mut, w = 1f, single = true); label("tilted: usually misses", 60f, 220f, acc, 16f) }
        }
        val darkened = step == 2
        line(arc(mx, my, 9f), if (darkened) acc else ink, w = 1.8f)
        if (darkened) fill(arc(mx, my, 8f, n = 14), acc, .35f) else fill(arc(mx, my, 8f, PF / 2, PF * 1.5f, 10), acc, .8f)
        step
    }

    val earthquakes = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 79
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // two plates from above, the fault between, and a road across it
        line(166f, 14f, 166f, 176f, col = if (step == 2) acc else mut, w = 1.6f, frac = intro)
        label("fault", 172f, 26f, mut, 15f, intro)
        arrow(60f, 30f, 120f, 30f, mut, intro); arrow(270f, 160f, 210f, 160f, mut, intro)
        val strain = when (step) { 0 -> 0f; 1 -> seg(u, 0f, 2.4f); 2 -> 1f - seg(u, 0f, .15f); else -> 0f }
        val slipped = step >= 2 && (step > 2 || u > .1f)
        val off = if (slipped) 26f else 0f
        val road = List(33) { i -> val x = 6f + i * 10f; val side = if (x < 166f) -1f else 1f; val bend = strain * 26f * side * exp(-abs(x - 166f) / 50f); Offset(x, 95f + bend + if (slipped) -side * off * .5f else 0f) }
        line(road.filter { it.x < 166f }, if (step == 1) acc else ink, w = 3f, frac = intro)
        line(road.filter { it.x >= 166f }, if (step == 1) acc else ink, w = 3f, frac = intro, k = 5)
        if (step == 1) label("strain builds", 20f, 150f, acc, 17f)
        if (step == 2) label("snap!", 180f, 70f, acc, 22f, 1f - seg(u, 1f, 2f))
        if (step == 0) label("plates grind past", 20f, 150f, acc, 17f)
        // waves spreading out
        if (step >= 3) for (k in 0 until 3) { val g = ((t - 1.8f) * .5f + k / 3f) % 1f; line(arc(166f, 95f, 10f + g * 140f, n = 40), acc, w = 1.4f, alpha = (1f - g) * .7f, single = true, k = k) }
        // the seismograph
        line(6f, 216f, 326f, 216f, col = mut, w = 1f, frac = intro, single = true)
        if (step >= 3) {
            val reveal = if (step == 3) seg(u, 0f, 2.4f) else 1f
            val trace = List(80) { i ->
                val x = 6f + i * 4f
                val f = i / 80f
                val amp = when { f < .2f -> 0f; f < .45f -> 5f; f < .55f -> 2f; f < .9f -> 16f * (1f - (f - .55f) * 2f); else -> 2f }
                Offset(x, 216f + amp * sin(i * 1.9f))
            }
            line(trace, if (step == 4) acc else ink, w = 1.4f, frac = reveal, single = true, amp = .5f)
            if (step == 4) { label("P", 80f, 200f, acc, 18f); label("then the shaking", 150f, 196f, acc, 17f) }
        }
        step
    }

    val volcano = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 80
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the mountain and the vent
        line(pts(6f, 150f, 140f, 50f, 160f, 50f, 180f, 50f, 326f, 150f), ink, w = 2.2f, frac = intro)
        line(pts(154f, 52f, 150f, 150f, 140f, 196f), mut, w = 1.4f, frac = intro)
        line(pts(166f, 52f, 170f, 150f, 180f, 196f), mut, w = 1.4f, frac = intro)
        // the magma chamber
        line(ellipse(160f, 214f, 70f, 22f), if (step == 0) acc else ink, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val chamberGlow = if (step == 0) seg(u, 0f, 1.6f) else 1f
        fill(ellipse(160f, 214f, 66f, 19f, n = 24), acc, .35f * chamberGlow)
        if (step == 0) label("rock melts: magma", 6f, 184f, acc, 17f)
        // magma rising up the vent
        val level = when (step) { 0 -> 196f; 1 -> lerpF(196f, 110f, seg(u, 0f, 2.4f)); else -> 110f }
        fill(pts(141f, 196f, 179f, 196f, 170f - (196f - level) * .12f, level, 150f + (196f - level) * .05f, level), acc, .35f)
        if (step == 1) label("lighter: it rises", 200f, 170f, acc, 17f)
        // gas bubbles, then trapped, then out
        if (step >= 2 && step < 4) {
            val grow = if (step == 3) 1f + seg(u, 0f, 2f) else 1f
            for (k in 0 until 6) { val y = 190f - ((t * 18f + k * 14f) % 70f); line(arc(156f + sin(k * 2f) * 6f, y, 2.5f * grow, n = 10), ink, w = 1.2f, single = true, k = k) }
            label(if (step == 2) "gas bubbles form" else "thick magma traps them", 200f, 140f, acc, 17f)
        }
        if (step == 4) {
            for (k in 0 until 14) {
                val g = (u * 1.3f + k / 14f) % 1f
                val a = -PF / 2 + (k - 7) * .12f
                val r = g * 90f
                dot(160f + cos(a) * r, 50f + sin(a) * r + g * g * 30f, 2.6f, if (k % 3 == 0) acc else mut, 1f - g)
            }
            listOf(Triple(140f, 20f, 16f), Triple(170f, 12f, 20f), Triple(200f, 24f, 14f)).forEachIndexed { i, (x, y, r) -> line(arc(x, y, r * (.6f + seg(u, 0f, 1f) * .4f), n = 16), mut, w = 1.6f, alpha = .8f, k = i) }
            line(pts(150f, 54f, 130f, 80f, 120f, 110f), acc, w = 3f, frac = seg(u, 0f, 2f))
            label("eruption", 220f, 60f, acc, 20f)
        }
        step
    }

    val shootingStars = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 81
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the Earth's edge and its thin air
        line(arc(166f, 560f, 380f, -PF * .78f, -PF * .22f, 40), ink, w = 2f, frac = intro)
        line(arc(166f, 560f, 410f, -PF * .78f, -PF * .22f, 40), mut, w = 1f, frac = intro, single = true)
        label("air", 280f, 196f, mut, 15f, intro)
        label("100 km up", 16f, 214f, if (step == 4) acc else mut, 15f, intro)
        for (k in 0 until 10) dot((k * 61f) % 320f + 6f, (k * 37f) % 110f + 10f, 1.2f, mut, .7f * intro)
        if (t <= 1.8f) return@HowScene -1
        // the speck: drifting, then met by the Earth, then streaking in
        val (sx, sy) = when (step) {
            0 -> lerpF(60f, 90f, u / 2.4f) to 50f
            1 -> lerpF(90f, 110f, u / 2.4f) to lerpF(50f, 70f, u / 2.4f)
            else -> {
                val f = if (step == 2) seg(u, 0f, 2.4f) * .5f else .5f + (if (step == 3) seg(u, 0f, 2.4f) * .5f else 1f) * .5f
                lerpF(110f, 230f, f) to lerpF(70f, 168f, f)
            }
        }
        if (step <= 1) { dot(sx, sy, 2.6f, ink); label("a speck of dust", sx + 10f, sy - 10f, if (step == 0) acc else mut, 16f) }
        if (step == 1) { arrow(260f, 150f, 220f, 120f, acc); label("Earth sweeps in", 210f, 100f, acc, 16f) }
        if (step >= 2) {
            val glow = if (step >= 3) 1f else .4f
            val fade = if (step == 4) 1f - seg(u, .6f, 2f) else 1f
            line(pts(sx - 70f, sy - 56f, sx, sy), acc, w = 2.4f * glow + 1f, alpha = .8f * fade, single = true)
            dot(sx, sy, 3f + 3f * glow, bright, fade)
            dot(sx, sy, 10f * glow, acc, .3f * fade)
            if (step == 2) label("tens of km a second", 20f, 120f, acc, 17f)
            if (step == 3) label("white-hot air", 20f, 120f, acc, 17f)
            if (step == 4) label("burnt up", 20f, 120f, acc, 18f)
        }
        step
    }

    val goosebumps = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 82
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val raise = when (step) { 1 -> seg(u, .4f, 2f) * .5f; 2 -> .5f + seg(u, 0f, .8f) * .5f; 3 -> 1f; else -> 0f }
        // skin in cross-section with three hairs
        val bumps = raise
        val skin = List(41) { i -> val x = 6f + i * 8f; var y = 120f; for (h in listOf(80f, 166f, 252f)) y -= 8f * bumps * exp(-((x - h) / 14f).let { it * it }); Offset(x, y) }
        line(skin, ink, w = 2f, frac = intro)
        for ((i, h) in listOf(80f, 166f, 252f).withIndex()) {
            line(ellipse(h, 156f, 8f, 30f), mut, w = 1.4f, frac = intro, k = i)
            val a = lerpF(-PF * .22f, -PF * .48f, raise)
            line(h, 180f, h + cos(a) * 110f, 180f + sin(a) * 110f, col = ink, w = 1.8f, frac = intro, k = i + 3)
            val mCol = if (step == 1) acc else ink
            val mLen = 1f - .3f * raise
            line(h + 10f, 170f, h + 10f + 26f * mLen, 170f + 22f * mLen, col = mCol, w = 3f, frac = intro, k = i + 6)
        }
        label("tiny muscle", 200f, 226f, if (step == 1) acc else mut, 15f, intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) label(listOf("cold", "fear", "a moving song")[((u / .9f).toInt()) % 3], 20f, 40f, acc, 22f)
        if (step == 2) label("hairs up, skin bumps", 20f, 40f, acc, 18f)
        if (step == 3) {
            // a furry ancestor, puffed up
            val puff = 1f + .25f * seg(u, 0f, 1f)
            for (i in 0 until 16) { val a = i / 16f * 2 * PF; line(38f + cos(a) * 18f * puff, 72f + sin(a) * 14f * puff, 38f + cos(a) * 28f * puff, 72f + sin(a) * 22f * puff, col = acc, w = 1.4f, single = true, k = i) }
            line(arc(38f, 72f, 16f), ink, w = 1.6f)
            line(pts(24f, 62f, 26f, 44f, 34f, 58f), ink, w = 1.6f)
            line(pts(42f, 58f, 50f, 44f, 52f, 62f), ink, w = 1.6f)
            dot(32f, 70f, 1.8f, ink); dot(44f, 70f, 1.8f, ink)
            label("warmer, or bigger", 14f, 236f, acc, 18f)
        }
        step
    }

    val solarPanels = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 83
        // the sun and its light
        line(arc(36f, 36f, 18f), acc, w = 2f, frac = intro)
        for (k in 0 until 4) {
            val g = if (t > 1.8f) ((t - 1.8f) * .7f + k / 4f) % 1f else 0f
            val a = Offset(lerpF(60f, 120f, g), lerpF(50f + k * 14f, 110f + k * 14f, g))
            line(listOf(Offset(a.x - 12f, a.y - 12f), a), acc, w = 1.6f, alpha = if (t > 1.8f) 1f - g * .5f else 0f, single = true, k = k)
        }
        // the panel, tilted
        val p = pts(110f, 150f, 200f, 96f, 250f, 136f, 160f, 190f, 110f, 150f)
        line(p, ink, w = 2.2f, frac = intro)
        for (i in 1..3) { val f = i / 4f; line(lerpF(110f, 200f, f), lerpF(150f, 96f, f), lerpF(160f, 250f, f), lerpF(190f, 136f, f), col = mut, w = 1f, alpha = intro, single = true, k = i) }
        for (i in 1..2) { val f = i / 3f; line(lerpF(110f, 160f, f), lerpF(150f, 190f, f), lerpF(200f, 250f, f), lerpF(96f, 136f, f), col = mut, w = 1f, alpha = intro, single = true, k = i + 4) }
        // the wire to a lamp
        val wire = pts(250f, 136f, 300f, 136f, 300f, 196f)
        line(wire, ink, w = 1.4f, frac = intro)
        line(arc(300f, 208f, 12f), ink, w = 1.8f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        for (k in 0 until 4) { val q = along(wire, ((t - 1.8f) * .6f + k / 4f) % 1f); dot(q.x, q.y, 2.4f, acc) }
        dot(300f, 208f, 9f, acc, .8f)
        // how much of the light it turns into electricity
        val era = ((t - 1.8f) / 4f).toInt() % 2
        label(if (era == 0) "1954: 6%" else "today: about 22%", 20f, 220f, acc, 20f)
        line(rect(20f, 232f, 180f, 8f), mut, w = 1f, single = true)
        fill(rect(20f, 232f, 180f * (if (era == 0) .06f else .22f) * seg((t - 1.8f) % 4f, 0f, .8f), 8f), acc, .9f)
        0
    }
}
