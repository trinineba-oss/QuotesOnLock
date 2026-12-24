package com.trinineba.quotesonlock

import kotlin.math.max
import kotlin.random.Random

/**
 * What Evey does next, and when. She has seven moments of her own (see [EveyScene]): 0 digging, 1 a dream, 2 a stretch,
 * 3 the look, 4 two turns, 5 her ball, 6 her leg. Each is written as one minute: sleep, the moment, sleep, a look round, sleep.
 * The plan shuffles them, so that all seven come round before any comes again and none comes twice running, and stretches the
 * sleep before and after each by a different length; now and then she sleeps straight through instead of looking round.
 * With no [seed] she goes by the book: the seven in order, a minute each (for tests and films).
 */
internal class EveyPlan(private val seed: Long?) {
    private class Turn(val from: Float, val moment: Int, val before: Float, val after: Float, val looks: Boolean) {
        val end get() = from + before + after + (if (looks) 60f else 60f - SKIP)
    }

    private val turns = ArrayList<Turn>()
    private val dice = seed?.let { Random(it) }
    private val bag = ArrayList<Int>()
    private var last = 0

    private fun more() {
        val from = turns.lastOrNull()?.end ?: 0f
        if (dice == null) { turns += Turn(from, turns.size % MOMENTS, 0f, 0f, true); return }
        if (bag.isEmpty()) {
            bag += (0 until MOMENTS).shuffled(dice)
            if (turns.isNotEmpty() && bag[0] == turns.last().moment) bag.add(bag.removeAt(0))
        }
        turns += Turn(from, bag.removeAt(0), dice.nextFloat() * 22f, dice.nextFloat() * 18f, dice.nextInt(3) != 0)
    }

    private fun at(t: Float): Turn {
        while (turns.isEmpty() || turns.last().end <= t) more()
        if (last >= turns.size) last = 0
        while (last > 0 && turns[last].from > t) last--
        while (turns[last].end <= t) last++
        return turns[last]
    }

    /** Which of the seven belongs to [t]. */
    @Synchronized fun moment(t: Float): Int = at(t).moment

    /** How far into its minute [t] is, 0 to 60. It waits while she sleeps on, and leaves out the look round when she does. */
    @Synchronized fun second(t: Float): Float {
        val n = at(t); val u = max(0f, t - n.from)
        val a = if (u < REST) u else max(REST, u - n.before)
        val b = if (a < DONE) a else max(DONE, a - n.after)
        return if (n.looks || b <= DONE) b else b + SKIP
    }

    /** A time at which she is asleep with one of her moments, any of them, to come: where a picture of her starts. */
    @Synchronized fun somewhere(): Float {
        if (seed == null) return 0f
        while (turns.size < 40) more()
        return turns[Random.nextInt(40)].from + 2f
    }

    companion object {
        const val MOMENTS = 7
        /** Asleep before the moment, and asleep again after it, in the minute as written. */
        private const val REST = 6f
        private const val DONE = 37f
        /** From there to when she has settled after looking round. */
        private const val SKIP = 20f

        /** The plan she keeps to while the app is running. */
        @Volatile var shared = EveyPlan(Random.nextLong())
    }
}
