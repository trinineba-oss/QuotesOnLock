package com.trinineba.quotesonlock

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.CountDownLatch

/** The app opens on the saved quote straight away: the collection is read behind it, never waited for by the screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-mdpi")
class OpeningTest {
    @get:Rule(order = 0) val notices = StateNotices()
    @get:Rule(order = 1) val rule = createEmptyComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val gate = CountDownLatch(1)
    private val waits = mutableListOf<String>()
    @Volatile private var gaveUp = false

    @Before fun slowCollection() {
        settle()
        runCatching { WorkManager.initialize(context, Configuration.Builder().setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor()).build()) }
        QuoteRepository.bundledCache = null; QuoteRepository.wordsIndex = null; QuoteRepository.countCache = null
        QuoteRepository.beforeReading = {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                if (gate.count > 0) waits += Throwable().stackTrace.filter { "quotesonlock" in it.className }.drop(1).take(5).joinToString(" < ") { it.fileName + ":" + it.lineNumber }
            } else if (!gate.await(60, java.util.concurrent.TimeUnit.SECONDS)) gaveUp = true // (so a screen that waits fails here, and does not stall for ever)
        }
    }
    @After fun after() { gate.countDown(); QuoteRepository.beforeReading = null; OnThisDay.pretend = null; settle() }

    /** Waits for whatever is still reading in the background, so it can't fill the collection in the middle of the next test. */
    private fun settle() {
        fun busy() = Thread.getAllStackTraces().any { (t, s) -> t !== Thread.currentThread() && (t.name == "quotes-preload" || s.any { it.className.startsWith("com.trinineba.quotesonlock.QuoteRepository") }) }
        repeat(600) { if (busy()) Thread.sleep(50) }
    }

    private fun open(fresh: Boolean, updated: Boolean = false) {
        val prefs = QuotePrefs(context)
        prefs.updateCheck = false; prefs.animateBackground = false; prefs.revealMode = "off"; prefs.welcomeDone = !fresh
        if (!updated) WhatsNew.markPage(prefs)
        if (!fresh) {
            prefs.currentText = "Our strength grows out of our weakness."; prefs.currentAuthor = "Ralph Waldo Emerson, Essays: First Series"
            prefs.favoritesJson = """[{"text":"The unexamined life is not worth living.","author":"Socrates"}]"""
        }
        prefs.raw.edit().putBoolean("start_seen", true).commit()
        TodayTips.turnOff(prefs); SketchArt.attach(context)
        Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300))
    }

    @Test fun theSavedQuoteIsThereBeforeTheCollection() {
        open(fresh = false)
        assertEquals("the screen waited for the collection at", emptyList<String>(), waits)
        assertTrue(rule.onAllNodesWithText("Our strength grows out of our weakness", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun theEchoOfASavedLineDoesNotWaitWhileTheCollectionIsStillBeingRead() {
        MoreLikeThis.forget()
        val reader = Thread { MoreLikeThis.warmUp(context) }.apply { start() }
        repeat(400) { if (reader.state != Thread.State.TIMED_WAITING) Thread.sleep(25) }
        assertEquals("the collection is being held back", Thread.State.TIMED_WAITING, reader.state)
        MoreLikeThis.forget() // the screen asks for the matches while the collection is still being read
        open(fresh = false)
        assertEquals("the screen waited for the collection at", emptyList<String>(), waits)
        assertTrue("the screen waited until the collection was read", !gaveUp && reader.isAlive)
        gate.countDown(); reader.join(30_000)
    }

    @Test fun noAuthorsBirthdayHoldsTheScreenUpAndTheCardStillComes() {
        OnThisDay.pretend = java.util.GregorianCalendar(2027, java.util.Calendar.JANUARY, 1)
        assertTrue(OnThisDay.on(context).any { it.kind == "b" && it.author.isNotEmpty() })
        QuotePrefs(context).homeHintSince = System.currentTimeMillis() - 5 * 86_400_000L // not the first day, when no card is offered
        open(fresh = false)
        assertEquals("the screen waited for the collection at", emptyList<String>(), waits)
        assertEquals("nothing is offered in its place meanwhile", null, Discovery.todays(QuotePrefs(context)))
        gate.countDown()
        rule.waitUntil(30_000) { shadowOf(Looper.getMainLooper()).idle(); Discovery.todays(QuotePrefs(context)) != null }
        assertEquals("authorpage", Discovery.todays(QuotePrefs(context))?.second)
    }

    @Test fun theWelcomeDoesNotWaitEither() { open(fresh = true); assertEquals("the welcome waited at", emptyList<String>(), waits) }

    @Test fun thePageAfterTheUpdateDoesNotWaitAndShowsOnce() {
        open(fresh = false, updated = true); assertEquals("the page waited at", emptyList<String>(), waits)
        assertTrue(rule.onAllNodesWithText("There's more", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
