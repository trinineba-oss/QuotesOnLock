package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AudioFilesTest {
    private val packs = File("../packs")
    private fun files(pack: String) = File(packs, "$pack/src/main/assets").let { root -> root.walk().filter { it.isFile }.map { it.relativeTo(root).path }.toList() }

    @Test fun everySoundHasItsOwnPackWithItsOneFile() {
        Soundscape.entries.forEach { assertEquals(it.key, listOf(it.file), files("snd_" + it.key)) }
    }

    @Test fun noPackIsLeftWithoutAUse() {
        assertEquals(Soundscape.entries.map { "snd_" + it.key }.toSet() + "voice", packs.listFiles()!!.filter { it.isDirectory }.map { it.name }.toSet())
    }

    /** What makes the app small: a sound is a couple of megabytes at most, and all of them together stay near forty. */
    @Test fun theSoundsStaySmall() {
        val sizes = Soundscape.entries.associate { it.key to File(packs, "snd_${it.key}/src/main/assets/${it.file}").length() }
        assertEquals(emptyMap<String, Long>(), sizes.filterValues { it > 3_000_000 })
        assertTrue("${sizes.values.sum()}", sizes.values.sum() < 42_000_000)
    }
}
