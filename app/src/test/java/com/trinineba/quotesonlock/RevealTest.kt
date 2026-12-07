package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RevealTest {
    @Test fun revealIsShortWhateverTheLength() {
        assertEquals(1200L, DailyReveal.wordsMillis(3))
        assertEquals(2600L, DailyReveal.wordsMillis(200))
        assertTrue(DailyReveal.wordsMillis(15) in 1200L..2600L)
    }
}
