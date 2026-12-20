package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Open the day, the midday pause and Close the day: their hours, their steps and the quiet marks they leave. */
class RitualsTest {
    @Test fun eachPartOfTheDayHasItsRitual() {
        assertEquals(RitualKind.MORNING, Rituals.forHour(5))
        assertEquals(RitualKind.MORNING, Rituals.forHour(10))
        assertEquals(RitualKind.MIDDAY, Rituals.forHour(11))
        assertEquals(RitualKind.MIDDAY, Rituals.forHour(14))
        assertNull(Rituals.forHour(15))
        assertEquals(RitualKind.EVENING, Rituals.forHour(19))
        assertEquals(RitualKind.EVENING, Rituals.forHour(23))
        assertEquals(RitualKind.EVENING, Rituals.forHour(1))
        assertNull(Rituals.forHour(4))
    }

    @Test fun anEveningAfterMidnightStillClosesTheDayBefore() {
        assertEquals(99L, Rituals.dayOf(RitualKind.EVENING, 100L, 1))
        assertEquals(100L, Rituals.dayOf(RitualKind.EVENING, 100L, 22))
        assertEquals(100L, Rituals.dayOf(RitualKind.MORNING, 100L, 1))
    }

    @Test fun defaultStepsAreTheShortOnes() {
        val morning = Rituals.parseSteps(null, RitualKind.MORNING).filter { it.second }.map { it.first }
        assertEquals(listOf(RitualStep.LINE, RitualStep.BREATHS, RitualStep.AFFIRM, RitualStep.INTENTION), morning)
        val evening = Rituals.parseSteps(null, RitualKind.EVENING).filter { it.second }.map { it.first }
        assertEquals(listOf(RitualStep.SOUND, RitualStep.LOOKBACK, RitualStep.NIGHT_AFFIRM, RitualStep.NIGHTLINE, RitualStep.SLEEP), evening)
    }

    @Test fun savedStepsKeepTheirOrderAndNewOnesJoin() {
        val steps = Rituals.parseSteps("intention:1,line:0,bogus:1,sound:1", RitualKind.MORNING)
        assertEquals(RitualStep.INTENTION, steps[0].first)
        assertEquals(RitualStep.LINE to false, steps[1])
        assertTrue("another ritual's steps are ignored", steps.none { it.first.kind != RitualKind.MORNING })
        assertEquals("every step is listed once", RitualStep.of(RitualKind.MORNING).size, steps.size)
        assertEquals(steps, Rituals.parseSteps(Rituals.encodeSteps(steps), RitualKind.MORNING))
    }

    @Test fun sleepIsAlwaysLast() {
        val steps = Rituals.parseSteps("sleep:1,sound:1,lookback:1", RitualKind.EVENING)
        assertEquals(RitualStep.SLEEP, steps.last().first)
        assertEquals(RitualStep.SOUND, steps.first().first)
    }

    @Test fun theDefaultMorningIsAboutFourMinutes() {
        val on = Rituals.parseSteps(null, RitualKind.MORNING).filter { it.second }.map { it.first }
        assertEquals(4, Rituals.minutes(on))
        assertTrue(Rituals.summary(RitualKind.MORNING, on).endsWith("about 4 min"))
        val evening = Rituals.parseSteps(null, RitualKind.EVENING).filter { it.second }.map { it.first }
        assertTrue(Rituals.summary(RitualKind.EVENING, evening).endsWith(", then sleep"))
    }

    @Test fun daysAreMarkedOnceAndKeptInOrder() {
        assertEquals("5", Rituals.addDay(null, 5))
        assertEquals("3,5", Rituals.addDay("5", 3))
        assertEquals("3,5", Rituals.addDay("3,5", 5))
        assertEquals("only the most recent are kept", "4,5", Rituals.addDay("1,2,3,4", 5, keep = 2))
    }

    @Test fun nudgesAreOffUntilChosenAndReadAsTimes() {
        assertEquals("9:30 pm", Rituals.clock(21 * 60 + 30))
        assertEquals("7:00 am", Rituals.clock(7 * 60))
        assertEquals("12:00 pm", Rituals.clock(12 * 60))
        assertFalse(Rituals.nudgeOptions(RitualKind.EVENING).isEmpty())
    }

    @Test fun anAnniversaryComesOnceAYearAndNeverCountsDays() {
        val first = java.time.LocalDate.of(2026, 10, 28).toEpochDay()
        assertEquals(0, Rituals.yearsOn(first, first))
        assertEquals(0, Rituals.yearsOn(first, first + 100))
        assertEquals(1, Rituals.yearsOn(first, java.time.LocalDate.of(2027, 10, 28).toEpochDay()))
        assertEquals(3, Rituals.yearsOn(first, java.time.LocalDate.of(2029, 10, 28).toEpochDay()))
        assertNull(Rituals.anniversaryLine(RitualKind.MORNING, 0))
        assertEquals("A year ago today you first opened the day here.", Rituals.anniversaryLine(RitualKind.MORNING, 1))
        assertEquals("Two years ago today you first closed the day here.", Rituals.anniversaryLine(RitualKind.EVENING, 2))
    }

    @Test fun sundayGathersTheWeeksIntentionsAndGoodThings() {
        val now = 1_000_000_000_000L
        val h = 3600_000L
        fun note(ago: Long, title: String, body: String) = Note(now - ago, title, body, emptyList(), false, now - ago, Note.KIND_REFLECTION, null)
        val notes = listOf(
            note(200 * h, "What matters today?", "Too old"),
            note(100 * h, "What matters today?", "Finish the report"),
            note(90 * h, Rituals.CLOSING, "One good thing from today\nThe walk home\n\nWhat would I do differently tomorrow?\nSleep earlier"),
            note(50 * h, "What matters this afternoon?", "One thing at a time"),
            note(10 * h, "Where does this show up in your life right now?", "Not an intention"),
        )
        val (intentions, good) = Rituals.week(notes, now)
        assertEquals(listOf("Finish the report", "One thing at a time"), intentions)
        assertEquals(listOf("The walk home"), good)
        assertTrue(Rituals.isSunday(java.time.LocalDate.of(2027, 1, 3).toEpochDay()))
        assertFalse(Rituals.isSunday(java.time.LocalDate.of(2027, 1, 4).toEpochDay()))
    }

    @Test fun theShortcutAlwaysFindsARitual() {
        assertEquals(RitualKind.MORNING, Rituals.now(7))
        assertEquals(RitualKind.MIDDAY, Rituals.now(16))
        assertEquals(RitualKind.EVENING, Rituals.now(4))
    }

    @Test fun holidaysAreTheYearsDaysOnly() {
        assertEquals(Occasion.DIVALI, Rituals.holiday(java.time.LocalDate.of(2027, 10, 28)))
        assertNull(Rituals.holiday(java.time.LocalDate.of(2027, 10, 1)))
        Occasion.entries.filter { it.ofTheYear }.forEach { assertTrue(Rituals.greeting(it) != null) }
    }
}
