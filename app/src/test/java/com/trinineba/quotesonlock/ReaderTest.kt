package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The reader on Today: what it reads, how it picks the next quote, and the one quiet line. */
class ReaderTest {
    @Test fun threadsSurviveBeingSaved() {
        val threads = listOf(
            ReadingThread.All,
            ReadingThread.Saved(null),
            ReadingThread.Saved("Morning"),
            ReadingThread.Author("Rumi"),
            ReadingThread.Topic(Subject.entries.first()),
            ReadingThread.Mood(Feeling.ANXIOUS),
            ReadingThread.Special(Occasion.BIRTHDAY),
        )
        threads.forEach { assertEquals(it, ReadingThread.parse(it.key)) }
        assertEquals(ReadingThread.All, ReadingThread.parse(null))
        assertEquals(ReadingThread.All, ReadingThread.parse("feeling:nonsense"))
        assertEquals(ReadingThread.All, ReadingThread.parse("occasion:nonsense"))
    }

    @Test fun thePillSaysWhatYouAreReading() {
        assertEquals("All quotes", ReadingThread.All.label)
        assertEquals("Saved", ReadingThread.Saved(null).label)
        assertEquals("Rumi", ReadingThread.Author("Rumi").label)
        assertEquals("Anxious", ReadingThread.Mood(Feeling.ANXIOUS).label)
        assertEquals("Father's Day", ReadingThread.Special(Occasion.FATHER).label)
    }

    @Test fun theNextLineIsNewWhileThereAreNewOnes() {
        val lines = (1..5).map { Quote("Line $it", "Someone") }
        val recent = setOf("Line 1", "Line 2", "Line 3", "Line 4")
        repeat(20) { assertEquals("Line 5", Reader.pick(lines, recent, "Line 4", Random(it))!!.text) }
    }

    @Test fun aShortThreadStartsOverButNeverRepeatsTheLastLine() {
        val lines = (1..3).map { Quote("Line $it", "Someone") }
        val everything = lines.map { it.text }.toSet()
        repeat(20) { assertNotEquals("Line 2", Reader.pick(lines, everything, "Line 2", Random(it))!!.text) }
        assertEquals("Only", Reader.pick(listOf(Quote("Only", null)), setOf("Only"), "Only")!!.text)
        assertNull(Reader.pick(emptyList(), emptySet(), null))
    }

    @Test fun onlyOneLineAndTheMostImportantFirst() {
        assertEquals(Reader.Line.UPDATE, Reader.line(true, true, true, true, RitualKind.MORNING, true))
        assertEquals(Reader.Line.PAUSED, Reader.line(false, false, true, true, null, true))
        assertEquals(Reader.Line.TONIGHT, Reader.line(false, false, false, false, RitualKind.EVENING, true))
        assertEquals(Reader.Line.MORNING, Reader.line(false, false, false, false, RitualKind.MORNING, false))
        assertEquals(Reader.Line.MIDDAY, Reader.line(false, false, false, false, RitualKind.MIDDAY, false))
        assertNull(Reader.line(false, false, false, false, null, false))
    }

    @Test fun anotherPictureIsNeverTheOneShowing() {
        val showing = ThemeGroups.groups.first().second.first()
        repeat(30) { assertNotEquals(showing, ReaderPicture.another(showing, Random(it))) }
    }

    /** Today is the reader now: the old stack of cards under the quote doesn't come back by accident. */
    @Test fun todayIsTheReader() {
        val main = java.io.File("src/main/java/com/trinineba/quotesonlock/MainActivity.kt").readText()
        assertTrue(main.contains("if (page == Page.HOME) {\n            TodayReader("))
    }
}

class ReaderWakeTest {
    @org.junit.Test fun theThemeWakesOnEveryThirdQuoteNotEach() {
        org.junit.Assert.assertFalse(QuoteWake.due(1))
        org.junit.Assert.assertFalse(QuoteWake.due(2))
        org.junit.Assert.assertTrue(QuoteWake.due(3))
        org.junit.Assert.assertEquals(3, QuoteWake.EVERY)
    }
}
