package com.trinineba.quotesonlock

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer

/** What the app puts back by itself: sounds after a call, and the lock-screen quote after an update. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InterruptionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before fun work() { runCatching { WorkManager.initialize(context, Configuration.Builder().setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor()).build()) } }

    private fun playing() = SoundPlayer.state.value.playing

    @Test fun soundsCarryOnAfterACallButNotAfterYouPausedThem() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(600_000, 0) }
        val service = Robolectric.buildService(SoundService::class.java, Intent(context, SoundService::class.java).setAction(SoundService.ACTION_MIX).putExtra(SoundService.EXTRA_MIX, "rain:0.80")).create()
        fun send(action: String) { service.get().onStartCommand(Intent(context, SoundService::class.java).setAction(action), 0, 1) }
        service.startCommand(0, 1)
        assertTrue("rain is playing", playing())
        val focus = shadowOf(context.getSystemService(AudioManager::class.java)).lastAudioFocusRequest.listener
        focus.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT); assertFalse("quiet for the call", playing())
        focus.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN); assertTrue("back after it", playing())
        // paused by hand during the call: it stays paused
        focus.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT); send(SoundService.ACTION_PAUSE)
        focus.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN); assertFalse("still paused", playing())
        // another app took over for good
        send(SoundService.ACTION_RESUME); assertTrue(playing())
        focus.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS); focus.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN); assertFalse(playing())
    }

    @Test fun theQuoteIsBackAfterAnUpdate() {
        val prefs = QuotePrefs(context); prefs.enabled = true; prefs.currentText = "Our strength grows out of our weakness."; prefs.currentAuthor = "Ralph Waldo Emerson"
        val shown = shadowOf(context.getSystemService(NotificationManager::class.java))
        BootReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED)); assertEquals(1, shown.size())
        assertTrue(context.packageManager.queryBroadcastReceivers(Intent(Intent.ACTION_MY_PACKAGE_REPLACED).setPackage(context.packageName), 0).any { it.activityInfo.name.endsWith("BootReceiver") })
    }
}
