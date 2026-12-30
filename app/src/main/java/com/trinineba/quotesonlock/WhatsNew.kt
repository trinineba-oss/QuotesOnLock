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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A one-time "What's new" card on Today, after an update (the Play build only). It shows once per version: the first
 * open after a version that has notes here, with two or three lines and a way to the place they describe. Dismissing
 * it, by "Not now" or ✕, counts as seen. A fresh install never sees it, because it is new to all of this.
 *
 * The notes are keyed by build number (BuildConfig.VERSION_CODE). A build with no entry shows no card.
 */
object WhatsNew {
    class Notes(val build: Long, val lines: List<String>, val help: String)

    /** Add an entry in the release commit, with the build number CI gives it, and the lines from docs/whats-new.md. */
    val NOTES: List<Notes> = emptyList()

    private const val SEEN = "whats_new_seen_build"

    /** A big update is told once on a page of its own, with pictures (the first page of [WelcomeFlow] for someone who knows the app). Raise it for the next one. */
    private const val PAGE = 1
    private const val PAGE_SEEN = "whats_new_page"

    /** Someone who used the app before this update and has not been told about it. New people get the welcome instead. */
    fun pageDue(prefs: QuotePrefs): Boolean = prefs.welcomeDone && prefs.raw.getInt(PAGE_SEEN, 0) < PAGE

    fun markPage(prefs: QuotePrefs) = prefs.raw.edit().putInt(PAGE_SEEN, PAGE).apply()

    /** The newest notes up to this [build] that came after the build last [seen]: someone who skips a build still hears of it. */
    fun notesFor(build: Long, seen: Long, notes: List<Notes> = NOTES): Notes? = notes.filter { it.build in seen + 1..build }.maxByOrNull { it.build }

    /**
     * The build the person last saw the card for. A person who has used the app before, but never saw this card,
     * counts as having seen nothing; a fresh install counts as having seen the build it installed.
     */
    fun seenBuild(stored: Long?, welcomeDone: Boolean, current: Long): Long = stored ?: if (welcomeDone) 0L else current

    fun seen(prefs: QuotePrefs): Long? = prefs.raw.getLong(SEEN, -1L).takeIf { it >= 0L }

    fun markSeen(prefs: QuotePrefs, build: Long) {
        prefs.raw.edit().putLong(SEEN, build).apply()
    }
}

/** The What's new card: a line or two of what changed, and "Show me" to see it. */
@Composable
fun WhatsNewCard(notes: WhatsNew.Notes, onShow: () -> Unit, onDismiss: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest).background(accent.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.45f), shape),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("New", style = MaterialTheme.typography.labelSmall, color = accent)
            Text(notes.lines.firstOrNull().orEmpty(), style = MaterialTheme.typography.titleSmall)
            notes.lines.drop(1).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Button(onClick = onShow) { Text("Show me") }
                TextButton(onClick = onDismiss) { Text("Not now", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(4.dp).size(36.dp).clip(CircleShape).clickable(onClickLabel = "Hide What's new", onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) { Text("✕", modifier = Modifier.says("Hide What's new"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
