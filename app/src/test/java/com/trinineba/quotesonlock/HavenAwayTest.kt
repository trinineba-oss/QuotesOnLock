package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * Opt-in, with HAVEN_SHEET=1: Haven in the app itself. A press and hold sends the cards away and brings Evey, and a tap
 * brings the cards back. Run it on its own: once the whole app has been open, screen tests after it in the same run
 * never see an idle screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class HavenAwayTest {
    @get:Rule val compose = createEmptyComposeRule()

    @After fun after() { HavenLake.testHour = null; HavenLake.evey = 0f; Backdrop.cleared.value = false; Snapshot.sendApplyNotifications() }

    private fun haven(evey: Boolean, body: (ActivityScenario<MainActivity>) -> Unit) {
        assumeTrue(System.getenv("HAVEN_SHEET") != null)
        HavenLake.testHour = 14f
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        QuotePrefs(context).apply { welcomeDone = true; WhatsNew.markPage(this); calmStill = true; calmEvey = evey; raw.edit().putBoolean("haven_hint_seen", true).putBoolean("update_check", false).apply() }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            compose.onAllNodesWithText("Haven").onFirst().performClick()
            pass(2000)
            body(it)
        }
    }

    private fun page() = compose.onAllNodes(isRoot()).onFirst()

    private fun pass(ms: Long) { compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }

    /** At the very edge, where no card reaches. */
    private fun hold() {
        page().performTouchInput { down(Offset(8f, height * .55f)) }
        pass(900)
        page().performTouchInput { up() }
        pass(2000)
    }

    @Test fun holdingBringsEveyAndATapBringsTheCardsBack() = haven(evey = true) { app ->
        assertEquals(0f, HavenLake.evey, 0f)
        hold()
        assertTrue(Backdrop.cleared.value)
        assertEquals(1f, HavenLake.evey, 0f)
        app.onActivity { a ->
            val root = a.window.decorView; val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888); root.draw(Canvas(b))
            FileOutputStream(File(File("build/haven-evey").apply { mkdirs() }, "in-app.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        pass(40_000)
        assertTrue("on Haven the lake stays until it is tapped", Backdrop.cleared.value)
        page().performTouchInput { down(Offset(width * .3f, height * .4f)); up() }
        pass(1500)
        assertFalse(Backdrop.cleared.value)
        assertEquals(0f, HavenLake.evey, 0f)
    }

    @Test fun leftAloneSheComesByHerselfAndLeavesWithATouch() = haven(evey = true) {
        pass(70_000)
        assertEquals(1f, HavenLake.evey, 0f)
        page().performTouchInput { down(Offset(width * .3f, height * .4f)); up() }
        pass(1500)
        assertEquals(0f, HavenLake.evey, 0f)
    }

    @Test fun switchedOffSheStaysAway() = haven(evey = false) {
        hold()
        assertTrue(Backdrop.cleared.value)
        assertEquals(0f, HavenLake.evey, 0f)
    }
}
