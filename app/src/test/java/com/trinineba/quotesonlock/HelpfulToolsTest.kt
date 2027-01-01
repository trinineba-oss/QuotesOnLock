package com.trinineba.quotesonlock

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** The sentences, days and lock-screen step of Haven's tools that come from trials of self-help. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HelpfulToolsTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val prefs get() = QuotePrefs(context)

    @Before fun work() {
        runCatching { androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().setExecutor { it.run() }.build()) }
    }

    @Test fun sentencesReadLikeSentences() {
        assertEquals("After I make tea, I'll stand outside for two minutes.", SmallStep.sentence("Stand outside for two minutes", "I make tea"))
        assertEquals("I'll ring Sam.", SmallStep.sentence("I'll ring Sam.", ""))
        assertEquals("After lunch, I'll text one friend hello.", SmallStep.sentence("text one friend hello", "After lunch"))
        // A name keeps its capital.
        assertEquals("After Maya's nap, I'll read two pages.", SmallStep.sentence("Read two pages", "Maya's nap"))
        assertEquals("I'll stretch my arms up once.", SmallStep.sentence("Stretch your arms up once", ""))
        assertEquals("I'll do one thing I've been putting off.", SmallStep.sentence("Do one thing you've been putting off", ""))
        assertEquals("six o'clock", Sentence.spoken(18, 0))
        assertEquals("a quarter to one", Sentence.spoken(12, 45))
        assertEquals("12:20", Sentence.spoken(0, 20))
        StepLevel.entries.flatMap { it.ideas }.forEach { assertTrue(it.title, SmallStep.sentence(it.title, "").matches(Regex("I'll [a-z].*\\."))) }
    }

    @Test fun whatSomeoneNeedsIsPutTogether() {
        assertEquals(
            "When our meetings run past six, I miss dinner with the kids. I'd like to finish by half past five.",
            SayIt.together(SayKind.ASK, "Our meetings run past six", "I miss dinner with the kids.", "To finish by half past five"),
        )
        assertEquals("You asked me to work on Saturday. I'm worn out, so I have to say no this time.", SayIt.together(SayKind.NO, "You asked me to work on Saturday", "I'm worn out", ""))
        assertEquals("I feel left out. It would help to be asked sooner.", SayIt.together(SayKind.FEEL, "", "I feel left out", "To be asked sooner"))
        assertEquals("", SayIt.together(SayKind.ASK, " ", "", ""))
    }

    @Test fun theStepHasItsDayAndItsPlaceOnTheLockScreen() {
        shadowOf(context as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        prefs.enabled = true
        val shade = shadowOf(context.getSystemService(NotificationManager::class.java))
        fun title() = shade.getNotification(1)?.extras?.getCharSequence("android.title")?.toString()
        SmallStep.choose(context, "Wash one cup", "I make tea", onLock = false)
        assertFalse(title() == "My small step today")
        SmallStep.choose(context, "Wash one cup", "I make tea", onLock = true)
        assertEquals("My small step today", title())
        assertEquals(listOf("I did it", "Show my quote"), shade.getNotification(1).actions.map { it.title.toString() })
        // The next quote doesn't push it away.
        QuoteNotifier.show(context, Quote("Be still.", "Someone"))
        assertEquals("My small step today", title())
        SmallStepReceiver().onReceive(context, android.content.Intent(SmallStepReceiver.QUOTE))
        assertFalse(title() == "My small step today")
        assertNotNull(SmallStep.today(prefs))
        SmallStep.felt(context, StepFelt.BETTER)
        assertTrue(SmallStep.today(prefs)!!.answered)
        // Kept for tomorrow: gone today, there the next day, and gone the day after.
        SmallStep.choose(context, "Wash one cup", "", onLock = true, tomorrow = true)
        val day = Rituals.today(RitualKind.EVENING)
        assertNull(SmallStep.today(prefs, day)); assertNotNull(SmallStep.today(prefs, day + 1)); assertNull(SmallStep.today(prefs, day + 2))
        // With the quote card off, the step leaves nothing behind.
        prefs.enabled = false
        SmallStep.choose(context, "Wash one cup", "", onLock = true)
        assertEquals("My small step today", title())
        SmallStep.did(context)
        assertNull(title())
    }

    @Test fun whatWentWellComesFirstNextTime() {
        assertEquals("Wash one cup", SmallStep.offer(StepLevel.LITTLE, 0, listOf("Wash one cup")).first().title)
        StepLevel.entries.forEach { l ->
            val all = (0 until 3).flatMap { SmallStep.offer(l, it, emptyList()) }.map { it.title }
            assertEquals(l.ideas.size, all.toSet().size)
        }
    }

    private fun course(start: Long, vararg nights: Pair<Int, Int>) =
        SleepCourse(start, 420, true, 2, start, start, nights.map { (i, f) -> SleepNight(start + i, f, 0, true) }, "")

    @Test fun theCourseGoesOneStepAtATime() {
        val c = course(100)
        assertEquals(2, SleepBetter.moved(c, 103).step)
        assertEquals(3, SleepBetter.moved(c, 104).step)
        // Two weeks away: the next one, not the last one.
        assertEquals(3, SleepBetter.moved(c, 118).step)
        var x = c
        for (d in 100L..121L) x = SleepBetter.moved(x, d)
        assertEquals(6, x.step)
        assertTrue(SleepBetter.finished(x, 121)); assertFalse(SleepBetter.finished(x, 118))
        val back = SleepCourse.of(SleepBetter.addNight(x, SleepNight(110, 2, 1, true)).json())!!
        assertEquals(listOf(6L, 110L, 2L), listOf(back.step.toLong(), back.nights[0].day, back.nights[0].felt.toLong()))
        assertNull(SleepCourse.of("not one"))
    }

    @Test fun theMorningNoteKnowsWhenToBeQuiet() {
        val c = course(100)
        assertFalse(SleepBetter.noteDue(c, 100)) // there has been no night yet
        assertTrue(SleepBetter.noteDue(c, 101))
        assertFalse(SleepBetter.noteDue(c, 108)) // untouched for a week
        assertFalse(SleepBetter.noteDue(c.with(note = false), 101))
        assertFalse(SleepBetter.noteDue(SleepBetter.addNight(c, SleepNight(101, 0, 0, true)), 101))
    }

    @Test fun nightsAreToldInPlainWords() {
        fun line(vararg n: Pair<Int, Int>, day: Long = 114) = SleepBetter.line(SleepBetter.weeks(course(100, *n), day))
        assertEquals("One good night in the first week, three in the second. It often comes slowly, and unevenly.", line(1 to 0, 2 to 0, 3 to 1, 7 to 2, 9 to 2, 10 to 2, 13 to 0, 14 to 2))
        assertTrue(line(1 to 2, 2 to 0, 3 to 0, 4 to 0, 9 to 0, 10 to 0, 11 to 1, 12 to 0).startsWith("One good night in the first week, none in the second."))
        assertTrue(line(1 to 0, 2 to 0, 3 to 0, 4 to 0, 9 to 0, 10 to 0, 11 to 1, 12 to 0).contains("ask for some help"))
        assertTrue(line(2 to 2, day = 103).endsWith("It's early yet."))
        // The first morning of a new week isn't a bad week.
        assertTrue(line(1 to 2, 2 to 2, 3 to 0, 4 to 0, 8 to 0, day = 108).startsWith("Two good nights so far"))
        assertEquals(emptyList<Any>(), SleepBetter.weeks(course(100), 100))
        assertEquals(3, SleepBetter.weeks(course(100), 160).size)
    }

    @Test fun aThoughtIsComparedGently() {
        assertNull(trueLine(3, null))
        (0..4).forEach { a -> (0..4).forEach { b -> assertFalse(trueLine(a, b)!!.contains("should")) } }
    }

    @Test fun aWorryKeepsItsPlanThroughABackup() {
        prefs.worries = null
        Worries.add(prefs, "The car won't pass")
        Worries.plan(prefs, Worries.all(prefs)[0].id, "Tomorrow morning, I'll ring the garage.")
        SleepBetter.save(context, course(100, 1 to 2)); SmallStep.keep(prefs, "Wash one cup")
        WorryPlan.setWhere(prefs, 2)
        assertTrue(WorryPlan.sentence(prefs).startsWith("If I start worrying when it goes quiet, then I'll say"))
        val file = Backup.export(context)
        prefs.worries = null
        prefs.raw.edit().putString("sleep_course", null).putString("small_kept", null).apply()
        Backup.restoreQuotes(context, file)
        assertEquals("Tomorrow morning, I'll ring the garage.", Worries.all(prefs)[0].plan)
        assertEquals(1, SleepBetter.get(prefs)!!.nights.size)
        assertEquals(listOf("Wash one cup"), SmallStep.kept(prefs))
    }

    /** What the tools may claim, and the questions that must come first. */
    @Test fun theToolsPromiseNoMoreThanIsKnown() {
        val dir = File("src/main/java/com/trinineba/quotesonlock")
        val all = listOf("SmallStep.kt", "SleepBetter.kt", "WorkItThrough.kt", "SayAndDream.kt", "HelpfulParts.kt").associateWith { File(dir, it).readText() }
        all.forEach { (name, text) -> listOf("clinically proven", "cure", "treats", "streak").forEach { assertFalse("$name says $it", text.contains("$it ", ignoreCase = true)) } }
        listOf("Bipolar", "Epilepsy", "Sleep apnea", "driving", "Pregnant").forEach { assertTrue(it, all["SleepBetter.kt"]!!.contains(it)) }
        assertTrue(all["SayAndDream.kt"]!!.split("TalkCard()").size >= 3)
    }
}
