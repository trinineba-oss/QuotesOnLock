package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Test

/** Quotation marks inside a quote: single ones, as a printed book sets them. */
class InCurlyTest {
    @Test fun aLineWithoutMarksIsLeftAlone() = assertEquals("“Don't wait.”", inCurly("Don't wait."))

    @Test fun marksInsideBecomeSingle() {
        assertEquals("“Do not say, ‘It is morning,’ and dismiss it.”", inCurly("Do not say, \"It is morning,\" and dismiss it."))
        assertEquals("“‘Oh God,’ he thought, ‘what a profession!’”", inCurly("\"Oh God,\" he thought, \"what a profession!\""))
        assertEquals("“The man (‘a friend’) left—‘Go!’”", inCurly("The man (\"a friend\") left—\"Go!\""))
        assertEquals("“She said, ‘Yes.’”", inCurly("She said, “Yes.”"))
    }

    @Test fun theLengthIsKeptSoReadingAloudStaysInStep() {
        for (t in listOf("a", "\"", "\"Yes\", she said.", "One\n\"two\"")) assertEquals(t.length + 2, inCurly(t).length)
    }
}
