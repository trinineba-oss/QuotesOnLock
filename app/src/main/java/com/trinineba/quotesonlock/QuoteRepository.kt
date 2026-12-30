package com.trinineba.quotesonlock

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

class QuoteRepository(
    context: Context,
    private val prefs: QuotePrefs = QuotePrefs(context),
) {
    private val appContext = context.applicationContext

    /** Every built-in quote, idea and myth, read once per process (the first call can take a moment). */
    fun bundled(): List<Quote> = bundledCache ?: run {
        beforeReading?.invoke()
        synchronized(lock) { bundledCache ?: (loadBundled() + loadIdeas()).also { bundledCache = it } }
    }

    /** Whether the collection has been read, so nothing that needs it has to wait. */
    val ready: Boolean get() = bundledCache != null && wordsIndex != null

    /** Reads the collection away from the screen's thread. */
    suspend fun read() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { bundled(); index() }

    /** Reads the built-in quotes on a background thread, so the first screen doesn't wait for them. */
    fun preload() {
        if (bundledCache == null) Thread({ runCatching { bundled(); index(); counts(); QuoteContext.warmUp(appContext); MoreLikeThis.warmUp(appContext); Words.all(appContext); bundled().firstOrNull()?.let { Readings.comment(appContext, it) } } }, "quotes-preload").start()
    }

    private fun counts(): Map<Category?, Int> = countCache ?: bundled().groupingBy { it.category }.eachCount().also { countCache = it }

    private fun loadIdeas(): List<Quote> =
        appContext.resources.openRawResource(R.raw.ideas).bufferedReader().useLines { QuoteData.parseIdeas(it) }

    /**
     * Quotes kept in storage only as text and author (favourites, history, the current quote) get back their
     * full form: an idea's title and explanation, a quote's type and subjects, and the collection's current
     * wording if its punctuation has been tidied since it was saved.
     */
    private fun full(quote: Quote, now: Boolean = false): Quote {
        if (now && !ready) return quote
        if (quote.isIdea || quote.category == Category.CUSTOM) return quote
        return index()[QuoteData.wordsKey(quote.text)] ?: quote
    }

    private fun index(): Map<String, Quote> = wordsIndex ?: bundled().associateBy { QuoteData.wordsKey(it.text) }.also { wordsIndex = it }

    private fun loadBundled(): List<Quote> {
        val notes = Attribution.notes(appContext)
        return appContext.resources.openRawResource(R.raw.quotes).bufferedReader().useLines { QuoteData.parseQuotes(it) }
            .map { q -> if (notes[Attribution.key(q.text)]?.doubtful == true) q.copy(attributed = true) else q }
    }

    fun custom(): List<Quote> {
        val raw = prefs.customJson ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                Quote(
                    text = obj.getString("text"),
                    author = obj.optString("author").ifBlank { null },
                    category = Category.CUSTOM,
                    id = obj.getString("id"),
                )
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    fun addCustom(text: String, author: String?) {
        val quotes = custom() + Quote(text, author, Category.CUSTOM, UUID.randomUUID().toString())
        saveCustom(quotes)
    }

    fun removeCustom(id: String) = saveCustom(custom().filterNot { it.id == id })

    private fun saveCustom(quotes: List<Quote>) {
        val array = JSONArray()
        quotes.forEach { q ->
            array.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("text", q.text)
                    if (q.author != null) put("author", q.author)
                }
            )
        }
        prefs.customJson = array.toString()
    }

    /** The favourites; with [now], as they were saved when the collection has not been read yet, rather than waiting for it. */
    fun favorites(now: Boolean = false): List<Quote> {
        val raw = prefs.favoritesJson ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                full(Quote(obj.getString("text"), obj.optString("author").ifBlank { null }), now)
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    fun isFavorite(quote: Quote): Boolean = favorites().any { it.text == quote.text }

    private fun favoritesArray(): JSONArray =
        prefs.favoritesJson?.let { runCatching { JSONArray(it) }.getOrNull() } ?: JSONArray()

    /** Index of [quote] in the stored favourites, matched by its words (punctuation may have been tidied since). */
    private fun indexIn(array: JSONArray, quote: Quote): Int {
        val key = QuoteData.wordsKey(quote.text)
        return (0 until array.length()).firstOrNull { QuoteData.wordsKey(array.getJSONObject(it).optString("text")) == key } ?: -1
    }

    /**
     * Adds or removes [quote]; returns whether it is now a favourite. The list is edited in place, so the
     * notes and collections of the other favourites are kept.
     */
    fun toggleFavorite(quote: Quote): Boolean {
        val array = favoritesArray()
        val at = indexIn(array, quote)
        if (at >= 0) {
            array.remove(at)
        } else {
            array.put(JSONObject().apply {
                put("text", quote.text)
                if (quote.author != null) put("author", quote.author)
                put("saved", System.currentTimeMillis())
            })
        }
        prefs.favoritesJson = array.toString()
        QuoteWidgets.refresh(appContext)
        return at < 0
    }

    /** When each favourite was saved (only known for those saved since this was recorded), by [QuoteData.wordsKey]. */
    fun favoriteSavedTimes(): Map<String, Long> {
        val array = favoritesArray()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.getJSONObject(i)
            o.optLong("saved", 0L).takeIf { it > 0 }?.let { QuoteData.wordsKey(o.optString("text")) to it }
        }.toMap()
    }

    /** Your note on a favourite, and the collections it belongs to. */
    class FavoriteInfo(val note: String, val collections: List<String>)

    /** Notes and collections of every favourite, keyed by [QuoteData.wordsKey] of its text. */
    fun favoriteInfo(): Map<String, FavoriteInfo> {
        val array = favoritesArray()
        return (0 until array.length()).associate { i ->
            val o = array.getJSONObject(i)
            val lists = o.optJSONArray("lists")?.let { l -> (0 until l.length()).map { l.optString(it) } }.orEmpty()
            QuoteData.wordsKey(o.optString("text")) to FavoriteInfo(o.optString("note"), lists)
        }
    }

    fun setFavoriteNote(quote: Quote, note: String) = editFavorite(quote) { o ->
        if (note.isBlank()) o.remove("note") else o.put("note", note.trim())
    }

    fun setFavoriteCollections(quote: Quote, lists: List<String>) = editFavorite(quote) { o ->
        if (lists.isEmpty()) o.remove("lists") else o.put("lists", JSONArray(lists.distinct()))
    }

    private fun editFavorite(quote: Quote, change: (JSONObject) -> Unit) {
        val array = favoritesArray()
        val at = indexIn(array, quote).takeIf { it >= 0 } ?: return
        change(array.getJSONObject(at))
        prefs.favoritesJson = array.toString()
    }

    /** Every collection name: those you created (even if empty) and those in use, in the order created. */
    fun collections(): List<String> {
        val used = favoriteInfo().values.flatMap { it.collections }
        return (prefs.collectionNames + used).distinct()
    }

    fun addCollection(name: String) {
        val n = name.trim()
        if (n.isNotEmpty() && n !in prefs.collectionNames) prefs.collectionNames = prefs.collectionNames + n
    }

    /** Removes a collection; its quotes stay in your favourites. */
    fun deleteCollection(name: String) {
        prefs.collectionNames = prefs.collectionNames - name
        val array = favoritesArray()
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val l = o.optJSONArray("lists") ?: continue
            val kept = (0 until l.length()).map { l.optString(it) }.filter { it != name }
            if (kept.isEmpty()) o.remove("lists") else o.put("lists", JSONArray(kept))
        }
        prefs.favoritesJson = array.toString()
    }

    /** The playlist's quotes: all favourites, or one collection's, in the order saved. */
    fun playlist(source: String = prefs.playlistSource): List<Quote> {
        val favs = favorites()
        if (source.isEmpty()) return favs
        val info = favoriteInfo()
        return favs.filter { q -> info[QuoteData.wordsKey(q.text)]?.collections?.contains(source) == true }
    }

    /** The quotes eligible for rotation, based on the categories the user turned on. */
    fun pool(): List<Quote> {
        if (prefs.favoritesOnly) playlist().takeIf { it.isNotEmpty() }?.let { return it }
        val enabled = prefs.enabledCategories
        val mine = if (Category.CUSTOM in enabled) custom() else emptyList()
        val all = mine + bundled().filter { q -> q.category?.let { it in enabled } == true && !HEAVY.containsMatchIn(q.text) }
        if (!prefs.tracedOnly) return all
        // Only lines traced to a source: your own lines stay, and so does everything if nothing would be left.
        return all.filter { Attribution.traced(Attribution.levelOf(appContext, it)) }.ifEmpty { all }
    }

    /** How many quotes a category holds, whether or not it is turned on. */
    fun count(category: Category): Int =
        if (category == Category.CUSTOM) custom().size else counts()[category] ?: 0

    /** The quote now showing; with [now], never waiting for the collection (see [favorites]). */
    fun current(now: Boolean = false): Quote? = prefs.currentText?.let { full(Quote(it, prefs.currentAuthor), now) }

    private fun history(): List<Quote> {
        val raw = prefs.historyJson ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                Quote(obj.getString("text"), obj.optString("author").ifBlank { null })
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    private fun saveHistory(quotes: List<Quote>) {
        val array = JSONArray()
        quotes.takeLast(HISTORY_SIZE).forEach { q ->
            array.put(
                JSONObject().apply {
                    put("text", q.text)
                    if (q.author != null) put("author", q.author)
                }
            )
        }
        prefs.historyJson = array.toString()
    }

    fun hasPrevious(): Boolean = history().isNotEmpty()

    /** Goes back to the quote shown before the current one, if there is one. */
    fun previous(): Quote? {
        val past = history()
        val last = past.lastOrNull() ?: return null
        saveHistory(past.dropLast(1))
        prefs.currentText = last.text
        prefs.currentAuthor = last.author
        QuoteWidgets.refresh(appContext)
        return full(last)
    }

    /**
     * Picks a random quote that hasn't been shown yet in this pass through the pool and stores it.
     * Once every quote in the pool has been shown, the pass starts over, so nothing repeats until
     * the whole pool has been seen (and never twice in a row). With repeats allowed, any quote but
     * the current one can come up.
     */
    fun advance(): Quote? {
        // A playlist played in order: the next saved quote after this one, back to the start after the last.
        if (prefs.favoritesOnly && prefs.playlistInOrder) {
            val list = playlist()
            if (list.isNotEmpty()) {
                val at = list.indexOfFirst { it.text == prefs.currentText }
                val next = list[(at + 1).mod(list.size)]
                current()?.let { saveHistory(history() + it) }
                prefs.currentText = next.text
                prefs.currentAuthor = next.author
                QuoteWidgets.refresh(appContext)
                return next
            }
        }
        val all = pool()
        // The mix: great ideas and myths can come up more often than their share of the pool.
        val pool = Wish.lean(QuoteData.mixedPick(all, prefs.ideasMix, prefs.mythsMix, kotlin.random.Random.nextFloat()), Wish.of(prefs))
        // Now and then Deep space asks for a line about stillness, for the figure who comes with it.
        val asked = SpaceTrip.wish(appContext, prefs, all)
        val pick = QuoteData.next(all, asked.ifEmpty { pool }, prefs.seen, prefs.currentText, prefs.currentAuthor, prefs.allowRepeats) ?: return null
        val next = pick.quote
        current()?.let { saveHistory(history() + it) }
        prefs.seen = pick.seen
        prefs.currentText = next.text
        prefs.currentAuthor = next.author
        QuoteWidgets.refresh(appContext)
        return next
    }

    /**
     * The next quote to read in Focus after [from], from the same collection and settings as Today's, without changing
     * what is on Today, the widgets or the lock screen. Ideas and tales are left out, and so are lines that never
     * arrive without their comment, unless the person has chosen to see only what they saved.
     */
    fun wander(from: Quote): Quote? {
        val all = pool().let { p -> if (prefs.favoritesOnly) p.filter { !it.explained && !it.isIdea }.ifEmpty { p } else p.filter { !it.explained && !it.isIdea && Readings.comment(appContext, it) == null }.ifEmpty { p } }
        if (all.none { it.text != from.text }) return null
        if (prefs.favoritesOnly && prefs.playlistInOrder) return all[(all.indexOfFirst { it.text == from.text } + 1).mod(all.size)]
        return QuoteData.next(all, Wish.lean(all, Wish.of(prefs)), prefs.seen, from.text, from.author, prefs.allowRepeats)?.quote
    }

    /** [quote] has been read in Focus, so it doesn't come round again until the rest have. */
    fun wandered(quote: Quote) { prefs.seen = prefs.seen + QuoteData.key(quote) }

    /** Makes [quote] the current quote (e.g. picked from the quote browser), keeping it in history. */
    fun show(quote: Quote): Quote {
        if (prefs.currentText == quote.text) return quote
        current()?.let { saveHistory(history() + it) }
        prefs.seen = prefs.seen + QuoteData.key(quote)
        prefs.currentText = quote.text
        prefs.currentAuthor = quote.author
        QuoteWidgets.refresh(appContext)
        return quote
    }

    companion object {
        /**
         * Lines about ending one's life. They are part of what these writers thought, so they stay on the writers' pages and in
         * search, but none ever arrives by itself: not on the lock screen, a widget, the daily quote or Today.
         */
        val HEAVY = Regex("\\b(suicid\\w*|kill(s|ed|ing)? (him|her|my|your|one|them|our|it)sel(f|ves)|(destroy|mutilate and destroy) (him|her|my|your|one)self|not to be born)\\b", RegexOption.IGNORE_CASE)

        /** For tests: called when something is about to read, or wait for, the collection. */
        internal var beforeReading: (() -> Unit)? = null

        private const val HISTORY_SIZE = 50

        @Volatile
        internal var bundledCache: List<Quote>? = null

        @Volatile
        internal var wordsIndex: Map<String, Quote>? = null

        @Volatile
        internal var countCache: Map<Category?, Int>? = null

        private val lock = Any()
    }
}
