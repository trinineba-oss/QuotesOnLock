package com.trinineba.quotesonlock

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object QuoteNotifier {
    private const val CHANNEL_ID = "quote"
    private const val NOTIFICATION_ID = 1

    @SuppressLint("MissingPermission") // guarded by areNotificationsEnabled()
    fun show(context: Context, quote: Quote) {
        val appContext = context.applicationContext
        // While paused the lock-screen quote steps aside; Resume (or the pause running out) brings it back.
        if (Pause.active(appContext)) { cancel(appContext); return }
        // A small step someone asked to see today takes the quote's place until it is done or sent back.
        if (SmallStep.onLock(QuotePrefs(appContext)) != null) { showStep(appContext); return }
        ensureChannel(appContext)
        val manager = NotificationManagerCompat.from(appContext)
        if (!manager.areNotificationsEnabled()) return

        val openApp = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val next = PendingIntent.getBroadcast(
            appContext,
            1,
            Intent(appContext, NextQuoteReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val previous = PendingIntent.getBroadcast(
            appContext,
            2,
            Intent(appContext, PreviousQuoteReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val pause = PendingIntent.getBroadcast(
            appContext,
            3,
            Intent(appContext, PauseQuoteReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val prefs = QuotePrefs(appContext)
        val style = prefs.style
        val lockTheme = prefs.lockTheme ?: prefs.theme
        // A soft-edged card needs a tintable layer-list, which RemoteViews can only tint on Android 12+.
        val featherDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) CardFit.feather(prefs.cardSoftness) else 0
        val card = CardFit.fit(appContext, quote.fullText(withByline = false), quote.byline, style, lockTheme.notificationFrame != null, featherDp)
        // A new quote starts at its first part; tapping moves on and wraps round.
        val key = quote.text.hashCode()
        if (prefs.cardPartKey != key) {
            prefs.cardPartKey = key
            prefs.cardPart = 0
        }
        val part = prefs.cardPart.mod(card.parts.size)
        val nextPart = PendingIntent.getBroadcast(
            appContext,
            4,
            Intent(appContext, NextPartReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_quote)
            .setContentTitle(quote.title ?: quote.author ?: appContext.getString(R.string.app_name))
            .setContentText(quote.text)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(quoteView(appContext, quote, style, lockTheme, card, part, nextPart, expanded = false))
            .setCustomBigContentView(quoteView(appContext, quote, style, lockTheme, card, part, nextPart, expanded = true))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        // Android shows three buttons at most: Previous, then Pause (or Read aloud, if chosen), then Next quote.
        val hasPrevious = QuoteRepository(appContext, prefs).hasPrevious()
        if (hasPrevious) {
            builder.addAction(0, appContext.getString(R.string.action_previous), previous)
        }
        if (prefs.notifRead) {
            val read = PendingIntent.getBroadcast(
                appContext,
                5,
                Intent(appContext, ReadQuoteReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.addAction(0, appContext.getString(R.string.action_read), read)
        }
        if (!prefs.notifRead || !hasPrevious) {
            builder.addAction(0, appContext.getString(R.string.action_pause), pause)
        }
        builder.addAction(0, appContext.getString(R.string.action_next), next)
        manager.notify(NOTIFICATION_ID, builder.build())
    }

    /** Today's small step in the quote's place, with "I did it" and "Show my quote". */
    @SuppressLint("MissingPermission") // guarded by areNotificationsEnabled()
    fun showStep(context: Context) {
        val app = context.applicationContext
        val prefs = QuotePrefs(app)
        val step = SmallStep.onLock(prefs) ?: return
        ensureChannel(app)
        val manager = NotificationManagerCompat.from(app)
        if (!manager.areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(
            app, 32,
            Intent(app, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TOOL, "smallstep").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun tap(code: Int, action: String) = PendingIntent.getBroadcast(
            app, code, Intent(app, SmallStepReceiver::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // Shown as it was written, without quotation marks.
        val words = Quote(step.sentence, "My small step today", explained = true)
        val style = prefs.style
        val theme = prefs.lockTheme ?: prefs.theme
        val feather = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) CardFit.feather(prefs.cardSoftness) else 0
        val card = CardFit.fit(app, words.text, words.byline, style, theme.notificationFrame != null, feather)
        val views = listOf(false, true).map { quoteView(app, words, style, theme, card, 0, open, expanded = it, sign = "") }
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_quote)
                .setContentTitle("My small step today")
                .setContentText(step.sentence)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(views[0])
                .setCustomBigContentView(views[1])
                .setContentIntent(open)
                .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(0, "I did it", tap(33, SmallStepReceiver.DID))
                .addAction(0, "Show my quote", tap(34, SmallStepReceiver.QUOTE))
                .build(),
        )
    }

    /** Custom layout so the user's font, size and color apply; the system still draws the background. */
    private fun quoteView(
        context: Context,
        quote: Quote,
        style: QuoteStyle,
        theme: AppTheme,
        card: CardLayout,
        part: Int,
        nextPart: PendingIntent,
        expanded: Boolean,
        sign: String = "\u2014 ",
    ): RemoteViews {
        val views = RemoteViews(context.packageName, style.font.layout)
        val text = quote.fullText(withByline = false)
        val author = quote.byline?.let { sign + it }

        if (expanded) {
            val parts = card.parts
            val last = part == parts.lastIndex
            // Long quotes come in parts: "…" marks where a part continues, and tapping shows the next.
            val shown = (if (part == 0) "" else "\u2026") + parts[part] + (if (last) "" else "\u2026")
            views.setTextViewText(R.id.quote_text, boldTitle(if (parts.size == 1) text else shown, quote.title, part == 0))
            views.setInt(R.id.quote_text, "setMaxLines", 60)
            val counter = "${part + 1}/${parts.size}"
            val authorLine = when {
                parts.size == 1 -> author
                !last -> "Tap for more  \u00B7  $counter \u203A"
                author != null -> "$counter  $author"
                else -> counter
            }
            if (authorLine != null) {
                views.setTextViewText(R.id.quote_author, authorLine)
                views.setViewVisibility(R.id.quote_author, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.quote_author, View.GONE)
            }
            if (parts.size > 1) views.setOnClickPendingIntent(R.id.quote_inner, nextPart)
        } else {
            // The collapsed area is short, so the author shares the text and the size is capped.
            val short = quote.title?.let { "$it: ${quote.shownText}" } ?: quote.shownText
            views.setTextViewText(R.id.quote_text, if (author != null && sign.isNotEmpty()) "$short $author" else short)
            views.setInt(R.id.quote_text, "setMaxLines", 2)
            views.setViewVisibility(R.id.quote_author, View.GONE)
        }

        // The expanded size is measured to fit the card (see CardFit).
        val sp = if (expanded) card.sp else minOf(style.size.sizeSp, 16f)
        views.setTextViewTextSize(R.id.quote_text, TypedValue.COMPLEX_UNIT_SP, sp)
        views.setTextViewTextSize(R.id.quote_author, TypedValue.COMPLEX_UNIT_SP, sp * 0.85f)
        // Themes frame the expanded quote in their own artwork. The collapsed view is too short for a
        // frame, so it keeps the system background (and the system text colour unless one is chosen).
        val framed = expanded && theme.notificationFrame != null
        if (framed) {
            val density = context.resources.displayMetrics.density
            // Outer view shows the artwork as a frame; the inner card is the theme colour at the
            // user's chosen opacity.
            views.setInt(R.id.quote_root, "setBackgroundResource", theme.notificationFrame!!)
            val frame = (card.frameDp * density).toInt()
            views.setViewPadding(R.id.quote_root, frame, frame, frame, frame)
            val opacity = QuotePrefs(context).cardOpacity
            val soft = when (card.featherDp) {
                8 -> R.drawable.notif_inner_soft1
                16 -> R.drawable.notif_inner_soft2
                28 -> R.drawable.notif_inner_soft3
                else -> null
            }
            val alpha = ((if (soft != null) CardFit.softTint(opacity) else opacity) * 255).toInt().coerceIn(0, 255)
            val tint = (alpha shl 24) or (theme.cardColor!! and 0x00FFFFFF)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setInt(R.id.quote_inner, "setBackgroundResource", soft ?: R.drawable.notif_inner)
                views.setColorStateList(R.id.quote_inner, "setBackgroundTintList", ColorStateList.valueOf(tint))
            } else {
                views.setInt(R.id.quote_inner, "setBackgroundColor", tint)
            }
            val h = (CardFit.innerH(card.featherDp) * density).toInt()
            val v = (CardFit.innerV(card.featherDp) * density).toInt()
            views.setViewPadding(R.id.quote_inner, h, v, h, v)
        }
        val textColor = style.color ?: if (framed) theme.notificationText else null
        val authorColor = style.color ?: if (framed) theme.notificationAuthor else null
        textColor?.let { views.setTextColor(R.id.quote_text, it) }
        authorColor?.let { views.setTextColor(R.id.quote_author, it) }
        return views
    }

    /** The idea's name in bold at the top of its first part. */
    private fun boldTitle(text: String, title: String?, first: Boolean): CharSequence {
        if (title == null || !first || !text.startsWith(title)) return text
        return android.text.SpannableString(text).apply {
            setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, title.length, 0)
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.channel_description)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
