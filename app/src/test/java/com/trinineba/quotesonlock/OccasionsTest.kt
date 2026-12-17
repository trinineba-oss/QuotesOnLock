package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The occasion shelves: every pick finds exactly one quote, and every occasion has enough to choose from. */
class OccasionsTest {
    private fun raw(name: String) = File("src/main/res/raw/$name")
    private val quotes by lazy { raw("quotes.txt").useLines { QuoteData.parseQuotes(it) } }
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
        val shelves = Occasions.shelves(picks, quotes)
        Occasion.entries.forEach { occasion ->
            val shelf = shelves[occasion].orEmpty()
            assertTrue("${occasion.label}: only ${shelf.size} quotes", shelf.size >= 12)
            assertEquals("${occasion.label}: a quote twice", shelf.size, picks.count { it.first == occasion })
        }
    }

    @Test fun noDoubtfulLineOnAShelf() {
        val notes = raw("attribution.txt").useLines { Attribution.parse(it) }
        Occasions.shelves(picks, quotes).values.flatten().forEach { q ->
            assertTrue("doubtful attribution on an occasion shelf: ${q.text.take(50)}", notes[Attribution.key(q.text)]?.doubtful != true)
        }
    }
}
