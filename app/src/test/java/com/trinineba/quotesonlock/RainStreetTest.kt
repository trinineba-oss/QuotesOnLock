package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** One rainy street in place of Rainy day and Rainy night, lit by the hour. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class RainStreetTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @After fun clock() { HavenLake.testHour = null }

    @Test
    fun theLightFollowsTheClock() {
        val at = { h: Float -> RainStreet.light(h) }
        listOf(0f to RainStreet.Part.NIGHT, 4.9f to RainStreet.Part.NIGHT, 6.5f to RainStreet.Part.DAWN, 12f to RainStreet.Part.DAY, 18.5f to RainStreet.Part.EVENING, 23.9f to RainStreet.Part.NIGHT)
            .forEach { (h, p) -> assertEquals("$h", RainStreet.Light(p, p, 0), at(h)) }
        // Never a jump: through the whole day each minute is the last one's light or the next small step of it.
        var was = at(0f)
        for (minute in 1..1440) {
            val now = at(minute / 60f % 24f)
            val from = was.step
            assertTrue("$minute $was $now", now == was || (now.step - from in 1..2 && (was.step == 0 || now.from == was.from)) || (now.step == 0 && was.step >= RainStreet.STEPS - 2 && now.from == was.to))
            was = now
        }
    }

    @Test
    fun thoseWhoHadRainyNightHaveTheStreet() {
        val prefs = QuotePrefs(context)
        prefs.raw.edit().putString("theme", "rainnight").putString("lock_theme", "rainnight").putString("calm_theme", "rainnight").putString("widget_theme", "rainnight")
            .putString("recent_themes", "rainnight,rain,starry").putString("loved_themes", "starry,rainnight").commit()
        assertEquals(AppTheme.RAIN, prefs.theme)
        assertEquals(AppTheme.RAIN, prefs.lockTheme)
        assertEquals(AppTheme.RAIN, QuotePrefs(context).calmTheme)
        assertEquals(listOf(AppTheme.RAIN, AppTheme.STARRY), ThemeGroups.recent(prefs))
        assertNull(AppTheme.find("nonsense"))
        assertEquals(1, AppTheme.entries.count { it.label.startsWith("Rain") })
    }

    @Test
    fun theCardAndItsWordsGoWithTheLight() {
        val seen = listOf(6.5f, 12f, 18.5f, 23f).map { h ->
            HavenLake.testHour = h
            val c = AppTheme.RAIN.colorScheme(0.6f)!!
            fun contrast(a: Color, b: Color): Float { val x = a.luminance() + .05f; val y = b.luminance() + .05f; return maxOf(x, y) / minOf(x, y) }
            assertTrue("$h", contrast(c.onSurface, c.surface) > 7f && contrast(c.primary, c.surface) > 7f && contrast(c.onPrimary, c.primary) > 7f)
            assertEquals(AppTheme.RAIN.cardColor!!, c.surface.let { android.graphics.Color.argb(255, (it.red * 255 + .5f).toInt(), (it.green * 255 + .5f).toInt(), (it.blue * 255 + .5f).toInt()) })
            listOf(AppTheme.RAIN.notificationFrame, AppTheme.RAIN.cardColor, AppTheme.RAIN.notificationAuthor, themePicture(AppTheme.RAIN))
        }
        assertEquals(4, seen.toSet().size)
    }

    /** The mean brightness of the still picture at [hour], and the picture, small. */
    private fun still(hour: Float): Pair<Float, Bitmap> {
        val b = Bitmap.createBitmap(90, 195, Bitmap.Config.ARGB_8888)
        RainStreet.drawStill(Canvas(b), 90, 195, context.resources, RainStreet.light(hour))
        val px = IntArray(90 * 195).also { b.getPixels(it, 0, 90, 0, 0, 90, 195) }
        return px.map { Color(it).luminance() }.average().toFloat() to b
    }

    @Test
    fun itIsPaleByDayDarkByNightAndBetweenWhileItChanges() {
        val (day, _) = still(12f); val (night, _) = still(23f); val (evening, _) = still(18.5f); val (half, _) = still(17.25f)
        assertTrue("$day $evening $night", day > evening && evening > night && night < .08f)
        assertTrue("$day $half $evening", half < day && half > evening)
        assertNotEquals(day, night)
        // a step is too slight to see
        val a = still(17.25f).first; val b = still(17.25f + 1.5f / RainStreet.STEPS).first
        assertTrue("${abs(a - b)}", abs(a - b) < .006f)
    }

    @Test
    fun aStillWallpaperIsLitAsItIsNow() {
        fun light(h: Float): Double {
            HavenLake.testHour = h
            val b = PutOnPhone.paint(context, null, AppTheme.RAIN, QuotePrefs(context), 90, 195, .6f)
            return IntArray(90 * 195).also { b.getPixels(it, 0, 90, 0, 0, 90, 195) }.map { Color(it).luminance() }.average()
        }
        assertTrue(light(12f) > light(23f) * 2)
    }

    @Test
    fun theMovingRainMixesTheTwoLightsToo() {
        fun mean(h: Float, of: (RainStreet.Part) -> Int) = RainStreet.mixed(context.resources, RainStreet.light(h), of).let { b ->
            val px = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
            px.map { Color(it).green }.average()
        }
        for (of in listOf<(RainStreet.Part) -> Int>({ it.scene }, { it.fog })) {
            val day = mean(12f, of); val evening = mean(18.5f, of); val half = mean(17.25f, of)
            assertEquals((day + evening) / 2, half, .02)
            assertTrue(day > evening)
        }
    }
}
