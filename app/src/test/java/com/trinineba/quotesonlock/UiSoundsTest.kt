package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UiSoundsTest {
    private val raw = File("src/main/res/raw")

    @Test fun softSoundsPlayOnlyWhenThePhoneIsNotSilent() {
        val cue = UiSounds.Cue.TAB
        assertTrue(UiSounds.allowed(enabled = true, ringerNormal = true, dndOn = false, hushed = false, hour = 14, cue = cue))
        assertFalse("switched off", UiSounds.allowed(false, true, false, false, 14, cue))
        assertFalse("silent or vibrate", UiSounds.allowed(true, false, false, false, 14, cue))
        assertFalse("do not disturb", UiSounds.allowed(true, true, true, false, 14, cue))
        assertFalse("sleep screen or breathing", UiSounds.allowed(true, true, false, true, 14, cue))
    }

    @Test fun lateAtNightOnlyTheSaveChimePlays() {
        assertFalse(UiSounds.allowed(true, true, false, false, 23, UiSounds.Cue.PAGE))
        assertFalse(UiSounds.allowed(true, true, false, false, 3, UiSounds.Cue.TAB))
        assertTrue(UiSounds.allowed(true, true, false, false, 23, UiSounds.Cue.SAVE))
        assertTrue(UiSounds.allowed(true, true, false, false, 6, UiSounds.Cue.PAGE))
        assertTrue(UiSounds.allowed(true, true, false, false, 21, UiSounds.Cue.PAGE))
    }

    @Test fun theSoundsStaySmallAndQuiet() {
        val files = raw.listFiles { f -> f.name.startsWith("ui_") }!!.toList()
        assertEquals(10, files.size)
        assertTrue("all ui sounds under 100 KB together", files.sumOf { it.length() } < 100_000)
        UiSounds.Cue.entries.forEach { assertTrue(it.name, it.level in 0.1f..0.7f) }
        assertEquals("two recorded page turns, picked at random", 2, UiSounds.Cue.PAGE.res.size)
    }

    @Test fun thePageCurlStartsFlatAndEndsGone() {
        val (flatStart, flapStart) = curlPolygons(foldLine(0f))
        assertEquals(5, flatStart.size)
        // At the start the flap is a single point at the corner: nothing has peeled yet.
        assertTrue(flapStart.all { it.x == 1f && it.y == 1f })
        assertTrue(foldLine(1f) < 0f)
    }

    @Test fun softSoundsAreASettingThatIsBackedUp() {
        val backup = File("src/main/java/com/trinineba/quotesonlock/Backup.kt").readText()
        assertTrue(backup.contains("\"soft_sounds\""))
        val main = File("src/main/java/com/trinineba/quotesonlock/MainActivity.kt").readText()
        assertTrue(main.contains("Soft sounds"))
    }
}
