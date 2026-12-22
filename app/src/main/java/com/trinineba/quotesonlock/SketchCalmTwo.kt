package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

/* More of the calm places, drawn: candles on an old table, a cherry branch in blossom, and a reef under the sea. See SketchCalm.kt. */

// ================= Candlelight =================
/** Three beeswax candles on an old table, the wax lit from inside by its flame, the wood and brass catching the light. */
internal class CandleTableScene : SketchScene() {
    private class Candle(val x: Float, val wick: Float, val w: Float, val foot: Float, val ph: Float)

    // the wicks are where the wake for a new quote brightens them (see WakeArt)
    private val candles = listOf(Candle(594f, 1610f, 176f, 2086f, 0f), Candle(354f, 1700f, 150f, 2130f, 2.1f), Candle(795f, 1780f, 164f, 2150f, 4.3f))
    private val halo by lazy { softLight(0xff9a3c) }
    override val still = 0.4f

    private fun wax(k: Sk, c: Candle, seed: Int) {
        val r = Rnd(seed)
        val hw = c.w / 2f
        val top = c.wick + 34f
        // the holder: a shallow brass dish
        k.saved { k.blurred(16f) { k.fs(hexa(0x0c0301, 0.75f)); k.beginPath(); k.ellipse(c.x + 10f, c.foot + 30f, hw * 1.75f, 30f, 0f, 0f, 7f); k.fill() } }
        k.fs(k.lin(c.x - hw * 1.6f, 0f, c.x + hw * 1.6f, 0f, 0f to hex(0x4e2a0c), 0.3f to hex(0xe8b058), 0.46f to hex(0xfff0b8), 0.6f to hex(0xb87a30), 1f to hex(0x3c1e08)))
        k.beginPath(); k.ellipse(c.x, c.foot + 12f, hw * 1.6f, 34f, 0f, 0f, 7f); k.fill()
        k.fs(k.lin(c.x - hw * 1.5f, 0f, c.x + hw * 1.5f, 0f, 0f to hex(0x3a1c08), 0.5f to hex(0xa86c2c), 1f to hex(0x2c1406))); k.beginPath(); k.ellipse(c.x, c.foot + 6f, hw * 1.46f, 27f, 0f, 0f, 7f); k.fill()
        k.ss(hexa(0xffe0a0, 0.8f)); k.lw = 2.5f; k.beginPath(); k.ellipse(c.x, c.foot + 10f, hw * 1.58f, 33f, 0f, 0.4f, 2.7f); k.stroke()
        // the candle: a body with a rounded foot and a rim melted into a dip
        val dip = floatArrayOf(6f, -7f, 3f)[seed % 3]
        val body = SPath().apply { moveTo(c.x - hw, top + dip); quadTo(c.x, top + 20f, c.x + hw, top - dip); lineTo(c.x + hw, c.foot); quadTo(c.x, c.foot + 26f, c.x - hw, c.foot); close() }
        k.fs(k.lin(c.x - hw, 0f, c.x + hw, 0f, 0f to hex(0x9a5a28), 0.24f to hex(0xeab878), 0.5f to hex(0xf6d6a0), 0.78f to hex(0xdca060), 1f to hex(0x7c4218))); k.fill(body)
        k.saved {
            k.clip(body)
            // light sinking down through the wax
            k.fs(k.rad(c.x, top, 0f, 330f, 0f to hexa(0xfff4c8, 1f), 0.22f to hexa(0xffd078, 0.85f), 0.55f to hexa(0xff9a3c, 0.35f), 1f to hexa(0xff8020, 0f))); k.fillRect(c.x - hw, top - 20f, c.w, 400f)
            k.fs(k.lin(0f, top + 160f, 0f, c.foot, 0f to hexa(0x5a2408, 0f), 1f to hexa(0x4a1c06, 0.62f))); k.fillRect(c.x - hw, top, c.w, c.foot)
            // the honeycomb of rolled beeswax, faint
            k.ss(hexa(0x8a4a18, 0.13f)); k.lw = 2f
            var y = top + 60f
            var row = 0
            while (y < c.foot) { var x = c.x - hw + (row % 2) * 13f; while (x < c.x + hw) { k.beginPath(); for (q in 0..5) { val a = PIF / 6f + q * PIF / 3f; k.lineTo(x + cosf(a) * 14f, y + sinf(a) * 14f) }; k.closePath(); k.stroke(); x += 25f }; y += 21f; row++ }
        }
        // the molten pool
        k.fs(hex(0xb8682a)); k.beginPath(); k.ellipse(c.x, top + 2f, hw, 21f, -dip / hw, 0f, 7f); k.fill()
        k.fs(k.rad(c.x, top, 0f, hw, 0f to hex(0xfffbe0), 0.5f to hex(0xffd888), 1f to hex(0xf0a850))); k.beginPath(); k.ellipse(c.x, top + 2f, hw - 7f, 16f, -dip / hw, 0f, 7f); k.fill()
        // runs of wax: they swell at the foot and carry a line of light
        for (i in 0 until 5) {
            val dx = -hw + 10f + (i + r.f() * 0.7f) / 5f * (c.w - 20f)
            val l = 46f + r.f() * r.f() * 250f
            val w = 7f + r.f() * 5f
            val x = c.x + dx
            val y0 = top + 12f + 9f * (1f - (dx / hw) * (dx / hw))
            val run = SPath().apply { moveTo(x - w * 1.5f, y0 - 10f); quadTo(x - w * 0.7f, y0 + 12f, x - w * 0.7f, y0 + l - 22f); bezTo(x - w * 1.5f, y0 + l + 4f, x - w * 0.8f, y0 + l + 16f, x, y0 + l + 16f); bezTo(x + w * 0.8f, y0 + l + 16f, x + w * 1.5f, y0 + l + 4f, x + w * 0.7f, y0 + l - 22f); quadTo(x + w * 0.7f, y0 + 12f, x + w * 1.5f, y0 - 10f); close() }
            k.saved { k.translate(4f, 5f); k.blurred(4f) { k.fs(hexa(0x5a2408, 0.4f)); k.fill(run) } }
            k.fs(k.lin(0f, y0, 0f, y0 + l + 16f, 0f to hex(0xffe8b0), 0.5f to hex(0xf6c47c), 1f to hex(0xe0a058))); k.fill(run)
            k.ss(hexa(0xfffbe4, 0.75f)); k.lw = 2.4f; k.cap = Paint.Cap.ROUND; k.line(x - w * 0.25f, y0 + 8f, x - w * 0.25f, y0 + l - 4f)
        }
        k.ss(hex(0x2a1408)); k.lw = 6f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(c.x, top + 2f); k.quadTo(c.x + 2f, top - 18f, c.x - 1f, c.wick - 2f); k.stroke()
        k.fs(hex(0xff7a28)); k.dot(c.x - 1f, c.wick - 2f, 4f)
    }

    private fun table() = cached("table", SW, SH) { k ->
        val r = Rnd(44)
        k.fs(k.lin(0f, 0f, 0f, 1960f, 0f to hex(0x160a0a), 0.35f to hex(0x2c1410), 0.75f to hex(0x5c2c16), 1f to hex(0x6e3618))); k.fillRect(0f, 0f, SW, 1960f)
        k.fs(k.rad(570f, 1620f, 0f, 900f, 0f to hexa(0xff9a44, 0.62f), 0.35f to hexa(0xe06a24, 0.3f), 1f to hexa(0xa03c10, 0f))); k.fillRect(0f, 500f, SW, 1460f)
        // other candles far behind, out of focus
        for (i in 0 until 22) {
            val x = r.f() * SW
            val y = 1130f + r.f() * 640f
            val s = 20f + r.f() * 46f
            val a = 0.07f + r.f() * 0.17f
            val c = if (r.f() < 0.7f) 0xffa848 else 0xff7a50
            k.fs(k.rad(x, y, 0f, s, 0f to hexa(c, a * 0.8f), 0.84f to hexa(c, a), 0.93f to hexa(0xffd8a0, a * 1.2f), 1f to hexa(c, 0f))); k.dot(x, y, s)
        }
        // the table: worn planks running away from us
        k.fs(k.lin(0f, 1900f, 0f, SH, 0f to hex(0x6a3418), 0.3f to hex(0x9a5426), 0.7f to hex(0x5a2a12), 1f to hex(0x1e0c06))); k.fillRect(0f, 1920f, SW, SH)
        k.saved {
            k.beginPath(); k.rect(0f, 1920f, SW, 440f); k.clip(); k.cap = Paint.Cap.ROUND
            for (i in 0 until 260) { val x = -700f + r.f() * 2500f; k.ss(hexa(if (r.f() < 0.65f) 0x240c04 else 0xffb870, 0.05f + r.f() * 0.15f)); k.lw = 1f + r.f() * 3f; val u = 540f + (x - 540f) * 0.5f; k.beginPath(); k.moveTo(u, 1920f); k.quadTo((u + x) / 2f + (r.f() - 0.5f) * 40f, 2120f, x, SH); k.stroke() }
            for (i in -3..4) { val x = 540f + (i - 0.5f) * 420f; val u = 540f + (x - 540f) * 0.5f; k.ss(hexa(0x120502, 0.85f)); k.lw = 6f; k.line(u, 1920f, x, SH); k.ss(hexa(0xffc080, 0.24f)); k.lw = 2f; k.line(u + 4f, 1920f, x + 6f, SH) }
            // pools of light round the dishes
            for (c in candles) { k.saved { k.op = Op.LIGHTER; k.translate(c.x, c.foot + 30f); k.scale(1f, 0.3f); k.fs(k.rad(0f, 0f, 0f, 420f, 0f to hexa(0xffb050, 0.6f), 0.4f to hexa(0xff8430, 0.24f), 1f to hexa(0xff7020, 0f))); k.fillRect(-420f, -420f, 840f, 840f) } }
        }
        k.fs(k.lin(0f, 1880f, 0f, 1930f, 0f to hexa(0x1a0804, 0f), 1f to hexa(0x1a0804, 0.5f))); k.fillRect(0f, 1880f, SW, 42f)
        for ((i, c) in candles.withIndex()) wax(k, c, i + 3)
        // a sprig of eucalyptus and two matches lying in front
        k.cap = Paint.Cap.ROUND
        k.saved {
            k.translate(150f, 2262f); k.rotate(-0.16f)
            k.saved { k.translate(6f, 20f); k.blurred(10f) { k.ss(hexa(0x0c0301, 0.7f)); k.lw = 34f; k.line(0f, 0f, 400f, 0f) } }
            k.ss(hex(0x6a5236)); k.lw = 6f; k.beginPath(); k.moveTo(0f, 0f); k.quadTo(200f, -26f, 420f, 4f); k.stroke()
            for (i in 0 until 12) { val x = 30f + i * 33f; val y = -26f * (1f - abs(x - 210f) / 210f) * 0.9f; val s = if (i % 2 == 0) -1f else 1f; val l = 62f - i * 2.4f; blade(k, x, y, l, l * 0.55f, s * 1.05f, hex(if (i % 3 == 0) 0x7d8f6a else 0x5e7a5c), 1.32f) }
            blade(k, 416f, 4f, 42f, 15f, 0.1f, hex(0x7d9a72), 1.3f)
        }
        for ((x, y, a) in listOf(Triple(690f, 2268f, 0.2f), Triple(730f, 2300f, -0.14f))) k.saved { k.translate(x, y); k.rotate(a); k.ss(hexa(0x0c0301, 0.6f)); k.lw = 9f; k.line(2f, 8f, 172f, 8f); k.ss(hex(0xe0ac68)); k.lw = 7f; k.line(0f, 0f, 160f, 0f); k.fs(hex(0x3a1a12)); k.beginPath(); k.ellipse(168f, 0f, 14f, 8f, 0f, 0f, 7f); k.fill() }
        k.fs(k.rad(560f, 1650f, 560f, 1700f, 0f to hexa(0x0a0304, 0f), 1f to hexa(0x0a0304, 0.68f))); k.fillRect(0f, 0f, SW, SH)
    }

    private fun flame(k: Sk, c: Candle, t: Float) {
        val sway = sinf(t * 1.9f + c.ph) * 0.5f + sinf(t * 4.7f + c.ph * 2f) * 0.3f + sinf(t * 9.1f + c.ph * 3f) * 0.12f
        val h = 158f * (1f + 0.05f * sinf(t * 7.3f + c.ph) + 0.04f * sinf(t * 3.1f + c.ph * 2f))
        val b = 27f
        val x = c.x - 1f
        val y = c.wick + 14f
        fun body(s: Float, hh: Float) = SPath().apply { val dx = sway * 11f; moveTo(x, y); bezTo(x - b * s * 1.25f, y - 8f, x - b * s * 1.15f, y - hh * 0.38f, x - b * s * 0.42f + dx * 0.4f, y - hh * 0.66f); quadTo(x + dx * 0.7f - 3f, y - hh * 0.86f, x + dx, y - hh); quadTo(x + dx * 0.7f + 4f, y - hh * 0.84f, x + b * s * 0.46f + dx * 0.4f, y - hh * 0.64f); bezTo(x + b * s * 1.15f, y - hh * 0.36f, x + b * s * 1.25f, y - 8f, x, y); close() }
        val outer = body(1f, h)
        k.fs(k.lin(0f, y, 0f, y - h, 0f to hexa(0x4a70d8, 0.35f), 0.12f to hexa(0xff8c30, 0.8f), 0.45f to hexa(0xffc454, 1f), 0.8f to hexa(0xffb040, 0.95f), 1f to hexa(0xff8a28, 0.4f))); k.fill(outer)
        k.fs(k.lin(0f, y, 0f, y - h * 0.8f, 0f to hexa(0xffd070, 0.1f), 0.25f to hexa(0xfff0b0, 0.95f), 0.7f to hexa(0xfffce8, 1f), 1f to hexa(0xffe08a, 0.6f))); k.fill(body(0.62f, h * 0.8f))
        k.fs(hexa(0x7a3a14, 0.35f)); k.beginPath(); k.ellipse(x, y - 16f, 7f, 17f, 0f, 0f, 7f); k.fill()
        k.fs(hexa(0x5a86ff, 0.4f)); k.beginPath(); k.moveTo(x - 15f, y - 12f); k.quadTo(x, y + 12f, x + 15f, y - 12f); k.quadTo(x, y - 1f, x - 15f, y - 12f); k.fill()
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(table(), 0f, 0f, SW, SH)
        k.saved {
            k.op = Op.LIGHTER
            for (c in candles) { val f = 1f + 0.06f * sinf(t * 7.3f + c.ph) + 0.05f * sinf(t * 2.3f + c.ph); k.lay(halo, c.x, c.wick - 60f, 560f, 0.3f * f); k.lay(halo, c.x, c.wick - 64f, 190f, 0.6f * f) }
        }
        for (c in candles) flame(k, c, t)
        // a few motes in the warm air
        k.saved { k.op = Op.LIGHTER; for (i in 0 until 14) { val p = fmod(t * 0.02f + i * 0.618f, 1f); k.lay(halo, 180f + (i * 197f) % 760f + sinf(t * 0.3f + i) * 30f, 1700f - p * 800f, 9f, 0.7f * sinf(PIF * p)) } }
    }
}

// ================= Falling blossoms =================
/** A cherry bough reaching over a still morning lake, every blossom painted, petals drifting off and turning as they fall. */
internal class BlossomScene : SketchScene() {
    private class Petal(val x: Float, val y: Float, val z: Float, val ph: Float, val sp: Float, val kind: Int)

    private val petals: List<Petal>
    override val still = 12.3f

    init {
        val r = Rnd(31)
        petals = List(34) { i -> Petal(r.f(), (i * 0.618034f) % 1f, if (i < 4) 1.7f + r.f() * 0.5f else 0.5f + r.f() * 0.6f, r.f() * 6.28f, 0.6f + r.f() * 0.7f, i % 3) }.sortedBy { it.z }
    }

    /** One blossom of five notched petals, [open] from 0.5 (side on) to 1, facing [turn]. */
    private fun bloom(k: Sk, x: Float, y: Float, s: Float, turn: Float, open: Float, tint: Float) = k.saved {
        k.translate(x, y); k.rotate(turn); k.scale(1f, open)
        val base = blend(0xfff4f6, 0xf4a6c0, tint)
        for (i in 0 until 5) k.saved {
            k.rotate(i * TAU / 5f)
            val p = SPath().apply { moveTo(0f, 0f); bezTo(-s * 0.42f, -s * 0.22f, -s * 0.52f, -s * 0.76f, -s * 0.16f, -s * 0.98f); lineTo(0f, -s * 0.86f); lineTo(s * 0.16f, -s * 0.98f); bezTo(s * 0.52f, -s * 0.76f, s * 0.42f, -s * 0.22f, 0f, 0f); close() }
            k.fs(k.rad(0f, 0f, 0f, s, 0f to hex(0xe06a92), 0.28f to blend(base, 0xf08cac, 0.45f), 0.75f to base, 1f to hex(0xffffff))); k.fill(p)
            k.ss(hexa(0xd8809c, 0.4f)); k.lw = max(1f, s * 0.03f); k.stroke(p)
        }
        // stamens
        for (i in 0 until 11) { val a = i * TAU / 11f; val l = s * (0.28f + (i % 3) * 0.07f); k.ss(hexa(0xc04a70, 0.75f)); k.lw = max(1f, s * 0.028f); k.line(0f, 0f, cosf(a) * l, sinf(a) * l); k.fs(hex(0xf6c04c)); k.dot(cosf(a) * l, sinf(a) * l, s * 0.052f) }
        k.fs(hex(0xb83c64)); k.dot(0f, 0f, s * 0.07f)
    }

    private fun bud(k: Sk, x: Float, y: Float, s: Float, a: Float) = k.saved {
        k.translate(x, y); k.rotate(a)
        k.ss(hex(0x7c4a3a)); k.lw = s * 0.12f; k.line(0f, 0f, 0f, s * 0.9f); k.translate(0f, s * 1.2f)
        k.fs(k.lin(0f, -s * 0.5f, 0f, s * 0.6f, 0f to hex(0xc4406c), 1f to hex(0xf8b4c8))); k.beginPath(); k.ellipse(0f, 0f, s * 0.36f, s * 0.52f, 0f, 0f, 7f); k.fill()
        k.fs(hex(0x8a3848)); k.beginPath(); k.ellipse(0f, -s * 0.4f, s * 0.24f, s * 0.2f, 0f, 0f, 7f); k.fill()
    }

    /** A bough through [p] (x, y, half-width) with a lit upper side and a shadowed lower one. */
    private fun bough(k: Sk, p: FloatArray, c: Int) {
        val n = p.size / 3
        for (pass in 0..2) for (i in 0 until n - 1) {
            val steps = max(3, (hypot(p[i * 3 + 3] - p[i * 3], p[i * 3 + 4] - p[i * 3 + 1]) / 4f).toInt())
            for (j in 0..steps) {
                // a smooth curve through the points
                val u = j / steps.toFloat()
                val a = max(0, i - 1) * 3
                val d = min(n - 1, i + 2) * 3
                fun cr(o: Int): Float { val p0 = p[a + o]; val p1 = p[i * 3 + o]; val p2 = p[i * 3 + 3 + o]; val p3 = p[d + o]; return 0.5f * (2 * p1 + (p2 - p0) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u + (3 * p1 - p0 - 3 * p2 + p3) * u * u * u) }
                val x = cr(0)
                val y = cr(1)
                val w = max(1.4f, cr(2)) * (1f + 0.1f * sinf(x * 0.09f + y * 0.05f))
                when (pass) { 0 -> { k.fs(tone(c, 0.62f)); k.dot(x, y + w * 0.16f, w) }; 1 -> { k.fs(hex(c)); k.dot(x, y - w * 0.16f, w * 0.84f) }; else -> { k.fs(hexa(0xe8b8a8, 0.5f)); k.dot(x, y - w * 0.56f, w * 0.26f) } }
            }
        }
    }

    private fun cluster(k: Sk, x: Float, y: Float, n: Int, spread: Float, s: Float, r: Rnd) {
        for (i in 0 until n / 3 + 1) bud(k, x + (r.f() - 0.5f) * spread * 2f, y + r.f() * spread * 0.6f, s * (0.55f + r.f() * 0.2f), (r.f() - 0.5f) * 1.6f)
        for (i in 0 until n) { val a = r.f() * 6.28f; val d = spread * kotlin.math.sqrt(r.f()); bloom(k, x + cosf(a) * d, y + sinf(a) * d * 0.72f, s * (0.8f + r.f() * 0.4f), r.f() * 6.28f, 0.62f + r.f() * 0.38f, r.f()) }
    }

    private fun morning() = cached("morning", SW, SH, 0.6f) { k ->
        val r = Rnd(9)
        k.fs(k.lin(0f, 0f, 0f, 1500f, 0f to hex(0xbcd2ea), 0.35f to hex(0xdcdcee), 0.7f to hex(0xf8dce2), 1f to hex(0xffe9dc))); k.fillRect(0f, 0f, SW, 1500f)
        k.fs(k.rad(330f, 1320f, 0f, 700f, 0f to hexa(0xfff8e4, 0.95f), 0.4f to hexa(0xffe8d4, 0.5f), 1f to hexa(0xffe0d4, 0f))); k.fillRect(0f, 600f, SW, 900f)
        // a snow-topped mountain far off, hills before it
        val m = SPath().apply { moveTo(120f, 1480f); bezTo(360f, 1400f, 520f, 1240f, 640f, 1112f); lineTo(668f, 1100f); lineTo(700f, 1108f); lineTo(724f, 1098f); bezTo(840f, 1230f, 960f, 1380f, 1160f, 1450f); lineTo(1160f, 1500f); lineTo(120f, 1500f); close() }
        k.fs(k.lin(0f, 1100f, 0f, 1490f, 0f to hex(0x9aa8cc), 0.6f to hex(0xc4c2da), 1f to hex(0xf2dce0))); k.fill(m)
        k.saved { k.clip(m); k.fs(hexa(0xffffff, 0.92f)); k.beginPath(); k.moveTo(500f, 1090f); k.lineTo(860f, 1090f); k.lineTo(800f, 1240f); k.lineTo(770f, 1196f); k.lineTo(742f, 1262f); k.lineTo(712f, 1190f); k.lineTo(680f, 1278f); k.lineTo(648f, 1200f); k.lineTo(612f, 1250f); k.lineTo(590f, 1204f); k.lineTo(540f, 1240f); k.fill(); k.fs(k.lin(690f, 0f, 1000f, 0f, 0f to hexa(0x7a86b4, 0f), 1f to hexa(0x7a86b4, 0.4f))); k.fillRect(690f, 1090f, 480f, 420f) }
        for ((i, c) in intArrayOf(0xc6bcd2, 0xa9a6c0).withIndex()) {
            val base = 1450f + i * 34f
            val p = SPath(); p.moveTo(-10f, 1512f); var x = -10f
            while (x <= SW + 10f) { p.lineTo(x, base - (60f - i * 16f) * (0.6f + 0.5f * sinf(x * 0.0056f + i * 2.4f) + 0.16f * sinf(x * 0.021f + i))); x += 9f }
            p.lineTo(SW + 10f, 1512f); p.close(); k.fs(k.lin(0f, base - 90f, 0f, 1512f, 0f to hex(c), 1f to blend(c, 0xfbe6e4, 0.7f))); k.fill(p)
        }
        // the lake
        k.fs(k.lin(0f, 1510f, 0f, SH, 0f to hex(0xfbe4e0), 0.3f to hex(0xdfd4e4), 1f to hex(0x9fb2d0))); k.fillRect(0f, 1510f, SW, SH)
        k.saved { k.beginPath(); k.rect(0f, 1510f, SW, 420f); k.clip(); k.translate(0f, 3020f); k.scale(1f, -1f); k.alpha = 0.2f; k.blurred(9f) { k.fs(hex(0xa9b0d0)); k.fill(m) } }
        k.fs(k.rad(330f, 1540f, 0f, 460f, 0f to hexa(0xfffbee, 0.75f), 1f to hexa(0xfffbee, 0f))); k.fillRect(0f, 1510f, SW, 500f)
        for (i in 0 until 130) { val u = r.f(); val y = 1520f + u * u * 800f; val w = 24f + u * 150f * r.f(); k.fs(hexa(if (r.f() < 0.6f) 0xffffff else 0x8a98c0, 0.1f + r.f() * 0.2f)); k.beginPath(); k.ellipse(r.f() * SW, y, w, 1.4f + u * 3f, 0f, 0f, 7f); k.fill() }
        fogBank(k, 300f, 1500f, 800f, 60f, 0xffffff, 0.7f)
        // blossoms far too near to be sharp
        k.blurred(17f) { for (i in 0 until 26) { val left = i % 2 == 0; bloom(k, if (left) r.f() * 200f - 60f else SW - r.f() * 150f + 60f, if (left) 2060f + r.f() * 330f else 1900f + r.f() * 460f, 74f + r.f() * 26f, r.f() * 6f, 0.8f, 0.4f + r.f() * 0.5f) } }
    }

    private fun boughs() = cached("boughs", SW, 1200f) { k ->
        k.translate(0f, -520f)
        val r = Rnd(77)
        // blossom behind the bough, softer and pinker
        k.blurred(5f) { for (q in HANG) cluster(k, q[0] + 26f, q[1] - 24f, 5, q[2] * 1.15f, 36f, r) }
        val c = 0x5a3a38
        bough(k, floatArrayOf(1130f, 560f, 30f, 960f, 640f, 24f, 820f, 660f, 19f, 660f, 730f, 14f, 500f, 740f, 10f, 350f, 800f, 6f, 210f, 806f, 3f), c)
        bough(k, floatArrayOf(960f, 640f, 15f, 900f, 780f, 11f, 800f, 900f, 8f, 740f, 1010f, 5f, 660f, 1070f, 2.6f), c)
        bough(k, floatArrayOf(660f, 730f, 9f, 570f, 840f, 6f, 460f, 900f, 4f, 380f, 960f, 2f), c)
        bough(k, floatArrayOf(1100f, 780f, 17f, 1010f, 940f, 12f, 960f, 1090f, 8f, 880f, 1210f, 5f, 860f, 1300f, 2.4f), c)
        bough(k, floatArrayOf(820f, 660f, 8f, 720f, 610f, 5f, 610f, 606f, 2.6f), c)
        for (q in HANG) cluster(k, q[0], q[1], q[3].toInt(), q[2], 34f, r)
        // a few young bronze leaves
        for ((x, y, a) in listOf(Triple(560f, 748f, -0.7f), Triple(330f, 812f, 2.7f), Triple(706f, 1040f, 2.2f), Triple(870f, 1240f, 0.6f), Triple(420f, 926f, 2.4f), Triple(620f, 600f, -2.4f))) blade(k, x, y, 74f, 19f, a, hex(0xa8684a), 1.25f)
    }

    private fun petalSprite(i: Int, soft: Boolean) = cached("petal$i$soft", 120f, 120f, if (soft) 0.6f else 1f) { k ->
        fun one() {
            val c = intArrayOf(0xffdce6, 0xfbc0d2, 0xfff2f4)[i]
            val p = SPath().apply { moveTo(60f, 106f); bezTo(20f, 86f, 16f, 34f, 46f, 14f); lineTo(60f, 26f); lineTo(74f, 14f); bezTo(104f, 34f, 100f, 86f, 60f, 106f); close() }
            k.fs(k.lin(0f, 110f, 0f, 14f, 0f to hex(0xf08cac), 0.4f to hex(c), 1f to hex(0xffffff))); k.fill(p)
            k.ss(hexa(0xd8809c, 0.35f)); k.lw = 2f; k.stroke(p); k.line(60f, 98f, 60f, 44f)
        }
        if (soft) k.blurred(7f) { one() } else one()
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(morning(), 0f, 0f, SW, SH)
        // petals already on the water
        for (i in 0 until 26) { val u = (i * 0.618f) % 1f; val y = 1620f + u * u * 640f; val x = fmod((i * 0.7548f % 1f) * 1200f + t * (3f + 5f * u), 1200f) - 60f; k.fs(hexa(0xf6b8cc, 0.8f)); k.beginPath(); k.ellipse(x, y + sinf(t * 0.6f + i) * 3f, 8f + 15f * u, 2.4f + 4.6f * u, sinf(i * 3f) * 0.2f, 0f, 7f); k.fill() }
        k.saved { k.translate(1130f, 560f); k.rotate(sinf(t * 0.42f) * 0.006f); k.translate(-1130f, -560f); k.draw(boughs(), 0f, 520f, SW, 1200f) }
        for (p in petals) {
            val near = p.z > 1.5f
            val y = 640f + fmod(p.y + t * 0.02f * (0.5f + p.z * 0.6f), 1f) * (SH - 520f)
            val sway = sinf(t * 0.8f * p.sp + p.ph)
            val x = fmod(p.x * 1240f - t * 16f * p.z + sway * 60f, 1240f) - 80f
            val tip = 0.42f + 0.58f * abs(cosf(t * 1.1f * p.sp + p.ph))
            val a = min(1f, (y - 620f) / 160f)
            val s = 0.3f * p.z
            k.saved { k.translate(x, y); k.rotate(p.ph + sway * 0.9f + t * 0.2f * p.sp); k.scale(s, s * tip); k.alpha = a * (if (near) 0.8f else 1f); k.draw(petalSprite(p.kind, near), -60f, -60f, 120f, 120f) }
        }
    }

    private companion object {
        /** Where the blossom hangs: x, y, how far it spreads, how many. */
        val HANG = arrayOf(
            floatArrayOf(980f, 600f, 70f, 8f), floatArrayOf(850f, 690f, 66f, 8f), floatArrayOf(735f, 720f, 50f, 6f), floatArrayOf(612f, 606f, 40f, 5f), floatArrayOf(655f, 770f, 44f, 5f), floatArrayOf(520f, 744f, 48f, 6f), floatArrayOf(376f, 800f, 44f, 6f), floatArrayOf(226f, 814f, 40f, 5f),
            floatArrayOf(880f, 850f, 58f, 7f), floatArrayOf(790f, 940f, 50f, 6f), floatArrayOf(670f, 1072f, 44f, 5f), floatArrayOf(470f, 902f, 40f, 5f), floatArrayOf(376f, 970f, 32f, 4f), floatArrayOf(1030f, 930f, 74f, 9f), floatArrayOf(955f, 1090f, 60f, 7f), floatArrayOf(862f, 1290f, 46f, 6f), floatArrayOf(1050f, 780f, 60f, 6f),
        )
    }
}

// ================= Light under the sea =================
/** A reef in clear water: sunbeams swaying down, corals and sea fans, a school of fish turning, and a turtle passing over. */
internal class ReefScene : SketchScene() {
    private class Swim(val x: Float, val y: Float, val s: Float, val ph: Float, val kind: Int)

    private val school: List<Swim>
    private val bubble by lazy { softLight(0xe0fbff) }
    override val still = 12.3f

    init {
        val r = Rnd(15)
        school = List(24) { i -> val a = i * 2.39996f; val d = 52f * kotlin.math.sqrt(i + 0.5f); Swim(cosf(a) * d * 1.4f + (r.f() - 0.5f) * 30f, sinf(a) * d * 0.72f + (r.f() - 0.5f) * 24f, 0.75f + r.f() * 0.45f, r.f() * 6.28f, 0) }
    }

    private fun water() = cached("water", SW, SH, 0.4f) { k ->
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0x8fe6e6), 0.1f to hex(0x3fb8cc), 0.34f to hex(0x1c86b0), 0.66f to hex(0x0f5688), 1f to hex(0x0a3460))); k.fillRect(0f, 0f, SW, SH)
        k.fs(k.rad(600f, -80f, 0f, 1250f, 0f to hexa(0xf4fff4, 0.85f), 0.3f to hexa(0xb8fbf0, 0.4f), 1f to hexa(0x90f0e8, 0f))); k.fillRect(0f, 0f, SW, 1300f)
        // rock and coral far off, only shapes
        val r = Rnd(4)
        for (d in 0..1) k.blurred(if (d == 0) 12f else 7f) {
            k.fs(hex(intArrayOf(0x1a6e98, 0x135a84)[d])); k.beginPath(); k.moveTo(-40f, 2000f)
            var x = -40f
            while (x <= SW + 40f) { val e = abs(x - 540f) / 540f; k.lineTo(x, 1700f + d * 90f - e * e * (430f - d * 110f) - 46f * sinf(x * 0.016f + d * 2f) - 26f * sinf(x * 0.051f + d) - r.f() * 16f); x += 16f }
            k.lineTo(SW + 40f, SH); k.lineTo(-40f, SH); k.closePath(); k.fill()
        }
    }

    private fun mound(k: Sk, x: Float, y: Float, rx: Float, ry: Float, c: Int, r: Rnd) {
        // brain coral: a dome with winding grooves
        val p = SPath().apply { moveTo(x - rx, y); bezTo(x - rx, y - ry * 1.3f, x + rx, y - ry * 1.3f, x + rx, y); close() }
        k.fs(k.rad(x - rx * 0.2f, y - ry * 0.95f, 0f, rx * 1.5f, 0f to tone(c, 1.5f), 0.45f to hex(c), 1f to tone(c, 0.4f))); k.fill(p)
        k.saved {
            k.clip(p); k.cap = Paint.Cap.ROUND
            for (i in 0 until (rx * 0.5f).toInt()) { val a = r.f() * PIF; val d = kotlin.math.sqrt(r.f()); var gx = x + cosf(a) * rx * d; var gy = y - sinf(a) * ry * d; k.ss(hexa(0x1a0a20, 0.2f)); k.lw = 4f; k.beginPath(); k.moveTo(gx, gy); var h = r.f() * 6f; for (q in 0 until 5) { h += (r.f() - 0.5f) * 2.4f; val nx = gx + cosf(h) * 14f; val ny = gy + sinf(h) * 9f; k.quadTo(gx + cosf(h) * 7f, gy + sinf(h) * 5f, nx, ny); gx = nx; gy = ny }; k.stroke(); k.saved { k.translate(0f, 3f); k.ss(hexa(0xffffff, 0.11f)); k.lw = 2f; k.stroke() } }
        }
    }

    /** Branching coral: round-ended fingers forking upward. */
    private fun fingers(k: Sk, x: Float, y: Float, l: Float, w: Float, a: Float, depth: Int, c: Int, r: Rnd) {
        val ex = x + cosf(a) * l
        val ey = y + sinf(a) * l
        k.cap = Paint.Cap.ROUND; k.ss(tone(c, 0.62f)); k.lw = w; k.line(x, y, ex, ey)
        if (depth > 0) for (i in 0 until (if (depth > 2) 3 else 2)) fingers(k, ex, ey, l * (0.66f + r.f() * 0.2f), w * 0.78f, a + (i - (if (depth > 2) 1f else 0.5f)) * 0.75f + (r.f() - 0.5f) * 0.3f, depth - 1, c, r)
        k.ss(hex(c)); k.lw = w * 0.72f; k.line(x - w * 0.1f, y, ex - w * 0.1f, ey); k.ss(hexa(0xffffff, 0.24f)); k.lw = w * 0.2f; k.line(x - w * 0.24f, y, ex - w * 0.24f, ey)
        if (depth == 0) { k.fs(blend(c, 0xffffff, 0.55f)); k.dot(ex, ey, w * 0.4f) }
    }

    /** A sea fan: a flat net of fine branches. */
    private fun fan(k: Sk, x: Float, y: Float, h: Float, lean: Float, c: Int, r: Rnd) {
        k.cap = Paint.Cap.ROUND
        fun br(px: Float, py: Float, l: Float, a: Float, w: Float, d: Int) {
            val ex = px + cosf(a) * l; val ey = py + sinf(a) * l
            k.ss(hexa(tone(c, 0.7f + d * 0.07f), 1f)); k.lw = w; k.line(px, py, ex, ey)
            if (d > 0) { br(ex, ey, l * (0.8f + r.f() * 0.12f), a - 0.24f - r.f() * 0.16f, w * 0.72f, d - 1); br(ex, ey, l * (0.8f + r.f() * 0.12f), a + 0.24f + r.f() * 0.16f, w * 0.72f, d - 1) }
        }
        k.fs(hexa(c, 0.2f)); k.beginPath(); k.ellipse(x + lean * h * 0.55f, y - h * 0.56f, h * 0.46f, h * 0.46f, 0f, 0f, 7f); k.fill()
        br(x, y, h * 0.19f, -PIF / 2f + lean, h * 0.04f, 7)
    }

    private fun tubes(k: Sk, x: Float, y: Float, s: Float, c: Int, r: Rnd) {
        for (i in 0 until 7) {
            val px = x + (i - 3) * 26f * s + r.f() * 8f
            val h = (90f + r.f() * 130f) * s * (1f - abs(i - 3) * 0.1f)
            val w = (17f + r.f() * 7f) * s
            val tx = px + (i - 3) * 8f * s
            k.fs(k.lin(px - w, 0f, px + w, 0f, 0f to tone(c, 1.35f), 0.5f to hex(c), 1f to tone(c, 0.5f))); k.beginPath(); k.moveTo(px - w * 0.8f, y + 10f); k.quadTo(px - w * 0.8f, y - h * 0.5f, tx - w, y - h); k.lineTo(tx + w, y - h); k.quadTo(px + w * 0.8f, y - h * 0.5f, px + w * 0.8f, y + 10f); k.fill()
            k.fs(blend(c, 0xffffff, 0.4f)); k.beginPath(); k.ellipse(tx, y - h, w * 1.06f, w * 0.42f, 0f, 0f, 7f); k.fill(); k.fs(tone(c, 0.3f)); k.beginPath(); k.ellipse(tx, y - h, w * 0.72f, w * 0.26f, 0f, 0f, 7f); k.fill()
        }
    }

    private fun reef() = cached("reef", SW, 1000f) { k ->
        k.translate(0f, -1340f)
        val r = Rnd(52)
        // sand, rippled, falling away into the blue
        k.fs(k.lin(0f, 1880f, 0f, SH, 0f to hex(0x5fa8b0), 0.35f to hex(0x8fb8a4), 1f to hex(0x3a6e80)))
        val sand = SPath().apply { moveTo(-10f, 1960f); bezTo(300f, 1890f, 700f, 1900f, SW + 10f, 1950f); lineTo(SW + 10f, SH + 10f); lineTo(-10f, SH + 10f); close() }
        k.fill(sand)
        k.saved { k.clip(sand); k.cap = Paint.Cap.ROUND; for (i in 0 until 24) { val y = 1950f + i * 18f; k.ss(hexa(if (i % 2 == 0) 0x1f5a70 else 0xe8f0d0, 0.2f)); k.lw = 3f + i * 0.3f; k.beginPath(); for (q in 0..18) { val x = q * 62f - 20f; k.lineTo(x, y + sinf(q * 0.9f + i * 0.7f) * 7f) }; k.stroke() }; k.fs(k.lin(0f, 1890f, 0f, 1990f, 0f to hexa(0x1d6a96, 0.9f), 1f to hexa(0x1d6a96, 0f))); k.fillRect(0f, 1880f, SW, 120f) }
        // rocks on both sides
        for ((side, top) in listOf(0 to 1620f, 1 to 1560f)) {
            k.saved {
                if (side == 1) { k.translate(SW, 0f); k.scale(-1f, 1f) }
                val p = SPath().apply { moveTo(-20f, top); bezTo(70f, top - 40f, 150f, top + 30f, 190f, top + 110f); bezTo(270f, top + 130f, 320f, top + 210f, 330f, top + 300f); bezTo(400f, top + 340f, 430f, top + 420f, 410f, top + 500f); quadTo(200f, top + 580f, -20f, top + 560f); close() }
                k.saved { k.translate(18f, 24f); k.blurred(20f) { k.fs(hexa(0x062038, 0.5f)); k.fill(p) } }
                k.fs(k.lin(0f, top, 0f, top + 540f, 0f to hex(0x4a7a92), 0.4f to hex(0x2c5270), 1f to hex(0x163048))); k.fill(p)
                k.saved { k.clip(p); for (i in 0 until 130) { val x = r.f() * 430f; val y = top + r.f() * 540f; k.fs(hexa(intArrayOf(0x0c2238, 0x7ab0b8, 0x8a5a86, 0x5a9a7c)[(r.f() * 4f).toInt().coerceAtMost(3)], 0.12f + r.f() * 0.14f)); k.beginPath(); k.ellipse(x, y, 8f + r.f() * 30f, 5f + r.f() * 16f, r.f() * 3f, 0f, 7f); k.fill() } }
            }
        }
        fan(k, 150f, 1720f, 330f, -0.14f, 0xb0509a, r); fan(k, 950f, 1660f, 380f, 0.12f, 0xe87a4a, r)
        fingers(k, 300f, 1960f, 62f, 26f, -1.5f, 3, 0xf08a5c, r); mound(k, 110f, 1930f, 130f, 110f, 0x6f8e4e, r); tubes(k, 60f, 2080f, 1.05f, 0x9a5ab0, r)
        tubes(k, 1000f, 1880f, 0.95f, 0xe2a83c, r); mound(k, 830f, 2010f, 120f, 96f, 0xb0587a, r); fingers(k, 960f, 2110f, 70f, 30f, -1.7f, 3, 0x58b8a8, r); mound(k, 1040f, 2170f, 130f, 90f, 0x4f8a9a, r)
        fingers(k, 240f, 2170f, 50f, 22f, -1.45f, 3, 0xe06a8a, r); mound(k, 380f, 2140f, 74f, 52f, 0xc89a4a, r); mound(k, 700f, 2110f, 56f, 40f, 0x7a6ab0, r)
        // a starfish on the sand
        k.saved { k.translate(560f, 2200f); k.scale(1f, 0.6f); k.rotate(0.3f); k.fs(hexa(0x0c3048, 0.4f)); k.dot(6f, 14f, 44f); val s = SPath(); for (i in 0 until 10) { val a = i * PIF / 5f; val d = if (i % 2 == 0) 62f else 22f; if (i == 0) s.moveTo(cosf(a) * d, sinf(a) * d) else s.lineTo(cosf(a) * d, sinf(a) * d) }; s.close(); k.join = Paint.Join.ROUND; k.ss(hex(0xe0703c)); k.lw = 16f; k.fs(hex(0xe0703c)); k.fill(s); k.stroke(s); k.fs(hexa(0xffd8a8, 0.8f)); for (i in 0 until 5) for (q in 1..4) { val a = i * TAU / 5f; k.dot(cosf(a) * q * 13f, sinf(a) * q * 13f, 3.4f) } }
        k.fs(k.lin(0f, 2060f, 0f, SH, 0f to hexa(0x062844, 0f), 1f to hexa(0x062844, 0.6f))); k.fillRect(0f, 2060f, SW, 300f)
    }

    /** Broad ribbons of kelp, one drawn each frame with the swell running up it. */
    private fun kelp(k: Sk, x: Float, y: Float, h: Float, w: Float, c: Int, t: Float) {
        val n = 26
        fun cx(u: Float) = x + sinf(t * 0.55f + u * 3.4f + x) * u * 46f + sinf(t * 0.27f + x) * u * 30f
        k.cap = Paint.Cap.ROUND; k.ss(tone(c, 0.7f)); k.lw = w * 0.22f; k.beginPath(); for (i in 0..n) { val u = i / n.toFloat(); k.lineTo(cx(u), y - h * u) }; k.stroke()
        for (i in 2..n) {
            val u = i / n.toFloat()
            val s = if (i % 2 == 0) 1f else -1f
            val l = w * (2.7f - 1.5f * u)
            val a = -PIF / 2f + s * (0.75f + 0.16f * sinf(t * 0.8f + i * 0.5f + x))
            blade(k, cx(u), y - h * u, l, l * 0.2f, a, tone(c, 0.8f + 0.5f * u), 1.35f)
        }
    }

    private fun fish(k: Sk, s: Float, wag: Float, a: Int, b: Int, stripe: Int) = k.saved {
        k.scale(s, s)
        k.fs(hex(b)); k.beginPath(); k.moveTo(-26f, 0f); k.quadTo(-44f, -6f + wag * 3f, -58f, -24f + wag * 9f); k.quadTo(-48f, wag * 6f, -58f, 24f + wag * 9f); k.quadTo(-44f, 6f + wag * 3f, -26f, 0f); k.fill()
        k.beginPath(); k.moveTo(14f, -16f); k.quadTo(-6f, -36f, -26f, -22f); k.lineTo(-20f, -8f); k.fill(); k.beginPath(); k.moveTo(6f, 16f); k.quadTo(-6f, 32f, -20f, 22f); k.lineTo(-16f, 8f); k.fill()
        val p = SPath().apply { moveTo(44f, 2f); bezTo(28f, -26f, -10f, -26f, -32f, -3f); lineTo(-32f, 3f); bezTo(-10f, 25f, 28f, 24f, 44f, 2f); close() }
        k.fs(k.lin(0f, -22f, 0f, 22f, 0f to tone(a, 0.86f), 0.4f to hex(a), 1f to blend(a, 0xffffff, 0.6f))); k.fill(p)
        k.saved { k.clip(p); k.fs(hexa(stripe, 0.9f)); k.beginPath(); k.moveTo(20f, -30f); k.quadTo(14f, 0f, 20f, 30f); k.lineTo(12f, 30f); k.quadTo(6f, 0f, 12f, -30f); k.fill(); k.beginPath(); k.moveTo(-6f, -30f); k.quadTo(-12f, 0f, -6f, 30f); k.lineTo(-13f, 30f); k.quadTo(-19f, 0f, -13f, -30f); k.fill() }
        k.fs(hex(0xffffff)); k.dot(31f, -4f, 4.6f); k.fs(hex(0x101820)); k.dot(32f, -4f, 2.9f)
        k.fs(hexa(b, 0.9f)); k.beginPath(); k.moveTo(8f, 4f); k.quadTo(-6f, 6f, -8f, 16f + wag * 3f); k.quadTo(4f, 14f, 8f, 4f); k.fill()
    }

    /** The turtle's shell and head, seen from below and to one side; its flippers are drawn moving. */
    private fun shell() = cached("shell", 440f, 300f) { k ->
        k.translate(210f, 150f)
        // head
        k.fs(k.lin(0f, -40f, 0f, 40f, 0f to hex(0x9ac08a), 1f to hex(0x4a7a62))); k.beginPath(); k.moveTo(130f, -20f); k.bezTo(160f, -42f, 210f, -40f, 218f, -14f); k.quadTo(222f, 6f, 200f, 16f); k.quadTo(160f, 28f, 128f, 24f); k.fill()
        k.fs(hexa(0x2c5444, 0.5f)); for (q in arrayOf(floatArrayOf(170f, -20f, 9f), floatArrayOf(186f, -26f, 7f), floatArrayOf(160f, -4f, 8f), floatArrayOf(178f, 0f, 6f), floatArrayOf(148f, 10f, 7f))) k.dot(q[0], q[1], q[2])
        k.fs(hex(0x0c1c20)); k.dot(198f, -14f, 5.4f); k.fs(hex(0xffffff)); k.dot(200f, -16f, 1.8f)
        k.ss(hexa(0x1c3c34, 0.7f)); k.lw = 2.4f; k.beginPath(); k.moveTo(218f, -2f); k.quadTo(202f, 6f, 190f, 2f); k.stroke()
        val p = SPath().apply { moveTo(150f, 4f); bezTo(130f, -90f, 10f, -112f, -80f, -70f); bezTo(-130f, -46f, -160f, -8f, -178f, 26f); bezTo(-120f, 60f, 90f, 66f, 150f, 4f); close() }
        k.fs(hex(0xe6dca8)); k.beginPath(); k.moveTo(146f, 8f); k.bezTo(80f, 84f, -110f, 82f, -174f, 26f); k.fill()
        k.fs(k.rad(10f, -80f, 0f, 220f, 0f to hex(0xc89a58), 0.5f to hex(0x7a5a34), 1f to hex(0x34382c))); k.fill(p)
        k.saved {
            k.clip(p); k.join = Paint.Join.ROUND
            val pl = arrayOf(floatArrayOf(-100f, -26f, 32f), floatArrayOf(-40f, -46f, 38f), floatArrayOf(30f, -50f, 38f), floatArrayOf(92f, -26f, 32f), floatArrayOf(-74f, 22f, 34f), floatArrayOf(0f, 16f, 40f), floatArrayOf(74f, 22f, 34f), floatArrayOf(-140f, 14f, 26f))
            for (q in pl) { val h = SPath(); for (i in 0..5) { val a = i * PIF / 3f + 0.2f; val x = q[0] + cosf(a) * q[2] * 1.1f; val y = q[1] + sinf(a) * q[2] * 0.86f; if (i == 0) h.moveTo(x, y) else h.lineTo(x, y) }; h.close(); k.fs(k.rad(q[0] - 6f, q[1] - 10f, 0f, q[2] * 1.2f, 0f to hexa(0xe0b46c, 0.85f), 1f to hexa(0x5a3c20, 0.85f))); k.fill(h); k.ss(hexa(0xf0e0a8, 0.65f)); k.lw = 4f; k.stroke(h) }
            k.fs(k.lin(0f, -100f, 0f, 60f, 0f to hexa(0xe8fff4, 0.3f), 0.5f to hexa(0xe8fff4, 0f), 1f to hexa(0x06283c, 0.55f))); k.fillRect(-200f, -120f, 400f, 220f)
        }
        k.ss(hexa(0xeaf8d8, 0.55f)); k.lw = 4f; k.beginPath(); k.moveTo(146f, -6f); k.bezTo(126f, -90f, 10f, -112f, -80f, -70f); k.stroke()
    }

    private fun flipper(k: Sk, x: Float, y: Float, l: Float, w: Float, a: Float, far: Boolean) = k.saved {
        k.translate(x, y); k.rotate(a)
        val p = SPath().apply { moveTo(-w * 0.5f, 0f); bezTo(-w * 0.9f, l * 0.35f, -w * 0.8f, l * 0.75f, -w * 0.2f, l); bezTo(w * 0.3f, l * 0.8f, w * 0.7f, l * 0.4f, w * 0.5f, 0f); close() }
        k.fs(k.lin(-w, 0f, w, 0f, 0f to hex(if (far) 0x3a6a62 else 0x8ab888), 1f to hex(if (far) 0x28505a else 0x3e6e5c))); k.fill(p)
        k.saved { k.clip(p); k.fs(hexa(0x1e4840, 0.4f)); for (i in 0 until 14) k.dot(((i * 37) % 60 - 30) / 60f * w, l * (0.08f + i * 0.066f), 5.5f - i * 0.18f) }
    }

    override fun draw(k: Sk, t: Float) {
        k.draw(water(), 0f, 0f, SW, SH)
        // the surface: bright moving threads
        k.saved {
            k.op = Op.LIGHTER; k.cap = Paint.Cap.ROUND
            for (i in 0 until 9) { val y = 14f + i * i * 2.7f + i * 7f; k.ss(hexa(0xe8fffa, 0.34f - i * 0.032f)); k.lw = 5f - i * 0.3f; k.beginPath(); for (q in 0..22) { val x = q * 52f - 30f; k.lineTo(x, y + sinf(q * 0.8f + t * (0.8f + i * 0.05f) + i * 2f) * (4f + i) + sinf(q * 0.31f - t * 0.5f + i) * (5f + i)) }; k.stroke() }
            // sunbeams from one place above, each swaying
            for (i in 0 until 8) {
                val a0 = 1.02f + i * 0.155f + 0.03f * sinf(t * 0.16f + i * 1.7f)
                val w = 0.028f + 0.014f * sinf(i * 2.3f + t * 0.1f)
                val a = 0.13f + 0.06f * sinf(t * 0.37f + i * 1.3f)
                val ox = 640f; val oy = -520f; val l = 2500f
                k.fs(k.rad(ox, oy, 0f, l, 0.2f to hexa(0xd8fff4, a), 0.55f to hexa(0xa8f0f0, a * 0.55f), 1f to hexa(0x90e0f0, 0f)))
                k.beginPath(); k.moveTo(ox, oy); k.lineTo(ox + cosf(a0 - w) * l, oy + sinf(a0 - w) * l); k.lineTo(ox + cosf(a0 + w) * l, oy + sinf(a0 + w) * l); k.fill()
            }
        }
        kelp(k, 70f, 1800f, 920f, 34f, 0x2f7a68, t); kelp(k, 1010f, 1740f, 760f, 32f, 0x2f7a68, t); kelp(k, 160f, 1860f, 640f, 38f, 0x4a9460, t)
        // the turtle rows across, taking a couple of minutes
        k.saved {
            val u = fmod(t / 130f + 0.34f, 1f)
            val st = sinf(t * 0.9f)
            k.translate(lerp(-330f, SW + 330f, u), 860f - 90f * sinf(u * PIF) + st * 8f); k.rotate(-0.1f + st * 0.03f); k.scale(0.94f)
            flipper(k, 78f, 6f, 170f, 40f, 0.72f + st * 0.42f, true); flipper(k, -118f, 22f, 84f, 28f, 0.9f - st * 0.24f, true)
            k.draw(shell(), -210f, -150f, 440f, 300f)
            flipper(k, 84f, 20f, 214f, 50f, 0.5f - st * 0.5f, false); flipper(k, -112f, 34f, 96f, 34f, 0.7f + st * 0.26f, false)
        }
        // a school turning together
        k.saved {
            val u = fmod(t / 75f + 0.2f, 1f)
            val turn = sinf(t * 0.12f) * 0.12f
            k.translate(lerp(SW + 420f, -420f, u), 1610f + sinf(t * 0.2f) * 40f)
            for (f in school) { val stir = sinf(t * 0.7f + f.ph); k.saved { k.translate(f.x + stir * 9f, f.y + cosf(t * 0.6f + f.ph) * 8f); k.rotate(turn); k.scale(-1f, 1f); fish(k, 0.72f * f.s, sinf(t * 6f + f.ph), 0xffc23c, 0xf08a2c, 0x2c4a8a) } }
        }
        k.draw(reef(), 0f, 1340f, SW, 1000f)
        // two of the reef's own, close to home
        for (i in 0..1) { val x = (if (i == 0) 420f else 700f) + sinf(t * 0.22f + i * 2f) * 90f; val dir = if (cosf(t * 0.22f + i * 2f) > 0f) 1f else -1f; k.saved { k.translate(x, 1960f + i * 60f + sinf(t * 0.5f + i) * 16f); k.scale(dir, 1f); fish(k, 0.9f, sinf(t * 7f + i), if (i == 0) 0xff7a3c else 0x5a8cf0, if (i == 0) 0xd84a20 else 0xf6d24c, 0xffffff) } }
        kelp(k, 1040f, 2330f, 700f, 46f, 0x1c5a50, t + 3f); kelp(k, 30f, 2350f, 560f, 48f, 0x1c5a50, t + 7f)
        // bubbles climbing, specks hanging in the light
        for (i in 0 until 16) {
            val p = fmod(t * (0.03f + (i % 4) * 0.008f) + i * 0.618f, 1f)
            val x = (if (i % 2 == 0) 330f else 860f) + sinf(p * 14f + i) * 16f + (i % 5) * 12f
            val y = 1940f - p * 1500f
            val s = (4f + (i % 4) * 2.4f) * (0.7f + p * 0.6f)
            val a = min(1f, (1f - p) * 5f) * min(1f, p * 8f)
            k.ss(hexa(0xe8ffff, 0.7f * a)); k.lw = 1.8f; k.beginPath(); k.arc(x, y, s, 0f, 7f); k.stroke(); k.fs(hexa(0xffffff, 0.85f * a)); k.dot(x - s * 0.35f, y - s * 0.35f, s * 0.24f)
        }
        k.saved { k.op = Op.LIGHTER; for (i in 0 until 40) { val u = (i * 0.618f) % 1f; k.lay(bubble, (i * 0.7548f % 1f) * SW + sinf(t * 0.3f + i) * 14f, fmod(u * SH + t * 5f, SH), 5f + (i % 3) * 3f, 0.4f) } }
    }
}

// ---- misty mountains ---------------------------------------------------------------------------------------------

/** First light over seven ranges, each paler than the one before it, with mist lying in the valleys and pines close by. */
internal class MistyMountainsScene : SketchScene() {
    override val still = 9f

    private val sx = 700f
    private val sy = 790f

    /** A range: ragged peaks along a line at [base], [amp] high; broken into finer and finer crags. */
    private fun range(base: Float, amp: Float, seed: Int, f: Float) = SPath().apply {
        val r = Rnd(seed)
        val n = 6
        val ph = FloatArray(n) { r.f() * 6.28f }
        moveTo(-20f, base + 700f)
        var x = -20f
        while (x <= SW + 20f) {
            var y = 0f
            var a = 1f
            var q = f
            for (o in 0 until n) { y += a * (1f - 2f * abs(sinf(x * q * 0.0031f + ph[o]))); a *= 0.46f; q *= 2.17f }
            lineTo(x, base - amp * (0.5f + 0.5f * y)); x += 5f
        }
        lineTo(SW + 20f, base + 700f); close()
    }

    private fun back() = cached("back", SW, SH) { k ->
        k.fs(k.lin(0f, 0f, 0f, 1200f, 0f to hex(0x5f7fae), 0.3f to hex(0x9aa9cc), 0.55f to hex(0xe3bfc4), 0.72f to hex(0xf8cfae), 1f to hex(0xfde6c4))); k.fillRect(0f, 0f, SW, SH)
        // thin cloud, lit from below
        val r = Rnd(12)
        for (i in 0 until 16) { val y = 480f + r.f() * 260f; softOval(k, r.f() * SW, y, 160f + r.f() * 300f, 5f + r.f() * 13f, if (r.f() < 0.6f) 0xffe0cc else 0xd8a8b8, 0.22f + r.f() * 0.25f) }
        glowAt(k, sx, sy, 520f, 0xffdca0, 0.55f); glowAt(k, sx, sy, 190f, 0xfff0c8, 0.6f)
        k.fs(k.rad(sx, sy, 0f, 62f, 0f to hex(0xfffbea), 0.86f to hex(0xfff0c4), 1f to hexa(0xffe8b0, 0f))); k.dot(sx, sy, 62f)
    }

    private fun ridge(i: Int) = cached("ridge$i", SW, 900f) { k ->
        val g = R[i]
        k.translate(0f, -(g[0] - 320f))
        val p = range(g[0], g[1], g[2].toInt(), g[3])
        val c = hex(COL[i])
        // the crest catches the light; the foot is lost in the mist
        k.fs(k.lin(0f, g[0] - g[1], 0f, g[0] + 260f, 0f to blend(c, hex(0xffd9b8), 0.16f), 0.35f to c, 1f to blend(c, hex(0xf4e2da), 0.62f - i * 0.05f))); k.fill(p)
        k.saved {
            k.clip(p); k.fs(k.rad(sx, sy, 100f, 900f, 0f to hexa(0xffdca8, 0.42f - i * 0.05f), 1f to hexa(0xffdca8, 0f))); k.fillRect(0f, g[0] - 330f, SW, 700f)
        }
    }

    /** A fir: drooping tiers either side of a thin trunk. */
    private fun fir(k: Sk, x: Float, y: Float, h: Float, c: Int, r: Rnd) {
        k.fs(tone(c, 0.7f)); k.beginPath(); k.moveTo(x - h * 0.014f, y); k.lineTo(x, y - h); k.lineTo(x + h * 0.014f, y); k.fill()
        val n = 15
        for (j in 0 until n) {
            val u = j / (n - 1f)
            val yy = y - h * (0.1f + 0.86f * u)
            for (s in intArrayOf(-1, 1)) {
                val w = h * (0.21f * (1f - u) + 0.012f) * (0.75f + r.f() * 0.45f)
                val d = h * 0.055f
                k.fs(if (s < 0) tone(c, 0.86f) else c); k.beginPath(); k.moveTo(x, yy - d * 1.2f); k.quadTo(x + s * w * 0.5f, yy - d * 0.6f, x + s * w, yy + d * 0.8f)
                k.lineTo(x + s * w * 0.72f, yy + d * 0.4f); k.lineTo(x + s * w * 0.6f, yy + d); k.lineTo(x + s * w * 0.38f, yy + d * 0.35f); k.lineTo(x + s * w * 0.2f, yy + d * 0.7f); k.lineTo(x, yy + d * 0.2f); k.closePath(); k.fill()
            }
        }
    }

    private fun near() = cached("near", SW, 1000f) { k ->
        k.translate(0f, -1340f)
        val r = Rnd(77)
        fun hill(b: Float, a: Float, ph: Float, x: Float) = b - a * sinf(x * 0.0042f + ph) - a * 0.3f * sinf(x * 0.013f + ph)
        for ((l, c) in listOf(0 to 0x5b6484, 1 to 0x39435f, 2 to 0x1d2539)) {
            val b = floatArrayOf(1740f, 1935f, 2170f)[l]; val a = floatArrayOf(60f, 80f, 66f)[l]; val ph = floatArrayOf(0.4f, 2.7f, 5.1f)[l]
            val col = hex(c)
            var x = -30f
            while (x < SW + 40f) { fir(k, x, hill(b, a, ph, x) + 14f, floatArrayOf(110f, 190f, 330f)[l] * (0.6f + r.f() * 0.6f) * (if (l == 2) 0.55f + 0.6f * abs(x / 540f - 1f) else 1f), blend(col, hex(0x8a80a0), r.f() * 0.16f), r); x += floatArrayOf(24f, 44f, 78f)[l] * (0.6f + r.f() * 0.8f) }
            k.fs(k.lin(0f, b - a, 0f, b + 240f, 0f to col, 1f to if (l < 2) blend(col, hex(0xe8dce4), 0.5f) else tone(col, 0.6f))); k.beginPath(); k.moveTo(-10f, SH + 10f); x = -10f; while (x <= SW + 20f) { k.lineTo(x, hill(b, a, ph, x)); x += 12f }; k.lineTo(SW + 20f, SH + 10f); k.fill()
            if (l < 2) for (i in 0 until 7) fogBank(k, r.f() * SW, b + 130f + r.f() * 40f, 380f, 70f, 0xefe2e6, 0.4f)
        }
    }

    private fun mist() = cached("mist", 1400f, 200f, 0.4f) { k -> val r = Rnd(9); for (i in 0 until 26) { val u = r.f(); fogBank(k, 330f + u * 740f, 100f + (r.f() - 0.5f) * 60f, 150f + r.f() * 170f, 26f + r.f() * 28f, 0xfff2ea, 0.2f) } }

    override fun draw(k: Sk, t: Float) {
        k.draw(back(), 0f, 0f, SW, SH)
        val m = mist()
        for (i in R.indices) {
            k.draw(ridge(i), 0f, R[i][0] - 320f, SW, 900f)
            // mist in the valley below this range, sliding one way or the other
            val d = if (i % 2 == 0) 1f else -1f
            for (q in 0 until 2) { val x = fmod(d * t * (5f + i * 2.5f) + i * 530f + q * 1240f, 2480f) - 1400f; k.alpha = 0.95f; k.draw(m, x, R[i][0] + 40f + i * 8f, 1400f, 190f + i * 14f) }
            k.alpha = 1f
        }
        // a few birds, far off
        k.ss(hexa(0x3c3746, 0.75f)); k.lw = 3f; k.cap = Paint.Cap.ROUND
        for (i in 0 until 5) { val x = fmod(t * (12f + i % 3) + i * 47f + 90f, SW + 300f) - 150f; val y = 640f + (i * 37 % 60) + sinf(t * 0.5f + i) * 8f; val f = sinf(t * 4f + i * 1.7f) * 5f; k.beginPath(); k.moveTo(x - 13f, y - f); k.quadTo(x - 5f, y - 5f, x, y); k.quadTo(x + 5f, y - 5f, x + 13f, y - f); k.stroke() }
        k.draw(near(), 0f, 1340f, SW, 1000f)
    }

    private companion object {
        /** Each range: the line it stands on, its height, its seed and how close its peaks are. */
        val R = arrayOf(floatArrayOf(960f, 190f, 3f, 0.8f), floatArrayOf(1090f, 210f, 11f, 1f), floatArrayOf(1240f, 200f, 6f, 1.15f), floatArrayOf(1400f, 190f, 21f, 1.3f), floatArrayOf(1580f, 170f, 15f, 1.5f))
        val COL = intArrayOf(0xc3aebe, 0xa898b4, 0x8b84a8, 0x737598, 0x5e678a)
    }
}
