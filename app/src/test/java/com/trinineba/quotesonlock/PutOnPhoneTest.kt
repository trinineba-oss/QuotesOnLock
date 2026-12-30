package com.trinineba.quotesonlock

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Today's quote and its picture as the phone's wallpaper: the lock screen, the home screen, or both. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-mdpi")
class PutOnPhoneTest {
    @get:Rule val rule = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs = QuotePrefs(context)
    private val wm = WallpaperManager.getInstance(context)
    private val quote = Quote("Our strength grows out of our weakness.", "Ralph Waldo Emerson, Essays: First Series")

    @Before fun fresh() {
        runCatching { WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        DailyPicture.load(prefs); SpaceTrip.forget()
    }
    @After fun back() { shadowOf(wm).setIsSetWallpaperAllowed(true); DailyPicture.turnOff(context); SpaceTrip.forget() }

    private fun on(which: Int): Bitmap? = shadowOf(wm).getBitmap(which)
    private val lock get() = on(WallpaperManager.FLAG_LOCK)
    private val home get() = on(WallpaperManager.FLAG_SYSTEM)
    private fun differs(a: Bitmap, b: Bitmap): Boolean = (0 until a.height step 5).any { y -> (0 until a.width step 5).any { x -> a.getPixel(x, y) != b.getPixel(x, y) } }

    @Test fun eachScreenAlone() {
        assertTrue(PutOnPhone.put(context, quote, AppTheme.STARRY, lock = true, home = false, wordsAtHome = true))
        assertNotNull(lock); assertNull(home)
        assertTrue(PutOnPhone.put(context, quote, AppTheme.STARRY, lock = false, home = true, wordsAtHome = false))
        assertEquals(DailyPicture.screen(context), home!!.width to home!!.height)
    }

    @Test fun theQuoteCanBeLeftOffTheHomeScreen() {
        fun paint(q: Quote?) = PutOnPhone.paint(context, q, AppTheme.STARRY, prefs, 180, 390, PutOnPhone.HOME_SPOT)
        assertTrue(differs(paint(quote), paint(null))); assertFalse(differs(paint(null), paint(null)))
    }

    @Test fun itDoesNotStartTheMorningPictures() {
        PutOnPhone.put(context, quote, AppTheme.STARRY, lock = true, home = true, wordsAtHome = true)
        assertEquals(DailyPicture.State.OFF, DailyPicture.stored(prefs))
    }

    @Test fun theMorningPicturesGoOnTheDayAfter() {
        DailyPicture.turnOn(context, AppTheme.EVEY, quote)
        PutOnPhone.put(context, quote, AppTheme.STARRY, lock = true, home = false, wordsAtHome = true)
        assertEquals(AppTheme.STARRY, DailyPicture.today(prefs)!!.first)
        DailyPicture.morning(context); assertEquals("not again today", AppTheme.STARRY, DailyPicture.today(prefs)!!.first)
        prefs.raw.edit().putString("picture_day", "2000-01-01").commit(); DailyPicture.morning(context)
        assertEquals(DailyPicture.State.ON, DailyPicture.stored(prefs)); assertFalse(DailyPicture.today(prefs)!!.first == AppTheme.STARRY)
    }

    @Test fun aPhoneThatRefuses() {
        shadowOf(wm).setIsSetWallpaperAllowed(false)
        assertFalse(PutOnPhone.put(context, quote, AppTheme.STARRY, lock = true, home = false, wordsAtHome = true))
        assertFalse(PutOnPhone.put(context, quote, AppTheme.STARRY, lock = false, home = true, wordsAtHome = true))
    }

    @Test fun deepSpaceKeepsTheNebulaInView() {
        prefs.theme = AppTheme.SPACE; SpaceTrip.load(prefs)
        fun paint(step: Int): Bitmap { SpaceTrip.leg.value = SpaceTrip.Leg(step.toFloat(), step, 0L); return PutOnPhone.paint(context, null, AppTheme.SPACE, prefs, 180, 390, .6f) }
        assertNotNull(SpaceTrip.sight(2)); assertTrue(differs(paint(1), paint(2)))
        assertFalse("left as it was", SpaceArt.waits)
    }

    @Test fun aLongQuoteStaysOnTheScreen() {
        val long = Quote("Begin the morning by saying to thyself, I shall meet with the busybody, the ungrateful, arrogant, deceitful, envious, unsocial. ".repeat(3).trim(), "Marcus Aurelius")
        fun paint(q: Quote?) = DailyPicture.render(context, q, AppTheme.STARRY, prefs, 360, 780, .6f)
        val a = paint(null); val b = paint(long)
        fun changed(y: Int) = (0 until 360).any { a.getPixel(it, y) != b.getPixel(it, y) }
        assertTrue(changed(468)); assertFalse("clear of the clock", changed(150)); assertFalse(changed(775))
    }

    @Test fun theSheetSaysWhatItWillDo() {
        var closed = false; var cardOff = false
        rule.setContent { PutOnPhoneSheet(quote, AppTheme.STARRY, prefs, cardOn = true, onCardOff = { cardOff = true }) { closed = true } }
        rule.onNodeWithText("Set on your lock screen").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("The quote on the home screen too").fetchSemanticsNodes().size)
        rule.onNodeWithText("Turn the card off").performScrollTo().performClick(); assertTrue(cardOff)
        rule.onNodeWithText("Home screen").performScrollTo().performClick(); rule.onNodeWithText("Set on both screens").assertIsEnabled()
        rule.onNodeWithText("The quote on the home screen too").assertExists()
        rule.onNodeWithText("Lock screen").performScrollTo().performClick(); rule.onNodeWithText("Set on your home screen").assertIsEnabled()
        rule.onNodeWithText("Home screen").performScrollTo().performClick(); rule.onNodeWithText("Choose a screen").assertIsNotEnabled()
        rule.onNodeWithText("Lock screen").performScrollTo().performClick()
        rule.onNodeWithText("Set on your lock screen").performScrollTo().performClick()
        rule.waitUntil(30_000) { shadowOf(android.os.Looper.getMainLooper()).idle(); closed }
        assertNotNull(lock); assertNull(home)
    }
}
