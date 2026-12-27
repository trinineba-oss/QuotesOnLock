package com.trinineba.quotesonlock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** How a sound is grouped on the Sounds screen. */
enum class SoundKind(val heading: String) {
    NATURE("Nature"), PLACES("Places"), LOFI("Lofi"), QUIET("Steady and still"), FREQUENCY("Frequencies"), MUSIC("Music");

    /** Loops that must repeat exactly, beat for beat or cycle for cycle, rather than crossfade from a random point. */
    val exact: Boolean get() = this == MUSIC || this == LOFI || this == FREQUENCY
}

/**
 * The calming sounds: each a seamless stereo loop in res/raw, shown with artwork and, in Calm, the matching
 * calm scene behind the app ([scene]). The [SoundKind.MUSIC] ones are whole pieces that start again after a pause.
 */
enum class Soundscape(
    val key: String,
    val label: String,
    /** The recording, in its own pack under packs/ (see [AudioFiles]). */
    val file: String,
    @DrawableRes val art: Int,
    val scene: AppTheme,
    val kind: SoundKind = SoundKind.NATURE,
    /** A few words on where it was recorded or what it is, under the name. */
    val note: String = "",
    /** How loud the recording is (integrated loudness in LUFS, measured with ffmpeg's ebur128), so all can play equally loud. */
    val loudness: Float = SoundLevels.TARGET_LUFS,
) {
    RAIN("rain", "Rain on the window", "sounds/rain.webm", R.drawable.rain_night_frame, AppTheme.RAIN_NIGHT, note = "Drops on the glass on a rainy night", loudness = -23.8f),
    TENT("tent", "Rain on a tent", "sounds/tent.webm", R.drawable.rain_frame, AppTheme.RAIN, note = "A campground in California", loudness = -25.9f),
    LEAVES("leaves", "Rain on leaves", "sounds/leaves.webm", R.drawable.paint_autumnriver_frame, AppTheme.P_AUTUMN, note = "A valley of fallen leaves, Lithuania", loudness = -26.0f),
    STORM("storm", "Distant storm", "sounds/storm.webm", R.drawable.space_frame, AppTheme.RAIN_NIGHT, note = "Summer thunder on the Rhine", loudness = -26.0f),
    WAVES("waves", "Waves on the shore", "sounds/waves.webm", R.drawable.paint_bigsur_frame, AppTheme.P_BIGSUR, note = "The Baltic at Rewal", loudness = -26.0f),
    STREAM("stream", "Mountain stream", "sounds/stream.webm", R.drawable.water_frame, AppTheme.WATER, note = "Near Talasnal, Portugal", loudness = -26.0f),
    FALLS("falls", "Waterfall", "sounds/falls.webm", R.drawable.paint_maroon_frame, AppTheme.P_MAROON, note = "Bull Creek, Texas", loudness = -26.0f),
    WIND("wind", "Wind in the trees", "sounds/wind.webm", R.drawable.paint_plains_frame, AppTheme.P_PLAINS, note = "Dry oak leaves, Yorkshire", loudness = -26.0f),
    FIRE("fire", "Campfire", "sounds/fire.webm", R.drawable.candle_frame, AppTheme.CANDLE, note = "At dusk, British Columbia", loudness = -26.0f),
    FOREST("forest", "Night crickets", "sounds/forest.webm", R.drawable.fireflies_frame, AppTheme.FIREFLIES, note = "A summer night in Provence", loudness = -26.0f),
    FROGS("frogs", "Frogs on a summer night", "sounds/frogs.webm", R.drawable.paint_lakedusk_frame, AppTheme.P_LAKEDUSK, note = "A lake in Lithuania", loudness = -25.9f),
    BIRDS("birds", "Dawn chorus", "sounds/birds.webm", R.drawable.paint_tetons_frame, AppTheme.P_TETONS, note = "A forest in North Carolina", loudness = -26.0f),
    CAFE("cafe", "Café in the afternoon", "sounds/cafe.webm", R.drawable.bookshop_frame, AppTheme.BOOKSHOP, SoundKind.PLACES, "Malá Strana, Prague", loudness = -26.0f),
    TRAIN("train", "Night train", "sounds/train.webm", R.drawable.lanterns_frame, AppTheme.LANTERNS, SoundKind.PLACES, "A couchette, Munich to Rome", loudness = -26.0f),
    UMBRELLA("umbrella", "Rain on an umbrella", "sounds/umbrella.webm", R.drawable.clouds_frame, AppTheme.CLOUDS, SoundKind.PLACES, "A street in Innsbruck", loudness = -26.0f),
    CHIMES("chimes", "Glass wind chimes", "sounds/chimes.webm", R.drawable.blossom_frame, AppTheme.BLOSSOM, SoundKind.PLACES, "Byōdō-ji temple, Japan", loudness = -26.0f),
    RIVER("river", "River at night", "sounds/river.webm", R.drawable.moors_frame, AppTheme.MOORS, SoundKind.PLACES, "The River Holme, Yorkshire", loudness = -25.9f),
    NIGHTSTORM("nightstorm", "Night storm", "sounds/nightstorm.webm", R.drawable.rain_night_frame, AppTheme.RAIN_NIGHT, SoundKind.PLACES, "Rain and thunder, Minas Gerais, Brazil", loudness = -26.0f),
    LOFI_WINDOW("lofi_window", "Rainy window", "sounds/lofi_window.ogg", R.drawable.nook_frame, AppTheme.NOOK, SoundKind.LOFI, "Slow, warm keys, 72 bpm", loudness = -26.0f),
    LOFI_NIGHT("lofi_night", "Late night", "sounds/lofi_night.ogg", R.drawable.attic_frame, AppTheme.ATTIC, SoundKind.LOFI, "Soft and dusky, 78 bpm", loudness = -26.0f),
    LOFI_SUNDAY("lofi_sunday", "Sunday morning", "sounds/lofi_sunday.ogg", R.drawable.living_kiss_frame, AppTheme.L_KISS, SoundKind.LOFI, "Light, a little brighter, 84 bpm", loudness = -26.0f),
    BROWN("brown", "Brown noise", "sounds/brown.webm", R.drawable.aurora_frame, AppTheme.SPACE, SoundKind.QUIET, "Deep and even, for focus or sleep", loudness = -28.0f),
    BOWL("bowl", "Singing bowls", "sounds/bowl.webm", R.drawable.zen_frame, AppTheme.ZEN, SoundKind.QUIET, "Slow rings that fade away", loudness = -27.0f),
    DELTA("delta", "Delta · for sleep", "sounds/delta.ogg", R.drawable.space_frame, AppTheme.SPACE, SoundKind.FREQUENCY, "Binaural, 2 Hz beat, headphones", loudness = -26.0f),
    THETA("theta", "Theta · drifting", "sounds/theta.ogg", R.drawable.aurora_frame, AppTheme.AURORA, SoundKind.FREQUENCY, "Binaural, 6 Hz beat, headphones", loudness = -26.0f),
    ALPHA("alpha", "Alpha · calm focus", "sounds/alpha.ogg", R.drawable.starry_frame, AppTheme.STARRY, SoundKind.FREQUENCY, "Binaural, 10 Hz beat, headphones", loudness = -26.0f),
    HZ432("hz432", "Drone at 432", "sounds/hz432.ogg", R.drawable.lavender_frame, AppTheme.LAVENDER, SoundKind.FREQUENCY, "A warm, slowly breathing chord", loudness = -26.0f),
    HZ528("hz528", "Drone at 528", "sounds/hz528.ogg", R.drawable.bamboo_frame, AppTheme.BAMBOO, SoundKind.FREQUENCY, "Bright and open", loudness = -26.0f),
    OM("om", "Om", "sounds/om.ogg", R.drawable.candle_frame, AppTheme.CANDLE, SoundKind.FREQUENCY, "A low hum at 136 Hz, like a held chant", loudness = -26.0f),
    SATIE("satie", "Satie: Gymnopédie No. 1", "sounds/satie.webm", R.drawable.lavender_frame, AppTheme.LAVENDER, SoundKind.MUSIC, "Gregor Horvath, piano", loudness = -25.0f),
    BACH("bach", "Bach: Aria from the Goldberg Variations", "sounds/bach.webm", R.drawable.starry_frame, AppTheme.AURORA, SoundKind.MUSIC, "Kimiko Ishizaka, piano", loudness = -25.0f),
    NOCTURNE("nocturne", "Chopin: Nocturne Op. 9 No. 2", "sounds/nocturne.webm", R.drawable.starry_frame, AppTheme.STARRY, SoundKind.MUSIC, "Aaron Dunn, piano", loudness = -25.0f),
    MOONLIGHT("moonlight", "Beethoven: Moonlight Sonata", "sounds/moonlight.ogg", R.drawable.snow_frame, AppTheme.SNOW, SoundKind.MUSIC, "Paul Pitman, piano", loudness = -25.9f);

    val music: Boolean get() = kind == SoundKind.MUSIC

    /** Repeats exactly (music, lofi and tones) instead of crossfading from a random point. */
    val exactLoop: Boolean get() = kind.exact

    /** A binaural beat: works only with headphones. */
    val binaural: Boolean get() = this == DELTA || this == THETA || this == ALPHA

    /** The volume that brings this recording to the shared loudness, so switching sounds never jumps. */
    val gain: Float get() = SoundLevels.gain(loudness)

    companion object {
        fun fromKey(key: String?): Soundscape? = entries.firstOrNull { it.key == key }
    }
}

/** A ready-made mix with a name: tap it and it plays. */
data class SoundScene(val name: String, val layers: List<SoundLayer>)

object SoundScenes {
    private fun scene(name: String, vararg l: Pair<Soundscape, Float>) = SoundScene(name, l.map { SoundLayer(it.first, it.second) })

    val all = listOf(
        scene("Rain on a cabin", Soundscape.TENT to 0.9f, Soundscape.FIRE to 0.4f),
        scene("Night by the sea", Soundscape.WAVES to 0.9f, Soundscape.FOREST to 0.3f),
        scene("Forest at dawn", Soundscape.BIRDS to 0.8f, Soundscape.STREAM to 0.35f, Soundscape.WIND to 0.2f),
        scene("Fireside", Soundscape.FIRE to 0.9f, Soundscape.RAIN to 0.3f),
        scene("Autumn walk", Soundscape.LEAVES to 0.85f, Soundscape.WIND to 0.3f),
        scene("By the falls", Soundscape.FALLS to 0.7f, Soundscape.BIRDS to 0.35f),
        scene("Summer night", Soundscape.FROGS to 0.55f, Soundscape.FOREST to 0.7f),
        scene("Storm far away", Soundscape.STORM to 0.85f, Soundscape.RAIN to 0.4f),
        scene("Deep focus", Soundscape.BROWN to 0.7f, Soundscape.RAIN to 0.3f),
        // The three most-watched kinds of relaxation video: a cosy room in the rain with soft piano,
        // steady noise for sleep, and rain with a singing bowl.
        scene("Reading nook", Soundscape.RAIN to 0.8f, Soundscape.FIRE to 0.4f, Soundscape.SATIE to 0.3f),
        scene("Deep sleep", Soundscape.BROWN to 0.6f, Soundscape.WAVES to 0.3f),
        scene("Temple night", Soundscape.RAIN to 0.6f, Soundscape.BOWL to 0.5f),
        scene("Café in the rain", Soundscape.CAFE to 0.7f, Soundscape.UMBRELLA to 0.6f),
        scene("Study session", Soundscape.LOFI_WINDOW to 0.75f, Soundscape.UMBRELLA to 0.4f),
        scene("Sleeper train", Soundscape.TRAIN to 0.85f, Soundscape.RAIN to 0.3f),
    )

    /** The scene this mix is, if it's one of them (the same sounds, whatever the volumes). */
    fun matching(layers: List<SoundLayer>): SoundScene? =
        all.firstOrNull { sc -> sc.layers.map { it.sound }.toSet() == layers.map { it.sound }.toSet() }
}

/** Matching loudness, so every sound plays equally loud and switching between them never jumps. */
object SoundLevels {
    /** The shared loudness. The quietest recording (the campfire) sits just under it and plays at full volume. */
    const val TARGET_LUFS = -28f

    /** The volume (0–1) that brings a recording of [lufs] to [TARGET_LUFS]: louder ones are turned down, never up. */
    fun gain(lufs: Float): Float = Math.pow(10.0, ((TARGET_LUFS - lufs) / 20f).toDouble()).toFloat().coerceIn(0.05f, 1f)
}

/** How the sleep timer ends: the sound fades out slowly, so nothing wakes the listener. */
object SleepFade {
    /** The longest fade: ten minutes. */
    const val MAX_MS = 10 * 60_000L

    /** How long the fade at the end of a timer of [totalMs] lasts: ten minutes, or a third of a short timer (at least one). */
    fun fadeMs(totalMs: Long): Long = if (totalMs <= 0L) MAX_MS else (totalMs / 3).coerceIn(60_000L, MAX_MS)

    /** The fade in whole minutes, for the screen. */
    fun fadeMinutes(timerMinutes: Int): Int = (fadeMs(timerMinutes * 60_000L) / 60_000L).toInt()
}

/** One sound in a mix, with its own volume (0–1) under the overall volume. */
data class SoundLayer(val sound: Soundscape, val volume: Float = 0.8f)

/** A mix: up to [MAX_LAYERS] sounds playing together. Stored as "key:volume,key:volume". */
object SoundMix {
    const val MAX_LAYERS = 3

    fun encode(layers: List<SoundLayer>): String = layers.joinToString(",") { "${it.sound.key}:${"%.2f".format(java.util.Locale.US, it.volume)}" }

    fun decode(raw: String?): List<SoundLayer> = raw.orEmpty().split(',').mapNotNull { part ->
        val sound = Soundscape.fromKey(part.substringBefore(':')) ?: return@mapNotNull null
        SoundLayer(sound, part.substringAfter(':', "0.8").toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.8f)
    }.distinctBy { it.sound }.take(MAX_LAYERS)

    /** A short name for a mix: "Rain on the window + Campfire". */
    fun label(layers: List<SoundLayer>): String = layers.joinToString(" + ") { it.sound.label }
}

/** A mix the user saved by name. */
data class SavedMix(val name: String, val layers: List<SoundLayer>)

/** What's playing, for the screens to show. [endsAt] is in elapsedRealtime, 0 when there's no timer. */
data class SoundState(
    val layers: List<SoundLayer> = emptyList(),
    val playing: Boolean = false,
    val endsAt: Long = 0L,
    val forBreathe: Boolean = false,
) {
    /** The first sound of the mix: it names the mix and chooses the calm scene. */
    val sound: Soundscape? get() = layers.firstOrNull()?.sound
}

/** The app's handle on the sound service: every call is a small intent, the service does the work. */
object SoundPlayer {
    internal val mutable = MutableStateFlow(SoundState())
    val state: StateFlow<SoundState> = mutable

    /** Plays [sound] on its own (replacing any mix) with the saved timer, or none for Breathe. */
    fun play(context: Context, sound: Soundscape, forBreathe: Boolean = false) =
        playMix(context, listOf(SoundLayer(sound, 1f)), forBreathe)

    /** Plays a whole mix, replacing what was playing; [minutes] sets this mix's own timer (else the saved one). */
    fun playMix(context: Context, layers: List<SoundLayer>, forBreathe: Boolean = false, minutes: Int? = null) {
        if (layers.isEmpty()) return stop(context)
        send(context, SoundService.ACTION_MIX) {
            putExtra(SoundService.EXTRA_MIX, SoundMix.encode(layers.take(SoundMix.MAX_LAYERS)))
            putExtra(SoundService.EXTRA_BREATHE, forBreathe)
            if (minutes != null) putExtra(SoundService.EXTRA_MINUTES, minutes)
        }
    }

    /** Lets what's playing fade slowly to silence over [minutes] (after a sleep session), then stop. */
    fun fadeOut(context: Context, minutes: Int) {
        if (state.value.layers.isNotEmpty()) send(context, SoundService.ACTION_FADE) { putExtra(SoundService.EXTRA_MINUTES, minutes) }
    }

    /** Fifteen more minutes before the sounds fade out. */
    fun extend(context: Context) {
        if (state.value.layers.isNotEmpty()) send(context, SoundService.ACTION_EXTEND)
    }

    /**
     * Tap on a sound card: adds it to what's playing (up to three), or takes it out if it's already there.
     * With nothing playing, it simply starts. Returns false when the mix is already full.
     */
    fun toggleLayer(context: Context, sound: Soundscape): Boolean {
        val s = state.value
        val layers = s.layers
        return when {
            layers.isEmpty() || s.forBreathe -> { play(context, sound); true }
            layers.any { it.sound == sound } -> {
                val rest = layers.filter { it.sound != sound }
                if (rest.isEmpty()) stop(context) else playMix(context, rest)
                true
            }
            layers.size >= SoundMix.MAX_LAYERS -> false
            else -> {
                // A new layer joins a little quieter than the first, so the mix stays soft.
                playMix(context, layers + SoundLayer(sound, 0.6f))
                true
            }
        }
    }

    /** Changes one layer's volume while it plays. */
    fun setLayerVolume(context: Context, sound: Soundscape, volume: Float) {
        val layers = state.value.layers.map { if (it.sound == sound) it.copy(volume = volume) else it }
        mutable.value = state.value.copy(layers = layers)
        send(context, SoundService.ACTION_VOLUMES) { putExtra(SoundService.EXTRA_MIX, SoundMix.encode(layers)) }
    }

    /** Pause or resume the whole mix. */
    fun togglePlaying(context: Context) {
        val s = state.value
        if (s.layers.isEmpty()) return
        if (s.playing) pause(context) else resume(context)
    }

    fun pause(context: Context) = send(context, SoundService.ACTION_PAUSE)
    fun resume(context: Context) = send(context, SoundService.ACTION_RESUME)
    fun stop(context: Context) {
        if (state.value.layers.isNotEmpty()) send(context, SoundService.ACTION_STOP)
    }

    /** Re-reads the volume and timer from the settings (after the user changes them). */
    fun settingsChanged(context: Context) {
        if (state.value.layers.isNotEmpty()) send(context, SoundService.ACTION_SETTINGS)
    }

    private fun send(context: Context, action: String, extras: Intent.() -> Unit = {}) {
        val intent = Intent(context, SoundService::class.java).setAction(action).apply(extras)
        runCatching { ContextCompat.startForegroundService(context, intent) }
    }
}

/**
 * Plays a mix of up to three sounds in the foreground (so it keeps going with the screen off), each with its own
 * volume and all matched to one loudness. It fades in over five seconds; a sleep timer fades it out slowly over its
 * last minutes (see [SleepFade]); and a notification can pause, stop or add time.
 *
 * Nature sounds never simply jump back to the start: near the end of a loop the next pass starts at a new point
 * and the two crossfade over a few seconds, so the repeat is hard to hear. Music plays whole and repeats, and when
 * it plays with other sounds it can sit behind them, softer and muffled, as if from another room.
 */
class SoundService : Service() {
    private val voices = LinkedHashMap<Soundscape, Voice>()
    private var layers: List<SoundLayer> = emptyList()
    private var playing = false
    private var forBreathe = false
    private var endsAt = 0L
    private var pausedLeft = 0L
    private var fadeMs = SleepFade.MAX_MS
    private var fadeInFrom = 0L
    private var ducked = false
    private val handler = Handler(Looper.getMainLooper())
    private var focus: AudioFocusRequest? = null
    private var noisyRegistered = false
    /** Paused by a call or another short interruption, not by the listener: it carries on by itself afterwards. */
    private var interrupted = false

    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val prefs by lazy { QuotePrefs(this) }

    private val tick = object : Runnable {
        override fun run() {
            if (!playing) return
            if (endsAt > 0 && endsAt - SystemClock.elapsedRealtime() <= 0) {
                stopAll()
                return
            }
            voices.values.forEach { it.tick() }
            applyVolume()
            handler.postDelayed(this, 200)
        }
    }

    private val noisy = object : BroadcastReceiver() {
        // Headphones unplugged: pause rather than play out loud.
        override fun onReceive(context: Context, intent: Intent) { pause(); interrupted = false }
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> { pause(); interrupted = false }
            // A call or an alarm: wait for it, then carry on.
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> if (playing) { pause(); interrupted = true }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> { ducked = true; applyVolume() }
            AudioManager.AUDIOFOCUS_GAIN -> { ducked = false; if (interrupted) resume() else applyVolume() }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Every start must promise the foreground at once, even one that only stops.
        goForeground()
        when (intent?.action) {
            ACTION_MIX -> SoundMix.decode(intent.getStringExtra(EXTRA_MIX)).takeIf { it.isNotEmpty() }?.let {
                setMix(it, intent.getBooleanExtra(EXTRA_BREATHE, false), intent.getIntExtra(EXTRA_MINUTES, -1).takeIf { m -> m >= 0 })
            } ?: stopAll()
            ACTION_VOLUMES -> volumes(SoundMix.decode(intent.getStringExtra(EXTRA_MIX)))
            ACTION_PAUSE -> { pause(); interrupted = false }
            ACTION_RESUME -> resume()
            ACTION_EXTEND -> extend()
            ACTION_FADE -> fadeAway(intent.getIntExtra(EXTRA_MINUTES, 10))
            ACTION_SETTINGS -> settings()
            else -> stopAll()
        }
        return START_NOT_STICKY
    }

    private fun newPlayer(s: Soundscape, loop: Boolean): MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(ATTRIBUTES)
            AudioFiles.feed(this@SoundService, this, s.file)
            isLooping = loop
            setVolume(0f, 0f)
            prepare()
        }
    }.getOrNull()

    /**
     * One sound of the mix. A nature sound starts at a random point; a few seconds before a pass ends, the next
     * pass starts at another random point and the two crossfade (equal power, so the level stays even). Music is
     * one player that repeats, with an optional muffling equalizer.
     */
    private inner class Voice(val sound: Soundscape) {
        private var cur: MediaPlayer? = open()
        private var next: MediaPlayer? = null
        private var crossFrom = 0L
        private var eq: android.media.audiofx.Equalizer? = null
        private var level = 0f
        private var muffled = false

        val ok: Boolean get() = cur != null

        private fun open(): MediaPlayer? = newPlayer(sound, loop = sound.exactLoop)?.also { mp ->
            if (!sound.exactLoop) {
                val d = runCatching { mp.duration }.getOrDefault(-1)
                if (d > 4 * CROSSFADE_MS) runCatching { mp.seekTo(Random.nextInt(0, (d * 2 / 3).toInt())) }
                // A pass that ends before its crossfade began (the tick was held up) starts the next at once.
                mp.setOnCompletionListener { ended(it) }
            }
        }

        fun start() {
            listOfNotNull(cur, next).forEach { mp -> if (!runCatching { mp.isPlaying }.getOrDefault(true)) runCatching { mp.start() } }
        }

        fun pause() {
            // A crossfade cut short by a pause simply ends: the new pass carries on when it resumes.
            if (next != null) finishCross()
            cur?.let { runCatching { it.pause() } }
        }

        fun release() {
            eq?.let { runCatching { it.release() } }
            eq = null
            listOfNotNull(cur, next).forEach { releasePlayer(it) }
            cur = null
            next = null
        }

        fun setLevel(v: Float, muffle: Boolean) {
            level = v
            if (muffle != muffled) {
                muffled = muffle
                applyMuffle()
            }
            levels()
        }

        fun tick() {
            val a = cur ?: return
            if (sound.exactLoop) return
            val now = SystemClock.elapsedRealtime()
            if (next == null) {
                val left = runCatching { a.duration - a.currentPosition }.getOrDefault(Int.MAX_VALUE)
                if (left in 0..CROSSFADE_MS) {
                    next = open()?.also { b -> b.setVolume(0f, 0f); runCatching { b.start() } }
                    crossFrom = now
                }
            } else if (now - crossFrom >= CROSSFADE_MS) {
                finishCross()
            }
            levels()
        }

        private fun finishCross() {
            cur?.let { releasePlayer(it) }
            cur = next
            next = null
            crossFrom = 0L
        }

        private fun ended(mp: MediaPlayer) {
            if (mp !== cur) return
            if (next == null) {
                next = open()?.also { b -> runCatching { b.start() } }
                if (next == null) {
                    // No second player: play this one again from the top rather than fall silent.
                    runCatching { mp.seekTo(0); mp.start() }
                    return
                }
            }
            finishCross()
            levels()
        }

        /** Sets the players' volumes for [level] and, mid-crossfade, how far the crossfade has got. */
        private fun levels() {
            val b = next
            if (b == null) {
                runCatching { cur?.setVolume(level, level) }
                return
            }
            val p = ((SystemClock.elapsedRealtime() - crossFrom).toFloat() / CROSSFADE_MS).coerceIn(0f, 1f)
            val out = level * cos(p * PI.toFloat() / 2f)
            val inn = level * sin(p * PI.toFloat() / 2f)
            runCatching { cur?.setVolume(out, out) }
            runCatching { b.setVolume(inn, inn) }
        }

        /** Music behind other sounds: the treble turned down, as if heard through a wall. Some phones can't; then it just plays. */
        private fun applyMuffle() {
            if (!sound.music) return
            eq?.let { runCatching { it.release() } }
            eq = null
            val mp = cur ?: return
            if (!muffled) return
            eq = runCatching {
                android.media.audiofx.Equalizer(0, mp.audioSessionId).apply {
                    val min = bandLevelRange[0]
                    for (b in 0 until numberOfBands.toInt()) {
                        val hz = getCenterFreq(b.toShort()) / 1000
                        val cut: Short = when {
                            hz >= 3000 -> min
                            hz >= 900 -> (min * 0.6f).toInt().toShort()
                            else -> 0.toShort()
                        }
                        setBandLevel(b.toShort(), cut)
                    }
                    enabled = true
                }
            }.getOrNull()
        }
    }

    /** Makes [wanted] the mix: keeps the sounds already playing, starts new ones, releases the rest. */
    private fun setMix(wanted: List<SoundLayer>, breathe: Boolean, ownMinutes: Int? = null) {
        val wasEmpty = voices.isEmpty()
        val keep = wanted.map { it.sound }.toSet()
        voices.keys.filter { it !in keep }.forEach { s -> voices.remove(s)?.release() }
        val added = mutableListOf<Voice>()
        wanted.forEach { l ->
            if (l.sound !in voices) Voice(l.sound).takeIf { it.ok }?.let { voices[l.sound] = it; added += it }
        }
        layers = wanted.filter { it.sound in voices }
        if (layers.isEmpty()) return stopAll()
        if (wasEmpty || breathe != forBreathe || ownMinutes != null) {
            forBreathe = breathe
            val minutes = ownMinutes ?: if (breathe) 0 else prefs.soundTimer
            endsAt = if (minutes > 0) SystemClock.elapsedRealtime() + minutes * 60_000L else 0L
            fadeMs = SleepFade.fadeMs(minutes * 60_000L)
            pausedLeft = 0L
        }
        if (!requestFocus()) return stopAll()
        fadeInFrom = SystemClock.elapsedRealtime()
        applyVolume()
        if (wasEmpty || playing || added.isNotEmpty()) {
            // Adding a sound to a paused mix resumes the whole mix.
            if (!playing && pausedLeft > 0 && endsAt == 0L) endsAt = SystemClock.elapsedRealtime() + pausedLeft
            voices.values.forEach { it.start() }
            playing = true
            listenNoisy(true)
            handler.removeCallbacks(tick)
            handler.post(tick)
        }
        publish()
    }

    private fun volumes(wanted: List<SoundLayer>) {
        val byKey = wanted.associateBy { it.sound }
        layers = layers.map { byKey[it.sound] ?: it }
        applyVolume()
        SoundPlayer.mutable.value = SoundPlayer.state.value.copy(layers = layers)
    }

    private fun pause() {
        if (voices.isEmpty() || !playing) return
        voices.values.forEach { it.pause() }
        playing = false
        pausedLeft = if (endsAt > 0) (endsAt - SystemClock.elapsedRealtime()).coerceAtLeast(fadeMs) else 0L
        endsAt = 0L
        handler.removeCallbacks(tick)
        listenNoisy(false)
        publish()
    }

    private fun resume() {
        interrupted = false
        if (voices.isEmpty() || playing) return
        if (!requestFocus()) return
        if (pausedLeft > 0) endsAt = SystemClock.elapsedRealtime() + pausedLeft
        pausedLeft = 0L
        fadeInFrom = SystemClock.elapsedRealtime()
        applyVolume()
        voices.values.forEach { it.start() }
        playing = true
        listenNoisy(true)
        publish()
        handler.post(tick)
    }

    /** From now, a slow fade over [minutes] and then silence (sooner if a timer was already closer). */
    private fun fadeAway(minutes: Int) {
        if (voices.isEmpty()) return stopAll()
        val ms = minutes.coerceAtLeast(1) * 60_000L
        val now = SystemClock.elapsedRealtime()
        if (playing && (endsAt == 0L || endsAt - now > ms)) {
            endsAt = now + ms
            fadeMs = ms
            applyVolume()
            publish()
        }
    }

    /** "+15 min" from the notification: more time, or a timer if there was none. */
    private fun extend() {
        val now = SystemClock.elapsedRealtime()
        if (playing) {
            endsAt = (if (endsAt > now) endsAt else now) + 15 * 60_000L
            applyVolume()
        } else {
            pausedLeft = (if (pausedLeft > 0) pausedLeft else 0L) + 15 * 60_000L
        }
        publish()
    }

    /** The volume, the timer or the muffling changed in the app. */
    private fun settings() {
        if (voices.isEmpty()) return stopAll()
        if (!forBreathe) {
            val minutes = prefs.soundTimer
            val left = if (minutes > 0) minutes * 60_000L else 0L
            fadeMs = SleepFade.fadeMs(left)
            if (playing) {
                endsAt = if (left > 0) SystemClock.elapsedRealtime() + left else 0L
            } else {
                pausedLeft = left
            }
        }
        applyVolume()
        publish()
    }

    /**
     * Overall volume × the layer's own × the sound's loudness match × the fade-in × the timer's fade-out ×
     * ducking under speech. Music playing with other sounds is a little softer when it is muffled.
     */
    private fun applyVolume() {
        val now = SystemClock.elapsedRealtime()
        val fadeIn = ((now - fadeInFrom).toFloat() / FADE_IN_MS).coerceIn(0f, 1f)
        val fadeOut = if (endsAt > 0) ((endsAt - now).toFloat() / fadeMs).coerceIn(0f, 1f) else 1f
        val duck = if (ducked) 0.2f else 1f
        val master = prefs.soundVolume * fadeIn * fadeIn * fadeOut * fadeOut * duck
        val muffle = prefs.soundMuffleMusic && layers.any { !it.sound.music }
        layers.forEach { l ->
            val behind = if (muffle && l.sound.music) 0.8f else 1f
            val v = (master * l.volume * l.sound.gain * behind).coerceIn(0f, 1f)
            voices[l.sound]?.setLevel(v, muffle && l.sound.music)
        }
    }

    private fun requestFocus(): Boolean {
        val request = focus ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(ATTRIBUTES)
            .setOnAudioFocusChangeListener(focusListener, handler)
            .build().also { focus = it }
        return audio.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_FAILED
    }

    private fun listenNoisy(on: Boolean) {
        if (on == noisyRegistered) return
        if (on) ContextCompat.registerReceiver(this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        else runCatching { unregisterReceiver(noisy) }
        noisyRegistered = on
    }

    private fun releasePlayer(mp: MediaPlayer) {
        runCatching { mp.stop() }
        runCatching { mp.release() }
    }

    private fun releasePlayers() {
        handler.removeCallbacks(tick)
        voices.values.forEach { it.release() }
        voices.clear()
    }

    private fun stopAll() {
        releasePlayers()
        layers = emptyList()
        playing = false
        interrupted = false
        endsAt = 0L
        pausedLeft = 0L
        listenNoisy(false)
        focus?.let { audio.abandonAudioFocusRequest(it) }
        SoundPlayer.mutable.value = SoundState()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayers()
        listenNoisy(false)
        focus?.let { audio.abandonAudioFocusRequest(it) }
        SoundPlayer.mutable.value = SoundState()
        super.onDestroy()
    }

    /** Shares the state with the app and refreshes the notification. */
    private fun publish() {
        val shownEnd = if (playing) endsAt else if (pausedLeft > 0) -pausedLeft else 0L
        SoundPlayer.mutable.value = SoundState(layers, playing, shownEnd, forBreathe)
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification())
    }

    private fun goForeground() {
        ensureChannel()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), type)
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = when {
            layers.isEmpty() -> ""
            !playing -> "Paused"
            endsAt > 0 -> "Stops at " + android.text.format.DateFormat.getTimeFormat(this)
                .format(java.util.Date(System.currentTimeMillis() + (endsAt - SystemClock.elapsedRealtime())))
            else -> "Playing"
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_graphic_eq)
            .setContentTitle(if (layers.isEmpty()) "Calming sounds" else SoundMix.label(layers))
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(playing)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (layers.isNotEmpty()) {
            if (playing) builder.addAction(R.drawable.ic_pause, "Pause", action(ACTION_PAUSE, 1))
            else builder.addAction(R.drawable.ic_play_arrow, "Play", action(ACTION_RESUME, 2))
            builder.addAction(R.drawable.ic_stop, "Stop", action(ACTION_STOP, 3))
            builder.addAction(R.drawable.ic_schedule, "+15 min", action(ACTION_EXTEND, 4))
        }
        return builder.build()
    }

    private fun action(action: String, code: Int): PendingIntent = PendingIntent.getForegroundService(
        this, code, Intent(this, SoundService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun ensureChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Calming sounds", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Shown while a calming sound is playing"
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_MIX = "com.trinineba.quotesonlock.sound.MIX"
        const val ACTION_FADE = "com.trinineba.quotesonlock.sound.FADE"
        const val ACTION_VOLUMES = "com.trinineba.quotesonlock.sound.VOLUMES"
        const val ACTION_PAUSE = "com.trinineba.quotesonlock.sound.PAUSE"
        const val ACTION_RESUME = "com.trinineba.quotesonlock.sound.RESUME"
        const val ACTION_STOP = "com.trinineba.quotesonlock.sound.STOP"
        const val ACTION_EXTEND = "com.trinineba.quotesonlock.sound.EXTEND"
        const val ACTION_SETTINGS = "com.trinineba.quotesonlock.sound.SETTINGS"
        const val EXTRA_MIX = "mix"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_BREATHE = "breathe"
        private const val CHANNEL_ID = "sounds"
        private const val NOTIFICATION_ID = 4207
        private const val FADE_IN_MS = 5_000L
        /** How long one pass of a nature loop takes to crossfade into the next. */
        private const val CROSSFADE_MS = 4_000
        private val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }
}
