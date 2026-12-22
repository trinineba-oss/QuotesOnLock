package com.trinineba.quotesonlock

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * "Butterfly garden": a blossom branch and cosmos flowers in low pink sunlight, with five kinds of butterfly drifting
 * through at different depths and two coming to rest on flowers. Every still part (sky, soft garden, front flowers,
 * each wing sharp, soft and as a halo) is painted once; a frame only places those pictures.
 */
internal class GardenScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = gardenWake(k, u)

    override val still = 4f

    // ---------- wings ----------
    // Wing units: the body runs down x = 0, head up; a right forewing spans about x 0..1, y -1..0, the hindwing below.
    private class Fore(val ax: Float, val ay: Float, val tx: Float, val ty: Float)
    private class Hind(val ox: Float, val oy: Float, val by: Float, val tail: Boolean = false)
    private class Species(val fore: Fore, val hind: Hind, val body: Int, val flash: Boolean = false, val paint: (Sk, Boolean, SPath) -> Unit)

    private fun forePath(f: Fore) = SPath().apply {
        moveTo(0.04f, -0.12f)
        bezTo(0.25f, -0.62f, 0.62f, -0.98f, f.ax, f.ay)
        bezTo(f.ax + 0.06f, f.ay + 0.35f, f.tx + 0.12f, f.ty - 0.25f, f.tx, f.ty)
        bezTo(0.5f, -0.0f, 0.22f, -0.02f, 0.04f, -0.02f); close()
    }

    private fun hindPath(h: Hind) = SPath().apply {
        moveTo(0.04f, -0.04f)
        bezTo(0.45f, -0.14f, h.ox, -0.02f, h.ox, h.oy)
        if (h.tail) {
            bezTo(h.ox - 0.02f, h.oy + 0.25f, 0.6f, 0.6f, 0.52f, 0.66f); quadTo(0.56f, 0.9f, 0.5f, 1.02f); quadTo(0.44f, 0.98f, 0.44f, 0.72f)
            bezTo(0.38f, 0.8f, 0.22f, 0.82f, 0.14f, 0.7f)
        } else bezTo(h.ox, h.oy + 0.38f, 0.4f, h.by, 0.22f, h.by - 0.02f)
        bezTo(0.08f, h.by - 0.2f, 0.04f, 0.3f, 0.03f, 0.1f); close()
    }

    private fun grad(k: Sk, a: Int, b: Int) { k.fs(k.lin(0f, 0f, 1f, 0.3f, 0f to a, 1f to b)); k.fillRect(-1f, -1.2f, 3f, 3f) }

    private fun veins(k: Sk, fore: Boolean, col: Int, w: Float) {
        k.ss(col); k.lw = w; k.cap = android.graphics.Paint.Cap.ROUND
        val ends = if (fore) arrayOf(0.98f to -0.88f, 1.02f to -0.7f, 0.98f to -0.48f, 0.9f to -0.3f, 0.78f to -0.1f, 0.5f to -0.75f, 0.74f to -0.92f)
        else arrayOf(0.8f to 0.12f, 0.76f to 0.4f, 0.64f to 0.6f, 0.48f to 0.76f, 0.3f to 0.82f, 0.14f to 0.7f)
        val rx = 0.06f
        val ry = if (fore) -0.08f else -0.01f
        for ((x, y) in ends) { k.beginPath(); k.moveTo(rx, ry); k.quadTo((rx + x) * 0.5f + 0.06f, (ry + y) * 0.5f, x, y); k.stroke() }
    }

    private fun edge(k: Sk, path: SPath, col: Int, w: Float) { k.ss(col); k.lw = w * 2f; k.stroke(path) }

    private fun dotsAlong(k: Sk, pts: Array<Pair<Float, Float>>, n: Int, r: Float, inset: Float = 0f) {
        val per = n.toFloat() / (pts.size - 1)
        for (i in 0 until pts.size - 1) {
            var j = 0
            while (j < per) {
                val u = j / per
                val x = lerp(pts[i].first, pts[i + 1].first, u)
                val y = lerp(pts[i].second, pts[i + 1].second, u)
                val l = hypot(x, y).let { if (it == 0f) 1f else it }
                k.dot(x - x / l * inset, y - y / l * inset, r)
                j++
            }
        }
    }

    private fun eyespot(k: Sk, x: Float, y: Float, r: Float, cols: IntArray) { cols.forEachIndexed { i, c -> k.fs(c); k.dot(x, y, r * (1f - i * 0.2f)) } }

    private fun ell(k: Sk, x: Float, y: Float, rx: Float, ry: Float, rot: Float) { k.beginPath(); k.ellipse(x, y, rx, ry, rot, 0f, 7f); k.fill() }

    private val species: Map<String, Species> = linkedMapOf(
        "glasswing" to Species(Fore(1.0f, -0.9f, 0.7f, -0.05f), Hind(0.78f, 0.16f, 0.84f), hex(0x3a2a2e)) { k, fore, path ->
            k.fs(rgba(255, 236, 244, .38f)); k.fillRect(-1f, -1.2f, 3f, 3f)
            k.fs(k.lin(0f, -1f, 1f, 0.8f, 0f to rgba(255, 255, 255, 0f), 0.5f to rgba(255, 255, 255, .35f), 0.6f to rgba(200, 230, 255, .2f), 1f to rgba(255, 255, 255, 0f))); k.fillRect(-1f, -1.2f, 3f, 3f)
            if (!fore) { k.fs(k.rad(0.42f, 0.6f, 0f, 0.45f, 0f to rgba(240, 100, 150, .55f), 1f to rgba(240, 100, 150, 0f))); k.fillRect(-1f, -1f, 3f, 3f) }
            veins(k, fore, rgba(70, 40, 48, .85f), 0.012f); edge(k, path, hex(0x4a2a32), if (fore) 0.06f else 0.05f)
            if (fore) {
                k.fs(hex(0x4a2a32)); k.beginPath(); k.moveTo(0.62f, -0.95f); k.quadTo(0.95f, -0.6f, 1.1f, -0.55f); k.lineTo(1.2f, -1.1f); k.fill()
                k.fs(rgba(255, 255, 250, .95f)); ell(k, 0.82f, -0.72f, 0.1f, 0.035f, 0.7f)
            } else { k.fs(rgba(235, 120, 80, .9f)); dotsAlong(k, arrayOf(0.7f to 0.35f, 0.6f to 0.58f, 0.45f to 0.74f, 0.28f to 0.8f), 7, 0.018f) }
        },
        "monarch" to Species(Fore(1.04f, -0.92f, 0.72f, -0.05f), Hind(0.8f, 0.14f, 0.86f), hex(0x17110f)) { k, fore, path ->
            grad(k, hex(0xe8661a), hex(0xffb347)); veins(k, fore, hex(0x17110f), 0.03f); edge(k, path, hex(0x17110f), 0.11f)
            if (fore) {
                k.fs(hex(0x17110f)); k.beginPath(); k.moveTo(0.6f, -0.95f); k.quadTo(0.85f, -0.55f, 1.12f, -0.42f); k.lineTo(1.2f, -1.1f); k.fill()
                k.fs(hex(0xfff6e8)); for ((x, y) in arrayOf(0.8f to -0.74f, 0.88f to -0.66f, 0.94f to -0.58f, 0.72f to -0.8f, 0.76f to -0.6f)) k.dot(x, y, 0.026f)
                k.fs(hex(0xf7c070)); for ((x, y) in arrayOf(0.68f to -0.62f, 0.74f to -0.52f)) k.dot(x, y, 0.035f)
            }
            k.fs(hex(0xfff6e8))
            dotsAlong(k, if (fore) arrayOf(0.98f to -0.5f, 0.9f to -0.25f, 0.74f to -0.08f) else arrayOf(0.78f to 0.2f, 0.7f to 0.5f, 0.5f to 0.74f, 0.26f to 0.82f), 9, 0.02f, 0.05f)
        },
        "morpho" to Species(Fore(1.05f, -0.85f, 0.78f, -0.06f), Hind(0.86f, 0.2f, 0.86f), hex(0x2a2026), flash = true) { k, fore, path ->
            val cy = if (fore) -0.35f else 0.3f
            k.fs(k.rad(0.3f, cy, 0f, 0.9f, 0f to hex(0x9fe8ff), 0.45f to hex(0x2f8cf0), 1f to hex(0x1440a8))); k.fillRect(-1f, -1.2f, 3f, 3f)
            veins(k, fore, rgba(10, 30, 90, .35f), 0.012f); edge(k, path, hex(0x0e1424), if (fore) 0.16f else 0.12f)
            k.fs(rgba(255, 255, 255, .8f))
            dotsAlong(k, if (fore) arrayOf(0.98f to -0.72f, 0.92f to -0.4f, 0.8f to -0.14f) else arrayOf(0.82f to 0.3f, 0.66f to 0.6f, 0.4f to 0.78f), 6, 0.018f, 0.08f)
        },
        "rose" to Species(Fore(1.02f, -0.95f, 0.7f, -0.05f), Hind(0.74f, 0.12f, 0.8f, tail = true), hex(0xd2335f)) { k, fore, _ ->
            grad(k, hex(0x18100f), hex(0x2a1c1e))
            if (fore) {
                k.ss(rgba(240, 225, 230, .32f)); k.lw = 0.05f; k.cap = android.graphics.Paint.Cap.ROUND
                for (i in 0 until 6) k.line(0.3f + i * 0.1f, -0.1f - i * 0.08f, 0.5f + i * 0.1f, -0.32f - i * 0.1f)
            } else {
                k.fs(hex(0xf2557f))
                for (e in arrayOf(floatArrayOf(0.36f, 0.2f, 0.08f), floatArrayOf(0.56f, 0.3f, 0.075f), floatArrayOf(0.62f, 0.5f, 0.065f), floatArrayOf(0.46f, 0.62f, 0.06f), floatArrayOf(0.3f, 0.66f, 0.05f))) ell(k, e[0], e[1], e[2], e[2] * 0.75f, 0.4f)
                k.fs(rgba(255, 255, 255, .6f)); ell(k, 0.22f, 0.36f, 0.07f, 0.045f, 0.6f)
            }
            veins(k, fore, rgba(80, 60, 66, .6f), 0.012f)
        },
        "peacock" to Species(Fore(1.0f, -0.88f, 0.74f, -0.05f), Hind(0.8f, 0.18f, 0.82f), hex(0x2a1a16)) { k, fore, path ->
            grad(k, hex(0x7a1a1a), hex(0xb8342a)); veins(k, fore, rgba(40, 10, 10, .35f), 0.014f); edge(k, path, hex(0x3a2a26), 0.07f)
            if (fore) {
                eyespot(k, 0.78f, -0.62f, 0.17f, intArrayOf(hex(0x2a1a16), hex(0xf4d24a), hex(0x3a6ad8), hex(0xe8f0ff), hex(0x1a1214)))
                k.fs(hex(0x1a1214)); for (x in floatArrayOf(0.35f, 0.5f)) ell(k, x, -0.55f - x * 0.2f, 0.06f, 0.03f, 0.6f)
            } else eyespot(k, 0.5f, 0.42f, 0.17f, intArrayOf(hex(0x1a1214), hex(0x5a6a8a), hex(0x2a4ab0), hex(0x1a1214), hex(0xc8d4f0)))
        },
    )

    /** A wing picture: [layer] spans ([x0], [y0]) to ([x0] + w, [y0] + h) in wing units. */
    private class Sprite(val layer: Layer, val x0: Float, val y0: Float)

    private fun paintWing(sp: Species, fore: Boolean): Sprite {
        val path = if (fore) forePath(sp.fore) else hindPath(sp.hind)
        val x0 = -0.05f
        val y0 = if (fore) -1.08f else -0.12f
        val wU = 1.25f
        val hU = if (fore) 1.12f else 1.18f
        val l = Sk.layer(wU, hU, WING_PX) { k ->
            k.translate(-x0, -y0)
            k.save(); k.clip(path); sp.paint(k, fore, path)
            // a fine dusting of scales so the colour isn't flat
            val r = Rnd(if (fore) 3 else 5)
            for (i in 0 until 500) {
                k.fs(if (r.f() < 0.5f) rgba(0, 0, 0, r.f() * 0.06f) else rgba(255, 255, 255, r.f() * 0.06f))
                k.fillRect(r.f() * 1.2f - 0.05f, y0 + r.f() * hU, 0.012f, 0.008f)
            }
            // the wing root is darker and furred
            k.fs(k.rad(0.04f, 0f, 0f, 0.35f, 0f to rgba(20, 12, 14, .55f), 1f to rgba(20, 12, 14, 0f))); k.fillRect(-0.1f, -0.5f, 0.6f, 1f)
            k.restore()
            // fine dark edge, then a fringe of pale hairs
            k.ss(rgba(20, 12, 14, .75f)); k.lw = 0.012f; k.stroke(path)
            k.ss(rgba(255, 250, 245, .35f)); k.lw = 0.006f; k.dash = floatArrayOf(0.006f, 0.012f); k.stroke(path); k.dash = null
        }
        return Sprite(l, x0, y0)
    }

    /** A soft-focus copy of [s], blurred by [blur] wing units, at [res] pixels per unit. */
    private fun soft(s: Sprite, blur: Float, res: Float, tint: Int? = null): Sprite {
        val pad = blur * 3f
        val l = Sk.layer(s.layer.w + pad * 2, s.layer.h + pad * 2, res) { k ->
            k.blurred(blur) {
                k.draw(s.layer, pad, pad)
                if (tint != null) { k.op = Op.SRC_IN; k.fs(tint); k.fillRect(0f, 0f, s.layer.w + pad * 2, s.layer.h + pad * 2); k.op = Op.OVER }
            }
        }
        return Sprite(l, s.x0 - pad, s.y0 - pad)
    }

    private fun paintBody(sp: Species): Sprite {
        val l = Sk.layer(0.6f, 1.5f, WING_PX) { k ->
            k.translate(0.3f, 0.95f)
            k.fs(sp.body); ell(k, 0f, 0.26f, 0.045f, 0.3f, 0f)
            k.ss(rgba(255, 255, 255, .15f)); k.lw = 0.01f; for (i in 0 until 5) k.line(-0.04f, 0.08f + i * 0.08f, 0.04f, 0.08f + i * 0.08f)
            k.fs(hex(0x231a1e)); ell(k, 0f, -0.06f, 0.065f, 0.13f, 0f)
            k.fs(rgba(220, 210, 200, .25f))
            for (i in 0 until 40) { val a = i * 2.4f; val r = (i % 7) * 0.008f; k.fillRect(cos(a) * r - 0.004f, -0.06f + sin(a) * r * 1.8f, 0.008f, 0.02f) }
            k.fs(hex(0x231a1e)); k.dot(0f, -0.22f, 0.05f)
            k.ss(hex(0x231a1e)); k.lw = 0.014f
            for (s in floatArrayOf(1f, -1f)) {
                k.beginPath(); k.moveTo(0.02f * s, -0.26f); k.quadTo(0.1f * s, -0.55f, 0.22f * s, -0.8f); k.stroke()
                k.fs(hex(0x231a1e)); ell(k, 0.225f * s, -0.81f, 0.02f, 0.035f, s * 0.5f)
            }
        }
        return Sprite(l, -0.3f, -0.95f)
    }

    private class Wings(val fore: Sprite, val hind: Sprite, val body: Sprite, val softFore: Sprite, val softHind: Sprite, val haloFore: Sprite, val haloHind: Sprite, val flash: Boolean)

    private val wings: Map<String, Wings> by lazy {
        species.mapValues { (_, sp) ->
            val f = paintWing(sp, true)
            val h = paintWing(sp, false)
            Wings(f, h, paintBody(sp), soft(f, 5f / 120f, 80f), soft(h, 5f / 120f, 80f), soft(f, 10f / 120f, 40f, hex(0xfff1dc)), soft(h, 10f / 120f, 40f, hex(0xfff1dc)), sp.flash)
        }
    }

    // ---------- the garden ----------
    private fun backdrop(): Layer = cached("back", SW, SH, 0.5f) { k ->
        // a luminous sky: blush at the top, warm peach light low on the right, lilac at the foot
        k.fs(k.lin(0f, 0f, 0f, SH, 0f to hex(0xfbd3e3), 0.35f to hex(0xf9bcd3), 0.7f to hex(0xf4a9c6), 1f to hex(0xd99ac8))); k.fillRect(0f, 0f, SW, SH)
        k.fs(k.rad(900f, 380f, 0f, 1100f, 0f to rgba(255, 246, 228, .95f), 0.25f to rgba(255, 225, 210, .45f), 1f to rgba(255, 220, 210, 0f))); k.fillRect(0f, 0f, SW, SH)
        // far blossom trees and a hazy hill, soft and out of focus
        val r = Rnd(12)
        k.blurred(28f) {
            k.fs(rgba(214, 150, 190, .55f)); k.beginPath(); k.moveTo(0f, 1700f); k.quadTo(300f, 1540f, 620f, 1640f); k.quadTo(880f, 1720f, SW, 1600f); k.lineTo(SW, SH); k.lineTo(0f, SH); k.fill()
            for (i in 0 until 14) {
                val x = r.f() * SW; val y = 1480f + r.f() * 260f; val rr = 110f + r.f() * 150f
                k.fs(rgba(240 + (r.f() * 15).toInt(), 170 + (r.f() * 50).toInt(), 195 + (r.f() * 25).toInt(), .6f)); k.oval(x, y, rr * 1.3f, rr)
            }
            for (i in 0 until 26) { val x = r.f() * SW; val y = 1420f + r.f() * 320f; val rr = 30f + r.f() * 50f; k.fs(rgba(255, 236, 242, .5f)); k.dot(x, y, rr) }
            k.fs(k.lin(0f, 1800f, 0f, 2100f, 0f to rgba(160, 190, 140, 0f), 1f to rgba(160, 190, 140, .55f))); k.fillRect(0f, 1800f, SW, SH)
        }
        // bokeh: round discs of light, soft, a few with bright rims
        k.saved {
            k.op = Op.SCREEN
            for (i in 0 until 46) {
                val x = r.f() * SW; val y = r.f() * SH * 0.85f; val rr = 20f + r.f() * 70f; val a = 0.1f + r.f() * 0.22f
                k.fs(k.rad(x, y, rr * 0.2f, rr, 0f to rgba(255, 240, 245, a * 0.6f), 0.85f to rgba(255, 240, 245, a), 1f to rgba(255, 240, 245, 0f))); k.dot(x, y, rr)
            }
        }
        // a meadow at the foot, soft
        k.blurred(10f) {
            k.cap = android.graphics.Paint.Cap.BUTT
            for (i in 0 until 180) {
                val x = r.f() * SW; val y = 1900f + r.f() * 380f; val h = 80f + r.f() * 200f
                k.ss(rgba(100 + (r.f() * 40).toInt(), 140 + (r.f() * 40).toInt(), 95 + (r.f() * 30).toInt(), .55f)); k.lw = 5f + r.f() * 5f
                k.beginPath(); k.moveTo(x, SH); val cx = x + (r.f() - 0.5f) * 40f; val ex = x + (r.f() - 0.5f) * 60f; k.quadTo(cx, y + h * 0.3f, ex, y); k.stroke()
            }
            for (i in 0 until 40) { k.fs(if (r.f() < 0.5f) rgba(255, 240, 245, .7f) else rgba(246, 170, 200, .7f)); val x = r.f() * SW; val y = 1960f + r.f() * 300f; k.dot(x, y, 8f + r.f() * 10f) }
        }
    }

    private fun shade(col: Int, f: Float): Int {
        fun m(v: Int): Float = (if (f < 0) v * (1 + f) else v + (255 - v) * f).coerceIn(0f, 255f).toInt().toFloat()
        return rgbf(m((col shr 16) and 255), m((col shr 8) and 255), m(col and 255))
    }

    /** One flower: broad petals with notched tips (cosmos) or round (blossom), shaded from a deeper heart to a pale rim. */
    private fun flower(k: Sk, x: Float, y: Float, r: Float, col: Int, centre: Int, petals: Int = 8, rot: Float = 0f, shadow: Boolean = true) {
        val notched = petals > 5
        k.save(); k.translate(x, y)
        val sh = if (shadow) rgba(120, 40, 80, .28f) else 0
        k.shadowColor = sh; k.shadowBlur = r * 0.25f; k.shadowY = r * 0.08f
        for (pass in 0 until 2) {
            var i = pass
            while (i < petals) {
                val a = rot + i * PIF * 2f / petals + sin(i * 7.3f) * 0.08f
                val l = r * (0.92f + sin(i * 3.1f) * 0.08f)
                val w = r * (if (notched) 0.3f else 0.36f)
                k.save(); k.rotate(a)
                k.fs(k.lin(0f, 0f, l, 0f, 0f to shade(col, -0.35f), 0.35f to (col or (0xFF shl 24)), 1f to shade(col, 0.45f)))
                k.beginPath(); k.moveTo(r * 0.08f, 0f); k.bezTo(l * 0.4f, -w * 1.1f, l * 0.85f, -w, l, -w * 0.55f)
                if (notched) { k.lineTo(l * 0.94f, -w * 0.25f); k.lineTo(l * 1.02f, 0f); k.lineTo(l * 0.94f, w * 0.25f); k.lineTo(l, w * 0.55f) } else k.quadTo(l * 1.08f, 0f, l, w * 0.55f)
                k.bezTo(l * 0.85f, w, l * 0.4f, w * 1.1f, r * 0.08f, 0f); k.fill()
                k.shadowColor = 0
                k.ss(rgba(150, 50, 90, .18f)); k.lw = max(1f, r * 0.015f)
                for (o in floatArrayOf(-0.35f, 0f, 0.35f)) { k.beginPath(); k.moveTo(r * 0.2f, 0f); k.quadTo(l * 0.6f, o * w * 0.6f, l * 0.92f, o * w); k.stroke() }
                k.fs(rgba(255, 255, 255, .25f)); ell(k, l * 0.6f, -w * 0.3f, l * 0.22f, w * 0.18f, -0.1f)
                k.restore(); k.shadowColor = sh
                i += 2
            }
        }
        k.shadowColor = 0
        k.fs(k.rad(-r * 0.05f, -r * 0.05f, 0f, r * 0.22f, 0f to hex(0xffe98a), 0.7f to centre, 1f to hex(0xc98a1a))); k.dot(0f, 0f, r * 0.2f)
        k.fs(rgba(140, 80, 10, .55f))
        for (i in 0 until 26) { val a = i * 2.4f; val d = sqrt(i / 26f) * r * 0.17f; k.dot(cos(a) * d, sin(a) * d, max(1f, r * 0.022f)) }
        k.restore()
    }

    /** Front layer, sharp: a blossom branch reaching in from the top left, cosmos flowers rising at the foot. */
    private fun front(): Layer = cached("front", SW, SH, 1f) { k ->
        val r = Rnd(31)
        k.ss(hex(0x5a3a3a)); k.cap = android.graphics.Paint.Cap.ROUND
        fun twig(x0: Float, y0: Float, x1: Float, y1: Float, w: Float) { k.lw = w; k.beginPath(); k.moveTo(x0, y0); k.quadTo((x0 + x1) / 2 + 20f, (y0 + y1) / 2 - 30f, x1, y1); k.stroke() }
        // the branch comes in under the clock
        k.save(); k.translate(0f, 350f)
        twig(-40f, 160f, 420f, 430f, 26f); twig(150f, 270f, 260f, 520f, 12f); twig(300f, 360f, 520f, 300f, 10f); twig(380f, 420f, 640f, 560f, 9f); twig(60f, 200f, 120f, 40f, 10f)
        k.ss(rgba(255, 220, 220, .25f)); k.lw = 4f; k.beginPath(); k.moveTo(-40f, 150f); k.quadTo(200f, 250f, 410f, 420f); k.stroke()
        // blossoms in clusters, buds, a few leaves
        for ((x, y) in arrayOf(372f to 440f, 250f to 500f, 520f to 300f, 630f to 552f, 120f to 60f, 200f to 300f, 450f to 360f, 80f to 220f, 560f to 470f)) {
            for (q in 0 until 3) {
                val dx = (r.f() - 0.5f) * 70f
                val dy = (r.f() - 0.5f) * 50f
                if (q > 0 && x == 372f) continue
                val m = if (q > 0) 1f else 0f
                val rr = 34f + r.f() * 12f
                val col = if (r.f() < 0.5f) 0xfbd0de else 0xffe6ee
                flower(k, x + dx * m, y + dy * m, rr, col, hex(0xf6d04a), 5, r.f() * 6f)
            }
            k.fs(hex(0xe07a9a)); ell(k, x + 50f, y - 30f, 9f, 13f, 0.6f)
        }
        k.fs(rgba(110, 150, 90, .85f))
        for (e in arrayOf(floatArrayOf(300f, 400f, 0.8f), floatArrayOf(470f, 330f, -0.4f), floatArrayOf(180f, 460f, 2.2f))) ell(k, e[0], e[1], 40f, 14f, e[2])
        k.restore()
        // cosmos at the foot (their heads kept above the tab bar): stems, feathery leaves, open flowers
        for (f in FLOWERS) {
            val x = f[0]; val y = f[1]
            k.ss(hex(0x5f8a5a)); k.lw = 7f; k.beginPath(); k.moveTo(x + 30f, SH + 20f); k.quadTo(x - 20f, y + 140f, x, y); k.stroke()
            k.lw = 2.5f
            for (i in 0 until 6) { val yy = y + 80f + i * 40f; val s = if (i % 2 == 1) 1f else -1f; k.beginPath(); k.moveTo(x + 5f, yy); k.quadTo(x + s * 40f, yy - 20f, x + s * 70f, yy - 6f); k.stroke() }
            flower(k, x, y, f[2], f[3].toInt(), hex(0xf6d04a), 8, x * 0.01f)
        }
        // very near, out of focus: a big blossom spray at the top right and a cosmos head at the bottom left
        k.alpha = 0.92f
        k.blurred(18f) {
            k.ss(hex(0x4a2c30)); k.lw = 34f; k.cap = android.graphics.Paint.Cap.ROUND
            k.beginPath(); k.moveTo(SW + 60f, 640f); k.quadTo(940f, 700f, 820f, 860f); k.stroke()
            for (e in arrayOf(floatArrayOf(1010f, 600f, 95f), floatArrayOf(880f, 780f, 110f), floatArrayOf(1060f, 820f, 85f), floatArrayOf(790f, 900f, 70f))) flower(k, e[0], e[1], e[2], 0xfbd0de, hex(0xf6d04a), 5, e[0], shadow = false)
            flower(k, 40f, 2230f, 210f, 0xf39bbd, hex(0xf6d04a), 8, 0.3f, shadow = false)
        }
        k.alpha = 1f
    }

    private val petal: Layer by lazy {
        Sk.layer(60f, 60f, 1f) { k ->
            k.fs(k.lin(0f, 0f, 60f, 60f, 0f to hex(0xfff0f5), 1f to hex(0xf6b3c9)))
            k.beginPath(); k.moveTo(30f, 6f); k.quadTo(56f, 26f, 30f, 54f); k.quadTo(4f, 26f, 30f, 6f); k.fill()
        }
    }

    /** Soft light falling from the sun at the top right. */
    private fun rays(): Layer = cached("rays", SW, SH, 0.25f) { k ->
        k.blurred(30f) {
            k.op = Op.LIGHTER
            for (i in 0 until 7) {
                val a = 1.95f + i * 0.09f
                val w = 0.02f + (i % 3) * 0.012f
                k.fs(k.lin(900f, 380f, 900f + cos(a) * 2400f, 380f + sin(a) * 2400f, 0f to rgba(255, 248, 235, .3f), 1f to rgba(255, 248, 235, 0f)))
                k.beginPath(); k.moveTo(900f, 380f); k.lineTo(900f + cos(a - w) * 2600f, 380f + sin(a - w) * 2600f); k.lineTo(900f + cos(a + w) * 2600f, 380f + sin(a + w) * 2600f); k.closePath(); k.fill()
            }
            k.op = Op.OVER
        }
    }

    // ---------- the butterflies ----------
    /** Who flies where. depth < 1 is far (small, soft, paler), > 1 near. A percher spends part of its time resting on a flower. */
    private class Fly(val sp: String, val depth: Float, val y: Float = 0f, val speed: Float = 0f, val ph: Float, val perch: Int = -1)

    private val flies = listOf(
        Fly("glasswing", 0.55f, y = 0.2f, speed = 0.012f, ph = 0.1f),
        Fly("rose", 0.6f, y = 0.7f, speed = -0.01f, ph = 0.6f),
        Fly("monarch", 0.7f, y = 0.42f, speed = 0.014f, ph = 0.35f),
        Fly("glasswing", 1.0f, y = 0.55f, speed = -0.016f, ph = 0.8f),
        Fly("morpho", 1.05f, y = 0.33f, speed = 0.018f, ph = 0.2f),
        Fly("peacock", 1.0f, perch = 0, ph = 0.0f),
        Fly("glasswing", 0.95f, perch = 1, ph = 0.5f),
        Fly("rose", 1.15f, y = 0.62f, speed = 0.02f, ph = 0.45f),
    )

    private fun place(k: Sk, s: Sprite) = k.draw(s.layer, s.x0, s.y0)

    private fun drawFly(k: Sk, f: Fly, t: Float) {
        val w = wings.getValue(f.sp)
        val scale = 0.62f * (0.55f + f.depth * 0.6f)
        val x: Float
        var y: Float
        val head: Float
        val open: Float
        if (f.perch >= 0) {
            // rest on the flower, wings slowly opening and closing; then a loop round the garden and back
            val px = PERCH[f.perch * 2]
            val py = PERCH[f.perch * 2 + 1]
            val cyc = fmod(t / 26f + f.ph, 1f)
            val dir = if (f.perch > 0) -1f else 1f
            if (cyc < 0.45f) {
                x = px; y = py - 8f; head = -0.25f + (if (f.perch > 0) 0.4f else 0f)
                val b = sin(t * 0.9f + f.ph * 9f)
                open = if (b > 0.3f) 1f else 0.15f + 0.85f * max(0f, (b + 1f) / 1.3f)
            } else {
                val v = (cyc - 0.45f) / 0.55f
                val a = v * PIF * 2f
                val lift = sin(v * PIF)
                x = px + sin(a) * 320f * dir + sin(t * 2.1f) * 12f
                y = py - lift * 520f + sin(t * 2.7f + f.ph) * 16f
                val dx = cos(a) * 320f * dir
                val dy = -cos(v * PIF) * 520f
                head = (atan2(dx, -dy) * 0.5f).coerceIn(-0.9f, 0.9f)
                open = 0.15f + 0.85f * (0.5f + 0.5f * sin(t * 15f + f.ph * 10f))
            }
        } else {
            val span = SW + 400f
            val p = fmod(f.ph + t * abs(f.speed), 1f)
            x = if (f.speed > 0) p * span - 200f else SW + 200f - p * span
            val wy = sin(t * 0.6f + f.ph * 9f) * 60f + sin(t * 1.7f + f.ph * 3f) * 22f
            y = f.y * SH + wy
            head = (if (f.speed > 0) 1f else -1f) * 0.5f + cos(t * 0.6f + f.ph * 9f) * 0.3f
            // bursts of flapping, then a short glide with the wings held open
            val beat = sin(t * (13f + f.depth * 2f) + f.ph * 10f)
            val glide = sin(t * 0.45f + f.ph * 7f) > 0.55f
            open = if (glide) 0.95f else 0.15f + 0.85f * (0.5f + 0.5f * beat)
            if (!glide) y -= max(0f, beat) * 6f
        }
        val softly = f.depth < 0.8f
        val fore = if (softly) w.softFore else w.fore
        val hind = if (softly) w.softHind else w.hind
        val a0 = min(1f, 0.55f + f.depth * 0.5f)
        val u = 160f * scale // design units per wing unit
        val of = max(0.07f, open)
        val oh = max(0.07f, min(1f, open * 1.08f))
        k.save(); k.translate(x, y); k.rotate(head); k.alpha = a0
        // a warm halo the shape of the wings, so near butterflies seem lit by the low sun
        if (!softly) for (side in floatArrayOf(1f, -1f)) {
            k.save(); k.op = Op.SCREEN; k.alpha = 0.5f
            k.scale(side * oh * u, u); place(k, w.haloHind)
            k.scale(of / oh, 1f); place(k, w.haloFore)
            k.restore()
        }
        for (side in floatArrayOf(1f, -1f)) {
            // the hindwing trails the forewing a little; both narrow as they lift towards edge-on
            k.save(); k.scale(side * oh * u, u); place(k, hind); k.restore()
            k.save(); k.scale(side * of * u, u); place(k, fore)
            if (w.flash) { k.op = Op.LIGHTER; k.alpha = max(0f, sin(open * PIF * 1.2f)) * 0.35f; place(k, fore) }
            k.restore()
        }
        k.alpha = a0; k.scale(u, u); place(k, w.body)
        k.restore()
    }

    private val petals = Array(22) { i -> val r = Rnd(100 + i); floatArrayOf(r.f() * SW, 0.5f + r.f() * 0.9f, 30f + r.f() * 50f, r.f() * 100f, 30f + r.f() * 60f) }

    override fun draw(k: Sk, t: Float) {
        k.draw(backdrop(), 0f, 0f, SW, SH)
        k.saved { k.alpha = 0.55f + 0.25f * sin(t * 0.25f); k.op = Op.SCREEN; k.draw(rays(), 0f, 0f, SW, SH) }
        for (f in flies) if (f.depth < 1f) drawFly(k, f, t)
        // drifting petals, spinning slowly as they fall
        for (p in petals) {
            val y = fmod(t * p[2] + p[3] * 40f, SH + 200f) - 100f
            val x = p[0] + sin(t * 0.7f + p[3]) * p[4]
            k.save(); k.translate(x, y); k.rotate(t * 0.8f + p[3]); k.scale(p[1] * cos(t * 1.3f + p[3]), p[1]); k.alpha = 0.85f; k.draw(petal, -30f, -30f); k.restore()
        }
        // the front layer sways a touch in the breeze
        k.saved { k.translate(0f, 160f); k.rotate(sin(t * 0.5f) * 0.004f); k.translate(0f, -160f); k.draw(front(), 0f, 0f, SW, SH) }
        for (f in flies) if (f.depth >= 1f) drawFly(k, f, t)
        // sparkles of pollen in the light
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 30) {
                val f = (i * 0.618f) % 1f
                val g = (i * 0.755f) % 1f
                val p = fmod(t / (22f + 14f * g) + f, 1f)
                val x = 300f + g * 760f + sin(t * 0.4f + i) * 30f
                val y = 1900f - p * 1600f
                val a = sin(PIF * p) * (0.4f + 0.4f * sin(t * 2f + i))
                if (a <= 0f) continue
                k.fs(rgba(255, 250, 235, a)); k.dot(x, y, 2.5f + 2f * f)
            }
        }
    }

    private companion object {
        /** Pixels per wing unit in the sharp wing pictures. */
        const val WING_PX = 160f
        val FLOWERS = arrayOf(
            floatArrayOf(230f, 1880f, 70f, 0xf8c6d8.toFloat()), floatArrayOf(520f, 1930f, 84f, 0xffffff.toFloat()), floatArrayOf(840f, 1860f, 76f, 0xf39bbd.toFloat()),
            floatArrayOf(980f, 1990f, 60f, 0xf8c6d8.toFloat()), floatArrayOf(90f, 2010f, 58f, 0xf39bbd.toFloat()),
        )
        /** Where butterflies come to rest: the white cosmos, and a blossom on the branch. */
        val PERCH = floatArrayOf(520f, 1930f, 372f, 790f)
    }
}
