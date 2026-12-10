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
