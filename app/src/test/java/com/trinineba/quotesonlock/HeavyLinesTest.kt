package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider

/** Lines about ending one's life never arrive by themselves. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HeavyLinesTest {
    private val repo = QuoteRepository(ApplicationProvider.getApplicationContext())

    @Test fun noneIsInTheRotation() {
        val pool = repo.pool()
        assertTrue(pool.size > 14_000)
        assertEquals(emptyList<String>(), pool.map { it.text }.filter { Regex("suicid|kill\\w* (your|him|my|our|one)sel|not to be born", RegexOption.IGNORE_CASE).containsMatchIn(it) })
        // still there for whoever looks for them, but for the two that made light of it
        assertTrue(repo.bundled().any { it.text.startsWith("But in the end one needs more courage to live") })
        assertFalse(repo.bundled().any { "bother of killing yourself" in it.text || "sure we can kill ourselves" in it.text })
    }

    @Test fun ordinaryLinesStay() {
        for (t in listOf("If we do not destroy ourselves, we will one day venture to the stars.", "Man is made or unmade by himself; in the armoury of thought he forges the weapons by which he destroys himself",
            "Believe that life is worth living, and your belief will help create the fact.", "The unexamined life is not worth living.", "What does not kill me makes me stronger."))
            assertFalse(t, QuoteRepository.HEAVY.containsMatchIn(t))
    }
}
