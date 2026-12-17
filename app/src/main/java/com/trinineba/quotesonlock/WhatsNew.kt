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

    fun notesFor(build: Long, notes: List<Notes> = NOTES): Notes? = notes.firstOrNull { it.build == build }

    /**
     * The build the person last saw the card for. A person who has used the app before, but never saw this card,
     * counts as having seen nothing; a fresh install counts as having seen the build it installed.
     */
    fun seenBuild(stored: Long?, welcomeDone: Boolean, current: Long): Long = stored ?: if (welcomeDone) 0L else current

    /** Show the card when this build has notes and the person has not dismissed them yet. */
    fun shows(current: Long, seen: Long, hasNotes: Boolean): Boolean = hasNotes && seen < current

    fun seen(prefs: QuotePrefs): Long? = prefs.raw.getLong(SEEN, -1L).takeIf { it >= 0L }

    fun markSeen(prefs: QuotePrefs, build: Long) {
        prefs.raw.edit().putLong(SEEN, build).apply()
    }
}
