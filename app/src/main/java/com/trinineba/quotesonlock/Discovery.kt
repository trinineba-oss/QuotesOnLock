package com.trinineba.quotesonlock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Calendar

/**
 * One small card under the quote on Today, shown when something just done makes a feature useful. At most one a
 * day; each is offered only once. [action] is what "Show me" opens: "favorites", "author:<name>", "ritual:<key>"
 * or "learn".
 */
class NewThing(val key: String, val title: String, val body: String, val button: String, val action: String)

/** What the app knows about how it has been used, for choosing a [NewThing]. */
class Usage(
    val day: Long,
    val hour: Int,
    val firstDay: Long,
    val saved: Int,
    val playlistOn: Boolean,
    val mornings: Int,
    val evenings: Int,
    val morningDone: Boolean,
    val eveningDone: Boolean,
    val lessonsSeen: Int,
    /** Today's birthday with an author page in the collection: (name, year), or null. */
    val birthday: Pair<String, String>?,
    /** False in Everything mode, where Today already shows the rituals. */
    val simple: Boolean,
)

object Discovery {
    private const val DONE = "nt_done"
    private const val TODAY = "nt_today"
    private const val MORNINGS = "visit_mornings"
    private const val EVENINGS = "visit_evenings"
    private const val HIDDEN = "dayline_hidden"

    fun today(): Long = LocalDate.now().toEpochDay()

    /** The cards in the order they're considered; the first that fits and hasn't been offered is the one. */
    fun candidates(u: Usage): List<NewThing> = buildList {
        if (u.saved >= 3 && !u.playlistOn) add(NewThing(
            "lockplaylist", "Your saved quotes, on the lock screen",
            "You've saved ${u.saved} lines. Play only those, in order or shuffled, instead of the whole library.",
            "Show me", "favorites",
        ))
        u.birthday?.let { (name, year) ->
            add(NewThing(
                "authorpage", "Every author has a page",
                "$name was born on this day in $year. The page has the life and the best lines.",
                "Open the page", "author:$name",
            ))
        }
        if (u.simple && !u.eveningDone && u.evenings >= 3 && (u.hour >= 19 || u.hour < 3)) add(NewThing(
            "closeday", "Close the day",
            "Two quiet minutes before sleep: a sound, a look back, a line to rest on.",
            "Try it tonight", "ritual:evening",
        ))
        if (u.simple && !u.morningDone && u.mornings >= 3 && u.hour in 5..10) add(NewThing(
            "openday", "Open the day",
            "A line, a few breaths, an affirmation and an intention. Two minutes to begin.",
            "Try it now", "ritual:morning",
        ))
        if (u.lessonsSeen == 0 && u.day - u.firstDay >= 7) add(NewThing(
            "lesson", "Today's lesson",
            "One idea in two minutes, with a question to keep. A new one each day.",
            "Open today's", "learn",
        ))
    }

    /**
     * The card for today, or null. Nothing on the first day. Once one is chosen it stays for the day; once it's
     * answered nothing else comes until tomorrow.
     */
    fun choose(u: Usage, done: Set<String>, todays: Pair<Long, String>?): NewThing? {
        if (u.day <= u.firstDay) return null
        val all = candidates(u)
        if (todays != null && todays.first == u.day) {
            return if (todays.second in done) null else all.firstOrNull { it.key == todays.second }
        }
        return all.firstOrNull { it.key !in done }
    }

    fun done(prefs: QuotePrefs): Set<String> = prefs.raw.getString(DONE, null).orEmpty().split(',').filter { it.isNotEmpty() }.toSet()

    fun todays(prefs: QuotePrefs): Pair<Long, String>? {
        val raw = prefs.raw.getString(TODAY, null) ?: return null
        val day = raw.substringBefore('|').toLongOrNull() ?: return null
        return day to raw.substringAfter('|')
    }

    fun markShown(prefs: QuotePrefs, key: String, day: Long = today()) {
        prefs.raw.edit().putString(TODAY, "$day|$key").apply()
    }

    /** "Show me" and "Not now" both answer a card: it isn't offered again. */
    fun answer(prefs: QuotePrefs, key: String) {
        prefs.raw.edit().putString(DONE, (done(prefs) + key).joinToString(",")).apply()
    }

    /** Notes a visit to Today, so mornings and evenings of use can be counted. */
    fun noteVisit(prefs: QuotePrefs, hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY), day: Long = today()) {
        val key = when {
            hour in 5..10 -> MORNINGS
            hour >= 19 || hour < 3 -> EVENINGS
            else -> return
        }
        val d = if (key == EVENINGS && hour < 3) day - 1 else day
        val old = prefs.raw.getString(key, null)
        val new = Rituals.addDay(old, d, keep = 30)
        if (new != old) prefs.raw.edit().putString(key, new).apply()
    }

    fun visits(prefs: QuotePrefs, key: String): Int = prefs.raw.getString(key, null).orEmpty().split(',').count { it.isNotEmpty() }

    fun usage(context: android.content.Context, prefs: QuotePrefs, saved: Int, playlistOn: Boolean, simple: Boolean, hasAuthor: (String) -> Boolean): Usage {
        val day = today()
        val first = prefs.homeHintSince.let { if (it == 0L) day else java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay() }
        val birthday = runCatching { OnThisDay.on(context) }.getOrDefault(emptyList())
            .firstOrNull { it.kind == "b" && it.author.isNotEmpty() && hasAuthor(it.author) }
            ?.let { it.author to it.yearLabel }
        return Usage(
            day = day, hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY), firstDay = first,
            saved = saved, playlistOn = playlistOn,
            mornings = visits(prefs, MORNINGS), evenings = visits(prefs, EVENINGS),
            morningDone = Rituals.days(prefs, RitualKind.MORNING).isNotEmpty(),
            eveningDone = Rituals.days(prefs, RitualKind.EVENING).isNotEmpty(),
            lessonsSeen = runCatching { Learn.items(prefs).size }.getOrDefault(0),
            birthday = birthday, simple = simple,
        )
    }

    /** The one line under the quote in Simple mode: what it holds at [hour]. Evenings belong to the Tonight card. */
    fun slot(hour: Int): String? = when (hour) {
        in 4..11 -> "affirm"
        in 12..20 -> "onthisday"
        else -> null
    }

    fun hiddenToday(prefs: QuotePrefs, slot: String, day: Long = today()): Boolean = prefs.raw.getString(HIDDEN, null) == "$day:$slot"

    fun hideToday(prefs: QuotePrefs, slot: String, day: Long = today()) {
        prefs.raw.edit().putString(HIDDEN, "$day:$slot").apply()
    }
}

/** The "One new thing" card. */
@Composable
fun NewThingCard(thing: NewThing, onShow: () -> Unit, onNotNow: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest).background(accent.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.45f), shape).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("One new thing", style = MaterialTheme.typography.labelSmall, color = accent)
        Text(thing.title, fontFamily = BookSerif, fontSize = 19.sp)
        Text(thing.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Button(onClick = onShow) { Text(thing.button) }
            TextButton(onClick = onNotNow) { Text("Not now", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/**
 * Simple mode's one line under the quote: a word to stand on in the morning, On this day in the afternoon.
 * Tapping opens it; ✕ hides it until tomorrow.
 */
@Composable
fun DayLine(prefs: QuotePrefs, onAffirm: () -> Unit, onOnThisDay: () -> Unit) {
    val context = LocalContext.current
    val cal = Calendar.getInstance()
    val slot = Discovery.slot(cal.get(Calendar.HOUR_OF_DAY)) ?: return
    var hidden by remember(slot) { mutableStateOf(Discovery.hiddenToday(prefs, slot)) }
    if (hidden) return
    val day = OnThisDay.key(cal)
    val found: Triple<String, String, String>? = remember(slot, day) {
        when (slot) {
            "affirm" -> runCatching { Affirm.today(context) }.getOrNull()?.let {
                Triple("Words to stand on", inCurly(Affirm.shown(it.text)), it.by)
            }
            else -> runCatching { OnThisDay.on(context, cal) }.getOrDefault(emptyList()).let { e ->
                e.firstOrNull()?.let { f ->
                    Triple("On this day · " + OnThisDay.label(cal), "${f.yearLabel}: ${f.title}", if (e.size > 1) "and ${e.size - 1} more today" else "")
                }
            }
        }
    }
    val line = found ?: return
    val accent = MaterialTheme.colorScheme.primary
    val label = line.first
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClickLabel = "Open $label") { if (slot == "affirm") onAffirm() else onOnThisDay() }
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
            Text(line.second, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (line.third.isNotEmpty()) Text(line.third, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", color = accent, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 6.dp))
        Box(
            Modifier.size(36.dp).clip(CircleShape).clickable(onClickLabel = "Hide until tomorrow") { Discovery.hideToday(prefs, slot); hidden = true },
            contentAlignment = Alignment.Center,
        ) { Text("✕", modifier = Modifier.says("Hide until tomorrow"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** A feature offered under "Things to try" in search. [route] is a Help route ("tool:x" or "browse:x"). */
class TryThing(val title: String, val subtitle: String, val route: String, val part: String = "", val inSimple: Boolean = false)

/** "Things to try": features not opened yet, picked for the time of day, and search words that change with it. */
object Explore {
    private const val OPENED = "opened_routes"

    val all = listOf(
        TryThing("Sleep", "Sessions, wind-down and sounds, on one page", "tool:sleephub", "evening", inSimple = true),
        TryThing("Close the day", "Two quiet minutes before sleep", "tool:ritual:evening", "evening"),
        TryThing("Open the day", "A line, breaths, an affirmation, an intention", "tool:ritual:morning", "morning"),
        TryThing("Words to stand on", "Affirmations from real lines", "tool:affirm", "morning"),
        TryThing("Who read whom", "Who influenced whom, writer to writer", "browse:connections"),
        TryThing("Reading paths", "Short guided journeys, a few minutes a day", "browse:paths"),
        TryThing("Today's lesson", "One idea in two minutes", "browse:learn", inSimple = true),
        TryThing("Curiosity trails", "Hop from idea to idea", "browse:trails"),
        TryThing("Myths & tales", "Stories from around the world", "browse:myths"),
        TryThing("The Library", "Whole books and letters, free to read", "browse:library"),
        TryThing("Essays", "Short reads: many voices, one question", "browse:essays", inSimple = true),
        TryThing("On this day", "Who was born, who died, what happened", "browse:onthisday"),
        TryThing("Unstuck", "When you can't start", "tool:unstuck"),
        TryThing("Worry time", "Put a worry down until later", "tool:worrytime"),
        TryThing("My lifeline", "A letter to yourself, kept thoughts, what helps", "tool:lifeline"),
        TryThing("Sleep better", "Three weeks, one small change at a time", "tool:sleepbetter"),
        TryThing("One small step", "Something small to do today", "tool:smallstep"),
        TryThing("Say what you need", "Ask for something, or say no", "tool:sayit"),
        TryThing("Guided sessions", "Calm, sleep and hard moments, read aloud", "tool:guided"),
    )

    fun part(hour: Int): String = when (hour) {
        in 5..11 -> "morning"
        in 12..17 -> "afternoon"
        else -> "evening"
    }

    fun opened(prefs: QuotePrefs): Set<String> = prefs.raw.getString(OPENED, null).orEmpty().split('\n').filter { it.isNotEmpty() }.toSet()

    /** Notes that a tool or page was opened, from anywhere: "tool:affirm:today" counts as "tool:affirm". */
    fun noteOpened(prefs: QuotePrefs, route: String) {
        val have = opened(prefs)
        if (route.isEmpty() || route in have) return
        prefs.raw.edit().putString(OPENED, (have + route).joinToString("\n")).apply()
    }

    fun isOpened(route: String, opened: Set<String>): Boolean = opened.any { it == route || it.startsWith("$route:") }

    /**
     * Up to [n] things not opened yet: this part of the day's first, then (in Simple) the ones Simple's pages don't
     * show, then the rest in list order.
     */
    fun pick(opened: Set<String>, hour: Int, simple: Boolean, n: Int = 4): List<TryThing> {
        val now = part(hour)
        return all.filter { !isOpened(it.route, opened) && (it.part.isEmpty() || it.part == now) }
            .sortedWith(compareBy({ if (it.part == now) 0 else 1 }, { if (simple && !it.inSimple) 0 else 1 }))
            .take(n)
    }

    /** Words to search for, changing with the part of the day, with one for the season. */
    fun words(hour: Int, month: Int): List<String> {
        val byPart = when (part(hour)) {
            "morning" -> listOf("courage", "a new day", "hope", "Seneca", "how a plane flies")
            "afternoon" -> listOf("friendship", "the sea", "curiosity", "Carnival", "how we see colour")
            else -> listOf("can't sleep", "stars", "the moon", "grief", "rest")
        }
        val season = when (month) {
            11, 0, 1 -> "winter"
            2, 3, 4 -> "spring"
            5, 6, 7 -> "summer"
            else -> "autumn"
        }
        return byPart + season
    }
}

/** Something partway through that Discover's "Carry on" card can offer. [key] names it in the day log. */
class CarryOn(val key: String, val kind: String, val title: String, val subtitle: String, val at: Int, val total: Int, val route: String)

/**
 * Simple adapting to what's used, without adding anything to a page: Discover's daily card becomes "Carry on" for
 * something returned to, and Haven's "For right now" puts first a session that has helped at this time of day.
 */
object Adapt {
    private const val ON = "adapt_simple"
    private const val DAYS = "adapt_days"
    private const val NOW = "adapt_now"

    fun on(prefs: QuotePrefs): Boolean = prefs.raw.getBoolean(ON, true)
    fun setOn(prefs: QuotePrefs, on: Boolean) = prefs.raw.edit().putBoolean(ON, on).apply()

    fun days(prefs: QuotePrefs): Map<String, List<Long>> = runCatching {
        val o = org.json.JSONObject(prefs.raw.getString(DAYS, "{}") ?: "{}")
        o.keys().asSequence().associateWith { k -> o.getString(k).split(',').mapNotNull { it.toLongOrNull() } }
    }.getOrDefault(emptyMap())

    /** Notes that [key] was opened today; only the last two weeks are kept. */
    fun noteDay(prefs: QuotePrefs, key: String, day: Long = Discovery.today()) {
        val all = days(prefs)
        val mine = all[key].orEmpty()
        if (day in mine) return
        val o = org.json.JSONObject()
        (all + (key to (mine + day))).forEach { (k, v) ->
            val kept = v.filter { it > day - 14 }
            if (kept.isNotEmpty()) o.put(k, kept.joinToString(","))
        }
        prefs.raw.edit().putString(DAYS, o.toString()).apply()
    }

    /** The one thing to carry on: opened on two or more days in the last two weeks, and within the last ten days. */
    fun choose(cands: List<CarryOn>, days: Map<String, List<Long>>, today: Long): CarryOn? =
        cands.filter { c ->
            val d = days[c.key].orEmpty().filter { it > today - 14 }
            c.at in 1..c.total && d.size >= 2 && d.max() > today - 10
        }.maxByOrNull { days[it.key].orEmpty().max() }

    /** Everything partway through: Library books and other reading rooms, the last reading path, and courses. */
    fun candidates(context: android.content.Context, prefs: QuotePrefs): List<CarryOn> = buildList {
        Reading.recent(prefs).filter { it.total > 1 && it.index < it.total - 1 }.forEach { p ->
            val kind = when (p.room) {
                "trails" -> "Curiosity trail"
                "letters" -> "Letters"
                "leonardo" -> "Notebooks"
                "plato" -> "Dialogues"
                else -> "Library"
            }
            add(CarryOn(placeKey(p.room, p.item), kind, p.title, p.subtitle, p.index + 1, p.total, p.route))
        }
        prefs.lastPath?.takeIf { it !in prefs.pathsDone }?.let { t ->
            runCatching { ReadingPaths.all(context) }.getOrNull()?.firstOrNull { it.title == t }?.let { path ->
                val step = prefs.pathStep(t)
                if (step > 0) add(CarryOn("path:$t", "Reading path", t, path.subtitle, step + 1, path.steps.size, "paths:$t"))
            }
        }
        runCatching { Learn.topics(context) }.getOrDefault(emptyList()).filter { it.course }.forEach { c ->
            val step = Learn.topicStep(prefs, c.title)
            if (step in 1 until c.steps.size) add(CarryOn("course:${c.title}", "Course", c.title, "Next: " + c.steps[step].ref, step + 1, c.steps.size, "learncourse:${c.title}"))
        }
    }

    /** One key per reading room; trails each have their own. */
    fun placeKey(room: String, item: String): String = if (room == "trails") "place:trails|$item" else "place:$room"

    fun part(hour: Int): String = when (hour) {
        in 5..11 -> "mornings"
        in 12..17 -> "afternoons"
        else -> "evenings"
    }

    /**
     * The guided session that has helped at this part of the day lately ([log]: time, tool, result), with how many
     * times. Skipped if it was offered for two days already without being played ([offered]: key, first day offered).
     */
    fun helpedNow(log: List<Triple<Long, String, Int>>, hour: Int, now: Long, today: Long, offered: Pair<String, Long>?, playedSince: Boolean): Pair<String, Int>? {
        val zone = java.util.TimeZone.getDefault()
        val p = part(hour)
        val best = log.filter { (t, tool, r) ->
            r > 0 && tool.startsWith("guide:") && now - t < 14 * 86_400_000L &&
                part(java.util.Calendar.getInstance(zone).apply { timeInMillis = t }.get(java.util.Calendar.HOUR_OF_DAY)) == p
        }.groupingBy { it.second.removePrefix("guide:") }.eachCount().entries.maxByOrNull { it.value } ?: return null
        if (offered != null && offered.first == best.key && !playedSince && today - offered.second >= 2) return null
        return best.key to best.value
    }

    fun offered(prefs: QuotePrefs): Pair<String, Long>? = prefs.raw.getString(NOW, null)?.split('|')
        ?.takeIf { it.size == 2 }?.let { (k, d) -> d.toLongOrNull()?.let { k to it } }

    fun markOffered(prefs: QuotePrefs, key: String, day: Long) {
        if (offered(prefs)?.first != key) prefs.raw.edit().putString(NOW, "$key|$day").apply()
    }

    fun clearOffered(prefs: QuotePrefs) = prefs.raw.edit().putString(NOW, null).apply()

    fun timesLine(n: Int, hour: Int): String = (if (n == 1) "Helped you once lately" else if (n == 2) "Helped you twice lately" else "Helped you $n times lately") + " · your " + part(hour)
}

/** Discover's daily card when there's something to carry on: what it is, where you are, and today's essay below. */
@Composable
fun CarryOnCard(c: CarryOn, essayTitle: String?, onOpen: () -> Unit, onEssay: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    SoftCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${c.kind} · ${c.at} of ${c.total}", style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
            Text(c.title, fontFamily = BookSerif, fontSize = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (c.subtitle.isNotEmpty()) Text(c.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            androidx.compose.material3.LinearProgressIndicator(
                progress = { (c.at.toFloat() / c.total).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            if (essayTitle != null) Text(
                "Or today's essay: $essayTitle ›", style = MaterialTheme.typography.labelLarge, color = accent,
                modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Open today's essay", onClick = onEssay).padding(vertical = 6.dp),
            )
        }
    }
}
