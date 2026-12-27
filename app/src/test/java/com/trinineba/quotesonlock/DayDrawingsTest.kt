package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DayDrawingsTest {
    @Test fun everyDrawingOnDiscoverExists() {
        val all = DayDrawings.tales + DayDrawings.things + DayDrawings.ideas
        assertEquals(emptyList<String>(), all.filter { HowScenes.all[it] == null })
        assertEquals(emptyList<String>(), DayDrawings.tales.filter { it !in HowScenes.tales })
        assertEquals(all.size, all.toSet().size)
    }

    @Test fun anotherOneEachDay() {
        assertEquals("Bridges", DayDrawings.of(0, DayDrawings.things))
        for (d in 20_000L..20_030L) assertNotEquals(DayDrawings.of(d, DayDrawings.ideas), DayDrawings.of(d + 1, DayDrawings.ideas))
    }
}
