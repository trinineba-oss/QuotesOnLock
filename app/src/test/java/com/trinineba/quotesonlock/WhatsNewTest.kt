package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsNewTest {
    private val notes = listOf(WhatsNew.Notes(410, listOf("Read aloud is here", "Hear any quote"), "features"))

    @Test fun theNewestNotesNotYetSeenAreShown() {
        val more = notes + WhatsNew.Notes(430, listOf("Evey in space"), "features")
        assertEquals(410L, WhatsNew.notesFor(410, seen = 409, notes)!!.build)
        assertEquals("a build that was skipped", 410L, WhatsNew.notesFor(415, seen = 409, notes)!!.build)
        assertEquals(430L, WhatsNew.notesFor(431, seen = 0, more)!!.build)
        assertEquals("not before its own build", 410L, WhatsNew.notesFor(429, seen = 0, more)!!.build)
        assertNull("dismissed", WhatsNew.notesFor(410, seen = 410, notes))
        assertNull(WhatsNew.notesFor(409, seen = 0, notes))
    }

    @Test fun aFreshInstallNeverSeesTheCard() {
        val seen = WhatsNew.seenBuild(stored = null, welcomeDone = false, current = 410)
        assertNull(WhatsNew.notesFor(410, seen, notes))
    }

    @Test fun aPersonWhoUpdatesSeesTheCardEvenWithoutAStoredBuild() {
        val seen = WhatsNew.seenBuild(stored = null, welcomeDone = true, current = 410)
        assertEquals(0L, seen)
        assertEquals(410L, WhatsNew.notesFor(410, seen, notes)!!.build)
    }

    @Test fun aStoredBuildWins() {
        assertEquals(409L, WhatsNew.seenBuild(stored = 409, welcomeDone = false, current = 410))
    }
}
