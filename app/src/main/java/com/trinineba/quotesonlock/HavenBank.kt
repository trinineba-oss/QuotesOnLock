package com.trinineba.quotesonlock

import kotlin.math.pow

/**
 * The grassy near bank of Haven's lake, low on the screen, in mockup units (300 x 650, see SketchMotionKit.kt). It is kept
 * apart from the lake's own picture so anything that belongs on the shore can stand on it: [edge] is where the grass
 * meets the water, and [paint] draws the bank once for a layer. Nothing here changes with time except its colours.
 */
internal object HavenBank {
    /** Where the bank meets the water at [x]. */
    fun edge(x: Float): Float = 512f + 13f * sinf(x * .019f + 2.3f) + 4f * sinf(x * .06f)

    class Colours(val top: Int, val mid: Int, val low: Int, val rim: Int, val leaves: IntArray)

    private val morning = Colours(0x9aa38f, 0x746f84, 0x4a4665, 0xfff0dc, intArrayOf(0x7f8a7c, 0x949c86, 0x6d7280))
    private val afternoon = Colours(0x7f9f7c, 0x56776a, 0x36534f, 0xfaf6d6, intArrayOf(0x5f8a5e, 0x7ba068, 0x4b7560))
    private val night = Colours(0x1f3446, 0x13222f, 0x0a141d, 0x96afd7, intArrayOf(0x345a5c, 0x3f6a62, 0x2b4c55))

    /** How much of the light is night's at [h] hours, 0 to 1; it follows the lake's own crossings. */
    fun nightness(h: Float): Float = when {
        h < 4.5f -> 1f
        h < 6f -> 1f - ease((h - 4.5f) / 1.5f)
        h < 16.5f -> 0f
        h < 19.5f -> ease((h - 16.5f) / 3f)
        else -> 1f
    }

    /** How much of the light is the lilac of dawn at [h] hours, 0 to 1. */
    fun dawnness(h: Float): Float = when {
        h < 4.5f -> 0f
        h < 6f -> ease((h - 4.5f) / 1.5f)
        h < 9.5f -> 1f
        h < 12f -> 1f - ease((h - 9.5f) / 2.5f)
        else -> 0f
    }

    /** The bank's colours at [h] hours. */
    fun colours(h: Float): Colours {
        val n = nightness(h); val d = dawnness(h)
        fun mix(a: Int, m: Int, e: Int) = mixRgb(mixRgb(a, m, if (n < 1f) d / (1f - n).coerceAtLeast(.001f) else 0f), e, n)
        return Colours(
            mix(afternoon.top, morning.top, night.top), mix(afternoon.mid, morning.mid, night.mid), mix(afternoon.low, morning.low, night.low),
            mix(afternoon.rim, morning.rim, night.rim), IntArray(3) { mix(afternoon.leaves[it], morning.leaves[it], night.leaves[it]) },
        )
    }

    /** Paints the bank, from its edge to the bottom of the canvas, with short grass along it. */
    fun paint(g: Sk, c: Colours) {
        val shore = SPath()
        shore.moveTo(0f, MH)
        var x = 0f
        while (x <= MW) { shore.lineTo(x, edge(x)); x += 3f }
        shore.lineTo(MW, MH); shore.close()
        g.fs(g.lin(0f, 500f, 0f, MH, 0f to hex(c.top), .4f to hex(c.mid), 1f to hex(c.low))); g.fill(shore)
        g.saved {
            g.clip(shore); g.lw = .6f
            for (i in 0 until 900) {
                val bx = hash1(i.toFloat()) * MW; val y = edge(bx) + hash1(i + .5f).pow(1.5f) * 130f; val h = 3f + hash1(i * 2.1f) * 5f
                g.ss(hexa(c.rim, .05f + .09f * hash1(i * 3.3f)))
                blade(g, bx, y, h, (hash1(i * 4f) - .5f) * 5f)
            }
        }
        g.lw = .9f
        for (i in 0 until 170) {
            val bx = hash1(i + 40f) * MW; val h = 3f + hash1(i * 2.7f) * 5f
            g.ss(hex(c.leaves[i % 3]))
            blade(g, bx, edge(bx) + 1.5f, h, (hash1(i * 4.4f) - .5f) * 6f)
        }
    }

    /** One blade of grass, [h] tall from [x], [y], its tip [lean] to the side. */
    fun blade(g: Sk, x: Float, y: Float, h: Float, lean: Float) {
        g.beginPath(); g.moveTo(x, y); g.quadTo(x, y - h * .6f, x + lean, y - h); g.stroke()
    }
}

/** [a] to [b] by [u], each part of the colour on its own; without an alpha. */
internal fun mixRgb(a: Int, b: Int, u: Float): Int {
    fun m(s: Int) = lerp(((a shr s) and 255).toFloat(), ((b shr s) and 255).toFloat(), u.coerceIn(0f, 1f)).toInt()
    return (m(16) shl 16) or (m(8) shl 8) or m(0)
}
