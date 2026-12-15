package com.trinineba.quotesonlock

import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.floor
import kotlin.math.max

/**
 * "Terminal glow": a green phosphor screen. A globe of dots turns slowly with a scan line sweeping it, a satellite
 * circles, and messages hop between cities along arcs. At the bottom a quiet log types itself out; when
 * browwwsers (one of the app's supporting testers) answers a ping, their eye-and-power mark opens in the globe for a
 * moment. Scan lines, a rolling band, a rare glitch. Drawn entirely in code.
 */
internal class TerminalScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = terminalWake(k, u)

    override val still = 30f

    private val GX = 150f
    private val GY = 272f
    private val GR = 92f
    private val TILT = .38f
    private val ct = cosf(TILT)
    private val st = sinf(TILT)

    private fun G(a: Float) = rgba(110, 255, 170, a)

    // dots on lines of latitude and longitude: cos(lat), sin(lat), longitude
    private val pts: FloatArray = run {
        val l = ArrayList<Float>()
        var la = -75
        while (la <= 75) { var lo = 0; while (lo < 360) { l.add(la.toFloat()); l.add(lo.toFloat()); lo += 4 }; la += 15 }
        var lo = 0
        while (lo < 360) { var a = -84; while (a <= 84) { l.add(a.toFloat()); l.add(lo.toFloat()); a += 4 }; lo += 20 }
        val out = FloatArray(l.size / 2 * 3)
        for (i in 0 until l.size / 2) {
            val lat = l[i * 2] * PIF / 180f
            out[i * 3] = cosf(lat); out[i * 3 + 1] = sinf(lat); out[i * 3 + 2] = l[i * 2 + 1] * PIF / 180f
        }
        out
    }
    private val cities = Rnd(41).let { r -> FloatArray(28) { if (it % 2 == 0) (r.f() - .5f) * 2.2f else r.f() * TAU } }

    private val lines = arrayOf(
        "$ uptime", "  up 214 days, all quiet",
        "$ fetch --line today", "  1 line found, 0 ads",
        "$ ping browwwsers", "  64 bytes from browwwsers: time=12 ms",
        "$ sync themes", "  76 themes, all up to date",
        "$ tail -f night", "  stars: ok   coffee: low",
    )
    private val PING = 5
    private fun typeDur(i: Int) = lines[i].length / (if (lines[i].startsWith("$")) 14f else 60f)
    private fun waitDur(i: Int) = if (lines[i].startsWith("$")) .5f else 2.6f
    private val starts = FloatArray(lines.size)
    private val cycle: Float = run {
        var acc = 0f
        for (i in lines.indices) { starts[i] = acc; acc += typeDur(i) + waitDur(i) }
        acc
    }
    private val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10.5f; typeface = Typeface.MONOSPACE }
    private val out = FloatArray(3)

    private fun proj(cl: Float, sl: Float, lo: Float, rot: Float, alt: Float = 1f): FloatArray {
        val x = cl * sinf(lo + rot)
        val z = cl * cosf(lo + rot)
        val y2 = sl * ct - z * st
        out[0] = GX + x * GR * alt; out[1] = GY - y2 * GR * alt; out[2] = sl * st + z * ct
        return out
    }

    override fun draw(k: Sk, t: Float) {
        k.saved {
            k.scale(MOCK)
            paint(k, t)
        }
    }

    private fun paint(k: Sk, t: Float) {
        val bg = back()
        k.draw(bg, 0f, 0f, MW, MH)
        val rot = t * .12f
        k.fs(k.rad(GX, GY, GR * .8f, GR * 1.25f, 0f to G(0f), .25f to G(.08f), 1f to G(0f))); k.dot(GX, GY, GR * 1.25f)
        var i = 0
        while (i < pts.size) {
            val p = proj(pts[i], pts[i + 1], pts[i + 2], rot)
            val z = p[2]
            k.fs(G(if (z > 0f) .18f + z * .5f else .05f + (z + 1f) * .06f))
            val sz = if (z > 0f) 1.2f else .8f
            k.fillRect(p[0] - .5f, p[1] - .5f, sz, sz)
            i += 3
        }
        // a scan line sweeping the globe from pole to pole
        val sl = sinf(t * .35f) * 1.2f
        var lo = 0f
        while (lo < TAU) {
            val p = proj(cosf(sl), sinf(sl), lo, rot)
            if (p[2] > -.1f) { k.fs(G(.35f + p[2] * .5f)); k.fillRect(p[0] - .7f, p[1] - .7f, 1.5f, 1.5f) }
            lo += .1f
        }
        // a satellite on a tilted orbit, with a fading trail
        for (j in 0 until 14) {
            val a = t * .9f - j * .05f
            val la = sinf(a) * .9f
            val p = proj(cosf(la), sinf(la), a * 1.3f, 0f, 1.28f)
            if (p[2] < -.3f) continue
            k.fs(G((if (j > 0) .5f * (1f - j / 14f) else 1f) * (if (p[2] > 0f) 1f else .4f)))
            val h = if (j > 0) .6f else 1.2f
            k.fillRect(p[0] - h, p[1] - h, h * 2f, h * 2f)
        }
        for (c in 0 until 14) {
            val p = proj(cosf(cities[c * 2]), sinf(cities[c * 2]), cities[c * 2 + 1], rot)
            if (p[2] > 0f) { k.fs(G(.4f + p[2] * .5f)); k.dot(p[0], p[1], 1.6f) }
        }
        hops(k, t, rot)

        // the log, typed out a letter at a time, two cycles in so it is never empty
        val tt = t + cycle * 2f
        val ci = floor(tt / cycle).toInt()
        val ph = tt - ci * cycle
        var li = 0
        while (li < lines.size - 1 && ph >= starts[li + 1]) li++
        val into = ph - starts[li]
        val typing = into < typeDur(li)
        val done = ci * lines.size + li + (if (typing) 0 else 1)
        val rows = ArrayList<String>(6)
        for (q in max(0, done - 5) until done) rows.add(lines[q % lines.size])
        if (typing) {
            val n = (into * (if (lines[li].startsWith("$")) 14f else 60f)).toInt().coerceIn(0, lines[li].length)
            rows.add(lines[li].substring(0, n))
        }
        while (rows.size > 5) rows.removeAt(0)
        // when browwwsers answers the ping, their eye opens in the globe for a moment
        val pingEnd = starts[PING] + typeDur(PING)
        val pk = if (ph >= pingEnd) ph - pingEnd else ph + cycle - pingEnd
        if (pk < 3.6f) {
            val a = sstep(0f, .5f, pk) * (1f - sstep(2.4f, 3.6f, pk)) * (.85f + .15f * sinf(t * 37f))
            k.fs(rgba(2, 10, 6, a * .6f)); k.dot(GX, GY, GR * .62f)
            logo(k, GX, GY, 44f, a * .75f, false)
        }
        // Above the app's floating tab bar, which covers roughly the bottom sixth of the screen.
        val y0 = 468f
        val lh = 15f
        for ((r, row) in rows.withIndex()) {
            val cmd = row.startsWith("$")
            val y = y0 + r * lh
            k.fs(G(.18f)); k.text(row, 20.4f, y + .3f, 10.5f, Paint.Align.LEFT, Typeface.MONOSPACE)
            k.fs(G(if (cmd) .85f else .55f)); k.text(row, 20f, y, 10.5f, Paint.Align.LEFT, Typeface.MONOSPACE)
            val w = mono.measureText(row)
            if (row.contains("from browwwsers")) logo(k, 20f + w + 12f, y - 4f, 5.5f, .85f, true)
            if (r == rows.size - 1 && sinf(t * 6f) > 0f) { k.fs(G(.8f)); k.fillRect(22f + w, y - 9f, 6f, 11f) }
        }
        // a slow bright band rolling down the glass
        val by = fmod(t * 40f, MH + 120f) - 60f
        k.fs(k.lin(0f, by - 40f, 0f, by + 40f, 0f to G(0f), .5f to G(.035f), 1f to G(0f))); k.fillRect(0f, by - 40f, MW, 80f)
        // a rare glitch: a few rows tear sideways for a moment
        val gt = fmod(t, 23f)
        if (gt > 18f && gt < 18.28f) {
            val n = floor(t / 23f)
            for (j in 0 until 5) {
                val y = 60f + hash1(n * 5f + j) * 560f
                val h = 3f + hash1(n * 7f + j + .5f) * 12f
                val dx = (hash1(n * 11f + j + .25f) - .5f) * 14f
                k.drawPart(bg, 0f, y, MW, h, dx, y, MW, h)
                k.fs(G(.08f)); k.fillRect(0f, y, MW, .6f)
            }
            k.fs(G(.04f)); k.fillRect(0f, 0f, MW, MH)
        }
        k.draw(overlay(), 0f, 0f, MW, MH)
        k.fs(rgba(0, 0, 0, .03f + .03f * sinf(t * 47f))); k.fillRect(0f, 0f, MW, MH)
    }

    /** Messages hopping between cities along arcs: three lanes, each sending one every seven seconds or so. */
    private fun hops(k: Sk, t: Float, rot: Float) {
        k.lw = 1f
        for (lane in 0 until 3) {
            val P = 7f + lane * 1.3f
            val tt = t + lane * 2.9f
            val e = floor(tt / P)
            val dur = 3f + hash1(e * 1.9f + lane) * 2f
            val q = (tt - e * P) / dur
            if (q > 1.3f) continue
            val a = (hash1(e * 3.3f + lane * 7f) * 14f).toInt().coerceIn(0, 13)
            var b = (hash1(e * 5.7f + lane * 3f) * 14f).toInt().coerceIn(0, 13)
            if (b == a) b = (b + 3) % 14
            var px = 0f
            var py = 0f
            var has = false
            for (j in 0..24) {
                val f = j / 24f
                if (f > q) break
                val la = lerp(cities[a * 2], cities[b * 2], f)
                val lo = lerp(cities[a * 2 + 1], cities[b * 2 + 1], f)
                val p = proj(cosf(la), sinf(la), lo, rot, 1f + sinf(f * PIF) * .22f)
                val fade = max(0f, 1f - (q - f) * 1.4f) * (if (p[2] > -.2f) 1f else .25f)
                if (has) { k.ss(G(.55f * fade)); k.line(px, py, p[0], p[1]) }
                px = p[0]; py = p[1]; has = true
            }
            if (q <= 1f && has) { k.fs(G(.95f)); k.dot(px, py, 1.8f) }
        }
    }

    /** Allan's browwwsers mark: an eye with an orange lid and a red pupil holding a power symbol. */
    private fun logo(k: Sk, x: Float, y: Float, s: Float, a: Float, mono: Boolean) {
        k.saved {
            k.translate(x, y); k.alpha = a; k.cap = Paint.Cap.ROUND
            k.ss(if (mono) G(.9f) else hex(0xff7a1a)); k.lw = max(.7f, s * .07f)
            k.beginPath(); k.moveTo(-1f * s, -.12f * s); k.quadTo(0f, -.78f * s, 1f * s, -.2f * s); k.stroke()
            k.beginPath(); k.moveTo(-1f * s, .12f * s); k.quadTo(0f, .98f * s, 1f * s, .18f * s); k.stroke()
            if (!mono) { k.fs(k.rad(0f, 0f, .4f * s, .95f * s, 0f to rgba(255, 60, 30, .5f), 1f to rgba(255, 60, 30, 0f))); k.dot(0f, 0f, .95f * s) }
            k.fs(if (mono) G(.55f) else hex(0xff2a1a)); k.dot(0f, 0f, .55f * s)
            k.ss(if (mono) hex(0x03140b) else hex(0x1a1a1a)); k.lw = max(.6f, s * .085f)
            k.beginPath(); k.arc(0f, .04f * s, .3f * s, -PIF / 2f + .75f, -PIF / 2f - .75f + TAU); k.stroke()
            k.line(0f, -.4f * s, 0f, -.02f * s)
            k.cap = Paint.Cap.BUTT
        }
    }

    /** Dark phosphor glass with a soft bloom, and faint columns of hex down both edges. */
    private fun back(): Layer = cached("bg", MW, MH, MOCK) { g ->
        g.fs(hex(0x020a06)); g.fillRect(0f, 0f, MW, MH)
        g.fs(g.rad(MW / 2f, MH * .45f, 10f, MH * .7f, 0f to rgba(30, 90, 55, .55f), .5f to rgba(12, 45, 28, .35f), 1f to rgba(0, 0, 0, 0f))); g.fillRect(0f, 0f, MW, MH)
        val r = Rnd(41)
        val hx = "0123456789abcdef"
        g.fs(G(.07f))
        var y = 140f
        while (y < 640f) {
            val a = String(CharArray(4) { hx[(r.f() * 16).toInt().coerceIn(0, 15)] })
            val b = String(CharArray(4) { hx[(r.f() * 16).toInt().coerceIn(0, 15)] })
            g.text(a, 6f, y, 7f, Paint.Align.LEFT, Typeface.MONOSPACE)
            g.text(b, MW - 24f, y, 7f, Paint.Align.LEFT, Typeface.MONOSPACE)
            y += 9f
        }
    }

    /** Scan lines and a vignette over the glass. */
    private fun overlay(): Layer = cached("ov", MW, MH, MOCK) { o ->
        o.fs(rgba(0, 0, 0, .22f))
        var y = 0f
        while (y < MH) { o.fillRect(0f, y, MW, 1f); y += 2.5f }
        o.fs(o.rad(MW / 2f, MH / 2f, MH * .3f, MH * .72f, 0f to rgba(0, 0, 0, 0f), 1f to rgba(0, 0, 0, .6f))); o.fillRect(0f, 0f, MW, MH)
    }
}
