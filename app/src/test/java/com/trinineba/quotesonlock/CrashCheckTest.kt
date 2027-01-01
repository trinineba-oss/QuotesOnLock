package com.trinineba.quotesonlock

import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The crash check: opens the app, then every page, every Appearance tab, every Library room and every tool in turn,
 * and fails naming each place that threw. It runs with every build.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class CrashCheckTest {
    private val pages = listOf("settings", "schedule", "quotes", "about", "favorites", "mine", "discover", "yours", "solace").map { "page:$it" } +
        (0..3).map { "appearance:$it" } + "page:home"

    private val rooms = listOf("find", "essays", "paths", "learn", "things", "trails", "connections", "myths", "library", "notes", "start", "onthisday", "letters", "ideas")
        .map { "browse:$it" }

    private val tools = listOf(
        "help", "privacy", "sos", "worry", "affirm", "affirm:today", "unstuck", "breathe", "ground", "reframe", "sounds", "lifeline", "winddown",
        "sleephub", "guided", "ritual:morning", "ritual:evening", "help:around", "today",
        "smallstep", "walk", "sleepbetter", "sleepmorning", "situp", "problem", "sayit", "dream", "reframe:sleep",
    )

    @Test fun everyPlaceOpensWithoutCrashing() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor()).build()) } // (another test may have started it)
        val prefs = QuotePrefs(context)
        prefs.welcomeDone = true; WhatsNew.markPage(prefs)
        prefs.updateCheck = false
        prefs.animateBackground = false
        prefs.calmStill = true
        prefs.revealMode = "off"
        val looper = shadowOf(Looper.getMainLooper())
        fun idle() = repeat(8) { looper.idleFor(java.time.Duration.ofMillis(150)) }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
        val failed = mutableListOf<String>()
        (pages + rooms).map { "route:$it" }.plus(tools).forEach { place ->
            runCatching {
                controller.newIntent(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TOOL, place))
                idle()
            }.onFailure { failed += "$place: ${it.javaClass.simpleName}: ${it.message?.take(160)}" }
        }
        assertTrue("These places crashed:\n" + failed.joinToString("\n"), failed.isEmpty())
    }
}
