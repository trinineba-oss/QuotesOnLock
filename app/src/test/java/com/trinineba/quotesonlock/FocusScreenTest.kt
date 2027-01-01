package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Opt-in, with FOCUS_SHEET=1 (or a list of themes): Focus in the app itself, from the button on the card and back.
 * Pictures of every step go to build/focus. Run it on its own, for the reason HavenAwayTest gives.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class FocusScreenTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val prefs get() = QuotePrefs(context)

    @After fun after() { compose.mainClock.autoAdvance = true; Snapshot.sendApplyNotifications() }

    private fun pass(ms: Long) { compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }
    private fun page() = compose.onAllNodes(isRoot()).onFirst()
    private fun has(s: String) = compose.onAllNodesWithText(s).fetchSemanticsNodes().isNotEmpty()

    /** By what a tap does, since the names stand under the round buttons. */
    private fun button(label: String) = compose.onAllNodes(SemanticsMatcher(label) { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }).onFirst()

    private fun ActivityScenario<MainActivity>.shot(name: String) = onActivity { a ->
        val root = a.window.decorView; val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888); root.draw(Canvas(b))
        FileOutputStream(File(File("build/focus").apply { mkdirs() }, "$name.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun app(theme: AppTheme, breathed: Boolean, long: Boolean = false, body: (ActivityScenario<MainActivity>) -> Unit) {
        assumeTrue(System.getenv("FOCUS_SHEET") != null)
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        prefs.apply {
            welcomeDone = true; WhatsNew.markPage(this); this.theme = theme; animateBackground = false
            raw.edit().putBoolean("update_check", false).putLong("focus_breath_day", if (breathed) java.time.LocalDate.now().toEpochDay() else -1L).apply()
        }
        QuoteRepository(context, prefs).let { r -> r.show(if (long) r.bundled().filter { !it.explained && !it.isIdea }.maxBy { it.text.length } else r.bundled().first { it.author != null && !it.explained && it.text.length in 90..130 && Readings.comment(context, it) == null }) }
        // the button is out of sight under a card this long, so come by the route Help uses
        val start = android.content.Intent(context, MainActivity::class.java).apply { if (long) putExtra(MainActivity.EXTRA_OPEN_TOOL, "route:focus") }
        ActivityScenario.launch<MainActivity>(start).use {
            compose.waitForIdle(); pass(4000)
            body(it)
        }
    }

    private fun begin() { compose.mainClock.autoAdvance = false; button("Focus").performClick(); compose.mainClock.advanceTimeByFrame(); compose.mainClock.advanceTimeByFrame() }

    @Test fun focusReadsOnAndTodayKeepsTheOneYouEndOn() = app(AppTheme.entries.first { it.cardColor != null }, breathed = true) { a ->
        val today = prefs.currentText
        val seen = prefs.seen.size
        begin()
        compose.mainClock.autoAdvance = true; pass(4000)
        assertTrue("the first time, it says how", has("Swipe up for the next one"))
        assertEquals("Today is out of sight", 0f, Focus.page.floatValue, 0f)
        assertTrue(Backdrop.covered.value)
        val first = FocusWalk.here!!.text
        assertEquals(today, first)
        repeat(3) { page().performTouchInput { swipeUp() }; pass(1500) }
        val third = FocusWalk.here!!.text
        assertNotEquals(first, third)
        assertFalse(has("Swipe up for the next one"))
        page().performTouchInput { swipeDown() }; pass(1500)
        assertNotEquals(third, FocusWalk.here!!.text)
        compose.mainClock.autoAdvance = false
        page().performClick(); compose.waitForIdle(); pass(800)
        val kept = FocusWalk.here!!
        button("Save").performClick(); compose.waitForIdle(); pass(300)
        a.shot("controls")
        assertTrue(QuoteRepository(context, prefs).isFavorite(kept))
        pass(4500)
        assertFalse("the buttons go away by themselves", has("Leave"))
        compose.mainClock.autoAdvance = true
        assertEquals("nothing changes while it is open", today, prefs.currentText)
        assertTrue(prefs.seen.size > seen)
        a.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        pass(4000)
        a.shot("back")
        assertEquals(1f, Focus.page.floatValue, 0f)
        assertFalse(Backdrop.covered.value)
        assertFalse(Focus.lifting.value)
        assertEquals("Today has the quote it ended on", kept.text, prefs.currentText)
        assertTrue(compose.onAllNodesWithText(kept.text.take(30), substring = true).fetchSemanticsNodes().isNotEmpty())
        // and going back a quote is back to the one before Focus
        assertEquals(today, QuoteRepository(context, prefs).previous()?.text)
    }

    private fun film(theme: AppTheme, breathed: Boolean, at: List<Int>) = app(theme, breathed) { a ->
        begin()
        val from = compose.mainClock.currentTime
        at.forEach { ms -> compose.mainClock.advanceTimeBy((from + ms - compose.mainClock.currentTime).coerceAtLeast(1)); a.shot("${theme.name.lowercase()}-${if (breathed) "lift" else "breath"}-${ms.toString().padStart(4, '0')}") }
        compose.mainClock.autoAdvance = true
    }

    private fun themes() = System.getenv("FOCUS_SHEET")?.split(",")?.mapNotNull { n -> AppTheme.entries.firstOrNull { it.name == n } }.orEmpty()
    @Test fun lift() { themes().getOrNull(0)?.let { film(it, true, listOf(0, 500, 1000, 1500, 2000, 2380, 2600)) } ?: assumeTrue(false) }
    @Test fun breath() { themes().getOrNull(0)?.let { film(it, false, listOf(700, 1500, 2400, 3900, 4800, 5600, 6380, 6600)) } ?: assumeTrue(false) }

    @Config(sdk = [34], qualifiers = "w320dp-h533dp-xhdpi")
    @Test fun aLongQuoteIsReadToItsEndBeforeThePageTurns() = app(AppTheme.BOOK, breathed = true, long = true) { a ->
        a.shot("long-1")
        val long = FocusWalk.here!!.text
        var swipes = 0
        while (FocusWalk.here!!.text == long && swipes < 12) { page().performTouchInput { swipeUp() }; pass(1500); if (swipes++ == 0) a.shot("long-2") }
        assertTrue("$swipes swipes", swipes in 2..11)
        a.shot("long-3")
    }

    /** Leaving after reading on: the quote goes, the picture and Today come back. */
    @Test fun leave() { themes().getOrNull(0)?.let { t -> app(t, true) { a ->
        begin(); compose.mainClock.autoAdvance = true; pass(4000)
        page().performTouchInput { swipeUp() }; pass(1500)
        compose.mainClock.autoAdvance = false
        a.shot("${t.name.lowercase()}-leave-0000")
        a.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        for (i in 1..6) { pass(280); a.shot("${t.name.lowercase()}-leave-${(i * 280).toString().padStart(4, '0')}") }
        compose.mainClock.autoAdvance = true
    } } ?: assumeTrue(false) }

    @Test fun withoutAnimationsItOnlyFades() = app(AppTheme.CLASSIC, breathed = false) { a ->
        android.provider.Settings.Global.putFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        begin(); pass(100); pass(500)
        a.shot("still")
        assertEquals(0f, Focus.page.floatValue, 0f)
        assertEquals("the breath is kept for a day it can be seen", -1L, prefs.raw.getLong("focus_breath_day", -1L))
        compose.mainClock.autoAdvance = true
        a.onActivity { it.onBackPressedDispatcher.onBackPressed() }; pass(1500)
        assertEquals(1f, Focus.page.floatValue, 0f)
    }
}
