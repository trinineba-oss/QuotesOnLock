package com.trinineba.quotesonlock

import android.app.WallpaperManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The five screens of the welcome, tapped through, to each of its endings. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-mdpi")
class WelcomeFlowTest {
    @get:Rule(order = 0) val notices = StateNotices()
    @get:Rule(order = 1) val rule = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs = QuotePrefs(context)
    private var card by mutableStateOf(false)
    private var allowed = true
    private var picture: AppTheme? = null
    private var line: Quote? = null
    private var done: Boolean? = null

    @Before fun fresh() {
        runCatching { WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        SketchArt.attach(context); DailyPicture.load(prefs)
    }

    @After fun back() { DailyPicture.turnOff(context); RuntimeEnvironment.setFontScale(1f) }

    private fun openNews() {
        prefs.welcomeDone = true
        rule.setContent {
            WelcomeFlow(
                prefs, QuoteRepository(context, prefs).bundled(), false, card, rememberCoroutineScope(),
                { picture = it }, { line = it }, { card = it && allowed }, { done = it }, news = true, now = Quote("My own line for today.", "Me"),
            )
        }
        see("There's more"); see("Everything you saved is where you left it.")
    }

    private fun open() = rule.setContent {
        WelcomeFlow(
            prefs, QuoteRepository(context, prefs).bundled(), false, card, rememberCoroutineScope(),
            { picture = it }, { line = it }, { card = it && allowed }, { done = it },
        )
    }

    private fun tap(text: String) = rule.onNodeWithText(text).performClick()
    private fun see(text: String) {
        rule.waitUntil(20_000) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun lock() = shadowOf(WallpaperManager.getInstance(context)).getBitmap(WallpaperManager.FLAG_LOCK)

    /** To the fourth screen, wishing for courage, with Evey as the picture. */
    private fun toTheLock() {
        open(); tap("Begin")
        tap("Courage"); rule.onNodeWithText("Courage").assertIsOn(); tap("Continue")
        rule.onNodeWithContentDescription(Wish.COURAGE.first[0], substring = true).assertIsDisplayed()
        tap("Another line")
        rule.onNodeWithContentDescription(Wish.COURAGE.first[1], substring = true).assertIsDisplayed()
        rule.onNodeWithContentDescription(AppTheme.EVEY.label).performClick()
        tap("I like this one"); see("Wake up to it")
    }

    @Test fun thePictureComesFirst() {
        toTheLock(); tap("Put it on my lock screen"); see("Press the power button")
        assertNotNull(lock()); assertEquals(DailyPicture.State.ON, DailyPicture.state.value)
        assertEquals(AppTheme.EVEY, DailyPicture.today(prefs)!!.first); assertEquals(Wish.COURAGE.first[1], DailyPicture.today(prefs)!!.second.text)
        assertEquals(AppTheme.EVEY, picture); assertEquals(Wish.COURAGE.first[1], line!!.text)
        assertEquals(setOf(Wish.COURAGE), Wish.of(prefs)); assertTrue(!card)
        tap("Read today's line"); assertEquals(false, done)
    }

    /** The words are painted into the picture away from the main thread, and then have to arrive. */
    @Test fun theLineAppearsInThePicture() {
        lateinit var view: android.view.View
        rule.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            PictureOf(AppTheme.EVEY, QuoteRepository(context, prefs).bundled().first { it.text == Wish.WORDS.first[0] }, prefs, 360, 780, .4f)
        }
        fun ink(): Int {
            val b = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            rule.runOnIdle { view.draw(android.graphics.Canvas(b)) }
            // pale letters on the brown wall
            return (290 until 340).sumOf { y -> (40 until 320).count { x -> android.graphics.Color.blue(b.getPixel(x * view.width / 360, y * view.height / 780)) > 190 } }
        }
        rule.waitUntil(20_000) { ink() > 300 }
    }

    @Test fun theCardInstead() {
        toTheLock(); rule.onNodeWithText("Only a small card").performScrollTo().performClick(); tap("Put it on my lock screen"); see("changes through the day")
        assertTrue(card); assertNull(lock()); assertEquals(DailyPicture.State.OFF, DailyPicture.state.value)
        tap("Show me around first"); assertEquals(true, done)
    }

    @Test fun theCardWithoutPermissionSaysSo() {
        allowed = false; toTheLock(); rule.onNodeWithText("Only a small card").performScrollTo().performClick(); tap("Put it on my lock screen"); see("Not there yet.")
    }

    @Test fun notNowTouchesNothing() {
        toTheLock(); tap("Not now")
        assertEquals(false, done); assertNull(lock()); assertTrue(!card); assertEquals(Wish.COURAGE.first[1], line!!.text)
    }

    @Test fun aPhoneThatRefuses() {
        shadowOf(WallpaperManager.getInstance(context)).setIsSetWallpaperAllowed(false)
        toTheLock(); tap("Put it on my lock screen"); see("It didn't let the app")
        shadowOf(WallpaperManager.getInstance(context)).setIsSetWallpaperAllowed(true)
    }

    @Test fun seeingItAgainKeepsTheCard() {
        card = true; toTheLock(); tap("Put it on my lock screen"); see("changes through the day")
        assertTrue(card); assertNull(lock())
    }

    @Test fun thePictureTakesOverFromTheCardOnlyOnceItIsThere() {
        card = true
        shadowOf(WallpaperManager.getInstance(context)).setIsSetWallpaperAllowed(false)
        toTheLock(); rule.onNodeWithText("A new picture each morning").performScrollTo().performClick(); tap("Put it on my lock screen"); see("It didn't let the app")
        assertTrue(card)
        shadowOf(WallpaperManager.getInstance(context)).setIsSetWallpaperAllowed(true)
    }

    @Test fun thePictureInsteadOfTheCard() {
        card = true
        toTheLock(); rule.onNodeWithText("A new picture each morning").performScrollTo().performClick(); tap("Put it on my lock screen"); see("Press the power button")
        assertNotNull(lock()); rule.runOnIdle { assertTrue(!card) }
    }

    @Test fun someoneBackCanGoStraightToTheirLine() {
        openNews(); tap("Go to today's line")
        assertEquals(false, done); assertNull(lock()); assertNull(picture); assertNull(line)
    }

    @Test fun someoneBackKeepsTheirLineLookAndCard() {
        card = true; openNews(); tap("Show me the morning picture"); see("Wake up to it"); tap("Keep things as they are")
        assertEquals(false, done); assertNull(lock()); assertTrue(card); assertNull(picture); assertNull(line)
    }

    @Test fun someoneBackPutsTheirOwnLineOnTheLockScreen() {
        openNews(); tap("Show me the morning picture"); see("Wake up to it"); tap("Put it on my lock screen"); see("Press the power button")
        assertNotNull(lock()); assertEquals("My own line for today.", DailyPicture.today(prefs)!!.second.text)
        assertNull("their look stays", picture); assertNull(line)
        tap("Read today's line"); assertEquals(false, done)
    }

    @Test fun someoneBackWhoHasThePictureAlreadyIsNotAskedAgain() {
        DailyPicture.turnOn(context, AppTheme.EVEY, QuoteRepository(context, prefs).bundled().first { DailyPicture.fits(it) })
        openNews()
        assertEquals(0, rule.onAllNodesWithText("Show me the morning picture").fetchSemanticsNodes().size)
    }

    @Test fun theNewsIsToldOnceAndNeverToNewPeople() {
        prefs.welcomeDone = false; assertTrue(!WhatsNew.pageDue(prefs))
        prefs.welcomeDone = true; assertTrue(WhatsNew.pageDue(prefs))
        WhatsNew.markPage(prefs); assertTrue(!WhatsNew.pageDue(prefs))
        // it isn't part of a backup, so restoring an old one doesn't bring it back
        assertTrue(!Backup.export(context).contains("whats_new_page"))
    }

    @Test fun largeTypeStillReachesEveryButton() {
        RuntimeEnvironment.setFontScale(2f)
        toTheLock(); rule.onNodeWithText("Only a small card").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Put it on my lock screen").assertIsDisplayed(); rule.onNodeWithText("Not now").assertIsDisplayed()
    }
}
