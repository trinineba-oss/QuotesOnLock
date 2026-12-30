package com.trinineba.quotesonlock

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.exp

/**
 * The night skies (Deep space, Starry Night, Northern lights) spare the battery: they are drawn twenty times a second,
 * and some time after the last quote or touch they slow to a stop and are not drawn at all until something wakes them.
 */
internal class SkyPace(private val restAfter: Float) {
    /** How fast the scene runs just now: 1 at its usual speed, 0 at rest. */
    var rate = 1f
        private set

    val resting get() = rate == 0f

    /** Moves on by [dt] seconds, [awake] seconds after something last woke the scene, and gives the new [rate]. */
    fun step(dt: Float, awake: Float): Float {
        val target = if (awake < restAfter) 1f else 0f
        rate += (target - rate) * (1f - exp(-dt / (if (target > rate) 0.7f else 1.6f)))
        if (target == 0f && rate < 0.02f) rate = 0f
        return rate
    }

    companion object {
        /** Seconds of movement after a quote or a touch. */
        const val SPACE = 36f
        const val PAINTED = 20f

        /** Between one picture and the next, in milliseconds: a little quicker while Deep space travels to a new quote. */
        const val CALM_MS = 50L
        const val QUICK_MS = 33L

        /** When the app was last touched, opened or given a new quote (uptime ms). */
        val touched = mutableLongStateOf(0L)

        /** When the app last came to the front (uptime ms). */
        @Volatile var opened = 0L
            private set

        fun open() { touch(); opened = touched.longValue }

        fun touch() { touched.longValue = SystemClock.uptimeMillis() }

        fun restAfter(theme: AppTheme): Float = if (theme == AppTheme.SPACE) SPACE else PAINTED

        fun has(theme: AppTheme) = theme == AppTheme.SPACE || theme == AppTheme.STARRY || theme == AppTheme.AURORA
    }
}

/** Seconds on the clock of an in-app night sky: it stops, and nothing is drawn, while the sky rests. [quick] asks for more frames. */
@Composable
internal fun rememberSkyClock(restAfter: Float, quick: () -> Boolean = { false }): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    val speed by rememberUpdatedState(LocalMotionSpeed.current)
    LaunchedEffect(restAfter) {
        val pace = SkyPace(restAfter)
        val opened = SystemClock.uptimeMillis()
        var last = withFrameNanos { it }
        while (true) {
            // Asleep between pictures, rather than asking for every frame the screen could show.
            delay((if (quick()) SkyPace.QUICK_MS else SkyPace.CALM_MS) - 12)
            withFrameNanos { now ->
                val dt = ((now - last) / 1e9f).coerceIn(0f, 0.1f)
                last = now
                val awake = (SystemClock.uptimeMillis() - maxOf(opened, SkyPace.touched.longValue)) / 1000f
                time.floatValue += dt * speed * pace.step(dt, awake)
            }
            if (pace.resting) {
                val at = SkyPace.touched.longValue
                snapshotFlow { SkyPace.touched.longValue }.first { it != at }
                last = withFrameNanos { it }
            }
        }
    }
    return time
}
