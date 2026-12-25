package com.trinineba.quotesonlock

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Lets a finger reach the picture behind the app. The app always comes first: a touch that a button, a card or a scroll
 * takes never reaches the picture. Of the rest, a scene that feels a finger (petting Evey) gets taps, a finger held still
 * and sideways strokes; an up or down stroke is a scroll, until the picture has the finger, and then the whole stroke is
 * the picture's. Holding a bare part of the picture calls [onClear] (the page steps aside, see [Backdrop.cleared]), and
 * while it is aside every touch is the picture's, until a tap that lands on nothing calls [onRestore].
 */
internal fun Modifier.touchPicture(theme: AppTheme, moving: Boolean, open: () -> Boolean = { Backdrop.showing }, onClear: (() -> Unit)? = null, onRestore: () -> Unit = {}): Modifier {
    // Evey by Haven's lake is only there to be touched while Haven's page is away; the scene knows
    val feels = moving && (SketchArt.touchable(theme) || theme == AppTheme.HAVEN)
    if (!feels && onClear == null) return this
    return pointerInput(theme, feels, onClear != null) {
        awaitEachGesture {
            // first in line while the page is aside, last in line otherwise
            val aside = onClear != null && Backdrop.cleared.value
            val pass = if (aside) PointerEventPass.Initial else PointerEventPass.Final
            val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
            if (aside) down.consume() else if (down.isConsumed || !open()) return@awaitEachGesture
            fun touch(x: Float, y: Float) = feels && SketchArt.touch(theme, x, y, size.width.toFloat(), size.height.toFloat())
            var on = false
            var held = 0
            var at = down.position
            var time = down.uptimeMillis
            try {
                while (true) {
                    // counted from the first touch: a resting finger still trembles, and each tremble is an event
                    val left = HOLD_MS * (held + 1) - (time - down.uptimeMillis)
                    val event = if (on || held == 2) awaitPointerEvent(pass) else if (left <= 0) null else withTimeoutOrNull(left) { awaitPointerEvent(pass) }
                    if (event == null) {
                        // resting: on her it is a hand; anywhere else, a little longer and the page steps aside
                        held++
                        time = down.uptimeMillis + HOLD_MS * held
                        if (held == 1) on = touch(at.x, at.y)
                        else if (!aside && onClear != null) { onClear(); held = 2 }
                        continue
                    }
                    val c = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!aside && c.isConsumed) break
                    at = c.position; time = c.uptimeMillis
                    val by = at - down.position
                    val still = by.getDistance() < viewConfiguration.touchSlop
                    if (aside) c.consume()
                    if (!c.pressed) {
                        if (!on && still && held < 2) { on = touch(at.x, at.y); if (!on && aside) onRestore() }
                        break
                    }
                    if (on) { touch(at.x, at.y); c.consume() }
                    else if (held == 2) c.consume()
                    else if (!still && (aside || abs(by.x) > abs(by.y))) { on = touch(at.x, at.y); if (on) c.consume() else if (!aside) break }
                    else if (!still) break
                }
            } finally {
                if (on) SketchArt.untouch(theme)
            }
        }
    }
}

/** A finger resting this long on her counts as a hand, without waiting for it to move; twice this long clears the page. */
private const val HOLD_MS = 240L
