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
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A newer version waiting on Google Play, offered by a card on Today (the Play build only: [StoreUpdates] talks to the
 * Play Store app on the phone, so the app itself needs no internet). The card goes through three steps: an update is
 * ready, it is downloading while the person keeps reading, and it is ready to finish with a restart. If they leave it,
 * it finishes by itself the next time the app goes to the background.
 */
object StoreUpdate {
    sealed class State {
        data object None : State()
        data object Available : State()
        /** [progress] runs 0..1, or is null while Play has not said how big the download is. */
        data class Downloading(val progress: Float?) : State()
        data object Ready : State()
    }

    val state = mutableStateOf<State>(State.None)

    /** "Later" on a ready restart, for this visit only: the next visit has the new version anyway. */
    val laterThisVisit = mutableStateOf(false)

    private const val HIDDEN = "store_update_hidden_day"

    fun hiddenToday(prefs: QuotePrefs, day: Long = Discovery.today()): Boolean = prefs.raw.getLong(HIDDEN, -1L) == day

    fun hideToday(prefs: QuotePrefs, day: Long = Discovery.today()) {
        prefs.raw.edit().putLong(HIDDEN, day).apply()
    }

    /**
     * Whether Today shows the card. An offer can be put off until tomorrow; a download in progress always shows; a
     * finished one shows until the person picks "Next time I open it".
     */
    fun shows(state: State, hiddenToday: Boolean, laterThisVisit: Boolean): Boolean = when (state) {
        State.None -> false
        State.Available -> !hiddenToday
        is State.Downloading -> true
        State.Ready -> !laterThisVisit
    }

    /** What Play's download numbers mean as a share of the whole, or null when the size is not known yet. */
    fun progress(downloaded: Long, total: Long): Float? = if (total <= 0L) null else (downloaded.toFloat() / total).coerceIn(0f, 1f)
}

/** Today's card for a waiting update. */
@Composable
fun StoreUpdateCard(state: StoreUpdate.State, onUpdate: () -> Unit, onLater: () -> Unit, onRestart: () -> Unit, onRestartLater: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest).background(accent.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.45f), shape),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("A NEW VERSION", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.2.sp, color = accent)
            when (state) {
                is StoreUpdate.State.Downloading -> {
                    Text("Downloading the update…", style = MaterialTheme.typography.titleSmall)
                    Text("Keep reading. It downloads in the background.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // The bar fills smoothly between the store's progress reports instead of stepping.
                    val p = state.progress?.let { target ->
                        androidx.compose.animation.core.animateFloatAsState(target, Moves.enter(), label = "download").value
                    }
                    val bar = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp)
                    if (p == null) LinearProgressIndicator(bar, color = accent) else LinearProgressIndicator(progress = { p }, modifier = bar, color = accent)
                }
                StoreUpdate.State.Ready -> {
                    Text("Ready to finish", style = MaterialTheme.typography.titleSmall)
                    Text("Takes a few seconds. You will come back to Today.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Button(onClick = onRestart) { Text("Restart now") }
                        TextButton(onClick = onRestartLater) { Text("Next time I open it", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                else -> {
                    Text("An update is ready", style = MaterialTheme.typography.titleSmall)
                    Text("Fixes and small improvements", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Button(onClick = onUpdate) { Text("Update") }
                        TextButton(onClick = onLater) { Text("Later", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
        if (state !is StoreUpdate.State.Downloading) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(4.dp).size(36.dp).clip(CircleShape)
                    .clickable(onClickLabel = if (state == StoreUpdate.State.Ready) "Finish next time" else "Hide until tomorrow") {
                        if (state == StoreUpdate.State.Ready) onRestartLater() else onLater()
                    },
                contentAlignment = Alignment.Center,
            ) { Text("✕", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
