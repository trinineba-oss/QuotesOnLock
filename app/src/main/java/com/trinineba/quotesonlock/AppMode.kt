package com.trinineba.quotesonlock

/*
 * Simple or Everything: how much each page shows. Simple keeps the essentials on Today, Discover, Solace and Settings,
 * with the rest one tap behind "More". Nothing is removed and nothing the person has kept changes with the mode.
 */
object AppMode {
    const val KEY = "simple_mode"

    /**
     * The mode for someone who has never chosen: new people start Simple (the welcome then asks); people who already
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

/** The welcome's two choices: a picture by mood, and how often a new quote reaches the lock screen. */
object Setup {
    /** A few pictures for each mood, calmest moods first; all of them are in Settings › Picture. */
    val moods: List<Pair<String, List<AppTheme>>> = listOf(
        "Painted" to listOf(AppTheme.P_TETONS, AppTheme.P_LAKEDUSK, AppTheme.P_SNOW),
        "Night skies" to listOf(AppTheme.STARRY, AppTheme.AURORA, AppTheme.LANTERNS),
        "Water" to listOf(AppTheme.RAIN, AppTheme.SEA, AppTheme.LIGHTHOUSE),
        "Nature" to listOf(AppTheme.BAMBOO, AppTheme.BLOSSOM, AppTheme.MOUNTAINS),
        "Art & quiet" to listOf(AppTheme.INK_WASH, AppTheme.ZEN, AppTheme.BOOK),
        "Books" to listOf(AppTheme.BOOKSHOP, AppTheme.STUDY, AppTheme.EVEY),
        "Plain" to listOf(AppTheme.CLASSIC, AppTheme.BLACK),
    )

    /** How often, in minutes, with what it means. */
    val often: List<Pair<Long, Pair<String, String>>> = listOf(
        1440L to ("Once a day" to "One quote to carry through the day"),
        360L to ("A few times a day" to "A fresh one about every six hours"),
        60L to ("Every hour" to "Something new each time you look"),
    )

    fun oftenWords(minutes: Long): String = when (minutes) {
        1440L -> "once a day"
        60L -> "every hour"
        30L -> "every half hour"
        15L -> "every 15 minutes"
        in 180L..720L -> "every ${minutes / 60} hours"
        else -> "every $minutes minutes"
    }
}
