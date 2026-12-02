package com.trinineba.quotesonlock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Asks for a rating once, at a good moment: when someone saves their fifth quote, or says a Solace tool helped, and
 * only after they have had the app for three days. Google decides whether its rating card actually appears (it limits
 * how often), and the person can always dismiss it. Only the Play build can ask; the GitHub build's [RatingAsk] does
 * nothing.
 */
object Rating {
    private const val DAYS = 3

    /** Remembers the first time the app was opened, so the three days can be counted. */
    fun noteFirstOpen(context: Context) {
        val prefs = QuotePrefs(context).raw
        if (!prefs.contains("first_open")) prefs.edit().putLong("first_open", System.currentTimeMillis()).apply()
    }

    /** Called at a good moment; asks at most once, ever. */
    fun goodMoment(context: Context) {
        val prefs = QuotePrefs(context).raw
        if (prefs.getBoolean("rating_asked", false)) return
        val since = prefs.getLong("first_open", System.currentTimeMillis())
        if (System.currentTimeMillis() - since < DAYS * 24L * 60 * 60 * 1000) return
        val activity = context.findActivity() ?: return
        prefs.edit().putBoolean("rating_asked", true).apply()
        RatingAsk.ask(activity)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
