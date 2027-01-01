package com.trinineba.quotesonlock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// Work through a problem: name it, list anything that might help, take one, and say when. For the worries that have
// something to do in them; the others can only be set down.
// ---------------------------------------------------------------------------------------------

internal object WorryPlan {
    private const val WHERE = "worry_where"
    val places = listOf("In bed", "On the way to work", "When it goes quiet")

    fun where(prefs: QuotePrefs): Int = places.indexOf(prefs.raw.getString(WHERE, null)).coerceAtLeast(0)
    fun setWhere(prefs: QuotePrefs, i: Int) = prefs.raw.edit().putString(WHERE, places[i]).apply()

    /** What to say to a worry that comes early: "not now, six o'clock". */
    fun notNow(prefs: QuotePrefs): String = "not now, " + if (prefs.worryHour < 0) "later" else Sentence.spoken(prefs.worryHour, prefs.worryMinute)

    /** The plan in one sentence: if this happens, then I'll do that. */
    fun sentence(prefs: QuotePrefs, where: Int = where(prefs)): String =
        "If I start worrying ${places[where].replaceFirstChar { it.lowercase() }}, then I'll say “${notNow(prefs)}” and put it down here."
}

/** "Is there something you can do about this?", for a worry just put down. */
@Composable
internal fun WorrySort(worry: String, onBack: () -> Unit, onYes: () -> Unit, onNo: () -> Unit) {
    ToolScreen("Put the worry down", onBack, foot = { TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Just keep it for worry time", color = MaterialTheme.colorScheme.onBackground) } }) {
        item { PlanCard("You wrote", worry) }
        item { BigLine("Is there something you can do about this?") }
        item { AnswerRow("Yes, maybe", onClick = onYes) }
        item { AnswerRow("Not really", onClick = onNo) }
        item { AnswerRow("I can't tell", onClick = onYes) }
        item { SoftLine("If you can't tell, have a look anyway. You can still set it aside.") }
    }
}

/** For a worry with nothing to do in it. */
@Composable
internal fun WorryAside(prefs: QuotePrefs, onBack: () -> Unit, onKeep: () -> Unit, onTool: (String) -> Unit, onActually: () -> Unit) {
    val context = LocalContext.current
    ToolScreen("Put the worry down", onBack, foot = { TextButton(onClick = onActually, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Actually, there is something I could do", color = MaterialTheme.colorScheme.onBackground) } }) {
        item {
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigLine("Then it isn't yours to solve right now.", center = true)
                    Text("It can be real and still not need you at this moment. Here are two ways to set it down.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item { ToolRow(R.drawable.ic_edit, "Keep it for worry time", if (prefs.worryHour < 0) "It's on your list, for when you choose" else "At ${clockText(context, prefs.worryHour * 60 + prefs.worryMinute)}, for fifteen minutes", onKeep) }
        item { ToolRow(R.drawable.ic_air, "Leaves on a stream", "Let it float past, without arguing with it") { onTool("guide:leaves") } }
        item { TalkCard() }
    }
}

/**
 * The working through. [worry] is the one it came from, if any: the plan is kept under it on the worry list, and a
 * problem that began here joins the list with its plan.
 */
@Composable
fun WorkItThroughScreen(prefs: QuotePrefs, worry: Worry?, onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val key = worry?.id?.toString() ?: "new"
    var problem by rememberSaveable(key) { mutableStateOf(worry?.text.orEmpty()) }
    var ideasRaw by rememberSaveable(key) { mutableStateOf("") }
    var idea by rememberSaveable(key) { mutableStateOf("") }
    var pick by rememberSaveable(key) { mutableStateOf<Int?>(null) }
    var planning by rememberSaveable(key) { mutableStateOf(false) }
    var first by rememberSaveable(key) { mutableStateOf("") }
    var whenAt by rememberSaveable(key) { mutableStateOf<Int?>(null) }
    var time by rememberSaveable(key) { mutableStateOf("") }
    val ideas = ideasRaw.split('\n').filter { it.isNotBlank() }
    fun add() { if (idea.isNotBlank()) { ideasRaw = (ideas + idea.trim().replace('\n', ' ')).joinToString("\n"); pick = ideas.size; idea = "" } }

    if (!planning) {
        ToolScreen("Work through it", onBack, foot = {
            FootButtons("Try this one", { add(); first = ideasRaw.split('\n').filter { it.isNotBlank() }.getOrNull(pick ?: 0).orEmpty(); planning = true }, enabled = (pick != null || idea.isNotBlank()) && problem.isNotBlank())
        }) {
            item { SettingsCard("The problem, in one line") { LineField(problem, { problem = it }, "I need the car to pass by the 20th") } }
            item {
                SettingsCard("Anything you could try") {
                    ideas.forEachIndexed { i, t -> AnswerRow(t, pick == i) { pick = i } }
                    LineField(idea, { idea = it }, if (ideas.isEmpty()) "One thing, big or small" else "Another one, even a silly one")
                    TextButton(onClick = { add() }, enabled = idea.isNotBlank(), modifier = Modifier.align(Alignment.End)) { Text("+ Add it") }
                }
            }
            item { SoftLine("Tap the one you'd try first. It doesn't have to fix everything.") }
            item { SoftLine(TESTED_METHODS) }
        }
        return
    }
    val times = listOf("Today", "Tomorrow morning", "After work", "Pick a time")
    val said = when (whenAt) { null -> ""; 3 -> if (time.isBlank()) "" else "At $time"; else -> times[whenAt!!] }
    val plan = if (said.isEmpty()) Sentence.will(first) + "." else "$said, ${Sentence.will(first)}."
    fun keep(notes: Boolean) {
        if (worry != null) Worries.plan(prefs, worry.id, plan) else Worries.add(prefs, problem, plan)
        if (notes) System.currentTimeMillis().let { now -> Notes.put(prefs, Note(now, "To do", "☐ $plan\n\n(${problem.trim()})", emptyList(), false, now)) }
        onDone()
    }
    ToolScreen("Work through it", { planning = false }, foot = {
        FootButtons("That's my plan", { keep(false) }, enabled = first.isNotBlank(), other = "Add it to Notes too", onOther = { if (first.isNotBlank()) keep(true) })
    }) {
        item { SettingsCard("The very first bit") { LineField(first, { first = it }, "Ring the garage and ask for the list", "Small enough to do in ten minutes.") } }
        item {
            SettingsCard("When?") {
                ChipChoice(times.dropLast(1) + (if (whenAt == 3 && time.isNotBlank()) time else times.last()), whenAt) { i ->
                    if (i < 3) whenAt = i
                    else android.app.TimePickerDialog(context, { _, h, m -> time = clockText(context, h * 60 + m); whenAt = 3 }, 10, 0, android.text.format.DateFormat.is24HourFormat(context)).show()
                }
            }
        }
        if (first.isNotBlank()) item { PlanCard("My plan", plan) }
        item { SoftLine("It's kept with your worries, on this phone. There's no reminder unless you have one for worry time.") }
    }
}
