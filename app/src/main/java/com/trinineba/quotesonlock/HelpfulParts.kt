package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

// Pieces shared by Haven's tools that come from trials of self-help: One small step, Sleep better, Work through a
// problem, Say what you need and Change a bad dream.

/** What these tools may say about where they come from. They follow methods that were tested; they were not tested themselves. */
internal const val TESTED_METHODS = "Based on methods tested in clinical trials. It isn't treatment, and it doesn't replace a doctor or therapist."

/** A question or a line in the book's letters, straight on the picture. */
@Composable
internal fun BigLine(text: String, modifier: Modifier = Modifier, center: Boolean = false) {
    Text(
        text, fontFamily = BookSerif, fontSize = 24.sp, lineHeight = 31.sp, color = MaterialTheme.colorScheme.onBackground,
        textAlign = if (center) TextAlign.Center else TextAlign.Start, modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun SoftLine(text: String, center: Boolean = false) {
    Text(
        text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (center) TextAlign.Center else TextAlign.Start, modifier = Modifier.fillMaxWidth(),
    )
}

/** One choice out of a few, as chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipChoice(options: List<String>, chosen: Int?, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEachIndexed { i, o -> FilterChip(selected = chosen == i, onClick = { onPick(i) }, label = { Text(o) }) }
    }
}

/** A plain field inside a card, with its hint under it. */
@Composable
internal fun LineField(value: String, onChange: (String) -> Unit, hint: String = "", under: String = "", lines: Int = 1, label: String = "") {
    OutlinedTextField(
        value = value, onValueChange = onChange, minLines = lines,
        modifier = Modifier.fillMaxWidth().then(if (label.isEmpty()) Modifier else Modifier.semantics { contentDescription = label }),
        placeholder = { if (hint.isNotEmpty()) Text(hint) },
    )
    if (under.isNotEmpty()) SoftLine(under)
}

/** A wide answer button, on its own card so it reads over any picture. */
@Composable
internal fun AnswerRow(text: String, selected: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val line = MaterialTheme.colorScheme.primary
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
            .border(1.dp, line, shape).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else line, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
}

/** The main button and, under it, the quieter one: for the foot of a tool's page. */
@Composable
internal fun ColumnScope.FootButtons(main: String, onMain: () -> Unit, enabled: Boolean = true, other: String? = null, onOther: () -> Unit = {}) {
    Button(onClick = onMain, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(main) }
    if (other != null) TextButton(onClick = onOther, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(other, color = MaterialTheme.colorScheme.onBackground) }
}

/** A sentence someone wrote or chose, large, on a card under a small heading. */
@Composable
internal fun PlanCard(title: String, sentence: String, more: @Composable ColumnScope.() -> Unit = {}) {
    SettingsCard(title) {
        Text(sentence, fontFamily = BookSerif, fontSize = 23.sp, lineHeight = 31.sp)
        more()
    }
}

/** A switch with a title and a line under it, as a card. */
@Composable
internal fun SwitchCard(title: String, line: String, on: Boolean, onChange: (Boolean) -> Unit) {
    SoftCard(Modifier.fillMaxWidth(), onClick = { onChange(!on) }) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(modifier = Modifier.switchFor(title), checked = on, onCheckedChange = onChange)
        }
    }
}

/** Joins what someone typed into a sentence without changing their words more than it must. */
internal object Sentence {
    /** Words that only carry a capital because they began a line. Anything else may be a name, so it is left alone. */
    private val PLAIN = setOf(
        "a", "an", "the", "my", "our", "your", "his", "her", "their", "its", "we", "you", "he", "she", "they", "it", "this", "that", "these", "those",
        "there", "when", "if", "to", "someone", "everyone", "nobody", "people", "having", "being", "at", "in", "on", "every", "some", "no", "not", "for",
    )

    fun tidy(text: String): String = text.trim().replace(Regex("\\s+"), " ").trimEnd('.', ' ', ',')

    /** Lower case at the start, for the middle of a sentence. */
    fun inside(text: String): String {
        val t = tidy(text)
        return if (t.substringBefore(' ').lowercase() in PLAIN) t.replaceFirstChar { it.lowercase() } else t
    }

    fun start(text: String): String = tidy(text).replaceFirstChar { it.uppercase() }

    /** "Ring the garage" and "I'll ring the garage" both become "I'll ring the garage". */
    fun will(text: String): String {
        val t = tidy(text).replace('\u2019', '\'')
        val rest = listOf("I'll ", "I will ", "I'm going to ", "To ").firstOrNull { t.startsWith(it, ignoreCase = true) }?.let { t.drop(it.length) } ?: t
        // What follows is a verb, so it loses its capital unless it is written in capitals.
        return "I'll " + if (rest.drop(1).firstOrNull()?.isUpperCase() == true) rest else rest.replaceFirstChar { it.lowercase() }
    }

    private val HOURS = listOf("twelve", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven")

    /** A time as someone would say it to themselves: "six o'clock", "half past six", or "6:20". */
    fun spoken(hour: Int, minute: Int): String {
        val h = HOURS[hour % 12]
        return when (minute) {
            0 -> if (hour == 0) "midnight" else "$h o'clock"
            15 -> "a quarter past $h"
            30 -> "half past $h"
            45 -> "a quarter to " + HOURS[(hour + 1) % 12]
            else -> "${if (hour % 12 == 0) 12 else hour % 12}:%02d".format(minute)
        }
    }
}

/** A time of day the way this phone writes it. */
internal fun clockText(context: Context, minutes: Int): String {
    val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, minutes / 60); set(Calendar.MINUTE, minutes % 60) }
    return android.text.format.DateFormat.getTimeFormat(context).format(cal.time)
}

/**
 * One soft buzz some minutes from now, for a walk or for closed eyes. An alarm with a listener needs no extra permission
 * and still comes with the screen off; it is gone if the app is closed, which is what someone who closes it would want.
 */
internal object SoftBuzz {
    private val waiting = mutableMapOf<String, android.app.AlarmManager.OnAlarmListener>()

    fun after(context: Context, key: String, ms: Long, then: () -> Unit = {}) {
        cancel(context, key)
        val app = context.applicationContext
        val listener = android.app.AlarmManager.OnAlarmListener {
            waiting -= key
            Haptics.nudge(app)
            then()
        }
        waiting[key] = listener
        val alarms = app.getSystemService(android.app.AlarmManager::class.java)
        runCatching {
            alarms.setExact(android.app.AlarmManager.ELAPSED_REALTIME_WAKEUP, android.os.SystemClock.elapsedRealtime() + ms, key, listener, android.os.Handler(android.os.Looper.getMainLooper()))
        }
    }

    fun cancel(context: Context, key: String) {
        val old = waiting[key] ?: return
        waiting -= key
        runCatching { context.applicationContext.getSystemService(android.app.AlarmManager::class.java).cancel(old) }
    }
}
