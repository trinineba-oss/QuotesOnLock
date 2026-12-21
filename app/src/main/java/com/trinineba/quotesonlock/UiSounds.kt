package com.trinineba.quotesonlock

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import java.util.Calendar

/**
 * Soft sounds for taps: a chime when a quote is saved, a page turn for the next quote, a small tick for a tab, and so
 * on. They are short, quiet files (about 90 KB together) played through a SoundPool on the touch-sounds channel.
 *
 * They stay silent when the person has turned Soft sounds off, when the phone is on silent or vibrate, when Do Not
 * Disturb is on, on the sleep screen and while breathing ([hush]), and after 10 pm except for the Save chime. While a
 * soundscape is playing they play softer, so they sit behind it.
 */
object UiSounds {
    enum class Cue(val res: IntArray, val level: Float, val atNight: Boolean = false) {
        SAVE(intArrayOf(R.raw.ui_save), 0.55f, atNight = true),
        UNSAVE(intArrayOf(R.raw.ui_unsave), 0.45f),
        /** A recorded page turn; one of two takes at random, so it never sounds mechanical. */
        PAGE(intArrayOf(R.raw.ui_page_a, R.raw.ui_page_b), 0.6f),
        TAB(intArrayOf(R.raw.ui_tab), 0.35f),
        ON(intArrayOf(R.raw.ui_on), 0.35f),
        OFF(intArrayOf(R.raw.ui_off), 0.3f),
        THEME(intArrayOf(R.raw.ui_theme), 0.6f),
        COPY(intArrayOf(R.raw.ui_pop), 0.4f),
        FINISH(intArrayOf(R.raw.ui_finish), 0.6f),
    }

    private var pool: SoundPool? = null
    private val ids = HashMap<Int, Int>()
    private val ready = HashSet<Int>()

    /** Screens that want quiet (the sleep screen, breathing) hold this above zero while they are open. */
    @Volatile var hush = 0

    /** Night starts at ten; from then until six only the Save chime plays. */
    internal fun isLate(hour: Int) = hour >= 22 || hour < 6

    /** Whether a cue may play now; split out so it can be tested without a phone. */
    internal fun allowed(
        enabled: Boolean, ringerNormal: Boolean, dndOn: Boolean, hushed: Boolean, hour: Int, cue: Cue,
    ): Boolean = enabled && ringerNormal && !dndOn && !hushed && (cue.atNight || !isLate(hour))

    /** Loads the sounds in the background, so the first tap is not silent. Safe to call more than once. */
    fun warm(context: Context) {
        if (pool != null) return
        val p = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        p.setOnLoadCompleteListener { _, id, status -> if (status == 0) synchronized(ready) { ready += id } }
        pool = p
        val app = context.applicationContext
        Cue.entries.flatMap { it.res.toList() }.distinct().forEach { res -> ids[res] = p.load(app, res, 1) }
    }

    fun play(context: Context, cue: Cue) {
        val prefs = QuotePrefs(context)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val ringerNormal = audio?.ringerMode?.let { it == AudioManager.RINGER_MODE_NORMAL } ?: true
        val dnd = nm?.currentInterruptionFilter?.let { it != NotificationManager.INTERRUPTION_FILTER_ALL && it != NotificationManager.INTERRUPTION_FILTER_UNKNOWN } ?: false
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (!allowed(prefs.softSounds, ringerNormal, dnd, hush > 0, hour, cue)) return
        warm(context)
        val p = pool ?: return
        val res = cue.res.random()
        val id = ids[res] ?: return
        if (synchronized(ready) { id !in ready }) return
        val under = if (SoundPlayer.state.value.playing) 0.6f else 1f
        val v = cue.level * under
        runCatching { p.play(id, v, v, 1, 0, 1f) }
    }
}

/** Keeps the soft sounds quiet while this screen is showing. */
@Composable
internal fun HushUiSounds() {
    DisposableEffect(Unit) {
        UiSounds.hush++
        onDispose { UiSounds.hush-- }
    }
}
