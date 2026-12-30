package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * How well a quote's attribution is backed. Wrongly credited quotes are one of the main reasons people leave
 * quote apps, so every line says where it comes from: found in the author's own text, from a named work, or
 * only credited by name; and the few lines checked and found doubtful say so on the quote page and in the byline.
 */
enum class SourceLevel(val label: String) {
    /** The line was found in a public-domain edition of the author's work ([QuoteContext]). */
    TEXT("Found in the original text"),
    /** The byline names the book, letter, speech or translation it comes from. */
    WORK("Source named"),
    /** Checked by hand: the author is right, but the wording is a modern rendering. */
    PARAPHRASE("A rendering, not the exact words"),
    /** Only the author is named; not yet traced to a source. */
    NAME_ONLY("Credited, not yet traced to a source"),
    /** Checked by hand and found doubtful: shown as "attributed". */
    DOUBTFUL("Attributed; the source is doubtful"),
}

/** The hand-checked notes in res/raw/attribution.txt, and the rules for grading a line. Free of Android for tests. */
internal object Attribution {
    class Note(val doubtful: Boolean, val text: String)

    /** `key<TAB>doubtful|paraphrase<TAB>note`, keyed like [QuoteContext.key]. */
    fun parse(lines: Sequence<String>): Map<String, Note> = lines
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .mapNotNull { line ->
            val f = line.split('\t', limit = 3)
            if (f.size < 3 || f[1] !in setOf("doubtful", "paraphrase")) null else f[0] to Note(f[1] == "doubtful", f[2])
        }
        .toMap()

    fun key(text: String): String = QuoteData.wordsKey(text).take(80)

    /** True when the byline names a work or a translation ("Seneca, Letters", "Hafiz (tr. Gertrude Bell)"). */
    fun namesWork(author: String?): Boolean = author != null && (',' in author || "(tr." in author)

    /** Null for lines that are not quotations: your own, and ideas and myths told in the app's words. */
    fun level(quote: Quote, inSourceText: Boolean, note: Note?): SourceLevel? = when {
        quote.category == Category.CUSTOM || quote.explained -> null
        note?.doubtful == true -> SourceLevel.DOUBTFUL
        note != null -> SourceLevel.PARAPHRASE
        inSourceText -> SourceLevel.TEXT
        namesWork(quote.author) -> SourceLevel.WORK
        else -> SourceLevel.NAME_ONLY
    }

    /** Lines that may go on the lock screen when "Only lines traced to a source" is on. */
    fun traced(level: SourceLevel?): Boolean = level == null || level == SourceLevel.TEXT || level == SourceLevel.WORK || level == SourceLevel.PARAPHRASE

    @Volatile private var notes: Map<String, Note>? = null

    fun notes(context: Context): Map<String, Note> = notes ?: synchronized(this) {
        notes ?: runCatching {
            context.applicationContext.resources.openRawResource(R.raw.attribution).bufferedReader().useLines { parse(it) }
        }.getOrDefault(emptyMap()).also { notes = it }
    }

    fun noteFor(context: Context, quote: Quote): Note? = if (quote.explained) null else notes(context)[key(quote.text)]

    fun levelOf(context: Context, quote: Quote): SourceLevel? =
        level(quote, runCatching { QuoteContext.has(context, quote) }.getOrDefault(false), noteFor(context, quote))
}

/** The quote page's "Source" tab: how the line is backed, in plain words. */
@Composable
fun SourceNote(quote: Quote, short: Boolean = false) {
    val context = LocalContext.current
    val level = remember(quote.text) { Attribution.levelOf(context, quote) } ?: return
    val note = remember(quote.text) { Attribution.noteFor(context, quote) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(level.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        val body = when (level) {
            SourceLevel.TEXT -> "We found this line in a public-domain edition of ${authorName(quote.author) ?: "the author"}'s work." + if (short) "" else " Context shows the passage around it and names the edition."
            SourceLevel.WORK -> "The byline names where it comes from: ${quote.author}."
            SourceLevel.NAME_ONLY -> "This line is widely credited to ${quote.author ?: "its author"}, and nothing we know of says otherwise, but we haven't yet traced it to a book, letter or recorded talk. We are working through these one by one."
            SourceLevel.PARAPHRASE, SourceLevel.DOUBTFUL -> note?.text.orEmpty()
        }
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
