package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTest {
    @Test fun theBreathOpensOnlyTheFirstFocusOfTheDay() {
        assertEquals(FocusOpening.BREATH, Focus.opening(allowed = true, lastBreath = -1, today = 20000))
        assertEquals(FocusOpening.LIFT, Focus.opening(allowed = true, lastBreath = 20000, today = 20000))
        assertEquals(FocusOpening.BREATH, Focus.opening(allowed = true, lastBreath = 20000, today = 20001))
        assertEquals("nothing moves with animations off", FocusOpening.PLAIN, Focus.opening(allowed = false, lastBreath = -1, today = 20000))
    }

    @Test fun everyOpeningStartsOnTodayAndEndsOnThePage() = FocusOpening.entries.forEach { o ->
        assertEquals(1f, Focus.pageAt(o, 0f), 0f)
        assertEquals(0f, Focus.pageAt(o, o.seconds), 0f)
        assertEquals(0f, Focus.bylineAt(o, 0f), 0f)
        assertEquals(1f, Focus.bylineAt(o, o.seconds), 0f)
    }

    @Test fun theWordsCanBeReadInEveryTheme() = AppTheme.entries.forEach { t ->
        val (ground, ink, accent) = Focus.colours(t) ?: return@forEach
        assertEquals("$t: the page is solid", 1f, ground.alpha, 0f)
        assertTrue("$t: quote ${Focus.contrast(ink, ground)}", Focus.contrast(ink, ground) >= 4.5f)
        assertTrue("$t: author ${Focus.contrast(accent, ground)}", Focus.contrast(accent, ground) >= 4.5f)
    }

    @Test fun aSwipeDownGoesBackThroughWhatWasRead() {
        fun q(s: String) = Quote(s, null)
        FocusWalk.begin(q("a"))
        assertFalse(FocusWalk.hasBack)
        assertNull(FocusWalk.back())
        assertEquals("b", FocusWalk.forward { q("b") }?.text)
        assertEquals("c", FocusWalk.forward { q("c") }?.text)
        assertEquals("b", FocusWalk.back()?.text)
        assertEquals("a", FocusWalk.back()?.text)
        assertEquals("forward again is the same quote, not a new one", "b", FocusWalk.forward { q("x") }?.text)
        assertEquals("c", FocusWalk.forward { q("x") }?.text)
        assertNull("nothing left to read", FocusWalk.forward { null })
        assertEquals("c", FocusWalk.here?.text)
        repeat(500) { i -> FocusWalk.forward { q("n$i") } }
        assertEquals("n499", FocusWalk.here?.text)
        assertEquals("n498", FocusWalk.back()?.text)
    }
}
