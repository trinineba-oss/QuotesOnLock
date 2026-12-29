package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** On some screen sizes rounding made the temple's picture a hair too short, and a plain brown page was shown instead. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class TempleSizeTest {
    @Test fun theTempleIsDrawnOnEveryScreenSize() {
        CalmArt.attach(ApplicationProvider.getApplicationContext<Context>())
        for ((w, h) in listOf(1233 to 2673, 1080 to 2340, 1080 to 2400, 1440 to 3120)) {
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            CalmArt.draw(AppTheme.ZEN, Canvas(b), w.toFloat(), h.toFloat(), 3f, 3f)
            val colours = (1..200).map { b.getPixel(w * (it % 20 + 1) / 22, h * it / 202) }.toSet()
            assertTrue("$w x $h shows only ${colours.size} colours", colours.size > 40)
            b.recycle()
        }
    }
}
