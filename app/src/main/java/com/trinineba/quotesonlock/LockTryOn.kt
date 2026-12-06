package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.TimeUnit

/**
 * Try a theme on your own lock screen before choosing it. The theme goes on the real lock-screen card (and the
 * live wallpaper, if it is set) for a few minutes; lock the phone to see it over your own wallpaper, then keep it
 * or go back. If nothing is chosen, it goes back by itself, so a try-on never changes anything for good.
 */
object LockTryOn {
    const val MINUTES = 10L
    private const val WORK_NAME = "lock-try-on-end"

    private val state = MutableStateFlow<AppTheme?>(null)

    /** The theme being tried on, or null. */
    val trying: StateFlow<AppTheme?> get() = state

    /** Reads a stored try-on, ending one whose time is up. Call when the app opens. */
    fun refresh(context: Context) {
        val prefs = QuotePrefs(context)
        state.value = when {
            prefs.lockTryOnPrevious == null -> null
            prefs.lockTryOnUntil <= System.currentTimeMillis() -> { goBack(context); null }
            else -> prefs.lockTheme
        }
    }

    fun start(context: Context, theme: AppTheme) {
        val app = context.applicationContext
        val prefs = QuotePrefs(app)
        // A second try-on keeps the first one's starting point, so "Go back" always returns to what was chosen.
        if (prefs.lockTryOnPrevious == null) prefs.lockTryOnPrevious = prefs.lockTheme?.key.orEmpty()
        prefs.lockTryOnUntil = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(MINUTES)
        prefs.lockTheme = theme
        state.value = theme
        showCard(app, prefs)
        val request = OneTimeWorkRequestBuilder<LockTryOnEndWorker>().setInitialDelay(MINUTES, TimeUnit.MINUTES).build()
        WorkManager.getInstance(app).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    /** Keeps the theme on the lock screen. */
    fun keep(context: Context) {
        val app = context.applicationContext
        finish(app)
        if (!QuotePrefs(app).enabled) QuoteNotifier.cancel(app)
    }

    /** Puts back the lock theme from before the try-on. */
    fun goBack(context: Context) {
        val app = context.applicationContext
        val prefs = QuotePrefs(app)
        val previous = prefs.lockTryOnPrevious ?: return
        prefs.lockTheme = previous.ifEmpty { null }?.let { AppTheme.fromKey(it) }
        finish(app)
        if (prefs.enabled) showCard(app, prefs) else QuoteNotifier.cancel(app)
    }

    private fun finish(app: Context) {
        val prefs = QuotePrefs(app)
        prefs.lockTryOnPrevious = null
        prefs.lockTryOnUntil = 0L
        state.value = null
        WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME)
    }

    /** The card is shown even if it is switched off, so the try-on can be seen; going back hides it again. */
    private fun showCard(app: Context, prefs: QuotePrefs) {
        val repo = QuoteRepository(app, prefs)
        (repo.current() ?: repo.advance())?.let { QuoteNotifier.show(app, it) }
    }
}

class LockTryOnEndWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        LockTryOn.goBack(applicationContext)
        return Result.success()
    }
}

/** Shown at the top of Appearance while a theme is being tried on the lock screen. */
@Composable
fun LockTryOnBanner(onChanged: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val trying by LockTryOn.trying.collectAsState()
    val theme = trying ?: return
    var left by remember { mutableLongStateOf(0L) }
    LaunchedEffect(theme) {
        while (true) {
            left = (QuotePrefs(context).lockTryOnUntil - System.currentTimeMillis()).coerceAtLeast(0L)
            if (left == 0L) { LockTryOn.refresh(context); onChanged(); break }
            delay(1000)
        }
    }
    val minutes = ((left + 59_999) / 60_000).coerceAtLeast(1)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Trying ${theme.label} on your lock screen", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(
            "Press the power button, then wake the phone to see it over your own wallpaper. " +
                "It goes back by itself in $minutes ${if (minutes == 1L) "minute" else "minutes"} unless you keep it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        var passOpen by remember { mutableStateOf(false) }
        if (passOpen) SeasonsPassSheet(onDismiss = { passOpen = false }, onTryOn = { LockTryOn.start(context, it); passOpen = false })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // A seasonal theme can be tried by anyone; keeping it needs the pass.
            if (Seasons.isLocked(context, theme)) Button(onClick = { passOpen = true }) { Text("Keep it with the pass") }
            else Button(onClick = { LockTryOn.keep(context); onChanged() }) { Text("Keep it") }
            OutlinedButton(onClick = { LockTryOn.goBack(context); onChanged() }) { Text("Go back") }
        }
    }
}
