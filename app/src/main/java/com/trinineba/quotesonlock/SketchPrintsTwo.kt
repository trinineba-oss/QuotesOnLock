package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* Three printed and leaded themes: a woodcut, a copper engraving and a stained glass window. See [SketchArt]. */

// ================= Woodcut =================
/** A lighthouse on its rock, cut in black and white: rings gouged round the lamp, rolling waves, and one colour, its light. */
internal class WoodcutScene : SketchScene() {
    private val paperCol = hex(0xecdfc4)
    private val inkCol = hex(0x14100d)
    private val amber = hex(0xf0a63a)
    private val lx = 690f
    private val ly = 812f
    private val sea = 1450f
    private val grain by lazy {
        Sk.pattern(Sk.tile(512) { c ->
            val r = Rnd(8)
            for (i in 0 until 90) { val x = r.f() * 512f; c.ss(rgba(110, 86, 60, 0.05f + r.f() * 0.09f)); c.lw = 1f + r.f() * 2f; c.beginPath(); for (q in 0..16) c.lineTo(x + sinf(q * PIF / 8f + i) * 5f, q * 32f); c.stroke() }
        })
    }
    override val still = 9f

    /** A gouge: a narrow lens along a curve from ([x0], [y0]) past ([cx], [cy]) to ([x1], [y1]), [w] wide at its middle. */
    private fun cut(k: Sk, x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float, w: Float) {
        val dx = x1 - x0
        val dy = y1 - y0
        val l = max(1f, hypot(dx, dy))
        val nx = -dy / l * w
        val ny = dx / l * w
        k.beginPath(); k.moveTo(x0, y0); k.quadTo(cx + nx, cy + ny, x1, y1); k.quadTo(cx - nx, cy - ny, x0, y0); k.fill()
    }

    private fun cut(k: Sk, x0: Float, y0: Float, x1: Float, y1: Float, w: Float) = cut(k, x0, y0, (x0 + x1) / 2f, (y0 + y1) / 2f, x1, y1, w)

    /** The sky: gouges in rings about the lamp, thinning out into the dark behind the clock, with clouds cut clean across. */
    private fun sky() = cached("sky", SW, 1520f) { k ->
        k.fs(inkCol); k.fillRect(0f, 0f, SW, 1520f)
        val r = Rnd(17)
        k.fs(paperCol)
        var d = 150f
        while (d < 1300f) {
            var a = -PIF * 1.12f + r.f() * 0.1f
            while (a < 0.12f * PIF) {
                val step = (46f + r.f() * 74f) / d
                val x0 = lx + cosf(a) * d; val y0 = ly + sinf(a) * d
                val b = a + step
                val x1 = lx + cosf(b) * d; val y1 = ly + sinf(b) * d
                val m = (a + b) / 2f
                val rm = d / cosf(step / 2f)
                // broad near the light and toward the horizon, hairlines high up
                val high = ((y0 - 330f) / 330f).coerceIn(0f, 1f)
                val w = (1.1f + 6.4f * (1f - min(1f, d / 760f)) + 2.6f * (y0 / sea).coerceIn(0f, 1f)) * (0.22f + 0.78f * high)
                if (y0 < 1500f) cut(k, x0, y0, lx + cosf(m) * rm, ly + sinf(m) * rm, x1, y1, w)
                a = b + (10f + r.f() * 12f) / d
            }
            d += 25f + d * 0.008f
        }
        // stars, four-pointed
        for (s in STARS) { k.fs(inkCol); k.dot(s[0], s[1], s[2] * 1.5f); k.fs(paperCol); cut(k, s[0] - s[2] * 1.5f, s[1], s[0] + s[2] * 1.5f, s[1], s[2] * 0.36f); cut(k, s[0], s[1] - s[2] * 1.7f, s[0], s[1] + s[2] * 1.7f, s[2] * 0.36f) }
        // clouds along the horizon: black shapes with a white edge and long cuts under it
        for (c in CLOUDS) {
            val (cx, cy, s) = Triple(c[0], c[1], c[2])
            val p = SPath().apply { moveTo(cx - 190f * s, cy + 40f * s); bezTo(cx - 210f * s, cy - 10f * s, cx - 130f * s, cy - 30f * s, cx - 110f * s, cy - 14f * s); bezTo(cx - 100f * s, cy - 84f * s, cx + 10f * s, cy - 88f * s, cx + 24f * s, cy - 30f * s); bezTo(cx + 60f * s, cy - 70f * s, cx + 134f * s, cy - 40f * s, cx + 122f * s, cy - 2f * s); bezTo(cx + 176f * s, cy - 14f * s, cx + 214f * s, cy + 10f * s, cx + 200f * s, cy + 40f * s); close() }
            k.fs(inkCol); k.fill(p); k.ss(inkCol); k.lw = 16f * s; k.stroke(p); k.ss(paperCol); k.lw = 6f * s; k.join = Paint.Join.ROUND; k.stroke(p)
            k.saved { k.clip(p); k.fs(paperCol); for (q in 0 until 7) { val y = cy + 32f * s - q * 13f * s; cut(k, cx - (180f - q * 16f) * s, y, cx + (190f - q * 22f) * s, y - 3f, (4.6f - q * 0.45f) * s) } }
        }
    }

    /** The rock, the cottage and the tower. */
    private fun island() = cached("island", SW, 1000f) { k ->
        k.translate(0f, -640f)
        val r = Rnd(29)
        val rock = SPath().apply {
            moveTo(330f, 1560f); lineTo(372f, 1478f); lineTo(420f, 1462f); lineTo(446f, 1410f); lineTo(520f, 1398f); lineTo(560f, 1372f); lineTo(820f, 1366f); lineTo(858f, 1392f)
            lineTo(910f, 1398f); lineTo(944f, 1450f); lineTo(1000f, 1466f); lineTo(1030f, 1520f); lineTo(1100f, 1540f); lineTo(1100f, 1640f); lineTo(330f, 1640f); close()
        }
        k.join = Paint.Join.ROUND; k.fs(inkCol); k.ss(paperCol); k.lw = 9f; k.stroke(rock); k.fill(rock)
        k.saved {
            k.clip(rock); k.fs(paperCol)
            // facets: each a fan of cuts running down one face
            for (f in FACETS) for (q in 0 until 7) { val u = q / 6f; val x = lerp(f[0], f[2], u); val y = lerp(f[1], f[3], u); val l = f[4] * (0.65f + 0.5f * r.f()); cut(k, x, y, x + f[5] * l, y + l, 3.4f + r.f() * 2.4f) }
        }
        // the cottage
        k.fs(paperCol); k.fillRect(462f, 1316f, 136f, 84f)
        k.fs(inkCol); for (q in 0 until 9) cut(k, 466f, 1326f + q * 9f, 466f + 34f + (q % 3) * 12f, 1326f + q * 9f, 1.7f)
        val roof = SPath().apply { moveTo(446f, 1320f); lineTo(480f, 1262f); lineTo(584f, 1262f); lineTo(614f, 1320f); close() }
        k.fs(inkCol); k.fill(roof); k.ss(paperCol); k.lw = 5f; k.stroke(roof)
        k.saved { k.clip(roof); k.fs(paperCol); for (q in 0 until 4) for (i in 0 until 9) { val x = 452f + i * 20f + (q % 2) * 10f; val y = 1274f + q * 13f; cut(k, x, y, x + 7f, y + 9f, x + 14f, y, 1.8f) } }
        k.fs(inkCol); k.fillRect(556f, 1230f, 22f, 42f); k.ss(paperCol); k.lw = 4f; k.strokeRect(556f, 1230f, 22f, 42f)
        k.fs(amber); k.fillRect(512f, 1342f, 30f, 34f); k.fs(inkCol); k.fillRect(525f, 1342f, 4f, 34f); k.fillRect(512f, 1357f, 30f, 4f); k.ss(inkCol); k.lw = 5f; k.strokeRect(512f, 1342f, 30f, 34f)
        k.fs(inkCol); k.fillRect(560f, 1346f, 24f, 54f)
        // the tower: white, two black bands, shade cut round its left side
        val tower = SPath().apply { moveTo(622f, 1376f); quadTo(642f, 1100f, 650f, 890f); lineTo(730f, 890f); quadTo(738f, 1100f, 758f, 1376f); close() }
        k.ss(inkCol); k.lw = 16f; k.stroke(tower); k.fs(paperCol); k.fill(tower)
        k.saved {
            k.clip(tower); k.fs(inkCol)
            for ((y, h) in listOf(1000f to 92f, 1196f to 100f)) { k.beginPath(); k.moveTo(600f, y); k.quadTo(690f, y + 20f, 780f, y); k.lineTo(780f, y + h); k.quadTo(690f, y + h + 22f, 600f, y + h); k.closePath(); k.fill() }
            var y = 900f
            var i = 0
            while (y < 1376f) { val dark = y in 1006f..1092f || y in 1202f..1296f; k.fs(if (dark) paperCol else inkCol); val l = if (dark) 26f + (i % 3) * 9f else 44f + (i % 4) * 9f; if (dark) cut(k, 762f - l, y + 6f, 762f, y + 3f, 2f) else cut(k, 616f, y, 616f + l, y + 7f, 2.6f); y += 9.5f; i++ }
            k.fs(inkCol)
        }
        for ((x, y) in listOf(700f to 1130f, 694f to 940f)) { k.fs(inkCol); k.beginPath(); k.path.roundRect(x - 13f, y - 21f, 26f, 42f, 12f); k.fill(); k.fs(amber); k.beginPath(); k.path.roundRect(x - 7f, y - 15f, 14f, 30f, 7f); k.fill() }
        k.fs(inkCol); k.beginPath(); k.path.roundRect(676f, 1318f, 34f, 60f, 15f); k.fill(); k.fs(paperCol); cut(k, 684f, 1330f, 684f, 1372f, 2f)
        // gallery, lantern and dome
        k.fs(paperCol); k.beginPath(); k.moveTo(634f, 868f); k.lineTo(746f, 868f); k.lineTo(730f, 896f); k.lineTo(650f, 896f); k.fill(); k.fs(inkCol); for (q in 0 until 7) cut(k, 646f + q * 14.6f, 872f, 654f + q * 12f, 893f, 2.4f); k.fillRect(650f, 893f, 80f, 4f); k.ss(paperCol); k.lw = 4f; k.line(630f, 868f, 750f, 868f)
        k.ss(paperCol); k.lw = 3.4f; for (q in 0..8) k.line(634f + q * 14f, 868f, 634f + q * 14f, 842f); k.line(630f, 842f, 750f, 842f)
        k.fs(inkCol); k.fillRect(656f, 768f, 68f, 78f); k.fs(hex(0xffd070)); k.fillRect(662f, 774f, 56f, 66f); k.fs(hex(0xfff2c8)); k.beginPath(); k.ellipse(690f, 808f, 15f, 24f, 0f, 0f, 7f); k.fill()
        k.fs(inkCol); for (x in floatArrayOf(674f, 702f)) k.fillRect(x, 772f, 4.5f, 70f)
        val dome = SPath().apply { moveTo(646f, 770f); quadTo(652f, 716f, 690f, 704f); quadTo(728f, 716f, 734f, 770f); close() }
        k.ss(paperCol); k.lw = 5f; k.stroke(dome); k.fs(inkCol); k.fill(dome); k.fs(paperCol); for (q in 0 until 5) cut(k, 690f + (q - 1) * 6f, 716f, 690f + (q - 1) * 16f + 4f, 740f, 688f + (q - 1) * 14f + 6f, 764f, 2f)
        k.dot(690f, 700f, 8f); k.ss(paperCol); k.lw = 4f; k.line(690f, 700f, 690f, 676f)
    }

    override fun draw(k: Sk, t: Float) {
        k.fs(inkCol); k.fillRect(0f, 0f, SW, SH)
        k.draw(sky(), 0f, 0f)
        // the light: two fans of long cuts turning about the lamp, in the one colour. A new quote swings them once round
        val a = t * 0.3f + 0.5f + 2f * PIF * wakeRamp(waking, 0.05f, 2.5f)
        k.fs(hexa(0xf0a63a, 1f))
        for (side in 0..1) {
            val b = a + side * PIF
            val dx = cosf(b)
            val near = 0.5f + 0.5f * sinf(b)
            for (q in -5..5) {
                val dir = if (dx >= 0f) 1f else -1f
                val len = (420f + 700f * abs(dx)) * (1f - abs(q) * 0.035f)
                val ang = (if (dir > 0) 0f else PIF) + sinf(b) * 0.16f * dir + q * (0.021f + 0.03f * (1f - abs(dx)) + 0.01f * near)
                val x0 = lx + cosf(ang) * 62f; val y0 = ly + sinf(ang) * 62f
                val x1 = lx + cosf(ang) * len; val y1 = ly + sinf(ang) * len
                val w = 11f - abs(q) * 0.9f
                val nx = -sinf(ang) * w; val ny = cosf(ang) * w
                k.beginPath(); k.moveTo(x0, y0); k.quadTo(lerp(x0, x1, 0.62f) + nx, lerp(y0, y1, 0.62f) + ny, x1, y1); k.quadTo(lerp(x0, x1, 0.62f) - nx, lerp(y0, y1, 0.62f) - ny, x0, y0); k.fill()
            }
        }
        // smoke from the cottage
        k.fs(paperCol)
        for (i in 0 until 6) { val p = fmod(t * 0.05f + i / 6f, 1f); val x = 567f - p * 90f + sinf(p * 9f) * 14f; val y = 1222f - p * 190f; val s = 7f + 20f * p; k.alpha = min(1f, (1f - p) * 2f); cut(k, x - s, y, x, y - s * 1.1f, x + s, y, 3f); cut(k, x - s * 0.6f, y + 7f, x, y - s * 0.3f, x + s * 0.6f, y + 7f, 2f) }
        k.alpha = 1f
        k.draw(island(), 0f, 640f, SW, 1000f)
        // the sea: ranks of waves, nearer ones larger, each hollow carved with cuts that follow it
        var y = sea
        var row = 0
        while (y < SH + 60f) {
            val u = (y - sea) / (SH - sea)
            val per = 120f + 260f * u
            val amp = 15f + 62f * u
            val off = fmod(t * (9f + 26f * u) + row * per * 0.43f, per)
            val bob = sinf(t * 0.8f + row * 1.3f) * (2f + 6f * u)
            // the black of this rank covers the one behind; from the second rank on it breaks over the rock
            k.fs(inkCol); k.beginPath(); k.moveTo(-per, SH + 90f)
            var x = -per + off - per
            k.lineTo(x, y + bob)
            while (x < SW + per) { k.quadTo(x + per * 0.42f, y + bob + amp * 1.7f, x + per * 0.86f, y + bob + amp * 0.1f); k.lineTo(x + per, y + bob); x += per }
            k.lineTo(SW + per * 2f, SH + 90f); k.closePath()
            if (row == 0) k.saved { k.beginPath(); k.rect(0f, sea, 372f, 60f); k.rect(1040f, sea, 60f, 60f); k.clip(); k.fillRect(0f, sea, SW, 60f) } else k.fill()
            k.fs(paperCol)
            x = -per * 2f + off
            while (x < SW + per) {
                if (row == 0 && x + per > 350f && x < 1050f) { x += per; continue }
                val yy = y + bob
                // the crest, curling to one side
                cut(k, x - per * 0.16f, yy + amp * 0.34f, x + per * 0.44f, yy + amp * 1.55f, x + per * 0.98f, yy - 1f, 4.4f + 7f * u)
                for (q in 1..3) { val s = 1f - q * 0.19f; cut(k, x + per * (0.02f + q * 0.07f), yy + amp * (0.5f + q * 0.42f), x + per * 0.45f, yy + amp * (1.35f * s + q * 0.55f), x + per * (0.92f - q * 0.05f), yy + amp * (0.22f + q * 0.36f), (3.6f + 5f * u) * s) }
                x += per
            }
            y += 30f + 62f * u + row * 0.6f
            row++
        }
        // spray where the rock meets the water
        for (i in 0 until 26) { val p = fmod(t * 0.45f + i * 0.618f, 1f); val x = 350f + (i * 0.7548f % 1f) * 700f; val h = 60f * sinf(p * PIF) * (0.4f + (i % 4) * 0.25f); k.fs(paperCol); k.alpha = 1f - p * 0.5f; k.dot(x + (p - 0.5f) * 40f, 1540f - h, 3f + (i % 3) * 1.6f) }
        k.alpha = 1f
        // the light broken on the water
        k.fs(amber)
        val face = max(0f, sinf(a) * 0.5f + 0.5f)
        for (i in 0 until 16) { val yy = 1590f + i * 32f; val x = lx - 40f + sinf(t * 1.6f + i * 2f) * (18f + i * 3f); val w = (34f + i * 7f) * (0.5f + 0.5f * face); cut(k, x - w, yy, x, yy + 12f, x + w, yy, 4f + i * 0.2f) }
        // the print: wood grain in the black, a paper margin with a slightly uneven edge
        k.saved { k.op = Op.SCREEN; k.alpha = 0.7f; k.fs(grain); k.fillRect(0f, 0f, SW, SH) }
        k.fs(paperCol); k.fillRect(0f, 0f, SW, 38f); k.fillRect(0f, SH - 38f, SW, 38f); k.fillRect(0f, 0f, 38f, SH); k.fillRect(SW - 38f, 0f, 38f, SH)
        for (i in 0 until 60) { val v = hashI(i * 7) * 7f; k.fillRect(36f, i * 40f, v, 24f + v * 2f); k.fillRect(SW - 36f - v, i * 40f + 17f, v, 26f); if (i < 27) { k.fillRect(i * 41f, 36f, 28f, v * 0.8f); k.fillRect(i * 41f + 13f, SH - 37f - v * 0.8f, 26f, v) } }
    }

    private companion object {
        val STARS = arrayOf(floatArrayOf(150f, 620f, 17f), floatArrayOf(330f, 720f, 11f), floatArrayOf(930f, 590f, 15f), floatArrayOf(480f, 600f, 10f), floatArrayOf(196f, 900f, 9f), floatArrayOf(120f, 180f, 10f), floatArrayOf(960f, 150f, 12f), floatArrayOf(1000f, 760f, 9f))
        val CLOUDS = arrayOf(floatArrayOf(236f, 1130f, 0.92f), floatArrayOf(150f, 1330f, 0.7f), floatArrayOf(960f, 1180f, 0.72f))
        /** Rock faces: the top edge they run from (x0, y0, x1, y1), how long the cuts are and which way they lean. */
        val FACETS = arrayOf(floatArrayOf(370f, 1488f, 422f, 1470f, 74f, -0.4f), floatArrayOf(440f, 1424f, 516f, 1408f, 96f, -0.22f), floatArrayOf(530f, 1420f, 610f, 1390f, 104f, 0.3f), floatArrayOf(626f, 1398f, 706f, 1392f, 116f, -0.3f), floatArrayOf(722f, 1394f, 812f, 1384f, 110f, 0.14f), floatArrayOf(832f, 1404f, 900f, 1412f, 100f, 0.42f), floatArrayOf(930f, 1466f, 990f, 1480f, 84f, 0.2f), floatArrayOf(1010f, 1524f, 1070f, 1544f, 60f, 0.4f))
    }
}

// ================= Copper engraving =================
/** A moonlit sea in swelling engraved lines: a ship under sail, a far lighthouse, clouds drifting, glitter on the water. */
internal class EngravingScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = engravingWake(k, u)

    private val top = FloatArray(220)
    private val bot = FloatArray(220)
    override val still = 9f

    // the moon hangs under the clock, and the horizon above where the quote card goes, with open sea below
    private val H = 1210f
    private val mx = 716f
    private val my = 742f
    private val mr = 116f
    private val ink = hex(0x21180f)
    private val page = hex(0xf2e9d5)

    private fun tone(x: Float, y: Float, t: Float, sx: Float): Float {
        val moon = hypot(x - mx, y - my)
        if (moon < mr) {
            // the moon's seas, a few soft patches of finer line, and shade toward its left edge
            var v = 0.05f
            for (c in SEAS) v += 0.17f * max(0f, 1f - hypot((x - mx - c[0]) / c[2], (y - my - c[1]) / c[3]))
            return min(0.26f, v + 0.12f * max(0f, (mx - 54f - x) / 62f))
        }
        val halo = max(0f, 1f - (moon - mr) / 460f)
        var v = 0.66f - 0.46f * halo * halo - 0.12f * (y / 1300f)
        if (y < H - 50f) for (c in 0 until 3) {
            val cl = sinf(x * SP[c] + t * 0.04f + PH[c]) * 42f + sinf(x * SP[c] * 2.7f - t * 0.03f + PH[c]) * 17f
            val d = y - (CY[c] + cl)
            // clouds: light along the top, dark beneath
            if (d > -46f && d < 0f) v -= 0.36f * (1f - abs(d + 16f) / 32f).coerceAtLeast(0f) else if (d in 0f..58f) v += 0.13f * (1f - d / 58f)
        }
        if (y > H) {
            v = 0.52f + 0.34f * ((y - H) / 1200f)
            val half = 34f + (y - H) * 0.2f
            if (abs(x - mx) < half) v -= 0.52f * (1f - abs(x - mx) / half) * (0.5f + 0.5f * sinf(y * 0.21f + x * 0.05f + t * 2f)) * (1f - (y - H) / 1250f).coerceIn(0f, 1f)
            // the ship's shadow on the water
            val sh = 1f - (y - H) / 170f
            if (sh > 0f && abs(x - sx) < 120f) v += 0.3f * sh * (1f - abs(x - sx) / 120f)
        }
        // the sky opens out toward the top, where the clock is
        if (y < 640f) v *= 0.3f + 0.7f * ((y - 330f) / 310f).coerceIn(0f, 1f)
        return v.coerceIn(0f, 1f)
    }

    /** One square sail bellied by the wind, its shade ruled in. */
    private fun sail(k: Sk, x: Float, y: Float, w0: Float, w1: Float, h: Float) {
        val p = SPath().apply { moveTo(x - w0, y); quadTo(x, y - 4f, x + w0, y); quadTo(x + w1 + 12f, y + h * 0.5f, x + w1, y + h); quadTo(x + 6f, y + h - 13f, x - w1, y + h); quadTo(x - w1 + 8f, y + h * 0.5f, x - w0, y); close() }
        k.fs(page); k.fill(p)
        k.saved { k.clip(p); k.ss(ink); k.lw = 1.3f; var i = 0; while (i * 4.2f < h) { val yy = y + i * 4.2f; k.line(x - w1 - 6f, yy, x - w1 + (0.62f + 0.1f * sinf(i * 1.3f)) * w1, yy + 2f); i++ } }
        k.ss(ink); k.lw = 2.6f; k.stroke(p); k.lw = 3.6f; k.line(x - w0 - 5f, y, x + w0 + 5f, y)
    }

    /** A three-masted ship heading right, 330 tall, its waterline at y = 360. */
    private fun ship() = cached("ship", 460f, 400f) { k ->
        k.translate(220f, 360f); k.cap = Paint.Cap.ROUND; k.join = Paint.Join.ROUND
        k.ss(ink)
        val masts = arrayOf(floatArrayOf(-86f, 272f), floatArrayOf(-6f, 326f), floatArrayOf(72f, 288f))
        // standing rigging behind the sails
        k.lw = 1.3f
        for (m in masts) for (q in 1..3) { k.line(m[0], -m[1], m[0] - 14f * q, -46f); k.line(m[0], -m[1], m[0] + 14f * q, -46f) }
        k.line(72f, -288f, 196f, -92f); k.line(72f, -210f, 170f, -84f); k.line(-6f, -326f, 72f, -200f); k.line(-86f, -272f, -6f, -210f); k.line(-86f, -272f, -140f, -64f)
        for (m in masts) { k.lw = 5f; k.line(m[0], -40f, m[0], -m[1]); k.lw = 2f; k.line(m[0], -m[1], m[0], -m[1] - 14f); k.fs(ink); k.beginPath(); k.moveTo(m[0], -m[1] - 14f); k.quadTo(m[0] + 14f, -m[1] - 20f, m[0] + 30f, -m[1] - 12f); k.quadTo(m[0] + 14f, -m[1] - 10f, m[0], -m[1] - 6f); k.fill() }
        // jibs
        for ((x, y) in listOf(190f to -90f, 160f to -84f)) { k.fs(page); k.beginPath(); k.moveTo(84f, -236f + (190f - x)); k.quadTo((84f + x) / 2f + 16f, -130f, x, y); k.lineTo(96f, -74f); k.closePath(); k.fill(); k.ss(ink); k.lw = 2.2f; k.stroke() }
        sail(k, -86f, -254f, 18f, 24f, 44f); sail(k, -86f, -204f, 26f, 33f, 56f); sail(k, -86f, -142f, 34f, 37f, 62f)
        sail(k, 72f, -270f, 19f, 26f, 46f); sail(k, 72f, -218f, 28f, 36f, 62f); sail(k, 72f, -150f, 38f, 41f, 72f)
        sail(k, -6f, -308f, 20f, 28f, 50f); sail(k, -6f, -252f, 30f, 40f, 72f); sail(k, -6f, -174f, 42f, 46f, 96f)
        // the hull: raised at the stern, a pale strake with gunports, a carved bow
        val hull = SPath().apply { moveTo(-148f, -74f); lineTo(-140f, -20f); quadTo(-130f, 6f, -104f, 14f); lineTo(94f, 14f); quadTo(126f, 0f, 142f, -52f); lineTo(118f, -48f); quadTo(60f, -40f, 0f, -42f); lineTo(-92f, -44f); lineTo(-98f, -66f); close() }
        k.fs(ink); k.fill(hull); k.ss(ink); k.lw = 3f; k.stroke(hull); k.lw = 6f; k.line(128f, -52f, 200f, -94f)
        k.ss(page); k.lw = 9f; k.beginPath(); k.moveTo(-134f, -34f); k.quadTo(0f, -18f, 126f, -34f); k.stroke(); k.fs(ink); for (q in 0..10) k.fillRect(-116f + q * 21f, -31f + 5f * sinf(q / 10f * PIF), 8f, 8f)
        k.ss(page); k.lw = 1.4f; for (q in 1..3) { k.beginPath(); k.moveTo(-134f + q * 4f, -22f + q * 8f); k.quadTo(0f, -8f + q * 8f, 120f - q * 6f, -22f + q * 8f); k.stroke() }
        for (q in 0..2) k.fs(page).also { k.fillRect(-138f + q * 13f, -60f, 8f, 10f) }
        // foam at the bow
        k.ss(page); k.lw = 5f; k.beginPath(); k.moveTo(140f, 4f); k.quadTo(120f, 18f, 60f, 16f); k.stroke(); k.ss(ink); k.lw = 1.6f; k.beginPath(); k.moveTo(152f, 8f); k.quadTo(124f, 24f, 50f, 22f); k.stroke()
    }

    /** The headland on the right with its lighthouse, small and far. */
    private fun head() = cached("head", 330f, 260f) { k ->
        val p = SPath().apply { moveTo(0f, 232f); lineTo(34f, 212f); lineTo(76f, 206f); lineTo(104f, 176f); lineTo(150f, 164f); lineTo(196f, 160f); lineTo(240f, 172f); lineTo(330f, 150f); lineTo(330f, 234f); close() }
        k.fs(page); k.fill(p)
        k.saved { k.clip(p); k.ss(ink); k.lw = 2f; for (i in 0 until 60) { val x = i * 6f; k.beginPath(); k.moveTo(x, 146f); k.quadTo(x - 10f, 190f, x - 34f + (i % 4) * 8f, 236f); k.stroke() } }
        k.ss(ink); k.lw = 3f; k.stroke(p)
        val tw = SPath().apply { moveTo(154f, 166f); lineTo(161f, 72f); lineTo(185f, 72f); lineTo(192f, 164f); close() }
        k.fs(page); k.fill(tw); k.saved { k.clip(tw); k.ss(ink); k.lw = 1.4f; var y = 74f; while (y < 168f) { k.line(150f, y, 170f + 3f * sinf(y), y); y += 4f } }; k.ss(ink); k.lw = 2.4f; k.stroke(tw)
        k.fs(ink); k.fillRect(155f, 66f, 36f, 6f); k.fs(page); k.fillRect(163f, 46f, 20f, 20f); k.lw = 2.2f; k.strokeRect(163f, 46f, 20f, 20f); k.line(173f, 46f, 173f, 66f); k.fs(ink); k.beginPath(); k.moveTo(158f, 47f); k.lineTo(173f, 28f); k.lineTo(188f, 47f); k.fill()
        k.fs(ink); k.fillRect(200f, 140f, 34f, 22f); k.beginPath(); k.moveTo(196f, 141f); k.lineTo(217f, 126f); k.lineTo(238f, 141f); k.fill()
    }

    override fun draw(k: Sk, t: Float) {
        val sx = 330f + sinf(t * 0.04f) * 36f
        val sy = H + 6f + sinf(t * 0.8f) * 5f
        k.fs(page); k.fillRect(0f, 0f, SW, SH)
        // plate tone: a faint film of ink left on the wiped plate
        k.fs(k.rad(540f, 1100f, 300f, 1500f, 0f to rgba(120, 90, 60, 0f), 1f to rgba(120, 90, 60, .12f))); k.fillRect(60f, 60f, SW - 120f, SH - 120f)
        k.fs(ink)
        // the main lines: horizontal, swelling with shade, tapering where they fade
        var y = 74f
        while (y < SH - 74f) {
            var n = 0
            var x = 74f
            while (x <= SW - 74f) {
                val w = max(0f, tone(x, y, t, sx) - 0.05f) * 3.2f
                val wave = if (y > H) sinf(x * 0.02f + y * 0.3f + t * 0.7f) * 2f else 0f
                top[n] = y - w + wave
                bot[n] = y + w + wave
                n++
                x += 7f
            }
            k.beginPath()
            for (i in 0 until n) k.lineTo(74f + i * 7f, top[i])
            for (i in n - 1 downTo 0) k.lineTo(74f + i * 7f, bot[i])
            k.closePath(); k.fill()
            y += 7f
        }
        // cross-hatching in the deepest shade, at 60 degrees
        k.ss(rgba(33, 24, 15, .7f)); k.lw = 1.3f
        var kk = -2400f
        while (kk < 1400f) {
            k.beginPath()
            var on = false
            var s = 0f
            while (s < 2800f) {
                val x = 74f + s * 0.5f
                val yy = kk + s * 0.866f
                if (x > SW - 74f || yy < 74f || yy > SH - 74f) { on = false; s += 12f; continue }
                if (tone(x, yy, t, sx) > 0.735f + 0.045f * sinf(x * 0.021f + yy * 0.05f) + 0.03f * sinf(x * 0.09f)) { if (!on) k.moveTo(x, yy) else k.lineTo(x, yy); on = true } else on = false
                s += 12f
            }
            k.stroke()
            kk += 11f
        }
        k.ss(rgba(33, 24, 15, .55f)); k.lw = 1.6f; k.beginPath(); k.arc(mx, my, mr, 0f, 7f); k.stroke()
        // the far lighthouse: its beam wiped clean across the sky, then the headland
        val ba = PIF + sinf(t * 0.35f) * 0.12f
        k.fs(k.rad(867f, H - 178f, 10f, 520f, 0f to rgba(242, 233, 213, .8f), 1f to rgba(242, 233, 213, 0f)))
        k.beginPath(); k.moveTo(867f, H - 178f); k.lineTo(867f + 520f * cosf(ba - 0.05f), H - 178f + 520f * sinf(ba - 0.05f)); k.lineTo(867f + 520f * cosf(ba + 0.05f), H - 178f + 520f * sinf(ba + 0.05f)); k.fill()
        k.saved { k.beginPath(); k.rect(74f, 74f, SW - 148f, SH - 148f); k.clip(); k.draw(head(), 694f, H - 234f) }
        k.saved { k.translate(sx, sy); k.rotate(sinf(t * 0.6f) * 0.022f); k.draw(ship(), -220f, -360f) }
        // birds
        k.ss(ink); k.lw = 3.4f
        for (i in 0 until 3) {
            val x = fmod(t * 16f + i * 60f, 1200f) - 60f
            val by = 640f + i * 26f
            val f = sinf(t * 4f + i) * 6f
            if (x < 90f || x > SW - 90f) continue
            k.beginPath(); k.moveTo(x - 18f, by - f); k.quadTo(x - 7f, by - 5f, x, by); k.quadTo(x + 7f, by - 5f, x + 18f, by - f); k.stroke()
        }
        // the plate mark and a ruled border
        k.ss(ink); k.lw = 3f; k.strokeRect(60f, 60f, SW - 120f, SH - 120f); k.lw = 1f; k.strokeRect(48f, 48f, SW - 96f, SH - 96f)
    }

    private companion object {
        val CY = floatArrayOf(905f, 1030f, 610f)
        val SP = floatArrayOf(0.004f, 0.006f, 0.005f)
        val PH = floatArrayOf(0f, 2f, 4f)
        /** The moon's seas: where, and how wide and tall. */
        val SEAS = arrayOf(floatArrayOf(-34f, -34f, 56f, 38f), floatArrayOf(6f, -52f, 40f, 24f), floatArrayOf(-60f, 14f, 34f, 46f), floatArrayOf(56f, -8f, 20f, 26f))
    }
}

// ================= Stained glass =================
/**
 * A leaded window in a dark stone hall: a sun of many panes over hills and a winding river, a tree, tulips and two
 * doves. The day's light crosses it slowly, and its colours lie on the floor.
 */
internal class StainedGlassScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = glassWake(k, u)

    private val ax = 540f
    private val hw = 360f
    private val top = 604f
    private val spring = top + hw
    private val bottom = 1640f
    override val still = 9f

    private fun arch(inset: Float) = SPath().apply { moveTo(ax - hw + inset, bottom - inset); lineTo(ax - hw + inset, spring); arc(ax, spring, hw - inset, PIF, 0f); lineTo(ax + hw - inset, bottom - inset); close() }
    private val whole = arch(0f)
    private val inner = arch(46f)

    private class Pane(val p: SPath, val c: Int, val f: Float)

    /** Every piece of glass, back to front; a later piece is cut over the ones under it. */
    private val panes: List<Pane> by lazy {
        val r = Rnd(14)
        val out = ArrayList<Pane>()
        fun add(c: Int, p: SPath) { out.add(Pane(p, c, 0.82f + r.f() * 0.36f)) }
        val sx = 560f
        val sy = 940f
        // the sky: rings of panes about the sun, gold through rose to blue
        val rings = floatArrayOf(96f, 158f, 236f, 330f, 440f, 570f, 730f)
        val cols = arrayOf(intArrayOf(0xffd24a, 0xffb02c), intArrayOf(0xff9a34, 0xf47a3c), intArrayOf(0xe8627a, 0xf08a78), intArrayOf(0x8a6cc8, 0xb46ab4), intArrayOf(0x3f74cc, 0x5a8edc), intArrayOf(0x2456a8, 0x2f68bc))
        for (i in 0 until rings.size - 1) {
            val n = if (i < 2) 16 else if (i < 4) 20 else 24
            val sh = i * 0.11f
            for (j in 0 until n) {
                val a = sh + j * TAU / n
                val b = a + TAU / n
                add(cols[i][j % 2], SPath().apply { moveTo(sx + cosf(a) * rings[i], sy + sinf(a) * rings[i]); lineTo(sx + cosf(a + 0.02f) * rings[i + 1], sy + sinf(a + 0.02f) * rings[i + 1]); arc(sx, sy, rings[i + 1], a + 0.02f, b + 0.02f); lineTo(sx + cosf(b) * rings[i], sy + sinf(b) * rings[i]); arc(sx, sy, rings[i], b, a, true); close() })
            }
        }
        add(0xfff0a0, SPath().apply { arc(sx, sy, 96f, 0f, TAU); close() })
        // hills, each split by a few leaning leads
        fun hills(base: Float, amp: Float, ph: Float, f: Float, foot: Float, cs: IntArray, cuts: Int) {
            fun h(x: Float) = base - amp * sinf(x * f + ph)
            for (i in 0 until cuts) { val x0 = 170f + i * 740f / cuts; val x1 = x0 + 740f / cuts; val l = (if (i % 2 == 0) 26f else -20f); val m = if (i % 2 == 0) -20f else 26f; add(cs[i % cs.size], SPath().apply { moveTo(x0, h(x0)); for (q in 1..8) lineTo(lerp(x0, x1, q / 8f), h(lerp(x0, x1, q / 8f))); lineTo(x1 + m, foot); lineTo(x0 + l, foot); close() }) }
        }
        hills(1196f, 52f, 0.6f, 0.0105f, 1330f, intArrayOf(0x5a7ab8, 0x6c6cb0, 0x4c88a8), 5)
        hills(1286f, 40f, 2.6f, 0.0125f, 1460f, intArrayOf(0x3f9a86, 0x57b08a, 0x2f8478), 5)
        hills(1392f, 34f, 4.6f, 0.012f, 1660f, intArrayOf(0x4e9c4a, 0x74b84e, 0x36803f, 0x92c65a), 6)
        // the river, coming down in seven bends
        val rx = floatArrayOf(610f, 636f, 566f, 640f, 700f, 610f, 520f, 470f)
        val ry = floatArrayOf(1262f, 1300f, 1346f, 1392f, 1446f, 1506f, 1566f, 1660f)
        val rw = floatArrayOf(5f, 13f, 22f, 32f, 44f, 60f, 82f, 112f)
        for (i in 0 until 7) add(intArrayOf(0x9adcf0, 0x4ea8e0, 0x74c8ec)[i % 3], SPath().apply { moveTo(rx[i] - rw[i], ry[i]); quadTo((rx[i] + rx[i + 1]) / 2f - rw[i], (ry[i] + ry[i + 1]) / 2f + 12f, rx[i + 1] - rw[i + 1], ry[i + 1]); lineTo(rx[i + 1] + rw[i + 1], ry[i + 1]); quadTo((rx[i] + rx[i + 1]) / 2f + rw[i + 1], (ry[i] + ry[i + 1]) / 2f - 6f, rx[i] + rw[i], ry[i]); close() })
        // the tree: trunk in four pieces, three boughs, then its leaves
        val tx = floatArrayOf(318f, 330f, 316f, 326f, 322f)
        val ty = floatArrayOf(1590f, 1470f, 1350f, 1230f, 1110f)
        val tw = floatArrayOf(44f, 30f, 25f, 21f, 16f)
        for (i in 0 until 4) add(if (i % 2 == 0) 0x8a5a34 else 0xa87042, SPath().apply { moveTo(tx[i] - tw[i], ty[i]); lineTo(tx[i + 1] - tw[i + 1], ty[i + 1]); lineTo(tx[i + 1] + tw[i + 1], ty[i + 1] + 14f); lineTo(tx[i] + tw[i], ty[i] + 14f); close() })
        for (b in arrayOf(floatArrayOf(322f, 1130f, 232f, 960f), floatArrayOf(326f, 1120f, 350f, 860f), floatArrayOf(328f, 1160f, 468f, 1010f))) add(0x9a6238, SPath().apply { moveTo(b[0] - 13f, b[1]); quadTo((b[0] + b[2]) / 2f - 16f, (b[1] + b[3]) / 2f, b[2] - 4f, b[3]); lineTo(b[2] + 5f, b[3] + 4f); quadTo((b[0] + b[2]) / 2f + 18f, (b[1] + b[3]) / 2f + 12f, b[0] + 13f, b[1] + 16f); close() })
        val greens = intArrayOf(0x4cb060, 0x86cc54, 0x2c8c5c, 0xc8d850, 0x5cc078)
        for ((i, l) in LEAVES.withIndex()) { val (x, y, a) = l; val s = 74f + r.f() * 14f; add(if (i % 11 == 5) 0xf0903c else greens[i % 5], SPath().apply { val ex = x + cosf(a) * s; val ey = y + sinf(a) * s; val nx = -sinf(a) * 31f; val ny = cosf(a) * 31f; val cx = x + cosf(a) * s * 0.42f; val cy = y + sinf(a) * s * 0.42f; moveTo(x, y); quadTo(cx + nx, cy + ny, ex, ey); quadTo(cx - nx, cy - ny, x, y); close() }) }
        // two doves
        for ((x, y, s) in listOf(Triple(752f, 806f, 1f), Triple(660f, 706f, 0.68f))) {
            fun bird(vararg v: Float) = SPath().apply { for (i in 0 until v.size / 2) { val px = x + v[i * 2] * s; val py = y + v[i * 2 + 1] * s; if (i == 0) moveTo(px, py) else lineTo(px, py) }; close() }
            add(0xdce8f8, bird(-14f, 6f, -46f, -34f, -34f, -84f, 4f, -50f, 20f, -4f)); add(0xffffff, bird(-60f, 16f, -100f, 4f, -96f, 34f, -56f, 34f))
            add(0xffffff, SPath().apply { moveTo(x - 62f * s, y + 24f * s); quadTo(x - 20f * s, y - 14f * s, x + 40f * s, y - 8f * s); quadTo(x + 66f * s, y - 24f * s, x + 76f * s, y - 4f * s); lineTo(x + 92f * s, y + 2f * s); lineTo(x + 74f * s, y + 8f * s); quadTo(x + 40f * s, y + 44f * s, x - 62f * s, y + 24f * s); close() })
            add(0xeef4ff, bird(10f, 2f, -6f, -56f, 26f, -110f, 48f, -56f, 38f, 2f))
        }
        // tulips by the water
        for ((x, y, c) in listOf(Triple(742f, 1452f, 0xe03c48), Triple(810f, 1410f, 0xf4b43c), Triple(676f, 1520f, 0xf08098))) {
            add(0x3c9a50, SPath().apply { moveTo(x - 6f, y + 40f); lineTo(x + 6f, y + 40f); lineTo(x + 8f, 1620f); lineTo(x - 8f, 1620f); close() })
            for (d in intArrayOf(-1, 1)) add(if (d < 0) 0x5cb458 else 0x2f8a4a, SPath().apply { moveTo(x, 1600f); quadTo(x + d * 54f, y + 130f, x + d * 48f, y + 70f); quadTo(x + d * 6f, y + 130f, x, 1600f); close() })
            for (d in intArrayOf(-1, 1)) add(tone(c, 0.86f), SPath().apply { moveTo(x, y + 48f); quadTo(x + d * 46f, y + 40f, x + d * 38f, y - 38f); quadTo(x + d * 14f, y - 12f, x, y + 48f); close() })
            add(c, SPath().apply { moveTo(x, y + 50f); quadTo(x - 30f, y + 4f, x, y - 52f); quadTo(x + 30f, y + 4f, x, y + 50f); close() })
        }
        out
    }

    private fun border(): List<Pane> {
        val out = ArrayList<Pane>()
        val c = intArrayOf(0xb82838, 0x2c58b0, 0xe8b040)
        var i = 0
        for (s in intArrayOf(-1, 1)) { val n = 8; val h = (bottom - 46f - spring) / n; for (q in 0 until n) out.add(Pane(SPath().apply { rect(if (s < 0) ax - hw else ax + hw - 46f, spring + q * h, 46f, h) }, c[(q + 1) % 3], 0.9f + (i++ % 4) * 0.08f)) }
        for (q in 0 until 13) { val a = PIF + q * PIF / 13f; val b = a + PIF / 13f; out.add(Pane(SPath().apply { arc(ax, spring, hw, a, b); arc(ax, spring, hw - 46f, b, a, true); close() }, c[q % 3], 0.9f + (q % 4) * 0.08f)) }
        for (q in 0 until 9) { val w = hw * 2f / 9f; out.add(Pane(SPath().apply { rect(ax - hw + q * w, bottom - 46f, w, 46f) }, c[q % 3], 0.9f + (q % 4) * 0.08f)) }
        return out
    }

    private fun glass(k: Sk, p: Pane, r: Rnd, lead: Float) {
        val c = tone(p.c, p.f)
        k.fs(c); k.fill(p.p)
        if (lead > 0f) k.saved {
            // streaks and seeds in hand-made glass
            k.clip(p.p)
            val b = android.graphics.RectF(); p.p.p.computeBounds(b, true)
            for (i in 0 until 5) { val x = b.left + r.f() * b.width(); val y = b.top + r.f() * b.height(); val s = 14f + r.f() * 60f; k.fs(k.rad(x, y, 0f, s, 0f to hexa(if (r.f() < 0.6f) 0xffffff else 0x101028, 0.2f), 1f to hexa(0xffffff, 0f))); k.fillRect(x - s, y - s, s * 2f, s * 2f) }
        }
        if (lead > 0f) { k.ss(hex(0x120f10)); k.lw = lead; k.join = Paint.Join.ROUND; k.stroke(p.p) }
    }

    private fun window() = cached("window", 760f, 1110f) { k ->
        k.translate(-160f, -560f)
        val r = Rnd(6)
        k.saved {
            k.clip(inner)
            for (p in panes) glass(k, p, r, 6.5f)
            // painted lines: rays on the sun, veins on the leaves, feathers
            k.cap = Paint.Cap.ROUND; k.ss(hexa(0x6a3010, 0.55f)); k.lw = 3f
            for (i in 0 until 24) { val a = i * TAU / 24f; k.line(560f + cosf(a) * 52f, 940f + sinf(a) * 52f, 560f + cosf(a) * (if (i % 2 == 0) 86f else 74f), 940f + sinf(a) * (if (i % 2 == 0) 86f else 74f)) }
            k.beginPath(); k.arc(560f, 940f, 42f, 0f, 7f); k.stroke()
            k.ss(hexa(0x143418, 0.5f)); k.lw = 2.4f
            for ((x, y, a) in LEAVES) { k.line(x + cosf(a) * 8f, y + sinf(a) * 8f, x + cosf(a) * 62f, y + sinf(a) * 62f); for (q in 1..3) for (s in intArrayOf(-1, 1)) { val d = 14f + q * 11f; val b = a + s * 0.7f; k.line(x + cosf(a) * d, y + sinf(a) * d, x + cosf(a) * d + cosf(b) * 13f, y + sinf(a) * d + sinf(b) * 13f) } }
            k.ss(hexa(0x4a5a7a, 0.6f)); k.lw = 2.2f; for (q in 0..3) k.line(762f + q * 7f, 800f - q * 2f, 764f + q * 6f, 744f + q * 8f)
            k.fs(hex(0x202838)); k.dot(814f, 796f, 3.6f); k.dot(702f, 699f, 2.6f)
        }
        for (p in border()) glass(k, p, r, 6.5f)
        k.ss(hex(0x120f10)); k.lw = 9f; k.stroke(inner)
        // iron saddle bars
        k.saved { k.clip(whole); k.fs(hexa(0x0c0a0c, 0.9f)); for (y in floatArrayOf(916f, 1158f, 1400f)) k.fillRect(ax - hw, y - 3.5f, hw * 2f, 7f) }
    }

    private fun spill() = cached("spill", 1080f, 700f, 0.25f) { k -> k.blurred(30f) { k.saved { k.translate(540f, 60f); k.scale(1.1f, 0.5f); k.translate(-540f, -top); k.clip(whole); for (p in panes) { k.fs(tone(p.c, p.f)); k.fill(p.p) }; for (p in border()) { k.fs(tone(p.c, p.f)); k.fill(p.p) } } } }

    private fun hall() = cached("hall", SW, SH, 0.8f) { k ->
        val r = Rnd(19)
        k.fs(hex(0x1c1a1c)); k.fillRect(0f, 0f, SW, SH)
        // dressed stone, each block its own shade, worn at the edges
        var y = -20f
        var row = 0
        while (y < 1770f) {
            var x = -(row % 2) * 120f - r.f() * 30f
            while (x < SW) {
                val w = 190f + r.f() * 90f
                val v = 34 + (r.f() * 20f).toInt()
                k.fs(k.lin(0f, y, 0f, y + 108f, 0f to rgb(v + 16, v + 13, v + 13), 0.12f to rgb(v + 4, v + 2, v + 3), 1f to rgb(v - 8, v - 9, v - 6))); k.beginPath(); k.path.roundRect(x + 3f, y + 3f, w - 6f, 104f, 7f); k.fill()
                for (i in 0 until 26) { k.fs(hexa(if (r.f() < 0.5f) 0x000000 else 0xffeedd, 0.05f + r.f() * 0.07f)); k.beginPath(); k.ellipse(x + r.f() * w, y + r.f() * 104f, 2f + r.f() * 9f, 1.4f + r.f() * 4f, r.f() * 3f, 0f, 7f); k.fill() }
                x += w
            }
            y += 110f; row++
        }
        // the floor: flags running away
        k.fs(k.lin(0f, 1760f, 0f, SH, 0f to hex(0x29262a), 1f to hex(0x151316))); k.fillRect(0f, 1760f, SW, SH)
        k.ss(hexa(0x050406, 0.8f)); k.lw = 4f; for (i in -6..6) k.line(540f + i * 120f, 1760f, 540f + i * 250f, SH); for (q in floatArrayOf(1800f, 1864f, 1956f, 2090f, 2270f)) k.line(0f, q, SW, q)
        k.fs(k.lin(0f, 1720f, 0f, 1790f, 0f to hexa(0x000000, 0f), 0.55f to hexa(0x000000, 0.65f), 1f to hexa(0x000000, 0f))); k.fillRect(0f, 1720f, SW, 70f)
        // the opening: three mouldings stepping in, a sill
        for ((i, d) in floatArrayOf(84f, 58f, 30f).withIndex()) { val p = SPath().apply { moveTo(ax - hw - d, bottom + 40f); lineTo(ax - hw - d, spring); arc(ax, spring, hw + d, PIF, 0f); lineTo(ax + hw + d, bottom + 40f); close() }; k.saved { k.blurred(6f) { k.ss(hexa(0x000000, 0.55f)); k.lw = 16f; k.stroke(p) } }; k.fs(hex(intArrayOf(0x4a4242, 0x352e30, 0x1c181a)[i])); k.fill(p); k.ss(hexa(0xffe8d0, 0.13f)); k.lw = 3f; k.stroke(p) }
        // keystones round the arch
        k.ss(hexa(0x0a0808, 0.7f)); k.lw = 3f; for (q in 0..10) { val a = PIF + q * PIF / 10f; k.line(ax + cosf(a) * (hw + 60f), spring + sinf(a) * (hw + 60f), ax + cosf(a) * (hw + 84f), spring + sinf(a) * (hw + 84f)) }
        k.fs(k.lin(0f, bottom + 34f, 0f, bottom + 84f, 0f to hex(0x6a5f5c), 0.2f to hex(0x4a4242), 1f to hex(0x221d1f))); k.fillRect(ax - hw - 108f, bottom + 34f, hw * 2f + 216f, 50f)
        k.fs(k.rad(540f, 1100f, 420f, 1450f, 0f to hexa(0x08060a, 0f), 1f to hexa(0x08060a, 0.8f))); k.fillRect(0f, 0f, SW, SH)
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(hall(), 0f, 0f, SW, SH)
        // the sun moves slowly past outside: brightest where it stands behind the glass
        val sx = ax + sinf(t * 0.06f) * 300f
        val sy = 940f + cosf(t * 0.045f) * 160f
        k.saved {
            k.op = Op.LIGHTER; k.alpha = 0.42f; k.draw(spill(), (ax - sx) * 0.3f, 1700f, SW, 700f)
            // the stone round the window takes some colour
            k.alpha = 1f; k.fs(k.rad(sx, sy + 100f, 200f, 860f, 0f to hexa(0xffb878, 0.2f), 0.5f to hexa(0xd08a9a, 0.09f), 1f to hexa(0x8a90d0, 0f))); k.fillRect(0f, 300f, SW, 1500f)
        }
        k.saved { k.beginPath(); k.rect(0f, 0f, SW, 1720f); k.clip(); k.draw(window(), 160f, 560f) }
        k.saved {
            k.clip(whole)
            k.op = Op.MULTIPLY; k.fs(k.rad(sx, sy, 120f, 900f, 0f to hex(0xffffff), 0.5f to hex(0xc2b8c8), 1f to hex(0x565470))); k.fillRect(ax - hw, top, hw * 2f, bottom - top)
            k.op = Op.LIGHTER; k.fs(k.rad(sx, sy, 0f, 420f, 0f to hexa(0xfff0c8, 0.34f), 1f to hexa(0xffd8a0, 0f))); k.fillRect(ax - hw, top, hw * 2f, bottom - top)
        }
        k.ss(hex(0x0e0b0c)); k.lw = 15f; k.stroke(whole)
        // beams from the window, and dust in them
        k.saved {
            k.op = Op.LIGHTER
            val dx = (ax - sx) * 0.7f
            for (i in 0 until 4) { val x = ax - 250f + i * 165f; val a = 0.055f + 0.02f * sinf(t * 0.2f + i * 2f); k.fs(k.lin(0f, 900f, 0f, 2250f, 0f to hexa(0xffe0b0, 0f), 0.4f to hexa(intArrayOf(0xffd890, 0xffb0a0, 0xc8c0ff, 0xa8e8c0)[i], a), 1f to hexa(0xffe0b0, 0f))); k.beginPath(); k.moveTo(x - 50f, 900f); k.lineTo(x + 60f, 900f); k.lineTo(x + 100f + dx, 2250f); k.lineTo(x - 110f + dx, 2250f); k.fill() }
            for (i in 0 until 40) { val f = (i * 0.618f) % 1f; val g = (i * 0.755f) % 1f; val p = fmod(t / (30f + 20f * g) + f, 1f); k.fs(hexa(0xffe6c0, sinf(PIF * p) * 0.55f)); k.dot(ax - 330f + 660f * g + sinf(t * 0.3f + i) * 20f, 2150f - p * 900f, 2.3f) }
        }
    }

    private companion object {
        /** The tree's leaves: where each is joined on, and the way it points. */
        val LEAVES: List<Triple<Float, Float, Float>> = buildList {
            val r = Rnd(91)
            for (c in arrayOf(floatArrayOf(246f, 950f, 92f), floatArrayOf(352f, 846f, 96f), floatArrayOf(300f, 1050f, 84f), floatArrayOf(462f, 1010f, 74f), floatArrayOf(410f, 924f, 70f))) for (i in 0 until 11) { val a = i * TAU / 11f + r.f() * 0.4f; val d = c[2] * (if (i % 2 == 0) 0.78f else 0.3f); add(Triple(c[0] + cosf(a) * d, c[1] + sinf(a) * d * 0.9f, a + (r.f() - 0.5f) * 0.7f)) }
        }
    }
}
