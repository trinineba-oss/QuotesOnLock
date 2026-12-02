package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PauseTest {
    private fun at(day: Int, hour: Int, minute: Int = 0): Calendar = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, day, hour, minute, 0); set(Calendar.MILLISECOND, 0)
    }

    @Test fun untilTomorrowEndsAtSevenTheNextMorning() {
        val end = Calendar.getInstance().apply { timeInMillis = Pause.nextMorning(at(2, 21, 41)) }
        assertEquals(3, end.get(Calendar.DAY_OF_MONTH))
        assertEquals(Pause.MORNING_HOUR, end.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, end.get(Calendar.MINUTE))
    }

    @Test fun inTheSmallHoursItEndsThisMorning() {
        val end = Calendar.getInstance().apply { timeInMillis = Pause.nextMorning(at(2, 2, 15)) }
        assertEquals(2, end.get(Calendar.DAY_OF_MONTH))
        assertEquals(Pause.MORNING_HOUR, end.get(Calendar.HOUR_OF_DAY))
    }

    @Test fun labels() {
        val now = at(2, 21, 41).timeInMillis
        assertEquals("Paused until tomorrow", Pause.label(Pause.nextMorning(at(2, 21, 41)), now))
        assertEquals("Paused until you turn it back on", Pause.label(Pause.FOREVER, now))
        assertTrue(Pause.label(now + 60 * 60 * 1000L, now).startsWith("Paused until "))
    }
}
