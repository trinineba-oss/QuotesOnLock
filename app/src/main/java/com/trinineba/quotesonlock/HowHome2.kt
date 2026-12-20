package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** How things work motion pictures: more of Around the home, and Plumbing (see HowScenes). */
internal object HowHome2 {

    /** A tap: a spout from a pipe. */
    private fun HandPen.tapAt(x: Float, y: Float, col: androidx.compose.ui.graphics.Color, frac: Float = 1f) {
        line(pts(x, y, x + 20f, y, x + 20f, y + 10f), col, w = 2f, frac = frac)
        line(pts(x + 6f, y - 8f, x + 14f, y - 8f), col, w = 1.6f, frac = frac)
    }

    private fun HandPen.drops(x: Float, y0: Float, y1: Float, t: Float, n: Int, col: androidx.compose.ui.graphics.Color) {
        for (k in 0 until n) { val g = (t * 1.2f + k / n.toFloat()) % 1f; dot(x, lerpF(y0, y1, g), 2.2f, col, 1f - g * .4f) }
    }

    // ---- Around the home ----

    val soap = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 141
        val c = Offset(150f, 130f)
        val lift = seg(t, 5f, 7f)
        val cy = c.y - lift * 40f
        line(List(25) { i -> val a = i / 24f * 2 * PF; Offset(c.x + cos(a) * (30f + 4f * sin(a * 3f)), cy + sin(a) * (24f + 3f * cos(a * 2f))) }, ink, w = 2f, frac = intro)
        hatch(c.x - 24f, cy - 18f, 48f, 36f, gap = 6f, col = mut, alpha = .5f, frac = intro)
        label("grease", c.x - 22f, cy + 50f, mut, 15f, seg(t, 1.6f, 2f))
        line(pts(14f, 210f, 318f, 210f), mut, w = 1.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // soap molecules: a water-loving head and an oily tail
        for (k in 0 until 10) {
            val a = k / 10f * 2 * PF
            val g = seg(t, 1.8f + k * .2f, 3.2f + k * .2f)
            val far = 120f; val near = 44f
            val r = lerpF(far, near, g)
            val hx = c.x + cos(a) * r; val hy = cy + sin(a) * r * .8f
            val tx = c.x + cos(a) * (r - 22f); val ty = cy + sin(a) * (r - 22f) * .8f
            line(pts(hx, hy, tx, ty), acc, w = 1.6f, single = true, k = k)
            dot(hx, hy, 4.5f, acc)
        }
        label("oily tails dig into the grease", 14f, 30f, acc, 16f, seg(t, 3f, 3.6f))
        label("heads face the water, lifting it away", 14f, 244f, acc, 16f, seg(t, 5f, 5.6f))
        0
    }

    val ledBulb = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 142
        for (i in 0 until 2) {
            val x = 80f + i * 170f
            val col = if (i == 0) mut else acc
            line(List(25) { k -> val a = PF * (.7f + k / 24f * 1.6f); Offset(x + cos(a) * 40f, 100f + sin(a) * 44f) }, ink, w = 2f, frac = intro, k = i)
            line(rect(x - 16f, 140f, 32f, 26f), ink, w = 1.8f, frac = intro, k = i + 2)
            if (i == 0) line(zig(x - 14f, 100f, x + 14f, 100f, 5, 6f), acc, w = 1.6f, frac = intro)
            else line(rect(x - 6f, 96f, 12f, 10f), acc, w = 1.6f, frac = intro)
            if (t > 1.8f) {
                for (k in 0 until 6) { val a = k / 6f * 2 * PF; val g = ((t - 1.8f) * .5f + k * .1f) % 1f; line(pts(x + cos(a) * (50f + g * 16f), 100f + sin(a) * (50f + g * 16f), x + cos(a) * (58f + g * 16f), 100f + sin(a) * (58f + g * 16f)), acc, w = 1.4f, alpha = 1f - g, single = true, k = k) }
                val heat = if (i == 0) 5 else 1
                for (k in 0 until heat) { val g = (t * .5f + k / 5f) % 1f; line(sineLine(x - 30f + k * 14f, x - 20f + k * 14f, 40f - g * 30f, 2f, 1f, t, 6), mut, w = 1.3f, alpha = 1f - g, single = true, k = k + 6) }
            }
            label(if (i == 0) "filament: 60 W" else "LED: about 9 W", x, 196f, col, 17f, seg(t, 1.6f, 2f), align = 0)
        }
        label("same light; the old bulb mostly makes heat", 14f, 240f, mut, 15f, seg(t, 2.4f, 3f))
        if (t <= 1.8f) -1 else 0
    }

    val socket = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 143
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val on = { i: Int -> if (step == i) acc else ink }
        // station, transformer, pylons, transformer, house
        line(rect(10f, 120f, 40f, 50f), on(0), w = 1.8f, frac = intro)
        line(pts(18f, 120f, 18f, 96f, 28f, 96f, 28f, 120f), on(0), w = 1.6f, frac = intro)
        for (x in listOf(70f, 240f)) { line(arc(x, 140f, 10f), if ((x < 100f && step == 1) || (x > 200f && step == 3)) acc else ink, w = 1.6f, frac = intro); line(arc(x + 10f, 140f, 10f), if ((x < 100f && step == 1) || (x > 200f && step == 3)) acc else ink, w = 1.6f, frac = intro) }
        for (x in listOf(120f, 190f)) line(pts(x - 12f, 170f, x, 70f, x + 12f, 170f), on(2), w = 1.6f, frac = intro)
        line(pts(270f, 120f, 294f, 100f, 318f, 120f), on(4), w = 1.8f, frac = intro)
        line(rect(274f, 120f, 40f, 50f), on(4), w = 1.8f, frac = intro)
        val wire = pts(50f, 140f, 60f, 140f, 80f, 140f, 120f, 74f, 190f, 74f, 230f, 140f, 250f, 140f, 274f, 150f)
        line(wire, mut, w = 1.2f, frac = intro)
        line(pts(10f, 172f, 322f, 172f), mut, w = 1.2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        for (k in 0 until 8) { val p = along(wire, (t * .25f + k / 8f) % 1f); dot(p.x, p.y, 2.2f, acc) }
        val volts = listOf("generated: about 20,000 V", "stepped up: 400,000 V", "long lines, less loss", "stepped down near you", "your socket: 230 or 120 V")
        label(volts[step], 14f, 226f, acc, 17f)
        step
    }

    val vacuum = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 144
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the body with a fan at the back and a bag inside; the hose and nozzle
        line(rect(150f, 90f, 150f, 80f), ink, w = 2f, frac = intro)
        val spin = if (t > 1.8f) t * 10f else 0f
        for (b in 0 until 3) { val a = spin + b * 2.09f; line(pts(276f, 130f, 276f + cos(a) * 16f, 130f + sin(a) * 16f), if (step == 0) acc else ink, w = 1.8f, frac = intro, k = b) }
        line(arc(276f, 130f, 20f), ink, w = 1.4f, frac = intro)
        line(rect(170f, 100f, 70f, 60f), if (step == 4) acc else mut, w = 1.4f, frac = intro)
        label("bag", 186f, 186f, if (step == 4) acc else mut, 15f, seg(t, 1.6f, 2f))
        val hose = pts(150f, 130f, 100f, 130f, 60f, 196f, 30f, 196f)
        line(hose, ink, w = 2f, frac = intro)
        line(pts(14f, 210f, 60f, 210f), ink, w = 2f, frac = intro)
        line(pts(10f, 214f, 160f, 214f), mut, w = 1.2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // air out the back
        for (k in 0 until 3) { val g = (t * .8f + k / 3f) % 1f; arrow(300f + g * 10f, 110f + k * 20f, 312f + g * 10f, 110f + k * 20f, if (step == 0) acc else mut, 1f - g) }
        if (step == 1) label("lower pressure inside", 150f, 70f, acc, 17f)
        // air (and dust) rushing in at the nozzle and up the hose
        if (step >= 2) {
            val path = pts(30f, 212f) + hose.reversed() + pts(200f, 130f)
            for (k in 0 until 8) { val p = along(path, (t * .4f + k / 8f) % 1f); if (step >= 3) dot(p.x, p.y, 2.4f, ink) else dot(p.x, p.y, 1.8f, acc, .7f) }
            if (step == 3) for (k in 0 until 4) dot(70f + k * 20f, 212f, 2f, ink)
        }
        if (step == 4) for (k in 0 until 10) dot(180f + (k * 19f) % 50f, 140f + (k * 7f) % 16f, 2.2f, ink)
        when (step) {
            0 -> label("a fan blows air out of the back", 14f, 40f, acc, 17f)
            2 -> label("air rushes in at the nozzle", 14f, 40f, acc, 17f)
            3 -> label("carrying the dust", 14f, 40f, acc, 17f)
            4 -> label("the bag keeps the dust", 14f, 40f, acc, 17f)
        }
        step
    }

    val mirror = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 145
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the mirror: glass in front, silvering behind
        line(rect(60f, 180f, 220f, 10f), ink, w = 1.6f, frac = intro)
        line(pts(60f, 192f, 280f, 192f), if (step == 1) acc else mut, w = 3f, frac = intro)
        val hit = Offset(170f, 186f)
        val src = Offset(70f, 40f); val out = Offset(270f, 40f)
        if (t <= 1.8f) return@HowScene -1
        val f = if (step == 0) seg(u, 0f, 1.6f) else 1f
        line(listOf(src, hit), acc, w = 2f, frac = f, single = true)
        if (step >= 1 || f >= 1f) line(listOf(hit, out), acc, w = 2f, frac = if (step == 0) 0f else if (step == 1) seg(u, 0f, 1.4f) else 1f, single = true)
        if (step == 2) {
            line(pts(hit.x, hit.y, hit.x, 60f), mut, w = 1f, single = true)
            line(arc(hit.x, hit.y, 40f, -PF / 2 - .62f, -PF / 2, 10), acc, w = 1.4f, single = true)
            line(arc(hit.x, hit.y, 40f, -PF / 2, -PF / 2 + .62f, 10), acc, w = 1.4f, single = true)
            label("in", hit.x - 34f, hit.y - 48f, acc, 15f); label("out", hit.x + 18f, hit.y - 48f, acc, 15f)
            label("same angle", 14f, 236f, acc, 17f)
        }
        if (step == 3) {
            // every ray does the same, so the picture stays sharp
            for (k in 0 until 3) { val h = Offset(130f + k * 40f, 186f); line(pts(src.x, src.y, h.x, h.y, 2 * h.x - src.x, src.y), acc, w = 1.4f, alpha = .7f, single = true, k = k) }
            label("smooth: the picture stays sharp", 14f, 236f, acc, 17f)
        }
        if (step == 0) label("light hits the mirror", 14f, 236f, acc, 17f)
        if (step == 1) label("the metal layer sends it back", 14f, 236f, acc, 17f)
        dot(src.x, src.y, 4f, ink)
        step
    }

    val washingMachine = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 146
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val c = Offset(120f, 124f)
        line(rect(40f, 30f, 160f, 190f), ink, w = 2f, frac = intro)
        line(arc(c.x, c.y, 62f), ink, w = 2f, frac = intro)
        val speed = when (step) { 1, 2 -> 1.2f; 3 -> 1.2f; 4 -> 9f; else -> .3f }
        val a0 = if (t > 1.8f) t * speed else 0f
        for (k in 0 until 3) { val a = a0 + k * 2.09f; val r = if (step == 4) 52f else 30f + 10f * sin(a * 2f); line(ellipse(c.x + cos(a) * r, c.y + sin(a) * r * .7f + (if (step == 4) 0f else 10f), 14f, 8f), mut, w = 1.6f, alpha = intro, single = true, k = k) }
        val level = when (step) { 0 -> seg(u, 0f, 1f); 1, 2 -> 1f; 3 -> 1f; 4 -> 1f - seg(u, 0f, 1f); else -> 0f }
        if (level > 0f) line(sineLine(c.x - 56f, c.x + 56f, c.y + 60f - level * 40f, 2f, 3f, t * .5f, 20), if (step == 3) acc else mut, w = 1.4f, single = true)
        if (t <= 1.8f) return@HowScene -1
        val dirt = when (step) { 0, 1 -> 6; 2 -> 3; else -> 0 }
        for (k in 0 until dirt) dot(c.x - 20f + k * 8f, c.y + 20f + sin(t * 3f + k) * 4f, 2f, ink)
        if (step == 2) for (k in 0 until 4) { val g = (u * .6f + k / 4f) % 1f; dot(lerpF(c.x, 200f, g), lerpF(c.y + 40f, 210f, g), 2f, acc) }
        if (step == 4) for (k in 0 until 8) { val a = k / 8f * 2 * PF + t; val g = (t * 1.5f + k / 8f) % 1f; dot(c.x + cos(a) * (62f + g * 40f), c.y + sin(a) * (62f + g * 40f), 2f, acc, 1f - g) }
        when (step) {
            0 -> label("soak", 220f, 60f, acc, 18f)
            1 -> label("tumble", 220f, 60f, acc, 18f)
            2 -> label("detergent carries dirt off", 210f, 60f, acc, 15f)
            3 -> label("rinse", 220f, 60f, acc, 18f)
            4 -> label("spin: water flies out", 210f, 60f, acc, 15f)
        }
        step
    }

    val velcro = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 147
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        if (step <= 0) {
            // a burr caught in a dog's coat
            for (k in 0 until 10) line(sineLine(20f, 300f, 140f + k * 8f, 3f, 6f, k * .2f, 40), mut, w = 1.2f, alpha = intro, single = true, k = k)
            line(arc(160f, 120f, 20f), ink, w = 2f, frac = intro)
            for (k in 0 until 12) { val a = k / 12f * 2 * PF; line(pts(160f + cos(a) * 20f, 120f + sin(a) * 20f, 160f + cos(a) * 30f, 120f + sin(a) * 30f), ink, w = 1.4f, frac = intro, single = true, k = k) }
            label("a burr on a dog's coat, 1941", 14f, 40f, acc, 17f, seg(t, 1.8f, 2.2f))
            return@HowScene if (t <= 1.8f) -1 else 0
        }
        // hooks on the top tape, loops on the bottom
        val pull = if (step == 3) seg(u, 1f, 2f) * 40f else 0f
        line(pts(20f, 70f - pull, 312f, 70f - pull), ink, w = 3f)
        line(pts(20f, 190f, 312f, 190f), ink, w = 3f)
        for (k in 0 until 12) {
            val x = 34f + k * 24f
            val hookCol = if (step == 1) acc else ink
            line(pts(x, 70f - pull, x, 120f - pull, x + 6f, 126f - pull, x + 10f, 120f - pull), hookCol, w = 1.6f, single = true, k = k)
            line(ellipse(x + 8f, 190f, 7f, 66f, PF, 2 * PF, 12), mut, w = 1.4f, single = true, k = k + 12)
        }
        when (step) {
            1 -> label("hooks catch loops", 14f, 240f, acc, 17f)
            2 -> label("nylon hooks, nylon loops", 14f, 240f, acc, 17f)
            3 -> label("each weak, thousands strong", 14f, 240f, acc, 17f)
        }
        step
    }

    val glass = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 148
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // a jumbled network of atoms
        val atoms = List(18) { k -> Offset(70f + (k * 73) % 190, 60f + (k * 53) % 120) }
        val melt = step == 0
        atoms.forEachIndexed { i, a -> val j = if (melt) sin(t * 6f + i) * 4f else 0f; dot(a.x + j, a.y, 4f, if (step == 1) acc else ink, intro) }
        atoms.forEachIndexed { i, a ->
            val near = atoms.indices.filter { it != i }.minByOrNull { (atoms[it] - a).getDistance() } ?: i
            line(listOf(a, atoms[near]), mut, w = 1f, alpha = intro * (if (melt) .3f else .8f), single = true, k = i)
        }
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { for (k in 0 until 5) flame(80f + k * 40f, 230f, 14f, t, k, acc); label("sand, soda, lime: melted", 14f, 30f, acc, 17f) }
            1 -> label("cooled fast: frozen in disorder", 14f, 30f, acc, 17f)
            2 -> label("no crystals or grains to scatter light", 14f, 30f, acc, 16f)
            3 -> { for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; line(pts(10f, 90f + k * 40f, lerpF(10f, 322f, g), 90f + k * 40f), acc, w = 1.8f, single = true, k = k) }; label("light passes straight through", 14f, 30f, acc, 17f) }
        }
        step
    }

    val candle = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 149
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val cx = 110f
        line(pts(cx - 30f, 230f, cx - 30f, 140f, cx + 30f, 140f, cx + 30f, 230f), ink, w = 2f, frac = intro)
        line(ellipse(cx, 142f, 26f, 5f), if (step == 0) acc else mut, w = 1.6f, frac = intro)
        line(pts(cx, 142f, cx, 112f), if (step == 1) acc else ink, w = 2f, frac = intro)
        // the flame: a dark core of vapour, a blue base, a bright yellow body
        val fl = 1f + .1f * sin(t * 9f)
        line(List(21) { i -> val a = i / 20f * 2 * PF; Offset(cx + sin(a) * 18f, 96f - cos(a) * 44f * fl + 10f) }, if (step >= 3) acc else ink, w = 2f, frac = intro)
        line(List(13) { i -> val a = i / 12f * 2 * PF; Offset(cx + sin(a) * 8f, 100f - cos(a) * 16f) }, if (step == 2) acc else mut, w = 1.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 1) for (k in 0 until 4) { val g = (u * .8f + k / 4f) % 1f; dot(cx, lerpF(140f, 112f, g), 2.2f, acc) }
        if (step == 3) for (k in 0 until 6) { val a = k / 6f * 2 * PF; dot(cx + sin(a) * 18f * .9f, 96f - cos(a) * 44f * .9f + 10f, 2f, acc, .5f + .5f * sin(t * 8f + k)) }
        if (step == 4) for (k in 0 until 10) dot(cx - 10f + (k * 7f) % 20f, 70f + (k * 11f) % 34f + sin(t * 5f + k) * 2f, 2f, acc, .9f)
        when (step) {
            0 -> label("the flame melts the wax", 170f, 160f, acc, 17f)
            1 -> label("the wick soaks it up", 170f, 160f, acc, 17f)
            2 -> label("heat turns it to vapour", 170f, 100f, acc, 17f)
            3 -> label("the vapour burns", 170f, 80f, acc, 17f)
            4 -> label("glowing soot: yellow", 170f, 80f, acc, 17f)
        }
        step
    }

    // ---- Plumbing ----

    val waterTower = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 151
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the tower, the pump, the town
        line(rect(40f, 30f, 70f, 50f), if (step == 1) acc else ink, w = 2f, frac = intro)
        line(pts(50f, 80f, 44f, 210f), ink, w = 1.6f, frac = intro); line(pts(100f, 80f, 106f, 210f), ink, w = 1.6f, frac = intro)
        val main = pts(75f, 80f, 75f, 210f, 314f, 210f)
        line(main, if (step == 2) acc else mut, w = 1.8f, frac = intro)
        line(pts(10f, 212f, 322f, 212f), mut, w = 1.2f, frac = intro)
        for (k in 0 until 3) { val x = 170f + k * 50f; line(pts(x, 210f, x, 170f, x + 20f, 156f, x + 40f, 170f, x + 40f, 210f), ink, w = 1.6f, frac = intro, k = k); tapAt(x + 6f, 186f, if (step == 3) acc else ink, intro) }
        line(arc(30f, 196f, 10f), if (step == 0) acc else ink, w = 1.6f, frac = intro)
        val level = when (step) { 0 -> .5f + seg(u, 0f, 2f) * .4f; 4 -> .9f - seg(u, 0f, 1.2f) * .3f + seg(u, 1.4f, 2.4f) * .3f; else -> .9f }
        fill(rect(42f, 78f - 46f * level, 66f, 46f * level), acc, .3f * intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) { for (k in 0 until 4) { val g = (u + k / 4f) % 1f; dot(30f + 0f, lerpF(186f, 80f, g), 2f, acc) }; label("pumped up at night", 120f, 40f, acc, 17f) }
        if (step == 1) label("water stands high", 120f, 40f, acc, 17f)
        if (step == 2) label("its weight: 1 bar per 10 m", 120f, 40f, acc, 17f)
        if (step >= 2) for (k in 0 until 6) { val p = along(main, (t * .3f + k / 6f) % 1f); dot(p.x, p.y, 2f, acc) }
        if (step == 3) { for (k in 0 until 3) drops(186f + k * 50f, 198f, 210f, t, 2, acc); label("steady pressure at every tap", 120f, 40f, acc, 17f) }
        if (step == 4) label("it covers the morning rush", 120f, 40f, acc, 17f)
        step
    }

    val homePump = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 152
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // tank, pump, pressure switch, house tap
        line(rect(14f, 120f, 70f, 90f), if (step == 0) acc else ink, w = 2f, frac = intro)
        fill(rect(16f, 140f, 66f, 68f), acc, .25f * intro)
        val pumpOn = step == 2 || step == 3
        line(arc(130f, 190f, 16f), if (pumpOn) acc else ink, w = 2f, frac = intro)
        if (pumpOn) for (b in 0 until 3) { val a = t * 10f + b * 2.09f; line(pts(130f, 190f, 130f + cos(a) * 12f, 190f + sin(a) * 12f), acc, w = 1.4f, single = true, k = b) }
        val pipe = pts(84f, 190f, 114f, 190f, 146f, 190f, 200f, 190f, 200f, 90f, 290f, 90f)
        line(pipe, ink, w = 1.6f, frac = intro)
        tapAt(290f, 90f, if (step == 1) acc else ink, intro)
        // the pressure gauge
        line(arc(200f, 150f, 18f, PF, 2 * PF, 14), if (step == 2 || step == 4) acc else ink, w = 1.6f, frac = intro)
        val p = when (step) { 0 -> .8f; 1 -> .8f - seg(u, 0f, 1.6f) * .6f; 2 -> .2f; 3 -> .2f + seg(u, 0f, 2f) * .6f; else -> .8f }
        val na = PF + p * PF
        line(pts(200f, 150f, 200f + cos(na) * 14f, 150f + sin(na) * 14f), acc, w = 2f, alpha = intro, single = true)
        label("pressure", 224f, 156f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        if (step == 1 || step == 3) drops(316f, 104f, 140f, t, 3, acc)
        if (pumpOn) for (k in 0 until 5) { val q = along(pipe, (t * .4f + k / 5f) % 1f); dot(q.x, q.y, 2f, acc) }
        when (step) {
            0 -> label("water in the tank", 14f, 40f, acc, 17f)
            1 -> label("a tap opens: pressure falls", 14f, 40f, acc, 17f)
            2 -> label("the switch starts the pump", 14f, 40f, acc, 17f)
            3 -> label("pressure rises", 14f, 40f, acc, 17f)
            4 -> label("the switch stops the pump", 14f, 40f, acc, 17f)
        }
        step
    }

    val tap = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 153
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        if (step <= 1) {
            // the old way: a washer screwed down onto a seat
            line(pts(40f, 180f, 140f, 180f, 140f, 120f, 180f, 120f), ink, w = 2f, frac = intro)
            line(pts(40f, 200f, 160f, 200f, 160f, 140f, 220f, 140f, 220f, 200f, 280f, 200f, 280f, 230f), ink, w = 2f, frac = intro)
            line(pts(150f, 40f, 150f, 108f), ink, w = 3f, frac = intro)
            line(rect(134f, 108f, 32f, 8f), if (step == 1) acc else ink, w = 2f, frac = intro)
            label("washer", 176f, 104f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
            if (t <= 1.8f) return@HowScene -1
            if (step == 0) label("old taps: a washer on a seat", 14f, 30f, acc, 17f)
            if (step == 1) { drops(280f, 232f, 250f, t * .5f, 1, acc); label("worn: drip, drip", 14f, 30f, acc, 17f) }
            return@HowScene step
        }
        // the new way: two ceramic discs, one turned by the handle
        val turn = when (step) { 2 -> 0f; 3 -> seg(u, 0f, 1.6f); else -> 1f }
        line(arc(110f, 120f, 60f), ink, w = 2f)
        line(arc(110f, 120f, 60f).map { Offset(it.x + 120f, it.y) }, ink, w = 2f)
        label("fixed disc", 74f, 210f, mut, 15f); label("turning disc", 190f, 210f, if (step == 3) acc else mut, 15f)
        fill(ellipse(110f, 90f, 16f, 12f), mut, .7f)
        val a = -PF / 2 + (1f - turn) * PF * .6f
        val hx = 230f + cos(a) * 30f; val hy = 120f + sin(a) * 30f
        fill(ellipse(hx, hy, 16f, 12f), if (turn > .9f) acc else mut, .7f)
        if (step == 2) label("modern taps: ceramic discs", 14f, 30f, acc, 17f)
        if (step == 3) label("turn: the holes line up", 14f, 30f, acc, 17f)
        if (step == 4) { drops(170f, 150f, 240f, t, 6, acc); label("water flows", 14f, 30f, acc, 17f) }
        step
    }

    val drainTrap = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 154
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the sink, the U-bend, the pipe to the sewer, and the vent up to the roof
        line(pts(20f, 30f, 40f, 70f, 120f, 70f, 140f, 30f), ink, w = 2f, frac = intro)
        val trap = pts(80f, 70f, 80f, 150f) + arc(100f, 150f, 20f, PF, 0f, 10) + pts(120f, 150f, 120f, 120f, 240f, 120f, 240f, 230f)
        line(trap, ink, w = 2f, frac = intro)
        line(pts(240f, 120f, 240f, 20f), if (step >= 3) acc else ink, w = 2f, frac = intro)
        label("vent", 250f, 40f, if (step >= 3) acc else mut, 15f, seg(t, 1.6f, 2f))
        label("sewer", 250f, 220f, mut, 15f, seg(t, 1.6f, 2f))
        // the water left sitting in the bend
        val seal = if (step == 4 && false) 0f else 1f
        fill(arc(100f, 150f, 18f, 0f, PF, 10) + pts(82f, 136f, 118f, 136f), acc, .4f * intro * seal)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) for (k in 0 until 6) { val p = along(trap, (t * .5f + k / 6f) % 1f); dot(p.x, p.y, 2.2f, acc) }
        if (step == 1) label("a little water stays behind", 14f, 230f, acc, 17f)
        if (step == 2) { for (k in 0 until 4) { val g = (u * .5f + k / 4f) % 1f; line(sineLine(150f + g * 40f - 20f, 160f + g * 40f - 20f, 116f - (1f - g) * 0f, 2f, 1f, t, 6).map { Offset(240f - (it.x - 130f), it.y) }, mut, w = 1.3f, alpha = 1f - g, single = true, k = k) }; label("it blocks the sewer gas", 14f, 230f, acc, 17f) }
        if (step == 3) { for (k in 0 until 4) { val g = (u * .8f + k / 4f) % 1f; arrow(244f, 20f + g * 80f, 244f, 30f + g * 80f, acc, 1f - g) }; label("the vent lets air in", 14f, 230f, acc, 17f) }
        if (step == 4) label("so the seal isn't sucked dry", 14f, 230f, acc, 17f)
        step
    }

    val waterHeater = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 155
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        line(rect(100f, 30f, 110f, 190f), ink, w = 2f, frac = intro)
        line(pts(20f, 200f, 120f, 200f), if (step == 0) acc else ink, w = 1.8f, frac = intro)
        label("cold in", 20f, 190f, mut, 15f, seg(t, 1.6f, 2f))
        line(pts(190f, 40f, 290f, 40f, 290f, 80f), if (step == 3) acc else ink, w = 1.8f, frac = intro)
        label("hot out", 230f, 30f, mut, 15f, seg(t, 1.6f, 2f))
        tapAt(282f, 80f, if (step == 3) acc else ink, intro)
        line(zig(116f, 180f, 196f, 180f, 6, 5f), if (step == 1) acc else ink, w = 2f, frac = intro)
        line(rect(196f, 100f, 14f, 24f), if (step == 4) acc else ink, w = 1.6f, frac = intro)
        label("thermostat", 220f, 120f, if (step == 4) acc else mut, 15f, seg(t, 1.6f, 2f))
        // warm water at the top, cool at the bottom
        hatch(102f, 32f, 106f, 60f, gap = 8f, col = acc, alpha = .4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) for (k in 0 until 4) { val g = (u + k / 4f) % 1f; dot(lerpF(20f, 120f, g), 200f, 2.2f, mut) }
        if (step >= 1 && step <= 2) for (k in 0 until 5) { val g = (t * .4f + k / 5f) % 1f; dot(130f + k * 14f, lerpF(176f, 50f, g), 2.4f, acc, if (step == 2) 1f else .5f) }
        if (step == 3) drops(302f, 94f, 140f, t, 4, acc)
        when (step) {
            0 -> label("cold water in at the bottom", 14f, 244f, acc, 17f)
            1 -> label("the element heats it", 14f, 244f, acc, 17f)
            2 -> label("hot water rises", 14f, 244f, acc, 17f)
            3 -> label("taps draw from the top", 14f, 244f, acc, 17f)
            4 -> label("the thermostat holds the heat", 14f, 244f, acc, 17f)
        }
        step
    }

    val septic = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 156
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        line(rect(70f, 60f, 180f, 140f), ink, w = 2f, frac = intro)
        val inPipe = pts(10f, 80f, 70f, 80f); val outPipe = pts(250f, 100f, 322f, 100f)
        line(inPipe, if (step == 0) acc else ink, w = 1.8f, frac = intro)
        line(outPipe, if (step == 4) acc else ink, w = 1.8f, frac = intro)
        line(sineLine(72f, 248f, 100f, 1.5f, 4f, t * .2f, 30), mut, w = 1.2f, frac = intro, single = true)
        hatch(72f, 176f, 176f, 22f, gap = 5f, col = if (step == 1) acc else mut, alpha = .7f, frac = intro)
        hatch(72f, 92f, 176f, 10f, gap = 9f, col = if (step == 2) acc else mut, alpha = .6f, frac = intro)
        label("scum", 260f, 84f, if (step == 2) acc else mut, 14f, seg(t, 1.6f, 2f))
        label("sludge", 260f, 196f, if (step == 1) acc else mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) for (k in 0 until 4) { val g = (u + k / 4f) % 1f; dot(lerpF(10f, 90f, g), 80f + g * 10f, 2.4f, ink) }
        if (step == 1) for (k in 0 until 4) { val g = (u * .6f + k / 4f) % 1f; dot(110f + k * 30f, lerpF(110f, 178f, g), 2.4f, ink) }
        if (step == 2) for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; dot(130f + k * 30f, lerpF(150f, 98f, g), 2.4f, mut) }
        if (step == 3) for (k in 0 until 6) { val x = 90f + k * 26f; val y = 130f + sin(t * 2f + k) * 20f; line(ellipse(x, y, 5f, 3f, t * 2f + k, t * 2f + k + 2 * PF, 10), acc, w = 1.4f, single = true, k = k) }
        if (step == 4) { for (k in 0 until 4) { val g = (u + k / 4f) % 1f; dot(lerpF(250f, 322f, g), 100f, 2.2f, acc) }; for (k in 0 until 5) dot(260f + k * 14f, 230f, 2f, mut) }
        when (step) {
            0 -> label("waste flows in", 14f, 30f, acc, 17f)
            1 -> label("solids sink: sludge", 14f, 30f, acc, 17f)
            2 -> label("fats float: scum", 14f, 30f, acc, 17f)
            3 -> label("bacteria break things down", 14f, 30f, acc, 17f)
            4 -> label("clear water to the soil", 14f, 30f, acc, 17f)
        }
        step
    }

    val waterHammer = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 157
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        line(pts(10f, 110f, 280f, 110f), ink, w = 2f, frac = intro)
        line(pts(10f, 140f, 280f, 140f), ink, w = 2f, frac = intro)
        val shut = step >= 1 && !(step == 1 && u < .4f)
        line(if (shut) pts(280f, 104f, 280f, 146f) else pts(280f, 104f, 300f, 104f), if (step == 1) acc else ink, w = 3f, frac = intro)
        label("valve", 266f, 96f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        val moving = step == 0 || step == 1 && u < .4f
        for (k in 0 until 10) { val x = if (moving) (t * 80f + k * 27f) % 270f + 10f else 10f + k * 27f; dot(x, 125f, 2.4f, acc, .8f) }
        if (step == 3) { val x = lerpF(276f, 10f, seg(u, 0f, 1.6f)); line(pts(x, 100f, x, 150f), acc, w = 4f, single = true); label("a pressure spike runs back", 14f, 200f, acc, 17f) }
        if (step == 2) label("the water stops at once", 14f, 200f, acc, 17f)
        if (step == 4) {
            label("bang!", 220f, 60f, acc, 26f, 1f - seg(u, .5f, 1f))
            line(rect(200f, 50f, 24f, 58f), ink, w = 1.8f, single = true)
            label("air cushion", 140f, 40f, acc, 15f, seg(u, 1f, 1.4f))
            label("fixed with an air cushion", 14f, 200f, acc, 17f)
        }
        if (step == 0) label("water rushes along", 14f, 200f, acc, 17f)
        if (step == 1) label("the valve snaps shut", 14f, 200f, acc, 17f)
        step
    }

    val cleanWater = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 158
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // four basins in a row, then the pipe to a tap
        val xs = listOf(14f, 90f, 166f, 242f)
        xs.forEachIndexed { i, x -> line(pts(x, 90f, x, 170f, x + 60f, 170f, x + 60f, 90f), if (step == i || (i == 3 && step == 4)) acc else ink, w = 1.8f, frac = intro, k = i) }
        for (i in 0 until 3) line(pts(xs[i] + 60f, 100f, xs[i + 1], 100f), mut, w = 1.4f, frac = intro)
        line(pts(302f, 160f, 322f, 160f, 322f, 200f), ink, w = 1.6f, frac = intro)
        hatch(168f, 140f, 56f, 28f, gap = 5f, col = if (step == 2) acc else mut, alpha = .6f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // muddy water clumping, settling, filtered, dosed
        if (step == 0) for (k in 0 until 8) { val g = seg(u, 0f, 2f); dot(lerpF(24f + (k * 7f) % 40f, 44f, g * .5f), 110f + (k * 11f) % 50f, 2f, ink) }
        if (step >= 1) for (k in 0 until 5) dot(100f + k * 10f, 166f, 3f, ink)
        if (step == 1) for (k in 0 until 4) { val g = seg(u, k * .2f, k * .2f + 1.4f); dot(104f + k * 12f, lerpF(110f, 164f, g), 3.4f, ink) }
        if (step == 2) for (k in 0 until 4) { val g = (u * .6f + k / 4f) % 1f; dot(180f + k * 10f, lerpF(100f, 140f, g), 2f, mut) }
        if (step >= 3) for (k in 0 until 4) bug(260f + (k % 2) * 24f, 120f + (k / 2) * 24f, 5f, if (step == 3) ink else mut, if (step == 3) 1f - seg(u, .4f, 1.4f) else 0f, k)
        if (step >= 3) { val g = (u * 1.4f) % 1f; dot(272f, lerpF(60f, 100f, g), 3f, acc); label("chlorine", 252f, 50f, acc, 15f) }
        if (step == 4) for (k in 0 until 3) { val g = (u + k / 3f) % 1f; dot(322f, lerpF(200f, 230f, g), 2.2f, acc) }
        when (step) {
            0 -> label("a coagulant clumps the dirt", 14f, 230f, acc, 17f)
            1 -> label("the clumps settle", 14f, 230f, acc, 17f)
            2 -> label("sand and gravel filter the rest", 14f, 230f, acc, 17f)
            3 -> label("chlorine kills germs", 14f, 230f, acc, 17f)
            4 -> label("a little stays, guarding the pipes", 14f, 230f, acc, 17f)
        }
        step
    }

    /** A germ: a round body with short spikes. */
    private fun HandPen.bug(x: Float, y: Float, r: Float, col: androidx.compose.ui.graphics.Color, alpha: Float = 1f, k: Int = 0) {
        line(arc(x, y, r, n = 14), col, w = 1.6f, alpha = alpha, single = true, k = k)
        for (s in 0 until 6) { val a = s / 6f * 2 * PF; line(pts(x + cos(a) * r, y + sin(a) * r, x + cos(a) * (r + 4f), y + sin(a) * (r + 4f)), col, w = 1.2f, alpha = alpha, single = true) }
    }
}
