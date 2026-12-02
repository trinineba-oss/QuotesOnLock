package com.trinineba.quotesonlock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Settings: one row like the others. Tapping Pause asks for how long; while paused it says until when, with Resume. */
@Composable
fun PauseRow() {
    val context = LocalContext.current
    val until by Pause.until.collectAsState()
    var choosing by remember { mutableStateOf(false) }
    val paused = until != 0L
    val accent = MaterialTheme.colorScheme.primary
    SoftCard(
        Modifier.fillMaxWidth().then(if (paused) Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)) else Modifier),
        onClick = if (paused) null else ({ choosing = true }),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_pause), contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(if (paused) Pause.label(until) else "Pause Quotes on Lock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        !paused -> "Quiet the lock-screen quote and reminders for a while"
                        until == Pause.FOREVER -> "Resume brings everything back"
                        else -> "Back at ${Pause.clock(until)} with a fresh quote"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (paused) {
                Button(onClick = { Pause.resume(context) }) { Text("Resume") }
            } else {
                OutlinedButton(onClick = { choosing = true }) { Text("Pause") }
            }
        }
    }
    if (choosing) PauseSheet { choosing = false }
}

/** How long to pause: three choices, shown only when asked for. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PauseSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }
    val hour = now + 60 * 60 * 1000L
    val morning = remember { Pause.nextMorning() }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Text("Pause for how long?", fontFamily = BookSerif, fontSize = 22.sp)
            Text(
                "The lock-screen quote and reminders step aside. Sounds keep playing, and nothing is lost.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            @Composable
            fun choice(label: String, note: String?, end: Long, last: Boolean = false) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .clickable { Pause.pause(context, end); onDismiss() }
                        .padding(vertical = 14.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            }
            choice("For 1 hour", "until " + Pause.clock(hour), hour)
            choice("Until tomorrow", Pause.clock(morning), morning)
            choice("Until I turn it back on", null, Pause.FOREVER, last = true)
        }
    }
}

/** Today, while paused: one small line under the title, with Resume. */
@Composable
fun TodayPauseLine(until: Long) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.4f), shape)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_pause), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Text(Pause.label(until), style = MaterialTheme.typography.labelLarge, color = accent)
        Button(
            onClick = { Pause.resume(context) },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
            modifier = Modifier.height(32.dp),
            colors = ButtonDefaults.buttonColors(),
        ) { Text("Resume", fontSize = 13.sp) }
    }
}
