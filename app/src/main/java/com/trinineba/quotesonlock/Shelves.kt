package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A row of ideas or tales under one heading. */
class IdeaShelf(val title: String, val titles: List<String>)

/** Great ideas, and Myths and folktales, laid out in shelves (res/raw/shelves.txt for the places and themes). */
object Shelves {
    /** How many stand on a shelf before "All". */
    const val SHOWN = 12

    /** The lines of shelves.txt that start with [kind]: P for places, T for themes. */
    fun parse(lines: Sequence<String>, kind: String): List<IdeaShelf> = lines.filter { it.startsWith("$kind|") }
        .map { it.split('|') }.filter { it.size == 3 }.map { IdeaShelf(it[1], it[2].split(';')) }.toList()

    private fun read(context: Context, kind: String): List<IdeaShelf> =
        context.resources.openRawResource(R.raw.shelves).bufferedReader().useLines { parse(it, kind) }

    fun places(context: Context) = read(context, "P")
    fun themes(context: Context) = read(context, "T")

    /** One shelf for each kind in [groups], the ones with a drawing first, starting at a different place each day. */
    fun kinds(all: List<Quote>, groups: Set<QuoteGroup>, day: Long): List<IdeaShelf> = Category.entries
        .filter { it.group in groups && it != Category.IDEA_THINGS }
        .map { c ->
            val (drawn, plain) = all.filter { it.category == c }.mapNotNull { it.title }.partition { HowMotion.of(it) != null }
            IdeaShelf(c.label, turn(drawn, day) + turn(plain, day * 7))
        }.filter { it.titles.isNotEmpty() }

    private fun turn(l: List<String>, by: Long): List<String> = if (l.isEmpty()) l else (by.mod(l.size)).let { l.drop(it) + l.take(it) }

    /** The one at the top of the page today: always one with a drawing. */
    fun ofTheDay(all: List<Quote>, day: Long): Quote? = all.filter { it.title != null && HowMotion.of(it.title) != null }.let { if (it.isEmpty()) null else it[(day * 17).mod(it.size)] }
}

/** One still frame of the hand-drawn picture for [ref]. */
@Composable
internal fun SceneStill(ref: String, scene: HowScene, modifier: Modifier, words: Boolean = true) {
    val measurer = rememberTextMeasurer()
    val cs = MaterialTheme.colorScheme
    val at = remember(ref) { if (ref in HowScenes.tales) 3.4f else 6f }
    Canvas(modifier.aspectRatio(HowMotion.W / HowMotion.H).clipToBounds().clearAndSetSemantics { }) {
        scene.draw(HandPen(this, measurer, cs.onSurface, cs.primary, cs.onSurfaceVariant, size.width / HowMotion.W, 3, words), at)
    }
}

/** Lets a row inside the page's 16 dp margins run to both edges of the screen. */
internal fun Modifier.edgeToEdge() = layout { m, c ->
    val by = 16.dp.roundToPx()
    val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * by, maxWidth = c.maxWidth + 2 * by))
    layout(c.maxWidth, p.height) { p.place(-by, 0) }
}

private fun line(q: Quote): String = q.brief ?: q.text

@Composable
private fun ShelfTile(q: Quote, onOpen: () -> Unit) {
    val title = q.title ?: return
    val scene = HowMotion.of(title)
    SoftCard(Modifier.width(if (scene != null) 188.dp else 160.dp).height(180.dp), onClick = onOpen) { Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (scene != null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { SceneStill(title, scene, Modifier, words = false) }
            Text(title, fontFamily = BookSerif, fontSize = 17.sp, lineHeight = 21.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        } else {
            Text(title, fontFamily = BookSerif, fontSize = 18.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(line(q), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 5, overflow = TextOverflow.Ellipsis)
        }
    } }
}

/** A title and its first line, for a whole shelf or for search. */
@Composable
private fun ShelfRow(q: Quote, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open ${q.title}", onClick = onOpen)) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(q.title.orEmpty(), fontFamily = BookSerif, fontSize = 18.sp)
            Text(line(q), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

/** Great ideas ([myths] false) or Myths and folktales: today's one with its picture, then shelves to look along. */
@Composable
fun ShelvesScreen(myths: Boolean, onBack: () -> Unit, onOpenAuthor: (String) -> Unit, onShowOnLock: (Quote) -> Unit) {
    val context = LocalContext.current
    val day = remember { OccasionDay.date().toEpochDay() }
    val groups = if (myths) setOf(QuoteGroup.MYTHS, QuoteGroup.FOLKLORE) else setOf(QuoteGroup.IDEAS)
    val all = remember(myths) { QuoteRepository(context).bundled().filter { it.category?.group in groups && it.category != Category.IDEA_THINGS && it.title != null } }
    val byTitle = remember(all) { all.associateBy { it.title!! } }
    var by by rememberSaveable { mutableStateOf("place") }
    var query by rememberSaveable { mutableStateOf("") }
    var shelf by rememberSaveable { mutableStateOf<String?>(null) }
    var opened by remember { mutableStateOf<Quote?>(null) }
    val shelves = remember(all, by) {
        when {
            !myths || by == "kind" -> Shelves.kinds(all, groups, day)
            by == "theme" -> Shelves.themes(context)
            else -> Shelves.places(context)
        }
    }
    opened?.let { q -> QuotePageSheet(quote = q, onDismiss = { opened = null }, onShowOnLock = onShowOnLock, onOpenAuthor = { opened = null; onOpenAuthor(it) }) }

    shelves.firstOrNull { it.title == shelf }?.let { s ->
        ToolScreen(s.title, onBack = { shelf = null }) {
            item { Text("${s.titles.size} " + if (myths) "stories" else "ideas", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            rows(s.titles.sorted().mapNotNull { byTitle[it] }) { opened = it }
        }
        return
    }
    val found = remember(query, all) {
        if (query.isBlank()) emptyList() else Smart.parse(query.trim()).let { sq ->
            all.map { it to Smart.score(it.title + " " + it.text + " " + it.author.orEmpty(), sq) }.filter { it.second > 0f }.sortedByDescending { it.second }.map { it.first }.take(60)
        }
    }
    ToolScreen(if (myths) "Myths and folktales" else "Great ideas", onBack) {
        item(key = "search") {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                placeholder = { Text(if (myths) "Search ${all.size} stories" else "Search ${all.size} ideas") },
            )
        }
        if (query.isNotBlank()) {
            if (found.isEmpty()) item { Text("Nothing with those words. Try a name or a place.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            rows(found) { opened = it }
            return@ToolScreen
        }
        Shelves.ofTheDay(all, day)?.let { q ->
            item(key = "today") {
                SoftCard(Modifier.fillMaxWidth(), onClick = { opened = q }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SceneStill(q.title!!, HowMotion.of(q.title)!!, Modifier.fillMaxWidth())
                        Text(if (myths) "Today's story" else "Today's idea", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(q.title, fontFamily = BookSerif, fontSize = 25.sp)
                        Text(line(q), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (myths) item(key = "by") {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("place" to "By place", "theme" to "By theme", "kind" to "By kind").forEach { (k, label) -> FilterChip(selected = by == k, onClick = { by = k }, label = { Text(label) }) }
            }
        }
        shelves.forEach { s ->
            item(key = "s-" + s.title) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(
                            "All ${s.titles.size} ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = "All of ${s.title}") { shelf = s.title }.padding(horizontal = 6.dp, vertical = 10.dp),
                        )
                    }
                    LazyRow(Modifier.edgeToEdge(), horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                        items(s.titles.take(Shelves.SHOWN).mapNotNull { byTitle[it] }, key = { it.title!! }) { q -> ShelfTile(q) { opened = q } }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.rows(list: List<Quote>, onOpen: (Quote) -> Unit) {
    items(list, key = { "r-" + it.title }) { q -> ShelfRow(q) { onOpen(q) } }
}
