package com.trinineba.quotesonlock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Saves favourites, your own quotes and settings to one small JSON file, and reads them back.
 * Restoring adds favourites, quotes and writing you don't already have; settings are replaced only when asked.
 */
object Backup {
    private const val APP = "quotes-on-lock"
    private const val FORMAT = 1

    /**
     * What you wrote, kept and read. It is always added to what is here, like favourites, and never replaced or cleared:
     * a backup made before any of this existed must not cost you your lifeline.
     */
    private val WRITING = mapOf(
        "lifeline_letter" to ::joinLetters, "lifeline_helps" to ::joinLines, "lifeline_people" to ::joinLines,
        "lifeline_places" to ::joinLines, "lifeline_reasons" to ::joinLines,
        "lifeline_notes" to ::joinLists, "affirm_kept" to ::joinLists, "fav_collections" to ::joinLists,
        "worries" to ::joinWorries, "calm_log" to ::joinLog, "saved_mixes" to ::joinMixes, "loved_themes" to ::joinKeys,
        "reader_recent" to ::joinPlaces, "trail_progress" to ::joinProgress, "letters_last" to ::keepMine, "help_country" to ::keepMine,
        "sleep_course" to ::keepMine, "small_kept" to ::joinLists,
    )
    private val READ = listOf("letters_read", "paths_done", "reader_bookmarks", "reader_done", "guide_played")

    /** Settings worth carrying to another install. Not the rotation state (current quote, history, seen). */
    private val SETTINGS = listOf(
        "enabled", "interval_minutes", "categories_off", "font", "size", "text_color", "theme", "lock_theme",
        "widget_theme", "allow_repeats", "favorites_only", "update_check", "card_softness", "card_opacity",
        "motion_speed", "aurora_intensity", "animate_background", "wallpaper_show_quote", "wallpaper_quote_position", "wallpaper_quote_on_words",
        "swipe_card", "ideas_mix", "myths_mix", "random_theme", "sound_volume", "sound_timer", "breathe_sound", "calm_wallpaper", "calm_theme",
        "calm_evey", "wishes", "picture_low", "calm_still", "winddown_minutes", "winddown_sound", "voice_rate", "voice_name", "natural_voice",
        "notif_read", "reflect_prompt", "daily_enabled", "daily_hour", "daily_minute", "reader_scale",
    )

    /** Settings that joined the backup later: one that isn't in an older backup is left as it is, not reset. */
    private val LATER = listOf(
        "affirm_hour", "affirm_minute", "affirm_today", "ritual_on_today", "ritual_bowl", "ritual_sound", "theme_by_time", "night_light",
        "vincent_visits", "discover_scene", "sound_muffle_music", "traced_only", "reveal_mode", "wallpaper_double_tap",
        "worry_where", "worry_hour", "worry_minute", // an older backup must not switch off the worry reminder
    ) + RitualKind.entries.flatMap { listOf("ritual_steps_${it.key}", "ritual_nudge_${it.key}") }
    private val PLACES = listOf("path_step:", "essay_place_")

    private fun blockIn(whole: String, part: String): Boolean {
        fun tidy(s: String) = "\n" + s.trim().lines().joinToString("\n") { it.trimEnd() } + "\n"
        return tidy(whole).contains(tidy(part))
    }

    /** Two letters are both kept whole, yours first, unless one already holds the other. */
    private fun joinLetters(mine: String, theirs: String): String = when {
        theirs.isBlank() || blockIn(mine, theirs) -> mine
        mine.isBlank() || blockIn(theirs, mine) -> theirs
        else -> mine.trimEnd() + "\n\n" + theirs.trim()
    }

    /** People, places and what helps: your lines as they are, then the backup's that aren't among them. Only a whole line counts as the same: "Ana 555" is not "Tía Ana 555". */
    private fun joinLines(mine: String, theirs: String): String {
        if (mine.isBlank()) return theirs
        val have = mine.lines().map { it.trim() }.toSet()
        val more = theirs.lines().map { it.trim() }.filter { it.isNotEmpty() && it !in have }.distinct()
        return if (more.isEmpty()) mine else mine.trimEnd() + "\n" + more.joinToString("\n")
    }
    private fun keepMine(mine: String, theirs: String): String = mine.ifBlank { theirs }
    private fun joinKeys(mine: String, theirs: String): String = (mine.split(',') + theirs.split(',')).filter { it.isNotBlank() }.distinct().joinToString(",")
    private fun strings(raw: String) = JSONArray(raw.ifBlank { "[]" }).let { a -> (0 until a.length()).map { a.getString(it) } }
    private fun objects(raw: String) = JSONArray(raw.ifBlank { "[]" }).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
    private fun joinLists(mine: String, theirs: String): String = JSONArray((strings(mine) + strings(theirs)).distinct()).toString()
    private fun joinWorries(mine: String, theirs: String): String {
        val all = (objects(mine) + objects(theirs)).distinctBy { it.getString("text") }.sortedBy { it.getLong("id") }
        // Each worry is put down by its number, so two that share one get a new number.
        var last = Long.MIN_VALUE
        all.forEach { o -> if (o.getLong("id") <= last) o.put("id", last + 1); last = o.getLong("id") }
        return JSONArray(all).toString()
    }
    private fun joinLog(mine: String, theirs: String): String =
        JSONArray((objects(mine) + objects(theirs)).distinctBy { it.optLong("t") to it.optString("tool") }.sortedBy { it.optLong("t") }.takeLast(500)).toString()
    private fun joinMixes(mine: String, theirs: String): String = JSONArray((objects(mine) + objects(theirs)).distinctBy { it.optString("name") to it.optString("mix") }).toString()
    /** One place per room, the latest. */
    private fun joinPlaces(mine: String, theirs: String): String =
        JSONArray((objects(mine) + objects(theirs)).sortedByDescending { it.optLong("at") }.distinctBy { it.optString("room") }.take(12)).toString()
    private fun joinProgress(mine: String, theirs: String): String {
        val o = JSONObject(mine.ifBlank { "{}" }); val t = JSONObject(theirs.ifBlank { "{}" })
        t.keys().forEach { k -> if (t.optInt(k, -1) > o.optInt(k, -1)) o.put(k, t.optInt(k)) }
        return o.toString()
    }

    /** Adds the backup's writing and reading to what is here. Returns whether anything changed. */
    private fun mergeWriting(prefs: QuotePrefs, settings: JSONObject): Boolean {
        val raw = prefs.raw; val editor = raw.edit(); var changed = false
        fun value(key: String) = settings.optJSONObject(key)
        WRITING.forEach { (key, join) ->
            val theirs = value(key)?.takeIf { it.optString("type") == "string" }?.optString("value") ?: return@forEach
            val mine = raw.getString(key, null) ?: ""
            // Something unreadable in the file leaves what is here alone.
            val both = runCatching { join(mine, theirs) }.getOrNull() ?: return@forEach
            if (both != mine) { editor.putString(key, both); changed = true }
        }
        READ.forEach { key ->
            val arr = value(key)?.optJSONArray("value") ?: return@forEach
            val mine = raw.getStringSet(key, null).orEmpty(); val both = mine + (0 until arr.length()).map { arr.optString(it) }
            if (both.size > mine.size) { editor.putStringSet(key, both); changed = true }
        }
        settings.keys().asSequence().filter { k -> PLACES.any { k.startsWith(it) } }.forEach { key ->
            val at = value(key)?.optInt("value", -1) ?: -1
            if (at > raw.getInt(key, 0)) { editor.putInt(key, at); changed = true }
        }
        editor.commit()
        return changed
    }

    class Result(val favoritesAdded: Int, val customAdded: Int, val hasSettings: Boolean, val writingAdded: Boolean = false)

    fun export(context: Context): String {
        val prefs = QuotePrefs(context)
        val settings = JSONObject()
        val all = prefs.raw.all
        (SETTINGS + LATER + WRITING.keys + READ + all.keys.filter { k -> PLACES.any { k.startsWith(it) } }).forEach { key ->
            val value = all[key] ?: return@forEach
            val entry = JSONObject()
            when (value) {
                is Boolean -> entry.put("type", "boolean").put("value", value)
                is Int -> entry.put("type", "int").put("value", value)
                is Long -> entry.put("type", "long").put("value", value)
                is Float -> entry.put("type", "float").put("value", value.toDouble())
                is String -> entry.put("type", "string").put("value", value)
                is Set<*> -> entry.put("type", "set").put("value", JSONArray(value.map { it.toString() }))
                else -> return@forEach
            }
            settings.put(key, entry)
        }
        return JSONObject()
            .put("app", APP)
            .put("format", FORMAT)
            .put("build", Updater.currentBuild(context))
            .put("saved", System.currentTimeMillis())
            .put("favorites", prefs.favoritesJson?.let { JSONArray(it) } ?: JSONArray())
            .put("custom", prefs.customJson?.let { JSONArray(it) } ?: JSONArray())
            .put("notes", JSONArray().apply { Notes.all(prefs).forEach { put(it.toJson()) } })
            .put("learn", prefs.learnJson?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject())
            .put("settings", settings)
            .toString(2)
    }

    private fun parse(text: String): JSONObject {
        val json = try {
            JSONObject(text)
        } catch (e: Exception) {
            error("This isn't a Quotes on Lock backup file.")
        }
        if (json.optString("app") != APP) error("This isn't a Quotes on Lock backup file.")
        if (json.optInt("format") > FORMAT) error("This backup is from a newer build. Update the app first.")
        return json
    }

    /** Adds the backup's favourites and own quotes that aren't here yet. Throws with a readable message. */
    fun restoreQuotes(context: Context, text: String): Result {
        val json = parse(text)
        val prefs = QuotePrefs(context)
        // First what you wrote (lifeline, contacts, worries), so trouble with anything else in the file can't hold it back.
        val settings = json.optJSONObject("settings")
        val writing = settings != null && mergeWriting(prefs, settings)

        val favorites = prefs.favoritesJson?.let { JSONArray(it) } ?: JSONArray()
        val haveFav = (0 until favorites.length()).map { favorites.getJSONObject(it).optString("text") }.toMutableSet()
        var favAdded = 0
        json.optJSONArray("favorites")?.let { incoming ->
            for (i in 0 until incoming.length()) {
                val obj = incoming.optJSONObject(i) ?: continue
                val t = obj.optString("text")
                if (t.isBlank() || !haveFav.add(t)) continue
                favorites.put(JSONObject().apply {
                    put("text", t)
                    obj.optString("author").takeIf { it.isNotBlank() }?.let { put("author", it) }
                    // Your note and collections travel with the favourite.
                    obj.optString("note").takeIf { it.isNotBlank() }?.let { put("note", it) }
                    obj.optJSONArray("lists")?.let { put("lists", it) }
                    obj.optLong("saved", 0L).takeIf { it > 0 }?.let { put("saved", it) }
                })
                favAdded++
            }
        }
        prefs.favoritesJson = favorites.toString()

        val custom = prefs.customJson?.let { JSONArray(it) } ?: JSONArray()
        val haveCustom = (0 until custom.length()).flatMap {
            val o = custom.getJSONObject(it)
            listOf("id:" + o.optString("id"), "text:" + o.optString("text"))
        }.toMutableSet()
        var customAdded = 0
        json.optJSONArray("custom")?.let { incoming ->
            for (i in 0 until incoming.length()) {
                val obj = incoming.optJSONObject(i) ?: continue
                val t = obj.optString("text")
                val id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
                if (t.isBlank() || "id:$id" in haveCustom || "text:$t" in haveCustom) continue
                haveCustom += "id:$id"
                haveCustom += "text:$t"
                custom.put(JSONObject().apply {
                    put("id", id)
                    put("text", t)
                    obj.optString("author").takeIf { it.isNotBlank() }?.let { put("author", it) }
                })
                customAdded++
            }
        }
        prefs.customJson = custom.toString()
        // An older backup's journal entries are added to the notebook as reflections, never replacing anything.
        json.optJSONArray("journal")?.let { arr ->
            Journal.merge(prefs, (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(JournalEntry::fromJson) })
        }
        // Notes are added, never replaced; Learn progress is merged, keeping what is further along.
        json.optJSONArray("notes")?.let { arr ->
            Notes.merge(prefs, (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(Note::fromJson) })
        }
        json.optJSONObject("learn")?.let { Learn.merge(prefs, it) }
        QuoteWidgets.refresh(context)
        return Result(favAdded, customAdded, settings != null && settings.keys().asSequence().any { it in SETTINGS || it in LATER }, writing)
    }

    /** Replaces the settings with the backup's. What you wrote is not a setting: it was added by [restoreQuotes] and is left alone here. */
    fun restoreSettings(context: Context, text: String) {
        val settings = parse(text).optJSONObject("settings") ?: return
        val editor = QuotePrefs(context).raw.edit()
        settings.keys().forEach { key ->
            if (key !in SETTINGS && key !in LATER) return@forEach
            val entry = settings.optJSONObject(key) ?: return@forEach
            when (entry.optString("type")) {
                "boolean" -> editor.putBoolean(key, entry.optBoolean("value"))
                "int" -> editor.putInt(key, entry.optInt("value"))
                "long" -> editor.putLong(key, entry.optLong("value"))
                "float" -> editor.putFloat(key, entry.optDouble("value").toFloat())
                "string" -> editor.putString(key, entry.optString("value"))
                "set" -> entry.optJSONArray("value")?.let { arr ->
                    editor.putStringSet(key, (0 until arr.length()).map { arr.optString(it) }.toSet())
                }
            }
        }
        // Settings the backup didn't have (left at their defaults there) go back to the defaults here.
        SETTINGS.filter { !settings.has(it) }.forEach { editor.remove(it) }
        editor.commit()

        val prefs = QuotePrefs(context)
        val repo = QuoteRepository(context, prefs)
        if (prefs.enabled) {
            QuoteScheduler.schedule(context, prefs.intervalMinutes)
            (repo.current() ?: repo.advance())?.let { QuoteNotifier.show(context, it) }
        } else {
            QuoteNotifier.cancel(context)
            if (QuoteWidgets.hasAny(context)) QuoteScheduler.schedule(context, prefs.intervalMinutes)
            else QuoteScheduler.cancel(context)
        }
        Updater.schedule(context, prefs.updateCheck)
        // The reminders follow the restored times.
        DailyQuote.schedule(context)
        Worries.schedule(context)
        Affirm.schedule(context)
        Rituals.schedule(context)
        SleepBetter.schedule(context)
        QuoteWidgets.refresh(context)
    }
}
