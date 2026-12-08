package com.trinineba.quotesonlock

import java.util.Locale

/**
 * A voice that ships inside the app and runs on the phone, with nothing sent anywhere. Only the test build has one
 * (Piper, see src/preview); [BundledVoices.get] gives null in the other builds, which read with the phone's voices.
 */
interface BundledVoice {
    /** The voices on offer, best first: an id and how the settings name it. */
    val voices: List<Pair<String, String>>

    /**
     * Reads [texts] in order, leaving [pausesMs] of quiet after each, at [speed] (1 is the voice's own pace).
     * [onStart] gets each text's index as it begins to be heard; [onEnd] runs once at the end, with false if the
     * voice failed (the caller then falls back to the phone's voice). Both may run on any thread.
     */
    fun speak(texts: List<String>, pausesMs: List<Long>, speed: Float, voice: String, onStart: (Int) -> Unit, onEnd: (Boolean) -> Unit)

    fun stop()

    /** What the voice last did, for testers to report (empty when there is nothing to say). */
    val status: String get() = ""

    /** Loads the voice ahead of the first reading, on a background thread. */
    fun warmUp() {}
}

/**
 * Text as a bundled voice should be given it. Such a voice reads by looking words up in its pronunciation lists
 * and skips anything it can't find, so numbers are written out, dashes become pauses and curly apostrophes become
 * straight ones ("liv'd").
 */
object SpokenText {
    fun forVoice(text: String): String {
        var t = text
            .replace('’', '\'').replace('‘', '\'')
            .replace('“', '"').replace('”', '"')
            .replace(Regex("\\s*[—–]\\s*"), ", ")
            .replace("&", " and ")
            .replace("…", "...")
        t = Regex("\\b(\\d+)(st|nd|rd|th)\\b").replace(t) { ordinal(it.groupValues[1].toLong()) }
        t = Regex("\\b(\\d{1,3}(,\\d{3})+|\\d+)\\b").replace(t) { m ->
            val digits = m.value.replace(",", "")
            val n = digits.toLongOrNull() ?: return@replace m.value
            // A bare four-digit number in this range is almost always a year in these texts.
            if (!m.value.contains(',') && digits.length == 4 && n in 1100..2099) year(n) else words(n)
        }
        return t.replace(Regex("\\s+"), " ").trim().trimStart(',', ' ').lowercase(Locale.ROOT)
    }

    private val ones = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
    private val tens = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    /** 1843 → "eighteen forty-three", 1900 → "nineteen hundred", 2006 → "two thousand and six". */
    fun year(n: Long): String {
        val hi = n / 100
        val lo = n % 100
        return when {
            n in 2000..2009 -> words(n)
            lo == 0L -> words(hi) + " hundred"
            lo < 10 -> words(hi) + " oh " + words(lo)
            else -> words(hi) + " " + words(lo)
        }
    }

    fun words(n: Long): String = when {
        n < 0 -> "minus " + words(-n)
        n < 20 -> ones[n.toInt()]
        n < 100 -> tens[(n / 10).toInt()] + if (n % 10 != 0L) "-" + ones[(n % 10).toInt()] else ""
        n < 1000 -> ones[(n / 100).toInt()] + " hundred" + if (n % 100 != 0L) " and " + words(n % 100) else ""
        else -> {
            val scales = listOf(1_000_000_000L to "billion", 1_000_000L to "million", 1_000L to "thousand")
            val (size, name) = scales.first { n >= it.first }
            val rest = n % size
            words(n / size) + " " + name + when {
                rest == 0L -> ""
                rest < 100 -> " and " + words(rest)
                else -> " " + words(rest)
            }
        }
    }

    fun ordinal(n: Long): String {
        val w = words(n)
        val irregular = mapOf("one" to "first", "two" to "second", "three" to "third", "five" to "fifth", "eight" to "eighth",
            "nine" to "ninth", "twelve" to "twelfth")
        val last = w.substringAfterLast(' ').substringAfterLast('-')
        val head = w.removeSuffix(last)
        return head + (irregular[last] ?: if (last.endsWith("y")) last.dropLast(1) + "ieth" else last + "th")
    }
}
