package com.trinineba.quotesonlock

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A backup adds to what you wrote. It never takes any of it away, whatever its age and whichever button is pressed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs = QuotePrefs(context)

    @Before fun work() { runCatching { WorkManager.initialize(context, Configuration.Builder().setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor()).build()) } }

    private fun write(p: QuotePrefs) {
        p.lifelineLetter = "Hold on until morning."; p.lifelineHelps = "Tea\nA walk"; p.lifelinePeople = "Ana 555"; p.lifelineReasons = "Evey"
        p.raw.edit().putString("lifeline_places", "The river").commit()
        p.addLifelineNote("I have been here before"); Worries.add(p, "The rent"); Affirm.toggleKeep(p, "I can begin again.")
        p.readerBookmarks = setOf("books|1"); p.pathsDone = setOf("Calm"); Trails.reached(p, "sea", 3); p.addPath()
    }
    private fun QuotePrefs.addPath() = setPathStep("Grief", 2)

    private fun clear() { prefs.raw.edit().clear().commit() }

    @Test fun anOldBackupErasesNothing() {
        write(prefs)
        val before = prefs.raw.all.toMap()
        // from before the lifeline, the worries or anything else written existed
        val old = """{"app":"quotes-on-lock","format":1,"favorites":[],"custom":[],"settings":{"theme":{"type":"string","value":"snow"}}}"""
        Backup.restoreQuotes(context, old); Backup.restoreSettings(context, old)
        for (k in listOf("lifeline_letter", "lifeline_helps", "lifeline_people", "lifeline_places", "lifeline_reasons", "lifeline_notes", "worries", "affirm_kept", "reader_bookmarks", "paths_done", "trail_progress", "path_step:Grief"))
            assertEquals(k, before.getValue(k), prefs.raw.all[k])
        assertEquals("snow", prefs.raw.getString("theme", null))
    }

    @Test fun everythingComesBackOnANewPhoneEvenKeepingItsSettings() {
        write(prefs)
        Rituals.setNudge(context, prefs, RitualKind.EVENING, 21 * 60)
        Rituals.saveSteps(prefs, RitualKind.MORNING, Rituals.steps(prefs, RitualKind.MORNING).reversed())
        val had = prefs.raw.all.toMap(); val file = Backup.export(context)
        clear()
        val r = Backup.restoreQuotes(context, file)
        assertTrue(r.writingAdded); assertTrue(r.hasSettings)
        for (k in had.keys.filter { !it.startsWith("ritual") }) assertEquals(k, had[k], prefs.raw.all[k])
        Backup.restoreSettings(context, file)
        assertEquals(21 * 60, Rituals.nudge(prefs, RitualKind.EVENING))
        assertEquals(had["ritual_steps_morning"], prefs.raw.getString("ritual_steps_morning", null))
        // a second time changes nothing
        assertFalse(Backup.restoreQuotes(context, file).writingAdded)
    }

    @Test fun twoPhonesAreJoined() {
        write(prefs); val file = Backup.export(context); clear()
        prefs.lifelineLetter = "You wrote this in spring."; prefs.lifelineHelps = "Music\nTea"; Worries.add(prefs, "The car"); prefs.addLifelineNote("It passes")
        Trails.reached(prefs, "sea", 5); prefs.setPathStep("Grief", 1)
        Backup.restoreQuotes(context, file); Backup.restoreSettings(context, file)
        assertEquals("You wrote this in spring.\n\nHold on until morning.", prefs.lifelineLetter)
        assertEquals("Music\nTea\nA walk", prefs.lifelineHelps)
        assertEquals(setOf("The rent", "The car"), Worries.all(prefs).map { it.text }.toSet())
        assertEquals("each can be put down by itself", 2, Worries.all(prefs).map { it.id }.toSet().size)
        assertEquals(setOf("It passes", "I have been here before"), prefs.lifelineNotes.toSet())
        assertEquals(5, Trails.progress(prefs)["sea"]); assertEquals(2, prefs.pathStep("Grief"))
    }

    @Test fun aDamagedPartLeavesWhatIsHere() {
        write(prefs)
        val o = JSONObject(Backup.export(context))
        o.getJSONObject("settings").getJSONObject("worries").put("value", "[{broken"); o.getJSONObject("settings").getJSONObject("lifeline_notes").put("value", "")
        Backup.restoreQuotes(context, o.toString())
        assertEquals(listOf("The rent"), Worries.all(prefs).map { it.text }); assertEquals(listOf("I have been here before"), prefs.lifelineNotes)
    }

    @Test fun aContactInsideALongerOneIsKept() {
        prefs.lifelinePeople = "Tía Ana 555\nMum"; val file = Backup.export(context); clear()
        prefs.lifelinePeople = "Ana 555\nMum"
        Backup.restoreQuotes(context, file); Backup.restoreSettings(context, file)
        assertEquals("Ana 555\nMum\nTía Ana 555", prefs.lifelinePeople)
        // and the other way round, when the backup's is the shorter
        clear(); prefs.lifelinePeople = "Ana 555"; val short = Backup.export(context); clear()
        prefs.lifelinePeople = "Tía Ana 555"
        Backup.restoreQuotes(context, short)
        assertEquals("Tía Ana 555\nAna 555", prefs.lifelinePeople)
        assertFalse(Backup.restoreQuotes(context, short).writingAdded)
    }

    @Test fun bothLettersAreKeptWhole() {
        val theirs = "Dear me,\n\nBreathe.\nBreathe.\n\nLove, me"; val mine = "Dear me,\n\nIt passed before.\n\nLove, me"
        prefs.lifelineLetter = theirs; val file = Backup.export(context); clear()
        prefs.lifelineLetter = mine
        Backup.restoreQuotes(context, file)
        assertEquals(mine + "\n\n" + theirs, prefs.lifelineLetter)
        assertFalse(Backup.restoreQuotes(context, file).writingAdded)
    }

    @Test fun anOldBackupLeavesTheWorryReminderOn() {
        Worries.add(prefs, "The rent"); prefs.worryHour = 17; prefs.worryMinute = 30
        val old = """{"app":"quotes-on-lock","format":1,"settings":{"theme":{"type":"string","value":"snow"}}}"""
        Backup.restoreQuotes(context, old); Backup.restoreSettings(context, old)
        assertEquals(17, prefs.worryHour); assertEquals(30, prefs.worryMinute)
        assertEquals(listOf("The rent"), Worries.all(prefs).map { it.text })
    }

    @Test fun aProblemWithTheFavouritesDoesNotHoldBackWhatYouWrote() {
        write(prefs); val file = Backup.export(context); clear()
        prefs.raw.edit().putString("favorites", "[broken").commit()
        runCatching { Backup.restoreQuotes(context, file) }
        assertEquals("Hold on until morning.", prefs.lifelineLetter); assertEquals("Ana 555", prefs.lifelinePeople)
        assertEquals(listOf("The rent"), Worries.all(prefs).map { it.text })
    }
}
