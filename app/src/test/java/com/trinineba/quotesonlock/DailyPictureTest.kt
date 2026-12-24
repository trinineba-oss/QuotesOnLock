package com.trinineba.quotesonlock

import android.app.AlarmManager
import android.app.WallpaperManager
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar
import kotlin.random.Random

/** The morning picture on the lock screen: what it picks, when it changes, and when it keeps its hands off. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-mdpi")
class DailyPictureTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val prefs = QuotePrefs(context)
    private val wm = WallpaperManager.getInstance(context)
    private val all by lazy { QuoteRepository(context, prefs).bundled() }

    @Before fun fresh() {
        runCatching { WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
        DailyPicture.load(prefs)
    }

    @After fun off() { DailyPicture.turnOff(context); DailyPicture.idForTest = null }

    private fun at(day: Int, hour: Int, minute: Int = 0) = Calendar.getInstance().apply { clear(); set(2026, Calendar.OCTOBER, day, hour, minute) }
    private fun line(starts: String) = all.first { it.text.startsWith(starts) }

    /** As if the phone had been left until another day. */
    private fun nextDay() = prefs.raw.edit().putString("picture_day", "2000-01-01").commit()

    @Test fun theDayTurnsOverAtFour() {
        assertEquals("2026-10-11", DailyPicture.day(at(12, 3, 59)))
        assertEquals("2026-10-12", DailyPicture.day(at(12, 4)))
        assertEquals("2026-10-12", DailyPicture.day(at(12, 23, 59)))
        assertEquals(at(13, 4).timeInMillis, DailyPicture.nextMorning(at(12, 7)))
        assertEquals(at(12, 4).timeInMillis, DailyPicture.nextMorning(at(12, 1)))
    }

    @Test fun everyPictureComesRoundBeforeAnyComesAgain() {
        assertTrue(DailyPicture.pictures.size >= 40)
        val random = Random(3); var seen = emptyList<String>(); var last: AppTheme? = null
        val days = List(DailyPicture.pictures.size * 3) {
            val (t, s) = DailyPicture.nextPicture(seen, last, random); assertNotEquals(last, t); seen = s; last = t; t
        }
        assertEquals(DailyPicture.pictures.toSet(), days.take(DailyPicture.pictures.size).toSet())
        assertEquals(DailyPicture.pictures.toSet(), days.toSet())
    }

    @Test fun theLinesAreWholeAndShort() {
        val fit = all.filter { DailyPicture.fits(it) }
        assertTrue("${fit.size}", fit.size > 3000)
        assertTrue(fit.all { it.text.length <= DailyPicture.LONGEST && it.title == null && it.author != null })
        assertFalse(fit.any { it.text.startsWith("And ") || it.text.first().isLowerCase() || it.text.endsWith(",") })
    }

    @Test fun everyWishOpensWithLinesThatAreInTheApp() {
        (Wish.entries.map { it.first } + listOf(Wish.ANYONE)).flatten().forEach { t ->
            val q = all.firstOrNull { it.text == t }
            assertNotNull(t, q); assertTrue(t, q!!.author != null && !q.attributed && q.text.length <= DailyPicture.LONGEST)
        }
        Wish.entries.forEach { w -> assertTrue(w.label, all.count { w.matches(it) && DailyPicture.fits(it) } > 100) }
        val two = Wish.firstLines(all, setOf(Wish.SLEEP, Wish.CALM))
        assertEquals(listOf(Wish.CALM.first[0], Wish.SLEEP.first[0]), two.take(2).map { it.text })
    }

    @Test fun wishesLeanTheDaysWithoutFillingThem() {
        val random = Random(9); val wish = setOf(Wish.COURAGE)
        val picks = List(400) { Wish.lean(all, wish, random).random(random) }
        assertTrue(picks.count { Wish.COURAGE.matches(it) } in 160..260)
        assertEquals(all, Wish.lean(all, emptySet()))
    }

    @Test fun itGoesOnTheLockScreenAndTodayShowsTheSameLine() {
        assertTrue(DailyPicture.turnOn(context, AppTheme.EVEY, line("There is no charm equal")))
        assertEquals(DailyPicture.State.ON, DailyPicture.state.value)
        assertEquals("There is no charm equal to tenderness of heart.", prefs.currentText)
        assertEquals(AppTheme.EVEY, DailyPicture.today(prefs)!!.first)
        assertNotNull(shadowOf(wm).getBitmap(WallpaperManager.FLAG_LOCK))
        assertNull("the home screen keeps its own", shadowOf(wm).getBitmap(WallpaperManager.FLAG_SYSTEM))
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
        assertEquals(1, alarms.size); assertTrue(alarms[0].triggerAtTime in System.currentTimeMillis()..System.currentTimeMillis() + 25 * 3_600_000L)
    }

    @Test fun aNewOneComesOnlyWithANewDay() {
        DailyPicture.turnOn(context, AppTheme.SNOW, line("We suffer more often"))
        DailyPicture.morning(context)
        assertEquals(AppTheme.SNOW, DailyPicture.today(prefs)!!.first)
        nextDay(); DailyPicture.morning(context)
        val (theme, quote) = DailyPicture.today(prefs)!!
        assertNotEquals(AppTheme.SNOW, theme); assertNotEquals("We suffer more often in imagination than in reality.", quote.text)
        assertEquals(quote.text, prefs.currentText)
    }

    @Test fun whilePausedNothingChanges() {
        DailyPicture.turnOn(context, AppTheme.SNOW, line("We suffer more often"))
        Pause.pause(context, Pause.FOREVER); nextDay(); DailyPicture.morning(context)
        assertEquals(AppTheme.SNOW, DailyPicture.today(prefs)!!.first)
        Pause.resume(context)
    }

    @Test fun theCardKeepsItsOwnLine() {
        prefs.enabled = true; prefs.currentText = "Something else."
        DailyPicture.turnOn(context, AppTheme.SNOW, line("We suffer more often"))
        assertEquals("Something else.", prefs.currentText)
        prefs.enabled = false
    }

    @Test fun aPhoneThatRefusesIsSaidPlainly() {
        shadowOf(wm).setIsSetWallpaperAllowed(false)
        assertFalse(DailyPicture.turnOn(context))
        assertEquals(DailyPicture.State.REFUSED, DailyPicture.state.value)
        assertEquals(0, shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.size)
        shadowOf(wm).setIsSetWallpaperAllowed(true)
    }

    @Test fun aWallpaperThePersonChoseIsNeverPaintedOver() {
        // what the phone says the picture's number is, right after it is put up
        DailyPicture.idForTest = { 1 }
        DailyPicture.turnOn(context, AppTheme.SNOW, line("We suffer more often"))
        assertEquals(1, prefs.raw.getInt("picture_wallpaper", 0))
        DailyPicture.idForTest = { 2 } // then the person puts up another
        val theirs = shadowOf(wm).getBitmap(WallpaperManager.FLAG_LOCK)
        nextDay(); DailyPicture.morning(context)
        assertEquals(DailyPicture.State.REPLACED, DailyPicture.state.value)
        assertTrue(theirs === shadowOf(wm).getBitmap(WallpaperManager.FLAG_LOCK))
        assertFalse(DailyPicture.on(prefs))
        DailyPicture.turnOff(context)
        assertTrue("nor taken down", theirs === shadowOf(wm).getBitmap(WallpaperManager.FLAG_LOCK))
    }

    @Test fun aPhoneThatKeepsNoCountStillGetsItsMornings() {
        DailyPicture.idForTest = { -1 }
        DailyPicture.turnOn(context, AppTheme.SNOW, line("We suffer more often"))
        nextDay(); DailyPicture.morning(context)
        assertEquals(DailyPicture.State.ON, DailyPicture.state.value); assertNotEquals(AppTheme.SNOW, DailyPicture.today(prefs)!!.first)
    }

    @Test fun theLakeOnTheScreenIsLeftAlone() {
        HavenLake.testHour = 22f; HavenLake.evey = .3f; HavenLake.lift = 40f
        val b = DailyPicture.render(context, null, AppTheme.HAVEN, prefs, 180, 390)
        assertTrue("dawn, not the night outside", android.graphics.Color.luminance(b.getPixel(90, 60)) > .4f)
        assertEquals(22f, HavenLake.hourNow()); assertEquals(.3f, HavenLake.evey); assertEquals(40f, HavenLake.lift)
        HavenLake.testHour = null; HavenLake.evey = 0f; HavenLake.lift = 0f
    }

    @Test fun eveysMoonHangsClearOfTheDate() {
        val b = DailyPicture.render(context, null, AppTheme.EVEY, prefs, 1080, 2340)
        fun moon(x: IntRange, y: IntRange) = y.sumOf { j -> x.count { i -> b.getPixel(i, j).let { android.graphics.Color.red(it) > 235 && android.graphics.Color.green(it) > 215 && android.graphics.Color.blue(it) > 170 } } }
        assertTrue(moon(640..740, 440..540) < 40)
        assertTrue(moon(660..750, 630..710) > 400)
    }

}
