package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EssayListenTest {
    private fun raw(name: String) = File("src/main/res/raw/$name")

    @Test fun everyPartOfEveryEssayIsReadInOrder() {
        val bundled = raw("quotes.txt").useLines { QuoteData.parseQuotes(it) } + raw("ideas.txt").useLines { QuoteData.parseIdeas(it) }
        val essays = raw("essays.txt").useLines { Essays.parse(it) }
        assertTrue(essays.isNotEmpty())
        for (e in essays) {
            val (pieces, owner) = EssayListen.pieces(e, bundled)
            assertEquals(pieces.size, owner.size)
            assertEquals("${e.title}: starts with the title", -1, owner.first())
            assertEquals("${e.title}: every part is read", e.parts.indices.toList(), owner.drop(1).distinct())
            assertTrue("${e.title}: nothing empty", pieces.all { it.text.isNotBlank() })
        }
    }

    @Test fun quotesAreFollowedByWhoSaidThemLower() {
        val bundled = raw("quotes.txt").useLines { QuoteData.parseQuotes(it) }
        val e = raw("essays.txt").useLines { Essays.parse(it) }.first()
        val (pieces, _) = EssayListen.pieces(e, bundled)
        val lower = pieces.filter { it.pitch < 1f }
        assertTrue(lower.isNotEmpty())
        assertTrue(lower.none { it.text.contains("(tr.") })
    }
}
