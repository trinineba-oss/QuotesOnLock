package com.trinineba.quotesonlock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The morning picture's row in Settings: the switch, what is up now, and the two things that can be changed about it.
 * Turning it on asks first, because the wallpaper it replaces can't be put back by the app.
 */
@Composable
internal fun MorningPictureSetting(prefs: QuotePrefs, cardOn: Boolean, onCardOff: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by DailyPicture.state.collectAsState()
    val changes by DailyPicture.changes.collectAsState()
    var asking by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var low by remember { mutableStateOf(DailyPicture.low(prefs)) }
    val on = state == DailyPicture.State.ON

    fun work(what: () -> Unit) {
        busy = true
        scope.launch { withContext(Dispatchers.Default) { what() }; busy = false; onChanged() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_wallpaper), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("A new picture each morning", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        busy -> "One moment…"
                        on -> "On · the next one comes in the morning"
                        state == DailyPicture.State.REPLACED -> "Stopped, because you chose another wallpaper"
                        state == DailyPicture.State.REFUSED -> "This phone didn't let the app change the lock screen"
                        else -> "Off · the day's line, painted into your lock screen"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(modifier = Modifier.switchFor("A new picture each morning", gap = false), checked = on, enabled = !busy, onCheckedChange = { if (it) asking = true else work { DailyPicture.turnOff(context) } })
        }
        if (on) Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(10.dp)
            Box(Modifier.size(58.dp, 124.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                val today = remember(changes) { DailyPicture.today(prefs) }
                if (today != null) Box(Modifier.fillMaxSize().semantics { contentDescription = "Today's picture: " + today.first.label }) { key(changes, low) { PictureOf(today.first, today.second, prefs, 174, 372, DailyPicture.spot(today.first, low)) } }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OutlinedButton(enabled = !busy, onClick = { work { DailyPicture.another(context) } }) { Text("Another picture") }
                FilterChip(selected = low, enabled = !busy, onClick = { low = !low; val l = low; work { DailyPicture.setLow(context, l) } }, label = { Text("Lower the words") })
                Text("For phones with a tall clock", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text("Use it on your lock screen?") },
        text = {
            Text(
                "It takes the place of the wallpaper on your lock screen. The app can't put that one back, so keep a copy if you'd miss it. Your home screen stays as it is." +
                    if (cardOn) "\n\nThe quote card is on too, so you'd see two different lines." else "",
            )
        },
        confirmButton = {
            TextButton(onClick = { asking = false; if (cardOn) onCardOff(); work { DailyPicture.turnOn(context) } }) { Text(if (cardOn) "Just the picture" else "Use it") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { asking = false }) { Text("Not now") }
                if (cardOn) TextButton(onClick = { asking = false; work { DailyPicture.turnOn(context) } }) { Text("Keep both") }
            }
        },
    )
}

/** Asked when the card is switched on while the morning picture is up. */
@Composable
internal fun CardOrPictureDialog(scope: CoroutineScope, onCard: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("The card as well?") },
        text = { Text("The morning picture is on, so you'd see two different lines on your lock screen.") },
        confirmButton = {
            TextButton(onClick = { scope.launch(Dispatchers.Default) { DailyPicture.turnOff(context) }; onDismiss(); onCard() }) { Text("Just the card") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Not now") }
                TextButton(onClick = { onDismiss(); onCard() }) { Text("Keep both") }
            }
        },
    )
}
