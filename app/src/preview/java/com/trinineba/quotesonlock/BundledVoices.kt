package com.trinineba.quotesonlock

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * The test build's own voices: Piper (MIT), run on the phone by sherpa-onnx (Apache 2.0). Two voices trained only
 * on public-domain recordings: Cori (British, LibriVox) and LJ (American, LJ Speech). Their files are in
 * assets/piper (fetched by tools/piper/fetch.sh, not kept in git) except lexicon-en.txt, the pronunciation list
 * made for them by tools/piper/make_lexicon.py.
 */
object BundledVoices {
    private var voice: PiperVoice? = null

    fun get(context: Context): BundledVoice? {
        voice?.let { return it }
        val there = runCatching { context.assets.list("piper")?.contains("lexicon-en.txt") == true }.getOrDefault(false)
        if (!there) return null
        return PiperVoice(context.applicationContext).also { voice = it }
    }
}

private class PiperVoice(private val app: Context) : BundledVoice {
    // id -> model file in assets/piper
    private val models = linkedMapOf("cori" to "en_GB-cori-medium.onnx", "lj" to "en_US-ljspeech-medium.onnx")
    override val voices = listOf("cori" to "Cori (British)", "lj" to "LJ (American)")

    private val synth = Executors.newSingleThreadExecutor { Thread(it, "piper-synth") }
    private val play = Executors.newSingleThreadExecutor { Thread(it, "piper-play").apply { priority = Thread.MAX_PRIORITY } }

    @Volatile private var job = 0
    private var engine: OfflineTts? = null
    private var engineVoice = ""
    @Volatile private var track: AudioTrack? = null

    private sealed class Item {
        class Audio(val index: Int, val samples: FloatArray, val pauseMs: Long, val rate: Int) : Item()
        class End(val ok: Boolean) : Item()
    }

    // ---- a short record of what the voice did, shown in Settings › Read aloud so a problem on a phone can be reported

    private val logFile = File(app.noBackupFilesDir, "voice-log.txt")

    private fun log(line: String) {
        runCatching {
            val time = SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date())
            val old = if (logFile.exists()) logFile.readLines().takeLast(7) else emptyList()
            logFile.writeText((old + "$time $line").joinToString("\n"))
        }
    }

    override val status: String
        get() {
            val lines = runCatching { if (logFile.exists()) logFile.readLines() else emptyList() }.getOrDefault(emptyList())
            return (listOfNotNull(lastExit()) + lines).joinToString("\n")
        }

    /** Why the app last closed, if it crashed or was stopped for memory (Android 11 and later). */
    private fun lastExit(): String? {
        if (Build.VERSION.SDK_INT < 30) return null
        val info = runCatching {
            app.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(app.packageName, 0, 1).firstOrNull()
        }.getOrNull() ?: return null
        val why = when (info.reason) {
            ApplicationExitInfo.REASON_CRASH -> "crashed (Java)"
            ApplicationExitInfo.REASON_CRASH_NATIVE -> "crashed (native code)"
            ApplicationExitInfo.REASON_LOW_MEMORY -> "closed by Android for low memory"
            ApplicationExitInfo.REASON_ANR -> "stopped responding"
            ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "closed for using too much"
            else -> return null
        }
        val time = SimpleDateFormat("d MMM HH:mm", Locale.ROOT).format(Date(info.timestamp))
        return "Last close: $why, $time. ${info.description.orEmpty()}".trim()
    }

    // ---- the engine

    /**
     * A voice's files, copied out of the app the first time (about 70 MB) so the engine opens them as ordinary
     * files: that way it checks them and reports a problem as an exception instead of crashing the app.
     */
    private fun file(name: String): File {
        val dir = File(app.noBackupFilesDir, "piper-1").apply { mkdirs() }
        val f = File(dir, name)
        if (f.exists()) return f
        val part = File(dir, "$name.part")
        app.assets.open("piper/$name").use { input -> part.outputStream().use { input.copyTo(it, 1 shl 16) } }
        part.renameTo(f)
        return f
    }

    private fun engineFor(voice: String): OfflineTts {
        engine?.let { if (engineVoice == voice) return it }
        engine?.release()
        engine = null
        log("loading $voice")
        val vits = OfflineTtsVitsModelConfig().apply {
            model = file(models.getValue(voice)).path
            tokens = file("tokens.txt").path
            lexicon = file("lexicon-en.txt").path
        }
        val model = OfflineTtsModelConfig().apply {
            this.vits = vits
            numThreads = 2
            debug = false
            provider = "cpu"
        }
        val config = OfflineTtsConfig().apply {
            this.model = model
            maxNumSentences = 1
        }
        // No asset manager: the engine reads the copied files.
        return OfflineTts(null, config).also { engine = it; engineVoice = voice; log("loaded $voice") }
    }

    override fun warmUp() {
        synth.execute { runCatching { engineFor(models.keys.first()) }.onFailure { log("failed to load: $it") } }
    }

    override fun speak(
        texts: List<String>, pausesMs: List<Long>, speed: Float, voice: String,
        onStart: (Int) -> Unit, onEnd: (Boolean) -> Unit,
    ) {
        val my = ++job
        stopTrack()
        val queue = LinkedBlockingQueue<Item>()
        val id = voice.takeIf { it in models } ?: models.keys.first()

        // Makes each sentence in turn, so the next is ready while this one is heard.
        synth.execute {
            var ok = true
            try {
                val tts = engineFor(id)
                val rate = tts.sampleRate()
                for ((i, text) in texts.withIndex()) {
                    if (my != job) break
                    val audio = tts.generate(text, 0, speed)
                    if (my != job) break
                    queue.put(Item.Audio(i, audio.samples, pausesMs.getOrElse(i) { 0L }, rate))
                }
            } catch (t: Throwable) {
                ok = false
                log("failed: $t")
            }
            queue.put(Item.End(ok))
        }

        // Plays them as they come.
        play.execute {
            var t: AudioTrack? = null
            var rate = 22050
            var written = 0L
            var ended: Boolean? = null
            try {
                while (my == job) {
                    val item = queue.poll(250, TimeUnit.MILLISECONDS) ?: continue
                    when (item) {
                        is Item.Audio -> {
                            if (item.samples.isEmpty()) continue
                            val out = t ?: newTrack(item.rate).also { rate = item.rate; t = it; track = it; it.play() }
                            // The words start to be heard once what was written before has played.
                            val lead = (written - out.playbackHeadPosition.toLong()).coerceAtLeast(0) * 1000 / rate
                            val index = item.index
                            Thread {
                                if (lead > 0) SystemClock.sleep(lead)
                                if (my == job) onStart(index)
                            }.start()
                            written += writeAll(out, item.samples, my)
                            if (item.pauseMs > 0) written += writeAll(out, FloatArray((rate * item.pauseMs / 1000).toInt()), my)
                        }
                        is Item.End -> { ended = item.ok; break }
                    }
                }
                // Let the last of it play out.
                val out = t
                if (ended == true && out != null) {
                    while (my == job && out.playbackHeadPosition.toLong() < written) SystemClock.sleep(30)
                }
            } catch (e: Throwable) {
                log("playback failed: $e")
                ended = false
            } finally {
                t?.let { runCatching { it.stop() }; it.release(); if (track === it) track = null }
            }
            if (my == job && ended != null) onEnd(ended == true)
        }
    }

    private fun writeAll(t: AudioTrack, samples: FloatArray, my: Int): Int {
        var off = 0
        while (off < samples.size && my == job) {
            val n = t.write(samples, off, samples.size - off, AudioTrack.WRITE_BLOCKING)
            if (n <= 0) break
            off += n
        }
        return off
    }

    private fun newTrack(rate: Int): AudioTrack {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setSampleRate(rate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(min, rate * 4 / 2))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun stopTrack() {
        track?.let { runCatching { it.pause(); it.flush() } }
    }

    override fun stop() {
        job++
        stopTrack()
    }
}
