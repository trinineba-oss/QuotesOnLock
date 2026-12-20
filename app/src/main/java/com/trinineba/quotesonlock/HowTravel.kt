package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.sin

/** How things work motion pictures: Getting around and Cars (see HowScenes). */
internal object HowTravel {

    private fun rot(p: List<Offset>, cx: Float, cy: Float, a: Float) = p.map {
        val dx = it.x - cx; val dy = it.y - cy
        Offset(cx + dx * cos(a) - dy * sin(a), cy + dx * sin(a) + dy * cos(a))
    }

    /** A spinning wheel with spokes. */
    private fun HandPen.wheel(x: Float, y: Float, r: Float, a: Float, col: androidx.compose.ui.graphics.Color, frac: Float = 1f, k: Int = 0) {
        line(arc(x, y, r), col, w = 2f, frac = frac, k = k)
        for (s in 0 until 3) { val b = a + s * PF / 3; line(pts(x - cos(b) * r * .8f, y - sin(b) * r * .8f, x + cos(b) * r * .8f, y + sin(b) * r * .8f), col, w = 1.2f, frac = frac, single = true, k = k + s) }
    }

    /** A gear: a ring of teeth turned to [a]. */
    private fun HandPen.gear(x: Float, y: Float, r: Float, teeth: Int, a: Float, col: androidx.compose.ui.graphics.Color, frac: Float = 1f) {
        val p = List(teeth * 4 + 1) { i ->
            val b = a + i / (teeth * 4f) * 2 * PF
            val rr = if ((i / 2) % 2 == 0) r else r - 6f
            Offset(x + cos(b) * rr, y + sin(b) * rr)
        }
        line(p, col, w = 1.8f, frac = frac)
        dot(x, y, 3f, col, frac)
    }

    // ---- Getting around ----

    val plane = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 91
        // the wing in section
        val top = List(21) { i -> val f = i / 20f; Offset(70f + f * 190f, 130f - 34f * sin(PF * kotlin.math.sqrt(f)) * (1f - f * .2f) + f * 14f) }
        val bottom = List(21) { i -> val f = 1f - i / 20f; Offset(70f + f * 190f, 130f + 6f * sin(PF * f) + f * 14f) }
        line(top + bottom, ink, w = 2.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // the air: streamlines bending over and under, leaving turned downward
        for (k in 0 until 5) {
            val y0 = 50f + k * 40f
            val above = y0 < 120f
            val line0 = List(31) { i ->
                val x = 10f + i * 10.6f
                val bump = if (above) -30f * kotlin.math.exp(-((x - 150f) / 70f).let { it * it }) * (1f - (y0 - 50f) / 100f) else 10f * kotlin.math.exp(-((x - 150f) / 70f).let { it * it })
                val down = if (x > 230f) (x - 230f) * .35f * (if (k in 1..3) 1f else .5f) else 0f
                Offset(x, y0 + bump + down)
            }
            line(line0, mut, w = 1.2f, single = true, k = k)
            val g = ((t - 1.8f) * .35f + k * .2f) % 1f
            val p = along(line0, g); dot(p.x, p.y, 2.4f, acc, .9f)
        }
        val lift = seg(t, 2.6f, 3.4f)
        arrow(160f, 100f, 160f, 100f - 64f * lift, acc, 1f, 2.6f)
        label("lift", 170f, 54f, acc, 20f, lift)
        label("lower pressure", 92f, 24f, mut, 16f, seg(t, 3.4f, 4f))
        label("higher pressure", 100f, 232f, mut, 16f, seg(t, 3.8f, 4.4f))
        for (k in 0 until 2) arrow(286f + k * 16f, 150f + k * 6f, 296f + k * 16f, 182f + k * 6f, acc, seg(t, 4.4f, 5f))
        label("air turned down", 220f, 214f, acc, 15f, seg(t, 4.4f, 5f))
        0
    }

    val bicycle = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 92
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val e = seg(u, 0f, 1.8f)
        // seen from behind: where the wheels touch, and how far the rider leans
        val lean = when (step) { -1 -> 0f; 0 -> .35f * e; 1 -> .35f; 2 -> lerpF(.35f, .12f, e); else -> lerpF(.12f, 0f, e) }
        val baseX = when (step) { -1, 0, 1 -> 120f; 2 -> lerpF(120f, 150f, e); else -> lerpF(150f, 120f, e) }
        val by = 214f
        line(pts(20f, by, 250f, by), mut, w = 1.6f, frac = intro)
        val bike = rot(pts(baseX, by, baseX, by - 90f), baseX, by, lean)
        line(bike, ink, w = 3f, frac = intro)
        val bars = rot(pts(baseX - 22f, by - 96f, baseX + 22f, by - 96f), baseX, by, lean)
        line(bars, if (step == 1) acc else ink, w = 2.2f, frac = intro)
        val head = rot(listOf(Offset(baseX, by - 140f)), baseX, by, lean)[0]
        val body = rot(pts(baseX, by - 90f, baseX, by - 126f), baseX, by, lean)
        line(body, ink, w = 2.4f, frac = intro)
        line(arc(head.x, head.y, 12f), ink, w = 2f, frac = intro)
        // the centre of mass, and a plumb line below it
        val com = rot(listOf(Offset(baseX, by - 100f)), baseX, by, lean)[0]
        dot(com.x, com.y, 4f, acc, intro)
        line(pts(com.x, com.y, com.x, by), acc, w = 1f, alpha = intro * .6f, single = true)
        // seen from above: the front wheel turning into the lean
        val steer = when (step) { 1 -> seg(u, 0f, 1f) * .5f; 2 -> .5f * (1f - e); else -> 0f }
        line(rect(250f, 40f, 70f, 100f), mut, w = 1f, frac = intro)
        line(pts(285f, 120f, 285f, 90f), ink, w = 2.4f, frac = intro)
        line(rot(pts(285f, 80f, 285f, 50f), 285f, 80f, steer), if (step == 1) acc else ink, w = 2.4f, frac = intro)
        label("from above", 254f, 160f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> label("the bike leans", 14f, 30f, acc, 18f)
            1 -> label("the wheel steers into the lean", 14f, 30f, acc, 18f)
            2 -> { arrow(baseX - 20f, by + 14f, baseX + 10f, by + 14f, acc); label("wheels run back under you", 14f, 30f, acc, 18f) }
            3 -> label("upright again", 14f, 30f, acc, 18f)
        }
        step
    }

    val lift = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 93
        val py = 30f; val px = 150f; val r = 24f
        val travel = if (t > 1.8f) sin((t - 1.8f) * .6f) * 36f else 0f
        line(pts(40f, 14f, 260f, 14f), mut, w = 2f, frac = intro)
        val spin = travel / r
        wheel(px, py + 10f, r, spin, ink, intro)
        label("motor", px + 30f, py + 4f, acc, 16f, seg(t, 1.6f, 2f))
        // the car on one side, the counterweight on the other
        val carY = 116f - travel; val cwY = 116f + travel
        line(pts(px - r, py + 10f, px - r, carY), ink, w = 1.6f, frac = intro)
        line(pts(px + r, py + 10f, px + r, cwY), ink, w = 1.6f, frac = intro)
        line(rect(px - r - 40f, carY, 80f, 70f), acc, w = 2f, frac = intro)
        line(arc(px - r - 12f, carY + 28f, 7f), ink, w = 1.4f, frac = intro); line(pts(px - r - 12f, carY + 35f, px - r - 12f, carY + 58f), ink, w = 1.4f, frac = intro)
        line(arc(px - r + 12f, carY + 28f, 7f), ink, w = 1.4f, frac = intro); line(pts(px - r + 12f, carY + 35f, px - r + 12f, carY + 58f), ink, w = 1.4f, frac = intro)
        line(rect(px + r - 14f, cwY, 28f, 60f), ink, w = 2f, frac = intro)
        hatch(px + r - 12f, cwY + 2f, 24f, 56f, gap = 6f, col = mut, alpha = .6f, frac = intro)
        label("car", px - r - 56f, carY + 20f, mut, 15f, seg(t, 1.6f, 2f), align = 1)
        label("counterweight", px + r + 22f, cwY + 34f, mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        label("the motor lifts only the difference", 14f, 244f, acc, 16f, seg(t, 2.4f, 3f))
        0
    }

    val helicopter = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 94
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val rise = if (step == 1) -seg(u, 0f, 2f) * 30f else 0f
        val fwd = if (step == 2) seg(u, .3f, 2.4f) * 40f else 0f
        val tilt = if (step == 2) -.18f * seg(u, 0f, .6f) else 0f
        val cx = 140f + fwd; val cy = 140f + rise
        val body = rot(pts(cx - 40f, cy, cx - 30f, cy - 26f, cx + 30f, cy - 26f, cx + 40f, cy, cx + 30f, cy + 20f, cx - 30f, cy + 20f, cx - 40f, cy), cx, cy, tilt)
        line(body, ink, w = 2f, frac = intro)
        line(rot(pts(cx - 40f, cy - 6f, cx - 110f, cy - 14f), cx, cy, tilt), ink, w = 2f, frac = intro)
        line(rot(pts(cx, cy - 26f, cx, cy - 40f), cx, cy, tilt), ink, w = 2f, frac = intro)
        line(rot(pts(cx - 24f, cy + 30f, cx + 34f, cy + 30f), cx, cy, tilt), ink, w = 1.8f, frac = intro)
        // the rotor disc, a blur of spinning blades
        val spin = t * 9f
        val hub = rot(listOf(Offset(cx, cy - 40f)), cx, cy, tilt)[0]
        val discCol = if (step <= 2) acc else ink
        for (b in 0 until 2) { val a = spin + b * PF; line(rot(pts(hub.x, hub.y, hub.x + cos(a) * 90f, hub.y + sin(a) * 6f), hub.x, hub.y, tilt), discCol, w = 2.4f, alpha = intro, single = true, k = b) }
        line(rot(ellipse(hub.x, hub.y, 90f, 6f), hub.x, hub.y, tilt), discCol, w = 1f, alpha = intro * .4f, single = true)
        // the tail rotor
        val tail = rot(listOf(Offset(cx - 110f, cy - 14f)), cx, cy, tilt)[0]
        for (b in 0 until 2) { val a = spin * 1.6f + b * PF; line(pts(tail.x, tail.y, tail.x + cos(a) * 14f, tail.y + sin(a) * 14f), if (step == 3) acc else ink, w = 1.8f, alpha = intro, single = true, k = b + 4) }
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> label("wings in a circle", 14f, 236f, acc, 18f)
            1 -> { arrow(hub.x, hub.y - 14f, hub.x, hub.y - 40f, acc, 1f, 2.2f); label("steeper blades: up", 14f, 236f, acc, 18f) }
            2 -> { arrow(hub.x, hub.y - 14f, hub.x + 22f, hub.y - 40f, acc, 1f, 2.2f); label("tilt the disc: forward", 14f, 236f, acc, 18f) }
            3 -> { arrow(tail.x, tail.y + 20f, tail.x, tail.y + 44f, acc, 1f, 2f); label("tail rotor stops the spin", 14f, 236f, acc, 18f) }
        }
        step
    }

    val balloon = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 95
        val bob = if (t > 1.8f) sin((t - 1.8f) * .7f) * 10f - 6f else 0f
        val cx = 120f; val cy = 108f + bob
        val env = List(33) { i -> val a = PF * (.72f + i / 32f * 1.56f); Offset(cx + cos(a) * 58f, cy + sin(a) * 62f + (if (sin(a) > 0) sin(a) * 20f else 0f)) }
        line(env, acc, w = 2.2f, frac = intro)
        line(pts(env.first().x, env.first().y, cx - 16f, cy + 100f), ink, w = 1.2f, frac = intro)
        line(pts(env.last().x, env.last().y, cx + 16f, cy + 100f), ink, w = 1.2f, frac = intro)
        line(rect(cx - 18f, cy + 100f, 36f, 24f), ink, w = 1.8f, frac = intro)
        flame(cx, cy + 94f, 14f, t, 0, acc, intro)
        // the air: sparse and quick inside, crowded outside
        for (k in 0 until 7) dot(cx - 40f + (k * 29f) % 80f + sin(t * 4f + k) * 6f, cy - 40f + (k * 17f) % 70f + cos(t * 5f + k) * 6f, 2.4f, acc, intro)
        for (k in 0 until 26) dot(200f + (k * 37f) % 120f + sin(t + k) * 2f, 20f + (k * 23f) % 200f + cos(t * 1.2f + k) * 2f, 2.2f, mut, intro)
        label("hot air: fewer molecules", 14f, 20f, acc, 15f, seg(t, 1.8f, 2.4f))
        label("cooler air outside", 200f, 240f, mut, 15f, seg(t, 2.2f, 2.8f))
        if (t <= 1.8f) return@HowScene -1
        arrow(cx + 80f, cy + 40f, cx + 80f, cy - 10f, acc, seg(t, 2.6f, 3.2f), 2f)
        label("lighter than the air it pushes aside", 14f, 40f, acc, 15f, seg(t, 3f, 3.6f))
        0
    }

    val bridges = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 96
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val deck = 130f
        line(pts(10f, 200f, 322f, 200f), mut, w = 1.6f, frac = intro)
        line(pts(20f, deck, 312f, deck), if (step == 0) acc else ink, w = 3f, frac = intro)
        // an arch under the left span
        val archPts = arc(100f, 200f, 70f, PF, 2 * PF, 20)
        line(archPts, if (step == 1) acc else ink, w = 2.4f, frac = intro)
        for (k in 1 until 6) { val p = archPts[k * 3]; line(pts(p.x, p.y, p.x, deck), mut, w = 1.2f, frac = intro, single = true) }
        // towers and cables over the right span
        line(pts(200f, 200f, 200f, 50f), if (step == 3) acc else ink, w = 2.4f, frac = intro)
        line(pts(300f, 200f, 300f, 50f), if (step == 3) acc else ink, w = 2.4f, frac = intro)
        val cable = List(21) { i -> val f = i / 20f; Offset(lerpF(200f, 300f, f), 50f + 66f * 4f * f * (1f - f)) }
        line(cable, if (step == 2) acc else ink, w = 1.8f, frac = intro)
        for (k in 1 until 6) { val p = cable[k * 3 + 1]; line(pts(p.x, p.y, p.x, deck), mut, w = 1.2f, frac = intro, single = true) }
        line(pts(200f, 50f, 170f, deck), ink, w = 1.6f, frac = intro); line(pts(300f, 50f, 322f, deck), ink, w = 1.6f, frac = intro)
        // a lorry crossing
        val lx = if (t > 1.8f) 20f + ((t - 1.8f) * 22f) % 290f else 20f
        line(rect(lx, deck - 22f, 30f, 20f), ink, w = 1.6f)
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { arrow(lx + 15f, deck - 40f, lx + 15f, deck - 26f, acc); label("weight on the deck", 14f, 30f, acc, 17f) }
            1 -> { for (k in 0 until 4) { val p = archPts[3 + k * 4]; val q = archPts[5 + k * 4]; arrow(p.x, p.y, q.x, q.y, acc) }; label("arch: squeezed (compression)", 14f, 30f, acc, 17f) }
            2 -> { arrow(250f, deck - 6f, 250f, 112f, acc); label("cables pull up (tension)", 14f, 30f, acc, 17f) }
            3 -> { arrow(200f, 170f, 200f, 214f, acc); arrow(300f, 170f, 300f, 214f, acc); arrow(30f, 180f, 30f, 214f, acc); label("down into the ground", 14f, 30f, acc, 17f) }
        }
        step
    }

    val trains = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 97
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // front view: two coned wheels on one axle, on two rails
        val shift = when (step) { 2 -> seg(u, 0f, 1.4f) * 10f; 3, 4 -> 10f; else -> 0f }
        val ax = 100f + shift; val ay = 120f
        line(pts(30f, 190f, 46f, 190f), ink, w = 4f, frac = intro); line(pts(154f, 190f, 170f, 190f), ink, w = 4f, frac = intro)
        label("inner rail", 14f, 214f, mut, 14f, seg(t, 1.6f, 2f)); label("outer rail", 140f, 214f, mut, 14f, seg(t, 1.6f, 2f))
        line(pts(ax - 64f, ay, ax + 64f, ay), if (step == 0) acc else ink, w = 3f, frac = intro)
        for (side in listOf(-1f, 1f)) {
            val wx = ax + side * 62f
            // a cone: wider on the inside
            line(pts(wx - side * 8f, ay - 62f, wx + side * 6f, ay - 50f, wx + side * 6f, ay + 50f, wx - side * 8f, ay + 62f, wx - side * 8f, ay - 62f), ink, w = 2f, frac = intro)
        }
        // where each wheel touches: the outer one rides on its wider part
        val inR = 54f - shift * .8f; val outR = 54f + shift * .8f
        if (t > 1.8f && step >= 3) {
            line(pts(ax - 62f, ay, ax - 62f, ay + inR), mut, w = 1.4f, single = true)
            line(pts(ax + 62f, ay, ax + 62f, ay + outR), acc, w = 1.8f, single = true)
            label("bigger circle", 180f, 160f, acc, 15f)
        }
        // seen from above, the curve
        line(arc(330f, 250f, 120f, PF, PF * 1.5f, 16), mut, w = 1.6f, frac = intro)
        line(arc(330f, 250f, 90f, PF, PF * 1.5f, 16), mut, w = 1.6f, frac = intro)
        label("from above", 230f, 230f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> label("one solid axle", 14f, 30f, acc, 18f)
            1 -> { line(arc(330f, 250f, 120f, PF, PF * 1.5f, 16), acc, w = 2.2f); label("on a bend the outer rail is longer", 14f, 30f, acc, 17f) }
            2 -> { arrow(ax + 70f, 60f, ax + 90f, 60f, acc); label("the wheels slide outward", 14f, 30f, acc, 18f) }
            3 -> label("the outer wheel rolls further", 14f, 30f, acc, 18f)
            4 -> {
                val g = (u * .4f) % 1f
                val a = PF * (1f + g * .5f)
                dot(330f + cos(a) * 105f, 250f + sin(a) * 105f, 5f, acc)
                label("the train steers itself round", 14f, 30f, acc, 18f)
            }
        }
        step
    }

    val sailing = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 98
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // from above: the hull pointing up-right, the sail curved like a wing, wind from the top
        val cx = 140f; val cy = 140f
        val hull = rot(pts(cx, cy - 50f, cx + 14f, cy - 10f, cx + 12f, cy + 40f, cx - 12f, cy + 40f, cx - 14f, cy - 10f, cx, cy - 50f), cx, cy, .6f)
        line(hull, ink, w = 2f, frac = intro)
        val sail = rot(List(11) { i -> val f = i / 10f; Offset(cx + 10f * sin(PF * f), cy - 30f + f * 56f) }, cx, cy, -.2f)
        line(sail, if (step <= 1) acc else ink, w = 2.6f, frac = intro)
        val keel = rot(pts(cx, cy - 20f, cx, cy + 30f), cx, cy, .6f)
        line(keel, if (step == 2) acc else mut, w = 1.4f, frac = intro)
        for (k in 0 until 4) {
            val g = ((t * .4f) + k / 4f) % 1f
            arrow(60f + k * 50f, 10f + g * 50f, 60f + k * 50f, 24f + g * 50f, mut, intro * (1f - g))
        }
        label("wind", 14f, 24f, mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { for (k in 0 until 3) { val p = along(sail.map { Offset(it.x + 8f + k * 6f, it.y) }, ((t * .5f + k / 3f) % 1f)); dot(p.x, p.y, 2.4f, acc) }; label("wind curls round the sail", 14f, 236f, acc, 17f) }
            1 -> { arrow(cx, cy, cx + 70f, cy - 20f, acc, 1f, 2.4f); label("like a wing: a sideways force", 14f, 236f, acc, 17f) }
            2 -> { arrow(cx, cy, cx + 70f, cy - 20f, mut, .5f); arrow(cx + 40f, cy + 20f, cx - 6f, cy + 36f, acc, 1f, 2.2f); label("the keel won't slide sideways", 14f, 236f, acc, 17f) }
            3 -> { val p = rot(listOf(Offset(cx, cy - 80f)), cx, cy, .6f)[0]; arrow(cx, cy, p.x, p.y, acc, 1f, 2.6f); label("what's left: forward", 14f, 236f, acc, 17f) }
            4 -> {
                val zz = pts(260f, 220f, 300f, 180f, 260f, 140f, 300f, 100f, 260f, 60f)
                line(zz, acc, w = 1.8f, frac = seg(u, 0f, 2f))
                arrow(300f, 40f, 300f, 20f, mut)
                label("zigzag upwind", 14f, 236f, acc, 17f)
            }
        }
        step
    }

    // ---- Cars ----

    val seatbelts = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 101
        val x0 = 40f; val x1 = 310f; val y0 = 200f
        line(pts(x0, 30f, x0, y0, x1, y0), mut, w = 1.4f, frac = intro)
        label("force", x0 + 6f, 30f, mut, 15f, seg(t, 1.6f, 2f))
        label("0.1 s", x1, 222f, mut, 14f, seg(t, 1.6f, 2f), align = 1)
        if (t <= 1.8f) return@HowScene -1
        val f = seg(t, 1.8f, 4.6f)
        // no belt: everything stops in a hundredth of a second
        val spike = List(21) { i -> val g = i / 20f; Offset(x0 + g * 27f, y0 - 160f * sin(PF * g)) }
        line(spike, mut, w = 2f, frac = f)
        label("stopped in 0.01 s", 76f, 50f, mut, 15f, seg(t, 3f, 3.4f))
        // with the belt stretching: ten times longer, a tenth of the force
        val hump = List(31) { i -> val g = i / 30f; Offset(x0 + g * 270f, y0 - 16f * sin(PF * g)) }
        line(hump, acc, w = 2.4f, frac = f)
        fill(hump + listOf(Offset(x1, y0), Offset(x0, y0)), acc, .15f * f)
        label("belt stretches: 0.1 s", 150f, 164f, acc, 16f, seg(t, 3.6f, 4f))
        label("a tenth of the force", 150f, 140f, acc, 16f, seg(t, 4f, 4.4f))
        0
    }

    val gearbox = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 102
        val spin = if (t > 1.8f) t * 1.4f else 0f
        // first gear: a small gear drives a big one: slow, strong
        gear(56f, 110f, 22f, 8, spin, ink, intro)
        gear(118f, 110f, 44f, 16, -spin / 2f + .2f, acc, intro)
        label("1st", 30f, 40f, acc, 20f, seg(t, 1.6f, 2f))
        label("slow, strong", 30f, 200f, acc, 16f, seg(t, 1.8f, 2.4f))
        // fifth gear: a big gear drives a small one: fast
        gear(222f, 110f, 44f, 16, spin, ink, intro)
        gear(284f, 110f, 22f, 8, -spin * 2f + .2f, mut, intro)
        label("5th", 196f, 40f, mut, 20f, seg(t, 1.6f, 2f))
        label("fast, gentle", 196f, 200f, mut, 16f, seg(t, 1.8f, 2.4f))
        label("engine", 34f, 70f, mut, 13f, seg(t, 2f, 2.4f)); label("engine", 172f, 64f, mut, 13f, seg(t, 2f, 2.4f))
        if (t <= 1.8f) -1 else 0
    }

    val abs = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 103
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the wheel's speed against the car's, and the brake pressure, as traces
        val locked = step == 1 && u > .8f
        val wheelSpin = when { step == 1 && u > 1f -> 0f; step == 2 -> seg(u, 0f, 1f) * .5f; else -> 1f }
        val sp = if (t > 1.8f) t * 4f * wheelSpin + t * .0f else 0f
        wheel(70f, 120f, 40f, sp, if (step == 1) acc else ink, intro)
        line(pts(14f, 160f, 140f, 160f), mut, w = 1.6f, frac = intro)
        line(rect(100f, 98f, 16f, 20f), if (step == 2) acc else ink, w = 1.6f, frac = intro)
        label("sensor", 16f, 60f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        val gx0 = 170f; val gx1 = 320f
        line(pts(gx0, 40f, gx0, 200f, gx1, 200f), mut, w = 1.4f, frac = intro)
        label("brake pressure", gx0 + 4f, 36f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // pressure: rises hard, then pulses
        fun pres(time: Float): Float {
            val s = HowScenes.stepOf(time, 1.8f, 2.4f, 5)
            val v = HowScenes.inStep(time, 1.8f, 2.4f)
            return when (s) { -1 -> 0f; 0 -> seg(v, 0f, 1f); 1 -> 1f; 2 -> 1f - seg(v, 0f, .6f) * .5f; 3 -> .5f + seg(v, 0f, .6f) * .5f; else -> .75f + .25f * sin(v * 30f) }
        }
        val trace = List(41) { i -> val back = (40 - i) / 40f * 6f; Offset(lerpF(gx0, gx1, i / 40f), 196f - pres(t - back) * 140f) }
        line(trace, ink, w = 1.8f, single = true)
        dot(gx1, 196f - pres(t) * 140f, 3.5f, acc)
        if (locked) label("about to lock!", 16f, 212f, acc, 17f)
        when (step) {
            0 -> label("hard braking", 16f, 212f, acc, 17f)
            2 -> label("the valve eases the brake", 16f, 212f, acc, 17f)
            3 -> label("it turns again; pressure back", 16f, 212f, acc, 17f)
            4 -> { label("many times a second", 16f, 212f, acc, 17f); label("you can still steer", 16f, 236f, acc, 17f) }
        }
        step
    }

    val differential = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 104
        // from above: a car rounding a corner; the outside wheel's path is longer
        val c = Offset(40f, 230f)
        line(arc(c.x, c.y, 120f, -PF / 2, 0f, 20), mut, w = 1.4f, frac = intro)
        line(arc(c.x, c.y, 180f, -PF / 2, 0f, 24), acc, w = 1.4f, frac = intro)
        label("inside wheel", 120f, 200f, mut, 15f, seg(t, 1.6f, 2f))
        label("outside wheel", 220f, 160f, acc, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        val g = ((t - 1.8f) * .12f) % 1f
        val a = -PF / 2 + g * PF / 2
        val pi = Offset(c.x + cos(a) * 120f, c.y + sin(a) * 120f); val po = Offset(c.x + cos(a) * 180f, c.y + sin(a) * 180f)
        line(listOf(pi, po), ink, w = 3f, single = true)
        line(arc(pi.x, pi.y, 8f), mut, w = 1.8f, single = true)
        line(arc(po.x, po.y, 8f), acc, w = 1.8f, single = true)
        // ticks behind each wheel: more of them on the outside
        for (k in 0 until (g * 10).toInt()) { val b = -PF / 2 + k / 10f * PF / 2; dot(c.x + cos(b) * 120f, c.y + sin(b) * 120f, 2f, mut); dot(c.x + cos(b) * 180f, c.y + sin(b) * 180f, 2f, acc); dot(c.x + cos(b + PF / 40) * 180f, c.y + sin(b + PF / 40) * 180f, 2f, acc) }
        label("so they must turn at different speeds", 14f, 24f, acc, 16f, seg(t, 3f, 3.6f))
        0
    }

    val turbo = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 105
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the cylinder, the exhaust pipe through the turbine, the intake through the compressor
        line(rect(30f, 120f, 70f, 90f), if (step == 2 || step == 3) acc else ink, w = 2f, frac = intro)
        val exhaust = pts(100f, 190f, 220f, 190f, 220f, 230f, 320f, 230f)
        val intake = pts(320f, 70f, 220f, 70f, 220f, 110f, 100f, 140f)
        line(exhaust, ink, w = 1.6f, frac = intro)
        line(intake, ink, w = 1.6f, frac = intro)
        val spin = if (t > 1.8f) t * 12f else 0f
        line(pts(220f, 120f, 220f, 180f), ink, w = 2.4f, frac = intro)
        gear(220f, 200f, 18f, 6, spin, if (step == 0) acc else ink, intro)
        gear(220f, 96f, 18f, 6, -spin, if (step == 1) acc else ink, intro)
        label("turbine", 244f, 208f, if (step == 0) acc else mut, 15f, seg(t, 1.6f, 2f))
        label("compressor", 244f, 100f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        for (k in 0 until 6) { val p = along(exhaust, (t * .3f + k / 6f) % 1f); line(sineLine(p.x - 4f, p.x + 4f, p.y, 2f, 1f, t, 4), mut, w = 1.3f, single = true, k = k) }
        val dense = if (step >= 2) 10 else 6
        for (k in 0 until dense) { val p = along(intake, (t * .3f + k / dense.toFloat()) % 1f); dot(p.x, p.y, 2.2f, acc) }
        if (step >= 2) for (k in 0 until 12) dot(42f + (k % 4) * 14f, 140f + (k / 4) * 18f + sin(t * 3f + k) * 2f, 2.2f, acc)
        if (step >= 3) flame(65f, 140f, 18f, t, 0, acc)
        when (step) {
            0 -> label("hot exhaust spins a turbine", 14f, 30f, acc, 17f)
            1 -> label("which spins the compressor", 14f, 30f, acc, 17f)
            2 -> label("more air packed in", 14f, 30f, acc, 17f)
            3 -> label("more fuel can burn", 14f, 30f, acc, 17f)
            4 -> label("more power, smaller engine", 14f, 30f, acc, 17f)
        }
        step
    }

    val catalytic = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 106
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the pipe swelling into the converter; a honeycomb inside
        line(pts(10f, 100f, 100f, 100f, 120f, 70f, 220f, 70f, 240f, 100f, 322f, 100f), ink, w = 2f, frac = intro)
        line(pts(10f, 150f, 100f, 150f, 120f, 180f, 220f, 180f, 240f, 150f, 322f, 150f), ink, w = 2f, frac = intro)
        for (r in 0 until 5) for (c in 0 until 5) line(arc(132f + c * 19f, 84f + r * 21f, 8f, n = 6), if (step == 1) acc else mut, w = 1.1f, alpha = intro, single = true, k = r * 5 + c)
        label("platinum, palladium, rhodium", 100f, 210f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        val ins = listOf("CO", "NOx", "HC")
        val outs = listOf("CO₂", "N₂", "H₂O")
        for (k in 0 until 3) {
            val g = ((t - 1.8f) * .14f + k / 3f) % 1f
            val x = lerpF(10f, 322f, g)
            val y = 112f + k * 12f
            val after = x > 220f
            val inside = x in 120f..220f
            label(if (after) outs[k] else ins[k], x, y + 4f, if (after) acc else ink, 14f, align = 0)
            if (inside && step == 2) dot(x, y - 8f, 6f, acc, .3f + .3f * sin(t * 20f + k))
        }
        when (step) {
            0 -> label("harmful gases in", 14f, 40f, acc, 17f)
            1 -> label("a coated honeycomb", 14f, 40f, acc, 17f)
            2 -> label("reactions on the hot metal", 14f, 40f, acc, 17f)
            3 -> label("out: CO₂, water, nitrogen", 14f, 40f, acc, 17f)
        }
        step
    }

    val tyres = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 107
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val lift = if (step == 4) seg(u, 0f, 1f) * 6f else 0f
        val road = 170f
        val spin = if (t > 1.8f) t * 3f else 0f
        wheel(90f, road - 60f - lift, 60f, spin, ink, intro)
        line(arc(90f, road - 60f - lift, 46f), mut, w = 1.2f, frac = intro)
        line(pts(10f, road, 322f, road), ink, w = 2f, frac = intro)
        fill(rect(66f, road - 3f - lift, 48f, 3f), acc, if (step == 0) 1f else .5f)
        label("contact patch: a hand's size", 160f, road + 30f, if (step == 0) acc else mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // the close-up of rubber and road
        val zx = 240f; val zy = 90f
        line(arc(zx, zy, 60f), ink, w = 1.6f)
        val rough = List(21) { i -> Offset(zx - 54f + i * 5.4f, zy + 16f + (if (i % 2 == 0) 0f else -6f)) }
        line(rough, ink, w = 1.6f, single = true)
        val wet = step >= 2
        val worn = step >= 3
        if (wet) {
            val depth = if (step == 3 || step == 4) 6f else 12f
            line(pts(zx - 54f, zy + 10f, zx + 54f, zy + 10f), acc, w = 1.4f, alpha = .6f, single = true)
            if (step == 4) fill(rect(zx - 50f, zy - 4f, 100f, 14f), acc, .35f)
            if (!worn) for (k in 0 until 3) { line(rect(zx - 40f + k * 30f, zy - 20f - depth, 10f, depth), ink, w = 1.4f, single = true, k = k); val g = (u * 1.2f + k / 3f) % 1f; dot(zx - 35f + k * 30f, zy - 20f - g * depth, 2f, acc) }
        }
        val rubber = rough.map { Offset(it.x, it.y - (if (step == 1) 0f else 4f) - (if (step == 4) 12f else 0f)) }
        line(rubber, if (step == 1) acc else ink, w = 1.8f, single = true)
        when (step) {
            1 -> label("rubber moulds into the road", 14f, 30f, acc, 17f)
            2 -> label("tread channels the water away", 14f, 30f, acc, 17f)
            3 -> label("worn tread can't clear it", 14f, 30f, acc, 17f)
            4 -> label("aquaplaning: it floats", 14f, 30f, acc, 17f)
        }
        step
    }

    val electricCar = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 108
        // two flows of energy, as rivers: what reaches the wheels, what's lost as heat
        val f = seg(t, 1.8f, 4f)
        for ((row, share) in listOf(0 to .33f, 1 to .8f)) {
            val y = 70f + row * 110f
            val col = if (row == 1) acc else mut
            line(rect(14f, y - 24f, 60f, 48f), col, w = 1.8f, frac = intro)
            label(if (row == 0) "petrol" else "battery", 44f, y + 5f, col, 15f, intro, align = 0)
            val wOut = 40f * share
            fill(pts(74f, y - 20f, 74f + 140f * f, y - 20f, 74f + 140f * f, y - 20f + wOut, 74f, y + 20f), col, .5f)
            line(rect(220f, y - 20f, 40f, wOut + 2f), col, w = 1.6f, alpha = f, single = true)
            label("${(share * 100).toInt()}%", 270f, y - 4f, col, 18f, f)
            label("to the wheels", 270f, y + 14f, col, 13f, f)
            // heat drifting off the rest
            if (t > 1.8f) for (k in 0 until (if (row == 0) 4 else 1)) { val g = (t * .5f + k / 4f) % 1f; line(sineLine(110f + k * 24f, 122f + k * 24f, y + 24f - g * 0f + g * 20f, 2f, 1f, t, 6), mut, w = 1.2f, alpha = (1f - g) * f, single = true, k = k + row * 5) }
            if (row == 0) label("most lost as heat", 96f, y + 54f, mut, 14f, f)
        }
        if (t <= 1.8f) -1 else 0
    }

    val hybrid = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 109
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the car with its engine, motor and battery
        line(pts(20f, 170f, 20f, 130f, 70f, 120f, 110f, 80f, 220f, 80f, 260f, 120f, 312f, 130f, 312f, 170f, 20f, 170f), ink, w = 2f, frac = intro)
        val speed = when (step) { 0 -> seg(u, 0f, 2.6f); 1 -> 1f; 2 -> 1f - seg(u, 0f, 2.6f); else -> 0f }
        val sp = if (t > 1.8f) t * 6f * (.1f + speed) else 0f
        wheel(76f, 172f, 22f, sp, ink, intro); wheel(256f, 172f, 22f, sp, ink, intro, 3)
        val eng = Offset(270f, 140f); val mot = Offset(200f, 140f); val bat = Offset(110f, 140f)
        line(rect(eng.x - 18f, eng.y - 14f, 36f, 28f), if (step == 1) acc else ink, w = 1.6f, frac = intro)
        line(arc(mot.x, mot.y, 14f), if (step == 0 || step == 2) acc else ink, w = 1.6f, frac = intro)
        line(rect(bat.x - 26f, bat.y - 10f, 52f, 20f), if (step == 0 || step == 2) acc else ink, w = 1.6f, frac = intro)
        label("engine", eng.x - 16f, 112f, mut, 13f, seg(t, 1.6f, 2f)); label("motor", mot.x - 14f, 112f, mut, 13f, seg(t, 1.6f, 2f)); label("battery", bat.x - 20f, 112f, mut, 13f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        fun flow(path: List<Offset>) { for (k in 0 until 4) { val p = along(path, (t * .7f + k / 4f) % 1f); dot(p.x, p.y, 2.6f, acc) } }
        when (step) {
            0 -> { flow(listOf(bat, mot, Offset(256f, 172f))); label("pulling away: the motor helps", 14f, 30f, acc, 17f) }
            1 -> { flow(listOf(eng, Offset(256f, 172f))); label("cruising: the engine works best", 14f, 30f, acc, 17f) }
            2 -> { flow(listOf(Offset(256f, 172f), mot, bat)); label("braking: recharging the battery", 14f, 30f, acc, 17f) }
            3 -> { label("stopped: engine off", 14f, 30f, acc, 17f); label("z z", eng.x + 20f, eng.y - 20f, mut, 16f) }
        }
        step
    }
}
