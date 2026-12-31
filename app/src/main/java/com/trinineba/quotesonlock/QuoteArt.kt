package com.trinineba.quotesonlock

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.max

/** Drawing shared by the live wallpaper and the share-as-image picture. */
internal object QuoteArt {
    private class Block(val quote: StaticLayout, val author: StaticLayout?, val height: Float)

    /**
     * The quote on a card in the theme colour at [cardOpacity], centred at [position] (0–1 of the
     * height). [density] converts dp to pixels and [scale] converts sp to pixels. Long quotes shrink
     * until the block fits within about 70% of the height.
     */
    fun drawQuoteCard(
        canvas: Canvas,
        w: Int,
        h: Int,
        density: Float,
        scale: Float,
        theme: AppTheme,
        style: QuoteStyle,
        text: String,
        author: String?,
        cardOpacity: Float,
        position: Float,
        softness: Float = 0f,
        /** The text as shown, if not just [text] in quotation marks (a great idea brings its title and explanation). */
        body: String? = null,
        /** Told where the card went. */
        onCard: ((RectF) -> Unit)? = null,
    ): Float {
        val dark = !theme.isLight
        val textColor = style.color ?: theme.notificationText ?: Color.WHITE
        val authorColor = style.color ?: theme.notificationAuthor ?: Color.WHITE
        val typeface = QuoteTypefaces.of(style.font)
        val base = style.size.sizeSp + 4f
        // On a wide screen the card keeps a readable width instead of stretching edge to edge.
        val margin = if (w > h) max(w * 0.09f, (w - 560f * density) / 2f) else w * 0.09f
        // A soft edge fades over this distance; the text is padded further in so it sits on solid colour.
        val feather = softness.coerceIn(0f, 1f) * 36f * density
        val pad = 18f * density + feather * 0.55f
        val textWidth = (w - 2 * margin - 2 * pad).toInt().coerceAtLeast(1)
        val gap = 10f * density

        fun build(fit: Float): Block {
            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = base * fit * scale
                this.typeface = typeface
                if (dark) setShadowLayer(6f * density / 2, 0f, 1.5f * density, 0xE6000000.toInt())
            }
            val authorPaint = TextPaint(quotePaint).apply {
                color = authorColor
                textSize = quotePaint.textSize * 0.82f
            }
            val q = layout(body ?: inCurly(text), quotePaint, textWidth)
            val a = author?.let { layout("— $it", authorPaint, textWidth) }
            return Block(q, a, q.height + (a?.let { it.height + gap } ?: 0f))
        }

        var fit = when {
            (body ?: text).length > 450 -> 0.7f
            (body ?: text).length > 300 -> 0.8f
            (body ?: text).length > 180 -> 0.9f
            else -> 1f
        }
        var block = build(fit)
        while (block.height + 2 * pad > h * 0.7f && fit > 0.45f) {
            fit *= 0.92f
            block = build(fit)
        }

        val centerY = h * position.coerceIn(0.2f, 0.85f)
        val top = (centerY - block.height / 2f).coerceIn(h * 0.15f, max(h * 0.15f, h - block.height - 2 * pad - h * 0.05f))
        val card = RectF(margin, top - pad, w - margin, top + block.height + pad)
        onCard?.invoke(card)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val cardBase = theme.cardColor ?: 0xFF000000.toInt()
            color = ((cardOpacity * 255).toInt().coerceIn(0, 255) shl 24) or (cardBase and 0x00FFFFFF)
        }
        val radius = 18f * density
        if (feather < 1f) {
            canvas.drawRoundRect(card, radius, radius, cardPaint)
        } else {
            drawSoftCard(canvas, card, radius, feather, theme.cardColor ?: 0xFF000000.toInt(), cardOpacity)
        }

        canvas.save()
        canvas.translate(margin + pad, top)
        block.quote.draw(canvas)
        block.author?.let {
            canvas.translate(0f, block.quote.height + gap)
            it.draw(canvas)
        }
        canvas.restore()
        return card.top
    }

    /**
     * A card whose edge fades out: nested rounded rectangles, the outermost [feather] beyond [card]
     * and the innermost [feather] inside it, each drawn so the layers add up to a smooth ramp from
     * transparent to [opacity]. Plain alpha layering, so it works on any canvas.
     */
    private fun drawSoftCard(canvas: Canvas, card: RectF, radius: Float, feather: Float, color: Int, opacity: Float) {
        val layers = 20
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF()
        var covered = 0f
        for (i in 0 until layers) {
            val x = (i + 1f) / layers
            val target = opacity.coerceIn(0f, 1f) * (x * x * (3f - 2f * x))
            val a = if (covered >= 1f) 0f else (1f - (1f - target) / (1f - covered)).coerceIn(0f, 1f)
            covered = target
            if (a <= 0f) continue
            val inset = -feather + 2f * feather * i / (layers - 1)
            rect.set(card.left + inset, card.top + inset, card.right - inset, card.bottom - inset)
            val r = (radius - inset).coerceAtLeast(2f)
            paint.color = ((a * 255).toInt().coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
            canvas.drawRoundRect(rect, r, r, paint)
        }
    }

    private fun layout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.15f)
            .build()
}
