package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SpiritsTest {
    private fun raw(name: String) = File("src/main/res/raw/$name").readLines()

    @Test
    fun everyEntryIsATaleWithAdviceUnderEachHeading() {
        val titles = raw("ideas.txt").filter { it.startsWith("folk") || it.startsWith("myth") }.map { it.split('|')[1] }.toSet()
        val all = Spirits.parse(raw("spirits.txt").asSequence())
        assertTrue(all.size >= 35)
        assertEquals("no title twice", raw("spirits.txt").count { it.isNotBlank() && !it.startsWith("#") }, all.size)
        for ((title, tips) in all) {
            assertTrue("$title is in ideas.txt", title in titles)
            assertTrue("$title has advice", tips.isNotEmpty())
            for (t in tips) {
                assertTrue("$title: ${t.at}", t.at.length in 2..60 && t.at.first().isUpperCase() && !t.at.endsWith("."))
                assertTrue("$title: ${t.advice}", t.advice.length in 12..330 && t.advice.last() in ".!?\"")
                assertTrue("$title: one = to a tip", '=' !in t.advice)
            }
        }
    }

    @Test
    fun theCaribbeanSpiritsAllHaveSome() {
        val all = Spirits.parse(raw("spirits.txt").asSequence())
        for (t in listOf("Papa Bois", "Mama Dlo", "La Diablesse", "The Soucouyant", "The Douens", "The Lagahoo", "The Moko Jumbie", "The Rolling Calf", "The Bacoo", "Jumbies", "Duppies", "Ol' Higue", "The Moongazer", "River Mumma")) {
            assertTrue(t, all[t].orEmpty().isNotEmpty())
        }
    }
}
