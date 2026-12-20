package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** How things work motion pictures: more of In the kitchen (see HowScenes). */
internal object HowKitchen2 {

    val breadRising = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 31
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the dough swells in step 3 and holds its size in the oven
        val grow = when { step < 3 -> 0f; step == 3 -> seg(u, 0f, 2f); else -> 1f }
        val cx = 120f; val base = 186f
        val rx = 80f + 22f * grow; val ry = 50f + 38f * grow
        val doughCol = if (step == 4) acc else ink
        line(ellipse(cx, base, rx, ry, PF, 2 * PF, 30), doughCol, w = 2.2f, frac = intro)
        line(pts(cx - rx - 14f, base, cx + rx + 14f, base), ink, w = 2f, frac = intro)
        // yeast and the sugars it eats
        val yeast = listOf(Offset(92f, 180f), Offset(128f, 170f), Offset(152f, 186f), Offset(108f, 160f))
        yeast.forEachIndexed { i, y ->
            val sy = base - (base - y.y + 10f) * (ry / 50f)
            line(arc(y.x, sy, 4.5f, n = 12), if (step == 0) acc else ink, w = 1.6f, alpha = intro, single = true, k = i)
            if (step <= 0) {
                val eat = if (step == 0) seg(u, .3f + i * .3f, .8f + i * .3f) else 0f
                val sx = lerpF(y.x + 18f, y.x + 5f, eat)
                dot(sx, sy - 6f, 2f, mut, intro * (1f - eat))
            }
        }
        label("yeast", 24f, 226f, if (step == 0) acc else mut, 16f, seg(t, 1.6f, 2f) * (if (step == 4) 0f else 1f))
        if (t <= 1.8f) return@HowScene -1
        // carbon dioxide bubbles, which grow as they are trapped
        if (step >= 1) for (k in 0 until 9) {
            val bx = cx - rx * .6f + (k % 3) * rx * .6f + sin(k * 2.3f) * 8f
            val by = base - ry * (.25f + (k / 3) * .22f)
            val r = 3f + (if (step >= 2) 2f else 0f) + 5f * grow
            val show = if (step == 1) seg(u, k * .15f, k * .15f + .4f) else 1f
            line(arc(bx, by, r * show, n = 12), if (step == 1) acc else ink, w = 1.3f, alpha = show, single = true, k = k)
        }
        if (step == 1) label("CO₂", 210f, 90f, acc, 18f)
        // gluten's web, stretched round the bubbles
        if (step >= 2) {
            val webA = if (step == 2) seg(u, 0f, 1f) else 1f
            for (k in 0 until 5) {
                val yy = base - ry * (.15f + k * .17f)
                val half = rx * kotlin.math.sqrt((1f - ((base - yy) / ry).let { it * it }).coerceAtLeast(0f)) * .9f
                line(sineLine(cx - half, cx + half, yy, 3f, 3f, k * .3f + t * .1f, 16), if (step == 2) acc else mut, w = 1.1f, alpha = webA * .8f, single = true, k = k)
            }
            if (step == 2) label("gluten web", 206f, 108f, acc, 18f)
        }
        if (step == 3) { arrow(cx, base - ry - 6f, cx, base - ry - 24f, acc); label("swells", 206f, 108f, acc, 18f) }
        // the oven sets the foam
        if (step == 4) {
            line(rect(20f, 22f, 200f, 200f), ink, w = 1.8f, frac = seg(u, 0f, .6f))
            for (k in 0 until 5) flame(50f + k * 36f, 220f, 12f, t, k, acc, seg(u, .3f, .7f))
            label("set", 240f, 108f, acc, 20f, seg(u, .6f, 1f))
        }
        step
    }

    val inductionHob = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 32
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the pan on the glass, the coil underneath
        val glassY = 160f
        line(pts(20f, glassY, 312f, glassY), mut, w = 2f, frac = intro)
        label("glass", 270f, glassY - 6f, mut, 15f, seg(t, 1.6f, 2f))
        val panCol = if (step == 3) acc else ink
        line(pts(80f, 108f, 86f, 156f, 230f, 156f, 236f, 108f), panCol, w = 2.4f, frac = intro)
        line(pts(236f, 116f, 306f, 106f), panCol, w = 3f, frac = intro)
        for (k in 0 until 4) line(ellipse(158f, 190f, 20f + k * 16f, 5f + k * 2f), if (step == 0) acc else ink, w = 1.6f, frac = intro, k = k)
        label("coil", 36f, 196f, if (step == 0) acc else mut, 16f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // alternating current in the coil
        if (step == 0) {
            line(sineLine(36f, 116f, 228f, 7f, 3f, t * 1.5f, 30), acc, w = 1.6f, single = true)
            label("alternating current", 128f, 234f, acc, 17f)
        }
        // the field, flicking back and forth
        if (step >= 1) {
            val flip = sin(t * 9f)
            val a = if (step == 1) .9f else .4f
            for (k in 0 until 3) {
                val r = 28f + k * 18f
                line(ellipse(158f - r, 160f, r * .5f, 42f + k * 8f, -PF * .5f, PF * .5f, 18), acc, w = 1.3f, alpha = a * (.5f + .5f * kotlin.math.abs(flip)), single = true, k = k)
                line(ellipse(158f + r, 160f, r * .5f, 42f + k * 8f, PF * .5f, PF * 1.5f, 18), acc, w = 1.3f, alpha = a * (.5f + .5f * kotlin.math.abs(flip)), single = true, k = k + 3)
            }
            if (step == 1) { arrow(158f, 196f, 158f, if (flip > 0) 116f else 136f, acc); label("changing field", 20f, 40f, acc, 18f) }
        }
        // swirling currents in the base of the pan
        if (step >= 2) for (k in 0 until 4) {
            val ex = 104f + k * 36f
            val spin = t * (if (k % 2 == 0) 5f else -5f)
            line(ellipse(ex, 150f, 13f, 4f, spin, spin + PF * 1.6f, 14), acc, w = 1.5f, alpha = if (step == 2) 1f else .6f, single = true, k = k)
        }
        if (step == 2) label("currents swirl in the iron", 20f, 40f, acc, 18f)
        // the pan heats itself; the glass only warms from the pan
        if (step == 3) {
            dot(158f, 140f, 60f, acc, .1f)
            for (k in 0 until 3) {
                val g = (u * .5f + k / 3f) % 1f
                line(sineLine(120f + k * 34f, 132f + k * 34f, 100f - g * 60f, 3f, 1f, t, 8).map { Offset(it.x + sin(g * 6f) * 3f, it.y) }, mut, w = 1.4f, alpha = 1f - g, single = true, k = k)
            }
            label("the pan heats itself", 20f, 40f, acc, 18f)
        }
        step
    }

    val pressureCooker = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 33
        // three pots: an open pan, a pressure cooker, a pan on Everest
        val names = listOf("open pan", "pressure cooker", "on Everest")
        val temps = listOf(100f, 120f, 70f)
        for (i in 0 until 3) {
            val x = 22f + i * 104f
            val on = i == 1
            val col = if (on) acc else ink
            line(pts(x, 120f, x + 6f, 186f, x + 82f, 186f, x + 88f, 120f), col, w = 2f, frac = intro, k = i)
            if (on) {
                line(arc(x + 44f, 142f, 52f, PF * 1.15f, PF * 1.85f, 16), col, w = 2f, frac = intro)
                line(rect(x + 38f, 78f, 12f, 12f), col, w = 1.6f, frac = intro)
                // the weight jiggles as steam escapes
                if (t > 1.8f) { val j = sin(t * 18f) * 1.5f; line(pts(x + 40f, 76f + j, x + 48f, 76f + j), acc, w = 2f, single = true) }
            }
            line(sineLine(x + 6f, x + 82f, 142f, 1.5f, 3f, t * .5f + i, 20), mut, w = 1.2f, frac = intro, single = true)
            // bubbles: fiercer in the cooker
            if (t > 1.8f) for (k in 0 until 4) {
                val g = (t * .7f + k / 4f + i * .3f) % 1f
                line(arc(x + 18f + k * 16f, 182f - g * 36f, 2.5f, n = 10), mut, w = 1.1f, alpha = 1f - g, single = true, k = k)
            }
            for (k in 0 until 3) flame(x + 24f + k * 20f, 206f, 12f, t, k + i * 3, acc, intro * .7f)
            label(names[i], x + 44f, 236f, if (on) acc else mut, 16f, seg(t, 1.4f, 1.8f), align = 0)
            // the thermometer reading creeps up to where water boils here
            val f = seg(t, 1.8f, 4.2f)
            val reading = 20f + (temps[i] - 20f) * f
            label(String.format(Locale.US, "%d °C", reading.toInt()), x + 44f, 40f, col, 20f, seg(t, 1.6f, 2f), align = 0)
        }
        if (t <= 1.8f) -1 else 0
    }

    val onions = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 34
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the board and the half onion, with its rings
        line(pts(14f, 214f, 220f, 214f), mut, w = 2f, frac = intro)
        for (k in 0 until 4) line(ellipse(96f, 212f, 70f - k * 15f, 64f - k * 14f, PF, 2 * PF, 24), ink, w = if (k == 0) 2.2f else 1.3f, frac = intro, k = k)
        // the knife comes down
        val chop = if (step == 0) seg(u, .1f, .6f) - seg(u, 1.4f, 2f) else 0f
        val ky = 110f + chop * 96f
        val knifeA = if (step <= 0) 1f else 0f
        line(pts(110f, ky, 110f, ky - 60f, 128f, ky - 60f, 122f, ky), if (step == 0) acc else ink, w = 1.8f, frac = intro, alpha = knifeA)
        line(rect(111f, ky - 92f, 10f, 32f), ink, w = 1.6f, frac = intro, alpha = knifeA)
        // the close-up of the broken cells
        val zx = 262f; val zy = 168f
        line(arc(zx, zy, 50f), ink, w = 1.6f, frac = intro)
        for (r in 0 until 3) for (c in 0 until 3) {
            val bx = zx - 36f + c * 24f; val by = zy - 36f + r * 24f
            val broken = step >= 0 && (r + c) % 2 == 0
            if (broken) line(pts(bx, by, bx + 10f, by + 2f, bx + 8f, by + 12f), mut, w = 1.1f, alpha = intro, single = true, k = r * 3 + c)
            else line(rect(bx, by, 22f, 22f), mut, w = 1.1f, alpha = intro, single = true, k = r * 3 + c)
        }
        if (t <= 1.8f) return@HowScene -1
        // enzyme and sulphur compound drift together
        val meet = if (step == 1) seg(u, 0f, 1.4f) else if (step > 1) 1f else 0f
        if (step >= 1) {
            dot(lerpF(zx - 26f, zx - 6f, meet), zy, 5f, acc)
            line(arc(lerpF(zx + 26f, zx + 6f, meet), zy, 5f, n = 12), acc, w = 1.6f, single = true)
            if (step == 1) label("enzyme meets sulphur", 20f, 30f, acc, 18f)
        }
        // the gas rises to the eye, which weeps
        val ex = 242f; val ey = 40f
        line(ellipse(ex, ey, 26f, 12f), ink, w = 1.8f)
        dot(ex, ey, 6f, ink)
        if (step >= 2) for (k in 0 until 3) {
            val g = ((u * .45f + k / 3f) % 1f) * (if (step == 2) seg(u, 0f, .5f) else 1f)
            val gx = lerpF(zx, ex, g) + sin(t * 3f + k) * 6f
            val gy = lerpF(zy - 50f, ey + 16f, g)
            line(sineLine(gx - 8f, gx + 8f, gy, 2.5f, 1.2f, t * 2f + k, 8), acc, w = 1.4f, alpha = if (step == 2) 1f else .6f, single = true, k = k)
        }
        if (step == 2) label("an irritating gas", 20f, 30f, acc, 18f)
        if (step == 3) { line(ellipse(ex, ey, 26f, 12f), acc, w = 2f); label("it stings", 20f, 30f, acc, 18f) }
        if (step == 4) {
            for (k in 0 until 2) {
                val g = (u * .6f + k * .5f) % 1f
                val dx = ex - 20f; val dy = ey + 14f + g * 40f
                line(pts(dx, dy - 5f, dx + 3.5f, dy + 2f, dx, dy + 5f, dx - 3.5f, dy + 2f, dx, dy - 5f), acc, w = 1.4f, alpha = 1f - g * .6f, single = true, k = k)
            }
            label("tears wash it away", 20f, 30f, acc, 18f)
        }
        step
    }

    val foodBrowns = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 35
        val brown = seg(t, 2.2f, 5f)
        // left: a pot of boiling water, the food pale
        line(pts(24f, 96f, 30f, 186f, 134f, 186f, 140f, 96f), ink, w = 2f, frac = intro)
        line(sineLine(30f, 134f, 112f, 1.5f, 3f, t * .5f, 20), mut, w = 1.2f, frac = intro, single = true)
        line(ellipse(82f, 160f, 30f, 12f), ink, w = 1.8f, frac = intro)
        if (t > 1.8f) for (k in 0 until 5) {
            val g = (t * .8f + k / 5f) % 1f
            line(arc(40f + k * 22f, 182f - g * 66f, 2.5f, n = 10), mut, w = 1.1f, alpha = 1f - g, single = true, k = k)
        }
        for (k in 0 until 3) flame(52f + k * 30f, 206f, 12f, t, k, ink, intro * .5f)
        label("100 °C", 82f, 64f, mut, 20f, seg(t, 1.6f, 2f), align = 0)
        label("stays pale", 82f, 236f, mut, 16f, seg(t, 1.6f, 2f), align = 0)
        // right: a hot dry pan, the food browning
        line(pts(186f, 170f, 192f, 186f, 296f, 186f, 302f, 170f), acc, w = 2.4f, frac = intro)
        line(pts(302f, 174f, 326f, 168f), acc, w = 3f, frac = intro)
        line(ellipse(244f, 170f, 34f, 10f, PF, 2 * PF, 14) + listOf(Offset(210f, 172f), Offset(278f, 172f)), ink, w = 1.8f, frac = intro)
        if (brown > 0f) hatch(214f, 162f, 60f * brown, 10f, gap = 4f, col = acc, alpha = .8f)
        if (t > 1.8f) for (k in 0 until 3) {
            val g = (t * .5f + k / 3f) % 1f
            line(sineLine(226f + k * 18f, 238f + k * 18f, 150f - g * 60f, 3f, 1f, t, 8), mut, w = 1.3f, alpha = (1f - g) * .7f, single = true, k = k)
        }
        for (k in 0 until 3) flame(214f + k * 30f, 206f, 14f, t, k + 3, acc, intro * .8f)
        label("170 °C", 244f, 64f, acc, 20f, seg(t, 1.6f, 2f), align = 0)
        label("browns", 244f, 236f, acc, 16f, seg(t, 1.6f, 2f), align = 0)
        if (t <= 1.8f) -1 else 0
    }

    val espresso = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 36
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // boiler, pump with its gauge, the group head and the puck, the cup
        line(rect(20f, 40f, 70f, 90f), if (step == 0) acc else ink, w = 2f, frac = intro)
        line(sineLine(24f, 86f, 64f, 1.5f, 2f, t * .5f, 14), mut, w = 1.2f, frac = intro, single = true)
        label("boiler", 26f, 32f, if (step == 0) acc else mut, 16f, seg(t, 1.6f, 2f))
        val pipe = pts(90f, 110f, 130f, 110f, 130f, 70f, 206f, 70f, 206f, 96f)
        line(pipe, ink, w = 1.6f, frac = intro)
        line(arc(130f, 90f, 14f), if (step == 1) acc else ink, w = 1.8f, frac = intro)
        label("pump", 106f, 128f, if (step == 1) acc else mut, 16f, seg(t, 1.6f, 2f))
        // the gauge
        line(arc(160f, 40f, 18f, PF, 2 * PF, 14), ink, w = 1.6f, frac = intro)
        val bar = when { step < 1 -> 0f; step == 1 -> seg(u, 0f, 1.2f); else -> 1f }
        val na = PF + bar * PF * .9f
        line(160f, 40f, 160f + cos(na) * 14f, 40f + sin(na) * 14f, col = acc, w = 2f, single = true)
        if (step >= 1) label("9 bar", 184f, 40f, if (step == 1) acc else mut, 17f)
        line(rect(178f, 96f, 56f, 14f), ink, w = 1.8f, frac = intro)
        line(rect(184f, 110f, 44f, 12f), if (step == 2) acc else ink, w = 1.6f, frac = intro)
        hatch(186f, 112f, 40f, 9f, gap = 4f, col = mut, alpha = .6f)
        label("coffee", 240f, 122f, if (step == 2) acc else mut, 16f, seg(t, 1.6f, 2f))
        val cup = pts(176f, 172f, 182f, 226f, 230f, 226f, 236f, 172f)
        line(cup, ink, w = 2f, frac = intro)
        line(arc(240f, 198f, 10f, -PF * .5f, PF * .5f, 10), ink, w = 1.6f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) for (k in 0 until 3) flame(36f + k * 20f, 150f, 12f, t, k, acc)
        if (step == 0) label("92 °C", 30f, 172f, acc, 18f)
        // water pushed along the pipe and through the puck
        if (step >= 1 && step <= 3) for (k in 0 until 6) { val p = along(pipe, (t * .5f + k / 6f) % 1f); dot(p.x, p.y, 2.4f, acc, .8f) }
        if (step == 2) for (k in 0 until 4) { val g = (u + k / 4f) % 1f; dot(190f + k * 11f, 112f + g * 10f, 2f, acc) }
        // the shot runs into the cup, timed
        val fillF = when { step < 3 -> 0f; step == 3 -> seg(u, 0f, 2.2f); else -> 1f }
        if (step >= 3) {
            if (step == 3) for (s in listOf(200f, 212f)) line(pts(s, 124f, s, 222f - fillF * 26f), acc, w = 1.6f, single = true)
            fill(pts(181f, 222f - fillF * 26f, 182f, 226f, 230f, 226f, 231f, 222f - fillF * 26f), ink, .35f)
            val secs = if (step == 3) (seg(u, 0f, 2.2f) * 25f).toInt() else 25
            label(String.format(Locale.US, "%d s", secs), 270f, 210f, if (step == 3) acc else mut, 20f)
        }
        if (step == 4) {
            line(sineLine(182f, 230f, 196f - 2f, 1.5f, 2.5f, t * .3f, 16), acc, w = 3f, single = true)
            label("crema", 248f, 176f, acc, 18f)
        }
        step
    }

    val riceCooker = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 37
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the pot, rice, water level
        line(pts(20f, 70f, 24f, 196f, 136f, 196f, 140f, 70f), ink, w = 2f, frac = intro)
        val water = when { step < 2 -> 1f; step == 2 -> 1f - seg(u, 0f, 2.2f); else -> 0f }
        val wy = 160f - water * 50f
        if (water > 0f) line(sineLine(26f, 134f, wy, 1.5f, 3f, t * .4f, 20), acc.takeIf { step == 2 } ?: mut, w = 1.4f, single = true)
        val swell = if (step >= 2) 1f + .5f * (1f - water) else 1f
        for (i in 0 until 14) {
            val gx = 34f + (i % 7) * 15f; val gy = 186f - (i / 7) * 14f - (swell - 1f) * 10f * (i / 7)
            line(ellipse(gx, gy, 5f * swell, 2.6f * swell), ink, w = 1.2f, alpha = intro, single = true, k = i)
        }
        // the heater plate with the sensor's magnet
        line(pts(20f, 206f, 140f, 206f), if (step == 0) acc else ink, w = 3f, frac = intro)
        line(rect(70f, 210f, 20f, 12f), if (step >= 3) acc else ink, w = 1.6f, frac = intro)
        label("sensor", 98f, 224f, if (step >= 3) acc else mut, 15f, seg(t, 1.6f, 2f))
        // the temperature graph
        line(pts(170f, 30f, 170f, 200f, 320f, 200f), mut, w = 1.4f, frac = intro)
        line(pts(166f, 100f, 174f, 100f), mut, w = 1f, frac = intro, single = true)
        label("100 °C", 176f, 96f, mut, 14f, seg(t, 1.6f, 2f))
        label("time", 290f, 222f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // the line is drawn as the steps go by
        val graph = pts(172f, 190f, 210f, 100f, 280f, 100f, 296f, 46f, 316f, 46f)
        val upTo = when (step) { 0 -> seg(u, 0f, 2f) * .3f; 1 -> .3f + seg(u, 0f, 2f) * .2f; 2 -> .5f + seg(u, 0f, 2f) * .22f; 3 -> .72f + seg(u, 0f, 1.4f) * .18f; else -> .9f + seg(u, 0f, 1f) * .1f }
        line(graph, if (step == 3) acc else ink, w = 2f, frac = upTo, single = true)
        val p = along(graph, upTo)
        dot(p.x, p.y, 3.5f, acc)
        if (step == 1) {
            for (k in 0 until 5) { val g = (t * .8f + k / 5f) % 1f; line(arc(36f + k * 22f, 156f - g * 40f, 2.5f, n = 10), mut, w = 1.1f, alpha = 1f - g, single = true, k = k) }
            label("boils at 100 °C", 214f, 150f, acc, 16f)
        }
        if (step == 2) label("water soaks in", 214f, 150f, acc, 16f)
        if (step == 3) label("dry: it jumps", 210f, 36f, acc, 16f)
        if (step == 4) label("keep warm", 30f, 50f, acc, 20f, seg(u, 0f, .4f))
        step
    }

    val nonStick = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 38
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the backbone: a zigzag of carbon atoms
        val n = 7
        val cs = List(n) { Offset(48f + it * 34f, if (it % 2 == 0) 108f else 84f) }
        line(cs, if (step == 0) acc else ink, w = 2f, frac = intro)
        cs.forEachIndexed { i, c -> line(arc(c.x, c.y, 8f, n = 14), if (step == 0) acc else ink, w = 1.6f, alpha = intro, single = true, k = i); label("C", c.x, c.y + 5f, if (step == 0) acc else ink, 13f, seg(t, 1.4f, 1.8f), align = 0) }
        if (t <= 1.8f) return@HowScene -1
        // the fluorine sheath
        if (step >= 1) cs.forEachIndexed { i, c ->
            val show = if (step == 1) seg(u, i * .12f, i * .12f + .5f) else 1f
            for (side in listOf(-1f, 1f)) {
                val fx = c.x + side * 12f; val fy = c.y + (if (i % 2 == 0) 22f else -22f)
                line(pts(c.x, c.y, fx, fy), ink, w = 1.2f, frac = show, single = true)
                line(arc(fx, fy, 8f, n = 14), acc, w = 1.6f, alpha = show * (if (step == 1) 1f else .7f), single = true, k = i * 2 + side.toInt())
            }
        }
        if (step == 1) label("F all round", 200f, 170f, acc, 18f)
        // a food molecule comes close and slides away
        if (step == 2) {
            val g = seg(u, 0f, 2.4f)
            val bounce = if (g < .5f) g * 2f else 2f - g * 2f
            val fx = 90f + g * 160f; val fy = 30f + bounce * 18f
            line(arc(fx, fy, 10f, n = 14), mut, w = 1.6f, single = true)
            label("food", fx + 14f, fy + 4f, mut, 14f)
            label("nothing to grip", 160f, 170f, acc, 18f)
        }
        // the pan, tilted, and the egg sliding off
        if (step == 3) {
            line(pts(30f, 206f, 250f, 226f), acc, w = 3f)
            line(pts(250f, 226f, 312f, 236f), ink, w = 3.4f)
            val g = (u * .6f) % 1f
            val ex = 60f + g * 160f; val ey = 198f + g * 14.5f
            line(ellipse(ex, ey, 22f, 7f), ink, w = 1.6f, alpha = 1f - seg(g, .8f, 1f), single = true)
            dot(ex, ey - 2f, 6f, acc, .8f * (1f - seg(g, .8f, 1f)))
            label("slides off", 160f, 170f, acc, 18f)
        }
        step
    }

    val dishwasher = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 39
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the cabinet, a rack of plates, the heater, the pump, the spray arm
        line(rect(20f, 20f, 200f, 210f), ink, w = 2f, frac = intro)
        for (k in 0 until 5) line(ellipse(56f + k * 32f, 104f, 6f, 40f), ink, w = 1.6f, frac = intro, k = k)
        line(pts(30f, 150f, 210f, 150f), mut, w = 1.2f, frac = intro)
        line(zig(40f, 222f, 200f, 222f, 10, 3f), if (step == 0 || step == 4) acc else ink, w = 1.8f, frac = intro)
        line(arc(250f, 210f, 14f), if (step == 1) acc else ink, w = 1.8f, frac = intro)
        label("pump", 268f, 214f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        val pipe = pts(236f, 210f, 220f, 210f, 220f, 190f, 120f, 190f)
        line(pipe, ink, w = 1.6f, frac = intro)
        val spin = if (t > 1.8f) t * 3f else 0f
        val ax = cos(spin) * 70f; val ay = sin(spin) * 5f
        line(pts(120f - ax, 184f - ay, 120f + ax, 184f + ay), if (step == 2) acc else ink, w = 3f, frac = intro)
        dot(120f, 184f, 3.5f, ink, intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) { dot(200f, 160f, 5f, acc); label("hot water, detergent", 30f, 14f, acc, 16f) }
        if (step == 1) { for (k in 0 until 5) { val p = along(pipe, (u * .9f + k / 5f) % 1f); dot(p.x, p.y, 2.4f, acc) }; label("pumped up", 30f, 14f, acc, 16f) }
        // angled jets: the spray pushes the arm round
        if (step >= 1 && step <= 3) for (side in listOf(-1f, 1f)) {
            val px = 120f + ax * side * .9f; val py = 184f + ay * side * .9f
            for (k in 0 until 3) {
                val g = (t * 1.6f + k / 3f) % 1f
                dot(px - side * g * 12f, py - g * 50f, 2f, acc, (1f - g) * .9f)
            }
        }
        if (step == 2) label("jets push the arm round", 30f, 14f, acc, 16f)
        // enzymes snip starch and protein
        if (step == 3) {
            val zx = 276f; val zy = 90f
            line(arc(zx, zy, 44f), ink, w = 1.6f)
            val cut = seg(u, .4f, 1f)
            line(pts(242f, zy, zx - 4f - cut * 6f, zy), mut, w = 2f, single = true)
            line(pts(zx + 4f + cut * 6f, zy, 310f, zy), mut, w = 2f, single = true)
            line(arc(zx, zy - 12f + cut * 6f, 8f, PF * .1f, PF * .9f, 10), acc, w = 2f, single = true)
            label("enzymes", 244f, 150f, acc, 16f)
        }
        // rinse, then heat to dry
        if (step == 4) {
            for (k in 0 until 5) {
                val g = (u * .5f + k / 5f) % 1f
                line(sineLine(44f + k * 32f, 60f + k * 32f, 140f - g * 100f, 2.5f, 1f, t, 8), acc, w = 1.3f, alpha = 1f - g, single = true, k = k)
            }
            label("rinse, then dry", 30f, 14f, acc, 16f)
        }
        step
    }

    val vacuumFlask = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 40
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val cx = 110f
        // outer and inner walls, the gap between them empty
        val outer = pts(cx - 30f, 30f, cx - 30f, 44f, cx - 56f, 64f, cx - 56f, 220f, cx + 56f, 220f, cx + 56f, 64f, cx + 30f, 44f, cx + 30f, 30f)
        val inner = pts(cx - 20f, 40f, cx - 20f, 56f, cx - 44f, 72f, cx - 44f, 208f, cx + 44f, 208f, cx + 44f, 72f, cx + 20f, 56f, cx + 20f, 40f)
        val wallCol = if (step == 0 || step == 2) acc else ink
        line(outer, wallCol, w = 2f, frac = intro)
        line(inner, wallCol, w = 2f, frac = intro)
        // the hot drink and the stopper
        line(sineLine(cx - 42f, cx + 42f, 100f, 1.5f, 2f, t * .3f, 16), mut, w = 1.4f, frac = intro, single = true)
        line(rect(cx - 18f, 18f, 36f, 26f), if (step == 3) acc else ink, w = 1.8f, frac = intro)
        label("hot", cx - 12f, 160f, acc, 20f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> { label("two walls,", 190f, 90f, acc, 18f); label("nothing between", 190f, 112f, acc, 18f) }
            1 -> {
                // air outside jostles but nothing carries the heat across the gap
                for (k in 0 until 8) {
                    val ax = 200f + (k % 4) * 30f + sin(t * 4f + k) * 6f
                    val ay = 70f + (k / 4) * 60f + cos(t * 3f + k * 2f) * 6f
                    line(arc(ax, ay, 4f, n = 10), mut, w = 1.2f, single = true, k = k)
                }
                label("no air in the gap:", 178f, 190f, acc, 17f)
                label("no conduction,", 178f, 210f, acc, 17f)
                label("no convection", 178f, 230f, acc, 17f)
            }
            2 -> {
                // radiant heat bounces back off the silvering
                for (k in 0 until 3) {
                    val y = 110f + k * 36f
                    val g = (u * .7f + k / 3f) % 1f
                    val x = if (g < .5f) lerpF(cx + 20f, cx + 48f, g * 2f) else lerpF(cx + 48f, cx + 20f, g * 2f - 1f)
                    line(sineLine(x - 10f, x, y + (if (g < .5f) 0f else 8f), 2.5f, 1.5f, t * 2f, 8), acc, w = 1.4f, single = true, k = k)
                }
                label("silvering reflects", 176f, 120f, acc, 18f)
                label("the glow back", 176f, 142f, acc, 18f)
            }
            3 -> {
                for (k in 0 until 2) {
                    val g = (u * .5f + k * .5f) % 1f
                    line(sineLine(cx - 10f + k * 16f, cx + k * 16f, 16f - g * 14f, 2f, 1f, t, 6), acc, w = 1.3f, alpha = 1f - g, single = true, k = k)
                }
                label("only the neck", 176f, 40f, acc, 18f)
                label("lets heat creep out", 176f, 62f, acc, 18f)
            }
        }
        step
    }

    val iceCream = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 41
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the bucket, the can of cream inside, the paddle
        line(pts(20f, 60f, 34f, 226f, 216f, 226f, 230f, 60f), ink, w = 2f, frac = intro)
        val canCol = if (step == 3) acc else ink
        line(rect(92f, 44f, 66f, 160f), canCol, w = 2f, frac = intro)
        label("cream", 100f, 36f, mut, 15f, seg(t, 1.6f, 2f))
        val spin = if (step == 4) t * 5f else 0f
        line(pts(125f, 30f, 125f, 196f), ink, w = 1.6f, frac = intro)
        for (k in 0 until 3) { val y = 80f + k * 40f; val w = cos(spin + k) * 26f; line(pts(125f - w, y, 125f + w, y + 8f), if (step == 4) acc else ink, w = 1.6f, frac = intro, k = k) }
        // the ice, melting as the salt goes in
        val melt = when { step < 1 -> 0f; step == 1 -> seg(u, 0f, 2f); else -> 1f } * .4f
        val cubes = listOf(Offset(48f, 90f), Offset(54f, 140f), Offset(48f, 190f), Offset(184f, 90f), Offset(178f, 140f), Offset(186f, 190f))
        cubes.forEachIndexed { i, c -> val s = 16f * (1f - melt); line(rect(c.x - s / 2f, c.y - s / 2f, s, s), if (step == 1) acc else ink, w = 1.6f, frac = intro, k = i) }
        if (step >= 1) line(sineLine(36f, 88f, 220f - melt * 60f, 1.5f, 2f, t * .3f, 12) , mut, w = 1.2f, single = true)
        if (step >= 1) line(sineLine(162f, 214f, 220f - melt * 60f, 1.5f, 2f, t * .3f + .5f, 12), mut, w = 1.2f, single = true, k = 1)
        // the thermometer in the brine
        line(rect(266f, 40f, 12f, 150f), ink, w = 1.6f, frac = intro)
        line(arc(272f, 200f, 10f), ink, w = 1.6f, frac = intro)
        val temp = when { step < 2 -> 0f; step == 2 -> -18f * seg(u, 0f, 1.6f); else -> -18f }
        val level = 120f - temp * 3.4f
        line(pts(272f, 200f, 272f, level), acc, w = 4f, alpha = intro, single = true)
        dot(272f, 200f, 7f, acc, intro)
        line(262f, 120f, 282f, 120f, col = mut, w = 1f, single = true)
        label("0 °C", 286f, 124f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) {
            for (k in 0 until 8) { val g = (u * .8f + k / 8f) % 1f; dot(40f + (k % 4) * 52f + (k / 4) * 20f, 20f + g * 60f, 1.8f, ink, 1f - g * .5f) }
            label("salt on ice", 30f, 242f, acc, 17f)
        }
        if (step == 1) { for (c in cubes.take(3)) arrow(c.x - 18f, c.y, c.x - 8f, c.y, acc, .8f); label("melting takes in heat", 30f, 242f, acc, 17f) }
        if (step >= 2) label(String.format(Locale.US, "%d °C", temp.toInt()), 286f, level + 4f, acc, 16f)
        if (step == 2) label("brine far below 0 °C", 30f, 242f, acc, 17f)
        if (step == 3) {
            for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; arrow(94f - g * 22f, 70f + k * 50f, 84f - g * 22f, 70f + k * 50f, acc, 1f - g); arrow(156f + g * 22f, 70f + k * 50f, 166f + g * 22f, 70f + k * 50f, acc, 1f - g) }
            label("heat leaves the cream", 30f, 242f, acc, 17f)
        }
        if (step == 4) {
            for (k in 0 until 6) line(arc(104f + (k % 3) * 18f, 160f - (k / 3) * 60f + sin(t * 2f + k) * 4f, 3f, n = 10), mut, w = 1.1f, single = true, k = k)
            label("churn: small crystals, air", 30f, 242f, acc, 17f)
        }
        step
    }
}
