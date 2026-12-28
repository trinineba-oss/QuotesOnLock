package com.trinineba.quotesonlock

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.TextButton
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * What the reader on Today is reading: every quote in the usual rotation, your saved quotes (or one collection),
 * one author, a subject or a feeling. Kept as a short string in the preferences, so it lasts until changed.
 */
sealed class ReadingThread(val key: String) {
    data object All : ReadingThread("all")
    data class Saved(val collection: String?) : ReadingThread(if (collection == null) "saved" else "saved:$collection")
    data class Author(val name: String) : ReadingThread("author:$name")
    data class Topic(val subject: Subject) : ReadingThread("subject:${subject.key}")
    data class Mood(val feeling: Feeling) : ReadingThread("feeling:${feeling.key}")
    data class Special(val occasion: Occasion) : ReadingThread("occasion:${occasion.key}")

    /** What the pill at the top of Today says. */
    val label: String
        get() = when (this) {
            All -> "All quotes"
            is Saved -> collection ?: "Saved"
            is Author -> name
            is Topic -> subject.label
            is Mood -> feeling.label
            is Special -> occasion.label
        }

    companion object {
        fun parse(key: String?): ReadingThread = when {
            key == null || key == "all" -> All
            key == "saved" -> Saved(null)
            key.startsWith("saved:") -> Saved(key.removePrefix("saved:"))
            key.startsWith("author:") -> Author(key.removePrefix("author:"))
            key.startsWith("subject:") -> Subject.fromKey(key.removePrefix("subject:"))?.let { Topic(it) } ?: All
            key.startsWith("feeling:") -> Feeling.fromKey(key.removePrefix("feeling:"))?.let { Mood(it) } ?: All
            key.startsWith("occasion:") -> Occasion.fromKey(key.removePrefix("occasion:"))?.let { Special(it) } ?: All
            else -> All
        }
    }
}

/** The reader on Today: what it reads, and how it picks the next quote. */
object Reader {
    private const val KEY = "reader_thread"
    private const val PICTURE_KEY = "reader_picture_each"

    /** How many quotes back the reader lets you scroll. */
    const val BACK = 40

    fun thread(prefs: QuotePrefs): ReadingThread = ReadingThread.parse(prefs.raw.getString(KEY, null))
    fun setThread(prefs: QuotePrefs, thread: ReadingThread) = prefs.raw.edit().putString(KEY, thread.key).apply()

    /** "Change the picture with each quote" (Appearance): off by default, so your one theme stays. */
    /** What sits behind quotes on Today: the theme (quieted), a new picture with each quote, or a plain page. */
    const val THEME = "theme"
    const val EACH = "each"
    const val PLAIN = "plain"
    private const val BACKDROP_KEY = "reader_backdrop"

    fun backdrop(prefs: QuotePrefs): String =
        prefs.raw.getString(BACKDROP_KEY, null)?.takeIf { it in listOf(THEME, EACH, PLAIN) }
            ?: if (prefs.raw.getBoolean(PICTURE_KEY, false)) EACH else THEME

    fun setBackdrop(prefs: QuotePrefs, value: String) {
        prefs.raw.edit().putString(BACKDROP_KEY, value).putBoolean(PICTURE_KEY, value == EACH).apply()
        if (value != EACH) ReaderPicture.override.value = null
    }

    /** Whether [q], in the middle of the screen, leaves the lower third of the picture clear. */
    fun roomBelow(q: Quote): Boolean = q.title == null && q.text.length <= 170

    fun pictureEach(prefs: QuotePrefs): Boolean = backdrop(prefs) == EACH

    /** The quotes a thread reads from, or null for All (which follows the usual rotation). */
    fun lines(thread: ReadingThread, repo: QuoteRepository, context: Context): List<Quote>? = when (thread) {
        ReadingThread.All -> null
        is ReadingThread.Saved -> repo.playlist(thread.collection.orEmpty())
        is ReadingThread.Author -> (repo.custom() + repo.bundled()).filter { authorName(it.author) == thread.name }
        is ReadingThread.Topic -> repo.bundled().filter { thread.subject.key in it.subjects }
        is ReadingThread.Mood -> Comfort.quotes(context, repo, thread.feeling)
        is ReadingThread.Special -> Occasions.shelves(context, repo.bundled())[thread.occasion].orEmpty()
    }

    /**
     * The next line from [lines]: one not among [recent] (what the reader already holds), never [last] again when
     * there's any choice. A short thread starts over once it has all been read.
     */
    fun pick(lines: List<Quote>, recent: Set<String>, last: String?, random: kotlin.random.Random = kotlin.random.Random): Quote? {
        if (lines.isEmpty()) return null
        val fresh = lines.filter { it.text !in recent && it.text != last }
        val choice = fresh.ifEmpty { lines.filter { it.text != last } }.ifEmpty { lines }
        return choice[random.nextInt(choice.size)]
    }

    /** The quote to lay out after [after] in [thread]. */
    fun next(thread: ReadingThread, repo: QuoteRepository, context: Context, after: Quote?, recent: Set<String>): Quote? {
        val lines = lines(thread, repo, context) ?: return repo.peekNext(after)
        return pick(lines, recent, after?.text) ?: repo.peekNext(after)
    }

    /** Every author with lines in the app, A to Z, with how many lines each has. */
    fun authors(repo: QuoteRepository): List<Pair<String, Int>> =
        (repo.custom() + repo.bundled()).mapNotNull { authorName(it.author) }.groupingBy { it }.eachCount()
            .toList().sortedBy { it.first.lowercase() }

    /**
     * The one quiet line under the quote on Today, in order of what matters most: an update waiting, what's new, quotes
     * paused, quotes not reaching the lock screen, then the ritual or wind-down of the hour. Null: nothing to say.
     */
    /** Quotes read in one sitting before the gentle stopping card. */
    const val LONG_RUN = 30

    enum class Line { UPDATE, WHATS_NEW, PAUSED, LOCK_OFF, MORNING, MIDDAY, EVENING, TONIGHT }

    fun line(update: Boolean, whatsNew: Boolean, paused: Boolean, lockOff: Boolean, ritual: RitualKind?, tonight: Boolean): Line? = when {
        update -> Line.UPDATE
        whatsNew -> Line.WHATS_NEW
        paused -> Line.PAUSED
        lockOff -> Line.LOCK_OFF
        tonight -> Line.TONIGHT
        ritual == RitualKind.MORNING -> Line.MORNING
        ritual == RitualKind.MIDDAY -> Line.MIDDAY
        ritual == RitualKind.EVENING -> Line.EVENING
        else -> null
    }
}

/** A picture chosen for the quote on screen, when "Change the picture with each quote" is on; null: your own theme. */
object ReaderPicture {
    val override = mutableStateOf<AppTheme?>(null)

    /** A different picture from the theme groups, never the one showing now. */
    fun another(showing: AppTheme?, random: kotlin.random.Random = kotlin.random.Random): AppTheme? {
        val all = ThemeGroups.groups.flatMap { it.second }.distinct().filter { it != showing }
        return all.takeIf { it.isNotEmpty() }?.let { it[random.nextInt(it.size)] }
    }
}

/** The pill at the top of Today: what you're reading, and a tap to change it. */
@Composable
internal fun ReaderPill(thread: ReadingThread, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClickLabel = "Choose what to read", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(thread.label, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
        Text("▾", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
    }
}

/** The sheet behind the pill: everything, saved, an author, a subject or a feeling. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ReaderThreadSheet(
    current: ReadingThread,
    repo: QuoteRepository,
    onPick: (ReadingThread) -> Unit,
    onDismiss: () -> Unit,
) {
    var choosingAuthor by rememberSaveable { mutableStateOf(false) }
    val saved = remember { repo.favorites().size }
    val collections = remember { repo.collections() }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        if (choosingAuthor) {
            var query by rememberSaveable { mutableStateOf("") }
            val authors = remember { Reader.authors(repo) }
            val shown = remember(query) { if (query.isBlank()) authors else authors.filter { it.first.contains(query.trim(), ignoreCase = true) } }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("An author", fontFamily = BookSerif, fontSize = 22.sp, modifier = Modifier.padding(bottom = 12.dp))
                OutlinedTextField(query, { query = it }, singleLine = true, placeholder = { Text("Search authors") }, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp).padding(top = 8.dp)) {
                    items(shown, key = { it.first }) { (name, n) ->
                        SheetRow(name, "$n", current == ReadingThread.Author(name)) { onPick(ReadingThread.Author(name)) }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            return@ModalBottomSheet
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("What would you like to read?", fontFamily = BookSerif, fontSize = 22.sp, modifier = Modifier.padding(bottom = 6.dp))
            SheetRow("All quotes", null, current == ReadingThread.All) { onPick(ReadingThread.All) }
            if (saved > 0) SheetRow("Saved", "$saved", current == ReadingThread.Saved(null)) { onPick(ReadingThread.Saved(null)) }
            collections.forEach { c -> SheetRow(c, null, current == ReadingThread.Saved(c)) { onPick(ReadingThread.Saved(c)) } }
            SheetRow("An author…", (current as? ReadingThread.Author)?.name, current is ReadingThread.Author) { choosingAuthor = true }
            Text("An occasion", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Occasion.entries.forEach { o ->
                    FilterChip(selected = current == ReadingThread.Special(o), onClick = { onPick(ReadingThread.Special(o)) }, label = { Text(o.label) })
                }
            }
            Text("A subject", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Subject.entries.forEach { s ->
                    FilterChip(selected = current == ReadingThread.Topic(s), onClick = { onPick(ReadingThread.Topic(s)) }, label = { Text(s.label) })
                }
            }
            Text("A feeling", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Feeling.entries.forEach { f ->
                    FilterChip(selected = current == ReadingThread.Mood(f), onClick = { onPick(ReadingThread.Mood(f)) }, label = { Text(f.label) })
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SheetRow(title: String, detail: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = title, onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Text("✓", color = MaterialTheme.colorScheme.primary)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
}

/** The one quiet line above the tab bar on Today. */
@Composable
internal fun ReaderLine(text: String, action: String?, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(16.dp))
            .background(QuietRoom.DEEP.copy(alpha = 0.55f))
            .clickable(onClickLabel = action ?: text, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        action?.let { Text(it, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge, color = QuietRoom.GOLD) }
    }
}

/** A round button on the reader's side rail, with its label underneath. */
@Composable
internal fun RailButton(icon: Int, label: String, tint: Color? = null, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(22.dp))
                .clickable(onClickLabel = label, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(icon), contentDescription = label, tint = tint ?: QuietRoom.INK.copy(alpha = 0.82f), modifier = Modifier.size(22.dp)) }
        Text(label, fontSize = 11.sp, color = QuietRoom.INK.copy(alpha = 0.7f), style = androidx.compose.ui.text.TextStyle(shadow = QuietRoom.SHADOW))
    }
}

/**
 * The quiet room: the look of the reshaped app. The picture is the room you read in, not something happening in it:
 * on Today it sits under a soft dark wash and moves slowly; off Today it becomes a deep, blurred, still tint.
 */
object QuietRoom {
    /** Light ink for words set on the picture, and the gold of bylines. */
    val INK = Color(0xFFECE7DF)
    val GOLD = Color(0xFFD9BD86)
    /** The deep tone the picture sinks into, and the plain page. */
    val DEEP = Color(0xFF101318)
    val PAGE = Color(0xFF15171C)
    /** Off Today: how far the picture blurs (dp) and darkens. */
    const val BLUR = 28f
    const val DIM = 0.62f
    /** Moving themes move at this share of their speed. */
    const val PACE = 0.6f
    /** A soft shadow under light words, for the bright parts of a picture. */
    val SHADOW = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(0f, 2f), 14f)
    /** On Today: lighter at the top, deeper where the quote and the bar sit. */
    val wash = androidx.compose.ui.graphics.Brush.verticalGradient(
        0f to DEEP.copy(alpha = 0.5f),
        0.4f to DEEP.copy(alpha = 0.5f),
        0.75f to DEEP.copy(alpha = 0.74f),
        1f to DEEP.copy(alpha = 0.92f),
    )

    /** The same, but light at the foot, where someone is: Evey on the lake's bank, or Van Gogh among the flowers. */
    val company = androidx.compose.ui.graphics.Brush.verticalGradient(
        0f to DEEP.copy(alpha = 0.5f),
        0.55f to DEEP.copy(alpha = 0.5f),
        0.74f to DEEP.copy(alpha = 0.16f),
        0.86f to DEEP.copy(alpha = 0.16f),
        1f to DEEP.copy(alpha = 0.6f),
    )
}


/** The first-time hint on Today, fading in after a moment: there is always another quote below. */
@Composable
internal fun ReaderSwipeHint() {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val a by androidx.compose.animation.core.animateFloatAsState(
        if (shown) 1f else 0f,
        if (Moves.still.value) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(600, delayMillis = 1000, easing = Moves.ease),
        label = "hint",
    )
    Row(
        Modifier.padding(bottom = 10.dp).graphicsLayer { alpha = a },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_arrow_back), contentDescription = null, tint = QuietRoom.INK.copy(alpha = 0.75f),
            modifier = Modifier.size(16.dp).rotate(90f),
        )
        Text(
            "Swipe up for the next quote",
            style = MaterialTheme.typography.labelLarge.copy(shadow = QuietRoom.SHADOW),
            color = QuietRoom.INK.copy(alpha = 0.85f),
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

/** After a long run of quotes: one quiet card offering to keep this one, then reading carries on. */
@Composable
internal fun ReaderPauseCard(saved: Boolean, onKeep: () -> Unit, onRead: () -> Unit) {
    Column(
        Modifier.padding(horizontal = 24.dp).padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(QuietRoom.DEEP.copy(alpha = 0.72f)).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text("That's a lot of lines today", style = MaterialTheme.typography.titleSmall, color = QuietRoom.INK)
        Text(
            if (saved) "This one is kept. Take it with you, or read on." else "Is this one worth keeping before you go on?",
            style = MaterialTheme.typography.bodySmall, color = QuietRoom.INK.copy(alpha = 0.75f),
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
            if (!saved) TextButton(onClick = onKeep) { Text("Keep this one", color = QuietRoom.GOLD) }
            TextButton(onClick = onRead) { Text("Keep reading", color = QuietRoom.INK.copy(alpha = 0.85f)) }
        }
    }
}
