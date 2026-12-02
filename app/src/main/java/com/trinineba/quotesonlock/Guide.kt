package com.trinineba.quotesonlock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/*
 * How to use the app: one guide with quick links to each part (it replaces the short tour), and, on the first
 * days, one small tip at a time on Today. Every path named here matches the app's own labels.
 */

private val GuideGold = Color(0xFFF2D49A)

/** The guide's parts, in order, with the label of each quick link. */
private val GUIDE_PARTS = listOf("Getting around", "A quote", "Lock screen", "Not showing?", "Your look", "Solace", "Tips")

/**
 * The guide. [onOpenLockSettings] (optional) opens Settings › Lock screen & daily quote from the lock-screen part;
 * [onOpenAppearance] (optional) opens Appearance from "Your look".
 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HowToUseScreen(onBack: () -> Unit, onOpenLockSettings: (() -> Unit)? = null, onOpenAppearance: (() -> Unit)? = null) {
    BackHandler(onBack = onBack)
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var shown by remember { mutableIntStateOf(0) }
    // The pinned quick links' height, so a part opens just below them rather than behind them.
    var linksHeight by remember { mutableIntStateOf(0) }
    // The header and the quick links are the first two items; part i is item i + 2.
    fun jump(i: Int) { shown = i; scope.launch { list.animateScrollToItem(i + 2, -(linksHeight + 24)) } }
    Scaffold { padding ->
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "g-head") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable(onClickLabel = "Back", onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                    Text("How to use the app", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 14.dp))
                }
            }
            // The quick links stay at the top while you read, on a solid backing.
            stickyHeader(key = "g-links") {
                FlowRow(
                    Modifier.fillMaxWidth().onSizeChanged { linksHeight = it.height }.clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 1f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GUIDE_PARTS.forEachIndexed { i, label ->
                        FilterChip(selected = shown == i, onClick = { jump(i) }, label = { Text(label) })
                    }
                }
            }
            guidePart("g-around", "GETTING AROUND", "Four places, along the bottom") {
                TabStrip()
                Defs(
                    "Today" to "Your quote for now, with On this day and a word for the morning",
                    "Discover" to "Everything to explore: search, the library, essays, ideas, myths and curiosity trails",
                    "Yours" to "What you keep: favourites, collections, notes and quotes of your own",
                    "Solace" to "For when it's too much: breathing, calm sounds and gentle words",
                )
                Text("At the top of every page, two round buttons:", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundIcon(R.drawable.ic_search); RoundIcon(R.drawable.ic_settings)
                }
                Defs(
                    "Search" to "Anything: a word, a feeling (\"can't sleep\"), an author, a title. On Discover it's the bar at the top",
                    "Settings" to "Pause, the lock screen, which quotes you see, Appearance, backup. Hold it to go straight to Appearance",
                )
            }
            guidePart("g-quote", "ON TODAY", "Everything a quote can do") {
                Steps(
                    "Swipe" to "left for the next quote, right to go back",
                    "Tap the words" to "to open the quote's page: where it comes from, what it means, and your note",
                    "Tap the name" to "to meet the author",
                    "♡ Save" to "to keep it in Yours",
                    "⋯ More" to "for Reflect (a small question, answered in your notes), Read aloud, More like this, sharing, copying and the quote in context",
                )
                Text(
                    "Under the quote, More from today opens On this day and your affirmation.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            guidePart("g-lock", "ON YOUR PHONE", "A quote on your lock screen") {
                Steps(
                    "1" to "Open Settings (the ⚙ button)",
                    "2" to "Turn on the switch beside Lock screen & daily quote, and allow notifications when Android asks",
                    "3" to "Tap that row to choose how often the quote changes",
                )
                onOpenLockSettings?.let { open -> LinkRow("Open it straight away ›", onClick = open) }
                Text("Also", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                Steps(
                    "Widget" to "Appearance › Lock screen › Add large or Add small",
                    "Live wallpaper" to "Appearance › Lock screen › Live wallpaper › Set",
                    "A quiet spell" to "Settings › Pause rests the lock-screen quote and reminders for an hour, until tomorrow or until you say. Pause on the lock-screen quote rests it until morning",
                    "A morning word" to "Solace › Words to stand on › A morning affirmation",
                )
            }
            guidePart("g-lockhelp", "IF IT DOESN'T SHOW", "Not seeing quotes on your lock screen?") {
                Text(
                    "The lock-screen quote is a quiet notification, so it never buzzes. Some phones hide quiet notifications on the lock screen, or stop apps in the background to save battery. Find your phone below:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Defs(
                    "Most phones" to "Settings › Notifications › Notifications on lock screen › choose \"Show conversations, default, and silent\"",
                    "Samsung" to "Settings › Notifications › Lock screen notifications › turn it on and choose to show content. Then Settings › Battery › Background usage limits: make sure Quotes on Lock isn't a sleeping app",
                    "Xiaomi, Redmi, POCO" to "Settings › Apps › Quotes on Lock: turn on Autostart, set Battery saver to No restrictions, and allow lock screen notifications",
                    "Others" to "In the app's settings, allow notifications on the lock screen and set its battery use to Unrestricted",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    LinkRow("Notifications ›", Modifier.weight(1f)) { PhoneSettings.notifications(context) }
                    LinkRow("App & battery ›", Modifier.weight(1f)) { PhoneSettings.app(context) }
                }
            }
            guidePart("g-look", "YOUR LOOK", "Make it yours") {
                Text(
                    "Open Settings › Appearance (or hold the ⚙ button). A small preview stays at the top while you change things, and four tabs keep it short:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Defs(
                    "Theme" to "40 paintings and moving scenes, swiped sideways by group. Some can follow the time of day",
                    "Card & text" to "How strong the card is, the font, the size and the colour",
                    "Lock screen" to "Separate themes for the lock screen, the widget and Solace, and the live wallpaper",
                    "Voice" to "How quotes are read aloud",
                )
                onOpenAppearance?.let { open -> LinkRow("Open Appearance ›", onClick = open) }
            }
            guidePart("g-solace", "FOR HARDER DAYS", "Solace") {
                Text(
                    "The last tab along the bottom. Start with \"It's too much right now\" for one breath with you, or tap \"How are you right now?\" " +
                        "and pick a feeling for a suggestion. All tools has breathing, calm sounds (with a sleep timer), guided sessions read aloud " +
                        "and gentle words. Scene, beside the question, changes Solace's own picture.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "If you need a person, \"Talk to someone\" lists free, confidential crisis lines you can text, chat with or call. " +
                        "Solace is a companion, not a medical or emergency service.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            guidePart("g-tips", "TIPS", "Small things worth knowing") {
                Defs(
                    "Search" to "understands feelings and forgives typos: try \"letting go\" or \"Neitzsche\"",
                    "Not sure?" to "Discover › Start here asks what you're in the mood for",
                    "Back up" to "Settings › About & backup › Save backup file, kept wherever you choose",
                    "Too many?" to "Settings › Quotes & authors turns any writers or kinds of quote on or off",
                )
            }
            item(key = "g-end") { TextButton(onClick = onBack) { Text("Got it") } }
        }
    }
}

private fun LazyListScope.guidePart(key: String, kicker: String, title: String, body: @Composable () -> Unit) {
    item(key = key) {
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(kicker, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp, color = MaterialTheme.colorScheme.primary)
                Text(title, fontFamily = BookSerif, fontSize = 21.sp)
                body()
            }
        }
    }
}

/** A row of term and meaning, the term in gold. */
@Composable
private fun Defs(vararg rows: Pair<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { (term, meaning) ->
            Row {
                Text(term, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(92.dp))
                Text(meaning, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Steps: a gold badge (a number or a short name), then what to do. */
@Composable
private fun Steps(vararg rows: Pair<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { (badge, text) ->
            if (badge.length <= 2) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(GuideGold), contentAlignment = Alignment.Center) {
                        Text(badge, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1408))
                    }
                    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 10.dp))
                }
            } else {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)) { append(badge) }
                        append(" "); append(text)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun TabStrip() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        listOf(R.drawable.ic_today to "Today", R.drawable.ic_explore to "Discover", R.drawable.ic_bookmark to "Yours", R.drawable.ic_spa to "Solace").forEach { (icon, name) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(name, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: Int) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
}

@Composable
private fun LinkRow(text: String, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
    )
}

/**
 * The notices that help in the first days take turns, so there is never more than one at a time: Start here (on
 * Discover) on the first day, then one tip a day on Today for the next week. While the app is paused, the small
 * paused line on Today takes the tip's place.
 */
object Notices {
    private const val DAY = 24L * 60 * 60 * 1000

    /** When the app was first opened (the first time Today was shown). */
    fun firstSeen(prefs: QuotePrefs): Long =
        prefs.homeHintSince.let { if (it == 0L) System.currentTimeMillis().also { now -> prefs.homeHintSince = now } else it }

    private fun startOfDay(ms: Long): Long = java.util.Calendar.getInstance().apply {
        timeInMillis = ms
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** 0 on the first day, 1 on the second, and so on (calendar days, not 24-hour spans). */
    fun day(prefs: QuotePrefs, now: Long = System.currentTimeMillis()): Int =
        Math.round((startOfDay(now) - startOfDay(firstSeen(prefs))) / DAY.toDouble()).toInt()

    /** The Start here card: the first day only, until it has been opened. After that it's a small link. */
    fun startHere(prefs: QuotePrefs): Boolean = !prefs.raw.getBoolean("start_seen", false) && day(prefs) == 0
}

/** The first week's tips on Today: one a day, from the second day. ✕ hides the day's tip; the next comes tomorrow. */
object TodayTips {
    val all = listOf(
        "Search and Settings are at the top of every page. Hold Settings for Appearance, the look of the app.",
        "Swipe the quote left for the next one, right to go back. Tap the words to open its page.",
        "Tap ♡ Save to keep a line in Yours. ••• More has Reflect, Read aloud, More like this and Share.",
        "Want a quote on your lock screen? Open Settings ⚙ and turn on Lock screen & daily quote.",
        "Need a quiet spell? Pause, at the top of Settings, rests the lock-screen quote and reminders for a while.",
        "On a hard day, Solace is at the bottom right. Tap How are you right now? and it finds what helps.",
    )

    /** The tip to show today, or -1: none on the first day, after the first week, once all are seen, or when turned off. */
    fun current(prefs: QuotePrefs): Int {
        val raw = prefs.raw
        if (raw.getBoolean("tips_off", false)) return -1
        val today = Notices.day(prefs)
        if (today !in 1..7) return -1
        var index = raw.getInt("tip_index", 0)
        val shownDay = raw.getInt("tip_day", -1)
        // A new day brings the next tip.
        if (shownDay != today) {
            if (shownDay >= 0) index++
            raw.edit().putInt("tip_index", index).putInt("tip_day", today).apply()
        }
        if (raw.getInt("tip_hidden_day", -1) == today) return -1
        return if (index < all.size) index else -1
    }

    /** ✕: no more tips today. */
    fun hideToday(prefs: QuotePrefs) = prefs.raw.edit().putInt("tip_hidden_day", Notices.day(prefs)).apply()

    fun turnOff(prefs: QuotePrefs) = prefs.raw.edit().putBoolean("tips_off", true).apply()
}

/** The day's tip on Today. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayTipCard(prefs: QuotePrefs, onOpenGuide: () -> Unit) {
    val index = remember { TodayTips.current(prefs) }
    var hidden by remember { mutableStateOf(false) }
    if (hidden || index < 0) return
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(GuideGold.copy(alpha = 0.22f), Color(0xFF2B4C8C).copy(alpha = 0.55f))))
            .border(1.dp, GuideGold.copy(alpha = 0.45f), shape)
            .padding(start = 14.dp, top = 10.dp, bottom = 6.dp, end = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = GuideGold, fontWeight = FontWeight.SemiBold)) { append("Today's tip · ") }
                    append(TodayTips.all[index])
                },
                style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f).padding(top = 2.dp),
            )
            Text(
                "✕", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp,
                modifier = Modifier.clip(CircleShape).clickable(onClickLabel = "Hide today's tip") { TodayTips.hideToday(prefs); hidden = true }.padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        // The buttons wrap onto a second line at large text sizes, so none is pushed off the card.
        FlowRow(verticalArrangement = Arrangement.Center) {
            TextButton(onClick = onOpenGuide) { Text("See the whole guide ›", color = GuideGold) }
            TextButton(onClick = { TodayTips.turnOff(prefs); hidden = true }) { Text("Turn off tips", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp) }
        }
    }
}

/** On this day and the day's affirmation, folded into one quiet row on Today until asked for. */
@Composable
fun MoreFromToday(affirm: Boolean, onOnThisDay: () -> Unit, onAffirm: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { context.getSharedPreferences("quotesonlock", android.content.Context.MODE_PRIVATE) }
    var open by remember { mutableStateOf(store.getBoolean("today_more_open", false)) }
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(1.dp, accent.copy(alpha = 0.3f), shape)
                .clickable(onClickLabel = if (open) "Hide more from today" else "Show more from today") {
                    open = !open; store.edit().putBoolean("today_more_open", open).apply()
                }
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("More from today", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (affirm) "On this day · Your affirmation" else "On this day",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painterResource(R.drawable.ic_arrow_forward), contentDescription = null, tint = accent,
                modifier = Modifier.padding(10.dp).size(18.dp).rotate(if (open) -90f else 90f),
            )
        }
        if (open) {
            OnThisDayCard(onOnThisDay)
            if (affirm) AffirmTodayCard(onAffirm)
        }
    }
}

/** Opens this app's pages in the phone's own settings. */
object PhoneSettings {
    fun notifications(context: android.content.Context) {
        val i = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        open(context, i)
    }

    fun app(context: android.content.Context) {
        open(context, android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName)))
    }

    private fun open(context: android.content.Context, intent: android.content.Intent) {
        runCatching { context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
}
