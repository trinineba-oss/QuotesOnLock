package com.trinineba.quotesonlock

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A page in the quote browser, saved as a string so it survives rotation:
 * `c:<category key>` for one quote type, `a:<author name>` for one author.
 */
object BrowsePage {
    fun category(category: Category) = "c:${category.key}"
    fun author(name: String) = "a:$name"
    fun subject(subject: Subject) = "t:${subject.key}"
    /** The hand-picked comfort set for a feeling (When it's hard). */
    fun feeling(feeling: Feeling) = "f:${feeling.key}"
    /** Every idea or myth in a group such as Great ideas, with chips for its types. */
    fun group(group: QuoteGroup) = "g:${group.name}"

    /** Every quote, searchable; lists all authors A–Z until you type. */
    const val SEARCH = "s:"
}

/** A small round icon button for a quote in a list. */
@Composable
internal fun ListAction(@DrawableRes icon: Int, description: String, tint: Color? = null, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
        Icon(
            painterResource(icon),
            contentDescription = description,
            tint = tint ?: MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** The person behind a label such as "Leo Tolstoy, War and Peace", "Hafiz (tr. Gertrude Bell)" or "The Qur'an (2:255)". */
fun authorName(label: String?): String? = when {
    label == null -> null
    label.startsWith("Alfred, Lord Tennyson") -> "Alfred, Lord Tennyson"
    else -> label.substringBefore(", ").substringBefore(" (").trim().ifBlank { null }
}

/** An author's short biography and, for most authors, a fuller account of their life. */
data class AuthorBio(val short: String, val more: String?)

/**
 * Biographies of the authors, shown at the top of their page (res/raw/bios.txt: `name|bio|more`): the short line
 * always, the fuller life under "More about their life".
 */
object AuthorBios {
    @Volatile private var bios: Map<String, AuthorBio>? = null

    fun of(context: android.content.Context, name: String?): AuthorBio? {
        if (name == null) return null
        val map = bios ?: context.applicationContext.resources.openRawResource(R.raw.bios).bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") && '|' in it }
                .associate { line ->
                    val f = line.split('|')
                    f[0].trim() to AuthorBio(f[1].trim(), f.getOrNull(2)?.trim()?.replace("\\n", "\n")?.ifBlank { null })
                }
        }.also { bios = it }
        return map[name]
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuoteBrowser(
    page: String,
    repo: QuoteRepository,
    onBack: () -> Unit,
    onShow: (Quote) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenSubject: (Subject) -> Unit = {},
    /** Opens another browser page on top of this one. */
    onOpenPage: (String) -> Unit = {},
    /** Swaps this page for another (the type chips on idea and myth pages). */
    onSwitchPage: (String) -> Unit = {},
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val category = if (page.startsWith("c:")) Category.fromKey(page.removePrefix("c:")) else null
    val author = if (page.startsWith("a:")) page.removePrefix("a:") else null
    val subject = if (page.startsWith("t:")) Subject.fromKey(page.removePrefix("t:")) else null
    val feeling = if (page.startsWith("f:")) Feeling.fromKey(page.removePrefix("f:")) else null
    val group = if (page.startsWith("g:")) QuoteGroup.entries.firstOrNull { it.name == page.removePrefix("g:") } else null
    // Idea, myth and folklore pages get chips to move between the group's types.
    val chipGroup = group ?: category?.group?.takeIf { it == QuoteGroup.IDEAS || it == QuoteGroup.MYTHS || it == QuoteGroup.FOLKLORE }
    val searching = page.startsWith(BrowsePage.SEARCH)
    val all = remember(page) {
        when {
            searching -> repo.custom() + repo.bundled()
            category == Category.CUSTOM -> repo.custom()
            category != null -> repo.bundled().filter { it.category == category }
            subject != null -> repo.bundled().filter { subject.key in it.subjects }
            feeling != null -> Comfort.quotes(context, repo, feeling)
            group != null -> repo.bundled().filter { it.category?.group == group }
            else -> (repo.custom() + repo.bundled()).filter { authorName(it.author) == author }
        }
    }
    var query by rememberSaveable(page) { mutableStateOf(if (searching) page.removePrefix(BrowsePage.SEARCH) else "") }
    // On an author's page, one of their books chosen from "Their books here" shows only its lines.
    var book by rememberSaveable(page) { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(repo.favorites().map { it.text }.toSet()) }
    var opened by remember { mutableStateOf<Quote?>(null) }
    opened?.let { q ->
        QuotePageSheet(
            quote = q,
            onDismiss = { opened = null },
            onShowOnLock = onShow,
            onChanged = { favorites = repo.favorites().map { it.text }.toSet() },
            onOpenAuthor = { if (it != author) onOpenAuthor(it) },
        )
    }
    val shown = remember(all, query, book) {
        val q = query.trim()
        val inBook = if (book != null && author != null) all.filter { AuthorPages.bookOf(it.author, author) == book } else all
        when {
            q.isEmpty() && searching -> emptyList()
            q.isEmpty() -> inBook
            // The same smart matching as Search: words in any order, word forms, best matches first.
            else -> Smart.parse(q).let { sq ->
                inBook.map { it to Smart.score(it.text + " — " + it.author.orEmpty() + " " + it.title.orEmpty(), sq) }
                    .filter { it.second > 0f }.sortedByDescending { it.second }.map { it.first }
            }
        }
    }
    // Authors (with how many quotes each) for the search page.
    val authors = remember(all, searching) {
        if (!searching) emptyList()
        else all.mapNotNull { authorName(it.author) }.groupingBy { it }.eachCount().toList().sortedBy { it.first.lowercase() }
    }
    val subjectCounts = remember(all, searching) {
        if (!searching) emptyMap() else all.flatMap { it.subjects }.groupingBy { it }.eachCount()
    }
    val matchingAuthors = remember(authors, query) {
        val q = query.trim()
        if (q.isEmpty()) authors else authors.filter { it.first.contains(q, ignoreCase = true) }
    }

    Scaffold(containerColor = roomVeil(), contentColor = MaterialTheme.colorScheme.onBackground) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BackArrow(onBack) }
            item {
                Column {
                    if (author != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AuthorPortrait(author)
                            Text(author, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 14.dp))
                        }
                    } else Text(
                        when {
                            searching -> "Explore"
                            feeling != null -> feeling.heading
                            group != null -> group.title
                            category != null && chipGroup != null -> "${chipGroup.title} · ${category.label}"
                            else -> category?.label ?: subject?.label ?: author.orEmpty()
                        },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val bio = remember(page) {
                        if (searching) null
                        else feeling?.intro?.let { AuthorBio(it, null) } ?: AuthorBios.of(context, author ?: group?.title ?: category?.label)
                    }
                    bio?.let {
                        Text(
                            it.short,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 6.dp, bottom = if (it.more == null) 6.dp else 0.dp),
                        )
                        it.more?.let { more ->
                            Column(Modifier.padding(bottom = 6.dp)) { MoreAbout("bio:$page", more, label = "More about their life ›") }
                        }
                    }
                    if (author != null) AuthorInfluences(author) { onOpenPage("influences:$it") }
                    if (author != null) AuthorExtras(author, all, book, onBook = { book = it }, onOpenPage = onOpenPage)
                    Text(
                        when {
                            searching && query.isBlank() -> "${all.size} quotes by ${authors.size} authors. Type a word, a phrase or a name."
                            query.isBlank() && feeling != null -> "${all.size} to read slowly"
                            query.isBlank() && chipGroup == QuoteGroup.MYTHS -> "${all.size} myths"
                            query.isBlank() && chipGroup == QuoteGroup.FOLKLORE -> "${all.size} tales"
                            query.isBlank() && chipGroup == QuoteGroup.IDEAS -> "${all.size} ideas"
                            query.isBlank() && book != null -> "${shown.size} of ${all.size} quotes, from $book"
                            query.isBlank() -> "${all.size} quotes"
                            else -> "${shown.size} of ${all.size} quotes"
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(if (searching) "Search all quotes and authors" else "Search these quotes") },
                )
            }
            if (feeling != null) {
                item { FeelingChips(selected = feeling) { if (it != feeling) onSwitchPage(BrowsePage.feeling(it)) } }
            }
            if (chipGroup != null) {
                // All of the group, or one of its types.
                item {
                    val counts = remember(chipGroup) { repo.bundled().filter { it.category?.group == chipGroup }.groupingBy { it.category }.eachCount() }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = group != null,
                            onClick = { if (group == null) onSwitchPage(BrowsePage.group(chipGroup)) },
                            label = { Text("All \u00B7 ${counts.values.sum()}") },
                        )
                        Category.entries.filter { it.group == chipGroup && (counts[it] ?: 0) > 0 }.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { if (category != c) onSwitchPage(BrowsePage.category(c)) },
                                label = { Text("${c.label} \u00B7 ${counts[c]}") },
                            )
                        }
                    }
                }
            }
            if (searching && query.isBlank()) {
                // Before typing: great ideas and mythology, every subject, then every author A–Z.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val groupCounts = remember { repo.bundled().groupingBy { it.category?.group }.eachCount() }
                        val shelves = listOf(QuoteGroup.IDEAS, QuoteGroup.MYTHS, QuoteGroup.FOLKLORE).filter { (groupCounts[it] ?: 0) > 0 }
                        Text("Explore", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SuggestionChip(onClick = { onOpenPage("dialogues") }, label = { Text("Conversations across time") })
                            SuggestionChip(onClick = { onOpenPage("timeline") }, label = { Text("Who was alive together") })
                            SuggestionChip(onClick = { onOpenPage("themes") }, label = { Text("One idea, many hands") })
                            SuggestionChip(onClick = { onOpenPage("influences") }, label = { Text("Influences") })
                        }
                        if (shelves.isNotEmpty()) {
                            Text("Ideas & myths", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                shelves.forEach { g ->
                                    SuggestionChip(
                                        onClick = { onOpenPage(BrowsePage.group(g)) },
                                        label = { Text("${g.title} \u00B7 ${groupCounts[g]}") },
                                    )
                                }
                            }
                        }
                        Text("Subjects", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Subject.entries.filter { (subjectCounts[it.key] ?: 0) > 0 }.forEach { s ->
                                SuggestionChip(
                                    onClick = { onOpenSubject(s) },
                                    label = { Text("${s.label} \u00B7 ${subjectCounts[s.key]}") },
                                )
                            }
                        }
                        Text("Authors A–Z", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            if (searching) {
                // Authors: all of them A–Z before typing, then the ones whose name matches.
                items(if (query.isBlank()) matchingAuthors else matchingAuthors.take(12)) { (name, count) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = "Open $name") { onOpenAuthor(name) }
                            .padding(vertical = 10.dp),
                    ) {
                        Column {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$count quotes \u00B7 View \u203A",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            items(shown) { quote ->
                var similar by remember(quote.text) { mutableStateOf(false) }
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        quote.title?.let { Text(it, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) }
                        Text(readingText(quote), fontFamily = BookSerif, fontSize = 20.sp, lineHeight = 27.sp, modifier = Modifier.opensQuote { opened = quote })
                        quote.brief?.let { Text("In brief: $it", style = MaterialTheme.typography.bodySmall) }
                        quote.more?.let { MoreAbout(quote.text, it) }
                        quote.title?.let { SpiritAdvice(it, folded = true) }
                        if (quote.isIdea) ReadAtLength(quote)
                        quote.byline?.let { label ->
                            val name = authorName(label)
                            // In a quote type's list, tapping the author opens everything by them.
                            val linked = author == null && name != null
                            Text(
                                "— $label",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (linked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (linked) Modifier.clickable { onOpenAuthor(name!!) } else Modifier,
                            )
                        }
                        QuoteCardActions(quote, quote.text in favorites, similar, { similar = !similar }, { onShow(quote) }) {
                            repo.toggleFavorite(quote)
                            favorites = repo.favorites().map { it.text }.toSet()
                        }
                        if (similar) MoreLikeThisRow(quote) { favorites = repo.favorites().map { it.text }.toSet() }
                    }
                }
            }
        }
    }
}

/** Under a quote in a list: Save and Share by name, and everything else named in one More menu. */
@Composable
internal fun QuoteCardActions(quote: Quote, saved: Boolean, similar: Boolean, onSimilar: () -> Unit, onShow: () -> Unit, onSave: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val speaking by QuoteVoice.speaking.collectAsState()
    var more by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    @Composable fun Named(@DrawableRes icon: Int, label: String, tint: Color, onClick: () -> Unit) = Row(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = quiet, modifier = Modifier.padding(start = 8.dp))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Named(if (saved) R.drawable.ic_favorite else R.drawable.ic_favorite_border, if (saved) "Saved" else "Save", if (saved) Color(0xFFE0566B) else MaterialTheme.colorScheme.primary, onSave)
        Box { Named(R.drawable.ic_share, "Share", MaterialTheme.colorScheme.primary) { sharing = true }; ShareMenu(quote, sharing) { sharing = false } }
        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        if (speaking == quote.text) Named(R.drawable.ic_stop, "Stop", MaterialTheme.colorScheme.primary) { QuoteVoice.toggle(context, quote) }
        Box {
            Named(R.drawable.ic_more_horiz, "More", MaterialTheme.colorScheme.primary) { more = true }
            androidx.compose.material3.DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                @Composable fun Item(@DrawableRes icon: Int, label: String, onClick: () -> Unit) = androidx.compose.material3.DropdownMenuItem(
                    text = { Text(label) }, leadingIcon = { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp)) },
                    onClick = { more = false; onClick() },
                )
                Item(R.drawable.ic_volume_up, "Read aloud") { QuoteVoice.toggle(context, quote) }
                if (remember(quote.text) { MoreLikeThis.has(context, quote) }) Item(R.drawable.ic_hub, if (similar) "Hide lines like this" else "More like this", onSimilar)
                if (remember(quote.text) { QuoteContext.has(context, quote) }) Item(R.drawable.ic_menu_book, "Read it in context") { reading = true }
                Item(R.drawable.ic_lock, "Show on the lock screen now", onShow)
            }
        }
    }
    if (reading) ContextSheet(quote) { reading = false }
}

/** Reads [quote] aloud with the phone's voice; shows Stop while it is being read. */
@Composable
internal fun ReadAloudButton(quote: Quote) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val speaking by QuoteVoice.speaking.collectAsState()
    val reading = speaking == quote.text
    ListAction(if (reading) R.drawable.ic_stop else R.drawable.ic_volume_up, if (reading) "Stop reading" else "Read aloud") {
        QuoteVoice.toggle(context, quote)
    }
}

/** "More about this ›": a great idea's or myth's fuller explanation, folded away until asked for. */
@Composable
internal fun MoreAbout(key: String, more: String, color: Color = Color.Unspecified, label: String = "More about this ›") {
    var open by rememberSaveable(key) { mutableStateOf(false) }
    Column {
        Text(
            if (open) "Less" else label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClickLabel = if (open) "Hide the fuller explanation" else "Show a fuller explanation") { open = !open }
                .padding(vertical = 8.dp),
        )
        if (open) Text(more, style = MaterialTheme.typography.bodyMedium, lineHeight = 22.sp, color = color, modifier = Modifier.padding(top = 2.dp))
    }
}

/**
 * A quote's shown text, with the words being read aloud gently highlighted while the voice reads this quote.
 */
@Composable
internal fun readingText(quote: Quote): androidx.compose.ui.text.AnnotatedString {
    val speaking by QuoteVoice.speaking.collectAsState()
    val range by QuoteVoice.reading.collectAsState()
    val text = quote.shownText
    val mark = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    val active = speaking == quote.text
    val context = androidx.compose.ui.platform.LocalContext.current
    // Words with a richer original are underlined; tapping one opens "the word behind the word".
    val words = remember(text, quote.category) {
        runCatching { Words.find(Words.all(context), text, quote.category?.key) }.getOrDefault(emptyList())
    }
    val linkColor = MaterialTheme.colorScheme.primary
    return remember(text, active, range, mark, words, linkColor) {
        androidx.compose.ui.text.buildAnnotatedString {
            append(text)
            words.forEach { (start, end, word) ->
                addLink(
                    androidx.compose.ui.text.LinkAnnotation.Clickable(
                        tag = "word-${word.id}",
                        styles = androidx.compose.ui.text.TextLinkStyles(
                            style = androidx.compose.ui.text.SpanStyle(
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                color = linkColor,
                            ),
                        ),
                        linkInteractionListener = { Words.opened.value = word },
                    ),
                    start, end,
                )
            }
            val r = range
            if (active && r != null && r.first >= 0 && r.last < text.length && r.first <= r.last) {
                addStyle(androidx.compose.ui.text.SpanStyle(background = mark), r.first, r.last + 1)
            }
        }
    }
}
