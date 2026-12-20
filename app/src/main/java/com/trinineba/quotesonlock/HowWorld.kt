package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** How things work motion pictures: sky and weather, the body, power and the planet (see HowScenes). */
internal object HowWorld {

    /** The lit part of a moon of radius [r] at ([cx], [cy]), [e] radians past new (0 new, PI full), lit from the right while waxing. */
    private fun HandPen.moonFace(cx: Float, cy: Float, r: Float, e: Float, alpha: Float) {
        val waxing = e <= PF
        val ee = if (waxing) e else 2 * PF - e
        val sgn = if (waxing) 1f else -1f
        val limb = List(21) { i -> val th = -PF / 2 + i / 20f * PF; Offset(cx + sgn * r * cos(th), cy + r * sin(th)) }
        val term = List(21) { i -> val th = PF / 2 - i / 20f * PF; Offset(cx + sgn * r * cos(ee) * cos(th), cy + r * sin(th)) }
        fill(limb + term, acc, alpha)
    }

    val moonPhases = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 41
        val each = 2.6f
        val tt = max(0f, t - 1.8f)
        val e = (tt / (4 * each)) * 2 * PF % (2 * PF)
        val step = if (t < 1.8f) -1 else ((e / (PF / 2)).roundToInt() % 4)
        // the Sun's light from the left
        for (k in 0 until 4) arrow(8f, 60f + k * 44f, 40f, 60f + k * 44f, if (t > 1.8f) acc else mut, intro * .8f)
        label("sunlight", 6f, 40f, mut, 16f, intro)
        // Earth and the Moon's orbit round it
        val ex = 150f; val ey = 126f
        line(arc(ex, ey, 74f, n = 40), mut, w = 1f, frac = intro, single = true)
        line(arc(ex, ey, 14f), ink, w = 2f, frac = intro)
        fill(arc(ex, ey, 14f, PF / 2, PF * 1.5f, 12), acc, .35f * intro)
        // the Moon: always half lit, the half facing the Sun
        val ma = PF - e
        val mx = ex + cos(ma) * 74f; val my = ey - sin(ma) * 74f
        fill(arc(mx, my, 11f, PF / 2, PF * 1.5f, 12), acc, .9f * intro)
        line(arc(mx, my, 11f), ink, w = 1.6f, frac = intro)
        // what we see from Earth
        line(arc(276f, 70f, 34f), ink, w = 1.8f, frac = intro)
        if (t > 1.8f) moonFace(276f, 70f, 33f, e, .85f)
        label("seen from Earth", 236f, 128f, mut, 16f, intro)
        if (t > 1.8f) label(listOf("new", "first quarter", "full", "last quarter")[step], 276f, 156f, acc, 19f, align = 0)
        step
    }

    val thunder = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 42
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the storm cloud
        val bumps = listOf(Triple(70f, 52f, 26f), Triple(112f, 36f, 32f), Triple(160f, 30f, 34f), Triple(208f, 38f, 30f), Triple(250f, 54f, 24f))
        bumps.forEachIndexed { i, (x, y, r) -> line(arc(x, y + 14f, r, PF * .95f, PF * 2.05f, 14), frac = intro, k = i * 7) }
        line(44f, 70f, 276f, 70f, frac = intro)
        line(6f, 226f, 326f, 226f, col = mut, w = 1.2f, frac = intro)
        // a tree for scale
        line(286f, 226f, 286f, 196f, frac = intro, w = 1.8f)
        line(arc(286f, 184f, 14f), frac = intro, w = 1.6f)
        if (t <= 1.8f) return@HowScene -1
        // ice and hail tumbling and colliding
        for (k in 0 until 10) {
            val x = 70f + k * 19f + sin(t * 2f + k) * 6f
            val y = 46f + sin(t * (1.4f + k * .1f) + k * 1.7f) * 12f
            dot(x, y, if (k % 3 == 0) 3f else 2f, if (step == 0) acc else mut, .9f)
        }
        // charges sorted: plus above, minus below
        if (step >= 1) {
            val a = if (step == 1) seg(u, 0f, .8f) else 1f
            for (k in 0 until 5) { label("+", 96f + k * 30f, 30f, acc, 18f, a); label("−", 96f + k * 30f, 66f, acc, 20f, a) }
            if (step >= 3) for (k in 0 until 4) label("+", 60f + k * 60f, 222f, acc, 16f, .7f)
        }
        // the strike
        val bolt = pts(150f, 70f, 140f, 104f, 156f, 112f, 132f, 152f, 150f, 158f, 128f, 226f)
        if (step == 2) {
            if (u < .3f) wash(acc, .2f * (1f - u / .3f))
            line(bolt, acc, w = 3.4f, frac = seg(u, 0f, .12f), amp = 2f)
            line(bolt, bright, w = 1.4f, frac = seg(u, 0f, .12f), single = true, amp = 2f)
        }
        if (step == 3) {
            dot(140f, 150f, 30f + sin(t * 20f) * 2f, acc, .18f)
            line(bolt, acc, w = 4f, alpha = 1f - seg(u, 1.6f, 2.3f))
            line(bolt, bright, w = 1.6f, single = true, alpha = 1f - seg(u, 1.6f, 2.3f))
            label("30,000 °C", 170f, 140f, acc, 20f)
        }
        if (step == 4) {
            for (k in 0 until 4) {
                val g = (u * .8f + k / 4f) % 1f
                line(arc(140f, 150f, 12f + g * 120f, n = 36), acc, w = 1.6f, alpha = (1f - g) * .8f, single = true, k = k)
            }
            label("boom", 176f, 120f, acc, 24f)
        }
        step
    }

    val heart = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 43
        val each = 2.6f
        val step = HowScenes.stepOf(t, 1.8f, each, 4)
        val beat = 1f + .05f * max(0f, sin(t * 2 * PF * 1.1f)).let { it * it * it }
        // the lungs
        line(ellipse(92f, 44f, 40f, 28f), if (step == 2) acc else ink, frac = intro)
        line(ellipse(240f, 44f, 40f, 28f), if (step == 2) acc else ink, frac = intro)
        label("lungs", 150f, 22f, if (step == 2) acc else mut, 17f, intro)
        // the heart: right side (on the left as you look) and left side, beating
        val hx = 166f; val hy = 124f
        fun hp(x: Float, y: Float) = Offset(hx + (x - hx) * beat, hy + (y - hy) * beat)
        val heartPts = listOf(hp(166f, 100f), hp(144f, 88f), hp(120f, 96f), hp(114f, 120f), hp(130f, 146f), hp(166f, 172f), hp(202f, 146f), hp(218f, 120f), hp(212f, 96f), hp(188f, 88f), hp(166f, 100f))
        line(heartPts, if (step == 1 || step == 3) acc else ink, w = 2.4f, frac = intro)
        line(listOf(hp(166f, 102f), hp(166f, 166f)), ink, w = 1.2f, frac = intro)
        label("right", 112f, 186f, if (step == 1) acc else mut, 16f, intro)
        label("left", 196f, 186f, if (step == 3) acc else mut, 16f, intro)
        // the body below
        line(rect(110f, 206f, 112f, 32f), if (step == 0) acc else ink, frac = intro)
        label("body", 166f, 228f, if (step == 0) acc else mut, 17f, intro, align = 0)
        // the loop: body to right heart to lungs to left heart and round the body again
        val toRight = pts(116f, 206f, 60f, 206f, 60f, 130f, 140f, 130f)
        val toLungs = pts(140f, 120f, 92f, 72f)
        val across = pts(92f, 44f, 240f, 44f)
        val toLeft = pts(240f, 72f, 192f, 120f)
        val toBody = pts(192f, 130f, 272f, 130f, 272f, 206f, 216f, 206f)
        val loop = toRight + toLungs + across + toLeft + toBody
        listOf(toRight, toLungs, toLeft, toBody).forEach { line(it, mut, w = 1.2f, frac = intro, single = true) }
        if (t <= 1.8f) return@HowScene -1
        for (k in 0 until 14) {
            val f = (t * .05f + k / 14f) % 1f
            val p = along(loop, f)
            val rich = p.y < 60f && p.x > 150f || f > .55f
            dot(p.x, p.y, 3f, if (rich) acc else mut, .95f)
        }
        step
    }

    val hydro = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 44
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        // the reservoir behind the dam
        val surf = sineLine(6f, 104f, 60f, 1.5f, 3f, t * .3f, 20)
        fill(surf + pts(104f, 200f, 6f, 200f), acc, .14f * intro)
        line(surf, if (step == 0) acc else mut, w = 1.4f, frac = intro, single = true)
        line(pts(104f, 40f, 126f, 40f, 146f, 210f, 96f, 210f, 104f, 40f), if (step == 0) acc else ink, w = 2.2f, frac = intro)
        label("dam", 104f, 30f, if (step == 0) acc else mut, 16f, intro)
        // the pipe down to the turbine
        val pipe = pts(112f, 170f, 150f, 170f, 214f, 206f)
        line(pts(112f, 162f, 152f, 162f, 214f, 196f), ink, w = 1.6f, frac = intro)
        line(pts(112f, 178f, 148f, 178f, 210f, 214f), ink, w = 1.6f, frac = intro)
        line(6f, 226f, 326f, 226f, col = mut, w = 1.2f, frac = intro)
        // the turbine and the generator above it
        val spin = if (t > 1.8f) (t - 1.8f) * 6f else 0f
        val tx = 226f; val ty = 206f
        line(arc(tx, ty, 16f), if (step == 2) acc else ink, w = 1.8f, frac = intro)
        for (b in 0 until 5) { val a = spin + b * 2 * PF / 5; line(tx, ty, tx + cos(a) * 14f, ty + sin(a) * 14f, col = if (step == 2) acc else ink, w = 1.6f, single = true) }
        line(tx, ty - 16f, tx, 152f, col = ink, w = 2f, frac = intro)
        line(rect(204f, 112f, 44f, 40f), if (step == 3) acc else ink, w = 2f, frac = intro)
        label("generator", 196f, 104f, if (step == 3) acc else mut, 16f, intro)
        // the line out to a house
        val wire = pts(248f, 120f, 292f, 120f, 292f, 160f)
        line(wire, ink, w = 1.4f, frac = intro)
        line(pts(276f, 186f, 292f, 166f, 308f, 186f), ink, w = 1.8f, frac = intro)
        line(rect(280f, 186f, 24f, 40f), ink, w = 1.8f, frac = intro)
        dot(292f, 200f, 5f, acc, if (step == 4) .9f else .2f * intro)
        if (t <= 1.8f) return@HowScene -1
        if (step >= 1) for (k in 0 until 6) { val p = along(pipe, (t * .6f + k / 6f) % 1f); dot(p.x, p.y, 2.8f, acc, if (step == 1) 1f else .5f) }
        if (step >= 3) for (k in 0 until 4) { val p = along(wire, (t * .8f + k / 4f) % 1f); dot(p.x, p.y, 2.4f, acc, if (step >= 3) 1f else .4f) }
        if (step == 4) label("no fuel burned", 150f, 60f, acc, 18f)
        // the river carrying the water on
        for (k in 0 until 3) { val g = (t * .5f + k / 3f) % 1f; line(sineLine(236f + g * 30f, 256f + g * 30f, 232f, 1.5f, 1.5f, t, 8), mut, w = 1.2f, alpha = 1f - g, single = true, k = k) }
        step
    }

    val windTurbine = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 45
        // the wind speed steps 1, 2, 3, and the power goes 1, 8, 27
        val phase = if (t < 1.8f) 0 else (((t - 1.8f) / 3f).toInt() % 3)
        val speed = phase + 1
        val u = if (t < 1.8f) 0f else (t - 1.8f) % 3f
        // the tower and the turning rotor
        val hx = 92f; val hy = 70f
        line(hx - 4f, hy + 8f, hx - 10f, 226f, frac = intro, w = 2f)
        line(hx + 4f, hy + 8f, hx + 10f, 226f, frac = intro, w = 2f)
        line(6f, 226f, 180f, 226f, col = mut, w = 1.2f, frac = intro)
        val rot = if (t > 1.8f) (t - 1.8f) * 1.4f * speed else 0f
        for (b in 0 until 3) {
            val a = rot + b * 2 * PF / 3
            val tip = Offset(hx + cos(a) * 62f, hy + sin(a) * 62f)
            val side = Offset(hx + cos(a + .12f) * 22f, hy + sin(a + .12f) * 22f)
            line(listOf(Offset(hx, hy), side, tip, Offset(hx, hy)), acc, w = 1.8f, frac = intro, k = b * 4)
        }
        line(arc(hx, hy, 6f), ink, w = 2f, frac = intro)
        // the wind
        for (k in 0 until 3 + speed) {
            val g = ((t * .4f * speed) + k / (3f + speed)) % 1f
            line(sineLine(-20f + g * 120f, 10f + g * 120f, 40f + k * 22f, 2f, 1f, t, 10), mut, w = 1.2f, alpha = (1f - g) * intro, single = true, k = k)
        }
        if (t <= 1.8f) return@HowScene -1
        // wind speed and power, side by side
        label("wind", 196f, 40f, mut, 17f)
        label("power", 262f, 40f, mut, 17f)
        for (i in 0 until 3) {
            val on = i == phase
            label("×${i + 1}", 196f, 76f + i * 56f, if (on) acc else mut, 20f, if (i <= phase) 1f else .35f)
            val p = listOf(1f, 8f, 27f)[i]
            val w = 4f + p / 27f * 36f * (if (on) seg(u, 0f, .8f) else 1f)
            if (i <= phase) line(rect(262f, 62f + i * 56f, w, 16f), if (on) acc else ink, w = 1.6f, k = i)
            label("×${p.toInt()}", 262f + w + 6f, 76f + i * 56f, if (on) acc else mut, 18f, if (i <= phase) 1f else 0f)
        }
        0
    }
}
