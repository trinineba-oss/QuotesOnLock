package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "More like this": for each quote, idea and myth, the lines in the collection that speak to the same thing, each by
 * a different author. The matches were worked out once, when the app was built, by comparing the meaning of every
 * line (res/raw/similar.txt), so nothing runs or downloads on the phone. Lines from authors switched off with the
 * "modern authors" switch are left out, and the matches you have saved as favourites come first.
 */
object MoreLikeThis {
    private const val SHOWN = 6

    @Volatile private var matches: Map<Int, IntArray>? = null
    @Volatile private var byKey: Map<Int, Quote>? = null

    // Two locks: the matches are a small file of their own, and must never wait for the whole collection to be read.
    private val matchesLock = Any()
    private val byKeyLock = Any()

    /** Whether the matches are read, so asking for them takes no time. */
    val ready: Boolean get() = matches != null

    /** For tests: as when the app has just opened. */
    internal fun forget() { matches = null; byKey = null }

    fun key(text: String): Int = QuoteData.wordsKey(text).hashCode()

    private fun matches(context: Context): Map<Int, IntArray> = matches ?: synchronized(matchesLock) {
        matches ?: context.applicationContext.resources.openRawResource(R.raw.similar).bufferedReader().useLines { lines ->
            val map = HashMap<Int, IntArray>(16_000)
            lines.forEach { line ->
                if (line.isBlank() || line.startsWith("#")) return@forEach
                val parts = line.trim().split(' ')
                val keys = parts.mapNotNull { it.toIntOrNull(36) }
                if (keys.size > 1) map.putIfAbsent(keys[0], keys.drop(1).toIntArray())
            }
            map
        }.also { matches = it }
    }

    private fun byKey(context: Context): Map<Int, Quote> = byKey ?: synchronized(byKeyLock) {
        byKey ?: HashMap<Int, Quote>(16_000).apply {
            QuoteRepository(context).bundled().forEach { putIfAbsent(key(it.text), it) }
        }.also { byKey = it }
    }

    /** Loads the matches ahead of time (called from the background preload). */
    fun warmUp(context: Context) {
        runCatching { matches(context); byKey(context) }
    }

    fun has(context: Context, quote: Quote): Boolean =
        quote.category != Category.CUSTOM && matches(context).containsKey(key(quote.text))

    /** The keys of [quote]'s matches, nearest first, before any filtering. */
    fun nearest(context: Context, quote: Quote): IntArray = matches(context)[key(quote.text)] ?: IntArray(0)

    fun of(context: Context, quote: Quote): List<Quote> {
        val keys = matches(context)[key(quote.text)] ?: return emptyList()
        val all = byKey(context)
        val on = QuotePrefs(context).enabledCategories
        val hidden: Set<Category?> = Category.MODERN.filter { it !in on }.toSet()
        val favorites: Set<String> = QuoteRepository(context).favorites().map { QuoteData.wordsKey(it.text) }.toSet()
        val found: List<Quote> = keys.toList().mapNotNull { k -> all[k] }.filter { q -> q.category !in hidden }
        val saved: List<Quote> = found.filter { q -> QuoteData.wordsKey(q.text) in favorites }
        val rest: List<Quote> = found.filter { q -> QuoteData.wordsKey(q.text) !in favorites }
        return (saved + rest).take(SHOWN)
    }
}

/** The opening of a match, short enough for a card. */
private fun cardText(quote: Quote): String {
    val text = quote.title?.let { "$it. ${quote.text}" } ?: quote.text
    return if (quote.title != null) text else inCurly(text)
}

@Composable
private fun MatchCard(quote: Quote, modifier: Modifier = Modifier, lines: Int = 4, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                cardText(quote),
                fontFamily = BookSerif,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                maxLines = lines,
                overflow = TextOverflow.Ellipsis,
            )
            quote.byline?.let {
                Text(
                    "— $it",
                    fontFamily = BookSerif,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The matches for [start] in a sheet. Tapping one makes it the new centre, with its own matches; the trail at the
 * top shows the way you have come, and tapping a step in it goes back there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreLikeThisSheet(start: Quote, onDismiss: () -> Unit, onFavoritesChanged: () -> Unit = {}, showStart: Boolean = false) {
    val context = LocalContext.current
    val repo = remember { QuoteRepository(context) }
    val trail = remember(start.text) { mutableStateListOf(start) }
    val current = trail.last()
    val found = remember(current.text) { MoreLikeThis.of(context, current) }
    var favorites by remember { mutableStateOf(repo.favorites().map { it.text }.toSet()) }
    val scroll = rememberScrollState()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 28.dp).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("More like this", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            if (trail.size > 1 || showStart) {
                // The way you have come: tap a step to go back to it.
                if (trail.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    trail.forEachIndexed { i, q ->
                        if (i > 0) Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val here = i == trail.lastIndex
                        Surface(
                            onClick = { while (trail.size > i + 1) trail.removeAt(trail.lastIndex) },
                            enabled = !here,
                            shape = RoundedCornerShape(12.dp),
                            color = if (here) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                authorName(q.byline) ?: q.title ?: "…",
                                style = MaterialTheme.typography.labelMedium.let { if (here) it.copy(shadow = null) else it },
                                color = if (here) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                // The line you are on now, in full, with its own actions.
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        current.title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                        Text(readingText(current), fontFamily = BookSerif, fontSize = 16.sp, lineHeight = 23.sp)
                        current.byline?.let { Text("— $it", fontFamily = BookSerif, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            ReadAloudButton(current)
                            ContextListAction(current)
                            ShareListAction(current)
                            val saved = current.text in favorites
                            ListAction(
                                if (saved) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                                if (saved) "Remove from saved quotes" else "Save this quote",
                                tint = if (saved) Color(0xFFE0566B) else null,
                            ) {
                                repo.toggleFavorite(current)
                                favorites = repo.favorites().map { it.text }.toSet()
                                onFavoritesChanged()
                            }
                        }
                    }
                }
                Text("And these speak to it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (found.isEmpty()) {
                Text("No close matches for this one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            found.forEach { match ->
                MatchCard(match, Modifier.fillMaxWidth()) { trail.add(match) }
            }
            if (found.isNotEmpty()) {
                Text(
                    "Tap one to follow it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

/** The home card's "More like this" button. */
@Composable
fun MoreLikeThisAction(quote: Quote?, onFavoritesChanged: () -> Unit = {}) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val available = remember(quote?.text) { quote != null && MoreLikeThis.has(context, quote) }
    // Always in its place and drawn like Save and More (a dimmed button looked switched off);
    // when nothing is close to this quote, it says so instead.
    QuoteAction(R.drawable.ic_hub, "More like this", enabled = quote != null, wide = 108) {
        if (available) open = true
        else android.widget.Toast.makeText(context, "Nothing close to this one yet. Swipe for the next quote.", android.widget.Toast.LENGTH_SHORT).show()
    }
    if (open && quote != null) MoreLikeThisSheet(quote, { open = false }, onFavoritesChanged)
}

/** In quote lists: a small row of matches under the quote, opened and closed by its icon. */
@Composable
fun MoreLikeThisListAction(quote: Quote, open: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val available = remember(quote.text) { MoreLikeThis.has(context, quote) }
    if (!available) return
    ListAction(R.drawable.ic_hub, if (open) "Hide more like this" else "More like this", tint = if (open) MaterialTheme.colorScheme.tertiary else null, onClick = onToggle)
}

/** The row itself, shown under a quote in a list while its "More like this" icon is on. */
@Composable
fun MoreLikeThisRow(quote: Quote, onFavoritesChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val found = remember(quote.text) { MoreLikeThis.of(context, quote) }
    var opened by remember { mutableStateOf<Quote?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("More like this", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            found.forEach { match ->
                MatchCard(match, Modifier.width(230.dp), lines = 5) { opened = match }
            }
        }
    }
    opened?.let { MoreLikeThisSheet(it, { opened = null }, onFavoritesChanged, showStart = true) }
}

// ---- Echoes -------------------------------------------------------------------------------------

/**
 * A line you have saved that [quote] closely echoes (one of its three nearest matches), or null. Nothing is
 * shown for a quote that is itself a favourite, so the note stays a small surprise.
 */
fun MoreLikeThis.echo(context: Context, quote: Quote, favorites: List<Quote>): Quote? {
    if (quote.category == Category.CUSTOM || favorites.isEmpty()) return null
    val saved = favorites.associateBy { key(it.text) }
    if (key(quote.text) in saved) return null
    return nearest(context, quote).take(3).firstNotNullOfOrNull { saved[it] }
}

/** Under the home card's quote: a quiet note when it echoes something you saved. Tap it to see both. */
@Composable
fun EchoNote(quote: Quote, favorites: List<Quote>, onReflect: (Quote, Quote) -> Unit) {
    val context = LocalContext.current
    // Just after the app opens the matches are still being read; the note joins the card when they are, and the screen never waits.
    fun find() = runCatching { MoreLikeThis.echo(context, quote, favorites) }.getOrNull()
    var found by remember(quote.text, favorites) { mutableStateOf(if (MoreLikeThis.ready) find() else null) }
    androidx.compose.runtime.LaunchedEffect(quote.text, favorites) {
        if (found == null) found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { find() }
    }
    val echo = found ?: return
    val savedAt = remember(echo.text, favorites) { QuoteRepository(context).favoriteSavedTimes()[QuoteData.wordsKey(echo.text)] }
    var open by remember(quote.text) { mutableStateOf(false) }
    val amber = Color(0xFFFFE2B0)
    val heading = "↺ Echoes a line you saved" + (savedAt?.let { " in " + savedWhen(it) } ?: "")
    Surface(
        onClick = { open = true },
        shape = RoundedCornerShape(14.dp),
        color = amber.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, amber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(heading, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
            Text(cardText(echo), fontFamily = BookSerif, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            echo.byline?.let { Text("— $it", fontFamily = BookSerif, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
    if (open) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Two voices, one thought") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(quote, echo).forEach { q ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(q.shownText, fontFamily = BookSerif, fontSize = 16.sp, lineHeight = 22.sp)
                            q.byline?.let { Text("— $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { open = false; onReflect(quote, echo) }) { Text("Write about these") } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { open = false }) { Text("Close") } },
        )
    }
}

/** "March", or "March 2025" when it was another year. */
private fun savedWhen(time: Long): String {
    val then = java.util.Calendar.getInstance().apply { timeInMillis = time }
    val now = java.util.Calendar.getInstance()
    val pattern = if (then.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)) "MMMM" else "MMMM yyyy"
    return java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).format(then.time)
}
