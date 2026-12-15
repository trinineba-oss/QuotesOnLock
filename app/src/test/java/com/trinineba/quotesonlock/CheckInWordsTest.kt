package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every check-in feeling leads to its own hand-picked lines. */
class CheckInWordsTest {
    @Test fun titlesFollowEachFeeling() {
        assertEquals("Words for when you feel anxious", CheckInWords.title(Feeling.ANXIOUS))
        assertEquals("Words for when it's all too much", CheckInWords.title(Feeling.OVERWHELMED))
        assertEquals("Words for when you can't sleep", CheckInWords.title(Feeling.SLEEP))
    }

    /** Each feeling has a set in comfort.txt, so the link always has somewhere to go. */
    @Test fun everyFeelingHasASet() {
        val keys = File("src/main/res/raw/comfort.txt").readLines().filter { '|' in it && !it.startsWith("#") }.map { it.substringBefore('|') }.toSet()
        Feeling.entries.forEach { assertTrue("${it.key} has no lines", it.key in keys) }
    }

    @Test fun theShownLineIsAShortQuote() {
        val short = Quote("Short and real.", "Someone")
        val long = Quote("x".repeat(260), "Someone")
        assertEquals(short, CheckInWords.pick(listOf(long, short), 7))
        assertEquals(null, CheckInWords.pick(listOf(long), 0))
    }
}
