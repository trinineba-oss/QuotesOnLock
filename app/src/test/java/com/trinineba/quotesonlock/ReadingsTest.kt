package com.trinineba.quotesonlock

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The readings of one writer: every line is really in the collection, and every line has something said about it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReadingsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val bundled = QuoteRepository(context).bundled()
    private val readings = Readings.all(context)

    @Test fun everyLineIsInTheCollectionAndHasAComment() {
        assertTrue(readings.isNotEmpty())
        val known = bundled.filter { !it.isIdea }.mapTo(HashSet()) { it.text }
        for (r in readings) r.parts.forEachIndexed { i, p ->
            if (p is EssayPart.Line) {
                assertTrue("${r.title}: ${p.text}", p.text in known)
                assertTrue("${r.title}: no comment on ${p.text}", (r.parts.getOrNull(i + 1) as? EssayPart.Para)?.text.orEmpty().length > 80)
            }
        }
        assertEquals(readings.size, readings.map { it.title }.distinct().size)
        assertTrue(readings.none { r -> Essays.all(context).any { it.title == r.title } })
    }

    /** Whoever has a reading has a comment on every quote, none of them is overlong, and the writer's page can be opened from it. */
    @Test fun aReadingCoversItsWriter() {
        val byText = bundled.associateBy { it.text }
        for (r in readings) {
            val type = byText.getValue(r.parts.filterIsInstance<EssayPart.Line>().first().text).category
            for (q in bundled.filter { it.category == type && !it.isIdea }) {
                assertEquals(q.text, r.title, Readings.comment(context, q)?.second)
                assertTrue(q.text, q.text.length <= 300)
                assertEquals(Readings.comment(context, q)?.first, QuoteNotes.of(context, q))
            }
            if (!r.writer.isNullOrEmpty()) assertTrue(r.writer!!, bundled.any { authorName(it.byline) == r.writer })
        }
    }

    /** Authors still in copyright are only ever quoted briefly, and never without a comment. */
    @Test fun everyModernQuoteIsShortAndHasAComment() {
        val modern = bundled.filter { it.category in Category.MODERN && !it.isIdea }
        assertTrue(modern.size > 3000)
        val long = modern.filter { it.text.length > 300 }
        assertTrue("too long: " + long.map { it.text.take(60) }, long.isEmpty())
        val bare = modern.filter { Readings.comment(context, it) == null }
        assertTrue("no comment: " + bare.map { it.text.take(60) }, bare.isEmpty())
    }
}
