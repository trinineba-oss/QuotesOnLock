package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The occasion shelves: every pick finds exactly one quote, and every occasion has enough to choose from. */
class OccasionsTest {
    private fun raw(name: String) = File("src/main/res/raw/$name")
    private val quotes by lazy { raw("quotes.txt").useLines { QuoteData.parseQuotes(it) } }
    /** What the app's collection holds: the quotes and the great ideas, which can quote the same words. */
    private val collection by lazy { quotes + raw("ideas.txt").useLines { QuoteData.parseIdeas(it) } }
    private val lines by lazy { raw("occasions.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") } }
    private val picks by lazy { raw("occasions.txt").useLines { Occasions.parse(it) } }

    @Test fun everyLineNamesAnOccasion() {
        assertEquals("lines with an unknown occasion", lines.size, picks.size)
    }

    @Test fun everyPickFindsExactlyOneQuote() {
        val keys = quotes.map { QuoteData.wordsKey(it.text) }
        picks.forEach { (occasion, words) ->
            val found = keys.count { it.contains(words) }
            assertEquals("${occasion.key}: '${words.take(50)}' matches $found quotes", 1, found)
        }
    }

    @Test fun everyOccasionHasAShelf() {
        val shelves = Occasions.shelves(picks, collection)
        Occasion.entries.forEach { occasion ->
            val shelf = shelves[occasion].orEmpty()
            assertTrue("${occasion.label}: only ${shelf.size} quotes", shelf.size >= 12)
            assertEquals("${occasion.label}: a quote twice", shelf.size, picks.count { it.first == occasion })
        }
    }

    @Test fun noDoubtfulLineOnAShelf() {
        val notes = raw("attribution.txt").useLines { Attribution.parse(it) }
        Occasions.shelves(picks, collection).values.flatten().forEach { q ->
            assertTrue("doubtful attribution on an occasion shelf: ${q.text.take(50)}", notes[Attribution.key(q.text)]?.doubtful != true)
        }
    }

    @Test fun theDayItself() {
        fun on(d: String) = Occasions.today(java.time.LocalDate.parse(d))
        assertEquals(Occasion.NEW_YEAR, on("2026-12-31"))
        assertEquals(Occasion.NEW_YEAR, on("2027-01-01"))
        assertEquals(Occasion.MOTHER, on("2027-05-09"))
        assertEquals(Occasion.FATHER, on("2027-06-20"))
        assertEquals(Occasion.FATHER, on("2026-06-21"))
        assertEquals(null, on("2027-05-16"))
        assertEquals(null, on("2027-01-02"))
        assertEquals(Occasion.CHRISTMAS, on("2026-12-24"))
        assertEquals(Occasion.CHRISTMAS, on("2026-12-25"))
        assertEquals(null, on("2026-12-26"))
        // Carnival Monday and Tuesday: 8 and 9 February 2027 (Easter is 28 March), 28 and 29 February 2028.
        assertEquals(Occasion.CARNIVAL, on("2027-02-08"))
        assertEquals(Occasion.CARNIVAL, on("2027-02-09"))
        assertEquals(null, on("2027-02-10"))
        assertEquals(Occasion.CARNIVAL, on("2028-02-29"))
        assertEquals(Occasion.EID, on("2027-03-09"))
        assertEquals(Occasion.DIVALI, on("2027-10-29"))
    }

    @Test fun easterIsRight() {
        listOf("2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2028-04-16", "2029-04-01", "2030-04-21")
            .forEach { assertEquals(java.time.LocalDate.parse(it), Occasions.easter(it.take(4).toInt())) }
    }

    @Test fun theNameLine() {
        assertEquals("For Maya", Occasions.forLine("  Maya "))
        assertEquals(null, Occasions.forLine("   "))
        assertEquals(null, Occasions.forLine(null))
    }
}
