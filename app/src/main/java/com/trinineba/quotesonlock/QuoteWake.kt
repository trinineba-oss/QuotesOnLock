package com.trinineba.quotesonlock

import android.os.SystemClock
import androidx.compose.runtime.mutableLongStateOf

/**
 * "The scene wakes": on every third new quote (Next, a swipe, the notification, the widget or a double-tap on the
 * home screen), every moving theme plays a short moment of its own, about two and a half seconds, and then is
 * exactly as it was. Starry Night's stars wake ([StarryStars]); the drawn scenes play theirs in
 * [SketchScene.wake]; the painted, photographed and shader themes theirs in [WakeArt].
 */
internal object QuoteWake {
    /** How long a wake lasts, in seconds. */
    const val SECONDS = 2.6f

    /** When the app last showed a new quote (uptime ms), or 0. Read by the in-app backgrounds. */
    val appStart = mutableLongStateOf(0L)

    /** The theme behind the Today screen wakes. */
    fun wakeInApp() { appStart.longValue = SystemClock.uptimeMillis() }

    /** One new quote in this many wakes the theme, so reading many in a row stays calm. */
    const val EVERY = 3

    /** Whether the [count]th new quote since the last wake should wake the theme (every [EVERY]th does). */
    fun due(count: Int): Boolean = count >= EVERY

    /** Counts a new quote in [place] and says whether this is one that wakes the theme. Kept from one visit to the next. */
    fun counts(prefs: QuotePrefs, place: String): Boolean {
        val n = prefs.raw.getInt("wake_count_$place", 0) + 1
        val wakes = due(n)
        prefs.raw.edit().putInt("wake_count_$place", if (wakes) 0 else n).apply()
        return wakes
    }

    /** A new quote in the app (Next, a swipe, the reader). */
    fun newQuoteInApp(prefs: QuotePrefs) { if (counts(prefs, "app")) wakeInApp() }

    /** Seconds into the wake at [now] for a wake that started at [start], or -1 when none is running. */
    fun progress(start: Long, now: Long = SystemClock.uptimeMillis(), seconds: Float = SECONDS): Float {
        if (start == 0L) return -1f
        val u = (now - start) / 1000f
        return if (u in 0f..seconds) u else -1f
    }
}

/** 0 → 1 → 0 over [a]..[b] seconds of a wake: a smooth rise to the middle and a smooth fall. */
internal fun wakeBell(u: Float, a: Float, b: Float): Float {
    if (u <= a || u >= b) return 0f
    val x = (u - a) / (b - a)
    return sinf(x * PIF).let { it * it }
}

/** 0 → 1 over [a]..[b] seconds of a wake, eased; 0 before and 1 after. */
internal fun wakeRamp(u: Float, a: Float, b: Float): Float = ease(((u - a) / (b - a)).coerceIn(0f, 1f))

/** A quick rise over the first [rise] of [a]..[b] and a long fade, the shape of a flash. */
internal fun wakeFlash(u: Float, a: Float, b: Float, rise: Float = 0.15f): Float {
    if (u <= a || u >= b) return 0f
    val x = (u - a) / (b - a)
    return if (x < rise) ease(x / rise) else { val y = (x - rise) / (1f - rise); (1f - y) * (1f - y) }
}
