package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** How things work motion pictures: Music and sound (see HowScenes). */
internal object HowSound {

    val steelpan = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 11
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val cx = 166f; val cy = 70f; val rx = 104f; val ry = 26f
        // the drum is cut down to a short skirt once the top is sunk
        val bottom = if (step <= 0) 214f else 150f
        val glow = step == 3
        val body = if (glow) acc else ink
        line(ellipse(cx, cy, rx, ry, 0f, PF, 24), body, frac = intro)
        line(ellipse(cx, cy, rx, ry, PF, 2 * PF, 24), body, frac = intro)
        line(cx - rx, cy, cx - rx, bottom, col = body, frac = intro)
        line(cx + rx, cy, cx + rx, bottom, col = body, frac = intro)
        line(ellipse(cx, bottom, rx, ry, 0f, PF, 24), body, frac = intro)
        if (step <= 0) {
            line(ellipse(cx, 120f, rx, ry, 0f, PF, 24), mut, w = 1.4f, frac = intro)
            line(ellipse(cx, 168f, rx, ry, 0f, PF, 24), mut, w = 1.4f, frac = intro)
            if (step == 0) label("55 gallons", 166f, 236f, mut, 17f, seg(u, .3f, .8f), align = 0)
        }
        // the bowl: the top sunk in by hammering
        val depth = when { step < 1 -> 0f; step == 1 -> 30f * seg(u, 0f, 2.2f); else -> 30f }
        if (depth > 0f) line(ellipse(cx, cy, rx - 6f, ry - 4f + depth, 0f, PF, 24), if (step == 1) acc else ink, w = 1.6f)
        if (step == 1) {
            val hit = (u * 3f) % 1f
            val hx = cx + listOf(-50f, 30f, -10f, 55f, -35f, 10f)[((u * 3f).toInt()) % 6]
            val hy = cy + 6f + depth * .6f - 36f * (1f - abs(hit * 2f - 1f))
            line(hx, hy, hx + 34f, hy - 40f, col = ink, w = 2f)
            line(rect(hx - 9f, hy - 7f, 18f, 9f), ink, w = 2f)
            if (hit < .15f) for (k in 0 until 3) line(hx - 14f + k * 14f, hy + 10f, hx - 18f + k * 18f, hy + 16f, col = acc, w = 1.4f, single = true)
            label("sink the top", 24f, 236f, acc, 18f, seg(u, .2f, .6f))
        }
        // the notes, marked out and grooved
        val notes = listOf(Offset(cx, cy + 18f) to 18f, Offset(cx - 52f, cy + 6f) to 15f, Offset(cx + 52f, cy + 6f) to 15f, Offset(cx - 26f, cy - 8f) to 12f, Offset(cx + 26f, cy - 8f) to 12f, Offset(cx - 78f, cy - 4f) to 10f, Offset(cx + 78f, cy - 4f) to 10f)
        if (step >= 2) notes.forEachIndexed { i, (p, r) ->
            val f = if (step == 2) seg(u, i * .25f, i * .25f + .5f) else 1f
            val on = step == 4 && i == ((u / .8f).toInt() % notes.size)
            line(ellipse(p.x, p.y, r, r * .42f), if (step == 2 || on) acc else ink, w = 1.6f, frac = f, k = i * 5)
        }
        if (step == 3) {
            for (k in 0 until 6) flame(86f + k * 32f, 214f, 26f, t, k)
            label("heat to temper", 24f, 236f, acc, 18f, seg(u, .2f, .6f))
        }
        if (step == 4) {
            val i = (u / .8f).toInt() % notes.size
            val p = notes[i].first
            val f = (u / .8f) % 1f
            val sy = p.y - 30f + 26f * (1f - min(1f, f * 4f)).let { 1f - it }
            line(p.x + 30f, sy - 30f, p.x + 4f, sy, col = ink, w = 2f)
            dot(p.x + 4f, sy, 3.5f, ink)
            for (n in 0 until 2) {
                val g = (f + n * .5f) % 1f
                musicNote(p.x + 10f + n * 14f + g * 10f, p.y - 20f - g * 50f, acc, 1f - g)
            }
            label("tuned by ear", 24f, 236f, acc, 18f)
        }
        step
    }

    val guitar = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 12
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val y = 150f
        // the guitar lying on its side: neck to the left, body to the right
        line(10f, y - 10f, 30f, y - 12f, 30f, y + 12f, 10f, y + 10f, 10f, y - 10f, frac = intro)
        line(30f, y - 8f, 170f, y - 8f, frac = intro)
        line(30f, y + 8f, 170f, y + 8f, frac = intro)
        for (i in 1..6) line(30f + i * 22f, y - 8f, 30f + i * 22f, y + 8f, col = mut, w = 1f, frac = intro, single = true, k = i)
        val shake = if (step >= 3) sin(t * 40f) * 1.2f else 0f
        val top = if (step == 3) acc else ink
        line(arc(204f, y, 40f + shake, PF * .62f, PF * 1.38f, 16), top, frac = intro)
        line(arc(270f, y, 54f + shake, -PF * .8f, PF * .8f, 24), top, frac = intro)
        line(pts(189f, y - 37f - shake, 212f, y - 27f, 226f, y - 32f - shake), top, frac = intro)
        line(pts(189f, y + 37f + shake, 212f, y + 27f, 226f, y + 32f + shake), top, frac = intro)
        line(arc(212f, y, 14f), ink, w = 1.6f, frac = intro)
        val bridge = if (step == 3) acc else ink
        line(rect(284f, y - 12f, 6f, 24f), bridge, w = 2f, frac = intro)
        // the vibrating string: from the nut, or from the fret pressed
        val from = if (step >= 1) 118f else 30f
        val len = 287f - from
        val speed = if (step >= 1) 7f else 3.5f
        val amp = if (t < 1.8f) 0f else 7f * exp(-((t - 1.8f) % 2.4f) * .6f)
        line(30f, y, from, y, col = ink, w = 1.4f, frac = intro)
        val sv = List(25) { i -> val f = i / 24f; Offset(from + len * f, y + amp * sin(f * PF) * cos(t * speed * 2 * PF)) }
        line(sv, if (step <= 1) acc else ink, w = 1.8f, amp = .6f, frac = intro)
        line(30f, y - 4f, 287f, y - 4f, col = mut, w = 1f, frac = intro, single = true)
        line(30f, y + 4f, 287f, y + 4f, col = mut, w = 1f, frac = intro, single = true)
        if (step >= 1) {
            dot(from, y - 6f, 5f, ink, .9f)
            label("press: shorter", 84f, y - 22f, if (step == 1) acc else mut, 17f)
        } else if (t > 1.8f) label("pluck", 236f, y - 40f, acc, 18f, seg(u, .1f, .4f))
        // the note it makes, as a trace
        if (t > 1.8f) {
            val cycles = if (step >= 1) 8f else 4f
            line(sineLine(24f, 200f, 44f, 12f * (amp / 7f + .15f), cycles, -t * speed / 2f), if (step == 2) acc else mut, w = 1.6f, amp = .6f, single = true)
            label(if (step >= 1) "higher note" else "low note", 212f, 50f, if (step == 2) acc else mut, 18f)
        }
        if (step == 4) for (k in 0 until 4) {
            val g = (u * .9f + k / 4f) % 1f
            line(arc(212f, y, 30f + g * 90f, -PF * .9f, -PF * .1f, 18), acc, w = 1.4f, alpha = (1f - g) * .9f, single = true, k = k)
        }
        step
    }

    val piano = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 13
        val step = HowScenes.stepOf(t, 1.8f, 2f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2f)
        // how far the key is pressed, how high the hammer is, and whether the damper is lifted
        val press = when (step) { -1 -> 0f; 0 -> seg(u, .3f, .9f); 1, 2, 3 -> 1f; else -> 1f - seg(u, .1f, .5f) }
        val lift = when (step) {
            1 -> seg(u, .1f, 1.2f)
            2 -> 1f
            3 -> if (u < .25f) 1f else 1f - .6f * seg(u, .25f, .9f)
            4 -> .4f * (1f - seg(u, .1f, .6f))
            else -> 0f
        }
        val ringing = step == 3 && u > .2f || step == 4 && u < .35f
        // the key: a lever on a pivot
        val tilt = press * 14f
        val keyCol = if (step == 0) acc else ink
        line(24f, 200f + tilt, 210f, 200f - tilt * 1.1f, col = keyCol, w = 2.6f, frac = intro)
        line(24f, 210f + tilt, 210f, 210f - tilt * 1.1f, col = keyCol, w = 1.6f, frac = intro)
        line(110f, 220f, 118f, 206f, 126f, 220f, 110f, 220f, frac = intro)
        if (t > 1.8f) { dot(34f, 188f + tilt, 7f, ink, .25f); label("press", 20f, 182f + tilt, if (step == 0) acc else mut, 18f) }
        line(6f, 228f, 326f, 228f, col = mut, w = 1.2f, frac = intro)
        // the jack, standing on the key's far end
        val jackX = 190f
        val jackTop = 186f - tilt * .9f
        val jackCol = if (step == 2) acc else ink
        val jt = if (step == 2 || step == 3) 6f else 0f
        line(jackX, 196f - tilt, jackX + jt, jackTop, col = jackCol, w = 2.4f, frac = intro)
        // the hammer on its shank
        val hx = 160f
        val hy = lerpF(150f, 72f, lift)
        val hamCol = if (step == 1 || step == 3) acc else ink
        line(250f, 176f, hx, hy, col = hamCol, w = 2f, frac = intro)
        line(arc(hx, hy - 6f, 10f, n = 18), hamCol, w = 2f, frac = intro)
        dot(250f, 176f, 3f, ink, intro)
        // the string, and the damper resting on it
        val sAmp = if (ringing) 3f * sin(t * 50f) else 0f
        line(List(21) { i -> val f = i / 20f; Offset(lerpF(90f, 326f, f), 58f + sAmp * sin(f * PF)) }, if (ringing) acc else ink, w = 1.6f, frac = intro)
        val dampUp = if (press > .5f && step != 4) 12f else 12f * (1f - seg(u, .1f, .5f)).let { if (step == 4) it else 0f }
        val dCol = if (step == 4) acc else ink
        line(rect(270f, 40f - dampUp, 22f, 16f), dCol, w = 1.8f, frac = intro)
        line(281f, 40f - dampUp, 281f, 14f - dampUp, col = dCol, w = 1.6f, frac = intro)
        if (t > 1.8f) {
            label("string", 96f, 48f, mut, 17f)
            label("damper", 296f, 30f, if (step == 4) acc else mut, 16f)
            label("hammer", 112f, hy + 30f, if (step == 1 || step == 3) acc else mut, 17f)
            if (step == 2) label("escapement", 200f, 170f, acc, 17f)
            if (ringing) for (k in 0 until 2) { val g = (t * .8f + k * .5f) % 1f; musicNote(210f + k * 20f + g * 12f, 40f - g * 30f, acc, (1f - g) * .9f) }
        }
        step
    }

    val microphone = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 14
        val step = HowScenes.stepOf(t, 1.8f, 2.2f, 5)
        val tt = max(0f, t - 1.6f)
        fun sig(x: Float) = (sin(x * 2 * PF * 1.1f) * .7f + sin(x * 2 * PF * 2.6f) * .3f)
        val d = 6f * sig(tt) * seg(t, 1.6f, 2.2f)
        // sound arriving from the left
        if (t > 1.6f) for (k in 0 until 4) {
            val age = (tt * 1.1f + k / 4f) % 1f
            val x = 14f + age * 80f
            line(arc(x - 40f, 120f, 40f, -.6f, .6f, 12), if (step == 0) acc else ink, w = 1.6f, alpha = (1f - age * .7f) * seg(t, 1.7f, 2.3f), single = true, k = k)
        }
        label("voice", 14f, 70f, if (step == 0) acc else ink, alpha = seg(t, 1.8f, 2.2f))
        // the diaphragm and the coil fixed to it
        val dx = 112f + d
        val dc = if (step == 1) acc else ink
        line(List(13) { i -> Offset(dx + 4f * sin(i / 12f * PF), 60f + i * 10f) }, dc, w = 2.2f, frac = intro)
        label("diaphragm", 70f, 206f, dc, 17f, seg(t, 1.9f, 2.3f))
        val cc = if (step == 2) acc else ink
        line(dx + 4f, 106f, dx + 20f, 106f, col = cc, w = 1.4f, frac = intro)
        line(dx + 4f, 134f, dx + 20f, 134f, col = cc, w = 1.4f, frac = intro)
        line(List(9) { i -> Offset(dx + 20f + if (i % 2 == 1) 6f else 0f, 106f + i * 3.5f) }, cc, w = 2f, amp = .7f, frac = intro)
        // the magnet, fixed
        line(128f, 82f, 176f, 82f, 176f, 178f, 128f, 178f, 128f, 164f, 160f, 164f, 160f, 96f, 128f, 96f, 128f, 82f, frac = intro)
        line(132f, 112f, 156f, 112f, 156f, 128f, 132f, 128f, frac = intro, w = 1.4f)
        hatch(162f, 84f, 12f, 92f, frac = intro)
        label("magnet", 128f, 72f, if (step == 2) acc else ink, alpha = seg(t, 2f, 2.4f))
        // the wires out, carrying the copy of the sound
        val wc = if (step == 3) acc else ink
        line(176f, 112f, 236f, 112f, col = ink, w = 1.4f, frac = intro)
        line(176f, 136f, 236f, 136f, col = ink, w = 1.4f, frac = intro)
        if (t > 1.6f) {
            val wave = List(21) { i -> val x = 178f + i * 2.9f; Offset(x, 98f - 8f * sig(tt - (x - 178f) / 60f)) }
            line(wave, wc, w = if (step == 3) 2.2f else 1.4f, amp = .7f, alpha = if (step >= 3) 1f else .5f)
            label("current", 186f, 160f, wc, 17f, seg(t, 2.1f, 2.5f))
        }
        // the amplifier
        val ac = if (step == 4) acc else ink
        line(236f, 96f, 236f, 152f, 290f, 124f, 236f, 96f, col = ac, w = 2f, frac = intro)
        line(290f, 124f, 322f, 124f, col = ac, w = 1.6f, frac = intro)
        if (step == 4) {
            val u = HowScenes.inStep(t, 1.8f, 2.2f)
            label("louder, saved, sent", 200f, 216f, acc, 17f, seg(u, .1f, .5f))
            val big = List(13) { i -> val x = 292f + i * 2.5f; Offset(x, 124f - 14f * sig(tt - (x - 292f) / 60f)) }
            line(big, acc, w = 1.8f, amp = .6f, single = true)
        }
        step
    }

    val recordedVoice = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 15
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a head in profile, facing right
        line(arc(110f, 104f, 58f, -PF * .95f, PF * .18f, 30), frac = intro)
        line(arc(110f, 104f, 58f, PF * .18f, PF * .35f, 6).first().let { a -> listOf(a, Offset(168f, 138f), Offset(158f, 150f), Offset(150f, 168f), Offset(128f, 170f)) }, frac = intro)
        line(arc(110f, 104f, 58f, -PF * .95f, -PF * 1.05f, 4).last().let { listOf(it, Offset(60f, 140f), Offset(82f, 160f), Offset(86f, 232f)) }, frac = intro)
        line(128f, 170f, 126f, 232f, frac = intro)
        line(160f, 142f, 166f, 143f, col = ink, w = 1.6f, frac = intro)
        // the ear, on the side of the head
        val earOn = step == 3
        line(arc(82f, 110f, 12f, -PF * .5f, PF * .7f, 12), if (earOn) acc else ink, w = 2f, frac = intro)
        // vocal cords in the throat
        val cordCol = if (step == 0) acc else ink
        val buzz = if (t > 1.8f) sin(t * 60f) * 2f else 0f
        line(zig(96f, 190f, 118f, 190f + buzz, 4, 3f), cordCol, w = 1.6f, amp = .6f, frac = intro)
        label("vocal cords", 132f, 214f, cordCol, 16f, seg(t, 1.8f, 2.2f))
        if (t <= 1.8f) return@HowScene -1
        // through the air: out of the mouth, round to the ear and on to the phone
        val airOn = step == 1 || step == 3 || step == 4
        if (step >= 1) for (k in 0 until 4) {
            val g = (u * .8f + k / 4f) % 1f
            line(arc(166f, 142f, 14f + g * 120f, -.5f, .5f, 12), if (airOn) acc else mut, w = 1.5f, alpha = (1f - g) * .9f, single = true, k = k)
        }
        if (step == 1 || step == 3) {
            val p = pts(170f, 132f, 184f, 90f, 150f, 30f, 90f, 34f, 76f, 92f)
            line(p, acc, w = 1.4f, frac = seg(u, 0f, 1f), alpha = .8f, amp = 1f)
            label("air", 176f, 64f, acc, 18f)
        }
        // through bone: inside, straight up to the ear, carrying the low notes
        val boneOn = step == 2 || step == 3
        if (boneOn) {
            val f = seg(u, 0f, .8f)
            for (k in 0 until 3) line(pts(104f + k * 6f, 186f, 96f + k * 4f, 150f, 88f + k * 3f, 120f), acc, w = 1.4f, frac = f, alpha = .8f, k = k * 3)
            label("bone: low notes", 18f, 30f, acc, 18f)
        }
        if (step == 3) label("you hear both", 18f, 236f, acc, 18f)
        // the phone, which only hears the air
        val phoneOn = step == 4
        line(rect(268f, 90f, 40f, 72f), if (phoneOn) acc else ink, w = 2f)
        line(sineLine(274f, 302f, 126f, if (phoneOn) 6f else 2f, 4f, -t * 2f, 20), if (phoneOn) acc else mut, w = 1.4f, single = true)
        if (phoneOn) label("air only", 252f, 186f, acc, 18f)
        step
    }
}
