package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EveyPettingTest {
    private fun EveyPetting.stroke(t: Float, where: Int = EveyPetting.HEAD, seconds: Float = .6f) {
        var s = 0f
        while (s <= seconds) { touch(t + s, 380f + 40f * (s / seconds), 1960f, where); s += .1f }
        lift(t + seconds); tick(t + seconds)
    }

    @Test
    fun twoStrokesPetHerAndTheThirdRollsHerOver() {
        val p = EveyPetting()
        p.stroke(10f); p.stroke(11.2f)
        assertTrue(p.felt(11.7f, EveyPetting.HEAD) > .5f)
        assertFalse(p.rolled)
        p.stroke(12.4f)
        assertTrue(p.rolled)
        // left alone, she turns back and forgets it
        p.tick(16f); assertTrue(p.rolled)
        p.tick(30f); assertFalse(p.rolled)
        p.tick(40f); assertFalse(p.during(40f, 40f))
    }

    @Test
    fun strokesFarApartAreForgotten() {
        val p = EveyPetting()
        for (i in 0..5) { p.stroke(10f + i * 20f); p.tick(29f + i * 20f) }
        assertFalse(p.rolled)
    }

    @Test
    fun aRubBuildsAndDiesAway() {
        val p = EveyPetting()
        p.stroke(10f); p.stroke(11f); p.stroke(12f)
        for (i in 0..30) p.touch(15f + i * .1f, 560f + 60f * (i % 2), 1930f, EveyPetting.BELLY)
        p.lift(18f)
        assertTrue(p.rubbing(17.8f) > .5f)
        assertEquals(0f, p.rubbing(20f), .001f)
    }

    @Test
    fun aClockSetBackStartsAfresh() {
        val p = EveyPetting()
        p.stroke(500f); p.stroke(501f); p.stroke(502f)
        p.tick(3f)
        assertFalse(p.rolled); assertEquals(0f, p.felt(3f, EveyPetting.HEAD), 0f)
        p.stroke(5f); assertTrue(p.felt(5.5f, EveyPetting.HEAD) > .5f)
    }

    @Test
    fun aFingerOnTheScreenFindsHerHead() {
        SketchArt.attach(RuntimeEnvironment.getApplication()); EveyPlan.shared = EveyPlan(null)
        val b = Bitmap.createBitmap(270, 600, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        fun at(t: Float?) = SketchArt.draw(AppTheme.EVEY, c, 270f, 600f, t)
        val x = 270f * .335f; val y = 600f * .735f
        at(null); assertFalse("a still picture feels nothing", SketchArt.touch(AppTheme.EVEY, x, y, 270f, 600f))
        at(20f); assertFalse("the window is not her", SketchArt.touch(AppTheme.EVEY, 135f, 200f, 270f, 600f))
        assertFalse(SketchArt.engaged(AppTheme.EVEY))
        var t = 20f
        repeat(3) {
            assertTrue(SketchArt.touch(AppTheme.EVEY, x, y, 270f, 600f))
            t += .3f; at(t); SketchArt.untouch(AppTheme.EVEY); t += .5f; at(t)
        }
        assertTrue(SketchArt.engaged(AppTheme.EVEY))
        t += 3f; at(t)
        assertTrue("her belly", SketchArt.touch(AppTheme.EVEY, 270f * .62f, 600f * .70f, 270f, 600f))
        SketchArt.untouch(AppTheme.EVEY)
    }
}
