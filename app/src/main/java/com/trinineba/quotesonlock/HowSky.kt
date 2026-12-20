package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** How things work motion pictures: Sky and weather, Power and the planet (see HowScenes). */
internal object HowSky {

    private fun HandPen.sun(x: Float, y: Float, r: Float, t: Float, col: androidx.compose.ui.graphics.Color, frac: Float = 1f) {
        line(arc(x, y, r), col, w = 2f, frac = frac)
        for (k in 0 until 8) { val a = k / 8f * 2 * PF + t * .2f; line(pts(x + cos(a) * (r + 5f), y + sin(a) * (r + 5f), x + cos(a) * (r + 12f), y + sin(a) * (r + 12f)), col, w = 1.6f, frac = frac, single = true, k = k) }
    }

    val rainbow = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 131
        // one big raindrop; a ray goes in, reflects off the back, and comes out split
        val c = Offset(150f, 128f); val r = 84f
        line(arc(c.x, c.y, r), ink, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val entry = Offset(c.x - 40f, c.y - 74f)
        val back = Offset(c.x + 78f, c.y + 30f)
        val exitR = Offset(c.x - 50f, c.y + 67f); val exitV = Offset(c.x - 40f, c.y + 74f)
        val f = seg(t, 1.8f, 5.4f)
        line(pts(10f, entry.y, entry.x, entry.y), ink, w = 2.4f, frac = (f * 4f).coerceAtMost(1f), single = true)
        if (f > .25f) { val g = ((f - .25f) * 4f).coerceAtMost(1f); line(listOf(entry, back), ink, w = 1.8f, frac = g, single = true) }
        if (f > .5f) { val g = ((f - .5f) * 4f).coerceAtMost(1f); line(listOf(back, exitR), acc, w = 1.8f, frac = g, single = true); line(listOf(back, exitV), mut, w = 1.8f, frac = g, single = true) }
        if (f > .75f) {
            val g = ((f - .75f) * 4f).coerceAtMost(1f)
            line(listOf(exitR, Offset(exitR.x - 120f, exitR.y + 58f)), acc, w = 2.2f, frac = g, single = true)
            line(listOf(exitV, Offset(exitV.x - 110f, exitV.y + 70f)), mut, w = 2.2f, frac = g, single = true)
        }
        label("sunlight", 14f, entry.y - 8f, ink, 16f, seg(t, 1.8f, 2.2f))
        label("bends in", entry.x + 6f, entry.y + 22f, mut, 14f, seg(t, 2.6f, 3f))
        label("reflects", back.x + 10f, back.y + 4f, mut, 15f, seg(t, 3.5f, 3.9f))
        label("red 42°", 14f, 196f, acc, 16f, seg(t, 4.8f, 5.2f))
        label("violet 40°", 90f, 244f, mut, 16f, seg(t, 4.8f, 5.2f))
        0
    }

    val skyBlue = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 132
        sun(32f, 50f, 16f, t, acc, intro)
        // the beam of sunlight through the air
        line(pts(54f, 58f, 320f, 130f), ink, w = 2f, frac = intro)
        val mols = listOf(Offset(110f, 74f), Offset(170f, 90f), Offset(230f, 106f), Offset(290f, 122f))
        mols.forEach { dot(it.x, it.y, 3f, ink, intro) }
        label("air molecules", 150f, 70f, mut, 14f, seg(t, 1.6f, 2f))
        // the eye below
        line(ellipse(170f, 220f, 18f, 8f), ink, w = 1.8f, frac = intro); dot(170f, 220f, 3.5f, ink, intro)
        if (t <= 1.8f) return@HowScene -1
        // blue is bounced every which way; red mostly carries straight on
        mols.forEachIndexed { i, m ->
            for (k in 0 until 6) {
                val a = k / 6f * 2 * PF + i
                val g = ((t - 1.8f) * .6f + k / 6f + i * .2f) % 1f
                val p = Offset(m.x + cos(a) * g * 40f, m.y + sin(a) * g * 40f)
                dot(p.x, p.y, 2.2f, acc, 1f - g)
            }
            val g = ((t - 1.8f) * .6f + i * .3f) % 1f
            arrow(m.x + 10f, m.y + 6f, lerpF(m.x + 10f, 168f, g), lerpF(m.y + 6f, 210f, g), acc, (1f - g) * .7f)
        }
        val g = ((t - 1.8f) * .4f) % 1f
        dot(lerpF(54f, 320f, g), lerpF(58f, 130f, g), 3f, mut)
        label("blue scatters six times more than red", 70f, 24f, acc, 15f, seg(t, 2.4f, 3f))
        label("so blue reaches you from all over the sky", 14f, 196f, acc, 14f, seg(t, 3.4f, 4f))
        0
    }

    val tides = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 133
        val e = Offset(120f, 125f)
        // the oceans stretched into two bulges toward and away from the Moon
        line(ellipse(e.x, e.y, 76f, 58f), acc, w = 2f, frac = intro)
        line(arc(e.x, e.y, 56f), ink, w = 2.2f, frac = intro)
        line(arc(290f, 125f, 18f), ink, w = 2f, frac = intro)
        label("Moon", 272f, 166f, mut, 15f, seg(t, 1.6f, 2f))
        label("two bulges of water", 14f, 236f, acc, 16f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // a coast turning underneath: high, low, high, low in a day
        val a = (t - 1.8f) * .6f
        val coast = Offset(e.x + cos(a) * 56f, e.y + sin(a) * 56f)
        dot(coast.x, coast.y, 5f, ink)
        val tide = kotlin.math.abs(cos(a))
        val wx = e.x + cos(a) * (56f + 2f + tide * 18f); val wy = e.y + sin(a) * (56f + 2f + tide * 2f)
        line(pts(coast.x, coast.y, wx, wy), acc, w = 3f, single = true)
        label(if (tide > .7f) "high tide" else if (tide < .3f) "low tide" else "", 200f, 40f, acc, 18f)
        arrow(e.x + 28f, e.y - 8f, e.x + 20f, e.y + 20f, mut)
        0
    }

    val seasons = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 134
        val s = Offset(166f, 120f)
        sun(s.x, s.y, 20f, t, acc, intro)
        line(ellipse(s.x, s.y, 130f, 70f), mut, w = 1.2f, frac = intro)
        val a = if (t > 1.8f) (t - 1.8f) * .4f else 0f
        val ep = Offset(s.x + cos(a) * 130f, s.y + sin(a) * 70f)
        // the axis always leans the same way
        val tilt = .41f
        line(arc(ep.x, ep.y, 16f), ink, w = 2f, frac = intro)
        line(pts(ep.x - sin(tilt) * 24f, ep.y + cos(tilt) * 24f, ep.x + sin(tilt) * 24f, ep.y - cos(tilt) * 24f), ink, w = 1.6f, frac = intro)
        // the lit half: facing the Sun
        val toSun = kotlin.math.atan2(s.y - ep.y, s.x - ep.x)
        line(arc(ep.x, ep.y, 16f, toSun - PF / 2, toSun + PF / 2, 14), acc, w = 3f, alpha = intro, single = true)
        label("the axis always leans the same way", 14f, 24f, mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // the top of the axis leans right, so the north faces the Sun when the Earth is on the left
        val c = cos(a)
        label(if (c < -.5f) "June: north leans in, summer" else if (c > .5f) "December: north leans away, winter" else "equinox: day and night equal", s.x, 236f, acc, 16f, align = 0)
        0
    }

    val snowflakes = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 135
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the cloud above, the air the flake falls through
        line(pts(30f, 40f, 50f, 20f, 90f, 20f, 110f, 34f, 140f, 26f, 170f, 44f), ink, w = 1.8f, frac = intro)
        val fy = when (step) { -1, 0, 1 -> 70f; 2 -> 70f + seg(u, 0f, 2.4f) * 40f; 3 -> 110f + seg(u, 0f, 2.4f) * 40f; else -> 150f }
        val fx = 110f
        // the arms grow as it falls
        val arm = when (step) { -1, 0 -> 0f; 1 -> 8f; 2 -> 8f + seg(u, 0f, 2.4f) * 10f; 3 -> 18f + seg(u, 0f, 2.4f) * 22f; else -> 40f }
        val col = if (step == 1 || step == 4) acc else ink
        if (step >= 1) line(List(7) { i -> val a = i / 6f * 2 * PF; Offset(fx + cos(a) * 8f, fy + sin(a) * 8f) }, col, w = 1.8f, single = true)
        for (k in 0 until 6) {
            val a = k / 6f * 2 * PF - PF / 2
            if (arm > 8f) {
                line(pts(fx + cos(a) * 8f, fy + sin(a) * 8f, fx + cos(a) * arm, fy + sin(a) * arm), col, w = 1.8f, single = true, k = k)
                for (b in listOf(.5f, .8f)) if (arm * b > 14f) for (side in listOf(-1f, 1f)) {
                    val bx = fx + cos(a) * arm * b; val by = fy + sin(a) * arm * b
                    val ba = a + side * PF / 3
                    line(pts(bx, by, bx + cos(ba) * arm * .25f, by + sin(ba) * arm * .25f), col, w = 1.4f, single = true, k = k + 6)
                }
            }
        }
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) for (k in 0 until 6) { val a = k / 6f * 2 * PF; val g = seg(u, k * .2f, k * .2f + 1f); molecule(fx + cos(a) * lerpF(60f, 10f, g), fy + sin(a) * lerpF(60f, 10f, g), a, acc) }
        // temperature and moisture at each height
        line(pts(220f, 40f, 220f, 220f), mut, w = 1.2f, frac = intro)
        listOf("−2 °C damp", "−5 °C dry", "−15 °C damp").forEachIndexed { i, s -> label(s, 228f, 70f + i * 50f, if (step == 3 && i == 2) acc else mut, 14f) }
        when (step) {
            0 -> label("vapour freezes on", 14f, 236f, acc, 17f)
            1 -> label("six sides", 14f, 236f, acc, 17f)
            2 -> label("falling through changing air", 14f, 236f, acc, 17f)
            3 -> label("the air shapes its arms", 14f, 236f, acc, 17f)
            4 -> label("every arm alike; every flake unique", 14f, 236f, acc, 16f)
        }
        step
    }

    val northernLights = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 136
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        sun(10f, 120f, 30f, t, ink, intro)
        val e = Offset(230f, 130f)
        line(arc(e.x, e.y, 34f), ink, w = 2f, frac = intro)
        line(arc(e.x, e.y, 42f), if (step == 2) acc else mut, w = 1f, frac = intro)
        // the magnetic field: loops from pole to pole
        for (k in 0 until 3) {
            val r = 60f + k * 26f
            line(ellipse(e.x - r * .55f, e.y, r * .55f, r * .7f, -PF / 2, PF / 2, 16).map { Offset(2 * e.x - it.x, it.y) }, if (step == 1) acc else mut, w = 1.1f, alpha = intro * .7f, single = true, k = k)
            line(ellipse(e.x + r * .55f, e.y, r * .55f, r * .7f, -PF / 2, PF / 2, 16), if (step == 1) acc else mut, w = 1.1f, alpha = intro * .7f, single = true, k = k + 3)
        }
        if (t <= 1.8f) return@HowScene -1
        // charged particles streaming from the Sun, swept along to the poles
        for (k in 0 until 6) {
            val g = ((t - 1.8f) * .3f + k / 6f) % 1f
            val north = k % 2 == 0
            val target = Offset(e.x - 8f, if (north) e.y - 38f else e.y + 38f)
            val x = lerpF(50f, target.x, g); val y = lerpF(110f + k * 4f, target.y, g * g)
            dot(x, y, 2.4f, acc, if (step == 0) 1f else .7f)
        }
        if (step >= 3) for (k in 0 until 6) { val on = sin(t * 9f + k * 2f) > .3f; dot(e.x - 20f + k * 8f, e.y - 42f - (k % 2) * 4f, 2.6f, acc, if (on) 1f else .2f) }
        if (step == 4) for (k in 0 until 6) line(sineLine(e.y - 90f, e.y - 50f, e.x - 30f + k * 12f, 3f, 1.5f, t * .7f + k * .3f, 14).map { Offset(it.y, it.x) }, acc, w = 1.6f, alpha = .8f, single = true, k = k)
        when (step) {
            0 -> label("the Sun throws out charged particles", 14f, 236f, acc, 16f)
            1 -> label("the field steers them to the poles", 14f, 236f, acc, 16f)
            2 -> label("they hit the upper air", 14f, 236f, acc, 16f)
            3 -> label("atoms are excited", 14f, 236f, acc, 16f)
            4 -> label("and glow: green, red, violet", 14f, 236f, acc, 16f)
        }
        step
    }

    val nuclear = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 137
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // left: the atom splitting; right: the water, turbine and generator
        val n = Offset(80f, 110f)
        val split = if (step == 0) seg(u, .8f, 1.6f) else if (step >= 1) 1f else 0f
        if (split < 1f) line(arc(n.x, n.y, 22f), if (step == 0) acc else ink, w = 2f, frac = intro)
        else { line(arc(n.x - 24f, n.y - 10f, 14f), ink, w = 2f); line(arc(n.x + 24f, n.y + 12f, 14f), ink, w = 2f) }
        label("uranium", 50f, 154f, mut, 15f, seg(t, 1.6f, 2f))
        // control rods
        for (k in 0 until 2) line(rect(30f + k * 90f, 40f, 8f, if (step == 2) 90f else 50f), if (step == 2) acc else mut, w = 1.6f, frac = intro, k = k)
        // water vessel, steam pipe, turbine, generator
        line(rect(176f, 120f, 50f, 80f), if (step == 3) acc else ink, w = 1.8f, frac = intro)
        line(pts(201f, 120f, 201f, 80f, 260f, 80f), ink, w = 1.6f, frac = intro)
        val spin = if (step == 4) t * 6f else if (t > 1.8f) t * .8f else 0f
        for (b in 0 until 4) { val a = spin + b * PF / 2; line(pts(276f, 80f, 276f + cos(a) * 16f, 80f + sin(a) * 16f), if (step == 4) acc else ink, w = 2f, frac = intro, k = b) }
        line(rect(296f, 66f, 26f, 28f), ink, w = 1.6f, frac = intro)
        label("turbine", 250f, 120f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) { val g = seg(u, 0f, .8f); dot(lerpF(10f, n.x - 22f, g), n.y, 3f, acc); label("a neutron hits", 14f, 236f, acc, 17f) }
        if (step >= 1) for (k in 0 until 3) {
            val a = -.6f + k * .6f
            val g = ((t - 1.8f) * .7f + k / 3f) % 1f
            val stop = step >= 2 && k != 1
            val dist = if (stop) kotlin.math.min(g * 90f, 40f) else g * 90f
            dot(n.x + cos(a) * dist, n.y + sin(a) * dist, 2.6f, acc, if (stop && g * 90f > 40f) .2f else 1f)
        }
        if (step == 1) { dot(n.x, n.y, 40f, acc, .15f); label("heat, and more neutrons", 14f, 236f, acc, 17f) }
        if (step == 2) label("control rods soak up the extras", 14f, 236f, acc, 17f)
        if (step >= 3) for (k in 0 until 4) { val g = (t * .8f + k / 4f) % 1f; line(arc(186f + k * 10f, 196f - g * 60f, 3f, n = 10), mut, w = 1.2f, alpha = 1f - g, single = true, k = k) }
        if (step == 3) label("the heat boils water", 14f, 236f, acc, 17f)
        if (step == 4) { for (k in 0 until 3) { val p = along(pts(201f, 120f, 201f, 80f, 260f, 80f), (t * .5f + k / 3f) % 1f); dot(p.x, p.y, 2.4f, mut) }; label("steam turns the turbine", 14f, 236f, acc, 17f) }
        step
    }

    val aluminium = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 138
        // from ore: a long hungry process; from a can: a quick melt
        line(pts(20f, 90f, 40f, 60f, 70f, 76f, 90f, 50f, 110f, 90f, 20f, 90f), ink, w = 1.8f, frac = intro)
        label("ore", 46f, 110f, mut, 15f, seg(t, 1.6f, 2f))
        line(rect(20f, 160f, 30f, 46f), acc, w = 1.8f, frac = intro)
        line(ellipse(35f, 160f, 15f, 4f), acc, w = 1.4f, frac = intro)
        label("old can", 14f, 226f, acc, 15f, seg(t, 1.6f, 2f))
        val f = seg(t, 1.8f, 4.4f)
        fill(rect(130f, 60f, 180f * f, 30f), mut, .5f)
        fill(rect(130f, 170f, 9f * f, 30f), acc, .8f)
        line(rect(130f, 60f, 180f, 30f), mut, w = 1.2f, frac = intro)
        line(rect(130f, 170f, 180f, 30f), mut, w = 1.2f, frac = intro)
        label("100% of the energy", 130f, 50f, mut, 15f, seg(t, 4f, 4.4f))
        label("about 5%", 148f, 192f, acc, 18f, seg(t, 4.2f, 4.6f))
        if (t <= 1.8f) return@HowScene -1
        // lightning bolts: the electricity each needs
        val n = (f * 8f).toInt()
        for (k in 0 until n) line(pts(140f + k * 20f, 104f, 134f + k * 20f, 116f, 142f + k * 20f, 116f, 136f + k * 20f, 130f), mut, w = 1.4f, single = true, k = k)
        if (f > .5f) line(pts(140f, 210f, 134f, 222f, 142f, 222f, 136f, 236f), acc, w = 1.4f, single = true)
        0
    }

    val seaSalty = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 139
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // a cloud over a mountain, a river down to the sea
        line(pts(20f, 50f, 40f, 30f, 80f, 30f, 100f, 46f), ink, w = 1.8f, frac = intro)
        line(pts(10f, 200f, 70f, 90f, 130f, 200f), ink, w = 2f, frac = intro)
        val river = pts(70f, 130f, 100f, 170f, 150f, 190f, 200f, 196f)
        line(river, if (step == 1) acc else mut, w = 2f, frac = intro)
        line(sineLine(190f, 322f, 200f, 2f, 4f, t * .2f, 30), ink, w = 1.6f, frac = intro)
        label("sea", 280f, 226f, mut, 15f, seg(t, 1.6f, 2f))
        sun(290f, 46f, 14f, t, if (step == 2) acc else ink, intro)
        if (t <= 1.8f) return@HowScene -1
        // rain dissolving minerals
        for (k in 0 until 6) { val g = (t * 1.2f + k / 6f) % 1f; line(pts(30f + k * 12f, 56f + g * 40f, 28f + k * 12f, 62f + g * 40f), mut, w = 1.2f, single = true, k = k) }
        if (step == 0) for (k in 0 until 4) dot(50f + k * 10f, 116f + k * 6f, 2.4f, acc)
        // salts carried down the river and left in the sea
        if (step >= 1) for (k in 0 until 4) { val p = along(river, (t * .3f + k / 4f) % 1f); dot(p.x, p.y, 2.4f, acc) }
        val salt = when (step) { 0 -> 2; 1 -> 6; 2 -> 10; else -> 16 }
        for (k in 0 until salt) dot(210f + (k * 23f) % 108f, 212f + (k * 7f) % 24f, 2f, acc, .8f)
        if (step >= 2) for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; line(sineLine(236f + k * 24f, 246f + k * 24f, 194f - g * 90f, 2f, 1f, t, 6), mut, w = 1.3f, alpha = 1f - g, single = true, k = k) }
        when (step) {
            0 -> label("rain dissolves minerals", 120f, 30f, acc, 17f)
            1 -> label("rivers carry the salts", 120f, 30f, acc, 17f)
            2 -> label("water rises, salt stays", 120f, 30f, acc, 17f)
            3 -> label(String.format(Locale.US, "%.1f%% salt", 3.5f * seg(u, 0f, 2f)), 150f, 30f, acc, 20f)
        }
        step
    }
}
