package com.trinineba.quotesonlock

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

// ---------------------------------------------------------------------------------------------
// Say what you need: three short lines put together into words to say or send.
// ---------------------------------------------------------------------------------------------

internal enum class SayKind(val label: String, val what: String, val want: String, val whatHint: String, val feelHint: String, val wantHint: String) {
    ASK("Ask for something", "What happens", "What I'd like", "Our meetings run past six", "I miss dinner with the kids", "To finish by half past five"),
    NO("Say no", "What I was asked", "What I can do instead, if anything", "You asked me to work on Saturday", "I'm worn out and need the day", "I could do an hour on Monday"),
    FEEL("Say how I feel", "What happens", "What would help", "I hear about plans after they're made", "I feel left out", "To be asked sooner"),
}

internal object SayIt {
    /** Puts the lines together. Whatever was left empty is left out, and the words themselves stay as they were written. */
    fun together(kind: SayKind, what: String, feel: String, want: String): String {
        val w = Sentence.tidy(what); val f = Sentence.tidy(feel); val n = Sentence.tidy(want)
        val first = when {
            kind == SayKind.NO -> listOfNotNull(
                w.takeIf { it.isNotEmpty() }?.let { Sentence.start(it) + "." },
                if (f.isEmpty()) "I have to say no this time." else Sentence.start(f) + ", so I have to say no this time.",
            ).joinToString(" ")
            w.isNotEmpty() && f.isNotEmpty() -> if (w.startsWith("when ", ignoreCase = true)) Sentence.start(w) + ", " + Sentence.inside(f) + "." else "When ${Sentence.inside(w)}, ${Sentence.inside(f)}."
            w.isNotEmpty() -> Sentence.start(w) + "."
            f.isNotEmpty() -> Sentence.start(f) + "."
            else -> ""
        }
        val last = when {
            n.isEmpty() -> ""
            kind == SayKind.NO || n.startsWith("I ", ignoreCase = true) || n.startsWith("I'", ignoreCase = true) -> Sentence.start(n) + "."
            kind == SayKind.FEEL -> if (n.startsWith("to ", ignoreCase = true) || n.startsWith("if ", ignoreCase = true)) "It would help ${Sentence.inside(n)}." else "What would help is ${Sentence.inside(n)}."
            else -> "I'd like ${Sentence.inside(n)}."
        }
        return listOf(first, last).filter { it.isNotEmpty() }.joinToString(" ")
    }
}

@Composable
fun SayItScreen(prefs: QuotePrefs, onBack: () -> Unit) {
    val context = LocalContext.current
    var kind by rememberSaveable { mutableIntStateOf(0) }
    val whatKept = rememberDraft(prefs, "say_what", hours = 72); var what by whatKept::text
    val feelKept = rememberDraft(prefs, "say_feel", hours = 72); var feel by feelKept::text
    val wantKept = rememberDraft(prefs, "say_want", hours = 72); var want by wantKept::text
    var words by rememberSaveable { mutableStateOf("") }
    var reading by rememberSaveable { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf(false) }
    val k = SayKind.entries[kind]
    if (!reading) {
        ToolScreen("Say what you need", onBack, foot = {
            FootButtons("Put it together", { words = SayIt.together(k, what, feel, want); saved = false; reading = true }, enabled = (what + feel + want).isNotBlank())
        }) {
            item { SettingsCard("I want to") { ChipChoice(SayKind.entries.map { it.label }, kind) { kind = it } } }
            item { SettingsCard(k.what) { LineField(what, { what = it }, k.whatHint, if (k == SayKind.NO) "" else "Just what someone else would see.") } }
            item { SettingsCard("How it is for me") { LineField(feel, { feel = it }, k.feelHint) } }
            item { SettingsCard(k.want) { LineField(want, { want = it }, k.wantHint) } }
            item { Danger() }
            item { SoftLine(TESTED_METHODS) }
        }
        return
    }
    ToolScreen("Say what you need", { reading = false }, foot = {
        FootButtons("Done", { whatKept.clear(); feelKept.clear(); wantKept.clear(); onBack() })
    }) {
        item { SettingsCard("In your words") {
            OutlinedTextField(
                value = words, onValueChange = { words = it; saved = false }, modifier = Modifier.fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = BookSerif, fontSize = 21.sp, lineHeight = 29.sp, color = MaterialTheme.colorScheme.onSurface),
            )
            SoftLine("Change anything that doesn't sound like you. Try saying it aloud once.")
        } }
        item {
            ToolRow(R.drawable.ic_volunteer_activism, "Send it", "You choose who, in your own messaging app") {
                if (words.isNotBlank()) runCatching {
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, words.trim()), "Send it").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
        item {
            ToolRow(R.drawable.ic_favorite_border, if (saved) "Kept in your notes" else "Keep it for later", "Stays on this phone") {
                if (!saved && words.isNotBlank()) { System.currentTimeMillis().let { now -> Notes.put(prefs, Note(now, "Something to say", words.trim(), emptyList(), false, now)) }; saved = true }
            }
        }
        item { Danger() }
    }
}

@Composable
private fun Danger() = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SoftCard(Modifier.fillMaxWidth()) {
        Text("If saying this could put you in danger, please don't use this tool. Talk to someone trained first.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
    }
    TalkCard()
}

// ---------------------------------------------------------------------------------------------
// Change a bad dream: write a new version of a dream that keeps coming back and picture that one, in the daytime.
// Not for a dream that replays something that happened: that is asked first, and nothing is written.
// ---------------------------------------------------------------------------------------------

private const val PICTURE_MS = 5 * 60_000L
private const val DREAM_BUZZ = "dream"

@Composable
fun DreamScreen(prefs: QuotePrefs, onBack: () -> Unit) {
    val context = LocalContext.current
    val oldKept = rememberDraft(prefs, "dream_old"); var old by oldKept::text
    val newKept = rememberDraft(prefs, "dream_new"); var new by newKept::text
    // ask, real, write, picture, done
    var stage by rememberSaveable { mutableStateOf(if (new.isBlank()) "ask" else "picture") }
    var startedAt by rememberSaveable { mutableStateOf<Long?>(null) }
    DisposableEffect(Unit) { onDispose { SoftBuzz.cancel(context, DREAM_BUZZ) } }
    fun stop() { startedAt = null; SoftBuzz.cancel(context, DREAM_BUZZ) }
    when (stage) {
        "ask" -> ToolScreen("Change a bad dream", onBack) {
            item { BigLine("Does the dream replay something that really happened to you?") }
            item { AnswerRow("No, it's just a dream") { stage = "write" } }
            item { AnswerRow("Yes, or close to it") { stage = "real" } }
            item { SoftLine("Your answer isn't saved.") }
        }
        "real" -> ToolScreen("Change a bad dream", { stage = "ask" }, foot = { FootButtons("Back to Sleep", onBack) }) {
            item { BigLine("I'm sorry it comes back at night.") }
            item { SettingsCard("Not one to do alone") {
                Text("This tool isn't made for that, and going over it alone can make it worse. People trained in trauma can help with these dreams.", style = MaterialTheme.typography.bodyMedium)
            } }
            item { TalkCard() }
        }
        "write" -> ToolScreen("Change a bad dream", { stage = "ask" }, foot = { FootButtons("Picture it", { stage = "picture" }, enabled = new.isNotBlank()) }) {
            item { SettingsCard("The dream, in a line or two") { LineField(old, { old = it }, "I'm late for an exam and every door is locked.", "No need for the worst part.", lines = 2) } }
            item { SettingsCard("The new version") { LineField(new, { new = it }, "A door opens onto the beach. The exam is over.", "It can be silly. Change any part you want.", lines = 3) } }
            item { SoftLine("Kept on this phone as you type, so you can come back to it tomorrow.") }
            item { SoftLine(TESTED_METHODS) }
        }
        "picture" -> {
            val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            LaunchedEffect(startedAt) {
                val s = startedAt ?: return@LaunchedEffect
                while (android.os.SystemClock.elapsedRealtime() - s < PICTURE_MS) kotlinx.coroutines.delay(1000)
                startedAt = null; stage = "done"
            }
            ToolScreen("Change a bad dream", { stop(); onBack() }, foot = {
                if (startedAt == null) {
                    SoftLine("Once a day for a week or so, in the daytime.", center = true)
                    FootButtons("Start, 5 min", { startedAt = android.os.SystemClock.elapsedRealtime(); SoftBuzz.after(context, DREAM_BUZZ, PICTURE_MS) }, other = "Change it", onOther = { stage = "write" })
                } else FootButtons("Stop if it upsets you", { stop() })
            }) {
                item { Spacer(Modifier.height(24.dp)) }
                item { SoftCard(Modifier.fillMaxWidth()) { Text(new.trim(), fontFamily = BookSerif, fontSize = 23.sp, lineHeight = 32.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(20.dp)) } }
                item { Text("Close your eyes and picture it slowly. A soft buzz in five minutes.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                if (startedAt == null && (hour >= 21 || hour < 6)) item { SoftLine("It's late. This works best in the daytime, so it can wait until tomorrow.", center = true) }
                if (startedAt == null) item {
                    TextButton(onClick = { oldKept.clear(); newKept.clear(); stage = "ask" }, modifier = Modifier.fillMaxWidth()) { Text("A different dream", color = MaterialTheme.colorScheme.onBackground) }
                }
            }
        }
        else -> ToolScreen("Change a bad dream", onBack, foot = { FootButtons("Done", onBack) }) {
            item { BigLine("That's it for today.") }
            item { SettingsCard("If the old one comes back") {
                Text("It may, for a while. Picture the new one again tomorrow, in the daytime. If the dreams keep upsetting you, a doctor can help with them.", style = MaterialTheme.typography.bodyMedium)
            } }
        }
    }
}
