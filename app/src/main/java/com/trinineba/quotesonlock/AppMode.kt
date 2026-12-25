package com.trinineba.quotesonlock

/*
 * Simple or Everything: how much each page shows. Simple keeps the essentials on Today, Discover, Solace and Settings,
 * with the rest one tap behind "More". Nothing is removed and nothing the person has kept changes with the mode.
 */
object AppMode {
    const val KEY = "simple_mode"

    /**
     * The mode for someone who has never chosen: new people start Simple (Settings has the switch); people who already
     * had the app before modes existed stay on Everything, so nothing they know disappears after an update.
     */
    fun initial(welcomeDone: Boolean): Boolean = !welcomeDone

    /** Sets the first mode once, before the welcome is shown. */
    fun settle(prefs: QuotePrefs) {
        if (!prefs.raw.contains(KEY)) prefs.raw.edit().putBoolean(KEY, initial(prefs.welcomeDone)).apply()
    }

    fun simple(prefs: QuotePrefs): Boolean = prefs.raw.getBoolean(KEY, false)

    fun set(prefs: QuotePrefs, simple: Boolean) = prefs.raw.edit().putBoolean(KEY, simple).apply()

    /** What Everything adds to each page, shown before switching so nobody is surprised. */
    val addedByEverything = listOf(
        "Today" to "rituals, On this day, Reflect, More like this, tips",
        "Discover" to "Continue, Library, essays, paths, Learn, ideas, myths, trails",
        "Haven" to "every guided session, rituals, affirmations, Unstuck, looking, lifeline",
        "Settings" to "every page, straight from Settings",
    )

    /** The essay offered on simple Discover: a different one each day. */
    fun <T> ofTheDay(list: List<T>, dayOfYear: Int): T? = list.takeIf { it.isNotEmpty() }?.let { it[dayOfYear.mod(it.size)] }
}

/** How often a new quote reaches the lock screen, in words. */
object Setup {
    fun oftenWords(minutes: Long): String = when (minutes) {
        1440L -> "once a day"
        60L -> "every hour"
        30L -> "every half hour"
        15L -> "every 15 minutes"
        in 180L..720L -> "every ${minutes / 60} hours"
        else -> "every $minutes minutes"
    }
}
