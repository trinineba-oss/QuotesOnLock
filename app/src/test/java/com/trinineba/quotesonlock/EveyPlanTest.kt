package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What Evey does next is shuffled, and nothing jumps. */
class EveyPlanTest {
    /** The moments in order, with when each begins (second 12 of its minute). */
    private fun begins(p: EveyPlan, until: Float): List<Pair<Float, Int>> {
        val out = ArrayList<Pair<Float, Int>>(); var t = 0f; var was = 0f
        while (t < until) { val q = p.second(t); if (was < 12f && q >= 12f) out += t to p.moment(t); was = q; t += .05f }
        return out
    }

    @Test fun `all seven come round before any comes again, and never twice running`() {
        for (seed in 1L..20L) {
            val m = begins(EveyPlan(seed), 3000f).map { it.second }
            assertTrue(m.size > 24)
            m.chunked(7).filter { it.size == 7 }.forEach { assertEquals(setOf(0, 1, 2, 3, 4, 5, 6), it.toSet()) }
            m.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
        }
    }

    @Test fun `the order and the rests differ`() {
        val a = begins(EveyPlan(1), 2000f); val b = begins(EveyPlan(2), 2000f)
        assertNotEquals(a.take(12).map { it.second }, b.take(12).map { it.second })
        assertNotEquals(a.take(6).map { it.second }, a.drop(6).take(6).map { it.second })
        val gaps = a.zipWithNext { x, y -> y.first - x.first }
        assertTrue("$gaps", gaps.max() - gaps.min() > 15f); assertTrue("$gaps", gaps.min() > 38f && gaps.max() < 105f)
    }

    @Test fun `she is asleep wherever her clock waits or skips, and it runs true through the rest`() {
        for (seed in 1L..10L) {
            val p = EveyPlan(seed); var t = 0f; var q = p.second(0f)
            while (t < 2000f) {
                t += .02f; val n = p.second(t); val d = n - q
                if (kotlin.math.abs(d - .02f) > .004f) assertTrue("seed $seed at $t: $q to $n", listOf(q, n).all { it <= 12f || it in 36.9f..40f || it >= 57f })
                q = n
            }
        }
    }

    @Test fun `going back in time gives the same answer`() {
        val p = EveyPlan(7); val at = listOf(5f, 700f, 90f, 2500f, 1f, 700f)
        val first = at.map { p.moment(it) to p.second(it) }
        assertEquals(first, at.reversed().map { p.moment(it) to p.second(it) }.reversed())
    }

    @Test fun `she starts anywhere, asleep`() {
        val p = EveyPlan(3); val s = (1..60).map { p.somewhere() }
        assertTrue(s.map { p.moment(it) }.toSet().size == 7); assertTrue(s.all { p.second(it) < 6f })
    }

    @Test fun `by the book it is the seven in order, a minute each`() {
        val p = EveyPlan(null)
        for (t in listOf(0f, 14f, 59f, 75f, 200f, 359f, 400f, 440f)) { assertEquals((t % 420f / 60f).toInt(), p.moment(t)); assertEquals(t % 60f, p.second(t), .001f) }
    }
}
