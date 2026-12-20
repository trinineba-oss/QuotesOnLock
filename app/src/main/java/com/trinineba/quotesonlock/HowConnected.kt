package com.trinineba.quotesonlock

import androidx.compose.ui.geometry.Offset
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** How things work motion pictures: The connected world (see HowScenes). */
internal object HowConnected {

    /** A tiny closed envelope. */
    private fun HandPen.envelope(x: Float, y: Float, col: androidx.compose.ui.graphics.Color, alpha: Float = 1f) {
        line(rect(x - 12f, y - 8f, 24f, 16f), col, w = 1.6f, alpha = alpha, single = true)
        line(pts(x - 12f, y - 8f, x, y + 1f, x + 12f, y - 8f), col, w = 1.3f, alpha = alpha, single = true)
    }

    val internet = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 81
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // routers joined by links
        val n = listOf(Offset(110f, 70f), Offset(170f, 40f), Offset(230f, 76f), Offset(120f, 170f), Offset(186f, 140f), Offset(240f, 186f))
        val links = listOf(0 to 1, 1 to 2, 0 to 4, 4 to 2, 0 to 3, 3 to 4, 4 to 5, 3 to 5, 2 to 5)
        links.forEachIndexed { i, (a, b) -> line(listOf(n[a], n[b]), mut, w = 1.2f, frac = intro, k = i) }
        n.forEachIndexed { i, p -> line(arc(p.x, p.y, 9f, n = 14), if (step == 2) acc else ink, w = 1.6f, frac = intro, k = i) }
        // the sender and receiver
        line(rect(14f, 104f, 50f, 34f), ink, w = 1.8f, frac = intro)
        line(rect(270f, 104f, 50f, 34f), ink, w = 1.8f, frac = intro, k = 2)
        line(pts(64f, 121f, 110f, 70f), mut, w = 1.2f, frac = intro); line(pts(64f, 121f, 120f, 170f), mut, w = 1.2f, frac = intro)
        line(pts(270f, 121f, 230f, 76f), mut, w = 1.2f, frac = intro); line(pts(270f, 121f, 240f, 186f), mut, w = 1.2f, frac = intro)
        val word = listOf("HE", "LL", "O!")
        if (step <= 0) label("HELLO!", 39f, 128f, ink, 16f, seg(t, 1.4f, 1.8f) * (if (step == 0) 1f - seg(u, .3f, .7f) else 1f), align = 0)
        if (t <= 1.8f) return@HowScene -1
        val paths = listOf(
            listOf(Offset(64f, 121f), n[0], n[1], n[2], Offset(270f, 121f)),
            listOf(Offset(64f, 121f), n[3], n[5], Offset(270f, 121f)),
            listOf(Offset(64f, 121f), n[0], n[4], n[5], Offset(270f, 121f)),
        )
        // arrival order differs from sending order
        val speed = listOf(.8f, 1f, .62f)
        for (i in 0 until 3) {
            val f = when (step) { 0, 1 -> 0f; 2 -> (seg(u, 0f, 2.3f) / speed[i]).coerceAtMost(1f); else -> 1f }
            val p = along(paths[i], f)
            val inBox = step >= 3
            val px = if (inBox) lerpF(p.x, 280f + i * 15f, if (step == 3) seg(u, .3f + (2 - i) * .3f, .9f + (2 - i) * .3f) else 1f) else if (step <= 1) 22f + i * 16f else p.x
            val py = if (inBox) lerpF(p.y, 121f, if (step == 3) seg(u, .3f, 1.4f) else 1f) else if (step <= 1) 121f else p.y
            val pa = if (step == 0) seg(u, .6f, 1.1f) else 1f
            if (step < 4) {
                line(rect(px - 7f, py - 8f, 14f, 16f), acc, w = 1.4f, alpha = pa, single = true, k = i)
                label("${i + 1}", px, py + 5f, acc, 13f, pa, align = 0)
                if (step == 1) label("→B", px - 4f, py - 12f, mut, 12f)
            }
        }
        if (step == 4) label("HELLO!", 295f, 128f, acc, 16f, align = 0)
        when (step) {
            0 -> label("cut into packets", 14f, 236f, acc, 17f)
            1 -> label("each labelled with where it's going", 14f, 236f, acc, 17f)
            2 -> label("different paths", 14f, 236f, acc, 17f)
            3 -> label("put back in order", 14f, 236f, acc, 17f)
            4 -> label("arrives whole", 14f, 236f, acc, 17f)
        }
        step
    }

    val bluetooth = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 82
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a phone and a pair of headphones, channels between them
        line(rect(16f, 80f, 34f, 64f), ink, w = 1.8f, frac = intro)
        line(arc(292f, 120f, 22f, PF, 2 * PF, 14), ink, w = 2f, frac = intro)
        line(rect(264f, 116f, 10f, 22f), ink, w = 1.8f, frac = intro); line(rect(310f, 116f, 10f, 22f), ink, w = 1.8f, frac = intro)
        val ch = 9
        val cy = { c: Int -> 50f + c * 18f }
        for (c in 0 until ch) line(pts(70f, cy(c), 250f, cy(c)), mut, w = 1f, alpha = intro * .6f, single = true, k = c)
        label("channels", 70f, 40f, mut, 14f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // the agreed hopping pattern
        val pattern = listOf(3, 7, 1, 5, 8, 2, 6, 0, 4)
        val rate = if (step >= 2) 6f else 2f
        val hop = kotlin.math.floor(t * rate).toInt()
        val c = pattern[hop % pattern.size]
        val noisy = 5
        if (step == 0) { label("3 7 1 5 8 …", 14f, 70f, acc, 14f); label("3 7 1 5 8 …", 262f, 100f, acc, 14f) }
        if (step >= 1) {
            val spoil = step == 3 && c == noisy
            line(pts(70f, cy(c), 250f, cy(c)), if (spoil) mut else acc, w = 2.4f, single = true)
            val g = (t * rate) % 1f
            dot(lerpF(70f, 250f, g), cy(c), 3.5f, if (spoil) mut else acc)
            dot(56f, cy(c).coerceIn(84f, 140f), 2.5f, acc); dot(258f, cy(c).coerceIn(116f, 138f), 2.5f, acc)
        }
        if (step == 3) { line(zig(70f, cy(noisy), 250f, cy(noisy), 14, 4f), ink, w = 1.4f, alpha = .8f); label("interference", 254f, cy(noisy) + 4f, ink, 14f) }
        if (step >= 3) for (k in 0 until 3) { val g = (t * .5f + k / 3f) % 1f; musicNote(286f + k * 8f, 100f - g * 50f, acc, 1f - g) }
        when (step) {
            0 -> label("they agree a pattern", 14f, 236f, acc, 17f)
            1 -> label("and hop together", 14f, 236f, acc, 17f)
            2 -> label("about 1,600 hops a second", 14f, 236f, acc, 17f)
            3 -> label("a bad channel spoils one moment", 14f, 236f, acc, 17f)
            4 -> label("the music keeps playing", 14f, 236f, acc, 17f)
        }
        step
    }

    val qrCode = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 83
        val step = HowScenes.stepOf(t, 1.8f, 2.6f, 4)
        val u = HowScenes.inStep(t, 1.8f, 2.6f)
        val g = 13; val sz = 13f; val x0 = 26f; val y0 = 30f
        fun finder(cx: Int, cy: Int) = cx in 0..2 && cy in 0..2 || cx in g - 3 until g && cy in 0..2 || cx in 0..2 && cy in g - 3 until g
        // the three corner squares
        val fcol = if (step == 0) acc else ink
        for ((fx, fy) in listOf(0 to 0, g - 3 to 0, 0 to g - 3)) {
            line(rect(x0 + fx * sz, y0 + fy * sz, sz * 3f, sz * 3f), fcol, w = 2f, frac = intro)
            fill(rect(x0 + fx * sz + sz, y0 + fy * sz + sz, sz, sz), fcol, intro)
        }
        if (t <= 1.8f) return@HowScene -1
        // the data cells, then the error-correction cells
        val fillF = if (step == 1) seg(u, 0f, 2f) else if (step >= 2) 1f else 0f
        var idx = 0
        for (cy in 0 until g) for (cx in 0 until g) {
            if (finder(cx, cy)) continue
            val on = sin(cx * 12.9898f + cy * 78.233f) * 43758.5f % 1f > 0f
            idx++
            if (!on || idx / 140f > fillF) continue
            val ecc = cy >= 8
            val col = if (step == 2 && ecc) acc else if (step == 1 && !ecc) acc else ink
            fill(rect(x0 + cx * sz + 1f, y0 + cy * sz + 1f, sz - 2f, sz - 2f), col, .85f)
        }
        if (step == 2) label("repair squares", 200f, 150f, acc, 17f)
        if (step == 0) label("which way up", 200f, 70f, acc, 17f)
        if (step == 1) label("the data", 200f, 100f, acc, 17f)
        if (step == 3) {
            // a smudge over a corner, and the camera still reads it
            fill(pts(130f, 150f, 196f, 140f, 200f, 196f, 140f, 200f), mut, .9f)
            val sweep = (u * .8f) % 1f
            line(pts(x0, y0 + sweep * g * sz, x0 + g * sz, y0 + sweep * g * sz), acc, w = 1.6f, single = true)
            label("read, even partly covered", 200f, 120f, acc, 15f, seg(u, 1f, 1.4f))
        }
        step
    }

    val barcode = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 84
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        val widths = listOf(1, 1, 2, 3, 1, 1, 2, 1, 3, 2, 1, 1, 1, 2, 2, 1, 3, 1, 1, 2, 1, 1)
        var x = 40f
        val x0 = x
        widths.forEachIndexed { i, w ->
            val bw = w * 4f
            if (i % 2 == 0) fill(rect(x, 40f, bw, 110f * intro), if (step == 2) acc else ink, .9f)
            x += bw + (if (i % 2 == 0) 0f else 0f)
        }
        val x1 = x
        val digits = "5 012345 678900"
        label(digits, (x0 + x1) / 2f, 172f, if (step == 0) acc else ink, 18f, seg(t, 1.4f, 1.8f), align = 0)
        if (t <= 1.8f) return@HowScene -1
        // the scanner sweeps across
        if (step >= 1 && step <= 2) {
            val sx = lerpF(x0 - 10f, x1 + 10f, (u * .7f) % 1f)
            line(pts(sx, 30f, sx, 160f), acc, w = 2f, single = true)
            dot(sx, 30f, 4f, acc)
        }
        if (step == 2) {
            val shown = (seg(u, 0f, 2f) * 12f).toInt()
            label("5012345678900".take(shown + 1), 216f, 90f, acc, 18f)
        }
        if (step == 3) { line(arc(x1 - 10f, 166f, 14f), acc, w = 2f); label("check digit: ✓", 196f, 216f, acc, 17f) }
        if (step == 4) {
            line(rect(196f, 60f, 120f, 70f), ink, w = 1.8f)
            label("tea, 250 g", 206f, 90f, acc, 17f, seg(u, .2f, .6f))
            label("found", 206f, 116f, mut, 15f, seg(u, .4f, .8f))
        }
        when (step) {
            0 -> label("a number as bars", 14f, 236f, acc, 17f)
            1 -> label("a laser sweeps across", 14f, 236f, acc, 17f)
            2 -> label("widths become digits", 14f, 236f, acc, 17f)
            4 -> label("the item is looked up", 14f, 236f, acc, 17f)
        }
        step
    }

    val contactless = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 85
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // the reader on the counter
        line(rect(30f, 120f, 110f, 90f), ink, w = 2f, frac = intro)
        line(rect(44f, 132f, 82f, 30f), if (step == 4) acc else ink, w = 1.6f, frac = intro)
        // the card comes in and hovers
        val tap = if (step < 0) 0f else if (step == 0) seg(u, 0f, 1.2f) else 1f
        val cx = lerpF(220f, 60f, tap); val cy = lerpF(60f, 70f, tap)
        line(rect(cx, cy, 80f, 50f), if (step == 1 || step == 2) acc else ink, w = 1.8f, frac = intro)
        line(rect(cx + 10f, cy + 16f, 16f, 12f), if (step >= 1 && step <= 2) acc else ink, w = 1.4f, frac = intro)
        if (step >= 1 && step <= 2) dot(cx + 18f, cy + 22f, 10f, acc, .3f)
        // the bank
        line(pts(234f, 150f, 274f, 126f, 314f, 150f), ink, w = 1.8f, frac = intro)
        line(rect(240f, 150f, 68f, 50f), ink, w = 1.8f, frac = intro)
        for (k in 0 until 3) line(pts(254f + k * 18f, 156f, 254f + k * 18f, 194f), ink, w = 1.4f, frac = intro, single = true)
        label("bank", 258f, 222f, if (step == 3) acc else mut, 16f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        if (step == 1) for (k in 0 until 3) { val g = (u * .8f + k / 3f) % 1f; line(arc(85f, 120f, 10f + g * 30f, PF * 1.15f, PF * 1.85f, 12), acc, w = 1.4f, alpha = 1f - g, single = true, k = k) }
        if (step == 2) label("7F3A9C", cx + 30f, cy + 30f, acc, 15f)
        if (step == 3) { val g = seg(u, 0f, 1.6f); label("7F3A9C", lerpF(90f, 250f, g), lerpF(160f, 120f, g), acc, 15f); line(pts(140f, 165f, 240f, 165f), mut, w = 1.2f, single = true) }
        if (step == 4) label("approved ✓", 50f, 152f, acc, 17f)
        when (step) {
            0 -> label("tap the card", 14f, 236f, acc, 17f)
            1 -> label("the field powers the chip", 14f, 236f, acc, 17f)
            2 -> label("a one-time code", 14f, 236f, acc, 17f)
            3 -> label("the bank checks it", 14f, 236f, acc, 17f)
        }
        step
    }

    val atomicClock = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 86
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a tube of caesium atoms, microwaves fed in
        line(rect(20f, 70f, 180f, 70f), ink, w = 2f, frac = intro)
        label("caesium", 24f, 60f, mut, 15f, seg(t, 1.6f, 2f))
        val tuned = if (step >= 1) 1f else seg(t, 1.8f, 4f) * .7f
        for (k in 0 until 10) {
            val ax = 36f + (k * 37f) % 150f + sin(t * 2f + k) * 4f
            val ay = 84f + (k * 23f) % 44f + cos(t * 2.4f + k) * 3f
            val flip = step >= 1 && (k % 3 != 0 || step >= 2)
            line(arc(ax, ay, 5f, n = 10), if (flip) acc else ink, w = 1.4f, single = true, k = k)
            if (flip) dot(ax, ay, 2f, acc)
        }
        line(sineLine(20f, 200f, 170f, 8f, 4f + tuned * 6f, -t * 1.5f, 60), acc, w = 1.6f, alpha = intro, single = true)
        label("microwaves", 24f, 200f, mut, 15f, seg(t, 1.6f, 2f))
        if (t <= 1.8f) return@HowScene -1
        // the counter
        line(rect(214f, 70f, 108f, 40f), if (step == 2) acc else ink, w = 1.8f)
        val count = when { step < 2 -> 0L; step == 2 -> (seg(u, 0f, 2f) * 9192631770f).toLong(); else -> 9192631770L }
        label(String.format(Locale.US, "%,d", count), 268f, 96f, if (step == 2) acc else ink, 14f, align = 0)
        if (step >= 3) label("= 1 second", 268f, 136f, acc, 18f, align = 0)
        if (step == 4) {
            line(pts(276f, 230f, 286f, 170f, 296f, 230f), ink, w = 1.8f)
            for (k in 0 until 3) { val g = (u * .8f + k / 3f) % 1f; line(arc(286f, 170f, 8f + g * 20f, PF * 1.15f, PF * 1.85f, 10), acc, w = 1.3f, alpha = 1f - g, single = true, k = k) }
            line(rect(226f, 196f, 18f, 30f), acc, w = 1.6f)
        }
        when (step) {
            0 -> label("probing the atoms", 214f, 60f, acc, 16f)
            1 -> label("they answer at one exact frequency", 14f, 236f, acc, 16f)
            2 -> label("count the waves", 14f, 236f, acc, 16f)
            4 -> label("the time sent to your phone", 14f, 236f, acc, 16f)
        }
        step
    }

    val email = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 87
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // your laptop, your server, their server, their phone
        line(rect(14f, 150f, 50f, 34f), ink, w = 1.8f, frac = intro); line(pts(8f, 186f, 70f, 186f), ink, w = 1.8f, frac = intro)
        line(rect(84f, 60f, 44f, 70f), if (step == 1) acc else ink, w = 1.8f, frac = intro)
        line(rect(204f, 60f, 44f, 70f), if (step == 2 || step == 3) acc else ink, w = 1.8f, frac = intro)
        for (s in listOf(84f, 204f)) for (k in 0 until 3) line(pts(s + 8f, 76f + k * 18f, s + 36f, 76f + k * 18f), mut, w = 1.2f, frac = intro, single = true)
        line(rect(280f, 144f, 26f, 46f), if (step == 4) acc else ink, w = 1.8f, frac = intro)
        label("your server", 74f, 150f, mut, 14f, seg(t, 1.6f, 2f))
        label("their server", 192f, 150f, mut, 14f, seg(t, 1.6f, 2f))
        val route = pts(40f, 150f, 106f, 130f, 106f, 60f, 166f, 30f, 226f, 60f, 226f, 130f, 293f, 144f)
        line(route, mut, w = 1f, frac = intro, single = true)
        if (t <= 1.8f) return@HowScene -1
        val f = when (step) { 0 -> seg(u, 0f, 1.4f) * .18f; 1 -> .18f + seg(u, 1f, 2f) * .1f; 2 -> .28f + seg(u, 0f, 2f) * .5f; 3 -> .78f; else -> .78f + seg(u, .3f, 1.6f) * .22f }
        val p = along(route, f)
        envelope(p.x, p.y, acc)
        when (step) {
            0 -> label("send", 14f, 236f, acc, 17f)
            1 -> label("to: sam@riverside.example", 14f, 236f, acc, 17f)
            2 -> label("finds riverside's server", 14f, 236f, acc, 17f)
            3 -> label("waits there", 14f, 236f, acc, 17f)
            4 -> label("their phone collects it", 14f, 236f, acc, 17f)
        }
        step
    }

    val encryption = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 88
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // two pots of paint: a shared colour mixed with each side's secret
        label("you", 50f, 24f, ink, 18f, intro, align = 0)
        label("the site", 282f, 24f, ink, 18f, intro, align = 0)
        line(pts(166f, 16f, 166f, 210f), mut, w = 1.2f, frac = intro)
        // an eye in the middle, watching everything that crosses
        line(ellipse(166f, 226f, 16f, 7f), mut, w = 1.4f, frac = intro); dot(166f, 226f, 3f, mut, intro)
        fun pot(x: Float, y: Float, lbl: String, col: androidx.compose.ui.graphics.Color, a: Float = 1f) {
            line(pts(x - 18f, y - 14f, x - 15f, y + 14f, x + 15f, y + 14f, x + 18f, y - 14f), col, w = 1.8f, alpha = a, single = true)
            label(lbl, x, y + 6f, col, 15f, a, align = 0)
        }
        if (t <= 1.8f) return@HowScene -1
        // the shared colour, and each private secret
        pot(50f, 70f, "P", ink); pot(282f, 70f, "P", ink)
        pot(100f, 70f, "a", acc, if (step >= 1) 1f else .4f); pot(232f, 70f, "b", acc, if (step >= 1) 1f else .4f)
        if (step == 0) label("public: P", 166f - 30f, 110f, mut, 15f)
        if (step >= 1) { pot(75f, 130f, "P+a", ink); pot(257f, 130f, "P+b", ink) }
        if (step >= 1) {
            // each sends its mixture across
            val g = if (step == 1) seg(u, .6f, 2f) else 1f
            pot(lerpF(75f, 257f, g), lerpF(130f, 190f, g), "P+a", mut, if (step == 1) g else .7f)
            pot(lerpF(257f, 75f, g), lerpF(130f, 190f, g), "P+b", mut, if (step == 1) g else .7f)
        }
        if (step >= 2) { label("+ a", 106f, 196f, acc, 15f); label("+ b", 196f, 196f, acc, 15f) }
        if (step >= 2) { label("key: P+a+b", 75f, 240f, acc, 15f, if (step == 2) seg(u, .4f, .9f) else 1f, align = 0); label("key: P+a+b", 257f, 240f, acc, 15f, if (step == 2) seg(u, .4f, .9f) else 1f, align = 0) }
        if (step == 3) label("can't unmix", 186f, 224f, mut, 15f)
        if (step == 4) for (k in 0 until 3) { val g = (u * .6f + k / 3f) % 1f; label("x7#Qz", lerpF(110f, 222f, g), 160f + k * 10f, acc, 13f, 1f - g * .3f, align = 0) }
        step
    }

    val searchEngines = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 89
        val step = HowScenes.stepOf(t, 1.8f, 2.4f, 5)
        val u = HowScenes.inStep(t, 1.8f, 2.4f)
        // a web of pages joined by links
        val pg = listOf(Offset(30f, 40f), Offset(100f, 30f), Offset(60f, 110f), Offset(130f, 96f), Offset(30f, 170f), Offset(110f, 170f))
        val ln = listOf(0 to 1, 0 to 2, 1 to 3, 2 to 3, 2 to 4, 3 to 5, 4 to 5)
        ln.forEachIndexed { i, (a, b) -> line(listOf(Offset(pg[a].x + 14f, pg[a].y + 18f), Offset(pg[b].x + 14f, pg[b].y + 18f)), mut, w = 1.1f, frac = intro, k = i) }
        pg.forEachIndexed { i, p -> line(rect(p.x, p.y, 28f, 36f), ink, w = 1.6f, frac = intro, k = i); for (r in 0 until 3) line(pts(p.x + 5f, p.y + 9f + r * 8f, p.x + 22f, p.y + 9f + r * 8f), mut, w = 1f, frac = intro, single = true) }
        if (t <= 1.8f) return@HowScene -1
        if (step == 0) {
            // the crawler, hopping along links
            val path = listOf(0, 1, 3, 2, 4, 5).map { Offset(pg[it].x + 14f, pg[it].y + 18f) }
            val p = along(path, (u * .45f) % 1f)
            dot(p.x, p.y, 5f, acc)
            for (k in 0 until 4) { val a = k * PF / 2 + t * 4f; line(pts(p.x, p.y, p.x + cos(a) * 9f, p.y + sin(a) * 9f), acc, w = 1.2f, single = true) }
            label("crawlers follow links", 180f, 236f, acc, 17f)
        }
        if (step >= 1) {
            // the index: a drawer of cards
            line(rect(190f, 30f, 120f, 70f), if (step == 1) acc else ink, w = 1.8f)
            val cards = if (step == 1) (seg(u, 0f, 2f) * 6f).toInt() else 6
            for (k in 0 until cards) line(pts(198f + k * 18f, 92f, 198f + k * 18f, 44f), mut, w = 1.4f, single = true, k = k)
            label("index", 196f, 24f, mut, 15f)
        }
        if (step >= 2) {
            line(rect(190f, 120f, 120f, 26f), if (step == 2) acc else ink, w = 1.6f)
            val q = "how clouds form"
            label(q.take(if (step == 2) (seg(u, 0f, 1.6f) * q.length).toInt() else q.length), 196f, 139f, ink, 15f)
        }
        if (step >= 3) {
            val score = listOf(.9f, .55f, .75f)
            val order = if (step == 3) seg(u, .6f, 1.6f) else 1f
            for (k in 0 until 3) {
                val rank = listOf(0, 2, 1)[k]
                val y = 166f + lerpF(k.toFloat(), rank.toFloat(), order) * 22f
                fill(rect(196f, y, 110f * score[k], 12f), if (rank == 0) acc else mut, .8f)
            }
        }
        when (step) {
            1 -> label("copied into an index", 14f, 236f, acc, 17f)
            2 -> label("you type a query", 14f, 236f, acc, 17f)
            3 -> label("ranked by many signals", 14f, 236f, acc, 17f)
            4 -> label("the best at the top", 14f, 236f, acc, 17f)
        }
        step
    }
}
