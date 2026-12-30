package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/**
 * A rare surprise: when a new quote arrives, a cartoon [Vincent] sometimes turns up in one of four pictures for about
 * nine seconds, and leaves nothing behind. He pops up in his own wheat field and paints it, peeks over the sunflowers'
 * leaves and tips his hat, lights a star from behind the church on the starry night, or strolls through the lavender.
 * About one new quote in [ODDS], and never twice in a day. He keeps above the tab bar and off the quote card.
 */
internal object VincentVisits {
    /** How long a visit lasts, in seconds. */
    const val SECONDS = 9f

    /** One new quote in this many brings him. */
    const val ODDS = 12

    /** A visit: the picture he is in, when it began (uptime ms), and how far up the picture it is moved, in design units. */
    class Visit(val theme: AppTheme, val start: Long, val up: Float = 0f)

    /** The app's own visit, read by the in-app background; null when there is none. */
    val inApp = mutableStateOf<Visit?>(null)

    /** Whether he can turn up in [theme]. In the app Starry Night fades into plain night where he would stand, so it is for the wallpaper only. */
    fun calls(theme: AppTheme, app: Boolean = false): Boolean = when (theme) {
        AppTheme.CLOUDS, AppTheme.P_SUNFLOWERS, AppTheme.LAVENDER -> true
        AppTheme.STARRY -> !app
        else -> false
    }

    /** Seconds into [v] at [now], or -1 when it is over or there is none. */
    fun progress(v: Visit?, now: Long = SystemClock.uptimeMillis()): Float = if (v == null) -1f else QuoteWake.progress(v.start, now, SECONDS)

    /**
     * How far up to move the visit in [theme] so that a quote card between [cardTop] and [cardBottom] (fractions of the
     * screen height) doesn't cover him: 0 for his usual place, or null if this picture has no room for him.
     */
    fun room(theme: AppTheme, cardTop: Float, cardBottom: Float): Float? {
        fun clear(up: Float) = cardBottom <= (TOP - up) / SH || cardTop >= (FOOT - up) / SH
        // Only the open fields have a second place further up; the church and the wheat are where they are.
        val places = if (theme == AppTheme.P_SUNFLOWERS || theme == AppTheme.LAVENDER) floatArrayOf(0f, HIGHER) else floatArrayOf(0f)
        return places.firstOrNull { clear(it) }
    }

    /** Whether the new quote [quote] brings him, on [today]. Each quote has one chance, however many places show it. */
    fun chance(prefs: QuotePrefs, quote: String, today: Long = Discovery.today(), random: Random = Random.Default): Boolean {
        if (!prefs.vincentVisits || prefs.vincentDay == today || prefs.vincentQuote == quote.hashCode()) return false
        prefs.vincentQuote = quote.hashCode()
        if (random.nextInt(ODDS) != 0) return false
        prefs.vincentDay = today
        return true
    }

    /** The app has moved on to [quote] with [theme] behind it. */
    fun newQuoteInApp(prefs: QuotePrefs, theme: AppTheme, quote: String, moving: Boolean) {
        inApp.value = if (moving && calls(theme, app = true) && chance(prefs, quote)) Visit(theme, SystemClock.uptimeMillis()) else null
    }

    // ---- drawing -------------------------------------------------------------------------------------

    /** The highest and lowest he reaches, in design units: under the quote on Today and above the tab bar. */
    private const val TOP = 1650f
    private const val FOOT = 2005f

    /** How far up his second place in the fields is. */
    private const val HIGHER = 400f

    private val sk = Sk(Canvas())

    /**
     * Draws the visit to [theme], [t] seconds in and moved [up] design units, over its picture on a [w] x [h] canvas.
     * All four pictures fill the height of a tall screen and are centred across it, so the design units do too.
     */
    @Synchronized
    fun draw(context: Context, theme: AppTheme, canvas: Canvas, w: Float, h: Float, t: Float, up: Float = 0f) {
        if (t < 0f || t > SECONDS || w < 2f || h < w) return
        val s = h / SH
        sk.reset(canvas)
        canvas.save()
        canvas.translate((w - SW * s) / 2f, 0f)
        canvas.scale(s, s)
        canvas.translate(0f, -up)
        if (theme == AppTheme.STARRY && StarryArt.tall(w, h)) {
            // The tall picture shows another part of the painting: move him with it.
            val p = StarryArt.whole(w, h)
            canvas.translate(((p[0] + p[2] / 2f) - w / 2f) / s, p[1] / s)
            canvas.translate(SW / 2f, 0f); canvas.scale(p[3] / h, p[3] / h); canvas.translate(-SW / 2f, 0f)
        }
        runCatching {
            when (theme) {
                AppTheme.CLOUDS -> wheat(sk, t)
                AppTheme.P_SUNFLOWERS -> sunflowers(sk, t) { c ->
                    // The picture itself, put back in screen units: its own leaves hide him.
                    c.scale(1f / s, 1f / s)
                    c.translate(-(w - SW * s) / 2f, 0f)
                    PaintedArt.draw(context, theme, c, w, h, 0f)
                }
                AppTheme.STARRY -> starry(sk, t)
                AppTheme.LAVENDER -> lavender(sk, t, (w / s - SW) / 2f)
                else -> Unit
            }
        }
        // Undo everything, even if a drawing stopped half way.
        while (canvas.saveCount > 1 && sk.pending) sk.restore()
        canvas.restore()
    }

    private fun smooth(a: Float, b: Float, x: Float) = ease(((x - a) / (b - a)).coerceIn(0f, 1f))

    /** 0 to 1 over [a]..[b], going a little past 1 and settling. */
    private fun spring(a: Float, b: Float, t: Float): Float {
        val x = ((t - a) / (b - a)).coerceIn(0f, 1f) - 1f
        return 1f + x * x * (2.5f * x + 1.5f)
    }

    /** 0, up to 1 for [a]..[b], and back to 0, taking [f] seconds each way. */
    private fun hold(t: Float, a: Float, b: Float, f: Float = 0.25f) = smooth(a, a + f, t) * (1f - smooth(b - f, b, t))

    private fun blinks(t: Float, vararg at: Float): Float {
        var m = 0f
        for (a in at) m = maxOf(m, 1f - abs(t - a) / 0.09f)
        return m
    }

    /** A shiver that starts at [at] and dies away, for what he brushes against. */
    private fun shiver(t: Float, at: Float) = if (t > at) exp(-(t - at) * 1.2f) * sin((t - at) * 9f) * 0.085f else 0f

    /**
     * Draws him with [figure] inside ([x], [y], [w], [h]), washes him with the picture's own light [tint], then cuts
     * away [hidden], so that whatever stands in front of him shows through, still moving.
     */
    private inline fun among(k: Sk, x: Float, y: Float, w: Float, h: Float, tint: Int, figure: () -> Unit, hidden: SPath.() -> Unit) = k.saved {
        k.beginPath(); k.path.rect(x, y, w, h); k.clip()
        k.saveLayer()
        k.saved { figure() }
        k.op = Op.SRC_ATOP
        k.fs(tint)
        k.fillRect(x, y, w, h)
        k.op = Op.DST_OUT
        k.fs(hex(0))
        k.beginPath()
        k.path.hidden()
        k.fill()
        k.restore()
    }

    /** A steady random number, 0 to 1, for place [n]. */
    private fun chaos(n: Int): Float { val x = sin(n * 127.1) * 43758.5453; return (x - floor(x)).toFloat() }

    /** Stalks standing in front of him from [x0] to [x1], rooted at [y] and up to [tall], swaying. */
    private fun SPath.stalks(x0: Float, x1: Float, y: Float, tall: Float, t: Float) {
        moveTo(x0, y + 200f)
        lineTo(x0, y)
        val step = 12f
        var x = x0
        var i = 0
        while (x < x1) {
            val edge = minOf(1f, (x - x0) / 60f, (x1 - x) / 60f)
            val h = tall * (0.45f + 0.55f * chaos(i + 3)) * edge
            val lean = (chaos(i + 40) - 0.5f) * step * 1.6f + 4f * sinf(t * 1.4f + i * 0.6f) * h / tall
            lineTo(x + step * 0.1f, y - h * 0.45f)
            quadTo(x + step * 0.3f, y - h * 0.6f, x + step * 0.5f + lean, y - h)
            quadTo(x + step * 0.75f, y - h * 0.7f, x + step * 0.95f, y - h * 0.45f)
            x += step
            i++
        }
        lineTo(x1, y + 200f)
        close()
    }

    /** Van Gogh's clouds: he pops up in the wheat with his easel, paints it, and looks round at us. */
    private fun wheat(k: Sk, t: Float) {
        val up = spring(0.5f, 1.25f, t) * (1f - smooth(7.7f, 8.4f, t))
        if (up < 0.01f) return
        val paint = hold(t, 1.6f, 5f, 0.3f)
        val us = 1f - hold(t, 1.3f, 5.1f, 0.35f)
        val dab = t * 7f
        val pose = Vincent.Pose(
            t, look = lerp(-0.85f, 0f, us), gaze = lerp(0.25f, 0f, us), tilt = lerp(-0.05f, 0.07f * hold(t, 5.4f, 7.6f), us),
            blink = blinks(t, 2.6f, 5.5f, 7f), smile = lerp(0.4f, 1f, us),
            right = Vincent.Hand(
                lerp(-108f + paint * 13f * sinf(dab * 0.9f), -62f, us), lerp(-128f + paint * 15f * sinf(dab * 0.57f + 1f), -150f, us),
            ) { c, x, y -> Vincent.brush(c, x, y, lerp(-2.75f, -1.7f, us), 0xF4C430) },
            left = Vincent.Hand(50f, -106f) { c, x, y -> Vincent.palette(c, x + 8f, y - 4f) }, leftFront = true,
        )
        among(k, 360f, 1600f, 430f, 420f, hexa(0xD69628, 0.1f), {
            k.translate(610f, 1985f + 345f * (1f - up))
            Vincent.easel(k, -155f, 4f, smooth(1.6f, 5.2f, t))
            Vincent.draw(k, pose)
        }) { stalks(360f, 790f, 1985f, 74f, t) }
    }

    /** Sunflower field: his hat, then his eyes over the leaves, and up he comes to tip it. */
    private fun sunflowers(k: Sk, t: Float, picture: (Canvas) -> Unit) {
        val up = (spring(0.5f, 1f, t) * 0.72f + spring(2.5f, 3.05f, t) * 0.28f) * (1f - smooth(7.7f, 8.3f, t))
        val tip = hold(t, 3.7f, 6f, 0.4f)
        val lift = hold(t, 3.35f, 6.4f, 0.35f)
        val inHand = t > 3.72f && t < 5.98f
        val pose = Vincent.Pose(
            t, look = if (t < 2.5f) sinf(((t - 1.1f) / 1.2f).coerceIn(0f, 1f) * TAU) * 0.95f else 0f,
            tilt = tip * 0.08f - 0.04f * hold(t, 6.4f, 7.6f), blink = maxOf(blinks(t, 2.35f, 6.7f), hold(t, 4f, 5.5f, 0.2f)), merry = tip > 0.5f,
            smile = lerp(0.5f, 1f, spring(2.5f, 3.05f, t)), open = 0.65f * hold(t, 4.1f, 5.5f), brow = if (t < 2.5f) 0.8f else 0.3f,
            hatOn = !inHand, flower = true, legs = Vincent.Legs.NONE, rightOver = true,
            right = Vincent.Hand(lerp(-55f, lerp(-50f, -84f, tip), lift), lerp(-95f, lerp(-252f, -222f, tip), lift)) { c, x, y ->
                if (inHand) c.saved {
                    c.translate(lerp(0f, x - 14f, tip), lerp(-261f, y - 24f, tip))
                    c.rotate(lerp(-0.05f, -0.55f, tip))
                    Vincent.hat(c, flower = true)
                }
            },
            left = Vincent.Hand(52f, -95f),
        )
        if (up > 0.01f) among(k, 300f, 1600f, 480f, 420f, hexa(0x142828, 0.12f), {
            k.translate(540f, 2160f + 345f * (1f - up))
            k.scale(1.3f)
            Vincent.draw(k, pose)
        }) { rect(300f, 2012f, 480f, 20f) }
        // Three of the picture's own leaves, brought forward to hide him, rustling as he moves.
        val sway = shiver(t, 0.5f) + shiver(t, 2.5f) + shiver(t, 7.7f)
        val a = smooth(0.1f, 0.45f, t) * (1f - smooth(8.35f, 8.75f, t))
        if (a <= 0f) return
        k.saved {
            k.beginPath(); k.path.rect(230f, 1890f, 620f, 330f); k.clip()
            k.saveLayer(a)
            for (i in LEAVES.indices step 5) k.saved {
                k.translate(LEAVES[i], LEAVES[i + 1])
                k.rotate(LEAVES[i + 3] + sway * LEAVES[i + 4])
                k.scale(LEAVES[i + 2] * LEAVES[i + 4], LEAVES[i + 2])
                k.translate(-549f, -1795f)
                k.beginPath(); k.path.leaf()
                k.lw = 9f; k.ss(rgba(4, 10, 8, 0.22f)); k.stroke()
                k.lw = 4f; k.ss(rgba(4, 10, 8, 0.4f)); k.stroke()
                k.clip()
                picture(k.cv)
            }
            k.restore()
        }
    }

    /** One of the painted leaves, where it is in the picture. */
    private fun SPath.leaf() {
        moveTo(560f, 1745f); bezTo(520f, 1715f, 455f, 1720f, 450f, 1760f); bezTo(448f, 1810f, 480f, 1840f, 500f, 1870f)
        bezTo(540f, 1850f, 640f, 1830f, 648f, 1770f); bezTo(650f, 1730f, 590f, 1720f, 560f, 1745f); close()
    }

    /** The leaves in front: x, y, size, turn, and -1 for a mirrored one. */
    private val LEAVES = floatArrayOf(395f, 2050f, 1.2f, 0.25f, 1f, 690f, 2052f, 1.2f, -0.25f, -1f, 543f, 2068f, 1.45f, 0.05f, -1f)

    /** Starry Night: candles on his hat, he looks out from behind the church and paints one more star into the sky. */
    private fun starry(k: Sk, t: Float) {
        val up = spring(0.5f, 1.4f, t) * (1f - smooth(7.7f, 8.4f, t))
        val x = 606f
        val y = 1990f + 280f * (1f - up)
        val size = 0.86f
        val glow = up.coerceIn(0f, 1f) * (1f + 0.05f * sinf(t * 9f) + 0.04f * sinf(t * 14.3f))
        if (up > 0.01f) {
            k.saved {
                k.op = Op.SCREEN
                k.fs(k.rad(x, y - 250f, 10f, 250f, 0f to hexa(0xFFBE5A, 0.34f * glow), 1f to hexa(0xFFAA3C, 0f)))
                k.fillRect(x - 250f, y - 500f, 500f, minOf(500f, 1960f - (y - 500f)))
            }
            val paint = hold(t, 2f, 4.4f, 0.35f)
            val away = hold(t, 1.8f, 5.6f, 0.35f)
            val pose = Vincent.Pose(
                t, look = lerp(0.05f, -0.7f, away), gaze = -0.9f * away, tilt = -0.05f * away + 0.06f * hold(t, 5.8f, 7.6f),
                blink = blinks(t, 1.6f, 5.75f, 7f), smile = lerp(1f, 0.7f, away), open = 0.35f * hold(t, 4.4f, 5.5f), candles = true, legs = Vincent.Legs.NONE,
                right = Vincent.Hand(lerp(-60f, -84f + 9f * cosf(t * 6.5f), paint), lerp(-140f, -196f + 9f * sinf(t * 6.5f), paint)) { c, hx, hy ->
                    Vincent.brush(c, hx, hy, lerp(-1.8f, -2.2f, paint), 0xF7D548)
                },
                left = Vincent.Hand(52f, -90f),
            )
            among(k, 440f, 1600f, 330f, 420f, hexa(0x0C165A, 0.17f), {
                k.translate(x, y); k.scale(size)
                Vincent.draw(k, pose)
            }) { roofs() }
            if (up > 0.35f) k.saved {
                k.beginPath(); k.path.rect(440f, 1600f, 330f, 305f); k.clip()
                k.translate(x, y); k.scale(size)
                Vincent.flames(k, pose)
            }
        }
        if (t > 2.1f) {
            // It grows at the tip of his brush, then drifts up to its place over the hills, and fades.
            val born = smooth(2.1f, 4.1f, t)
            val go = smooth(4.4f, 6.6f, t)
            star(
                k, lerp(497f, 300f, go) + 26f * sinf(go * TAU), lerp(1775f, 1560f, go), lerp(6f, 30f, born) + 8f * go,
                born * (1f - smooth(8.3f, 8.9f, t)), t,
            )
        }
    }

    /** The church's roofs and everything below them, as painted. */
    private fun SPath.roofs() {
        moveTo(400f, 2100f); lineTo(400f, 1915f); lineTo(500f, 1915f); lineTo(592f, 1908f); lineTo(626f, 1866f); lineTo(692f, 1958f)
        lineTo(735f, 1918f); lineTo(790f, 1895f); lineTo(900f, 1900f); lineTo(900f, 2100f); close()
    }

    /** A star in the painting's manner: a bright heart in turning rings of dashes. */
    private fun star(k: Sk, x: Float, y: Float, r: Float, a: Float, t: Float) = k.saved {
        k.translate(x, y)
        k.alpha = a.coerceIn(0f, 1f)
        k.fs(k.rad(0f, 0f, 0f, r * 2.2f, 0f to hexa(0xFFE278, 0.55f), 1f to hexa(0xFFE278, 0f)))
        k.dot(0f, 0f, r * 2.2f)
        k.lw = r * 0.15f
        for (ring in 1..3) {
            val n = 6 + ring * 3
            k.ss(hex(STAR_RINGS[ring - 1]))
            for (i in 0 until n) {
                val b = i * TAU / n + ring + t * 0.25f * (if (ring % 2 == 1) 1f else -1f)
                k.beginPath()
                k.arc(0f, 0f, r * (0.3f + ring * 0.24f) * (1f + 0.06f * sinf(i * 2.7f + ring)), b, b + 0.62f * TAU / n)
                k.stroke()
            }
        }
        k.fs(hex(0xFFE27A)); k.dot(0f, 0f, r * 0.36f)
        k.fs(hex(0xFFF9DC)); k.dot(-r * 0.05f, -r * 0.05f, r * 0.2f)
    }

    private val STAR_RINGS = intArrayOf(0xFFF3B8, 0xF6D04D, 0xD8D27A)

    /** Lavender field: he strolls through with a canvas on his back and stops to wave. [side] is how much wider than the design the screen is, each side. */
    private fun lavender(k: Sk, t: Float, side: Float) {
        val stop = 3.7f
        val go = 6.1f
        val walking = t < stop || t > go
        // From just outside the left edge to the middle, and from there past the right edge.
        val middle = 534f
        val speedIn = (middle + 150f + side) / stop
        val speedOut = (SW + 150f + side - middle) / (SECONDS - go)
        val x = middle - speedIn * maxOf(0f, stop - t) + speedOut * maxOf(0f, t - go)
        val step = if (walking) (x - middle) / 76f * PI.toFloat() else 0f
        val swing = if (walking) sinf(step) else 0f
        val wave = hold(t, 4.1f, 5.9f, 0.3f)
        val pose = Vincent.Pose(
            t, look = lerp(0.9f, 0f, hold(t, 3.7f, 6.05f)), tilt = 0.07f * wave, blink = blinks(t, 1.4f, 4f, 7.6f), smile = lerp(0.6f, 1f, wave),
            open = 0.45f * wave, legs = if (walking) Vincent.Legs.WALK else Vincent.Legs.STAND, step = step, straps = true,
            right = Vincent.Hand(lerp(-50f + 18f * swing, -86f + 7f * sinf(t * 11f), wave), lerp(-98f, -206f, wave)),
            left = Vincent.Hand(50f - 14f * swing, -98f),
            back = { Vincent.pack(it, swing) },
        )
        among(k, x - 140f, 1660f, 280f, 350f, hexa(0x3C285A, 0.1f), {
            k.translate(x, 2000f)
            k.scale(0.98f)
            Vincent.draw(k, pose)
        }) { stalks(x - 140f, x + 140f, 2000f, 66f, t) }
    }
}
