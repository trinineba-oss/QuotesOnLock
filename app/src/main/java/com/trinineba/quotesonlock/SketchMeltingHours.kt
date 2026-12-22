package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * "Melting hours": an original surreal desert in the long light of a low sun, finished smooth like an old oil. A great
 * silver clock hangs over a bare branch like warm wax and drips; a gold one slumps off a stone block; a pocket watch
 * has run into a puddle on the sand. Now and then the hands spin backwards. An elephant on impossibly long legs crosses
 * the plain, a floating stone opens a drawer and lets a small cloud go, and sand runs up the hourglass.
 */
internal class MeltingHoursScene : SketchScene() {
    override val still = 9f

    private val hz = 1232f

    // ---- the soft clocks ---------------------------------------------------------------------------------------------

    /** A clock's dial, its folds of light and shade, and the picture of the two with the hands between. */
    private inner class Clock(val name: String, val rimLight: Int, val rim: Int, val rimDark: Int, val enamel: Int, val enamelDark: Int, val roman: Boolean, val fold: Float, val bent: Float, val lobes: FloatArray) {
        val size = if (name == "bronze") 250 else 420
        private var bmp: Bitmap? = null
        private var sk: Sk? = null

        private fun face(): Layer = cached("$name-face", 2.2f, 2.2f, size / 2.2f) { k ->
            k.translate(1.1f, 1.1f)
            // the case, a rounded band of metal
            for (i in 0 until 14) { val u = i / 13f; val c = if (u < 0.45f) blend(rimDark, rimLight, u / 0.45f) else blend(rimLight, rimDark, (u - 0.45f) / 0.55f); k.fs(c); k.dot(0f, 0f, 1f - u * 0.15f) }
            k.ss(withA(rim, 0.5f)); k.lw = 0.012f; k.beginPath(); k.arc(0f, 0f, 0.95f, 0f, TAU); k.stroke()
            k.fs(tone(rimDark, 0.6f)); k.dot(0f, 0f, 0.855f)
            k.fs(k.rad(-0.2f, -0.3f, 0f, 1.2f, 0f to tone(enamel, 1.04f), 0.55f to enamel, 1f to enamelDark)); k.dot(0f, 0f, 0.84f)
            val ink = hex(0x2c2018)
            for (i in 0 until 60) {
                val a = i * TAU / 60f
                val five = i % 5 == 0
                k.ss(withA(ink, if (five) 0.95f else 0.6f)); k.lw = if (five) 0.022f else 0.009f
                k.line(sinf(a) * 0.79f, -cosf(a) * 0.79f, sinf(a) * (if (five) 0.715f else 0.75f), -cosf(a) * (if (five) 0.715f else 0.75f))
            }
            k.ss(withA(ink, 0.45f)); k.lw = 0.007f; for (r in floatArrayOf(0.8f, 0.36f)) { k.beginPath(); k.arc(0f, 0f, r, 0f, TAU); k.stroke() }
            val numerals = if (roman) listOf("XII", "I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI") else listOf("12", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")
            // written large and scaled down, since type this small has no detail of its own
            numerals.forEachIndexed { i, n ->
                val a = i * TAU / 12f
                k.saved {
                    if (roman) k.rotate(a) else k.translate(sinf(a) * 0.575f, -cosf(a) * 0.575f + 0.075f)
                    if (roman) k.translate(0f, -0.5f)
                    k.scale(0.01f); k.fs(ink); k.text(n, 0f, 0f, if (roman) 16.5f else 23f, style = Typeface.BOLD)
                }
            }
        }

        /** The folds: painted on the dial itself, so they bend with it. */
        private fun folds(): Layer = cached("$name-folds", 2.2f, 2.2f, size / 2.2f) { k ->
            k.translate(1.1f, 1.1f)
            val y0 = fold
            fun fade(c: Int, a: Float) = k.lin(0f, y0 + 0.04f, 0f, 1f, 0f to withA(c, 0f), 0.3f to withA(c, a * 0.7f), 1f to withA(c, a))
            k.blurred(0.06f) {
                // hollows either side of the long tongue, and light along its swell
                for (l in lobes.indices step 2) {
                    val u = lobes[l]
                    val w = lobes[l + 1]
                    k.fs(fade(hex(0x281408), 0.5f)); k.beginPath(); k.moveTo(u + w * 0.9f, y0); k.quadTo(u + w * 0.62f, 0.4f, u + w * 0.5f, 1.05f); k.lineTo(u + w * 0.95f, 1.05f); k.quadTo(u + w * 1.05f, 0.4f, u + w * 1.12f, y0); k.fill()
                    k.fs(fade(hex(0xfffaf0), 0.62f)); k.beginPath(); k.moveTo(u - w * 0.5f, y0); k.quadTo(u - w * 0.42f, 0.4f, u - w * 0.3f, 1.05f); k.lineTo(u - w * 0.02f, 1.05f); k.quadTo(u - w * 0.12f, 0.4f, u - w * 0.14f, y0); k.fill()
                }
                k.fs(k.lin(-1f, 0f, 1f, 0f, 0f to rgba(40, 20, 8, 0f), 0.55f to rgba(40, 20, 8, 0f), 1f to rgba(40, 20, 8, .5f))); k.fillRect(-1.1f, y0, 2.2f, 1.6f)
            }
            // the bend: a bright shoulder, and shade just under it
            if (bent > 0f) k.fs(k.lin(0f, y0 - 0.2f, 0f, y0 + 0.3f, 0f to rgba(255, 252, 240, 0f), 0.36f to rgba(255, 252, 240, bent), 0.52f to rgba(255, 252, 240, .1f), 0.66f to rgba(50, 26, 10, .26f), 1f to rgba(50, 26, 10, 0f)))
            if (bent > 0f) k.fillRect(-1.1f, y0 - 0.2f, 2.2f, 0.5f)
        }

        /** Just the shape of it, for its thickness and its shadow. */
        fun solid(c: Int, key: String): Bitmap = cached("$name-$key", 2.2f, 2.2f, 100f) { k -> k.fs(c); k.dot(1.1f, 1.1f, 1f) }.bmp

        fun picture(hourA: Float, minA: Float): Bitmap {
            val f = face()
            val g = folds()
            // the scene may be drawn small for a preview and then full size, so the picture follows the dial's own size
            val b = bmp?.takeIf { it.width == f.bmp.width && it.height == f.bmp.height } ?: Bitmap.createBitmap(f.bmp.width, f.bmp.height, Bitmap.Config.ARGB_8888).also { bmp = it; sk = Sk(Canvas(it), it) }
            val k = sk ?: return b
            b.eraseColor(0)
            k.cv.drawBitmap(f.bmp, 0f, 0f, null)
            k.saved {
                k.scale(b.width / 2.2f); k.translate(1.1f, 1.1f)
                hand(k, hourA, 0.46f, 0.052f); hand(k, minA, 0.7f, 0.036f)
                k.fs(rimDark); k.dot(0f, 0f, 0.062f); k.fs(rimLight); k.dot(-0.01f, -0.012f, 0.04f)
            }
            // the folds only where there is clock
            k.cv.drawBitmap(g.bmp, 0f, 0f, atop)
            return b
        }

        private fun hand(k: Sk, a: Float, l: Float, w: Float) = k.saved {
            k.rotate(a); k.fs(hex(0x1e1610))
            // a leaf-shaped hand with a counterweight
            k.beginPath(); k.moveTo(-w * 0.3f, 0.14f); k.lineTo(-w * 0.35f, -l * 0.4f); k.quadTo(-w * 1.25f, -l * 0.62f, 0f, -l); k.quadTo(w * 1.25f, -l * 0.62f, w * 0.35f, -l * 0.4f); k.lineTo(w * 0.3f, 0.14f); k.fill(); k.dot(0f, 0.15f, w * 0.8f)
        }
    }

    private val atop = Paint().apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP) }

    private val silver = Clock("silver", hex(0xf4f3ec), hex(0xb9bcb8), hex(0x6d7478), hex(0xf3e8cf), hex(0xc9b48c), true, -0.42f, 0.7f, floatArrayOf(-0.1f, 0.56f, 0.66f, 0.26f))
    private val gold = Clock("gold", hex(0xffe9a8), hex(0xd9a441), hex(0x8a5716), hex(0xc4e2e6), hex(0x7fafbd), false, -0.1f, 0.5f, floatArrayOf(-0.3f, 0.46f, 0.46f, 0.3f))
    private val bronze = Clock("bronze", hex(0xf2c495), hex(0xb87440), hex(0x6a3a1c), hex(0xf0e0c0), hex(0xc8a878), true, 0.1f, 0f, floatArrayOf(0.1f, 0.5f))

    /** A sheet of [N] x [N] patches laid through a bending [map] from the dial's -1..1 to the scene. */
    private val verts = FloatArray((N + 1) * (N + 1) * 2)
    private val moved = FloatArray(verts.size)
    private val sheet = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private inline fun bend(map: (Float, Float, FloatArray) -> Unit) {
        val p = FloatArray(2)
        var o = 0
        for (j in 0..N) for (i in 0..N) { map((i * 2f / N - 1f) * 1.1f, (j * 2f / N - 1f) * 1.1f, p); verts[o++] = p[0]; verts[o++] = p[1] }
    }
    private fun lay(k: Sk, b: Bitmap, dx: Float = 0f, dy: Float = 0f) {
        for (i in verts.indices) moved[i] = verts[i] + if (i % 2 == 0) dx else dy
        k.cv.drawBitmapMesh(b, N, N, moved, 0, null, 0, sheet)
    }

    /** Now and then the hands spin backwards for a moment; a new quote sends them spinning round twice. */
    private fun back(t: Float) = -TAU * sstep(0f, 1f, (fmod(t, 26f) - 20f) / 3.5f) + 2f * TAU * wakeRamp(waking, 0.05f, 2.4f)

    // ---- the painted world -------------------------------------------------------------------------------------------

    private fun world(k: Sk) {
        val r = Rnd(41)
        k.fs(k.lin(0f, 0f, 0f, hz, 0f to hex(0x0f2c44), 0.22f to hex(0x1d4f68), 0.48f to hex(0x4f8f98), 0.7f to hex(0xa5bfa6), 0.86f to hex(0xecd79a), 1f to hex(0xfbe3a0))); k.fillRect(0f, 0f, SW, hz + 4f)
        k.saved { k.op = Op.SCREEN; glow(k, -40f, hz - 30f, 900f, rgb(255, 190, 110), 0.6f); glow(k, 60f, hz - 20f, 420f, rgb(255, 236, 180), 0.5f) }
        // the finest streaks of high cloud
        k.blurred(7f) { for (i in 0 until 46) { val y = 560f + r.f() * 620f; val u = (y - 560f) / 620f; k.fs(if (r.f() < 0.65f) rgba(255, 236, 200, 0.05f + u * 0.14f) else rgba(120, 110, 130, 0.05f + u * 0.1f)); ell(k, r.f() * SW, y, 120f + r.f() * 300f, 2f + r.f() * 6f, -0.02f) } }
        // a pale moon, out in daylight
        k.fs(rgba(250, 244, 226, .62f)); k.dot(905f, 628f, 34f); k.blurred(5f) { k.fs(rgba(74, 138, 150, .7f)); k.dot(920f, 618f, 31f) }
        // the sea: a strip of still water, and an arch of rock standing in it
        k.fs(k.lin(0f, hz - 46f, 0f, hz + 12f, 0f to hex(0x9fc0b4), 0.5f to hex(0x6fa3a8), 1f to hex(0xcfd2a6))); k.fillRect(0f, hz - 46f, SW, 60f)
        for (side in 0..1) k.saved {
            if (side == 1) { k.translate(0f, hz - 40f); k.scale(1f, -0.45f); k.translate(0f, 40f - hz); k.alpha = 0.4f }
            arch(k)
        }
        k.ss(rgba(255, 250, 220, .5f)); k.lw = 1.4f; for (i in 0 until 26) { val x = r.f() * SW; val y = hz - 40f + r.f() * 44f; k.line(x, y, x + 20f + r.f() * 70f, y) }
        // the plain
        k.fs(k.lin(0f, hz, 0f, SH, 0f to hex(0xeccb86), 0.08f to hex(0xdcae66), 0.3f to hex(0xbf8444), 0.62f to hex(0x85502a), 1f to hex(0x371c12)))
        k.beginPath(); k.moveTo(0f, hz + 8f); for (i in 0..36) { val x = i * 30f; k.lineTo(x, hz + 8f + sinf(i * 0.7f) * 3f + sinf(i * 0.23f) * 5f) }; k.lineTo(SW, SH); k.lineTo(0f, SH); k.fill()
        k.saved { k.op = Op.SOFT_LIGHT; k.fs(k.lin(0f, 0f, SW, 0f, 0f to rgba(255, 235, 180, .6f), 1f to rgba(60, 20, 30, .3f))); k.fillRect(0f, hz + 10f, SW, SH - hz) }
        // dunes: long low swells, bright on the sun's side
        for (i in 0 until 15) {
            val u = (i + 1) / 15f
            val y = hz + 14f + u.pow(1.9f) * 1000f
            val a = 6f + u * 44f
            val ph = r.f() * 6f
            fun yy(x: Float) = y + sinf(x * 0.0055f / (0.5f + u) * 1.6f + ph) * a * 0.55f + sinf(x * 0.013f / (0.5f + u) + ph * 2f) * a * 0.2f
            k.fs(k.lin(0f, y - a, 0f, y + a * 3.2f, 0f to rgba(255, 222, 150, .3f - u * .16f), 0.3f to rgba(255, 214, 140, .1f), 1f to rgba(255, 214, 140, 0f)))
            k.beginPath(); k.moveTo(0f, y + a * 4f); for (q in 0..36) k.lineTo(q * 30f, yy(q * 30f)); k.lineTo(SW, y + a * 4f); k.fill()
            k.fs(k.lin(0f, y - a * 2.4f, 0f, y + a * 0.6f, 0f to rgba(84, 36, 24, 0f), 1f to rgba(84, 36, 24, .2f)))
            k.beginPath(); k.moveTo(0f, y - a * 2.4f); for (q in 0..36) k.lineTo(q * 30f, yy(q * 30f)); k.lineTo(SW, y - a * 2.4f); k.fill()
        }
        // wind ripples near at hand
        k.cap = Paint.Cap.ROUND
        for (i in 0 until 620) {
            val u = 0.12f + r.f() * 0.88f
            val y = hz + u * u * 1080f
            val x = r.f() * SW
            val l = (14f + r.f() * 60f) * (0.3f + u)
            k.lw = 0.8f + u * 2f
            k.ss(rgba(70, 30, 16, .05f + r.f() * .1f)); k.beginPath(); k.moveTo(x, y); k.quadTo(x + l / 2f, y - 5f * u, x + l, y + 2f * u); k.stroke()
            k.ss(rgba(255, 220, 156, .05f + r.f() * .1f)); k.beginPath(); k.moveTo(x, y + k.lw); k.quadTo(x + l / 2f, y - 5f * u + k.lw, x + l, y + 2f * u + k.lw); k.stroke()
        }
        // pebbles, each with a shadow far too long for it
        for (i in 0 until 46) {
            val u = 0.1f + r.f() * 0.85f
            val y = hz + u * u * 1050f
            val x = r.f() * SW
            val s = (2f + r.f() * 5f) * (0.4f + u)
            k.fs(k.lin(x, 0f, x + s * 12f, 0f, 0f to rgba(60, 26, 16, .5f), 1f to rgba(60, 26, 16, 0f))); k.beginPath(); k.moveTo(x, y + s * 0.5f); k.lineTo(x, y - s * 0.4f); k.lineTo(x + s * 12f, y + s * 1.2f); k.lineTo(x + s * 11f, y + s * 2f); k.fill()
            k.fs(hex(0x8a5a38)); ell(k, x, y, s, s * 0.7f); k.fs(hex(0xe8bd84)); ell(k, x - s * 0.3f, y - s * 0.2f, s * 0.6f, s * 0.38f)
        }
        // what the tree and the block throw across the sand
        k.blurred(6f) {
            k.ss(rgba(66, 28, 20, .45f)); k.lw = 30f; k.beginPath(); k.moveTo(860f, 1520f); k.quadTo(980f, 1548f, 1140f, 1572f); k.stroke()
            k.fs(k.lin(500f, 0f, 1000f, 0f, 0f to rgba(56, 22, 14, .62f), 1f to rgba(56, 22, 14, .06f))); k.beginPath(); k.moveTo(500f, 1624f); k.lineTo(1060f, 1744f); k.lineTo(1080f, 1824f); k.lineTo(560f, 1814f); k.lineTo(480f, 1818f); k.fill()
        }
    }

    /** Table rocks standing in the shallows, far off: flat tops, steep sides, the sun on their left faces. */
    private fun arch(k: Sk) {
        val y = hz - 40f
        fun mesa(x: Float, w: Float, h: Float, far: Float) {
            val lit = blend(hex(0xf0c084), hex(0xe6d3a4), far)
            val dim = blend(hex(0x8e5648), hex(0xb9a690), far)
            k.fs(dim); k.beginPath(); k.moveTo(x, y); k.lineTo(x + w * .1f, y - h * .45f); k.lineTo(x + w * .16f, y - h * .5f); k.lineTo(x + w * .2f, y - h); k.lineTo(x + w * .74f, y - h * .97f); k.lineTo(x + w * .8f, y - h * .55f); k.lineTo(x + w * .88f, y - h * .48f); k.lineTo(x + w, y); k.fill()
            k.fs(lit); k.beginPath(); k.moveTo(x, y); k.lineTo(x + w * .1f, y - h * .45f); k.lineTo(x + w * .16f, y - h * .5f); k.lineTo(x + w * .2f, y - h); k.lineTo(x + w * .36f, y - h * .99f); k.lineTo(x + w * .33f, y - h * .55f); k.lineTo(x + w * .4f, y - h * .42f); k.lineTo(x + w * .34f, y); k.fill()
            k.ss(withA(lit, .6f)); k.lw = 1.6f; k.line(x + w * .36f, y - h * .98f, x + w * .73f, y - h * .96f)
            k.ss(withA(dim, .5f)); for (i in 1..3) k.line(x + w * .12f, y - h * i * .2f, x + w * .36f, y - h * i * .2f - 1f)
            k.ss(rgba(60, 30, 36, .22f * (1f - far * .6f))); for (i in 0 until 5) k.line(x + w * (.42f + i * .08f), y - h * .92f, x + w * (.43f + i * .09f), y - h * .1f)
        }
        mesa(-60f, 190f, 34f, .8f); mesa(560f, 150f, 30f, .85f); mesa(925f, 220f, 78f, .35f); mesa(884f, 62f, 52f, .1f)
    }

    /** A limb of dead wood through the points of [p] (x, y, half width): shaded round, with cracks along the grain. */
    private fun limbWood(k: Sk, r: Rnd, vararg p: Float) {
        val n = p.size / 3
        val steps = (n - 1) * 14
        fun at(i: Int, c: Int): Float {
            val f = i / 14f
            val a = min(n - 2, f.toInt())
            val u = f - a
            fun q(j: Int) = p[j.coerceIn(0, n - 1) * 3 + c]
            return 0.5f * (2f * q(a) + (q(a + 1) - q(a - 1)) * u + (2f * q(a - 1) - 5f * q(a) + 4f * q(a + 1) - q(a + 2)) * u * u + (3f * q(a) - q(a - 1) - 3f * q(a + 1) + q(a + 2)) * u * u * u)
        }
        // which side of the limb faces the sun, low on the left
        val lit = if (0.75f * (p[p.size - 2] - p[1]) - 0.66f * (p[p.size - 3] - p[0]) > 0f) 1f else -1f
        fun strand(o: Float, i: Int): FloatArray {
            val dx = at(min(steps, i + 1), 0) - at(max(0, i - 1), 0)
            val dy = at(min(steps, i + 1), 1) - at(max(0, i - 1), 1)
            val d = max(0.01f, hypot(dx, dy))
            val w = max(0.6f, at(i, 2))
            return floatArrayOf(at(i, 0) + dy / d * lit * o * w, at(i, 1) - dx / d * lit * o * w)
        }
        k.cap = Paint.Cap.ROUND
        for (s in 0 until 21) {
            val o = 1f - s / 10f
            // light comes from the left and a little above
            val l = (0.5f - o * 0.5f)
            val c = blend(hex(0x2a1812), if (l > 0.55f) hex(0xe6b378) else hex(0x7a4c30), min(1f, if (l > 0.55f) 0.35f + (l - 0.55f) * 1.3f else l * 1.7f))
            for (i in 0 until steps) { val a = strand(o, i); val b = strand(o, i + 1); k.ss(tone(c, 0.96f + 0.05f * sinf(i * 0.35f + s * 2.1f) + r.f() * 0.03f)); k.lw = max(1.2f, at(i, 2) / 5f); k.line(a[0], a[1], b[0], b[1]) }
        }
        for (c in 0 until steps / 3) {
            val i = (r.f() * (steps - 8)).toInt()
            val o = r.f() * 1.5f - 0.75f
            if (at(i, 2) < 6f) continue
            k.ss(if (c % 3 == 0) rgba(255, 214, 150, .4f) else rgba(28, 12, 8, .55f)); k.lw = 1f + r.f() * 1.8f; k.beginPath()
            for (q in 0..7) { val a = strand(o + sinf(q * 0.8f + c) * 0.06f, i + q); if (q == 0) k.moveTo(a[0], a[1]) else k.lineTo(a[0], a[1]) }
            k.stroke()
        }
    }

    private fun tree(k: Sk) {
        val r = Rnd(8)
        // roots gripping the sand
        limbWood(k, r, 838f, 1490f, 20f, 800f, 1524f, 13f, 752f, 1536f, 5f, 716f, 1550f, 1f)
        limbWood(k, r, 852f, 1500f, 20f, 902f, 1528f, 12f, 952f, 1534f, 4f, 984f, 1546f, 1f)
        limbWood(k, r, 846f, 1500f, 17f, 850f, 1540f, 10f, 838f, 1566f, 2f)
        // the far twigs, the arm that carries the clock, then the trunk
        limbWood(k, r, 832f, 860f, 15f, 880f, 790f, 11f, 930f, 740f, 8f, 948f, 670f, 4f, 976f, 618f, 1f)
        limbWood(k, r, 925f, 745f, 6f, 972f, 730f, 4f, 1016f, 690f, 1f)
        limbWood(k, r, 842f, 884f, 12f, 760f, 806f, 17f, 660f, 790f, 15f, 540f, 800f, 13f, 430f, 786f, 9f, 352f, 804f, 5f, 296f, 782f, 1f)
        limbWood(k, r, 846f, 1530f, 50f, 844f, 1486f, 34f, 836f, 1400f, 27f, 852f, 1240f, 24f, 834f, 1080f, 21f, 842f, 940f, 20f, 824f, 830f, 17f, 800f, 730f, 11f, 806f, 650f, 7f, 786f, 580f, 1.5f)
        limbWood(k, r, 803f, 690f, 6f, 768f, 650f, 4f, 762f, 606f, 1f)
        limbWood(k, r, 850f, 1190f, 12f, 902f, 1150f, 8f, 930f, 1096f, 3f, 940f, 1070f, 1f)
        limbWood(k, r, 420f, 787f, 6f, 380f, 744f, 4f, 372f, 700f, 1f)
        // sand drifted over the foot of it
        k.fs(k.lin(0f, 1514f, 0f, 1560f, 0f to hex(0xc58c4c), 1f to hexa(0xb87c42, 0f))); k.beginPath(); k.moveTo(770f, 1542f); k.quadTo(806f, 1520f, 846f, 1528f); k.quadTo(896f, 1514f, 936f, 1540f); k.quadTo(850f, 1580f, 770f, 1542f); k.fill()
        // a knot hole
        k.fs(hex(0x1c0e0a)); ell(k, 842f, 1300f, 9f, 17f, 0.1f); k.ss(rgba(236, 184, 120, .55f)); k.lw = 3f; k.beginPath(); k.ellipse(842f, 1300f, 14f, 23f, 0.1f, PIF * 0.6f, PIF * 1.6f); k.stroke()
    }

    private fun block(k: Sk) {
        val r = Rnd(15)
        // the top, seen at a slant, and the front
        k.fs(k.lin(0f, 1472f, 520f, 1562f, 0f to hex(0xfbe0a8), 1f to hex(0xdca868))); k.beginPath(); k.moveTo(-10f, 1464f); k.lineTo(436f, 1476f); k.lineTo(528f, BY); k.lineTo(-10f, BY); k.fill()
        k.fs(k.lin(0f, BY, 0f, 1822f, 0f to hex(0xb9824e), 0.5f to hex(0x8c5a36), 1f to hex(0x5c3522))); k.beginPath(); k.moveTo(-10f, BY); k.lineTo(528f, BY); k.lineTo(520f, 1818f); k.quadTo(260f, 1834f, -10f, 1822f); k.fill()
        k.saved {
            k.beginPath(); k.moveTo(-10f, BY); k.lineTo(528f, BY); k.lineTo(520f, 1818f); k.lineTo(-10f, 1822f); k.clip()
            // bedding in the stone
            for (i in 0 until 15) { val y = BY + 14f + i * 17f + r.f() * 8f; k.ss(if (i % 2 == 0) rgba(50, 24, 14, .22f) else rgba(255, 206, 140, .14f)); k.lw = 2f + r.f() * 5f; k.beginPath(); k.moveTo(-10f, y); k.bezTo(160f, y + r.f() * 18f - 9f, 340f, y + r.f() * 18f - 9f, 540f, y + 4f); k.stroke() }
            for (i in 0 until 900) { k.fs(if (r.f() < 0.5f) rgba(40, 18, 10, .12f) else rgba(255, 220, 160, .1f)); k.dot(r.f() * 530f, BY + r.f() * 260f, 0.8f + r.f() * 2f) }
            k.ss(rgba(34, 14, 8, .6f)); k.lw = 2.6f; k.beginPath(); k.moveTo(70f, BY); k.lineTo(82f, 1612f); k.lineTo(66f, 1662f); k.lineTo(88f, 1720f); k.lineTo(80f, 1762f); k.stroke(); k.lw = 1.4f; k.beginPath(); k.moveTo(66f, 1662f); k.lineTo(40f, 1688f); k.stroke()
            k.fs(k.lin(380f, 0f, 528f, 0f, 0f to rgba(36, 14, 8, 0f), 1f to rgba(36, 14, 8, .5f))); k.fillRect(380f, BY, 160f, 280f)
        }
        // the worn edge catches the sun
        k.ss(hex(0xffeec0)); k.lw = 4f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(-10f, BY); for (i in 0..26) k.lineTo(i * 20.3f, BY + (r.f() - 0.5f) * 3f); k.stroke()
        k.ss(rgba(255, 226, 170, .6f)); k.lw = 2f; k.line(436f, 1476f, 528f, BY)
        // sand banked against its foot
        k.fs(k.lin(0f, 1798f, 0f, 1852f, 0f to hex(0xa86e3c), 1f to hexa(0x8a5630, 0f))); k.beginPath(); k.moveTo(-10f, 1808f); k.quadTo(120f, 1794f, 260f, 1818f); k.quadTo(420f, 1800f, 560f, 1822f); k.lineTo(560f, 1862f); k.lineTo(-10f, 1862f); k.fill()
    }

    private fun hourglass(k: Sk) = k.saved {
        k.translate(GX, GY); k.scale(GS)
        k.blurred(8f) { k.fs(rgba(56, 22, 14, .5f)); k.beginPath(); k.moveTo(-76f, 148f); k.lineTo(76f, 144f); k.lineTo(330f, 176f); k.lineTo(300f, 192f); k.fill() }
        fun bar(y: Float) {
            k.fs(k.lin(-86f, 0f, 86f, 0f, 0f to hex(0x8a5428), 0.22f to hex(0xf2c07c), 0.5f to hex(0x9c6232), 1f to hex(0x3e2012)))
            k.beginPath(); k.path.roundRect(-84f, y, 168f, 24f, 9f); k.fill(); k.beginPath(); k.path.roundRect(-72f, y + if (y < 0f) 22f else -9f, 144f, 12f, 5f); k.fill()
            k.fs(rgba(255, 238, 196, .6f)); k.beginPath(); k.path.roundRect(-78f, y + 3f, 120f, 4f, 2f); k.fill()
        }
        // far post, glass, near posts
        k.fs(hex(0x5a3218)); k.fillRect(-5f, -128f, 10f, 256f)
        k.path.reset(); glassPath(k)
        k.fs(k.lin(-60f, 0f, 60f, 0f, 0f to rgba(236, 250, 246, .5f), 0.3f to rgba(220, 240, 236, .22f), 0.7f to rgba(180, 214, 214, .2f), 1f to rgba(120, 150, 156, .5f))); k.fill()
        k.saved {
            k.beginPath(); glassPath(k); k.clip()
            // most of the sand is already back upstairs
            k.fs(k.lin(-60f, 0f, 60f, 0f, 0f to hex(0xffe6a4), 0.5f to hex(0xeebf6a), 1f to hex(0xa86c30)))
            k.beginPath(); k.moveTo(-70f, -74f); k.quadTo(0f, -62f, 70f, -76f); k.lineTo(70f, 0f); k.lineTo(-70f, 0f); k.fill()
            k.beginPath(); k.moveTo(-70f, 118f); k.lineTo(-70f, 98f); k.quadTo(-20f, 92f, 0f, 74f); k.quadTo(20f, 92f, 70f, 98f); k.lineTo(70f, 124f); k.lineTo(-70f, 124f); k.fill()
            k.fs(rgba(255, 246, 210, .6f)); ell(k, 0f, -72f, 56f, 5f)
        }
        k.ss(rgba(245, 255, 250, .8f)); k.lw = 2.4f; k.beginPath(); glassPath(k); k.stroke()
        k.blurred(1.6f) { k.ss(rgba(255, 255, 255, .9f)); k.lw = 5f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(-42f, -96f); k.quadTo(-48f, -62f, -30f, -36f); k.stroke(); k.beginPath(); k.moveTo(-34f, 44f); k.quadTo(-48f, 64f, -44f, 92f); k.stroke() }
        for (x in floatArrayOf(-68f, 60f)) { k.fs(k.lin(x, 0f, x + 11f, 0f, 0f to hex(0xf2c07c), 0.4f to hex(0xa06834), 1f to hex(0x3e2012))); k.fillRect(x, -124f, 11f, 248f); for (b in floatArrayOf(-60f, 0f, 60f)) { k.beginPath(); k.path.roundRect(x - 3f, b - 5f, 17f, 10f, 5f); k.fill() } }
        bar(-146f); bar(122f)
    }

    private fun glassPath(k: Sk) { k.moveTo(-54f, -122f); k.bezTo(-62f, -52f, -8f, -30f, -5f, 0f); k.bezTo(-8f, 30f, -62f, 52f, -54f, 122f); k.lineTo(54f, 122f); k.bezTo(62f, 52f, 8f, 30f, 5f, 0f); k.bezTo(8f, -30f, 62f, -52f, 54f, -122f); k.closePath() }

    // ---- the things that drift ---------------------------------------------------------------------------------------

    /** A stone torn out of the ground, hanging in the air: grass and a cypress on top, roots below. */
    private val stone: Layer get() = cached("stone", 340f, 440f) { k ->
        val r = Rnd(27)
        k.translate(170f, 190f)
        k.saved {
            k.beginPath(); k.moveTo(-140f, 0f); k.lineTo(-122f, 44f); k.lineTo(-96f, 62f); k.lineTo(-84f, 108f); k.lineTo(-50f, 128f); k.lineTo(-34f, 180f); k.lineTo(-8f, 214f); k.lineTo(10f, 176f); k.lineTo(38f, 150f); k.lineTo(56f, 104f); k.lineTo(92f, 76f); k.lineTo(112f, 34f); k.lineTo(140f, 0f); k.fs(k.lin(-140f, 0f, 140f, 60f, 0f to hex(0xe9b880), 0.4f to hex(0xa87048), 1f to hex(0x4c2a20))); k.fill(); k.clip()
            // facets
            for (i in 0 until 60) { val x = -140f + r.f() * 280f; val y = r.f() * 200f; val w = 16f + r.f() * 34f; k.fs(if (r.f() < 0.5f) rgba(44, 20, 16, .2f) else rgba(255, 214, 156, .16f)); k.beginPath(); k.moveTo(x, y); k.lineTo(x + w, y + r.f() * 14f); k.lineTo(x + w * 0.7f, y + 30f + r.f() * 40f); k.lineTo(x + w * 0.1f, y + 20f + r.f() * 20f); k.fill() }
            k.fs(k.lin(0f, 60f, 0f, 214f, 0f to rgba(40, 18, 18, 0f), 1f to rgba(40, 18, 18, .55f))); k.fillRect(-150f, 0f, 300f, 220f)
        }
        k.ss(rgba(70, 38, 26, .9f)); k.cap = Paint.Cap.ROUND; for (i in 0 until 9) { val x = -70f + i * 18f; val y = 120f + 70f * (1f - abs(i - 4f) / 4f); k.lw = 1.4f + r.f() * 1.8f; k.beginPath(); k.moveTo(x, y - 20f); k.bezTo(x - 6f, y + 10f, x + 12f, y + 20f, x + (r.f() - 0.5f) * 26f, y + 28f + r.f() * 24f); k.stroke() }
        k.fs(k.lin(-140f, 0f, 140f, 0f, 0f to hex(0xcfc87a), 0.5f to hex(0x8f9a50), 1f to hex(0x4e5a34))); ell(k, 0f, 0f, 141f, 27f)
        for (i in 0 until 210) { val a = r.f() * TAU; val q = sqrt(r.f()); val x = cosf(a) * q * 138f; val y = sinf(a) * q * 25f; k.ss(blend(hex(0xe0d88a), hex(0x55663a), r.f())); k.lw = 1.5f; k.line(x, y, x + (r.f() - 0.5f) * 5f, y - 5f - r.f() * 8f) }
        for (i in 0 until 60) { val a = r.f() * PIF; val x = cosf(a) * 140f; val y = sinf(a) * 26f; k.ss(blend(hex(0xb8b468), hex(0x44522e), r.f())); k.lw = 2f; k.line(x, y - 2f, x + (r.f() - 0.5f) * 6f, y + 6f + r.f() * 9f) }
        // the cypress and its shadow
        k.fs(rgba(40, 44, 24, .5f)); k.beginPath(); k.moveTo(38f, -4f); k.lineTo(130f, 6f); k.lineTo(118f, 14f); k.lineTo(38f, 6f); k.fill()
        k.fs(hex(0x4a2e1c)); k.fillRect(33f, -20f, 8f, 24f)
        for (i in 0 until 330) { val u = r.f(); val y = -12f - u * 156f; val hw = 23f * sinf(PIF * min(1f, 0.16f + (1f - u) * 0.7f)) * (1f - u * 0.55f); val o = r.f() * 2f - 1f; val x = 37f + o * hw; k.ss(blend(if (o < -0.1f) hex(0x9fae5c) else hex(0x44653c), hex(0x1c3424), (o * 0.5f + 0.5f) * 0.75f + r.f() * 0.2f)); k.lw = 3f; k.line(x, y, x - o * 4f, y - 11f - r.f() * 9f) }
    }

    private fun floating(k: Sk, t: Float, open: Float) {
        val bob = sinf(t * .7f) * 13f + sinf(t * .23f) * 6f
        k.fs(rgba(70, 30, 20, .22f - bob * .003f)); ell(k, 250f, 1376f, 100f - bob, 11f)
        k.saved {
            k.translate(206f, 712f + bob); k.rotate(sinf(t * .31f) * .022f)
            k.draw(stone, -170f, -190f)
            // a drawer slides out of the stone, and lets a small cloud go
            val ox = -open * 22f
            val oy = open * 14f
            k.fs(hex(0x24110c)); k.beginPath(); k.path.roundRect(-46f, 42f, 82f, 40f, 3f); k.fill()
            if (open > .01f) {
                k.fs(hex(0x4a2918)); k.beginPath(); k.moveTo(36f, 42f); k.lineTo(36f + ox, 42f + oy); k.lineTo(36f + ox, 82f + oy); k.lineTo(36f, 82f); k.fill()
                k.fs(hex(0x2e170e)); k.beginPath(); k.moveTo(-46f, 44f); k.lineTo(36f, 44f); k.lineTo(36f + ox, 44f + oy); k.lineTo(-46f + ox, 44f + oy); k.fill()
            }
            k.translate(ox, oy)
            k.fs(k.lin(-46f, 42f, 36f, 82f, 0f to hex(0xf0c48a), 0.5f to hex(0xc08a54), 1f to hex(0x84522e))); k.beginPath(); k.path.roundRect(-46f, 42f, 82f, 40f, 3f); k.fill()
            k.ss(rgba(70, 34, 16, .7f)); k.lw = 2f; k.strokeRect(-39f, 48f, 68f, 28f); k.ss(rgba(255, 236, 190, .7f)); k.line(-45f, 43.5f, 35f, 43.5f)
            k.fs(hex(0x5a3410)); k.dot(-4f, 64f, 7f); k.fs(hex(0xffe09a)); k.dot(-5.5f, 62f, 5f)
        }
    }

    /** A little cloud, lit from the left. */
    private fun cloud(i: Int): Layer = cached("cloud$i", 420f, 150f) { k ->
        val r = Rnd(60 + i * 5)
        val puffs = Array(26) { q -> val u = q / 25f; floatArrayOf(60f + u * 300f + (r.f() - 0.5f) * 20f, 92f - sinf(u * PIF) * (18f + r.f() * 34f), 14f + sinf(u * PIF) * (14f + r.f() * 16f)) }
        k.blurred(3.5f) {
            k.fs(rgba(150, 128, 140, .8f)); for (p in puffs) ell(k, p[0] + 5f, p[1] + 9f, p[2] * 1.25f, p[2] * 0.72f)
            k.fs(rgba(250, 226, 186, .9f)); for (p in puffs) ell(k, p[0], p[1], p[2] * 1.15f, p[2] * 0.72f)
            k.fs(rgba(255, 250, 232, .95f)); for (p in puffs) ell(k, p[0] - 5f, p[1] - p[2] * 0.3f, p[2] * 0.7f, p[2] * 0.38f)
        }
    }

    /** The elephant from the knees up: the body, the ears, and the little pavilion it carries. */
    private val beast: Layer get() = cached("beast", 330f, 330f) { k ->
        val r = Rnd(5)
        k.translate(170f, 210f)
        val hide = k.lin(-120f, -60f, 100f, 70f, 0f to hex(0xd8b8a0), 0.35f to hex(0x9a7c7c), 1f to hex(0x463a4a))
        k.ss(hex(0x5c4a54)); k.lw = 5f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(84f, -18f); k.quadTo(104f, 6f, 98f, 50f); k.stroke(); k.lw = 9f; k.line(98f, 46f, 97f, 58f)
        // back, belly and the great brow
        k.fs(hide); k.beginPath(); k.moveTo(-56f, -44f); k.bezTo(-20f, -72f, 50f, -72f, 82f, -30f); k.bezTo(100f, 0f, 92f, 46f, 74f, 60f); k.lineTo(44f, 60f); k.quadTo(4f, 40f, -26f, 60f); k.lineTo(-54f, 60f); k.bezTo(-72f, 30f, -74f, -20f, -56f, -44f); k.fill()
        k.beginPath(); k.moveTo(-50f, -52f); k.bezTo(-74f, -84f, -118f, -72f, -122f, -36f); k.bezTo(-126f, -10f, -132f, 10f, -128f, 44f); k.bezTo(-126f, 74f, -138f, 92f, -152f, 88f); k.quadTo(-158f, 98f, -146f, 104f); k.bezTo(-118f, 108f, -104f, 80f, -106f, 46f); k.quadTo(-104f, 22f, -92f, 16f); k.quadTo(-60f, 20f, -46f, -8f); k.fill()
        k.ss(rgba(60, 44, 52, .5f)); k.lw = 2f; for (i in 0 until 11) { val y = -2f + i * 9f; k.line(-130f + (if (i > 7) -(i - 7) * 5f else 0f), y, -112f, y + 3f) }
        for (i in 0 until 26) { val x = -40f + r.f() * 110f; val y = -40f + r.f() * 80f; k.ss(rgba(50, 36, 46, .22f)); k.lw = 1.6f; k.beginPath(); k.moveTo(x, y); k.quadTo(x + 7f, y + 5f, x + 5f, y + 16f); k.stroke() }
        k.fs(hex(0xfff2d8)); k.beginPath(); k.moveTo(-100f, 12f); k.quadTo(-122f, 40f, -152f, 34f); k.quadTo(-128f, 52f, -94f, 26f); k.fill()
        k.fs(k.lin(-80f, -50f, -20f, 30f, 0f to hex(0xc0a090), 0.6f to hex(0x806870), 1f to hex(0x4a3c4a))); k.beginPath(); k.moveTo(-66f, -50f); k.bezTo(-30f, -72f, -6f, -40f, -14f, -4f); k.bezTo(-20f, 24f, -40f, 40f, -50f, 34f); k.bezTo(-62f, 10f, -78f, -20f, -66f, -50f); k.fill(); k.ss(rgba(255, 224, 190, .5f)); k.lw = 2f; k.beginPath(); k.moveTo(-68f, -46f); k.bezTo(-76f, -20f, -62f, 10f, -51f, 32f); k.stroke()
        k.fs(hex(0x1c1216)); k.dot(-94f, -24f, 4.4f); k.fs(hex(0xffeccc)); k.dot(-95.4f, -25.6f, 1.6f)
        // the cloth, fringed
        k.fs(k.lin(-8f, 0f, 74f, 0f, 0f to hex(0xd8503c), 1f to hex(0x6e1c22))); k.beginPath(); k.moveTo(-6f, -62f); k.quadTo(30f, -70f, 66f, -46f); k.quadTo(72f, -14f, 68f, 14f); k.quadTo(32f, 22f, 0f, 14f); k.quadTo(-8f, -24f, -6f, -62f); k.fill()
        k.ss(hex(0xf0c060)); k.lw = 3f; k.beginPath(); k.moveTo(1f, 7f); k.quadTo(32f, 15f, 67f, 7f); k.stroke(); k.lw = 1.8f; for (i in 0..11) { val x = 2f + i * 5.8f; k.line(x, 15f, x, 24f) }; k.fs(hex(0xf0c060)); for (i in 0 until 4) { k.beginPath(); val x = 12f + i * 15f; k.moveTo(x, -20f); k.lineTo(x + 5f, -12f); k.lineTo(x, -4f); k.lineTo(x - 5f, -12f); k.fill() }
        // the pavilion
        k.fs(hex(0x8c5a34)); k.beginPath(); k.moveTo(-6f, -60f); k.lineTo(64f, -52f); k.lineTo(62f, -66f); k.lineTo(-4f, -74f); k.fill()
        k.fs(rgba(60, 26, 20, .75f)); k.fillRect(2f, -124f, 54f, 58f)
        for (i in 0 until 4) { val x = -1f + i * 18.4f; k.fs(k.lin(x, 0f, x + 7f, 0f, 0f to hex(0xffe8b8), 1f to hex(0x9c6a3c))); k.fillRect(x, -128f, 6f, 62f) }
        k.fs(k.lin(-10f, 0f, 68f, 0f, 0f to hex(0xffe0a0), 0.5f to hex(0xd89a48), 1f to hex(0x7a4420))); k.beginPath(); k.moveTo(-10f, -126f); k.lineTo(68f, -126f); k.lineTo(62f, -134f); k.bezTo(66f, -168f, 38f, -172f, 29f, -188f); k.bezTo(20f, -172f, -8f, -168f, -4f, -134f); k.fill()
        k.ss(hex(0xe8b458)); k.lw = 2.4f; k.line(29f, -186f, 29f, -206f); k.fs(hex(0xc83c34)); k.beginPath(); k.moveTo(29f, -206f); k.quadTo(46f, -208f, 60f, -198f); k.quadTo(44f, -196f, 29f, -192f); k.fill()
    }

    private fun elephant(k: Sk, at: Float, t: Float) = k.saved {
        k.translate(at, 1296f); k.scale(.84f); k.translate(0f, -1296f)
        val x = 0f
        val gy = 1296f
        val hip = 1004f
        val ph = t * 1.1f
        val bob = sinf(ph * 2f) * 2.4f
        // its long, thin shadow
        k.fs(k.lin(x, 0f, x + 460f, 0f, 0f to rgba(80, 36, 24, .4f), 1f to rgba(80, 36, 24, .12f)))
        for (i in 0 until 4) { val fx = x + LEG[i * 2] + sinf(ph + LEG[i * 2 + 1]) * 24f; k.beginPath(); k.moveTo(fx - 3f, gy - 1f); k.lineTo(x + 330f + i * 14f, gy + 44f); k.lineTo(x + 338f + i * 14f, gy + 46f); k.lineTo(fx + 5f, gy + 3f); k.fill() }
        ell(k, x + 390f, gy + 52f, 76f, 10f, 0.06f)
        for (i in 0 until 4) {
            val far = i % 2 == 1
            val lx = x + LEG[i * 2]
            val o = LEG[i * 2 + 1]
            val sw = sinf(ph + o)
            val lift = max(0f, cosf(ph + o)) * 15f
            // hip, two knobbly knees and a foot
            val px = floatArrayOf(lx, lx + sw * 9f - 5f, lx + sw * 15f + 4f, lx + sw * 24f)
            val py = floatArrayOf(hip + bob, hip + 104f + bob * 0.6f - lift * 0.4f, hip + 204f - lift * 0.8f, gy - lift)
            for (pass in 0..1) {
                k.ss(if (pass == 0) (if (far) hex(0x4e414e) else hex(0x5c4a54)) else (if (far) rgba(170, 136, 128, .5f) else rgba(240, 206, 176, .75f)))
                val off = if (pass == 0) 0f else -2f
                k.cap = Paint.Cap.ROUND
                for (s in 0 until 3) { k.lw = if (pass == 0) floatArrayOf(17f, 9f, 6f)[s] else 2.2f; k.line(px[s] + off * (3 - s), py[s], px[s + 1] + off, py[s + 1]) }
            }
            k.fs(if (far) hex(0x5a4a56) else hex(0x7c646a)); k.dot(px[1], py[1], 7.5f); k.dot(px[2], py[2], 6f)
            k.beginPath(); k.moveTo(px[3] - 5f, py[3] - 13f); k.lineTo(px[3] - 11f, py[3] + 2f); k.lineTo(px[3] + 11f, py[3] + 2f); k.lineTo(px[3] + 5f, py[3] - 13f); k.fill()
        }
        k.draw(beast, x - 170f, hip - 260f + bob)
    }

    // ---- moving ------------------------------------------------------------------------------------------------------

    override fun draw(k: Sk, t: Float) {
        val world = cached("world", SW, SH) { world(it); varnish(it) }
        k.draw(world, 0f, 0f)
        for (i in 0 until 3) { val w = floatArrayOf(520f, 380f, 300f)[i]; val x = fmod(t * floatArrayOf(6f, 4.4f, 3f)[i] + floatArrayOf(1040f, 330f, 1240f)[i], SW + w * 2f) - w; k.alpha = floatArrayOf(.8f, .62f, .5f)[i]; k.draw(cloud(i), x, floatArrayOf(610f, 905f, 1040f)[i], w, w * floatArrayOf(.3f, .24f, .18f)[i]) }
        k.alpha = 1f
        val dc = fmod(t, 24f)
        val open = sstep(1f, 4f, dc) * (1f - sstep(13f, 16f, dc))
        floating(k, t, open)
        val ct = dc - 4.2f
        if (ct > 0f && ct < 17f) {
            val q = ct / 17f
            val cw = 60f + q * 190f
            k.alpha = min(1f, ct * .7f) * (1f - sstep(.6f, 1f, q)) * .95f
            k.draw(cloud(1), 180f + ease(q) * 330f - cw / 2f, 772f - q * 40f - cw * .18f, cw, cw * .36f)
            k.alpha = 1f
        }
        // it walks behind the tree
        val ex = 1300f - fmod(t * 11f + 916f, 1700f)
        elephant(k, ex, t)
        k.draw(cached("tree", 800f, 1030f) { it.translate(-260f, -560f); tree(it) }, 260f, 560f)
        k.draw(cached("near", SW, 440f) { it.translate(0f, -1450f); block(it); hourglass(it); }, 0f, 1450f)
        puddle(k, t)
        silverClock(k, t)
        goldClock(k, t)
        // sand in the hourglass, running up
        k.saved {
            k.translate(GX, GY); k.scale(GS)
            k.ss(rgba(255, 224, 150, .8f)); k.lw = 2f; k.line(0f, 74f, 0f, -4f)
            for (i in 0 until 9) { val ph = fmod(t * .55f + i / 9f, 1f); k.fs(hex(0xfff0c0)); k.dot(sinf(i * 7f + t * 2f) * 2f, 76f - ph * 96f, 2.2f) }
        }
    }

    /** Hangs a clock of radius [R] over an edge at ([x], [y]): behind the fold it lies back by [lie], below it runs down. */
    private inline fun hang(c: Clock, x: Float, y: Float, R: Float, lie: Float, slant: Float, t: Float, heavy: Float, crossinline more: (Float) -> Float = { 0f }): (Float, Float, FloatArray) -> Unit {
        val melt = .92f + .08f * sinf(t * .2f) + .03f * sinf(t * .53f)
        val second = .8f + .2f * sinf(t * .14f + 1f)
        val f = c.fold
        val l = c.lobes
        return { u, v, o ->
            val d = v - f
            if (d < 0f) {
                o[0] = x + u * R * (1f + d * slant * .2f) - d * slant * R * .3f
                o[1] = y + d * R * lie - R * .02f * (1f - min(1f, -d * 6f))
            } else {
                val a = exp(-((u - l[0]) / l[1]).pow(2))
                val b = exp(-((u - l[2]) / l[3]).pow(2)) * second
                val s = d * d
                o[1] = y + R * (d * .92f + s * (heavy * (.14f + a * .5f + b * .44f)) * melt) + sinf(u * 4f + t * .6f) * R * .008f * d
                val drawn = sstep(0f, 1.5f, d)
                o[0] = x + R * (u * (1f - .16f * drawn) + (l[0] - u) * a * drawn * .16f) + sinf(d * 4.4f - t * .7f + u) * R * .012f * d + more(d)
            }
        }
    }

    private val pt = FloatArray(2)

    /** The silver clock, draped over the arm of the tree, with a drop that falls and ripples the sand like water. */
    private fun silverClock(k: Sk, t: Float) {
        val b = silver.picture(-t * .0087f + 1.1f + back(t + 9f) / 12f, t * .104f + back(t + 9f))
        val sway = sinf(t * .45f) * 5f + sinf(t * .17f) * 3f
        val map = hang(silver, 590f, 786f, 176f, .2f, 0f, t, 1.15f) { d -> sway * d * d }
        bend(map)
        lay(k, silver.solid(hex(0x59606a), "edge"), 7f, 6f); lay(k, silver.solid(hex(0x8f969a), "edge2"), 3.5f, 3f)
        lay(k, b)
        map(-.12f, .97f, pt)
        drip(k, pt[0] + 3f, pt[1], fmod(t + 4f, 14f), 1602f, hex(0x7f878c), hex(0xdfe2de))
    }

    /** The gold clock, slumped over the edge of the block. */
    private fun goldClock(k: Sk, t: Float) {
        val b = gold.picture(-t * .0145f + 4f + back(t) / 12f, -t * .174f + 2f + back(t))
        val map = hang(gold, 262f, BY - 2f, 180f, .36f, .8f, t, .5f)
        bend(map)
        k.saved { k.alpha = .3f; k.beginPath(); k.rect(-10f, BY + 2f, 532f, 260f); k.clip(); lay(k, gold.solid(rgba(40, 16, 6, .7f), "shade"), 22f, 13f); lay(k, gold.solid(rgba(40, 16, 6, .7f), "shade"), 12f, 8f) }
        lay(k, gold.solid(hex(0x6a3e10), "edge"), 7f, 7f); lay(k, gold.solid(hex(0xb47e2c), "edge2"), 3.5f, 3.5f)
        lay(k, b)
        map(-.3f, .95f, pt)
        // a thin run of gold creeping down the stone
        val q = fmod(t * .045f, 1f)
        val len = sstep(0f, .75f, q) * max(0f, 1822f - pt[1]) * .9f
        if (len > 3f) { val a = 1f - sstep(.84f, 1f, q); k.cap = Paint.Cap.ROUND; k.ss(rgba(120, 72, 18, a)); k.lw = 9f; k.line(pt[0] + 1f, pt[1], pt[0] + 1f, pt[1] + len); k.ss(rgba(236, 184, 82, a)); k.lw = 6f; k.line(pt[0], pt[1], pt[0], pt[1] + len); k.fs(rgba(236, 184, 82, a)); ell(k, pt[0], pt[1] + len, 6.5f, 9f); k.fs(rgba(255, 246, 210, a)); k.dot(pt[0] - 2f, pt[1] + len - 1f, 2f) }
    }

    private fun drip(k: Sk, x: Float, y: Float, at: Float, ground: Float, dark: Int, light: Int) {
        fun drop(cy: Float, r: Float, long: Float) { k.fs(dark); k.beginPath(); k.moveTo(x, cy - r * long * 1.7f); k.bezTo(x + r * .4f, cy - r, x + r, cy - r * .3f, x + r, cy + r * .2f); k.bezTo(x + r, cy + r * 1.3f, x - r, cy + r * 1.3f, x - r, cy + r * .2f); k.bezTo(x - r, cy - r * .3f, x - r * .4f, cy - r, x, cy - r * long * 1.7f); k.fill(); k.fs(light); ell(k, x - r * .22f, cy + r * .1f, r * .62f, r * .8f); k.fs(hex(0xffffff)); k.dot(x - r * .4f, cy - r * .1f, r * .22f) }
        val fall = at - 5.6f
        if (fall < 0f) { val g = (at / 5f).coerceIn(0f, 1f); drop(y + g * 14f, 3f + g * 8f, 1f + g * .5f) }
        else {
            val cy = y + 14f + 1080f * fall * fall
            val hit = sqrt(max(0f, ground - y - 14f) / 1080f)
            if (cy < ground) drop(cy, 8f, 1.6f)
            else for (i in 0 until 3) { val q = fall - hit - i * .55f; if (q < 0f || q > 3.2f) continue; val rr = 10f + q * 52f; val a = (1f - q / 3.2f) * .6f; k.lw = 3.4f; k.ss(rgba(255, 238, 200, a)); k.beginPath(); k.ellipse(x, ground, rr, rr * .2f, 0f, 0f, TAU); k.stroke(); k.ss(rgba(80, 40, 22, a * .6f)); k.beginPath(); k.ellipse(x, ground + 4f, rr, rr * .2f, 0f, 0f, TAU); k.stroke() }
        }
    }

    /** A pocket watch that has run into a puddle on the sand, its chain trailing off. */
    private fun puddle(k: Sk, t: Float) {
        val x = 664f
        val y = 1686f
        val R = 104f
        val ooze = .85f + .15f * sinf(t * .16f + 1f)
        k.cap = Paint.Cap.ROUND
        for (i in 0 until 19) { val u = i / 18f; val cx = x - 112f - u * 104f; val cy = y - 8f + sinf(u * 5.4f) * 15f + u * 12f; k.ss(hex(0x6a3a1c)); k.lw = 2.6f; k.beginPath(); k.ellipse(cx, cy, 6f, 3.4f, u * 2f, 0f, TAU); k.stroke(); k.ss(hex(0xf2c890)); k.lw = 1.2f; k.beginPath(); k.ellipse(cx - 0.6f, cy - 0.8f, 6f, 3.4f, u * 2f, PIF, PIF * 1.7f); k.stroke() }
        k.ss(hex(0x8a5128)); k.lw = 6f; k.beginPath(); k.ellipse(x - 118f, y - 6f, 15f, 8f, 0f, 0f, TAU); k.stroke()
        val b = bronze.picture(t * .02f + 2f, t * .24f)
        bend { u, v, o ->
            val a = kotlin.math.atan2(v, u)
            val q = min(1.2f, hypot(u, v))
            // the rim runs out in slow lobes
            val run = 1f + q * q * q * (.13f * sinf(a * 3f + .6f) + .06f * sinf(a * 5f + 2f) + .2f * exp(-((a - 1.3f) / .6f).pow(2))) * ooze
            o[0] = x + u * R * 1.18f * run + sinf(v * 3f + t * .5f) * 1.2f
            o[1] = y + v * R * .4f * run + sinf(u * 4f + t * .7f) * .8f
        }
        k.saved { k.alpha = .5f; lay(k, bronze.solid(rgba(50, 20, 10, .6f), "shade"), 12f, 7f) }
        lay(k, bronze.solid(hex(0x5a3018), "edge"), 2f, 6f); lay(k, b)
    }

    /** Darker corners, and the weave of the canvas just showing through. */
    private fun varnish(k: Sk) {
        vignette(k, 0.42f)
        k.fs(k.lin(0f, 1840f, 0f, SH, 0f to rgba(26, 10, 6, 0f), 1f to rgba(26, 10, 6, .5f))); k.fillRect(0f, 1840f, SW, SH - 1840f)
        val r = Rnd(11)
        for (i in 0 until 5200) { val flat = r.f() < .5f; k.fs(if (r.f() < .5f) rgba(255, 245, 225, .018f) else rgba(30, 18, 8, .022f)); k.fillRect(r.f() * SW, r.f() * SH, if (flat) 8f + r.f() * 14f else 2f, if (flat) 2f else 8f + r.f() * 14f) }
    }

    private companion object {
        const val N = 20
        /** The front edge of the block, and the middle and scale of the hourglass. */
        const val BY = 1560f
        const val GX = 944f
        const val GS = 0.9f
        const val GY = 1676f
        /** Where each leg joins, and where it is in its step. */
        val LEG = floatArrayOf(-48f, 0f, -26f, PIF, 52f, PIF * 1.1f, 72f, 0.1f)
    }
}
