package com.trinineba.quotesonlock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
import kotlin.math.abs

/** Deep space's journey, the two other night skies, and how they rest. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class NightSkiesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs = QuotePrefs(context)

    @Before fun start() { SpaceTrip.forget(); prefs.theme = AppTheme.SPACE; SpaceArt.waits = true }
    @After fun end() { SpaceTrip.forget(); SpaceArt.waits = false }

    @Test fun aSightEveryThirdOrFourthQuote() {
        for (seed in 1..60) {
            val at = (0..700).filter { SpaceTrip.plan(seed, it) != null }
            assertEquals(2, at.first())
            at.zipWithNext { a, b -> assertTrue("$seed: $a to $b", b - a in 3..4) }
        }
    }

    @Test fun everyNebulaIsSeenBeforeAnyComesAgain() {
        for (seed in 1..60) {
            val all = (0..1400).mapNotNull { SpaceTrip.plan(seed, it) }
            all.filter { it in Sight.NEBULAS }.also { seen ->
                seen.chunked(9).filter { it.size == 9 }.forEach { assertEquals(9, it.toSet().size) }
                seen.zipWithNext { a, b -> assertNotEquals(a, b) }
            }
            val rare = all.filter { it in Sight.RARE }
            assertEquals(Sight.RARE.toSet(), rare.toSet())
            assertTrue(abs(rare.size - all.size / 5) <= 1)
            assertFalse(Sight.FIGURE in all)
        }
        assertTrue("orders differ", (1..9).map { SpaceTrip.plan(it, 2) }.toSet().size > 3)
    }

    @Test fun eachNewQuoteIsAStepOnAndGoingBackGoesBack() {
        SpaceTrip.arrive(context, prefs, "one", now = 1000); val a = SpaceTrip.load(prefs).to
        SpaceTrip.arrive(context, prefs, "two", now = 10_000)
        SpaceTrip.arrive(context, prefs, "two", now = 10_500) // the wallpaper sees the same quote
        val leg = SpaceTrip.load(prefs)
        assertEquals(a + 1, leg.to)
        assertEquals(a.toFloat(), leg.at(10_000), 0.001f)
        assertTrue(leg.at(11_700) in a + .3f..a + .7f)
        assertEquals(a + 1f, leg.at(20_000), 0f)
        assertTrue(leg.moving(11_000)); assertFalse(leg.moving(20_000))
        // Another before we are there: on from where we are, without a jump.
        val mid = leg.at(11_700)
        SpaceTrip.arrive(context, prefs, "three", now = 11_700)
        assertEquals(mid, SpaceTrip.load(prefs).at(11_700), 0.001f)
        SpaceTrip.arrive(context, prefs, "two", back = true, now = 30_000)
        assertEquals(a + 1, SpaceTrip.load(prefs).to)
        // The place is kept.
        SpaceTrip.forget(); assertEquals(a + 1, SpaceTrip.load(prefs).to)
    }

    @Test fun nothingMovesForOtherPictures() {
        prefs.theme = AppTheme.STARRY
        SpaceTrip.arrive(context, prefs, "one"); SpaceTrip.arrive(context, prefs, "two")
        assertFalse(prefs.raw.contains("space_step"))
    }

    @Test fun theFigureComesRarelyNeverOnTheFirstDayAndOnlyWithALineOfStillness() {
        val still = SpaceTrip.still(context).toList()
        val today = Discovery.today()
        fun go(n: Int, day: Long, line: (Int) -> String) = (1..n).count { SpaceTrip.arrive(context, prefs, line(it), today = day); SpaceTrip.sight(SpaceTrip.load(prefs).to) == Sight.FIGURE }
        assertEquals("first day", 0, go(80, today) { still[it % still.size] })
        assertEquals("other lines", 0, go(80, today + 1) { "a line $it" })
        SpaceTrip.arrive(context, prefs, still[0], today = today + 1)
        assertEquals(Sight.FIGURE, SpaceTrip.sight(SpaceTrip.load(prefs).to))
        assertEquals("not again so soon", 0, go(SpaceTrip.NEAR - 1, today + 1) { still[1 + it % (still.size - 1)] })
    }

    @Test fun aLineIsSentForOnceTheFigureIsDue() {
        val today = Discovery.today()
        val pool = QuoteRepository(context, prefs).let { SpaceTrip.still(context).take(3).map { t -> Quote(t, "x") } } + Quote("something else", "y")
        SpaceTrip.arrive(context, prefs, "start")
        assertTrue(SpaceTrip.wish(context, prefs, pool, today + 1).isEmpty())
        repeat(SpaceTrip.DUE) { SpaceTrip.arrive(context, prefs, "line $it") }
        assertTrue("not on the first day", SpaceTrip.wish(context, prefs, pool, today).isEmpty())
        assertEquals(3, SpaceTrip.wish(context, prefs, pool, today + 1).size)
        prefs.theme = AppTheme.EVEY
        assertTrue(SpaceTrip.wish(context, prefs, pool, today + 1).isEmpty())
    }

    @Test fun theLinesOfStillnessAreQuotesInTheCollection() {
        val all = context.resources.openRawResource(R.raw.quotes).bufferedReader().readLines().filter { '|' in it }.map { it.split('|')[1].trim().replace("\\n", "\n") }.toSet()
        val lines = SpaceTrip.still(context)
        assertTrue(lines.size >= 30)
        lines.forEach { assertTrue(it, it in all) }
    }

    @Test fun everyPhotographIsCredited() {
        val words = readSources(context).joinToString("\n") { it.second }
        Sight.NEBULAS.forEach { assertTrue("${it.called}", it.called!!.replace("The ", "") in words) }
        assertEquals(Sight.NEBULAS.toSet(), Sight.CREDITS.keys)
        Sight.CREDITS.values.forEach { (who, page) -> assertTrue(who, who in words); assertTrue(page, page in words) }
        for (w in listOf("CC BY 4.0", "esahubble.org", "esawebb.org", "cropped")) assertTrue(w, w in words)
    }

    @Test fun aSkyComesToRestAndWakes() {
        val p = SkyPace(20f)
        var t = 0f
        while (t < 19f) { assertTrue(p.step(.05f, t) > .99f); t += .05f }
        while (t < 34f) { p.step(.05f, t); t += .05f }
        assertTrue(p.resting)
        repeat(60) { p.step(.05f, it * .05f) }
        assertTrue(p.rate > .95f)
    }

    @Test fun theTableOfLightsMatchesTheDrawingItWasMadeFrom() {
        val v = FloatArray(AuroraArt.COLUMNS * 12)
        AuroraArt.table(63f, v)
        listOf(.0697357f, .5743578f, -.1509806f).forEachIndexed { i, x -> assertEquals(x, v[400 + i], .004f) }
        listOf(-1.0827163f, .1301337f, -.8732952f).forEachIndexed { i, x -> assertEquals(x, v[512 * 8 + 1200 + i], .004f) }
    }

    @Test fun theBanksOfGasNeverRunOutOrJump() {
        for (d in listOf(1f, 8.3f, 440f)) {
            val b = SpaceArt.banks(d)
            assertTrue(b[0] >= .16f - 1e-3f && b[8] >= 1.95f - .62f)
            val c = SpaceArt.banks(d + .001f)
            // Seen again by its place in the gas: every bank in view is still there, a little nearer.
            for (j in 0..2) if (b[j * 4] > .2f && b[j * 4] < 1.9f) assertTrue((0..2).any { abs(c[it * 4 + 1] - b[j * 4 + 1]) < 1e-4f && abs(c[it * 4] - b[j * 4]) < .01f })
            val f = SpaceArt.farStars(d); assertEquals(1f, f[1] + f[3], .001f)
        }
    }

    private fun shot(w: Int, h: Int, draw: (Canvas) -> Unit): Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { draw(Canvas(it)) }
    private fun Bitmap.light(): Int { var s = 0; for (x in 4 until width step 9) for (y in 4 until height step 9) { val c = getPixel(x, y); s += (c shr 16 and 255) + (c shr 8 and 255) + (c and 255) }; return s }

    @Test fun theStarsKeepGoingByWhileYouRead() {
        SpaceTrip.load(prefs)
        fun at(t: Float) = shot(360, 780) { SpaceArt(context).draw(it, 360f, 780f, t, SpaceTrip.Leg(1f, 1, 0L), now = 60_000) }
        val a = at(10f); val b = at(12f)
        var changed = 0; var n = 0
        for (x in 0 until 360 step 2) for (y in 0 until 780 step 2) { n++; if (a.getPixel(x, y) != b.getPixel(x, y)) changed++ }
        assertTrue("$changed of $n", changed > n / 100)
    }

    @Test fun phonesWithoutTheShadersStillGetEverySky() {
        for ((w, h) in listOf(270 to 585, 600 to 400)) {
            assertTrue(shot(w, h) { AuroraArt(context).draw(it, w.toFloat(), h.toFloat(), 3f, 1f, -1f, true) }.light() > 0)
            assertTrue(shot(w, h) { StarryArt(context).draw(it, w.toFloat(), h.toFloat(), 3f, .6f, true) }.light() > 0)
            assertTrue(shot(w, h) { SpaceArt(context).draw(it, w.toFloat(), h.toFloat(), 3f, SpaceTrip.Leg(1f, 1, 0L), now = 90_000) }.light() > 0)
        }
    }

    @Test fun aSightIsDrawnAndNamed() {
        SpaceTrip.load(prefs)
        fun at(leg: SpaceTrip.Leg, foot: Float, now: Long) = shot(360, 780) { SpaceArt(context).draw(it, 360f, 780f, 10f, leg, foot = foot, now = now) }
        val quiet = at(SpaceTrip.Leg(0f, 0, 0L), 0f, 9_000).light(); val seen = at(SpaceTrip.Leg(1f, 2, 0L), 0f, 9_000).light()
        assertNotNull(SpaceTrip.sight(2)); assertNull(SpaceTrip.sight(0))
        assertTrue("$quiet $seen", seen > quiet)
        val named = at(SpaceTrip.Leg(1f, 2, 0L), .84f, 9_000).light()
        assertTrue(named != seen)
        assertEquals("the name has gone again", seen, at(SpaceTrip.Leg(1f, 2, 0L), .84f, 25_000).light())
    }

    // ---- Evey ----

    /** Deep space at [t] seconds, the last quote having come [t] seconds before. */
    private fun space(art: SpaceArt, t: Float, leg: SpaceTrip.Leg = SpaceTrip.Leg(1f, 1, 0L), lane: Float = SpaceArt.LANE, w: Int = 360, h: Int = 780) =
        shot(w, h) { art.draw(it, w.toFloat(), h.toFloat(), t, leg, now = (t * 1000).toLong(), lane = lane) }

    /** Whether something pale, as her suit is, and wide crosses the picture. */
    private fun Bitmap.suited(): Boolean = (height / 10 until height * 35 / 100).any { y -> (0 until width).count { x -> val c = getPixel(x, y); (c shr 16 and 255) > 150 && (c shr 8 and 255) > 150 && (c and 255) > 190 } > width / 24 }

    @Test fun eveyPassesEveryOtherDay() {
        SpaceTrip.load(prefs); val today = Discovery.today()
        assertTrue(SpaceTrip.eveyDue())
        SpaceTrip.eveyCame(context)
        assertFalse(SpaceTrip.eveyDue()); assertFalse(SpaceTrip.eveyDue(today + 1)); assertTrue(SpaceTrip.eveyDue(today + 2))
        // kept through a restart
        SpaceTrip.forget(); SpaceTrip.load(prefs); assertFalse(SpaceTrip.eveyDue(today + 1)); assertTrue(SpaceTrip.eveyDue(today + 2))
    }

    @Test fun eveyChasesHerGyroAcrossOnce() {
        SpaceTrip.load(prefs); val art = SpaceArt(context)
        assertFalse("not at once", space(art, 1f).suited())
        assertFalse(space(art, 3f).suited()); assertTrue(SpaceTrip.eveyDue())
        assertTrue("on her way", space(art, 3f + 5.5f).suited())
        assertTrue("hardly begun, so not yet counted", SpaceTrip.eveyDue())
        assertTrue(space(art, 3f + 7.5f).suited()); assertFalse("she has been", SpaceTrip.eveyDue())
        assertTrue("and still finishes", space(art, 3f + 9.5f).suited())
        assertFalse(space(art, 3f + 15f).suited()); assertFalse(space(art, 3f + 17f).suited())
    }

    @Test fun eveyWaitsForAQuietStretch() {
        SpaceTrip.load(prefs)
        fun passes(leg: SpaceTrip.Leg, lane: Float = SpaceArt.LANE): Boolean { val art = SpaceArt(context); var t = 1f; while (t < 24f) { space(art, t, leg, lane, 90, 195); t += .5f }; return !SpaceTrip.eveyDue() }
        assertFalse("beside a nebula", passes(SpaceTrip.Leg(1f, 2, 0L)))
        assertFalse("other pages", passes(SpaceTrip.Leg(1f, 1, 0L), lane = 0f))
        assertTrue(passes(SpaceTrip.Leg(0f, 1, 0L)))
    }

    /** Opt-in: her visit, in app/build/skies/. Run with SKIES=1. */
    @Test fun eveyFrames() {
        assumeTrue(System.getenv("SKIES") != null)
        val out = File("build/skies").apply { mkdirs() }; SpaceTrip.load(prefs)
        val art = SpaceArt(context); var n = 0
        space(art, 3f, w = 540, h = 1170)
        for (q in listOf(1f, 2.5f, 4.5f, 6.05f, 7.5f, 9.05f, 10.6f, 12f)) FileOutputStream(File(out, "EVEY-${n++}.png")).use { space(art, 3f + q, w = 540, h = 1170).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Opt-in: every sight, and the way between, in app/build/skies/. Run with SKIES=1. */
    @Test fun frames() {
        assumeTrue(System.getenv("SKIES") != null)
        val out = File("build/skies").apply { mkdirs() }
        fun save(b: Bitmap, n: String) = FileOutputStream(File(out, "$n.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val w = 540; val h = 1170
        SpaceTrip.load(prefs)
        val places = (0..400).mapNotNull { n -> SpaceTrip.plan(SpaceTrip.seed, n)?.let { it to n } }.distinctBy { it.first }
        for ((s, n) in places) { val art = SpaceArt(context); for ((i, ms) in listOf(1600L, 2200L, 9000L).withIndex()) { val leg = SpaceTrip.Leg(n - 1f, n, 0L); val b = shot(w, h) { art.draw(it, w.toFloat(), h.toFloat(), ms / 1000f, leg, foot = .84f, now = ms) }; save(b, "$s-$i") } }
        prefs.raw.edit().putInt("space_figure", 50).putInt("space_step", 49).apply(); SpaceTrip.forget(); SpaceTrip.load(prefs)
        val art = SpaceArt(context); art.draw(Canvas(Bitmap.createBitmap(9, 9, Bitmap.Config.ARGB_8888)), 540f, 1170f, 0f, SpaceTrip.Leg(49f, 49, 0L), now = 5_000)
        val on = SpaceTrip.Leg(49f, 50, 5_000L)
        for ((i, ms) in listOf(5_100L, 6_500L, 8_500L, 10_500L, 13_000L, 20_000L).withIndex()) save(shot(w, h) { art.draw(it, w.toFloat(), h.toFloat(), ms / 1000f, on, now = ms) }, "FIGURE-$i")
        val off = SpaceTrip.Leg(50f, 51, 20_100L)
        for ((i, ms) in listOf(21_200L, 21_800L).withIndex()) save(shot(w, h) { art.draw(it, w.toFloat(), h.toFloat(), ms / 1000f, off, now = ms) }, "FIGURE-out$i")
        val st = StarryArt(context)
        for (u in listOf(.4f, 1f)) save(shot(w, h) { st.draw(it, w.toFloat(), h.toFloat(), 0f, u, true) }, "STARS-$u")
        for (t in listOf(1.5f, 3.3f)) save(shot(w, h) { st.draw(it, w.toFloat(), h.toFloat(), 0f, -1f, true); VincentVisits.draw(context, AppTheme.STARRY, it, w.toFloat(), h.toFloat(), t) }, "VINCENT-$t")
    }
}
