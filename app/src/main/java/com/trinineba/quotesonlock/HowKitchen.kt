package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** How things work motion pictures: In the kitchen (see HowScenes). */
internal object HowKitchen {

    val microwave = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 21
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the oven: cavity, magnetron box and the cup on the turntable
        line(rect(14f, 52f, 200f, 150f), frac = intro)
        line(rect(168f, 60f, 38f, 46f), frac = intro, w = 1.6f)
        label("magnetron", 162f, 44f, mut, 15f, seg(t, 1.6f, 2f))
        line(ellipse(96f, 182f, 56f, 8f), mut, w = 1.4f, frac = intro)
        val cupCol = if (step == 3) acc else ink
        line(pts(70f, 136f, 74f, 178f, 118f, 178f, 122f, 136f), cupCol, frac = intro)
        line(ellipse(96f, 136f, 26f, 5f), cupCol, w = 1.6f, frac = intro)
        line(arc(126f, 156f, 9f, -PF * .5f, PF * .5f, 10), cupCol, w = 1.6f, frac = intro)
        // microwaves bouncing about the box
        if (t > 1.6f) {
            val waveOn = step == 0
            for (k in 0 until 3) {
                val ph = t * 1.5f + k * .33f
                line(sineLine(20f, 166f, 74f + k * 18f, 5f, 6f, -ph), if (waveOn) acc else mut, w = 1.4f, alpha = if (waveOn) .9f else .35f, single = true, k = k)
            }
        }
        // the close-up: water molecules in the food
        val zx = 272f; val zy = 126f
        line(arc(zx, zy, 54f), ink, w = 1.6f, frac = intro)
        line(pts(122f, 146f, zx - 52f, zy + 14f), mut, w = 1f, frac = intro, single = true)
        val mols = listOf(Offset(252f, 104f), Offset(290f, 100f), Offset(270f, 132f), Offset(248f, 150f), Offset(296f, 146f))
        mols.forEachIndexed { i, m ->
            val twist = if (step >= 1) sin(t * 14f + i) * .9f else 0f
            val jx = if (step >= 2) sin(t * 9f + i * 2f) * 4f else 0f
            val jy = if (step >= 2) cos(t * 11f + i) * 3f else 0f
            molecule(m.x + jx, m.y + jy, -PF / 2 + twist + i, if (step == 1 || step == 2) acc else ink, intro)
        }
        if (step == 2) for (k in 0 until 3) line(sineLine(250f + k * 16f, 258f + k * 16f, 176f - u * 10f, 2f, 1.5f, t * 2f, 8).map { Offset(it.y - 176f + 250f + k * 16f, it.x - 80f) }, acc, w = 1.2f, alpha = .7f, single = true)
        label(if (step >= 1) "water twists" else "water", 238f, 204f, if (step == 1) acc else mut, 17f, seg(t, 1.8f, 2.2f))
        // heating from the outer layers in
        if (step == 3) {
            val f = seg(u, .2f, 2f)
            for (k in 0 until 3) {
                val inset = 4f + k * 7f
                line(pts(70f + inset, 140f, 74f + inset, 174f - inset * .3f, 118f - inset, 174f - inset * .3f, 122f - inset, 140f), acc, w = 1.4f, alpha = (f * 3f - k).coerceIn(0f, 1f) * .8f, single = true, k = k)
            }
            label("outside in", 22f, 230f, acc, 18f)
        }
        step
    }

    val fridge = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 22
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        // the box, with food inside and a door
        line(rect(34f, 18f, 160f, 210f), frac = intro)
        line(34f, 92f, 194f, 92f, col = mut, w = 1.2f, frac = intro)
        line(rect(60f, 150f, 30f, 40f), mut, w = 1.4f, frac = intro)
        line(arc(132f, 176f, 16f), mut, w = 1.4f, frac = intro)
        // the loop the refrigerant runs round
        val evap = zig(56f, 40f, 172f, 40f, 7, 8f)
        val toComp = pts(172f, 40f, 182f, 40f, 182f, 214f, 226f, 214f)
        val condenser = zig(250f, 204f, 250f, 40f, 8, 16f)
        val toValve = pts(250f, 40f, 250f, 10f, 214f, 10f)
        val back = pts(206f, 10f, 46f, 10f, 46f, 40f, 56f, 40f)
        val on = { i: Int -> if (step == i) acc else ink }
        line(evap, on(0), w = 2f, frac = intro)
        line(toComp, ink, w = 1.4f, frac = intro)
        line(arc(238f, 214f, 14f), on(1), w = 2f, frac = intro)
        line(pts(252f, 214f, 252f, 204f, 250f, 204f), ink, w = 1.4f, frac = intro)
        line(condenser, on(2), w = 2f, frac = intro)
        line(toValve, ink, w = 1.4f, frac = intro)
        line(pts(206f, 4f, 214f, 16f, 214f, 4f, 206f, 16f, 206f, 4f), on(3), w = 1.8f, frac = intro)
        line(back, ink, w = 1.4f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // refrigerant flowing round
        val loop = evap + toComp + listOf(Offset(252f, 214f), Offset(250f, 204f)) + condenser + toValve + back
        for (k in 0 until 10) { val p = along(loop, (t * .07f + k / 10f) % 1f); dot(p.x, p.y, 2.6f, acc, .85f) }
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        when (step) {
            0 -> { for (k in 0 until 3) { val g = (u * .7f + k / 3f) % 1f; arrow(80f + k * 30f, 84f - g * 30f, 80f + k * 30f, 70f - g * 24f, acc, 1f - g) }; label("takes in heat", 60f, 120f, acc, 18f) }
            1 -> label("squeezed", 196f, 244f, acc, 18f)
            2 -> { for (k in 0 until 3) { val g = (u * .7f + k / 3f) % 1f; line(sineLine(272f + g * 30f, 300f + g * 30f, 80f + k * 50f, 3f, 2f, t * 3f, 10), acc, w = 1.4f, alpha = 1f - g, single = true, k = k) }; label("gives off heat", 238f, 244f, acc, 18f) }
            3 -> label("pressure drops", 120f, 30f, acc, 17f)
        }
        step
    }

    val popcorn = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 23
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val cx = 130f; val cy = 118f
        val temp = when (step) { -1, 0 -> 20f + 60f * seg(u, 0f, 2.4f); 1 -> 80f + 50f * seg(u, 0f, 2.4f); 2 -> 130f + 50f * seg(u, 0f, 2.4f); else -> 180f }
        // the kernel: a tough hull with water and starch inside, until it bursts
        val burst = step >= 3
        val puff = if (step == 4) seg(u, 0f, .8f) else if (step == 3) seg(u, .6f, 1.2f) * .5f else 0f
        if (!burst || step == 3 && u < .6f) {
            val tremble = if (step == 2) sin(t * 50f) * 1.2f else 0f
            val hull = List(31) { i ->
                val a = i / 30f * 2 * PF
                val r = 46f + 14f * cos(a) + tremble
                Offset(cx + cos(a) * r * .8f, cy + sin(a) * r)
            }
            line(hull, if (step == 2 || step == 3) acc else ink, w = 2.4f, frac = intro)
            // starch grains
            for (i in 0 until 9) dot(cx - 20f + (i % 3) * 16f, cy - 18f + (i / 3) * 16f, 2f, mut, intro)
            // water droplets, turning to steam
            listOf(Offset(cx - 14f, cy - 30f), Offset(cx + 18f, cy - 6f), Offset(cx - 6f, cy + 22f), Offset(cx + 20f, cy + 28f)).forEachIndexed { i, p ->
                if (step <= 0) {
                    line(pts(p.x, p.y - 5f, p.x + 3.5f, p.y + 1.5f, p.x, p.y + 4f, p.x - 3.5f, p.y + 1.5f, p.x, p.y - 5f), acc, w = 1.4f, alpha = intro, single = true, k = i)
                } else {
                    val wob = sin(t * 8f + i) * 3f
                    line(sineLine(p.x - 8f + wob, p.x + 8f + wob, p.y, 2f, 1.5f, t * 2f, 10), acc, w = 1.4f, single = true, k = i)
                }
            }
            if (step == 2) for (a in 0 until 8) {
                val ang = a / 8f * 2 * PF
                val r0 = 26f; val r1 = 38f
                arrow(cx + cos(ang) * r0 * .8f, cy + sin(ang) * r0, cx + cos(ang) * r1 * .8f, cy + sin(ang) * r1, acc, .8f)
            }
            if (step == 3 && u < .6f) for (k in 0 until 5) line(pts(cx - 20f + k * 10f, cy - 50f, cx - 16f + k * 10f, cy - 38f, cx - 22f + k * 10f, cy - 30f), acc, w = 1.4f, alpha = seg(u, .2f, .5f), single = true, k = k)
        }
        if (step == 3 && u >= .6f && u < .9f) wash(acc, .12f)
        // the foam of starch, popped
        if (puff > 0f) {
            val r = 34f + 34f * puff
            for (b in 0 until 7) {
                val a = b / 7f * 2 * PF
                line(arc(cx + cos(a) * r * .55f, cy + sin(a) * r * .5f, r * .42f, a - 1.6f, a + 1.6f, 14), ink, w = 2f, k = b * 3)
            }
            if (step == 4) label("sets as foam", 70f, 236f, acc, 18f, seg(u, .8f, 1.2f))
        }
        // the heat underneath, and the thermometer
        for (k in 0 until 5) flame(70f + k * 30f, 222f, 16f, t, k, acc, intro * .8f)
        line(rect(282f, 30f, 14f, 160f), ink, w = 1.6f, frac = intro)
        line(arc(289f, 200f, 12f), ink, w = 1.6f, frac = intro)
        val level = 186f - (temp - 20f) / 160f * 150f
        line(pts(289f, 200f, 289f, level), acc, w = 5f, alpha = intro, single = true)
        dot(289f, 200f, 8f, acc, intro)
        line(278f, 36f, 300f, 36f, col = mut, w = 1f, single = true)
        label("180 °C", 238f, 40f, if (step >= 3) acc else mut, 16f, intro)
        if (t > 1.8f && temp < 170f) label(String.format(Locale.US, "%d °C", temp.toInt()), 224f, level + 5f, if (step >= 3) acc else ink, 18f)
        step
    }

    val kettle = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 24
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val off = step == 4 && u > .5f
        // the kettle: body, spout, lid and handle
        line(pts(54f, 212f, 46f, 90f, 66f, 64f, 150f, 64f, 170f, 90f, 162f, 212f, 54f, 212f), frac = intro)
        line(pts(46f, 120f, 22f, 92f, 16f, 70f), frac = intro, w = 1.8f)
        line(pts(56f, 112f, 30f, 82f), frac = intro, w = 1.4f)
        line(rect(84f, 54f, 48f, 10f), frac = intro, w = 1.6f)
        line(pts(166f, 80f, 214f, 72f, 228f, 110f, 214f, 196f, 168f, 196f), frac = intro, w = 2f)
        // water and the element
        line(sineLine(52f, 164f, 112f, if (step >= 1) 2.5f else 1f, 4f, t * .6f, 30), mut, w = 1.4f, frac = intro, single = true)
        val elOn = !off && step >= 0
        line(zig(66f, 198f, 150f, 198f, 7, 5f), if (step == 0 || (elOn && t > 1.8f)) acc else ink, w = 2f, frac = intro)
        label("element", 66f, 236f, if (step == 0) acc else mut, 16f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // bubbles and steam
        if (!off && step >= 0) for (k in 0 until 6) {
            val g = (t * (if (step >= 1) .9f else .4f) + k / 6f) % 1f
            line(arc(70f + k * 16f + sin(t * 3f + k) * 3f, 194f - g * 80f, 2.5f + g * 2f, n = 10), mut, w = 1.2f, alpha = 1f - g * .7f, single = true, k = k)
        }
        if (step >= 1 && !off) for (k in 0 until 3) {
            val g = (t * .6f + k / 3f) % 1f
            line(sineLine(14f - g * 10f, 30f - g * 10f, 62f - g * 50f, 3f, 1f, t, 8), mut, w = 1.4f, alpha = 1f - g, single = true, k = k)
        }
        // the steam pipe to the bimetal disc by the handle
        val pipe = pts(130f, 68f, 130f, 84f, 176f, 84f, 190f, 98f)
        line(pipe, if (step == 2) acc else mut, w = 1.6f)
        if (step == 2) { val p = along(pipe, (u * .8f) % 1f); dot(p.x, p.y, 3f, acc) }
        val snapped = step == 3 && u > .9f || step == 4
        val disc = if (snapped) arc(196f, 120f, 16f, -PF * .8f, -PF * .2f, 12) else arc(196f, 88f, 16f, PF * .2f, PF * .8f, 12)
        line(disc, if (step == 3) acc else ink, w = 2.4f)
        if (step == 3) label("snap", 222f, 96f, acc, 18f, seg(u, .9f, 1.1f))
        label("bimetal disc", 236f, 62f, if (step == 2 || step == 3) acc else mut, 16f)
        // the switch on the handle
        val sw = if (snapped) -1f else 1f
        line(204f, 150f, 222f, 150f + sw * 12f, col = if (step == 4) acc else ink, w = 3f)
        dot(204f, 150f, 3f, ink)
        dot(236f, 176f, 5f, acc, if (snapped) .0f else .9f)
        line(arc(236f, 176f, 7f), ink, w = 1.4f)
        if (step == 4) label("click: off", 244f, 210f, acc, 18f)
        step
    }

    val toaster = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 25
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val pop = if (step == 4) seg(u, 1f, 1.3f) else 0f
        // the toaster, cut through the slot
        line(pts(40f, 226f, 40f, 90f, 70f, 70f, 250f, 70f, 280f, 90f, 280f, 226f, 40f, 226f), frac = intro)
        line(rect(126f, 70f, 68f, 6f), mut, w = 1.2f, frac = intro)
        // the bread, which browns from the outside
        val by = 84f - pop * 60f
        val brown = when { step < 3 -> 0f; step == 3 -> seg(u, 0f, 2f); else -> 1f }
        line(pts(134f, by + 130f, 134f, by + 6f, 142f, by - 4f, 160f, by - 8f, 178f, by - 4f, 186f, by + 6f, 186f, by + 130f, 134f, by + 130f), if (step == 3) acc else ink, w = 2f, frac = intro)
        if (brown > 0f) { hatch(136f, by + 8f, 8f * brown + 1f, 120f, gap = 5f, col = acc, alpha = .6f); hatch(184f - 8f * brown, by + 8f, 8f * brown + 1f, 120f, gap = 5f, col = acc, alpha = .6f) }
        // the nichrome wires on either side
        val hot = step >= 1 && step < 4 || step == 4 && u < 1f
        val wireCol = if (step == 0 || hot) acc else ink
        line(zig(110f, 92f, 110f, 210f, 9, 6f), wireCol, w = if (hot) 2.4f else 1.6f, frac = intro)
        line(zig(210f, 92f, 210f, 210f, 9, 6f), wireCol, w = if (hot) 2.4f else 1.6f, frac = intro, k = 4)
        if (hot && t > 1.8f) { dot(110f, 150f, 26f, acc, .12f); dot(210f, 150f, 26f, acc, .12f) }
        label("nichrome", 46f, 62f, if (step <= 1) acc else mut, 16f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // current flowing through the wire
        if (step == 0) { val w = zig(110f, 92f, 110f, 210f, 9, 6f); for (k in 0 until 4) { val p = along(w, (u * .6f + k / 4f) % 1f); dot(p.x, p.y, 2.6f, acc) } }
        // heat reaching the bread
        if (step == 2) for (k in 0 until 4) {
            val g = (u * .9f + k / 4f) % 1f
            line(sineLine(118f + g * 10f, 128f + g * 8f, 110f + k * 26f, 2f, 1.5f, t * 2f, 8), acc, w = 1.4f, alpha = 1f - g, single = true, k = k)
            line(sineLine(202f - g * 10f, 192f - g * 8f, 110f + k * 26f, 2f, 1.5f, t * 2f, 8), acc, w = 1.4f, alpha = 1f - g, single = true, k = k + 4)
        }
        // the timer dial and the lever
        val dial = if (step == 4) 1f else 0f
        line(arc(256f, 166f, 12f), if (step == 4) acc else ink, w = 1.6f)
        val a = -PF / 2 + (if (step == 4) seg(u, 0f, 1f) else 0f) * PF * 1.8f + dial * 0f
        line(256f, 166f, 256f + cos(a) * 9f, 166f + sin(a) * 9f, col = acc, w = 1.8f, single = true)
        line(280f, 120f + pop * 0f + (1f - pop) * 40f, 300f, 120f + (1f - pop) * 40f, col = ink, w = 3f)
        if (step == 4) label("pop!", 196f, 40f, acc, 20f, pop)
        step
    }
}
