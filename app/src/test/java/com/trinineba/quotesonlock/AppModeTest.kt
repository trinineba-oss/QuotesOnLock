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

    @Test fun simplePagesKeepAWayToEverything() {
        // Each simple page reaches its full form, and the full Settings offers the switch back.
        listOf("discoverMore = true", "solaceMore = true", "item(key = \"s-mode\") { ModeSwitch() }", "item(key = \"ss-mode\") { ModeSwitch() }")
            .forEach { assertTrue(it, main.contains(it)) }
        // Simple Settings has nothing hidden: every page of it is one tap away.
        val simpleSettings = main.substringAfter("fun LazyListScope.simpleSettingsPage()").substringBefore("fun LazyListScope.settingsPage()")
        listOf("SCHEDULE", "THEMES", "QUOTES", "ABOUT").forEach { assertTrue(it, simpleSettings.contains("page = Page.$it")) }
        // The welcome doesn't ask: whoever is new stays in Simple, and only the switch (with its dialog) changes it.
        assertEquals(setOf("setSimple(on: Boolean)", "setSimple(false)", "setSimple(true)"), Regex("setSimple\\([^)]*\\)").findAll(main).map { it.value }.toSet())
        assertFalse(main.substringAfter("WelcomeFlow(").substringBefore("        return\n").contains("AppMode"))
        // Safety stays in sight in Simple: the too-much button and a person to talk to.
        val simpleSolace = main.substringAfter("fun LazyListScope.simpleToolboxPage()").substringBefore("fun LazyListScope.toolboxPage()")
        val top = main.substringAfter("fun LazyListScope.havenTop()").substringBefore("fun LazyListScope.simpleToolboxPage()")
        assertTrue(simpleSolace.contains("havenTop()"))
        assertTrue(main.substringAfter("fun LazyListScope.toolboxPage()").substringBefore("fun LazyListScope.aboutPage()").contains("havenTop()"))
        assertTrue(simpleSolace.contains("TalkCard()"))
        // The too-much card is the first card in both modes, and sleep has one way in (a shortcut).
        assertTrue(top.contains("HavenSosCard { tool = \"sos\" }"))
        assertTrue(top.contains("tool = \"sleephub\""))
    }

    @Test fun pauseOnlyWhereThereIsSomethingToPause() {
        // Pause lives inside the lock-screen card, shown while it's on (or already paused), never as its own row.
        assertTrue(!main.contains("PauseRow()"))
        assertEquals(2, Regex("if \\(enabled \\|\\| pausedUntil != 0L\\) PauseLine\\(\\)").findAll(main).count())
    }
}
