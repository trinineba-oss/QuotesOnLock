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
        assertEquals(listOf("Today", "Discover", "Solace", "Settings"), AppMode.addedByEverything.map { it.first })
    }

    @Test fun simplePagesKeepAWayToEverything() {
        // Each simple page reaches its full form, and the full Settings offers the switch back.
        listOf("discoverMore = true", "solaceMore = true", "settingsMore = true", "item(key = \"s-mode\") { ModeSwitch() }", "item(key = \"ss-mode\") { ModeSwitch() }")
            .forEach { assertTrue(it, main.contains(it)) }
        // Every way out of the welcome applies the choice.
        assertEquals(3, Regex("setSimple\\(welcomeSimple\\)").findAll(main).count())
        // Safety stays in sight in Simple: the too-much button and a person to talk to.
        val simpleSolace = main.substringAfter("fun LazyListScope.simpleToolboxPage()").substringBefore("fun LazyListScope.toolboxPage()")
        assertTrue(simpleSolace.contains("tool = \"sos\""))
        assertTrue(simpleSolace.contains("TalkCard()"))
    }
}
