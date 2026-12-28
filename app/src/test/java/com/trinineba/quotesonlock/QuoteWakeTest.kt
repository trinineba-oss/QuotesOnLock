package com.trinineba.quotesonlock

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuoteWakeTest {
    private fun prefs() = QuotePrefs(ApplicationProvider.getApplicationContext())

    @Test fun theThemeWakesOnEveryThirdNewQuote() {
        // Opened afresh each time: the count carries on from one visit to the next.
        assertEquals(listOf(false, false, true, false, false, true, false), List(7) { QuoteWake.counts(prefs(), "app") })
    }

    @Test fun theWallpaperKeepsItsOwnCount() {
        repeat(2) { QuoteWake.counts(prefs(), "app") }
        assertEquals(false, QuoteWake.counts(prefs(), "wallpaper"))
        assertEquals(true, QuoteWake.counts(prefs(), "app"))
    }
}
