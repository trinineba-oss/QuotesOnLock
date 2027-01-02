package com.trinineba.quotesonlock

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Help: a home with its own search, the questions people ask first, topics by part of the app, and short articles
 * that use the screens' own names and open the right place. The articles and the settings search can find live in
 * res/raw/help.txt; the app's main search shows them too.
 */

sealed class HelpPart {
    class Para(val text: String) : HelpPart()
    class Step(val n: Int, val text: String) : HelpPart()
    class Phone(val phone: String, val text: String) : HelpPart()
    class Toggle(val which: String) : HelpPart()
    class Go(val label: String, val route: String) : HelpPart()
    class Head(val text: String) : HelpPart()
    /** A row that opens a feature and says where it lives; [whereSimple] when Simple puts it elsewhere. */
    class Feature(val name: String, val line: String, val route: String, val where: String, val whereSimple: String) : HelpPart()
}

class HelpArticle(
    val key: String,
    val topic: String,
    val title: String,
    val summary: String,
    val words: String,
    val parts: List<HelpPart>,
    val related: List<String>,
) {
    /** All the article's words, for search. */
    val body: String get() = parts.joinToString(" ") {
        when (it) {
            is HelpPart.Para -> it.text
            is HelpPart.Step -> it.text
            is HelpPart.Phone -> it.phone + " " + it.text
            is HelpPart.Go -> it.label
            is HelpPart.Toggle -> ""
            is HelpPart.Head -> it.text
            is HelpPart.Feature -> it.name + " " + it.line
        }
    }
}

/** A setting the search can find: where it is, how to get there, and (for the lock screen) a switch right there. */
class HelpSetting(val title: String, val where: String, val route: String, val words: String, val toggle: String?)

class HelpTopic(val key: String, val title: String, val subtitle: String)

class HelpBook(val articles: List<HelpArticle>, val settings: List<HelpSetting>, val common: List<String>) {
    fun article(key: String) = articles.firstOrNull { it.key == key }
}

class HelpResults(val settings: List<HelpSetting> = emptyList(), val articles: List<HelpArticle> = emptyList()) {
    val size: Int get() = settings.size + articles.size
}

object Help {
    val topics = listOf(
        HelpTopic("today", "Today", "Your quote"),
        HelpTopic("discover", "Discover", "Read & explore"),
        HelpTopic("yours", "Yours", "What you keep"),
        HelpTopic("solace", "Haven", "Calm & sleep"),
        HelpTopic("lock", "Lock screen", "& widgets"),
        HelpTopic("settings", "Settings", "& backup"),
    )

    /** The article that lists what the app can do, shown at the top of Help home. */
    const val FEATURES = "features"

    /** The route kinds an article's button or a setting may use (checked by the tests). */
    val routeKinds = setOf("page", "appearance", "tool", "focus", "browse", "phone", "url", "help")

    fun parse(lines: List<String>): HelpBook {
        val articles = mutableListOf<HelpArticle>()
        val settings = mutableListOf<HelpSetting>()
        val common = mutableListOf<String>()
        var head: List<String>? = null
        var parts = mutableListOf<HelpPart>()
        var related = emptyList<String>()
        fun close() {
            head?.let { h -> articles += HelpArticle(h[1], h[2], h[3], h.getOrElse(4) { "" }, h.getOrElse(5) { "" }, parts, related) }
            head = null; parts = mutableListOf(); related = emptyList()
        }
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val f = line.split('|')
            when (f[0]) {
                "Q" -> common += f[1]
                "A" -> { close(); head = f }
                "P" -> parts += HelpPart.Para(f[1])
                "N" -> parts += HelpPart.Step(parts.count { it is HelpPart.Step } + 1, f[1])
                "PH" -> parts += HelpPart.Phone(f[1], f[2])
                "SW" -> parts += HelpPart.Toggle(f[1])
                "GO" -> parts += HelpPart.Go(f[1], f[2])
                "H" -> parts += HelpPart.Head(f[1])
                "F" -> parts += HelpPart.Feature(f[1], f[2], f[3], f[4], f.getOrNull(5)?.takeIf { it.isNotBlank() } ?: f[4])
                "R" -> related = f[1].split(',').map { it.trim() }.filter { it.isNotEmpty() }
                "T" -> { close(); settings += HelpSetting(f[1], f[2], f[3], f.getOrElse(4) { "" }, f.getOrNull(5)?.takeIf { it.isNotBlank() }) }
            }
        }
        close()
        return HelpBook(articles, settings, common)
    }

    @Volatile private var cached: HelpBook? = null
    @Volatile private var vocab: Smart.Vocabulary? = null

    fun book(context: Context): HelpBook = cached ?: runCatching {
        context.resources.openRawResource(R.raw.help).bufferedReader().readLines()
    }.getOrDefault(emptyList()).let { parse(it) }.also { cached = it }

    private fun vocabulary(book: HelpBook): Smart.Vocabulary = vocab ?: Smart.Vocabulary(
        book.articles.asSequence().flatMap { sequenceOf(it.title, it.summary, it.words, it.body) } +
            book.settings.asSequence().flatMap { sequenceOf(it.title, it.where, it.words) },
    ).also { vocab = it }

    /** Settings and articles for [query], best first. Spelling slips are corrected against help's own words. */
    fun search(book: HelpBook, query: String): HelpResults {
        if (query.trim().length < 2) return HelpResults()
        val q = Smart.parse(query, vocabulary(book))
        if (q.isEmpty) return HelpResults()
        val settings = book.settings.map { s ->
            s to (Smart.score(s.title, q) * 2f + Smart.score(s.title + " " + s.words, q) + Smart.score(s.where, q) * 0.3f)
        }.filter { it.second > 0f }.sortedByDescending { it.second }.map { it.first }
        val articles = book.articles.map { a ->
            a to (Smart.score(a.title, q) * 2f + Smart.score(a.title + " " + a.summary + " " + a.words, q) + Smart.score(a.body, q) * 0.4f)
        }.filter { it.second > 0f }.sortedByDescending { it.second }.map { it.first }
        return HelpResults(settings.take(6), articles.take(8))
    }
}

/**
 * The Help page. [start] is "" for the home, "topic:<key>" for a topic or an article key. [lockOn] and [onLock] are
 * the lock-screen switch shown inside articles and results; [onRoute] opens a place in the app.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpScreen(
    start: String,
    lockOn: Boolean,
    onLock: (Boolean) -> Unit,
    onRoute: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val book = remember { Help.book(context) }
    var stack by rememberSaveable(
        stateSaver = androidx.compose.runtime.saveable.listSaver<List<String>, String>(save = { it }, restore = { it }),
    ) { mutableStateOf(if (start.isEmpty()) emptyList() else listOf(start)) }
    var query by rememberSaveable { mutableStateOf("") }
    fun back() { if (stack.isEmpty()) onBack() else stack = stack.dropLast(1) }
    fun open(key: String) { stack = stack + key }
    BackHandler { back() }
    val here = stack.lastOrNull().orEmpty()
    val article = book.article(here)
    val topic = here.removePrefix("topic:").takeIf { here.startsWith("topic:") }?.let { k -> Help.topics.firstOrNull { it.key == k } }
    val title = when {
        article != null -> "Help · " + (Help.topics.firstOrNull { it.key == article.topic }?.title ?: "")
        topic != null -> topic.title
        else -> "Help"
    }
    val focus = LocalFocusManager.current
    Scaffold(containerColor = roomVeil(), contentColor = MaterialTheme.colorScheme.onBackground) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "h-head") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable(onClickLabel = "Back") { back() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                    Text(title, style = if (article != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 14.dp))
                }
            }
            when {
                article != null -> helpArticle(article, book, lockOn, onLock, onRoute, open = { open(it) })
                topic != null -> {
                    item(key = "h-topic-sub") { Text(topic.subtitle.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(book.articles.filter { it.topic == topic.key }, key = { "ht-" + it.key }) { a -> HelpRow(a.title, a.summary) { open(a.key) } }
                }
                else -> {
                    item(key = "h-search") {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            placeholder = { Text("Search help and settings", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                            trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") } },
                            shape = RoundedCornerShape(28.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.trim().length >= 2) {
                        val r = Help.search(book, query)
                        if (r.size == 0) item(key = "h-none") {
                            Text(
                                "Nothing in help for “${query.trim()}”. Try another word, or send us a note below.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        helpResults(r, lockOn, onLock, onRoute, onArticle = { open(it) })
                    } else {
                        book.article(Help.FEATURES)?.let { f -> item(key = "h-features") { FeaturesEntry(f.title, f.summary) { open(f.key) } } }
                        item(key = "h-common") { HelpLabel("Common questions") }
                        items(book.common.mapNotNull { book.article(it) }, key = { "hq-" + it.key }) { a -> HelpRow(a.title, null) { open(a.key) } }
                        item(key = "h-topics") { HelpLabel("Topics") }
                        item(key = "h-topic-grid") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Help.topics.chunked(textRoom().let { if (it < 210) 1 else if (it < 300) 2 else 3 }).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { t ->
                                            Column(
                                                Modifier.weight(1f).heightIn(min = 64.dp).clip(RoundedCornerShape(14.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
                                                    .clickable(onClickLabel = "Help with " + t.title) { open("topic:" + t.key) }
                                                    .padding(12.dp),
                                            ) {
                                                Text(t.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(t.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "h-contact") { HelpRow("Still stuck? Send us a note", "A typo, an idea, or something that didn't work") { onRoute("url:feedback") } }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.helpArticle(
    a: HelpArticle,
    book: HelpBook,
    lockOn: Boolean,
    onLock: (Boolean) -> Unit,
    onRoute: (String) -> Unit,
    open: (String) -> Unit,
) {
    item(key = "ha-title-" + a.key) { Text(a.title, fontFamily = BookSerif, fontSize = 25.sp, lineHeight = 31.sp) }
    item(key = "ha-body-" + a.key) {
        val context = LocalContext.current
        val simple = remember { AppMode.simple(QuotePrefs(context)) }
        var phone by rememberSaveable(a.key) { mutableStateOf(a.parts.filterIsInstance<HelpPart.Phone>().firstOrNull()?.phone) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            var phonesShown = false
            val buttons = a.parts.filterIsInstance<HelpPart.Go>()
            a.parts.forEach { p ->
                when (p) {
                    is HelpPart.Para -> Text(p.text, style = MaterialTheme.typography.bodyLarge)
                    is HelpPart.Step -> Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Text("${p.n}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(p.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 10.dp))
                    }
                    is HelpPart.Toggle -> if (p.which == "lock") LockSwitchRow(lockOn, onLock)
                    is HelpPart.Phone -> if (!phonesShown) {
                        phonesShown = true
                        val phones = a.parts.filterIsInstance<HelpPart.Phone>()
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            phones.forEach { ph -> FilterChip(selected = phone == ph.phone, onClick = { phone = ph.phone }, label = { Text(ph.phone) }) }
                        }
                        phones.firstOrNull { it.phone == phone }?.let { Text(it.text, style = MaterialTheme.typography.bodyLarge) }
                    }
                    is HelpPart.Go -> Unit
                    is HelpPart.Head -> HelpLabel(p.text)
                    is HelpPart.Feature -> FeatureRow(p, simple) { if (p.route.startsWith("help:")) open(p.route.removePrefix("help:")) else onRoute(p.route) }
                }
            }
            if (buttons.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                buttons.forEachIndexed { i, b ->
                    if (i == 0) Button(onClick = { onRoute(b.route) }) { Text(b.label) }
                    else OutlinedButton(onClick = { onRoute(b.route) }) { Text(b.label) }
                }
            }
        }
    }
    val related = a.related.mapNotNull { book.article(it) }
    if (related.isNotEmpty()) {
        item(key = "ha-rel-" + a.key) { HelpLabel("Related") }
        items(related, key = { "har-" + a.key + it.key }) { r -> HelpRow(r.title, null) { open(r.key) } }
    }
    item(key = "ha-vote-" + a.key) {
        val context = LocalContext.current
        var answer by rememberSaveable(a.key) { mutableStateOf("") }
        Column(Modifier.padding(top = 6.dp)) {
            when (answer) {
                "" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Did this help?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { answer = "yes"; HelpVotes.add(context, a.key, true) }) { Text("Yes") }
                    TextButton(onClick = { answer = "no"; HelpVotes.add(context, a.key, false) }) { Text("Not really") }
                }
                "yes" -> Text("Glad it helped.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> Column {
                    Text("Sorry it didn't. Tell us what you were looking for, and we'll make it clearer.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { onRoute("url:feedback") }) { Text("Send us a note ›") }
                }
            }
        }
    }
}

/** Help & settings results, shared by Help's own search and the app's main search. */
fun LazyListScope.helpResults(
    r: HelpResults,
    lockOn: Boolean,
    onLock: (Boolean) -> Unit,
    onRoute: (String) -> Unit,
    onArticle: (String) -> Unit,
    settingsCap: Int = Int.MAX_VALUE,
    articlesCap: Int = Int.MAX_VALUE,
) {
    items(r.settings.take(settingsCap), key = { "hs-" + it.title }) { s ->
        if (s.toggle == "lock") {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
                    .clickable(onClickLabel = "Open " + s.where) { onRoute(s.route) }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    HelpKind("Setting")
                    Text(s.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(if (lockOn) "On · " + s.where else "Off · " + s.where, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(modifier = Modifier.switchFor(s.title), checked = lockOn, onCheckedChange = onLock)
            }
        } else {
            HelpRow(s.title, s.where, kind = "Setting") { onRoute(s.route) }
        }
    }
    items(r.articles.take(articlesCap), key = { "hr-" + it.key }) { a -> HelpRow(a.title, a.summary, kind = "HELP") { onArticle(a.key) } }
}

@Composable
private fun LockSwitchRow(on: Boolean, onLock: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Lock screen quote", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(if (on) "On" else "Off · turn on to start", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(modifier = Modifier.switchFor("Lock screen quote"), checked = on, onCheckedChange = onLock)
    }
}

@Composable
private fun HelpKind(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun HelpLabel(text: String) = RoomLabel(text)

/** "What else can it do?" on Help home: an invitation, edged in the accent colour. */
@Composable
private fun FeaturesEntry(title: String, summary: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Text("✦", color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, modifier = Modifier.width(18.dp).padding(start = 6.dp))
    }
}

/** One feature in "What else can it do?": its name, what it's for, and where it lives in this mode. */
@Composable
private fun FeatureRow(f: HelpPart.Feature, simple: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
            .clickable(onClickLabel = "Open " + f.name, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.bodyLarge)
            Text(f.line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                (if (simple) f.whereSimple else f.where),
                style = MaterialTheme.typography.labelSmall, letterSpacing = 0.6.sp, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        Text("›", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, modifier = Modifier.width(18.dp).padding(start = 6.dp))
    }
}

@Composable
private fun HelpRow(title: String, subtitle: String?, kind: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            kind?.let { HelpKind(it) }
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = if (kind != null) FontWeight.SemiBold else FontWeight.Normal)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Text("›", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, modifier = Modifier.width(18.dp).padding(start = 6.dp))
    }
}

/** "Did this help?" answers: a count per article, kept on this phone only. "Not really" also offers to send a note. */
object HelpVotes {
    fun add(context: Context, key: String, helped: Boolean) {
        val prefs = QuotePrefs(context).raw
        val k = "help_vote_" + (if (helped) "y_" else "n_") + key
        prefs.edit().putInt(k, prefs.getInt(k, 0) + 1).apply()
    }
}

/** The help topic for a part of the app, so a page's ? opens on what that page is about. */
internal fun helpTopicFor(pageName: String): String = when (pageName) {
    "SCHEDULE" -> "topic:lock"
    "THEMES", "SETTINGS", "ABOUT" -> "topic:settings"
    "QUOTES" -> "who"
    "FAVORITES", "MINE", "YOURS" -> "topic:yours"
    "TOOLBOX" -> "topic:solace"
    "DISCOVER" -> "topic:discover"
    else -> "topic:today"
}

/**
 * Today's small lock-screen line: the card or the morning [picture] is on and showing (green dot; tap for its settings), off (amber, Turn on), or on but
 * blocked by the phone (amber, Fix opens the help for it).
 */
@Composable
fun LockStatusLine(on: Boolean, blocked: Boolean, every: String, picture: Boolean = false, onOpen: () -> Unit, onTurnOn: () -> Unit, onFix: () -> Unit) {
    val ok = if (on) !blocked else picture
    val dot = if (ok) androidx.compose.ui.graphics.Color(0xFF7FC98C) else androidx.compose.ui.graphics.Color(0xFFE0A060)
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f))
            .clickable(onClickLabel = if (ok) "Lock screen settings" else if (on) "Fix the lock screen quote" else "Turn on the lock screen quote") {
                if (ok) onOpen() else if (on) onFix() else onTurnOn()
            }
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(
            when {
                ok -> if (on) "On your lock screen · every $every" else "On your lock screen · new each morning"
                on -> "Your phone is hiding the lock-screen quote"
                else -> "Not on your lock screen"
            },
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface,
            // The button takes its room first; the message has what is left, and wraps if it must.
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!ok) Text(if (on) "Fix" else "Turn on", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    }
}
