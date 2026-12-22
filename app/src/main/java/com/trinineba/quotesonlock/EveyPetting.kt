package com.trinineba.quotesonlock

import kotlin.math.hypot
import kotlin.math.max

/**
 * What a hand has been doing to Evey: strokes on her head, and rubs on her belly once she has rolled over for one.
 * Everything is asked for by time, so her drawing can also ask how things stood a moment ago and let her ears follow.
 * All times are on the scene's own clock, in seconds.
 */
internal class EveyPetting {
    companion object { const val HEAD = 0; const val BELLY = 1 }

    private class Contact(val from: Float, val where: Int) { var to = Float.MAX_VALUE }
    private class Spot(val t: Float, val x: Float, val y: Float, val moved: Float)

    private val contacts = ArrayList<Contact>()
    private val spots = ArrayList<Spot>()
    private var strokes = 0
    private var counted = 0f
    private var began = -99f
    private var ended = -99f
    private var rolledAt = -99f
    private var backAt = -98f

    /** Whether she is on her back, or on her way there. */
    val rolled get() = rolledAt > backAt
    private val down get() = contacts.isNotEmpty() && contacts.last().to == Float.MAX_VALUE

    /** A finger comes down on her, or moves while down. [x], [y] are where, in her own drawing's measure. */
    fun touch(t: Float, x: Float, y: Float, where: Int) {
        if (!down) {
            if (ended > began || began < 0f) { began = t; ended = -99f; strokes = 0 }
            contacts += Contact(t, where); while (contacts.size > 12) contacts.removeAt(0)
            if (where == HEAD && !rolled) { strokes++; counted = t }
            spots += Spot(t, x, y, 0f)
        } else {
            val last = spots.last(); spots += Spot(t, x, y, hypot(x - last.x, y - last.y))
            // one long stroke is worth several
            if (where == HEAD && !rolled && t - counted > 1.3f) { strokes++; counted = t }
        }
        while (spots.size > 2 && spots[1].t < t - 3f) spots.removeAt(0)
        // more than twice, and over she goes
        if (strokes > 2 && !rolled) { rolledAt = t + .45f; strokes = 0 }
    }

    fun lift(t: Float) { if (down) contacts.last().to = t }

    /** Call before each drawing: she turns back over when the rubbing has stopped for a while, and forgets a stroke or two. */
    fun tick(t: Float) {
        if (t < began - 1f) { contacts.clear(); spots.clear(); began = -99f; ended = -99f; rolledAt = -99f; backAt = -98f; return } // the clock was set back
        if (down || contacts.isEmpty() || ended > began) return
        // timed from the last touch, not from whichever drawing happens to notice
        val since = max(contacts.last().to, if (rolled) rolledAt else -99f)
        if (rolled && t - since > 5.5f) backAt = since + 5.5f
        val over = since + (if (backAt > began) 7.5f else 4f)
        if (!rolled && t > over) ended = over
    }

    /** Whether a hand was with her at any time from [a] to [b]: a moment of her own waits for another evening then. */
    fun during(a: Float, b: Float) = began > 0f && began < b && (ended < began || ended > a)

    /** How much she feels a hand on her [where] at [t]: coming quickly, and lingering after it leaves. */
    fun felt(t: Float, where: Int): Float {
        var v = 0f
        for (c in contacts) if (c.where == where && t >= c.from) v = max(v, wakeRamp(t - c.from, 0f, .32f) * (1f - wakeRamp(t - c.to, .45f, 1.5f)))
        return v
    }

    /** Seconds since she started over onto her back, and since she started home again; below 0 if she has not. */
    fun sinceRolled(t: Float) = if (rolledAt > 0f) t - rolledAt else -1f
    fun sinceBack(t: Float) = if (backAt > rolledAt) t - backAt else -1f

    /** Where the hand is at [t], a little behind, as she follows it. */
    fun spot(t: Float): Pair<Float, Float>? {
        var w = 0f; var x = 0f; var y = 0f
        for (s in spots) if (s.t <= t) { val k = kotlin.math.exp((s.t - t) * 9f); w += k; x += s.x * k; y += s.y * k }
        return if (w > 1e-6f) Pair(x / w, y / w) else null
    }

    /** How hard her belly is being rubbed at [t], 0 to 1: it builds over a few strokes and dies away after the last. */
    fun rubbing(t: Float): Float {
        var v = 0f
        for (s in spots) { val a = t - s.t; if (a in 0f..1.4f) v += s.moved * wakeRamp(a, 0f, .25f) * (1f - wakeRamp(a, .5f, 1.4f)) }
        for (c in contacts) if (c.where == BELLY) { val a = t - c.from; if (a in 0f..1.6f) v += 110f * wakeRamp(a, 0f, .2f) * (1f - wakeRamp(a, .7f, 1.6f)) } // a tap is a tickle
        return if (contacts.any { it.where == BELLY && t - it.to < 1.6f && t >= it.from }) (v / 300f).coerceIn(0f, 1f) else 0f
    }
}
