package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** How things work motion pictures: around the home and the plumbing (see HowScenes). */
internal object HowHome {

    val lock = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 31
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val shear = 118f
        val xs = listOf(50f, 90f, 130f, 170f, 210f)
        val keyLen = listOf(30f, 18f, 40f, 24f, 14f)
        // the key slides in during step 1 and stays in until the loop starts again
        val off = when (step) { -1, 0 -> 260f; 1 -> 260f * (1f - seg(u, 0f, 1.6f)); else -> 0f }
        fun keyTop(x: Float): Float {
            val lx = x - off
            if (lx < 12f || lx > 240f) return 999f
            if (lx < 30f) return lerpF(178f, 118f + keyLen[0], (lx - 12f) / 18f)
            for (i in 0 until 4) if (lx <= xs[i + 1]) return lerpF(118f + keyLen[i], 118f + keyLen[i + 1], (lx - xs[i]).coerceAtLeast(0f) / 40f)
            return 118f + keyLen[4]
        }
        // the housing and the plug (the part that turns)
        line(rect(20f, 40f, 230f, 156f), frac = intro)
        val plugCol = if (step == 3) acc else ink
        line(rect(20f, shear, 230f, 64f), plugCol, w = 1.6f, frac = intro)
        if (step == 2) line(sineLine(16f, 254f, shear, .6f, 10f, 0f, 30), acc, w = 2.4f)
        // pins: a spring, a driver pin and a key pin in each hole
        xs.forEachIndexed { i, x ->
            val bottom = min(174f, keyTop(x))
            val keyTopY = bottom - keyLen[i]
            val driverTop = keyTopY - 32f
            val blocked = keyTopY > shear + 1f
            line(zig(x, 44f, x, driverTop, 4, 5f), mut, w = 1.2f, frac = intro, k = i)
            line(rect(x - 7f, driverTop, 14f, 32f), if (step == 0 && blocked) acc else ink, w = 1.6f, frac = intro, k = i * 3)
            line(rect(x - 7f, keyTopY, 14f, keyLen[i]), ink, w = 1.6f, frac = intro, k = i * 5)
        }
        // the key
        if (off < 250f) {
            val blade = (0..48).map { j -> val x = 20f + j * 5f; Offset(x, min(178f, keyTop(x))) }.filter { it.y < 900f }
            if (blade.size > 1) {
                line(blade, if (step == 1) acc else ink, w = 2f)
                line(pts(blade.first().x, 180f, 250f + off.coerceAtMost(80f), 180f), ink, w = 2f)
            }
            line(rect(250f + off, 150f, 40f, 34f), ink, w = 2f)
        }
        // the end view: the plug turning, and the bolt sliding back
        val turn = when (step) { 3 -> seg(u, .2f, 1.4f); 4 -> 1f; else -> 0f }
        line(arc(296f, 70f, 26f), ink, w = 1.6f, frac = intro)
        val a = -PF / 2 + turn * PF / 2
        line(296f, 70f, 296f + cos(a) * 20f, 70f + sin(a) * 20f, col = if (step == 3) acc else ink, w = 3f)
        label("end view", 268f, 30f, mut, 15f, intro)
        val bolt = if (step == 4) seg(u, 0f, 1f) * 26f else 0f
        line(rect(270f - bolt, 214f, 56f, 16f), if (step == 4) acc else ink, w = 2f, frac = intro)
        label("bolt", 236f - bolt, 226f, if (step == 4) acc else mut, 16f, intro)
        if (step == 2) label("all at the line", 24f, 236f, acc, 18f)
        step
    }

    val clock = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 32
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val run = t > 1.8f
        val tt = if (run) t - 1.8f else 0f
        val theta = .22f * sin(tt * PF)
        // the escape wheel, stepping one tooth per swing
        val ticks = floor(tt).toInt()
        val within = tt - ticks
        val wa = (ticks + ez(within / .12f)) * (2 * PF / 15f)
        val wx = 110f; val wy = 108f
        val wheel = List(31) { i -> val a = wa + i / 30f * 2 * PF; val r = if (i % 2 == 0) 34f else 24f; Offset(wx + cos(a) * r, wy + sin(a) * r) }
        line(wheel, if (step == 3) acc else ink, w = 1.8f, frac = intro)
        dot(wx, wy, 3f, ink, intro)
        // the anchor rocking with the pendulum, and the pendulum
        val px = 110f; val py = 34f
        val anchorCol = if (step == 1) acc else ink
        for (side in listOf(-1f, 1f)) {
            val a = PF / 2 + theta + side * .62f
            line(px, py, px + cos(a) * 52f, py + sin(a) * 52f, col = anchorCol, w = 2.4f, frac = intro)
        }
        val bx = px + sin(theta) * 176f; val by = py + cos(theta) * 176f
        val pCol = if (step == 2) acc else ink
        line(px, py, bx, by, col = pCol, w = 1.6f, frac = intro)
        line(arc(bx, by, 14f), pCol, w = 2f, frac = intro)
        dot(px, py, 3.5f, ink, intro)
        // the weight on its cord, driving the drum
        val drop = (tt * 3f) % 60f
        val wCol = if (step == 0) acc else ink
        line(arc(210f, 46f, 14f), wCol, w = 1.8f, frac = intro)
        line(224f, 46f, 224f, 122f + drop, col = wCol, w = 1.2f, frac = intro)
        line(rect(212f, 122f + drop, 24f, 40f), wCol, w = 2f, frac = intro)
        line(pts(196f, 46f, 144f, 100f), mut, w = 1f, frac = intro, single = true)
        // the face, its hands moving in small steps
        line(arc(286f, 76f, 34f), if (step == 4) acc else ink, w = 1.8f, frac = intro)
        val m = (ticks + ez(within / .12f)) * (2 * PF / 60f) - PF / 2
        line(286f, 76f, 286f + cos(m) * 26f, 76f + sin(m) * 26f, col = if (step == 4) acc else ink, w = 1.8f, single = true)
        line(286f, 76f, 286f + cos(m / 12f - PF / 2.2f) * 16f, 76f + sin(m / 12f - PF / 2.2f) * 16f, col = ink, w = 2.6f, single = true)
        if (run && within < .15f) label("tick", 150f, 70f, acc, 18f, 1f - within / .15f)
        if (step == 0) label("weight", 244f, 160f, acc, 18f)
        if (step == 1) label("escapement", 6f, 30f, acc, 18f)
        step
    }

    val breaker = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 33
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val tripped = step == 3 && u > .3f || step == 4
        // the box
        line(rect(96f, 36f, 150f, 178f), frac = intro)
        // the way the current runs: in, through the contacts, the bimetal strip and the coil, and out to a heater
        val path = pts(6f, 70f, 132f, 70f, 158f, 70f, 176f, 70f, 176f, 140f, 210f, 140f, 210f, 196f, 326f, 196f)
        line(pts(6f, 70f, 132f, 70f), ink, w = 1.6f, frac = intro)
        val bend = if (step == 1) seg(u, 0f, 1.2f) * 10f else if (step >= 2 && step < 4) 6f else 0f
        line(pts(158f, 70f, 176f, 70f), ink, w = 1.6f, frac = intro)
        line(List(9) { i -> val f = i / 8f; Offset(176f + bend * sin(f * PF), 70f + f * 70f) }, if (step == 1) acc else ink, w = 3f, frac = intro)
        label("bimetal", 186f, 106f, if (step == 1) acc else mut, 16f, intro)
        line(pts(176f, 140f, 210f, 140f, 210f, 152f), ink, w = 1.6f, frac = intro)
        line(zig(210f, 152f, 210f, 192f, 6, 9f), if (step == 2) acc else ink, w = 2f, frac = intro)
        label("coil", 226f, 178f, if (step == 2) acc else mut, 16f, intro)
        line(pts(210f, 192f, 210f, 196f, 326f, 196f), ink, w = 1.6f, frac = intro)
        // the contacts: closed, or sprung apart
        val gap = if (tripped) 18f else 0f
        line(pts(132f, 70f, 140f, 70f), ink, w = 3f, frac = intro)
        line(pts(150f, 70f - gap, 158f, 70f), if (step == 3) acc else ink, w = 3f, frac = intro)
        dot(140f, 70f, 3f, ink, intro); dot(150f, 70f - gap, 3f, ink, intro)
        // the lever
        val la = if (tripped) PF * .8f else PF * .2f
        line(170f, 36f, 170f - cos(la) * 30f, 36f - sin(la) * 30f, col = if (step == 3) acc else ink, w = 3.4f, frac = intro)
        label(if (tripped) "off" else "on", 196f, 26f, if (step == 3) acc else mut, 17f, intro)
        // the heater at the end of the line
        line(zig(290f, 196f, 290f, 150f, 4, 8f), if (step == 0 && !tripped) acc else ink, w = 1.8f, frac = intro)
        if (t <= 1.8f) return@HowScene -1
        if (!tripped) {
            val n = if (step == 0) 14 else 8
            for (k in 0 until n) { val p = along(path, (t * (if (step == 0) .5f else .3f) + k / n.toFloat()) % 1f); dot(p.x, p.y, 2.6f, acc, .9f) }
        }
        when (step) {
            0 -> label("too much current", 6f, 236f, acc, 18f)
            1 -> { for (k in 0 until 3) { val g = (u + k / 3f) % 1f; line(sineLine(192f, 204f, 120f - g * 30f, 2f, 1.5f, t, 8), acc, w = 1.2f, alpha = 1f - g, single = true, k = k) }; label("slow overload", 6f, 236f, acc, 18f) }
            2 -> { line(arc(210f, 172f, 26f + (u * 20f) % 10f, -PF * .9f, -PF * .1f, 12), acc, w = 1.2f, alpha = .6f, single = true); label("short circuit", 6f, 236f, acc, 18f) }
            3 -> label("trip", 6f, 236f, acc, 20f, seg(u, .3f, .6f))
            4 -> label("wires stay cool", 6f, 236f, acc, 18f)
        }
        step
    }

    val zip = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 34
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val sx = 120f; val sy = 112f
        val dir = if (step == 3) -1f else 1f
        val scroll = if (t > 1.8f) (if (step == 3) -(u * 14f) else (t - 1.8f) * 14f) else 0f
        // the tapes
        line(pts(sx - 10f, sy, sx - 66f, 6f), mut, w = 1.2f, frac = intro)
        line(pts(sx + 10f, sy, sx + 66f, 6f), mut, w = 1.2f, frac = intro)
        line(pts(sx - 12f, sy, sx - 12f, 244f), mut, w = 1.2f, frac = intro)
        line(pts(sx + 12f, sy, sx + 12f, 244f), mut, w = 1.2f, frac = intro)
        // the teeth: apart above the slider, meshed below it
        val gap = 12f
        for (side in listOf(-1f, 1f)) {
            for (i in -12 until 14) {
                val d = i * gap + ((scroll * dir + (if (side > 0) gap / 2 else 0f)) % gap + gap) % gap
                val col = if (step == 2 && d > 0f) acc else ink
                if (d < 0f) {
                    val f = -d / 110f
                    if (f > 1f) continue
                    val x = sx + side * (8f + f * 58f)
                    val y = sy - f * 106f
                    line(pts(x - side * 2f, y, x + side * 8f, y - 2f), ink, w = 3f, alpha = intro, single = true, k = i)
                } else {
                    val y = sy + d
                    if (y > 244f) continue
                    line(pts(sx + side * 10f, y, sx - side * 4f, y), col, w = 3f, alpha = intro, single = true, k = i + 40)
                }
            }
        }
        // the slider, with its wedge
        line(pts(sx - 22f, sy - 26f, sx + 22f, sy - 26f, sx + 14f, sy + 12f, sx - 14f, sy + 12f, sx - 22f, sy - 26f), if (step == 0) acc else ink, w = 2.2f, frac = intro)
        line(pts(sx, sy - 24f, sx - 5f, sy - 14f, sx, sy - 4f, sx + 5f, sy - 14f, sx, sy - 24f), if (step == 3) acc else ink, w = 1.6f, frac = intro)
        if (t > 1.8f) arrow(sx + 40f, sy + 10f, sx + 40f, sy + 10f - dir * 30f, mut)
        // the close-up: a bump dropping into a hollow at an angle
        val zx = 252f; val zy = 116f
        line(arc(zx, zy, 62f), ink, w = 1.6f, frac = intro)
        val tilt = when (step) { 1 -> 1f - seg(u, .4f, 1.6f); 2 -> 0f; 3 -> seg(u, .2f, 1.2f); else -> 1f }
        val drop = when (step) { 1 -> seg(u, .4f, 1.6f); 2 -> 1f; 3 -> 1f - seg(u, .2f, 1.2f); else -> 0f }
        // lower tooth: a cup with a bump; the upper one comes down onto it
        line(pts(zx - 24f, zy + 30f, zx - 24f, zy + 6f, zx - 10f, zy + 6f, zx - 10f, zy + 14f, zx + 10f, zy + 14f, zx + 10f, zy + 6f, zx + 24f, zy + 6f, zx + 24f, zy + 30f), ink, w = 2f, frac = intro)
        val ux = zx + tilt * 18f; val uy = zy - 30f + drop * 24f
        val ca = tilt * .5f
        fun r(x: Float, y: Float) = Offset(ux + x * cos(ca) - y * sin(ca), uy + x * sin(ca) + y * cos(ca))
        line(listOf(r(-24f, -22f), r(-24f, 0f), r(-8f, 0f), r(-8f, 12f), r(8f, 12f), r(8f, 0f), r(24f, 0f), r(24f, -22f)), if (step == 1 || step == 3) acc else ink, w = 2f, frac = intro)
        when (step) {
            1 -> label("at an angle", 210f, 206f, acc, 18f)
            2 -> label("locked", 226f, 206f, acc, 18f)
            3 -> label("prised apart", 206f, 206f, acc, 18f)
        }
        step
    }

    val smokeAlarm = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 35
        val step = HowScenes.stepOf(t, 1.8f, 2.8f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.8f)
        // the dark chamber, with gaps for air
        line(pts(30f, 46f, 300f, 46f), frac = intro)
        line(pts(30f, 46f, 30f, 196f, 120f, 196f), frac = intro)
        line(pts(150f, 196f, 230f, 196f), frac = intro)
        line(pts(260f, 196f, 300f, 196f, 300f, 46f), frac = intro)
        hatch(32f, 48f, 266f, 6f, gap = 6f, alpha = .4f, frac = intro)
        // the light and its beam, which misses the sensor
        line(rect(40f, 98f, 20f, 18f), ink, w = 2f, frac = intro)
        label("light", 38f, 90f, mut, 16f, intro)
        line(pts(60f, 107f, 292f, 107f), if (step == 0) acc else mut, w = if (step == 0) 2f else 1.2f, frac = intro, alpha = .8f)
        val sensorCol = if (step == 2) acc else ink
        line(rect(176f, 168f, 26f, 14f), sensorCol, w = 2f, frac = intro)
        line(pts(160f, 150f, 160f, 182f), mut, w = 1.4f, frac = intro)
        label("sensor", 168f, 160f, sensorCol, 16f, intro)
        if (t <= 1.8f) return@HowScene -1
        // smoke drifting in from below
        val smoke = step >= 1
        if (smoke) for (k in 0 until 12) {
            val g = ((if (step == 1) u / 2.8f else 1f) * 1.2f - k * .05f).coerceIn(0f, 1f)
            val x = 135f + sin(k * 2.3f + t * .7f) * 50f + k * 3f
            val y = 230f - g * (120f + (k % 4) * 12f) + sin(t * 1.3f + k) * 4f
            if (g > 0f) line(arc(x, y, 4f + (k % 3), n = 10), mut, w = 1.4f, alpha = min(1f, g * 3f) * .8f, single = true, k = k)
        }
        // light scattered off the smoke onto the sensor
        if (step >= 2) for (k in 0 until 4) {
            val x = 100f + k * 36f + sin(t + k) * 6f
            line(pts(x, 108f, 189f, 168f), acc, w = 1.4f, alpha = .5f + .5f * sin(t * 6f + k), single = true, k = k)
            dot(x, 108f, 2.4f, acc)
        }
        if (step == 3) {
            for (k in 0 until 3) { val g = (u * 1.4f + k / 3f) % 1f; line(arc(166f, 30f, 10f + g * 60f, -PF * .85f, -PF * .15f, 14), acc, w = 1.6f, alpha = 1f - g, single = true, k = k) }
            label("beep!", 196f, 26f, acc, 22f)
        }
        step
    }

    val toilet = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 36
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the cistern and its water
        line(rect(20f, 24f, 92f, 78f), frac = intro)
        val cist = when (step) { -1 -> 40f; 0 -> lerpF(40f, 92f, seg(u, 0f, 1.6f)); 1, 2, 3 -> 92f; else -> lerpF(92f, 40f, seg(u, .6f, 2.2f)) }
        fill(pts(22f, cist, 110f, cist, 110f, 100f, 22f, 100f), acc, .16f)
        line(pts(22f, cist, 110f, cist), if (step == 0 || step == 4) acc else mut, w = 1.4f, single = true)
        line(pts(66f, 102f, 66f, 118f, 124f, 118f), ink, w = 1.8f, frac = intro)
        // the bowl, the bend and the drain
        val bowl = pts(118f, 112f, 128f, 172f, 150f, 196f, 178f, 200f)
        val trap = pts(178f, 200f, 206f, 166f, 230f, 150f, 250f, 166f, 258f, 236f)
        line(pts(118f, 112f, 220f, 112f, 222f, 150f), frac = intro)
        line(bowl, frac = intro)
        line(pts(178f, 214f, 206f, 182f, 230f, 166f, 242f, 176f, 244f, 236f), frac = intro)
        line(trap, frac = intro)
        line(pts(10f, 236f, 322f, 236f), mut, w = 1.2f, frac = intro)
        label("cistern", 26f, 18f, mut, 16f, intro)
        if (t <= 1.8f) return@HowScene -1
        // the water in the bowl, rising and falling
        val level = when (step) { 0 -> lerpF(168f, 150f, seg(u, .4f, 2.2f)); 1 -> lerpF(150f, 140f, seg(u, 0f, 1f)); 2 -> 140f; 3 -> lerpF(140f, 190f, seg(u, .1f, 1.8f)); else -> lerpF(190f, 168f, seg(u, .6f, 2.2f)) }
        val left = 118f + (level - 112f) / 60f * 10f
        fill(pts(left, level, 216f, level, 206f, 180f, 178f, 200f, 150f, 196f, 128f, 172f), acc, .16f)
        line(pts(left, level, 214f, level), if (step == 1) acc else mut, w = 1.4f, single = true)
        // flow from the cistern
        if (step == 0) for (k in 0 until 5) { val p = along(pts(66f, 102f, 66f, 118f, 124f, 118f, 130f, 140f), (u * .8f + k / 5f) % 1f); dot(p.x, p.y, 2.6f, acc) }
        // the siphon: the bend fills and pulls the bowl empty
        if (step == 2 || step == 3) {
            line(trap, acc, w = 7f, frac = if (step == 2) seg(u, 0f, 1.6f) else 1f, alpha = .5f, single = true)
            if (step == 3) { for (k in 0 until 6) { val p = along(trap, (u * .9f + k / 6f) % 1f); dot(p.x, p.y, 2.6f, acc) }; label("gurgle", 254f, 130f, acc, 18f) }
            if (step == 2) label("siphon", 236f, 130f, acc, 18f, seg(u, 1f, 1.6f))
        }
        if (step == 4) {
            for (k in 0 until 3) { val g = (u * 1.2f + k / 3f) % 1f; line(arc(232f - g * 10f, 160f + g * 40f, 3f, n = 8), acc, w = 1.2f, alpha = 1f - g, single = true, k = k) }
            label("air in: refill", 14f, 150f, acc, 17f)
        }
        step
    }
}
