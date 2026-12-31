package com.trinineba.quotesonlock

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Everything about one quote in one place: the full text, then its context, its matches, the words behind
 * its words and your own note in tabs, and every action along the bottom. It opens from Today, from any
 * list and from Favourites, so a quote always behaves the same way.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun QuotePageSheet(
    quote: Quote,
    onDismiss: () -> Unit,
    /** Puts the quote on the lock screen now; null hides the button. */
    onShowOnLock: ((Quote) -> Unit)? = null,
    /** Called after a favourite, note or journal entry changes, so the screen behind can refresh. */
    onChanged: () -> Unit = {},
    onOpenAuthor: ((String) -> Unit)? = null,
    startTab: String? = null,
) {
    val context = LocalContext.current
    val repo = remember { QuoteRepository(context) }
    val prefs = remember { QuotePrefs(context) }
    val hasContext = remember(quote.text) { QuoteContext.has(context, quote) }
    val hasMatches = remember(quote.text) { MoreLikeThis.has(context, quote) }
    val words = remember(quote.text) { runCatching { Words.find(Words.all(context), quote.shownText, quote.category?.key) }.getOrDefault(emptyList()) }
    val about = remember(quote.text) { QuoteNotes.of(context, quote) }
    val source = remember(quote.text) { Attribution.levelOf(context, quote) }
    val matches = remember(quote.text) { if (hasMatches) MoreLikeThis.of(context, quote) else emptyList() }
    val authorName = remember(quote.text) { authorName(quote.byline) }
    val authorLines = remember(authorName) { authorName?.let { n -> Reader.authors(repo).firstOrNull { it.first == n }?.second } ?: 0 }
    val question = remember(quote.text) { Journal.promptFor(quote) }
    val sections = QuotePage.sections(about != null, source != null, hasContext, authorName != null && onOpenAuthor != null, matches.isNotEmpty(), words.isNotEmpty())
    var saved by remember(quote.text) { mutableStateOf(repo.isFavorite(quote)) }
    var note by remember(quote.text) { mutableStateOf(repo.favoriteInfo()[QuoteData.wordsKey(quote.text)]?.note.orEmpty()) }
    var editingNote by remember { mutableStateOf(false) }
    var writing by remember { mutableStateOf(false) }
    var noting by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var following by remember { mutableStateOf<Quote?>(null) }
    val speaking by QuoteVoice.speaking.collectAsState()

    val scroll = rememberScrollState()
    val tops = remember(quote.text) { mutableMapOf<String, Int>() }
    val start = QuotePage.startSection(startTab)?.takeIf { it in sections }
    LaunchedEffect(quote.text, start) {
        if (start == null) return@LaunchedEffect
        kotlinx.coroutines.delay(350)
        tops[start]?.let { scroll.animateScrollTo(it) }
    }
    fun Modifier.marks(name: String) = onGloballyPositioned { tops[name] = it.positionInParent().y.toInt() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = start != null)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. The quote, who said it, and what you can do with it.
            quote.title?.let { Text(it, style = MaterialTheme.typography.titleLarge, fontFamily = BookSerif) }
            Text(readingText(quote), fontFamily = if (quote.explained) null else BookSerif, fontSize = 19.sp, lineHeight = 28.sp)
            quote.byline?.let { by ->
                Text(
                    if (authorName != null && onOpenAuthor != null) "— $by ›" else "— $by",
                    fontFamily = BookSerif,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = if (authorName != null && onOpenAuthor != null) Modifier.clickable { onDismiss(); onOpenAuthor(authorName) } else Modifier,
                )
            }
            quote.brief?.let { Text("In brief: $it", style = MaterialTheme.typography.bodyMedium) }
            quote.more?.let { MoreAbout(quote.text, it) }
            // Wraps onto a second line at large text sizes instead of squeezing the labels.
            FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceAround, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QuoteAction(
                    if (saved) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                    if (saved) "Saved" else "Save",
                    tint = if (saved) Color(0xFFE0566B) else null,
                ) {
                    saved = repo.toggleFavorite(quote)
                    onChanged()
                }
                QuoteAction(
                    if (speaking == quote.text) R.drawable.ic_stop else R.drawable.ic_volume_up,
                    if (speaking == quote.text) "Stop" else "Listen",
                ) { QuoteVoice.toggle(context, quote) }
                Box {
                    QuoteAction(R.drawable.ic_share, "Share") { sharing = true }
                    ShareMenu(quote, sharing) { sharing = false }
                }
                QuoteAction(R.drawable.ic_edit, "Add to note") { noting = true }
                onShowOnLock?.let { show -> QuoteAction(R.drawable.ic_lock, "Lock screen") { show(quote); onDismiss() } }
            }
            ReadAtLength(quote, onGo = onDismiss)
            WhereNext(quote, onGo = onDismiss)
            quote.title?.let { t -> if (Diagrams.of(t) != null) LessonDiagram(t) }
            quote.title?.let { SpiritAdvice(it) }

            // 2. Where it comes from: the passage around it, then how it is backed.
            if (QuotePage.CONTEXT in sections) Column(Modifier.marks(QuotePage.CONTEXT), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PageHeading("In context")
                ContextPassage(quote)
            }
            if (QuotePage.SOURCE in sections) Column(Modifier.marks(QuotePage.SOURCE), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageHeading("About this line")
                about?.split("\n\n")?.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, lineHeight = 22.sp) }
                val reading = remember(quote.text) { runCatching { Readings.comment(context, quote)?.second }.getOrNull() }
                if (reading != null) TextButton(onClick = { onDismiss(); LibraryLinks.open.value = "essays:$reading" }) { Text("From the essay “$reading” ›") }
                if (source != null) SourceText(quote)
            }

            // 3. The author.
            if (QuotePage.AUTHOR in sections && authorName != null && onOpenAuthor != null) Column(Modifier.marks(QuotePage.AUTHOR), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageHeading("The author")
                Surface(
                    onClick = { onDismiss(); onOpenAuthor(authorName) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(authorName, fontFamily = BookSerif, fontSize = 17.sp)
                            Text(
                                if (authorLines == 1) "1 line in the app" else "$authorLines lines in the app",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 4. More like this.
            if (QuotePage.MATCHES in sections) Column(Modifier.marks(QuotePage.MATCHES), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageHeading("More like this")
                matches.forEach { m ->
                    Surface(
                        onClick = { following = m },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(m.title?.let { "$it. ${m.text}" } ?: inCurly(m.text), fontFamily = BookSerif, fontSize = 15.sp, lineHeight = 21.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            m.byline?.let { Text("— $it", fontSize = 13.sp, fontFamily = BookSerif, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }

            // 5. The words behind its words.
            if (QuotePage.WORDS in sections) Column(Modifier.marks(QuotePage.WORDS), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageHeading("Words")
                words.forEach { (_, _, w) ->
                    Surface(
                        onClick = { Words.opened.value = w },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(w.original, fontSize = 24.sp, fontFamily = BookSerif)
                                Column {
                                    if (w.romanised != w.original) Text(w.romanised, fontStyle = FontStyle.Italic, fontFamily = BookSerif)
                                    Text("${w.language} · ${w.meaning}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Text(w.note, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // 6. A question to sit with.
            Column(Modifier.marks(QuotePage.QUESTION), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PageHeading("A question to sit with")
                Text(question, fontFamily = BookSerif, fontSize = 17.sp, lineHeight = 25.sp)
                TextButton(onClick = { writing = true }, contentPadding = PaddingValues(0.dp)) { Text("Write in your journal") }
            }

            // 7. Your own note.
            Column(Modifier.marks(QuotePage.NOTE), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PageHeading("My note")
                when {
                    !saved -> Text(
                        "Save this quote to keep a note of your own with it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    note.isBlank() -> TextButton(onClick = { editingNote = true }, contentPadding = PaddingValues(0.dp)) { Text("Write a note") }
                    else -> {
                        Text(note, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                        TextButton(onClick = { editingNote = true }, contentPadding = PaddingValues(0.dp)) { Text("Edit your note") }
                    }
                }
            }
        }
    }

    if (editingNote) {
        FavoriteNoteDialog(
            quote = quote,
            initial = note,
            onSave = { text -> repo.setFavoriteNote(quote, text); note = text.trim(); editingNote = false; onChanged() },
            onDismiss = { editingNote = false },
        )
    }
    if (writing) {
        val prompt = question
        JournalDialog(
            quoteText = quote.shownText,
            prompt = prompt,
            initial = "",
            onSave = { text -> Journal.add(prefs, quote, prompt, text); writing = false; onChanged() },
            onDelete = null,
            onDismiss = { writing = false },
        )
    }
    if (noting) {
        AddToNoteDialog(
            quote = quote,
            onDone = { name ->
                noting = false
                android.widget.Toast.makeText(context, "Added to $name", android.widget.Toast.LENGTH_SHORT).show()
            },
            onDismiss = { noting = false },
        )
    }
    following?.let { m -> MoreLikeThisSheet(m, { following = null }, onChanged, showStart = true) }
}

/** The quote page's sections, top to bottom, and which of them a quote has. */
object QuotePage {
    const val CONTEXT = "context"
    const val SOURCE = "source"
    const val AUTHOR = "author"
    const val MATCHES = "matches"
    const val WORDS = "words"
    const val QUESTION = "question"
    const val NOTE = "note"

    /** Each section shows only when it has something; the question and your note are always there. */
    fun sections(about: Boolean, source: Boolean, context: Boolean, author: Boolean, matches: Boolean, words: Boolean): List<String> = buildList {
        if (context) add(CONTEXT)
        if (about || source) add(SOURCE)
        if (author) add(AUTHOR)
        if (matches) add(MATCHES)
        if (words) add(WORDS)
        add(QUESTION)
        add(NOTE)
    }

    /** Where a page opened for one thing starts (the old tab names still arrive from menus). */
    fun startSection(tab: String?): String? = when (tab) {
        null -> null
        "Context" -> CONTEXT
        "About", "Source" -> SOURCE
        "More like this" -> MATCHES
        "Words" -> WORDS
        "My note" -> NOTE
        else -> tab.takeIf { it in listOf(CONTEXT, SOURCE, AUTHOR, MATCHES, WORDS, QUESTION, NOTE) }
    }
}

/** A section heading on the quote page: sentence case, quiet. */
@Composable
private fun PageHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
}

/** Marks a quote's text as tappable, opening its quote page. */
internal fun Modifier.opensQuote(onClick: () -> Unit): Modifier = this.clickable(onClickLabel = "Open this quote", onClick = onClick)
