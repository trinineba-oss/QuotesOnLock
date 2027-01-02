package com.trinineba.quotesonlock

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

// ---------------------------------------------------------------------------------------------
// Sleep better: three weeks, one small change at a time, with a few taps in the morning. It follows the gentler parts of
// CBT for insomnia. The part that cuts time in bed is left out on purpose: it can be unsafe without a clinician.
// ---------------------------------------------------------------------------------------------

/** One night as noted in the morning. [felt]: 0 rough, 1 so-so, 2 good. [awake]: 0 hardly, 1 half an hour, 2 an hour or more. */
class SleepNight(val day: Long, val felt: Int, val awake: Int, val up: Boolean)

/** Where someone is in the course. [step] is 2 to 6 (getting up at one time, 1, is chosen at the start). */
class SleepCourse(val start: Long, val wake: Int, val note: Boolean, val step: Int, val stepDay: Long, val seen: Long, val nights: List<SleepNight>, val helped: String) {
    fun with(
        wake: Int = this.wake, note: Boolean = this.note, step: Int = this.step, stepDay: Long = this.stepDay, seen: Long = this.seen,
        nights: List<SleepNight> = this.nights, helped: String = this.helped, start: Long = this.start,
    ) = SleepCourse(start, wake, note, step, stepDay, seen, nights, helped)

    fun json(): String = JSONObject().put("start", start).put("wake", wake).put("note", note).put("step", step).put("stepDay", stepDay).put("seen", seen).put("helped", helped)
        .put("nights", JSONArray().apply { nights.forEach { put(JSONObject().put("d", it.day).put("f", it.felt).put("a", it.awake).put("u", it.up)) } }).toString()

    companion object {
        fun of(raw: String?): SleepCourse? = raw?.let {
            runCatching {
                val o = JSONObject(it)
                val n = o.getJSONArray("nights")
                SleepCourse(
                    o.getLong("start"), o.getInt("wake").coerceIn(0, 1439), o.getBoolean("note"), o.getInt("step").coerceIn(2, 6), o.getLong("stepDay"), o.getLong("seen"),
                    (0 until n.length()).map { i -> n.getJSONObject(i).let { x -> SleepNight(x.getLong("d"), x.getInt("f").coerceIn(0, 2), x.optInt("a"), x.optBoolean("u")) } },
                    o.optString("helped"),
                )
            }.getOrNull()
        }
    }
}

object SleepBetter {
    private const val KEY = "sleep_course"
    private const val WORK_NAME = "sleep-morning"
    private const val CHANNEL_ID = "sleep_morning"
    private const val NOTIFICATION_ID = 4420

    /** Nights given to each small change before the next one is offered. Five of them make three weeks. */
    const val NIGHTS_EACH = 4L

    class Step(val title: String, val line: String, val tonight: String, val why: String, val action: String? = null, val tool: String? = null)

    val steps = listOf(
        Step("One time to get up", "", "Get up at the same time tomorrow.", "Even after a bad night, and at weekends. It's what helps you feel sleepy at the same time the next evening."),
        Step("Bed when you're sleepy", "Tonight, and the next few nights", "Go to bed only when your eyes feel heavy.",
            "Tired and sleepy are different. If you're tired but wide awake, stay up a little longer, somewhere dim."),
        Step("Awake a long while? Sit up", "Opens “Sit up for a while”", "If you're wide awake and it's starting to bother you, get up for a bit.",
            "Sit somewhere dim and go back when your eyes feel heavy. Little by little, bed goes back to meaning sleep.", "Sit up for a while", "situp"),
        Step("A place for tomorrow's worries", "Put them down before bed", "Put tomorrow down before you go to bed.",
            "Write down what's waiting, an hour or so before sleep. It'll be there in the morning, so you don't have to hold on to it.", "Put a worry down", "worry"),
        Step("Look at a sleep thought again", "“If I don't sleep, tomorrow is ruined”", "Look again at one thought that comes at night.",
            "“If I don't sleep, tomorrow is ruined” feels true at 3 am. Look at it once in the daytime, and see what's left of it.", "Look at a thought again", "reframe:sleep"),
        Step("Keep what helped", "Your own short list", "What made a difference?", "A line or two is enough. It's for you, the next time sleep gets hard."),
    )

    fun day(): Long = OccasionDay.date().toEpochDay()

    fun get(prefs: QuotePrefs): SleepCourse? = SleepCourse.of(prefs.raw.getString(KEY, null))

    fun save(context: Context, c: SleepCourse) {
        QuotePrefs(context).raw.edit().putString(KEY, c.json()).apply()
        schedule(context)
    }

    /** Starts the course, or only changes the time and the note of one under way. Going through it again keeps the nights. */
    fun begin(context: Context, wake: Int, note: Boolean, again: Boolean = false) {
        val old = get(QuotePrefs(context))
        val d = day()
        save(context, if (old == null || again) SleepCourse(d, wake, note, 2, d, d, old?.nights.orEmpty(), old?.helped.orEmpty()) else old.with(wake = wake, note = note, seen = d))
    }

    /** The course as it stands on [day]: the next change once this one has had its nights. After time away, only ever one on. */
    fun moved(c: SleepCourse, day: Long): SleepCourse =
        if (c.step < 6 && day - c.stepDay >= NIGHTS_EACH) c.with(step = c.step + 1, stepDay = day, seen = day) else c.with(seen = day)

    fun finished(c: SleepCourse, day: Long): Boolean = c.step == 6 && day - c.stepDay >= NIGHTS_EACH

    fun noted(c: SleepCourse, day: Long): Boolean = c.nights.any { it.day == day }

    fun addNight(c: SleepCourse, n: SleepNight): SleepCourse = c.with(nights = (c.nights.filter { it.day != n.day } + n).sortedBy { it.day }.takeLast(120), seen = n.day)

    /** The morning note comes while the course is going and being used; after a week untouched it stays quiet. */
    fun noteDue(c: SleepCourse, day: Long): Boolean = c.note && !noted(c, day) && day > c.start && day - c.seen <= 7 && !finished(c, day)

    /** The weeks since the start, seven places each; null where nothing was noted. Only weeks that have begun, the last three at most. */
    fun weeks(c: SleepCourse, day: Long): List<List<Int?>> {
        // The first night is the one noted the morning after the start.
        val first = c.start + 1
        if (day < first) return emptyList()
        val n = ((day - first) / 7 + 1).toInt()
        return (0 until n).map { w -> (0 until 7).map { i -> c.nights.firstOrNull { it.day == first + w * 7 + i }?.felt } }.take(3)
    }

    private val NUMBERS = listOf("no", "one", "two", "three", "four", "five", "six", "seven")

    /** What the nights say, in a sentence, and never as a score. */
    fun line(weeks: List<List<Int?>>): String {
        fun good(w: List<Int?>) = w.count { it == 2 }
        fun nights(n: Int) = "${NUMBERS[n]} good ${if (n == 1) "night" else "nights"}"
        if (weeks.all { w -> w.all { it == null } }) return "Nothing noted yet. That's fine."
        // A week only just begun, or hardly noted, isn't held up against a full one.
        val told = weeks.withIndex().filter { (_, w) -> w.count { it != null } >= 4 }.ifEmpty { weeks.withIndex().filter { (_, w) -> w.any { it != null } }.take(1) }
        val names = listOf("first", "second", "third")
        val last = told.last()
        if (told.size == 1) return good(last.value).let { g ->
            if (g == 0) "No good nights yet. That's hard, and it's common this early on."
            else nights(g).replaceFirstChar { it.uppercase() } + " so far. It's early yet."
        }
        val before = told[told.size - 2]
        val a = good(before.value); val b = good(last.value)
        if (a == 0 && b == 0) return "No good nights in the last two weeks. That's hard. It may be time to ask for some help with it."
        return "${nights(a).replaceFirstChar { it.uppercase() }} in the ${names[before.index]} week, ${NUMBERS[b].let { if (b == 0) "none" else it }} in the ${names[last.index]}. " +
            if (b > a) "It often comes slowly, and unevenly." else "It's rarely a straight line, and a week like this is part of it."
    }

    fun schedule(context: Context) {
        val app = context.applicationContext
        val work = runCatching { WorkManager.getInstance(app) }.getOrNull() ?: return
        val c = get(QuotePrefs(app))
        if (c == null || !c.note || finished(c, day()) || day() - c.seen > 7) { work.cancelUniqueWork(WORK_NAME); return }
        work.enqueueUniqueWork(
            WORK_NAME, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SleepMorningWorker>().setInitialDelay(DailyQuote.millisUntil(c.wake / 60, c.wake % 60), TimeUnit.MILLISECONDS).build(),
        )
    }

    /** One quiet note at the time someone chose to get up. It makes no sound. */
    fun notify(context: Context) {
        val app = context.applicationContext
        if (Pause.active(app)) return
        val c = get(QuotePrefs(app)) ?: return
        if (!noteDue(c, day())) return
        val channel = NotificationChannel(CHANNEL_ID, "Sleep better, in the morning", NotificationManager.IMPORTANCE_LOW).apply {
            description = "A quiet note at the time you chose to get up, during the Sleep better course"
        }
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            app, 31,
            Intent(app, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TOOL, "sleepmorning").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        postNotification(
            app, NOTIFICATION_ID,
            NotificationCompat.Builder(app, CHANNEL_ID).setSmallIcon(R.drawable.ic_quote).setContentTitle("Good morning").setContentText("How was the night? Three taps, whenever you're up.")
                .setContentIntent(open).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_LOW).build(),
        )
    }
}

class SleepMorningWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        SleepBetter.notify(applicationContext)
        SleepBetter.schedule(applicationContext)
        return Result.success()
    }
}

/** The line under "Sleep better" on the Sleep page. */
internal fun sleepBetterLine(prefs: QuotePrefs): String {
    val c = SleepBetter.get(prefs) ?: return "Three weeks, one small change at a time"
    return if (SleepBetter.finished(c, SleepBetter.day())) "What helped, and your nights so far" else "Now: " + SleepBetter.steps[SleepBetter.moved(c, SleepBetter.day()).step - 1].title.replaceFirstChar { it.lowercase() }
}

@Composable
fun SleepBetterScreen(prefs: QuotePrefs, onBack: () -> Unit, onTool: (String) -> Unit, askNotifications: () -> Unit) {
    val context = LocalContext.current
    val day = remember { SleepBetter.day() }
    var course by remember { mutableStateOf(SleepBetter.get(prefs)?.let { c -> SleepBetter.moved(c, day).also { SleepBetter.save(context, it) } }) }
    // check, notthis, time, home, nights
    var stage by rememberSaveable { mutableStateOf(if (course == null) "check" else "home") }
    var again by rememberSaveable { mutableStateOf(false) }
    val home: () -> Unit = { if (course == null || stage == "home") onBack() else stage = "home" }
    when (stage) {
        "check" -> ToolScreen("Sleep better", home, foot = { FootButtons("None of these", { stage = "time" }, other = "One of these is me", onOther = { stage = "notthis" }) }) {
            item { BigLine("This changes when you get up and go to bed. For some people that needs a doctor first.") }
            item {
                SettingsCard("Is any of these you?") {
                    val who = listOf("Bipolar disorder", "Epilepsy or seizures", "Sleep apnea, or loud snoring with gasping", "Work or driving where being sleepy is dangerous", "Pregnant, or often unsteady on your feet")
                    who.forEachIndexed { i, w ->
                        if (i > 0) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                        Text(w, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item { SoftLine("Your answer isn't saved. If one of these is you, every sleep session and sound in Haven is still yours to use.") }
        }
        "notthis" -> ToolScreen("Sleep better", { stage = "check" }, foot = { FootButtons("Back to Sleep", onBack) }) {
            item { BigLine("Then this is one to do with a doctor, not alone.") }
            item {
                SettingsCard("What to ask for") {
                    Text("“CBT for insomnia” is the name of it. A doctor can fit it to you, and it isn't a pill.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            item { SoftLine("Everything else in Sleep is still yours to use: the sessions, the sounds and Wind down.") }
        }
        "time" -> {
            val c = course
            var wake by rememberSaveable { mutableIntStateOf(c?.wake ?: (7 * 60)) }
            var note by rememberSaveable { mutableStateOf(c?.note ?: true) }
            ToolScreen("Sleep better", home, foot = {
                FootButtons("This is my time", {
                    SleepBetter.begin(context, wake, note, again)
                    if (note) askNotifications()
                    again = false
                    course = SleepBetter.get(prefs); stage = "home"
                })
            }) {
                item { BigLine("What time can you get up every day, weekends too?") }
                item {
                    SoftCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(clockText(context, wake), fontFamily = BookSerif, fontSize = 48.sp)
                            ButtonRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { wake = Math.floorMod(wake - 15, 1440) }) { Text("Earlier") }
                                OutlinedButton(onClick = { wake = Math.floorMod(wake + 15, 1440) }) { Text("Later") }
                            }
                        }
                    }
                }
                item {
                    SettingsCard("Why this comes first") {
                        Text("Getting up at the same time, even after a bad night, helps you feel sleepy at the same time the next evening.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item { SwitchCard("A quiet morning note", "One notification at ${clockText(context, wake)}. No sound.", note) { note = it } }
            }
        }
        "nights" -> course?.let { c ->
            ToolScreen("Sleep better", home, foot = { FootButtons("Carry on", { stage = "home" }) }) {
                val weeks = SleepBetter.weeks(c, day)
                item { BigLine("Your nights so far") }
                item {
                    SoftCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            weeks.forEachIndexed { i, w ->
                                Text(listOf("First week", "Second week", "Third week")[i], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val told = w.joinToString(", ") { f -> when (f) { 0 -> "rough"; 1 -> "so-so"; 2 -> "good"; else -> "not noted" } }
                                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = told }, horizontalArrangement = Arrangement.SpaceBetween) { w.forEach { Moon(it, 30) } }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                                listOf("Rough", "So-so", "Good").forEachIndexed { i, l ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Moon(i, 14); Text(l, style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                    }
                }
                item { SoftCard(Modifier.fillMaxWidth()) { Text(SleepBetter.line(weeks), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp)) } }
                item { StillHard() }
            }
        }
        else -> course?.let { c ->
            val done = SleepBetter.finished(c, day)
            var shown by rememberSaveable { mutableIntStateOf(c.step) }
            val step = SleepBetter.steps[shown - 1]
            ToolScreen("Sleep better", onBack, foot = { FootButtons("All right", onBack) }) {
                if (!SleepBetter.noted(c, day) && day > c.start && !done) item(key = "sb-morning") {
                    ToolRow(R.drawable.ic_sunny, "How was last night?", "Three taps") { onTool("sleepmorning") }
                }
                item(key = "sb-card") {
                    SettingsCard(if (shown != c.step || done) step.title else if (shown < 5) "Tonight" else "These few days") {
                        Text(step.tonight, fontFamily = BookSerif, fontSize = 23.sp, lineHeight = 30.sp)
                        Text(step.why, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (shown == 1) OutlinedButton(onClick = { again = false; stage = "time" }) { Text("${clockText(context, c.wake)} · Change") }
                        if (shown == 6) {
                            var helped by rememberSaveable { mutableStateOf(c.helped) }
                            LineField(helped, { helped = it; val n = (course ?: c).with(helped = it); course = n; SleepBetter.save(context, n) }, "What helped me sleep", "Saved on this phone as you type.", lines = 2)
                        }
                        step.tool?.let { t -> OutlinedButton(onClick = { onTool(t) }) { Text(step.action.orEmpty()) } }
                    }
                }
                item(key = "sb-course") {
                    SettingsCard("The course") {
                        SleepBetter.steps.forEachIndexed { i, s ->
                            val line = if (i == 0) "${clockText(context, c.wake)}, every day" else s.line
                            CourseRow(i + 1, s.title, line, past = i + 1 < c.step || done, now = i + 1 == c.step && !done, open = i + 1 == shown) { shown = i + 1 }
                        }
                    }
                }
                if (SleepBetter.weeks(c, day).size >= 2 || done) item(key = "sb-nights") {
                    ToolRow(R.drawable.ic_bedtime, "Your nights so far", "Week by week") { stage = "nights" }
                }
                if (done) {
                    item(key = "sb-hard") { StillHard() }
                    item(key = "sb-again") { TextButton(onClick = { again = true; stage = "check" }) { Text("Go through it again", color = MaterialTheme.colorScheme.onBackground) } }
                } else item(key = "sb-missed") { SoftLine("Missed some nights? Carry on from here. Nothing starts over.") }
                if (!done) item(key = "sb-note") {
                    SwitchCard("A quiet morning note", "One notification at ${clockText(context, c.wake)}. No sound.", c.note) { on ->
                        if (on) askNotifications()
                        c.with(note = on).let { course = it; SleepBetter.save(context, it) }
                    }
                }
                item(key = "sb-tested") { SoftLine(TESTED_METHODS) }
            }
        }
    }
}

@Composable
private fun StillHard() = SettingsCard("If it's still hard after three weeks") {
    Text("Ask a doctor about CBT for insomnia. It's the first thing they're advised to offer, and it isn't a pill.", style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun CourseRow(n: Int, title: String, line: String, past: Boolean, now: Boolean, open: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).semantics { selected = open }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(if (past) accent else accent.copy(alpha = 0.2f)).then(if (now) Modifier.border(1.5.dp, accent, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) { Text(if (past) "✓" else "$n", modifier = if (past) Modifier.says("Done") else Modifier, color = if (past) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium) }
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A night as a moon: an outline for a rough one, dim for so-so, full for a good one, and a small dot for one not noted. */
@Composable
private fun Moon(felt: Int?, size: Int) {
    val c = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(size.dp)) {
        val r = this.size.minDimension / 2 - 1.dp.toPx()
        when (felt) {
            null -> drawCircle(c.copy(alpha = 0.5f), 1.5.dp.toPx())
            0 -> drawCircle(c, r, style = Stroke(1.2.dp.toPx()))
            1 -> { drawCircle(c.copy(alpha = 0.35f), r); drawCircle(c.copy(alpha = 0.6f), r, style = Stroke(1.dp.toPx())) }
            else -> drawCircle(c, r)
        }
    }
}

/** The morning's three taps. */
@Composable
fun SleepMorningScreen(prefs: QuotePrefs, onDone: () -> Unit) {
    val context = LocalContext.current
    val course = remember { SleepBetter.get(prefs) }
    if (course == null) { LaunchedEffect(Unit) { onDone() }; return }
    var felt by rememberSaveable { mutableStateOf<Int?>(null) }
    var awake by rememberSaveable { mutableStateOf<Int?>(null) }
    var up by rememberSaveable { mutableStateOf<Int?>(null) }
    val skip: () -> Unit = { SleepBetter.save(context, course.with(seen = SleepBetter.day())); onDone() }
    ToolScreen("Good morning", onDone, foot = {
        FootButtons("Done", {
            SleepBetter.save(context, SleepBetter.addNight(course, SleepNight(SleepBetter.day(), felt ?: 1, awake ?: 0, up == 0)))
            onDone()
        }, enabled = felt != null, other = "Skip today", onOther = skip)
    }) {
        item { SettingsCard("How was the night?") { ChipChoice(listOf("Rough", "So-so", "Good"), felt) { felt = it } } }
        item {
            SettingsCard("Awake in the night, roughly?") {
                ChipChoice(listOf("Hardly", "Half an hour", "An hour or more"), awake) { awake = it }
                SoftLine("A guess is best. No need to watch the clock.")
            }
        }
        item { SettingsCard("Up around ${clockText(context, course.wake)}?") { ChipChoice(listOf("Yes", "Later today"), up) { up = it } } }
    }
}

/** Somewhere to be when sleep won't come: almost no light, one calm passage, and no clock. */
@Composable
fun SitUpScreen(repo: QuoteRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val passages = remember { repo.bundled().let { all -> WIND_DOWN.mapNotNull { start -> all.firstOrNull { it.text.startsWith(start) } } } }
    var at by rememberSaveable { mutableIntStateOf(1) }
    // The screen itself goes as dark as the phone allows, and comes back on leaving.
    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        val was = window?.attributes?.screenBrightness ?: -1f
        window?.attributes = window?.attributes?.apply { screenBrightness = 0.02f }
        onDispose { window?.attributes = window?.attributes?.apply { screenBrightness = was } }
    }
    BackHandler(onBack = onBack)
    val warm = Color(0xFFC9BC9C)
    Box(Modifier.fillMaxSize().background(Color(0xF7060607)).statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item { Spacer(Modifier.height(40.dp)) }
            item { Text("Somewhere dim, for a little while", color = warm.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium) }
            passages.getOrNull(Math.floorMod(at, maxOf(1, passages.size)))?.let { q ->
                item { Text(inCurly(q.text.replace("\\n", "\n")), fontFamily = BookSerif, fontSize = 20.sp, lineHeight = 31.sp, color = warm) }
                q.author?.let { a -> item { Text("— $a", fontStyle = FontStyle.Italic, color = warm.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium) } }
            }
            item { TextButton(onClick = { at++ }) { Text("Another", color = warm.copy(alpha = 0.7f)) } }
            item { Text("No need to check the time. Go back to bed when your eyes feel heavy.", color = warm.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium) }
            item { OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, warm.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("I'm getting sleepy", color = warm) } }
        }
    }
}
