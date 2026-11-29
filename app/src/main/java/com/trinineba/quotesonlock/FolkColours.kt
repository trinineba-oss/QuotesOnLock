package com.trinineba.quotesonlock

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Folklore in its own colours: while a folktale is on Today, the picture behind it and the card take on the colours
 * of the country it comes from, laid out the way that country's flag arranges them but softened like painted silk,
 * so the tale stays the focus. The chosen wallpaper comes back with the next quote. Tales of no single country
 * (sailors' legends, medieval Europe) keep the wallpaper; regions without one flag get a regional palette.
 */
enum class FolkLayout { STRIPES_H, STRIPES_V, DIAGONAL_BAND, SALTIRE, SUN, NORDIC, CROSS, ARROW, CRESCENT, GLOW }

class FolkPalette(
    val name: String,
    val layout: FolkLayout,
    /** The colours in the order the layout uses them (see [drawFolk]). */
    val colours: List<Color>,
    /** The card's accent: the byline, labels and buttons. */
    val accent: Color,
    /** The card's own colour, a deep shade of the palette. */
    val card: Color,
    /** "In the colours of …" ("of the Caribbean" for a region). */
    val chip: String = "In the colours of $name",
)

object Folk {
    /** The palette for the folktale on Today now, or null to show the wallpaper. */
    val shown = mutableStateOf<FolkPalette?>(null)

    private fun c(hex: Long) = Color(hex)

    private val tt = FolkPalette("Trinidad and Tobago", FolkLayout.DIAGONAL_BAND, listOf(c(0xFFCE1126), c(0xFFF4F1EA), c(0xFF111111)), c(0xFFFF8A80), c(0xFF1C0C0E))
    private val jamaica = FolkPalette("Jamaica", FolkLayout.SALTIRE, listOf(c(0xFF009B3A), c(0xFF111111), c(0xFFFED100)), c(0xFFF7D35B), c(0xFF0B140E))
    private val guyana = FolkPalette("Guyana", FolkLayout.ARROW, listOf(c(0xFF009E49), c(0xFFFCD116), c(0xFFCE1126), c(0xFFF4F1EA), c(0xFF111111)), c(0xFFFCD116), c(0xFF0A1510))
    private val caribbean = FolkPalette("the Caribbean", FolkLayout.STRIPES_H, listOf(c(0xFF0E7C8A), c(0xFF1BA6B2), c(0xFF7FD3CF), c(0xFFF2D39B)), c(0xFF8FE3DD), c(0xFF0A1A1E))
    private val japan = FolkPalette("Japan", FolkLayout.SUN, listOf(c(0xFFEFE9E1), c(0xFFBC002D)), c(0xFFFF7A8A), c(0xFF1E1416))
    private val china = FolkPalette("China", FolkLayout.GLOW, listOf(c(0xFFDE2910), c(0xFFFFDE00)), c(0xFFFFD54F), c(0xFF1E0A08))
    private val india = FolkPalette("India", FolkLayout.STRIPES_H, listOf(c(0xFFFF9933), c(0xFFF4F1EA), c(0xFF138808)), c(0xFFFFB866), c(0xFF161208))
    private val russia = FolkPalette("Russia", FolkLayout.STRIPES_H, listOf(c(0xFFF4F1EA), c(0xFF0039A6), c(0xFFD52B1E)), c(0xFF8FB0F0), c(0xFF0C1020))
    private val norway = FolkPalette("Norway", FolkLayout.NORDIC, listOf(c(0xFFBA0C2F), c(0xFFF4F1EA), c(0xFF00205B)), c(0xFFFF8A9A), c(0xFF180A10))
    private val denmark = FolkPalette("Denmark", FolkLayout.NORDIC, listOf(c(0xFFC60C30), c(0xFFF4F1EA)), c(0xFFFF8A9A), c(0xFF1A0A0E))
    private val germany = FolkPalette("Germany", FolkLayout.STRIPES_H, listOf(c(0xFF111111), c(0xFFDD0000), c(0xFFFFCE00)), c(0xFFFFCE00), c(0xFF140E06))
    private val england = FolkPalette("England", FolkLayout.CROSS, listOf(c(0xFFF4F1EA), c(0xFFCE1124)), c(0xFFFF8A8A), c(0xFF1C1416))
    private val scotland = FolkPalette("Scotland", FolkLayout.SALTIRE, listOf(c(0xFF0065BD), c(0xFF0065BD), c(0xFFF4F1EA)), c(0xFF8EC5FF), c(0xFF081424))
    private val france = FolkPalette("France", FolkLayout.STRIPES_V, listOf(c(0xFF002395), c(0xFFF4F1EA), c(0xFFED2939)), c(0xFF9BB0FF), c(0xFF0C1022))
    private val switzerland = FolkPalette("Switzerland", FolkLayout.CROSS, listOf(c(0xFFDA291C), c(0xFFF4F1EA)), c(0xFFFF9A8A), c(0xFF1E0A08))
    private val turkey = FolkPalette("Turkey", FolkLayout.CRESCENT, listOf(c(0xFFE30A17), c(0xFFF4F1EA)), c(0xFFFF8A8A), c(0xFF1E0808))
    private val puertoRico = FolkPalette("Puerto Rico", FolkLayout.ARROW, listOf(c(0xFFED0000), c(0xFF0050F0), c(0xFF0050F0), c(0xFFF4F1EA), c(0xFFF4F1EA)), c(0xFF9AB8FF), c(0xFF0C1022))
    private val ghana = FolkPalette("Ghana", FolkLayout.STRIPES_H, listOf(c(0xFFCE1126), c(0xFFFCD116), c(0xFF006B3F)), c(0xFFFCD116), c(0xFF141008))
    private val greece = FolkPalette("Greece", FolkLayout.STRIPES_H, listOf(c(0xFF0D5EAF), c(0xFFF4F1EA), c(0xFF0D5EAF), c(0xFFF4F1EA), c(0xFF0D5EAF)), c(0xFF8EC5FF), c(0xFF081424))
    private val arabia = FolkPalette("the Arabian Nights", FolkLayout.GLOW, listOf(c(0xFF1E2F6B), c(0xFFE8B64C)), c(0xFFE8C46C), c(0xFF0C1022), chip = "In the colours of the Arabian Nights")

    /** The palette for [quote], if it is a folktale from a country (or region) the app knows. */
    fun paletteFor(quote: Quote?): FolkPalette? {
        if (quote == null || quote.category?.group != QuoteGroup.FOLKLORE) return null
        val by = (quote.author ?: "").lowercase()
        return when {
            "trinidad" in by || "tobago" in by -> tt
            "jamaica" in by -> jamaica
            "guyan" in by -> guyana
            "puerto ric" in by -> puertoRico
            "caribbean" in by -> caribbean
            "japan" in by -> japan
            "chinese" in by -> china
            "panchatantra" in by || "jataka" in by || "indian" in by -> india
            "russian" in by -> russia
            "norweg" in by -> norway
            "andersen" in by -> denmark
            // "Charles Perrault and the Brothers Grimm": the first teller named, Perrault, leads
            "perrault" in by || "beaumont" in by || "french" in by -> france
            "grimm" in by || "german" in by -> germany
            "scottish" in by -> scotland
            "english" in by || "southey" in by -> england
            "swiss" in by -> switzerland
            "nasreddin" in by || "turkish" in by -> turkey
            "west african" in by -> ghana
            "aesop" in by -> greece
            "thousand and one nights" in by -> arabia
            else -> null
        }
    }
}

/**
 * The palette as a backdrop: the flag's arrangement, softened (blurred where the phone can), with a slow sheen like
 * silk and a shade at the top and bottom so the header and the card read easily.
 */
@Composable
fun FolkBackdrop(p: FolkPalette, animate: Boolean) {
    val sheen by if (animate) rememberInfiniteTransition(label = "silk").animateFloat(
        0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "sheen",
    ) else androidx.compose.runtime.remember { mutableStateOf(0.4f) }
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    renderEffect = android.graphics.RenderEffect.createBlurEffect(28f, 28f, android.graphics.Shader.TileMode.CLAMP).asComposeRenderEffect()
                }
            },
        ) { drawFolk(p) }
        Canvas(Modifier.fillMaxSize()) {
            // silk: a broad, faint band of light drifting slowly across
            val x = size.width * (-0.4f + 1.8f * sheen)
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                    start = Offset(x - size.width * 0.5f, 0f), end = Offset(x + size.width * 0.5f, size.height),
                ),
            )
            // the shade that keeps text readable
            // a pale field (Japan's white) needs a deeper shade under the light header
            val top = if (p.colours[0].luminance() > 0.6f) 0.6f else 0.42f
            drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = top), 0.25f to Color.Black.copy(alpha = 0.12f), 0.55f to Color.Black.copy(alpha = 0.18f), 1f to Color.Black.copy(alpha = 0.62f)))
        }
    }
}

/** Draws the palette's arrangement over the whole of this canvas (also used for the small chip on the card). */
internal fun DrawScope.drawFolk(p: FolkPalette) {
    val w = size.width
    val h = size.height
    val k = p.colours
    when (p.layout) {
        FolkLayout.STRIPES_H -> {
            val band = h / k.size
            k.forEachIndexed { i, col -> drawRect(col, Offset(0f, i * band), androidx.compose.ui.geometry.Size(w, band + 1f)) }
        }
        FolkLayout.STRIPES_V -> {
            val band = w / k.size
            k.forEachIndexed { i, col -> drawRect(col, Offset(i * band, 0f), androidx.compose.ui.geometry.Size(band + 1f, h)) }
        }
        FolkLayout.DIAGONAL_BAND -> {
            // red field; a black band edged in white from the top left to the bottom right
            drawRect(k[0])
            val d = w * 0.26f
            fun band(width: Float, col: Color) = drawLine(col, Offset(-w * 0.2f, -h * 0.05f), Offset(w * 1.2f, h * 1.05f), strokeWidth = width)
            band(d * 1.5f, k[1])
            band(d, k[2])
        }
        FolkLayout.SALTIRE -> {
            // Jamaica: top and bottom in one colour, the sides in another, a diagonal cross over them
            val path = Path()
            drawRect(k[1])
            path.moveTo(0f, 0f); path.lineTo(w, 0f); path.lineTo(w / 2, h / 2); path.close()
            path.moveTo(0f, h); path.lineTo(w, h); path.lineTo(w / 2, h / 2); path.close()
            drawPath(path, k[0])
            val sw = w * 0.16f
            drawLine(k[2], Offset(0f, 0f), Offset(w, h), strokeWidth = sw)
            drawLine(k[2], Offset(w, 0f), Offset(0f, h), strokeWidth = sw)
        }
        FolkLayout.SUN -> {
            drawRect(k[0])
            // high, between the header and the card, so it shows on Today
            drawCircle(k[1], radius = minOf(w * 0.3f, h * 0.14f), center = Offset(w / 2, h * 0.19f))
        }
        FolkLayout.GLOW -> {
            drawRect(k[0])
            drawCircle(Brush.radialGradient(listOf(k[1].copy(alpha = 0.85f), k[1].copy(alpha = 0f)), center = Offset(w * 0.25f, h * 0.2f), radius = w * 0.45f), radius = w * 0.45f, center = Offset(w * 0.25f, h * 0.2f))
        }
        FolkLayout.NORDIC -> {
            drawRect(k[0])
            val cx = w * 0.36f
            val cy = h * 0.5f
            if (k.size >= 3) {
                drawRect(k[1], Offset(cx - w * 0.12f, 0f), androidx.compose.ui.geometry.Size(w * 0.24f, h))
                drawRect(k[1], Offset(0f, cy - w * 0.12f), androidx.compose.ui.geometry.Size(w, w * 0.24f))
                drawRect(k[2], Offset(cx - w * 0.06f, 0f), androidx.compose.ui.geometry.Size(w * 0.12f, h))
                drawRect(k[2], Offset(0f, cy - w * 0.06f), androidx.compose.ui.geometry.Size(w, w * 0.12f))
            } else {
                drawRect(k[1], Offset(cx - w * 0.08f, 0f), androidx.compose.ui.geometry.Size(w * 0.16f, h))
                drawRect(k[1], Offset(0f, cy - w * 0.08f), androidx.compose.ui.geometry.Size(w, w * 0.16f))
            }
        }
        FolkLayout.CROSS -> {
            drawRect(k[0])
            if (p.name == "Switzerland") {
                // a short, square cross in the middle
                val arm = w * 0.2f
                val t2 = w * 0.13f
                drawRect(k[1], Offset(w / 2 - t2 / 2, h * 0.5f - arm - t2 / 2), androidx.compose.ui.geometry.Size(t2, arm * 2 + t2))
                drawRect(k[1], Offset(w / 2 - arm - t2 / 2, h * 0.5f - t2 / 2), androidx.compose.ui.geometry.Size(arm * 2 + t2, t2))
                return
            }
            val t = w * 0.18f
            drawRect(k[1], Offset(w / 2 - t / 2, 0f), androidx.compose.ui.geometry.Size(t, h))
            drawRect(k[1], Offset(0f, h * 0.5f - t / 2), androidx.compose.ui.geometry.Size(w, t))
        }
        FolkLayout.ARROW -> {
            // Guyana: a field with an arrowhead from the hoist; Puerto Rico: stripes with a triangle at the hoist
            if (p.name == "Puerto Rico") {
                val band = h / 5
                for (i in 0 until 5) drawRect(if (i % 2 == 0) k[0] else k[3], Offset(0f, i * band), androidx.compose.ui.geometry.Size(w, band + 1f))
                val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.75f, h / 2); lineTo(0f, h); close() }
                drawPath(tri, k[1])
                drawCircle(k[4], radius = w * 0.06f, center = Offset(w * 0.22f, h / 2))
            } else {
                drawRect(k[0])
                val outer = Path().apply { moveTo(0f, 0f); lineTo(w, h / 2); lineTo(0f, h); close() }
                drawPath(outer, k[3])
                val gold = Path().apply { moveTo(0f, h * 0.03f); lineTo(w * 0.94f, h / 2); lineTo(0f, h * 0.97f); close() }
                drawPath(gold, k[1])
                val black = Path().apply { moveTo(0f, 0f); lineTo(w * 0.5f, h / 2); lineTo(0f, h); close() }
                drawPath(black, k[4])
                val red = Path().apply { moveTo(0f, h * 0.04f); lineTo(w * 0.45f, h / 2); lineTo(0f, h * 0.96f); close() }
                drawPath(red, k[2])
            }
        }
        FolkLayout.CRESCENT -> {
            drawRect(k[0])
            val c = Offset(w * 0.42f, h * 0.45f)
            drawCircle(k[1], radius = w * 0.28f, center = c)
            drawCircle(k[0], radius = w * 0.23f, center = c + Offset(w * 0.07f, 0f))
            drawCircle(k[1], radius = w * 0.05f, center = c + Offset(w * 0.26f, 0f))
        }
    }
    // a little shading across, so the colours read as cloth rather than flat paint
    drawRect(Brush.linearGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent, Color.Black.copy(alpha = 0.22f)), start = Offset(0f, 0f), end = Offset(w, h)))
}

/** The little chip on the card: a tiny swatch of the arrangement and "In the colours of …". */
@Composable
fun FolkChip(p: FolkPalette) {
    androidx.compose.foundation.layout.Row(
        Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.25f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(18.dp, 12.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp))) { drawFolk(p) }
        androidx.compose.material3.Text(
            p.chip,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            color = Color(0xFFE6E2DC),
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}
