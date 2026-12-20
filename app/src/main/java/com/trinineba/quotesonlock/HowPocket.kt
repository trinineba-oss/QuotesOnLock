package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** How things work motion pictures: In your pocket (see HowScenes). */
internal object HowPocket {

    private fun rot(p: List<Offset>, cx: Float, cy: Float, a: Float) = p.map {
        val dx = it.x - cx; val dy = it.y - cy
        Offset(cx + dx * cos(a) - dy * sin(a), cy + dx * sin(a) + dy * cos(a))
    }

    /** A phone: a rounded slab with a small speaker slot. */
    private fun HandPen.phone(x: Float, y: Float, w: Float, h: Float, col: androidx.compose.ui.graphics.Color, frac: Float = 1f, k: Int = 0) {
        line(rect(x, y, w, h), col, w = 1.8f, frac = frac, k = k)
        line(pts(x + w * .35f, y + 5f, x + w * .65f, y + 5f), col, w = 1.2f, frac = frac, single = true)
    }

    val gps = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 71
        val you = Offset(150f, 196f)
        line(arc(166f, 760f, 570f, PF * 1.36f, PF * 1.64f, 24), ink, w = 2.2f, frac = intro)
        phone(you.x - 6f, you.y - 12f, 12f, 20f, acc, intro)
        val sats = listOf(Offset(40f, 40f), Offset(170f, 24f), Offset(292f, 56f))
        sats.forEachIndexed { i, s ->
            line(rect(s.x - 7f, s.y - 5f, 14f, 10f), ink, w = 1.6f, frac = intro, k = i)
            line(pts(s.x - 22f, s.y, s.x - 8f, s.y), ink, w = 1.6f, frac = intro, k = i + 3)
            line(pts(s.x + 8f, s.y, s.x + 22f, s.y), ink, w = 1.6f, frac = intro, k = i + 6)
        }
        if (t <= 1.8f) return@HowScene -1
        // each signal says how far: a circle of that radius, only one point fits all three
        sats.forEachIndexed { i, s ->
            val d = hypot(you.x - s.x, you.y - s.y)
            val f = seg(t, 1.8f + i * 1.2f, 3.2f + i * 1.2f)
            if (f > 0f) {
                val a0 = kotlin.math.atan2(you.y - s.y, you.x - s.x)
                line(arc(s.x, s.y, d * f, a0 - .5f, a0 + .5f, 20), acc, w = 1.4f, alpha = .8f, single = true, k = i)
            }
            // a pulse travelling down
            val g = ((t - 1.8f) * .4f + i / 3f) % 1f
            dot(lerpF(s.x, you.x, g), lerpF(s.y, you.y, g), 2.4f, acc, 1f - g * .4f)
        }
        val fit = seg(t, 5.6f, 6.2f)
        line(arc(you.x, you.y, 14f), acc, w = 2f, alpha = fit, single = true)
        label("you are here", you.x + 22f, you.y - 20f, acc, 17f, fit)
        // the fourth satellite corrects the phone's clock
        label("+1 for the clock", 214f, 120f, mut, 16f, seg(t, 6f, 6.6f))
        0
    }

    val wifi = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 72
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the router, a wall, the phone
        line(rect(20f, 150f, 70f, 30f), if (step <= 1) acc else ink, w = 1.8f, frac = intro)
        line(pts(34f, 150f, 28f, 110f), ink, w = 1.6f, frac = intro)
        line(pts(76f, 150f, 82f, 110f), ink, w = 1.6f, frac = intro)
        label("router", 26f, 202f, mut, 16f, seg(t, 1.6f, 2f))
        phone(262f, 110f, 40f, 72f, if (step >= 3) acc else ink, intro)
        line(pts(296f, 110f, 296f, 96f), if (step == 3) acc else ink, w = 1.6f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0 || step == 4) {
            val bits = "1 0 1 1 0 1"
            if (step == 0) label(bits, 20f, 90f, acc, 20f, seg(u, 0f, .5f))
            else label(bits, 236f, 220f, acc, 20f, seg(u, .3f, .9f))
        }
        // radio waves: the pattern is in their shape
        if (step >= 1 && step <= 3) {
            for (k in 0 until 4) {
                val g = ((t - 1.8f) * .35f + k / 4f) % 1f
                val r = 20f + g * 230f
                line(arc(80f, 110f, r, -.5f, .5f, 14), acc, w = 1.6f, alpha = (1f - g) * (if (step == 2) 1f else .7f), single = true, k = k)
            }
            if (step == 1) label("shaped radio waves", 110f, 40f, acc, 18f)
            if (step == 2) label("at the speed of light", 110f, 40f, acc, 18f)
            if (step == 3) label("the antenna catches them", 90f, 40f, acc, 18f)
        }
        // a wave close-up whose height carries the bits
        if (step == 1) line(sineLine(100f, 240f, 214f, 6f, 8f, -t * 2f, 60).mapIndexed { i, p -> Offset(p.x, 214f + (p.y - 214f) * (if ((i / 15) % 2 == 0) 1f else .4f)) }, acc, w = 1.4f, single = true)
        if (step == 4) label("ones and zeros again", 90f, 40f, acc, 18f)
        step
    }

    val camera = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 73
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a tree, the lens, and the sensor
        line(pts(30f, 170f, 30f, 120f), ink, w = 2f, frac = intro)
        line(arc(30f, 106f, 18f), ink, w = 1.8f, frac = intro)
        line(ellipse(110f, 120f, 8f, 40f), if (step == 0) acc else ink, w = 2f, frac = intro)
        label("lens", 98f, 180f, if (step == 0) acc else mut, 16f, seg(t, 1.6f, 2f))
        line(rect(168f, 90f, 10f, 60f), if (step == 1) acc else ink, w = 1.8f, frac = intro)
        label("sensor", 150f, 170f, if (step == 1) acc else mut, 16f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // light from the tree bent onto the sensor (upside down)
        val rays = listOf(Offset(30f, 90f) to Offset(173f, 140f), Offset(30f, 168f) to Offset(173f, 100f))
        rays.forEachIndexed { i, (a, b) ->
            val mid = Offset(110f, 120f + (if (i == 0) -26f else 26f))
            line(listOf(a, mid, b), acc, w = 1.3f, alpha = if (step == 0) 1f else .4f, single = true, k = i)
        }
        // the close-up: a few photosites filling with electrons
        val zx = 196f; val zy = 30f
        line(pts(178f, 100f, zx, zy + 20f), mut, w = 1f, single = true)
        val bright = listOf(.9f, .3f, .6f, 1f, .15f, .7f)
        val cols = listOf("R", "G", "B", "G", "R", "G")
        for (i in 0 until 6) {
            val cx = zx + (i % 3) * 42f; val cy = zy + (i / 3) * 90f + 20f
            val lit = if (step >= 1) 1f else 0f
            line(rect(cx, cy, 34f, 60f), if (step == 1) acc else ink, w = 1.6f, alpha = lit, single = true, k = i)
            // electrons collect in proportion to the light
            val fillN = when { step < 2 -> 0; step == 2 -> (seg(u, 0f, 2f) * bright[i] * 8f).toInt(); else -> (bright[i] * 8f).toInt() }
            for (e in 0 until fillN) dot(cx + 8f + (e % 3) * 9f, cy + 52f - (e / 3) * 9f, 2.6f, acc, .9f)
            if (step == 2) for (k in 0 until 2) { val g = (u * 1.2f + k * .5f + i * .2f) % 1f; arrow(cx + 17f, cy - 16f + g * 20f, cx + 17f, cy - 6f + g * 20f, acc, (1f - g) * bright[i]) }
            if (step == 3) label("${(bright[i] * 8f).toInt() * 512}", cx + 17f, cy + 76f, acc, 14f, align = 0)
            if (step == 4) { label(cols[i], cx + 17f, cy + 14f, mut, 15f, align = 0); fill(rect(cx + 2f, cy + 62f, 30f, 10f), acc, bright[i]) }
        }
        when (step) {
            0 -> label("light focused", 20f, 230f, acc, 18f)
            1 -> label("millions of photosites", 20f, 230f, acc, 18f)
            2 -> label("light frees electrons", 20f, 230f, acc, 18f)
            3 -> label("counted", 20f, 230f, acc, 18f)
            4 -> label("filters and software: pixels", 20f, 230f, acc, 18f)
        }
        step
    }

    val noiseCancelling = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 74
        // a head with a headphone cup and its little microphone
        line(arc(56f, 124f, 40f), ink, w = 2f, frac = intro)
        line(arc(56f, 124f, 52f, PF * 1.2f, PF * 1.8f, 16), ink, w = 2.4f, frac = intro)
        line(rect(84f, 100f, 18f, 48f), acc, w = 2f, frac = intro)
        dot(106f, 104f, 3.5f, acc, intro)
        label("mic", 88f, 166f, mut, 14f, seg(t, 1.6f, 2f))
        // three waves: the noise, its opposite, the sum
        val ph = if (t > 1.8f) -t * .8f else 0f
        val a = seg(t, 1.8f, 2.6f); val b = seg(t, 2.8f, 3.6f); val c = seg(t, 3.8f, 4.6f)
        line(sineLine(130f, 316f, 50f, 18f, 3f, ph), mut, w = 2f, frac = intro)
        label("noise", 130f, 20f, mut, 16f, seg(t, 1.6f, 2f))
        val inv = sineLine(130f, 316f, 124f, 18f, 3f, ph + .5f)
        for (i in 0 until inv.size - 1 step 2) line(listOf(inv[i], inv[i + 1]), acc, w = 2f, alpha = a, single = true, k = i)
        label("the opposite wave", 130f, 96f, acc, 16f, a)
        line(sineLine(130f, 316f, 200f, 18f * (1f - c), 3f, ph), ink, w = 2f, alpha = b)
        label("what you hear", 130f, 172f, ink, 16f, b)
        label("+", 300f, 92f, mut, 18f, a)
        label("=", 300f, 168f, mut, 18f, b)
        // the noise arriving at the ear
        if (t > 1.8f) for (k in 0 until 3) {
            val g = ((t - 1.8f) * .5f + k / 3f) % 1f
            line(arc(150f - g * 40f, 124f, 14f + g * 10f, PF * .7f, PF * 1.3f, 10), mut, w = 1.3f, alpha = (1f - g) * .8f, single = true, k = k)
        }
        if (t <= 1.8f) -1 else 0
    }

    val battery = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 75
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the cell: graphite layers, the separator, the metal oxide
        line(rect(40f, 70f, 220f, 130f), ink, w = 2f, frac = intro)
        for (k in 0 until 5) line(pts(56f, 86f + k * 24f, 120f, 86f + k * 24f), if (step == 1) acc else ink, w = 1.6f, frac = intro, k = k)
        for (k in 0 until 4) line(sineLine(180f, 244f, 98f + k * 24f, 2.5f, 3f, 0f, 16), ink, w = 1.4f, frac = intro, k = k)
        for (k in 0 until 9) line(pts(150f, 74f + k * 14f, 150f, 82f + k * 14f), mut, w = 1.4f, frac = intro, single = true)
        label("graphite", 52f, 222f, mut, 16f, seg(t, 1.6f, 2f))
        label("metal oxide", 176f, 222f, mut, 16f, seg(t, 1.6f, 2f))
        // the outside wire, through the phone or the charger
        val wire = pts(88f, 70f, 88f, 30f, 212f, 30f, 212f, 70f)
        line(wire, ink, w = 1.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // where each ion sits: in the graphite after charging, in the oxide after use
        val toGraphite = when (step) { 0 -> seg(u, 0f, 2.2f); 1 -> 1f; 2 -> 1f - seg(u, 0f, 2.2f); else -> 0f }
        for (i in 0 until 8) {
            val gx = 66f + (i % 4) * 16f; val gy = 98f + (i / 4) * 48f
            val ox = 192f + (i % 4) * 14f; val oy = 110f + (i / 4) * 48f
            val x = lerpF(ox, gx, toGraphite); val y = lerpF(oy, gy, toGraphite) + sin(t * 3f + i) * 1.5f
            line(arc(x, y, 5f, n = 10), acc, w = 1.5f, single = true, k = i)
            label("+", x, y + 4f, acc, 11f, align = 0)
        }
        // electrons take the long way round
        if (step == 0 || step == 3 || step == 2) {
            val dir = if (step == 0) -1f else 1f
            for (k in 0 until 6) { val g = ((t * .4f * dir + k / 6f) % 1f + 1f) % 1f; val p = along(wire, g); dot(p.x, p.y, 2.4f, ink) }
        }
        when (step) {
            0 -> { line(rect(134f, 14f, 32f, 18f), acc, w = 1.6f); label("charging", 176f, 22f, acc, 17f) }
            1 -> label("energy stored", 230f, 22f, acc, 17f, align = 0)
            2 -> label("ions flow back", 230f, 22f, acc, 17f, align = 0)
            3 -> { line(arc(150f, 30f, 10f), acc, w = 1.8f); dot(150f, 30f, 14f, acc, .25f); label("electrons do the work", 176f, 22f, acc, 16f) }
        }
        step
    }

    val mobileCalls = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 76
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // three masts, joined by cable underground
        val masts = listOf(80f, 176f, 286f)
        masts.forEachIndexed { i, x ->
            line(pts(x - 12f, 150f, x, 70f, x + 12f, 150f), ink, w = 1.8f, frac = intro, k = i)
            line(pts(x - 8f, 120f, x + 8f, 120f), ink, w = 1.2f, frac = intro, single = true)
        }
        val ground = 150f
        line(pts(10f, ground, 322f, ground), mut, w = 1.4f, frac = intro)
        val cable = pts(80f, ground, 80f, 172f, 286f, 172f, 286f, ground)
        line(cable, if (step == 2) acc else mut, w = 1.6f, frac = intro)
        // you (moving in step 3) and your friend
        val you = if (step == 3) lerpF(56f, 150f, seg(u, .2f, 2.2f)) else if (step == 4) 150f else 56f
        phone(you - 7f, 196f, 14f, 24f, if (step == 0 || step == 3) acc else ink, intro)
        phone(300f, 196f, 14f, 24f, if (step == 4) acc else ink, intro, k = 3)
        if (t <= 1.8f) return@HowScene -1
        val near = if (you < 120f) 80f else 176f
        // the radio link to whichever mast is nearest
        if (step >= 1) {
            line(pts(you, 196f, near, 110f), acc, w = 1.4f, alpha = .8f, single = true)
            val g = (t * .8f) % 1f
            dot(lerpF(you, near, g), lerpF(196f, 110f, g), 2.6f, acc)
        }
        if (step >= 2) for (k in 0 until 4) {
            val g = (t * .3f + k / 4f) % 1f
            val p = along(cable, g); dot(p.x, p.y, 2.4f, acc, if (step == 2) 1f else .6f)
        }
        when (step) {
            0 -> { for (k in 0 until 3) { val g = (u + k / 3f) % 1f; line(arc(you, 190f, 8f + g * 16f, PF * 1.2f, PF * 1.8f, 8), acc, w = 1.2f, alpha = 1f - g, single = true, k = k) }; label("voice into data", 14f, 40f, acc, 18f) }
            1 -> label("by radio to the nearest mast", 14f, 40f, acc, 18f)
            2 -> label("cables across the network", 14f, 40f, acc, 18f)
            3 -> label("handed over as you move", 14f, 40f, acc, 18f)
            4 -> { for (k in 0 until 3) { val g = (u + k / 3f) % 1f; line(arc(307f, 190f, 8f + g * 16f, PF * 1.2f, PF * 1.8f, 8), acc, w = 1.2f, alpha = 1f - g, single = true, k = k) }; label("sound again", 14f, 40f, acc, 18f) }
        }
        step
    }

    val fingerprint = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 77
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the print: loops with a few breaks and splits
        val cx = 84f; val cy = 124f
        for (k in 0 until 7) {
            val rx = 12f + k * 9f; val ry = 18f + k * 12f
            val gap = if (k % 3 == 1) .5f else 0f
            line(ellipse(cx, cy, rx, ry, PF * (.15f + gap), PF * 2.05f, 30), ink, w = 1.6f, frac = intro, k = k)
        }
        val minutiae = listOf(Offset(cx + 20f, cy - 30f), Offset(cx - 38f, cy + 40f), Offset(cx + 44f, cy + 34f), Offset(cx - 16f, cy - 60f))
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> {
                // in section: ridges touch, valleys don't
                line(pts(180f, 150f, 316f, 150f), acc, w = 2.4f)
                val skin = List(31) { i -> val x = 180f + i * 136f / 30f; Offset(x, 132f + 10f * kotlin.math.abs(sin(i * .5f + t * .2f))) }
                line(skin, ink, w = 2f)
                label("ridges touch", 190f, 190f, acc, 17f)
                label("valleys don't", 190f, 212f, mut, 17f)
            }
            1 -> {
                for (r in 0 until 5) for (c in 0 until 6) {
                    val on = sin(c * 1.4f + r * .8f) > 0f
                    val f = seg(u, (r * 6 + c) * .04f, (r * 6 + c) * .04f + .3f)
                    line(rect(190f + c * 20f, 70f + r * 20f, 16f, 16f), mut, w = 1f, alpha = f, single = true, k = r * 6 + c)
                    if (on) fill(rect(192f + c * 20f, 72f + r * 20f, 12f, 12f), acc, f * .7f)
                }
                label("cells measure each spot", 180f, 196f, acc, 17f)
            }
            2 -> {
                minutiae.forEachIndexed { i, m -> line(arc(m.x, m.y, 8f), acc, w = 2f, alpha = seg(u, i * .4f, i * .4f + .4f)) }
                label("ridge ends", 190f, 100f, acc, 17f)
                label("and splits", 190f, 122f, acc, 17f)
            }
            3 -> {
                line(rect(200f, 70f, 100f, 100f), ink, w = 1.8f)
                label("secure chip", 206f, 190f, mut, 16f)
                val m = seg(u, 0f, 1.6f)
                minutiae.forEachIndexed { i, p ->
                    val tx = 220f + (p.x - cx + 50f) * .6f; val ty = 84f + (p.y - cy + 70f) * .5f
                    dot(tx, ty, 3f, ink)
                    dot(lerpF(p.x, tx, m), lerpF(p.y, ty, m), 3f, acc)
                    if (m >= 1f) line(arc(tx, ty, 7f), acc, w = 1.4f, single = true, k = i)
                }
            }
            4 -> {
                // a padlock opening
                val open = seg(u, .2f, .8f)
                line(rect(224f, 110f, 56f, 46f), acc, w = 2f)
                line(arc(252f, 110f - open * 12f, 18f, PF, 2 * PF, 14).let { it + listOf(Offset(270f, 110f - open * 12f)) }, acc, w = 2f)
                label("unlocked", 222f, 190f, acc, 18f, open)
            }
        }
        step
    }

    val quartzWatch = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 78
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the battery, the tuning fork crystal, the chip, the watch face
        line(arc(38f, 70f, 20f), if (step == 0) acc else ink, w = 1.8f, frac = intro)
        label("+", 32f, 76f, ink, 16f, seg(t, 1.6f, 2f))
        val ring = if (t > 1.8f && step >= 1) sin(t * 40f) * (if (step == 1 || step == 2) 3f else 1.5f) else 0f
        val forkCol = if (step == 1 || step == 2) acc else ink
        line(pts(84f - ring, 30f, 84f, 90f, 104f, 90f, 104f + ring, 30f), forkCol, w = 2f, frac = intro)
        line(pts(94f, 90f, 94f, 110f), forkCol, w = 2f, frac = intro)
        label("quartz", 74f, 130f, if (step == 1 || step == 2) acc else mut, 16f, seg(t, 1.6f, 2f))
        line(pts(58f, 70f, 80f, 70f), ink, w = 1.2f, frac = intro)
        line(rect(140f, 50f, 50f, 40f), if (step == 3) acc else ink, w = 1.8f, frac = intro)
        for (k in 0 until 4) { line(pts(146f + k * 12f, 50f, 146f + k * 12f, 42f), ink, w = 1.2f, frac = intro, single = true); line(pts(146f + k * 12f, 90f, 146f + k * 12f, 98f), ink, w = 1.2f, frac = intro, single = true) }
        line(pts(108f, 70f, 140f, 70f), ink, w = 1.2f, frac = intro)
        label("chip", 150f, 116f, if (step == 3) acc else mut, 16f, seg(t, 1.6f, 2f))
        val fx = 262f; val fy = 120f
        line(arc(fx, fy, 50f), ink, w = 2f, frac = intro)
        for (k in 0 until 12) { val a = k / 12f * 2 * PF; line(pts(fx + cos(a) * 44f, fy + sin(a) * 44f, fx + cos(a) * 48f, fy + sin(a) * 48f), mut, w = 1.2f, frac = intro, single = true) }
        line(pts(190f, 70f, 212f, 90f), ink, w = 1.2f, frac = intro)
        // the second hand jumps once a second
        val sec = if (t > 1.8f) kotlin.math.floor(t).toInt() else 0
        val a = -PF / 2 + sec / 60f * 2 * PF
        line(pts(fx, fy, fx + cos(a) * 40f, fy + sin(a) * 40f), if (step == 4) acc else ink, w = 1.6f, single = true)
        line(pts(fx, fy, fx + 24f, fy - 14f), ink, w = 2.4f, frac = intro)
        dot(fx, fy, 3f, ink, intro)
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { val p = (u * 1.5f) % 1f; dot(lerpF(58f, 80f, p), 70f, 2.6f, acc); label("current to the crystal", 14f, 214f, acc, 18f) }
            1 -> label("the crystal rings", 14f, 214f, acc, 18f)
            2 -> label("32,768 times a second", 14f, 214f, acc, 20f)
            3 -> {
                val n = (seg(u, 0f, 2.2f) * 15f).toInt()
                label(String.format(java.util.Locale.US, "%,d", 32768 shr n), 14f, 214f, acc, 20f)
                label("halved $n times", 120f, 214f, mut, 16f)
            }
            4 -> label("one tick a second", 14f, 214f, acc, 18f)
        }
        step
    }

    val accelerometer = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 79
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the phone tilts over in step 1 and stays turned
        val tilt = when { step < 1 -> 0f; step == 1 -> seg(u, 0f, 1.2f); else -> 1f } * PF / 2
        val pcx = 66f; val pcy = 126f
        val body = rot(rect(pcx - 30f, pcy - 56f, 60f, 112f), pcx, pcy, -tilt)
        line(body, ink, w = 2f, frac = intro)
        // the text on screen: turns the right way up in step 4
        val textA = if (step == 4) -tilt + PF / 2 * seg(u, .2f, .8f) else -tilt
        for (k in 0 until 3) line(rot(pts(pcx - 18f, pcy - 20f + k * 12f, pcx + 18f - k * 6f, pcy - 20f + k * 12f), pcx, pcy, textA), if (step == 4) acc else mut, w = 1.6f, alpha = intro, single = true, k = k)
        // the close-up: a weight on springs between fixed plates
        val zx = 230f; val zy = 116f
        line(rect(zx - 70f, zy - 70f, 140f, 140f), ink, w = 1.6f, frac = intro)
        val shift = (when { step < 1 -> 0f; step == 1 -> seg(u, 0f, 1.2f); else -> 1f }) * 18f
        val mx = zx + shift
        line(rect(mx - 24f, zy - 24f, 48f, 48f), if (step == 0 || step == 1) acc else ink, w = 2f, frac = intro)
        line(zig(zx - 70f, zy, mx - 24f, zy, 4, 6f), ink, w = 1.4f, frac = intro)
        line(zig(mx + 24f, zy, zx + 70f, zy, 4, 6f), ink, w = 1.4f, frac = intro)
        // comb plates: the moving ones on the weight, the fixed ones on the frame
        for (k in 0 until 3) {
            val y = zy - 60f + k * 8f
            line(pts(mx - 10f, zy - 24f, mx - 10f, y + 6f), if (step == 2) acc else ink, w = 1.4f, frac = intro, single = true, k = k)
        }
        line(pts(zx - 22f, zy - 70f, zx - 22f, zy - 34f), ink, w = 1.4f, frac = intro)
        line(pts(zx + 2f, zy - 70f, zx + 2f, zy - 34f), ink, w = 1.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> label("a weight on springs", 160f, 230f, acc, 17f)
            1 -> { arrow(mx, zy + 40f, mx + 16f, zy + 40f, acc); label("gravity pulls it aside", 160f, 230f, acc, 17f) }
            2 -> label("the gap changes", 160f, 230f, acc, 17f)
            3 -> {
                for (k in 0 until 4) { val g = (u * .8f + k / 4f) % 1f; dot(lerpF(mx - 10f, zx + 2f, g), zy - 50f, 2.2f, acc) }
                label("the chip reads the charge", 150f, 230f, acc, 17f)
            }
            4 -> label("right way up", 160f, 230f, acc, 17f)
        }
        step
    }
}
