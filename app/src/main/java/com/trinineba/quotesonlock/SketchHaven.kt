package com.trinineba.quotesonlock

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlin.math.min
import kotlin.math.pow

/**
 * Haven's own place: a still lake with a small pine island, drawn in code. The light follows the time of day (lilac
 * dawn, sea-green afternoon, moon and stars at night) and swells on the water once a breath. The longer someone stays
 * in Haven the quieter it gets ([HavenLake.settle]); things finished today rest on the water as small lights; a tap
 * on the water sends out one slow ring. Drawn in mockup units (300 x 650, see SketchMotionKit.kt).
 */
internal class HavenLakeScene : SketchScene() {
    override val still = 5f

    private class Pal(
        val sky0: Int, val sky1: Int, val sky2: Int,
        val sunX: Float, val sunY: Float, val sunR: Float, val sun: Int, val halo: Int, val haloA: Float,
        val far: Int, val near: Int, val island: Int,
        val water0: Int, val water1: Int, val water2: Int,
        val glint: Int, val mist: Int, val mistA: Float, val stars: Float,
    )

    private val morning = Pal(
        0xb9b3d3, 0xe6c9c6, 0xf6dcc0, 206f, 156f, 15f, 0xfff4dc, 0xffeccd, .55f,
        0xb8aec4, 0x9a92ad, 0x7d7896, 0xe2cbc8, 0xb6a8bf, 0x5f5a7c, 0xfff0dc, 0xfffaf6, .34f, 0f,
    )
    private val afternoon = Pal(
        0x9fbfd3, 0xd9dccb, 0xf1ddb4, 192f, 140f, 13f, 0xfffbe8, 0xfff6d6, .45f,
        0x9fb4b4, 0x7f9c9a, 0x5f7d7a, 0xcfd6c4, 0x94b0b4, 0x3f5f69, 0xfff8e2, 0xfcfaf0, .2f, 0f,
    )
    private val night = Pal(
        0x070c1f, 0x16203f, 0x2b3560, 232f, 152f, 11f, 0xf6efd8, 0xd2d7f0, .32f,
        0x202a4a, 0x151d38, 0x0c1226, 0x26305a, 0x141c38, 0x060a18, 0xebe8d7, 0xaab9e6, .1f, 1f,
    )

    private fun mix(a: Pal, b: Pal, u: Float) = if (u <= 0f) a else if (u >= 1f) b else Pal(
        mixRgb(a.sky0, b.sky0, u), mixRgb(a.sky1, b.sky1, u), mixRgb(a.sky2, b.sky2, u),
        lerp(a.sunX, b.sunX, u), lerp(a.sunY, b.sunY, u), lerp(a.sunR, b.sunR, u), mixRgb(a.sun, b.sun, u), mixRgb(a.halo, b.halo, u), lerp(a.haloA, b.haloA, u),
        mixRgb(a.far, b.far, u), mixRgb(a.near, b.near, u), mixRgb(a.island, b.island, u),
        mixRgb(a.water0, b.water0, u), mixRgb(a.water1, b.water1, u), mixRgb(a.water2, b.water2, u),
        mixRgb(a.glint, b.glint, u), mixRgb(a.mist, b.mist, u), lerp(a.mistA, b.mistA, u), lerp(a.stars, b.stars, u),
    )

    /** The palette for [h] hours (0–24): dawn, afternoon and night, with slow crossings between them. */
    private fun palette(h: Float): Pal = when {
        h < 4.5f -> night
        h < 6f -> mix(night, morning, ease((h - 4.5f) / 1.5f))
        h < 9.5f -> morning
        h < 12f -> mix(morning, afternoon, ease((h - 9.5f) / 2.5f))
        h < 16.5f -> afternoon
        h < 19.5f -> mix(afternoon, night, ease((h - 16.5f) / 3f))
        else -> night
    }

    private var phase = 0f
    private var lastT = Float.NaN
    private var backKey = -1
    private var bankKey = -1
    private val evey = HavenEvey()
    /** Where Evey's mat was last drawn, to place a finger on her. */
    private var eveyX = EVEY_X
    private var eveyY = EVEY_Y
    private val hillP = SPath()

    override fun draw(k: Sk, t: Float) {
        // the visible part of the design canvas, to place taps and to fill below a lifted lake
        val vis = k.cv.clipBounds
        k.saved {
            k.scale(MOCK)
            paint(k, t, vis.left / MOCK, vis.top / MOCK, vis.width() / MOCK, vis.height() / MOCK)
        }
    }

    private fun paint(k: Sk, t: Float, vx: Float, vy: Float, vw: Float, vh: Float) {
        val hour = HavenLake.hourNow()
        val q = (hour * 12f).toInt() // a new background every five minutes
        val p = palette(q / 12f)
        val st = HavenLake.settle
        // one breath every 10 s, slowing to 12 s as Haven settles
        val dt = if (lastT.isNaN() || t < lastT || t - lastT > 1f) 0f else t - lastT
        lastT = t
        phase = (phase + dt / lerp(10f, 12f, st)) % 1f
        val b = .5f - .5f * cosf(TAU * phase)
        val into = HavenLake.into
        // below the lake's own picture (lifted while scrolling, or drifting into a tool) the water carries on
        k.fs(hex(p.water2)); k.fillRect(vx, vy, vw, vh)
        k.saved {
            val z = 1f + .12f * into
            k.translate(150f, 300f); k.scale(z); k.translate(-150f, -300f + 30f * into)
            k.translate(0f, -HavenLake.lift)
            if (q != backKey) { forget("back"); backKey = q }
            k.draw(back(p), 0f, 0f, MW, MH)
            light(k, p, t, b, st)
            traces(k, t, b)
            rings(k, p, vx, vy, vw, vh, z, into)
            mist(k, p, t, b, st)
        }
        if (st > 0f) { k.fs(rgba(255, 170, 90, .07f * st)); k.fillRect(vx, vy, vw, vh) }
        // a soft veil low down, so labels between the cards read on the water: light by day, dark at night;
        // with the cards away there are no labels, and it lifts
        val need = 1f - HavenLake.evey * (1f - HavenLake.foot)
        val dark = HavenLake.dark(hour)
        k.fs(k.lin(0f, vy + vh * .4f, 0f, vy + vh, 0f to (if (dark) rgba(4, 7, 18, 0f) else rgba(255, 255, 255, 0f)), 1f to (if (dark) rgba(4, 7, 18, .45f * need) else rgba(255, 255, 255, .38f * need))))
        k.fillRect(vx, vy, vw, vh)
        shore(k, t, hour, q, vx, vy, vw, vh)
    }

    private fun around(hour: Float) = HavenEvey.Around(HavenBank.nightness(hour), HavenBank.dawnness(hour), HavenLake.asleep(hour), CalmLog.hard())

    /** The near bank with Evey on her mat, there only while Haven's cards have stepped aside ([HavenLake.evey]). */
    private fun shore(k: Sk, t: Float, hour: Float, q: Int, vx: Float, vy: Float, vw: Float, vh: Float) {
        val a = HavenLake.evey
        if (a <= .001f) { evey.reset(); return }
        if (q != bankKey) { forget("bank"); bankKey = q }
        val c = HavenBank.colours(q / 12f)
        // on a wide or a very tall screen the design is cropped: she keeps to the part that shows
        val dy = vy + vh - MH + 14f * (1f - a)
        eveyX = min(EVEY_X, vx + vw - 84f); eveyY = EVEY_Y + dy + HavenLake.nearer
        k.saveLayer(a)
        k.draw(cached("bank", MW, MH, MOCK * .8f) { HavenBank.paint(it, c) }, 0f, dy)
        k.saved { k.translate(eveyX, eveyY); k.scale(EVEY_SCALE); evey.draw(k, t, around(hour)) }
        // grass in front of the mat
        k.saved {
            k.translate(eveyX, eveyY + 7f); k.scale(1.12f, 1f); k.lw = 1.1f
            for (i in 0 until 46) { val x = -66f + i * 3.05f; k.ss(hex(c.leaves[i % 3])); HavenBank.blade(k, x, 4f, 2.5f + hash1(i * 3.3f) * 3.4f, (hash1(i.toFloat()) - .5f) * 5f + sinf(t + x * .05f) * .5f) }
        }
        k.restore()
    }

    override fun touched(t: Float, x: Float, y: Float): Boolean =
        HavenLake.evey > .5f && evey.touched(t, (x / MOCK - eveyX) / EVEY_SCALE, (y / MOCK - eveyY) / EVEY_SCALE, around(HavenLake.hourNow()))

    override fun untouched(t: Float) = evey.untouched(t)

    private fun hills(k: Sk, base: Float, amp: Float, f: Float, ph: Float, col: Int, flip: Boolean) {
        hillP.reset(); hillP.moveTo(0f, HZ)
        var x = 0f
        while (x <= MW + 3f) {
            val y = base - amp * (.6f + .4f * sinf(x * f + ph)) * (.55f + .45f * sinf(x * f * 2.7f + ph * 1.7f))
            hillP.lineTo(x, if (flip) 2f * HZ - y else y); x += 3f
        }
        hillP.lineTo(MW, HZ); hillP.close()
        k.fs(col); k.fill(hillP)
    }

    private fun island(k: Sk, col: Int, flip: Boolean) {
        k.saved {
            if (flip) { k.translate(0f, 2f * HZ); k.scale(1f, -1f) }
            k.fs(col); k.beginPath(); k.ellipse(78f, HZ, 40f, 6f, 0f, PIF, TAU); k.fill()
            for ((x, h) in listOf(66f to 30f, 80f to 40f, 92f to 24f)) {
                k.beginPath(); k.moveTo(x, HZ - h - 4f)
                for (i in 0..4) { val y = HZ - h - 4f + i * (h / 4f); val w = 2f + i * 2.4f; k.lineTo(x + w, y + h / 4f); k.lineTo(x + w * .45f, y + h / 4f) }
                for (i in 4 downTo 0) { val y = HZ - h - 4f + i * (h / 4f); val w = 2f + i * 2.4f; k.lineTo(x - w * .45f, y + h / 4f); k.lineTo(x - w, y + h / 4f) }
                k.closePath(); k.fill()
            }
        }
    }

    /** Sky, hills, island, water and their reflections: everything that only changes with the hour. */
    private fun back(p: Pal): Layer = cached("back", MW, MH, MOCK * .6f) { g ->
        g.fs(g.lin(0f, 0f, 0f, HZ, 0f to hex(p.sky0), .55f to hex(p.sky1), 1f to hex(p.sky2))); g.fillRect(0f, 0f, MW, HZ + 1f)
        if (p.stars > 0.01f) for (i in 0 until 70) {
            val x = hash1(i * 3.1f) * MW
            val y = hash1(i * 7.3f) * (HZ - 40f)
            g.fs(rgba(240, 238, 225, (.2f + .45f * hash1(i * 1.7f)) * p.stars)); g.fillRect(x, y, .9f, .9f)
        }
        glow(g, p.sunX, p.sunY, 34f, p.halo, .5f)
        g.fs(hex(p.sun)); g.beginPath(); g.arc(p.sunX, p.sunY, p.sunR, 0f, TAU); g.fill()
        hills(g, HZ - 6f, 34f, .021f, 1.2f, hex(p.far), false)
        hills(g, HZ, 20f, .034f, 4.1f, hex(p.near), false)
        island(g, hex(p.island), false)
        g.fs(g.lin(0f, HZ, 0f, MH, 0f to hex(p.water0), .25f to hex(p.water1), 1f to hex(p.water2))); g.fillRect(0f, HZ, MW, MH - HZ)
        g.saved {
            g.alpha = .28f
            hills(g, HZ - 6f, 34f, .021f, 1.2f, hex(p.far), true)
            hills(g, HZ, 20f, .034f, 4.1f, hex(p.near), true)
            island(g, hex(p.island), true)
        }
    }

    /** The halo round the sun or moon, its path on the water and slow ripple lines, all breathing together. */
    private fun light(k: Sk, p: Pal, t: Float, b: Float, st: Float) {
        glow(k, p.sunX, p.sunY, 90f + 22f * b, p.halo, p.haloA * (.75f + .25f * b))
        for (i in 0 until 46) {
            val y = HZ + 4f + (i / 46f).pow(1.6f) * 330f
            val depth = (y - HZ) / 330f
            val wob = sinf(t * .5f + i * 1.7f) * (2f + depth * 8f) * (1f - .6f * st)
            val w = (6f + depth * 38f) * (.7f + .5f * hash1(i * 4.4f)) * (.85f + .3f * b)
            val a = (.5f - depth * .38f) * (.55f + .45f * b) * (.6f + .4f * sinf(t * .8f + i * 2.3f))
            if (a <= 0f) continue
            softOval(k, p.sunX + wob, y + .5f, w / 2f, .9f + depth * 1.2f, p.glint, min(1f, a * 1.2f))
        }
        k.ss(withA(p.glint, .1f * (1f - .75f * st))); k.lw = .6f
        for (i in 0 until 22) {
            val y = HZ + 10f + i * i * .9f + 3f * sinf(t * .25f + i)
            val x0 = hash1(i * 9.1f) * MW - 40f + 6f * sinf(t * .2f + i)
            val len = 40f + hash1(i * 2.2f) * 90f
            k.beginPath(); k.moveTo(x0, y); k.quadTo(x0 + len / 2f, y + 1.2f * sinf(t * .4f + i), x0 + len, y); k.stroke()
        }
    }

    private fun mist(k: Sk, p: Pal, t: Float, b: Float, st: Float) {
        for (j in 0 until 3) {
            val y = HZ - 8f + j * 16f + 7f * st
            val off = fmod(t * (2f + j) * (1f - .5f * st) + j * 90f, 600f)
            val a = p.mistA * (.65f + .35f * b) * (1f - j * .25f) * (1f + .5f * st)
            for (i in -1..1) softOval(k, i * 300f + off, y, 160f, 19f, p.mist, a)
        }
    }

    /** The day's lights: one for each thing finished in Haven today, resting on the far water. */
    private fun traces(k: Sk, t: Float, b: Float) {
        val n = HavenLake.traces
        if (n <= 0) return
        val now = SystemClock.uptimeMillis()
        for (i in 0 until min(n, SPOTS.size / 2)) {
            val x = SPOTS[i * 2]
            val y = SPOTS[i * 2 + 1]
            val age = if (i == n - 1 && HavenLake.newTraceAt > 0L) (now - HavenLake.newTraceAt) / 1000f else 99f
            val a = sstep(0f, 2.5f, age)
            val s = .75f + (y - HZ) / 60f
            val bob = sinf(t * .6f + i * 2f) * .8f
            if (age < 4f) for (r0 in floatArrayOf(0f, .6f)) {
                val r = (age - r0) * 9f
                if (r <= 0f) continue
                k.ss(rgba(255, 214, 160, .4f * (1f - age / 4f))); k.lw = .7f
                k.beginPath(); k.ellipse(x, y + 1f, r * 1.6f, r * .35f, 0f, 0f, TAU); k.stroke()
            }
            glowAt(k, x, y + bob - 2f * s, 22f * s, 0xffc478, .3f * a * (.8f + .2f * b))
            k.fs(rgba(255, 222, 170, .95f * a))
            for (d in -1..1) { k.beginPath(); k.ellipse(x + d * 2.6f * s, y + bob - 2f * s - (if (d == 0) .8f * s else 0f), 1.6f * s, 3f * s, d * .5f, 0f, TAU); k.fill() }
            glowAt(k, x, y + 5f * s, 10f * s, 0xffb464, .16f * a)
        }
    }

    /** Slow rings where the water was touched. */
    private fun rings(k: Sk, p: Pal, vx: Float, vy: Float, vw: Float, vh: Float, z: Float, into: Float) {
        val now = SystemClock.uptimeMillis()
        for (r in HavenLake.ringsNow()) {
            val age = (now - r.at) / 1000f
            if (age < 0f || age > 5f) continue
            // from the screen's fraction to the lake's units (undoing the drift and the lift)
            val sx = vx + r.fx * vw
            val sy = vy + r.fy * vh
            val x = (sx - 150f) / z + 150f
            val y = (sy - 300f) / z + 300f - 30f * into + HavenLake.lift
            if (y < HZ + 2f) continue
            for (d in floatArrayOf(0f, .7f, 1.4f)) {
                val rr = (age - d) * 20f
                if (rr <= 0f) continue
                k.ss(withA(p.glint, .45f * (1f - age / 5f))); k.lw = 1f
                k.beginPath(); k.ellipse(x, y, rr, rr * .3f, 0f, 0f, TAU); k.stroke()
            }
        }
    }

    private companion object {
        const val HZ = 196f
        /** Evey's mat on the near bank: clear of the tab bar ([BAR_SAFE_Y]). */
        const val EVEY_X = 207f
        const val EVEY_Y = 533f
        const val EVEY_SCALE = .335f
        /** Where the day's lights rest, in the strip of water between the horizon and the first card. */
        val SPOTS = floatArrayOf(52f, 214f, 242f, 220f, 150f, 209f, 102f, 224f, 196f, 212f, 24f, 222f, 276f, 210f)
    }
}

/** What Haven's lake needs to know from the app: how settled it is, what was finished today, where it was touched. */
internal object HavenLake {
    /**
     * The lake as it stands in the lock-screen picture, for the thread that paints it and no other: at [hour], unlifted and
     * unvisited, with Evey there or not, her mat [nearer] down the bank so that she lies clear of the fingerprint mark. The
     * lake on the screen meanwhile goes on as it was.
     */
    class Pose(val hour: Float, val evey: Float, val nearer: Float)

    private val pose = ThreadLocal<Pose?>()

    fun <T> posed(p: Pose, paint: () -> T): T {
        pose.set(p)
        return try { paint() } finally { pose.set(null) }
    }

    /** 0 on arriving in Haven, 1 after a few quiet minutes there. */
    @Volatile var settle = 0f
        get() = if (pose.get() != null) 0f else field
    /** 0 on Haven itself, 1 inside one of its tools (the view drifts toward the water). */
    @Volatile var into = 0f
        get() = if (pose.get() != null) 0f else field
    /** How far the lake is lifted while the page scrolls, in mockup units. */
    @Volatile var lift = 0f
        get() = if (pose.get() != null) 0f else field
    /** Things finished in Haven today. */
    @Volatile var traces = 0
        get() = if (pose.get() != null) 0 else field
    /** When the newest light arrived (uptime ms), so it can arrive slowly; 0 when none arrived this session. */
    @Volatile var newTraceAt = 0L

    val nearer: Float get() = pose.get()?.nearer ?: 0f

    private val eveyNow = mutableFloatStateOf(0f)
    private val footNow = mutableFloatStateOf(0f)

    /** How far Evey and the near bank have come into view, 0 to 1. A state, so a still lake is redrawn for it too. */
    var evey: Float
        get() = pose.get()?.evey ?: eveyNow.floatValue
        set(v) { eveyNow.floatValue = v }

    /** 1 while she is in view at the foot of Haven's page, with cards and words still above her. */
    var foot: Float
        get() = if (pose.get() != null) 0f else footNow.floatValue
        set(v) { footNow.floatValue = v }

    /** Evey sleeps through the night, and is up again with the light. */
    fun asleep(h: Float = hourNow()): Boolean = h >= 20.5f || h < 6f

    class Ring(val fx: Float, val fy: Float, val at: Long)

    private val rings = ArrayList<Ring>()

    @Synchronized fun touch(fx: Float, fy: Float) {
        val now = SystemClock.uptimeMillis()
        rings.removeAll { now - it.at > 5000L }
        if (rings.size < 6) rings.add(Ring(fx, fy, now))
    }

    @Synchronized fun ringsNow(): List<Ring> = rings.toList()

    private var hourAt = 0L
    private var hour = 12f

    /** The hour of the day with minutes (checked at most once a minute). [testHour] pins it, for pictures. */
    @Volatile var testHour: Float? = null

    fun hourNow(): Float {
        pose.get()?.let { return it.hour }
        testHour?.let { return it }
        val now = System.currentTimeMillis()
        if (now - hourAt > 60_000L) {
            val c = java.util.Calendar.getInstance()
            hour = c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60f
            hourAt = now
        }
        return hour
    }

    /** Cards and words go dark over the night lake, light over the day's. */
    fun dark(h: Float = hourNow()): Boolean = h >= 18.5f || h < 5.5f

    /** [greeting] over the lake; [away] over any other scene. */
    enum class Part(val greeting: String, val away: String, val label: String) {
        MORNING("Good morning. The lake is still.", "Good morning. Take your time.", "For this morning"),
        AFTERNOON("Good afternoon. Rest here a while.", "Good afternoon. Rest here a while.", "For this afternoon"),
        EVENING("Good evening. The light is low now.", "Good evening. Rest here a while.", "For this evening"),
        NIGHT("It's late. The lake is quiet.", "It's late. Rest here a while.", "For tonight"),
    }

    fun part(h: Float = hourNow()): Part = when {
        h >= 5f && h < 11f -> Part.MORNING
        h >= 11f && h < 17f -> Part.AFTERNOON
        h >= 17f && h < 21f -> Part.EVENING
        else -> Part.NIGHT
    }

    private const val KEY = "haven_traces"

    /** Reads today's lights (a new day starts with none). */
    fun load(prefs: QuotePrefs) {
        val v = prefs.raw.getString(KEY, null) ?: return run { traces = 0 }
        traces = if (v.substringBefore('|') == today()) v.substringAfter('|').toIntOrNull() ?: 0 else 0
    }

    /** Something was finished in Haven: one more light settles on the water (seven at most). */
    fun finished(prefs: QuotePrefs) {
        load(prefs)
        if (traces >= 7) return
        traces += 1
        newTraceAt = SystemClock.uptimeMillis()
        prefs.raw.edit().putString(KEY, today() + "|" + traces).apply()
    }

    private fun today(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    /** How long a calm visit takes to settle fully. */
    const val SETTLE_SECONDS = 180f

    /** How long Haven waits, untouched, before only the lake remains. */
    const val REST_AFTER_MS = 60_000L

    /** Time spent in a tool that counts as having done it. */
    const val FINISHED_AFTER_MS = 30_000L

}
