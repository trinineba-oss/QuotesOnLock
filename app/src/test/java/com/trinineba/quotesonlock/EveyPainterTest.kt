package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class EveyPainterTest {
    /** Paints her pictures afresh into the folder EVEY_OUT (skipped when it isn't set). */
    @Test fun paint() {
        val out = File(System.getenv("EVEY_OUT") ?: return).apply { mkdirs() }
        val p = EveyPainter()
        p.render(Sk(Canvas()), Canvas(Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)), 1080f, 2400f, 0f)
        for ((name, l) in p.made) File(out, "$name.png").outputStream().use { l.first.bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        File(out, "places.txt").writeText(p.made.entries.joinToString("\n") { (n, l) -> n + " " + l.second.joinToString(" ") })
    }

    /** She never disappears: every moment of her two minutes, and a wake, draws her in her bed. */
    @Test fun alwaysThere() {
        SketchArt.attach(ApplicationProvider.getApplicationContext())
        EveyPlan.shared = EveyPlan(null)
        val s = EveyScene(); val k = Sk(Canvas()); val b = Bitmap.createBitmap(270, 600, Bitmap.Config.ARGB_8888)
        val times = (0 until 120 step 4).map { it.toFloat() } + (0..46).map { 11.9f + it * .2f } + (0..28).map { 372f + it * .5f }
        for (t in times) for (w in listOf(-1f, 1.2f)) {
            b.eraseColor(0); s.render(k, Canvas(b), 270f, 600f, t, w)
            // her haunch is golden wherever she is in getting up or lying down
            val c = b.getPixel(195, 432); val r = c shr 16 and 255; val bl = c and 255
            assertTrue("t=$t wake=$w: her haunch is ${Integer.toHexString(c)}", r > 110 && r - bl > 30)
        }
    }
}
