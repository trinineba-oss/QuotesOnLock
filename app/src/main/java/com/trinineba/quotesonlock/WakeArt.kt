package com.trinineba.quotesonlock

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min

/**
 * The wake for a new quote (see [QuoteWake]) of the themes that are not drawn scenes: the painted, photographed and
 * shader themes. Each is drawn on top of its theme in the drawn scenes' [SW] x [SH] design space, laid over the
 * screen the way those scenes are (covering it, centred).
 */
internal object WakeArt {
    private val sk = Sk(Canvas())

    /** Whether [theme] has a wake drawn here. */
    fun has(theme: AppTheme): Boolean = moment(theme) != null

    /** Draws [theme]'s wake [u] seconds in, over a [w] x [h] canvas at scene time [t]. */
    @Synchronized
    fun draw(theme: AppTheme, canvas: Canvas, w: Float, h: Float, u: Float, t: Float, d: Float) {
        val m = moment(theme) ?: return
        if (w < 2f || h < 2f) return
        val s = max(w / SW, h / SH)
        sk.reset(canvas)
        canvas.save()
        canvas.translate((w - SW * s) / 2f, (h - SH * s) / 2f)
        canvas.scale(s, s)
        runCatching { m(sk, u, t) }
        canvas.restore()
    }

    private fun moment(theme: AppTheme): ((Sk, Float, Float) -> Unit)? = when (theme) {
        AppTheme.BLACK -> { k, u, _ -> wakeStreak(k, u, 0.1f, 2.0f, -60f, 300f, SW + 60f, 300f, 0xc9a66b, 2.5f, 0.45f) }
        AppTheme.AURORA -> ::aurora
        AppTheme.BOOK -> ::pageTurn
        AppTheme.PINKFLIES -> ::butterfliesLift
        AppTheme.SPACE -> { k, u, _ -> wakeStreak(k, u, 0.15f, 1.3f, 980f, 140f, 120f, 760f, 0xf4f0ff, 4f, 0.5f) }
        AppTheme.WATER -> { k, u, _ -> pebble(k, u, 540f, 1860f, 0xffffff) }
        AppTheme.RAIN -> { k, u, _ -> racingDrops(k, u, day = true) }
        AppTheme.RAIN_NIGHT -> ::lightning
        AppTheme.NOOK -> ::nook
        AppTheme.SNOW -> ::snowGust
        AppTheme.CANDLE -> { k, u, _ -> flames(k, u, floatArrayOf(330f, 1210f, 540f, 1100f, 760f, 1250f)) }
        AppTheme.FIREFLIES -> ::firefliesScatter
        AppTheme.LAVENDER -> { k, u, _ -> wakeSweep(k, u, 0f, 2.6f, 0f, SW, 1250f, SH, 0xf0e0ff, 0.22f, 220f, 0.15f); wakeGust(k, u, 0.1f, 2.6f, SW, 1300f, 1900f, 10, 0xf6eeff, 0.3f, 2.5f) }
        AppTheme.CLOUDS -> { k, u, _ -> wakeSweep(k, u, 0f, 2.6f, 0f, SW, 1000f, SH, 0xfff0b0, 0.32f, 240f, 0.3f) }
        AppTheme.WAVES -> ::bigWave
        AppTheme.BAMBOO -> ::bambooBreeze
        AppTheme.ZEN -> ::templeBell
        AppTheme.DROP -> ::newDrop
        AppTheme.JELLY -> { k, u, _ -> val f = wakeFlash(u, 0.05f, 2.4f, 0.2f); wakeLight(k, 540f, 330f, 520f, 0x6ad8ff, 0.35f * f); wakeLight(k, 540f, 300f, 200f, 0xc8f4ff, 0.45f * f) }
        AppTheme.BLOSSOM -> { k, u, _ -> petals(k, u, 900f, 300f, intArrayOf(0xFFF8C8D8.toInt(), 0xFFF2A8C0.toInt(), 0xFFFFE4EC.toInt())) }
        AppTheme.MOUNTAINS -> { k, u, _ -> mistDrift(k, u, 1050f, 0xf0ecf6); wakeBirds(k, u, 0.2f, 2.6f, -60f, 640f, 1140f, 520f, 6, 18f, rgb(40, 36, 52), seed = 9) }
        AppTheme.LANTERNS, AppTheme.L_LANTERNS -> { k, u, _ -> newLantern(k, u, 560f, 1880f) }
        AppTheme.LEAVES -> { k, u, _ -> leaves(k, u, 540f, 1750f) }
        AppTheme.SEA -> ::fishSchool
        AppTheme.P_TETONS -> ::birdSkims
        AppTheme.P_MAROON -> { k, u, _ -> wakeSweep(k, u, 0f, 2.6f, 0f, SW, 0f, 1300f, 0xffe6b0, 0.35f, 260f, -0.5f) }
        AppTheme.P_BIGSUR -> { k, u, _ -> spray(k, u, 380f, 1500f) }
        AppTheme.P_MONUMENT -> { k, u, _ -> cloudShadow(k, u, 1150f) }
        AppTheme.P_LAKEDUSK -> ::firstStar
        AppTheme.P_AUTUMN -> { k, u, _ -> leaves(k, u, 560f, 1500f) }
        AppTheme.P_SNOW -> { k, u, _ -> snowPuff(k, u, 700f, 760f) }
        AppTheme.P_SUNFLOWERS -> { k, u, _ -> wakeSweep(k, u, 0f, 2.6f, 0f, SW, 0f, SH, 0xfff0a0, 0.3f, 260f, 0.4f) }
        AppTheme.P_PLAINS -> { k, u, _ -> wakeSweep(k, u, 0f, 2.6f, 0f, SW, 1100f, SH, 0xfff0c0, 0.25f, 200f, 0.1f); wakeGust(k, u, 0.1f, 2.6f, SW, 1250f, 1900f, 10, 0xfff4d8, 0.3f, 2.5f) }
        AppTheme.L_BLOSSOM -> { k, u, _ -> petals(k, u, 780f, 400f, intArrayOf(0xFFFFFFFF.toInt(), 0xFFF8DCE6.toInt())); wakeRings(k, u, 1.2f, 2.6f, 620f, 1640f, 160f, 0.2f, 0xffffff, 0.55f, 2f) }
        AppTheme.L_MEADOW -> ::butterflyPast
        AppTheme.L_CANDLE -> { k, u, _ -> flames(k, u, floatArrayOf(540f, 1000f)) }
        AppTheme.L_SPACE -> ::starRush
        AppTheme.L_KISS -> { k, u, _ -> wakeSweep(k, u, 0f, 2.6f, 0f, SW, 0f, SH, 0xffe08a, 0.38f, 220f, 0.6f) }
        AppTheme.VITRUVIAN -> ::vitruvianRedrawn
        else -> null
    }

    // ---- the moments ----

    private fun aurora(k: Sk, u: Float, t: Float) {
        if (u >= 2.6f) return
        val p = u / 2.6f
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 14) {
                val x = lerp(-300f, SW + 300f, ease(p)) - i * 48f
                val a = 0.16f * sinf(p * PIF) * (1f - i / 14f)
                val top = 140f + sinf(i * 0.9f + u * 2f) * 60f
                k.fs(k.lin(0f, top, 0f, top + 760f, 0f to hexa(0x9affc8, 0f), 0.3f to hexa(0x7affb4, a), 0.85f to hexa(0x6ad8a0, a * 0.5f), 1f to hexa(0x6ad8a0, 0f)))
                k.fillRect(x - 22f, top, 44f, 760f)
            }
        }
    }

    private fun pageTurn(k: Sk, u: Float, t: Float) {
        if (u <= 0.05f || u >= 2.4f) return
        val p = ease((u - 0.05f) / 2.35f)
        val x = lerp(SW + 120f, -260f, p)
        k.saved {
            // the turning leaf: a lighter page with a soft shadow under its edge
            k.fs(k.lin(x - 140f, 0f, x + 40f, 0f, 0f to hexa(0x5a4020, 0f), 0.75f to hexa(0x5a4020, 0.22f), 1f to hexa(0x5a4020, 0f))); k.fillRect(x - 140f, 0f, 180f, SH)
            k.fs(k.lin(x, 0f, x + 260f, 0f, 0f to hexa(0xfff6e0, 0.55f), 1f to hexa(0xf1e4c6, 0.0f))); k.fillRect(x, 0f, 260f, SH)
            k.ss(hexa(0xc8b088, 0.6f)); k.lw = 2f; k.line(x, 0f, x - 30f, SH)
        }
    }

    private fun butterfliesLift(k: Sk, u: Float, t: Float) {
        for (i in 0 until 8) {
            val q = (u - hashI(i * 3) * 0.6f) / 1.9f
            if (q <= 0f || q >= 1f) continue
            val x = 140f + hashI(i * 7) * 800f + sinf(q * 7f + i) * 50f
            val y = lerp(1950f, 250f, ease(q))
            k.saved {
                k.alpha = sinf(q * PIF).let { min(1f, it * 2f) }
                k.translate(x, y); k.rotate(sinf(q * 5f + i) * 0.3f)
                val mon = i % 2 == 0
                wakeButterfly(k, 46f, 0.5f + 0.5f * sinf(u * 24f + i), if (mon) rgb(232, 120, 30) else rgba(240, 240, 255, 0.55f), if (mon) rgb(246, 160, 60) else rgba(250, 210, 230, 0.5f), rgb(30, 20, 20))
            }
        }
    }

    private fun pebble(k: Sk, u: Float, x: Float, y: Float, rgb: Int) {
        if (u in 0.05f..0.4f) { val q = (u - 0.05f) / 0.35f; k.fs(hexa(rgb, 0.7f)); k.dot(x, lerp(y - 500f, y, q * q), 7f) }
        wakeRings(k, u, 0.4f, 2.6f, x, y, 330f, 0.28f, rgb, 0.5f, 3f, n = 4, gap = 0.25f)
        wakeLight(k, x, y, 120f, rgb, 0.3f * wakeFlash(u, 0.38f, 1.2f))
    }

    private fun racingDrops(k: Sk, u: Float, day: Boolean) {
        k.saved {
            for (i in 0 until 9) {
                val q = (u - hashI(i * 5) * 0.8f) / 1.5f
                if (q <= 0f || q >= 1f) continue
                val x = 80f + hashI(i * 13) * 920f + sinf(q * 9f + i) * 10f
                val y0 = 120f + hashI(i * 17) * 500f
                val y = y0 + ease(q) * (900f + hashI(i) * 500f)
                val a = sinf(q * PIF).let { min(1f, it * 2f) }
                k.ss(rgba(235, 242, 248, 0.35f * a)); k.lw = 9f; k.cap = Paint.Cap.ROUND; k.line(x, y0, x, y - 20f)
                k.fs(rgba(250, 252, 255, 0.85f * a)); k.dot(x, y, 11f)
                k.fs(rgba(60, 70, 80, 0.3f * a)); k.dot(x + 3f, y + 5f, 9f)
                k.fs(rgba(255, 255, 255, 0.9f * a)); k.dot(x - 3f, y - 4f, 3f)
            }
        }
    }

    private fun lightning(k: Sk, u: Float, t: Float) {
        val f = max(wakeFlash(u, 0.1f, 0.6f, 0.1f), 0.7f * wakeFlash(u, 0.75f, 1.6f, 0.1f))
        wakeWash(k, SW, SH, 0xdfe6ff, 0.32f * f)
        wakeLight(k, 700f, 250f, 900f, 0xc8d4ff, 0.3f * f)
    }

    private fun nook(k: Sk, u: Float, t: Float) {
        val f = wakeBell(u, 0f, 2.6f)
        wakeLight(k, 860f, 1150f, 380f, 0xffc070, 0.3f * f)
        k.saved {
            k.cap = Paint.Cap.ROUND
            for (i in 0 until 3) {
                val q = (u - 0.1f - i * 0.25f) / 2f
                if (q <= 0f || q >= 1f) continue
                k.ss(rgba(255, 245, 230, 0.35f * sinf(q * PIF))); k.lw = 9f - 2f * i
                k.beginPath()
                for (j in 0..20) {
                    val y = 1380f - q * 260f - j * 14f
                    val x = 640f + i * 14f + sinf(j * 0.35f + u * 3f + i) * j * 2.2f
                    if (j == 0) k.moveTo(x, y) else k.lineTo(x, y)
                }
                k.stroke()
            }
        }
    }

    private fun snowGust(k: Sk, u: Float, t: Float) {
        if (u >= 2.6f) return
        val p = u / 2.6f
        val g = sinf(p * PIF)
        k.saved {
            for (i in 0 until 140) {
                val x0 = hashI(i * 3) * (SW + 600f) - 300f
                val y0 = hashI(i * 7) * SH
                val x = fmod(x0 + ease(p) * 1400f + sinf(u * 2f + i) * 30f, SW + 600f) - 300f
                val y = y0 + sinf(p * 6f + i) * 90f + p * 120f
                val r = 2f + hashI(i * 11) * 5f
                k.fs(rgba(255, 255, 255, 0.8f * g)); k.dot(x, y, r)
                k.ss(rgba(255, 255, 255, 0.25f * g)); k.lw = r; k.line(x - 30f * g, y, x, y)
            }
        }
    }

    private fun flames(k: Sk, u: Float, at: FloatArray) {
        val f = wakeFlash(u, 0.1f, 2.5f, 0.3f)
        for (i in 0 until at.size / 2) {
            wakeLight(k, at[i * 2], at[i * 2 + 1], 380f, 0xffb060, 0.3f * f)
            wakeLight(k, at[i * 2], at[i * 2 + 1], 90f, 0xfff0c0, 0.5f * f)
        }
    }

    private fun firefliesScatter(k: Sk, u: Float, t: Float) {
        k.saved {
            k.op = Op.LIGHTER
            for (i in 0 until 40) {
                val a = hashI(i * 3) * 2f * PIF
                val out = wakeBell(u, 0f, 2.6f)
                val r = (80f + hashI(i * 7) * 520f) * out
                val x = 540f + cosf(a) * r + sinf(u * 3f + i) * 12f
                val y = 1250f + sinf(a) * r * 0.8f + cosf(u * 2.6f + i) * 12f
                val al = out * (0.5f + 0.5f * sinf(u * 9f + i * 2f))
                glowAt(k, x, y, 26f, 0xd8ff8a, 0.5f * al)
                k.fs(rgba(250, 255, 200, al)); k.dot(x, y, 4f)
            }
        }
    }

    private fun bigWave(k: Sk, u: Float, t: Float) {
        if (u >= 2.6f) return
        val up = if (u < 1.3f) ease(u / 1.3f) else 1f - ease((u - 1.3f) / 1.3f)
        val y = lerp(SH + 40f, 1560f, up)
        k.saved {
            k.op = Op.LIGHTER
            k.fs(k.lin(0f, y - 30f, 0f, y + 220f, 0f to hexa(0xffffff, 0f), 0.15f to hexa(0xffffff, 0.45f * up), 1f to hexa(0xd8e4f0, 0f)))
            k.beginPath(); k.moveTo(-50f, y); for (i in 0..12) { val x = i * 100f; k.lineTo(x, y + sinf(i * 1.3f + u * 2f) * 22f) }; k.lineTo(SW + 50f, y + 260f); k.lineTo(-50f, y + 260f); k.closePath(); k.fill()
            k.ss(hexa(0xffffff, 0.6f * up)); k.lw = 4f
            k.beginPath(); k.moveTo(-50f, y); for (i in 0..12) { val x = i * 100f; k.lineTo(x, y + sinf(i * 1.3f + u * 2f) * 22f) }; k.stroke()
        }
    }

    private fun bambooBreeze(k: Sk, u: Float, t: Float) {
        wakeGust(k, u, 0f, 2.4f, SW, 300f, 1700f, 12, 0xffffff, 0.35f, 3f)
        for (i in 0 until 2) {
            val q = (u - 0.3f - i * 0.4f) / 2f
            if (q <= 0f || q >= 1f) continue
            val x = 300f + i * 420f + sinf(q * 8f) * 70f + q * 200f
            val y = lerp(300f, 1500f, q)
            k.saved {
                k.translate(x, y); k.rotate(sinf(q * 8f + i) * 0.9f); k.alpha = sinf(q * PIF).let { min(1f, it * 2f) }
                k.fs(rgb(98, 140, 72)); k.beginPath(); k.moveTo(-60f, 0f); k.quadTo(0f, -16f, 60f, 0f); k.quadTo(0f, 16f, -60f, 0f); k.fill()
                k.ss(rgb(70, 104, 50)); k.lw = 2f; k.line(-56f, 0f, 56f, 0f)
            }
        }
    }

    private fun templeBell(k: Sk, u: Float, t: Float) {
        k.saved { k.op = Op.LIGHTER; wakeRings(k, u, 0f, 2.6f, 540f, 1420f, 520f, 0.5f, 0xffd890, 0.45f, 3f, n = 3, gap = 0.35f) }
        wakeLight(k, 540f, 1420f, 300f, 0xffd890, 0.25f * wakeFlash(u, 0f, 1.4f))
    }

    private fun newDrop(k: Sk, u: Float, t: Float) {
        if (u in 0f..0.5f) { val q = u / 0.5f; k.fs(rgba(230, 245, 255, 0.85f)); k.beginPath(); k.ellipse(540f, lerp(-40f, 1150f, q * q), 9f, 16f, 0f, 0f, 2f * PIF); k.fill() }
        wakeRings(k, u, 0.5f, 2.6f, 540f, 1150f, 420f, 0.22f, 0xd8f0ff, 0.5f, 2.5f, n = 4, gap = 0.22f)
        wakeLight(k, 540f, 1150f, 140f, 0xe8f6ff, 0.35f * wakeFlash(u, 0.48f, 1.2f))
    }

    private fun petals(k: Sk, u: Float, x: Float, y: Float, cols: IntArray) {
        wakeFlurry(k, u, 0f, 2.6f, x, y, 320f, -900f, 28, 18f, cols, seed = 3)
    }

    private fun leaves(k: Sk, u: Float, x: Float, y: Float) {
        wakeFlurry(k, u, 0f, 2.6f, x, y, 340f, 900f, 18, 26f, intArrayOf(0xFFD8642A.toInt(), 0xFFE8A030.toInt(), 0xFFB8401E.toInt()), seed = 6) { c, s, i ->
            c.fs(intArrayOf(0xFFD8642A.toInt(), 0xFFE8A030.toInt(), 0xFFB8401E.toInt())[i % 3])
            c.beginPath(); c.moveTo(0f, -s); c.quadTo(s * 0.9f, -s * 0.3f, 0f, s); c.quadTo(-s * 0.9f, -s * 0.3f, 0f, -s); c.fill()
            c.ss(rgba(90, 40, 10, 0.5f)); c.lw = 1.5f; c.line(0f, -s, 0f, s * 1.3f)
        }
    }

    private fun mistDrift(k: Sk, u: Float, y: Float, rgb: Int) {
        if (u >= 2.6f) return
        val p = u / 2.6f
        k.saved {
            k.blurred(50f) {
                k.fs(hexa(rgb, 0.4f * sinf(p * PIF)))
                k.beginPath(); k.ellipse(lerp(-400f, 1500f, ease(p)), y, 560f, 90f, 0f, 0f, 2f * PIF); k.fill()
            }
        }
    }

    private fun newLantern(k: Sk, u: Float, x0: Float, y0: Float) {
        if (u <= 0f) return
        val q = wakeRamp(u, 0f, 2.6f)
        val x = x0 + sinf(q * 4f) * 20f
        val y = lerp(y0, y0 - 900f, q)
        val a = min(1f, u * 3f) * (1f - wakeRamp(u, 2.2f, 2.6f) * 0.6f)
        wakeLight(k, x, y, 160f, 0xffa040, 0.4f * a)
        k.saved {
            k.alpha = a
            k.fs(k.lin(0f, y - 40f, 0f, y + 40f, 0f to rgb(255, 200, 110), 1f to rgb(230, 110, 40)))
            k.beginPath(); k.moveTo(x - 26f, y - 38f); k.lineTo(x + 26f, y - 38f); k.lineTo(x + 32f, y + 36f); k.lineTo(x - 32f, y + 36f); k.closePath(); k.fill()
            k.fs(rgba(255, 240, 200, 0.9f)); k.dot(x, y + 28f, 6f)
        }
        // its reflection, fading as it rises
        k.saved { k.alpha = a * (1f - q); k.op = Op.LIGHTER; glowAt(k, x, y0 + (y0 - y) * 0.3f + 40f, 70f, 0xffa040, 0.5f) }
    }

    private fun fishSchool(k: Sk, u: Float, t: Float) {
        if (u >= 2.6f) return
        val p = u / 2.6f
        k.saved {
            for (i in 0 until 22) {
                val lag = hashI(i * 3) * 0.2f
                val q = p * 1.2f - lag
                if (q <= 0f || q >= 1f) continue
                val x = lerp(-120f, SW + 120f, q) + (hashI(i * 5) - 0.5f) * 220f
                val y = 900f + (hashI(i * 7) - 0.5f) * 300f + sinf(q * 8f + i) * 30f - q * 200f
                k.saved {
                    k.translate(x, y); k.rotate(-0.15f)
                    k.fs(rgba(210, 236, 248, 0.75f)); k.beginPath(); k.ellipse(0f, 0f, 22f, 7f, 0f, 0f, 2f * PIF); k.fill()
                    k.beginPath(); k.moveTo(-18f, 0f); k.lineTo(-32f, -8f + sinf(u * 20f + i) * 3f); k.lineTo(-32f, 8f + sinf(u * 20f + i) * 3f); k.closePath(); k.fill()
                }
            }
        }
    }

    private fun birdSkims(k: Sk, u: Float, t: Float) {
        if (u >= 2.6f) return
        val p = u / 2.6f
        val x = lerp(-80f, SW + 80f, p)
        val wy = 1500f
        wakeBirds(k, u, 0f, 2.6f, -80f, wy - 30f, SW + 80f, wy - 30f, 1, 30f, rgb(30, 30, 34))
        k.saved {
            k.ss(rgba(255, 255, 255, 0.45f)); k.lw = 2.5f
            for (i in 0 until 6) {
                val rx = x - 120f - i * 110f
                if (rx < -60f) continue
                val r = 18f + i * 16f
                k.ss(rgba(255, 255, 255, 0.45f * (1f - i / 6f))); k.beginPath(); k.ellipse(rx, wy, r, r * 0.18f, 0f, 0f, 2f * PIF); k.stroke()
            }
        }
    }

    private fun spray(k: Sk, u: Float, x: Float, y: Float) {
        k.saved {
            for (i in 0 until 60) {
                val q = (u - 0.1f - hashI(i * 3) * 0.3f) / 1.6f
                if (q <= 0f || q >= 1f) continue
                val a = -PIF / 2f + (hashI(i * 7) - 0.5f) * 1.8f
                val v = 300f + hashI(i * 11) * 500f
                val px = x + cosf(a) * v * q
                val py = y + sinf(a) * v * q + 700f * q * q
                k.fs(rgba(255, 255, 255, 0.8f * (1f - q))); k.dot(px, py, 3f + hashI(i) * 6f)
            }
        }
        wakeLight(k, x, y - 60f, 260f, 0xffffff, 0.25f * wakeFlash(u, 0.1f, 1.6f))
    }

    private fun cloudShadow(k: Sk, u: Float, y: Float) {
        if (u >= 2.6f) return
        val p = u / 2.6f
        k.saved {
            k.op = Op.MULTIPLY
            k.blurred(70f) { k.fs(rgba(90, 70, 80, 0.45f * sinf(p * PIF))); k.beginPath(); k.ellipse(lerp(-700f, 1800f, ease(p)), y, 600f, 320f, 0.1f, 0f, 2f * PIF); k.fill() }
        }
    }

    private fun firstStar(k: Sk, u: Float, t: Float) {
        val a = wakeRamp(u, 0.1f, 0.9f) * (1f - wakeRamp(u, 1.9f, 2.6f))
        wakeGlints(k, u, 0.1f, 0f, floatArrayOf(760f, 360f), 40f, 0xfff8e8)
        wakeLight(k, 760f, 360f, 60f, 0xfff8e8, 0.6f * a)
        wakeLight(k, 760f, 1620f, 50f, 0xfff8e8, 0.35f * a * (0.7f + 0.3f * sinf(u * 11f)))
    }

    private fun snowPuff(k: Sk, u: Float, x: Float, y: Float) {
        k.saved {
            for (i in 0 until 50) {
                val q = (u - 0.1f - hashI(i * 3) * 0.25f) / 2f
                if (q <= 0f || q >= 1f) continue
                val px = x + (hashI(i * 7) - 0.5f) * 220f * (0.4f + q) + sinf(q * 6f + i) * 20f
                val py = y + q * (500f + hashI(i * 11) * 400f)
                k.fs(rgba(255, 255, 255, 0.85f * (1f - q))); k.dot(px, py, 3f + hashI(i) * 6f)
            }
        }
        k.saved { k.blurred(30f) { k.fs(rgba(255, 255, 255, 0.4f * wakeBell(u, 0.05f, 1.5f))); k.dot(x, y + 60f, 120f) } }
    }

    private fun butterflyPast(k: Sk, u: Float, t: Float) {
        if (u <= 0.1f || u >= 2.3f) return
        val q = (u - 0.1f) / 2.2f
        val x = lerp(-260f, SW + 260f, q)
        val y = 1250f - sinf(q * PIF) * 500f + sinf(q * 14f) * 40f
        k.saved {
            k.translate(x, y); k.rotate(0.9f + sinf(q * 6f) * 0.2f)
            k.blurred(6f) { wakeButterfly(k, 170f, 0.5f + 0.5f * sinf(u * 22f), rgb(236, 150, 40), rgb(248, 196, 90), rgb(40, 24, 16)) }
        }
    }

    private fun starRush(k: Sk, u: Float, t: Float) {
        if (u >= 2.6f) return
        val g = wakeBell(u, 0f, 2.6f)
        k.saved {
            k.op = Op.LIGHTER; k.cap = Paint.Cap.ROUND
            for (i in 0 until 50) {
                val a = hashI(i * 3) * 2f * PIF
                val d0 = 60f + hashI(i * 7) * 700f
                val d = d0 + fmod(u * (500f + hashI(i) * 600f), 1100f)
                val x = 540f + cosf(a) * d; val y = 1100f + sinf(a) * d
                val len = 20f + d * 0.12f
                k.ss(rgba(255, 240, 250, 0.6f * g)); k.lw = 2f + d * 0.003f
                k.line(x, y, x - cosf(a) * len, y - sinf(a) * len)
            }
        }
    }

    private fun vitruvianRedrawn(k: Sk, u: Float, t: Float) {
        val draw = wakeRamp(u, 0.05f, 1.6f)
        val fade = 1f - wakeRamp(u, 1.8f, 2.6f)
        if (draw <= 0f || fade <= 0f) return
        k.saved {
            k.op = Op.LIGHTER; k.cap = Paint.Cap.ROUND
            k.ss(hexa(0xffc870, 0.75f * fade)); k.lw = 5f
            k.beginPath(); k.arc(540f, 1020f, 470f, -PIF / 2f, -PIF / 2f + 2f * PIF * draw); k.stroke()
            val side = 760f; var x = 540f - side / 2f; var y = 1170f - side / 2f
            var left = side * 4f * draw
            k.beginPath(); k.moveTo(x, y)
            for ((dx, dy) in listOf(1f to 0f, 0f to 1f, -1f to 0f, 0f to -1f)) {
                val l = min(side, left); if (l <= 0f) break
                x += dx * l; y += dy * l; k.lineTo(x, y); left -= l
            }
            k.stroke()
        }
    }
}
