package com.trinineba.quotesonlock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Something being written that hasn't been kept yet. Every letter is saved on the phone as it is typed, so going back,
 * a call or a flat battery doesn't cost a word: it is there when the page is opened again. [clear] once it has been kept.
 * With [hours], a draft older than that is let go (an evening's look back is no use the next week).
 */
class Draft(private val prefs: QuotePrefs, key: String, private val start: String = "", hours: Int = 0, now: Long = System.currentTimeMillis()) {
    private val key = "draft_$key"
    private var words by mutableStateOf(read(hours, now) ?: start)

    var text: String
        get() = words
        set(value) {
            words = value
            prefs.raw.edit().putString(key, if (value == start) null else "${System.currentTimeMillis()}\n$value").apply()
        }

    fun clear() { words = ""; prefs.raw.edit().putString(key, null).apply() }

    private fun read(hours: Int, now: Long): String? {
        val raw = prefs.raw.getString(key, null) ?: return null
        val at = raw.substringBefore('\n').toLongOrNull() ?: return null
        return raw.substringAfter('\n', "").takeIf { hours == 0 || now - at < hours * 3_600_000L }
    }
}

@Composable
fun rememberDraft(prefs: QuotePrefs, key: String, start: String = "", hours: Int = 0): Draft = remember(key) { Draft(prefs, key, start, hours) }
