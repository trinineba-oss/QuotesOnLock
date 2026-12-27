package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One piece of old advice: when it applies ("To see one"), and what to do. */
data class SpiritTip(val at: String, val advice: String)

/** What the stories say to do about the beings of folklore: how to see one, keep it out, get away (res/raw/spirits.txt). */
object Spirits {
    @Volatile private var all: Map<String, List<SpiritTip>>? = null

    fun of(context: Context, title: String): List<SpiritTip> = all(context)[title].orEmpty()

    fun all(context: Context): Map<String, List<SpiritTip>> =
        all ?: context.applicationContext.resources.openRawResource(R.raw.spirits).bufferedReader().useLines { parse(it) }.also { all = it }

    /** Lines of "title|heading=advice|heading=advice"; a # starts a comment. */
    fun parse(lines: Sequence<String>): Map<String, List<SpiritTip>> = lines
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .associate { line ->
            val f = line.split('|')
            f[0] to f.drop(1).map { SpiritTip(it.substringBefore('='), it.substringAfter('=')) }
        }
}

/**
 * The old advice about [title], if the stories have any. On the entry's own page it is open under its own heading;
 * in a list ([folded]) it waits behind one line, like "More about this".
 */
@Composable
internal fun SpiritAdvice(title: String, modifier: Modifier = Modifier, folded: Boolean = false) {
    val context = LocalContext.current
    val tips = remember(title) { runCatching { Spirits.of(context, title) }.getOrDefault(emptyList()) }
    if (tips.isEmpty()) return
    var open by rememberSaveable("advice:$title") { mutableStateOf(false) }
    Column(modifier) {
        if (folded) {
            Text(
                if (open) "Hide the old advice" else "The old advice ›",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClickLabel = if (open) "Hide the old advice" else "Show the old advice") { open = !open }.padding(vertical = 8.dp),
            )
        } else {
            Text("The old advice", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp, bottom = 10.dp).semantics { heading() })
        }
        if (!folded || open) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            tips.forEach { tip ->
                Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(tip.at, fontFamily = BookSerif, fontSize = 17.sp, lineHeight = 23.sp)
                    Text(tip.advice, style = MaterialTheme.typography.bodyMedium, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
