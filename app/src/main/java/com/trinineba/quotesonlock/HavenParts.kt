package com.trinineba.quotesonlock

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Haven's own pieces: the four shortcuts under the greeting, the quiet "too much" card, the card for this part of the
 * day, the three rituals in one row, and the group titles. They sit over Haven's lake, so they stay light and few.
 */

/** Breathe, Sounds, Sleep and All tools: one tap each, without scrolling. */
@Composable
internal fun HavenShortcuts(onBreathe: () -> Unit, onSounds: () -> Unit, onSleep: () -> Unit, onAll: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        HavenShortcut(R.drawable.ic_air, "Breathe", onBreathe)
        HavenShortcut(R.drawable.ic_graphic_eq, "Sounds", onSounds)
        HavenShortcut(R.drawable.ic_bedtime, "Sleep", onSleep)
        HavenShortcut(R.drawable.ic_more_horiz, "All tools", onAll)
    }
}

@Composable
private fun HavenShortcut(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = label, role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(0.75.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** "It's too much right now": the most important thing in Haven, a quiet card with a ring that breathes. */
@Composable
internal fun HavenSosCard(onClick: () -> Unit) {
    SoftCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text("It's too much right now", fontFamily = BookSerif, fontSize = 23.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("One tap. Breathe with me.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BreathingRing()
        }
    }
}

/** A ring with a soft centre that grows and shrinks once a breath (still when animations are off). */
@Composable
private fun BreathingRing() {
    val accent = MaterialTheme.colorScheme.primary
    val still by Moves.still
    val grow = if (still) 0.5f else rememberInfiniteTransition(label = "sos-breath").animateFloat(
        0f, 1f, infiniteRepeatable(tween(5000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sos-breath",
    ).value
    Box(Modifier.size(44.dp).border(1.dp, accent.copy(alpha = 0.9f), CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(28.dp).graphicsLayer { val s = 0.45f + 0.4f * grow; scaleX = s; scaleY = s }.clip(CircleShape).background(accent.copy(alpha = 0.35f)))
    }
}

/** What this part of the day offers: Open the day, a midday pause, Close the day, or bed. */
internal class HourOffer(val title: String, val line: String, val tool: String)

internal fun hourOffer(part: HavenLake.Part): HourOffer = when (part) {
    HavenLake.Part.MORNING -> HourOffer("Open the day", "A line, three breaths, an intention", "ritual:morning")
    HavenLake.Part.AFTERNOON -> HourOffer("A midday pause", "A line, breaths, back to what matters", "ritual:midday")
    HavenLake.Part.EVENING -> HourOffer("Close the day", "A sound, a look back, an affirmation, sleep", "ritual:evening")
    HavenLake.Part.NIGHT -> HourOffer("Ready for bed?", "Wind down, a sleep session, sounds that fade", "sleephub")
}

@Composable
internal fun HavenHourCard(part: HavenLake.Part, offer: HourOffer = hourOffer(part), onOpen: (String) -> Unit) {
    SoftCard(onClick = { onOpen(offer.tool) }, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(part.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(offer.title, fontFamily = BookSerif, fontSize = 23.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(offer.line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_play_arrow), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

/** A group title on Haven: Practices, Tools, Keep. */
@Composable
internal fun HavenGroupTitle(text: String) {
    Text(text, fontFamily = BookSerif, fontSize = 27.sp, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 10.dp))
}

/** The three rituals side by side, the one for this part of the day outlined. */
@Composable
internal fun RitualTrio(part: HavenLake.Part, onOpen: (String) -> Unit) {
    val now = when (part) { HavenLake.Part.MORNING -> 0; HavenLake.Part.AFTERNOON -> 1; else -> 2 }
    val three = listOf(
        Triple(R.drawable.ic_sunny, "Open the day", "ritual:morning") to "Morning",
        Triple(R.drawable.ic_spa, "Midday pause", "ritual:midday") to "Midday",
        Triple(R.drawable.ic_bedtime, "Close the day", "ritual:evening") to "Evening",
    )
    @Composable fun card(i: Int, modifier: Modifier) {
        val (r, line) = three[i]
        val (icon, title, key) = r
        val ring = if (i == now) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier
        SoftCard(onClick = { onOpen(key) }, modifier = modifier.then(ring)) {
            Column(Modifier.padding(12.dp)) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    // Side by side, or with large text one under another.
    if (textRoom() < 250) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { three.indices.forEach { card(it, Modifier.fillMaxWidth()) } }
    else Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        three.indices.forEach { card(it, Modifier.weight(1f).fillMaxHeight().heightIn(min = 96.dp)) }
    }
}
