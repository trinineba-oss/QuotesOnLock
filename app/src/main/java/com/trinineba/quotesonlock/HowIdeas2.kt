package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Great Ideas motion pictures: numbers, chance, people and stories (see HowScenes). */
internal object HowIdeas2 {

    /** Kinder and harsher outcomes, readable on the dark card. */
    private val good = androidx.compose.ui.graphics.Color(0xFF7CC4A4)
    private val bad = androidx.compose.ui.graphics.Color(0xFFE08A70)

    /** A steady pseudo-random number in 0..1 for [n]. */
    private fun rnd(n: Float): Float = (sin(n) * 43758.547f).let { it - floor(it) }

    /** Axes for a chart: x from 30 to 310, y from 200 up to 40. */
    private fun HandPen.axes(intro: Float, left: String, right: String) {
        line(pts(30f, 40f, 30f, 200f, 310f, 200f), mut, w = 1.4f, frac = intro)
        label(left, 30f, 222f, mut, 13f, intro)
        label(right, 310f, 222f, mut, 13f, intro, align = 1)
    }

    private fun px(x: Float) = 30f + x * 280f
    private fun py(y: Float) = 200f - y * 160f

    // ---- Numbers ----

    val exponential = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 301
        // a pond, and lily pads doubling day by day
        line(ellipse(166f, 120f, 140f, 80f, n = 40), ink, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val day = 1 + ((t - 1.8f) / .4f).toInt() % 34
        val d = day.coerceAtMost(30)
        val cover = 2f.pow(d - 30)
        val n = (cover * 400).toInt().coerceAtLeast(1)
        for (i in 0 until n) {
            val a = rnd(i * 3.1f) * 2 * PF; val r = sqrt(rnd(i * 7.7f))
            dot(166f + cos(a) * 132f * r, 120f + sin(a) * 74f * r, 5f, acc, .8f)
        }
        label("day $d", 14f, 26f, ink, 18f)
        label(if (d == 29) "half covered" else if (d >= 30) "all of it, a day later" else if (d < 25) "hardly anything yet" else "", 318f, 26f, acc, 17f, align = 1)
        0
    }

    val fibonacci = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 302
        val fib = listOf(1, 1, 2, 3, 5, 8, 13)
        val s = 9f
        val ox = 135f; val oy = 64f
        // squares in the usual spiral (x, y, size in units), and the quarter-circle each one carries:
        // its centre corner and where it starts and ends, so the arcs join into one curve
        val sq = listOf(intArrayOf(0, 0, 1), intArrayOf(1, 0, 1), intArrayOf(0, 1, 2), intArrayOf(-3, 0, 3), intArrayOf(-3, -5, 5), intArrayOf(2, -5, 8), intArrayOf(-3, 3, 13))
        val arcs = listOf(
            intArrayOf(0, 0, 0, 1, 1, 0), intArrayOf(2, 0, 1, 0, 2, 1), intArrayOf(0, 1, 2, 1, 0, 3), intArrayOf(0, 0, 0, 3, -3, 0),
            intArrayOf(-3, -5, -3, 0, 2, -5), intArrayOf(10, -5, 2, -5, 10, 3), intArrayOf(-3, 3, 10, 3, -3, 16),
        )
        fun u(x: Int, y: Int) = Offset(ox + x * s, oy + y * s)
        if (t <= 1.8f) line(rect(ox, oy, s, s), mut, w = 1.4f, frac = intro)
        val shown = if (t <= 1.8f) 0 else (((t - 1.8f) / 1.2f).toInt() % 9 + 1).coerceAtMost(7)
        for (k in 0 until shown) {
            val (x, y, n) = sq[k]
            val o = u(x, y)
            line(rect(o.x, o.y, n * s, n * s), if (k == shown - 1) acc else mut, w = 1.4f, single = true, k = k)
            if (n >= 2) label("${fib[k]}", o.x + n * s / 2f, o.y + n * s / 2f + 5f, if (k == shown - 1) acc else mut, (10f + n * 1.2f).coerceAtMost(24f), align = 0)
            val q = arcs[k]
            val c = u(q[0], q[1]); val st = u(q[2], q[3]); val en = u(q[4], q[5])
            val a0 = kotlin.math.atan2(st.y - c.y, st.x - c.x)
            var a1 = kotlin.math.atan2(en.y - c.y, en.x - c.x)
            if (a1 - a0 > PF) a1 -= 2 * PF
            if (a0 - a1 > PF) a1 += 2 * PF
            line(arc(c.x, c.y, n * s, a0, a1, 6 + n * 2), acc, w = 1.8f, single = true, k = k + 10)
        }
        if (t <= 1.8f) return@HowScene -1
        label(fib.take(shown).joinToString(", ") + if (shown >= 3) "  (each the sum of the two before)" else "", 14f, 240f, acc, 15f)
        0
    }

    val fractals = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 303
        val depth = if (t <= 1.8f) 1 else 1 + (((t - 1.8f) / 1.4f).toInt() % 8).coerceAtMost(6)
        fun branch(x: Float, y: Float, a: Float, len: Float, d: Int) {
            if (d == 0 || len < 2f) return
            val x2 = x + cos(a) * len; val y2 = y + sin(a) * len
            line(pts(x, y, x2, y2), if (d == 1) acc else ink, w = (d * .5f).coerceIn(1f, 3f), alpha = intro, single = true, k = d)
            branch(x2, y2, a - .45f, len * .7f, d - 1)
            branch(x2, y2, a + .45f, len * .7f, d - 1)
        }
        branch(166f, 230f, -PF / 2, 58f, depth)
        if (t <= 1.8f) return@HowScene -1
        label("the same shape, again and smaller", 14f, 26f, acc, 16f)
        0
    }

    val pi = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 304
        val r = 26f
        val u = if (t > 1.8f) ((t - 1.8f) % 7f) / 7f else 0f
        val roll = seg(u, .05f, .75f) * 2 * PF
        val cx = 40f + roll * r
        line(pts(14f, 130f, 318f, 130f), mut, w = 1.2f, frac = intro)
        line(arc(cx, 130f - r, r, n = 30), ink, w = 2f, frac = intro)
        line(pts(cx - r, 130f - r, cx + r, 130f - r), mut, w = 1.2f, frac = intro)
        val mark = Offset(cx + cos(PF / 2 + roll) * r, 130f - r + sin(PF / 2 + roll) * r)
        dot(mark.x, mark.y, 3.5f, acc)
        if (t <= 1.8f) return@HowScene -1
        // the unrolled edge, laid along the ground
        line(pts(40f, 132f, cx, 132f), acc, w = 3f, single = true)
        if (u > .75f) {
            for (k in 0 until 4) { val x0 = 40f + k * 2 * r; if (k < 3) line(pts(x0, 150f, x0 + 2 * r, 150f), ink, w = 1.6f, single = true, k = k); line(pts(x0, 144f, x0, 156f), mut, w = 1f, single = true, k = k + 4) }
            label("3 widths, and a little more: 3.14159…", 14f, 190f, acc, 17f)
        } else label("roll it out flat", 14f, 190f, acc, 17f)
        0
    }

    val pythagoras = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 305
        val s = 13f
        val a = Offset(120f, 150f) // right angle
        val b = Offset(a.x + 4 * s, a.y) // 4 along
        val c = Offset(a.x, a.y - 3 * s) // 3 up
        line(listOf(a, b, c, a), ink, w = 2f, frac = intro)
        line(rect(a.x, a.y - 8f, 8f, 8f), mut, w = 1f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 3)
        val g = seg(HowScenes.inStep(t, 1.8f, 2.4f), 0f, 1f)
        // square on the 3 side (left), on the 4 side (below), on the hypotenuse
        fun grid(o: Offset, ux: Offset, uy: Offset, n: Int, col: androidx.compose.ui.graphics.Color, show: Float) {
            val cells = (n * n * show).toInt()
            for (i in 0 until cells) { val x = i % n; val y = i / n; val p = Offset(o.x + ux.x * (x + .5f) + uy.x * (y + .5f), o.y + ux.y * (x + .5f) + uy.y * (y + .5f)); dot(p.x, p.y, 3f, col, .8f) }
            line(listOf(o, Offset(o.x + ux.x * n, o.y + ux.y * n), Offset(o.x + ux.x * n + uy.x * n, o.y + ux.y * n + uy.y * n), Offset(o.x + uy.x * n, o.y + uy.y * n), o), col, w = 1.4f, alpha = show.coerceAtLeast(.3f), single = true, k = n)
        }
        grid(c, Offset(0f, s), Offset(-s, 0f), 3, ink, if (step == 0) g else 1f)
        grid(a, Offset(s, 0f), Offset(0f, s), 4, ink, if (step == 1) g else if (step > 1) 1f else 0f)
        val h = Offset((b.x - c.x) / 5f, (b.y - c.y) / 5f)
        val nrm = Offset(-h.y, h.x)
        if (step == 2) grid(c, h, Offset(-nrm.x, -nrm.y), 5, acc, g)
        label(listOf("3 × 3 = 9", "4 × 4 = 16", "9 + 16 = 25 = 5 × 5")[step], 14f, 240f, acc, 18f)
        0
    }

    // ---- Chance ----

    val montyHall = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 306
        val step = HowScenes.stepOf(t, 1.8f, 2.8f, 4)
        for (k in 0 until 3) {
            val x = 40f + k * 96f
            val open = (step >= 1 && k == 2) || (step == 3)
            line(rect(x, 60f, 64f, 110f), ink, w = 2f, frac = intro, k = k)
            if (!open) { line(rect(x + 6f, 66f, 52f, 98f), mut, w = 1.2f, frac = intro, k = k + 3); dot(x + 50f, 118f, 2.5f, mut, intro) }
            else label(if (k == 1) "car" else "goat", x + 32f, 120f, if (k == 1) acc else mut, 18f, align = 0)
            label("${k + 1}", x + 32f, 194f, mut, 15f, intro, align = 0)
        }
        if (t <= 1.8f) return@HowScene -1
        val pick = if (step >= 2) 1 else 0
        line(ellipse(72f + pick * 96f, 206f, 34f, 10f), acc, w = 1.6f, single = true)
        when (step) {
            0 -> label("your pick: right 1 time in 3", 14f, 36f, acc, 17f)
            1 -> label("the host opens a goat door", 14f, 36f, acc, 17f)
            2 -> label("switch: the other 2 in 3", 14f, 36f, acc, 17f)
            3 -> label("switching wins twice as often", 14f, 36f, acc, 17f)
        }
        0
    }

    val birthday = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 307
        if (t <= 1.8f) { line(rect(20f, 30f, 292f, 170f), mut, w = 1.2f, frac = intro); return@HowScene -1 }
        val n = (((t - 1.8f) / .35f).toInt() % 34).coerceAtMost(26).coerceAtLeast(2)
        val pos = List(n) { i -> Offset(36f + (i % 8) * 36f, 50f + (i / 8) * 40f) }
        pos.forEach { p -> line(arc(p.x, p.y, 7f, n = 12), ink, w = 1.4f, single = true); line(pts(p.x, p.y + 7f, p.x, p.y + 18f), ink, w = 1.4f, single = true) }
        // every pair, as faint threads: they grow much faster than the people
        val pairs = n * (n - 1) / 2
        for (i in 0 until n) for (j in i + 1 until n) if ((i * 31 + j * 17) % 7 == 0) line(listOf(pos[i], pos[j]), acc, w = .8f, alpha = .25f, single = true, k = i * 40 + j)
        val p = 1f - (0 until n).fold(1.0) { acc, k -> acc * (365 - k) / 365.0 }.toFloat()
        line(rect(20f, 30f, 292f, 170f), mut, w = 1.2f, single = true)
        label("$n people, $pairs pairs", 14f, 224f, ink, 17f)
        label("${(p * 100).toInt()}% chance two share a birthday", 318f, 224f, if (n >= 23) acc else mut, 15f, align = 1)
        0
    }

    val bell = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 308
        line(pts(20f, 210f, 312f, 210f), mut, w = 1.4f, frac = intro)
        // a Galton board: pegs, then balls stacking into a bell
        for (r in 0 until 6) for (c in 0..r) dot(166f - r * 10f + c * 20f, 30f + r * 14f, 1.8f, mut, intro)
        if (t <= 1.8f) return@HowScene -1
        val n = (((t - 1.8f) * 18f).toInt() % 320).coerceAtMost(260)
        val bins = IntArray(13)
        for (i in 0 until n) { var b = 6; repeat(12) { k -> b += if (rnd(i * 13.1f + k * 1.7f) < .5f) -1 else 1 }; val bin = (b / 2).coerceIn(0, 12); bins[bin]++ }
        bins.forEachIndexed { k, h -> for (j in 0 until h.coerceAtMost(26)) dot(46f + k * 20f, 205f - j * 4.6f, 2.2f, if (k == 6) acc else ink, .9f) }
        val curve = List(40) { i -> val x = i / 39f; val z = (x - .5f) * 6f; Offset(40f + x * 252f, 205f - 120f * exp(-z * z / 2f) * (n / 260f).coerceAtMost(1f)) }
        line(curve, acc, w = 1.4f, alpha = .7f, single = true)
        label("most land near the middle", 318f, 26f, acc, 16f, align = 1)
        0
    }

    val regression = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 309
        axes(intro, "season 1", "next season")
        line(pts(30f, py(.5f), 310f, py(.5f)), mut, w = 1f, frac = intro)
        label("usual", 36f, py(.5f) - 6f, mut, 13f, intro)
        if (t <= 1.8f) return@HowScene -1
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 3)
        val g = seg(HowScenes.inStep(t, 1.8f, 2.6f), 0f, 1.2f)
        val vals = listOf(.5f, .92f, .58f)
        for (k in 0..step) {
            val h = vals[k] * (if (k == step) g else 1f)
            fill(rect(70f + k * 80f, py(h), 40f, 200f - py(h)), if (k == 1) acc else ink, if (k == 1) .7f else .35f)
        }
        label(listOf("an ordinary season", "a record: luck helped", "next: back near usual")[step], 14f, 30f, acc, 17f)
        0
    }

    val largeNumbers = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 310
        axes(intro, "a few tosses", "thousands")
        line(pts(30f, py(.5f), 310f, py(.5f)), mut, w = 1f, frac = intro)
        label("one half", 312f, py(.5f) - 6f, mut, 13f, intro, align = 1)
        if (t <= 1.8f) return@HowScene -1
        val shown = ((t - 1.8f) / 8f).coerceAtMost(1f)
        var heads = 0
        val pts = ArrayList<Offset>()
        val total = 400
        for (i in 1..(total * shown).toInt().coerceAtLeast(1)) {
            if (rnd(i * 9.3f) < .5f) heads++
            val x = (kotlin.math.ln(i.toFloat()) / kotlin.math.ln(total.toFloat()))
            pts += Offset(px(x), py(heads.toFloat() / i))
        }
        line(pts, acc, w = 1.6f, single = true)
        label("share of heads settles", 14f, 30f, acc, 17f)
        0
    }

    val butterfly = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 311
        axes(intro, "now", "weeks ahead")
        // a butterfly at the start
        line(ellipse(40f, 60f, 8f, 5f, n = 12).map { Offset(it.x - 6f, it.y) }, acc, w = 1.4f, frac = intro)
        line(ellipse(40f, 60f, 8f, 5f, n = 12).map { Offset(it.x + 6f, it.y) }, acc, w = 1.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val g = ((t - 1.8f) % 8f) / 6f
        val f1 = { x: Float -> .5f + .35f * sin(x * 18f) * x }
        val f2 = { x: Float -> .5f + .35f * sin(x * 18f + x * x * 4f) * x }
        line(List(60) { i -> val x = i / 59f * g.coerceAtMost(1f); Offset(px(x), py(f1(x))) }, ink, w = 1.8f, single = true)
        line(List(60) { i -> val x = i / 59f * g.coerceAtMost(1f); Offset(px(x), py(f2(x))) }, acc, w = 1.6f, single = true, k = 1)
        label(if (g < .4f) "two runs, one number rounded" else "soon nothing in common", 318f, 30f, acc, 16f, align = 1)
        0
    }

    val binary = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 312
        val places = listOf(8, 4, 2, 1)
        places.forEachIndexed { k, v ->
            val x = 40f + k * 66f
            line(rect(x, 80f, 56f, 70f), ink, w = 1.8f, frac = intro, k = k)
            label("$v", x + 28f, 176f, mut, 15f, intro, align = 0)
        }
        if (t <= 1.8f) return@HowScene -1
        val n = 1 + ((t - 1.8f) / 1.2f).toInt() % 15
        places.forEachIndexed { k, v ->
            val on = n and v != 0
            val x = 40f + k * 66f
            if (on) fill(rect(x + 4f, 84f, 48f, 62f), acc, .35f)
            label(if (on) "1" else "0", x + 28f, 128f, if (on) acc else mut, 30f, align = 0)
        }
        val sum = places.filter { n and it != 0 }.joinToString(" + ")
        label("$n = $sum", 14f, 40f, acc, 18f)
        label("each place worth double the one to its right", 14f, 230f, mut, 14f)
        0
    }

    val bayes = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 313
        val ill = setOf(3)
        val falsePos = setOf(17, 41, 66, 88, 104, 131, 152, 178, 199, 223, 240)
        val step = HowScenes.stepOf(t, 1.8f, 2.8f, 3)
        for (i in 0 until 250) {
            val x = 24f + (i % 25) * 11.6f; val y = 30f + (i / 25) * 15f
            val col = when {
                t > 1.8f && step >= 0 && i in ill -> bad
                t > 1.8f && step >= 1 && i in falsePos -> acc
                else -> mut
            }
            dot(x, y, if (col == mut) 2.4f else 3.6f, col, intro)
        }
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> label("1 in 250 is really ill", 14f, 200f, bad, 17f)
            1 -> label("a good test still flags 11 healthy people", 14f, 200f, acc, 16f)
            2 -> label("so 1 in 12 positives is really ill", 14f, 200f, ink, 17f)
        }
        0
    }

    // ---- People ----

    val prisoners = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 314
        val cells = listOf(
            Triple("1 yr", "1 yr", 0), Triple("10 yrs", "free", 1), Triple("free", "10 yrs", 2), Triple("5 yrs", "5 yrs", 3),
        )
        line(rect(90f, 40f, 220f, 150f), ink, w = 2f, frac = intro)
        line(pts(200f, 40f, 200f, 190f), ink, w = 1.4f, frac = intro)
        line(pts(90f, 115f, 310f, 115f), ink, w = 1.4f, frac = intro)
        label("B silent", 145f, 32f, mut, 13f, intro, align = 0); label("B confesses", 255f, 32f, mut, 13f, intro, align = 0)
        label("A silent", 84f, 82f, mut, 13f, intro, align = 1); label("A confesses", 84f, 156f, mut, 13f, intro, align = 1)
        if (t <= 1.8f) return@HowScene -1
        val step = HowScenes.stepOf(t, 1.8f, 2.8f, 3)
        cells.forEach { (a, b, k) ->
            val x = 90f + (k % 2) * 110f; val y = 40f + (k / 2) * 75f
            val hi = (step == 0 && k == 0) || (step == 2 && k == 3)
            if (hi) fill(rect(x + 2f, y + 2f, 106f, 71f), if (k == 0) good else bad, .3f)
            label("A: $a", x + 10f, y + 32f, ink, 14f); label("B: $b", x + 10f, y + 54f, ink, 14f)
        }
        if (step == 1) { arrow(145f, 100f, 145f, 130f, acc); arrow(185f, 78f, 215f, 78f, acc) }
        label(listOf("best together", "each is tempted to confess", "so both end up here").let { it[step] }, 14f, 226f, acc, 17f)
        0
    }

    val titForTat = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 315
        val step = HowScenes.stepOf(t, 1.8f, 3f, 3)
        label("you", 14f, 96f, mut, 14f, intro); label("them", 14f, 156f, mut, 14f, intro)
        line(pts(54f, 126f, 318f, 126f), mut, w = 1f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // them: C C D C C ...; you: start C, copy their last move
        val them = listOf(true, true, false, true, true, true, true, true)
        val shown = ((t - 1.8f) / .8f).toInt() % 10
        for (r in 0 until shown.coerceAtMost(8)) {
            val x = 70f + r * 32f
            val mine = if (r == 0) true else them[r - 1]
            fun mark(y: Float, coop: Boolean) { if (coop) dot(x, y, 7f, good, .8f) else line(pts(x - 6f, y - 6f, x + 6f, y + 6f, x, y, x + 6f, y - 6f, x - 6f, y + 6f), bad, w = 2f, single = true) }
            mark(90f, mine); mark(150f, them[r])
        }
        label(listOf("start by cooperating", "then copy what they did last", "forgive when they come back")[step], 14f, 226f, acc, 17f)
        step
    }

    val commons = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 316
        line(sineLine(14f, 318f, 70f, 3f, 5f, t * .3f, 40), mut, w = 1.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val u = ((t - 1.8f) % 10f) / 8f
        val boats = 1 + (u * 7f).toInt().coerceAtMost(6)
        for (b in 0 until boats) { val x = 30f + b * 44f; line(pts(x, 64f, x + 30f, 64f, x + 24f, 74f, x + 6f, 74f, x, 64f), ink, w = 1.6f, single = true, k = b); line(pts(x + 15f, 64f, x + 15f, 48f), ink, w = 1.2f, single = true, k = b + 10) }
        val fish = (40 * (1f - u * u * 1.1f)).toInt().coerceAtLeast(1)
        for (i in 0 until fish) { val x = 24f + rnd(i * 4.1f) * 280f + sin(t + i) * 4f; val y = 100f + rnd(i * 9.7f) * 100f; line(ellipse(x, y, 6f, 3f, n = 10), acc, w = 1.2f, single = true, k = i) }
        label(if (u < .4f) "each boat gains from one more catch" else "the cost is shared by all", 14f, 230f, acc, 16f)
        0
    }

    // ---- Stories ----

    val platoCave = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 317
        // the back wall on the left, prisoners facing it, a fire behind them
        line(pts(30f, 30f, 30f, 210f), ink, w = 2.4f, frac = intro)
        line(pts(14f, 210f, 318f, 210f), ink, w = 1.6f, frac = intro)
        for (k in 0 until 3) { val x = 90f + k * 8f; val y = 190f - k * 4f; line(arc(x, y - 22f, 6f, n = 12), ink, w = 1.4f, frac = intro, k = k); line(pts(x, y - 16f, x + 4f, y + 18f), ink, w = 1.4f, frac = intro, k = k + 3) }
        line(pts(190f, 150f, 300f, 150f), mut, w = 1.2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        flame(270f, 200f, 22f, t, 0, acc)
        // things carried along the wall, and their shadows on the back wall
        val x = 200f + ((t - 1.8f) * 18f) % 90f
        line(pts(x, 150f, x, 120f, x - 8f, 112f, x + 8f, 104f), ink, w = 1.8f, single = true)
        // its shadow, larger, on the back wall
        val sy = 70f + (x - 200f) * .3f
        line(pts(52f, sy + 50f, 52f, sy, 38f, sy - 13f, 66f, sy - 26f), ink, w = 5f, alpha = .45f, single = true)
        label("they take the shadows for the world", 318f, 26f, acc, 16f, align = 1)
        0
    }

    val shipTheseus = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 318
        val n = 10
        line(pts(40f, 150f, 292f, 150f, 270f, 190f, 62f, 190f, 40f, 150f), ink, w = 2f, frac = intro)
        line(pts(166f, 150f, 166f, 40f), ink, w = 2f, frac = intro)
        line(pts(166f, 46f, 236f, 130f, 166f, 130f), ink, w = 1.6f, frac = intro)
        line(sineLine(10f, 322f, 200f, 3f, 6f, t * .5f, 40), mut, w = 1.2f, frac = intro)
        val replaced = if (t <= 1.8f) 0 else (((t - 1.8f) / 1f).toInt() % 13).coerceAtMost(n)
        for (k in 0 until n) {
            val x = 56f + k * 23f
            line(pts(x, 154f, x + 18f, 154f, x + 16f, 184f, x + 2f, 184f), if (k < replaced) acc else mut, w = 1.4f, alpha = intro, single = true, k = k)
        }
        if (t <= 1.8f) return@HowScene -1
        label(if (replaced >= n) "every plank new: the same ship?" else "plank ${replaced + 1} of $n replaced", 14f, 26f, acc, 17f)
        0
    }

    val persephone = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 319
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        line(pts(14f, 150f, 318f, 150f), ink, w = 2f, frac = intro)
        hatch(14f, 152f, 304f, 70f, gap = 9f, col = mut, alpha = .4f, frac = intro)
        label("the world above", 14f, 30f, mut, 13f, intro); label("below", 14f, 240f, mut, 13f, intro)
        if (t <= 1.8f) return@HowScene -1
        val u = HowScenes.inStep(t, 1.8f, 2.6f) / 2.6f
        // Persephone: above in spring and summer, going down in autumn, below in winter
        val y = when (step) { 0 -> lerpF(200f, 120f, seg(u, 0f, .6f)); 1 -> 120f; 2 -> lerpF(120f, 200f, seg(u, 0f, .8f)); else -> 200f }
        line(arc(100f, y - 18f, 6f, n = 12), acc, w = 1.6f, single = true); line(pts(100f, y - 12f, 94f, y + 10f, 106f, y + 10f, 100f, y - 12f), acc, w = 1.6f, single = true)
        // the land: flowers and leaves, or bare
        val green = when (step) { 0 -> seg(u, .2f, 1f); 1 -> 1f; 2 -> 1f - seg(u, .2f, 1f); else -> 0f }
        for (k in 0 until 7) {
            val x = 160f + k * 22f
            line(pts(x, 150f, x, 130f), ink, w = 1.4f, single = true, k = k)
            if (green > 0f) dot(x, 128f, 4f * green, if (step == 2) acc else good, green)
        }
        if (step == 3) for (k in 0 until 12) { val g = (t * .4f + rnd(k * 5.3f)) % 1f; dot(150f + rnd(k * 2.7f) * 160f, 40f + g * 100f, 1.6f, ink, .8f) }
        label(listOf("spring: she returns", "summer", "autumn: she leaves", "winter: Demeter grieves")[step], 318f, 30f, acc, 16f, align = 1)
        step
    }

    val heroJourney = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 320
        val c = Offset(166f, 120f)
        line(ellipse(c.x, c.y, 120f, 80f, n = 48), ink, w = 1.8f, frac = intro)
        line(pts(c.x - 140f, c.y, c.x + 140f, c.y), mut, w = 1f, frac = intro)
        label("the known world", c.x - 60f, c.y - 90f, mut, 13f, intro)
        label("the unknown", c.x - 40f, c.y + 100f, mut, 13f, intro)
        if (t <= 1.8f) return@HowScene -1
        val step = HowScenes.stepOf(t, 1.8f, 2.2f, 6)
        val u = HowScenes.inStep(t, 1.8f, 2.2f) / 2.2f
        val a = -PF / 2 + (step + u) / 6f * 2 * PF
        dot(c.x + cos(a) * 120f, c.y + sin(a) * 80f, 6f, acc)
        for (k in 0 until 6) { val b = -PF / 2 + k / 6f * 2 * PF; dot(c.x + cos(b) * 120f, c.y + sin(b) * 80f, 2.4f, if (k == step) acc else mut) }
        label(listOf("the call", "crossing over", "trials", "the ordeal", "the gift", "the return")[step], c.x, c.y - 16f, acc, 18f, align = 0)
        step
    }

    val indraNet = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 321
        val nodes = List(16) { k -> Offset(56f + (k % 4) * 74f, 40f + (k / 4) * 52f) }
        for (i in nodes.indices) { if (i % 4 < 3) line(listOf(nodes[i], nodes[i + 1]), mut, w = 1f, frac = intro, single = true, k = i); if (i < 12) line(listOf(nodes[i], nodes[i + 4]), mut, w = 1f, frac = intro, single = true, k = i + 20) }
        nodes.forEach { dot(it.x, it.y, 5f, ink, intro) }
        if (t <= 1.8f) return@HowScene -1
        // a light passed from one jewel spreads to every other
        val src = ((t - 1.8f) / 4f).toInt() % 16
        val u = ((t - 1.8f) % 4f) / 4f
        val s = nodes[src]
        nodes.forEach { p ->
            val d = sqrt((p.x - s.x) * (p.x - s.x) + (p.y - s.y) * (p.y - s.y))
            val glow = (1f - kotlin.math.abs(d / 300f - u) * 6f).coerceIn(0f, 1f)
            if (glow > 0f) { dot(p.x, p.y, 5f + 4f * glow, acc, glow); line(arc(p.x, p.y, 10f, n = 14), acc, w = 1f, alpha = glow, single = true) }
        }
        label("each jewel reflects all the others", 14f, 236f, acc, 16f)
        0
    }

    val forgetting = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 322
        axes(intro, "learned", "weeks later")
        if (t <= 1.8f) return@HowScene -1
        val g = (((t - 1.8f) % 9f) / 7f).coerceAtMost(1f)
        line(List(50) { i -> val x = i / 49f * g; Offset(px(x), py(exp(-x * 4f) * .85f + .05f)) }, bad, w = 1.6f, single = true)
        val reviews = listOf(0f, .08f, .22f, .5f)
        line(List(80) { i -> val x = i / 79f * g; val d = reviews.last { it <= x }; val k = reviews.indexOf(d); Offset(px(x), py(.9f * exp(-(x - d) * 4f / (1 + k * 1.6f)) + .05f)) }, good, w = 1.8f, single = true, k = 1)
        reviews.drop(1).forEach { r -> if (g >= r) label("review", px(r), 52f, good, 12f, align = 0) }
        label("never reviewed", 318f, 186f, bad, 14f, align = 1)
        label("reviewed now and then", 318f, 30f, good, 14f, align = 1)
        0
    }

    val hedonic = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 323
        axes(intro, "before", "a year later")
        line(pts(30f, py(.3f), 310f, py(.3f)), mut, w = 1f, frac = intro)
        label("your usual level", 36f, py(.3f) + 16f, mut, 13f, intro)
        if (t <= 1.8f) return@HowScene -1
        val g = (((t - 1.8f) % 9f) / 7f).coerceAtMost(1f)
        line(List(60) { i -> val x = i / 59f * g; Offset(px(x), py(.3f + if (x < .25f) 0f else .55f * exp(-(x - .25f) * 6f))) }, acc, w = 1.8f, single = true)
        if (g > .25f) label("a pay rise!", px(.25f) + 6f, py(.85f), acc, 15f)
        if (g > .9f) label("back to usual", 318f, py(.3f) - 10f, ink, 14f, align = 1)
        0
    }

    val survivorship = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 324
        val c = Offset(166f, 120f)
        // a plane from above
        line(pts(c.x, 30f, c.x + 10f, 60f, c.x + 10f, 190f, c.x, 210f, c.x - 10f, 190f, c.x - 10f, 60f, c.x, 30f), ink, w = 2f, frac = intro)
        line(pts(c.x - 10f, 100f, c.x - 140f, 130f, c.x - 140f, 140f, c.x - 10f, 128f), ink, w = 2f, frac = intro)
        line(pts(c.x + 10f, 100f, c.x + 140f, 130f, c.x + 140f, 140f, c.x + 10f, 128f), ink, w = 2f, frac = intro)
        line(pts(c.x - 10f, 186f, c.x - 50f, 200f, c.x + 50f, 200f, c.x + 10f, 186f), ink, w = 1.6f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        val step = HowScenes.stepOf(t, 1.8f, 3.2f, 2)
        val holes = listOf(Offset(c.x - 90f, 124f), Offset(c.x - 60f, 118f), Offset(c.x + 70f, 120f), Offset(c.x + 110f, 130f), Offset(c.x, 150f), Offset(c.x - 4f, 168f), Offset(c.x - 110f, 131f), Offset(c.x + 40f, 114f))
        holes.forEach { dot(it.x, it.y, 2.6f, ink) }
        if (step == 0) label("where returning planes were hit", 14f, 236f, ink, 16f)
        else {
            fill(arc(c.x, 76f, 14f, n = 16), good, .5f); fill(arc(c.x - 70f, 116f, 12f, n = 16), good, .5f); fill(arc(c.x + 70f, 116f, 12f, n = 16), good, .5f); fill(arc(c.x, 194f, 12f, n = 16), good, .5f)
            label("armour where the lost planes were hit", 14f, 236f, good, 16f)
        }
        0
    }
}
