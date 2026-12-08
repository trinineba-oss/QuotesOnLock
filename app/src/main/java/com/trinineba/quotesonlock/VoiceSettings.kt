package com.trinineba.quotesonlock

import android.speech.tts.Voice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val SAMPLE = Quote(
    text = "The soul is dyed by the colour of its thoughts.",
    author = "Marcus Aurelius",
)

/** A readable name for a voice: its language and region, numbered when there are several, and how it sounds. */
private fun voiceLabel(voice: Voice, all: List<Voice>): String {
    val same = all.filter { it.locale == voice.locale }
    val base = voice.locale.displayName + if (same.size > 1) " · ${same.indexOf(voice) + 1}" else ""
    val notes = listOfNotNull(
        "natural".takeIf { voice.quality >= Voice.QUALITY_HIGH },
        "online".takeIf { voice.isNetworkConnectionRequired },
    )
    return if (notes.isEmpty()) base else "$base (${notes.joinToString(", ")})"
}

/** Appearance › Read aloud: speed, voice, the lock-screen button and a sample. */
@Composable
fun ReadAloudSettings(prefs: QuotePrefs, onLockScreenChanged: () -> Unit) {
    val context = LocalContext.current
    var rate by remember { mutableFloatStateOf(prefs.voiceRate) }
    var voiceName by remember { mutableStateOf(prefs.voiceName) }
    var notifRead by remember { mutableStateOf(prefs.notifRead) }
    var natural by remember { mutableStateOf(prefs.naturalVoice) }
    var voices by remember { mutableStateOf(emptyList<Voice>()) }
    var menu by remember { mutableStateOf(false) }
    val speaking by QuoteVoice.speaking.collectAsState()
    val bundled = remember { BundledVoices.get(context) }
    LaunchedEffect(Unit) {
        bundled?.warmUp()
        QuoteVoice.warmUp(context) { voices = QuoteVoice.voices() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (bundled != null) Text(
            "This test build has its own voices (Piper), which run on your phone with nothing sent anywhere. " +
                "They read quotes by default; the first reading takes a moment while the voice loads. Rare words may sound odd.",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "Tap the speaker beside a quote to hear it, using your phone's own voices. The words light up as they are read. " +
                "For the most natural sound, pick a voice marked natural; voices marked online sound best but need the internet. " +
                "More voices: Voice settings › Speech Services by Google › Install voice data.",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Speed", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(78.dp))
            Slider(
                value = rate,
                onValueChange = { rate = it },
                onValueChangeFinished = { prefs.voiceRate = rate },
                valueRange = 0.5f..1.3f,
                modifier = Modifier.weight(1f),
            )
            Text("%.2f×".format(rate), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(52.dp), textAlign = TextAlign.End)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Voice", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(78.dp))
            Box(Modifier.weight(1f)) {
                val current = voices.firstOrNull { it.name == voiceName }
                val ownName = bundled?.let { b ->
                    val id = if (voiceName.isEmpty()) b.voices.first().first else voiceName.removePrefix(QuoteVoice.BUNDLED)
                    b.voices.firstOrNull { it.first == id && (voiceName.isEmpty() || voiceName.startsWith(QuoteVoice.BUNDLED)) }?.second
                }
                TextButton(onClick = { menu = true }, enabled = voices.isNotEmpty() || bundled != null) {
                    Text(
                        when {
                            ownName != null -> "Piper · $ownName"
                            current != null -> voiceLabel(current, voices)
                            bundled != null -> "Phone's best voice"
                            else -> "Best available"
                        } + " ▾",
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    bundled?.voices?.forEach { (id, label) ->
                        DropdownMenuItem(text = { Text("Piper · $label") }, onClick = {
                            val v = QuoteVoice.BUNDLED + id
                            voiceName = v; prefs.voiceName = v; menu = false
                            QuoteVoice.speak(context, SAMPLE)
                        })
                    }
                    DropdownMenuItem(text = { Text(if (bundled != null) "Phone's best voice" else "Best available (automatic)") }, onClick = {
                        val v = if (bundled != null) "phone" else ""
                        voiceName = v; prefs.voiceName = v; menu = false
                        QuoteVoice.speak(context, SAMPLE)
                    })
                    voices.forEach { v ->
                        DropdownMenuItem(text = { Text(voiceLabel(v, voices)) }, onClick = {
                            voiceName = v.name; prefs.voiceName = v.name; menu = false
                            QuoteVoice.speak(context, SAMPLE)
                        })
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Natural voice in Solace")
                Text(
                    "Guided sessions, practices and Wind down are read by a recorded natural voice, kept in the app. " +
                        "Off: your phone's voice reads them. Quotes always use your phone's voice.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(checked = natural, onCheckedChange = { natural = it; prefs.naturalVoice = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Read aloud on the lock-screen card")
                Text("Puts a \"Read aloud\" button on the card in place of Pause.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = notifRead, onCheckedChange = {
                notifRead = it
                prefs.notifRead = it
                onLockScreenChanged()
            })
        }
        // Test build only: what the voice last did, so a problem can be reported.
        if (bundled != null) {
            val status = remember(speaking) { bundled.status }
            if (status.isNotEmpty()) Text("Voice log:\n$status", style = MaterialTheme.typography.labelSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { QuoteVoice.toggle(context, SAMPLE) }) {
                Text(if (speaking == SAMPLE.text) "Stop" else "Try it")
            }
            TextButton(onClick = { QuoteVoice.openSettings(context) }) { Text("Voice settings") }
        }
    }
}
