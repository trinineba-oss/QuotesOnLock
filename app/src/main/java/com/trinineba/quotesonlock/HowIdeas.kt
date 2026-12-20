package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** Great Ideas motion pictures: the sky, the Earth and life (see HowScenes). */
internal object HowIdeas {

    /** The Sun: a circle with short rays. */
    private fun HandPen.sun(x: Float, y: Float, r: Float, t: Float, frac: Float = 1f) {
        line(arc(x, y, r, n = 20), acc, w = 2f, frac = frac)
        for (k in 0 until 10) {
            val a = k / 10f * 2 * PF + t * .2f
            line(pts(x + cos(a) * (r + 4f), y + sin(a) * (r + 4f), x + cos(a) * (r + 10f), y + sin(a) * (r + 10f)), acc, w = 1.4f, frac = frac, single = true, k = k)
        }
    }

    val kepler = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 201
        val cx = 166f; val cy = 125f; val a = 130f; val b = 82f
        val c = sqrt(a * a - b * b)
        val fx = cx - c
        line(ellipse(cx, cy, a, b, n = 48), ink, w = 1.6f, frac = intro)
        sun(fx, cy, 12f, t, intro)
        if (t <= 1.8f) return@HowScene -1
        // The planet's angle from the ellipse's centre, stepped so its speed follows Kepler's second law.
        fun pos(e: Float): Offset = Offset(cx + a * cos(e), cy + b * sin(e))
        val period = 6f
        val m = ((t - 1.8f) / period % 1f) * 2 * PF
        var e = m
        repeat(8) { e = m + (c / a) * sin(e) }
        val p = pos(e + PF)
        // the swept area over the last stretch
        val trail = List(12) { k -> val mm = m - k * .05f; var ee = mm; repeat(8) { ee = mm + (c / a) * sin(ee) }; pos(ee + PF) }
        fill(listOf(Offset(fx, cy)) + trail, acc, .22f)
        dot(p.x, p.y, 6f, ink)
        val near = abs(p.x - fx) < 60f && p.x < cx
        label(if (near) "near the Sun: fast" else "far away: slow", 14f, 26f, acc, 17f)
        label("equal areas in equal times", 14f, 240f, mut, 15f)
        0
    }

    val spacetime = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 202
        val c = Offset(166f, 120f)
        val dip = 44f * intro
        // a grid sheet, sagging round the mass
        for (i in 0 until 9) {
            val y0 = 60f + i * 16f
            line(List(33) { k -> val x = 20f + k * 9.2f; val d = (x - c.x) / 70f; val e = (y0 - c.y) / 40f; Offset(x, y0 + dip * exp(-(d * d + e * e))) }, mut, w = 1.1f, frac = intro, single = true, k = i)
        }
        for (j in 0 until 11) {
            val x0 = 26f + j * 28f
            line(List(20) { k -> val y = 60f + k * 6.7f; val d = (x0 - c.x) / 70f; val e = (y - c.y) / 40f; Offset(x0, y + dip * exp(-(d * d + e * e))) }, mut, w = 1.1f, frac = intro, single = true, k = j + 10)
        }
        dot(c.x, c.y + dip - 6f, 14f, acc, intro)
        if (t <= 1.8f) return@HowScene -1
        val a = (t - 1.8f) * 1.2f
        val p = Offset(c.x + cos(a) * 92f, c.y + sin(a) * 30f + 22f)
        dot(p.x, p.y, 5f, ink)
        line(ellipse(c.x, c.y + 22f, 92f, 30f, n = 40), ink, w = 1f, alpha = .4f, single = true)
        label("a planet follows the curve", 14f, 34f, acc, 17f)
        0
    }

    val plates = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 203
        val push = if (t > 1.8f) ((t - 1.8f) % 8f) / 8f else 0f
        val gap = 20f * push
        // India's plate pushing into Asia; the crumpled edge rises
        val h = 16f + 46f * push
        line(pts(14f, 170f, 150f + gap, 170f), ink, w = 2f, frac = intro)
        line(pts(150f + gap, 170f, 166f + gap * .5f, 170f - h * .5f, 180f, 170f - h, 196f, 170f - h * .7f, 214f, 160f, 318f, 160f), ink, w = 2f, frac = intro)
        hatch(14f, 172f, 150f + gap, 40f, gap = 8f, col = acc, alpha = .5f, frac = intro)
        hatch(170f, 162f, 148f, 48f, gap = 8f, col = mut, alpha = .5f, frac = intro)
        label("India", 40f, 200f, acc, 17f, intro)
        label("Asia", 250f, 196f, mut, 17f, intro)
        if (t <= 1.8f) return@HowScene -1
        for (k in 0 until 3) { val g = (t * .6f + k / 3f) % 1f; arrow(40f + g * 60f, 150f, 60f + g * 60f, 150f, acc, 1f - g) }
        label("the Himalayas rise", 140f, 170f - h - 14f, acc, 16f)
        label("about 5 cm a year", 14f, 240f, mut, 15f)
        0
    }

    val doubleSlit = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 204
        line(pts(40f, 120f, 70f, 120f), ink, w = 2f, frac = intro)
        label("one at a time", 14f, 100f, mut, 14f, intro)
        line(pts(130f, 30f, 130f, 100f), ink, w = 2.4f, frac = intro)
        line(pts(130f, 110f, 130f, 130f), ink, w = 2.4f, frac = intro)
        line(pts(130f, 140f, 130f, 210f), ink, w = 2.4f, frac = intro)
        line(pts(290f, 30f, 290f, 210f), ink, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val u = t - 1.8f
        // waves spreading from both slits
        for (s in listOf(105f, 135f)) for (k in 0 until 4) {
            val r = ((u * 40f + k * 40f) % 160f)
            line(arc(130f, s, r, -PF / 2.4f, PF / 2.4f, 16), acc, w = 1.1f, alpha = (1f - r / 160f) * .7f, single = true, k = k)
        }
        // hits land, building up bands
        val n = ((u * 12f).toInt()).coerceAtMost(220)
        for (i in 0 until n) {
            val h = ((i * 2654435761L) % 1000L) / 1000f
            val g = ((i * 40503L) % 997L) / 997f
            // sample a banded distribution
            val y = 120f + (h - .5f) * 170f
            val w = cos((y - 120f) / 170f * 5f * PF).let { it * it }
            if (g < w) dot(292f + ((i * 7) % 12), y, 1.6f, ink)
        }
        label("bands build up, as if each went through both", 14f, 240f, acc, 15f)
        0
    }

    val photosynthesis = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 205
        // a leaf
        val leaf = List(31) { i -> val s = i / 30f * 2 * PF; Offset(166f + cos(s) * 90f, 140f + sin(s) * 40f * (1f - .3f * cos(s))) }
        line(leaf, ink, w = 2f, frac = intro)
        line(pts(76f, 140f, 256f, 140f), mut, w = 1.2f, frac = intro)
        sun(40f, 40f, 14f, t, intro)
        if (t <= 1.8f) return@HowScene -1
        val u = (t - 1.8f) % 3f / 3f
        for (k in 0 until 3) line(pts(56f, 56f, 56f + (100f + k * 20f) * u, 56f + 60f * u), acc, w = 1.4f, alpha = 1f - u * .5f, single = true, k = k)
        // water up from below, CO2 in from the right
        dot(166f, lerpF(230f, 150f, u), 3f, ink); label("water", 176f, 228f, mut, 14f)
        dot(lerpF(320f, 230f, u), 120f, 3f, mut); dot(lerpF(328f, 238f, u), 126f, 3f, mut); label("carbon dioxide", 230f, 96f, mut, 14f)
        // sugar stays, oxygen leaves
        dot(130f, 146f, 4f, acc, seg(u, .5f, .8f)); label("sugar", 110f, 168f, acc, 15f)
        dot(lerpF(200f, 240f, u), lerpF(130f, 40f, u), 3f, acc, seg(u, .3f, .5f)); label("oxygen", 250f, 40f, acc, 15f)
        0
    }

    val starsShine = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 206
        val step = HowScenes.stepOf(t, 1.8f, 3f, 3)
        val u = HowScenes.inStep(t, 1.8f, 3f)
        val c = Offset(166f, 120f)
        line(arc(c.x, c.y, 96f, n = 40), ink, w = 2f, frac = intro)
        line(arc(c.x, c.y, 40f, n = 24), if (step == 0) acc else mut, w = 1.4f, frac = intro)
        label("core", c.x - 14f, c.y + 60f, mut, 14f, intro)
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> for (k in 0 until 6) { val a = k * 1.1f + u * .6f; dot(c.x + cos(a) * 26f, c.y + sin(a) * 22f, 3f, acc) }
            1 -> {
                val g = seg(u, 0f, 1.8f)
                dot(c.x - 20f + 18f * g, c.y, 3.4f, acc); dot(c.x + 20f - 18f * g, c.y, 3.4f, acc)
                for (k in 0 until 4) { val a = k * PF / 2 + PF / 4; arrow(c.x + cos(a) * 80f, c.y + sin(a) * 80f, c.x + cos(a) * 50f, c.y + sin(a) * 50f, mut) }
            }
            2 -> {
                dot(c.x, c.y, 5f, ink)
                for (k in 0 until 12) { val a = k / 12f * 2 * PF; val r = 44f + ((u * 50f + k * 9f) % 110f); line(pts(c.x + cos(a) * r, c.y + sin(a) * r, c.x + cos(a) * (r + 10f), c.y + sin(a) * (r + 10f)), acc, w = 1.6f, alpha = 1f - (r - 44f) / 110f, single = true, k = k) }
            }
        }
        label(listOf("hydrogen in the core", "squeezed and heated: fusion", "helium, plus light and heat")[step], 14f, 240f, acc, 17f)
        step
    }

    val goldilocks = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 207
        sun(30f, 125f, 18f, t, intro)
        fill(arc(30f, 125f, 135f, -.5f, .5f, 20) + arc(30f, 125f, 100f, .5f, -.5f, 20), acc, .15f * intro)
        for (r in listOf(66f, 118f, 196f)) line(arc(30f, 125f, r, -.5f, .5f, 24), mut, w = 1.1f, frac = intro, single = true, k = r.toInt())
        if (t <= 1.8f) return@HowScene -1
        val names = listOf("too hot: water boils away", "just right: liquid water", "too cold: it freezes")
        val i = HowScenes.stepOf(t, 1.8f, 2.4f, 3)
        val r = listOf(66f, 118f, 196f)
        r.forEachIndexed { k, rr ->
            val a = -.42f + (t * .1f + k * .37f) % .84f
            val p = Offset(30f + cos(a) * rr, 125f + sin(a) * rr)
            dot(p.x, p.y, 6f, if (k == i) acc else ink)
            if (k == 2) for (s in 0 until 4) dot(p.x - 8f + s * 5f, p.y - 10f, 1.4f, mut)
            if (k == 0) for (s in 0 until 3) { val g = (t + s / 3f) % 1f; dot(p.x, p.y - 8f - g * 14f, 1.4f, mut, 1f - g) }
        }
        label(names[i], 318f, 26f, acc, 17f, align = 1)
        0
    }

    val deepTime = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 208
        val x0 = 20f; val x1 = 312f
        line(pts(x0, 130f, x1, 130f), ink, w = 2f, frac = intro)
        label("the Earth's 4.5 billion years", 14f, 40f, mut, 16f, intro)
        if (t <= 1.8f) return@HowScene -1
        val g = seg(t, 1.8f, 7f)
        val parts = listOf("before life" to .15f, "single cells" to .72f, "plants and animals" to .129f, "humans" to .001f)
        var x = x0
        parts.forEachIndexed { k, (name, f) ->
            val w = (x1 - x0) * f
            val shown = ((g * (x1 - x0)) - (x - x0)).coerceIn(0f, w)
            if (shown > 0f) {
                fill(rect(x, 116f, shown, 28f), if (k == 3) acc else if (k == 2) ink else mut, if (k == 3) 1f else .35f)
                if (k < 2 && shown >= w * .9f) label(name, x + 2f, if (k % 2 == 0) 104f else 166f, mut, 13f)
                if (k == 2 && shown >= w * .9f) label(name, x1, 166f, mut, 13f, align = 1)
            }
            x += w
        }
        if (g >= 1f) {
            line(pts(x1, 112f, x1, 90f), acc, w = 1.4f, single = true)
            label("humans: a sliver at the end", x1, 82f, acc, 16f, align = 1)
        }
        0
    }

    val cosmicCalendar = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 209
        // a year of twelve month boxes; the last zooms to the last minutes
        for (m in 0 until 12) line(rect(14f + (m % 6) * 51f, 40f + (m / 6) * 46f, 46f, 40f), mut, w = 1.2f, frac = intro, k = m)
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").forEachIndexed { m, s -> label(s, 20f + (m % 6) * 51f, 58f + (m / 6) * 46f, mut, 12f, intro) }
        if (t <= 1.8f) return@HowScene -1
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val marks = listOf(0 to "1 Jan: the Big Bang", 8 to "early Sep: the Sun and Earth", 8 to "late Sep: first life", 11 to "31 Dec, 11:59 pm: all of us")
        val (m, txt) = marks[step]
        fill(rect(14f + (m % 6) * 51f, 40f + (m / 6) * 46f, 46f, 40f), acc, .35f)
        if (step == 3) {
            line(rect(60f, 150f, 210f, 60f), ink, w = 1.6f, single = true)
            line(pts(60f, 180f, 270f, 180f), mut, w = 1f, single = true)
            fill(rect(266f, 152f, 3f, 56f), acc, 1f)
            label("the last hour of the year", 70f, 168f, mut, 13f)
        }
        label(txt, 14f, 236f, acc, 17f)
        0
    }

    val eratosthenes = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 210
        val c = Offset(166f, 250f)
        line(arc(c.x, c.y, 170f, -PF * .78f, -PF * .22f, 30), ink, w = 2f, frac = intro)
        val aS = -PF / 2 + .2f; val aA = -PF / 2 - .2f
        val s = Offset(c.x + cos(aS) * 170f, c.y + sin(aS) * 170f)
        val a = Offset(c.x + cos(aA) * 170f, c.y + sin(aA) * 170f)
        // the well at Syene, the stick at Alexandria
        line(pts(s.x - 4f, s.y, s.x - 4f, s.y + 14f, s.x + 4f, s.y + 14f, s.x + 4f, s.y), ink, w = 1.6f, frac = intro)
        line(listOf(a, Offset(a.x + cos(aA) * 26f, a.y + sin(aA) * 26f)), ink, w = 2f, frac = intro)
        label("Syene", s.x + 6f, s.y + 24f, mut, 14f, intro)
        label("Alexandria", a.x - 84f, a.y - 4f, mut, 14f, intro)
        if (t <= 1.8f) return@HowScene -1
        // parallel sunlight
        for (k in 0 until 5) line(pts(60f + k * 50f, 10f, 60f + k * 50f, 60f), acc, w = 1.2f, alpha = .7f, single = true, k = k)
        val g = seg(t, 2.2f, 3.6f)
        line(pts(s.x, 20f, s.x, s.y + 12f * g), acc, w = 1.8f, single = true)
        line(pts(a.x + cos(aA) * 26f, 20f, a.x + cos(aA) * 26f, a.y + sin(aA) * 26f), acc, w = 1.4f, alpha = g, single = true)
        // the shadow
        line(pts(a.x, a.y, a.x + cos(aA + PF / 2) * 12f * g, a.y + sin(aA + PF / 2) * 12f * g), ink, w = 3f, alpha = .8f, single = true)
        val h = seg(t, 4.5f, 6f)
        line(listOf(c, s), mut, w = 1f, frac = h, single = true)
        line(listOf(c, a), mut, w = 1f, frac = h, single = true)
        label(if (h > .5f) "about 7°: a fiftieth of the circle" else "straight down a well; a short shadow", 14f, 236f, acc, 16f)
        0
    }

    val blackHole = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 211
        val c = Offset(166f, 120f)
        line(arc(c.x, c.y, 58f, n = 30), acc, w = 1.4f, frac = intro)
        label("event horizon", c.x + 50f, c.y - 56f, acc, 14f, intro)
        if (t <= 1.8f) { fill(arc(c.x, c.y, 34f, n = 24), androidx.compose.ui.graphics.Color.Black, .9f * intro); line(arc(c.x, c.y, 34f, n = 24), ink, w = 1.6f, frac = intro); return@HowScene -1 }
        // light rays: far ones bend and escape, near ones spiral in
        for (k in 0 until 4) {
            val y0 = c.y - 100f + k * 24f
            val g = ((t - 1.8f) * .35f + k * .15f) % 1f
            val inside = k >= 2
            val path = if (!inside) List(20) { i -> val x = 10f + i * 16f; val d = (x - c.x) / 60f; Offset(x, y0 + 16f * (3 - k) * exp(-d * d) * .6f) }
            else List(20) { i -> val f = i / 19f; val r = lerpF(90f, 24f, f); val ang = PF * .8f + (k - 2) * .5f + f * 3.4f; Offset(c.x + cos(ang) * r, c.y + sin(ang) * r * .8f) }
            line(path, if (inside) acc else mut, w = 1.3f, frac = g, single = true, k = k)
            val p = along(path, g); dot(p.x, p.y, 2.4f, if (inside) acc else ink)
        }
        fill(arc(c.x, c.y, 34f, n = 24), androidx.compose.ui.graphics.Color.Black, .9f)
        line(arc(c.x, c.y, 34f, n = 24), ink, w = 1.6f, single = true)
        label("inside, every path leads inward", 14f, 236f, acc, 17f)
        0
    }

    val heliocentrism = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 212
        val c = Offset(166f, 124f)
        sun(c.x, c.y, 14f, t, intro)
        val radii = listOf(36f, 58f, 82f, 112f)
        radii.forEachIndexed { k, r -> line(ellipse(c.x, c.y, r * 1.3f, r * .8f, n = 40), mut, w = 1f, frac = intro, single = true, k = k) }
        if (t <= 1.8f) return@HowScene -1
        radii.forEachIndexed { k, r ->
            val a = (t - 1.8f) * (1.6f / (k + 1)) + k
            val p = Offset(c.x + cos(a) * r * 1.3f, c.y + sin(a) * r * .8f)
            dot(p.x, p.y, if (k == 2) 5.5f else 4f, if (k == 2) acc else ink)
            if (k == 2) label("Earth", p.x + 8f, p.y - 8f, acc, 14f)
        }
        label("the Sun at the centre; the Earth one planet among others", 14f, 240f, mut, 14f)
        0
    }

    val doubleHelix = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 213
        val ph = if (t > 1.8f) (t - 1.8f) * 1.2f else 0f
        val a = List(60) { i -> val x = 20f + i * 5f; Offset(x, 120f + 50f * sin(x / 30f + ph)) }
        val b = List(60) { i -> val x = 20f + i * 5f; Offset(x, 120f - 50f * sin(x / 30f + ph)) }
        line(a, ink, w = 2f, frac = intro, single = true)
        line(b, acc, w = 2f, frac = intro, single = true, k = 1)
        val pairs = listOf("A" to "T", "C" to "G", "T" to "A", "G" to "C")
        for (k in 0 until 14) {
            val x = 28f + k * 21f
            val y1 = 120f + 50f * sin(x / 30f + ph); val y2 = 120f - 50f * sin(x / 30f + ph)
            line(pts(x, y1, x, y2), mut, w = 1.2f, alpha = intro * .8f, single = true, k = k)
            if (t > 1.8f && abs(y1 - y2) > 50f && k % 3 == 0) {
                val (p, q) = pairs[k % 4]
                label(p, x - 4f, (y1 + y2) / 2f - 6f, ink, 12f); label(q, x - 4f, (y1 + y2) / 2f + 12f, acc, 12f)
            }
        }
        if (t <= 1.8f) return@HowScene -1
        label("A pairs with T, C with G", 14f, 240f, acc, 16f)
        0
    }

    val massExtinctions = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 214
        val names = listOf("Ordovician", "Devonian", "Permian", "Triassic", "Cretaceous")
        val lost = listOf(.85f, .75f, .95f, .8f, .76f)
        line(pts(20f, 200f, 312f, 200f), ink, w = 1.6f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val step = HowScenes.stepOf(t, 1.8f, 1.6f, 5)
        names.forEachIndexed { k, n ->
            val x = 34f + k * 58f
            val done = k < step || (t - 1.8f) > 8f * 1.6f / 5f * 5f
            val g = if (k == step) seg(HowScenes.inStep(t, 1.8f, 1.6f), 0f, 1f) else if (k < step) 1f else 0f
            line(pts(x, 200f, x, 200f - 150f), mut, w = 1f, alpha = .3f, single = true, k = k)
            fill(rect(x - 14f, 200f - 150f * lost[k] * g, 28f, 150f * lost[k] * g), if (k == 2) acc else ink, if (k == 2) .8f else .4f)
            label(n.take(4), x - 14f, 218f, mut, 12f)
            if (g >= 1f) label("${(lost[k] * 100).toInt()}%", x - 12f, 200f - 150f * lost[k] - 8f, if (k == 2) acc else ink, 13f)
        }
        label("species lost; the Permian, the worst", 14f, 26f, acc, 16f)
        0
    }

    val entropy = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 215
        line(rect(30f, 40f, 272f, 160f), ink, w = 2f, frac = intro)
        val u = if (t > 1.8f) ((t - 1.8f) % 10f) / 10f else 0f
        val wall = u < .08f
        if (wall || t <= 1.8f) line(pts(166f, 40f, 166f, 200f), ink, w = 1.6f, frac = intro)
        for (i in 0 until 40) {
            val left = i < 20
            val hx = ((i * 73) % 120) / 120f; val hy = ((i * 37) % 140) / 140f
            val sx = if (left) 40f + hx * 116f else 176f + hx * 116f
            fun rnd(n: Float) = (sin(n) * 43758.547f).let { it - kotlin.math.floor(it) }
            val tx = 40f + rnd(i * 12.9898f) * 252f
            val ty = 50f + rnd(i * 78.233f) * 140f
            val g = seg(u, .1f, .9f)
            val x = lerpF(sx, tx, g) + sin(t * 3f + i) * 2f
            val y = lerpF(50f + hy * 140f, ty, g) + cos(t * 3f + i) * 2f
            dot(x, y, 3f, if (left) acc else ink, intro)
        }
        if (t <= 1.8f) return@HowScene -1
        label(if (u < .3f) "tidy: few ways to be like this" else "mixed: far more ways", 14f, 236f, acc, 16f)
        0
    }

    val homeostasis = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 216
        val step = HowScenes.stepOf(t, 1.8f, 2.2f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.2f)
        // a thermometer and a figure
        line(pts(60f, 40f, 60f, 180f), ink, w = 2f, frac = intro)
        line(arc(60f, 192f, 12f), ink, w = 2f, frac = intro)
        line(pts(66f, 110f, 76f, 110f), mut, w = 1.2f, frac = intro)
        label("37°", 80f, 114f, mut, 14f, intro)
        line(arc(210f, 70f, 16f), ink, w = 2f, frac = intro)
        line(pts(210f, 86f, 210f, 150f, 190f, 200f), ink, w = 2f, frac = intro)
        line(pts(210f, 150f, 230f, 200f), ink, w = 2f, frac = intro)
        line(pts(180f, 106f, 240f, 106f), ink, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val level = when (step) { 0 -> 110f - 40f * seg(u, 0f, 1f); 1, 2 -> 70f; 3 -> 70f + 40f * seg(u, 0f, 1.6f); else -> 110f }
        fill(rect(57f, level, 6f, 184f - level), if (step == 4) ink else acc, .8f)
        if (step == 0) { for (k in 0 until 3) { val g = (u + k / 3f) % 1f; line(sineLine(250f, 270f, 60f + k * 20f - g * 10f, 2f, 1f, t, 6), acc, w = 1.3f, alpha = 1f - g, single = true, k = k) } }
        if (step == 1) line(arc(210f, 70f, 22f), acc, w = 1.6f, alpha = .5f + .5f * sin(u * 8f), single = true)
        if (step == 2 || step == 3) for (k in 0 until 4) { val g = (u * .8f + k / 4f) % 1f; dot(196f + k * 9f, 86f + g * 60f, 2f, acc) }
        label(listOf("too hot", "the body notices", "you sweat", "you cool down", "back to normal")[step], 120f, 236f, acc, 17f)
        step
    }
}
