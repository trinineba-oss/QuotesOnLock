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

/**
 * Dim at night (an option in Appearance): from [START_HOUR] until [END_HOUR] the theme's picture gets darker and
 * warmer and moving themes slow down, in the app and on the live wallpaper. Light keeps people awake, and the most
 * watched relaxation videos are dim, warm night scenes.
 */
object NightLight {
    const val START_HOUR = 21
    const val END_HOUR = 6

    /** A warm, dark veil over the picture (ARGB), and how much slower moving themes go. */
    const val VEIL: Int = 0x6B0A0602
    const val SLOW = 0.6f

    val on = mutableStateOf(false)

    fun load(prefs: QuotePrefs) {
        on.value = enabled(prefs)
    }

    fun enabled(prefs: QuotePrefs): Boolean = prefs.raw.getBoolean("night_light", false)

    fun set(prefs: QuotePrefs, value: Boolean) {
        on.value = value
        prefs.raw.edit().putBoolean("night_light", value).apply()
    }

    fun isNight(hour: Int): Boolean = hour >= START_HOUR || hour < END_HOUR

    /** Whether the veil is on right now, for [prefs]. */
    fun now(prefs: QuotePrefs): Boolean =
        enabled(prefs) && isNight(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
}
