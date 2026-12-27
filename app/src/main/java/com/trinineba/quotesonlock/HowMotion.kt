package com.trinineba.quotesonlock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Hand-drawn motion pictures for How things work: ink lines that draw themselves in and then loop, showing the
 * thing working, with the diagram's steps read out underneath in time. Drawn in code on a [HowMotion.W] x [HowMotion.H]
 * canvas in the theme's colours, so they cost a few kilobytes each. The lines "boil" (are redrawn with a fresh
 * wobble eight times a second), like pencil drawings filmed frame by frame; only the part doing the work turns
 * the accent colour. With animations turned off in the phone's settings, the still diagram is shown instead.
 */
object HowMotion {
    const val W = 332f
    const val H = 250f

    /** The drawing for each thing, by idea title. A scene returns the step it is showing (-1 while it draws in). */
    fun of(ref: String): HowScene? = HowScenes.all[ref]

    val HandFont = FontFamily(Font(R.font.hand, FontWeight.Medium))
}

class HowScene(val draw: HandPen.(t: Float) -> Int)

/** The pen: wobbly strokes, labels in a hand, arrows and hatching, all in canvas units. */
class HandPen internal constructor(
    private val ds: DrawScope,
    private val tm: TextMeasurer,
    val ink: Color,
    val acc: Color,
    val mut: Color,
    private val s: Float,
    private val boil: Int,
    /** False leaves the handwriting out, for small pictures where it couldn't be read. */
    private val words: Boolean = true,
) {
    var seed = 0
    /** Light itself: cream at night, and a deep gold on pale pages, where cream couldn't be seen. */
    val bright = if (ink.luminance() > 0.5f) Color(0xFFFFF6DD) else Color(0xFFD9A036)

    private fun hash(n: Double): Double { val v = sin(n * 127.1 + 311.7) * 43758.5453; return v - floor(v) }
    private fun jit(x: Float, y: Float, k: Int, amp: Float): Offset {
        val b = seed * 31.0 + boil * 977.0 + k * 13.7
        return Offset(
            ((x + (hash(b + x * .37 + y * .11) - .5) * amp) * s).toFloat(),
            ((y + (hash(b + 7.3 + x * .19 + y * .53) - .5) * amp) * s).toFloat(),
        )
    }

    /** A wobbly stroke through [pts], drawn up to [frac] of its length. */
    fun line(
        pts: List<Offset>, col: Color = ink, w: Float = 2f, amp: Float = 1.6f, frac: Float = 1f,
        alpha: Float = 1f, single: Boolean = false, k: Int = 0,
    ) {
        if (frac <= 0f || pts.size < 2 || alpha <= 0.003f) return
        val segs = FloatArray(pts.size - 1) { hypot(pts[it + 1].x - pts[it].x, pts[it + 1].y - pts[it].y) }
        val total = segs.sum()
        if (total <= 0f) return
        val want = total * frac.coerceAtMost(1f)
        val n = max(2, ceil(want / 6f).toInt())
        val out = ArrayList<Offset>(n + 1)
        for (j in 0..n) {
            var dist = min(want, j * 6f)
            var i = 0
            while (i < segs.size - 1 && dist > segs[i]) { dist -= segs[i]; i++ }
            val f = if (segs[i] > 0f) min(1f, dist / segs[i]) else 0f
            out.add(Offset(pts[i].x + (pts[i + 1].x - pts[i].x) * f, pts[i].y + (pts[i + 1].y - pts[i].y) * f))
        }
        for (pass in 0 until if (single) 1 else 2) {
            val path = Path()
            out.forEachIndexed { idx, p ->
                val q = jit(p.x, p.y, idx + pass * 50 + k, amp * if (pass == 1) 1.6f else 1f)
                if (idx == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y)
            }
            ds.drawPath(
                path, col, alpha = (alpha * if (pass == 1) 0.45f else 1f).coerceIn(0f, 1f),
                style = Stroke(width = (if (pass == 1) w * 0.6f else w) * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }

    fun line(vararg xy: Float, col: Color = ink, w: Float = 2f, amp: Float = 1.6f, frac: Float = 1f, alpha: Float = 1f, single: Boolean = false, k: Int = 0) =
        line(pts(*xy), col, w, amp, frac, alpha, single, k)

    fun arc(cx: Float, cy: Float, r: Float, a0: Float = 0f, a1: Float = (2 * PI).toFloat(), n: Int = 28): List<Offset> =
        List(n + 1) { val a = a0 + (a1 - a0) * it / n; Offset(cx + cos(a) * r, cy + sin(a) * r) }

    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, a0: Float = 0f, a1: Float = (2 * PI).toFloat(), n: Int = 28): List<Offset> =
        List(n + 1) { val a = a0 + (a1 - a0) * it / n; Offset(cx + cos(a) * rx, cy + sin(a) * ry) }

    fun rect(x: Float, y: Float, w: Float, h: Float) = listOf(Offset(x, y), Offset(x + w, y), Offset(x + w, y + h), Offset(x, y + h), Offset(x, y + 0.5f))

    fun pts(vararg xy: Float): List<Offset> = List(xy.size / 2) { Offset(xy[it * 2], xy[it * 2 + 1]) }

    /** A filled soft spot, for glows, lamps and moving particles. */
    fun dot(x: Float, y: Float, r: Float, col: Color = acc, alpha: Float = 1f) {
        if (alpha <= 0.003f) return
        ds.drawCircle(col, r * s, Offset(x * s, y * s), alpha = alpha.coerceIn(0f, 1f))
    }

    /** A small ring or oval, for things too little for the wobbly pen: chain links, a round mouth. */
    fun ring(x: Float, y: Float, rx: Float, ry: Float = rx, col: Color = ink, w: Float = 1.4f, alpha: Float = 1f) {
        if (alpha <= 0.003f) return
        ds.drawOval(col, Offset((x - rx) * s, (y - ry) * s), Size(rx * 2 * s, ry * 2 * s), alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = w * s))
    }

    /** A flat filled shape through [pts] (no wobble), for lit sides and water. */
    fun fill(pts: List<Offset>, col: Color = acc, alpha: Float = 1f) {
        if (alpha <= 0.003f || pts.size < 3) return
        val path = Path()
        pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x * s, p.y * s) else path.lineTo(p.x * s, p.y * s) }
        path.close()
        ds.drawPath(path, col, alpha = alpha.coerceIn(0f, 1f))
    }

    fun wash(col: Color, alpha: Float) {
        if (alpha > 0.003f) ds.drawRect(col, alpha = alpha.coerceIn(0f, 1f))
    }

    /** Handwriting at ([x], [y]) on its baseline; [align] -1 left, 0 centre, 1 right. */
    fun label(txt: String, x: Float, y: Float, col: Color = ink, size: Float = 19f, alpha: Float = 1f, align: Int = -1, rot: Float = 0f) {
        if (alpha <= 0.003f || !words) return
        val style = TextStyle(fontFamily = HowMotion.HandFont, fontWeight = FontWeight.Medium, fontSize = with(ds) { (size * s).toSp() }, color = col)
        val m = tm.measure(txt, style)
        val w = m.size.width.toFloat()
        val base = m.firstBaseline
        val ox = when (align) { 0 -> -w / 2f; 1 -> -w; else -> 0f }
        val wob = ((boil % 3) - 1) * 0.35f
        ds.rotate(rot + wob, Offset(x * s, y * s)) {
            drawText(m, topLeft = Offset(x * s + ox, y * s - base), alpha = alpha.coerceIn(0f, 1f))
        }
    }

    fun arrow(x1: Float, y1: Float, x2: Float, y2: Float, col: Color = ink, alpha: Float = 1f, w: Float = 1.4f) {
        line(pts(x1, y1, x2, y2), col, w = w, amp = 1f, alpha = alpha)
        val a = atan2(y2 - y1, x2 - x1)
        val l = 7f
        line(pts(x2 - cos(a - .5f) * l, y2 - sin(a - .5f) * l, x2, y2, x2 - cos(a + .5f) * l, y2 - sin(a + .5f) * l), col, w = w, amp = .6f, alpha = alpha, single = true)
    }

    /** Diagonal shading inside a box. */
    fun hatch(x: Float, y: Float, w: Float, h: Float, gap: Float = 7f, col: Color = mut, alpha: Float = .7f, frac: Float = 1f) {
        var i = -h
        var k = 0
        while (i < w) {
            val a = Offset(max(x, x + i), y + max(0f, -i))
            val b = Offset(min(x + w, x + i + h), y + min(h, w - i))
            line(listOf(a, b), col, w = 1f, amp = 1f, single = true, alpha = alpha, frac = frac, k = k++)
            i += gap
        }
    }

    /** A point [f] (0–1) of the way along [pts]. */
    fun along(pts: List<Offset>, f: Float): Offset {
        val segs = FloatArray(pts.size - 1) { hypot(pts[it + 1].x - pts[it].x, pts[it + 1].y - pts[it].y) }
        var dist = segs.sum() * f.coerceIn(0f, 1f)
        var i = 0
        while (i < segs.size - 1 && dist > segs[i]) { dist -= segs[i]; i++ }
        val t = if (segs[i] > 0f) dist / segs[i] else 0f
        return Offset(pts[i].x + (pts[i + 1].x - pts[i].x) * t, pts[i].y + (pts[i + 1].y - pts[i].y) * t)
    }
}

internal fun ez(t: Float): Float = if (t <= 0f) 0f else if (t >= 1f) 1f else t * t * (3f - 2f * t)

/** 0 before [a], 1 after [b], easing between. */
internal fun seg(t: Float, a: Float, b: Float): Float = ez((t - a) / (b - a))


/**
 * The moving picture for [ref] with its steps underneath. Tap to pause and again to carry on. [at] fixes the time
 * (for pictures of it in tests).
 */
@Composable
fun HowMotionView(ref: String, scene: HowScene, steps: List<String>, caption: String = "", at: Float? = null) {
    var t by remember(ref) { mutableFloatStateOf(at ?: 0f) }
    var paused by remember(ref) { mutableStateOf(false) }
    var step by remember(ref) { mutableIntStateOf(-1) }
    if (at == null) LaunchedEffect(ref, paused) {
        if (paused) return@LaunchedEffect
        var last = -1L
        while (true) {
            withFrameNanos { now ->
                if (last >= 0) t += ((now - last) / 1e9f).coerceAtMost(0.1f)
                last = now
            }
        }
    }
    val measurer = rememberTextMeasurer()
    val cs = MaterialTheme.colorScheme
    val ink = cs.onSurface
    val acc = cs.primary
    val mut = cs.onSurfaceVariant
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Canvas(
                Modifier.fillMaxWidth().aspectRatio(HowMotion.W / HowMotion.H).clipToBounds()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = if (paused) "Play" else "Pause") { paused = !paused }
                    .semantics { contentDescription = if (ref in HowScenes.tales) "A moving drawing of the story" else "A moving drawing of how it works" },
            ) {
                val pen = HandPen(this, measurer, ink, acc, mut, size.width / HowMotion.W, floor(t * 8f).toInt())
                val st = scene.draw(pen, t)
                if (st != step) step = st
            }
            val shown = if (steps.isEmpty()) -1 else step.coerceAtMost(steps.size - 1)
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).heightIn(min = 44.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (steps.isNotEmpty() || step < 0) Box(
                    Modifier.padding(top = 1.dp).size(22.dp).clip(CircleShape).border(1.5.dp, acc, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text(if (shown < 0) "·" else "${shown + 1}", color = acc, fontSize = 12.sp) }
                Text(
                    when {
                        paused -> "Paused · tap the drawing to carry on"
                        shown >= 0 -> steps[shown]
                        steps.isEmpty() && caption.isNotBlank() && step >= 0 -> caption
                        ref in HowScenes.tales -> "Watch the story"
                        else -> "Watch how it works"
                    },
                    style = MaterialTheme.typography.bodyMedium, color = ink,
                )
            }
            if (steps.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.Center) {
                steps.indices.forEach { i ->
                    Box(Modifier.padding(horizontal = 3.dp).size(6.dp).clip(CircleShape).background(if (i == shown) acc else ink.copy(alpha = 0.16f)))
                }
            }
        }
    }
}
