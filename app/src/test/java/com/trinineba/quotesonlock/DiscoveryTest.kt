package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** One new thing on Today, and Simple mode's time-of-day line. */
class DiscoveryTest {
    private fun usage(
        day: Long = 100, hour: Int = 14, firstDay: Long = 90, saved: Int = 0, playlistOn: Boolean = false,
        mornings: Int = 0, evenings: Int = 0, morningDone: Boolean = false, eveningDone: Boolean = false,
        lessonsSeen: Int = 1, birthday: Pair<String, String>? = null, simple: Boolean = true,
    ) = Usage(day, hour, firstDay, saved, playlistOn, mornings, evenings, morningDone, eveningDone, lessonsSeen, birthday, simple)

    @Test fun nothingOnTheFirstDay() {
        assertNull(Discovery.choose(usage(day = 90, saved = 5), emptySet(), null))
    }

    @Test fun threeSavesOfferTheLockScreenPlaylist() {
        assertNull(Discovery.choose(usage(saved = 2), emptySet(), null))
        assertEquals("lockplaylist", Discovery.choose(usage(saved = 3), emptySet(), null)?.key)
        assertNull(Discovery.choose(usage(saved = 3, playlistOn = true), emptySet(), null))
    }

    @Test fun eachCardIsOfferedOnce() {
        val u = usage(saved = 3, birthday = "Emily Dickinson" to "1830")
        assertEquals("authorpage", Discovery.choose(u, setOf("lockplaylist"), null)?.key)
    }

    @Test fun onlyOneADay() {
        val u = usage(saved = 3, birthday = "Emily Dickinson" to "1830")
        // Chosen this morning: it stays all day.
        assertEquals("authorpage", Discovery.choose(u, emptySet(), 100L to "authorpage")?.key)
        // Answered today: nothing else until tomorrow.
        assertNull(Discovery.choose(u, setOf("lockplaylist"), 100L to "lockplaylist"))
        assertEquals("authorpage", Discovery.choose(u.copyDay(101), setOf("lockplaylist"), 100L to "lockplaylist")?.key)
    }

    @Test fun ritualsAreOfferedAtTheirHourAndOnlyInSimple() {
        assertEquals("closeday", Discovery.choose(usage(hour = 21, evenings = 3), emptySet(), null)?.key)
        assertNull(Discovery.choose(usage(hour = 14, evenings = 3), emptySet(), null))
        assertNull(Discovery.choose(usage(hour = 21, evenings = 3, simple = false), emptySet(), null))
        assertNull(Discovery.choose(usage(hour = 21, evenings = 3, eveningDone = true), emptySet(), null))
        assertEquals("openday", Discovery.choose(usage(hour = 7, mornings = 3), emptySet(), null)?.key)
    }

    @Test fun aWeekInOffersTodaysLesson() {
        assertNull(Discovery.choose(usage(day = 95, lessonsSeen = 0), emptySet(), null))
        assertEquals("lesson", Discovery.choose(usage(day = 97, lessonsSeen = 0), emptySet(), null)?.key)
    }

    @Test fun theLineChangesWithTheTimeOfDay() {
        assertEquals("affirm", Discovery.slot(7))
        assertEquals("onthisday", Discovery.slot(15))
        assertNull(Discovery.slot(22))
        assertNull(Discovery.slot(2))
    }

    private fun Usage.copyDay(d: Long) = Usage(d, hour, firstDay, saved, playlistOn, mornings, evenings, morningDone, eveningDone, lessonsSeen, birthday, simple)
}

/** Things to try in search, and how long a reading path takes. */
class ExploreTest {
    @Test fun eveningsOfferSleepFirst() {
        assertEquals(setOf("Sleep", "Close the day"), Explore.pick(emptySet(), 22, simple = true).take(2).map { it.title }.toSet())
        assertEquals("Sleep", Explore.pick(emptySet(), 22, simple = false).first().title)
        assertEquals("Open the day", Explore.pick(emptySet(), 7, simple = true).first().title)
    }

    @Test fun somethingOpenedFromAnywhereDropsOff() {
        val opened = setOf("tool:sleephub", "tool:ritual:evening", "tool:affirm:today")
        val evening = Explore.pick(opened, 22, simple = false, n = 20).map { it.route }
        org.junit.Assert.assertFalse("tool:sleephub" in evening)
        org.junit.Assert.assertFalse("tool:affirm" in evening)
        // Morning-only things never show in the evening.
        org.junit.Assert.assertFalse("tool:ritual:morning" in evening)
    }

    @Test fun simplePutsWhatItsPagesDontShowFirst() {
        val afternoon = Explore.pick(emptySet(), 14, simple = true, n = 20)
        org.junit.Assert.assertTrue(afternoon.takeWhile { !it.inSimple }.size >= 8)
        org.junit.Assert.assertTrue(afternoon.takeLast(2).all { it.inSimple })
    }

    @Test fun whenEverythingIsOpenedTheSectionGoes() {
        assertEquals(emptyList<TryThing>(), Explore.pick(Explore.all.map { it.route }.toSet(), 14, simple = true))
    }

    @Test fun wordsChangeWithTheDayAndSeason() {
        org.junit.Assert.assertTrue("can't sleep" in Explore.words(23, 5))
        org.junit.Assert.assertTrue("winter" in Explore.words(9, 11))
        org.junit.Assert.assertTrue("summer" in Explore.words(9, 6))
    }

    @Test fun aPathSaysHowLongItTakes() {
        val p = ReadingPath("t", "s", 0, listOf(PathStep(true, "a", "b", "one two three"), PathStep(false, "c", "d", "four five")))
        assertEquals(1, p.minutes)
        val long = ReadingPath("t", "s", 0, List(8) { PathStep(true, "a", "b", "word ".repeat(50)) })
        assertEquals(8, long.minutes)
        assertEquals(4, long.minutesFrom(4))
    }
}
