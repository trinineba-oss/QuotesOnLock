package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.snapshots.Snapshot
import com.trinineba.quotesonlock.HavenEvey.Doing
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Evey by Haven's lake: what she does when, how she takes a hand, and where she is drawn. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HavenEveyTest {
    private val day = HavenEvey.Around(0f, 0f, sleeping = false, hard = false)
    private val night = HavenEvey.Around(1f, 0f, sleeping = true, hard = false)
    private val heavy = HavenEvey.Around(0f, 0f, sleeping = false, hard = true)
    private val evey = HavenEvey()
    private val k = Sk(Canvas(Bitmap.createBitmap(60, 60, Bitmap.Config.ARGB_8888)))
    private var now = 10f

    @Before fun fresh() { HavenEvey.forgetFloating() }

    @After fun away() {
        HavenLake.evey = 0f; HavenLake.testHour = null; CalmLog.pick(null)
        Snapshot.sendApplyNotifications() // nothing on screen does it here, and a later screen test would wait for it
    }

    /** Lets [seconds] go by, a frame at a time, and returns everything she did. */
    private fun live(seconds: Float, a: HavenEvey.Around): Set<Doing> {
        val seen = LinkedHashSet<Doing>(); val end = now + seconds
        while (now < end) { now += .05f; evey.draw(k, now, a); seen += evey.doing(now, a) }
        return seen
    }

    private fun stroke(a: HavenEvey.Around, x: Float = -100f, y: Float = -90f): Boolean {
        val on = evey.touched(now, x, y, a); live(.4f, a); evey.untouched(now); live(.3f, a); return on
    }

    @Test fun byDaySheRestsStretchesAndDozes() {
        assertEquals(setOf(Doing.RESTING, Doing.STRETCHING, Doing.DOZING), live(75f, day))
    }

    @Test fun moreThanTwoStrokesAndSheRollsOverThenBack() {
        live(2f, day)
        assertTrue(stroke(day)); assertTrue(stroke(day))
        assertFalse(Doing.ROLLED in live(1f, day))
        assertTrue(stroke(day))
        assertTrue(Doing.ROLLED in live(3f, day))
        live(14f, day)
        assertEquals(Doing.RESTING, evey.doing(now, day))
    }

    @Test fun aTouchOnTheWaterIsNotForHer() {
        live(2f, day)
        assertFalse(evey.touched(now, -400f, -90f, day)); assertFalse(evey.touched(now, 0f, -420f, day))
    }

    @Test fun atNightAHandNeverWakesHer() {
        live(2f, night)
        repeat(6) { assertTrue(stroke(night, y = -60f)) }
        assertEquals(setOf(Doing.DOZING), live(4f, night))
    }

    @Test fun asleepSheFloatsOnceThenNotAgainSoon() {
        assertTrue(Doing.FLOATING in live(50f, night))
        assertEquals(setOf(Doing.DOZING), live(90f, night))
    }

    @Test fun aHandInTheAirBringsHerDown() {
        while (evey.doing(now, night) != Doing.FLOATING) live(.05f, night)
        live(5.5f, night)
        assertTrue(evey.touched(now, 20f, -190f, night))
        live(7f, night)
        assertEquals("down and settled well before she would have been", Doing.DOZING, evey.doing(now, night))
    }

    @Test fun onAHardDaySheStaysClose() {
        assertEquals(setOf(Doing.RESTING), live(170f, heavy))
    }

    @Test fun theHeavyFeelingsAreTheHardOnes() {
        assertFalse(CalmLog.hard())
        CalmLog.pick(Feeling.GRIEVING); assertTrue(CalmLog.hard())
        CalmLog.pick(Feeling.SLEEP); assertFalse(CalmLog.hard())
    }

    private fun lake(w: Int = 450, h: Int = 975, t: Float): Bitmap =
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { SketchArt.draw(AppTheme.HAVEN, Canvas(it), w.toFloat(), h.toFloat(), t) }

    @Test fun sheIsOnlyThereWhileTheCardsAreAway() {
        HavenLake.testHour = 14f
        HavenLake.evey = 0f; val without = lake(t = 3f)
        fun touch() = SketchArt.touch(AppTheme.HAVEN, 450f * (207f - 33f) / 300f, 975f * (533f - 30f) / 650f, 450f, 975f)
        assertFalse(touch())
        HavenLake.evey = 1f; val with = lake(t = 3.1f)
        assertNotEquals(without.getPixel(300, 770), with.getPixel(300, 770))
        assertTrue(touch())
        SketchArt.untouch(AppTheme.HAVEN)
    }

    @Test fun herMatStaysClearOfTheTabBarOnEveryShapeOfScreen() {
        HavenLake.testHour = 14f; HavenLake.evey = 1f
        for ((w, h) in listOf(450 to 975, 450 to 800, 450 to 1050, 800 to 1100)) {
            val b = lake(w, h, 3f)
            // the mat's lilac is the only colour of its kind on the green bank
            var low = 0; var right = 0
            for (y in h / 2 until h) for (x in 0 until w) { val c = b.getPixel(x, y); val r = c shr 16 and 255; val g = c shr 8 and 255; val bl = c and 255; if (bl > g + 30 && r > g + 8) { low = y; right = maxOf(right, x) } }
            val unit = maxOf(w / 300f, h / 650f)
            assertTrue("$w x $h: found her mat", low > 0)
            assertTrue("$w x $h: mat ends ${(h - low) / unit} above the bottom", (h - low) / unit > 100f)
            assertTrue("$w x $h: mat runs off the side", right < w - 1)
        }
    }

    /** Opt-in, with HAVEN_SHEET=1: the lake with Evey at a few hours and in each of her moments, to app/build/haven-evey/. */
    @Test fun sheet() {
        assumeTrue(System.getenv("HAVEN_SHEET") != null)
        val out = File("build/haven-evey").apply { mkdirs() }
        var t = 0f
        fun save(name: String) = FileOutputStream(File(out, "$name.png")).use { lake(600, 1300, t).compress(Bitmap.CompressFormat.PNG, 100, it) }
        fun run(seconds: Float) { val c = Canvas(Bitmap.createBitmap(60, 130, Bitmap.Config.ARGB_8888)); val end = t + seconds; while (t < end) { t += .05f; SketchArt.draw(AppTheme.HAVEN, c, 60f, 130f, t) } }
        fun begin(hour: Float) { HavenLake.testHour = hour; HavenLake.evey = 0f; run(1f); HavenLake.evey = 1f; run(3f) }
        fun hand(x: Float, y: Float) { SketchArt.touch(AppTheme.HAVEN, 2f * (207f + x * .335f), 2f * (533f + y * .335f), 600f, 1300f); run(.4f); SketchArt.untouch(AppTheme.HAVEN); run(.3f) }
        begin(7.5f); save("morning")
        begin(18.3f); save("evening")
        begin(14f); save("day")
        repeat(3) { hand(-100f, -90f) }; save("petted"); run(1f); save("rolling"); run(1.5f); hand(60f, -50f); save("belly")
        run(12f); begin(14f); run(21f); save("stretch-dog"); run(5.5f); save("stretch-cobra"); run(35f); save("doze")
        begin(22f); save("night")
        run(33f); save("float-a"); run(2.7f); save("float-b"); run(.8f); save("float-c"); run(.4f); save("float-d"); run(.7f); save("float-e"); run(2f); save("float-f")
        CalmLog.pick(Feeling.SAD); begin(14f); save("close")
    }
}
