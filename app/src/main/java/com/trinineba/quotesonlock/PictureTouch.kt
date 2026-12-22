package com.trinineba.quotesonlock

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Lets a finger reach the picture behind the app, for a scene that feels one (petting Evey). The app always comes first:
 * a touch that a button, a card or a scroll takes never reaches the picture. A tap, a finger held still, or a sideways
 * stroke does; an up or down stroke is a scroll, until the picture has the finger, and then the whole stroke is the picture's.
 */
internal fun Modifier.touchPicture(theme: AppTheme, moving: Boolean): Modifier =
    if (!moving || !SketchArt.touchable(theme)) this else pointerInput(theme) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            if (down.isConsumed || Backdrop.recede.value) return@awaitEachGesture
            fun touch(x: Float, y: Float) = SketchArt.touch(theme, x, y, size.width.toFloat(), size.height.toFloat())
            var on = false
            try {
                var at = down.position
                while (true) {
                    val event = if (on) awaitPointerEvent(PointerEventPass.Final) else withTimeoutOrNull(HOLD_MS) { awaitPointerEvent(PointerEventPass.Final) }
                    if (event == null) { on = touch(at.x, at.y); if (!on) break else continue }
                    val c = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (c.isConsumed) break
                    at = c.position
                    val by = at - down.position
                    if (!c.pressed) { if (!on && by.getDistance() < viewConfiguration.touchSlop) on = touch(at.x, at.y); break }
                    if (on) { touch(at.x, at.y); c.consume() }
                    else if (abs(by.x) > viewConfiguration.touchSlop && abs(by.x) > abs(by.y)) { on = touch(at.x, at.y); if (on) c.consume() else break }
                }
            } finally {
                if (on) SketchArt.untouch(theme)
            }
        }
    }

/** A finger resting this long on her counts as a hand, without waiting for it to move. */
private const val HOLD_MS = 220L
