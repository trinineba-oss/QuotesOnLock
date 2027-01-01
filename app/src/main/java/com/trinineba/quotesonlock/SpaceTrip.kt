package com.trinineba.quotesonlock

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

/** What can come into view on the way through Deep space. The nebulas are photographs by Hubble and Webb (see SOURCES.md). */
internal enum class Sight(val picture: Int, val x: Float, val y: Float, val size: Float, val called: String? = null, val away: String? = null, val light: Boolean = true) {
    // x, y and half-size are in widths of the screen, from the middle of the view
    HELIX(R.drawable.sky_helix, 0f, -.26f, .66f, "The Helix Nebula", "650 light years away"),
    BUTTERFLY(R.drawable.sky_butterfly, -.02f, -.24f, .72f, "The Butterfly Nebula", "3,800 light years away"),
    PILLARS(R.drawable.sky_pillars, .03f, -.22f, .84f, "The Pillars of Creation", "7,000 light years away"),
    VEIL(R.drawable.sky_veil, 0f, -.26f, .78f, "The Veil Nebula", "2,100 light years away"),
    ORION(R.drawable.sky_orion, 0f, -.24f, .88f, "The Orion Nebula", "1,400 light years away"),
    BUBBLE(R.drawable.sky_bubble, -.02f, -.26f, .80f, "The Bubble Nebula", "8,000 light years away"),
    LAGOON(R.drawable.sky_lagoon, 0f, -.24f, .88f, "The Lagoon Nebula", "4,000 light years away"),
    CLIFFS(R.drawable.sky_cliffs, 0f, -.26f, .92f, "The Cosmic Cliffs", "7,600 light years away"),
    TARANTULA(R.drawable.sky_tarantula, 0f, -.24f, .88f, "The Tarantula Nebula", "161,000 light years away"),

    // painted for the app, and rarer
    HOLE(R.drawable.sky_hole, 0f, -.30f, .55f, light = false),
    RINGED(R.drawable.sky_ringed, 0f, -.32f, .64f, light = false),
    BLUE(R.drawable.sky_blue, -.02f, .66f, .62f, light = false),
    TWINS(R.drawable.sky_twins, .04f, -.30f, .60f, light = false),
    CLUSTER(R.drawable.sky_cluster, .02f, -.30f, .66f),

    /** Someone sitting in light, who comes only with a line about stillness (raw/stillness.txt). */
    FIGURE(R.drawable.sky_figure, 0f, -.155f, .50f, light = false);

    companion object {
        val NEBULAS = entries.filter { it.called != null && it.away != null }
        /** Whose photograph each nebula is, in the words they ask for, and where it is published. */
        val CREDITS = mapOf(
            HELIX to ("NASA, NOAO, ESA, the Hubble Helix Nebula Team, M. Meixner (STScI), and T.A. Rector (NRAO)" to "esahubble.org/images/heic0307a"),
            BUTTERFLY to ("NASA, ESA and the Hubble SM4 ERO Team" to "esahubble.org/images/heic0910h"),
            PILLARS to ("NASA, ESA/Hubble and the Hubble Heritage Team" to "esahubble.org/images/heic1501a"),
            VEIL to ("NASA, ESA, Hubble Heritage Team" to "esahubble.org/images/heic1520a"),
            ORION to ("NASA, ESA, M. Robberto (Space Telescope Science Institute/ESA) and the Hubble Space Telescope Orion Treasury Project Team" to "esahubble.org/images/heic0601a"),
            BUBBLE to ("NASA, ESA, Hubble Heritage Team" to "esahubble.org/images/heic1608a"),
            LAGOON to ("NASA, ESA, STScI" to "esahubble.org/images/heic1808a"),
            CLIFFS to ("NASA, ESA, CSA, and STScI" to "esawebb.org/images/weic2205a"),
            TARANTULA to ("NASA, ESA, CSA, and STScI" to "esawebb.org/images/weic2212a"),
        )
        val RARE = listOf(HOLE, RINGED, BLUE, TWINS, CLUSTER)
    }
}

/**
 * The journey through Deep space. Every new quote is one step further on, and going back a quote goes back the way you
 * came. Most of the way is quiet; every few quotes, never quite when expected, a sight comes, each nebula once before any comes again,
 * and now and then, never on the first day, the seated figure. The app and the live wallpaper make the same journey.
 */
internal object SpaceTrip {
    /** From one place on the way to the next, since [start] (uptime ms). Places are counted in quotes. */
    class Leg(val from: Float, val to: Int, val start: Long) {
        /** Where we are at [now]. */
        fun at(now: Long): Float = from + (to - from) * smoother((now - start) / LEG_MS)

        /** Whether we are still under way at [now]. */
        fun moving(now: Long) = from != to.toFloat() && now - start < LEG_MS
    }

    /** How long one step takes. */
    const val LEG_MS = 3500f

    /** Quotes between one figure and the next: from [NEAR] a fitting line may bring it, from [DUE] such a line is sent for. */
    const val NEAR = 26
    const val DUE = 38

    private const val NEVER = -1000

    val leg = mutableStateOf<Leg?>(null)

    /** The step the last figure was met on. */
    @Volatile var figureAt = NEVER
        private set

    @Volatile var seed = 0
        private set

    fun smoother(v: Float): Float { val x = v.coerceIn(0f, 1f); return x * x * x * (x * (x * 6f - 15f) + 10f) }

    /** Quotes from one sight to the next, drawn from these: now and then two come together, now and then there is a long dark stretch. */
    private val GAPS = intArrayOf(1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 6, 6, 7, 9)

    /** The sights along one journey, worked out as far as anyone has gone. */
    private class Way(val seed: Int) {
        private val r = Random(seed * 131 + 7)
        private val stops = HashMap<Int, Sight>()
        private var end = 2 + r.nextInt(3)
        private var nebulas = 0
        private var rares = 0
        private var common = 1

        @Synchronized fun at(n: Int): Sight? {
            while (end <= n) {
                // About one in five is one of the rarer ones, never two running and never too long without.
                val rare = common > 0 && (common >= 8 || r.nextInt(100) < 24)
                stops[end] = if (rare) inTurn(Sight.RARE, seed + 77, rares++) else inTurn(Sight.NEBULAS, seed, nebulas++)
                common = if (rare) 0 else common + 1
                end += GAPS[r.nextInt(GAPS.size)]
            }
            return stops[n]
        }
    }

    @Volatile private var way: Way? = null

    /** What waits at step [n], leaving the figure aside: a sight about every third or fourth quote, but never by the clock. */
    fun plan(seed: Int, n: Int): Sight? {
        if (n < 0) return null
        val w = way?.takeIf { it.seed == seed } ?: Way(seed).also { way = it }
        return w.at(n)
    }

    /** How the sight at a step sits in the view: its middle and half-size in widths of the screen, how it is turned (degrees), and from which side it comes. */
    class Place(val x: Float, val y: Float, val size: Float, val tilt: Float, val fromX: Float, val fromY: Float)

    /** The place of [s] at step [n]: always the same one for the same step, but no two steps alike. The figure is always met face to face. */
    fun place(s: Sight, n: Int): Place {
        if (s == Sight.FIGURE) return Place(s.x, s.y, s.size, 0f, 0f, 0f)
        val r = Random(seed * 977 + n)
        fun either() = r.nextFloat() * 2f - 1f
        val far = r.nextInt(6) == 0 // now and then one is only passed at a distance
        val side = if (far) (if (r.nextBoolean()) .20f else -.20f) else 0f
        return Place(
            x = s.x + side + either() * (if (far) .06f else .17f), y = s.y + either() * .07f,
            size = s.size * (if (far) .50f + .12f * r.nextFloat() else .82f + .34f * r.nextFloat()),
            tilt = either() * (if (s.light) 40f else 16f),
            fromX = either() * .30f, fromY = either() * .22f,
        )
    }

    /** The [k]th of [all] in an order that shows every one before any comes again, new each time round. */
    private fun inTurn(all: List<Sight>, seed: Int, k: Int): Sight {
        fun order(round: Int) = all.shuffled(Random(seed * 31 + round))
        val now = order(k / all.size)
        // Never the same one twice running where one round meets the next.
        val first = if (k >= all.size && now[0] == order(k / all.size - 1).last()) 1 else 0
        return when (k % all.size) { 0 -> now[first]; 1 -> now[1 - first]; else -> now[k % all.size] }
    }

    fun sight(n: Int): Sight? = if (n == figureAt) Sight.FIGURE else plan(seed, n)

    /** The journey so far, read once from [prefs]. */
    fun load(prefs: QuotePrefs): Leg = leg.value ?: synchronized(this) {
        leg.value ?: run {
            val p = prefs.raw
            if (!p.contains("space_seed")) p.edit().putInt("space_seed", Random.nextInt(1, 1_000_000)).putLong("space_day", Discovery.today()).apply()
            seed = p.getInt("space_seed", 1)
            figureAt = p.getInt("space_figure", NEVER)
            eveyDay = p.getLong("space_evey", 0L)
            val n = p.getInt("space_step", 1)
            Leg(n.toFloat(), n, 0L).also { leg.value = it }
        }
    }

    /** Whether Deep space is anyone's picture just now. */
    private fun chosen(prefs: QuotePrefs) = prefs.theme == AppTheme.SPACE || prefs.lockTheme == AppTheme.SPACE

    /** The quote now showing is [quote]; a new one is a step on, or a step [back]. */
    fun arrive(context: Context, prefs: QuotePrefs, quote: String, back: Boolean = false, now: Long = SystemClock.uptimeMillis(), today: Long = Discovery.today()) {
        if (!chosen(prefs)) return
        val was = load(prefs)
        val p = prefs.raw
        if (p.getInt("space_quote", 0) == quote.hashCode()) return
        val first = !p.contains("space_quote")
        // The quote already up when Deep space is first chosen is where the journey starts.
        val n = if (first) was.to else (was.to + if (back) -1 else 1).coerceAtLeast(0)
        val edit = p.edit().putInt("space_quote", quote.hashCode()).putInt("space_step", n)
        if (!back && since(n) >= NEAR && today > p.getLong("space_day", today) && quote in still(context)) {
            figureAt = n
            edit.putInt("space_figure", n)
        }
        edit.apply()
        if (n != was.to) leg.value = Leg(was.at(now), n, now)
    }

    private fun since(n: Int) = n - figureAt.coerceAtLeast(0)

    /** When the figure is due, the lines of [pool] it could come with; otherwise nothing, and the next quote is any quote. */
    fun wish(context: Context, prefs: QuotePrefs, pool: List<Quote>, today: Long = Discovery.today()): List<Quote> {
        if (!chosen(prefs)) return emptyList()
        val n = load(prefs).to + 1
        if (since(n) < DUE || today <= prefs.raw.getLong("space_day", today)) return emptyList()
        val lines = still(context)
        return pool.filter { it.text in lines }
    }

    @Volatile private var lines: Set<String>? = null

    /** The lines of stillness, awakening and oneness the figure comes with. */
    fun still(context: Context): Set<String> = lines ?: context.applicationContext.resources.openRawResource(R.raw.stillness).bufferedReader()
        .useLines { all -> all.filter { it.isNotBlank() && !it.startsWith("#") }.map { it.replace("\\n", "\n") }.toSet() }.also { lines = it }

    // ---- Evey ----

    /** The day Evey last passed (see [EveyInSpace]). */
    @Volatile private var eveyDay = 0L

    /** Whether it is her day: she comes every other day, once, to the app or the live wallpaper, whichever is looked at first. */
    fun eveyDue(today: Long = Discovery.today()): Boolean = today - eveyDay >= EveyInSpace.EVERY_DAYS || today < eveyDay

    fun eveyCame(context: Context, today: Long = Discovery.today()) {
        if (eveyDay == today) return
        eveyDay = today
        QuotePrefs(context).raw.edit().putLong("space_evey", today).apply()
    }

    /** For tests: forget the journey held in memory. */
    fun forget() { leg.value = null; figureAt = NEVER; eveyDay = 0L }
}
