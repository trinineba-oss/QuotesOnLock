package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * The calm themes (candlelight, fireflies, clouds, bamboo, the temple, the book, and the painted scenes), drawn on a plain
 * Android canvas so the app, the live wallpaper and shared pictures show the same scene. Everything
 * is a function of [t] (seconds); a fixed t gives a still. Not thread-safe; call from one thread.
 */
internal object CalmArt {
    private const val TAU = (2 * PI).toFloat()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val oval = RectF()

    /**
     * Draws one frame. A frame that fails is tried once more with fresh caches and, failing that, the
     * scene's plain sky is painted, so the screen is never left empty (with motion off there is no
     * next frame to recover on).
     */
    @Synchronized
    fun draw(theme: AppTheme, canvas: Canvas, w: Float, h: Float, t: Float, d: Float) {
        // Nothing to draw before the view has a size (and a zero-sized gradient would throw).
        if (w < 2f || h < 2f) return
        val ok = runCatching { scene(theme, canvas, w, h, t, d) }.isSuccess ||
            runCatching { clear(); scene(theme, canvas, w, h, t, d) }.isSuccess
        if (!ok) {
            reset()
            canvas.drawColor(fallback(theme))
        }
    }

    private fun fallback(theme: AppTheme): Int = when (theme) {
        AppTheme.SNOW -> 0xFF1C2A44.toInt()
        AppTheme.CANDLE -> 0xFF2A1A10.toInt()
        AppTheme.FIREFLIES -> 0xFF0F1F1A.toInt()
        AppTheme.LAVENDER -> 0xFF3A3050.toInt()
        AppTheme.CLOUDS -> 0xFFB8D3EE.toInt()
        AppTheme.WAVES -> 0xFF3A3556.toInt()
        AppTheme.BAMBOO -> 0xFFCFE0C4.toInt()
        AppTheme.ZEN -> 0xFF2E2116.toInt()
        AppTheme.BOOK -> 0xFFF1E4C6.toInt()
        AppTheme.BLOSSOM -> 0xFFEBDCE6.toInt()
        AppTheme.MOUNTAINS -> 0xFF7C7290.toInt()
        AppTheme.LANTERNS -> 0xFF141A3A.toInt()
        AppTheme.LEAVES -> 0xFFC98A48.toInt()
        AppTheme.SEA -> 0xFF10587E.toInt()
        else -> 0xFF101820.toInt()
    }

    /** Forgets every cached layer and cloud, so the next frame paints them anew. */
    private fun clear() {
        reset()
        cache.clear()
        vgKey = ""
        zenKey = ""
        bookKey = ""
        NatureArt.clear()
        LivingPaintArt.clear()
    }

    private fun scene(theme: AppTheme, canvas: Canvas, w: Float, h: Float, t: Float, d: Float) {
        when (theme) {
            AppTheme.CANDLE -> candle(canvas, w, h, t, d)
            AppTheme.FIREFLIES -> fireflies(canvas, w, h, t, d)
            AppTheme.CLOUDS -> clouds(canvas, w, h, t, d)
            AppTheme.SNOW, AppTheme.LAVENDER, AppTheme.WAVES, AppTheme.L_BLOSSOM, AppTheme.L_LANTERNS, AppTheme.L_MEADOW, AppTheme.L_CANDLE, AppTheme.L_SPACE, AppTheme.L_BAR, AppTheme.L_KISS ->
                if (!LivingPaintArt.draw(appContext, theme, canvas, w, h, t)) canvas.drawColor(fallback(theme))
            AppTheme.BAMBOO -> bamboo(canvas, w, h, t, d)
            AppTheme.ZEN -> zen(canvas, w, h, t, d)
            AppTheme.BOOK -> book(canvas, w, h, t, d)
            AppTheme.P_TETONS, AppTheme.P_MAROON, AppTheme.P_BIGSUR, AppTheme.P_MONUMENT, AppTheme.P_LAKEDUSK, AppTheme.P_AUTUMN, AppTheme.P_SNOW, AppTheme.P_SUNFLOWERS, AppTheme.P_PLAINS ->
                if (!PaintedArt.draw(appContext, theme, canvas, w, h, t)) canvas.drawColor(fallback(theme))
            AppTheme.BLOSSOM, AppTheme.MOUNTAINS, AppTheme.LANTERNS, AppTheme.LEAVES, AppTheme.SEA ->
                if (!NatureArt.draw(appContext, theme, canvas, w, h, t)) canvas.drawColor(fallback(theme))
            else -> Unit
        }
    }

    /** A still moment for each scene (used when motion is off and for shared pictures). */
    fun stillTime(theme: AppTheme): Float = when (theme) {
        AppTheme.CANDLE -> 0.4f
        else -> 12.3f
    }

    /** Puts the shared paints back after a failed frame, so the next one starts clean. */
    fun reset() {
        fill.shader = null
        stroke.shader = null
    }

    // ---- helpers -------------------------------------------------------------------------------

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val cache = LinkedHashMap<String, Bitmap>()

    /**
     * The parts of a scene that never move, painted once at half resolution and reused every frame
     * (soft gradients scale up without loss). A few sizes are kept: the app and the wallpaper differ.
     */
    private fun cached(c: Canvas, key: String, w: Float, h: Float, paint: (Canvas) -> Unit) {
        val k = "$key:${w.toInt()}x${h.toInt()}"
        val bitmap = cache[k] ?: run {
            val bw = max(1, (w / 2).toInt())
            val bh = max(1, (h / 2).toInt())
            val b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            val bc = Canvas(b)
            bc.scale(bw / w, bh / h)
            paint(bc)
            reset()
            if (cache.size >= 6) cache.remove(cache.keys.first())
            cache[k] = b
            b
        }
        oval.set(0f, 0f, w, h)
        c.drawBitmap(bitmap, null, oval, bitmapPaint)
    }

    private fun vertical(c: Canvas, x: Float, y0: Float, y1: Float, w: Float, colors: IntArray, stops: FloatArray?) {
        fill.shader = LinearGradient(0f, y0, 0f, y1, colors, stops, Shader.TileMode.CLAMP)
        c.drawRect(x, y0, x + w, y1, fill)
        fill.shader = null
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, rgb: Int, alpha: Float) {
        if (r <= 0f || alpha <= 0f) return
        val a = (alpha.coerceIn(0f, 1f) * 255).toInt()
        fill.shader = RadialGradient(x, y, r, (a shl 24) or (rgb and 0xFFFFFF), rgb and 0xFFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, fill)
        fill.shader = null
    }

    private fun color(c: Int, alpha: Float): Int = ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24) or (c and 0xFFFFFF)

    private fun hill(c: Canvas, w: Float, h: Float, base: Float, amp: Float, freq: Float, phase: Float, col: Int) {
        path.reset()
        path.moveTo(0f, h)
        var x = 0f
        while (x <= w + 1f) {
            path.lineTo(x, base - sin(x / w * freq + phase) * amp)
            x += w / 40f
        }
        path.lineTo(w, h)
        path.close()
        fill.color = col
        c.drawPath(path, fill)
    }

    // ---- candlelight ---------------------------------------------------------------------------

    /** Three pillar candles of different heights on a shelf, low in the frame, below where the quote card goes. */
    private class Pillar(val x: Float, val top: Float, val cw: Float, val ph: Float, val drips: FloatArray)
    private val pillars = listOf(
        Pillar(0.33f, 0.765f, 0.15f, 0f, floatArrayOf(-0.32f, 0.06f, 0.0f, 0.12f, 0.30f, 0.05f)),
        Pillar(0.55f, 0.725f, 0.17f, 2.1f, floatArrayOf(-0.36f, 0.05f, -0.02f, 0.13f, 0.32f, 0.07f)),
        Pillar(0.74f, 0.80f, 0.13f, 4.0f, floatArrayOf(-0.3f, 0.04f, 0.02f, 0.06f, 0.3f, 0.1f)),
    )

    private fun candle(c: Canvas, w: Float, h: Float, t: Float, d: Float) {
        val shelf = h * 0.88f
        c.drawColor(0xFF0C0704.toInt())
        vertical(c, 0f, 0f, shelf, w, intArrayOf(0xFF0E0805.toInt(), 0xFF2A170C.toInt(), 0xFF4A2A14.toInt()), floatArrayOf(0f, 0.6f, 1f))
        val fl = pillars.map { 0.92f + 0.05f * sin(t * 7.1f + it.ph) + 0.03f * sin(t * 13.7f + it.ph * 2f) + 0.02f * sin(t * 3.3f + it.ph) }
        pillars.forEachIndexed { i, p ->
            glow(c, w * p.x, h * (p.top - 0.03f), w * 0.6f * fl[i], 0xFF963C, 0.22f)
            glow(c, w * p.x, h * (p.top - 0.03f), w * 0.2f * fl[i], 0xFFBE6E, 0.3f)
        }
        vertical(c, 0f, shelf, h, w, intArrayOf(0xFF5A3418.toInt(), 0xFF3A2010.toInt(), 0xFF120A06.toInt()), floatArrayOf(0f, 0.08f, 1f))
        fill.color = 0x40FFC88C
        c.drawRect(0f, shelf, w, shelf + 2 * d, fill)
        pillars.forEachIndexed { i, p ->
            val cx = w * p.x
            val top = h * p.top
            val cw = w * p.cw
            fill.color = 0x59000000
            oval.set(cx - cw * 0.7f, shelf - 2 * d, cx + cw * 0.7f, shelf + 10 * d)
            c.drawOval(oval, fill)
            fill.shader = LinearGradient(cx - cw / 2, 0f, cx + cw / 2, 0f,
                intArrayOf(0xFFA8885F.toInt(), 0xFFF2E2C4.toInt(), 0xFF93744F.toInt()), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
            oval.set(cx - cw / 2, top, cx + cw / 2, shelf)
            c.drawRoundRect(oval, 4 * d, 4 * d, fill)
            fill.shader = null
            // the melted rim, and wax running down
            fill.color = 0xE6FFECC8.toInt()
            oval.set(cx - cw / 2, top + 2 * d - cw * 0.1f, cx + cw / 2, top + 2 * d + cw * 0.1f)
            c.drawOval(oval, fill)
            for (j in 0 until 3) {
                val dx = cx + cw * p.drips[j * 2]
                val dl = h * p.drips[j * 2 + 1] * 0.5f
                oval.set(dx - 3 * d, top, dx + 3 * d, top + dl)
                c.drawRoundRect(oval, 3 * d, 3 * d, fill)
                c.drawCircle(dx, top + dl, 3.6f * d, fill)
            }
            stroke.color = 0xFF2A1A10.toInt()
            stroke.strokeWidth = 2 * d
            c.drawLine(cx, top, cx, top - h * 0.01f, stroke)
            flame(c, cx, top - h * 0.007f, h * 0.06f * fl[i], w * 0.028f, sin(t * 2.3f + p.ph) * w * 0.007f + sin(t * 5.7f + p.ph) * w * 0.003f)
        }
    }

    private fun flame(c: Canvas, cx: Float, fb: Float, fh: Float, fw: Float, sway: Float) {
        listOf(1f to 0xD9FFAA3C.toInt(), 0.7f to 0xF2FFE196.toInt(), 0.4f to 0xF2FFFAE6.toInt()).forEach { (k, col) ->
            path.reset()
            path.moveTo(cx, fb)
            path.cubicTo(cx - fw * k, fb - fh * 0.15f * k, cx - fw * 0.6f * k + sway * 0.5f, fb - fh * 0.6f * k, cx + sway, fb - fh * k)
            path.cubicTo(cx + fw * 0.6f * k + sway * 0.5f, fb - fh * 0.6f * k, cx + fw * k, fb - fh * 0.15f * k, cx, fb)
            fill.color = col
            c.drawPath(path, fill)
        }
        fill.color = 0x593C5AC8
        oval.set(cx - fw * 0.35f, fb - fh * 0.18f, cx + fw * 0.35f, fb + fh * 0.02f)
        c.drawOval(oval, fill)
    }

    // ---- fireflies in an enchanted forest ---------------------------------------------------------

    private class Fly(
        val x: Float, val y: Float, val ax: Float, val ay: Float, val fx: Float, val fy: Float,
        val ph: Float, val pulse: Float, val z: Float, val warm: Boolean,
    )
    private class Trunk(val x: Float, val w: Float, val lean: Float)
    private class Layer(val y: Float, val color: Int, val ground: Int, val trunks: List<Trunk>)
    private class Shroom(val x: Float, val s: Float, val cyan: Boolean, val layer: Int)
    private class Fern(val x: Float, val s: Float, val ph: Float)
    private class Spark(val x: Float, val p: Float, val speed: Float, val ph: Float)

    private val layers = Random(21).let { r ->
        listOf(
            Triple(0.70f, 0xFF2C465C.toInt(), 9) to (0.012f to 0.022f),
            Triple(0.80f, 0xFF182C38.toInt(), 7) to (0.02f to 0.035f),
            Triple(0.92f, 0xFF091418.toInt(), 5) to (0.04f to 0.075f),
        ).map { (spec, widths) ->
            val (y, col, n) = spec
            val rr = (col shr 16) and 0xFF
            val gg = (col shr 8) and 0xFF
            val bb = col and 0xFF
            val ground = (0xFF shl 24) or ((rr * 0.45f).toInt() shl 16) or ((gg * 0.55f).toInt() shl 8) or (bb * 0.5f).toInt()
            Layer(y, col, ground, List(n) { Trunk(r.nextFloat() * 1.1f - 0.05f, widths.first + r.nextFloat() * (widths.second - widths.first), (r.nextFloat() - 0.5f) * 0.04f) })
        }
    }
    private val flies = Random(9).let { r ->
        List(64) {
            Fly(r.nextFloat(), 0.3f + r.nextFloat() * 0.68f, 0.02f + r.nextFloat() * 0.07f, 0.015f + r.nextFloat() * 0.05f,
                0.03f + r.nextFloat() * 0.08f, 0.03f + r.nextFloat() * 0.07f, r.nextFloat() * TAU, 0.5f + r.nextFloat() * 1.1f,
                r.nextFloat(), r.nextFloat() < 0.75f)
        }
    }
    private val shrooms = Random(13).let { r -> List(12) { Shroom(r.nextFloat(), 0.7f + r.nextFloat() * 0.6f, r.nextFloat() < 0.6f, if (r.nextFloat() < 0.5f) 1 else 2) } }
    private val ferns = Random(14).let { r -> List(16) { Fern(r.nextFloat(), 0.7f + r.nextFloat() * 0.7f, r.nextFloat() * TAU) } }
    private val sparks = Random(15).let { r -> List(30) { Spark(r.nextFloat(), r.nextFloat(), 0.01f + r.nextFloat() * 0.02f, r.nextFloat() * TAU) } }

    private fun fireflies(c: Canvas, w: Float, h: Float, t: Float, d: Float) {
        vertical(c, 0f, 0f, h, w, intArrayOf(0xFF0D1630.toInt(), 0xFF14304A.toInt(), 0xFF0F2A33.toInt(), 0xFF050C0D.toInt()), floatArrayOf(0f, 0.35f, 0.7f, 1f))
        // Moonlight behind the canopy, and shafts of it falling between the trees.
        glow(c, w * 0.7f, h * 0.12f, w * 0.75f, 0xAAD2FF, 0.28f)
        glow(c, w * 0.7f, h * 0.12f, w * 0.12f, 0xE6F0FF, 0.55f)
        for (i in 0 until 4) {
            val x0 = w * (0.45f + i * 0.13f)
            val a = 0.05f + 0.03f * sin(t * 0.4f + i * 1.7f)
            fill.shader = LinearGradient(0f, 0f, 0f, h * 0.9f, color(0xB4DCFF, a), 0x00B4DCFF, Shader.TileMode.CLAMP)
            path.reset()
            path.moveTo(x0, 0f)
            path.lineTo(x0 + w * 0.06f, 0f)
            path.lineTo(x0 - w * 0.23f, h * 0.9f)
            path.lineTo(x0 - w * 0.35f, h * 0.9f)
            path.close()
            c.drawPath(path, fill)
        }
        fill.shader = null
        layers.forEachIndexed { li, layer ->
            // Mist drifting in front of each layer of trees.
            val mistY = h * (0.55f + li * 0.12f)
            for (k in 0 until 3) {
                val mx = ((k * 0.4f + t * 0.004f * (li + 1)) % 1.4f - 0.2f) * w
                glow(c, mx, mistY, w * 0.5f, 0x96C8D2, 0.12f - li * 0.02f)
            }
            fill.color = layer.color
            val base = h * layer.y + h * 0.1f
            layer.trunks.forEach { tr ->
                val x = tr.x * w
                val tw = tr.w * w
                path.reset()
                path.moveTo(x - tw * 0.6f, base)
                path.quadTo(x - tw * 0.45f + tr.lean * w, base - h * 0.5f, x - tw * 0.35f + tr.lean * w * 2, -10f)
                path.lineTo(x + tw * 0.35f + tr.lean * w * 2, -10f)
                path.quadTo(x + tw * 0.45f + tr.lean * w, base - h * 0.5f, x + tw * 0.6f, base)
                path.close()
                c.drawPath(path, fill)
                path.reset()
                path.moveTo(x - tw * 1.2f, base)
                path.quadTo(x - tw * 0.5f, base - tw * 0.6f, x, base - tw * 1.2f)
                path.quadTo(x + tw * 0.5f, base - tw * 0.6f, x + tw * 1.2f, base)
                path.close()
                c.drawPath(path, fill)
            }
            hill(c, w, h, base, h * 0.01f, 5f + li * 2f, li.toFloat(), layer.ground)
            // Glowing mushrooms at the foot of the nearer trees.
            shrooms.filter { it.layer == li }.forEach { m ->
                val mx = m.x * w
                val my = base - 2 * d
                val sz = m.s * (if (li == 2) 2.4f else 1.6f) * d
                val col = if (m.cyan) 0x78E6FF else 0xBE96FF
                val glowA = 0.6f + 0.4f * sin(t * 0.8f + m.x * 20f)
                glow(c, mx, my - 4 * sz, 22 * sz, col, 0.35f * glowA)
                fill.color = 0xCCDCF0F0.toInt()
                c.drawRect(mx - 0.8f * sz, my - 4 * sz, mx + 0.8f * sz, my, fill)
                fill.color = color(col, 0.85f)
                oval.set(mx - 3.4f * sz, my - 6 * sz, mx + 3.4f * sz, my - 2 * sz)
                c.drawArc(oval, 180f, 180f, true, fill)
            }
        }
        // Fern silhouettes along the bottom edge.
        stroke.color = 0xF2050E0C.toInt()
        stroke.strokeWidth = 2 * d
        ferns.forEach { f ->
            val bx = f.x * w
            val by = h * 1.01f
            val s = f.s * h * 0.07f
            for (k in -3..3) {
                val ang = (-PI / 2).toFloat() + k * 0.28f + sin(t * 0.6f + f.ph) * 0.05f
                val side = if (k < 0) -1f else 1f
                path.reset()
                path.moveTo(bx, by)
                path.quadTo(bx + kotlin.math.cos(ang) * s * 0.5f, by + sin(ang) * s * 0.6f, bx + kotlin.math.cos(ang + 0.25f * side) * s, by + sin(ang) * s)
                c.drawPath(path, stroke)
            }
        }
        // Fireflies at different depths: near ones larger and softer.
        flies.forEach { f ->
            val x = (f.x + f.ax * sin(t * f.fx * TAU * 0.3f + f.ph)) * w
            val y = (f.y + f.ay * sin(t * f.fy * TAU * 0.3f + f.ph * 1.7f)) * h
            val a = max(0f, sin(t * f.pulse + f.ph)).pow(1.5f)
            val size = 0.6f + f.z * 1.6f
            glow(c, x, y, 16 * size * d, if (f.warm) 0xFFE278 else 0xC8FF96, 0.45f * a)
            fill.color = color(0xFFFAD7, 0.95f * a)
            c.drawCircle(x, y, 1.3f * size * d, fill)
        }
        // Tiny sparkles rising slowly.
        sparks.forEach { s ->
            val y = (1f - ((s.p + t * s.speed) % 1f)) * h
            val x = s.x * w + sin(t * 0.7f + s.ph) * 8 * d
            fill.color = color(0xDCF0FF, 0.55f * (0.5f + 0.5f * sin(t * 3f + s.ph)))
            c.drawCircle(x, y, 0.9f * d, fill)
        }
    }

    // ---- van Gogh's clouds ------------------------------------------------------------------------

    /**
     * Van Gogh's Wheat Field with Cypresses (1889, The Met, public domain) in two layers: the painting with
     * its sky cut out, and a seamless band of his sky that drifts slowly behind the hills and the cypresses.
     * Both are scaled to the screen once and reused, so each frame is two or three plain bitmap copies.
     */
    @Volatile private var appContext: android.content.Context? = null

    /** Gives the scenes that use pictures a way to load them (call before drawing). */
    fun attach(context: android.content.Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    private var vgKey = ""
    private var vgFg: Bitmap? = null
    private var vgSky: Bitmap? = null
    private var vgTop = 0f

    private fun vanGoghLayers(w: Float, h: Float): Boolean {
        val k = "${w.toInt()}x${h.toInt()}"
        if (k == vgKey && vgFg != null && vgSky != null) return true
        val ctx = appContext ?: return false
        val res = ctx.resources
        val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
        val fg = android.graphics.BitmapFactory.decodeResource(res, R.drawable.vg_wheatfield_fg, opts) ?: return false
        val sky = android.graphics.BitmapFactory.decodeResource(res, R.drawable.vg_wheatfield_sky, opts) ?: return false
        // Cover the screen; on a tall phone the view is centred a little right, to keep the cypresses in it.
        val scale = maxOf(h / fg.height, w / fg.width)
        val fw = fg.width * scale
        val fh = fg.height * scale
        val left = (w / 2f - 0.72f * fw).coerceIn(w - fw, 0f)
        // The part of the painting on screen, at screen size (the hills sit at the bottom).
        val visible = Bitmap.createBitmap(max(1, w.toInt()), max(1, h.toInt()), Bitmap.Config.ARGB_8888)
        Canvas(visible).drawBitmap(fg, null, RectF(left, h - fh, left + fw, h), bitmapPaint)
        val sw = max(1, (sky.width * scale).toInt())
        val sh = max(1, (sky.height * scale).toInt())
        val skyScaled = Bitmap.createScaledBitmap(sky, sw, sh, true)
        fg.recycle()
        if (skyScaled != sky) sky.recycle()
        vgFg?.recycle(); vgSky?.recycle()
        vgFg = visible; vgSky = skyScaled; vgKey = k; vgTop = h - fh
        return true
    }

    private fun clouds(c: Canvas, w: Float, h: Float, t: Float, d: Float) {
        if (!vanGoghLayers(w, h)) {
            c.drawColor(fallback(AppTheme.CLOUDS))
            return
        }
        val sky = vgSky!!
        val fg = vgFg!!
        // The sky band starts at the top of the painting; its loop drifts left, about one screen width a minute and a half.
        c.drawColor(0xFFA9C3DA.toInt())
        val speed = w / 90f
        val tw = sky.width.toFloat()
        var x = -((t * speed) % tw)
        val top = vgTop
        while (x < w) {
            c.drawBitmap(sky, x, top, bitmapPaint)
            x += tw
        }
        c.drawBitmap(fg, 0f, 0f, bitmapPaint)
    }

    // ---- temple bell at dusk ------------------------------------------------------------------------

    /*
     * Inside a zen temple at night: a drawn hall, lit only by three candles and the moon, with a gilt Buddha on a
     * lotus pedestal before a round window onto a moonlit bamboo grove, a polished wooden floor and a low table with
     * the singing bowl. The candle flames flicker, a thread of incense smoke rises straight, then waves, curls and
     * breaks into wisps, and a few specks of dust drift in the light. The picture (drawn for the app at 1080 x 2340)
     * is scaled to the screen once; each frame is a bitmap copy, a few glows, flames, smoke lines and dots.
     */
    private class ZenLight(val x: Float, val y: Float, val r: Float, val strength: Float, val flame: Float, val seed: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
        }
    }

    private var zenKey = ""
    private var zenBg: Bitmap? = null
    private var zenS = 1f
    private var zenLeft = 0f
    private var zenTop = 0f
    private var zenLights: List<ZenLight> = emptyList()
    private val zenSmoke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val zenFlame = Paint(Paint.ANTI_ALIAS_FLAG)
    private val zenDust = Paint(Paint.ANTI_ALIAS_FLAG)

    /** A point of the drawn picture (in its own 1080 x 2340 pixels) on the screen. */
    private fun zx(x: Float) = zenLeft + x * zenS
    private fun zy(y: Float) = zenTop + y * zenS

    private fun zenLayers(w: Float, h: Float): Boolean {
        val k = "${w.toInt()}x${h.toInt()}"
        if (k == zenKey && zenBg != null) return true
        val ctx = appContext ?: return false
        val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
        val pic = android.graphics.BitmapFactory.decodeResource(ctx.resources, R.drawable.zen_scene, opts) ?: return false
        // Cover the screen, centred across and keeping the Buddha (38% down) in view.
        val scale = maxOf(h / pic.height, w / pic.width)
        val pw = pic.width * scale
        val ph = pic.height * scale
        val left = (w / 2f - 0.5f * pw).coerceIn(w - pw, 0f)
        val top = (h / 2f - 0.5f * ph).coerceIn(h - ph, 0f)
        val bg = Bitmap.createBitmap(max(1, w.toInt()), max(1, h.toInt()), Bitmap.Config.ARGB_8888)
        Canvas(bg).drawBitmap(pic, null, RectF(left, top, left + pw, top + ph), bitmapPaint)
        zenS = pw / 1080f
        pic.recycle()
        zenLeft = left; zenTop = top
        // The lights: two candles on the altar and one on the table, each with a flame.
        zenLights = listOf(
            ZenLight(290f, 1200f, 230f, 0.55f, 30f, 0f),
            ZenLight(790f, 1200f, 230f, 0.55f, 30f, 2.1f),
            ZenLight(720f, 1835f, 260f, 0.6f, 24f, 4.3f),
        )
        for (l in zenLights) {
            l.paint.shader = RadialGradient(
                zx(l.x), zy(l.y - l.flame * 0.5f), l.r * zenS,
                intArrayOf(0xFFFFB25A.toInt(), 0x55FF9A3C, 0x00FF9A3C), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP,
            )
        }
        zenBg?.recycle()
        zenBg = bg; zenKey = k
        return true
    }

    /**
     * Filaments of the incense smoke: phase, how far it drifts aside, how strongly it curls, and its opacity.
     * They share the straight thread at the bottom and drift apart higher up.
     */
    private val zenFilaments = arrayOf(
        floatArrayOf(0f, 0f, 1f, 0.55f), floatArrayOf(1.7f, 0.45f, 0.85f, 0.38f), floatArrayOf(3.1f, -0.4f, 0.9f, 0.34f),
        floatArrayOf(4.4f, 0.8f, 0.7f, 0.24f), floatArrayOf(5.6f, -0.75f, 0.75f, 0.22f),
    )

    private fun smooth(a: Float, b: Float, x: Float): Float {
        val u = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return u * u * (3f - 2f * u)
    }

    /**
     * Incense smoke as real smoke behaves: a thin straight thread above the tip (laminar), then waves that travel up
     * the column, small curls that grow with height, and wisps that drift apart, widen and fade. A slow draught leans
     * the whole column now and then. Drawn as short line segments, a soft wide pass under a finer bright one.
     */
    private fun zenIncense(c: Canvas, x0: Float, y0: Float, s: Float, t: Float) {
        val top = 980f
        val laminar = 170f
        val step = 6f
        val draught = 0.6f * sin(t * 0.13f) + 0.4f * sin(t * 0.071f + 2f)
        for (f in zenFilaments) {
            val ph = f[0]; val spread = f[1]; val curlK = f[2]; val alpha = f[3]
            var px = x0
            var py = y0
            var h = step
            while (h <= top) {
                val u = h / top
                val turb = smooth(laminar * 0.6f, laminar + 260f, h)
                val w1 = sin(h * 0.018f - t * 1.6f + ph) * 22f
                val w2 = sin(h * 0.041f - t * 2.3f + ph * 1.9f) * 9f
                val w3 = sin(h * 0.0075f - t * 0.55f + ph * 0.6f) * 40f
                val cr = curlK * turb * (6f + 34f * u)
                val ca = h * 0.045f + sin(h * 0.011f - t * 0.7f + ph) * 2.6f - t * 2.1f + ph * 2.3f
                val lean = draught * 70f * u * u + spread * 210f * u * u * turb
                val x = x0 + (turb * (w1 + w2 + w3 * u) + lean + cos(ca) * cr) * s + sin(h * 0.3f + ph) * 0.4f * s
                val y = y0 - h * s + sin(ca) * cr * 0.55f * s
                val fadeIn = smooth(0f, 40f, h)
                val fadeOut = (1f - u).pow(1.15f)
                val breakup = 0.55f + 0.45f * sin(h * 0.023f - t * 1.1f + ph * 3.7f)
                val a = alpha * fadeIn * fadeOut * (1f - turb * 0.35f * (1f - breakup)) * (if (h < laminar) 1.25f else 1f)
                // Only the first filament draws the shared thread at the bottom.
                if (h > laminar * 0.5f || ph == 0f) {
                    val width = (1.6f + 14f * u * u + 3f * turb) * s
                    zenSmoke.color = color(0xD6D2CC, a * 0.22f)
                    zenSmoke.strokeWidth = width * 3.2f
                    c.drawLine(px, py, x, y, zenSmoke)
                    zenSmoke.color = color(0xE2DED8, a * 0.7f)
                    zenSmoke.strokeWidth = width
                    c.drawLine(px, py, x, y, zenSmoke)
                }
                px = x
                py = y
                h += step
            }
        }
    }

    private fun zen(c: Canvas, w: Float, h: Float, t: Float, d: Float) {
        if (!zenLayers(w, h)) {
            c.drawColor(fallback(AppTheme.ZEN))
            return
        }
        c.drawBitmap(zenBg!!, 0f, 0f, bitmapPaint)
        val s = zenS
        for (l in zenLights) {
            // Each light breathes and flickers on its own, never still and never jumpy.
            val f = 0.75f + 0.1f * sin(t * 0.9f + l.seed) + 0.08f * sin(t * 2.7f + l.seed * 2f) + 0.07f * sin(t * 6.3f + l.seed * 3f)
            l.paint.alpha = ((l.strength * f).coerceIn(0f, 1f) * 255).toInt()
            c.drawRect(0f, 0f, w, h, l.paint)
            if (l.flame <= 0f) continue
            // The flame: an outer orange teardrop and an inner pale core, leaning a little in the draught.
            val fx = zx(l.x)
            val fy = zy(l.y) - 2f * s
            val fh = l.flame * s * (0.88f + 0.12f * f)
            val lean = (4f * sin(t * 1.3f + l.seed) + 2f * sin(t * 3.7f + l.seed))
            c.save()
            c.rotate(lean, fx, fy)
            zenFlame.color = color(0xFFA040, 0.85f)
            oval.set(fx - fh * 0.2f, fy - fh, fx + fh * 0.2f, fy)
            c.drawOval(oval, zenFlame)
            zenFlame.color = color(0xFFF2C8, 0.95f)
            oval.set(fx - fh * 0.1f, fy - fh * 0.62f, fx + fh * 0.1f, fy - fh * 0.05f)
            c.drawOval(oval, zenFlame)
            c.restore()
        }
        zenIncense(c, zx(365.5f), zy(1786f), s, t)
        // Dust in the light: a few warm specks drifting slowly upward and twinkling.
        for (i in 0 until 24) {
            val f = i * 0.6180339f % 1f
            val g = i * 0.7548777f % 1f
            val p = ((t / (40f + 25f * g)) + f) % 1f
            val x = zx(140f + 800f * g) + sin(t * 0.2f + i) * 14f * s
            val y = zy(1700f - p * 1200f)
            val a = sin(PI.toFloat() * p) * (0.3f + 0.25f * sin(t * (0.8f + g) + i * 1.7f))
            zenDust.color = color(0xFFE2B0, a)
            c.drawCircle(x, y, (0.9f + 0.9f * f) * d, zenDust)
        }
    }

    // ---- old book: light from a window, dust and a lifting page corner ---------------------------

    /*
     * The old paper page in a quiet room. A soft beam of light falls across it from a window, brightening and
     * dimming as clouds pass; specks of dust drift slowly in the beam; and every 24 seconds the top corner of the
     * page lifts in a draught and settles again. The page (rag paper, two dog-eared corners and a small tear) is drawn
     * once for the screen's size and then shown as one picture each frame.
     */
    private var bookKey = ""
    private var bookBg: Bitmap? = null
    private val bookBeam = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bookDust = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bookFlap = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bookShade = Paint(Paint.ANTI_ALIAS_FLAG)
    private var bookBw = 0f

    private fun bookLayers(w: Float, h: Float, d: Float): Boolean {
        val k = "${w.toInt()}x${h.toInt()}@$d"
        if (k == bookKey && bookBg != null) return true
        val ctx = appContext ?: return false
        val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
        val pic = android.graphics.BitmapFactory.decodeResource(ctx.resources, R.drawable.paper_texture, opts) ?: return false
        val bg = Bitmap.createBitmap(max(1, w.toInt()), max(1, h.toInt()), Bitmap.Config.ARGB_8888)
        val cv = Canvas(bg)
        // The rag paper with its edge, folded corners and tear, drawn once (see BookPaper).
        BookPaper.draw(cv, w, h, d, pic)
        // The room is a little dimmer than the beam.
        cv.drawColor(0x1C28190A)
        pic.recycle()
        bookBg?.recycle()
        bookBg = bg; bookKey = k
        bookBw = 0.5f * w
        val hw = bookBw / 2f
        bookBeam.shader = LinearGradient(
            -hw, 0f, hw, 0f,
            intArrayOf(0x00FFF6DC, 0x50FFF6DC, 0x8CFFF6DC.toInt(), 0x50FFF6DC, 0x00FFF6DC),
            floatArrayOf(0f, 0.2f, 0.5f, 0.8f, 1f), Shader.TileMode.CLAMP,
        )
        return true
    }

    private fun book(c: Canvas, w: Float, h: Float, t: Float, d: Float) {
        if (!bookLayers(w, h, d)) {
            c.drawColor(0xFFF1E4C6.toInt())
            return
        }
        c.drawBitmap(bookBg!!, 0f, 0f, bitmapPaint)
        // The beam, slanting down from the upper left; passing clouds make it slowly brighten and dim.
        val cloud = 0.75f + 0.25f * (0.5f * sin(t * 0.11f) + 0.3f * sin(t * 0.047f + 1f) + 0.2f * sin(t * 0.23f + 2f))
        val bw = bookBw
        val len = kotlin.math.hypot(w, h) + 200f * d
        c.save()
        c.translate(0.42f * w, 0.5f * h)
        c.rotate(-25f)
        bookBeam.alpha = (cloud.coerceIn(0f, 1f) * 255).toInt()
        c.drawRect(-bw / 2f, -len / 2f, bw / 2f, len / 2f, bookBeam)
        // Dust: specks drifting slowly up the beam, glinting as they turn, brightest at its middle.
        for (i in 0 until 32) {
            val f = i * 0.6180339f % 1f
            val g = i * 0.7548777f % 1f
            val p = ((t / (70f + 40f * g)) + f) % 1f
            val u = (g - 0.5f) * 0.85f * bw + sin(t * 0.17f + i * 1.3f) * 10f * d
            val v = (0.5f - p) * 0.9f * h
            val across = 1f - kotlin.math.abs(u / (bw / 2f))
            val a = sin(PI.toFloat() * p) * (0.45f + 0.4f * sin(t * (0.6f + g) + i * 1.7f)) * across * 1.6f * cloud
            if (a <= 0.01f) continue
            bookDust.color = color(0xFFFCF0, a)
            c.drawCircle(u, v, (1f + 1.2f * f) * d, bookDust)
        }
        c.restore()
        // The top corner of the page (clear of the bottom bar): every 24 seconds it lifts over about five
        // seconds, with a slight flutter, curling down along the right edge, then lies flat again.
        val phase = ((t - 20f) % 24f + 24f) % 24f
        if (phase < 5f) {
            val q = phase / 5f
            val lift = sin(PI.toFloat() * q).pow(2) * (1f + 0.06f * sin(q * PI.toFloat() * 6f))
            val sz = lift * 0.22f * w
            if (sz > 2f) {
                val ax = w - sz; val ay = 0f
                val bx = w; val by = sz * 1.9f
                // The corner (w, 0), folded over the line from A to B.
                val dx = bx - ax; val dy = by - ay
                val k = ((w - ax) * dx + (0f - ay) * dy) / (dx * dx + dy * dy)
                val px = ax + k * dx; val py = ay + k * dy
                val rx = 2f * px - w; val ry = 2f * py
                // Under it, the page below in shadow.
                path.reset(); path.moveTo(ax, ay); path.lineTo(w, 0f); path.lineTo(bx, by); path.close()
                bookShade.color = 0x5A967850
                c.drawPath(path, bookShade)
                // A soft shadow cast by the lifted flap.
                for ((grow, alpha) in listOf(0.14f to 0.10f, 0.07f to 0.14f)) {
                    path.reset(); path.moveTo(ax - grow * sz * 0.3f, ay); path.lineTo(bx, by + grow * sz * 0.3f)
                    path.lineTo(rx - grow * sz, ry + grow * sz); path.close()
                    bookShade.color = color(0x3C2814, alpha * lift)
                    c.drawPath(path, bookShade)
                }
                // The back of the page: darker by the fold, lighter where it catches the light.
                bookFlap.shader = LinearGradient(px, py, rx, ry, 0xFFD6C29A.toInt(), 0xFFF0E4C8.toInt(), Shader.TileMode.CLAMP)
                path.reset(); path.moveTo(ax, ay); path.lineTo(bx, by); path.lineTo(rx, ry); path.close()
                c.drawPath(path, bookFlap)
                stroke.shader = null
                stroke.strokeWidth = 1.2f * d
                stroke.color = 0x60785F3C
                c.drawLine(ax, ay, bx, by, stroke)
            }
        }
    }

    // ---- bamboo grove in the wind ----------------------------------------------------------------

    private class Leaf(val h: Float, val side: Float, val n: Int, val ph: Float)
    private class Cane(val x: Float, val w: Float, val ph: Float, val seg: Float, val lean: Float, val leaves: List<Leaf>)
    private class Grove(val color: Int, val alpha: Float, val sway: Float, val canes: List<Cane>)
    private class Falling(val x: Float, val p: Float, val speed: Float, val ph: Float)

    private val groves = Random(33).let { r ->
        listOf(Triple(10, 0x96B496, 0.55f) to Triple(0.012f, 0.018f, 0.6f), Triple(8, 0x5F8C5F, 0.8f) to Triple(0.018f, 0.028f, 0.8f), Triple(6, 0x346038, 1f) to Triple(0.03f, 0.045f, 1f))
            .map { (a, b) ->
                Grove(a.second, a.third, b.third, List(a.first) {
                    Cane(r.nextFloat() * 1.1f - 0.05f, b.first + r.nextFloat() * (b.second - b.first), r.nextFloat() * TAU, 0.07f + r.nextFloat() * 0.05f,
                        (r.nextFloat() - 0.5f) * 0.06f, List(5) { Leaf(0.1f + r.nextFloat() * 0.6f, if (r.nextFloat() < 0.5f) -1f else 1f, 3 + r.nextInt(3), r.nextFloat() * TAU) })
                })
            }
    }
    private val falling = Random(34).let { r -> List(6) { Falling(r.nextFloat(), r.nextFloat(), 0.012f + r.nextFloat() * 0.01f, r.nextFloat() * TAU) } }

    private fun caneX(cane: Cane, grove: Grove, w: Float, h: Float, t: Float, y: Float): Float {
        val k = 1f - y / h
        val wind = (sin(t * 0.5f + cane.ph) * 0.6f + sin(t * 1.3f + cane.ph * 2f) * 0.25f) * grove.sway
        return cane.x * w + cane.lean * w * k + wind * w * 0.04f * k * k
    }

    private fun bamboo(c: Canvas, w: Float, h: Float, t: Float, d: Float) {
        vertical(c, 0f, 0f, h, w, intArrayOf(0xFFEEF4E6.toInt(), 0xFFD6E6CF.toInt(), 0xFFA9C6A0.toInt()), floatArrayOf(0f, 0.5f, 1f))
        glow(c, w * 0.8f, h * 0.08f, w * 0.9f, 0xFFFAE1, 0.6f)
        for (i in 0 until 4) {
            val x0 = w * (0.6f + i * 0.12f)
            val a = 0.08f + 0.04f * sin(t * 0.3f + i)
            fill.shader = LinearGradient(0f, 0f, 0f, h, color(0xFFFCE6, a), 0x00FFFCE6, Shader.TileMode.CLAMP)
            path.reset()
            path.moveTo(x0, 0f)
            path.lineTo(x0 + w * 0.05f, 0f)
            path.lineTo(x0 - w * 0.3f, h)
            path.lineTo(x0 - w * 0.42f, h)
            path.close()
            c.drawPath(path, fill)
        }
        fill.shader = null
        groves.forEachIndexed { li, grove ->
            glow(c, w * 0.5f, h * (0.75f - li * 0.1f), w * 0.9f, 0xEBF5E6, 0.25f)
            val node = (((grove.color shr 16 and 0xFF) * 0.7f).toInt() shl 16) or (((grove.color shr 8 and 0xFF) * 0.7f).toInt() shl 8) or ((grove.color and 0xFF) * 0.7f).toInt()
            grove.canes.forEach { cane ->
                val tw = cane.w * w
                val steps = 24
                stroke.strokeCap = Paint.Cap.BUTT
                stroke.color = color(grove.color, grove.alpha)
                stroke.strokeWidth = tw
                path.reset()
                for (i in 0..steps) {
                    val y = h - i * h * 1.05f / steps
                    val x = caneX(cane, grove, w, h, t, y)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                c.drawPath(path, stroke)
                stroke.color = color(0xFFFFF0, 0.18f * grove.alpha)
                stroke.strokeWidth = tw * 0.18f
                path.offset(-tw * 0.22f, 0f)
                c.drawPath(path, stroke)
                stroke.color = color(node, grove.alpha)
                stroke.strokeWidth = max(1f, tw * 0.18f)
                var y = h - cane.seg * h
                while (y > 0f) {
                    val x = caneX(cane, grove, w, h, t, y)
                    c.drawLine(x - tw * 0.55f, y, x + tw * 0.55f, y, stroke)
                    y -= cane.seg * h
                }
                stroke.strokeCap = Paint.Cap.ROUND
                fill.color = color(grove.color, grove.alpha)
                cane.leaves.forEach { lf ->
                    val ly = h * (1f - lf.h) * 0.9f
                    val lx = caneX(cane, grove, w, h, t, ly)
                    val len = (26f + li * 14f) * d
                    for (i in 0 until lf.n) {
                        val ang = lf.side * (0.35f + i * 0.28f) + sin(t * 1.1f + lf.ph + i) * 0.12f - (if (lf.side < 0) PI.toFloat() else 0f)
                        val ex = lx + kotlin.math.cos(ang) * len
                        val ey = ly + sin(ang) * len * 0.55f + len * 0.25f
                        val mx = (lx + ex) / 2
                        val my = (ly + ey) / 2
                        val nx = -(ey - ly) * 0.09f
                        val ny = (ex - lx) * 0.09f
                        path.reset()
                        path.moveTo(lx, ly)
                        path.quadTo(mx + nx, my + ny, ex, ey)
                        path.quadTo(mx - nx, my - ny, lx, ly)
                        c.drawPath(path, fill)
                    }
                }
            }
        }
        fill.color = 0xD9789A5A.toInt()
        falling.forEach { f ->
            val y = ((f.p + t * f.speed) % 1f) * h
            val x = f.x * w + sin(t * 0.8f + f.ph) * 30 * d
            c.save()
            c.translate(x, y)
            c.rotate(sin(t * 1.5f + f.ph) * 46f)
            path.reset()
            path.moveTo(-9 * d, 0f)
            path.quadTo(0f, -3 * d, 9 * d, 0f)
            path.quadTo(0f, 3 * d, -9 * d, 0f)
            c.drawPath(path, fill)
            c.restore()
        }
        vertical(c, 0f, h * 0.93f, h, w, intArrayOf(0x003C5A37, 0xCC284628.toInt()), null)
    }
}
