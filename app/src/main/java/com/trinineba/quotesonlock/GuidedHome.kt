package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

/*
 * The guided sessions' front door: a "Listen now" card on Solace that picks one for the moment, a shelf sorted by
 * need, a page with all of them, and a small sleep card on Today in the evening.
 */

/** Groups by need, the painting each session shows, and which ones are new. */
object GuideShelf {
    val groups: List<Pair<String, List<String>>> = listOf(
        "Calm" to listOf("breathing", "senses", "leaves", "mountain", "safeplace", "walking"),
        "Sleep" to listOf("countdown", "sleep", "backtosleep", "bodyscan"),
        "Kind to yourself" to listOf("kindness", "compassion", "forgive", "gratitude"),
        "Hard moments" to listOf("worry", "bignerves", "conversation", "wave"),
        "Body" to listOf("bodyscan", "tension", "walking", "breathing"),
        "Start the day" to listOf("morning", "gratitude", "senses"),
    )

    /** Sessions added most recently; marked New until they've been played once. */
    private val fresh = setOf("worry", "conversation", "senses", "forgive", "countdown", "bignerves")

    fun art(key: String): Int = when (key) {
        "breathing" -> R.drawable.paint_tetons_frame
        "bodyscan" -> R.drawable.paint_bigsur_frame
        "tension" -> R.drawable.rain_day_frame
        "kindness" -> R.drawable.living_blossom_frame
        "sleep" -> R.drawable.starry_frame
        "morning" -> R.drawable.blossom_frame
        "compassion" -> R.drawable.living_candle_frame
        "leaves" -> R.drawable.paint_autumnriver_frame
        "wave" -> R.drawable.waves_frame
        "backtosleep" -> R.drawable.paint_snowpines_frame
        "walking" -> R.drawable.living_meadow_frame
        "mountain" -> R.drawable.mountains_frame
        "gratitude" -> R.drawable.lanterns_frame
        "safeplace" -> R.drawable.nook_frame
        "worry" -> R.drawable.paint_maroon_frame
        "conversation" -> R.drawable.sea_frame
        "senses" -> R.drawable.paint_sunflowers_frame
        "forgive" -> R.drawable.sunset_frame
        "countdown" -> R.drawable.paint_lakedusk_frame
        "bignerves" -> R.drawable.paint_plains_frame
        else -> R.drawable.paint_tetons_frame
    }

    fun isNew(context: Context, key: String) = key in fresh && key !in GuidePlays.played(context)

    /** "with rain on a tent", from the sound the session plays over. */
    fun soundLine(g: Guide): String = g.sound?.label?.replaceFirstChar { it.lowercase() }?.let { "with $it" } ?: "read aloud"

    fun helped(context: Context, key: String) = CalmLog.entries(context).any { it.tool == "guide:$key" && it.result > 0 }

    /** The session that has helped at this part of the day lately, and the line that says so; null if none. */
    fun helpedPick(context: Context, guides: List<Guide>): Pair<Guide, String>? {
        val prefs = QuotePrefs(context)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val today = Discovery.today()
        val offered = Adapt.offered(prefs)
        val since = offered?.let { java.time.LocalDate.ofEpochDay(it.second).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }
        val last = GuidePlays.last(context)
        val playedSince = offered != null && since != null && last != null && last.key == offered.first && last.time >= since
        val log = CalmLog.entries(context).map { Triple(it.time, it.tool, it.result) }
        val (key, n) = Adapt.helpedNow(log, hour, System.currentTimeMillis(), today, offered, playedSince) ?: return null
        val g = guides.firstOrNull { it.key == key } ?: return null
        if (playedSince) prefs.raw.edit().putString("adapt_now", "$key|$today").apply() else Adapt.markOffered(prefs, key, today)
        return g to Adapt.timesLine(n, hour)
    }

    /** One session for this moment: by the hour first, then new ones, then what has helped, then a gentle rotation. */
    fun pickNow(context: Context, guides: List<Guide>, hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Guide? {
        if (guides.isEmpty()) return null
        fun g(key: String) = guides.firstOrNull { it.key == key }
        when (hour) {
            in 5..9 -> g("morning")?.let { return it }
            in 21..23 -> g("countdown")?.let { return it }
            in 0..4 -> g("backtosleep")?.let { return it }
        }
        guides.firstOrNull { isNew(context, it.key) }?.let { return it }
        val best = CalmLog.helped(context, 60).firstOrNull { it.first.startsWith("guide:") && it.second > 0 }
        best?.let { g(it.first.removePrefix("guide:")) }?.let { return it }
        return guides[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % guides.size]
    }
}

/** Which sessions have been played, and the last one (to pick up again). */
object GuidePlays {
    data class Last(val key: String, val long: Boolean, val time: Long)

    fun record(context: Context, key: String, long: Boolean) {
        val raw = QuotePrefs(context).raw
        raw.edit()
            .putStringSet("guide_played", played(context) + key)
            .putString("guide_last", "$key|${if (long) 1 else 0}|${System.currentTimeMillis()}")
            .apply()
    }

    fun played(context: Context): Set<String> = QuotePrefs(context).raw.getStringSet("guide_played", emptySet()).orEmpty().toSet()

    fun last(context: Context): Last? = QuotePrefs(context).raw.getString("guide_last", null)?.split('|')
        ?.takeIf { it.size == 3 }?.let { Last(it[0], it[1] == "1", it[2].toLongOrNull() ?: 0L) }

    /** The small sleep card on Today in the evening: on unless switched off, and hidden for the night with ✕. */
    fun tonightOn(context: Context) = QuotePrefs(context).raw.getBoolean("guide_tonight", true)
    fun setTonightOn(context: Context, on: Boolean) = QuotePrefs(context).raw.edit().putBoolean("guide_tonight", on).apply()
    private fun nightKey(): Int = Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, -6) }.get(Calendar.DAY_OF_YEAR)
    fun hiddenTonight(context: Context) = QuotePrefs(context).raw.getInt("guide_tonight_hidden", -1) == nightKey()
    fun hideTonight(context: Context) = QuotePrefs(context).raw.edit().putInt("guide_tonight_hidden", nightKey()).apply()
}

/** How a session's minutes read on a card. */
private fun Guide.minutesLine() = "$shortMinutes or $longMinutes min"

@Composable
private fun NewBadge() {
    Text(
        "New",
        style = MaterialTheme.typography.labelSmall.copy(shadow = null),
       fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF2A1C10),
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFFE8B878)).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

@Composable
private fun PlayDisc(size: Int, filled: Boolean, onClick: () -> Unit, label: String) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(if (filled) Color(0xFFE8B878) else MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_play_arrow), contentDescription = null,
            tint = if (filled) Color(0xFF2A1C10) else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size((size * 0.5f).dp),
        )
    }
}

/** Solace's "Listen now": one session picked for the moment, played with one tap. */
@Composable
fun ListenNowCard(adapt: Boolean = false, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val guides = remember { runCatching { Guides.all(context) }.getOrDefault(emptyList()) }
    // In Simple, when adapting: a session that has helped at this part of the day comes first, with the reason.
    val helped = remember(adapt) { if (adapt) GuideShelf.helpedPick(context, guides) else null }
    val g = helped?.first ?: remember { GuideShelf.pickNow(context, guides) } ?: return
    val isNew = remember { helped == null && GuideShelf.isNew(context, g.key) }
    Box(
        Modifier.fillMaxWidth().height(178.dp).clip(RoundedCornerShape(20.dp))
            .clickable(onClickLabel = "Open ${g.title}") { onOpen("guide:" + g.key) },
    ) {
        Image(painterResource(GuideShelf.art(g.key)), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.2f to Color.Black.copy(alpha = 0.05f), 1f to Color.Black.copy(alpha = 0.82f))))
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Guided · read aloud", style = MaterialTheme.typography.labelSmall.copy(shadow = null), color = Color(0xFFFFE2B4))
            if (isNew) NewBadge()
        }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(g.title, fontFamily = BookSerif, fontSize = 23.sp, color = Color.White, fontWeight = FontWeight.Medium)
                Text(g.subtitle, style = MaterialTheme.typography.bodySmall.copy(shadow = null), color = Color.White.copy(alpha = 0.88f), maxLines = 2)
                Text(helped?.second ?: "${g.minutesLine()} · ${GuideShelf.soundLine(g)}", style = MaterialTheme.typography.labelMedium.copy(shadow = null), color = Color(0xFFFFD79C), modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.width(10.dp))
            PlayDisc(52, filled = true, onClick = { onOpen("guideplay:" + g.key) }, label = "Play ${g.title}")
        }
    }
}

/** Chips by need, and a shelf of painted cards for the chosen need. */
@Composable
fun GuidedNeedShelf(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val guides = remember { runCatching { Guides.all(context) }.getOrDefault(emptyList()) }
    var need by rememberSaveable { mutableStateOf(GuideShelf.groups.first().first) }
    val keys = GuideShelf.groups.firstOrNull { it.first == need }?.second.orEmpty()
    val shown = keys.mapNotNull { k -> guides.firstOrNull { it.key == k } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GuideShelf.groups.size) { i ->
                val name = GuideShelf.groups[i].first
                FilterChip(selected = need == name, onClick = { need = name }, label = { Text(name) })
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown.size, key = { need + shown[it].key }) { i -> GuideTile(shown[i]) { onOpen("guide:" + shown[i].key) } }
        }
    }
}

@Composable
private fun GuideTile(g: Guide, onClick: () -> Unit) {
    val context = LocalContext.current
    val isNew = remember(g.key) { GuideShelf.isNew(context, g.key) }
    Box(Modifier.width(140.dp * grown()).height(108.dp * grown()).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Open ${g.title}", onClick = onClick)) {
        Image(painterResource(GuideShelf.art(g.key)), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.15f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
        if (isNew) Box(Modifier.align(Alignment.TopEnd).padding(7.dp)) { NewBadge() }
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            Text(g.title, style = MaterialTheme.typography.labelLarge.copy(shadow = null), color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Text(g.minutesLine(), style = MaterialTheme.typography.labelSmall.copy(shadow = null), color = Color(0xFFFFD79C))
        }
    }
}

/** One row on the all-sessions page. */
@Composable
private fun GuideListRow(g: Guide, line: String, foot: String?, onOpen: () -> Unit, onPlay: () -> Unit) {
    val context = LocalContext.current
    val isNew = remember(g.key) { GuideShelf.isNew(context, g.key) }
    val helped = remember(g.key) { GuideShelf.helped(context, g.key) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = "Open ${g.title}", onClick = onOpen).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painterResource(GuideShelf.art(g.key)), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(g.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                if (isNew) NewBadge()
                if (helped) Text("✓ helped", style = MaterialTheme.typography.labelSmall, color = if (MaterialTheme.colorScheme.surface.luminance() > .5f) Color(0xFF2E6B3A) else Color(0xFF7FC98C), modifier = Modifier.semantics { contentDescription = "You said this helped" })
            }
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (foot != null) Text(foot, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        PlayDisc(36, filled = false, onClick = onPlay, label = "Play ${g.title}")
    }
}

/** Every guided session, grouped by need, with the last one played at the top. */
@Composable
fun GuidedLibraryScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val guides = remember { runCatching { Guides.all(context) }.getOrDefault(emptyList()) }
    val last = remember { GuidePlays.last(context) }
    var tonight by remember { mutableStateOf(GuidePlays.tonightOn(context)) }
    ToolScreen("Guided, read aloud", onBack) {
        item {
            Text(
                "${guides.size} sessions in a calm, recorded voice. Choose short or long; each plays over a soft sound. Headphones help, but aren't needed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        last?.let { l -> guides.firstOrNull { it.key == l.key } }?.let { g ->
            item(key = "gl-last-h") { GuideHeading("Pick up again") }
            item(key = "gl-last") {
                val ago = remember { lastPlayedLine(last!!) }
                GuideListRow(g, ago, null, onOpen = { onOpen("guide:" + g.key) }, onPlay = { onOpen("guideplay:" + g.key + if (last!!.long) ":long" else "") })
            }
        }
        GuideShelf.groups.forEach { (name, keys) ->
            item(key = "gl-h-$name") { GuideHeading(name) }
            keys.mapNotNull { k -> guides.firstOrNull { it.key == k } }.forEach { g ->
                item(key = "gl-$name-${g.key}") {
                    GuideListRow(
                        g, g.subtitle, "${g.minutesLine()} · ${GuideShelf.soundLine(g).removePrefix("with ")}",
                        onOpen = { onOpen("guide:" + g.key) }, onPlay = { onOpen("guideplay:" + g.key) },
                    )
                }
            }
        }
        item(key = "gl-tonight") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("A sleep session on Today", style = MaterialTheme.typography.titleSmall)
                    Text("After 9 in the evening, a small card offers one. ✕ hides it for the night.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(modifier = Modifier.switchFor("A sleep session on Today"), checked = tonight, onCheckedChange = { tonight = it; GuidePlays.setTonightOn(context, it) })
            }
        }
    }
}

@Composable
private fun GuideHeading(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
}

private fun lastPlayedLine(l: GuidePlays.Last): String {
    val days = ((System.currentTimeMillis() - l.time) / 86_400_000L).toInt()
    val whenText = when (days) {
        0 -> "Played today"
        1 -> "Played yesterday"
        in 2..6 -> "Played $days days ago"
        else -> "Played a while ago"
    }
    return whenText + if (l.long) " · long version" else " · short version"
}

/** Today, in the evening: a small card offering a sleep session. */
@Composable
fun TonightGuideCard(onAll: () -> Unit = {}, onPlay: (String) -> Unit) {
    val context = LocalContext.current
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    var hidden by remember { mutableStateOf(GuidePlays.hiddenTonight(context)) }
    if (!(hour >= 21 || hour < 4) || hidden || !GuidePlays.tonightOn(context)) return
    val guides = remember { runCatching { Guides.all(context) }.getOrDefault(emptyList()) }
    val g = guides.firstOrNull { it.key == (if (hour < 4) "backtosleep" else "countdown") } ?: return
    SoftCard(onClick = { onPlay("guideplay:" + g.key) }, modifier = Modifier.fillMaxWidth()) {
      Column {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(GuideShelf.art(g.key)), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f)) {
                Text(g.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Tonight · ${g.shortMinutes} min, read aloud ${GuideShelf.soundLine(g).replace("with ", "over ")}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PlayDisc(38, filled = true, onClick = { onPlay("guideplay:" + g.key) }, label = "Play ${g.title}")
            Box(
                Modifier.size(32.dp).clip(CircleShape).clickable(onClickLabel = "Hide for tonight") { GuidePlays.hideTonight(context); hidden = true },
                contentAlignment = Alignment.Center,
            ) { Text("✕", modifier = Modifier.says("Hide for tonight"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Box(Modifier.padding(end = 6.dp, bottom = 4.dp)) { AllSleepLink(onAll) }
      }
    }
}

@Composable
private fun AllSleepLink(onAll: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Spacer(Modifier.weight(1f))
        Text(
            "All sleep options ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Open the Sleep page", onClick = onAll).padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

/**
 * Late in the evening, Close the day and the bedtime session are one card on Today rather than two: the ritual
 * first (ticked once done), then the session, then its sound fading away. ✕ folds both away for the night.
 */
object Tonight {
    /** The bedtime session for now: counting down from 21:00, back to sleep before 04:00; null when off or hidden. */
    fun guide(context: Context, hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Guide? {
        if (!(hour >= 21 || hour < 4) || GuidePlays.hiddenTonight(context) || !GuidePlays.tonightOn(context)) return null
        val key = if (hour < 4) "backtosleep" else "countdown"
        return runCatching { Guides.all(context) }.getOrDefault(emptyList()).firstOrNull { it.key == key }
    }

    /** True when the evening ritual and the bedtime session would both be on Today, so they show as one card. */
    fun merged(context: Context, prefs: QuotePrefs, hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean =
        Rituals.onToday(prefs) && Rituals.forHour(hour) == RitualKind.EVENING &&
            !Rituals.skippedToday(prefs, RitualKind.EVENING) && guide(context, hour) != null
}

@Composable
fun TonightCard(prefs: QuotePrefs, refresh: Any?, onRitual: () -> Unit, onPlay: (String) -> Unit, onHidden: () -> Unit, onAll: () -> Unit = {}) {
    val context = LocalContext.current
    val g = remember(refresh) { Tonight.guide(context) } ?: return
    val done = remember(refresh) { Rituals.doneToday(prefs, RitualKind.EVENING) }
    val steps = remember(refresh) { Rituals.steps(prefs, RitualKind.EVENING).filter { it.second && it.first != RitualStep.SLEEP }.map { it.first } }
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Tonight",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(36.dp).clip(CircleShape).clickable(onClickLabel = "Hide for tonight") {
                        Rituals.skipToday(prefs, RitualKind.EVENING); GuidePlays.hideTonight(context); onHidden()
                    },
                    contentAlignment = Alignment.Center,
                ) { Text("✕", modifier = Modifier.says("Hide for tonight"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            @Composable
            fun Step(mark: String, filled: Color?, title: String, note: String, label: String?, onClick: (() -> Unit)?) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .then(if (onClick != null) Modifier.clickable(onClickLabel = label, onClick = onClick) else Modifier)
                        .padding(vertical = 7.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(26.dp).clip(CircleShape).background(filled ?: MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) { Text(mark, fontSize = 12.sp, color = if (filled != null) Color(0xFF1A1408) else MaterialTheme.colorScheme.onSurfaceVariant) }
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = if (onClick != null && filled != null) FontWeight.SemiBold else FontWeight.Normal)
                        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val gold = MaterialTheme.colorScheme.primary
            if (done) Step("✓", Color(0xFF7FC98C), "Close the day", "Done", null, null)
            else Step("1", gold, "Close the day", if (steps.isEmpty()) "Straight to sleep" else "About ${Rituals.minutes(steps)} min · a look back, then rest", "Begin Close the day", onRitual)
            Step("▶", if (done) gold else null, g.title, "${g.shortMinutes} min, read aloud ${GuideShelf.soundLine(g)}", "Play ${g.title}") { onPlay("guideplay:" + g.key) }
            if (g.sound != null) Step("☾", null, "Then ${g.sound.label.lowercase()} until you sleep", "It fades out slowly on its own", null, null)
            AllSleepLink(onAll)
        }
    }
}

/** The sessions on the Sleep page, in the order you'd reach for them. */
private val SLEEP_KEYS = listOf("countdown", "sleep", "backtosleep", "bodyscan")

/** Tonight's sleep session: back to sleep in the small hours, counting down otherwise. */
private fun sleepPick(guides: List<Guide>, hour: Int): Guide? =
    guides.firstOrNull { it.key == (if (hour in 0..4) "backtosleep" else "countdown") } ?: guides.firstOrNull { it.key in SLEEP_KEYS }

/** A picture card with a label, a title and a line, used for the Sleep card on Solace and the top of the Sleep page. */
@Composable
private fun PictureCard(art: Int, label: String, title: String, line: String, small: String?, height: Int, onClick: () -> Unit, play: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.fillMaxWidth().height(height.dp).clip(shape).clickable(onClickLabel = title, onClick = onClick)
            .semantics { contentDescription = "$label. $title. $line" },
    ) {
        Image(painterResource(art), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.5f), 0.32f to Color.Black.copy(alpha = 0.1f), 1f to Color.Black.copy(alpha = 0.82f))))
        Text(
            label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFE2B4),
            modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
        )
        Row(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontFamily = BookSerif, fontSize = 23.sp, lineHeight = 27.sp)
                Text(line, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall.copy(shadow = null))
                small?.let { Text(it, color = Color(0xFFFFD79C), style = MaterialTheme.typography.bodySmall.copy(shadow = null)) }
            }
            if (play != null) {
                Spacer(Modifier.width(10.dp))
                PlayDisc(50, filled = true, onClick = play, label = "Play $title")
            }
        }
    }
}

/** Solace: one way into everything for bedtime. */
@Composable
fun SleepCard(onOpen: () -> Unit) {
    PictureCard(
        R.drawable.paint_lakedusk_frame, "Sleep", "Ready for bed?",
        "Wind down, a sleep session, sounds that fade", null, height = 116, onClick = onOpen,
    )
}

/**
 * The Sleep page: everything for bedtime in the order you'd use it. Tonight's session first (back to sleep
 * in the small hours), then Close the day, Wind down, the other sleep sessions, and sounds that fade away.
 */
@Composable
fun SleepHubScreen(prefs: QuotePrefs, onBack: () -> Unit, onTool: (String) -> Unit) {
    val context = LocalContext.current
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val guides = remember { runCatching { Guides.all(context) }.getOrDefault(emptyList()).filter { it.key in SLEEP_KEYS }.sortedBy { SLEEP_KEYS.indexOf(it.key) } }
    val pick = remember(guides) { sleepPick(guides, hour) }
    val closed = remember { Rituals.doneToday(prefs, RitualKind.EVENING) }
    ToolScreen("Sleep", onBack) {
        pick?.let { g ->
            item(key = "sl-pick") {
                PictureCard(
                    GuideShelf.art(g.key), if (hour >= 19 || hour <= 4) "Tonight" else "For bedtime", g.title, g.subtitle,
                    "${g.minutesLine()} · ${GuideShelf.soundLine(g)}", height = 170,
                    onClick = { onTool("guide:" + g.key) }, play = { onTool("guideplay:" + g.key) },
                )
            }
        }
        item(key = "sl-better") {
            ToolRow(R.drawable.ic_bedtime, "Sleep better", remember { sleepBetterLine(prefs) }) { onTool("sleepbetter") }
        }
        item(key = "sl-close") {
            ToolRow(R.drawable.ic_bedtime, if (closed) "Close the day ✓" else "Close the day", if (closed) "Done for today" else "A sound, a look back, an affirmation") { onTool("ritual:evening") }
        }
        item(key = "sl-wind") {
            ToolRow(R.drawable.ic_spa, "Wind down", "A dim screen, slow reading, sounds that fade away") { onTool("winddown") }
        }
        item(key = "sl-label") {
            Text("Sleep sessions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
        }
        guides.filter { it.key != pick?.key }.forEach { g ->
            item(key = "sl-g-${g.key}") {
                ToolRow(R.drawable.ic_play_arrow, g.title, "${g.subtitle} · ${g.minutesLine()}") { onTool("guide:" + g.key) }
            }
        }
        item(key = "sl-sounds") {
            ToolRow(R.drawable.ic_graphic_eq, "Sounds until I sleep", "Rain, sea, fire · they fade out on their own") { onTool("sounds") }
        }
        item(key = "sl-dream") {
            ToolRow(R.drawable.ic_edit, "Change a bad dream", "For one that keeps coming back · in the daytime") { onTool("dream") }
        }
    }
}
