package com.trinineba.quotesonlock

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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

/** Opt-in: walks through Haven's self-help tools and saves each screen to app/build/tool-sheet/. Run with TOOL_SHEET=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ToolSheetTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun open(tool: String, hour: Float, set: (QuotePrefs) -> Unit = {}) {
        assumeTrue(System.getenv("TOOL_SHEET") != null)
        HavenLake.testHour = hour
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        val prefs = QuotePrefs(context)
        prefs.welcomeDone = true; WhatsNew.markPage(prefs); prefs.calmStill = true
        AppMode.set(prefs, false)
        set(prefs)
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TOOL, tool))
        settle()
    }
    private fun settle() { compose.mainClock.advanceTimeBy(1200); compose.waitForIdle() }
    private fun tap(text: String) {
        val m = hasText(text, substring = true)
        if (compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty()) compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(m)
        compose.onAllNodesWithText(text, substring = true).onFirst().performClick(); settle()
    }
    private fun tapSaid(what: String) { compose.onAllNodesWithContentDescription(what).onFirst().performClick(); settle() }
    private fun type(field: Int, text: String) { compose.onAllNodes(hasSetTextAction())[field].performTextInput(text); settle() }
    private fun show(text: String) { compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(text, substring = true)); settle() }
    private fun shot(name: String) = scenario.onActivity { a ->
        val root = a.window.decorView
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        FileOutputStream(File(File("build/tool-sheet").apply { mkdirs() }, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun step() {
        CalmLog.pick(Feeling.SAD)
        open("route:page:solace", 9f); show("One small step"); shot("step-0"); tap("Choose"); shot("step-1")
        tap("Some"); tap("Walk for ten"); shot("step-2"); tap("This one"); tap("Show it on"); shot("step-3")
        tap("That's my step"); shot("step-4"); tap("Start walking"); shot("step-5"); tap("Start walking"); shot("step-6")
        tap("I'm back"); tap("Better than"); shot("step-7")
        CalmLog.pick(null)
    }
    @Test fun lock() {
        open("smallstep", 9f) { it.enabled = true }
        org.robolectric.Shadows.shadowOf(context as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        SmallStep.choose(context, "Stand outside for two minutes", "I make tea", true)
        val n = org.robolectric.Shadows.shadowOf(context.getSystemService(android.app.NotificationManager::class.java)).getNotification(1)
        @Suppress("DEPRECATION") val views = n.bigContentView
        scenario.onActivity { a ->
            val v = views.apply(a, android.widget.FrameLayout(a))
            v.measure(android.view.View.MeasureSpec.makeMeasureSpec(760, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED))
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(bmp))
            FileOutputStream(File(File("build/tool-sheet").apply { mkdirs() }, "lock.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    @Test fun evening() {
        open("ritual:evening", 22f) { SmallStep.choose(context, "Stand outside for two minutes", "I make tea", false) }
        repeat(6) { if (compose.onAllNodesWithText("How was it?").fetchSemanticsNodes().isEmpty()) tap(if (compose.onAllNodesWithText("Next").fetchSemanticsNodes().isNotEmpty()) "Next" else "Skip") }
        shot("eve-1"); tap("I didn't get"); shot("eve-2"); tap("Make it smaller"); shot("eve-3")
    }
    @Test fun sleep() {
        open("sleephub", 22f); shot("sleep-1"); tap("Sleep better"); shot("sleep-2"); tap("None of these"); shot("sleep-3"); tap("This is my time"); shot("sleep-4")
        tap("Awake a long"); tap("Sit up for a while"); shot("sleep-7")
    }
    @Test fun nights() {
        val d = SleepBetter.day() - 15
        open("sleepmorning", 8f) {
            SleepBetter.save(context, SleepCourse(d, 420, true, 5, d + 12, d + 14, listOf(0, 0, 1, 0, 1, null, 2, 1, 0, 1, 2, 1, 2, 2).mapIndexedNotNull { i, f -> f?.let { SleepNight(d + 1 + i, it, 0, true) } }, ""))
        }
        tap("So-so"); tap("Half an hour"); tap("Yes"); shot("sleep-5"); tap("Done"); shot("sleep-8"); tap("Your nights so far"); shot("sleep-6")
    }
    @Test fun worry() {
        open("worry", 21f) { it.worryHour = 18; it.worryMinute = 0 }
        shot("worry-1"); show("My plan"); shot("worry-2"); compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasSetTextAction())
        type(0, "The car won't pass its inspection and I can't afford a big repair."); tap("+ Put it down"); shot("worry-3")
        tap("Is there something I can"); shot("problem-1"); tap("Not really"); shot("problem-4"); tap("Actually"); type(1, "Ask the garage what has to be done now"); tap("+ Add it")
        type(1, "Get a second price"); tap("+ Add it"); tap("Ask the garage"); shot("problem-2"); tap("Try this one"); tap("Tomorrow morning"); shot("problem-3"); tap("That's my plan"); shot("worry-4")
    }
    @Test fun thought() {
        open("reframe", 15f); type(0, "I always let people down"); tapSaid("Mostly"); shot("thought-1")
        show("A kinder"); compose.onAllNodes(hasText("A kinder", substring = true)).onFirst().performTextInput("I forgot one birthday. I show up for people a lot."); settle()
        show("One thing to do next?"); tapSaid("A little"); shot("thought-2")
    }
    @Test fun sayAndDream() {
        open("sayit", 15f); type(0, "Our meetings run past six"); type(1, "I miss dinner with the kids"); type(2, "To finish by half past five"); shot("say-1"); tap("Put it together"); shot("say-2")
        scenario.close()
        open("dream", 15f); shot("dream-1"); tap("Yes, or"); shot("dream-2"); tapSaid("Back"); tap("No, it's"); type(0, "I'm late for an exam and every door is locked."); type(1, "A door opens onto the beach. The exam is over. Someone hands me an ice cream."); shot("dream-3")
        tap("Picture it"); shot("dream-4")
    }
}
