package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    private val notes = listOf(WhatsNew.Notes(410, listOf("Read aloud is here", "Hear any quote"), "features"))

    @Test fun aBuildWithNotesIsFoundByItsNumber() {
        assertEquals(410L, WhatsNew.notesFor(410, notes)!!.build)
        assertNull(WhatsNew.notesFor(411, notes))
    }

    @Test fun theCardShowsOnceForEachBuildWithNotes() {
        assertTrue("an update the person has not seen", WhatsNew.shows(410, seen = 409, hasNotes = true))
        assertFalse("dismissed for this build", WhatsNew.shows(410, seen = 410, hasNotes = true))
        assertFalse("a build with no notes", WhatsNew.shows(411, seen = 410, hasNotes = false))
    }

    @Test fun aFreshInstallNeverSeesTheCard() {
        val seen = WhatsNew.seenBuild(stored = null, welcomeDone = false, current = 410)
        assertFalse(WhatsNew.shows(410, seen, hasNotes = true))
    }

    @Test fun aPersonWhoUpdatesSeesTheCardEvenWithoutAStoredBuild() {
        val seen = WhatsNew.seenBuild(stored = null, welcomeDone = true, current = 410)
        assertEquals(0L, seen)
        assertTrue(WhatsNew.shows(410, seen, hasNotes = true))
    }

    @Test fun aStoredBuildWins() {
        assertEquals(409L, WhatsNew.seenBuild(stored = 409, welcomeDone = false, current = 410))
    }
}
