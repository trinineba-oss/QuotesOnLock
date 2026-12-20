package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** How things work motion pictures: Your body (see HowScenes). */
internal object HowBody {

    /** A receptor: a cup open upward. */
    private fun HandPen.cup(x: Float, y: Float, col: androidx.compose.ui.graphics.Color, frac: Float = 1f, k: Int = 0) =
        line(pts(x - 10f, y - 10f, x - 10f, y, x + 10f, y, x + 10f, y - 10f), col, w = 1.8f, frac = frac, k = k)

    private fun HandPen.hexagon(x: Float, y: Float, r: Float, col: androidx.compose.ui.graphics.Color, alpha: Float = 1f) =
        line(List(7) { i -> val a = i / 6f * 2 * PF; Offset(x + cos(a) * r, y + sin(a) * r) }, col, w = 1.8f, alpha = alpha, single = true)

    /** A germ: a round body with short spikes. */
    private fun HandPen.bug(x: Float, y: Float, r: Float, col: androidx.compose.ui.graphics.Color, alpha: Float = 1f, k: Int = 0) {
        line(arc(x, y, r, n = 14), col, w = 1.6f, alpha = alpha, single = true, k = k)
        for (s in 0 until 6) { val a = s / 6f * 2 * PF; line(pts(x + cos(a) * r, y + sin(a) * r, x + cos(a) * (r + 4f), y + sin(a) * (r + 4f)), col, w = 1.2f, alpha = alpha, single = true) }
    }

    val caffeine = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 111
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a nerve cell's surface with four receptors
        line(sineLine(14f, 318f, 170f, 3f, 3f, 0f, 40), ink, w = 2f, frac = intro)
        val rx = listOf(60f, 130f, 200f, 270f)
        rx.forEachIndexed { i, x -> cup(x, 162f, ink, intro, i) }
        label("receptors", 14f, 200f, mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // adenosine (round) builds up and settles; caffeine (hexagon) gets there first
        val blocked = step == 2 || step == 3 || step == 4 && u < .8f
        val leave = if (step == 4) seg(u, 0f, .8f) else 0f
        rx.forEachIndexed { i, x ->
            val settle = when (step) { 0 -> seg(u, .6f + i * .3f, 1.4f + i * .3f) * .5f; 1 -> .5f + seg(u, i * .2f, .6f + i * .2f) * .5f; 4 -> seg(u, 1f, 1.8f); else -> 0f }
            if (step <= 1 || step == 4) line(arc(x, lerpF(60f + i * 10f, 150f, settle), 7f, n = 12), ink, w = 1.6f, single = true, k = i)
            if (blocked || step == 4 && leave < 1f) hexagon(x, lerpF(150f, 40f, leave), 9f, acc)
            if (step >= 2 && step <= 3) line(arc(x + 22f, 90f + sin(t * 2f + i) * 8f, 7f, n = 12), ink, w = 1.4f, alpha = .7f, single = true, k = i + 4)
        }
        when (step) {
            0 -> label("adenosine builds up", 14f, 30f, acc, 17f)
            1 -> label("it settles in: sleepy", 14f, 30f, acc, 17f)
            2 -> label("caffeine blocks the receptors", 14f, 30f, acc, 17f)
            3 -> label("alert", 14f, 30f, acc, 20f)
            4 -> label("it wears off", 14f, 30f, acc, 17f)
        }
        step
    }

    val sunscreen = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 112
        val names = listOf("SPF 15", "SPF 30", "SPF 50")
        val blocked = listOf("93%", "97%", "98%")
        val through = listOf(14, 30, 50)
        for (i in 0 until 3) {
            val x = 20f + i * 104f
            hatch(x, 196f, 90f, 30f, gap = 8f, col = mut, alpha = .5f, frac = intro)
            line(pts(x, 196f, x + 90f, 196f), ink, w = 2f, frac = intro, k = i)
            fill(rect(x, 168f, 90f, 10f), acc, .4f * intro)
            label(names[i], x + 45f, 30f, if (i == 0) mut else acc, 17f, seg(t, 1.6f, 2f), align = 0)
            label(blocked[i] + " blocked", x + 45f, 246f, if (i == 0) mut else acc, 15f, seg(t, 1.8f, 2.2f), align = 0)
            if (t <= 1.8f) continue
            // rays come down; only one in so many gets through the film
            for (k in 0 until 4) {
                val n = ((t - 1.8f) * 1.6f + k * .25f).toInt()
                val g = ((t - 1.8f) * 1.6f + k * .25f) % 1f
                val passes = (n * 7 + k * 3 + i) % through[i] == 0
                val rx = x + 14f + k * 20f
                val endY = if (passes) 196f else 166f
                val y = lerpF(44f, endY, g)
                line(zig(rx, y - 18f, rx, y, 2, 3f), if (passes) acc else mut, w = 1.4f, alpha = 1f - g * .3f, single = true, k = k + i * 4)
            }
        }
        if (t <= 1.8f) -1 else 0
    }

    val aspirin = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 113
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a cut in the skin, the enzyme beside it, a nerve running off to the brain
        line(pts(14f, 180f, 80f, 180f, 90f, 196f, 100f, 180f, 180f, 180f), if (step == 0) acc else ink, w = 2f, frac = intro)
        val nerve = pts(120f, 160f, 180f, 130f, 240f, 120f, 300f, 60f)
        line(nerve, if (step == 2) acc else ink, w = 1.8f, frac = intro)
        line(arc(306f, 48f, 16f), ink, w = 1.8f, frac = intro)
        label("brain", 280f, 24f, mut, 15f, seg(t, 1.6f, 2f))
        val coxCol = if (step == 1 || step == 3) acc else ink
        for (k in 0 until 2) {
            val cx = 70f + k * 40f; val cy = 130f
            val m = if (step == 3 || step == 4) .1f else .5f + .3f * sin(t * 6f + k)
            line(arc(cx, cy, 14f, m, 2 * PF - m, 16), coxCol, w = 1.8f, frac = intro, k = k)
            if (step >= 3) line(rect(cx + 2f, cy - 6f, 20f, 12f), acc, w = 1.6f, single = true, k = k + 2)
        }
        label("COX", 50f, 104f, coxCol, 16f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // prostaglandins pour out, sensitising the nerve
        val pour = if (step >= 1 && step <= 2) 6 else if (step == 0) 0 else 1
        for (k in 0 until pour) { val g = (t * .6f + k / 6f) % 1f; dot(90f + g * 30f + (k % 2) * 8f, 130f + g * 30f, 2.4f, acc, 1f - g * .5f) }
        val signals = when (step) { 2 -> 6; 0, 1 -> 2; 3 -> 3; else -> 1 }
        for (k in 0 until signals) { val p = along(nerve, (t * .5f + k / signals.toFloat()) % 1f); dot(p.x, p.y, 2.6f, if (step == 2) acc else ink) }
        when (step) {
            0 -> label("an injury", 14f, 236f, acc, 17f)
            1 -> label("COX makes prostaglandins", 14f, 236f, acc, 17f)
            2 -> label("nerves turn sensitive: pain", 14f, 236f, acc, 17f)
            3 -> label("aspirin blocks COX", 14f, 236f, acc, 17f)
            4 -> label("fewer pain signals", 14f, 236f, acc, 17f)
        }
        step
    }

    val colour = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 114
        // yellow light coming in, three kinds of cone answering it
        line(sineLine(14f, 120f, 70f, 8f, 4f, -t * .8f), acc, w = 2f, frac = intro)
        label("yellow light", 14f, 40f, acc, 16f, seg(t, 1.6f, 2f))
        val names = listOf("blue", "green", "red")
        val level = listOf(.35f, .9f, 1f)
        val f = seg(t, 1.8f, 3.4f)
        for (i in 0 until 3) {
            val x = 150f + i * 58f
            line(pts(x, 140f, x - 14f, 110f, x - 8f, 40f, x + 8f, 40f, x + 14f, 110f, x, 140f), if (i == 0) mut else ink, w = 1.8f, frac = intro, k = i)
            val h = 96f * level[i] * f
            fill(pts(x - 10f, 136f - h, x - 10f, 136f, x + 10f, 136f, x + 10f, 136f - h), if (i == 0) mut else acc, .6f)
            label(names[i], x, 160f, mut, 14f, seg(t, 1.6f, 2f), align = 0)
        }
        // and a screen making the same pattern with red and green alone
        val g = seg(t, 3.6f, 4.4f)
        for (k in 0 until 6) { line(rect(150f + k * 16f, 196f, 6f, 20f), mut, w = 1.2f, alpha = g, single = true, k = k); line(rect(157f + k * 16f, 196f, 6f, 20f), acc, w = 1.2f, alpha = g, single = true, k = k + 6) }
        label("red + green dots look yellow", 14f, 244f, acc, 16f, g)
        if (t <= 1.8f) -1 else 0
    }

    val fever = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 115
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the body's temperature and the brain's set point, on one thermometer
        val ty = { c: Float -> 200f - (c - 36f) * 40f }
        line(rect(250f, 50f, 16f, 154f), ink, w = 1.6f, frac = intro)
        line(arc(258f, 214f, 14f), ink, w = 1.6f, frac = intro)
        for (c in listOf(37, 39)) { line(pts(270f, ty(c.toFloat()), 278f, ty(c.toFloat())), mut, w = 1f, frac = intro, single = true); label("$c °C", 282f, ty(c.toFloat()) + 5f, mut, 14f, seg(t, 1.6f, 2f)) }
        val setp = when (step) { -1, 0 -> 37f; 1 -> 37f + 2f * seg(u, 0f, 1.6f); 2, 3 -> 39f; else -> 39f - 2f * seg(u, 0f, 1f) }
        val temp = when (step) { -1, 0, 1, 2 -> 37f; 3 -> 37f + 2f * seg(u, 0f, 2f); else -> 39f - 2f * seg(u, .4f, 2.2f) }
        line(pts(258f, 214f, 258f, ty(temp)), acc, w = 5f, alpha = intro, single = true)
        dot(258f, 214f, 9f, acc, intro)
        line(pts(236f, ty(setp), 248f, ty(setp)), if (step == 1) acc else ink, w = 2.4f, alpha = intro, single = true)
        label("set point", 160f, ty(setp) + 5f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        // a person
        val shiver = if (step == 2 || step == 3 && u < 1f) sin(t * 40f) * 2f else 0f
        line(arc(80f + shiver, 70f, 18f), ink, w = 2f, frac = intro)
        line(pts(40f + shiver, 200f, 46f + shiver, 110f, 64f + shiver, 94f, 96f + shiver, 94f, 114f + shiver, 110f, 120f + shiver, 200f), ink, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { for (k in 0 until 3) bug(30f + k * 40f, 230f, 6f, acc, 1f, k); label("immune signals", 14f, 30f, acc, 17f) }
            1 -> label("the thermostat is turned up", 14f, 30f, acc, 17f)
            2 -> { for (s in listOf(-1f, 1f)) line(pts(80f + s * 54f, 130f, 80f + s * 60f, 140f, 80f + s * 54f, 150f), acc, w = 1.4f, single = true); label("shivering, you feel cold", 14f, 30f, acc, 17f) }
            3 -> label("you warm up to match", 14f, 30f, acc, 17f)
            4 -> { for (k in 0 until 3) { val g = (u * .7f + k / 3f) % 1f; dot(66f + k * 14f, 64f + g * 30f, 2.6f, acc, 1f - g) }; label("it breaks: you sweat", 14f, 30f, acc, 17f) }
        }
        step
    }

    val antibiotics = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 116
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a bacterium with its wall, getting ready to divide
        val cx = 110f; val cy = 120f
        val burst = if (step == 2) seg(u, .6f, 1.2f) else if (step >= 3) 1f else 0f
        val wallGap = if (step >= 1) .25f + .3f * seg(u, 0f, 1f) * (if (step == 1) 1f else 0f) + (if (step >= 2) .55f else 0f) else 0f
        if (burst < 1f) {
            val body = List(33) { i -> val a = i / 32f * 2 * PF; Offset(cx + cos(a) * 70f * (1f + burst * .2f), cy + sin(a) * 40f * (1f + burst * .2f)) }
            line(body, ink, w = 2f, frac = intro, alpha = 1f - burst)
            // the wall: a ring of bricks, with gaps once penicillin bites
            for (k in 0 until 16) {
                val a = k / 16f * 2 * PF
                val missing = step >= 1 && (k * 7) % 16 < (wallGap * 16).toInt()
                if (!missing) line(pts(cx + cos(a) * 78f, cy + sin(a) * 48f, cx + cos(a + .3f) * 78f, cy + sin(a + .3f) * 48f), if (step == 0) acc else ink, w = 3f, alpha = intro * (1f - burst), single = true, k = k)
            }
        } else for (k in 0 until 8) { val a = k / 8f * 2 * PF; line(pts(cx + cos(a) * 60f, cy + sin(a) * 40f, cx + cos(a) * 76f, cy + sin(a) * 50f), mut, w = 1.6f, single = true, k = k) }
        if (step == 2 && burst > .3f) wash(acc, .06f)
        // our own cell: no wall to attack
        line(arc(262f, 120f, 34f), if (step == 3) acc else ink, w = 2f, frac = intro)
        dot(262f, 120f, 8f, mut, intro)
        label("our cell", 236f, 176f, mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        if (step == 1 || step == 2) for (k in 0 until 6) { val a = k / 6f * 2 * PF + t * .3f; line(rect(cx + cos(a) * 92f - 5f, cy + sin(a) * 60f - 3f, 10f, 6f), acc, w = 1.4f, single = true, k = k) }
        when (step) {
            0 -> label("bacteria build walls to divide", 14f, 30f, acc, 17f)
            1 -> label("penicillin blocks the building", 14f, 30f, acc, 17f)
            2 -> label("weakened, they burst", 14f, 30f, acc, 17f)
            3 -> label("our cells have no such wall", 14f, 30f, acc, 17f)
            4 -> { val n = 1 + (seg(u, 0f, 2f) * 3f).toInt(); for (k in 0 until n) line(ellipse(80f + k * 30f, 210f, 12f, 7f), acc, w = 1.6f, single = true, k = k); label("survivors can pass on resistance", 14f, 30f, acc, 17f) }
        }
        step
    }

    val soreMuscles = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 117
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // an arm lowering a weight
        val lower = if (step == 0) seg(u, 0f, 2f) else 1f
        val elbow = Offset(60f, 120f)
        val a = -PF / 3 + lower * PF / 2.4f
        val hand = Offset(elbow.x + cos(a) * 60f, elbow.y + sin(a) * 60f)
        line(pts(20f, 60f, elbow.x, elbow.y), ink, w = 3f, frac = intro)
        line(listOf(elbow, hand), ink, w = 3f, frac = intro)
        line(rect(hand.x - 10f, hand.y, 20f, 16f), if (step == 0) acc else ink, w = 1.8f, frac = intro)
        // the close-up of muscle fibres
        val thick = if (step == 4) 1.4f else 1f
        for (k in 0 until 6) {
            val y = 60f + k * 16f
            line(pts(150f, y, 316f, y), ink, w = 1.6f * thick, frac = intro, k = k)
            if (step >= 1 && step <= 3 && k % 2 == 1) line(zig(200f + k * 10f, y - 4f, 220f + k * 10f, y + 4f, 2, 3f), acc, w = 1.6f, single = true, k = k)
        }
        line(rect(146f, 48f, 174f, 100f), mut, w = 1.2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 2) for (k in 0 until 6) { val g = (u * .6f + k / 6f) % 1f; dot(lerpF(150f, 230f, g), 160f - g * 40f + k * 4f, 3f, acc, .8f) }
        // soreness over the next days
        if (step == 3) {
            line(pts(160f, 230f, 316f, 230f), mut, w = 1.2f)
            val curve = List(31) { i -> val d = i / 30f * 3f; Offset(160f + d * 52f, 230f - 50f * d * kotlin.math.exp(1f - d)) }
            line(curve, acc, w = 2f, frac = seg(u, 0f, 2f), single = true)
            for (d in 1..3) label("day $d", 160f + d * 52f, 246f, mut, 13f, align = 0)
        }
        when (step) {
            0 -> label("lowering a weight", 14f, 30f, acc, 17f)
            1 -> label("tiny strains", 150f, 176f, acc, 17f)
            2 -> label("repair over days", 150f, 196f, acc, 17f)
            3 -> label("soreness peaks", 14f, 30f, acc, 17f)
            4 -> label("tougher next time", 150f, 176f, acc, 17f)
        }
        step
    }

    val wounds = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 118
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // skin in section with a gash
        val gap = when (step) { 2 -> 1f - seg(u, 0f, 2f); 3 -> 0f; else -> 1f }
        line(pts(14f, 110f, 140f, 110f, 156f, 110f + 70f * gap), ink, w = 2f, frac = intro)
        line(pts(176f, 110f + 70f * gap, 192f, 110f, 318f, 110f), ink, w = 2f, frac = intro)
        hatch(14f, 112f, 304f, 90f, gap = 10f, col = mut, alpha = .35f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { for (k in 0 until 6) line(pts(146f + k * 6f, 104f, 160f + k * 4f, 140f), acc, w = 1.2f, alpha = seg(u, k * .1f, k * .1f + .4f), single = true, k = k); label("seconds: a clot seals it", 14f, 40f, acc, 18f) }
            1 -> {
                for (k in 0 until 3) bug(130f + k * 30f, 150f + k * 6f, 5f, ink, 1f - seg(u, 1f + k * .3f, 1.6f + k * .3f), k)
                for (k in 0 until 2) { val g = seg(u, 0f, 1.4f); line(arc(lerpF(60f + k * 200f, 140f + k * 40f, g), 160f, 10f, n = 14), acc, w = 1.8f, single = true, k = k) }
                label("days: immune cells clear germs", 14f, 40f, acc, 18f)
            }
            2 -> { for (k in 0 until 8) line(pts(160f + (k % 4) * 4f, 180f - k * 8f * (1f - gap), 172f, 176f - k * 8f * (1f - gap)), acc, w = 1.2f, single = true, k = k); label("weeks: new tissue fills in", 14f, 40f, acc, 18f) }
            3 -> { line(pts(150f, 110f, 182f, 110f), acc, w = 3f * (1f - seg(u, 0f, 2f) * .6f)); label("months: the scar remodels", 14f, 40f, acc, 18f) }
        }
        step
    }

    val bloodTypes = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 119
        val types = listOf("A", "B", "AB", "O")
        for (i in 0 until 4) {
            val cx = 46f + i * 80f; val cy = 110f
            line(arc(cx, cy, 30f), ink, w = 2f, frac = intro, k = i)
            line(arc(cx, cy, 14f), mut, w = 1.2f, frac = intro, k = i + 4)
            label(types[i], cx, cy + 66f, if (i == 3) acc else ink, 22f, seg(t, 1.6f, 2f), align = 0)
            if (t <= 1.8f) continue
            val hasA = i == 0 || i == 2; val hasB = i == 1 || i == 2
            for (k in 0 until 6) {
                val a = k / 6f * 2 * PF + .3f
                val show = seg(t, 1.8f + k * .2f + i * .3f, 2.2f + k * .2f + i * .3f)
                val mx = cx + cos(a) * 36f; val my = cy + sin(a) * 36f
                if (hasA && (k % 2 == 0 || !hasB)) line(pts(mx, my - 5f, mx + 5f, my + 4f, mx - 5f, my + 4f, mx, my - 5f), acc, w = 1.6f, alpha = show, single = true, k = k)
                if (hasB && (k % 2 == 1 || !hasA)) line(arc(mx, my, 4f, n = 10), ink, w = 1.6f, alpha = show, single = true, k = k)
            }
        }
        label("▲ A marker", 14f, 230f, acc, 16f, seg(t, 2f, 2.4f))
        label("● B marker", 130f, 230f, ink, 16f, seg(t, 2f, 2.4f))
        label("O: neither", 240f, 230f, acc, 16f, seg(t, 4f, 4.4f))
        if (t <= 1.8f) -1 else 0
    }

    val hiccups = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 120
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the chest: lungs over the domed diaphragm, the windpipe and vocal cords above
        val jerk = if (step == 1) seg(u, 0f, .2f) - seg(u, 1.4f, 2.2f) else if (step == 2) 1f - seg(u, 1f, 2f) else 0f
        val dome = List(21) { i -> val f = i / 20f; Offset(50f + f * 200f, 190f - (36f - 26f * jerk) * sin(PF * f)) }
        line(dome, if (step == 1) acc else ink, w = 2.6f, frac = intro)
        line(pts(150f, 40f, 150f, 90f), ink, w = 2f, frac = intro)
        line(ellipse(108f, 130f, 40f, 46f + 6f * jerk), ink, w = 1.8f, frac = intro)
        line(ellipse(192f, 130f, 40f, 46f + 6f * jerk), ink, w = 1.8f, frac = intro)
        val shut = step == 3 && u > .2f
        line(if (shut) pts(140f, 54f, 160f, 54f) else pts(140f, 50f, 148f, 56f), if (step == 3) acc else ink, w = 2.4f, frac = intro)
        if (!shut) line(pts(160f, 50f, 152f, 56f), if (step == 3) acc else ink, w = 2.4f, frac = intro)
        label("vocal cords", 170f, 58f, mut, 14f, seg(t, 1.6f, 2f))
        label("diaphragm", 254f, 196f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { for (k in 0 until 3) bug(260f, 80f + k * 30f, 4f, mut, 1f, k); line(zig(250f, 100f, 210f, 170f, 4, 4f), acc, w = 1.4f); label("a nerve gets irritated", 14f, 30f, acc, 17f) }
            1 -> label("the diaphragm jerks down", 14f, 30f, acc, 17f)
            2 -> { for (k in 0 until 3) { val g = (u * 1.2f + k / 3f) % 1f; arrow(150f, 20f + g * 40f, 150f, 30f + g * 40f, acc, 1f - g) }; label("air rushes in", 14f, 30f, acc, 17f) }
            3 -> label("hic!", 200f, 30f, acc, 26f, seg(u, .2f, .4f))
        }
        step
    }

    val sleep = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 121
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a day across the page: morning, evening, night, morning
        val x0 = 20f; val x1 = 316f; val base = 200f
        line(pts(x0, base, x1, base), mut, w = 1.4f, frac = intro)
        label("morning", x0, 222f, mut, 14f, seg(t, 1.6f, 2f)); label("evening", 150f, 222f, mut, 14f, seg(t, 1.6f, 2f), align = 0); label("morning", x1, 222f, mut, 14f, seg(t, 1.6f, 2f), align = 1)
        fill(rect(190f, 40f, 110f, 160f), mut, .12f * intro)
        if (t <= 1.8f) return@HowScene -1
        val f = when (step) { 0 -> seg(u, 0f, 2f) * .55f; 1 -> .55f + seg(u, 0f, 2f) * .1f; 2 -> .65f; 3 -> .65f + seg(u, 0f, 2f) * .25f; else -> .9f + seg(u, 0f, 1f) * .1f }
        val px = { g: Float -> lerpF(x0, x1, g) }
        // sleep pressure: climbs all day, falls in sleep
        val pressure = List(41) { i -> val g = i / 40f; Offset(px(g), base - (if (g < .6f) g / .6f * 120f else 120f * (1f - (g - .6f) / .4f))) }
        line(pressure, ink, w = 2f, frac = f, single = true)
        label("adenosine", 30f, 120f, ink, 15f, if (step == 0) 1f else .6f)
        // melatonin rises as light fades
        if (step >= 1) { val mel = List(21) { i -> val g = .45f + i / 20f * .45f; Offset(px(g), base - 90f * sin(PF * (g - .45f) / .45f)) }; line(mel, acc, w = 2f, frac = if (step == 1) seg(u, 0f, 2f) else 1f, single = true); label("melatonin", 160f, 80f, acc, 15f) }
        if (step == 2) { line(pts(px(.62f), 40f, px(.62f), base), acc, w = 1.4f, single = true); label("both say: sleep", 200f, 30f, acc, 17f) }
        // the cycles of the night
        if (step >= 3) { val cyc = List(41) { i -> val g = .63f + i / 40f * .3f; Offset(px(g), 180f - 12f * (1f - cos(g * 2 * PF * 14f)) / 2f) }; line(cyc, acc, w = 1.6f, frac = if (step == 3) seg(u, 0f, 2f) else 1f, single = true); if (step == 3) label("90-minute cycles", 196f, 30f, acc, 17f) }
        if (step == 4) label("cleared: awake", 196f, 30f, acc, 17f)
        step
    }

    val sneezing = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 122
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a head in profile facing right, the chest below
        val chest = when (step) { 2 -> seg(u, 0f, 1.6f); 3 -> 1f; 4 -> 1f - seg(u, 0f, .3f); else -> 0f }
        line(pts(80f, 30f, 120f, 26f, 140f, 50f, 148f, 70f, 164f, 84f, 148f, 92f, 150f, 110f, 136f, 124f, 100f, 130f, 90f, 160f), ink, w = 2f, frac = intro)
        line(pts(80f, 30f, 60f, 60f, 64f, 110f, 76f, 130f, 70f, 160f), ink, w = 2f, frac = intro)
        line(ellipse(90f, 210f, 50f + 8f * chest, 36f + 6f * chest), if (step == 3) acc else ink, w = 2f, frac = intro)
        val brain = Offset(96f, 64f)
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { for (k in 0 until 4) { val g = seg(u, k * .2f, k * .2f + 1f); dot(lerpF(220f, 156f, g), 86f + k * 4f, 2.4f, mut) }; label("something tickles the nose", 170f, 30f, acc, 16f) }
            1 -> { line(pts(156f, 86f, brain.x, brain.y), acc, w = 1.4f, single = true); val g = (u * .8f) % 1f; dot(lerpF(156f, brain.x, g), lerpF(86f, brain.y, g), 3f, acc); line(arc(brain.x, brain.y, 10f), acc, w = 1.6f); label("a signal to the brainstem", 170f, 30f, acc, 16f) }
            2 -> { for (k in 0 until 3) { val g = (u + k / 3f) % 1f; arrow(170f - g * 10f, 100f, 156f - g * 10f, 100f, acc, 1f - g) }; label("a deep breath, throat closes", 170f, 30f, acc, 16f) }
            3 -> label("pressure builds", 170f, 30f, acc, 16f)
            4 -> { for (k in 0 until 15) { val g = seg(u, .1f, 1.2f); val a = -.35f + (k % 5) * .17f; val r = g * 150f * (.45f + (k / 5) * .28f); dot(156f + cos(a) * r, 100f + sin(a) * r, 2.2f, acc, 1f - g * .5f) }; label("whoosh", 210f, 60f, acc, 20f, seg(u, .1f, .3f)) }
        }
        step
    }
}
