package com.trinineba.quotesonlock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Commas, so a change to the pacing can be heard.
private val SAMPLE = Quote(
    text = "Love the art which you have learned, humble though it be, and in it find your recreation.",
    author = "Marcus Aurelius",
)

private val Online = Color(0xFF2F4A3A) to Color(0xFFBFE6CB)
private val OnPhone = Color(0xFF3B3A46) to Color(0xFFD0CDE6)

/** Appearance › Read aloud: the voice, how it sounds, and the lock-screen button. */
@Composable
fun ReadAloudSettings(prefs: QuotePrefs, onLockScreenChanged: () -> Unit) {
    val context = LocalContext.current
    var rate by remember { mutableFloatStateOf(prefs.voiceRate) }
    var pitch by remember { mutableFloatStateOf(prefs.voicePitch) }
    var pacing by remember { mutableIntStateOf(prefs.voicePacing) }
    var warmth by remember { mutableIntStateOf(prefs.voiceWarmth) }
    var online by remember { mutableStateOf(prefs.onlineVoices) }
    var voiceName by remember { mutableStateOf(prefs.voiceName) }
    var notifRead by remember { mutableStateOf(prefs.notifRead) }
    var natural by remember { mutableStateOf(prefs.naturalVoice) }
    var choices by remember { mutableStateOf(emptyList<QuoteVoice.VoiceChoice>()) }
    var needsData by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    val speaking by QuoteVoice.speaking.collectAsState()
    LaunchedEffect(Unit) {
        QuoteVoice.warmUp(context) {
            choices = QuoteVoice.choices()
            needsData = QuoteVoice.needsVoiceData()
        }
    }
    fun sample() = QuoteVoice.speak(context, SAMPLE)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsCard("Voice") {
            Text(
                "Any quote can be read to you. Its words light up as they're read.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (choices.isEmpty()) {
                Text("Best available voice", style = MaterialTheme.typography.bodyMedium)
            } else {
                val shown = if (showAll) choices else choices.take(5)
                val selected = choices.firstOrNull { c ->
                    c.id == voiceName || c.local?.name == voiceName || c.network?.name == voiceName
                }?.id ?: choices.first().id
                shown.forEachIndexed { i, c ->
                    VoiceRow(
                        choice = c,
                        selected = c.id == selected,
                        recommended = i == 0,
                        online = online,
                        onSelect = { voiceName = c.id; prefs.voiceName = c.id; sample() },
                        onPlay = { QuoteVoice.preview(context, SAMPLE, c.id) },
                    )
                }
                if (choices.size > 5) TextButton(onClick = { showAll = !showAll }) {
                    Text(if (showAll) "Fewer voices" else "All voices on this phone (${choices.size}) ›")
                }
            }
            SwitchRow(
                "Use online voices when connected",
                "The most natural sound. The words being read go over the internet to your phone's voice service. Off: only voices kept on the phone.",
                online,
            ) { online = it; prefs.onlineVoices = it; sample() }
            if (needsData) Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF2B3330)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Google's high-quality voices aren't installed yet. They're free and make every voice clearer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCFE1D6),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { QuoteVoice.installVoiceData(context) }) { Text("Install ›") }
            }
        }

        SettingsCard("Sound") {
            LabeledSlider("Speed", "%.2f×".format(rate), rate, 0.5f..1.3f, { rate = it }, { prefs.voiceRate = rate; sample() })
            LabeledSlider(
                "Pitch",
                when {
                    pitch < 0.98f -> "Calmer"
                    pitch > 1.02f -> "Brighter"
                    else -> "Natural"
                },
                pitch, 0.75f..1.2f, { pitch = it }, { prefs.voicePitch = pitch; sample() },
            )
            Column {
                Text("Pacing", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "How long it rests at commas, between sentences and before the author's name.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Segmented(listOf("Brisk", "Natural", "Unhurried"), pacing) { pacing = it; prefs.voicePacing = it; sample() }
            }
            Column {
                SwitchRow(
                    "Warmth",
                    "A soft, fuller tone with a little room around the voice, like someone reading nearby.",
                    warmth >= 0,
                ) { on ->
                    warmth = if (on) 1 else -1
                    prefs.voiceWarmth = warmth
                    sample()
                }
                if (warmth >= 0) Segmented(listOf("Subtle", "Warm", "Room"), warmth) { warmth = it; prefs.voiceWarmth = it; sample() }
            }
        }

        SettingsCard("Also") {
            SwitchRow(
                "Natural voice in Haven",
                "Guided sessions, practices and Wind down use a recorded voice kept in the app. Off: the voice chosen above.",
                natural,
            ) { natural = it; prefs.naturalVoice = it }
            SwitchRow("Read aloud on the lock-screen card", "Puts a \"Read aloud\" button on the card in place of Pause.", notifRead) {
                notifRead = it
                prefs.notifRead = it
                onLockScreenChanged()
            }
            ButtonRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { QuoteVoice.toggle(context, SAMPLE) }) {
                    Text(if (speaking == SAMPLE.text) "Stop" else "▶  Try it")
                }
                TextButton(onClick = { QuoteVoice.openSettings(context) }) { Text("Voice settings") }
            }
        }
    }
}

@Composable
private fun VoiceRow(
    choice: QuoteVoice.VoiceChoice,
    selected: Boolean,
    recommended: Boolean,
    online: Boolean,
    onSelect: () -> Unit,
    onPlay: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val usesOnline = online && choice.network != null
    val (tagBg, tagFg) = if (usesOnline) Online else OnPhone
    val note = when {
        usesOnline && choice.localInstalled -> "Most natural · on-phone version without a signal"
        usesOnline -> "Most natural · needs a connection"
        else -> "Works anywhere, no signal needed"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .then(if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(start = 2.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(choice.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
                Text(
                    if (usesOnline) "Online" else "On phone",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = tagFg,
                    modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(8.dp)).background(tagBg).padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
            Text(if (recommended) "Recommended · $note" else note, style = MaterialTheme.typography.bodySmall)
        }
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(accent).clickable(onClickLabel = "Hear ${choice.title}", onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            Text("▶", color = MaterialTheme.colorScheme.onPrimary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
        Switch(modifier = Modifier.switchFor(title, gap = false), checked = checked, onCheckedChange = onChange)
    }
}

/** A row of choices, one picked (Brisk · Natural · Unhurried). */
@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Text(
                label,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge.let { if (on) it.copy(shadow = null) else it },
                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) accent else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(i) }
                    .padding(vertical = 8.dp),
            )
        }
    }
}
