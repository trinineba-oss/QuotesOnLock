package com.trinineba.quotesonlock

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// ---------------------------------------------------------------------------------------------
// One small step: something small to do today, chosen by how much someone has in them, with a place in the day.
// Choosing small activities and giving them a place is the heart of behavioural activation. Nothing is counted:
// a step that didn't happen can wait, get smaller or go.
// ---------------------------------------------------------------------------------------------

/** Something small to do. [line] is the line under it. */
data class StepIdea(val title: String, val line: String)

enum class StepLevel(val label: String, val ideas: List<StepIdea>) {
    LITTLE("A little", listOf(
        StepIdea("Stand outside for two minutes", "Feel the air. Nothing else to do."),
        StepIdea("Wash one cup", "Just the one. Warm water helps."),
        StepIdea("Text one friend hello", "A single line is enough."),
        StepIdea("Open a window", "Let the room change its air."),
        StepIdea("Drink a glass of water", "Slowly, sitting down."),
        StepIdea("Play one song you used to love", "All the way through."),
        StepIdea("Put on clean clothes", "Any clean clothes."),
        StepIdea("Look at the sky for a minute", "From wherever you are."),
        StepIdea("Stretch your arms up once", "As far as is comfortable."),
    )),
    SOME("Some", listOf(
        StepIdea(SmallStep.WALK, "Five out, five back. Any speed."),
        StepIdea("Put one thing away", "Somewhere you'll notice it."),
        StepIdea("Cook something easy", "Toast counts."),
        StepIdea("Have a shower", "As long or as short as you like."),
        StepIdea("Sit outside with a drink", "Ten minutes, no phone."),
        StepIdea("Water a plant", "Yours or someone else's."),
        StepIdea("Reply to one message", "The easiest one first."),
        StepIdea("Read two pages", "Of anything."),
        StepIdea("Change your pillowcase", "Tonight will feel different."),
    )),
    ENOUGH("Enough", listOf(
        StepIdea("Call someone you like", "Five minutes is plenty."),
        StepIdea("Walk somewhere you like", "And back when you're ready."),
        StepIdea("Do one thing you've been putting off", "The smallest one on the list."),
        StepIdea("Cook a meal you like", "Enough for tomorrow too."),
        StepIdea("Meet a friend for a coffee", "Ask about a day this week."),
        StepIdea("Go and see something green", "A park, a garden, one tree."),
        StepIdea("Tidy one corner", "Stop after ten minutes."),
        StepIdea("Make something with your hands", "It doesn't have to be good."),
        StepIdea("Do something kind for a neighbour", "Small and quiet is fine."),
    ));
}

enum class StepFelt(val label: String) {
    BETTER("Better than I expected"), SAME("About what I expected"), HARDER("Harder than I expected"), NOT_YET("I didn't get to it")
}

/** Today's small step: what it is, when, and whether the lock screen shows it. It lasts for its day and is then forgotten. */
object SmallStep {
    const val WALK = "Walk for ten minutes"
    private const val KEY = "small_step"
    private const val KEPT = "small_kept"
    private const val WORK_NAME = "small-step-day"

    class Today(val text: String, val after: String, val day: Long, val onLock: Boolean, val done: Boolean, val answered: Boolean) {
        val sentence get() = sentence(text, after)
        val isWalk get() = text == WALK
    }

    /** Haven says "you" in its own ideas; in someone's own sentence that is "I". What they wrote themselves is left alone. */
    private fun asMine(text: String): String =
        if (StepLevel.entries.none { l -> l.ideas.any { it.title == text } }) text
        else text.replace("you've", "I've").replace(Regex("\\byour\\b"), "my").replace(Regex("\\byou\\b"), "I")

    /** "After I make tea, I'll stand outside for two minutes." */
    fun sentence(said: String, after: String): String {
        val text = asMine(said)
        val a = Sentence.tidy(after).replace('\u2019', '\'')
        if (a.isEmpty()) return Sentence.will(text) + "."
        val when_ = if (a.startsWith("after ", ignoreCase = true)) a.drop(6) else a
        return "After ${Sentence.inside(when_)}, ${Sentence.will(text)}."
    }

    /** The day a step belongs to ends when the evening does, a little after midnight. */
    private fun day() = Rituals.today(RitualKind.EVENING)

    private fun stored(prefs: QuotePrefs): Today? = prefs.raw.getString(KEY, null)?.let { raw ->
        runCatching {
            val o = JSONObject(raw)
            Today(o.getString("text"), o.optString("after"), o.getLong("day"), o.optBoolean("lock"), o.optBoolean("done"), o.optBoolean("answered"))
        }.getOrNull()
    }

    private fun save(prefs: QuotePrefs, s: Today?) = prefs.raw.edit().putString(
        KEY, s?.let { JSONObject().put("text", it.text).put("after", it.after).put("day", it.day).put("lock", it.onLock).put("done", it.done).put("answered", it.answered).toString() },
    ).apply()

    fun today(prefs: QuotePrefs, day: Long = day()): Today? = stored(prefs)?.takeIf { it.day == day }

    /** Whether the lock screen shows the step in place of the quote right now. */
    fun onLock(prefs: QuotePrefs): Today? = today(prefs)?.takeIf { it.onLock && !it.done && !it.answered }

    fun choose(context: Context, text: String, after: String, onLock: Boolean, tomorrow: Boolean = false) {
        val prefs = QuotePrefs(context)
        save(prefs, Today(Sentence.tidy(text), after.trim(), day() + if (tomorrow) 1 else 0, onLock, done = false, answered = false))
        refresh(context)
    }

    fun did(context: Context) {
        val prefs = QuotePrefs(context)
        val s = today(prefs) ?: return
        if (!s.done) HavenLake.finished(prefs)
        save(prefs, Today(s.text, s.after, s.day, s.onLock, done = true, answered = s.answered))
        refresh(context)
    }

    /** Back to the quote; the step itself stays in Haven. */
    fun offLock(context: Context) {
        val prefs = QuotePrefs(context)
        val s = stored(prefs) ?: return
        save(prefs, Today(s.text, s.after, s.day, false, s.done, s.answered))
        refresh(context)
    }

    /** How it turned out. One that went better than expected can be kept with [keep], to be reminded of. */
    fun felt(context: Context, how: StepFelt) {
        if (how == StepFelt.NOT_YET) return
        val prefs = QuotePrefs(context)
        val s = today(prefs) ?: return
        save(prefs, Today(s.text, s.after, s.day, s.onLock, done = true, answered = true))
        refresh(context)
    }

    fun letGo(context: Context) { save(QuotePrefs(context), null); refresh(context) }

    fun keep(prefs: QuotePrefs, text: String) {
        prefs.raw.edit().putString(KEPT, JSONArray((kept(prefs).filter { it != text } + text).takeLast(30)).toString()).apply()
    }

    fun unkeep(prefs: QuotePrefs, text: String) = prefs.raw.edit().putString(KEPT, JSONArray(kept(prefs).filter { it != text }).toString()).apply()

    /** Steps that went better than expected and were kept, the latest last. */
    fun kept(prefs: QuotePrefs): List<String> = runCatching {
        JSONArray(prefs.raw.getString(KEPT, null) ?: "[]").let { a -> (0 until a.length()).map { a.getString(it) } }
    }.getOrDefault(emptyList())

    /** Three to choose from: a page of this level's ideas, with one that went well before in front on the first page. */
    fun offer(level: StepLevel, page: Int, kept: List<String>): List<StepIdea> {
        val good = level.ideas.filter { it.title in kept }.map { StepIdea(it.title, "Better than you expected, last time.") }
        val all = good + level.ideas.filter { it.title !in kept }
        return all.chunked(3).let { it[Math.floorMod(page, it.size)] }
    }

    /** Puts the right thing on the lock screen now, and again when the day turns. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        val prefs = QuotePrefs(app)
        val repo = QuoteRepository(app, prefs)
        when {
            Pause.active(app) -> Unit
            onLock(prefs) != null -> QuoteNotifier.showStep(app)
            prefs.enabled -> (repo.current() ?: repo.advance())?.let { QuoteNotifier.show(app, it) }
            else -> QuoteNotifier.cancel(app)
        }
        val work = runCatching { WorkManager.getInstance(app) }.getOrNull() ?: return
        if (stored(prefs)?.takeIf { it.onLock && it.day >= day() } == null) { work.cancelUniqueWork(WORK_NAME); return }
        work.enqueueUniqueWork(
            WORK_NAME, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SmallStepWorker>().setInitialDelay(DailyQuote.millisUntil(3, 5), TimeUnit.MILLISECONDS).build(),
        )
    }
}

/** A new day: a step kept for today comes to the lock screen, and yesterday's leaves it. */
class SmallStepWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result { SmallStep.refresh(applicationContext); return Result.success() }
}

/** "I did it" and "Show my quote" on the lock screen. */
class SmallStepReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) { DID -> SmallStep.did(context); QUOTE -> SmallStep.offLock(context) }
    }
    companion object {
        const val DID = "com.trinineba.quotesonlock.STEP_DID"
        const val QUOTE = "com.trinineba.quotesonlock.STEP_QUOTE"
    }
}

/** The way in, under the check-in's suggestions. Once there is a step for today, it shows that instead. */
@Composable
internal fun SmallStepRow(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val step = remember { SmallStep.today(QuotePrefs(context)) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text("One small step", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(step?.sentence ?: "Something small to do, when you're ready", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        OutlinedButton(onClick = { onOpen("smallstep") }) { Text(if (step == null) "Choose" else "Open") }
    }
}

private val AFTER = listOf("I make tea", "I finish lunch", "I get home", "I brush my teeth")

/** Choose a step, give it a place in the day, and come back to it. */
@Composable
fun SmallStepScreen(prefs: QuotePrefs, onBack: () -> Unit, onWalk: () -> Unit, askNotifications: () -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(SmallStep.today(prefs)) }
    // choose, place, mine, felt
    var stage by rememberSaveable { mutableStateOf(if (now == null) "choose" else "mine") }
    var level by rememberSaveable { mutableIntStateOf(0) }
    var turn by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf("") }
    var writing by rememberSaveable { mutableStateOf(false) }
    var after by rememberSaveable { mutableStateOf<Int?>(0) }
    var own by rememberSaveable { mutableStateOf("") }
    var lock by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = { if (stage == "place") stage = "choose" else onBack() }
    when (stage) {
        "choose" -> ToolScreen("One small step", back, foot = {
            FootButtons("This one", { lock = false; stage = "place" }, enabled = picked.isNotBlank())
        }) {
            item { SettingsCard("How much have you got in you?") {
                ChipChoice(StepLevel.entries.map { it.label }, level) { level = it; turn = 0; if (!writing) picked = "" }
                SoftLine("Any of these is plenty for today.")
            } }
            if (!writing) SmallStep.offer(StepLevel.entries[level], turn, SmallStep.kept(prefs)).forEach { idea ->
                item(key = "st-" + idea.title) { StepCard(idea, picked == idea.title) { picked = idea.title } }
            } else item {
                SettingsCard("My own") { LineField(picked, { picked = it }, "Something small", "Small enough to do in ten minutes, even today.") }
            }
            item {
                ButtonRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { if (!writing) turn++; writing = false; picked = "" }) { Text(if (writing) "Show me some" else "Show me others", color = MaterialTheme.colorScheme.onBackground) }
                    if (!writing) TextButton(onClick = { writing = true; picked = "" }) { Text("Write my own", color = MaterialTheme.colorScheme.onBackground) }
                }
            }
        }
        "place" -> {
            val afterText = after?.let { AFTER.getOrNull(it) } ?: own
            ToolScreen("One small step", back, foot = {
                FootButtons(
                    "That's my step", { SmallStep.choose(context, picked, afterText, lock); now = SmallStep.today(prefs); stage = "mine" },
                    other = if (lock) "Just keep it in Haven" else null,
                    onOther = { SmallStep.choose(context, picked, afterText, false); now = SmallStep.today(prefs); stage = "mine" },
                )
            }) {
                item { SettingsCard("What will you do it after?") {
                    ChipChoice(AFTER + "Something else", after ?: AFTER.size) { after = it.takeIf { i -> i < AFTER.size } }
                    if (after == null) LineField(own, { own = it }, "I walk the dog", "Something you do every day. Or leave it empty.")
                } }
                item { PlanCard("My small step", SmallStep.sentence(picked, afterText)) }
                item { SwitchCard("Show it on my lock screen today", "Off unless you turn it on. Other people may see your screen.", lock) { lock = it; if (it) askNotifications() } }
                if (lock && Pause.active(context)) item { SoftLine("Your lock screen is paused just now, so the step will show once you resume it.") }
            }
        }
        "mine" -> {
            val s = now
            if (s == null) { LaunchedEffect(Unit) { stage = "choose" }; return }
            ToolScreen("One small step", onBack, foot = {
                if (s.answered) FootButtons("Done", onBack)
                else if (s.isWalk && !s.done) FootButtons("Start walking", onWalk, other = "I did it", onOther = { SmallStep.did(context); now = SmallStep.today(prefs); stage = "felt" })
                else FootButtons(if (s.done) "How was it?" else "I did it", { SmallStep.did(context); now = SmallStep.today(prefs); stage = "felt" }, other = "Not yet", onOther = onBack)
            }) {
                item { PlanCard("My small step", s.sentence) { if (s.answered) SoftLine("Done for today.") } }
                if (s.onLock && !s.done) item { SwitchCard("On my lock screen today", "Turn it off and your quote comes back.", true) { SmallStep.offLock(context); now = SmallStep.today(prefs) } }
                if (!s.answered) item { SoftLine("If it doesn't happen today, that's all right. Nothing is counted here.") }
                item {
                    TextButton(onClick = { picked = ""; writing = false; stage = "choose" }) { Text("Choose another", color = MaterialTheme.colorScheme.onBackground) }
                }
                item { SoftLine(TESTED_METHODS) }
            }
        }
        else -> HowWasIt("One small step", prefs, now?.text.orEmpty(), onDone = onBack)
    }
}

@Composable
private fun StepCard(idea: StepIdea, selected: Boolean, onClick: () -> Unit) {
    val line = MaterialTheme.colorScheme.primary
    SoftCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { this.selected = selected }
            .then(if (selected) Modifier.border(BorderStroke(2.dp, line), MaterialTheme.shapes.medium) else Modifier),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(idea.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(idea.line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** "How was it?" after a step or a walk: compared with what was expected, never with a score. */
@Composable
private fun HowWasIt(title: String, prefs: QuotePrefs, step: String, onDone: () -> Unit) {
    val context = LocalContext.current
    var how by rememberSaveable { mutableStateOf<StepFelt?>(null) }
    var kept by rememberSaveable { mutableStateOf(false) }
    ToolScreen(title, onDone, foot = { FootButtons(if (how == null) "Skip" else "Done", onDone) }) {
        item { BigLine("How was it?") }
        StepFelt.entries.filter { it != StepFelt.NOT_YET }.forEach { f ->
            item(key = "hw-" + f.name) { AnswerRow(f.label, how == f) { how = f; SmallStep.felt(context, f) } }
        }
        how?.let { f -> item(key = "hw-after") { FeltCard(f, kept) { SmallStep.keep(prefs, step); kept = true } } }
    }
}

@Composable
private fun FeltCard(how: StepFelt, kept: Boolean, onKeep: () -> Unit) {
    if (how == StepFelt.BETTER) SettingsCard("Worth remembering") {
        Text("On a low day, things often sound worse than they turn out to be. Haven can remind you of this one next time.", style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onKeep, enabled = !kept) { Text(if (kept) "Kept in What helps you" else "Keep it in What helps you") }
    } else SettingsCard(if (how == StepFelt.SAME) "Thank you" else "You did it anyway") {
        Text(
            if (how == StepFelt.SAME) "It doesn't have to feel like much. Small things add up quietly, and rarely on the same day."
            else "Some days everything weighs more. Next time, a smaller one is a good choice, not a lesser one.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** When a walk began, kept while the app is open so the page can be left and come back to. */
internal object WalkTimer {
    const val HALF_MS = 5 * 60_000L
    private const val BUZZ = "walk-half"
    var startedAt by mutableStateOf<Long?>(null)
        private set
    fun start(context: Context) { startedAt = android.os.SystemClock.elapsedRealtime(); SoftBuzz.after(context, BUZZ, HALF_MS) }
    fun end(context: Context) { startedAt = null; SoftBuzz.cancel(context, BUZZ) }
}

/** Ten minutes' walk: five out, one buzz, five back. No map and no steps counted. */
@Composable
fun WalkScreen(prefs: QuotePrefs, onBack: () -> Unit) {
    val context = LocalContext.current
    var back by rememberSaveable { mutableStateOf(false) }
    var half by remember { mutableStateOf(false) }
    val started = WalkTimer.startedAt
    LaunchedEffect(started) {
        half = false
        if (started == null) return@LaunchedEffect
        while (android.os.SystemClock.elapsedRealtime() - started < WalkTimer.HALF_MS) kotlinx.coroutines.delay(1000)
        half = true
    }
    if (back) { HowWasIt("You're back", prefs, SmallStep.WALK, onBack); return }
    val leave: () -> Unit = { WalkTimer.end(context); onBack() }
    ToolScreen("A ten-minute walk", leave, foot = {
        if (started == null) {
            SoftLine("No map, no steps counted.", center = true)
            FootButtons("Start walking", { WalkTimer.start(context) }, other = "Not now", onOther = leave)
        } else {
            SoftLine("Turn around whenever you like.", center = true)
            FootButtons("I'm back", {
                WalkTimer.end(context)
                // A walk taken without choosing it first is today's step all the same.
                if (SmallStep.today(prefs)?.isWalk != true) SmallStep.choose(context, SmallStep.WALK, "", false)
                SmallStep.did(context)
                back = true
            })
        }
    }) {
        item { Spacer(Modifier.height(48.dp)) }
        item {
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigLine(
                        when { started == null -> "Put the phone in your pocket."; half -> "Time to turn around."; else -> "Off you go." }, center = true,
                    )
                    Text(
                        when {
                            started == null -> "It will buzz once at five minutes, when it's time to turn around."
                            half -> "The way home is as long as the way out. Any speed."
                            else -> "One buzz at five minutes. Until then, just look about you."
                        },
                        style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * Close the day's question about today's small step, before the look back itself. With no step today, or one already
 * answered, it goes straight on to [then].
 */
@Composable
internal fun StepLookBack(prefs: QuotePrefs, frame: @Composable (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit, @Composable ColumnScope.() -> Unit) -> Unit, then: @Composable () -> Unit) {
    val context = LocalContext.current
    val step = remember { SmallStep.today(prefs)?.takeIf { !it.answered } }
    var over by rememberSaveable { mutableStateOf(step == null) }
    var how by rememberSaveable { mutableStateOf<StepFelt?>(null) }
    var kept by rememberSaveable { mutableStateOf(false) }
    var smaller by rememberSaveable { mutableStateOf(false) }
    val small = remember { StepLevel.LITTLE.ideas.filter { it.title != step?.text }.shuffled().take(3) }
    if (over || step == null) { then(); return }
    when (how) {
        null -> frame({ TextButton(onClick = { over = true }, modifier = Modifier.weight(1f)) { Text("Skip") } }) {
            Text(
                "Your small step was: “${step.sentence}”", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
            BigLine("How was it?", center = true)
            StepFelt.entries.filter { it != StepFelt.NOT_YET || !step.done }.forEach { f -> AnswerRow(f.label) { how = f; SmallStep.felt(context, f) } }
        }
        StepFelt.NOT_YET -> if (smaller) frame({ TextButton(onClick = { smaller = false }) { Text("Back") } }) {
            BigLine("One of these tomorrow?", center = true)
            small.forEach { idea ->
                AnswerRow(idea.title) { SmallStep.choose(context, idea.title, step.after, step.onLock, tomorrow = true); over = true }
            }
        } else frame({}) {
            BigLine("Tomorrow is fine.", center = true)
            Text(
                "Some days are just for getting through. Nothing is counted here.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
            Button(onClick = { SmallStep.choose(context, step.text, step.after, step.onLock, tomorrow = true); over = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Keep it for tomorrow") }
            AnswerRow("Make it smaller") { smaller = true }
            TextButton(onClick = { SmallStep.letGo(context); over = true }) { Text("Let it go") }
        }
        else -> frame({ Button(onClick = { over = true }, modifier = Modifier.weight(1f)) { Text("Next") } }) {
            FeltCard(how!!, kept) { SmallStep.keep(prefs, step.text); kept = true }
        }
    }
}
