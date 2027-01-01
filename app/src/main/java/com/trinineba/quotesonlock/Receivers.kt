package com.trinineba.quotesonlock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles the "Next quote" button on the notification and on the home-screen widget. */
class NextQuoteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = QuotePrefs(context)
        val quote = QuoteRepository(context, prefs).advance() ?: return
        if (prefs.enabled) QuoteNotifier.show(context, quote)
    }
}

/** The heart on the home-screen widget: saves or unsaves the current quote. */
class WidgetFavoriteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = QuoteRepository(context, QuotePrefs(context))
        repo.current()?.let { repo.toggleFavorite(it) }
    }
}

/** Handles the "Previous" button on the notification. */
class PreviousQuoteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = QuotePrefs(context)
        if (!prefs.enabled) return
        QuoteRepository(context, prefs).previous()?.let { QuoteNotifier.show(context, it) }
    }
}

/** Tapping a long quote on the lock-screen card shows its next part. */
class NextPartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = QuotePrefs(context)
        if (!prefs.enabled) return
        val quote = QuoteRepository(context, prefs).current() ?: return
        val key = quote.text.hashCode()
        prefs.cardPart = if (prefs.cardPartKey == key) prefs.cardPart + 1 else 1
        prefs.cardPartKey = key
        QuoteNotifier.show(context, quote)
    }
}

/** Handles the "Copy" button on the notification. */
class CopyQuoteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val quote = QuoteRepository(context, QuotePrefs(context)).current() ?: return
        QuoteClipboard.copy(context, quote)
    }
}

/** Notifications don't survive a reboot or an update of the app, so put the current quote back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        DailyQuote.schedule(context)
        Worries.schedule(context)
        Affirm.schedule(context)
        Rituals.schedule(context)
        SleepBetter.schedule(context)
        DailyPicture.schedule(context)
        val prefs = QuotePrefs(context)
        if (SmallStep.onLock(prefs) != null) { SmallStep.refresh(context); return }
        if (!prefs.enabled) return
        if (Pause.active(context)) return
        val repo = QuoteRepository(context, prefs)
        (repo.current() ?: repo.advance())?.let { QuoteNotifier.show(context, it) }
    }
}

/** "Read aloud" on the lock-screen card: reads the current quote with the phone's voice. */
class ReadQuoteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val quote = QuoteRepository(context, QuotePrefs(context)).current() ?: return
        QuoteVoice.toggle(context.applicationContext, quote)
    }
}
