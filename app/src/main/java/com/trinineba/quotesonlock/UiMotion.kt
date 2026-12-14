package com.trinineba.quotesonlock

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * How the interface moves. One curve and two durations, so every screen feels like the same app:
 * [QUICK] answers a tap, [ENTER] is for something arriving or leaving. When the phone's animations are
 * turned off, everything snaps instead. The painted wallpapers have their own rules (see [Motion]).
 * The full rules, and how haptics will pair with them, are in docs/motion.md.
 */
object Moves {
    /** Ease out: starts at speed and settles, so a change answers at once and lands softly. */
    val ease: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val QUICK = 150
    const val ENTER = 300

    /** True while the phone's "Remove animations" setting is on. */
    val still = mutableStateOf(false)

    fun <T> quick(): FiniteAnimationSpec<T> = if (still.value) snap() else tween(QUICK, easing = ease)
    fun <T> enter(): FiniteAnimationSpec<T> = if (still.value) snap() else tween(ENTER, easing = ease)

    /** Reads the phone's animator scale: 0 means the person turned animations off. */
    fun animationsOff(context: Context): Boolean =
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f) == 0f
}

/**
 * The screen-change animation. Going deeper (opening a tool, a book or a page under Settings) the new screen
 * fades in and rises a few pixels; going back it fades in and settles down from above. Switching tabs does
 * not move the page: the tab bar's highlight carries that change.
 */
internal object ScreenMotion {
    val progress = mutableStateOf(Animatable(1f))
    var direction = 0

    /** For the box that holds the screens: applies the current change. */
    fun Modifier.screenChange(): Modifier = graphicsLayer {
        val p = progress.value.value
        alpha = p
        translationY = (1f - p) * direction * 12.dp.toPx()
    }
}

/** Call once per screen with a key naming what is showing and how deep it sits; a change of key plays the animation. */
@Composable
internal fun ScreenChange(key: String, depth: Int) {
    val last = remember { intArrayOf(depth) }
    val first = remember { booleanArrayOf(true) }
    val anim = remember(key) {
        val d = depth.compareTo(last[0])
        last[0] = depth
        val play = !first[0] && d != 0 && !Moves.still.value
        first[0] = false
        ScreenMotion.direction = d
        Animatable(if (play) 0f else 1f).also { ScreenMotion.progress.value = it }
    }
    LaunchedEffect(anim) { anim.animateTo(1f, if (ScreenMotion.direction > 0) Moves.enter() else Moves.quick()) }
}

/**
 * A new quote on Today takes the focus, as one timed sequence (milliseconds from the change):
 * the rest of the screen dims a little at 0–150 and comes back at 700–1100; the quote sharpens and settles from
 * 103% over 0–300; its lines come in one after another, 60 apart; the author arrives last, 200 after the last line.
 */
internal object QuoteFocus {
    const val END = 2400f
    const val LINE_GAP = 60f
    const val LINE_TIME = 260f
    const val AUTHOR_GAP = 200f
    const val AUTHOR_TIME = 300f

    /** The running sequence, read only while drawing so nothing recomposes on each frame. */
    val time = mutableStateOf(Animatable(END))

    private fun eased(x: Float) = Moves.ease.transform(x.coerceIn(0f, 1f))

    /** How dim everything around the quote is: 0 at rest, 1 at the deepest. */
    fun dim(t: Float): Float = when {
        t < 150f -> eased(t / 150f)
        t < 700f -> 1f
        else -> 1f - eased((t - 700f) / 400f)
    }

    /** The quote's settle: 0 at the start (slightly large and soft), 1 when in place. */
    fun settle(t: Float): Float = eased(t / 300f)

    /** How far line [i] has come in. */
    fun line(t: Float, i: Int): Float = eased((t - i * LINE_GAP) / LINE_TIME)

    /** How far the author has come in, after a quote of [lines] lines. */
    fun author(t: Float, lines: Int): Float = eased((t - ((lines - 1).coerceAtLeast(0) * LINE_GAP + LINE_TIME + AUTHOR_GAP)) / AUTHOR_TIME)

    /** For the cards around the quote: they step back while it arrives. */
    fun Modifier.recedes(): Modifier = graphicsLayer { alpha = 1f - 0.45f * dim(time.value.value) }
}
