package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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
 * Opt-in: opens the Haven tab in Simple and in Everything and saves the page, screen by screen, to
 * app/build/haven-sheet/, at a few hours of the day (HAVEN_HOURS="7.5,14,21.5"). Run with HAVEN_SHEET=1. Haven's scene is
 * drawn still.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class HavenSheetTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun render(simple: Boolean) {
        for (h in (System.getenv("HAVEN_HOURS") ?: "7.5,14,21.5").split(',')) renderAt(simple, h.trim())
    }

    private fun renderAt(simple: Boolean, hour: String) {
        HavenLake.testHour = hour.toFloat()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        val prefs = QuotePrefs(context)
        prefs.welcomeDone = true; WhatsNew.markPage(prefs)
        prefs.calmStill = true
        System.getenv("HAVEN_THEME")?.let { prefs.theme = AppTheme.fromKey(it) }
        System.getenv("HAVEN_SCENE")?.let { prefs.calmWallpaper = "fixed"; prefs.calmTheme = AppTheme.fromKey(it) }
        prefs.raw.edit().putBoolean("haven_hint_seen", true).apply()
        AppMode.set(prefs, simple)
        val out = File("build/haven-sheet").apply { mkdirs() }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.waitForIdle()
            compose.onAllNodesWithText("Haven").onFirst().performClick()
            compose.mainClock.advanceTimeBy(2000)
            compose.waitForIdle()
            val tag = (if (simple) "simple" else "full") + "-" + hour
            for (i in 0 until (if (simple) 2 else 4)) {
                scenario.onActivity { a ->
                    val root = a.window.decorView
                    val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                    root.draw(Canvas(bmp))
                    FileOutputStream(File(out, "$tag-$i.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
                compose.onAllNodes(hasScrollAction(), useUnmergedTree = false).onFirst().performTouchInput { swipeUp(startY = bottom * 0.8f, endY = bottom * 0.25f, durationMillis = 400) }
                compose.mainClock.advanceTimeBy(1500)
                compose.waitForIdle()
            }
        }
    }

    @Test fun simpleHaven() { assumeTrue(System.getenv("HAVEN_SHEET") != null); render(true) }
    @Test fun fullHaven() { assumeTrue(System.getenv("HAVEN_SHEET") != null); render(false) }
}
