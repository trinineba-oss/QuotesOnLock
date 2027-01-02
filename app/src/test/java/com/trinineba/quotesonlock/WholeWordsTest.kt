package com.trinineba.quotesonlock

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** The words on screen that are broken in the middle because what they stand in is too narrow. */
internal fun ComposeTestRule.brokenWords(): List<String> {
    val laid = SemanticsMatcher("laid out") { it.config.contains(SemanticsActions.GetTextLayoutResult) }
    return onAllNodes(laid, useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { n ->
        val out = mutableListOf<TextLayoutResult>()
        n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out)
        val l = out.firstOrNull() ?: return@mapNotNull null
        val s = l.layoutInput.text.text
        (0 until l.lineCount - 1).map { l.getLineEnd(it) }.firstOrNull { it in 1 until s.length && s[it - 1].isLetterOrDigit() && s[it].isLetterOrDigit() }?.let { s.take(40) }
    }
}

/** "How do you feel now?", whose last answer once stood one letter to a line. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w384dp-h854dp-xhdpi")
class WholeWordsTest {
    @get:Rule val compose = createComposeRule()

    private fun at(size: Float) {
        RuntimeEnvironment.setFontScale(size)
        compose.setContent { androidx.compose.material3.MaterialTheme { FeelNowDialog("grace") {} } }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), compose.brokenWords())
        fun place(s: String) = compose.onNode(SemanticsMatcher(s) { n -> n.config.contains(SemanticsActions.OnClick) && n.children.isEmpty() && s in n.config.toString().replace('\u00A0', ' ') }).fetchSemanticsNode().boundsInRoot
        val all = listOf("Better", "The same", "Worse").map(::place)
        if (size <= 1.2f) { assertEquals(1, all.map { it.top }.toSet().size); assertEquals(all[0].width, all[2].width, 2f) }
    }
    @Test fun usual() = at(1f)
    @Test fun aLittleLarger() = at(1.15f)
    @Test fun large() = at(1.5f)
    @Test fun largest() = at(2f)
}

/** Opt-in, with WORDS=1: every tool and page on a narrow phone with larger text, looking for words broken in the middle. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class WholeWordsEverywhereTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun sweep() {
        assumeTrue(System.getenv("WORDS") != null)
        RuntimeEnvironment.setFontScale(System.getenv("WORDS")!!.toFloat())
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        val prefs = QuotePrefs(context)
        prefs.welcomeDone = true; WhatsNew.markPage(prefs); prefs.calmStill = true; prefs.animateBackground = false; AppMode.set(prefs, false)
        QuoteRepository(context, prefs).let { r -> r.bundled().filter { it.author != null }.take(3).forEach { r.toggleFavorite(it) } }
        val found = sortedSetOf<String>()
        val out = File("build/words").apply { mkdirs() }
        for (tool in System.getenv("WORDS_AT")!!.split(",")) runCatching {
            ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TOOL, tool)).use { a ->
                fun settle() { compose.mainClock.advanceTimeBy(900); compose.waitForIdle() }
                settle()
                // what was there, so that nothing found means nothing wrong
                val words = compose.onAllNodes(SemanticsMatcher("words") { it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Text) }, useUnmergedTree = true).fetchSemanticsNodes().map { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("").take(28) }
                File(out, "seen.txt").appendText("$tool: ${words.size} texts, $words\n".take(260) + "\n")
                for (k in 0..(System.getenv("WORDS_DOWN")?.toInt() ?: 5)) {
                    if (System.getenv("WORDS_ALL") != null) a.onActivity { act ->
                        val root = act.window.decorView; val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888); root.draw(Canvas(b))
                        FileOutputStream(File(out, "all-" + tool.replace(':', '_') + "-$k.png")).use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }
                    }
                    compose.brokenWords().forEach { w ->
                        if (found.add("$tool: $w")) a.onActivity { act ->
                            val root = act.window.decorView; val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888); root.draw(Canvas(b))
                            FileOutputStream(File(out, tool.replace(':', '_') + "-$k.png")).use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }
                        }
                    }
                    val lists = compose.onAllNodes(hasScrollAction()); val n = lists.fetchSemanticsNodes().withIndex().maxByOrNull { it.value.size.height }?.index ?: break
                    lists[n].performTouchInput { swipeUp(startY = height * .85f, endY = height * .2f) }; settle()
                }
            }
        }.onFailure { found.add("$tool: could not be looked at (${it.message?.take(90)})") }
        File(out, "found.txt").appendText(found.joinToString("\n", postfix = "\n"))
    }
}
