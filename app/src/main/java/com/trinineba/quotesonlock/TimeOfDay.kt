package com.trinineba.quotesonlock

import androidx.compose.runtime.mutableStateOf

/**
 * Paintings that follow the hour (an option in Appearance): dawn, day, golden hour, dusk and night, each a painting
 * chosen for its light. Only the app's background changes; the lock screen keeps the chosen theme.
 */
object TimeOfDay {
    val on = mutableStateOf(false)

    fun load(prefs: QuotePrefs) {
        on.value = prefs.raw.getBoolean("theme_by_time", false)
    }

    fun set(prefs: QuotePrefs, value: Boolean) {
        on.value = value
        prefs.raw.edit().putBoolean("theme_by_time", value).apply()
    }

    /** The painting for [hour] (0–23). */
    fun theme(hour: Int): AppTheme = when (hour) {
        in 5..8 -> AppTheme.P_TETONS        // dawn on the mountain lake
        in 9..15 -> AppTheme.P_MAROON       // full day
        in 16..18 -> AppTheme.P_PLAINS      // golden hour
        in 19..21 -> AppTheme.P_LAKEDUSK    // dusk
        else -> AppTheme.STARRY             // night
    }

    /** What each part of the day shows, for the setting's description. */
    const val SUMMARY = "Dawn: Mountain lake · Day: Alpine lake · Golden hour: Golden plains · Dusk: Lake at dusk · Night: Starry Night"
}
