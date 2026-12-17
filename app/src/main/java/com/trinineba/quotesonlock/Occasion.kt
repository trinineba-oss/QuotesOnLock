package com.trinineba.quotesonlock

import android.content.Context

/**
 * Special occasions, each with a hand-picked shelf of quotes from the main collection (res/raw/occasions.txt),
 * for reading on the day or sending to someone. A quote may sit on more than one shelf.
 */
enum class Occasion(val key: String, val label: String) {
    BIRTHDAY("birthday", "Birthday"),
    WEDDING("wedding", "Wedding & anniversary"),
    BABY("baby", "New baby"),
    GRADUATION("graduation", "Graduation & new beginnings"),
    NEW_YEAR("newyear", "New Year"),
    RETIREMENT("retirement", "Retirement"),
    FAREWELL("farewell", "Moving & farewell"),
    GET_WELL("getwell", "Get well"),
    MOTHER("mother", "Mother's Day"),
    FATHER("father", "Father's Day");

    companion object {
        fun fromKey(key: String?): Occasion? = entries.firstOrNull { it.key == key }
    }
}

object Occasions {
    /** Each line is `occasion|words`, where the words are a run of a quote's text (matched by [QuoteData.wordsKey]). */
    fun parse(lines: Sequence<String>): List<Pair<Occasion, String>> = lines
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { line ->
            val occasion = Occasion.fromKey(line.substringBefore('|').trim()) ?: return@mapNotNull null
            val words = QuoteData.wordsKey(line.substringAfter('|'))
            if (words.isEmpty()) null else occasion to words
        }
        .toList()

    /** The quotes on each shelf, in the file's order. A pick that finds no quote, or more than one, is left out. */
    fun shelves(picks: List<Pair<Occasion, String>>, quotes: List<Quote>): Map<Occasion, List<Quote>> {
        val keyed = quotes.map { QuoteData.wordsKey(it.text) to it }
        return picks
            .mapNotNull { (occasion, words) -> keyed.filter { it.first.contains(words) }.singleOrNull()?.let { occasion to it.second } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, list) -> list.distinct() }
    }

    @Volatile private var cache: Map<Occasion, List<Quote>>? = null

    /** Every occasion's shelf, drawn from [quotes] (the bundled collection). */
    fun shelves(context: Context, quotes: List<Quote>): Map<Occasion, List<Quote>> = cache ?: synchronized(this) {
        cache ?: shelves(
            context.resources.openRawResource(R.raw.occasions).bufferedReader().useLines { parse(it) },
            quotes,
        ).also { cache = it }
    }
}
