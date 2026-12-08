package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenTextTest {
    @Test fun yearsAndDates() {
        assertEquals("john keats, one july eighteen nineteen", SpokenText.forVoice("— John Keats, 1 July 1819"))
        assertEquals("nineteen hundred", SpokenText.year(1900))
        assertEquals("two thousand and six", SpokenText.year(2006))
        assertEquals("nineteen oh five", SpokenText.year(1905))
    }

    @Test fun numbersAndOrdinals() {
        assertEquals("ten thousand", SpokenText.forVoice("10,000"))
        assertEquals("three hundred and sixty-five days", SpokenText.forVoice("365 days"))
        assertEquals("the twenty-first and the third", SpokenText.forVoice("the 21st & the 3rd"))
        assertEquals("twelfth night", SpokenText.forVoice("12th Night"))
        assertEquals("fortieth", SpokenText.ordinal(40))
    }

    @Test fun quotesAndDashes() {
        assertEquals("liv'd but three summer days", SpokenText.forVoice("liv’d but three summer days"))
        assertEquals("still, turned towards you", SpokenText.forVoice("still — turned towards you"))
    }
}
