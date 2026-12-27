package com.trinineba.quotesonlock

import android.content.Context

class QuotePrefs(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("quotesonlock", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) = prefs.edit().putBoolean("enabled", value).apply()

    var intervalMinutes: Long
        get() = prefs.getLong("interval_minutes", 60L)
        set(value) = prefs.edit().putLong("interval_minutes", value).apply()

    /**
     * Quote categories that take part in rotation. Stored as the ones switched *off*, so categories
     * added in later versions are on by default.
     */
    var enabledCategories: Set<Category>
        get() {
            val off = prefs.getStringSet("categories_off", null)?.mapNotNull { Category.fromKey(it) }?.toSet()
                ?: emptySet()
            return Category.entries.toSet() - off
        }
        set(value) = prefs.edit()
            .putStringSet("categories_off", (Category.entries.toSet() - value).map { it.key }.toSet())
            .apply()

    var font: QuoteFont
        get() = QuoteFont.fromKey(prefs.getString("font", null))
        set(value) = prefs.edit().putString("font", value.key).apply()

    var size: QuoteSize
        get() = QuoteSize.fromKey(prefs.getString("size", null))
        set(value) = prefs.edit().putString("size", value.key).apply()

    /** ARGB text color, or null to follow the system default. */
    var textColor: Int?
        get() = if (prefs.contains("text_color")) prefs.getInt("text_color", 0) else null
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove("text_color") else editor.putInt("text_color", value)
            editor.apply()
        }

    /** The app's theme; The Starry Night until one is chosen. */
    var theme: AppTheme
        get() = AppTheme.fromKey(prefs.getString("theme", AppTheme.STARRY.key))
        set(value) = prefs.edit().putString("theme", value.key).apply()

    /** How solid (0–1) the cards behind quotes are in the themed looks, in the app and on the lock screen. */
    /** Which part of a long quote the lock-screen card shows, for the quote with this text hash. */
    var cardPartKey: Int
        get() = prefs.getInt("card_part_key", 0)
        set(value) = prefs.edit().putInt("card_part_key", value).apply()

    var cardPart: Int
        get() = prefs.getInt("card_part", 0)
        set(value) = prefs.edit().putInt("card_part", value).apply()

    /** Pick freely each time instead of going through every quote before any repeats. */
    var allowRepeats: Boolean
        get() = prefs.getBoolean("allow_repeats", false)
        set(value) = prefs.edit().putBoolean("allow_repeats", value).apply()

    /** Check GitHub for a new build each time the app opens. */
    var updateCheck: Boolean
        get() = prefs.getBoolean("update_check", true)
        set(value) = prefs.edit().putBoolean("update_check", value).apply()

    /** The newest build already announced in an "update available" notification. */
    var notifiedBuild: Long
        get() = prefs.getLong("notified_build", 0L)
        set(value) = prefs.edit().putLong("notified_build", value).apply()

    /** How far the card's edges fade into the artwork: 0 = a solid card, 1 = a full vignette. */
    var cardSoftness: Float
        get() = prefs.getFloat("card_softness", 0f)
        set(value) = prefs.edit().putFloat("card_softness", value.coerceIn(0f, 1f)).apply()

    /** How fast the moving themes move, 0.25–2 (1 = normal). */
    var motionSpeed: Float
        get() = prefs.getFloat("motion_speed", 1f)
        set(value) = prefs.edit().putFloat("motion_speed", value.coerceIn(0.25f, 2f)).apply()

    /** Brightness of the northern lights, 0.5–2 (1 = normal). */
    var auroraIntensity: Float
        get() = prefs.getFloat("aurora_intensity", 1f)
        set(value) = prefs.edit().putFloat("aurora_intensity", value.coerceIn(0.5f, 2f)).apply()

    var cardOpacity: Float
        get() = prefs.getFloat("card_opacity", 0.8f)
        set(value) = prefs.edit().putFloat("card_opacity", value.coerceIn(0f, 1f)).apply()

    /** Theme of the lock-screen card, or null to follow the app's theme. */
    var lockTheme: AppTheme?
        get() = prefs.getString("lock_theme", null)?.let { AppTheme.fromKey(it) }
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove("lock_theme") else editor.putString("lock_theme", value.key)
            editor.apply()
        }

    /** Whether the Starry Night swirls / northern lights move while the app is open. */
    var animateBackground: Boolean
        get() = prefs.getBoolean("animate_background", true)
        set(value) = prefs.edit().putBoolean("animate_background", value).apply()

    /** Whether a cartoon Van Gogh may turn up in a few pictures now and then (see [VincentVisits]). */
    var vincentVisits: Boolean
        get() = prefs.getBoolean("vincent_visits", true)
        set(value) = prefs.edit().putBoolean("vincent_visits", value).apply()

    /** The day (epoch day) of his last visit, and the last quote that had its chance of bringing him. */
    var vincentDay: Long
        get() = prefs.getLong("vincent_day", 0L)
        set(value) = prefs.edit().putLong("vincent_day", value).apply()

    var vincentQuote: Int
        get() = prefs.getInt("vincent_quote", 0)
        set(value) = prefs.edit().putInt("vincent_quote", value).apply()

    /** Whether the live wallpaper draws today's quote on top of the artwork. */
    var wallpaperShowQuote: Boolean
        get() = prefs.getBoolean("wallpaper_show_quote", true)
        set(value) = prefs.edit().putBoolean("wallpaper_show_quote", value).apply()

    /** Whether the quote also goes on pictures that have words of their own (see [WallpaperPlace.hasWords]). */
    var wallpaperQuoteOnWords: Boolean
        get() = prefs.getBoolean("wallpaper_quote_on_words", false)
        set(value) = prefs.edit().putBoolean("wallpaper_quote_on_words", value).apply()

    /** Whether the live wallpaper shows the quote over [theme]'s picture. */
    fun showsQuoteOn(theme: AppTheme): Boolean = wallpaperShowQuote && (wallpaperQuoteOnWords || !WallpaperPlace.hasWords(theme))

    /** Where the quote goes on the live wallpaper, as a fraction of the screen height; [QUOTE_BEST] follows the picture. */
    var wallpaperQuotePosition: Float
        get() = prefs.getFloat("wallpaper_quote_position", QUOTE_BEST)
        set(value) = prefs.edit().putFloat("wallpaper_quote_position", value).apply()

    /** On the home screen (behind the apps): "top" puts a smaller quote near the top, "none" shows the picture only. */
    var wallpaperHome: String
        get() = prefs.getString("wallpaper_home", "top") ?: "top"
        set(value) = prefs.edit().putString("wallpaper_home", value).apply()

    /** A double tap on an empty spot of the home screen brings the next quote. */
    var wallpaperDoubleTap: Boolean
        get() = prefs.getBoolean("wallpaper_double_tap", true)
        set(value) = prefs.edit().putBoolean("wallpaper_double_tap", value).apply()

    /** Where the wallpaper's picture moves: "all", "lock" (still behind the apps, to save battery) or "still". */
    var wallpaperMotion: String
        get() = prefs.getString("wallpaper_motion", "lock") ?: "lock"
        set(value) = prefs.edit().putString("wallpaper_motion", value).apply()

    /** Swiping the home-screen card in the app changes the quote (left: next, right: previous). */
    var swipeCard: Boolean
        get() = prefs.getBoolean("swipe_card", true)
        set(value) = prefs.edit().putBoolean("swipe_card", value).apply()

    /** How often a great idea comes up: 0 = by its share of everything switched on, n = about 1 in n. */
    var ideasMix: Int
        get() = prefs.getInt("ideas_mix", 0)
        set(value) = prefs.edit().putInt("ideas_mix", value).apply()

    /** How often a myth comes up: 0 = by its share, n = about 1 in n. */
    var mythsMix: Int
        get() = prefs.getInt("myths_mix", 0)
        set(value) = prefs.edit().putInt("myths_mix", value).apply()

    /** My lifeline (When it's hard): written by the user, kept on the phone only. */
    var lifelineLetter: String
        get() = prefs.getString("lifeline_letter", "") ?: ""
        set(value) = prefs.edit().putString("lifeline_letter", value).apply()

    /** Names of your favourites' collections, in the order you made them (stored as a JSON array). */
    var collectionNames: List<String>
        get() = prefs.getString("fav_collections", null)?.let { raw ->
            runCatching { org.json.JSONArray(raw).let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrNull()
        }.orEmpty()
        set(value) = prefs.edit().putString("fav_collections", org.json.JSONArray(value).toString()).apply()

    /** The journal's entries (a JSON array; see [Journal]) and whether the home screen asks a question. */
    /** Your notebook in Yours (see [Notes]). */
    var notesJson: String?
        get() = prefs.getString("notes", null)
        set(value) = prefs.edit().putString("notes", value).apply()

    /** Progress in Learn: lessons seen, review boxes and due days (see [Learn]). */
    var learnJson: String?
        get() = prefs.getString("learn", null)
        set(value) = prefs.edit().putString("learn", value).apply()

    var journalJson: String?
        get() = prefs.getString("journal_json", null)
        set(value) = prefs.edit().putString("journal_json", value).apply()

    var reflectPrompt: Boolean
        get() = prefs.getBoolean("reflect_prompt", true)
        set(value) = prefs.edit().putBoolean("reflect_prompt", value).apply()

    /** Today's quote: a daily notification at [dailyHour]:[dailyMinute]. */
    var dailyEnabled: Boolean
        get() = prefs.getBoolean("daily_enabled", false)
        set(value) = prefs.edit().putBoolean("daily_enabled", value).apply()

    var dailyHour: Int
        get() = prefs.getInt("daily_hour", 8)
        set(value) = prefs.edit().putInt("daily_hour", value).apply()

    var dailyMinute: Int
        get() = prefs.getInt("daily_minute", 0)
        set(value) = prefs.edit().putInt("daily_minute", value).apply()

    /** Reading aloud: speed (1 is the voice's normal pace), the chosen voice ("" for the phone's default), and a Read button on the lock-screen card. */
    var voiceRate: Float
        get() = prefs.getFloat("voice_rate", 0.85f)
        set(value) = prefs.edit().putFloat("voice_rate", value).apply()

    var voiceName: String
        get() = prefs.getString("voice_name", "") ?: ""
        set(value) = prefs.edit().putString("voice_name", value).apply()

    /** Pitch of the voice (1 is its own); a little lower by default, which sounds calmer. */
    var voicePitch: Float
        get() = prefs.getFloat("voice_pitch", 0.94f)
        set(value) = prefs.edit().putFloat("voice_pitch", value).apply()

    /** How long quotes rest at commas, between sentences and before the author: 0 brisk, 1 natural, 2 unhurried. */
    var voicePacing: Int
        get() = prefs.getInt("voice_pacing", 1)
        set(value) = prefs.edit().putInt("voice_pacing", value).apply()

    /** Warmth: a softer, fuller tone with a little room around the voice; -1 off, else 0 subtle, 1 warm, 2 room. */
    var voiceWarmth: Int
        get() = prefs.getInt("voice_warmth", 1)
        set(value) = prefs.edit().putInt("voice_warmth", value).apply()

    /** Use a voice's online version when there is a connection (the phone's speech engine fetches it, not the app). */
    var onlineVoices: Boolean
        get() = prefs.getBoolean("online_voices", true)
        set(value) = prefs.edit().putBoolean("online_voices", value).apply()

    /** Guided sessions, practices and Wind down use the recorded natural voice (else the phone's own voice). */
    var naturalVoice: Boolean
        get() = prefs.getBoolean("natural_voice", true)
        set(value) = prefs.edit().putBoolean("natural_voice", value).apply()

    var notifRead: Boolean
        get() = prefs.getBoolean("notif_read", false)
        set(value) = prefs.edit().putBoolean("notif_read", value).apply()

    /** Calming sounds: volume (0–1), stop-after minutes (0 keeps playing), and the sound under Breathe ("" for none). */
    var soundVolume: Float
        get() = prefs.getFloat("sound_volume", 0.6f)
        set(value) = prefs.edit().putFloat("sound_volume", value).apply()

    var soundTimer: Int
        get() = prefs.getInt("sound_timer", 30)
        set(value) = prefs.edit().putInt("sound_timer", value).apply()

    /** Music playing with other sounds sits behind them, softer and muffled, as if from another room. */
    var soundMuffleMusic: Boolean
        get() = prefs.getBoolean("sound_muffle_music", true)
        set(value) = prefs.edit().putBoolean("sound_muffle_music", value).apply()

    var breatheSound: String
        get() = prefs.getString("breathe_sound", "") ?: ""
        set(value) = prefs.edit().putString("breathe_sound", value).apply()

    /** Mixes saved on the Sounds screen, as JSON: [{"name": "...", "mix": "rain:0.80,fire:0.50"}]. */
    var savedMixes: List<SavedMix>
        get() = runCatching {
            val arr = org.json.JSONArray(prefs.getString("saved_mixes", "[]"))
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val layers = SoundMix.decode(o.optString("mix"))
                if (layers.isEmpty()) null else SavedMix(o.optString("name").ifBlank { SoundMix.label(layers) }, layers)
            }
        }.getOrDefault(emptyList())
        set(value) {
            val arr = org.json.JSONArray()
            value.forEach { arr.put(org.json.JSONObject().put("name", it.name).put("mix", SoundMix.encode(it.layers))) }
            prefs.edit().putString("saved_mixes", arr.toString()).apply()
        }

    /** Calm's own wallpaper: "follow" the sound playing, "fixed" on [calmTheme], or "off" (keep the app theme). */
    var calmWallpaper: String
        get() = prefs.getString("calm_wallpaper", "follow") ?: "follow"
        set(value) = prefs.edit().putString("calm_wallpaper", value).apply()

    /** The scene Calm shows when nothing is playing, or always in "fixed" mode. */
    var calmTheme: AppTheme
        get() = AppTheme.fromKey(prefs.getString("calm_theme", AppTheme.HAVEN.key)).takeIf { it != AppTheme.CLASSIC } ?: AppTheme.HAVEN
        set(value) = prefs.edit().putString("calm_theme", value.key).apply()

    /** Discover shows its own wallpaper, the library galaxy; off, it keeps the app theme. */
    var discoverScene: Boolean
        get() = prefs.getBoolean("discover_scene", true)
        set(value) = prefs.edit().putBoolean("discover_scene", value).apply()

    /** Keep Calm's wallpaper still instead of gently moving. */
    var calmStill: Boolean
        get() = prefs.getBoolean("calm_still", false)
        set(value) = prefs.edit().putBoolean("calm_still", value).apply()

    /** Evey keeps the person company on the near bank of Haven's lake. */
    var calmEvey: Boolean
        get() = prefs.getBoolean("calm_evey", true)
        set(value) = prefs.edit().putBoolean("calm_evey", value).apply()

    var lifelineHelps: String
        get() = prefs.getString("lifeline_helps", "") ?: ""
        set(value) = prefs.edit().putString("lifeline_helps", value).apply()

    var lifelinePeople: String
        get() = prefs.getString("lifeline_people", "") ?: ""
        set(value) = prefs.edit().putString("lifeline_people", value).apply()

    var lifelinePlaces: String
        get() = prefs.getString("lifeline_places", "") ?: ""
        set(value) = prefs.edit().putString("lifeline_places", value).apply()

    var lifelineReasons: String
        get() = prefs.getString("lifeline_reasons", "") ?: ""
        set(value) = prefs.edit().putString("lifeline_reasons", value).apply()

    /** Kinder thoughts kept from "Look at a thought again", newest last. */
    val lifelineNotes: List<String> get() = notesFromJson(prefs.getString("lifeline_notes", null))

    fun addLifelineNote(note: String) {
        if (note.isBlank()) return
        val a = org.json.JSONArray(lifelineNotes + note)
        prefs.edit().putString("lifeline_notes", a.toString()).apply()
    }

    fun removeLifelineNote(index: Int) {
        val list = lifelineNotes.toMutableList()
        if (index in list.indices) list.removeAt(index)
        prefs.edit().putString("lifeline_notes", org.json.JSONArray(list).toString()).apply()
    }

    /** A random theme: "off", "daily" (a new one each day) or "open" (each time the app starts). */
    var randomTheme: String
        get() = prefs.getString("random_theme", "off") ?: "off"
        set(value) = prefs.edit().putString("random_theme", value).apply()

    /** The day (yyyy-MM-dd) the daily random theme was last picked. */
    var randomThemeDay: String
        get() = prefs.getString("random_theme_day", "") ?: ""
        set(value) = prefs.edit().putString("random_theme_day", value).apply()

    /** Picks a different theme at random (never a plain page) and makes it the app's theme. */
    fun shuffleTheme() { Looks.next(AppTheme.entries, theme)?.let { theme = it } }

    /** Theme of the home-screen widgets, or null to follow the app's theme. */
    var widgetTheme: AppTheme?
        get() = prefs.getString("widget_theme", null)?.let { AppTheme.fromKey(it) }
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove("widget_theme") else editor.putString("widget_theme", value.key)
            editor.apply()
        }

    /** Whether the first-launch welcome has been seen. Installs from before it existed count as seen. */
    var welcomeDone: Boolean
        get() = prefs.getBoolean("welcome_done", prefs.contains("current_text") || prefs.contains("enabled"))
        set(value) = prefs.edit().putBoolean("welcome_done", value).apply()

    /** When a backup file was last saved (milliseconds), or 0. */
    var lastBackup: Long
        get() = prefs.getLong("last_backup", 0L)
        set(value) = prefs.edit().putLong("last_backup", value).apply()

    /** The underlying preferences, for backup and restore. */
    internal val raw: android.content.SharedPreferences get() = prefs

    fun registerListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    val style: QuoteStyle get() = QuoteStyle(font, size, textColor)

    /** Keys of quotes already shown in this pass through the pool, so nothing repeats until all are seen. */
    var seen: Set<String>
        get() = prefs.getStringSet("seen", null)?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("seen", value.toSet()).apply()

    var currentText: String?
        get() = prefs.getString("current_text", null)
        set(value) = prefs.edit().putString("current_text", value).apply()

    var currentAuthor: String?
        get() = prefs.getString("current_author", null)
        set(value) = prefs.edit().putString("current_author", value).apply()

    /** Quotes shown before the current one (oldest first, as JSON), for the "Previous" button. */
    var historyJson: String?
        get() = prefs.getString("history", null)
        set(value) = prefs.edit().putString("history", value).apply()

    /** Favourite quotes as JSON ({text, author}), newest last. */
    var favoritesJson: String?
        get() = prefs.getString("favorites", null)
        set(value) = prefs.edit().putString("favorites", value).apply()

    /** Leave out lines only credited by name or found doubtful (see [Attribution]). */
    var tracedOnly: Boolean
        get() = prefs.getBoolean("traced_only", false)
        set(value) = prefs.edit().putBoolean("traced_only", value).apply()

    /**
     * Trying a theme on the real lock screen: the lock theme to go back to ("" = follow the app's theme), or null
     * when no try-on is running. [lockTryOnUntil] is when it goes back by itself.
     */
    var lockTryOnPrevious: String?
        get() = prefs.getString("lock_try_on_previous", null)
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove("lock_try_on_previous") else editor.putString("lock_try_on_previous", value)
            editor.apply()
        }

    var lockTryOnUntil: Long
        get() = prefs.getLong("lock_try_on_until", 0L)
        set(value) = prefs.edit().putLong("lock_try_on_until", value).apply()

    /**
     * How quotes come up word by word: "daily" (the day's first look at Today, full screen), "every" (every quote on
     * Today, in the card) or "off". Tap skips either way.
     */
    var revealMode: String
        get() = prefs.getString("reveal_mode", null) ?: if (prefs.getBoolean("daily_reveal", true)) "daily" else "off"
        set(value) = prefs.edit().putString("reveal_mode", value).apply()

    /** Play the reveal even in battery saver or with the phone's animations turned off. */
    var revealAlways: Boolean
        get() = prefs.getBoolean("reveal_always", false)
        set(value) = prefs.edit().putBoolean("reveal_always", value).apply()

    /** The day (epoch day) the reveal last played, so it plays once a day. */
    var revealDay: Long
        get() = prefs.getLong("reveal_day", -1L)
        set(value) = prefs.edit().putLong("reveal_day", value).apply()

    /** Rotate only through favourites (when there are any): the lock-screen playlist. */
    var favoritesOnly: Boolean
        get() = prefs.getBoolean("favorites_only", false)
        set(value) = prefs.edit().putBoolean("favorites_only", value).apply()

    /** The playlist's source: "" for all favourites, or a collection's name. */
    var playlistSource: String
        get() = prefs.getString("playlist_source", "") ?: ""
        set(value) = prefs.edit().putString("playlist_source", value).apply()

    /** True to play the playlist in the order saved, repeating; false to shuffle it. */
    var playlistInOrder: Boolean
        get() = prefs.getBoolean("playlist_in_order", true)
        set(value) = prefs.edit().putBoolean("playlist_in_order", value).apply()

    var customJson: String?
        get() = prefs.getString("custom", null)
        set(value) = prefs.edit().putString("custom", value).apply()

    /** How far the reader has got along a reading path (the step to show next), by path title. */
    fun pathStep(title: String): Int = prefs.getInt("path_step:$title", 0)
    fun setPathStep(title: String, step: Int) = prefs.edit().putInt("path_step:$title", step).apply()

    /** Worries kept for later, as JSON (see Worries). */
    var worries: String?
        get() = prefs.getString("worries", null)
        set(value) = prefs.edit().putString("worries", value).apply()
    /** The daily worry time, or -1 for no reminder. */
    var worryHour: Int
        get() = prefs.getInt("worry_hour", -1)
        set(value) = prefs.edit().putInt("worry_hour", value).apply()
    var worryMinute: Int
        get() = prefs.getInt("worry_minute", 0)
        set(value) = prefs.edit().putInt("worry_minute", value).apply()
    /** Whether "Start here" has been opened; after that Discover shows it as a small link. */
    var startUsed: Boolean
        get() = prefs.getBoolean("start_used", false)
        set(value) = prefs.edit().putBoolean("start_used", value).apply()
    /** When the home screen's swipe hint was first shown; it is shown for the first few days only. */
    var homeHintSince: Long
        get() = prefs.getLong("home_hint_since", 0L)
        set(value) = prefs.edit().putLong("home_hint_since", value).apply()
    /** Text size in the Library's readers, as a multiple of the normal size. */
    var readerScale: Float
        get() = prefs.getFloat("reader_scale", 1f)
        set(value) = prefs.edit().putFloat("reader_scale", value).apply()

    /** Where you are in each Library room (JSON list, newest first), for Continue reading. */
    var readerRecent: String?
        get() = prefs.getString("reader_recent", null)
        set(value) = prefs.edit().putString("reader_recent", value).apply()

    /** Bookmarked pages in the Library ("room|item"). */
    var readerBookmarks: Set<String>
        get() = prefs.getStringSet("reader_bookmarks", null)?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("reader_bookmarks", value).apply()

    /** Pages read to the end in the Library's books ("book|chapter"). */
    var readerDone: Set<String>
        get() = prefs.getStringSet("reader_done", null)?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("reader_done", value).apply()

    /** Van Gogh's letters read to the end (by letter id). */
    var lettersRead: Set<String>
        get() = prefs.getStringSet("letters_read", null)?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("letters_read", value).apply()

    /** The letter last opened, shown under "Continue". */
    var lastLetter: String?
        get() = prefs.getString("letters_last", null)
        set(value) = prefs.edit().putString("letters_last", value).apply()

    /** Reading paths walked to the end. */
    var pathsDone: Set<String>
        get() = prefs.getStringSet("paths_done", null) ?: emptySet()
        set(value) = prefs.edit().putStringSet("paths_done", value).apply()

    /** The path last opened, shown under "Continue". */
    var lastPath: String?
        get() = prefs.getString("path_last", null)
        set(value) = prefs.edit().putString("path_last", value).apply()

    companion object {
        /** The quote's place on the wallpaper follows the picture (see [WallpaperPlace.quoteSpot]). */
        const val QUOTE_BEST = 0f
    }
}
