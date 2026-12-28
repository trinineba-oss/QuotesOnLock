package com.trinineba.quotesonlock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The button beside a small message on Today stays whole, however narrow the phone or large the type. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LockLineTest {
    @get:Rule val rule = createComposeRule()

    private fun check(label: String, width: Int, type: Float, line: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, type)) {
                Box(Modifier.width(width.dp)) { line() }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        assertEquals(1, layouts[0].lineCount)
        val l = layouts[0]
        assertTrue("\"$label\" is cut off: ${l.size.width} of ${l.multiParagraph.maxIntrinsicWidth}", l.size.width + 1 >= l.multiParagraph.maxIntrinsicWidth)
    }

    private fun lock(on: Boolean): @Composable () -> Unit = { LockStatusLine(on, blocked = true, every = "hour", onOpen = {}, onTurnOn = {}, onFix = {}) }

    @Test fun fixOnANarrowPhone() = check("Fix", 288, 1f, lock(on = true))
    @Test fun fixInLargeType() = check("Fix", 328, 1.5f, lock(on = true))
    @Test fun turnOnInVeryLargeType() = check("Turn on", 288, 2f, lock(on = false))
    @Test fun resumeInLargeType() = check("Resume", 288, 1.5f) { TodayPauseLine(Pause.FOREVER) }
}
