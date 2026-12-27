package com.trinineba.quotesonlock

import android.speech.tts.Voice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

/** The welcome and the privacy policy say that online voices can be turned off; turned off, none is ever used. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnlineVoiceTest {
    private fun v(name: String, online: Boolean) = Voice(name, Locale.UK, Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, online, emptySet())
    private fun choice(id: String, local: Boolean, network: Boolean) =
        QuoteVoice.VoiceChoice(id, id, if (local) v("$id-local", false) else null, if (network) v("$id-network", true) else null, local)

    private val both = choice("both", local = true, network = true)
    private val onlineOnly = choice("cloud", local = false, network = true)

    @Test fun onUsesTheOnlineVoiceWhileItCanBeReached() {
        assertEquals("both-network", QuoteVoice.voiceFrom(listOf(both), "both", allowed = true, reachable = true)?.name)
        assertEquals("both-local", QuoteVoice.voiceFrom(listOf(both), "both", allowed = true, reachable = false)?.name)
    }

    @Test fun offNeverUsesAnOnlineVoice() {
        assertEquals("both-local", QuoteVoice.voiceFrom(listOf(onlineOnly, both), "both", allowed = false, reachable = true)?.name)
        assertEquals("both-local", QuoteVoice.voiceFrom(listOf(onlineOnly, both), "cloud", allowed = false, reachable = true)?.name)
        assertEquals("both-local", QuoteVoice.voiceFrom(listOf(onlineOnly, both), "", allowed = false, reachable = true)?.name)
        assertNull(QuoteVoice.voiceFrom(listOf(onlineOnly), "cloud", allowed = false, reachable = true))
    }

    @Test fun thePolicyNamesTheSwitchAsSettingsDoes() {
        val name = "Use online voices when connected"
        assertTrue(name in File("src/main/res/raw/privacy.txt").readText())
        assertTrue(name in File("src/main/res/raw/help.txt").readText())
        assertTrue("\"$name\"" in File("src/main/java/com/trinineba/quotesonlock/VoiceSettings.kt").readText())
    }
}
