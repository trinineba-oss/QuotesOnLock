package com.trinineba.quotesonlock

import android.content.Context
import android.provider.Settings
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Checking in on Evey: she has to be seen to move, whatever the phone's animations are set to, and soon. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EveyVisitTest {
    @get:Rule(order = 0) val notices = StateNotices()
    @get:Rule(order = 1) val rule = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before fun quiet() { SketchArt.attach(context); EveyPlan.shared = EveyPlan(7L); off(false) }
    @After fun back() { off(false); Motion.choose(context, Motion.Hold.ANIMATIONS_OFF, "ask") }

    private fun off(v: Boolean) {
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, if (v) 0f else 1f)
        Moves.still.value = Moves.animationsOff(context)
    }

    /** How much of the picture changes over [seconds]. */
    private fun changes(seconds: Int): Int {
        fun shot(): IntArray {
            val b = Bitmap.createBitmap(360, 800, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { view.draw(Canvas(b)) }
            return IntArray(360 * 800).also { b.getPixels(it, 0, 360, 0, 0, 360, 800) }
        }
        rule.mainClock.advanceTimeBy(500); val a = shot()
        rule.mainClock.advanceTimeBy(seconds * 1000L); val b = shot()
        return a.indices.count { kotlin.math.abs((a[it] shr 8 and 255) - (b[it] shr 8 and 255)) > 24 }
    }

    private lateinit var view: View
    private fun show(what: @Composable () -> Unit) { rule.mainClock.autoAdvance = false; rule.setContent { view = LocalView.current; what() } }
    private fun room() = show { EveyRoom {} }
    private fun card() = show { EveyCard {} }

    @Test fun herRoomMoves() { room(); val n = changes(5); assertTrue("$n", n > 4000) }

    @Test fun herRoomMovesWithThePhonesAnimationsOff() { off(true); room(); val n = changes(5); assertTrue("$n", n > 4000) }

    @Test fun soundAsleepSheSoonStirsForAVisitor() {
        for (i in 1 until 600) {
            val t = i * 7.3f; val skip = SketchArt.eveySleepsFor(t, 4f); if (skip == 0f) continue
            assertTrue("$t", (0..6).any { SketchArt.eveyDoing(t + skip + it * .5f) != ASLEEP })
            assertTrue("$t", (0..(skip * 2f).toInt()).all { SketchArt.eveyDoing(t + it * .5f) == ASLEEP }) // only sleep is skipped
        }
        // and she is left alone when she is up already
        assertTrue((0 until 4000).map { it * .5f }.filter { SketchArt.eveyDoing(it) != ASLEEP }.all { SketchArt.eveySleepsFor(it, 4f) == 0f })
    }

    @Test fun sheNeverNapsForLongInFrontOfAVisitor() {
        room(); var nap = 0; var longest = 0; var up = 0
        repeat(180) {
            rule.mainClock.advanceTimeBy(1000)
            if (rule.onAllNodesWithText(ASLEEP).fetchSemanticsNodes(false).isEmpty()) { nap = 0; up++ } else longest = maxOf(longest, ++nap)
        }
        assertTrue("longest nap $longest s, up $up s of 180", longest <= 20 && up > 60)
    }

    @Test fun herCardFollowsTheChoiceMadeForMovingPictures() {
        off(true); Motion.choose(context, Motion.Hold.ANIMATIONS_OFF, "still"); card()
        assertEquals(0, changes(5))
        Motion.choose(context, Motion.Hold.ANIMATIONS_OFF, "move"); rule.mainClock.advanceTimeBy(100)
        val n = changes(5); assertTrue("$n", n > 20)
    }
}
