package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The pink sky with butterflies, drawn on a plain Android canvas so the app background, the share picture and the
 * live wallpaper share one picture. Not thread-safe; call from one thread at a time.
 *
 * Two kinds of butterfly share the sky. The pink ones are simple and storybook-like, drifting across and bobbing as
 * they go. Among them fly a few true-to-life ones, monarchs and glasswings: their wings are painted once into small
 * pictures, with veins, dark margins, white spots and a rosy blush, and flapped by squeezing them, as a wing turning
 * edge-on looks from above. They fly the way butterflies do: bursts of flapping that lift them a little with each
 * downstroke, short glides with the wings held open, and wandering paths with the head turned the way they go.
 */
internal object ButterflyArt {
    // ---- the kinds ------------------------------------------------------------------------------------------------

    /** A cubic edge of a wing, kept so spots can be set along it. */
    private class Edge(val p0: PointF, val p1: PointF, val p2: PointF, val p3: PointF) {
        fun at(t: Float): PointF {
            val u = 1 - t
            return PointF(
                u * u * u * p0.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x,
                u * u * u * p0.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y,
            )
        }
        /** A point [inset] inside the wing from the edge at [t] (the wing lies to the left of the edge's direction). */
        fun inside(t: Float, inset: Float, towards: PointF): PointF {
            val a = at(max(0f, t - 0.01f)); val b = at(min(1f, t + 0.01f)); val p = at(t)
            var nx = -(b.y - a.y); var ny = b.x - a.x
            val l = hypot(nx, ny).coerceAtLeast(1e-5f); nx /= l; ny /= l
            if ((towards.x - p.x) * nx + (towards.y - p.y) * ny < 0) { nx = -nx; ny = -ny }
            return PointF(p.x + nx * inset, p.y + ny * inset)
        }
    }

    /** A wing outline in wing units: the body runs down x = 0, head up, the right-hand wing out along +x. */
    private class Wing(val path: Path, val outer: Edge, val front: Edge, val centre: PointF, val base: PointF)

    private fun forewing(ax: Float, ay: Float, tx: Float, ty: Float, bulge: Float): Wing {
        val base = PointF(0.03f, -0.16f)
        val front = Edge(base, PointF(0.2f, -0.58f), PointF(ax - 0.38f, ay - 0.1f), PointF(ax, ay))
        val outer = Edge(PointF(ax, ay), PointF(ax + 0.05f + bulge, ay + 0.32f), PointF(tx + 0.12f + bulge, ty - 0.22f), PointF(tx, ty))
        val p = Path().apply {
            moveTo(base.x, base.y)
            cubicTo(front.p1.x, front.p1.y, front.p2.x, front.p2.y, ax, ay)
            cubicTo(outer.p1.x, outer.p1.y, outer.p2.x, outer.p2.y, tx, ty)
            cubicTo(tx - 0.28f, ty + 0.05f, 0.2f, 0.02f, 0.03f, -0.03f)
            close()
        }
        return Wing(p, outer, front, PointF(ax * 0.55f, (ay + ty) * 0.42f), base)
    }

    private fun hindwing(ox: Float, oy: Float, bx: Float, by: Float, tail: Float): Wing {
        val base = PointF(0.03f, -0.06f)
        val front = Edge(base, PointF(0.35f, -0.16f), PointF(ox - 0.08f, oy - 0.3f), PointF(ox, oy))
        val outer = Edge(PointF(ox, oy), PointF(ox + 0.05f, oy + 0.32f), PointF(bx + 0.22f, by + 0.02f), PointF(bx, by))
        val p = Path().apply {
            moveTo(base.x, base.y)
            cubicTo(front.p1.x, front.p1.y, front.p2.x, front.p2.y, ox, oy)
            cubicTo(outer.p1.x, outer.p1.y, outer.p2.x, outer.p2.y, bx, by)
            if (tail > 0f) {
                cubicTo(bx - 0.01f, by + 0.1f, bx + 0.01f, by + tail - 0.06f, bx - 0.04f, by + tail)
                cubicTo(bx - 0.09f, by + tail - 0.02f, bx - 0.1f, by + 0.14f, bx - 0.15f, by + 0.03f)
            }
            cubicTo(0.12f, by - 0.02f, 0.05f, 0.32f, 0.03f, 0.06f)
            close()
        }
        return Wing(p, outer, front, PointF(ox * 0.5f, (oy + by) * 0.45f), base)
    }

    private class Kind(
        val fore: Wing, val hind: Wing,
        val paintFore: Painter.(Wing) -> Unit, val paintHind: Painter.(Wing) -> Unit,
        val body: Int, val bodyMark: Int, val shimmer: Boolean = false,
    ) {
        var foreBmp: Bitmap? = null
        var hindBmp: Bitmap? = null
        var bodyBmp: Bitmap? = null
    }

    private val black = 0xFF17110F.toInt()
    private val white = 0xFFFFFDF6.toInt()

    private val kinds: List<Kind> = listOf(
        // Monarch: orange with black veins, a black border set with two rows of white dots.
        Kind(
            forewing(1.02f, -0.9f, 0.72f, -0.05f, 0.02f), hindwing(0.8f, 0.12f, 0.22f, 0.86f, 0f),
            paintFore = { w ->
                gradient(0xFFE0701A.toInt(), 0xFFF3A23E.toInt(), w)
                veins(w, 8, black, 0.028f)
                border(w, black, 0.1f); front(w, black, 0.05f)
                apexPatch(w, black, 0.3f)
                spots(w, 0.07f, 0.12f, 0.9f, 9, 0.026f, white); spots(w, 0.035f, 0.08f, 0.85f, 8, 0.018f, white)
                spot(w.outer.at(0.12f).let { PointF(it.x - 0.2f, it.y + 0.06f) }, 0.04f, 0xFFF6C27A.toInt())
                spot(w.outer.at(0.18f).let { PointF(it.x - 0.3f, it.y + 0.1f) }, 0.035f, white)
                basal(0.45f, 0.35f)
            },
            paintHind = { w ->
                gradient(0xFFDA6A16.toInt(), 0xFFF0A040.toInt(), w)
                veins(w, 7, black, 0.03f)
                border(w, black, 0.11f)
                spots(w, 0.075f, 0.05f, 0.95f, 8, 0.024f, white); spots(w, 0.03f, 0.08f, 0.9f, 7, 0.016f, white)
                basal(0.4f, 0.35f)
            },
            body = black, bodyMark = white,
        ),
        // Glasswing: clear wings with dark veins and edges, a rosy blush on the hindwing.
        Kind(
            forewing(0.98f, -0.88f, 0.68f, -0.04f, 0.03f), hindwing(0.78f, 0.14f, 0.24f, 0.84f, 0f),
            paintFore = { w ->
                gradient(0x40FFFFFF, 0x30FFF0F6, w)
                veins(w, 8, 0xFF4A2A32.toInt(), 0.012f, alpha = 210)
                border(w, 0xFF4A2A32.toInt(), 0.05f); front(w, 0xFF4A2A32.toInt(), 0.04f)
                apexPatch(w, 0xFF6A3A44.toInt(), 0.12f, alpha = 160)
            },
            paintHind = { w ->
                gradient(0x40FFFFFF, 0x30FFF0F6, w)
                radial(PointF(0.42f, 0.62f), 0.42f, 0xD0F06FA0.toInt(), 0x00F06FA0)
                eye(PointF(0.45f, 0.66f), 0.06f, intArrayOf(0xFF2A1A1E.toInt(), 0xFFFFF2B0.toInt()))
                veins(w, 7, 0xFF4A2A32.toInt(), 0.012f, alpha = 210)
                border(w, 0xFF4A2A32.toInt(), 0.045f)
            },
            body = 0xFF3A2A2E.toInt(), bodyMark = 0xFF7A6066.toInt(),
        ),
    )

    // ---- painting the wings once --------------------------------------------------------------------------------

    /** Pixels per wing unit in the painted wing pictures. */
    private const val PX = 120f
    private val foreBox = RectF(-0.06f, -1.12f, 1.3f, 0.12f)
    private val hindBox = RectF(-0.06f, -0.3f, 1.05f, 1.35f)
    private val bodyBox = RectF(-0.4f, -1.05f, 0.4f, 0.78f)

    /** Brushes for painting inside one wing, in wing units. */
    private class Painter(val c: Canvas, val wing: Wing) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val box = RectF(-0.2f, -1.3f, 1.4f, 1.5f)

        fun fill(path: Path, color: Int) { if (color == 0) return; p.shader = null; p.style = Paint.Style.FILL; p.color = color; c.drawPath(path, p) }

        fun gradient(inner: Int, outer: Int, w: Wing) {
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(w.base.x, w.base.y, w.outer.at(0.5f).x, w.outer.at(0.5f).y, inner, outer, Shader.TileMode.CLAMP)
            c.drawRect(box, p); p.shader = null
        }

        fun radial(at: PointF, r: Float, inner: Int, outer: Int) {
            p.style = Paint.Style.FILL
            p.shader = RadialGradient(at.x, at.y, r, inner, outer, Shader.TileMode.CLAMP)
            c.drawRect(box, p); p.shader = null
        }

        /** The darker, hairy root of the wing. */
        fun basal(r: Float, strength: Float, color: Int = 0xFF1A0F0C.toInt()) {
            val a = (strength * 255).toInt()
            radial(PointF(0f, wing.base.y), r, Color.argb(a, Color.red(color), Color.green(color), Color.blue(color)), color and 0x00FFFFFF)
        }

        /**
         * Veins as they run in a real wing: a few from the root close a long cell in the middle of the wing, and the
         * rest branch from the edge of that cell out to the margins.
         */
        fun veins(w: Wing, n: Int, color: Int, width: Float, alpha: Int = 255) {
            p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = color; p.alpha = alpha
            val root = PointF(w.base.x + 0.02f, w.base.y + 0.04f)
            val mid = w.outer.at(0.5f)
            val end = PointF(root.x + (mid.x - root.x) * 0.52f, root.y + (mid.y - root.y) * 0.52f)
            // The cell's two sides bow apart, towards the front edge and towards the back.
            val dx = end.x - root.x; val dy = end.y - root.y
            val l = hypot(dx, dy); val nx = -dy / l; val ny = dx / l
            val bow = l * 0.22f
            val up = PointF((root.x + end.x) / 2 + nx * bow, (root.y + end.y) / 2 + ny * bow)
            val dn = PointF((root.x + end.x) / 2 - nx * bow, (root.y + end.y) / 2 - ny * bow)
            fun q(a: PointF, c: PointF, b: PointF, t: Float) = PointF(
                (1 - t) * (1 - t) * a.x + 2 * (1 - t) * t * c.x + t * t * b.x,
                (1 - t) * (1 - t) * a.y + 2 * (1 - t) * t * c.y + t * t * b.y,
            )
            // Which side of the cell faces the front edge.
            val frontSide = if ((w.front.at(0.5f).x - up.x) * nx + (w.front.at(0.5f).y - up.y) * ny < 0) dn else up
            val backSide = if (frontSide === up) dn else up
            p.strokeWidth = width
            c.drawPath(Path().apply { moveTo(root.x, root.y); quadTo(up.x, up.y, end.x, end.y); quadTo(end.x, end.y, end.x, end.y) }, p)
            c.drawPath(Path().apply { moveTo(root.x, root.y); quadTo(dn.x, dn.y, end.x, end.y) }, p)
            for (i in 0 until n) {
                val f = i / (n - 1f)
                val tip = if (f < 0.25f) w.front.at(0.5f + f * 1.8f) else w.outer.at((f - 0.25f) / 0.75f * 0.96f + 0.02f)
                val start = when {
                    i == n - 1 -> root // the last runs from the root along the back of the wing
                    f < 0.45f -> q(root, frontSide, end, 0.45f + f * 1.2f)
                    f < 0.62f -> end
                    else -> q(root, backSide, end, 1f - (f - 0.62f) * 1.6f)
                }
                val m = PointF((start.x + tip.x) / 2, (start.y + tip.y) / 2)
                val bend = PointF(m.x + (start.y - tip.y) * 0.05f, m.y - (start.x - tip.x) * 0.05f)
                p.strokeWidth = width * (if (i == n - 1) 1.1f else 0.85f)
                c.drawPath(Path().apply { moveTo(start.x, start.y); quadTo(bend.x, bend.y, tip.x, tip.y) }, p)
            }
            // The vein along the front edge.
            p.strokeWidth = width * 1.1f
            val f0 = w.front
            c.drawPath(Path().apply { moveTo(root.x, root.y); cubicTo(f0.p1.x + 0.02f, f0.p1.y + 0.04f, f0.p2.x, f0.p2.y + 0.05f, f0.p3.x - 0.05f, f0.p3.y + 0.06f) }, p)
            p.alpha = 255; p.style = Paint.Style.FILL
        }

        /** A band of [width] along the outer edge (half of a stroke twice as wide shows inside the clip). */
        fun border(w: Wing, color: Int, width: Float) {
            p.style = Paint.Style.STROKE; p.color = color; p.strokeWidth = width * 2f; p.strokeJoin = Paint.Join.ROUND
            val e = w.outer
            c.drawPath(Path().apply { moveTo(e.p0.x, e.p0.y); cubicTo(e.p1.x, e.p1.y, e.p2.x, e.p2.y, e.p3.x, e.p3.y) }, p)
            // Carry it round any tail too.
            c.drawPath(w.path, p.apply { strokeWidth = width * 0.6f })
            p.style = Paint.Style.FILL
        }

        fun front(w: Wing, color: Int, width: Float) {
            p.style = Paint.Style.STROKE; p.color = color; p.strokeWidth = width * 2f
            val e = w.front
            c.drawPath(Path().apply { moveTo(e.p0.x, e.p0.y); cubicTo(e.p1.x, e.p1.y, e.p2.x, e.p2.y, e.p3.x, e.p3.y) }, p)
            p.style = Paint.Style.FILL
        }

        /** The dark tip of a forewing. */
        fun apexPatch(w: Wing, color: Int, r: Float, alpha: Int = 255) {
            p.style = Paint.Style.FILL; p.color = color; p.alpha = alpha
            val a = w.outer.p0
            c.drawOval(a.x - r * 1.1f, a.y - r * 0.7f, a.x + r * 0.5f, a.y + r * 1.25f, p)
            p.alpha = 255
        }

        fun spot(at: PointF, r: Float, color: Int) { p.style = Paint.Style.FILL; p.color = color; c.drawCircle(at.x, at.y, r, p) }

        fun ellipse(at: PointF, rx: Float, ry: Float, angle: Float, color: Int) {
            p.style = Paint.Style.FILL; p.color = color
            c.save(); c.rotate(angle, at.x, at.y); c.drawOval(at.x - rx, at.y - ry, at.x + rx, at.y + ry, p); c.restore()
        }

        /** A row of round spots set [inset] in from the outer edge. */
        fun spots(w: Wing, inset: Float, from: Float, to: Float, n: Int, r: Float, color: Int) {
            for (i in 0 until n) spot(w.outer.inside(from + (to - from) * i / (n - 1f), inset, w.centre), r, color)
        }

        /** A row of crescent-shaped spots set into a border. */
        fun lunules(w: Wing, inset: Float, from: Float, to: Float, n: Int, r: Float, color: Int) {
            for (i in 0 until n) {
                val t = from + (to - from) * i / (n - 1f)
                val a = w.outer.at(max(0f, t - 0.01f)); val b = w.outer.at(min(1f, t + 0.01f))
                val at = w.outer.inside(t, inset, w.centre)
                ellipse(at, r * 1.1f, r * 0.55f, Math.toDegrees(atan2(b.y - a.y, b.x - a.x).toDouble()).toFloat(), color)
            }
        }

        /** Bands across the wing from the front edge inwards, at fractions along the front edge. */
        fun stripes(w: Wing, at: FloatArray, widths: FloatArray, color: Int, alpha: Int = 255) {
            p.style = Paint.Style.STROKE; p.color = color; p.alpha = alpha; p.strokeCap = Paint.Cap.BUTT
            at.forEachIndexed { i, f ->
                val top = w.front.at(f)
                p.strokeWidth = widths[i]
                c.drawLine(top.x, top.y - 0.1f, top.x + 0.1f + f * 0.2f, top.y + 1.2f, p)
            }
            p.alpha = 255; p.style = Paint.Style.FILL
        }

        /** An eyespot: rings from outside in. */
        fun eye(at: PointF, r: Float, rings: IntArray) {
            rings.forEachIndexed { i, col -> spot(at, r * (1f - i / (rings.size + 0.6f)), col) }
            spot(PointF(at.x - r * 0.15f, at.y - r * 0.15f), r * 0.12f, 0xE6FFFFFF.toInt())
        }

        /** A fine dusting of scales, so the colour isn't flat. */
        fun scales(seed: Int) {
            val rnd = Random(seed); p.style = Paint.Style.FILL
            repeat(900) {
                val x = rnd.nextFloat() * 1.3f; val y = -1.1f + rnd.nextFloat() * 2.4f
                p.color = if (rnd.nextBoolean()) 0x14FFFFFF else 0x14000000
                c.drawCircle(x, y, 0.006f + rnd.nextFloat() * 0.008f, p)
            }
        }
    }

    private fun paintWing(w: Wing, box: RectF, seed: Int, painter: Painter.(Wing) -> Unit): Bitmap {
        val bmp = Bitmap.createBitmap((box.width() * PX).toInt(), (box.height() * PX).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(PX, PX); c.translate(-box.left, -box.top)
        c.save(); c.clipPath(w.path)
        Painter(c, w).apply { painter(w); scales(seed) }
        c.restore()
        // A fine dark edge, and the fringe of pale hairs along it.
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.012f; color = 0x99201418.toInt() }
        c.drawPath(w.path, p)
        return bmp
    }

    private fun paintBody(k: Kind): Bitmap {
        val box = bodyBox
        val bmp = Bitmap.createBitmap((box.width() * PX).toInt(), (box.height() * PX).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(PX, PX); c.translate(-box.left, -box.top)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Antennae with clubbed tips.
        p.style = Paint.Style.STROKE; p.strokeWidth = 0.018f; p.color = k.body; p.strokeCap = Paint.Cap.ROUND
        for (s in intArrayOf(-1, 1)) {
            c.drawPath(Path().apply { moveTo(s * 0.025f, -0.4f); quadTo(s * 0.1f, -0.7f, s * 0.24f, -0.92f) }, p)
            p.style = Paint.Style.FILL
            c.drawOval(s * 0.24f - 0.03f, -0.98f, s * 0.24f + 0.03f, -0.88f, p)
            p.style = Paint.Style.STROKE
        }
        p.style = Paint.Style.FILL
        // Abdomen: tapered, ringed.
        p.color = k.body
        c.drawPath(Path().apply {
            moveTo(-0.055f, 0.0f); cubicTo(-0.07f, 0.25f, -0.04f, 0.55f, 0f, 0.66f)
            cubicTo(0.04f, 0.55f, 0.07f, 0.25f, 0.055f, 0f); close()
        }, p)
        p.color = k.bodyMark; p.alpha = 150; p.style = Paint.Style.STROKE; p.strokeWidth = 0.012f
        for (i in 1..5) { val y = i * 0.1f; val hw = 0.055f * (1 - y / 0.75f); c.drawLine(-hw, y, hw, y, p) }
        p.alpha = 255; p.style = Paint.Style.FILL
        // Thorax, furred; head with eyes.
        p.color = k.body
        c.drawOval(-0.085f, -0.34f, 0.085f, 0.04f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 0.008f; p.color = k.bodyMark; p.alpha = 110
        val rnd = Random(5)
        repeat(40) {
            val a = rnd.nextFloat() * 2 * PI.toFloat(); val y = -0.15f + sin(a) * 0.17f; val x = cos(a) * 0.08f
            c.drawLine(x, y, x * 1.35f, y + sin(a) * 0.03f, p)
        }
        p.alpha = 255; p.style = Paint.Style.FILL
        p.color = k.body; c.drawCircle(0f, -0.4f, 0.065f, p)
        p.color = 0xFF5A4A3A.toInt(); c.drawCircle(-0.042f, -0.415f, 0.028f, p); c.drawCircle(0.042f, -0.415f, 0.028f, p)
        p.color = k.bodyMark
        c.drawCircle(-0.03f, -0.2f, 0.014f, p); c.drawCircle(0.03f, -0.2f, 0.014f, p)
        return bmp
    }

    private fun ready(k: Kind, i: Int) {
        if (k.foreBmp?.isRecycled != false) k.foreBmp = paintWing(k.fore, foreBox, 100 + i, k.paintFore)
        if (k.hindBmp?.isRecycled != false) k.hindBmp = paintWing(k.hind, hindBox, 200 + i, k.paintHind)
        if (k.bodyBmp?.isRecycled != false) k.bodyBmp = paintBody(k)
    }

    // ---- the pink storybook butterflies --------------------------------------------------------------------------

    private class PinkFly(
        val y: Float, val speed: Float, val size: Float, val phase: Float,
        val wobble: Float, val color: Int, val flapRate: Float,
    )

    private val palette = intArrayOf(
        0xFFE84393.toInt(), 0xFFFF7EB6.toInt(), 0xFFB56CF0.toInt(),
        0xFFFFFFFF.toInt(), 0xFFFF5C8A.toInt(), 0xFFF06FC4.toInt(),
    )
    private val pinkFlies = Random(7).let { rnd ->
        List(14) {
            PinkFly(
                y = 0.27f + rnd.nextFloat() * 0.67f, // under the clock
                speed = 0.018f + rnd.nextFloat() * 0.03f,
                size = 0.7f + rnd.nextFloat() * 0.8f,
                phase = rnd.nextFloat(),
                wobble = 0.02f + rnd.nextFloat() * 0.04f,
                color = palette[it % palette.size],
                flapRate = 7f + rnd.nextFloat() * 5f,
            )
        }
    }
    private val upperWing = Path().apply {
        moveTo(0f, -0.1f)
        cubicTo(0.35f, -1.05f, 1.15f, -0.95f, 0.95f, -0.25f)
        cubicTo(0.85f, 0.02f, 0.35f, 0.05f, 0f, 0f)
    }
    private val lowerWing = Path().apply {
        moveTo(0f, 0f)
        cubicTo(0.5f, 0.08f, 0.85f, 0.5f, 0.6f, 0.85f)
        cubicTo(0.4f, 1.05f, 0.1f, 0.6f, 0f, 0.15f)
    }
    /** One wing gradient per colour, made once (drawn in wing units, so one size fits all). */
    private val pinkShaders = palette.map { RadialGradient(0f, 0f, 1.1f, intArrayOf(blend(it, Color.WHITE, 0.55f), it), null, Shader.TileMode.CLAMP) }

    private fun pinkFly(canvas: Canvas, f: PinkFly, w: Float, h: Float, t: Float, unit: Float) {
        // Each butterfly drifts across the screen and wraps round, bobbing as it goes.
        val span = w + 4 * unit
        val x = ((f.phase + t * f.speed) % 1f) * span - 2 * unit
        val bob = f.phase * 20f + t * 1.3f
        val y = f.y * h + sin(bob) * f.wobble * h
        val tilt = 30f + cos(bob) * 12f
        // Seen from above, beating wings look narrower, then wide again.
        val flap = 0.25f + 0.75f * abs(cos(t * f.flapRate + f.phase * 10f))
        val s = unit * f.size
        val edge = blend(f.color, 0xFF5A1036.toInt(), 0.45f)
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(tilt)
        canvas.scale(s, s)
        for (side in intArrayOf(1, -1)) {
            canvas.save()
            canvas.scale(side * flap, 1f)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.shader = pinkShaders[palette.indexOf(f.color)]
            paint.alpha = 235
            canvas.drawPath(upperWing, paint)
            canvas.drawPath(lowerWing, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.05f
            paint.color = edge
            canvas.drawPath(upperWing, paint)
            canvas.drawPath(lowerWing, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(200, 255, 255, 255)
            canvas.drawCircle(0.72f, -0.5f, 0.09f, paint)
            canvas.restore()
        }
        // Body and antennae.
        paint.color = 0xFF4A1C33.toInt()
        canvas.drawOval(-0.06f, -0.4f, 0.06f, 0.5f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.035f
        canvas.drawLine(0f, -0.38f, -0.2f, -0.72f, paint)
        canvas.drawLine(0f, -0.38f, 0.2f, -0.72f, paint)
        paint.style = Paint.Style.FILL
        canvas.restore()
    }

    private fun blend(a: Int, b: Int, f: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt(),
    )

    // ---- flight -------------------------------------------------------------------------------------------------

    private class Fly(
        val kind: Int, val size: Float, val dir: Float, val speed: Float, val phase: Float, val y0: Float,
        val ax: Float, val fx: Float, val px: Float, val ay: Float, val fy: Float, val py: Float,
        val ay2: Float, val fy2: Float, val flapRate: Float, val flapPhase: Float, val glideRate: Float, val glidePhase: Float,
    )

    private val flies: List<Fly> = Random(21).let { rnd ->
        // Far ones first, so the nearer fly over them.
        List(6) { i ->
            val near = when { i < 2 -> 0.62f; i < 4 -> 0.95f; else -> 1.35f }
            Fly(
                kind = i % 2,
                size = near * (0.88f + rnd.nextFloat() * 0.24f),
                dir = if (rnd.nextFloat() < 0.6f) 1f else -1f,
                speed = (0.012f + rnd.nextFloat() * 0.016f) * near,
                phase = rnd.nextFloat(),
                y0 = 0.28f + rnd.nextFloat() * 0.66f,
                ax = 0.03f + rnd.nextFloat() * 0.04f, fx = 0.3f + rnd.nextFloat() * 0.4f, px = rnd.nextFloat() * 6.28f,
                ay = 0.025f + rnd.nextFloat() * 0.04f, fy = 0.25f + rnd.nextFloat() * 0.35f, py = rnd.nextFloat() * 6.28f,
                ay2 = 0.01f + rnd.nextFloat() * 0.015f, fy2 = 0.9f + rnd.nextFloat() * 0.6f,
                flapRate = 2f * PI.toFloat() * (2.2f + rnd.nextFloat() * 1.4f), flapPhase = rnd.nextFloat() * 6.28f,
                glideRate = 0.35f + rnd.nextFloat() * 0.3f, glidePhase = rnd.nextFloat() * 6.28f,
            )
        }
    }

    private class Glow(val x: Float, val y: Float, val r: Float, val alpha: Int)

    private val glows = Random(3).let { rnd ->
        List(24) { Glow(rnd.nextFloat(), rnd.nextFloat(), 0.02f + rnd.nextFloat() * 0.07f, 25 + rnd.nextInt(45)) }
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val m = Matrix()
    private var sky: LinearGradient? = null
    private var skySize = 0f to 0f

    /** Shades for a wing turned towards edge-on, and (for the morpho) the blue flash as it catches the light. */
    private val shades = Array(12) { i -> val v = (150 + i * 105 / 11); LightingColorFilter(Color.rgb(v, v, v), 0) }
    private val flashes = Array(12) { i -> val v = (150 + i * 105 / 11); Array(4) { f -> LightingColorFilter(Color.rgb(v, v, v), Color.rgb(0, f * 14, f * 30)) } }

    private fun smooth(e0: Float, e1: Float, x: Float): Float { val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }

    /** [t] is the animation time in seconds; a fixed value gives a still picture. */
    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, density: Float) {
        if (skySize != w to h) {
            sky = LinearGradient(
                0f, 0f, w * 0.3f, h,
                intArrayOf(0xFFFFE4F0.toInt(), 0xFFFBB8D5.toInt(), 0xFFF290BC.toInt()),
                null, Shader.TileMode.CLAMP,
            )
            skySize = w to h
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE // full strength: the last glow left the paint faint
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Soft out-of-focus light.
        glows.forEachIndexed { i, g ->
            paint.color = Color.argb(g.alpha, 255, 255, 255)
            canvas.drawCircle((g.x + sin(t * 0.25f + i) * 0.01f) * w, g.y * h, g.r * min(w, h), paint)
        }

        kinds.forEachIndexed { i, k -> ready(k, i) }
        val unit = 30f * density
        // The far true-to-life ones first, then the pink ones, then the nearer true-to-life ones over them.
        for (f in flies) if (f.size < 0.8f) realFly(canvas, f, w, h, t, unit)
        for (f in pinkFlies) pinkFly(canvas, f, w, h, t, 22f * density)
        for (f in flies) if (f.size >= 0.8f) realFly(canvas, f, w, h, t, unit)
    }

    private fun realFly(canvas: Canvas, f: Fly, w: Float, h: Float, t: Float, unit: Float) {
        val k = kinds[f.kind]
        val s = unit * f.size
        val margin = 2.5f * s / w
        // A wandering path: steady drift plus slow swerves, wrapping round the screen.
        val raw = f.phase + f.dir * f.speed * t + f.ax * sin(f.fx * t + f.px)
        val span = 1f + 2 * margin
        val x = (((raw % 1f) + 1f) % 1f) * span - margin
        val yRaw = f.y0 + f.ay * sin(f.fy * t + f.py) + f.ay2 * sin(f.fy2 * t + f.px)
        val y = ((yRaw % 1f) + 1f) % 1f
        val vx = (f.dir * f.speed + f.ax * f.fx * cos(f.fx * t + f.px)) * w
        val vy = (f.ay * f.fy * cos(f.fy * t + f.py) + f.ay2 * f.fy2 * cos(f.fy2 * t + f.px)) * h

        // Bursts of flapping between short glides with the wings held open.
        val glide = smooth(0.55f, 0.85f, sin(f.glideRate * t + f.glidePhase))
        val beat = f.flapRate * t + f.flapPhase
        fun angle(lag: Float): Float {
            val c = cos(beat - lag)
            // The downstroke is quicker than the upstroke.
            val stroke = if (c > 0) c else c * 0.85f
            val flap = 0.5f + 0.72f * stroke // radians: wings from just below level to well up, seldom quite edge-on
            return flap * (1 - glide) + 0.12f * glide
        }
        val foreA = angle(0f); val hindA = angle(0.25f)
        val lift = -sin(beat) * 0.07f * s * (1 - glide)

        canvas.save()
        canvas.translate(x * w, y * h + lift)
        canvas.rotate(Math.toDegrees(atan2(vx, -vy).toDouble()).toFloat() * 0.75f + (if (vx >= 0) 22f else -22f) * 0.25f)
        bmpPaint.alpha = if (f.size < 0.8f) 190 else 255
        val sc = s / PX
        for (side in intArrayOf(1, -1)) {
            drawWing(canvas, k.hindBmp!!, hindBox, sc, side, hindA, k.shimmer)
            drawWing(canvas, k.foreBmp!!, foreBox, sc, side, foreA, k.shimmer)
        }
        bmpPaint.colorFilter = null
        m.reset(); m.setTranslate(bodyBox.left * PX, bodyBox.top * PX); m.postScale(sc, sc)
        canvas.drawBitmap(k.bodyBmp!!, m, bmpPaint)
        canvas.restore()
    }

    private fun drawWing(canvas: Canvas, bmp: Bitmap, box: RectF, sc: Float, side: Int, angle: Float, shimmer: Boolean) {
        val open = cos(angle).coerceIn(0.06f, 1f)
        val level = (open * 11).toInt().coerceIn(0, 11)
        bmpPaint.colorFilter = if (shimmer) {
            val flash = (exp(-((open - 0.55f) / 0.22f).let { it * it }) * 3.99f).toInt()
            flashes[level][flash]
        } else shades[level]
        m.reset()
        m.setTranslate(box.left * PX, box.top * PX)
        m.postScale(sc * side * open, sc)
        canvas.drawBitmap(bmp, m, bmpPaint)
    }

    /** Lets go of the painted wings (they are painted again when next needed). */
    fun clear() {
        kinds.forEach { k ->
            k.foreBmp?.recycle(); k.hindBmp?.recycle(); k.bodyBmp?.recycle()
            k.foreBmp = null; k.hindBmp = null; k.bodyBmp = null
        }
    }
}
