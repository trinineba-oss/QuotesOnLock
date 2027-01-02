package com.trinineba.quotesonlock

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * The morning picture: a new one each day for the lock screen, with the day's line painted into it. No card and no
 * box: the words stand in the picture, in the quietest part of it, over a soft shade of the picture's own colour.
 *
 * It takes the place of the lock screen's wallpaper; the home screen keeps its own. If the person puts up another
 * wallpaper themselves, the pictures stop: theirs is never painted over.
 */
object DailyPicture {
    /** Longer lines than this stay in the app: a lock screen is read at a glance. */
    const val LONGEST = 150

    /** The middle of the words, as a fraction of the height. Phones with a tall two-line clock need them [low]er. */
    fun spot(theme: AppTheme, low: Boolean): Float {
        val s = when (theme) {
            AppTheme.HAVEN -> .575f
            else -> WallpaperPlace.quoteSpot(theme)
        }
        return if (low) max(s, .60f) else s
    }

    /** No quiet place for words, or words of their own. */
    private val BUSY = setOf(
        AppTheme.CLASSIC, AppTheme.BLACK, AppTheme.BOOKSHOP, AppTheme.BUTTERFLY, AppTheme.PINKFLIES, AppTheme.MANUSCRIPT, AppTheme.TERMINAL,
        AppTheme.L_BAR, AppTheme.L_KISS, AppTheme.RABBIT_HOLE, AppTheme.RAIN, AppTheme.RISO, AppTheme.STUDY, AppTheme.CYANOTYPE,
    )

    /** Whether [theme] has a quiet place for words between the clock and the buttons, and none of its own already. */
    fun suits(theme: AppTheme): Boolean = theme !in BUSY && !WallpaperPlace.hasWords(theme) && spot(theme, false) in .44f..(.74f)

    fun darkInk(theme: AppTheme): Boolean = theme == AppTheme.HAVEN || WallpaperPlace.darkClock(theme)

    /** The lake is always seen just after sunrise. */
    private const val DAWN = 7.2f

    fun render(context: Context, quote: Quote?, theme: AppTheme, prefs: QuotePrefs, w: Int, h: Int, spot: Float = spot(theme, false), inView: Boolean = false): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        // the rainy street as it is lit now
        HavenLake.posed(HavenLake.Pose(if (theme == AppTheme.RAIN) HavenLake.hourNow() else DAWN, if (prefs.calmEvey) 1f else 0f, 74f)) {
            // Deep space with what is in view there now, or its open sky
            if (inView && theme == AppTheme.SPACE) SpaceArt.now(context, c, prefs) else QuoteShare.scene(context, c, theme, prefs, apart = true)
            if (theme == AppTheme.EVEY) lowerMoon(b, c)
            WallpaperPlace.drawShade(c, w, h, theme)
            if (quote != null) words(context, c, quote, theme, spot)
        }
        return b
    }

    /** Evey's window is right behind the clock, so its moon hangs lower here, out from under the date. */
    private fun lowerMoon(b: Bitmap, c: Canvas) {
        val s = max(b.width / SW, b.height / SH); val ox = (b.width - SW * s) / 2f; val oy = (b.height - SH * s) / 2f
        // the pane with the moon becomes the empty pane beside it, seen in a mirror
        val x0 = (270f * s + ox).toInt(); val y0 = (300f * s + oy).toInt(); val w = (263f * s).toInt(); val h = (281f * s).toInt()
        if (x0 < 0 || y0 < 0 || w < 2 || x0 + w > b.width) return
        val pane = Bitmap.createBitmap(b, x0, y0, w, h)
        c.save(); c.translate(ox, oy); c.scale(s, s)
        c.save(); c.translate(1080f, 0f); c.scale(-1f, 1f)
        c.drawBitmap(pane, null, android.graphics.RectF((x0 - ox) / s, (y0 - oy) / s, (x0 + w - ox) / s, (y0 + h - oy) / s), Paint(Paint.FILTER_BITMAP_FLAG))
        c.restore()
        pane.recycle()
        val x = 704f; val y = 672f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(x, y, 92f, 0x30FFF0D0, 0x00FFF0D0, Shader.TileMode.CLAMP); c.drawCircle(x, y, 92f, p); p.shader = null
        val moon = Path().apply { addCircle(x, y, 33f, Path.Direction.CW) }
        moon.op(Path().apply { addCircle(x + 19f, y - 11f, 32f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        p.color = 0xFFFFF1D0.toInt(); c.drawPath(moon, p)
        c.restore()
    }

    /** Writes [quote] on the picture, centred on [spot]. */
    @android.annotation.SuppressLint("WrongConstant") // the balanced line breaks: the same number in every Android version
    fun words(context: Context, c: Canvas, quote: Quote, theme: AppTheme, spot: Float) {
        QuoteTypefaces.init(context)
        val w = c.width.toFloat(); val h = c.height.toFloat(); val d = min(w / 411f, h / 760f)
        val dark = darkInk(theme)
        val lake = theme == AppTheme.HAVEN
        val ink = if (lake && dark) 0xFF25304A.toInt() else theme.notificationText?.takeIf { dark } ?: 0xFFFFF9EF.toInt()
        val shade = if (lake && dark) 0xF1EADF else if (theme.isLight && !dark) 0x14203A else (theme.cardColor ?: 0x101018) and 0xFFFFFF
        val width = min(w * .80f, 420f * d).toInt()
        fun lay(s: String, p: TextPaint, gap: Float) = StaticLayout.Builder.obtain(s, 0, s.length, p, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, gap).setIncludePad(false)
            .setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED).build()
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = QuoteTypefaces.of(QuoteFont.SERIF); color = ink
            if (!dark) setShadowLayer(5f * d, 0f, 1f * d, 0xB3000000.toInt())
        }
        val text = quote.text.replace("\\n", "\n")
        var size = when { text.length <= 50 -> 36f; text.length <= 85 -> 32f; text.length <= 120 -> 28f; else -> 25f }
        p.textSize = size * d
        var q = lay(text, p, 1.02f)
        val most = if (text.length > LONGEST) .36f else .27f
        while (q.height > h * most && size > (if (text.length > LONGEST) 15f else 18f)) { size *= .94f; p.textSize = size * d; q = lay(text, p, 1.02f) }
        val by = quote.author?.substringBefore(',')?.trim()?.let { lay(it, TextPaint(p).apply { textSize = 19f * d }, 1f) }
        val gap = 14f * d
        val tall = q.height + (by?.let { it.height + gap } ?: 0f)
        val top = h * spot - tall / 2f
        // the shade: strongest behind the words, gone well before the edges of the picture's subject
        val rx = w * .66f; val ry = tall / 2f + 78f * d; val a = if (lake) .62f else if (dark) .84f else .58f
        c.save(); c.translate(w / 2f, h * spot); c.scale(1f, ry / rx)
        c.drawCircle(0f, 0f, rx, Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            fun tone(f: Float) = ((a * f * 255).toInt() shl 24) or shade
            shader = RadialGradient(0f, 0f, rx, intArrayOf(tone(1f), tone(.86f), tone(.42f), tone(.1f), tone(0f)), floatArrayOf(0f, .35f, .66f, .87f, 1f), Shader.TileMode.CLAMP)
        })
        c.restore()
        c.save(); c.translate((w - width) / 2f, top); q.draw(c)
        by?.let { c.translate(0f, q.height + gap); it.draw(c) }
        c.restore()
    }

    // ---- which picture, and which line ----

    /** The pictures that can come up. */
    val pictures: List<AppTheme> by lazy { AppTheme.entries.filter { suits(it) } }

    /** Words that make a line too dark to wake up to, and openings that show it was cut from the middle of something. */
    private val DARK = Regex("\\b(kill|murder|execut|depress|psycho|butcher|suicid|despair|tortur|corpse|blood|hell|hate|rape|slave|whip|hang(ed|man)|disgust|wretch|misery|miserable|damn|god is dead)", RegexOption.IGNORE_CASE)
    private val MIDWAY = Regex("^(And|But|For|Or|Nor|Yea|Therefore|Thus|So|That)\\b|^\\p{Ll}")

    /** Whether [q] can stand alone on a lock screen all day: whole, short, surely its author's, and nothing heavy to wake up to. */
    fun fits(q: Quote): Boolean = !q.isIdea && !q.attributed && q.text.length in 18..LONGEST && q.text.count { it == '\n' } < 5 &&
        q.text.trimEnd('"', '\u201D', ')').lastOrNull()?.let { it in ".!?" } == true && Subject.DEATH.key !in q.subjects && Subject.SUFFERING.key !in q.subjects &&
        !MIDWAY.containsMatchIn(q.text) && !DARK.containsMatchIn(q.text)

    /** The next picture: all of them come round, in no set order, before any comes again. */
    fun nextPicture(seen: List<String>, last: AppTheme?, random: Random = Random): Pair<AppTheme, List<String>> {
        val fresh = pictures.filter { it.key !in seen && it != last }
        val pick = fresh.ifEmpty { pictures.filter { it != last } }.random(random)
        return pick to if (fresh.isEmpty()) listOf(pick.key) else seen + pick.key
    }

    // ---- on, off, and each morning ----

    enum class State {
        OFF, ON,
        /** It was on, and the person has since chosen another wallpaper. */
        REPLACED,
        /** The phone wouldn't let the app change the lock screen. */
        REFUSED,
    }

    private const val STATE = "picture_state"
    private const val DAY = "picture_day"
    private const val THEME = "picture_theme"
    private const val TEXT = "picture_text"
    private const val AUTHOR = "picture_author"
    private const val SEEN = "picture_seen"
    private const val WALLPAPER = "picture_wallpaper"
    private const val LOW = "picture_low"
    private const val WORK = "morning-picture"

    /** The hour the day turns over: late enough for night owls, early enough for early risers. */
    const val HOUR = 4

    private val now = MutableStateFlow(State.OFF)
    val state: StateFlow<State> get() = now

    /** Goes up whenever another picture is put up, for screens that show it. */
    val changes = MutableStateFlow(0)

    fun stored(prefs: QuotePrefs): State = State.entries.firstOrNull { it.name == prefs.raw.getString(STATE, null) } ?: State.OFF
    fun on(prefs: QuotePrefs): Boolean = stored(prefs) == State.ON
    fun load(prefs: QuotePrefs) { now.value = stored(prefs) }
    private fun set(prefs: QuotePrefs, s: State) { prefs.raw.edit().putString(STATE, s.name).apply(); now.value = s }

    fun low(prefs: QuotePrefs): Boolean = prefs.raw.getBoolean(LOW, false)

    /** Today's picture and line, if there are any. */
    fun today(prefs: QuotePrefs): Pair<AppTheme, Quote>? {
        val t = prefs.raw.getString(TEXT, null) ?: return null
        return AppTheme.fromKey(prefs.raw.getString(THEME, null)) to Quote(t, prefs.raw.getString(AUTHOR, null))
    }

    /** Which day it is, with the small hours counted to the day before. */
    fun day(at: Calendar = Calendar.getInstance()): String {
        val c = (at.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, -HOUR) }
        return "%04d-%02d-%02d".format(java.util.Locale.ROOT, c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    /** Puts [quote] on [theme]'s picture on the lock screen, today, and a new one each morning after. Not on the main thread. */
    fun turnOn(context: Context, theme: AppTheme? = null, quote: Quote? = null): Boolean {
        val app = context.applicationContext; val prefs = QuotePrefs(app)
        val done = if (theme != null && quote != null) put(app, prefs, theme, quote) else fresh(app, prefs)
        set(prefs, if (done) State.ON else State.REFUSED)
        schedule(app)
        return done
    }

    /** Takes the picture down; the lock screen then shows the home screen's wallpaper. One the person put up stays. */
    fun turnOff(context: Context) {
        val app = context.applicationContext; val prefs = QuotePrefs(app)
        if (stored(prefs) == State.ON && !replaced(app, prefs)) runCatching { WallpaperManager.getInstance(app).clear(WallpaperManager.FLAG_LOCK) }
        set(prefs, State.OFF)
        schedule(app)
    }

    /**
     * Puts [quote] on [theme]'s picture on the lock screen because the person asked for it on Today. With the morning
     * picture on it is simply today's picture, and tomorrow's follows; otherwise it stays until they change it.
     */
    fun putNow(context: Context, theme: AppTheme, quote: Quote): Boolean {
        val app = context.applicationContext; val prefs = QuotePrefs(app)
        return put(app, prefs, theme, quote, inView = true)
    }

    /** Another picture and line for today. */
    fun another(context: Context): Boolean {
        val app = context.applicationContext; val prefs = QuotePrefs(app)
        return on(prefs) && fresh(app, prefs)
    }

    /** Moves the words up or down, on the same picture. */
    fun setLow(context: Context, low: Boolean) {
        val app = context.applicationContext; val prefs = QuotePrefs(app)
        prefs.raw.edit().putBoolean(LOW, low).apply()
        if (on(prefs) && !replaced(app, prefs)) today(prefs)?.let { (t, q) -> put(app, prefs, t, q) }
    }

    /** A new picture if a new day has begun. Safe to call often; not on the main thread. */
    @Synchronized
    fun morning(context: Context) {
        val app = context.applicationContext; val prefs = QuotePrefs(app)
        if (!on(prefs)) return
        if (replaced(app, prefs)) { set(prefs, State.REPLACED); return }
        if (Pause.active(app) || prefs.raw.getString(DAY, null) == day()) return
        fresh(app, prefs)
    }

    /** Whether the wallpaper on the lock screen is no longer the one put there. Unknown counts as no. */
    private fun replaced(app: Context, prefs: QuotePrefs): Boolean {
        val ours = prefs.raw.getInt(WALLPAPER, 0)
        return ours > 0 && idOnLock(app)?.let { it != ours } == true
    }

    /** Overridden in tests, where there is no phone to ask. */
    internal var idForTest: (() -> Int)? = null
    private fun idOnLock(app: Context): Int? =
        idForTest?.invoke() ?: runCatching { WallpaperManager.getInstance(app).getWallpaperId(WallpaperManager.FLAG_LOCK) }.getOrNull()

    private fun fresh(app: Context, prefs: QuotePrefs): Boolean {
        val repo = QuoteRepository(app, prefs)
        val all = repo.pool().filter { fits(it) }.ifEmpty { repo.bundled().filter { fits(it) } }
        val pick = QuoteData.next(all, Wish.lean(all, Wish.of(prefs)), prefs.seen, prefs.currentText, prefs.currentAuthor, prefs.allowRepeats) ?: return false
        val (theme, seen) = nextPicture(prefs.raw.getString(SEEN, null)?.split(',').orEmpty(), today(prefs)?.first)
        if (!put(app, prefs, theme, pick.quote)) return false
        prefs.seen = pick.seen
        prefs.raw.edit().putString(SEEN, seen.joinToString(",")).apply()
        return true
    }

    @Synchronized
    private fun put(app: Context, prefs: QuotePrefs, theme: AppTheme, quote: Quote, inView: Boolean = false): Boolean = runCatching {
        val wm = WallpaperManager.getInstance(app)
        if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) return false
        val (w, h) = screen(app)
        val b = render(app, quote, theme, prefs, w, h, spot(theme, low(prefs)), inView)
        val id = try { wm.setBitmap(b, null, true, WallpaperManager.FLAG_LOCK) } finally { b.recycle() }
        if (id == 0) return false
        // Remembered only if the phone reports it back, so a phone that keeps no count never looks as if it had been changed.
        val kept = if (idOnLock(app) == id) id else 0
        prefs.raw.edit().putInt(WALLPAPER, kept).putString(DAY, day()).putString(THEME, theme.key).putString(TEXT, quote.text).putString(AUTHOR, quote.author).apply()
        // Today shows the same line, unless the card is keeping its own time.
        if (!prefs.enabled) QuoteRepository(app, prefs).show(quote)
        changes.value++
        true
    }.getOrDefault(false)

    /** The phone's screen, upright. */
    @Suppress("DEPRECATION")
    internal fun screen(app: Context): Pair<Int, Int> {
        val m = android.util.DisplayMetrics()
        app.getSystemService(android.hardware.display.DisplayManager::class.java).getDisplay(android.view.Display.DEFAULT_DISPLAY).getRealMetrics(m)
        return min(m.widthPixels, m.heightPixels) to max(m.widthPixels, m.heightPixels)
    }

    // ---- waking up for it ----

    /** The next [HOUR] o'clock. */
    fun nextMorning(at: Calendar = Calendar.getInstance()): Long = at.timeInMillis + DailyQuote.millisUntil(HOUR, 0, at)

    /**
     * Arranges the next change, or cancels it when switched off. An alarm, because it comes even while the phone lies still
     * all night; and a job a little later, which outlives a restart, in case the alarm was lost. Safe to call often.
     */
    fun schedule(context: Context) {
        val app = context.applicationContext
        val alarm = PendingIntent.getBroadcast(app, 31, Intent(app, MorningPictureReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val alarms = app.getSystemService(AlarmManager::class.java)
        val work = WorkManager.getInstance(app)
        if (!on(QuotePrefs(app))) { alarms.cancel(alarm); work.cancelUniqueWork(WORK); return }
        val at = nextMorning()
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
        work.enqueueUniqueWork(
            WORK, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<MorningPictureWorker>().setInitialDelay(at - System.currentTimeMillis() + 10 * 60_000L, TimeUnit.MILLISECONDS).build(),
        )
    }
}

class MorningPictureReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val going = goAsync()
        Thread {
            try { DailyPicture.morning(context); DailyPicture.schedule(context) } finally { going.finish() }
        }.start()
    }
}

class MorningPictureWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        DailyPicture.morning(applicationContext)
        DailyPicture.schedule(applicationContext)
        return Result.success()
    }
}
