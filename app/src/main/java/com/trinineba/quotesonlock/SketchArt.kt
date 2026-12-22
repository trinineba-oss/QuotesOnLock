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
        return true
    }
}
