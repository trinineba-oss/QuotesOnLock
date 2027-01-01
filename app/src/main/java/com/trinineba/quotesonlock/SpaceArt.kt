package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.core.content.res.ResourcesCompat
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Deep space: a drift through banks of glowing gas and stars that never ends. The view moves on with each new quote
 * ([SpaceTrip]), and now and then something comes out of the distance and stays beside you until the next.
 * One of these belongs to each place that shows it (the app, the live wallpaper), so each keeps its own pace.
 */
internal class SpaceArt(private val context: Context) {
    private val fly = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
    private val plain = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val lit = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) }
    private val glow = SkyKit.Glow()
    private val shade = SkyKit.Glow(PorterDuff.Mode.SRC_OVER, .72f)
    private val box = RectF()
    private var gpu: Any? = null
    private var gpuFailed = false
    private var still: Bitmap? = null

    /** When (on the scene's clock) each nearby sight was reached; the figure's own beginning too. */
    private val reached = HashMap<Int, Float>()
    private var last: SpaceTrip.Leg? = null

    /** When the gas was last worked out (uptime ms). */
    private var gasAt = Long.MIN_VALUE / 2

    // where the middle of the view is just now, and how it is turned
    private var cx = 0f
    private var cy = 0f
    private var cr = 1f
    private var sr = 0f
    private var u = 1f

    /**
     * Draws the view [t] seconds into the scene's clock over a [w] x [h] canvas. [moving] is false for a still picture.
     * A sight's name is written at [foot] (a fraction of the height), or not at all if that is 0; [shown] is when the
     * picture was last brought up (uptime ms), after which the name shows again for a while.
     * [lane] is the height (a fraction) at which Evey may pass on her day, or 0 where she doesn't come.
     */
    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, leg: SpaceTrip.Leg, moving: Boolean = true, foot: Float = 0f, shown: Long = 0L, now: Long = SystemClock.uptimeMillis(), lane: Float = 0f) {
        if (w < 2f || h < 2f) return
        val at = if (moving) leg.at(now) else leg.to.toFloat()
        val leap = if (moving && leg.moving(now)) (leg.at(now + 50) - leg.at(now - 50)) * STAR_STEP * 10f else 0f
        val deep = START + .024f * t + STEP * at
        // The nearer stars go by faster than the gas, all the time, so there is always the feeling of travelling.
        val flown = START + FLIGHT * t + STAR_STEP * at
        val turn = .045f * sin(t * .11f)
        cr = cos(turn); sr = sin(turn)
        // As wide as a phone at most, so a tablet sees more of the sky rather than a bigger picture.
        u = min(w, h * .60f)
        val px = .5f * w + .016f * sin(t * .17f + .4f) * u
        val py = .40f * h + .010f * sin(t * .13f) * h
        cx = px; cy = py
        waiting = false
        note(leg, t, moving)

        val hole = holeNow(at, t)
        // The gas is worked out now and then and kept between; the stars that go by are drawn every time.
        val fresh = !moving || abs(now - gasAt) >= (if (leg.moving(now)) SkyPace.QUICK_MS else SkyPace.GAS_MS) - 6 || (hole[2] > 0f && leg.moving(now))
        if (fresh) gasAt = now
        if (!sky(canvas, w, h, t, deep, hole, fresh)) SkyKit.cover(canvas, still ?: SkyKit.picture(context, R.drawable.space_still).also { still = it }, w, h)
        stars(canvas, w, h, flown, if (moving) FLIGHT + leap else 0f, NEARER, 9f)
        // What is further on is behind.
        for (n in ceil(at + 1f).toInt() downTo floor(at).toInt() - 1) {
            val s = SpaceTrip.sight(n) ?: continue
            val x = at - n
            if (x <= -1f || x >= 1f) { if (abs(x) < 3f) fetch(s); continue }
            if (s == Sight.FIGURE) figure(canvas, x, t, n, moving) else sight(canvas, s, SpaceTrip.place(s, n), x, t - (reached[n] ?: t) - 2f)
        }
        if (moving) visit(canvas, w, h, at, leg, now, max(leg.start, shown), lane)
        // The nearest pass in front of whatever is in view.
        stars(canvas, w, h, flown, if (moving) FLIGHT + leap else 0f, 0f, NEARER)
        if (foot > 0f) caption(canvas, w, h, h * foot, leg, now, max(leg.start, shown), moving)
    }

    // ---- Evey, every other day ----

    private var evey: EveyInSpace? = null

    /** When she set out (uptime ms); 0 while she isn't here. By the real clock, so she is never left hanging when the sky comes to rest. */
    private var cameAt = 0L

    private fun visit(canvas: Canvas, w: Float, h: Float, at: Float, leg: SpaceTrip.Leg, now: Long, since: Long, lane: Float) {
        // Away from the page she passes on, a visit that had hardly begun is still to come.
        if (lane <= 0f) { cameAt = 0L; return }
        if (cameAt == 0L) {
            // She comes a few seconds after a quote, on a quiet stretch, with time to pass before the sky comes to rest.
            if (now - since !in 2_500L..8_000L || leg.moving(now) || SpaceTrip.sight(leg.to) != null || !SpaceTrip.eveyDue()) return
            cameAt = now
        }
        val q = (now - cameAt) / 1000f
        if (q < 0f || q > EveyInSpace.ENDS) { cameAt = 0L; return }
        if (q > EveyInSpace.BONK) SpaceTrip.eveyCame(context)
        // Nothing passes in front of the seated figure.
        val figure = (floor(at).toInt()..ceil(at).toInt()).minOfOrNull { if (SpaceTrip.sight(it) == Sight.FIGURE) abs(at - it) else 1f } ?: 1f
        val e = evey ?: EveyInSpace().also { evey = it }
        val saved = canvas.save()
        runCatching { e.draw(canvas, w, h * lane, u / 720f, q, ((figure - .5f) * 2f).coerceIn(0f, 1f)) }
        canvas.restoreToCount(saved)
    }

    /** Whether a picture for what is in view is still being read, so a still view should be drawn once more. */
    var waiting = false
        private set

    /** Remembers when each place was reached, and drops the ones left behind. */
    private fun note(leg: SpaceTrip.Leg, t: Float, moving: Boolean) {
        if (leg === last) return
        // Where someone is already sitting when the picture comes up, or is met again on the way back, they are simply there.
        val there = !moving || last == null || leg.to < leg.from
        last = leg
        reached[leg.to] = if (there && SpaceTrip.sight(leg.to) == Sight.FIGURE) t - 60f else t
        val far = reached.keys.filter { abs(it - leg.to) > 2 }
        far.forEach { reached -= it }
        for (n in leg.to - 1..leg.to + 2) SpaceTrip.sight(n)?.let { fetch(it) }
    }

    // ---- the gas and the far stars -------------------------------------------------------------------

    private fun sky(canvas: Canvas, w: Float, h: Float, t: Float, deep: Float, hole: FloatArray, fresh: Boolean): Boolean {
        if (gpuFailed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !SkyKit.shades(canvas)) return false
        // A graphics driver that refuses the shaders leaves the painted sky, never a crash.
        val g = gpu as? Gpu ?: runCatching { Gpu(context) }.getOrNull()?.also { gpu = it }
        if (g == null) { gpuFailed = true; return false }
        return SkyKit.tried(canvas) { g.draw(canvas, w, h, t, deep, hole, cx, cy, u, cr, sr, fresh) }.also { gpuFailed = !it }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private class Gpu(context: Context) {
        private val gas = RuntimeShader(GAS).apply { setInputShader("gas", SkyKit.sampled(SkyKit.picture(context, R.drawable.sky_gas), Shader.TileMode.REPEAT)) }
        private val far = RuntimeShader(FAR).apply { setInputShader("far", SkyKit.sampled(SkyKit.picture(context, R.drawable.sky_far), Shader.TileMode.MIRROR)) }
        private val small = SkyKit.Small("gas")
        private val screen = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) }

        /** The gas and the far stars as last worked out, kept by the graphics chip. */
        private val kept = RenderNode("sky").apply { setUseCompositingLayer(true, null) }

        /** Draws the sky, worked out again if [fresh] and otherwise as it was. */
        fun draw(canvas: Canvas, w: Float, h: Float, t: Float, deep: Float, hole: FloatArray, cx: Float, cy: Float, u: Float, cr: Float, sr: Float, fresh: Boolean) {
            val kw = ceil(w).toInt(); val kh = ceil(h).toInt()
            if (fresh || kept.width != kw || kept.height != kh || !kept.hasDisplayList()) {
                kept.setPosition(0, 0, kw, kh)
                val c = kept.beginRecording(kw, kh)
                try { paint(c, w, h, t, deep, hole, cx, cy, u, cr, sr) } finally { kept.endRecording() }
            }
            canvas.drawRenderNode(kept)
        }

        private fun paint(canvas: Canvas, w: Float, h: Float, t: Float, deep: Float, hole: FloatArray, cx: Float, cy: Float, u: Float, cr: Float, sr: Float) {
            val sw = ceil(w / 2f).toInt(); val sh = ceil(h / 2f).toInt()
            val k = sw / w
            for (s in arrayOf(gas, far)) {
                val f = if (s === gas) k else 1f
                s.setFloatUniform("eye", cx * f, cy * f, 1f / (u * f))
                s.setFloatUniform("roll", cr, sr)
                s.setFloatUniform("hole", hole[0], hole[1], hole[2])
            }
            gas.setFloatUniform("res", sw.toFloat(), sh.toFloat())
            gas.setFloatUniform("bank", banks(deep))
            small.draw(canvas, gas, sw, sh, w, h)
            far.setFloatUniform("time", t % 3600f)
            far.setFloatUniform("near", farStars(deep))
            screen.shader = far
            canvas.drawRect(0f, 0f, w, h, screen)
        }
    }

    // ---- the stars that go by ------------------------------------------------------------------------

    /** The stars between [from] and [to] in front of us, [deep] into the flight, each with a short trail at [speed]. */
    private fun stars(canvas: Canvas, w: Float, h: Float, deep: Float, speed: Float, from: Float, to: Float) {
        val e = u / 400f
        val edge = 60f * e
        var i = 0
        while (i < STARS.size) {
            val a = STARS[i] * .5f; val b = STARS[i + 1] * .5f
            val z = (STARS[i + 2] - deep).mod(LAP) + .03f
            val m = STARS[i + 3]; val rgb = TINTS[STARS[i + 4].toInt()]
            i += 5
            if (z < from || z >= to) continue
            val x = cx + (a * cr - b * sr) / z * u; val y = cy + (a * sr + b * cr) / z * u
            if (x < -edge || x > w + edge || y < -edge || y > h + edge) continue
            val alpha = min(1f, (LAP + .03f - z) / .35f) * min(1f, z / .07f) * (.35f + .65f * min(1f, .5f / z))
            val r = min(1.55f, (.26f + .22f / z) * m) * e * .8f
            // An eighth of a second of flight, in two parts that fade, so nothing jumps from one picture to the next.
            val z2 = max(.02f, z + speed * .13f); val z1 = max(.02f, z + speed * .065f)
            val x2 = cx + (a * cr - b * sr) / z2 * u; val y2 = cy + (a * sr + b * cr) / z2 * u
            if (abs(x - x2) + abs(y - y2) > r * 1.5f) {
                val x1 = cx + (a * cr - b * sr) / z1 * u; val y1 = cy + (a * sr + b * cr) / z1 * u
                fly.strokeWidth = r * 1.1f
                fly.color = ((alpha * 26).toInt() shl 24) or rgb
                canvas.drawLine(x2, y2, x1, y1, fly)
                fly.color = ((alpha * 64).toInt() shl 24) or rgb
                canvas.drawLine(x1, y1, x, y, fly)
            }
            if (r > e) glow.draw(canvas, x, y, r * 4.5f, rgb, alpha * .35f)
            fly.color = ((alpha * 255).toInt() shl 24) or rgb
            fly.strokeWidth = r * 2f
            canvas.drawPoint(x, y, fly)
        }
    }

    // ---- the sights ----------------------------------------------------------------------------------

    /** How large (against its size beside you) and how clear a sight is, [x] steps past it and [stay] seconds beside it. */
    private fun scale(x: Float, stay: Float): Float {
        val a = min(1f, 1f + x); val b = max(0f, x)
        return 1f / (1f + 15f * (1f - a)) * (1f + .016f * 60f * (1f - exp(-max(0f, stay) / 60f))) / (1f - .94f * b)
    }

    private fun clear(x: Float) = min(1f, min(1f, 1f + x) / .22f) * min(1f, (1f - max(0f, x)) / .35f)

    /** How far to the side something still is, [x] steps from it: it comes from one side or another and settles in its place. */
    private fun aside(x: Float) = max(0f, -x).let { it * it }

    private fun sight(canvas: Canvas, s: Sight, o: SpaceTrip.Place, x: Float, stay: Float) {
        val b = fetch(s) ?: run { waiting = true; return }
        val k = scale(x, stay)
        val px = o.x * k + o.fromX * aside(x); val py = o.y * k + o.fromY * aside(x)
        // The near gas thins out in front of a nebula, so its own colours are seen.
        if (s.light) shade.draw(canvas, cx + (px * cr - py * sr) * u, cy + (px * sr + py * cr) * u, o.size * k * u * 1.05f, 0, clear(x) * .85f)
        val p = if (s.light) lit else plain
        p.alpha = (clear(x) * 255).toInt()
        put(canvas, b, px, py, o.size * k * u, o.tilt, p)
    }

    /** [b] centred at [x], [y] (widths from the middle of the view), [half] pixels from its middle to its edge, turned with the view and [tilt] degrees more. */
    private fun put(canvas: Canvas, b: Bitmap, x: Float, y: Float, half: Float, tilt: Float, paint: Paint) {
        canvas.save()
        canvas.translate(cx + (x * cr - y * sr) * u, cy + (x * sr + y * cr) * u)
        canvas.rotate(kotlin.math.atan2(sr, cr) * 180f / PI.toFloat() + tilt)
        box.set(-half, -half, half, half)
        canvas.drawBitmap(b, null, box, paint)
        canvas.restore()
    }

    /** Where light is bent round the black hole, and by how much; nothing if it is not in view. */
    private fun holeNow(at: Float, t: Float): FloatArray {
        for (n in floor(at).toInt()..ceil(at).toInt()) if (abs(at - n) < 1f && SpaceTrip.sight(n) == Sight.HOLE) {
            val k = scale(at - n, t - (reached[n] ?: t) - 2f)
            val o = SpaceTrip.place(Sight.HOLE, n); val a = aside(at - n)
            return floatArrayOf(o.x * k + o.fromX * a, o.y * k + o.fromY * a, .197f * o.size / Sight.HOLE.size * k * clear(at - n))
        }
        return NO_HOLE
    }

    /**
     * The seated figure, [x] steps from it. First only a star; then a presence, in light that breathes about once in ten
     * seconds; and when you go on, the light opens and there is only the sky.
     */
    private fun figure(canvas: Canvas, x: Float, t: Float, n: Int, moving: Boolean) {
        val since = if (moving) t - (reached[n] ?: t) else 60f
        val v = ((since + 1f) / 9.4f).coerceIn(0f, 1f)
        val a = v * v * (3f - 2f * v)
        val b = max(0f, x)
        val k = exp(-3.1f * (1f - a)) * (1f + .24f * (1f - exp(-max(0f, since - 8f) / 60f))) * (1f + .55f * b)
        val mx = cx + .155f * k * sr * u; val my = cy - .155f * k * cr * u
        val g = .196f * u * k
        val breath = .5f - .5f * cos((since - 2f) * 2f * PI.toFloat() / 9.5f)
        val seen = SpaceTrip.smoother((k - .13f) / .29f) * (1f - b).pow(1.6f) * min(1f, 1f + x + .3f)
        val star = (1f - SpaceTrip.smoother((k - .20f) / .42f)) * SpaceTrip.smoother((since + 1.4f) / 2.9f) * (1f - b)
        if (star > .01f) {
            glow.draw(canvas, mx, my, (.09f + .55f * k) * u, 0xFFD6A0, star * .75f)
            glow.draw(canvas, mx, my, (.028f + .08f * k) * u, 0xFFFAF0, star)
            val ray = (.10f + .30f * k) * u * star
            fly.strokeWidth = 1.1f * u / 400f
            for (across in 0..1) {
                val dx = if (across == 1) ray else 0f; val dy = ray - dx
                fly.shader = LinearGradient(mx - dx, my - dy, mx + dx, my + dy, intArrayOf(0x00FFEBCD, ((star * 178).toInt() shl 24) or 0xFFF0D7, 0x00FFEBCD), null, Shader.TileMode.CLAMP)
                fly.color = -1
                canvas.drawLine(mx - dx, my - dy, mx + dx, my + dy, fly)
            }
            fly.shader = null
        }
        if (seen > .01f) {
            fetch(R.drawable.sky_halo)?.let { h ->
                val s = 3.9f * g * (1f + .022f * breath)
                lit.alpha = (seen * (.80f + .20f * breath) * 255).toInt()
                box.set(mx - s, my - s, mx + s, my + s)
                canvas.drawBitmap(h, null, box, lit)
            }
            glow.draw(canvas, mx, my - .30f * g, (2.2f + .5f * breath) * g, 0xFFBE6E, seen * (.10f + .12f * breath))
            // Sparks that rise slowly behind it.
            val lifted = seen * SpaceTrip.smoother((since - 5f) / 5f)
            for (q in 0 until 34) {
                val o = q * 4
                val rise = (SPARKS[o] + t * (.030f + .035f * SPARKS[o + 1])).mod(1f)
                val sx = (SPARKS[o + 2] * 2f - 1f) * 2.3f * (1f - .35f * rise) + .09f * sin(t * .5f + q)
                glow.draw(canvas, mx + sx * g, my + (2.6f - rise * 5.4f) * g, .075f * g * (.5f + SPARKS[o + 3]), 0xFFDCA0, lifted * sin(PI.toFloat() * rise) * .75f)
            }
            fetch(Sight.FIGURE)?.let { f ->
                val s = 2.55f * g
                plain.alpha = (seen * 255).toInt()
                box.set(mx - s, my - s + .08f * g, mx + s, my + s + .08f * g)
                canvas.drawBitmap(f, null, box, plain)
            }
            glow.draw(canvas, mx, my - .02f * g, (.55f + .40f * breath) * g, 0xFFDEA0, seen * (.22f + .42f * breath))
        }
        // Leaving: it opens into light.
        val open = SpaceTrip.smoother(b / .5f) * (1f - SpaceTrip.smoother((b - .35f) / .6f))
        glow.draw(canvas, mx, my, 2.6f * g, 0xFFD696, open * .55f)
    }

    // ---- the name of what you see --------------------------------------------------------------------

    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = runCatching { ResourcesCompat.getFont(context, R.font.ui_sans) }.getOrNull() }

    private val pill = Paint(Paint.ANTI_ALIAS_FLAG)

    /** How clear the last name was. */
    private var named = 0f

    private fun caption(canvas: Canvas, w: Float, h: Float, y: Float, leg: SpaceTrip.Leg, now: Long, from: Long, moving: Boolean) {
        val on = (now - from) / 1000f
        // The name of the one being left goes quickly; the one reached waits until it has come close.
        val leaving = moving && leg.moving(now) && on < .6f
        val s = SpaceTrip.sight(if (leaving) leg.from.toInt() else leg.to) ?: return
        val name = s.called ?: return
        val away = s.away ?: return
        val a = when {
            !moving -> 1f
            leaving -> named * (1f - on / .6f)
            else -> (SpaceTrip.smoother((on - (if (from == leg.start) 3.4f else .8f)) / 1.6f) * (1f - SpaceTrip.smoother((on - NAMED) / 2.5f))).also { named = it }
        }
        if (a < .01f) return
        val e = u / 400f
        word.textSize = 12.5f * e
        if (y < h * .5f) { // Above the quote the nebula itself is behind the words, so they get a dark label of their own.
            val half = maxOf(word.measureText(name), word.measureText(away)) / 2f + 16f * e
            pill.color = ((a * 150).toInt() shl 24) or 0x080A1E
            canvas.drawRoundRect(w / 2f - half, y - 19f * e, w / 2f + half, y + 27f * e, 23f * e, 23f * e, pill)
        }
        word.setShadowLayer(8f * e, 0f, 0f, (a * 204).toInt() shl 24)
        word.color = ((a * 200).toInt() shl 24) or 0xF6F3EC
        canvas.drawText(name, w / 2f, y, word)
        word.color = ((a * 158).toInt() shl 24) or 0xF6F3EC
        canvas.drawText(away, w / 2f, y + 18f * e, word)
    }

    companion object {
        /** How far one quote takes you, and where the way begins. */
        private const val STEP = .44f
        private const val START = 1.02f

        /** How fast the stars go by all the time, how much further a new quote takes them, and how near those in front of a sight are. */
        private const val FLIGHT = .095f
        private const val STAR_STEP = .66f
        private const val NEARER = .42f

        /** The flying stars come round again after this distance; the banks of gas are this far apart. */
        private const val LAP = 1.5f
        private const val GAP = .62f

        /** Where a sight's name is written in the app, down the screen: just above the tabs. */
        const val FOOT = .84f

        /** And where it goes when cards fill the page: in the open part above the quote. */
        const val BROW = .268f

        /** The height at which Evey passes: in the app above the quote, on the live wallpaper between the clock and the quote. */
        const val LANE = .222f
        const val LANE_LOCK = .44f

        /** Counts the pictures as they come in, so a view that is keeping still is drawn again with them. */
        val arrived = androidx.compose.runtime.mutableIntStateOf(0)

        /** Seconds a sight's name stays. */
        const val NAMED = 16f

        private val NO_HOLE = FloatArray(3)
        private val TINTS = intArrayOf(0xFFFFFF, 0xBED4FF, 0xA5C6FF, 0xFFD6AA)

        /** x, y, distance, brightness and colour of each star that goes by. */
        private val STARS = Random(17).let { r -> FloatArray(1700 * 5) { when (it % 5) { 0 -> (r.nextFloat() * 2f - 1f) * 1.25f; 1 -> (r.nextFloat() * 2f - 1f) * 2.3f; 2 -> r.nextFloat() * LAP; 3 -> .35f + r.nextFloat().pow(3) * 1.5f; else -> r.nextInt(4).toFloat() } } }
        private val SPARKS = Random(5).let { r -> FloatArray(34 * 4) { r.nextFloat() } }

        /** The three banks of gas nearest [deep]: how far off, where in the picture of gas, how turned and how bright. */
        fun banks(deep: Float): FloatArray {
            val first = ceil((deep + .16f) / GAP).toInt()
            val out = FloatArray(3 * 4)
            for (j in 0 until 3) {
                val r = Random((first + j) * 7919 + 3)
                out[j * 4] = (first + j) * GAP - deep
                out[j * 4 + 1] = r.nextFloat()
                out[j * 4 + 2] = (r.nextFloat() * 2f - 1f) * 2.6f
                out[j * 4 + 3] = .62f + .33f * r.nextFloat()
            }
            return out
        }

        /** The far stars come closer so slowly that two skies take turns: how large and how bright each is. */
        fun farStars(deep: Float): FloatArray {
            val f = (deep / 5.2f).mod(1f); val g = (f + .5f).mod(1f)
            fun light(v: Float) = .5f - .5f * cos(v * 2f * PI.toFloat())
            return floatArrayOf(.95f - .30f * f, light(f), .95f - .30f * g, light(g))
        }

        // ---- pictures, read off the main thread and shared by the app and the wallpaper ----

        private val reader = Executors.newSingleThreadExecutor { Thread(it, "sky").apply { isDaemon = true } }
        private val pictures = object : LruCache<Int, Bitmap>(5) {}
        private val asked = HashSet<Int>()
        private val main = android.os.Handler(android.os.Looper.getMainLooper())

        /** For tests and pictures painted off the screen: wait for each picture instead of drawing without it. */
        @Volatile var waits = false

        /** What is in view on the journey just now, keeping still, for a picture that is painted once. Not on the main thread. */
        fun now(context: Context, canvas: Canvas, prefs: QuotePrefs) {
            val before = waits
            waits = true
            try { SpaceArt(context).draw(canvas, canvas.width.toFloat(), canvas.height.toFloat(), 40f, SpaceTrip.load(prefs), moving = false) } finally { waits = before }
        }
    }

    private fun fetch(s: Sight) = fetch(s.picture).also { if (s == Sight.FIGURE) fetch(R.drawable.sky_halo) }

    private fun fetch(id: Int): Bitmap? {
        pictures.get(id)?.let { return it }
        if (waits) return SkyKit.picture(context, id).also { pictures.put(id, it) }
        synchronized(asked) { if (!asked.add(id)) return null }
        val app = context.applicationContext ?: context
        reader.execute {
            runCatching { SkyKit.picture(app, id).also { it.prepareToDraw(); pictures.put(id, it) } }
            synchronized(asked) { asked -= id }
            main.post { arrived.intValue++ }
        }
        return null
    }
}

/** The view through the gas: [eye] is the middle in pixels and one over the width, [hole] where light is bent and how far. */
private const val VIEW = """
uniform float3 eye;
uniform float2 roll;
uniform float3 hole;
float2 look(float2 p) {
    float2 q = (p - eye.xy) * eye.z;
    q = float2(roll.x * q.x + roll.y * q.y, roll.x * q.y - roll.y * q.x);
    if (hole.z > 0.0) {
        float2 r = q - hole.xy;
        float l = dot(r, r);
        q = hole.xy + r * (1.0 - hole.z * hole.z / max(l, 1e-5) * exp(-l * 2.2));
    }
    return q;
}
"""

/** Banks of glowing gas: each comes out of the distance, opens round the viewer and is gone. Drawn at half size. */
internal const val GAS = VIEW + """
uniform float2 res;
uniform float4 bank[3];
uniform shader gas;
float3 cloud(float2 q, float4 b) {
    float w = smoothstep(1.95, 1.25, b.x) * smoothstep(0.16, 0.62, b.x);
    if (w <= 0.0) { return float3(0.0); }
    float c = cos(b.z);
    float s = sin(b.z);
    float2 k = float2(c * q.x + s * q.y, c * q.y - s * q.x) * b.x * float2(0.80, 0.40);
    float2 at = float2(b.y, fract(b.y * 7.31)) + k;
    float3 g = float3(gas.eval(at * float2(768.0, 1536.0)).rgb);
    g *= mix(g, g * g, 0.35) * float3(1.15, 1.15, 1.60);
    g /= 1.0 + 1.25 * max(g.r, max(g.g, g.b));
    return g * w * b.w;
}
half4 main(float2 p) {
    float2 q = look(p);
    float3 g = 1.0 - (1.0 - cloud(q, bank[0])) * (1.0 - cloud(q, bank[1])) * (1.0 - cloud(q, bank[2]));
    float2 k = (p / res - float2(0.5, 0.5)) / float2(0.50, 0.15);
    g *= 1.0 - 0.42 * exp(-dot(k, k));
    return half4(half3(g), 1.0);
}
"""

/** The far stars, screened over the gas: two skies, one giving way to the other as they come closer. */
internal const val FAR = VIEW + """
uniform float time;
uniform float4 near;
uniform shader far;
half4 main(float2 p) {
    float2 q = look(p) * 1080.0;
    float3 s = float3(far.eval(q * near.x + float2(540.0, 1030.0)).rgb) * near.y
        + float3(far.eval(float2(-q.x, q.y) * near.z + float2(590.0, 1750.0)).rgb) * near.w;
    s *= 0.86 + 0.14 * sin(time * 1.3 + p.x * eye.z * 60.0 + p.y * eye.z * 38.0);
    return half4(half3(s), 1.0);
}
"""
