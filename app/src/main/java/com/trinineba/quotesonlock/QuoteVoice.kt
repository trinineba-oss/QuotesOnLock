package com.trinineba.quotesonlock

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.EnvironmentalReverb
import android.media.audiofx.Equalizer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Reads quotes aloud with the phone's own text-to-speech voices (nothing is downloaded or bundled).
 * One engine for the whole app, started on first use; [speaking] holds the text being read, so a
 * button can show Stop for its own quote. Calming sounds dip under the voice and come back after.
 */
object QuoteVoice {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var focus: AudioFocusRequest? = null
    private lateinit var app: Context

    private val mutable = MutableStateFlow<String?>(null)
    val speaking: StateFlow<String?> = mutable

    private val attributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    /** Reads [quote], or stops if it is the one being read. */
    fun toggle(context: Context, quote: Quote) {
        if (mutable.value == quote.text) stop() else speak(context, quote)
    }

    /** The part of the quote's shown text being read right now (a word where the voice reports it, else a sentence). */
    private val readingRange = MutableStateFlow<IntRange?>(null)
    val reading: StateFlow<IntRange?> = readingRange

    /** Which of the parts given to [speakParts] is being heard (an essay lights its paragraph with it). */
    private val partNow = MutableStateFlow<Int?>(null)
    val readingPart: StateFlow<Int?> = partNow
    // After a network fallback the rest is read as a new list; this keeps [readingPart] counting from the start.
    private var partOffset = 0

    /**
     * One piece of speech. [map] gives, for each character spoken, its place in the quote's shown text, so the
     * screen can highlight what is being said; it is null for the title, byline and explanations. [pitch] is
     * relative to the chosen pitch (the author is read a little lower).
     */
    class Segment(val text: String, val map: IntArray?, val pauseAfterMs: Long, val pitch: Float = 1f)

    // Each reading gets a new generation, so callbacks from a reading that was stopped are ignored.
    private var generation = 0
    private var segments: List<Segment> = emptyList()
    private var lastId: String? = null
    private var pending: Pair<String, List<Segment>>? = null

    /*
     * Keeping the highlight in step with the voice. Engines report each word as they *prepare* the audio, which is
     * often well ahead of when it is heard (more so at slower speeds). They also say where in the audio the word
     * falls (its frame), so each word is lit at the moment its audio plays: when the sentence starts playing plus
     * frame / sample rate. Engines that give no frames fall back to lighting the word as soon as it is reported.
     */
    private class Timing {
        var sampleRate = 0
        var startedAt = -1L
        var hasFrames = false
        val waiting = mutableListOf<Pair<Int, IntRange>>()
    }
    private val timings = ConcurrentHashMap<String, Timing>()
    private val main by lazy { Handler(Looper.getMainLooper()) }
    private val token = Any()

    private fun timing(id: String) = timings.getOrPut(id) { Timing() }

    /** Lights [range] when frame [frame] of the utterance is heard (call with the timing locked, after it started). */
    private fun schedule(t: Timing, frame: Int, range: IntRange) {
        val gen = generation
        val offset = if (t.hasFrames && t.sampleRate > 0) frame * 1000L / t.sampleRate else 0L
        val due = maxOf(SystemClock.uptimeMillis(), t.startedAt + offset)
        main.postAtTime({ if (gen == generation && mutable.value != null) readingRange.value = range }, token, due)
    }

    private fun clearTimings() {
        timings.clear()
        runCatching { main.removeCallbacksAndMessages(token) }
    }

    fun speak(context: Context, quote: Quote) {
        app = context.applicationContext
        rateFactor = 1f
        duck = true
        quoteMode = true
        partOffset = 0
        val parts = segments(quote)
        val engine = tts
        if (engine == null || !ready) {
            pending = quote.text to parts
            mutable.value = quote.text
            if (engine == null) tts = TextToSpeech(app) { status -> onReady(status) }
            return
        }
        say(engine, quote.text, parts)
    }

    // A guided session can slow the voice down and leave the calming sounds at their own level.
    private var rateFactor = 1f
    private var duck = true
    // Quotes get the pacing setting (rests at commas, between sentences, before the author); sessions keep their own.
    private var quoteMode = false

    /** Reads [quote] with the voice [choiceId] without choosing it (the play buttons in the settings). */
    fun preview(context: Context, quote: Quote, choiceId: String) {
        previewVoice = choiceId
        speak(context, quote)
    }
    private var previewVoice: String? = null

    /**
     * Reads prepared [parts] (a guided session, a passage) under [key]; [slower] multiplies the user's speed,
     * and [duckSounds] false leaves the calming sounds where they are rather than dipping them. [paced] gives it
     * the pacing setting, as quotes have (essays).
     */
    fun speakParts(context: Context, key: String, parts: List<Segment>, slower: Float = 1f, duckSounds: Boolean = true, paced: Boolean = false) {
        app = context.applicationContext
        rateFactor = slower
        duck = duckSounds
        quoteMode = paced
        partOffset = 0
        // Every line already recorded in the natural voice (guided sessions, practices, Wind down): play those.
        if (parts.isNotEmpty() && QuotePrefs(app).naturalVoice) {
            val files = parts.mapNotNull { recordings()[normal(it.text)] }
            if (files.size == parts.size) {
                playRecorded(key, parts, files)
                return
            }
        }
        val engine = tts
        if (engine == null || !ready) {
            pending = key to parts
            mutable.value = key
            if (engine == null) tts = TextToSpeech(app) { status -> onReady(status) }
            return
        }
        say(engine, key, parts)
    }

    fun stop() {
        pending = null
        generation++
        clearTimings()
        tts?.stop()
        releasePlayer()
        done()
    }

    // ---- the natural voice: lines recorded for the app (res/raw/voice_index.txt lists them), played in place of the phone's voice

    private var recorded: Map<String, String>? = null
    private var player: MediaPlayer? = null

    /** A line as the recordings are keyed: line breaks and runs of spaces become one space. */
    fun normal(text: String): String = text.replace("\\n", " ").replace(Regex("\\s+"), " ").trim()

    private fun recordings(): Map<String, String> = recorded ?: runCatching {
        app.resources.openRawResource(R.raw.voice_index).bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }.associate { line ->
                normal(line.substringAfter('|')) to "voice/${line.substringBefore('|')}.webm"
            }
        }
    }.getOrDefault(emptyMap()).also { recorded = it }

    private fun releasePlayer() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
    }

    /** Plays the recordings [files] for [parts] one after another, with each part's pause between them. */
    private fun playRecorded(key: String, parts: List<Segment>, files: List<String>) {
        tts?.stop()
        releasePlayer()
        pending = null
        if (duck) requestFocus()
        val gen = ++generation
        clearTimings()
        segments = parts
        mutable.value = key
        readingRange.value = null
        partNow.value = null
        // The recordings are at a calm pace already; the speed setting (0.85 by default) moves them from there.
        val speed = (QuotePrefs(app).voiceRate / 0.85f).coerceIn(0.75f, 1.3f)
        val session = app.getSystemService(AudioManager::class.java).generateAudioSessionId()
        fun play(i: Int) {
            if (gen != generation) return
            val seg = parts[i]
            val mp = runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(attributes)
                    audioSessionId = session
                    AudioFiles.feed(app, this, files[i])
                    prepare()
                }
            }.getOrNull()
            if (mp == null) {
                done()
                return
            }
            player = mp
            partNow.value = i
            readingRange.value = seg.map?.takeIf { it.isNotEmpty() }?.let { it.first()..it.last() }
            mp.setOnCompletionListener {
                it.release()
                if (player === it) player = null
                if (gen != generation) return@setOnCompletionListener
                if (i == parts.lastIndex) done() else main.postAtTime({ play(i + 1) }, token, SystemClock.uptimeMillis() + seg.pauseAfterMs)
            }
            mp.setOnErrorListener { p, _, _ ->
                p.release()
                if (player === p) player = null
                if (gen == generation) done()
                true
            }
            if (speed != 1f) runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
            if (!mp.isPlaying) mp.start()
        }
        play(0)
    }

    /**
     * One voice as the settings offer it: the phone's engine often has two of each, one on the phone and one
     * online (Google's online ones sound most natural). [local] is null when only the online one is there or the
     * phone one isn't downloaded; [localInstalled] says whether it is.
     */
    class VoiceChoice(
        val id: String, val title: String, val local: Voice?, val network: Voice?, val localInstalled: Boolean,
    )

    private fun base(v: Voice) = v.name.removeSuffix("-local").removeSuffix("-network")

    // Google's voices don't say whether they are a man's or a woman's; these are the ones known.
    private val googleVoices = mapOf(
        "iob" to "woman", "iog" to "woman", "iol" to "man", "iom" to "man", "sfg" to "woman", "tpc" to "woman",
        "tpd" to "man", "tpf" to "woman", "gba" to "woman", "gbb" to "man", "gbc" to "woman", "gbd" to "man",
        "gbg" to "woman", "rjs" to "man", "aua" to "woman", "aub" to "man", "auc" to "woman", "aud" to "man",
        "ahp" to "woman", "cxx" to "woman", "ene" to "woman", "end" to "man",
    )
    private val accents = mapOf(
        "GB" to "British", "US" to "American", "AU" to "Australian", "IE" to "Irish", "IN" to "Indian",
        "NG" to "Nigerian", "ZA" to "South African", "CA" to "Canadian", "NZ" to "New Zealand",
    )

    /** The voices for the phone's language (and English), best first: the phone's own region, then British, American and the rest. */
    fun choices(): List<VoiceChoice> {
        val engine = tts ?: return emptyList()
        if (!ready) return emptyList()
        val here = Locale.getDefault()
        val all = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
            .filter { it.locale.language == here.language || it.locale.language == "en" }
        val order = listOf(here.country, "GB", "US", "AU", "IE", "IN")
        val list = all.groupBy { base(it) }.mapNotNull { (id, vs) ->
            val network = vs.firstOrNull { it.isNetworkConnectionRequired }
            val local = vs.firstOrNull { !it.isNetworkConnectionRequired }
            val installed = local != null && local.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
            if (!installed && network == null) return@mapNotNull null
            val loc = (local ?: network)!!.locale
            val place = if (loc.language == "en") accents[loc.country] ?: loc.displayCountry.ifEmpty { "English" } else loc.displayName
            val who = googleVoices[id.substringAfter("-x-", "").take(3)]
            VoiceChoice(id, if (who != null) "$place · $who" else place, local, network, installed)
        }.sortedWith(
            compareBy<VoiceChoice>(
                { (it.local ?: it.network)!!.locale.language != here.language && here.language != "en" },
                { order.indexOf((it.local ?: it.network)!!.locale.country).let { i -> if (i < 0) order.size else i } },
                { it.network == null },
                { !it.localInstalled },
                { -((it.local ?: it.network)!!.quality) },
                { it.id },
            ),
        )
        // Number voices that would share a name ("British · woman 2").
        val seen = HashMap<String, Int>()
        val totals = list.groupingBy { it.title }.eachCount()
        return list.map { c ->
            if ((totals[c.title] ?: 0) < 2) c else {
                val n = (seen[c.title] ?: 0) + 1
                seen[c.title] = n
                VoiceChoice(c.id, "${c.title} $n", c.local, c.network, c.localInstalled)
            }
        }
    }

    /** True when the phone's engine is Google's and the voice it would read with first isn't downloaded. */
    fun needsVoiceData(): Boolean {
        val engine = tts ?: return false
        if (!ready || engine.defaultEngine != GOOGLE) return false
        return choices().firstOrNull()?.localInstalled == false
    }

    fun installVoiceData(context: Context) {
        runCatching {
            context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(GOOGLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { openSettings(context) }
    }

    private const val GOOGLE = "com.google.android.tts"

    /** Starts the engine early (for the settings' voice list) without saying anything. */
    fun warmUp(context: Context, then: () -> Unit = {}) {
        app = context.applicationContext
        if (tts == null) tts = TextToSpeech(app) { status -> onReady(status); then() } else if (ready) then()
    }

    private fun onReady(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            tts = null
            ready = false
            done()
            Toast.makeText(app, "No text-to-speech voice found. Install one in Android settings.", Toast.LENGTH_LONG).show()
            openSettings(app)
            return
        }
        ready = true
        engine.setAudioAttributes(attributes)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onBeginSynthesis(utteranceId: String?, sampleRateInHz: Int, audioFormat: Int, channelCount: Int) {
                if (segmentOf(utteranceId)?.map == null) return
                val t = timing(utteranceId!!)
                synchronized(t) { t.sampleRate = sampleRateInHz }
            }

            override fun onStart(utteranceId: String?) {
                val seg = segmentOf(utteranceId) ?: return
                utteranceId!!.substringAfter(':').toIntOrNull()?.let { partNow.value = partOffset + it }
                // A whole sentence lights up as it starts to play; the words reported for it then narrow it further.
                readingRange.value = seg.map?.takeIf { it.isNotEmpty() }?.let { it.first()..it.last() }
                if (seg.map == null) return
                val t = timing(utteranceId!!)
                synchronized(t) {
                    t.startedAt = SystemClock.uptimeMillis()
                    t.waiting.forEach { (frame, range) -> schedule(t, frame, range) }
                    t.waiting.clear()
                }
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                segmentOf(utteranceId)?.map ?: return
                val i = utteranceId!!.substringAfter(':').toIntOrNull() ?: return
                val range = shownRange(i, start, end)?.takeIf { it.first >= 0 && it.last >= 0 } ?: return
                val t = timing(utteranceId!!)
                synchronized(t) {
                    if (frame > 0) t.hasFrames = true
                    if (t.startedAt < 0) t.waiting += frame to range else schedule(t, frame, range)
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null && utteranceId == lastId) done()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finishIfCurrent(utteranceId)
            override fun onError(utteranceId: String?, errorCode: Int) {
                // The online voice couldn't be reached: carry on from this sentence with its on-phone twin.
                val network = errorCode == TextToSpeech.ERROR_NETWORK || errorCode == TextToSpeech.ERROR_NETWORK_TIMEOUT
                val i = utteranceId?.takeIf { it.substringBefore(':') == generation.toString() }?.substringAfter(':')?.toIntOrNull()
                if (network && i != null && SystemClock.elapsedRealtime() >= offlineUntil) {
                    offlineUntil = SystemClock.elapsedRealtime() + 10 * 60_000L
                    val key = mutable.value
                    val rest = segments.drop(i)
                    if (key != null && rest.isNotEmpty()) {
                        partOffset += i
                        main.post { tts?.let { say(it, key, rest) } }
                        return
                    }
                }
                finishIfCurrent(utteranceId)
            }
            override fun onStop(utteranceId: String?, interrupted: Boolean) = finishIfCurrent(utteranceId)
        })
        pending?.let { (key, parts) -> say(engine, key, parts) }
        pending = null
    }

    private fun finishIfCurrent(utteranceId: String?) {
        if (utteranceId?.substringBefore(':') == generation.toString()) done()
    }

    private fun segmentOf(utteranceId: String?): Segment? {
        val id = utteranceId ?: return null
        if (id.substringBefore(':') != generation.toString()) return null
        return segments.getOrNull(id.substringAfter(':').toIntOrNull() ?: return null)
    }

    // After an online voice fails, the on-phone one is used for a while.
    private var offlineUntil = 0L

    /**
     * The voice to use: the one chosen in the settings (its online version when allowed and reachable), or else the
     * best one for the phone's language (engines often default to a plainer one).
     */
    private fun chooseVoice(engine: TextToSpeech): Boolean {
        val prefs = QuotePrefs(app)
        val wanted = previewVoice ?: prefs.voiceName
        previewVoice = null
        val all = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val list = choices()
        val byName = all.firstOrNull { it.name == wanted && wanted.isNotEmpty() && (prefs.onlineVoices || !it.isNetworkConnectionRequired) }
        if (byName != null && list.none { it.id == wanted }) { engine.voice = byName; return true }
        voiceFrom(list, wanted, prefs.onlineVoices, SystemClock.elapsedRealtime() >= offlineUntil)?.let { engine.voice = it; return true }
        val here = Locale.getDefault()
        val result = engine.setLanguage(here)
        val speaks = result >= TextToSpeech.LANG_AVAILABLE || engine.setLanguage(Locale.ENGLISH) >= TextToSpeech.LANG_AVAILABLE
        // the engine's own choice may be an online one
        return speaks && (prefs.onlineVoices || runCatching { engine.voice?.isNetworkConnectionRequired }.getOrNull() != true)
    }

    /**
     * The voice for the choice [wanted], or the best one. With online voices not [allowed] only a voice kept on the
     * phone will do, even if that means a different one: nothing being read may then go over the internet.
     */
    internal fun voiceFrom(list: List<VoiceChoice>, wanted: String, allowed: Boolean, reachable: Boolean): Voice? {
        if (!allowed) return (list.firstOrNull { it.id == wanted && it.localInstalled } ?: list.firstOrNull { it.localInstalled })?.local
        val pick = list.firstOrNull { it.id == wanted } ?: list.firstOrNull() ?: return null
        return if (reachable && pick.network != null) pick.network else if (pick.localInstalled) pick.local else pick.network
    }

    // ---- Warmth: a soft EQ and a little room, attached to the voice's own audio so the highlighting stays in step

    private var effectSession = 0
    private var equalizer: Equalizer? = null
    private var reverb: EnvironmentalReverb? = null
    private var effectLevel = -2

    /** The audio session carrying the warmth effects, or 0 for none. */
    private fun warmthSession(): Int {
        val level = QuotePrefs(app).voiceWarmth
        if (level == effectLevel) return effectSession
        equalizer?.release(); equalizer = null
        reverb?.release(); reverb = null
        effectLevel = level
        if (level < 0) {
            effectSession = 0
            return 0
        }
        if (effectSession == 0) effectSession = app.getSystemService(AudioManager::class.java).generateAudioSessionId()
        val strength = if (level == 0) 0.6f else 1f
        equalizer = runCatching {
            Equalizer(0, effectSession).apply {
                val (lo, hi) = bandLevelRange.let { it[0] to it[1] }
                for (b in 0 until numberOfBands) {
                    val hz = getCenterFreq(b.toShort()) / 1000
                    // Fuller low-mids, a gentler top: the "radio" edge of a speech engine is mostly 2-6 kHz.
                    val mb = when {
                        hz < 120 -> 100
                        hz < 450 -> 300
                        hz < 1500 -> 0
                        hz < 6000 -> -250
                        else -> -150
                    } * strength
                    setBandLevel(b.toShort(), mb.toInt().coerceIn(lo.toInt(), hi.toInt()).toShort())
                }
                enabled = true
            }
        }.getOrNull()
        if (level >= 1) reverb = runCatching {
            EnvironmentalReverb(0, effectSession).apply {
                val room = level == 2
                roomLevel = (if (room) -1400 else -2200).toShort()
                roomHFLevel = (-1200).toShort()
                decayTime = if (room) 1000 else 600
                decayHFRatio = 600.toShort()
                reflectionsLevel = (if (room) -1200 else -1800).toShort()
                reflectionsDelay = 8
                reverbLevel = (if (room) -1100 else -1900).toShort()
                reverbDelay = 14
                diffusion = 850.toShort()
                density = 900.toShort()
                enabled = true
            }
        }.getOrNull()
        return effectSession
    }

    // ---- pacing: rests at commas inside a sentence, written as speech markup for Google's engine

    private val pacingScale get() = when (QuotePrefs(app).voicePacing) { 0 -> 0.67f; 2 -> 1.5f; else -> 1f }

    /**
     * What is said for [seg] and, for each character of it, its place in the quote's shown text (-1 for markup).
     * With Google's engine and a quote, a short rest follows each comma, and a longer one each colon, semicolon or dash.
     */
    private fun spoken(seg: Segment, markup: Boolean): Pair<String, IntArray?> {
        val map = seg.map
        if (!markup) return seg.text to map
        val out = StringBuilder("<speak>")
        val m = ArrayList<Int>()
        repeat(out.length) { m.add(-1) }
        val scale = pacingScale
        val text = seg.text
        for ((k, c) in text.withIndex()) {
            val esc = when (c) { '&' -> "&amp;"; '<' -> "&lt;"; '>' -> "&gt;"; else -> c.toString() }
            out.append(esc)
            repeat(esc.length) { m.add(map?.get(k) ?: -1) }
            val rest = when (c) { ',' -> 150; ';', ':', '—', '–' -> 300; else -> 0 }
            if (rest > 0 && k < text.lastIndex && text.substring(k + 1).any { it.isLetterOrDigit() }) {
                val tag = "<break time=\"${(rest * scale).toInt()}ms\"/>"
                out.append(tag)
                repeat(tag.length) { m.add(-1) }
            }
        }
        out.append("</speak>")
        repeat(8) { m.add(-1) }
        return out.toString() to if (map == null) null else m.toIntArray()
    }

    // What each utterance said (the text given to the engine) and where its characters sit in the shown text.
    private var said: List<Pair<String, IntArray?>> = emptyList()

    private val wordChar = { c: Char -> c.isLetterOrDigit() || c == '\'' || c == '’' }

    /** Whether [start, end) of [text] is a whole word. */
    private fun isWord(text: String, start: Int, end: Int): Boolean =
        end <= text.length && start < end && (start until end).all { wordChar(text[it]) } &&
            (start == 0 || !wordChar(text[start - 1])) && (end == text.length || !wordChar(text[end]))

    /**
     * The shown-text range for a word the engine reports in utterance [i]. With markup, engines differ on whether
     * they count from the markup or the plain words, so whichever lands on a whole word is used.
     */
    private fun shownRange(i: Int, start: Int, end: Int): IntRange? {
        val (text, map) = said.getOrNull(i) ?: return null
        if (map == null || start < 0 || end <= start) return null
        if (!text.startsWith("<speak>")) {
            if (start >= map.size) return null
            return map[start]..map[(end - 1).coerceAtMost(map.size - 1)]
        }
        if (isWord(text, start, end)) return map[start]..map[end - 1]
        // Counted on the plain words: rebuild them without the markup, with the same map.
        val plain = StringBuilder()
        val pm = ArrayList<Int>()
        var k = 0
        while (k < text.length) {
            if (text[k] == '<') { k = text.indexOf('>', k).let { if (it < 0) text.length else it + 1 }; continue }
            if (text[k] == '&') {
                val semi = text.indexOf(';', k)
                if (semi > 0) {
                    plain.append(when (text.substring(k, semi + 1)) { "&amp;" -> '&'; "&lt;" -> '<'; else -> '>' })
                    pm.add(map[k]); k = semi + 1; continue
                }
            }
            plain.append(text[k]); pm.add(map[k]); k++
        }
        val p = plain.toString()
        return if (isWord(p, start, end)) pm[start]..pm[end - 1] else null
    }

    private fun say(engine: TextToSpeech, key: String, parts: List<Segment>) {
        if (!chooseVoice(engine)) {
            done()
            Toast.makeText(app, "This phone has no voice installed for reading aloud yet.", Toast.LENGTH_LONG).show()
            runCatching {
                app.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            return
        }
        releasePlayer()
        val prefs = QuotePrefs(app)
        engine.setSpeechRate(prefs.voiceRate * rateFactor)
        if (duck) requestFocus()
        val gen = ++generation
        clearTimings()
        segments = parts
        mutable.value = key
        readingRange.value = null
        partNow.value = null
        val session = runCatching { warmthSession() }.getOrDefault(0)
        val markup = quoteMode && runCatching { engine.defaultEngine }.getOrNull() == GOOGLE
        val scale = if (quoteMode) pacingScale else 1f
        said = parts.map { spoken(it, markup) }
        // Sentence by sentence, with natural pauses: after the title, between sentences, before the byline.
        var ok = true
        parts.forEachIndexed { i, seg ->
            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            // The pitch is taken when each piece is queued, so the author can be a little lower.
            engine.setPitch(prefs.voicePitch * seg.pitch)
            val params = Bundle().apply {
                if (session != 0) putInt(TextToSpeech.Engine.KEY_PARAM_SESSION_ID, session)
                putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_TIMEOUT_MS, "2500")
                putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_RETRIES_COUNT, "1")
            }
            ok = ok && engine.speak(said[i].first, mode, params, "$gen:$i") == TextToSpeech.SUCCESS
            lastId = "$gen:$i"
            if (seg.pauseAfterMs > 0 && i < parts.lastIndex) {
                engine.playSilentUtterance((seg.pauseAfterMs * scale).toLong(), TextToSpeech.QUEUE_ADD, "$gen:p$i")
            }
        }
        engine.setPitch(prefs.voicePitch)
        if (!ok || parts.isEmpty()) done()
    }

    private fun done() {
        clearTimings()
        mutable.value = null
        readingRange.value = null
        partNow.value = null
        focus?.let { f -> runCatching { app.getSystemService(AudioManager::class.java).abandonAudioFocusRequest(f) } }
        focus = null
    }

    /** Asks other sound (the calming sounds included) to dip while the voice speaks. */
    private fun requestFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .build()
        focus = request
        runCatching { app.getSystemService(AudioManager::class.java).requestAudioFocus(request) }
    }

    fun openSettings(context: Context) {
        runCatching {
            context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private const val PUNCTUATION = ".,;:!?—–-…"

    /**
     * The quote's shown text split into sentences, each turned into what is said (a line break in verse
     * becomes a pause, a comma) together with where each spoken character sits in the shown text.
     */
    fun bodySegments(shown: String): List<Segment> {
        val out = mutableListOf<Segment>()
        val sentenceEnd = Regex("""[.!?…]["”’)]*\s+""")
        var start = 0
        val bounds = sentenceEnd.findAll(shown).map { it.range.last + 1 }.toMutableList().apply { add(shown.length) }
        for (end in bounds) {
            if (end <= start) continue
            val spoken = StringBuilder()
            val map = ArrayList<Int>()
            var lastChar = ' '
            for (k in start until end) {
                val c = shown[k]
                if (c == '\n') {
                    if (spoken.isNotEmpty()) {
                        if (lastChar !in PUNCTUATION) { spoken.append(','); map.add(k) }
                        spoken.append(' '); map.add(k)
                        lastChar = ' '
                    }
                } else {
                    spoken.append(c); map.add(k)
                    if (!c.isWhitespace()) lastChar = c
                }
            }
            // Trim the spaces at either end, keeping the map in step.
            var a = 0
            var b = spoken.length
            while (a < b && spoken[a].isWhitespace()) a++
            while (b > a && spoken[b - 1].isWhitespace()) b--
            if (b > a) out += Segment(spoken.substring(a, b), map.subList(a, b).toIntArray(), 300)
            start = end
        }
        return out
    }

    /**
     * What is said, in order: for ideas and myths the title; the quote, sentence by sentence; who said it
     * (translator notes left out); and for ideas the brief and the fuller explanation.
     */
    fun segments(quote: Quote): List<Segment> {
        val byline = quote.byline?.replace(Regex("\\s*\\((tr\\.|trans\\.)[^)]*\\)"), "")?.trim()
        val out = mutableListOf<Segment>()
        quote.title?.let { out += Segment("$it.", null, 450) }
        val body = bodySegments(quote.shownText)
        body.forEachIndexed { i, seg -> out += if (i == body.lastIndex) Segment(seg.text, seg.map, 600) else seg }
        if (!byline.isNullOrBlank()) out += Segment("$byline.", null, 650, pitch = 0.94f)
        if (quote.isIdea) quote.brief?.takeIf { it.isNotBlank() && !quote.explained }?.let { out += Segment("In brief: $it", null, 650) }
        quote.more?.split("\n\n")?.let { ps -> ps.forEachIndexed { i, p -> out += Segment(p.trim(), null, if (i == ps.lastIndex) 0 else 600) } }
        return out
    }

    /** All of it as one text (used by the tests). */
    fun spokenText(quote: Quote): String = segments(quote).joinToString(" ") { it.text }
}
