package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min

/*
 * The moments the scenes play when a new quote arrives (see QuoteWake), drawn over each scene by its
 * SketchScene.wake, and the small pieces they are made of. Every one is a function of u, the seconds into the
 * wake (0 to QuoteWake.SECONDS), and ends with nothing left on screen. Positions are in the scene's own units:
 * the full 1080 x 2340 design space, or the mockup's 300 x 650 for the scenes drawn at mockup scale. Like the
 * scenes, they keep what matters above the app's floating tab bar.
 */

// ---- pieces ---------------------------------------------------------------------------------

/** A soft added light at [x], [y]. */
internal fun wakeLight(k: Sk, x: Float, y: Float, r: Float, rgb: Int, a: Float) {
    if (a <= 0.002f) return
    k.saved { k.op = Op.LIGHTER; glowAt(k, x, y, r, rgb, a) }
}

/** [n] rings spreading from [x], [y] over [a]..[b] seconds, squashed to [squash] for water seen at an angle. */
internal fun wakeRings(k: Sk, u: Float, a: Float, b: Float, x: Float, y: Float, r: Float, squash: Float, rgb: Int, alpha: Float, lw: Float, n: Int = 3, gap: Float = 0.22f) {
    k.saved {
        k.lw = lw
        for (i in 0 until n) {
            val p = (u - a - i * gap) / (b - a - (n - 1) * gap)
            if (p <= 0f || p >= 1f) continue
            val rr = r * ease(p) + 2f
            k.ss(hexa(rgb, alpha * (1f - p) * (1f - p)))
            k.beginPath(); k.ellipse(x, y, rr, rr * squash, 0f, 0f, 2f * PIF); k.stroke()
        }
    }
}

/** A streak of light from ([x0], [y0]) to ([x1], [y1]) over [a]..[b] seconds, with a fading tail [tail] long (0–1). */
internal fun wakeStreak(k: Sk, u: Float, a: Float, b: Float, x0: Float, y0: Float, x1: Float, y1: Float, rgb: Int, lw: Float, tail: Float = 0.35f) {
    if (u <= a || u >= b + (b - a) * tail) return
    val p = ((u - a) / (b - a)).coerceIn(0f, 1f)
    val q = max(0f, (u - a) / (b - a) - tail)
    val fade = if (u > b) 1f - (u - b) / ((b - a) * tail) else 1f
    val hx = lerp(x0, x1, p); val hy = lerp(y0, y1, p)
    val tx = lerp(x0, x1, q); val ty = lerp(y0, y1, q)
    k.saved {
        k.op = Op.LIGHTER; k.cap = Paint.Cap.ROUND
        k.ss(k.lin(tx, ty, hx, hy, 0f to hexa(rgb, 0f), 1f to hexa(rgb, 0.9f * fade))); k.lw = lw
        k.line(tx, ty, hx, hy)
        if (u < b) glowAt(k, hx, hy, lw * 6f, rgb, 0.7f * fade)
    }
}

/** A flock of [n] small birds flying from ([x0], [y0]) to ([x1], [y1]) over [a]..[b] seconds. */
internal fun wakeBirds(k: Sk, u: Float, a: Float, b: Float, x0: Float, y0: Float, x1: Float, y1: Float, n: Int, size: Float, col: Int, seed: Int = 1) {
    if (u <= a || u >= b) return
    val p = (u - a) / (b - a)
    k.saved {
        k.ss(col); k.lw = max(1f, size * 0.16f); k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND
        for (i in 0 until n) {
            val lag = hashI(i * 7 + seed) * 0.25f
            val q = p * 1.25f - lag
            if (q <= 0f || q >= 1f) continue
            val ox = (hashI(i * 3 + seed) - 0.5f) * size * 7f
            val oy = (hashI(i * 5 + seed) - 0.5f) * size * 4f + sinf(q * 6f + i) * size * 0.4f
            val x = lerp(x0, x1, q) + ox
            val y = lerp(y0, y1, q) + oy - sinf(q * PIF) * size * 2f
            val s = size * (0.7f + 0.5f * hashI(i * 11 + seed))
            val f = sinf(u * 14f + i * 1.7f) * s * 0.5f
            k.beginPath(); k.moveTo(x - s, y - f); k.quadTo(x - s * 0.45f, y - s * 0.5f - f * 0.3f, x, y); k.quadTo(x + s * 0.45f, y - s * 0.5f - f * 0.3f, x + s, y - f); k.stroke()
        }
    }
}

/** Long wind strokes sweeping from left to right across [y0]..[y1] over [a]..[b] seconds. */
internal fun wakeGust(k: Sk, u: Float, a: Float, b: Float, w: Float, y0: Float, y1: Float, n: Int, rgb: Int, alpha: Float, lw: Float, curl: Boolean = false) {
    if (u <= a || u >= b) return
    val p = (u - a) / (b - a)
    k.saved {
        k.cap = Paint.Cap.ROUND
        for (i in 0 until n) {
            val lag = hashI(i * 13) * 0.35f
            val q = (p * 1.35f - lag)
            if (q <= 0f || q >= 1f) continue
            val y = lerp(y0, y1, hashI(i * 29 + 3))
            val len = w * (0.25f + 0.3f * hashI(i * 17))
            val head = lerp(-len, w + len, ease(q))
            val tail = head - len
            val wav = w * 0.02f
            k.ss(hexa(rgb, alpha * sinf(q * PIF))); k.lw = lw * (0.6f + 0.8f * hashI(i * 31))
            k.beginPath(); k.moveTo(tail, y)
            k.bezTo(tail + len * 0.33f, y - wav, tail + len * 0.66f, y + wav, head, y)
            if (curl) { val r = wav * 2.2f; k.ellipse(head, y - r, r, r, 0f, PIF / 2f, PIF / 2f + 1.6f * PIF) }
            k.stroke()
        }
    }
}

/** Petals, leaves or seeds lifted in a spiral from ([x], [y]) over [a]..[b] seconds. */
internal fun wakeFlurry(
    k: Sk, u: Float, a: Float, b: Float, x: Float, y: Float, spread: Float, rise: Float, n: Int, size: Float,
    colours: IntArray, seed: Int = 2, drawOne: ((Sk, Float, Int) -> Unit)? = null,
) {
    if (u <= a || u >= b) return
    val p = (u - a) / (b - a)
    for (i in 0 until n) {
        val lag = hashI(i * 7 + seed) * 0.3f
        val q = (p * 1.3f - lag)
        if (q <= 0f || q >= 1f) continue
        val ang = hashI(i * 3 + seed) * 2f * PIF + q * 3f
        val rr = spread * (0.3f + 0.7f * hashI(i * 5 + seed)) * ease(min(1f, q * 1.4f))
        val px = x + cosf(ang) * rr + q * spread * 0.4f
        val py = y + sinf(ang) * rr * 0.5f - rise * q * (0.6f + 0.6f * hashI(i * 9 + seed)) + q * q * rise * 0.5f
        val s = size * (0.6f + 0.6f * hashI(i * 19 + seed))
        val alpha = sinf(q * PIF).let { min(1f, it * 1.8f) }
        k.saved {
            k.translate(px, py); k.rotate(q * 9f + i); k.scale(1f, 0.4f + 0.6f * kotlin.math.abs(cosf(q * 7f + i)))
            k.alpha = alpha
            if (drawOne != null) drawOne(k, s, i) else { k.fs(colours[i % colours.size]); k.beginPath(); k.ellipse(0f, 0f, s, s * 0.55f, 0f, 0f, 2f * PIF); k.fill() }
        }
    }
}

/** A band of light sweeping across the scene from left to right over [a]..[b] seconds, tilted by [tilt]. */
internal fun wakeSweep(k: Sk, u: Float, a: Float, b: Float, x0: Float, x1: Float, y0: Float, y1: Float, rgb: Int, alpha: Float, width: Float, tilt: Float = 0.35f) {
    if (u <= a || u >= b) return
    val p = ease((u - a) / (b - a))
    val cx = lerp(x0 - width, x1 + width, p)
    val fade = sinf((u - a) / (b - a) * PIF)
    val cy = (y0 + y1) / 2f
    val h = y1 - y0
    k.saved {
        k.beginPath(); k.rect(x0, y0, x1 - x0, y1 - y0); k.clip()
        k.op = Op.LIGHTER
        // a band of light leaning by [tilt], soft on both sides and fading in and out along its length, so that
        // it has no hard edge anywhere: laid down in thin slices, each as strong as its place along the band
        k.translate(cx, cy); k.rotate(kotlin.math.atan(tilt))
        val slices = 28
        val sh = h / slices
        for (i in 0 until slices) {
            val v = (i + 0.5f) / slices
            val win = sinf(v * PIF).let { it * it }
            if (win < 0.01f) continue
            k.fs(k.lin(-width, 0f, width, 0f, 0f to hexa(rgb, 0f), 0.5f to hexa(rgb, alpha * fade * win), 1f to hexa(rgb, 0f)))
            k.fillRect(-width, -h / 2f + i * sh, 2f * width, sh)
        }
    }
}

/** Little four-pointed glints at [pts] (x, y pairs), each flashing in turn from [a], [step] seconds apart. */
internal fun wakeGlints(k: Sk, u: Float, a: Float, step: Float, pts: FloatArray, size: Float, rgb: Int) {
    k.saved {
        k.op = Op.LIGHTER
        for (i in 0 until pts.size / 2) {
            val g = wakeFlash(u, a + i * step, a + i * step + 0.55f, 0.3f)
            if (g <= 0f) continue
            val x = pts[i * 2]; val y = pts[i * 2 + 1]; val s = size * (0.6f + 0.6f * g)
            glowAt(k, x, y, s * 1.6f, rgb, 0.45f * g)
            k.fs(hexa(0xffffff, 0.9f * g))
            k.beginPath(); k.moveTo(x, y - s); k.quadTo(x, y, x + s * 0.18f, y); k.quadTo(x, y, x, y + s); k.quadTo(x, y, x - s * 0.18f, y); k.quadTo(x, y, x, y - s); k.fill()
            k.beginPath(); k.moveTo(x - s * 0.7f, y); k.quadTo(x, y, x, y + s * 0.13f); k.quadTo(x, y, x + s * 0.7f, y); k.quadTo(x, y, x, y - s * 0.13f); k.quadTo(x, y, x - s * 0.7f, y); k.fill()
        }
    }
}

/** A whole-picture wash of [rgb] at [alpha] (a flash of lightning, a lamp switched on). */
internal fun wakeWash(k: Sk, w: Float, h: Float, rgb: Int, alpha: Float, op: Op = Op.LIGHTER) {
    if (alpha <= 0.002f) return
    k.saved { k.op = op; k.fs(hexa(rgb, alpha)); k.fillRect(-200f, -200f, w + 400f, h + 400f) }
}

/** A simple butterfly, wings [open] (0 shut, 1 flat), [s] across, facing up, at the origin. */
internal fun wakeButterfly(k: Sk, s: Float, open: Float, fore: Int, hind: Int, edge: Int, veins: Boolean = false) {
    val o = 0.15f + 0.85f * open
    for (side in floatArrayOf(-1f, 1f)) k.saved {
        k.scale(side * o, 1f)
        k.fs(fore); k.beginPath(); k.moveTo(0f, 0f); k.bezTo(s * 0.2f, -s * 0.75f, s * 0.95f, -s * 0.8f, s * 0.9f, -s * 0.2f); k.bezTo(s * 0.8f, s * 0.05f, s * 0.3f, s * 0.05f, 0f, 0f); k.fill()
        k.ss(edge); k.lw = s * (if (veins) 0.07f else 0.04f); k.stroke()
        k.fs(hind); k.beginPath(); k.moveTo(0f, s * 0.02f); k.bezTo(s * 0.5f, s * 0.05f, s * 0.7f, s * 0.45f, s * 0.35f, s * 0.6f); k.bezTo(s * 0.15f, s * 0.65f, s * 0.05f, s * 0.35f, 0f, s * 0.02f); k.fill()
        k.stroke()
        if (veins) {
            // a monarch's dark veins and the white dots along its border
            k.ss(edge); k.lw = s * 0.022f
            k.line(0f, 0f, s * 0.82f, -s * 0.52f); k.line(0f, 0f, s * 0.62f, -s * 0.12f); k.line(s * 0.3f, -s * 0.3f, s * 0.55f, -s * 0.62f)
            k.line(0f, s * 0.02f, s * 0.45f, s * 0.42f); k.line(0f, s * 0.02f, s * 0.28f, s * 0.55f)
            k.fs(rgba(255, 255, 255, 0.85f))
            for (i in 0 until 4) k.dot(s * (0.88f - i * 0.03f), -s * (0.3f + i * 0.1f), s * 0.018f)
        }
    }
    k.fs(edge); k.beginPath(); k.ellipse(0f, s * 0.1f, s * 0.05f, s * 0.38f, 0f, 0f, 2f * PIF); k.fill()
}

// ---- the scenes' moments ---------------------------------------------------------------------

/** Butterfly garden: a butterfly flutters in, settles a moment with its wings open, and flies off. */
internal fun gardenWake(k: Sk, u: Float) {
    val land = 1.0f; val leave = 1.7f
    val (x, y) = when {
        u < land -> { val p = ease(u / land); (lerp(1180f, 700f, p) + sinf(u * 9f) * 18f) to (lerp(380f, 640f, p) + sinf(u * 13f) * 22f) }
        u < leave -> 700f to 640f
        else -> { val p = (u - leave) / (QuoteWake.SECONDS - leave); lerp(700f, -140f, ease(p)) to (lerp(640f, 260f, p) - sinf(p * PIF) * 120f) }
    }
    val open = if (u in land..leave) 0.85f + 0.15f * sinf((u - land) * 5f) else 0.5f + 0.5f * sinf(u * 26f)
    k.saved {
        k.translate(x, y); k.rotate(if (u in land..leave) -0.15f else if (u < land) -0.6f else 0.5f)
        wakeButterfly(k, 78f, open, rgb(236, 92, 150), rgb(250, 170, 200), rgb(40, 20, 30))
    }
}

/** One line: the pen draws a flourish under the picture, and the line unwinds again from its start. */
internal fun oneLineWake(k: Sk, u: Float) {
    val draw = wakeRamp(u, 0.1f, 1.4f)
    val erase = wakeRamp(u, 1.3f, 2.5f)
    if (draw <= erase) return
    k.saved {
        k.ss(rgb(34, 30, 26)); k.lw = 5f; k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND
        k.beginPath()
        val n = 120
        var first = true
        for (i in 0..n) {
            val s = i / n.toFloat()
            if (s < erase || s > draw) continue
            val a = s * 2f * PIF
            val x = 540f + 300f * sinf(a) * (0.6f + 0.4f * s)
            val y = 1830f + 70f * sinf(2f * a) - 30f * s
            if (first) { k.moveTo(x, y); first = false } else k.lineTo(x, y)
        }
        k.stroke()
        if (draw < 1f) {
            val a = draw * 2f * PIF
            k.fs(rgb(34, 30, 26)); k.dot(540f + 300f * sinf(a) * (0.6f + 0.4f * draw), 1830f + 70f * sinf(2f * a) - 30f * draw, 6f)
        }
    }
}

/** Cyanotype: a puff of seeds lifts off the dandelion and floats away. */
internal fun cyanotypeWake(k: Sk, u: Float) {
    wakeFlurry(k, u, 0.05f, 2.6f, 560f, 760f, 260f, 900f, 26, 16f, intArrayOf(0xFFF4F1E8.toInt()), seed = 5) { c, s, _ ->
        c.ss(rgba(244, 241, 232, 0.95f)); c.lw = 2f; c.line(0f, 0f, 0f, s * 2.2f)
        c.fs(rgba(244, 241, 232, 0.9f)); c.dot(0f, s * 2.2f, 2.5f)
        for (j in 0 until 7) { val a = -PIF / 2f + (j - 3) * 0.32f; c.line(0f, 0f, cosf(a) * s * 1.3f, sinf(a) * s * 1.3f) }
    }
}

/** Copper engraving: the moon's glitter runs along the water and engraved rings spread from the ship. */
internal fun engravingWake(k: Sk, u: Float) {
    // engraved ripples round the hull: a dark cut with a pale line beside it, so they read on the hatched sea
    wakeRings(k, u, 0.1f, 2.5f, 340f, 1232f, 300f, 0.14f, 0x21180f, 1f, 7f, n = 4, gap = 0.3f)
    wakeRings(k, u, 0.1f, 2.5f, 340f, 1238f, 300f, 0.14f, 0xfbf5e6, 1f, 4f, n = 4, gap = 0.3f)
    val pts = FloatArray(16) { i -> if (i % 2 == 0) 380f + (i / 2) * 70f + (i % 4) * 9f else 1262f + (i / 2) * 26f }
    wakeGlints(k, u, 0.2f, 0.18f, pts, 22f, 0xfff4d8)
}

/** Illuminated manuscript: gold leaf glints letter by letter round the frame. */
internal fun manuscriptWake(k: Sk, u: Float) {
    val n = 28
    val pts = FloatArray(n * 2)
    val per = 2f * ((SW - 120f) + (SH - 120f))
    for (i in 0 until n) {
        var d = i / n.toFloat() * per
        val (x, y) = when {
            d < SW - 120f -> (60f + d) to 87f
            d < SW - 120f + SH - 120f -> { d -= SW - 120f; (SW - 87f) to (60f + d) }
            d < 2f * (SW - 120f) + SH - 120f -> { d -= SW - 120f + SH - 120f; (SW - 60f - d) to (SH - 87f) }
            else -> { d -= 2f * (SW - 120f) + SH - 120f; 87f to (SH - 60f - d) }
        }
        pts[i * 2] = x; pts[i * 2 + 1] = min(y, 2000f)
    }
    wakeGlints(k, u, 0.05f, 0.07f, pts, 26f, 0xffe7a0)
}

/** Sunset silhouettes: a flock of birds crosses in front of the sun. */
internal fun sunsetWake(k: Sk, u: Float) {
    wakeBirds(k, u, 0.05f, 2.55f, -80f, 1560f, 1160f, 1480f, 9, 30f, rgb(10, 5, 7), seed = 4)
}

/** Ink wash: a breath of mist sweeps between the peaks, and the red seal is pressed again. */
internal fun inkWashWake(k: Sk, u: Float) {
    if (u < 2.4f) {
        val p = ease(u / 2.4f)
        val x = lerp(-500f, 1500f, p)
        k.saved {
            val a = 0.8f * sinf(u / 2.4f * PIF)
            softOval(k, x, 980f, 700f, 110f, 0xf4eee2, a)
            softOval(k, x - 300f, 1100f, 520f, 80f, 0xf4eee2, a * 0.85f)
        }
    }
    val press = wakeBell(u, 1.3f, 2.5f)
    if (press > 0f) k.saved {
        val s = 1f + 0.12f * press
        k.translate(937f, 1601f); k.scale(s); k.translate(-937f, -1601f)
        k.fs(rgba(196, 28, 22, 0.55f * press)); k.fillRect(898f, 1562f, 78f, 78f)
    }
}

/** Gathering fireflies: the fireflies sweep in from everywhere and draw a star, glow, and scatter. */
internal fun fireflyShapesWake(k: Sk, u: Float) {
    val n = 70
    val gather = wakeRamp(u, 0.05f, 1.1f)
    val scatter = wakeRamp(u, 1.8f, 2.6f)
    k.saved {
        k.op = Op.LIGHTER
        for (i in 0 until n) {
            val s = i / n.toFloat()
            // a five-pointed star's outline
            val a = s * 2f * PIF - PIF / 2f
            val spike = fmod(s * 10f, 2f).let { if (it < 1f) it else 2f - it }
            val r = lerp(210f, 90f, spike)
            val tx = 540f + cosf(a) * r; val ty = 470f + sinf(a) * r
            val sx = hashI(i * 3) * SW; val sy = 200f + hashI(i * 5) * 1500f
            val ex = tx + (tx - 540f) * 2.5f; val ey = ty + (ty - 470f) * 2.5f - 200f
            val x = lerp(lerp(sx, tx, gather), ex, scatter) + sinf(u * 3f + i) * 4f
            val y = lerp(lerp(sy, ty, gather), ey, scatter) + cosf(u * 2.7f + i) * 4f
            val al = (0.35f + 0.65f * gather) * (1f - scatter) * min(1f, u * 4f)
            glowAt(k, x, y, 22f, 0xd8ff8a, 0.5f * al)
            k.fs(rgba(250, 255, 210, al)); k.dot(x, y, 3.2f)
        }
    }
}

/** Wind lines: a strong gust; long ink strokes race across and curl at their ends. */
internal fun windWake(k: Sk, u: Float) {
    wakeGust(k, u, 0f, 2.6f, SW, 180f, 1750f, 30, 0x1c283e, 0.75f, 3.2f)
}

/** Stained glass: sunlight sweeps across the window, every pane glowing as it passes. */
internal fun glassWake(k: Sk, u: Float) {
    wakeSweep(k, u, 0f, 2.6f, 180f, 900f, 604f, 1640f, 0xfff0c8, 0.55f, 160f, 0.25f)
}

/** Woodblock print: a little boat poles under the bridge and down the river. */
internal fun woodblockWake(k: Sk, u: Float) {
    if (u <= 0f || u >= 2.6f) return
    val p = u / 2.6f
    val x = lerp(-180f, 1260f, p)
    val y = 1830f + sinf(x * 0.004f) * 20f
    k.saved {
        k.translate(x, y); k.rotate(sinf(u * 3f) * 0.03f)
        k.fs(hex(0x5a3a24)); k.beginPath(); k.moveTo(-120f, -10f); k.lineTo(120f, -10f); k.quadTo(110f, 22f, 70f, 26f); k.lineTo(-80f, 26f); k.quadTo(-115f, 20f, -120f, -10f); k.fill()
        k.ss(hex(0x1d1a17)); k.lw = 4f; k.stroke()
        k.fs(hex(0x2e4a6a)); k.fillRect(-20f, -78f, 26f, 68f)
        k.fs(hex(0xd8b878)); k.beginPath(); k.moveTo(-42f, -76f); k.lineTo(-7f, -112f); k.lineTo(28f, -76f); k.closePath(); k.fill(); k.stroke()
        k.line(30f, -60f, 90f, 60f)
        k.fs(rgba(239, 227, 200, .7f)); k.fillRect(-140f, 30f, 260f, 4f)
    }
}

/** Bookshop after dark: the shop light flickers and blooms behind the window. */
internal fun bookshopWake(k: Sk, u: Float) {
    val fl = if (u < 0.5f) (if (sinf(u * 70f) > 0.1f) 0.7f else 0.1f) else 1f
    val a = fl * wakeFlash(u, 0.0f, 2.6f, 0.25f)
    k.saved {
        k.beginPath(); k.rect(150f, 640f, 780f, 880f); k.clip()
        k.op = Op.LIGHTER
        k.fs(k.rad(540f, 1000f, 20f, 620f, 0f to rgba(255, 210, 140, 0.45f * a), 1f to rgba(255, 170, 90, 0.05f * a)))
        k.fillRect(150f, 640f, 780f, 880f)
    }
    wakeLight(k, 540f, 1640f, 420f, 0xffc070, 0.18f * a)
}

/** Writer's attic: the typewriter clacks and a fresh page rolls up out of it. */
internal fun atticWake(k: Sk, u: Float) {
    val rise = 120f * wakeRamp(u, 0.1f, 1.6f) * (1f - wakeRamp(u, 2.1f, 2.6f))
    if (rise <= 0.5f) return
    k.saved {
        k.fs(hex(0xf3ebd6)); k.fillRect(412f, 1520f - rise, 296f, rise + 4f)
        k.ss(rgba(60, 40, 20, .25f)); k.lw = 2f; k.strokeRect(412f, 1520f - rise, 296f, rise + 4f)
        val lines = (wakeRamp(u, 0.2f, 1.8f) * 4f)
        k.fs(rgba(40, 30, 24, .75f))
        for (i in 0 until 4) {
            val l = (lines - i).coerceIn(0f, 1f); if (l <= 0f) continue
            val y = 1520f - rise + 24f + i * 26f
            if (y > 1515f) continue
            var x = 440f
            while (x < 440f + 230f * l) { val w = 8f + hashI((x * 7f).toInt() + i) * 26f; k.fillRect(x, y, w, 5f); x += w + 9f }
        }
    }
}

/** Wuthering moors: a cloud's shadow races over the hills and a gust bends the heather. */
internal fun moorsWake(k: Sk, u: Float) {
    if (u < 2.6f) k.saved {
        val p = ease(u / 2.6f)
        val x = lerp(-600f, 1700f, p)
        softOval(k, x, 1250f, 720f, 300f, 0x1e1628, 0.45f * sinf(u / 2.6f * PIF))
    }
    wakeGust(k, u, 0.2f, 2.5f, SW, 1500f, 2000f, 14, 0xe6dcf0, 0.35f, 2.5f)
}

/** Down the rabbit hole: a teacup and a pocket watch tumble past as we fall. */
internal fun rabbitHoleWake(k: Sk, u: Float) {
    if (u <= 0f || u >= 2.6f) return
    val p = u / 2.6f
    k.saved {
        k.translate(300f, lerp(2100f, -250f, p)); k.rotate(u * 1.6f)
        k.fs(hex(0xf4efe4)); k.beginPath(); k.moveTo(-60f, -40f); k.lineTo(60f, -40f); k.quadTo(55f, 40f, 0f, 45f); k.quadTo(-55f, 40f, -60f, -40f); k.fill()
        k.ss(hex(0x3a5aa0)); k.lw = 6f; k.line(-60f, -40f, 60f, -40f)
        k.ss(hex(0xf4efe4)); k.lw = 10f; k.beginPath(); k.arc(66f, -5f, 22f, -1.4f, 1.4f); k.stroke()
        k.fs(hex(0xe8e2d4)); k.beginPath(); k.ellipse(0f, 52f, 90f, 14f, 0f, 0f, 2f * PIF); k.fill()
    }
    k.saved {
        k.translate(800f, lerp(2350f, -150f, p)); k.rotate(-u * 2.2f)
        k.fs(hex(0xd8b04a)); k.dot(0f, 0f, 58f)
        k.fs(hex(0xf6efdc)); k.dot(0f, 0f, 46f)
        k.ss(hex(0x3a2414)); k.lw = 4f; k.line(0f, 0f, 0f, -34f); k.line(0f, 0f, 24f, 8f)
        k.fs(hex(0xd8b04a)); k.dot(0f, -66f, 10f)
        k.ss(hex(0xc8a040)); k.lw = 3f; k.beginPath(); k.moveTo(0f, -76f); k.quadTo(30f, -140f, -20f, -190f); k.stroke()
    }
}

/** Baker Street study: a log shifts, the fire flares and sends up a burst of embers. */
internal fun studyWake(k: Sk, u: Float) {
    val f = wakeFlash(u, 0.05f, 2.4f, 0.2f)
    wakeLight(k, 290f, 1900f, 520f, 0xff9a40, 0.45f * f)
    wakeLight(k, 290f, 1930f, 180f, 0xffe0a0, 0.5f * f)
    k.saved {
        k.op = Op.LIGHTER
        for (i in 0 until 26) {
            val q = (u - 0.1f - hashI(i * 3) * 0.6f) / 1.6f
            if (q <= 0f || q >= 1f) continue
            val x = 290f + (hashI(i * 7) - 0.5f) * 200f + sinf(q * 6f + i) * 30f
            val y = 1930f - q * (380f + hashI(i * 11) * 300f)
            k.fs(rgba(255, 200, 110, 0.9f * (1f - q))); k.dot(x, y, 3f + hashI(i) * 3f)
        }
    }
}

/** The secret garden: a robin flies out through the opening door. */
internal fun secretGardenWake(k: Sk, u: Float) {
    if (u <= 0.5f || u >= 2.6f) return
    val p = (u - 0.5f) / 2.1f
    val x = lerp(560f, 1180f, ease(p))
    val y = lerp(1600f, 780f, p) - sinf(p * PIF) * 120f
    val f = sinf(u * 30f)
    k.saved {
        k.translate(x, y); k.scale(2.2f)
        k.fs(hex(0x6a4a2e)); k.beginPath(); k.ellipse(0f, 0f, 22f, 15f, -0.3f, 0f, 2f * PIF); k.fill()
        k.fs(hex(0xd8582a)); k.beginPath(); k.ellipse(10f, 6f, 11f, 9f, -0.3f, 0f, 2f * PIF); k.fill()
        k.fs(hex(0x6a4a2e)); k.dot(18f, -10f, 10f); k.fs(hex(0x111111)); k.dot(21f, -12f, 2f)
        k.fs(hex(0x4a3420)); k.beginPath(); k.moveTo(-4f, -4f); k.lineTo(-30f, -6f - 22f * f); k.lineTo(-14f, 6f); k.closePath(); k.fill()
        k.beginPath(); k.moveTo(-18f, 2f); k.lineTo(-38f, 8f); k.lineTo(-20f, 10f); k.closePath(); k.fill()
    }
}

// ---- mockup-scale scenes (300 x 650, drawn at MOCK) ----

/** Night drive: an oncoming car's headlights grow on the road and sweep across the windscreen as it passes. */
internal fun nightDriveWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        val p = wakeRamp(u, 0.0f, 1.9f)
        if (u < 1.9f) {
            val x = lerp(146f, 70f, p * p); val y = lerp(328f, 390f, p * p); val s = lerp(0.6f, 9f, p * p * p)
            for (dx in floatArrayOf(-1f, 1f)) wakeLight(k, x + dx * s * 1.6f, y, 6f + s * 5f, 0xfff4dc, 0.9f)
            for (dx in floatArrayOf(-1f, 1f)) { k.fs(rgba(255, 255, 250, 0.95f)); k.dot(x + dx * s * 1.6f, y, 0.6f + s * 0.5f) }
        }
        val sweep = wakeFlash(u, 1.5f, 2.6f, 0.25f)
        if (sweep > 0f) wakeSweep(k, u, 1.5f, 2.6f, 0f, 300f, 0f, 480f, 0xfff0d8, 0.35f, 70f, -0.2f)
    }
}

/** Terminal glow: the globe pings, a ring of phosphor spreading out from it. */
internal fun terminalWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        wakeRings(k, u, 0.05f, 2.2f, 150f, 272f, 150f, 1f, 0x6dff9a, 0.75f, 1.2f, n = 3, gap = 0.35f)
        wakeLight(k, 150f, 272f, 90f, 0x6dff9a, 0.3f * wakeFlash(u, 0f, 1.2f))
    }
}

/** Lotus pond at dawn: a dewdrop rolls off the lotus and rings the pond; the koi answer with rings of their own. */
internal fun lotusWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        val fall = wakeRamp(u, 0.15f, 0.75f)
        if (u in 0.15f..0.75f) {
            val dy = lerp(380f, 452f, fall * fall)
            glowAt(k, 168f, dy, 6f, 0xf0faff, 0.5f)
            k.fs(rgba(245, 252, 255, 1f)); k.beginPath(); k.ellipse(168f, dy, 2.2f, 3.4f, 0f, 0f, 2f * PIF); k.fill()
        }
        wakeLight(k, 168f, 452f, 30f, 0xf8f0ff, 0.5f * wakeFlash(u, 0.72f, 1.5f))
        wakeRings(k, u, 0.75f, 2.6f, 168f, 452f, 60f, 0.28f, 0xffffff, 0.9f, 1.1f, n = 3, gap = 0.3f)
        wakeRings(k, u, 1.1f, 2.6f, 110f, 515f, 40f, 0.3f, 0xffffff, 0.65f, 0.9f, n = 2, gap = 0.3f)
    }
}

/** Om in breath: a ring of light breathes out from the Om. */
internal fun omWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        k.op = Op.LIGHTER
        wakeLight(k, 150f, 268f, 70f, 0xffd890, 0.45f * wakeFlash(u, 0.05f, 1.2f))
        wakeRings(k, u, 0.1f, 2.5f, 150f, 268f, 150f, 1f, 0xffe0a0, 0.95f, 2.4f, n = 3, gap = 0.4f)
    }
}

/** Sri Yantra: a wave of gold light runs from the centre out through the figure. */
internal fun yantraWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        k.op = Op.LIGHTER
        wakeLight(k, 150f, 275f, 30f, 0xfff0c0, 0.9f * wakeFlash(u, 0f, 0.9f))
        wakeRings(k, u, 0.1f, 2.4f, 150f, 275f, 135f, 1f, 0xffd27a, 0.85f, 2.2f, n = 3, gap = 0.28f)
    }
}

/** The Green Bartender: (the sign stutters, in the scene) and light glints off the glasses. */
internal fun barWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        wakeGlints(k, u, 0.9f, 0.3f, floatArrayOf(60f, 508f, 226f, 492f, 160f, 540f, 92f, 512f), 7f, 0xfff8e0)
    }
}

/** Night train: a station's lamps flash past the window. */
internal fun nightTrainWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        k.beginPath(); k.rect(34f, 150f, 232f, 288f); k.clip()
        for (i in 0 until 4) {
            val a = 0.15f + i * 0.42f
            val q = (u - a) / 0.55f
            if (q <= 0f || q >= 1f) continue
            val x = lerp(300f, 0f, q)
            wakeLight(k, x, 300f, 120f, 0xffe2a8, 0.55f * sinf(q * PIF))
            k.saved { k.op = Op.LIGHTER; k.fs(rgba(255, 236, 190, 0.6f * sinf(q * PIF))); k.fillRect(x - 3f, 150f, 6f, 288f) }
        }
    }
}

/** Lighthouse keeper: the great lens turns its light straight at you. */
internal fun lighthouseWake(k: Sk, u: Float) {
    val f = wakeFlash(u, 0.1f, 2.4f, 0.3f)
    k.saved {
        k.scale(MOCK)
        wakeLight(k, 150f, 310f, 360f, 0xffe6b0, 0.55f * f)
        wakeLight(k, 150f, 310f, 90f, 0xffffff, 0.9f * f)
    }
}

/** Morning pour-over: a fresh puff of steam off the mug, and the sunbeam warms. */
internal fun morningWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        val a = wakeBell(u, 0f, 2.6f)
        k.saved {
            k.op = Op.LIGHTER; k.fs(rgba(255, 210, 140, 0.22f * a))
            k.beginPath(); k.moveTo(70f, 404f); k.lineTo(236f, 404f); k.lineTo(282f, 560f); k.lineTo(40f, 560f); k.closePath(); k.fill()
        }
        k.cap = Paint.Cap.ROUND
        for (i in 0 until 3) {
            val q = (u - 0.2f - i * 0.25f) / 2f
            if (q <= 0f || q >= 1f) continue
            k.ss(rgba(255, 252, 245, 0.4f * sinf(q * PIF))); k.lw = 6f - i
            k.beginPath()
            for (j in 0..20) {
                val y = 440f - q * 120f - j * 5f
                val x = 168f - 8f + i * 8f + sinf(j * 0.35f + u * 3f + i) * j * 0.7f
                if (j == 0) k.moveTo(x, y) else k.lineTo(x, y)
            }
            k.stroke()
        }
    }
}

/** Iron hour: a flash of light as the phrase lands (the phrase itself arrives in the scene). */
internal fun ironHourWake(k: Sk, u: Float) {
    k.saved {
        k.scale(MOCK)
        wakeLight(k, 150f, 262f, 170f, 0xfff0e0, 0.4f * wakeFlash(u, 1.75f, 2.5f, 0.1f))
    }
}
