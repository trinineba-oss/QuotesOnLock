package com.trinineba.quotesonlock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Pause Quotes on Lock: the lock-screen quote, its changing, the daily quote, the morning affirmation and the
 * worry-time reminder all step aside for a while. Nothing is lost: when the time is up everything comes back on
 * its own, with a fresh quote. Sounds already playing, the app itself and the wallpaper are not affected.
 */
object Pause {
    private const val KEY = "paused_until"
    private const val WORK_NAME = "pause-end"

    /** Paused with no end: only Resume brings it back. */
    const val FOREVER = Long.MAX_VALUE

    /** The hour "until tomorrow" ends. */
    const val MORNING_HOUR = 7

    private val state = MutableStateFlow(0L)

    /** When the pause ends (0 when not paused), for screens to follow. */
    val until: StateFlow<Long> get() = state

    /** Reads the stored pause, ending one whose time is already up. Call when the app opens. */
    fun refresh(context: Context): Long {
        val end = stored(context)
        state.value = if (end != 0L && end <= System.currentTimeMillis()) { resume(context); 0L } else end
        return state.value
    }

    private fun stored(context: Context): Long = QuotePrefs(context).raw.getLong(KEY, 0L)

    /** True while paused. A pause whose time is up counts as over, even before the resume work has run. */
    fun active(context: Context): Boolean = stored(context).let { it != 0L && it > System.currentTimeMillis() }

    /** The next [MORNING_HOUR]:00, today if it is still before then, otherwise tomorrow. */
    fun nextMorning(now: Calendar = Calendar.getInstance()): Long =
        (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, MORNING_HOUR); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

    /** Pauses until [end] (a time in milliseconds, or [FOREVER]). */
    fun pause(context: Context, end: Long) {
        val app = context.applicationContext
        QuotePrefs(app).raw.edit().putLong(KEY, end).apply()
        state.value = end
        QuoteNotifier.cancel(app)
        val work = WorkManager.getInstance(app)
        if (end == FOREVER) {
            work.cancelUniqueWork(WORK_NAME)
        } else {
            val request = OneTimeWorkRequestBuilder<PauseEndWorker>()
                .setInitialDelay((end - System.currentTimeMillis()).coerceAtLeast(0L), TimeUnit.MILLISECONDS)
                .build()
            work.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }

    /** Ends the pause now: the lock-screen quote comes back with a fresh one. */
    fun resume(context: Context) {
        val app = context.applicationContext
        val prefs = QuotePrefs(app)
        val was = prefs.raw.getLong(KEY, 0L)
        prefs.raw.edit().remove(KEY).apply()
        state.value = 0L
        WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME)
        if (was != 0L && prefs.enabled) {
            QuoteRepository(app, prefs).advance()?.let { QuoteNotifier.show(app, it) }
        }
    }

    /** "Paused until tomorrow", "Paused for an hour", for the row on Settings and the line on Today. */
    fun label(end: Long, now: Long = System.currentTimeMillis()): String {
        if (end == FOREVER) return "Paused until you turn it back on"
        val endCal = Calendar.getInstance().apply { timeInMillis = end }
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val sameDay = endCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) && endCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        return if (sameDay) "Paused until ${clock(end)}" else "Paused until tomorrow"
    }

    /** The time the pause ends, in the phone's own 12- or 24-hour style. */
    fun clock(end: Long): String = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(end))
}

/** Runs when a timed pause is up. */
class PauseEndWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        if (!Pause.active(applicationContext)) Pause.resume(applicationContext)
        return Result.success()
    }
}

/** "Pause" on the lock-screen quote: one tap, until tomorrow morning (a locked phone can't show a menu). */
class PauseQuoteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Pause.pause(context, Pause.nextMorning())
    }
}
