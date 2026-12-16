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
        prefs.welcomeDone = true
        prefs.theme = AppTheme.P_TETONS
        prefs.animateBackground = false
        prefs.homeHintSince = System.currentTimeMillis()
        prefs.currentText = "Our strength grows out of our weakness."
        prefs.currentAuthor = "Ralph Waldo Emerson, Essays: First Series"
        prefs.raw.edit().putBoolean("ritual_on_today", false).putString("reader_thread", System.getenv("READER_THREAD") ?: "all").apply()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200)) }
        val root = activity.window.decorView
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        val out = File("build/reader-shot").apply { mkdirs() }
        FileOutputStream(File(out, (System.getenv("READER_NAME") ?: "today") + ".png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
