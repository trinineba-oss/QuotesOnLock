package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Opt-in (READER_SHOT=1): opens the app on Today and saves a picture of the reader to app/build/reader-shot/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ReaderShotTest {
    @Test fun today() {
        assumeTrue(System.getenv("READER_SHOT") != null)
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor()).build())
        val prefs = QuotePrefs(context)
        prefs.welcomeDone = System.getenv("READER_WELCOME") == null
        prefs.theme = AppTheme.P_TETONS
        prefs.animateBackground = false
        prefs.homeHintSince = System.currentTimeMillis()
        prefs.updateCheck = false
        prefs.calmStill = true
        prefs.revealMode = "off"
        prefs.currentText = "Our strength grows out of our weakness."
        prefs.currentAuthor = "Ralph Waldo Emerson, Essays: First Series"
        prefs.raw.edit().putString("reader_backdrop", System.getenv("READER_BACKDROP") ?: "theme").putBoolean("start_seen", System.getenv("READER_FRESH") == null).putBoolean("ritual_on_today", false).putString("reader_thread", System.getenv("READER_THREAD") ?: "all").apply()
        // READER_FONT=2 draws with the phone's text size turned up, to check large text.
        System.getenv("READER_FONT")?.toFloatOrNull()?.let { org.robolectric.RuntimeEnvironment.setFontScale(it) }
        // READER_DAY=2027-06-20 draws Today as if it were that day (for the occasion pill).
        OccasionDay.override = System.getenv("READER_DAY")?.let { java.time.LocalDate.parse(it) }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200)) }
        val looper = shadowOf(Looper.getMainLooper())
        fun idle(ms: Long = 1500) { repeat((ms / 100).toInt()) { looper.idleFor(java.time.Duration.ofMillis(100)) } }
        val out = File("build/reader-shot").apply { mkdirs() }
        val name = System.getenv("READER_NAME") ?: "today"
        fun shot(file: String) {
            // Every window on screen (the activity, then any sheet or dialog above it), drawn in order.
            val g = Class.forName("android.view.WindowManagerGlobal")
            val inst = g.getMethod("getInstance").invoke(null)
            val f = g.getDeclaredField("mViews").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val views = (f.get(inst) as List<android.view.View>).toList()
            val root = activity.window.decorView
            val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            views.forEach { v -> if (v.width > 0) v.draw(c) }
            FileOutputStream(File(out, "$file.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        fun touch(action: Int, x: Float, y: Float, target: android.view.View, t: Long) {
            val e = android.view.MotionEvent.obtain(0, t, action, x, y, 0)
            target.dispatchTouchEvent(e); e.recycle()
        }
        shot(name)
        // READER_CARD="Maya": also save the picture "Send to someone" makes, with that name above the quote.
        System.getenv("READER_CARD")?.let { who ->
            val q = Quote("Illness is a long lane, but I see you at the end of it, and shall mend my pace as well as possible.", "John Keats, Letter to Fanny Brawne, 1820")
            FileOutputStream(File(out, "$name-card.png")).use { QuoteShare.render(context, q, prefs, forName = who).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // READER_TAPS="x,y;x,y" (dp): taps in order, a picture after each ("up" scrolls the screen up instead).
        System.getenv("READER_TAPS")?.split(';')?.forEachIndexed { i, step ->
            val root = activity.window.decorView
            val d = root.width / 411f
            if (step == "up") {
                var t = 5000L + i * 1000
                touch(android.view.MotionEvent.ACTION_DOWN, 200 * d, 760 * d, root, t)
                for (k in 1..30) { t += 16; touch(android.view.MotionEvent.ACTION_MOVE, 200 * d, (760 - k * 18) * d, root, t); looper.idleFor(java.time.Duration.ofMillis(16)) }
                touch(android.view.MotionEvent.ACTION_UP, 200 * d, 220 * d, root, t + 16)
            } else {
                val (x, y) = step.split(',').map { it.trim().toFloat() * d }
                touch(android.view.MotionEvent.ACTION_DOWN, x, y, root, 5000L + i * 1000)
                touch(android.view.MotionEvent.ACTION_UP, x, y, root, 5050L + i * 1000)
            }
            idle(2000)
            shot("$name-$i")
        }
        if (System.getenv("READER_OPEN") != null) {
            val root = activity.window.decorView
            val d = root.width / 411f
            touch(android.view.MotionEvent.ACTION_DOWN, 120 * d, 360 * d, root, 0)
            touch(android.view.MotionEvent.ACTION_UP, 120 * d, 360 * d, root, 50)
            idle(2500)
            shot("$name-page")
            val g = Class.forName("android.view.WindowManagerGlobal")
            val inst = g.getMethod("getInstance").invoke(null)
            val f = g.getDeclaredField("mViews").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val sheet = (f.get(inst) as List<android.view.View>).last()
            for (round in 1..3) {
                var t = 1000L * round
                touch(android.view.MotionEvent.ACTION_DOWN, 200 * d, 780 * d, sheet, t)
                for (i in 1..30) { t += 16; touch(android.view.MotionEvent.ACTION_MOVE, 200 * d, (780 - i * 20) * d, sheet, t); looper.idleFor(java.time.Duration.ofMillis(16)) }
                touch(android.view.MotionEvent.ACTION_UP, 200 * d, 180 * d, sheet, t + 16)
                idle(1500)
                shot("$name-page$round")
            }
        }
    }
}
