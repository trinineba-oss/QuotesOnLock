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
    RETIREMENT("retirement", "Retirement"),
    FAREWELL("farewell", "Moving & farewell"),
    GET_WELL("getwell", "Get well"),
    SYMPATHY("sympathy", "In sympathy"),
    // The year's days, in calendar order.
    NEW_YEAR("newyear", "New Year"),
    CARNIVAL("carnival", "Carnival"),
    EID("eid", "Eid"),
    MOTHER("mother", "Mother's Day"),
    FATHER("father", "Father's Day"),
    DIVALI("divali", "Divali"),
    CHRISTMAS("christmas", "Christmas");

    companion object {
        fun fromKey(key: String?): Occasion? = entries.firstOrNull { it.key == key }
    }
}

/** A day of the year (New Year to Christmas), rather than something in someone's life. */
val Occasion.ofTheYear: Boolean get() = ordinal >= Occasion.NEW_YEAR.ordinal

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
        // Plain quotes only: a great idea can quote the same words, which would make a pick ambiguous.
        val keyed = quotes.filter { !it.isIdea }.map { QuoteData.wordsKey(it.text) to it }
        return picks
            .mapNotNull { (occasion, words) -> keyed.filter { it.first.contains(words) }.singleOrNull()?.let { occasion to it.second } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, list) -> list.distinct() }
    }

    /**
     * The occasion that falls on [date], if any, as kept in Trinidad and Tobago: New Year (31 December and 1 January),
     * Carnival Monday and Tuesday (48 and 47 days before Easter), Mother's Day (the second Sunday of May), Father's Day
     * (the third Sunday of June), Christmas (24 and 25 December), and Eid al-Fitr and Divali from [MOON_DAYS].
     */
    fun today(date: java.time.LocalDate): Occasion? {
        fun nthSunday(month: Int, n: Int) = java.time.LocalDate.of(date.year, month, 1)
            .with(java.time.temporal.TemporalAdjusters.dayOfWeekInMonth(n, java.time.DayOfWeek.SUNDAY))
        val easter = easter(date.year)
        return when {
            (date.monthValue == 12 && date.dayOfMonth == 31) || (date.monthValue == 1 && date.dayOfMonth == 1) -> Occasion.NEW_YEAR
            date == easter.minusDays(48) || date == easter.minusDays(47) -> Occasion.CARNIVAL
            date == nthSunday(5, 2) -> Occasion.MOTHER
            date == nthSunday(6, 3) -> Occasion.FATHER
            date.monthValue == 12 && (date.dayOfMonth == 24 || date.dayOfMonth == 25) -> Occasion.CHRISTMAS
            else -> MOON_DAYS[date.toString()]
        }
    }

    /**
     * Eid al-Fitr and Divali follow the moon, and Trinidad and Tobago fixes each year's day close to the time (Eid by
     * the sighting of the moon, Divali by a legal notice). These are the expected days; where the published calendars
     * differ by a day, both are listed, which is why the line says "Lines for Eid" rather than "It's Eid". Add each
     * new year's dates here once they are announced.
     */
    private val MOON_DAYS: Map<String, Occasion> = buildMap {
        listOf("2027-03-09", "2027-03-10", "2028-02-26", "2028-02-27", "2029-02-14", "2029-02-15", "2030-02-04", "2030-02-05")
            .forEach { put(it, Occasion.EID) }
        listOf("2026-11-08", "2026-11-09", "2027-10-28", "2027-10-29", "2028-10-17", "2029-11-04", "2029-11-05", "2030-10-25", "2030-10-26")
            .forEach { put(it, Occasion.DIVALI) }
    }

    /** Easter Sunday in the Gregorian calendar (the anonymous Gregorian algorithm). */
    fun easter(year: Int): java.time.LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return java.time.LocalDate.of(year, month, day)
    }

    /** What a sent picture or message says above the quote, from the name typed in (blank: nothing). */
    fun forLine(name: String?): String? = name?.trim()?.takeIf { it.isNotEmpty() }?.let { "For $it" }

    @Volatile private var cache: Map<Occasion, List<Quote>>? = null

    /** Every occasion's shelf, drawn from [quotes] (the bundled collection). */
    fun shelves(context: Context, quotes: List<Quote>): Map<Occasion, List<Quote>> = cache ?: synchronized(this) {
        cache ?: shelves(
            context.resources.openRawResource(R.raw.occasions).bufferedReader().useLines { parse(it) },
            quotes,
        ).also { cache = it }
    }
}

/** Today's date for the occasion pill; a render or test can set [override] to see a given day. */
object OccasionDay {
    @Volatile var override: java.time.LocalDate? = null
    fun date(): java.time.LocalDate = override ?: java.time.LocalDate.now()
}
