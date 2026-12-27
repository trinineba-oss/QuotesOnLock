package com.trinineba.quotesonlock

import android.graphics.Canvas

/**
 * The themes drawn entirely in code from the design sketches (prints, lights, pages, the butterfly garden, and the literary themes).
 * Keeps the last two scenes alive (each holds its painted-once layers), so switching between the app and the
 * wallpaper doesn't repaint them, while older ones are let go.
 */
internal object SketchArt {
    private fun make(theme: AppTheme): SketchScene? = when (theme) {
        AppTheme.BUTTERFLY -> GardenScene()
        AppTheme.ONE_LINE -> OneLineScene()
        AppTheme.CYANOTYPE -> CyanotypeScene()
        AppTheme.PUPPETS -> PuppetScene()
        AppTheme.NEON -> NeonScene()
        AppTheme.WOODCUT -> WoodcutScene()
        AppTheme.ENGRAVING -> EngravingScene()
        AppTheme.DECO -> DecoScene()
        AppTheme.MANUSCRIPT -> ManuscriptScene()
        AppTheme.RISO -> RisoScene()
        AppTheme.SUNSET -> SunsetScene()
        AppTheme.INK_WASH -> InkWashScene()
        AppTheme.FIREFLY_SHAPES -> FireflyShapesScene()
        AppTheme.WIND -> WindScene()
        AppTheme.GLASS -> StainedGlassScene()
        AppTheme.WOODBLOCK -> WoodblockScene()
        AppTheme.LIGHTBOX -> LightboxScene()
        AppTheme.BOOKSHOP -> BookshopScene()
        AppTheme.ATTIC -> AtticScene()
        AppTheme.MOORS -> MoorsScene()
        AppTheme.RABBIT_HOLE -> RabbitHoleScene()
        AppTheme.STUDY -> StudyScene()
        AppTheme.SECRET_GARDEN -> SecretGardenScene()
        AppTheme.WIZARD -> WizardLibraryScene()
        AppTheme.EVEY -> EveyScene()
        AppTheme.MELTING -> MeltingHoursScene()
        AppTheme.NIGHT_DRIVE -> NightDriveScene()
        AppTheme.TERMINAL -> TerminalScene()
        AppTheme.CHAKRA -> ChakraScene()
        AppTheme.LOTUS -> LotusScene()
        AppTheme.OM -> OmScene()
        AppTheme.ASHRAM -> AshramScene()
        AppTheme.YANTRA -> YantraScene()
        AppTheme.L_BAR -> GreenBartenderScene()
        AppTheme.NIGHT_TRAIN -> NightTrainScene()
        AppTheme.LIGHTHOUSE -> LighthouseScene()
        AppTheme.ORRERY -> OrreryScene()
        AppTheme.WHALE -> WhaleScene()
        AppTheme.MORNING -> MorningScene()
        AppTheme.CRANES -> PaperCranesScene()
        AppTheme.WORDS -> WordsScene()
        AppTheme.AFFIRM -> AffirmScene()
        AppTheme.YOU_ARE -> YouAreScene()
        AppTheme.IRON_HOUR -> IronHourScene()
        AppTheme.HAVEN -> HavenLakeScene()
        AppTheme.LIBRARY -> CosmicLibraryScene()
        AppTheme.PAPA_BOIS -> PapaBoisScene()
        AppTheme.LA_DIABLESSE -> DiablesseScene()
        AppTheme.SOUCOUYANT -> SoucouyantScene()
        AppTheme.DIVALI -> DivaliScene()
        AppTheme.NOOK -> NookScene()
        AppTheme.FIREFLIES -> ForestScene()
        AppTheme.LANTERNS -> LanternLakeScene()
        AppTheme.LEAVES -> AutumnWoodScene()
        AppTheme.CANDLE -> CandleTableScene()
        AppTheme.BLOSSOM -> BlossomScene()
        AppTheme.MOUNTAINS -> MistyMountainsScene()
        AppTheme.SEA -> ReefScene()
        else -> null
    }

    /** The app's resources, for scenes that lay down shipped pictures. */
    @Volatile var res: android.content.res.Resources? = null
        private set

    /** Remembers the app's resources (cheap; only the first call stores anything). */
    fun attach(context: android.content.Context) {
        if (res == null) res = context.applicationContext.resources
    }

    private val live = LinkedHashMap<AppTheme, SketchScene>()
    private val sk = Sk(Canvas())

    private fun scene(theme: AppTheme): SketchScene? {
        live.remove(theme)?.let { live[theme] = it; return it }
        val s = make(theme) ?: return null
        live[theme] = s
        while (live.size > 2) live.remove(live.keys.first())
        return s
    }

    /**
     * Paints [theme]'s slow layers ahead of time for a [w] x [h] screen, so it opens without a stutter. Call it on a
     * background thread: the scenes on the screen are not held up, and never make way for it.
     */
    fun prepare(theme: AppTheme, w: Float, h: Float) {
        fun wanted() = synchronized(this) { theme !in live && live.size < 2 }
        if (w <= 0f || h <= 0f || !wanted()) return
        val s = make(theme) ?: return
        val dot = Canvas(android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888))
        for (t in floatArrayOf(0f, 1f)) s.render(Sk(Canvas()), dot, w, h, t, -1f)
        synchronized(this) { if (wanted()) live[theme] = s }
    }

    /** Whether [theme]'s scene is painted and waiting. */
    @Synchronized
    internal fun isLive(theme: AppTheme) = theme in live

    /** The time of the theme's still picture. */
    @Synchronized
    fun stillTime(theme: AppTheme): Float = scene(theme)?.still ?: 0f

    /**
     * Draws [theme] covering a [w] x [h] canvas at [t] seconds, or its still picture when [t] is null.
     * [wake] is the seconds into a new quote's wake, or -1 (a still picture never wakes).
     * Returns false if the theme isn't one of these.
     */
    @Synchronized
    fun draw(theme: AppTheme, canvas: Canvas, w: Float, h: Float, t: Float?, wake: Float = -1f): Boolean {
        val s = scene(theme) ?: return false
        s.render(sk, canvas, w, h, t ?: s.still, if (t == null) -1f else wake)
        clock = t ?: -1f
        return true
    }

    /**
     * [theme]'s still picture from a scene of its own, away from the ones on the screen, so it can be painted on another
     * thread without disturbing (or waiting for) them. Returns false if the theme isn't one of these.
     */
    fun apart(theme: AppTheme, canvas: Canvas, w: Float, h: Float): Boolean {
        val s = make(theme) ?: return false
        s.render(Sk(Canvas()), canvas, w, h, s.still, -1f)
        return true
    }

    /** The moving clock of the last drawing, or -1 if it was a still picture. */
    private var clock = -1f

    /** What Evey is up to at [t] on the clock she is drawn with. */
    @Synchronized
    fun eveyDoing(t: Float): String = (scene(AppTheme.EVEY) as EveyScene).doing(t)

    /** If Evey has been asleep for [nap] seconds at [t]: how long until just before she next does something. Otherwise 0. */
    @Synchronized
    fun eveySleepsFor(t: Float, nap: Float): Float {
        val s = scene(AppTheme.EVEY) as EveyScene
        fun asleep(u: Float) = s.doing(u) == ASLEEP
        var b = t; while (b > t - nap && b >= 0f) { if (!asleep(b)) return 0f; b -= .5f }
        var u = t; while (u < t + 180f && asleep(u)) u += .5f
        return kotlin.math.max(0f, u - t - 2f)
    }

    /** Whether [theme]'s picture feels a finger. */
    @Synchronized
    fun touchable(theme: AppTheme) = theme == AppTheme.EVEY

    /**
     * A finger at [x], [y] on [theme]'s picture as it covers a [w] x [h] screen (the way [draw] lays it out). Returns whether it
     * landed on something that feels it; a still picture feels nothing.
     */
    @Synchronized
    fun touch(theme: AppTheme, x: Float, y: Float, w: Float, h: Float): Boolean {
        val s = live[theme] ?: return false
        if (clock < 0f || w <= 0f || h <= 0f) return false
        val k = kotlin.math.max(w / SW, h / SH)
        return s.touched(clock, (x - (w - SW * k) / 2f) / k, (y - (h - SH * k) / 2f) / k)
    }

    /** Whether [theme]'s picture is already enjoying a hand, so a stroke is meant for it. */
    @Synchronized
    fun engaged(theme: AppTheme): Boolean = clock >= 0f && live[theme]?.engaged(clock) == true

    /** The finger has left. */
    @Synchronized
    fun untouch(theme: AppTheme) { live[theme]?.untouched(clock) }
}
