package com.trinineba.quotesonlock

import android.app.WallpaperColors
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The quote and the clock keep out of each picture's way. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class WallpaperPlaceTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun quoteStaysBelowTheClockAndAboveTheFoot() = AppTheme.entries.forEach {
        assertTrue("${it.name} ${WallpaperPlace.quoteSpot(it)}", WallpaperPlace.quoteSpot(it) in 0.35f..0.84f)
        assertTrue(it.name, WallpaperPlace.clockShade(it) in 0f..0.4f)
    }

    @Test
    fun picturesWithWordsLeaveTheQuoteOffUntilAsked() {
        val prefs = QuotePrefs(context)
        assertTrue(prefs.showsQuoteOn(AppTheme.WHALE))
        assertFalse(prefs.showsQuoteOn(AppTheme.WORDS))
        prefs.wallpaperQuoteOnWords = true
        assertTrue(prefs.showsQuoteOn(AppTheme.WORDS))
        prefs.wallpaperShowQuote = false
        assertFalse(prefs.showsQuoteOn(AppTheme.WORDS))
        assertFalse(prefs.showsQuoteOn(AppTheme.WHALE))
    }

    @Test
    fun palePicturesAskForADarkClockAndDarkOnesForALightClock() {
        val prefs = QuotePrefs(context)
        val engine = Robolectric.setupService(QuoteWallpaperService::class.java).onCreateEngine()!!
        listOf(AppTheme.BOOK to true, AppTheme.BUTTERFLY to true, AppTheme.MORNING to true, AppTheme.WHALE to false, AppTheme.RAIN to false).forEach { (theme, dark) ->
            prefs.theme = theme
            val hints = engine.onComputeColors()!!.colorHints
            assertEquals(theme.name, dark, hints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0)
        }
    }
}
