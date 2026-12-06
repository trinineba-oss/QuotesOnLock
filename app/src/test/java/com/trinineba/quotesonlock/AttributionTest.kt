package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every quote's author must be right: hand-checked notes must match real lines, and famous misquotes must stay out. */
class AttributionTest {
    private fun raw(name: String) = File("src/main/res/raw/$name")
    private val quotes by lazy { raw("quotes.txt").useLines { QuoteData.parseQuotes(it) } }
    private val notes by lazy { raw("attribution.txt").useLines { Attribution.parse(it) } }

    @Test fun everyNoteMatchesALine() {
        val keys = quotes.map { Attribution.key(it.text) }.toSet()
        val dataLines = raw("attribution.txt").readLines().count { it.isNotBlank() && !it.startsWith("#") }
        assertEquals("notes that did not parse (kind must be doubtful or paraphrase)", dataLines, notes.size)
        val orphans = notes.keys - keys
        assertTrue("notes for lines that are not in quotes.txt: $orphans", orphans.isEmpty())
        notes.values.forEach { assertTrue("empty note", it.text.length > 20) }
    }

    @Test fun gradesFollowTheEvidence() {
        val q = Quote("Words.", "Seneca", Category.STOIC)
        assertEquals(SourceLevel.TEXT, Attribution.level(q, inSourceText = true, note = null))
        assertEquals(SourceLevel.WORK, Attribution.level(q.copy(author = "Seneca, Letters"), false, null))
        assertEquals(SourceLevel.WORK, Attribution.level(q.copy(author = "Hafiz (tr. Gertrude Bell)"), false, null))
        assertEquals(SourceLevel.NAME_ONLY, Attribution.level(q, false, null))
        assertEquals(SourceLevel.DOUBTFUL, Attribution.level(q, true, Attribution.Note(true, "x")))
        assertEquals(SourceLevel.PARAPHRASE, Attribution.level(q, false, Attribution.Note(false, "x")))
        assertEquals(null, Attribution.level(q.copy(category = Category.CUSTOM), false, null))
        assertTrue(!Attribution.traced(SourceLevel.DOUBTFUL) && !Attribution.traced(SourceLevel.NAME_ONLY))
    }

    @Test fun doubtfulLinesSayAttributed() {
        val q = Quote("Words.", "Albert Einstein", Category.EINSTEIN, attributed = true)
        assertEquals("Albert Einstein (attributed)", q.byline)
        assertEquals("Albert Einstein", authorName(q.byline))
    }

    /**
     * Lines that are famous, and famously not by the person they are usually credited to. None of them may come
     * back into the collection under that name. Sources: Quote Investigator and Wikiquote's "Misattributed" sections.
     */
    @Test fun noFamousMisquotes() {
        val misquotes = listOf(
            "be the change you wish to see" to "Gandhi",
            "first they ignore you" to "Gandhi",
            "an eye for an eye makes the whole world blind" to "Gandhi",
            "live as if you were to die tomorrow" to "Gandhi",
            "doing the same thing over and over" to "Einstein",
            "judge a fish by its ability to climb" to "Einstein",
            "not everything that counts can be counted" to "Einstein",
            "two things are infinite" to "Einstein",
            "logic will get you from a to b" to "Einstein",
            "well behaved women seldom make history" to "Roosevelt",
            "do one thing every day that scares you" to "Roosevelt",
            "great minds discuss ideas" to "Roosevelt",
            "twenty years from now you will be more disappointed" to "Twain",
            "the two most important days in your life" to "Twain",
            "dance like nobody" to "Twain",
            "whatever you are be a good one" to "Lincoln",
            "its not the years in your life that count" to "Lincoln",
            "what lies behind us and what lies before us" to "Emerson",
            "do not go where the path may lead" to "Emerson",
            "to laugh often and much" to "Emerson",
            "be kind for everyone you meet is fighting" to "Plato",
            "only the dead have seen the end of war" to "Plato",
            "we are what we repeatedly do" to "Aristotle",
            "life is really simple but we insist" to "Confucius",
            "peace comes from within" to "Buddha",
            "holding on to anger is like drinking poison" to "Buddha",
            "those who were seen dancing were thought to be insane" to "Nietzsche",
            "the only thing necessary for the triumph of evil" to "Burke",
            "i disapprove of what you say but i will defend" to "Voltaire",
            "be yourself everyone else is already taken" to "Wilde",
            "courage is not the absence of fear" to "Mandela",
            "if i had asked people what they wanted" to "Ford",
            "keep your face always toward the sunshine" to "Whitman",
            "be curious not judgmental" to "Whitman",
            "comparison is the thief of joy" to "Roosevelt",
            "expectation is the root of all heartache" to "Shakespeare",
        )
        fun plain(s: String) = s.lowercase().filter { it.isLetterOrDigit() || it == ' ' }.replace(Regex(" +"), " ")
        val found = quotes.flatMap { q ->
            val text = plain(q.text)
            misquotes.filter { (words, name) -> plain(words) in text && q.author.orEmpty().contains(name) }.map { "${it.first} (${q.author})" }
        }
        assertTrue("misattributed quotes in the collection: $found", found.isEmpty())
    }
}
