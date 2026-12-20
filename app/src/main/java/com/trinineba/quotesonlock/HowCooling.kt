package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** How things work motion pictures: Cooling and heating (see HowScenes). */
internal object HowCooling {

    /** Refrigerant dots running round a loop, faster where it is squeezed. */
    private fun HandPen.flow(loop: List<Offset>, t: Float, n: Int = 12) {
        for (k in 0 until n) { val p = along(loop, (t * .07f + k / n.toFloat()) % 1f); dot(p.x, p.y, 2.6f, acc, .85f) }
    }

    /** A valve: a bow-tie on the pipe. */
    private fun HandPen.valve(x: Float, y: Float, col: androidx.compose.ui.graphics.Color, vertical: Boolean = true) {
        if (vertical) line(pts(x - 8f, y - 6f, x + 8f, y + 6f, x + 8f, y - 6f, x - 8f, y + 6f, x - 8f, y - 6f), col, w = 1.8f)
        else line(pts(x - 6f, y - 8f, x + 6f, y + 8f, x - 6f, y + 8f, x + 6f, y - 8f, x - 6f, y - 8f), col, w = 1.8f)
    }

    val airConditioning = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 51
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val on = { i: Int -> if (step == i) acc else ink }
        // the wall between the room and outside
        line(pts(174f, 16f, 174f, 236f), mut, w = 3f, frac = intro)
        label("inside", 20f, 240f, mut, 16f, seg(t, 1.6f, 2f))
        label("outside", 250f, 24f, mut, 16f, seg(t, 1.6f, 2f))
        // indoor unit and its coil, outdoor unit with fan, compressor and coil
        line(rect(24f, 30f, 120f, 40f), ink, w = 1.8f, frac = intro)
        val coilIn = zig(36f, 46f, 132f, 46f, 7, 6f)
        val toComp = pts(132f, 46f, 160f, 46f, 160f, 214f, 280f, 214f)
        val condenser = zig(300f, 150f, 214f, 150f, 7, 7f)
        val toCond = pts(304f, 214f, 316f, 214f, 316f, 150f, 300f, 150f)
        val back = pts(214f, 150f, 188f, 150f, 188f, 60f, 30f, 60f, 30f, 46f, 36f, 46f)
        line(rect(198f, 126f, 126f, 104f), ink, w = 1.8f, frac = intro)
        line(coilIn, on(0), w = 2f, frac = intro)
        line(toComp, ink, w = 1.4f, frac = intro)
        line(arc(292f, 214f, 12f), on(1), w = 2f, frac = intro)
        line(toCond, ink, w = 1.4f, frac = intro)
        line(condenser, on(2), w = 2f, frac = intro)
        line(back, ink, w = 1.4f, frac = intro)
        valve(188f, 104f, on(3))
        val spin = if (t > 1.8f) t * 6f else 0f
        line(arc(244f, 188f, 20f), ink, w = 1.4f, frac = intro)
        for (b in 0 until 3) { val a = spin + b * 2.09f; line(pts(244f, 188f, 244f + cos(a) * 17f, 188f + sin(a) * 17f), ink, w = 1.6f, frac = intro, k = b) }
        if (t <= 1.8f) return@HowScene -1
        flow(coilIn + toComp + listOf(Offset(304f, 214f)) + toCond.drop(1) + condenser.drop(1) + back.drop(1), t, 14)
        when (step) {
            0 -> {
                for (k in 0 until 4) { val g = (u * .6f + k / 4f) % 1f; line(sineLine(34f + k * 28f, 50f + k * 28f, 84f + g * 90f, 2.5f, 1f, t, 8), acc, w = 1.4f, alpha = 1f - g, single = true, k = k) }
                label("cool air", 40f, 200f, acc, 18f)
            }
            1 -> label("squeezed", 220f, 112f, acc, 18f)
            2 -> { for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; line(sineLine(220f + k * 30f, 236f + k * 30f, 118f - g * 70f, 2.5f, 1f, t, 8), acc, w = 1.4f, alpha = 1f - g, single = true, k = k) }; label("heat out", 214f, 112f, acc, 18f) }
            3 -> label("pressure drops", 196f, 100f, acc, 17f)
        }
        step
    }

    val thermostat = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 52
        // the room temperature, overshooting a little each way
        fun tempAt(time: Float): Float {
            if (time <= 1.8f) return 18.4f
            val s = HowScenes.stepOf(time, 1.8f, 2.4f, 4)
            val f = seg(HowScenes.inStep(time, 1.8f, 2.4f), 0f, 2.4f)
            return when (s) { 0 -> lerpF(18.4f, 18f, f); 1 -> lerpF(18f, 21f, f); 2 -> lerpF(21f, 21.3f, f); else -> lerpF(21.3f, 18.4f, f) }
        }
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 4)
        val heating = step == 1 || step == 2
        val temp = tempAt(t)
        // the thermostat on the wall: a dial with the set point
        line(arc(56f, 70f, 32f), ink, w = 2f, frac = intro)
        label("set 20 °C", 56f, 124f, mut, 16f, seg(t, 1.6f, 2f), align = 0)
        label(String.format(Locale.US, "%.1f°", temp), 56f, 78f, if (step == 0 || step == 2) acc else ink, 20f, seg(t, 1.6f, 2f), align = 0)
        // the radiator
        for (k in 0 until 5) line(rect(20f + k * 16f, 160f, 12f, 60f), if (heating) acc else ink, w = 1.6f, frac = intro, k = k)
        line(pts(16f, 222f, 104f, 222f), ink, w = 1.6f, frac = intro)
        if (heating && t > 1.8f) for (k in 0 until 3) {
            val g = (t * .5f + k / 3f) % 1f
            line(sineLine(30f + k * 24f, 42f + k * 24f, 150f - g * 30f, 2.5f, 1f, t, 8), acc, w = 1.4f, alpha = 1f - g, single = true, k = k)
        }
        // the graph: the last eight seconds of room temperature
        val gx0 = 140f; val gx1 = 318f; val gy = { c: Float -> 200f - (c - 17.5f) * 40f }
        line(pts(gx0, 30f, gx0, 210f, gx1, 210f), mut, w = 1.4f, frac = intro)
        line(pts(gx0, gy(20f), gx1, gy(20f)), mut, w = 1f, frac = intro, single = true)
        label("20 °C", gx0 + 4f, gy(20f) - 6f, mut, 14f, seg(t, 1.6f, 2f))
        label("time", 286f, 230f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        val trace = List(41) { i -> val back = (40 - i) / 40f * 8f; Offset(lerpF(gx0, gx1, i / 40f), gy(tempAt(t - back))) }.filterIndexed { i, _ -> t - (40 - i) / 40f * 8f > 0f }
        if (trace.size > 1) line(trace, ink, w = 2f, single = true)
        dot(gx1, gy(temp), 4f, acc)
        when (step) {
            0 -> label("too cold", 150f, 26f, acc, 18f)
            1 -> label("heating on", 150f, 26f, acc, 18f)
            2 -> label("warm enough", 150f, 26f, acc, 18f)
            3 -> label("heating off", 150f, 26f, acc, 18f)
        }
        step
    }

    val heatPumps = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 53
        // the house, and the heat pump outside it
        line(pts(20f, 120f, 90f, 60f, 160f, 120f), ink, w = 2f, frac = intro)
        line(rect(32f, 120f, 116f, 96f), ink, w = 2f, frac = intro)
        line(rect(170f, 170f, 50f, 46f), acc, w = 1.8f, frac = intro)
        line(arc(195f, 193f, 14f), acc, w = 1.4f, frac = intro)
        line(pts(170f, 196f, 148f, 196f), ink, w = 1.4f, frac = intro)
        line(pts(14f, 218f, 230f, 218f), mut, w = 1.4f, frac = intro)
        // the bars: what goes in, what comes out
        val f = seg(t, 2f, 4f)
        line(rect(248f, 200f - 40f * f, 26f, 40f * f + .1f), mut, w = 1.8f, single = true)
        line(rect(286f, 200f - 140f * f, 26f, 140f * f + .1f), acc, w = 1.8f, single = true)
        if (f > 0f) { hatch(288f, 202f - 140f * f, 22f, 138f * f, gap = 6f, col = acc, alpha = .5f) }
        label("1 in", 261f, 222f, mut, 16f, seg(t, 1.6f, 2f), align = 0)
        label("3–4 out", 299f, 240f, acc, 16f, seg(t, 1.6f, 2f), align = 0)
        if (t <= 1.8f) return@HowScene -1
        // electricity in: one unit
        val bolt = pts(214f, 120f, 204f, 140f, 214f, 140f, 202f, 162f)
        line(bolt, mut, w = 1.8f, single = true)
        label("electricity", 226f, 134f, mut, 15f)
        // heat gathered from the outside air
        for (k in 0 until 4) {
            val g = (t * .35f + k / 4f) % 1f
            val sx = 250f + k * 20f; val sy = 60f + k * 8f
            arrow(lerpF(sx, 205f, g), lerpF(sy, 160f, g), lerpF(sx, 205f, g + .12f), lerpF(sy, 160f, g + .12f), acc, (1f - g) * .9f)
        }
        label("heat from outside air", 170f, 40f, acc, 16f)
        // and plenty delivered indoors
        for (k in 0 until 4) {
            val g = (t * .5f + k / 4f) % 1f
            line(sineLine(52f + k * 24f, 64f + k * 24f, 200f - g * 70f, 2.5f, 1f, t, 8), acc, w = 1.4f, alpha = 1f - g, single = true, k = k)
        }
        0
    }

    val inverter = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 54
        val x0 = 30f; val x1 = 316f; val y0 = 200f; val y1 = 40f
        val px = { f: Float -> lerpF(x0, x1, f) }
        val py = { v: Float -> lerpF(y0, y1, v) }
        line(pts(x0, y1 - 10f, x0, y0, x1, y0), mut, w = 1.4f, frac = intro)
        label("compressor power", x0 + 6f, y1 - 14f, mut, 15f, seg(t, 1.6f, 2f))
        label("switch on", x0, 222f, mut, 14f, seg(t, 1.6f, 2f))
        label("an hour later", x1, 222f, mut, 14f, seg(t, 1.6f, 2f), align = 1)
        if (t <= 1.8f) return@HowScene -1
        val f = seg(t, 1.8f, 7f)
        val onOff = listOf(0f to .2f, .1f to .9f, .25f to .9f, .26f to .2f, .45f to .2f, .46f to .9f, .62f to .9f, .63f to .2f, .82f to .2f, .83f to .9f, 1f to .9f).map { Offset(px(it.first), py(it.second)) }
        val steady = listOf(0f to .2f, .2f to .6f, .4f to .45f, 1f to .42f).map { Offset(px(it.first), py(it.second)) }
        // the on-off one, dashed: drawn as short pieces
        val n = 60
        for (i in 0 until n step 2) {
            val a = i / n.toFloat(); val b = (i + 1) / n.toFloat()
            if (a > f) break
            line(listOf(along(onOff, a), along(onOff, kotlin.math.min(b, f))), mut, w = 1.6f, single = true, k = i)
        }
        line(steady, acc, w = 2.6f, frac = f)
        val head = along(steady, f)
        dot(head.x, head.y, 4f, acc)
        label("on-off", px(.12f), py(.95f), mut, 16f, seg(t, 2.4f, 3f))
        label("inverter", px(.5f), py(.52f), acc, 18f, seg(t, 3.5f, 4f))
        0
    }

    val humidity = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 55
        // two patches of skin at 32 °C: dry air, damp air
        for (side in 0 until 2) {
            val x = 20f + side * 160f
            line(pts(x, 170f, x + 140f, 170f), ink, w = 2.4f, frac = intro, k = side)
            hatch(x, 172f, 140f, 24f, gap = 8f, col = mut, alpha = .4f, frac = intro)
            // sweat beads on the skin
            for (k in 0 until 3) {
                val dx = x + 30f + k * 40f
                val gone = if (side == 0) ((t * .4f + k / 3f) % 1f) else 0f
                val r = if (side == 0) 5f * (1f - gone) else 5f + (t % 3f) * .6f
                if (r > .5f) line(arc(dx, 165f - r, r, n = 12), acc, w = 1.6f, alpha = intro, single = true, k = k)
                // dry air: the sweat leaves as vapour and takes heat with it
                if (side == 0 && t > 1.8f) {
                    val g = gone
                    line(sineLine(dx - 6f, dx + 6f, 150f - g * 80f, 2f, 1f, t * 2f + k, 8), acc, w = 1.3f, alpha = 1f - g, single = true, k = k + 5)
                }
            }
            // the air above: empty, or crowded with water vapour
            val dots = if (side == 0) 4 else 22
            for (k in 0 until dots) {
                val dx = x + 10f + (k * 37f) % 124f + sin(t * 1.5f + k) * 4f
                val dy = 50f + (k * 23f) % 90f + cos(t * 1.2f + k) * 4f
                dot(dx, dy, 2.2f, mut, intro * .8f)
            }
        }
        label("dry air", 90f, 30f, mut, 17f, seg(t, 1.6f, 2f), align = 0)
        label("70% humid", 250f, 30f, mut, 17f, seg(t, 1.6f, 2f), align = 0)
        label("feels 31 °C", 90f, 230f, ink, 18f, seg(t, 1.8f, 2.4f), align = 0)
        label("feels over 40 °C", 250f, 230f, acc, 18f, seg(t, 1.8f, 2.4f), align = 0)
        if (t <= 1.8f) -1 else 0
    }

    val evaporative = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 56
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val humid = step == 3
        // the cooler: a wet pad, a fan, water trickling down the pad
        line(rect(110f, 50f, 110f, 150f), ink, w = 2f, frac = intro)
        line(rect(118f, 58f, 22f, 134f), if (step == 1) acc else ink, w = 1.6f, frac = intro)
        hatch(120f, 60f, 18f, 130f, gap = 6f, col = mut, alpha = .6f, frac = intro)
        label("wet pad", 104f, 40f, if (step == 1) acc else mut, 16f, seg(t, 1.6f, 2f))
        val spin = if (t > 1.8f) t * 7f else 0f
        line(arc(184f, 125f, 26f), ink, w = 1.4f, frac = intro)
        for (b in 0 until 3) { val a = spin + b * 2.09f; line(pts(184f, 125f, 184f + cos(a) * 22f, 125f + sin(a) * 22f), ink, w = 1.6f, frac = intro, k = b) }
        if (t <= 1.8f) return@HowScene -1
        for (k in 0 until 3) { val g = (t * .6f + k / 3f) % 1f; dot(129f, 60f + g * 130f, 2f, mut) }
        // hot air in from the left
        for (k in 0 until 3) {
            val g = (t * .5f + k / 3f) % 1f
            arrow(20f + g * 70f, 90f + k * 34f, 40f + g * 70f, 90f + k * 34f, if (step == 0) acc else ink, 1f - g * .5f)
        }
        label(if (humid) "hot, humid" else "hot, dry", 14f, 70f, if (step == 0 || humid) acc else mut, 16f)
        // water leaving the pad as vapour
        val evap = if (humid) 1 else 5
        for (k in 0 until evap) {
            val g = (t * .7f + k / 5f) % 1f
            line(sineLine(146f + g * 20f, 154f + g * 20f, 70f + k * 24f - g * 10f, 2f, 1f, t * 2f + k, 6), acc, w = 1.3f, alpha = (1f - g) * (if (step == 1 || humid) 1f else .5f), single = true, k = k)
        }
        if (step == 1) label("water evaporates, taking heat", 20f, 232f, acc, 17f)
        // cooler air out to the right
        val outCol = if (step == 2) acc else if (humid) mut else ink
        for (k in 0 until 3) {
            val g = (t * .5f + k / 3f) % 1f
            arrow(222f + g * 60f, 90f + k * 34f, 242f + g * 60f, 90f + k * 34f, outCol, 1f - g * .5f)
        }
        label(if (humid) "barely cooler" else "cooler, moister", 226f, 70f, if (step == 2 || humid) acc else mut, 16f)
        if (humid) {
            for (k in 0 until 14) dot(14f + (k * 47f) % 310f, 20f + (k * 31f) % 210f + sin(t + k) * 3f, 2f, mut, .7f)
            label("in damp air, little evaporates", 20f, 232f, acc, 17f)
        }
        step
    }

    val dehumidifier = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 57
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the box: intake on the left, cold coil, warm coil, fan, tank below
        line(rect(70f, 30f, 200f, 150f), ink, w = 2f, frac = intro)
        line(zig(120f, 50f, 120f, 160f, 7, 8f), if (step == 1) acc else ink, w = 2f, frac = intro)
        line(zig(180f, 50f, 180f, 160f, 7, 8f), if (step == 3) acc else ink, w = 2f, frac = intro, k = 3)
        label("cold coil", 92f, 24f, if (step == 1) acc else mut, 15f, seg(t, 1.6f, 2f))
        label("warm coil", 162f, 24f, if (step == 3) acc else mut, 15f, seg(t, 1.6f, 2f))
        val spin = if (t > 1.8f) t * 7f else 0f
        line(arc(236f, 105f, 20f), if (step == 0 || step == 4) acc else ink, w = 1.4f, frac = intro)
        for (b in 0 until 3) { val a = spin + b * 2.09f; line(pts(236f, 105f, 236f + cos(a) * 17f, 105f + sin(a) * 17f), ink, w = 1.6f, frac = intro, k = b) }
        line(pts(90f, 190f, 94f, 230f, 166f, 230f, 170f, 190f), if (step == 2) acc else ink, w = 1.8f, frac = intro)
        label("tank", 40f, 224f, if (step == 2) acc else mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // the tank fills slowly over the loop
        val lvl = 228f - ((t - 1.8f) % 12f) / 12f * 26f
        fill(pts(93f, lvl, 94f, 229f, 166f, 229f, 167f, lvl), acc, .25f)
        // air: damp coming in, drier going out
        for (k in 0 until 6) {
            val g = (t * .25f + k / 6f) % 1f
            val x = lerpF(20f, 320f, g)
            val y = 70f + (k % 3) * 35f
            val damp = x < 120f
            if (damp) for (d in 0 until 3) dot(x + d * 5f - 5f, y + (d % 2) * 5f, 1.8f, mut)
            else dot(x, y, 2.4f, if (x > 180f) acc else ink, .9f)
        }
        // droplets forming on the cold coil and falling into the tank
        if (step >= 1) for (k in 0 until 3) {
            val g = (t * .6f + k / 3f) % 1f
            val dy = 120f + g * 90f
            line(pts(120f, dy - 4f, 123f, dy + 2f, 120f, dy + 4f, 117f, dy + 2f, 120f, dy - 4f), acc, w = 1.4f, alpha = if (step == 1 || step == 2) 1f else .5f, single = true, k = k)
        }
        when (step) {
            0 -> label("damp air in", 184f, 214f, acc, 17f)
            1 -> label("water condenses", 184f, 214f, acc, 17f)
            2 -> label("drips into the tank", 184f, 214f, acc, 17f)
            3 -> label("reheated", 184f, 214f, acc, 17f)
            4 -> label("drier air out", 184f, 214f, acc, 17f)
        }
        step
    }

    val ceilingFan = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 58
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the ceiling and the fan
        line(pts(10f, 14f, 322f, 14f), mut, w = 2f, frac = intro)
        line(pts(130f, 14f, 130f, 34f), ink, w = 1.8f, frac = intro)
        val spin = if (t > 1.8f) t * 5f else 0f
        for (b in 0 until 3) { val a = spin + b * 2.09f; line(pts(130f, 38f, 130f + cos(a) * 70f, 38f + sin(a) * 8f), if (step == 0) acc else ink, w = 3f, frac = intro, k = b) }
        dot(130f, 38f, 5f, ink, intro)
        // a person below
        line(arc(130f, 122f, 16f), ink, w = 2f, frac = intro)
        line(pts(96f, 230f, 100f, 160f, 116f, 146f, 144f, 146f, 160f, 160f, 164f, 230f), ink, w = 2f, frac = intro)
        // thermometers: how it feels, and the room
        line(rect(262f, 70f, 10f, 110f), ink, w = 1.4f, frac = intro)
        dot(267f, 188f, 7f, acc, intro)
        val feel = when { step < 3 -> 0f; step == 3 -> seg(u, 0f, 1.6f); else -> 1f }
        line(pts(267f, 188f, 267f, 90f + feel * 30f), acc, w = 3.5f, alpha = intro, single = true)
        label("you feel", 267f, 208f, if (step == 3) acc else mut, 14f, seg(t, 1.6f, 2f), align = 0)
        line(rect(300f, 70f, 10f, 110f), ink, w = 1.4f, frac = intro)
        dot(305f, 188f, 7f, mut, intro)
        line(pts(305f, 188f, 305f, 90f), mut, w = 3.5f, alpha = intro, single = true)
        label("room", 305f, 228f, if (step == 4) acc else mut, 14f, seg(t, 1.6f, 2f), align = 0)
        if (t <= 1.8f) return@HowScene -1
        // air pushed down over the person
        for (k in 0 until 4) {
            val g = (t * .6f + k / 4f) % 1f
            arrow(80f + k * 34f, 56f + g * 60f, 80f + k * 34f, 70f + g * 60f, if (step == 0) acc else mut, 1f - g)
        }
        // a warm layer hugging the body, swept off
        val sweep = if (step >= 1) (if (step == 1) seg(u, 0f, 1.6f) else 1f) else 0f
        line(arc(130f, 122f, 26f + sweep * 20f, PF * 1.1f, PF * 1.9f, 14), acc, w = 1.4f, alpha = (1f - sweep) * .9f + (if (step == 0) .1f else 0f), single = true)
        if (step == 1) label("warm air swept away", 204f, 40f, acc, 15f)
        // sweat evaporating
        if (step >= 2) for (k in 0 until 3) {
            val g = (t * .7f + k / 3f) % 1f
            line(sineLine(118f + k * 12f, 124f + k * 12f, 112f - g * 30f, 1.5f, 1f, t * 2f + k, 6), acc, w = 1.2f, alpha = (1f - g) * (if (step == 2) 1f else .5f), single = true, k = k)
        }
        if (step == 2) label("sweat evaporates", 204f, 40f, acc, 15f)
        if (step == 3) label("a few degrees cooler", 204f, 40f, acc, 15f)
        if (step == 4) label("the room is no cooler", 204f, 40f, acc, 15f)
        step
    }

    val insulation = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 59
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // a wall in section: two boards, fluffy insulation between, foil on the warm face
        line(rect(130f, 20f, 12f, 196f), ink, w = 1.8f, frac = intro)
        line(rect(200f, 20f, 12f, 196f), ink, w = 1.8f, frac = intro)
        line(pts(126f, 20f, 126f, 216f), if (step == 3) acc else mut, w = 2.4f, frac = intro)
        for (k in 0 until 13) line(arc(158f + (k % 2) * 26f, 32f + k * 14f, 9f, n = 12), if (step == 1 || step == 2) acc else mut, w = 1.1f, alpha = intro * .8f, single = true, k = k)
        label("warm inside", 14f, 30f, acc, 17f, seg(t, 1.6f, 2f))
        label("cold outside", 222f, 30f, mut, 17f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        when (step) {
            0 -> {
                arrow(40f, 80f, 118f, 80f, acc); label("conduction", 30f, 70f, mut, 15f)
                line(pts(40f, 150f, 70f, 120f, 100f, 150f, 70f, 180f, 40f, 150f), acc, w = 1.4f); label("convection", 30f, 200f, mut, 15f)
                line(sineLine(40f, 118f, 226f - 10f, 3f, 4f, t, 24), acc, w = 1.4f, single = true); label("radiation", 30f, 240f, mut, 15f)
            }
            1 -> {
                // heat passes molecule to molecule, until it meets still air
                for (k in 0 until 5) { val jx = sin(t * 14f + k) * 2.5f; dot(50f + k * 16f + jx, 120f, 4f, acc, .8f) }
                val g = seg(u, 0f, 1.6f)
                arrow(40f, 150f, lerpF(60f, 150f, g), 150f, acc)
                if (g > .9f) label("stopped", 210f, 158f, acc, 17f, seg(u, 1.6f, 2f), align = -1)
                label("still air in the fluff", 14f, 236f, acc, 17f)
            }
            2 -> {
                // a convection loop that can't get going in the fibres
                val g = (u * .8f) % 1f
                val loop = arc(70f, 130f, 34f, -PF / 2, PF * 1.5f, 24)
                line(loop, acc, w = 1.4f, frac = .9f, single = true)
                val p = along(loop, g); dot(p.x, p.y, 3f, acc)
                line(arc(171f, 130f, 22f, -PF / 2, PF * .3f, 10), acc, w = 1.4f, alpha = .6f, single = true)
                line(pts(156f, 112f, 186f, 148f), acc, w = 2f); line(pts(186f, 112f, 156f, 148f), acc, w = 2f)
                label("air can't circulate", 14f, 236f, acc, 17f)
            }
            3 -> {
                val g = (u * .6f) % 1f
                val inbound = g < .5f
                val x = if (inbound) lerpF(40f, 120f, g * 2f) else lerpF(120f, 40f, g * 2f - 1f)
                line(sineLine(x - 30f, x, if (inbound) 120f else 150f, 3f, 2f, t * 2f, 12), acc, w = 1.6f, single = true)
                label("shiny foil turns it back", 14f, 236f, acc, 17f)
            }
        }
        step
    }

    val refrigerants = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 60
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the Earth's curve and the ozone layer above it, thinning then healing
        line(arc(166f, 560f, 380f, PF * 1.22f, PF * 1.78f, 30), ink, w = 2.4f, frac = intro)
        val thin = when (step) { -1, 0 -> 0f; 1 -> seg(u, 0f, 2f); 2 -> 1f; 3 -> 1f - seg(u, 0f, 2.4f) * .3f; else -> .7f - seg(u, 0f, 2.4f) * .5f }
        for (k in 0 until 3) {
            val r = 412f + k * 8f
            // a gap opens in the middle as the layer thins
            val gapA = .06f * thin * (3 - k) / 3f
            line(arc(166f, 560f, r, PF * 1.24f, PF * (1.5f - gapA), 16), acc, w = 1.6f, frac = intro, k = k)
            line(arc(166f, 560f, r, PF * (1.5f + gapA), PF * 1.76f, 16), acc, w = 1.6f, frac = intro, k = k + 3)
        }
        label("ozone layer", 14f, 104f, acc, 16f, seg(t, 1.6f, 2f))
        // a timeline along the top
        val years = listOf("1928", "1974", "1987", "1990s", "2016")
        line(pts(24f, 40f, 308f, 40f), mut, w = 1.4f, frac = intro)
        years.forEachIndexed { i, y ->
            val x = 30f + i * 68f
            dot(x, 40f, if (step == i) 5f else 3f, if (step == i) acc else mut, intro)
            label(y, x, 30f, if (step == i) acc else mut, 15f, seg(t, 1.6f, 2f), align = if (i == 0) -1 else 0)
        }
        if (t <= 1.8f) return@HowScene -1
        // CFC molecules drifting up (until the ban)
        if (step in 0..2) for (k in 0 until 4) {
            val g = ((t * .25f + k / 4f) % 1f) * (if (step == 0) .5f else 1f)
            val x = 110f + k * 34f; val y = 210f - g * 90f
            line(arc(x, y, 5f, n = 10), ink, w = 1.3f, alpha = if (step == 2) 1f - seg(u, 0f, 1f) else 1f, single = true, k = k)
            label("Cl", x + 6f, y + 4f, mut, 12f, if (step == 2) 1f - seg(u, 0f, 1f) else 1f)
        }
        when (step) {
            0 -> label("CFCs: safe in the home", 20f, 74f, acc, 17f)
            1 -> label("they eat the ozone", 20f, 74f, acc, 17f)
            2 -> label("Montreal: banned", 20f, 74f, acc, 17f)
            3 -> {
                for (k in 0 until 3) { val g = (u * .5f + k / 3f) % 1f; line(sineLine(80f + k * 60f, 96f + k * 60f, 200f - g * 50f, 2.5f, 1f, t, 8), acc, w = 1.4f, alpha = 1f - g, single = true, k = k) }
                label("kinder, but they trap heat", 20f, 74f, acc, 17f)
            }
            4 -> label("Kigali: phased down", 20f, 74f, acc, 17f)
        }
        step
    }

    val carAircon = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 61
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val on = { i: Int -> if (step == i) acc else ink }
        // the car, facing right: cabin behind, engine bay in front
        line(pts(14f, 190f, 14f, 150f, 60f, 140f, 100f, 90f, 190f, 90f, 222f, 140f, 316f, 150f, 318f, 190f, 14f, 190f), ink, w = 2f, frac = intro)
        line(arc(70f, 192f, 20f), ink, w = 2f, frac = intro)
        line(arc(262f, 192f, 20f), ink, w = 2f, frac = intro)
        line(pts(196f, 98f, 220f, 142f), mut, w = 1.4f, frac = intro)
        // the loop: evaporator by the dash, compressor on the engine, condenser at the grille
        val evap = zig(184f, 116f, 184f, 168f, 4, 6f)
        val toComp = pts(184f, 168f, 184f, 176f, 240f, 176f)
        val toCond = pts(264f, 176f, 300f, 176f, 300f, 168f)
        val cond = zig(300f, 168f, 300f, 158f, 1, 3f) + zig(304f, 158f, 304f, 130f, 3, 5f).drop(1)
        val back = pts(304f, 130f, 304f, 122f, 220f, 122f, 194f, 112f, 184f, 112f, 184f, 116f)
        line(evap, on(0), w = 2f, frac = intro)
        line(toComp, ink, w = 1.4f, frac = intro)
        line(arc(252f, 176f, 11f), on(1), w = 2f, frac = intro)
        line(toCond, ink, w = 1.4f, frac = intro)
        line(cond, on(2), w = 2f, frac = intro)
        line(back, ink, w = 1.4f, frac = intro)
        valve(256f, 122f, on(3), vertical = false)
        if (t <= 1.8f) return@HowScene -1
        flow(evap + toComp + toCond.drop(1) + cond.drop(1) + back.drop(1), t, 10)
        // the belt from the engine turning the compressor
        val sp = t * 6f
        line(pts(252f + cos(sp) * 11f, 176f + sin(sp) * 11f, 252f, 176f), on(1), w = 1.4f, single = true)
        when (step) {
            0 -> { for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; arrow(176f - g * 60f, 130f + k * 14f, 166f - g * 60f, 130f + k * 14f, acc, 1f - g) }; label("cool air into the cabin", 14f, 60f, acc, 17f) }
            1 -> label("engine turns the compressor", 14f, 60f, acc, 17f)
            2 -> { for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; line(sineLine(308f + g * 10f, 318f + g * 10f, 134f + k * 12f, 2f, 1f, t, 6), acc, w = 1.3f, alpha = 1f - g, single = true, k = k) }; label("condenser sheds heat", 14f, 60f, acc, 17f) }
            3 -> label("valve drops the pressure", 14f, 60f, acc, 17f)
        }
        step
    }
}
