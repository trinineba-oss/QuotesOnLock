package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** How things work motion pictures: getting around, cars, and things in your pocket (see HowScenes). */
internal object HowMove {

    val electricMotor = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 51
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val th = if (t > 1.8f) (t - 1.8f) * 1.7f else .5f
        // the magnets and the field between them
        line(rect(14f, 60f, 40f, 130f), if (step == 1) acc else ink, w = 2f, frac = intro)
        line(rect(278f, 60f, 40f, 130f), if (step == 1) acc else ink, w = 2f, frac = intro)
        label("N", 28f, 132f, ink, 24f, intro)
        label("S", 292f, 132f, ink, 24f, intro)
        for (k in 0 until 4) line(pts(58f, 80f + k * 30f, 274f, 80f + k * 30f), mut, w = 1f, alpha = .5f * intro, single = true, k = k)
        // the coil, seen end on: two wires turning round the axle
        val cx = 166f; val cy = 125f; val r = 72f
        val a = Offset(cx + cos(th) * r, cy + sin(th) * r)
        val b = Offset(cx - cos(th) * r, cy - sin(th) * r)
        line(listOf(a, b), if (step == 2) acc else ink, w = 2f, frac = intro)
        // the commutator flips the current every half turn
        val flip = cos(th) >= 0f
        for ((p, out) in listOf(a to flip, b to !flip)) {
            line(arc(p.x, p.y, 8f, n = 14), if (step == 0) acc else ink, w = 1.8f, alpha = intro)
            if (out) dot(p.x, p.y, 2.6f, if (step == 0) acc else ink, intro)
            else { line(p.x - 4f, p.y - 4f, p.x + 4f, p.y + 4f, col = ink, w = 1.4f, single = true, alpha = intro); line(p.x - 4f, p.y + 4f, p.x + 4f, p.y - 4f, col = ink, w = 1.4f, single = true, alpha = intro) }
            if (step == 1) arrow(p.x, p.y + (if (out) 12f else -12f), p.x, p.y + (if (out) 40f else -40f), acc)
        }
        // the split ring at the middle, and the brushes
        val gapNear = abs(cos(th)) < .2f
        line(arc(cx, cy, 12f, th + .3f, th + PF - .3f, 10), if (step == 3) acc else ink, w = 2.4f, alpha = intro)
        line(arc(cx, cy, 12f, th + PF + .3f, th + 2 * PF - .3f, 10), if (step == 3) acc else ink, w = 2.4f, alpha = intro)
        line(rect(cx - 4f, cy + 14f, 8f, 10f), ink, w = 1.4f, frac = intro)
        line(rect(cx - 4f, cy - 24f, 8f, 10f), ink, w = 1.4f, frac = intro)
        if (step == 3 && gapNear) label("switch!", cx + 18f, cy - 18f, acc, 18f)
        if (t > 1.8f) {
            val ang = (th % (2 * PF))
            if (step == 2 || step == 4) line(arc(cx, cy, 96f, ang - .5f, ang, 10), acc, w = 1.4f, alpha = .7f, single = true)
        }
        when (step) {
            0 -> label("current in the coil", 70f, 232f, acc, 18f)
            1 -> label("pushed sideways", 70f, 232f, acc, 18f)
            4 -> label("round and round", 70f, 232f, acc, 18f)
        }
        step
    }

    val ships = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 52
        val bob = if (t > 1.8f) sin(t * 1.6f) * 3f else 0f
        val wl = 140f
        // the sea
        line(sineLine(6f, 210f, wl, 2f, 4f, t * .3f, 30), mut, w = 1.4f, frac = intro)
        // the ship, sitting in the water
        val hy = wl - 22f + bob
        val hull = pts(30f, hy, 186f, hy, 170f, hy + 46f, 46f, hy + 46f, 30f, hy)
        line(hull, ink, w = 2.2f, frac = intro)
        line(rect(84f, hy - 34f, 50f, 34f), ink, w = 1.6f, frac = intro)
        line(110f, hy - 34f, 110f, hy - 56f, col = ink, w = 1.6f, frac = intro)
        // the water it pushes aside
        if (t > 1.8f) {
            val sub = wl
            fill(pts(36f + (sub - hy) / 46f * 16f, sub, 180f - (sub - hy) / 46f * 16f, sub, 170f, hy + 46f, 46f, hy + 46f), acc, .25f)
            arrow(108f, hy - 60f, 108f, hy - 20f, ink, .9f, 2f)
            label("weight", 118f, hy - 64f, ink, 17f)
            arrow(108f, hy + 80f, 108f, hy + 50f, acc, 1f, 2f)
            label("water's push", 118f, hy + 84f, acc, 17f)
        }
        // the balance: the ship against the water it displaced
        val tilt = if (t > 1.8f) sin(t * 1.6f) * .04f else 0f
        val bx = 268f; val by = 110f
        line(bx, by, bx, 214f, col = ink, w = 1.8f, frac = intro)
        line(bx - 30f, 214f, bx + 30f, 214f, col = ink, w = 1.8f, frac = intro)
        val l = Offset(bx - cos(tilt) * 50f, by - sin(tilt) * 50f)
        val r = Offset(bx + cos(tilt) * 50f, by + sin(tilt) * 50f)
        line(listOf(l, r), ink, w = 2f, frac = intro)
        line(pts(l.x, l.y, l.x - 14f, l.y + 34f, l.x + 14f, l.y + 34f, l.x, l.y), ink, w = 1.2f, frac = intro)
        line(pts(r.x, r.y, r.x - 14f, r.y + 34f, r.x + 14f, r.y + 34f, r.x, r.y), ink, w = 1.2f, frac = intro)
        line(pts(l.x - 10f, l.y + 30f, l.x + 10f, l.y + 30f, l.x + 7f, l.y + 24f, l.x - 7f, l.y + 24f, l.x - 10f, l.y + 30f), ink, w = 1.6f, alpha = intro)
        fill(pts(r.x - 10f, r.y + 32f, r.x + 10f, r.y + 32f, r.x + 10f, r.y + 22f, r.x - 10f, r.y + 22f), acc, .5f * intro)
        label("balanced", 238f, 236f, if (t > 1.8f) acc else mut, 18f, intro)
        if (t > 1.8f) 0 else -1
    }

    val rocket = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 53
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val speed = when (step) { -1 -> 0f; 0, 1, 2 -> 60f; 3 -> 80f; else -> 80f + 120f * seg(u, 0f, 2f) }
        // stars streaming past
        for (k in 0 until 14) {
            val x = (k * 53f) % 320f + 6f
            val y = ((k * 97f + t * speed) % 260f) - 5f
            dot(x, y, 1.4f, mut, .8f * intro)
            if (speed > 100f) line(x, y, x, y - (speed - 100f) * .15f, col = mut, w = 1f, alpha = .5f, single = true, k = k)
        }
        // the rocket: nose, fuel and oxygen tanks, and the first stage below
        val rx = 120f
        val dropped = step == 3 && u > .4f || step == 4
        val fall = if (step == 3) seg(u, .4f, 2.4f) * 110f else 0f
        line(pts(rx - 16f, 78f, rx, 36f, rx + 16f, 78f), ink, w = 2f, frac = intro)
        line(rect(rx - 16f, 78f, 32f, 56f), ink, w = 2f, frac = intro)
        line(rx - 16f, 106f, rx + 16f, 106f, col = ink, w = 1.2f, frac = intro)
        val stage = Offset(0f, if (dropped) fall + (if (step == 4) 300f else 0f) else 0f)
        val spin = if (dropped) fall * .01f else 0f
        if (!dropped || step == 3) {
            val sx = rx + stage.x + spin * 20f; val sy = 136f + stage.y
            line(rect(sx - 18f, sy, 36f, 62f), if (step == 3) acc else ink, w = 2f, frac = intro)
            line(pts(sx - 18f, sy + 46f, sx - 30f, sy + 66f, sx - 18f, sy + 62f), ink, w = 1.6f, frac = intro)
            line(pts(sx + 18f, sy + 46f, sx + 30f, sy + 66f, sx + 18f, sy + 62f), ink, w = 1.6f, frac = intro)
        }
        val tank = if (step == 0) acc else mut
        label("fuel", rx + 24f, 100f, tank, 15f, intro)
        label("oxygen", rx + 24f, 124f, tank, 15f, intro)
        if (step == 0) { fill(rect(rx - 14f, 80f, 28f, 24f), acc, .3f); fill(rect(rx - 14f, 108f, 28f, 24f), acc, .3f) }
        if (t <= 1.8f) return@HowScene -1
        // the exhaust, thrown out of the back
        val nozzle = if (dropped) 134f else 198f
        if (!(step == 3 && u > .3f && u < .7f)) {
            flame(rx, nozzle + 26f, 30f + (if (step == 4) 10f else 0f), t, 1, acc)
            for (k in 0 until 10) {
                val g = (t * 2.2f + k / 10f) % 1f
                dot(rx + sin(k * 3.1f) * 10f * g, nozzle + 10f + g * 60f, 2.4f, acc, (1f - g) * (if (step == 1) 1f else .6f))
            }
        }
        if (step == 2) { arrow(rx + 50f, nozzle - 10f, rx + 50f, nozzle + 40f, acc); label("gas pushed back", rx + 58f, nozzle + 30f, acc, 16f); arrow(rx - 50f, 120f, rx - 50f, 70f, acc); label("rocket pushed on", 8f, 60f, acc, 16f) }
        if (step == 3) label("stage dropped", 180f, 200f, acc, 18f, seg(u, .4f, .8f))
        if (step == 4) label("lighter: faster", 180f, 140f, acc, 18f)
        step
    }

    val trafficLights = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 54
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the lights
        line(rect(40f, 26f, 48f, 136f), ink, w = 2f, frac = intro)
        line(64f, 162f, 64f, 226f, col = ink, w = 2f, frac = intro)
        val lamps = listOf(Triple(64f, 52f, "red"), Triple(64f, 94f, "amber"), Triple(64f, 136f, "green"))
        val on = when (step) { 0 -> setOf(2); 1 -> setOf(1); 2 -> setOf(0); 3 -> setOf(0, 1); else -> emptySet() }
        lamps.forEachIndexed { i, (x, y, _) ->
            line(arc(x, y, 15f), ink, w = 1.6f, frac = intro)
            if (i in on) { dot(x, y, 13f, acc, .9f); dot(x, y, 22f, acc, .15f) }
        }
        label(lamps[0].third, 96f, 58f, if (0 in on) acc else mut, 16f, intro)
        label(lamps[1].third, 96f, 100f, if (1 in on) acc else mut, 16f, intro)
        label(lamps[2].third, 96f, 142f, if (2 in on) acc else mut, 16f, intro)
        // the road, the stop line and a car
        line(6f, 226f, 326f, 226f, col = mut, w = 1.2f, frac = intro)
        line(196f, 212f, 196f, 226f, col = ink, w = 3f, frac = intro)
        val cx = when (step) {
            -1 -> 120f
            0 -> 120f + u * 90f
            1 -> 300f - (1f - seg(u, 0f, 2.4f)) * 0f + 0f
            else -> 150f
        }.let { if (step == 1) lerpF(-40f, 150f, 1f - (1f - seg(u, 0f, 2f)) * (1f - seg(u, 0f, 2f))) else it }
        val jig = if (step == 3) sin(t * 30f) * .6f else 0f
        line(pts(cx, 222f, cx, 204f + jig, cx + 10f, 194f + jig, cx + 34f, 194f + jig, cx + 44f, 204f + jig, cx + 46f, 222f), ink, w = 2f, frac = intro)
        line(arc(cx + 10f, 224f, 5f), ink, w = 1.6f, frac = intro)
        line(arc(cx + 36f, 224f, 5f), ink, w = 1.6f, frac = intro)
        when (step) {
            0 -> label("go", 240f, 180f, acc, 20f)
            1 -> label("prepare to stop", 200f, 180f, acc, 18f)
            2 -> label("stop", 240f, 180f, acc, 20f)
            3 -> label("get ready", 220f, 180f, acc, 18f)
        }
        step
    }

    val compass = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 55
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        // the Earth, its iron core and its field
        val ex = 78f; val ey = 126f
        line(arc(ex, ey, 46f), ink, w = 2f, frac = intro)
        line(arc(ex, ey, 18f), if (step == 0) acc else ink, w = 1.6f, frac = intro)
        label("core", ex - 12f, ey + 5f, if (step == 0) acc else mut, 14f, intro)
        for (k in 1..3) {
            val w = 46f + k * 16f
            val col = if (step == 0) acc else mut
            line(ellipse(ex - w * .5f, ey, w * .5f, 50f + k * 4f, -PF * .5f, PF * .5f, 18).map { Offset(ex - (it.x - (ex - w * .5f)), it.y) }, col, w = 1.2f, alpha = .8f * intro, single = true, k = k)
            line(ellipse(ex + w * .5f, ey, w * .5f, 50f + k * 4f, PF * .5f, PF * 1.5f, 18).map { Offset(ex + (ex + w * .5f - it.x), it.y) }, col, w = 1.2f, alpha = .8f * intro, single = true, k = k + 5)
        }
        label("N", ex - 5f, 70f, ink, 18f, intro)
        // the compass
        val cx = 238f; val cy = 126f
        line(arc(cx, cy, 70f), ink, w = 2f, frac = intro)
        for (i in 0 until 16) { val a = i / 16f * 2 * PF; line(cx + cos(a) * 62f, cy + sin(a) * 62f, cx + cos(a) * 68f, cy + sin(a) * 68f, col = mut, w = 1f, single = true, alpha = intro, k = i) }
        label("N", cx - 6f, cy - 74f, ink, 18f, intro)
        // the needle swings, settles, and points to magnetic north, a little off true north
        val target = -.2f
        val tt = if (t > 1.8f) (t - 1.8f) % (4 * 2.6f) else 0f
        val swing = if (t > 1.8f) 1.4f * exp(-tt * .9f) * cos(tt * 5f) else 1.3f
        val ang = -PF / 2 + target + swing
        val nx = cos(ang); val ny = sin(ang)
        val px = -ny; val py = nx
        val tip = Offset(cx + nx * 54f, cy + ny * 54f)
        val tail = Offset(cx - nx * 54f, cy - ny * 54f)
        val side1 = Offset(cx + px * 8f, cy + py * 8f)
        val side2 = Offset(cx - px * 8f, cy - py * 8f)
        fill(listOf(tip, side1, side2), acc, .9f * intro)
        line(listOf(side1, tail, side2), ink, w = 1.8f, alpha = intro)
        dot(cx, cy, 3f, ink, intro)
        if (step == 2) label("magnetic north", cx - 54f, 236f, acc, 17f)
        if (step == 3) {
            line(cx, cy, cx, cy - 74f, col = ink, w = 1.4f)
            label("true N", cx + 6f, cy - 56f, ink, 15f)
            line(arc(cx, cy, 40f, -PF / 2 + target, -PF / 2, 8), acc, w = 1.6f)
            label("declination", cx - 54f, 236f, acc, 17f)
        }
        step
    }

    val carEngine = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 56
        val each = 2.2f
        val step = HowScenes.stepOf(t, 1.8f, each, 4)
        val u = HowScenes.inStep(t, 1.8f, each)
        val phi = if (t > 1.8f) ((t - 1.8f) / each) * PF else 0f
        // crank, rod and piston
        val kx = 166f; val ky = 210f; val kr = 22f; val rod = 72f
        val pin = Offset(kx + kr * sin(phi), ky - kr * cos(phi))
        val pinY = pin.y - sqrt(max(1f, rod * rod - (pin.x - kx) * (pin.x - kx)))
        val top = pinY - 24f
        val chamberTop = 76f
        // the gas in the cylinder
        val (gas, ga) = when (step) {
            0 -> mut to .15f + .2f * seg(u, 0f, each)
            1 -> mut to .35f + .25f * seg(u, 0f, each)
            2 -> acc to .7f * (1f - seg(u, .2f, each))
            3 -> mut to .3f * (1f - seg(u, 0f, each))
            else -> mut to 0f
        }
        fill(rect(118f, chamberTop, 96f, top - chamberTop), gas, ga)
        line(pts(116f, chamberTop, 116f, 200f), ink, w = 2.2f, frac = intro)
        line(pts(216f, chamberTop, 216f, 200f), ink, w = 2.2f, frac = intro)
        line(pts(116f, chamberTop, 140f, chamberTop), ink, w = 2.2f, frac = intro)
        line(pts(192f, chamberTop, 216f, chamberTop), ink, w = 2.2f, frac = intro)
        line(rect(120f, top, 92f, 28f), if (step == 2) acc else ink, w = 2f, frac = intro)
        line(listOf(Offset(kx, pinY), pin), ink, w = 2.4f, frac = intro)
        line(arc(kx, ky, kr + 6f), mut, w = 1.2f, frac = intro)
        dot(pin.x, pin.y, 3.4f, ink, intro); dot(kx, ky, 3f, ink, intro)
        // the valves and the spark plug
        val inOpen = if (step == 0) 8f * sin(u / each * PF) else 0f
        val exOpen = if (step == 3) 8f * sin(u / each * PF) else 0f
        line(pts(148f, chamberTop - 30f, 148f, chamberTop + inOpen), ink, w = 1.8f, frac = intro)
        line(pts(140f, chamberTop + inOpen, 156f, chamberTop + inOpen), if (step == 0) acc else ink, w = 3f, frac = intro)
        line(pts(184f, chamberTop - 30f, 184f, chamberTop + exOpen), ink, w = 1.8f, frac = intro)
        line(pts(176f, chamberTop + exOpen, 192f, chamberTop + exOpen), if (step == 3) acc else ink, w = 3f, frac = intro)
        line(pts(166f, chamberTop - 26f, 166f, chamberTop - 4f), ink, w = 2.4f, frac = intro)
        line(pts(60f, chamberTop - 30f, 148f, chamberTop - 30f), mut, w = 1.4f, frac = intro)
        line(pts(184f, chamberTop - 30f, 272f, chamberTop - 30f), mut, w = 1.4f, frac = intro)
        label("in", 60f, chamberTop - 38f, if (step == 0) acc else mut, 16f, intro)
        label("out", 252f, chamberTop - 38f, if (step == 3) acc else mut, 16f, intro)
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) for (k in 0 until 5) { val g = (u * .8f + k / 5f) % 1f; dot(lerpF(60f, 148f, g), chamberTop - 30f + (if (g > .9f) (g - .9f) * 200f else 0f), 2.4f, mut) }
        if (step == 3) for (k in 0 until 5) { val g = (u * .8f + k / 5f) % 1f; dot(lerpF(184f, 272f, g), chamberTop - 30f, 2.4f, mut) }
        if (step == 2 && u < .3f) { for (k in 0 until 6) { val a = k / 6f * 2 * PF; line(166f, chamberTop + 2f, 166f + cos(a) * 12f, chamberTop + 8f + sin(a) * 8f, col = acc, w = 1.4f, single = true, k = k) }; label("spark", 222f, chamberTop + 6f, acc, 17f) }
        label(listOf("intake", "compression", "power", "exhaust")[step], 230f, 150f, acc, 20f)
        step
    }

    val hydraulicBrakes = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 57
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val press = when (step) { 0 -> seg(u, .2f, 1.2f); 1, 2, 3, 4 -> 1f; else -> 0f }
        // the pedal on its pivot
        val pa = -PF / 2 - .5f + press * .35f
        line(30f, 216f, 30f + cos(pa) * 90f, 216f + sin(pa) * 90f, col = if (step == 0) acc else ink, w = 2.6f, frac = intro)
        val foot = Offset(30f + cos(pa) * 90f, 216f + sin(pa) * 90f)
        line(rect(foot.x - 12f, foot.y - 4f, 24f, 8f), ink, w = 2f, frac = intro)
        dot(30f, 216f, 4f, ink, intro)
        // the small piston in the master cylinder
        line(rect(70f, 150f, 50f, 22f), ink, w = 1.8f, frac = intro)
        val sp = 72f + press * 18f
        line(pts(sp, 152f, sp, 170f), if (step == 1) acc else ink, w = 3f, frac = intro)
        line(pts(30f + cos(pa) * 40f, 216f + sin(pa) * 40f, sp, 161f), mut, w = 1.4f, frac = intro)
        label("small piston", 64f, 142f, if (step == 1) acc else mut, 15f, intro)
        // the pipe to the wheel
        val pipe = pts(120f, 161f, 196f, 161f, 196f, 70f, 236f, 70f)
        line(pipe, ink, w = 1.6f, frac = intro)
        if (step >= 2) line(pipe, acc, w = 4f, frac = if (step == 2) seg(u, 0f, 1.6f) else 1f, alpha = .5f, single = true)
        if (step == 2) label("pressure", 128f, 186f, acc, 17f)
        // the disc, turning until the pads grip
        val spinRate = when (step) { -1, 0, 1, 2, 3 -> 3f; else -> 3f * (1f - seg(u, 0f, 1.6f)) }
        val ang = if (t > 1.8f) (if (step == 4) (t - 1.8f - 4 * 2.4f) * 3f - seg(u, 0f, 1.6f) * 1.2f else (t - 1.8f) * 3f) else 0f
        line(arc(260f, 150f, 62f), ink, w = 2f, frac = intro)
        line(arc(260f, 150f, 14f), ink, w = 1.6f, frac = intro)
        for (h in 0 until 6) { val a = ang + h * PF / 3; line(arc(260f + cos(a) * 36f, 150f + sin(a) * 36f, 4f, n = 8), ink, w = 1.2f, alpha = intro, single = true, k = h) }
        // the caliper with its big piston and pad
        val grip = if (step >= 3) 6f * (if (step == 3) seg(u, 0f, .6f) else 1f) else 0f
        line(rect(236f, 58f, 48f, 26f), ink, w = 2f, frac = intro)
        line(rect(242f, 82f + grip, 36f, 8f), if (step == 3) acc else ink, w = 2f, frac = intro)
        label("big piston", 236f, 50f, if (step == 3) acc else mut, 15f, intro)
        if (step == 4) {
            for (k in 0 until 3) { val g = (u * .8f + k / 3f) % 1f; line(sineLine(240f + k * 14f, 250f + k * 14f, 100f - g * 30f, 2f, 1.5f, t, 8).map { Offset(it.x, it.y) }, acc, w = 1.2f, alpha = 1f - g, single = true, k = k) }
            label("heat", 290f, 40f, acc, 18f)
        }
        if (step == 0) label("foot down", 6f, 50f, acc, 18f)
        if (spinRate < 0f) return@HowScene step
        step
    }

    val airbags = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 58
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val jolt = if (step == 0 && u < .5f) sin(u * 60f) * 3f * (1f - u * 2f) else 0f
        // dashboard, wheel and seat
        line(pts(200f + jolt, 40f, 220f + jolt, 120f, 326f, 120f), ink, w = 2f, frac = intro)
        line(rect(276f + jolt, 96f, 24f, 14f), if (step == 1) acc else ink, w = 1.6f, frac = intro)
        label("sensor", 268f + jolt, 90f, if (step == 1) acc else mut, 15f, intro)
        line(pts(250f + jolt, 120f, 196f + jolt, 150f), ink, w = 2.4f, frac = intro)
        line(ellipse(194f + jolt, 150f, 8f, 28f), ink, w = 2f, frac = intro)
        line(pts(40f, 226f, 96f, 226f, 70f, 110f, 56f, 104f), mut, w = 2f, frac = intro)
        // the driver: belted, leaning forward on impact
        val lean = when (step) { 3 -> seg(u, 0f, .6f) * 50f; 4 -> 50f * (1f - seg(u, .4f, 2f)); else -> 0f }
        val hx = 104f + lean; val hy = 86f + lean * .15f
        line(arc(hx, hy, 17f), ink, w = 2f, frac = intro)
        line(pts(hx - 6f, hy + 16f, 96f + lean * .4f, 170f, 120f, 190f, 170f, 196f), ink, w = 2f, frac = intro)
        line(pts(hx, hy + 30f, 150f + lean * .3f, 160f), ink, w = 1.8f, frac = intro)
        line(pts(82f, 110f, 120f, 190f), mut, w = 3f, frac = intro)
        // the bag
        val size = when (step) { 2 -> seg(u, 0f, .12f); 3 -> 1f; 4 -> 1f - seg(u, .2f, 2f) * .8f; else -> 0f }
        if (size > 0f) {
            line(ellipse(176f + jolt - 20f * size, 140f, 10f + 30f * size, 14f + 30f * size), acc, w = 2.2f)
            if (step == 2) label("30 ms", 220f, 186f, acc, 20f)
        }
        if (step == 4) for (k in 0 until 3) { val g = (u * 1.2f + k / 3f) % 1f; line(sineLine(186f + g * 30f, 200f + g * 30f, 180f + k * 8f, 2f, 1.5f, t, 8), mut, w = 1.2f, alpha = 1f - g, single = true, k = k) }
        if (step == 0) label("bang", 252f, 180f, acc, 24f, 1f - seg(u, .6f, 1.2f))
        if (step == 1) { arrow(300f, 70f, 250f, 70f, acc); label("sudden slowing", 196f, 24f, acc, 17f) }
        step
    }

    val touchscreen = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 59
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        // the phone and its grid of electrodes
        line(rect(70f, 14f, 140f, 226f), ink, w = 2.2f, frac = intro)
        val cols = 5; val rows = 8
        val gx = { i: Int -> 86f + i * 27f }
        val gy = { j: Int -> 36f + j * 26f }
        val tc = 3; val tr = 4
        val scanCol = if (step == 2) min(cols - 1, (u * 5f).toInt()) else -1
        val scanRow = if (step == 2) min(rows - 1, (u * 8f).toInt()) else -1
        for (i in 0 until cols) {
            val lit = step == 2 && (i == scanCol || u > 1.2f && i == tc) || step == 3 && i == tc
            line(pts(gx(i), 24f, gx(i), 230f), if (lit) acc else mut, w = 1f, alpha = (if (step == 0) .9f else .45f) * intro, single = true, k = i)
        }
        for (j in 0 until rows) {
            val lit = step == 2 && (j == scanRow || u > 1.2f && j == tr) || step == 3 && j == tr
            line(pts(76f, gy(j), 204f, gy(j)), if (lit) acc else mut, w = 1f, alpha = (if (step == 0) .9f else .45f) * intro, single = true, k = j + 10)
        }
        if (step == 0) label("electrodes", 218f, 60f, acc, 17f)
        // the fingertip coming down
        val down = when (step) { -1, 0 -> seg(u, .6f, 2f); else -> 1f }
        val fx = gx(tc); val fy = gy(tr)
        val lift = (1f - down) * 70f
        line(pts(fx - 18f, fy + 90f - lift * .2f, fx - 16f, fy + 8f - lift, fx - 8f, fy - 6f - lift, fx + 8f, fy - 6f - lift, fx + 16f, fy + 8f - lift, fx + 18f, fy + 90f - lift * .2f), ink, w = 2f, alpha = intro)
        if (t <= 1.8f) return@HowScene -1
        // charge drawn towards the finger
        if (step == 1) {
            for (k in 0 until 8) {
                val a = k / 8f * 2 * PF
                val g = (u * .7f + k / 8f) % 1f
                dot(fx + cos(a) * 30f * (1f - g), fy + sin(a) * 30f * (1f - g), 2.2f, acc, 1f - g * .5f)
            }
            label("a little charge", 218f, 120f, acc, 17f)
        }
        if (step == 2) label("scanning", 218f, 120f, acc, 17f)
        if (step == 3) {
            for (k in 0 until 2) { val g = (u * .8f + k * .5f) % 1f; line(arc(fx, fy, 6f + g * 30f), acc, w = 1.6f, alpha = 1f - g, single = true, k = k) }
            label("touched here", 218f, 120f, acc, 18f)
        }
        step
    }

    val fibre = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 60
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the laser and the cable
        line(rect(8f, 104f, 40f, 30f), if (step == 0) acc else ink, w = 2f, frac = intro)
        label("laser", 8f, 96f, if (step == 0) acc else mut, 16f, intro)
        val y0 = 100f; val y1 = 138f
        line(pts(50f, y0 - 10f, 280f, y0 - 10f), mut, w = 1.2f, frac = intro)
        line(pts(50f, y1 + 10f, 280f, y1 + 10f), mut, w = 1.2f, frac = intro)
        line(pts(50f, y0, 280f, y0), if (step == 2) acc else ink, w = 1.8f, frac = intro)
        line(pts(50f, y1, 280f, y1), if (step == 2) acc else ink, w = 1.8f, frac = intro)
        label("glass core", 120f, 84f, mut, 15f, intro)
        line(rect(282f, 100f, 40f, 38f), if (step == 4) acc else ink, w = 2f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        // the ray, zigzagging down the core
        val ray = ArrayList<Offset>()
        var x = 50f; var y = 119f; var down = false
        ray.add(Offset(x, y))
        y = y1; x += 30f; ray.add(Offset(x, y))
        while (x < 270f) { x += 38f; y = if (down) y1 else y0; down = !down; ray.add(Offset(min(x, 280f), y)) }
        line(ray, if (step == 3) acc else mut, w = 1.2f, alpha = if (step >= 1) .8f else .25f, single = true)
        // flashes travelling along it: on, off, on, on
        val bits = listOf(1, 0, 1, 1, 0, 1)
        if (step >= 1) for (k in bits.indices) {
            if (bits[k] == 0) continue
            val f = ((t - 1.8f) * .22f - k * .07f) % 1f
            if (f < 0f) continue
            val p = along(ray, f)
            dot(p.x, p.y, 4f, acc); dot(p.x, p.y, 9f, acc, .2f)
        }
        val blink = ((t * 4f).toInt() % 2 == 0)
        if (step == 0) dot(28f, 119f, 6f, acc, if (blink) 1f else .15f)
        if (step == 2) { line(arc(ray[1].x, ray[1].y, 16f, PF + .2f, PF + .8f, 6), acc, w = 1.4f); label("shallow angle", 70f, 172f, acc, 17f) }
        if (step == 3) label("bounces all the way", 90f, 176f, acc, 17f)
        if (step == 4) label("data: 1 0 1 1 0 1", 186f, 176f, acc, 18f)
        step
    }

    val submarine = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 61
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val depth = when (step) { -1, 0 -> 0f; 1 -> seg(u, 0f, 2.4f); 2 -> 1f + sin(t * 2f) * .03f; 3 -> 1f; else -> 1f - seg(u, 0f, 2.4f) }
        val water = when (step) { -1 -> 0f; 0 -> seg(u, .2f, 2.2f); 1, 2 -> 1f; 3 -> 1f - seg(u, .2f, 2.2f); else -> 0f }
        // the sea
        line(sineLine(6f, 326f, 40f, 2f, 5f, t * .3f, 40), mut, w = 1.4f, frac = intro)
        line(6f, 234f, 326f, 234f, col = mut, w = 1.2f, frac = intro)
        // the submarine
        val sy = 58f + depth * 110f
        line(ellipse(150f, sy, 96f, 26f), ink, w = 2.2f, frac = intro)
        line(rect(130f, sy - 46f, 34f, 22f), ink, w = 2f, frac = intro)
        // ballast tanks along the bottom, filling and emptying
        val tankTop = sy + 4f
        line(pts(70f, tankTop, 230f, tankTop), mut, w = 1.2f, frac = intro)
        val lvl = tankTop + 18f - water * 18f
        if (water > 0f) fill(pts(76f, lvl, 224f, lvl, 214f, sy + 20f, 86f, sy + 20f), acc, .35f)
        label("ballast tanks", 96f, sy + 48f, if (step == 0 || step == 3) acc else mut, 15f, intro)
        // air leaving through the vents, or being blown in from the bottles
        if (step == 0) for (k in 0 until 5) { val g = (u * 1.2f + k / 5f) % 1f; line(arc(110f + k * 20f, sy - 26f - g * 30f, 3f, n = 8), mut, w = 1.2f, alpha = 1f - g, single = true, k = k) }
        if (step == 3) {
            line(rect(196f, sy - 12f, 26f, 12f), acc, w = 1.6f)
            label("compressed air", 220f, sy - 22f, acc, 15f)
            for (k in 0 until 5) { val g = (u * 1.2f + k / 5f) % 1f; line(arc(100f + k * 24f, sy + 24f + g * 20f, 3f, n = 8), acc, w = 1.2f, alpha = 1f - g, single = true, k = k) }
        }
        if (step == 2) { line(rect(60f, sy - 6f, 14f, 10f), acc, w = 1.4f); line(rect(226f, sy - 6f, 14f, 10f), acc, w = 1.4f); label("trim tanks", 232f, sy + 30f, acc, 15f) }
        // the depth gauge
        line(pts(300f, 50f, 300f, 220f), mut, w = 1.2f, frac = intro)
        dot(300f, 50f + depth * 170f, 4f, acc, intro)
        if (step == 1) arrow(150f, sy + 34f, 150f, sy + 64f, acc)
        if (step == 4) arrow(150f, sy - 54f, 150f, sy - 84f, acc)
        step
    }
}
