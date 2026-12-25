package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

/** Van Gogh's visits: rare, once a day at most, clear of the quote and the tab bar, and gone without a trace. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class VincentVisitsTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val themes = AppTheme.entries.filter { VincentVisits.calls(it) }

    /** A die that always brings him. */
    private val lucky = object : Random() { override fun nextBits(bitCount: Int) = 0 }

    @Test fun aboutOneNewQuoteInTwelve() {
        val prefs = QuotePrefs(context)
        val random = Random(7)
        val visits = (1..6000).count { VincentVisits.chance(prefs, "quote $it", today = it.toLong(), random = random) }
        assertTrue("$visits", visits in 400..600)
    }

    @Test fun onceADayAndOneChanceAQuote() {
        val prefs = QuotePrefs(context)
        assertTrue(VincentVisits.chance(prefs, "a", 100L, lucky))
        assertFalse(VincentVisits.chance(prefs, "b", 100L, lucky))
        assertFalse("the same quote on another screen", VincentVisits.chance(prefs, "a", 101L, lucky))
        assertTrue(VincentVisits.chance(prefs, "c", 101L, lucky))
    }

    @Test fun theSwitchKeepsHimAway() {
        val prefs = QuotePrefs(context)
        prefs.vincentVisits = false
        assertFalse(VincentVisits.chance(prefs, "a", 100L, lucky))
        assertEquals("his day isn't used up", 0L, prefs.vincentDay)
    }

    @Test fun hePicksASpotClearOfTheQuote() {
        assertEquals(0f, VincentVisits.room(AppTheme.STARRY, 0.48f, 0.68f))
        assertNull(VincentVisits.room(AppTheme.STARRY, 0.7f, 0.9f))
        assertNull(VincentVisits.room(AppTheme.CLOUDS, 0.6f, 0.75f))
        // the sunflowers' quote sits low, so he comes up higher
        val up = VincentVisits.room(AppTheme.P_SUNFLOWERS, 0.74f, 0.92f)
        assertNotNull(up)
        assertTrue(up!! > 0f)
        assertNull(VincentVisits.room(AppTheme.P_SUNFLOWERS, 0.4f, 0.9f))
    }

    @Test fun notInTheAppsStarryNight() {
        assertTrue(VincentVisits.calls(AppTheme.STARRY))
        assertFalse(VincentVisits.calls(AppTheme.STARRY, app = true))
        assertEquals(4, themes.size)
    }

    /** What a visit adds to an empty screen at [t] seconds: the lowest and highest rows it touches, or null. */
    private fun rows(theme: AppTheme, t: Float): IntRange? {
        val w = 270
        val h = 585
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        VincentVisits.draw(context, theme, Canvas(bmp), w.toFloat(), h.toFloat(), t)
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        bmp.recycle()
        val used = px.indices.filter { (px[it] ushr 24) > 8 }.map { it / w }
        return if (used.isEmpty()) null else used.min()..used.max()
    }

    @Test fun heComesAndLeavesNothingBehind() = themes.forEach { theme ->
        assertNull("${theme.name} starts empty", rows(theme, 0.05f))
        assertNotNull("${theme.name} has him", rows(theme, 4.5f))
        assertNull("${theme.name} ends empty", rows(theme, 8.99f))
    }

    @Test fun heKeepsAboveTheTabBar() = themes.filter { it != AppTheme.P_SUNFLOWERS }.forEach { theme ->
        // (The sunflowers' own leaves come forward down there, but only leaves.)
        for (t in listOf(1f, 3f, 4.5f, 6.5f, 7.9f)) rows(theme, t)?.let { r ->
            assertTrue("${theme.name} at $t reaches ${r.last}", r.last <= 585 * 2010 / 2340)
        }
    }

    /** Opt-in: every visit over its picture, as frames in app/build/vincent/. Run with VINCENT_FRAMES=1. */
    @Test fun frames() {
        assumeTrue(System.getenv("VINCENT_FRAMES") != null)
        val w = 540
        val h = 1170
        val out = File("build/vincent").apply { mkdirs() }
        CalmArt.attach(context)
        for (theme in themes) for (up in listOf(0f, 400f)) {
            if (up > 0f && VincentVisits.room(theme, 0.74f, 0.92f) == null) continue
            for (t in (System.getenv("VINCENT_TIMES") ?: "0.9,1.5,2.5,3.3,4.8,6.6,7.95").split(',').map { it.trim().toFloat() }) {
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                if (theme == AppTheme.STARRY) {
                    val b = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.starry_night)
                    val s = h / b.height.toFloat()
                    val left = (w - b.width * s) / 2f
                    c.drawBitmap(b, null, android.graphics.RectF(left, 0f, left + b.width * s, h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
                } else {
                    CalmArt.draw(theme, c, w.toFloat(), h.toFloat(), 20f + t, w / 411f)
                }
                VincentVisits.draw(context, theme, c, w.toFloat(), h.toFloat(), t, up)
                val d = w / 411f
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.RED; style = Paint.Style.STROKE; strokeWidth = 1.5f * d }
                c.drawRoundRect(14f * d, h - 100f * d, w - 14f * d, h - 34f * d, 33f * d, 33f * d, bar)
                FileOutputStream(File(out, "${theme.name}-${up.toInt()}-$t.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
            }
        }
    }
}
