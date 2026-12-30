package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Discover's own wallpaper: the library galaxy, its switch, and pure black staying black. LIBRARY_SHEET=1 saves pictures of the pages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class LibraryGalaxyTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val greeting = "What are you curious about today?"

    @After fun back() { CalmScene.discover.value = false; CalmScene.discoverOn.value = true; Backdrop.dusk.floatValue = 0f }

    private fun discover(theme: AppTheme, on: Boolean = true, simple: Boolean = true, name: String = "", then: () -> Unit) {
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        val prefs = QuotePrefs(context)
        prefs.welcomeDone = true; WhatsNew.markPage(prefs); prefs.calmStill = true; prefs.animateBackground = false; prefs.updateCheck = false; prefs.theme = theme; prefs.discoverScene = on
        AppMode.set(prefs, simple)
        ActivityScenario.launch(MainActivity::class.java).use { a ->
            compose.waitForIdle()
            compose.onAllNodesWithText("Discover").onFirst().performClick()
            compose.mainClock.advanceTimeBy(2500); compose.waitForIdle()
            shot(a, name)
            then()
            shot(a, "$name-after")
        }
    }

    private fun shot(a: ActivityScenario<MainActivity>, name: String) {
        if (System.getenv("LIBRARY_SHEET") == null) return
        a.onActivity { v ->
            val r = v.window.decorView; val b = Bitmap.createBitmap(r.width, r.height, Bitmap.Config.ARGB_8888); r.draw(Canvas(b))
            FileOutputStream(File(File("build/library").apply { mkdirs() }, "$name.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun greetings() = compose.onAllNodesWithText(greeting).fetchSemanticsNodes().size

    @Test fun discoverOpensOnTheLibraryAndOtherTabsKeepTheirTheme() = discover(AppTheme.STARRY, name = "simple") {
        assertEquals(1, greetings())
        assertTrue(CalmScene.discover.value); assertFalse("the picture stays clear behind Discover", Backdrop.recede.value)
        compose.onAllNodesWithText("Today").onFirst().performClick()
        compose.mainClock.advanceTimeBy(1500); compose.waitForIdle()
        assertFalse(CalmScene.discover.value); assertEquals(0, greetings())
    }

    @Test fun switchedOffDiscoverKeepsTheAppTheme() = discover(AppTheme.STARRY, on = false, name = "off") {
        assertEquals(0, greetings()); assertTrue(Backdrop.recede.value)
    }

    @Test fun pureBlackStaysBlack() = discover(AppTheme.BLACK, name = "black") { assertEquals(0, greetings()) }

    @Test fun theStarsDimAsThePageScrollsOverThem() = discover(AppTheme.STARRY, simple = false, name = "everything") {
        assertEquals("at the top the picture is untouched", 0f, Backdrop.dusk.floatValue, 0f)
        compose.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp(startY = bottom * .8f, endY = bottom * .25f, durationMillis = 400) }
        compose.mainClock.advanceTimeBy(1500); compose.waitForIdle()
        assertEquals(1f, Backdrop.dusk.floatValue, .01f)
    }

    @Test fun theSwitchInAppearanceTurnsItOff() = discover(AppTheme.STARRY, simple = false, name = "switch") {
        // the preview on that page never rests, so the clock is moved by hand, and what was tapped is passed on by hand too
        compose.mainClock.autoAdvance = false
        fun until(there: () -> Boolean) { var n = 0; while (!there() && n++ < 40) { Snapshot.sendApplyNotifications(); compose.mainClock.advanceTimeBy(250); compose.waitForIdle() } }
        compose.onAllNodesWithContentDescription("Appearance").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        until { compose.onAllNodesWithText("Lock screen").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("Lock screen").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        until { compose.onAllNodesWithText("Where it shows").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Where it shows"))
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("The library galaxy behind", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        until { !CalmScene.discoverOn.value }
        assertFalse(CalmScene.discoverOn.value); assertFalse(QuotePrefs(context).discoverScene)
    }

    @Test fun preparedAheadItNeverPushesOutAScreenInUse() {
        val c = Canvas(Bitmap.createBitmap(54, 117, Bitmap.Config.ARGB_8888))
        SketchArt.draw(AppTheme.ORRERY, c, 54f, 117f, 1f); SketchArt.draw(AppTheme.HAVEN, c, 54f, 117f, 1f)
        SketchArt.prepare(AppTheme.LIBRARY, 54f, 117f)
        assertTrue(SketchArt.isLive(AppTheme.ORRERY) && SketchArt.isLive(AppTheme.HAVEN) && !SketchArt.isLive(AppTheme.LIBRARY))
    }

    @Test fun theLightMovesAndTheTowerStandsStill() {
        val sk = Sk(Canvas()); val s = CosmicLibraryScene()
        fun at(t: Float) = Bitmap.createBitmap(270, 585, Bitmap.Config.ARGB_8888).also { s.render(sk, Canvas(it), 270f, 585f, t, -1f) }
        val a = at(30f); val b = at(33f); val lit = at(9.4f)
        assertFalse(a.sameAs(b))
        fun sum(m: Bitmap) = (0 until 270).sumOf { x -> val p = m.getPixel(x, 400); android.graphics.Color.red(p) + android.graphics.Color.green(p) + android.graphics.Color.blue(p) }
        assertTrue("the wave lights the lower shelves", sum(lit) > sum(a) * 1.15f)
    }
}
