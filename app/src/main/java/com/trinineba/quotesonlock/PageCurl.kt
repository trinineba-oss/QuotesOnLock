package com.trinineba.quotesonlock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The quote card turns like a book page: the old quote peels away from the bottom corner, showing the back of the
 * paper, and the next quote is underneath. The card is drawn into a layer every frame; when a turn starts that layer
 * stops being refreshed, so it still holds the old quote while the new one is drawn below it.
 */
@Stable
class PageCurlState internal constructor(internal val layer: GraphicsLayer) {
    internal val progress = Animatable(1f)
    /** True from the moment a turn is asked for until it ends; the snapshot is frozen while it is set. */
    internal var turning by mutableStateOf(false)
    internal var forward = true

    /** Freezes the old card, runs [change] (which shows the next quote), then peels the old page away. */
    suspend fun turn(forward: Boolean = true, change: () -> Unit) {
        // A tap while a page is still turning just moves on; the turn already under way finishes as it is.
        if (turning) { change(); return }
        this.forward = forward
        turning = true
        progress.snapTo(0f)
        change()
        try {
            progress.animateTo(1f, tween(640, easing = FastOutSlowInEasing))
        } finally {
            turning = false
        }
    }
}

@Composable
fun rememberPageCurl(): PageCurlState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { PageCurlState(layer) }
}

/** Where the fold is: 2 when the page is flat, 0 when it has gone. Eased a little past 0 so the corner clears. */
internal fun foldLine(progress: Float): Float = 2f - 2.15f * progress

/**
 * The part of the old page still lying flat, and the folded-over back of it, both in 0..1 card units for a page
 * peeling from the bottom-right corner. The fold line is x + y = [l]; the flap is the peeled part reflected over it.
 */
internal fun curlPolygons(l: Float): Pair<List<Offset>, List<Offset>> =
    if (l > 1f) {
        listOf(Offset(0f, 0f), Offset(1f, 0f), Offset(1f, l - 1f), Offset(l - 1f, 1f), Offset(0f, 1f)) to
            listOf(Offset(1f, l - 1f), Offset(l - 1f, l - 1f), Offset(l - 1f, 1f))
    } else {
        listOf(Offset(0f, 0f), Offset(l, 0f), Offset(0f, l)) to
            listOf(Offset(l, 0f), Offset(l, l - 1f), Offset(l - 1f, l - 1f), Offset(l - 1f, l), Offset(0f, l))
    }

private fun path(points: List<Offset>, size: Size, mirror: Boolean) = Path().apply {
    points.forEachIndexed { i, p ->
        val x = (if (mirror) 1f - p.x else p.x) * size.width
        val y = p.y * size.height
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Draws the card with the page turn of [state]. [corner] is the card's corner radius, [paper] the colour of the page's back. */
fun Modifier.pageCurl(state: PageCurlState, corner: Dp = 22.dp, paper: Color = Color(0xFF3B4170)): Modifier = drawWithContent {
    val p = state.progress.value
    if (!state.turning) {
        // Keep a fresh copy of the card, ready for the next turn.
        state.layer.record { this@drawWithContent.drawContent() }
        drawLayer(state.layer)
        return@drawWithContent
    }
    val l = foldLine(p)
    if (l <= 0f) { drawContent(); return@drawWithContent }
    val mirror = !state.forward
    val (flat, flap) = curlPolygons(l)
    val flatPath = path(flat, size, mirror)
    val flapPath = path(flap, size, mirror)
    val r = corner.toPx()
    val card = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r))) }
    // The new quote, wherever the old page no longer covers it.
    clipPath(flatPath, ClipOp.Difference) { this@drawWithContent.drawContent() }
    // The old page, where it still lies flat.
    clipPath(flatPath) { drawLayer(state.layer) }
    // The back of the peeled page, with a soft shadow under it and a sheen along the fold.
    clipPath(card) {
        translate(-6f * (if (mirror) -1f else 1f), -5f) { drawPath(flapPath, Color.Black.copy(alpha = 0.28f * (1f - p * 0.6f))) }
        // Light catches the page along the fold and fades towards the peeled corner.
        val fold = Offset((if (mirror) 1f - l / 2f else l / 2f) * size.width, (l / 2f) * size.height)
        val tip = Offset((if (mirror) 1f - (l - 1f) else l - 1f) * size.width, (l - 1f) * size.height)
        val sheen = Color(
            red = (paper.red + 0.16f).coerceAtMost(1f),
            green = (paper.green + 0.16f).coerceAtMost(1f),
            blue = (paper.blue + 0.18f).coerceAtMost(1f),
        )
        drawPath(
            flapPath,
            Brush.linearGradient(0f to sheen.copy(alpha = 0.97f), 1f to paper.copy(alpha = 0.97f), start = fold, end = tip),
        )
    }
}
