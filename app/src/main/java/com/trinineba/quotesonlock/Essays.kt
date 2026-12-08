package com.trinineba.quotesonlock

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One part of an essay: a paragraph written for the app, a quote from the collection, or an idea or myth. */
sealed class EssayPart {
    class Para(val text: String) : EssayPart()
    class Line(val text: String) : EssayPart()
    class Idea(val title: String) : EssayPart()
}

class Essay(val title: String, val voices: String, val tint: Long, val path: String, val parts: List<EssayPart>) {
    /** Reading time at about 200 words a minute, quotes included. */
    val minutes: Int get() = (parts.sumOf { p ->
        when (p) { is EssayPart.Para -> p.text.split(' ').size; is EssayPart.Line -> p.text.split(' ').size; is EssayPart.Idea -> 40 }
    } / 200).coerceAtLeast(1)
}

/** Essays (res/raw/essays.txt): short essays written for the app that weave the collection's lines together. */
object Essays {
    @Volatile private var all: List<Essay>? = null

    fun parse(lines: Sequence<String>): List<Essay> {
        val out = mutableListOf<Essay>()
        var head: List<String>? = null
        var parts = mutableListOf<EssayPart>()
        fun flush() { head?.let { h -> if (parts.isNotEmpty()) out += Essay(h[1], h.getOrElse(2) { "" }, 0xFF000000 or (h.getOrNull(3)?.toLongOrNull(16) ?: 0x8A6A3A), h.getOrElse(4) { "" }, parts) } }
        lines.filter { it.isNotBlank() && !it.startsWith("#") }.forEach { line ->
            val kind = line.substringBefore('|')
            val rest = line.substringAfter('|')
            when (kind) {
                "E" -> { flush(); head = line.split('|'); parts = mutableListOf() }
                "P" -> parts += EssayPart.Para(rest)
                "Q" -> parts += EssayPart.Line(rest.replace("\\n", "\n"))
                "I" -> parts += EssayPart.Idea(rest)
            }
        }
        flush()
        return out
    }

    fun all(context: Context): List<Essay> = all ?: synchronized(this) {
        all ?: context.applicationContext.resources.openRawResource(R.raw.essays).bufferedReader().useLines { parse(it) }.also { all = it }
    }

    fun resolve(bundled: List<Quote>, part: EssayPart): Quote? = when (part) {
        is EssayPart.Line -> bundled.firstOrNull { it.title == null && it.text == part.text }
        is EssayPart.Idea -> Learn.idea(bundled, part.title)
        is EssayPart.Para -> null
    }
}

/**
 * Listening to an essay with the Read aloud voice: the title, each paragraph, and each quote with who said it
 * (a touch lower). Where the listener got to is kept per essay, so it can carry on later.
 */
object EssayListen {
    fun key(essay: Essay) = "essay-${essay.title}"

    /** What is said, and for each piece which part of the essay it belongs to (-1 for the title). */
    fun pieces(essay: Essay, bundled: List<Quote>): Pair<List<QuoteVoice.Segment>, List<Int>> {
        val segs = mutableListOf(QuoteVoice.Segment("${essay.title}.", null, 800))
        val owner = mutableListOf(-1)
        essay.parts.forEachIndexed { p, part ->
            val q = Essays.resolve(bundled, part)
            val add = mutableListOf<QuoteVoice.Segment>()
            when {
                part is EssayPart.Para -> add += QuoteVoice.Segment(part.text, null, 450)
                q != null && q.isIdea -> {
                    q.title?.let { add += QuoteVoice.Segment("$it.", null, 300) }
                    add += QuoteVoice.Segment(q.brief ?: q.text, null, 450)
                }
                else -> {
                    val text = q?.shownText ?: (part as? EssayPart.Line)?.text ?: ""
                    QuoteVoice.bodySegments(text).forEach { add += QuoteVoice.Segment(it.text, null, 300) }
                    val byline = q?.byline?.replace(Regex("\\s*\\((tr\\.|trans\\.)[^)]*\\)"), "")?.trim()
                    if (!byline.isNullOrBlank()) {
                        if (add.isNotEmpty()) add[add.lastIndex] = QuoteVoice.Segment(add.last().text, null, 550)
                        add += QuoteVoice.Segment("$byline.", null, 500, pitch = 0.94f)
                    }
                }
            }
            add.forEach { segs += it; owner += p }
        }
        return segs to owner
    }

    /** Where the listener stopped in [essay] (a part index), or null to start from the top. */
    fun place(prefs: QuotePrefs, essay: Essay): Int? =
        prefs.raw.getInt("essay_place_" + essay.title, -1).takeIf { it >= 0 && it < essay.parts.size }

    fun keep(prefs: QuotePrefs, essay: Essay, part: Int?) {
        val e = prefs.raw.edit()
        if (part == null || part <= 0) e.remove("essay_place_" + essay.title) else e.putInt("essay_place_" + essay.title, part)
        e.apply()
    }

    /** Listening time at the chosen speed, a little longer than reading time for the pauses. */
    fun minutes(essay: Essay, prefs: QuotePrefs, fromPart: Int = 0): Int {
        val words = essay.parts.drop(fromPart).sumOf { p ->
            when (p) { is EssayPart.Para -> p.text.split(' ').size; is EssayPart.Line -> p.text.split(' ').size + 6; is EssayPart.Idea -> 40 }
        }
        val perMinute = 165f * prefs.voiceRate / 0.85f
        return Math.round(words / perMinute).coerceAtLeast(1)
    }
}

/** The list of essays; tapping one opens it to read. */
@Composable
fun EssaysScreen(onBack: () -> Unit, onOpenAuthor: (String) -> Unit, onOpenPath: (String) -> Unit, start: String? = null) {
    val context = LocalContext.current
    val essays = remember { Essays.all(context) }
    val prefs = remember { QuotePrefs(context) }
    var open by rememberSaveable { mutableStateOf(start) }
    var listen by rememberSaveable { mutableStateOf(false) }
    essays.firstOrNull { it.title == open }?.let { e ->
        EssayScreen(
            e, onBack = { listen = false; if (start != null) onBack() else open = null }, onOpenAuthor = onOpenAuthor, onOpenPath = onOpenPath,
            listenNow = listen, onListenStarted = { listen = false },
        )
        return
    }
    BackHandler(onBack = onBack)
    Scaffold { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { BackArrow(onBack) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Essays", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "One question, many voices: short essays written for the app that bring the collection's lines into conversation across the centuries.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(essays, key = { _, e -> e.title }) { _, e ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(e.tint))
                        .clickable(onClickLabel = "Read ${e.title}") { open = e.title }.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(e.title, fontFamily = BookSerif, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(e.voices, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${e.minutes} min read", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                        val at = remember(open) { EssayListen.place(prefs, e) }
                        Text(
                            if (at != null) "▶ Carry on · ${at + 1} of ${e.parts.size}" else "▶ Listen",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.18f))
                                .clickable(onClickLabel = if (at != null) "Carry on listening to ${e.title}" else "Listen to ${e.title}") { listen = true; open = e.title }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One essay: paragraphs in a reading serif, the collection's lines as tappable cards, then the voices and where to go next. */
@Composable
internal fun EssayScreen(
    essay: Essay,
    onBack: () -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenPath: (String) -> Unit,
    listenNow: Boolean = false,
    onListenStarted: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val prefs = remember { QuotePrefs(context) }
    val bundled = remember { QuoteRepository(context).bundled() }

    // ---- listening
    val key = EssayListen.key(essay)
    val (pieces, owner) = remember(essay.title) { EssayListen.pieces(essay, bundled) }
    val speaking by QuoteVoice.speaking.collectAsState()
    val heard by QuoteVoice.readingPart.collectAsState()
    var from by remember { mutableIntStateOf(0) }          // first piece of the current run
    var part by remember { mutableStateOf<Int?>(null) }    // the essay part being heard, or where it paused
    var paused by remember { mutableStateOf(false) }
    var showBar by remember { mutableStateOf(false) }
    val playing = speaking == key
    fun play(startPart: Int) {
        val p = startPart.coerceIn(0, essay.parts.lastIndex)
        val first = if (p == 0) 0 else owner.indexOfFirst { it >= p }.takeIf { it >= 0 } ?: 0
        from = first
        part = p
        paused = false
        showBar = true
        QuoteVoice.speakParts(context, key, pieces.drop(first), paced = true)
    }
    fun pause() {
        paused = true
        QuoteVoice.stop()
        EssayListen.keep(prefs, essay, part)
    }
    LaunchedEffect(heard, playing) {
        if (playing) heard?.let { h -> owner.getOrNull(from + h)?.let { if (it >= 0) part = it } }
    }
    // The voice stopped by itself: at the end, forget the place; otherwise (another reading took over) treat it as a pause.
    var wasPlaying by remember { mutableStateOf(false) }
    LaunchedEffect(playing) {
        if (wasPlaying && !playing && !paused) {
            if ((part ?: 0) >= essay.parts.lastIndex) {
                EssayListen.keep(prefs, essay, null)
                showBar = false
                part = null
            } else {
                paused = true
                EssayListen.keep(prefs, essay, part)
            }
        }
        wasPlaying = playing
    }
    LaunchedEffect(listenNow) {
        if (listenNow) {
            onListenStarted()
            play(EssayListen.place(prefs, essay) ?: 0)
        }
    }
    DisposableEffect(key) {
        onDispose {
            if (QuoteVoice.speaking.value == key) {
                EssayListen.keep(prefs, essay, part)
                QuoteVoice.stop()
            }
        }
    }
    val listState = rememberLazyListState()
    // Keep the part being read in view (the list holds the back arrow and the heading before the parts).
    LaunchedEffect(part, playing) {
        val p = part
        if (playing && p != null) runCatching { listState.animateScrollToItem(2 + p, -220) }
    }
    var opened by remember { mutableStateOf<Quote?>(null) }
    opened?.let { q -> QuotePageSheet(quote = q, onDismiss = { opened = null }, onOpenAuthor = { opened = null; onOpenAuthor(it) }) }
    val tint = Color(essay.tint)
    val voices = remember(essay.title) {
        essay.parts.mapNotNull { p -> Essays.resolve(bundled, p) }.mapNotNull { q ->
            if (q.isIdea) q.title?.let { it to null } else q.byline?.let { by -> by to authorName(by) }
        }.distinctBy { (label, name) -> name ?: label }
    }
    Scaffold(
        bottomBar = {
            if (showBar) ListenBar(
                title = essay.title,
                playing = playing,
                part = part ?: 0,
                total = essay.parts.size,
                minutesLeft = EssayListen.minutes(essay, prefs, part ?: 0),
                tint = tint,
                onBack = { play((part ?: 0) - 1) },
                onPlayPause = { if (playing) pause() else play(part ?: 0) },
                onSkip = { if ((part ?: 0) >= essay.parts.lastIndex) pause() else play((part ?: 0) + 1) },
                onClose = {
                    paused = true
                    if (playing) { EssayListen.keep(prefs, essay, part); QuoteVoice.stop() }
                    showBar = false
                },
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { BackArrow(onBack) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ESSAY", style = MaterialTheme.typography.labelMedium, color = tint, letterSpacing = 1.2.sp)
                    Text(essay.title, fontFamily = BookSerif, fontSize = 28.sp, lineHeight = 34.sp)
                    Text(
                        "${essay.minutes} min · ${voices.size} voices · written for the app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!showBar) {
                        val at = remember(showBar) { EssayListen.place(prefs, essay) }
                        Text(
                            if (at != null) "▶  Carry on · ${at + 1} of ${essay.parts.size}" else "▶  Listen · about ${EssayListen.minutes(essay, prefs)} min",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(22.dp)).background(tint)
                                .clickable(onClickLabel = "Listen to this essay") { play(at ?: 0) }
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                        )
                    }
                }
            }
            itemsIndexed(essay.parts) { index, item ->
                val now = showBar && part == index
                when (item) {
                    is EssayPart.Para -> Text(
                        item.text, fontFamily = BookSerif, fontSize = 17.sp, lineHeight = 27.sp,
                        modifier = if (now) Modifier.clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.2f)).padding(horizontal = 8.dp, vertical = 4.dp) else Modifier,
                    )
                    else -> {
                        val q = Essays.resolve(bundled, item)
                        Row(
                            Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(12.dp))
                                .background(if (now) tint.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .then(if (now) Modifier.border(1.5.dp, tint, RoundedCornerShape(12.dp)) else Modifier)
                                .clickable(enabled = q != null, onClickLabel = "Open this line") { opened = q },
                        ) {
                            Box(Modifier.width(4.dp).fillMaxHeight().background(tint))
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (q == null) {
                                    Text("This line is no longer in the collection.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    q.title?.let { Text(it, fontFamily = BookSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
                                    Text(
                                        if (q.isIdea) (q.brief ?: q.text) else q.shownText,
                                        fontFamily = BookSerif,
                                        fontStyle = if (q.isIdea) FontStyle.Normal else FontStyle.Italic,
                                        fontSize = 16.sp,
                                        lineHeight = 24.sp,
                                    )
                                    q.byline?.let { Text("$it ›", fontFamily = BookSerif, fontSize = 13.sp, color = tint) }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text("Voices in this essay", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            }
            itemsIndexed(voices) { _, (label, name) ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = name != null) { name?.let(onOpenAuthor) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Text(
                            label.split(' ', ',').filter { it.isNotBlank() && it.first().isUpperCase() }.take(2).joinToString("") { it.take(1) },
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                        )
                    }
                    Text(label + if (name != null) " ›" else "", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 10.dp))
                }
            }
            if (essay.path.isNotEmpty()) item {
                OutlinedButton(onClick = { onOpenPath(essay.path) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(when (essay.path) { "letters" -> "Keep going: read his letters"; "leonardo" -> "Keep going: Leonardo's notebooks"; "plato" -> "Keep going: Plato's dialogues"; else -> "Keep going: the reading path ${essay.path}" })
                }
            }
        }
    }
}

/** The bar under an essay while it is read aloud: back a part, play or pause, skip, and close; with progress. */
@Composable
private fun ListenBar(
    title: String,
    playing: Boolean,
    part: Int,
    total: Int,
    minutesLeft: Int,
    tint: Color,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onSkip: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BarButton("⏮", "Back a paragraph", MaterialTheme.colorScheme.surfaceContainerHigh, onClick = onBack)
            BarButton(if (playing) "❚❚" else "▶", if (playing) "Pause" else "Play", tint, big = true, onClick = onPlayPause)
            BarButton("⏭", "Skip ahead a paragraph", MaterialTheme.colorScheme.surfaceContainerHigh, onClick = onSkip)
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(if (playing) title else "$title · paused", style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                Text(
                    if (playing) "Reading ${part + 1} of $total · about $minutesLeft min left" else "Paragraph ${part + 1} of $total · Play to carry on",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            BarButton("✕", "Stop listening", MaterialTheme.colorScheme.surfaceContainerHigh, onClick = onClose)
        }
        LinearProgressIndicator(
            progress = { (part + 1f) / total.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 8.dp).height(3.dp),
            color = tint,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun BarButton(label: String, description: String, background: Color, big: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.padding(horizontal = 3.dp).size(if (big) 44.dp else 38.dp).clip(CircleShape).background(background)
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = if (big) 16.sp else 14.sp, color = if (big) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}
