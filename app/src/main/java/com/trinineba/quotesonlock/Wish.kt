package com.trinineba.quotesonlock

import kotlin.random.Random

/** What someone would like more of. It chooses their first line, and leans the days after towards it. */
enum class Wish(val key: String, val label: String, private val subjects: Set<Subject>, private val groups: Set<QuoteGroup>, val first: List<String>) {
    CALM(
        "calm", "A little calm", setOf(Subject.SOLITUDE, Subject.NATURE), emptySet(),
        listOf("Nothing can bring you peace but yourself.", "The butterfly counts not months but moments, and has time enough.", "If you have a garden and a library, you have everything you need."),
    ),
    COURAGE(
        "courage", "Courage", setOf(Subject.COURAGE, Subject.HOPE), emptySet(),
        listOf("A journey of a thousand miles begins with a single step.", "Courage is resistance to fear, mastery of fear, not absence of fear.", "Lord, we know what we are, but know not what we may be."),
    ),
    THINK(
        "think", "Something to think about", setOf(Subject.TRUTH, Subject.WISDOM, Subject.MEANING, Subject.SELF), emptySet(),
        listOf("We suffer more often in imagination than in reality.", "The heart has its reasons, which reason does not know.", "Only that day dawns to which we are awake."),
    ),
    SLEEP(
        "sleep", "Better sleep", setOf(Subject.DREAMS, Subject.SOLITUDE, Subject.NATURE), emptySet(),
        listOf("At all times it is a soothing thing to gaze upon the moon.", "Rest belongs to the work as the eyelids to the eyes.", "The movement of life has its rest in its own music."),
    ),
    WORDS(
        "words", "Beautiful words", setOf(Subject.ART, Subject.BOOKS), setOf(QuoteGroup.POETS),
        listOf("Hope is the thing with feathers that perches in the soul.", "What a mystery life is, and love is a mystery within a mystery.", "Wayside grass, love the star, then your dreams will come out in flowers."),
    ),
    LEARN(
        "learn", "Something new to learn", setOf(Subject.TRUTH, Subject.BOOKS), setOf(QuoteGroup.IDEAS),
        listOf("In seed-time learn, in harvest teach, in winter enjoy.", "Imagination is more important than knowledge.", "Nothing great was ever achieved without enthusiasm."),
    );

    fun matches(q: Quote): Boolean = q.category?.group in groups || subjects.any { it.key in q.subjects }

    companion object {
        private const val KEY = "wishes"

        /** For someone who asked for nothing in particular. */
        val ANYONE = listOf("Nothing can bring you peace but yourself.", "There is no charm equal to tenderness of heart.", "Only that day dawns to which we are awake.")

        fun of(prefs: QuotePrefs): Set<Wish> = prefs.raw.getString(KEY, null)?.split(',')?.mapNotNull { k -> entries.firstOrNull { it.key == k } }?.toSet().orEmpty()

        fun save(prefs: QuotePrefs, wishes: Set<Wish>) = prefs.raw.edit().putString(KEY, wishes.joinToString(",") { it.key }).apply()

        /** About half the time, only what was wished for (if [pool] has any); otherwise everything, so the days stay varied. */
        fun lean(pool: List<Quote>, wishes: Set<Wish>, random: Random = Random): List<Quote> =
            if (wishes.isEmpty() || random.nextBoolean()) pool else pool.filter { q -> wishes.any { it.matches(q) } }.ifEmpty { pool }

        /** The lines to open with for [wishes], the best first: one from each wish in turn. */
        fun firstLines(all: List<Quote>, wishes: Set<Wish>): List<Quote> {
            val lists = wishes.sortedBy { it.ordinal }.map { it.first }.ifEmpty { listOf(ANYONE) }
            val texts = (0 until lists.maxOf { it.size }).flatMap { i -> lists.mapNotNull { it.getOrNull(i) } }.distinct()
            return texts.mapNotNull { t -> all.firstOrNull { it.text == t } }
        }
    }
}
