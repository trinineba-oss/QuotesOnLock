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
 * The night skies (Deep space, Starry Night, Northern lights) spare the battery: the painted two are drawn twenty times a
 * second; Deep space, whose stars fly at you, goes with the screen but works out its gas far less often, and
 * slows to a cruise while you read. And some time after the last quote or touch they slow to a stop and are not drawn at all until something wakes them.
 */
internal class SkyPace(private val restAfter: Float, private val cruiseAfter: Float = restAfter) {
    /** How fast the scene runs just now: 1 at its usual speed, 0 at rest. */
    var rate = 1f
        private set

    val resting get() = rate == 0f

    /** Whether the scene goes slowly enough that half the pictures look just as smooth: each star then moves no further between two of them. */
    val cruising get() = !called && rate < 0.6f

    /** Something has just woken it, so it is on its way to full speed. */
    private var called = true

    /** The least between two pictures of a smooth sky just now (ns). */
    val least get() = if (cruising) CRUISE_NS else FINE_NS

    /** Moves on by [dt] seconds, [awake] seconds after something last woke the scene, and gives the new [rate]. */
    fun step(dt: Float, awake: Float): Float {
        val target = if (awake < minOf(restAfter, cruiseAfter)) 1f else if (awake < restAfter) CRUISE else 0f
        called = target == 1f
        rate += (target - rate) * (1f - exp(-dt / (if (target > rate) 0.7f else 1.6f)))
        if (target == 0f && rate < 0.02f) rate = 0f
        return rate
    }

    companion object {
        /** Seconds of movement after a quote or a touch. */
        const val SPACE = 25f

        /** In Deep space, seconds at full speed before it slows to a cruise, and how fast that is. */
        const val FULL = 12f
        const val CRUISE = 0.5f

        const val PAINTED = 20f

        /** Between one picture and the next, in milliseconds (in Deep space, of the gas on the way to a new quote). */
        const val CALM_MS = 50L
        const val QUICK_MS = 33L

        /** The least between two pictures of a smooth sky, so a very fast screen shows every other one. */
        const val FINE_NS = 10_500_000L

        /** The same at a cruise, when every other picture will do, and how long to sleep before looking for it (ms). */
        const val CRUISE_NS = 27_000_000L
        const val CRUISE_SLEEP = 20L

        /** Between two workings-out of Deep space's gas (ms): it hangs almost still, except on the way to a new quote. */
        const val GAS_MS = 100L

        fun of(theme: AppTheme) = SkyPace(restAfter(theme), if (theme == AppTheme.SPACE) FULL else restAfter(theme))

        /** When the picture being drawn belongs on the screen (uptime ms). */
        @Volatile private var beat = 0L

        fun beat(nanos: Long) { beat = nanos / 1_000_000 }

        /** The time to draw by: the screen's own beat rather than whenever the drawing got its turn, so nothing trembles. */
        fun steady(now: Long = SystemClock.uptimeMillis()): Long = if (now - beat in 0L..40L) beat else now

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

/** Seconds on the clock of an in-app night sky: it stops, and nothing is drawn, while the sky rests. A [smooth] one goes with the screen. */
@Composable
internal fun rememberSkyClock(restAfter: Float, smooth: Boolean = false): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    val speed by rememberUpdatedState(LocalMotionSpeed.current)
    LaunchedEffect(restAfter) {
        val pace = SkyPace(restAfter, if (smooth) SkyPace.FULL else restAfter)
        val opened = SystemClock.uptimeMillis()
        var last = withFrameNanos { it }
        while (true) {
            // Asleep between pictures, rather than asking for every frame the screen could show.
            if (!smooth) delay(SkyPace.CALM_MS - 12) else if (pace.cruising) delay(SkyPace.CRUISE_SLEEP)
            withFrameNanos { now ->
                if (smooth && now - last in 0 until pace.least) return@withFrameNanos
                SkyPace.beat(now)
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
