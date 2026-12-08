package com.trinineba.quotesonlock

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * The test build's own voice: Kokoro (82M, Apache 2.0), run on the phone by sherpa-onnx (Apache 2.0). Its files are
 * in assets/kokoro (fetched by tools/kokoro/fetch.sh, not kept in git). Words are looked up in the pronunciation
 * lists that come with Kokoro, plus extra-us.txt / extra-gb.txt made for this app's texts by tools/kokoro.
 */
object BundledVoices {
    private var voice: KokoroVoice? = null

    fun get(context: Context): BundledVoice? {
        voice?.let { return it }
        val there = runCatching { context.assets.list("kokoro")?.contains("model.int8.onnx") == true }.getOrDefault(false)
        if (!there) return null
        return KokoroVoice(context.applicationContext).also { voice = it }
    }
}

private class KokoroVoice(private val app: Context) : BundledVoice {
    // Speaker numbers in Kokoro v1.0's voices.bin. American voices use the American word list, British the British.
    private val speakers = linkedMapOf(
        "af_heart" to 3, "af_bella" to 2, "am_michael" to 16, "bf_emma" to 21, "bm_george" to 26, "bm_fable" to 25,
    )
    override val voices = listOf(
        "af_heart" to "Heart (American)",
        "af_bella" to "Bella (American)",
        "am_michael" to "Michael (American)",
        "bf_emma" to "Emma (British)",
        "bm_george" to "George (British)",
        "bm_fable" to "Fable (British)",
    )

    private val synth = Executors.newSingleThreadExecutor { Thread(it, "kokoro-synth").apply { priority = Thread.NORM_PRIORITY } }
    private val play = Executors.newSingleThreadExecutor { Thread(it, "kokoro-play").apply { priority = Thread.MAX_PRIORITY } }

    @Volatile private var job = 0
    private var engine: OfflineTts? = null
    private var engineBritish = false
    @Volatile private var track: AudioTrack? = null

    private sealed class Item {
        class Audio(val index: Int, val samples: FloatArray, val pauseMs: Long) : Item()
        class End(val ok: Boolean) : Item()
    }

    /** The engine for American or British words, loaded on the synthesis thread (a few seconds the first time). */
    private fun engineFor(british: Boolean): OfflineTts {
        engine?.let { if (engineBritish == british) return it }
        engine?.release()
        engine = null
        val d = "kokoro/"
        val kokoro = OfflineTtsKokoroModelConfig().apply {
            model = d + "model.int8.onnx"
            voices = d + "voices.bin"
            tokens = d + "tokens.txt"
            lexicon = if (british) "${d}lexicon-gb-en.txt,${d}extra-gb.txt" else "${d}lexicon-us-en.txt,${d}extra-us.txt"
        }
        val model = OfflineTtsModelConfig().apply {
            this.kokoro = kokoro
            numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
            debug = false
            provider = "cpu"
        }
        val config = OfflineTtsConfig().apply {
            this.model = model
            maxNumSentences = 1
        }
        return OfflineTts(app.assets, config).also { engine = it; engineBritish = british }
    }

    override fun warmUp() {
        synth.execute { runCatching { engineFor(false) } }
    }

    override fun speak(
        texts: List<String>, pausesMs: List<Long>, speed: Float, voice: String,
        onStart: (Int) -> Unit, onEnd: (Boolean) -> Unit,
    ) {
        val my = ++job
        stopTrack()
        val queue = LinkedBlockingQueue<Item>()
        val sid = speakers[voice] ?: speakers.values.first()
        val british = voice.startsWith("b")

        // Makes each sentence in turn, so the next is ready while this one is heard.
        synth.execute {
            var ok = true
            try {
                val tts = engineFor(british)
                for ((i, text) in texts.withIndex()) {
                    if (my != job) break
                    val parts = ArrayList<FloatArray>()
                    tts.generateWithCallback(text, sid, speed) { chunk ->
                        parts += chunk.copyOf()
                        if (my == job) 1 else 0
                    }
                    if (my != job) break
                    val all = FloatArray(parts.sumOf { it.size })
                    var at = 0
                    for (p in parts) { p.copyInto(all, at); at += p.size }
                    queue.put(Item.Audio(i, all, pausesMs.getOrElse(i) { 0L }))
                }
            } catch (t: Throwable) {
                ok = false
            }
            queue.put(Item.End(ok))
        }

        // Plays them as they come.
        play.execute {
            val rate = 24000
            val t = runCatching { newTrack(rate) }.getOrNull()
            if (t == null) {
                if (my == job) onEnd(false)
                return@execute
            }
            track = t
            var written = 0L
            var ended: Boolean? = null
            try {
                t.play()
                while (my == job) {
                    val item = queue.poll(250, TimeUnit.MILLISECONDS) ?: continue
                    when (item) {
                        is Item.Audio -> {
                            if (item.samples.isEmpty()) continue
                            // The words start to be heard once what was written before has played.
                            val lead = ((written - t.playbackHeadPosition.toLong()).coerceAtLeast(0) * 1000 / rate)
                            val index = item.index
                            Thread {
                                if (lead > 0) SystemClock.sleep(lead)
                                if (my == job) onStart(index)
                            }.start()
                            written += writeAll(t, item.samples, my)
                            if (item.pauseMs > 0) written += writeAll(t, FloatArray((rate * item.pauseMs / 1000).toInt()), my)
                        }
                        is Item.End -> { ended = item.ok; break }
                    }
                }
                // Let the last of it play out.
                if (ended == true) {
                    while (my == job && t.playbackHeadPosition.toLong() < written) SystemClock.sleep(30)
                }
            } catch (_: Throwable) {
                ended = false
            } finally {
                runCatching { t.stop() }
                t.release()
                if (track === t) track = null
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
            .setBufferSizeInBytes(maxOf(min, rate * 4 / 4))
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
