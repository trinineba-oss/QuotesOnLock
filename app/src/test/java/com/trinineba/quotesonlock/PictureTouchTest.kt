package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Petting the picture behind the app, with a scrolling page and a card on top of it as on Today. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PictureTouchTest {
    @get:Rule(order = 0) val notices = StateNotices()
    @get:Rule(order = 1) val rule = createComposeRule()
    private val list = LazyListState()
    private var opened = 0
    private val canvas = Canvas(Bitmap.createBitmap(360, 800, Bitmap.Config.ARGB_8888))
    private var now = 0f
    private fun at(t: Float) { now = t;  SketchArt.draw(AppTheme.EVEY, canvas, 360f, 800f, t) }
    /** Whether she felt it, a frame later. */
    private val petted get(): Boolean { now += .1f; at(now); return SketchArt.engaged(AppTheme.EVEY) }

    @Before
    fun page() {
        SketchArt.attach(ApplicationProvider.getApplicationContext())
        EveyPlan.shared = EveyPlan(null)
        at(2f); at(20f)
        Backdrop.recede.value = false; Backdrop.cleared.value = false
    }

    private fun show(card: Boolean, moving: Boolean = true) = rule.setContent {
        Box(Modifier.fillMaxSize().touchPicture(AppTheme.EVEY, moving, onClear = { Backdrop.cleared.value = true }, onRestore = { Backdrop.cleared.value = false }).testTag("page")) {
            LazyColumn(Modifier.fillMaxSize(), list) {
                item { Spacer(Modifier.height(480.dp)) }
                item { Spacer(Modifier.fillMaxWidth().height(200.dp).then(if (card) Modifier.clickable { opened++ } else Modifier)) }
                item { Spacer(Modifier.height(900.dp)) }
            }
        }
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) { rule.onNodeWithTag("page").performTouchInput(block); rule.waitForIdle() }
    private val head = Offset(360f * .335f, 800f * .735f)

    @Test
    fun aTapAndASidewaysStrokePetHer() {
        show(card = false)
        touch { down(head); up() }
        assertTrue(petted)
        at(2f); at(20f); assertFalse(petted)
        touch { down(head - Offset(15f, 0f)); repeat(10) { moveBy(Offset(4f, 0f)) }; up() }
        assertTrue(petted)
        assertEquals(0, list.firstVisibleItemScrollOffset)
    }

    @Test
    fun scrollingOverHerIsOnlyScrolling() {
        show(card = false)
        repeat(4) { touch { down(head); repeat(10) { moveBy(Offset(0f, -8f)) }; up() } }
        assertFalse(petted)
        assertTrue(list.firstVisibleItemScrollOffset > 0)
    }

    @Test
    fun onceSheHasTheHandTheStrokeIsHersInAnyDirection() {
        show(card = false)
        touch { down(head - Offset(15f, 0f)); repeat(8) { moveBy(Offset(4f, 0f)) }; repeat(6) { moveBy(Offset(0f, -8f)) }; up() }
        assertTrue(petted)
        assertEquals(0, list.firstVisibleItemScrollOffset)
    }

    @Test
    fun aCardOverHerComesFirst() {
        show(card = true)
        touch { down(head); up() }
        assertFalse(petted); assertEquals(1, opened)
    }

    @Test
    fun aStillPictureOrAPageOnTopFeelsNothing() {
        show(card = false)
        Backdrop.recede.value = true
        touch { down(head); up() }
        assertFalse(petted)
        Backdrop.recede.value = false
        Folk.shown.value = FolkPalette("Japan", FolkLayout.SUN, listOf(Color.White, Color.Red), Color.Red, Color.Black)
        touch { down(head); up() }
        assertFalse("behind a folktale's colours", petted)
        Folk.shown.value = null
    }

    private val wall = Offset(300f, 200f)

    @Test
    fun holdingTheBarePictureClearsThePageAndATapBringsItBack() {
        show(card = true)
        touch { down(wall); advanceEventTime(150); up() }
        assertFalse("a tap is not a hold", Backdrop.cleared.value)
        touch { down(wall); moveBy(Offset(0f, 0f), 900); up() }
        assertTrue(Backdrop.cleared.value)
        // now nothing is in the way: the card does not open, and she feels the hand
        touch { down(head); up() }
        assertTrue(petted); assertEquals(0, opened); assertTrue(Backdrop.cleared.value)
        touch { down(wall); up() }
        assertFalse(Backdrop.cleared.value); assertEquals(0, opened)
    }

    @Test
    fun holdingACardDoesNotClearThePage() {
        show(card = true)
        touch { down(head); moveBy(Offset(0f, 0f), 900); up() }
        assertFalse(Backdrop.cleared.value)
    }

    @Test
    fun restingAHandOnHerIsPettingNotClearing() {
        show(card = false)
        touch { down(head); moveBy(Offset(0f, 0f), 900); up() }
        assertTrue(petted); assertFalse(Backdrop.cleared.value)
    }

    /** A real finger is never quite still: the phone reports small moves all the while it rests. */
    private fun TouchInjectionScope.unsteady(ms: Long) = repeat((ms / 16).toInt()) { moveBy(Offset(if (it % 2 == 0) .6f else -.6f, 0f), 16) }

    @Test
    fun anUnsteadyFingerStillHolds() {
        show(card = false)
        touch { down(wall); unsteady(900); up() }
        assertTrue(Backdrop.cleared.value)
        touch { down(wall); up() }
        assertFalse(Backdrop.cleared.value)
        touch { down(head); unsteady(900); up() }
        assertTrue(petted); assertFalse(Backdrop.cleared.value)
    }

    @Test
    fun atTheFootOfHavenSheRollsOverForStrokesWhileTheCardsAreThere() {
        HavenLake.testHour = 14f; HavenLake.evey = 1f
        try {
            rule.setContent {
                Box(Modifier.fillMaxSize().touchPicture(AppTheme.HAVEN, true, onClear = { Backdrop.cleared.value = true }).testTag("page")) {
                    LazyColumn(Modifier.fillMaxSize(), list) { item { Spacer(Modifier.height(1200.dp)) } }
                }
            }
            val b = Bitmap.createBitmap(360, 800, Bitmap.Config.ARGB_8888); val c = Canvas(b)
            var t = 2f
            fun run(s: Float) { val to = t + s; while (t < to) { t += .05f; SketchArt.draw(AppTheme.HAVEN, c, 360f, 800f, t) } }
            fun her() = IntArray(180 * 120).also { b.getPixels(it, 0, 180, 170, 580, 180, 120) }
            run(1f); val before = her()
            val on = Offset(204f, 625f)
            run(3f); val resting = her()
            repeat(4) { touch { down(on - Offset(10f, 0f)); repeat(8) { moveBy(Offset(4f, 0f)) }; up() }; run(.4f) }
            run(2.5f); val rolled = her()
            fun changed(a: IntArray, o: IntArray) = a.indices.count { a[it] != o[it] }
            System.getenv("FOOT_OUT")?.let { f -> java.io.File(f).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            assertTrue("${changed(before, resting)} then ${changed(resting, rolled)}", changed(resting, rolled) > 2 * changed(before, resting) && changed(resting, rolled) > 3000)
            assertFalse(Backdrop.cleared.value); assertEquals(0, list.firstVisibleItemScrollOffset)
        } finally { HavenLake.testHour = null; HavenLake.evey = 0f }
    }
}
