package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The research-led changes: matched loudness, a slow sleep fade, the sleep screen's order and Dim at night. */
class NightSleepSoundTest {
    @Test fun everySoundIsMatchedWithoutBeingTurnedUp() {
        Soundscape.entries.forEach { s ->
            assertTrue("${s.key} gain ${s.gain}", s.gain in 0.05f..1f)
            // The level each one plays at, in dB, lands within 1.5 dB of the shared loudness.
            val played = s.loudness + 20f * kotlin.math.log10(s.gain)
            assertTrue("${s.key} plays at $played LUFS", kotlin.math.abs(played - SoundLevels.TARGET_LUFS) <= 1.5f)
        }
        // Louder recordings are turned down more.
        assertTrue(Soundscape.WAVES.gain < Soundscape.FIRE.gain)
    }

    @Test fun theSleepTimerFadesSlowly() {
        assertEquals(10, SleepFade.fadeMinutes(30))
        assertEquals(10, SleepFade.fadeMinutes(90))
        assertEquals(5, SleepFade.fadeMinutes(15))
        assertEquals(1, SleepFade.fadeMinutes(2))
        assertEquals(SleepFade.MAX_MS, SleepFade.fadeMs(0))
    }

    @Test fun theSleepScreenEndsBlackWithTheQuoteLast() {
        assertEquals(0f, SleepDim.black(0f), 0f)
        assertEquals(1f, SleepDim.black(1f), 0f)
        assertEquals(0f, SleepDim.clock(0.6f), 0f)
        assertTrue("the quote outlasts the clock", SleepDim.quote(0.6f) > 0.8f)
        assertEquals(0f, SleepDim.quote(1f), 0f)
    }

    @Test fun nightIsNineToSix() {
        assertTrue(NightLight.isNight(21))
        assertTrue(NightLight.isNight(2))
        assertFalse(NightLight.isNight(6))
        assertFalse(NightLight.isNight(14))
    }

    @Test fun theNewScenesAreThere() {
        val names = SoundScenes.all.map { it.name }
        listOf("Reading nook", "Deep sleep", "Temple night").forEach { assertTrue(it, it in names) }
        assertEquals(AppTheme.NOOK, AppTheme.fromKey("nook"))
    }
}
