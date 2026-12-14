package com.trinineba.quotesonlock

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The interface moves with one curve and two durations, and holds still when the phone's animations are off. */
class UiMotionTest {
    @Test fun twoDurationsOneCurve() {
        Moves.still.value = false
        val quick = Moves.quick<Float>() as TweenSpec
        val enter = Moves.enter<Float>() as TweenSpec
        assertEquals(150, quick.durationMillis)
        assertEquals(300, enter.durationMillis)
        assertTrue(quick.easing === Moves.ease && enter.easing === Moves.ease)
    }

    @Test fun animationsOffMeansSnap() {
        Moves.still.value = true
        try {
            assertTrue(Moves.quick<Float>() is SnapSpec)
            assertTrue(Moves.enter<Float>() is SnapSpec)
        } finally {
            Moves.still.value = false
        }
    }

    /** The save button gives a small press now; the bouncy swell with a glow is gone. */
    @Test fun theSaveButtonPressesRatherThanBounces() {
        val ui = File("src/main/java/com/trinineba/quotesonlock/UiParts.kt").readText()
        val action = ui.substringAfter("internal fun QuoteAction(").substringBefore("\n}\n")
        assertTrue(!action.contains("spring("))
        assertTrue(!action.contains("drawCircle"))
    }

    /** A new quote: the screen dims and comes back, the lines arrive in order, and the author comes after the last line. */
    @Test fun aNewQuoteTakesTheFocusInOrder() {
        assertEquals(0f, QuoteFocus.dim(0f), 0.001f)
        assertEquals(1f, QuoteFocus.dim(400f), 0.001f)
        assertEquals(0f, QuoteFocus.dim(1100f), 0.001f)
        assertTrue(QuoteFocus.line(100f, 0) > QuoteFocus.line(100f, 1))
        assertEquals(0f, QuoteFocus.author(300f, 4), 0.001f)
        for (lines in 1..20) assertEquals(1f, QuoteFocus.author(QuoteFocus.END, lines), 0.001f)
        assertEquals(1f, QuoteFocus.settle(300f), 0.001f)
    }
}
