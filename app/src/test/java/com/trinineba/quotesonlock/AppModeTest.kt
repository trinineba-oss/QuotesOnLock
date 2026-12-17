package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppModeTest {
    private val main = File("src/main/java/com/trinineba/quotesonlock/MainActivity.kt").readText()

    @Test fun newPeopleStartSimpleAndExistingPeopleKeepEverything() {
        assertTrue(AppMode.initial(welcomeDone = false))
        assertFalse(AppMode.initial(welcomeDone = true))
    }

    @Test fun theEssayOfTheDayChangesDailyAndIsSafeWhenEmpty() {
        val list = listOf("a", "b", "c")
        assertEquals("a", AppMode.ofTheDay(list, 3))
        assertEquals("b", AppMode.ofTheDay(list, 4))
        assertEquals("c", AppMode.ofTheDay(list, 365))
        assertNull(AppMode.ofTheDay(emptyList<String>(), 10))
    }

    @Test fun everythingListsEachPage() {
        assertEquals(listOf("Today", "Discover", "Haven", "Settings"), AppMode.addedByEverything.map { it.first })
    }

    @Test fun simpleModeHasRetiredAndNothingIsLost() {
        // Everyone gets the one app; anyone who had Simple on lands in it.
        assertTrue(main.contains("var simple by remember { AppMode.set(prefs, false); mutableStateOf(false) }"))
        val settings = main.substringAfter("fun LazyListScope.settingsPage()").substringBefore("fun LazyListScope.quotesPage()")
        assertFalse(settings.contains("ModeSwitch"))
        // Help stays in sight on Haven, above everything folded away.
        val haven = main.substringAfter("fun LazyListScope.havenPage()").substringBefore("fun LazyListScope.aboutPage()")
        assertTrue(haven.contains("NeedHelpCard { tool = \"sos\" }"))
        assertTrue(haven.indexOf("NeedHelpCard") < haven.indexOf("if (solaceMore)"))
        // Both ways out of the welcome go through begin(), which applies both choices.
        assertEquals(2, Regex("begin \\{").findAll(main).count())
        assertTrue(main.contains("prefs.intervalMinutes = welcomeOften"))
    }

    @Test fun setupOffersAFewPicturesForEachMoodAndThreePaces() {
        Setup.moods.forEach { (mood, picks) -> assertTrue(mood, picks.size in 2..3) }
        assertEquals(listOf(1440L, 360L, 60L), Setup.often.map { it.first })
        assertEquals("once a day", Setup.oftenWords(1440))
        assertEquals("every 6 hours", Setup.oftenWords(360))
    }

    @Test fun pauseOnlyWhereThereIsSomethingToPause() {
        // Pause lives inside Settings' lock-screen card, shown while it's on (or already paused), never as its own row.
        assertTrue(!main.contains("PauseRow()"))
        assertEquals(1, Regex("if \\(enabled \\|\\| pausedUntil != 0L\\) PauseLine\\(\\)").findAll(main).count())
    }
}
