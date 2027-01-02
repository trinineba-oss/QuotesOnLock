package com.trinineba.quotesonlock

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Two short rituals, one to open the day and one to close it. Each is a row of small steps the app already has
 * (the word-by-word reveal, a few breaths, a question for the journal, the sounds, the sleep screen), run one after
 * another by a single Begin button over the person's own theme. Every step can be skipped and the ritual left at any
 * time. Finishing one leaves a quiet mark for the day; nothing is ever counted against anyone, and there are no streaks.
 */
enum class RitualKind(val key: String, val title: String, @DrawableRes val icon: Int, val doneLine: String) {
    MORNING("morning", "Open the day", R.drawable.ic_sunny, "The day is open"),
    MIDDAY("midday", "A midday pause", R.drawable.ic_spa, "Back to the day"),
    EVENING("evening", "Close the day", R.drawable.ic_bedtime, "The day is closed");

    companion object {
        fun fromKey(key: String?): RitualKind? = entries.firstOrNull { it.key == key }
    }
}

/**
 * One step of a ritual. [tool] steps open one of the app's own tools and come back to the ritual afterwards;
 * the rest are drawn inside the ritual. [seconds] is a rough length, for the "about N minutes" line.
 */
enum class RitualStep(
    val key: String,
    val kind: RitualKind,
    val title: String,
    val note: String,
    val seconds: Int,
    val defaultOn: Boolean,
    val tool: String? = null,
) {
    LINE("line", RitualKind.MORNING, "Today's line", "Today's quote, word by word; read aloud if you like", 45, true),
    BREATHS("breaths", RitualKind.MORNING, "Three slow breaths", "About half a minute, with soft vibrations", 45, true),
    AFFIRM("affirmation", RitualKind.MORNING, "Words to stand on", "Today's affirmation, said with you", 60, true),
    INTENTION("intention", RitualKind.MORNING, "One intention", "What matters today?", 90, true),
    GENTLE("gentle", RitualKind.MORNING, "A gentle start", "Guided and read aloud, about 4 minutes", 240, false, "guide:morning"),
    WORK("work", RitualKind.MORNING, "The morning's work", "Marcus Aurelius on getting up", 180, false, "practice:morning"),
    PAGES("pages", RitualKind.MORNING, "Morning pages", "Write freely for a few minutes", 300, false, "practice:pages"),
    SENSES("senses", RitualKind.MORNING, "Five senses", "Arrive where you are, about 2 minutes", 120, false, "guide:senses"),
    BIG_DAY("bignerves", RitualKind.MORNING, "Before something big", "For a day with an exam, a talk or a hard call", 120, false, "guide:bignerves"),
    WALK("walking", RitualKind.MORNING, "A slow walk", "Step by step, read aloud, about 3 minutes", 180, false, "guide:walking"),

    MIDLINE("midline", RitualKind.MIDDAY, "A line for the afternoon", "A steadying line, read slowly", 45, true),
    MID_BREATHS("midbreaths", RitualKind.MIDDAY, "Three slow breaths", "About half a minute, with soft vibrations", 45, true),
    CHECKIN("checkin", RitualKind.MIDDAY, "Back to what matters", "This morning's intention, or one for the afternoon", 60, true),
    MID_SPACE("breathingspace", RitualKind.MIDDAY, "Breathing space", "A short pause in three steps, about 3 minutes", 180, false, "guide:breathing"),
    MID_SENSES("midsenses", RitualKind.MIDDAY, "Five senses", "Arrive where you are, about 2 minutes", 120, false, "guide:senses"),
    MID_WALK("midwalk", RitualKind.MIDDAY, "A slow walk", "Step by step, read aloud, about 3 minutes", 180, false, "guide:walking"),
    MID_WAVE("midwave", RitualKind.MIDDAY, "Riding the wave", "When a strong feeling has built up", 180, false, "guide:wave"),

    SOUND("sound", RitualKind.EVENING, "Tonight's sound", "Starts softly and fades out as you sleep", 30, true),
    LOOKBACK("lookback", RitualKind.EVENING, "Look back kindly", "One good thing, and Seneca's question if you like; on Sundays, the week", 150, true),
    WORRY("worry", RitualKind.EVENING, "Put the worry down", "Write it down for tomorrow's worry time", 90, false, "worry"),
    SIGHS("sighs", RitualKind.EVENING, "Three long sighs", "A double breath in, a long breath out", 40, false),
    THANKS("thanks", RitualKind.EVENING, "Thank you", "A guided few minutes of gratitude", 240, false, "guide:gratitude"),
    NIGHT_AFFIRM("nightaffirm", RitualKind.EVENING, "Words to rest on", "An affirmation for the night, said with you", 60, true),
    NIGHTLINE("nightline", RitualKind.EVENING, "Tonight's line", "A quiet line for the night, read slowly", 60, true),
    TENSION("tension", RitualKind.EVENING, "Let go of tension", "Tense, then release, muscle by muscle", 420, false, "guide:tension"),
    KIND_WISHES("kindness", RitualKind.EVENING, "Kind wishes", "Loving-kindness, for yourself and others", 300, false, "guide:kindness"),
    FORGIVE("forgive", RitualKind.EVENING, "Forgive yourself", "For the thing you keep replaying", 180, false, "guide:forgive"),
    GUIDED_SLEEP("intosleep", RitualKind.EVENING, "Into sleep, guided", "A slow wind-down, read aloud", 300, false, "guide:sleep"),
    SLEEP("sleep", RitualKind.EVENING, "Into the dark", "The sleep screen; the sound fades out by itself", 0, true);

    companion object {
        fun of(kind: RitualKind): List<RitualStep> = entries.filter { it.kind == kind }
        fun fromKey(key: String): RitualStep? = entries.firstOrNull { it.key == key }
    }
}

/** A sound to close the day with: one of the calming sounds or ready-made scenes, or silence. */
class RitualSound(val key: String, val label: String, val layers: List<SoundLayer>)

object Rituals {
    /** Where to pick up a ritual after one of its steps opened another tool: (ritual key, step index). */
    val resume = mutableStateOf<Pair<String, Int>?>(null)

    /** The ritual offered at [hour]: mornings from 5 to 11, middays from 11 to 3, evenings from 7 pm until 3 am. */
    fun forHour(hour: Int): RitualKind? = when {
        hour in 5..10 -> RitualKind.MORNING
        hour in 11..14 -> RitualKind.MIDDAY
        hour >= 19 || hour < 3 -> RitualKind.EVENING
        else -> null
    }

    /** The day a ritual belongs to: an evening finished after midnight still closes the day before. */
    fun dayOf(kind: RitualKind, epochDay: Long, hour: Int): Long =
        if (kind == RitualKind.EVENING && hour < 3) epochDay - 1 else epochDay

    fun today(kind: RitualKind): Long {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return dayOf(kind, OccasionDay.date().toEpochDay(), hour)
    }

    // --- Steps: which are on, in what order. Stored as "key:1,key:0,...". ---

    /** Reads the saved steps; steps added in a later version join before the last one, as their default says. */
    fun parseSteps(raw: String?, kind: RitualKind): List<Pair<RitualStep, Boolean>> {
        val all = RitualStep.of(kind)
        val saved = raw.orEmpty().split(',').mapNotNull { part ->
            val step = RitualStep.fromKey(part.substringBefore(':'))?.takeIf { it.kind == kind } ?: return@mapNotNull null
            step to (part.substringAfter(':', "1") != "0")
        }.distinctBy { it.first }
        val missing = all.filter { s -> saved.none { it.first == s } }.map { it to it.defaultOn }
        // Into the dark is always last: once the screen goes dark there is nothing after it.
        val merged = (saved + missing).filter { it.first != RitualStep.SLEEP }
        val sleep = (saved + missing).firstOrNull { it.first == RitualStep.SLEEP }
        return merged + listOfNotNull(sleep)
    }

    fun encodeSteps(steps: List<Pair<RitualStep, Boolean>>): String =
        steps.joinToString(",") { "${it.first.key}:${if (it.second) 1 else 0}" }

    fun steps(prefs: QuotePrefs, kind: RitualKind): List<Pair<RitualStep, Boolean>> =
        parseSteps(prefs.raw.getString("ritual_steps_${kind.key}", null), kind)

    fun saveSteps(prefs: QuotePrefs, kind: RitualKind, steps: List<Pair<RitualStep, Boolean>>) {
        prefs.raw.edit().putString("ritual_steps_${kind.key}", encodeSteps(steps)).apply()
    }

    /** About how long the steps that are on take, in whole minutes (at least one). */
    fun minutes(steps: List<RitualStep>): Int = ((steps.sumOf { it.seconds } + 30) / 60).coerceAtLeast(1)

    /** A one-line summary for the Today card: "Today's line · Three slow breaths · One intention · about 3 min". */
    fun summary(kind: RitualKind, steps: List<RitualStep>): String {
        val shown = steps.filter { it != RitualStep.SLEEP }
        val names = shown.joinToString(" · ") { it.title }
        val tail = if (RitualStep.SLEEP in steps) ", then sleep" else ""
        return if (shown.isEmpty()) "Straight to sleep" else "$names · about ${minutes(shown)} min$tail"
    }

    // --- Days: a quiet mark for each day a ritual was finished, for the "days you paused" calendar. ---

    fun addDay(raw: String?, day: Long, keep: Int = 400): String =
        (raw.orEmpty().split(',').mapNotNull { it.toLongOrNull() } + day).distinct().sorted().takeLast(keep).joinToString(",")

    fun days(prefs: QuotePrefs, kind: RitualKind): Set<Long> =
        prefs.raw.getString("ritual_done_${kind.key}", null).orEmpty().split(',').mapNotNull { it.toLongOrNull() }.toSet()

    fun markDone(prefs: QuotePrefs, kind: RitualKind) {
        val key = "ritual_done_${kind.key}"
        val first = firstDay(prefs, kind) ?: today(kind)
        prefs.raw.edit().putString(key, addDay(prefs.raw.getString(key, null), today(kind)))
            .putLong("ritual_first_${kind.key}", first).apply()
    }

    /** The first day this ritual was finished, kept apart from the marks so it outlives them. */
    fun firstDay(prefs: QuotePrefs, kind: RitualKind): Long? =
        prefs.raw.getLong("ritual_first_${kind.key}", Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE } ?: days(prefs, kind).minOrNull()

    /** Whole years since [first] when [day] falls on its date again, else 0. A 29 February keeps its own day. */
    fun yearsOn(first: Long, day: Long): Int {
        val a = LocalDate.ofEpochDay(first)
        val b = LocalDate.ofEpochDay(day)
        return if (b.year > a.year && a.monthValue == b.monthValue && a.dayOfMonth == b.dayOfMonth) b.year - a.year else 0
    }

    /** The finish line on the day a ritual comes round again: once a year, never a count of days. */
    fun anniversaryLine(kind: RitualKind, years: Int): String? {
        if (years <= 0) return null
        val ago = when (years) { 1 -> "A year"; 2 -> "Two years"; 3 -> "Three years"; else -> "$years years" }
        return "$ago ago today you first " + when (kind) {
            RitualKind.MORNING -> "opened the day here."
            RitualKind.MIDDAY -> "paused here at midday."
            RitualKind.EVENING -> "closed the day here."
        }
    }

    fun doneToday(prefs: QuotePrefs, kind: RitualKind): Boolean = today(kind) in days(prefs, kind)

    /** "Not today": the card folds into a small link until the next morning or evening. */
    fun skipToday(prefs: QuotePrefs, kind: RitualKind) {
        prefs.raw.edit().putLong("ritual_skip_${kind.key}", today(kind)).apply()
    }

    fun skippedToday(prefs: QuotePrefs, kind: RitualKind): Boolean = prefs.raw.getLong("ritual_skip_${kind.key}", Long.MIN_VALUE) == today(kind)

    fun onToday(prefs: QuotePrefs): Boolean = prefs.raw.getBoolean("ritual_on_today", true)

    fun setOnToday(prefs: QuotePrefs, on: Boolean) {
        prefs.raw.edit().putBoolean("ritual_on_today", on).apply()
    }

    // --- The morning's intention, shown again in the evening. ---

    fun intention(prefs: QuotePrefs): String? {
        val raw = prefs.raw.getString("ritual_intention", null) ?: return null
        val day = raw.substringBefore('|').toLongOrNull() ?: return null
        return raw.substringAfter('|').takeIf { day == today(RitualKind.MORNING) && it.isNotBlank() }
    }

    fun setIntention(prefs: QuotePrefs, text: String) {
        prefs.raw.edit().putString("ritual_intention", "${today(RitualKind.MORNING)}|${text.trim()}").apply()
    }

    // --- Sundays: the evening looks back over the week. ---

    /** The questions an intention is saved under, morning or midday. */
    val INTENTION_QUESTIONS = setOf("What matters today?", "What matters this afternoon?", "What matters now?")
    const val CLOSING = "Closing the day"
    const val GOOD = "One good thing from today"
    const val WEEK = "Looking back on the week"

    fun isSunday(day: Long): Boolean = LocalDate.ofEpochDay(day).dayOfWeek == java.time.DayOfWeek.SUNDAY

    /** The week's intentions and good things, oldest first, from notes written in the seven days before [now]. */
    fun week(notes: List<Note>, now: Long): Pair<List<String>, List<String>> {
        val recent = notes.filter { it.isReflection && it.id in (now - 7 * 24 * 3600_000L)..now }.sortedBy { it.id }
        val intentions = recent.filter { it.title in INTENTION_QUESTIONS }.map { it.body.trim() }.filter { it.isNotEmpty() }.distinct()
        val good = recent.filter { it.title == CLOSING }.mapNotNull { n ->
            n.body.split("\n\n").firstOrNull { it.startsWith(GOOD + "\n") }?.substringAfter('\n')?.trim()?.takeIf { it.isNotEmpty() }
        }
        return intentions to good
    }

    // --- The year's days: a line for the day, and a word at the end. ---

    /** The holiday today falls on, if any (birthdays and the like belong to someone else's day, not the calendar's). */
    fun holiday(date: LocalDate = OccasionDay.date()): Occasion? = Occasions.today(date)?.takeIf { it.ofTheYear }

    /** A line from the holiday's shelf, a different one for the morning, the midday and the evening. */
    fun holidayLine(context: Context, repo: QuoteRepository, occasion: Occasion, kind: RitualKind, day: Long): Quote? {
        val shelf = Occasions.shelves(context, repo.bundled())[occasion].orEmpty().filter { it.text.length in 20..260 }
        if (shelf.isEmpty()) return null
        return shelf[Math.floorMod(day * 3 + kind.ordinal, shelf.size.toLong()).toInt()]
    }

    fun greeting(occasion: Occasion): String? = when (occasion) {
        Occasion.NEW_YEAR -> "Happy New Year."
        Occasion.CARNIVAL -> "Happy Carnival."
        Occasion.EID -> "Eid Mubarak."
        Occasion.MOTHER -> "Happy Mother's Day."
        Occasion.FATHER -> "Happy Father's Day."
        Occasion.DIVALI -> "Happy Divali."
        Occasion.CHRISTMAS -> "Merry Christmas."
        else -> null
    }

    // --- A singing bowl, if chosen: one soft ring as a ritual begins and as it ends. ---

    fun bowl(prefs: QuotePrefs): Boolean = prefs.raw.getBoolean("ritual_bowl", false)

    fun setBowl(prefs: QuotePrefs, on: Boolean) {
        prefs.raw.edit().putBoolean("ritual_bowl", on).apply()
    }

    /** One ring, quietly, and not at all while the phone is on silent or vibrate. */
    fun ring(context: Context) {
        val audio = context.getSystemService(android.media.AudioManager::class.java)
        if (audio != null && audio.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL) return
        runCatching {
            android.media.MediaPlayer.create(context.applicationContext, R.raw.snd_bowl_ring)?.apply {
                setVolume(0.6f, 0.6f)
                setOnCompletionListener { it.release() }
                start()
            }
        }
    }

    /** The ritual a shortcut opens: the one of the hour; in the afternoon the midday pause, in the small hours the evening. */
    fun now(hour: Int): RitualKind = forHour(hour) ?: if (hour in 15..18) RitualKind.MIDDAY else RitualKind.EVENING

    // --- Tonight's sound. ---

    fun sounds(): List<RitualSound> {
        fun one(s: Soundscape) = RitualSound(s.key, s.label, listOf(SoundLayer(s, 0.8f)))
        fun scene(name: String) = SoundScenes.all.firstOrNull { it.name == name }?.let { RitualSound("scene:$name", it.name, it.layers) }
        return listOfNotNull(
            one(Soundscape.RAIN), one(Soundscape.WAVES), one(Soundscape.FIRE), one(Soundscape.FOREST),
            scene("Reading nook"), scene("Deep sleep"), scene("Temple night"),
            RitualSound("silence", "Silence", emptyList()),
        )
    }

    /** How long the sound plays before it fades out, in minutes. */
    const val SOUND_MINUTES = 45

    /** The ritual's affirmation: the morning has today's line; the evening a steadying or grateful one, the same all evening. */
    fun affirmation(context: Context, kind: RitualKind, day: Long): Affirmation? {
        if (kind == RitualKind.MORNING) return Affirm.today(context)
        val lines = Affirm.sets(context).filter { it.key in setOf("steady", "enough", "thanks") }.flatMap { it.lines }
        if (lines.isEmpty()) return null
        return lines[Math.floorMod(day * 31, lines.size.toLong()).toInt()]
    }

    /** The midday line: a steadying line from the work and overwhelm comfort sets, the same all midday. */
    fun middayLine(context: Context, repo: QuoteRepository, day: Long): Quote? {
        val lines = (Comfort.quotes(context, repo, Feeling.WORK) + Comfort.quotes(context, repo, Feeling.OVERWHELMED))
            .filter { !it.isIdea && it.text.length in 20..260 }.distinctBy { it.text }
        if (lines.isEmpty()) return null
        return lines[Math.floorMod(day * 7, lines.size.toLong()).toInt()]
    }

    /** Tonight's line: a quiet line for the night from the comfort lines, the same all evening. */
    fun nightLine(context: Context, repo: QuoteRepository, day: Long): Quote? {
        val lines = Comfort.quotes(context, repo, Feeling.SLEEP).filter { !it.isIdea && it.text.length in 20..260 }
        if (lines.isEmpty()) return null
        return lines[Math.floorMod(day, lines.size.toLong()).toInt()]
    }

    // --- An optional nudge at a chosen time, off unless turned on. Stored as minutes after midnight, or -1. ---

    fun nudgeOptions(kind: RitualKind): List<Int> = when (kind) {
        RitualKind.MORNING -> listOf(7 * 60, 8 * 60, 9 * 60)
        RitualKind.MIDDAY -> listOf(12 * 60, 12 * 60 + 30, 13 * 60)
        RitualKind.EVENING -> listOf(21 * 60, 21 * 60 + 30, 22 * 60)
    }

    fun nudge(prefs: QuotePrefs, kind: RitualKind): Int = prefs.raw.getInt("ritual_nudge_${kind.key}", -1)

    fun setNudge(context: Context, prefs: QuotePrefs, kind: RitualKind, minutes: Int) {
        prefs.raw.edit().putInt("ritual_nudge_${kind.key}", minutes).apply()
        schedule(context)
    }

    fun clock(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12:${"%02d".format(m)} ${if (h < 12) "am" else "pm"}"
    }

    private fun workName(kind: RitualKind) = "ritual-${kind.key}"

    /** Schedules each ritual's next nudge, or cancels it. Safe to call often. */
    fun schedule(context: Context) {
        val app = context.applicationContext
        val prefs = QuotePrefs(app)
        val work = WorkManager.getInstance(app)
        RitualKind.entries.forEach { kind ->
            val at = nudge(prefs, kind)
            if (at < 0) { work.cancelUniqueWork(workName(kind)); return@forEach }
            val request = OneTimeWorkRequestBuilder<RitualWorker>()
                .setInitialDelay(DailyQuote.millisUntil(at / 60, at % 60), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("kind" to kind.key))
                .build()
            work.enqueueUniqueWork(workName(kind), ExistingWorkPolicy.REPLACE, request)
        }
    }

    /** The nudge itself: one quiet notification, and none on a day the ritual is already done or while paused. */
    fun notify(context: Context, kind: RitualKind) {
        val app = context.applicationContext
        if (Pause.active(app)) return
        if (doneToday(QuotePrefs(app), kind)) return
        val channel = NotificationChannel("rituals", "Rituals", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "A quiet reminder that your morning, midday or evening ritual is ready, at the time you chose"
        }
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            app, 20 + kind.ordinal,
            Intent(app, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TOOL, "ritual:${kind.key}")
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = when (kind) {
            RitualKind.MORNING -> "A few quiet minutes to begin, whenever you're ready."
            RitualKind.MIDDAY -> "A few quiet minutes in the middle of the day, whenever you're ready."
            RitualKind.EVENING -> "Your evening is ready, whenever you are."
        }
        val notification = NotificationCompat.Builder(app, "rituals")
            .setSmallIcon(R.drawable.ic_quote)
            .setContentTitle(kind.title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        postNotification(app, 4400 + kind.ordinal, notification)
    }
}

class RitualWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        RitualKind.fromKey(inputData.getString("kind"))?.let { Rituals.notify(applicationContext, it) }
        Rituals.schedule(applicationContext)
        return Result.success()
    }
}

// ---------------------------------------------------------------------------------------------------------------
// On Today: the ritual of the hour, as a card with Begin, or as a small line once it is done or put off.

@Composable
fun RitualTodayCard(prefs: QuotePrefs, refresh: Any?, onBegin: (RitualKind) -> Unit, onEdit: (RitualKind) -> Unit) {
    var tick by remember { mutableIntStateOf(0) }
    val kind = remember(refresh, tick) { Rituals.forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    if (kind == null || !Rituals.onToday(prefs)) return
    val done = remember(refresh, tick, kind) { Rituals.doneToday(prefs, kind) }
    val skipped = remember(refresh, tick, kind) { Rituals.skippedToday(prefs, kind) }
    val steps = remember(refresh, tick, kind) { Rituals.steps(prefs, kind).filter { it.second }.map { it.first } }
    if (done || skipped) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = kind.title) { onBegin(kind) }.padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(kind.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(
                if (done) kind.doneLine + " ✓" else kind.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(kind.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
                Column(Modifier.weight(1f)) {
                    Text(kind.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(Rituals.summary(kind, steps), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (textRoom() >= 250) Button(onClick = { onBegin(kind) }) { Text("Begin") }
            }
            if (textRoom() < 250) Button(onClick = { onBegin(kind) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Begin") }
            ButtonRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onEdit(kind) }) { Text("Steps") }
                TextButton(onClick = { Rituals.skipToday(prefs, kind); tick++ }) { Text("Not today") }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------
// The ritual itself: one step at a time over the theme, with a thin progress line and a way out at the top.

@Composable
fun RitualScreen(
    kind: RitualKind,
    repo: QuoteRepository,
    today: Quote?,
    onOpenTool: (String) -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { QuotePrefs(context) }
    val steps = remember { Rituals.steps(prefs, kind).filter { it.second }.map { it.first } }
    var index by rememberSaveable {
        val back = Rituals.resume.value?.takeIf { it.first == kind.key }?.second ?: 0
        Rituals.resume.value = null
        mutableIntStateOf(back)
    }
    val holiday = remember { Rituals.holiday() }
    LaunchedEffect(Unit) { if (index == 0 && Rituals.bowl(prefs)) Rituals.ring(context) }
    fun close() { QuoteVoice.stop(); onClose() }
    fun next() { QuoteVoice.stop(); index++ }
    BackHandler { close() }
    val step = steps.getOrNull(index)
    if (step == null || step == RitualStep.SLEEP) LaunchedEffect(Unit) { Rituals.markDone(prefs, kind) }
    if (step == RitualStep.SLEEP) {
        SleepScreen(repo) { close() }
        return
    }
    val shown = steps.filter { it != RitualStep.SLEEP }
    Box(
        Modifier.fillMaxSize()
            // The theme stays behind the ritual, softened so the words read well on any picture.
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.62f))
            .systemBarsPadding()
            .imePadding(),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    shown.forEachIndexed { i, _ ->
                        Box(
                            Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (i <= index) 0.8f else 0.2f)),
                        )
                    }
                }
                TextButton(onClick = { close() }) { Text("Close") }
            }
            val lineStep = step == RitualStep.LINE || step == RitualStep.MIDLINE || step == RitualStep.NIGHTLINE
            Text(
                (if (holiday != null && lineStep) "A line for ${holiday.label}"
                else if (step == RitualStep.LOOKBACK && Rituals.isSunday(Rituals.today(kind))) "Look back on the week"
                else (step?.title ?: kind.title)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val tool = step?.tool
                val forDay = remember(step) { holiday?.let { Rituals.holidayLine(context, repo, it, kind, Rituals.today(kind)) } }
                if (step == null) FinishStep(kind, holiday, prefs, onEdit = { QuoteVoice.stop(); onEdit() }, onDone = { close() }) else when {
                    tool != null -> ToolStep(step, next = { next() }) {
                        Rituals.resume.value = kind.key to index + 1
                        QuoteVoice.stop()
                        onOpenTool(tool)
                    }
                    step == RitualStep.LINE -> {
                        val line = remember { forDay ?: today ?: repo.current() }
                        if (line == null) LaunchedEffect(Unit) { next() } else LineStep(line, "ritual:line", slow = false) { next() }
                    }
                    step == RitualStep.MIDLINE -> {
                        val line = remember { forDay ?: Rituals.middayLine(context, repo, Rituals.today(kind)) ?: today }
                        if (line == null) LaunchedEffect(Unit) { next() } else LineStep(line, "ritual:midday", slow = true) { next() }
                    }
                    step == RitualStep.NIGHTLINE -> {
                        val line = remember { forDay ?: Rituals.nightLine(context, repo, Rituals.today(kind)) ?: today }
                        if (line == null) LaunchedEffect(Unit) { next() } else LineStep(line, "ritual:night", slow = true) { next() }
                    }
                    step == RitualStep.AFFIRM || step == RitualStep.NIGHT_AFFIRM -> {
                        val line = remember { Rituals.affirmation(context, kind, Rituals.today(kind)) }
                        if (line == null) LaunchedEffect(Unit) { next() } else AffirmStep(prefs, line, "ritual:affirm") { next() }
                    }
                    step == RitualStep.BREATHS || step == RitualStep.MID_BREATHS -> BreathStep(sigh = false) { next() }
                    step == RitualStep.SIGHS -> BreathStep(sigh = true) { next() }
                    step == RitualStep.INTENTION -> IntentionStep(prefs) { next() }
                    step == RitualStep.CHECKIN -> CheckInStep(prefs) { next() }
                    step == RitualStep.LOOKBACK && Rituals.isSunday(Rituals.today(kind)) -> StepLookBack(prefs, { f, c -> StepFrame(f, c) }) { WeekStep(prefs) { next() } }
                    step == RitualStep.LOOKBACK -> StepLookBack(prefs, { f, c -> StepFrame(f, c) }) { LookBackStep(prefs) { next() } }
                    step == RitualStep.SOUND -> SoundStep(prefs) { next() }
                    else -> LaunchedEffect(step) { next() }
                }
            }
        }
    }
}

/** A step's words in the middle (scrolling if they must), its buttons at the bottom. */
@Composable
private fun StepFrame(footer: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    // The ritual is drawn straight over the theme, not on a surface, so its words need their colour set here
    // or the serif headings come out black on a dark picture.
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
        ButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), content = footer)
    }
    }
}

@Composable
private fun LineStep(quote: Quote, voiceKey: String, slow: Boolean, next: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { QuotePrefs(context) }
    val speaking by QuoteVoice.speaking.collectAsState()
    val words = remember(quote.text) { quote.shownText.split(' ').size }
    val reveal = rememberWordReveal(quote.text, words, enabled = DailyReveal.allowed(context, prefs))
    StepFrame(
        footer = {
            OutlinedButton(onClick = {
                if (speaking == voiceKey) QuoteVoice.stop() else {
                    val text = QuoteVoice.normal(quote.text) + (quote.author?.let { ". $it." } ?: "")
                    QuoteVoice.speakParts(context, voiceKey, listOf(QuoteVoice.Segment(text, null, 0L)), slower = if (slow) 0.8f else 1f)
                }
            }) { Text(if (speaking == voiceKey) "Stop" else if (slow) "Read it slowly" else "Read it to me") }
            Button(onClick = next, modifier = Modifier.weight(1f)) { Text("Next") }
        },
    ) {
        quote.title?.let { Text(it, style = MaterialTheme.typography.titleLarge, fontFamily = BookSerif, textAlign = TextAlign.Center) }
        val color = MaterialTheme.colorScheme.onSurface
        Text(
            reveal.apply(AnnotatedString(quote.shownText), color),
            fontFamily = BookSerif,
            fontSize = if (quote.text.length <= 140) 25.sp else 20.sp,
            lineHeight = if (quote.text.length <= 140) 35.sp else 29.sp,
            textAlign = TextAlign.Center,
            color = color,
            modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Show it all") { reveal.skip() },
        )
        quote.byline?.let {
            Text("— $it", fontFamily = BookSerif, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        }
    }
}

/** Words to stand on: an affirmation from the collection, word by word, said slowly with you, and kept if you like. */
@Composable
private fun AffirmStep(prefs: QuotePrefs, line: Affirmation, voiceKey: String, next: () -> Unit) {
    val context = LocalContext.current
    val speaking by QuoteVoice.speaking.collectAsState()
    val text = remember(line.text) { Affirm.shown(line.text) }
    val reveal = rememberWordReveal(line.text, text.split(' ').size, enabled = DailyReveal.allowed(context, prefs))
    var kept by remember { mutableStateOf(line.text in Affirm.kept(prefs)) }
    StepFrame(
        footer = {
            OutlinedButton(onClick = {
                if (speaking == voiceKey) QuoteVoice.stop() else {
                    // Read twice, slowly, with room to say it along.
                    val said = QuoteVoice.normal(line.text)
                    QuoteVoice.speakParts(context, voiceKey, listOf(QuoteVoice.Segment(said, null, 4_000L), QuoteVoice.Segment(said, null, 0L)), slower = 0.8f)
                }
            }) { Text(if (speaking == voiceKey) "Stop" else "Say it with me") }
            Button(onClick = next, modifier = Modifier.weight(1f)) { Text("Next") }
        },
    ) {
        val color = MaterialTheme.colorScheme.onSurface
        Text(
            reveal.apply(AnnotatedString(text), color),
            fontFamily = BookSerif,
            fontSize = if (text.length <= 140) 24.sp else 19.sp,
            lineHeight = if (text.length <= 140) 34.sp else 28.sp,
            textAlign = TextAlign.Center,
            color = color,
            modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Show it all") { reveal.skip() },
        )
        Text("— ${line.by}", fontFamily = BookSerif, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        TextButton(onClick = { Affirm.toggleKeep(prefs, line.text); kept = !kept }) {
            Text(if (kept) "Kept in your affirmations ✓" else "Keep it in my affirmations")
        }
    }
}

/** Three breaths with a soft circle and a buzz at each turn, then on by itself. A sigh is two breaths in, one long out. */
@Composable
private fun BreathStep(sigh: Boolean, next: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scale = remember { Animatable(0.45f) }
    var word by remember { mutableStateOf("") }
    var cycle by remember { mutableIntStateOf(1) }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(DailyReveal.ownPace) {
            delay(500)
            repeat(3) { c ->
                cycle = c + 1
                if (sigh) {
                    word = "Breathe in"; Haptics.breath(context, strong = true)
                    scale.animateTo(0.85f, tween(2000, easing = FastOutSlowInEasing))
                    word = "A little more"; Haptics.breath(context, strong = false)
                    scale.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
                    word = "And a long breath out"; Haptics.breath(context, strong = false)
                    scale.animateTo(0.45f, tween(7000, easing = FastOutSlowInEasing))
                } else {
                    word = "Breathe in"; Haptics.breath(context, strong = true)
                    scale.animateTo(1f, tween(4000, easing = FastOutSlowInEasing))
                    word = "Hold"; Haptics.breath(context, strong = false)
                    delay(2000)
                    word = "Breathe out"; Haptics.breath(context, strong = false)
                    scale.animateTo(0.45f, tween(6000, easing = FastOutSlowInEasing))
                }
            }
            word = ""
            delay(700)
        }
        next()
    }
    val color = MaterialTheme.colorScheme.primary
    StepFrame(footer = { Spacer(Modifier.weight(1f)); TextButton(onClick = next) { Text("Skip") } }) {
        Canvas(Modifier.size(220.dp)) {
            val r = size.minDimension / 2f * scale.value
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.45f), color.copy(alpha = 0.12f), Color.Transparent), center, r.coerceAtLeast(1f)), r)
            drawCircle(color.copy(alpha = 0.5f), r, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
        }
        Text(word, fontFamily = BookSerif, fontSize = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.height(32.dp))
        Text("$cycle of 3", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Midday: this morning's intention, to keep or change; with none yet, one for the afternoon. */
@Composable
private fun CheckInStep(prefs: QuotePrefs, next: () -> Unit) {
    val kept = remember { Rituals.intention(prefs) }
    var changing by rememberSaveable { mutableStateOf(false) }
    if (kept == null || changing) {
        IntentionStep(prefs, question = if (kept == null) "What matters this afternoon?" else "What matters now?", next = next)
        return
    }
    StepFrame(
        footer = {
            TextButton(onClick = { changing = true }) { Text("Change it") }
            Button(onClick = next, modifier = Modifier.weight(1f)) { Text("Still mine") }
        },
    ) {
        Text("This morning you chose", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Text(kept, fontFamily = BookSerif, fontSize = 24.sp, textAlign = TextAlign.Center)
        Text(
            "Whatever the morning has been, the afternoon can still lean towards it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun IntentionStep(prefs: QuotePrefs, question: String = "What matters today?", next: () -> Unit) {
    val writing = rememberDraft(prefs, "ritual_" + question.hashCode(), Rituals.intention(prefs).orEmpty(), hours = 12)
    var text by writing::text
    StepFrame(
        footer = {
            TextButton(onClick = { writing.clear(); next() }) { Text("Skip") }
            Button(onClick = {
                if (text.isNotBlank()) {
                    if (text.trim() != Rituals.intention(prefs)) Journal.add(prefs, null, question, text)
                    Rituals.setIntention(prefs, text)
                }
                writing.clear()
                next()
            }, modifier = Modifier.weight(1f)) { Text("Keep it") }
        },
    ) {
        Text(question, fontFamily = BookSerif, fontSize = 24.sp, textAlign = TextAlign.Center)
        Text(
            "One line is plenty. This evening you can look back on it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Text(
            "Kept in Notes & journal, on this phone only. Leave it blank if nothing comes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LookBackStep(prefs: QuotePrefs, next: () -> Unit) {
    val intention = remember { Rituals.intention(prefs) }
    val goodThing = rememberDraft(prefs, "ritual_good", hours = 12); val other = rememberDraft(prefs, "ritual_differently", hours = 12)
    var good by goodThing::text
    var differently by other::text
    var seneca by rememberSaveable { mutableStateOf(differently.isNotBlank()) }
    StepFrame(
        footer = {
            TextButton(onClick = { goodThing.clear(); other.clear(); next() }) { Text("Skip") }
            Button(onClick = {
                val text = listOf(Rituals.GOOD to good, "What would I do differently tomorrow?" to differently)
                    .filter { it.second.isNotBlank() }
                    .joinToString("\n\n") { it.first + "\n" + it.second.trim() }
                if (text.isNotBlank()) Journal.add(prefs, null, Rituals.CLOSING, text)
                goodThing.clear(); other.clear()
                next()
            }, modifier = Modifier.weight(1f)) { Text("Keep it") }
        },
    ) {
        intention?.let {
            Text(
                "This morning you wrote: “$it”",
                fontStyle = FontStyle.Italic,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Text("One good thing from today?", fontFamily = BookSerif, fontSize = 24.sp, textAlign = TextAlign.Center)
        OutlinedTextField(value = good, onValueChange = { good = it }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        if (seneca) {
            Text(
                "Seneca looked back over each day \"as a fair judge, not a harsh one\".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OutlinedTextField(
                value = differently,
                onValueChange = { differently = it },
                label = { Text("What would I do differently tomorrow?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
        } else {
            TextButton(onClick = { seneca = true }) { Text("+ Seneca's question") }
        }
    }
}

/** Sundays: the week's intentions and good things, gathered from the journal, and one thing to carry on. */
@Composable
private fun WeekStep(prefs: QuotePrefs, next: () -> Unit) {
    val (intentions, good) = remember { Rituals.week(Notes.all(prefs), System.currentTimeMillis()) }
    val carrying = rememberDraft(prefs, "ritual_week", hours = 12)
    var carry by carrying::text
    val question = "What would you like to carry into the week ahead?"
    StepFrame(
        footer = {
            TextButton(onClick = { carrying.clear(); next() }) { Text("Skip") }
            Button(onClick = {
                if (carry.isNotBlank()) Journal.add(prefs, null, Rituals.WEEK, question + "\n" + carry.trim())
                carrying.clear()
                next()
            }, modifier = Modifier.weight(1f)) { Text("Keep it") }
        },
    ) {
        @Composable
        fun Gathered(heading: String, lines: List<String>) {
            if (lines.isEmpty()) return
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(heading, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                lines.takeLast(7).forEach { Text("“$it”", fontFamily = BookSerif, fontSize = 17.sp, lineHeight = 23.sp) }
            }
        }
        Text("Your week, looking back", fontFamily = BookSerif, fontSize = 24.sp, textAlign = TextAlign.Center)
        if (intentions.isEmpty() && good.isEmpty()) {
            Text(
                "Nothing was written down this week, and that's alright. A week can be lived without being kept.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Gathered("What mattered", intentions)
        Gathered("Good things", good)
        Text(question, fontFamily = BookSerif, fontSize = 20.sp, textAlign = TextAlign.Center)
        OutlinedTextField(value = carry, onValueChange = { carry = it }, modifier = Modifier.fillMaxWidth(), minLines = 2)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundStep(prefs: QuotePrefs, next: () -> Unit) {
    val context = LocalContext.current
    val options = remember { Rituals.sounds() }
    val playing = remember { SoundPlayer.state.value.let { it.sound != null && !it.forBreathe && it.playing } }
    var chosen by rememberSaveable { mutableStateOf(if (playing) "playing" else prefs.raw.getString("ritual_sound", null) ?: Soundscape.RAIN.key) }
    fun play(key: String) {
        chosen = key
        if (key == "playing") return
        prefs.raw.edit().putString("ritual_sound", key).apply()
        val layers = options.firstOrNull { it.key == key }?.layers.orEmpty()
        if (layers.isEmpty()) SoundPlayer.stop(context) else SoundPlayer.playMix(context, layers, minutes = Rituals.SOUND_MINUTES)
    }
    // It starts softly straight away (the sounds fade in), unless something is already playing.
    LaunchedEffect(Unit) { if (!playing) play(chosen) }
    StepFrame(footer = { Button(onClick = next, modifier = Modifier.weight(1f)) { Text("Next") } }) {
        Text("What would you like to fall asleep to?", fontFamily = BookSerif, fontSize = 22.sp, textAlign = TextAlign.Center)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
            if (playing) FilterChip(selected = chosen == "playing", onClick = { play("playing") }, label = { Text("Keep what's playing") })
            options.forEach { o -> FilterChip(selected = chosen == o.key, onClick = { play(o.key) }, label = { Text(o.label) }) }
        }
        Text(
            if (chosen == "silence") "Quiet it is." else "It fades out by itself after ${Rituals.SOUND_MINUTES} minutes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** A step that is one of the app's own tools: it opens, and the ritual carries on when it closes. */
@Composable
private fun ToolStep(step: RitualStep, next: () -> Unit, open: () -> Unit) {
    StepFrame(
        footer = {
            TextButton(onClick = next) { Text("Skip") }
            Button(onClick = open, modifier = Modifier.weight(1f)) { Text("Begin") }
        },
    ) {
        Text(step.title, fontFamily = BookSerif, fontSize = 26.sp, textAlign = TextAlign.Center)
        Text(step.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Text("When you close it, the ritual carries on.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** The end: one soft glow on the theme and a line of thanks. No confetti, no count. */
@Composable
private fun FinishStep(kind: RitualKind, holiday: Occasion?, prefs: QuotePrefs, onEdit: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val glow = remember { Animatable(0f) }
    val years = remember { Rituals.firstDay(prefs, kind)?.let { Rituals.yearsOn(it, Rituals.today(kind)) } ?: 0 }
    LaunchedEffect(Unit) { if (Rituals.bowl(prefs)) Rituals.ring(context) }
    LaunchedEffect(Unit) { kotlinx.coroutines.withContext(DailyReveal.ownPace) { glow.animateTo(1f, tween(2600, easing = FastOutSlowInEasing)) } }
    val color = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val p = glow.value
            val r = size.minDimension * (0.15f + 0.6f * p)
            val a = (if (p < 0.3f) p / 0.3f else 1f - (p - 0.3f) / 0.7f) * 0.5f
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = a), Color.Transparent), center, r.coerceAtLeast(1f)), r)
        }
        StepFrame(
            footer = {
                TextButton(onClick = onEdit) { Text("Change the steps") }
                Button(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Done") }
            },
        ) {
            Text(kind.doneLine + ".", fontFamily = BookSerif, fontSize = 28.sp, textAlign = TextAlign.Center)
            Text(
                when (kind) {
                    RitualKind.MORNING -> "Go gently."
                    RitualKind.MIDDAY -> "Carry on gently."
                    RitualKind.EVENING -> "Rest well."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            holiday?.let(Rituals::greeting)?.let {
                Text(it, fontFamily = BookSerif, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
            }
            Rituals.anniversaryLine(kind, years)?.let {
                Text(it, fontFamily = BookSerif, fontStyle = FontStyle.Italic, fontSize = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Make it yours: steps on and off, up and down; whether Today offers it; an optional nudge.

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RitualEditScreen(kind: RitualKind, onBack: () -> Unit, askNotifications: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { QuotePrefs(context) }
    val steps = remember { mutableStateListOf(*Rituals.steps(prefs, kind).toTypedArray()) }
    var onToday by remember { mutableStateOf(Rituals.onToday(prefs)) }
    var bowl by remember { mutableStateOf(Rituals.bowl(prefs)) }
    var nudge by remember { mutableIntStateOf(Rituals.nudge(prefs, kind)) }
    fun save() = Rituals.saveSteps(prefs, kind, steps.toList())
    fun move(from: Int, to: Int) {
        if (to < 0 || to >= steps.size || steps[to].first == RitualStep.SLEEP) return
        val s = steps.removeAt(from)
        steps.add(to, s)
        save()
    }
    ToolScreen(kind.title, onBack) {
        item {
            val on = steps.filter { it.second && it.first != RitualStep.SLEEP }.map { it.first }
            Text(
                "Switch steps on or off and move them up or down. You can still skip any step as you go. " +
                    "Now about ${Rituals.minutes(on)} minutes" + (if (steps.any { it.first == RitualStep.SLEEP && it.second }) ", then sleep." else "."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        steps.forEachIndexed { i, (step, on) ->
            item(key = step.key) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(step.title, style = MaterialTheme.typography.titleSmall)
                        Text(step.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (step != RitualStep.SLEEP) {
                        IconButton(onClick = { move(i, i - 1) }, enabled = i > 0) {
                            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Move ${step.title} up", modifier = Modifier.rotate(90f))
                        }
                        IconButton(onClick = { move(i, i + 1) }, enabled = i < steps.lastIndex && steps[i + 1].first != RitualStep.SLEEP) {
                            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Move ${step.title} down", modifier = Modifier.rotate(-90f))
                        }
                    } else {
                        Spacer(Modifier.width(96.dp))
                    }
                    Switch(modifier = Modifier.switchFor(step.title, gap = false), checked = on, onCheckedChange = { steps[i] = step to it; save() })
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("A singing bowl", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "One soft ring as each ritual begins and as it ends. Quiet while your phone is on silent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(modifier = Modifier.switchFor("A singing bowl"), checked = bowl, onCheckedChange = { bowl = it; Rituals.setBowl(prefs, it); if (it) Rituals.ring(context) })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Offer it on Today", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Mornings from 5 to 11, middays from 11 to 3, evenings from 7 pm. It's always in Haven too.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(modifier = Modifier.switchFor("Offer it on Today"), checked = onToday, onCheckedChange = { onToday = it; Rituals.setOnToday(prefs, it) })
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(when (kind) { RitualKind.MORNING -> "A morning nudge"; RitualKind.MIDDAY -> "A midday nudge"; RitualKind.EVENING -> "An evening nudge" }, style = MaterialTheme.typography.titleSmall)
                Text(
                    "One quiet notification at the time you choose, and none on a day you've already done it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = nudge < 0, onClick = { nudge = -1; Rituals.setNudge(context, prefs, kind, -1) }, label = { Text("Off") })
                    Rituals.nudgeOptions(kind).forEach { m ->
                        FilterChip(
                            selected = nudge == m,
                            onClick = { nudge = m; Rituals.setNudge(context, prefs, kind, m); askNotifications() },
                            label = { Text(Rituals.clock(m)) },
                        )
                    }
                }
            }
        }
    }
}
