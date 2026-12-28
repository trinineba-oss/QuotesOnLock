package com.trinineba.quotesonlock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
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

/** The button beside the small line on Today stays whole, however narrow the phone or large the type. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LockLineTest {
    @get:Rule val rule = createComposeRule()

    private fun check(text: String, label: String, width: Int, type: Float) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, type)) {
                Box(Modifier.width(width.dp)) { ReaderLine(text, label) {} }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        assertEquals(1, layouts[0].lineCount)
        val l = layouts[0]
        assertTrue("\"$label\" is cut off: ${l.size.width} of ${l.multiParagraph.maxIntrinsicWidth}", l.size.width + 1 >= l.multiParagraph.maxIntrinsicWidth)
    }

    @Test fun fixOnANarrowPhone() = check("Quotes can't reach your lock screen", "Fix", 240, 1f)
    @Test fun fixInLargeType() = check("Quotes can't reach your lock screen", "Fix", 328, 1.5f)
    @Test fun resumeInVeryLargeType() = check(Pause.label(Pause.FOREVER), "Resume", 288, 2f)
}
