package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** The fields the wind moves: always stirring, never jumping, and the painting always reaching the edges of the screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SwayingFieldsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun watch(theme: AppTheme, w: Int, h: Int, from: Float, frames: Int, step: Float): List<Float> {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        var before = IntArray(0); var gaps = 0; val moved = ArrayList<Float>()
        for (i in 0 until frames) {
            b.eraseColor(Color.MAGENTA)
            assertTrue(LivingPaintArt.draw(context, theme, c, w.toFloat(), h.toFloat(), from + i * step))
            val now = IntArray(w * h).also { b.getPixels(it, 0, w, 0, 0, w, h) }
            fun bare(p: Int) = Color.red(p) > 90 && Color.blue(p) > 90 && Color.green(p) < 40
            for (y in 0 until h) { if (bare(now[y * w])) gaps++; if (bare(now[y * w + w - 1])) gaps++ }
            for (x in 0 until w) if (bare(now[(h - 1) * w + x])) gaps++
            if (i > 0) { var d = 0L; for (k in now.indices) d += abs((now[k] shr 8 and 255) - (before[k] shr 8 and 255)); moved += d.toFloat() / now.size }
            before = now
        }
        assertEquals("$theme at ${w}x$h", 0, gaps)
        return moved
    }

    /** Long enough for a gust to end and the next to begin, in each of them. */
    @Test fun theyStirAllTheTimeAndNeverJump() {
        for (theme in listOf(AppTheme.P_SUNFLOWERS, AppTheme.LAVENDER, AppTheme.L_MEADOW)) {
            val moved = watch(theme, 180, 390, 0f, 330, .1f)
            assertTrue("$theme still", moved.min() > .1f)
            assertTrue("$theme ${moved.max()} of ${moved.average()}", moved.max() < moved.average() * 2.2f)
        }
    }

    @Test fun thePaintingReachesTheEdgesOfAnyScreen() {
        for ((w, h) in listOf(480 to 800, 800 to 480, 600 to 620)) watch(AppTheme.P_SUNFLOWERS, w, h, 3f, 24, 1.7f)
    }
}
