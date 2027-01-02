package com.trinineba.quotesonlock

import android.Manifest
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.IconButton
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Typography
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

class MainActivity : ComponentActivity() {
    // "Remove animations" has no broadcast, so look again each time the app comes back to the front.
    override fun onResume() {
        super.onResume()
        SkyPace.open()
        Motion.refresh(this)
        Moves.still.value = Moves.animationsOff(this)
        Pause.refresh(this)
        LockTryOn.refresh(this)
        StoreUpdates.check(this)
    }

    // A touch anywhere wakes a night sky that has come to rest.
    override fun onUserInteraction() {
        super.onUserInteraction()
        SkyPace.touch()
    }

    // A downloaded update the person put off finishes while the app is out of sight.
    override fun onStop() {
        super.onStop()
        if (StoreUpdate.state.value == StoreUpdate.State.Ready && !isChangingConfigurations) StoreUpdates.finish(this)
    }

    @Deprecated("Play's in-app update flow still reports through here")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        StoreUpdates.onResult(requestCode, resultCode)
    }

    companion object {
        /** Opens About & sources, where the update card is (from the "update available" notification). */
        const val EXTRA_OPEN_UPDATES = "open_updates"
        const val EXTRA_OPEN_LEARN = "open_learn"
        /** Opens worry time (from its reminder). */
        const val EXTRA_OPEN_WORRY = "open_worry"
        /** Opens Words to stand on with today's line (from the morning affirmation). */
        const val EXTRA_OPEN_AFFIRM = "open_affirm"
        /** Opens a tool straight away: "sos", "breathe", "sounds", or "today" (from the icon shortcuts and the quick settings tile). */
        const val EXTRA_OPEN_TOOL = "open_tool"
    }

    /** Counts taps on the daily notification's "Today's lesson", so the screen opens Learn each time. */
    private val learnRequests = androidx.compose.runtime.mutableIntStateOf(0)
    private val worryRequests = androidx.compose.runtime.mutableIntStateOf(0)
    private val affirmRequests = androidx.compose.runtime.mutableIntStateOf(0)
    /** The tool a shortcut or the quick settings tile asked for, with a count so the same one can be asked again. */
    private val toolRequests = androidx.compose.runtime.mutableStateOf<Pair<String, Int>?>(null)
    private fun askTool(intent: Intent?) {
        val asked = intent?.getStringExtra(EXTRA_OPEN_TOOL) ?: return
        // The ritual shortcut asks for "the ritual of the hour".
        val t = if (asked == "ritual:now") "ritual:" + Rituals.now(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)).key else asked
        toolRequests.value = t to ((toolRequests.value?.second ?: 0) + 1)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_LEARN, false)) learnRequests.intValue++
        if (intent.getBooleanExtra(EXTRA_OPEN_WORRY, false)) worryRequests.intValue++
        if (intent.getBooleanExtra(EXTRA_OPEN_AFFIRM, false)) affirmRequests.intValue++
        askTool(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = QuotePrefs(this)
        // A random theme, if chosen: a new one each day, or each time the app starts.
        val themeBefore = prefs.theme
        if (savedInstanceState == null) when (prefs.randomTheme) {
            "open" -> prefs.shuffleTheme()
            "daily" -> {
                val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                if (prefs.randomThemeDay != today) {
                    prefs.randomThemeDay = today
                    prefs.shuffleTheme()
                }
            }
        }
        if (prefs.theme != themeBefore) {
            // The lock-screen card and widgets follow the app's theme unless they have their own.
            val app = applicationContext
            Thread {
                if (prefs.enabled) QuoteRepository(app, prefs).current()?.let { QuoteNotifier.show(app, it) }
                QuoteWidgets.refresh(app)
            }.start()
        }
        QuoteRepository(this, prefs).preload()
        if (prefs.enabled || QuoteWidgets.hasAny(this)) QuoteScheduler.ensureScheduled(this, prefs.intervalMinutes)
        Updater.schedule(this, prefs.updateCheck)
        DailyPicture.load(prefs)
        if (DailyPicture.on(prefs)) Thread { DailyPicture.morning(applicationContext); DailyPicture.schedule(applicationContext) }.start()
        val openUpdates = intent.getBooleanExtra(EXTRA_OPEN_UPDATES, false)
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_LEARN, false)) learnRequests.intValue++
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_WORRY, false)) worryRequests.intValue++
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_AFFIRM, false)) affirmRequests.intValue++
        if (savedInstanceState == null) askTool(intent)
        CalmScene.load(this)
        TimeOfDay.load(prefs)
        NightLight.load(prefs)
        Motion.refresh(this)
        Moves.still.value = Moves.animationsOff(this)
        Pause.refresh(this)
        LockTryOn.refresh(this)
        Rating.noteFirstOpen(this)
        QuoteTypefaces.init(this)
        setContent {
            var theme by remember { mutableStateOf(prefs.theme) }
            var animate by remember { mutableStateOf(prefs.animateBackground) }
            var cardOpacity by remember { mutableStateOf(prefs.cardOpacity) }
            var cardSoftness by remember { mutableStateOf(prefs.cardSoftness) }
            var motionSpeed by remember { mutableStateOf(prefs.motionSpeed) }
            var auroraIntensity by remember { mutableStateOf(prefs.auroraIntensity) }
            // With "Follow the time of day" on, the app's background follows the hour (checked each minute).
            val byTime by TimeOfDay.on
            var hour by remember { mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) }
            LaunchedEffect(byTime) {
                while (byTime) {
                    hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    kotlinx.coroutines.delay(60_000)
                }
            }
            QuotesTheme(if (byTime) TimeOfDay.theme(hour) else theme, animate, cardOpacity, auroraIntensity, cardSoftness, motionSpeed) {
                Box(with(ScreenMotion) { Modifier.fillMaxSize().screenChange() }) {
                    QuotesScreen(
                        prefs = prefs,
                        repo = QuoteRepository(this@MainActivity, prefs),
                        theme = theme,
                        animate = animate,
                        onTheme = { theme = it },
                        onAnimate = { animate = it },
                        cardOpacity = cardOpacity,
                        onCardOpacity = { cardOpacity = it },
                        cardSoftness = cardSoftness,
                        onCardSoftness = { cardSoftness = it },
                        motionSpeed = motionSpeed,
                        onMotionSpeed = { motionSpeed = it },
                        auroraIntensity = auroraIntensity,
                        onAuroraIntensity = { auroraIntensity = it },
                        openUpdates = openUpdates,
                        learnRequest = learnRequests.intValue,
                        worryRequest = worryRequests.intValue,
                        toolRequest = toolRequests.value,
                        affirmRequest = affirmRequests.intValue,
                    )
                }
                WordSheetHost()
            }
        }
    }
}

@Composable
private fun QuotesTheme(
    theme: AppTheme,
    animate: Boolean,
    cardOpacity: Float,
    auroraIntensity: Float,
    cardSoftness: Float,
    motionSpeed: Float,
    content: @Composable () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    // In Calm, the background (and the colours that go with it) becomes the calm scene.
    val (shownTheme, wantsMotion) = CalmScene.shown(theme, animate)
    // Battery saver, or animations turned off on the phone: the person decides whether themes keep moving.
    val hold by Motion.hold.collectAsState()
    val choiceVersion by Motion.choices.collectAsState()
    val choice = remember(hold, choiceVersion) { Motion.choice(context, hold) }
    val shownAnimate = wantsMotion && (hold == Motion.Hold.NONE || choice == "move")
    // Asked once per mode, the first time it happens with a moving theme; the answer is remembered.
    if (wantsMotion && hold != Motion.Hold.NONE && choice == "ask") {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { Motion.choose(context, hold, "still") },
            title = { Text(if (hold == Motion.Hold.BATTERY_SAVER) "Battery saver is on" else "Animations are off") },
            text = {
                Text(
                    "Moving themes use a little more battery. Would you like your theme to keep moving while " +
                        Motion.modeName(hold) + ", or rest as a still picture? You can change this any time in Appearance.",
                )
            },
            confirmButton = { TextButton(onClick = { Motion.choose(context, hold, "move") }) { Text("Keep moving") } },
            dismissButton = { TextButton(onClick = { Motion.choose(context, hold, "still") }) { Text("Hold still") } },
        )
    }
    // The lake's light changes with the hour, and the cards and words change with it while the app stays open.
    var lakeLight by remember { mutableStateOf(HavenLake.part() to HavenLake.dark()) }
    if (shownTheme == AppTheme.HAVEN) LaunchedEffect(Unit) {
        while (true) { lakeLight = HavenLake.part() to HavenLake.dark(); kotlinx.coroutines.delay(60_000) }
    }
    // So does the rainy street's.
    var rainLight by remember { mutableStateOf(RainStreet.part()) }
    if (shownTheme == AppTheme.RAIN) LaunchedEffect(Unit) {
        while (true) { rainLight = RainStreet.part(); kotlinx.coroutines.delay(30_000) }
    }
    val colors = (androidx.compose.runtime.key(lakeLight, rainLight) { shownTheme.colorScheme(cardOpacity) } ?: when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }).let { c ->
        // The picture themes set only their card colour; the other panel tones follow it, instead of Material's grey.
        if (shownTheme == AppTheme.CLASSIC || shownTheme == AppTheme.BLACK) c else {
            fun tone(by: Float) = androidx.compose.ui.graphics.lerp(c.surface.copy(alpha = 1f), c.onSurface, by)
            c.copy(surfaceContainerLowest = tone(0f), surfaceContainerLow = tone(0.02f), surfaceContainer = tone(0.04f), surfaceContainerHigh = tone(0.07f))
        }
    }
    val folk by Folk.shown
    // Over a folktale's colours the card turns a deep shade of them, with their accent, and light text.
    val shownColors = folk?.let { f ->
        colors.copy(
            primary = f.accent,
            onPrimary = Color(0xFF14100C),
            surfaceContainerHighest = f.card.copy(alpha = colors.surfaceContainerHighest.alpha.coerceIn(0.78f, 0.95f)),
            // the tab bar and menus too, so their light text has a dark ground on every theme
            surface = f.card,
            surfaceContainerLow = f.card,
            surfaceContainer = f.card,
            surfaceContainerHigh = f.card,
            onSurface = Color(0xFFF4F1EA),
            onSurfaceVariant = Color(0xFFD6D0D8),
            // the header and hints sit on the shaded colours, so they are light whatever the theme
            onBackground = Color(0xFFF4F1EA),
        )
    } ?: if (shownTheme == AppTheme.HAVEN && Backdrop.today.value) {
        // Evey rests under Today's cards: on a small phone, or as they pass over her, she must not show through the words.
        colors.copy(surfaceContainerHighest = colors.surfaceContainerHighest.copy(alpha = maxOf(colors.surfaceContainerHighest.alpha, 0.94f)))
    } else colors
    // Dim at night: after nine the picture darkens and warms and moving themes slow down (checked each minute).
    val nightLight by NightLight.on
    var nightNow by remember { mutableStateOf(false) }
    LaunchedEffect(nightLight) {
        while (nightLight) {
            nightNow = NightLight.isNight(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
            kotlinx.coroutines.delay(60_000)
        }
        nightNow = false
    }
    val night = nightLight && nightNow
    MaterialTheme(colorScheme = shownColors, typography = shownTheme.typography(appTypography())) {
        CompositionLocalProvider(LocalMotionSpeed provides motionSpeed * (if (night) NightLight.SLOW else 1f), LocalCardSoftness provides cardSoftness) {
            val aside by Backdrop.cleared
            val pageAlpha by androidx.compose.animation.core.animateFloatAsState(
                if (aside) 0f else 1f, androidx.compose.animation.core.tween(if (aside) 450 else 300), label = "aside",
            )
            val hand = androidx.compose.ui.platform.LocalHapticFeedback.current
            val bare = shownTheme != AppTheme.CLASSIC && shownTheme != AppTheme.BLACK
            Box(
                Modifier.fillMaxSize().touchPicture(
                    shownTheme, shownAnimate,
                    onClear = if (bare) ({ hand.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); Backdrop.cleared.value = true }) else null,
                    onRestore = { Backdrop.cleared.value = false },
                ),
            ) {
                // Off Today, the picture steps back (dimmed and softened) so whatever is on top of it reads easily.
                val recede by Backdrop.recede
                val pictured = shownTheme != AppTheme.CLASSIC && shownTheme != AppTheme.BLACK
                val amount by androidx.compose.animation.core.animateFloatAsState(
                    if (recede && pictured) 1f else 0f, androidx.compose.animation.core.tween(600), label = "recede",
                )
                // (Evey's room paints her itself, on her own clock.)
                if (!Backdrop.covered.value) androidx.compose.animation.Crossfade(
                    targetState = shownTheme to shownAnimate,
                    animationSpec = androidx.compose.animation.core.tween(900),
                    label = "background",
                    modifier = (if (amount > 0f) Modifier.blur((8 * amount).dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle) else Modifier)
                        .graphicsLayer { translationY = Focus.drift.floatValue },
                ) { (t, a) -> ThemedBackground(t, a, auroraIntensity) }
                val veil by androidx.compose.animation.core.animateFloatAsState(
                    if (night && pictured) 1f else 0f, androidx.compose.animation.core.tween(2500), label = "night",
                )
                if (veil > 0f) Box(Modifier.fillMaxSize().background(Color(NightLight.VEIL).let { it.copy(alpha = it.alpha * veil) }))
                // A folktale on Today brings its country's colours; the wallpaper returns with the next quote.
                var lastFolk by remember { mutableStateOf<FolkPalette?>(null) }
                folk?.let { lastFolk = it }
                androidx.compose.animation.AnimatedVisibility(
                    visible = folk != null,
                    enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(700)),
                    exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(700)),
                ) { lastFolk?.let { FolkBackdrop(it, shownAnimate) } }
                if (amount > 0f) {
                    val light = ThemeGroups.light(shownTheme)
                    Box(Modifier.fillMaxSize().background((if (light) Color.White else Color.Black).copy(alpha = (if (light) 0.5f else 0.5f) * amount)))
                }
                if (shownTheme == AppTheme.HAVEN && !HavenLake.dark()) Box(Modifier.fillMaxSize().drawBehind {
                    val m = Backdrop.mist.floatValue * .56f * pageAlpha
                    if (m > 0f) drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.White.copy(alpha = m), .68f to Color.White.copy(alpha = m), .77f to Color.White.copy(alpha = m * (1f - Backdrop.bank.floatValue)), 1f to Color.White.copy(alpha = m * (1f - Backdrop.bank.floatValue))))
                })
                Box(Modifier.fillMaxSize().drawBehind {
                    val d = Backdrop.dusk.floatValue * .62f * pageAlpha
                    if (d > 0f) drawRect(Color(0xFF0A0712).copy(alpha = d))
                })
                val top = ThemeGroups.topShade(shownTheme)
                if (folk == null && top > 0f) {
                    val ground = shownColors.surfaceContainerHighest.copy(alpha = 1f)
                    Box(Modifier.fillMaxWidth().height(176.dp).graphicsLayer { alpha = top * pageAlpha * (1f - amount) }.background(ThemeGroups.topShade(ground)))
                }
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = pageAlpha }) { content() }
                if (aside) PageAside(shownTheme)
            }
        }
    }
}

/** Whether the picture behind the app should step back, because a page to read or choose from is on top of it. */
internal object Backdrop {
    val recede = mutableStateOf(false)

    /** Today's page, or Haven's, has stepped aside, after a press and hold, to leave only the picture. */
    val cleared = mutableStateOf(false)

    /** Today is the page on screen, so the picture may say what it shows (see [SpaceArt]). */
    val today = mutableStateOf(false)

    /** Everything mode: cards fill Today down to the tabs. */
    val filled = mutableStateOf(false)

    /** Whether the picture can be seen, and so touched: not under a page to read, nor behind a folktale's own colours. */
    val showing get() = !recede.value && Folk.shown.value == null

    /** By day a mist comes up on Haven's lake as the page is scrolled, so the headings on the water can be read (0 to 1). */
    val mist = androidx.compose.runtime.mutableFloatStateOf(0f)

    /** On Discover the stars dim as the page is scrolled, so the headings that pass over them can be read (0 to 1). */
    val dusk = androidx.compose.runtime.mutableFloatStateOf(0f)

    /** How much of the near bank is in view at the foot of Haven, where the mist stays off Evey (0 to 1). */
    val bank = androidx.compose.runtime.mutableFloatStateOf(0f)

    /** Something opaque is painted over the whole picture, so it need not be drawn. */
    val covered = mutableStateOf(false)
}

/** How often, as the end of "every …": hour, 15 min, day. */
private fun everyWord(minutes: Long): String =
    INTERVALS.firstOrNull { it.first == minutes }?.second?.lowercase()?.let { if (it == "1 hour") "hour" else if (it == "daily") "day" else it } ?: "$minutes min"

private val INTERVALS = listOf(
    15L to "15 min",
    30L to "30 min",
    60L to "1 hour",
    180L to "3 hours",
    360L to "6 hours",
    720L to "12 hours",
    1440L to "Daily",
)

@Composable
private fun QuotesScreen(
    prefs: QuotePrefs,
    repo: QuoteRepository,
    theme: AppTheme,
    animate: Boolean,
    onTheme: (AppTheme) -> Unit,
    onAnimate: (Boolean) -> Unit,
    cardOpacity: Float,
    onCardOpacity: (Float) -> Unit,
    cardSoftness: Float,
    onCardSoftness: (Float) -> Unit,
    motionSpeed: Float,
    onMotionSpeed: (Float) -> Unit,
    auroraIntensity: Float,
    onAuroraIntensity: (Float) -> Unit,
    openUpdates: Boolean = false,
    /** Goes up each time the daily notification's "Today's lesson" is tapped: open Discover › Learn. */
    learnRequest: Int = 0,
    worryRequest: Int = 0,
    toolRequest: Pair<String, Int>? = null,
    affirmRequest: Int = 0,
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(prefs.enabled) }
    var interval by remember { mutableStateOf(prefs.intervalMinutes) }
    var allowRepeats by remember { mutableStateOf(prefs.allowRepeats) }
    var swipeCard by remember { mutableStateOf(prefs.swipeCard) }
    var ideasMix by remember { mutableStateOf(prefs.ideasMix) }
    var tool by rememberSaveable { mutableStateOf<String?>(null) }
    // Where a guided session returns to: its library page when opened from there, otherwise the page underneath.
    var guideBack by rememberSaveable { mutableStateOf<String?>(null) }
    var mythsMix by remember { mutableStateOf(prefs.mythsMix) }
    var quoteFont by remember { mutableStateOf(prefs.font) }
    var quoteSize by remember { mutableStateOf(prefs.size) }
    var quoteColor by remember { mutableStateOf(prefs.textColor) }
    var lockTheme by remember { mutableStateOf(prefs.lockTheme) }
    var revealMode by remember { mutableStateOf(prefs.revealMode) }
    var hex by rememberSaveable { mutableStateOf("") }
    var categories by remember { mutableStateOf(prefs.enabledCategories) }
    var query by rememberSaveable { mutableStateOf("") }
    var onlyOn by rememberSaveable { mutableStateOf(false) }
    var sourceQuery by rememberSaveable { mutableStateOf("") }
    var openSources by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })) { mutableStateOf(emptySet<String>()) }
    var expandedGroups by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })) { mutableStateOf(setOf(QuoteGroup.THEME.name)) }
    // The app opens on the quote as it was saved, at once; its type, subjects and links join when the collection has been read.
    var current by remember { mutableStateOf(repo.current(now = true)) }
    var canGoBack by remember { mutableStateOf(repo.hasPrevious()) }
    var custom by remember { mutableStateOf(repo.custom()) }
    var favorites by remember { mutableStateOf(repo.favorites(now = true)) }
    // Notes and collections on favourites.
    var favInfo by remember { mutableStateOf(repo.favoriteInfo()) }
    var collections by remember { mutableStateOf(repo.collections()) }
    var favFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var noteFor by remember { mutableStateOf<Quote?>(null) }
    var listsFor by remember { mutableStateOf<Quote?>(null) }
    var writingAbout by remember { mutableStateOf<Quote?>(null) }
    var writingPair by remember { mutableStateOf<Pair<Quote, Quote>?>(null) }
    // The quote page (a tap on a quote), with the tab it opens on.
    var quotePage by remember { mutableStateOf<Pair<Quote, String?>?>(null) }
    var cardMenu by remember { mutableStateOf(false) }
    var puttingUp by remember { mutableStateOf<Quote?>(null) }
    var sendingTo by remember { mutableStateOf<Quote?>(null) }
    val pausedUntil by Pause.until.collectAsState()
    // Each new quote, however it came, is a step on through Deep space.
    LaunchedEffect(current?.text, theme) { current?.let { SpaceTrip.arrive(context, prefs, it.text) }; SkyPace.touch() }
    // The tab Settings was opened from, so Back returns there.
    var lastTab by rememberSaveable { mutableStateOf(Page.HOME) }
    // Appearance opened straight from a tab's palette button goes back to that tab, not to Settings.
    var appearanceFromTab by rememberSaveable { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(prefs.favoritesOnly) }
    val newQuote = rememberDraft(prefs, "quote"); val newBy = rememberDraft(prefs, "quote_by")
    var newText by newQuote::text
    var newAuthor by newBy::text
    var page by rememberSaveable { mutableStateOf(if (openUpdates) Page.ABOUT else Page.HOME) }
    var solaceScene by remember { mutableStateOf(false) }
    // Calm and its tools show the calm wallpaper.
    LaunchedEffect(page, tool) {
        CalmScene.active.value = (page == Page.TOOLBOX || tool != null) && tool?.startsWith("ritual") != true
        CalmScene.discover.value = page == Page.DISCOVER
    }
    // Discover has a wallpaper of its own, unless that is switched off (or the app is pure black).
    val discoverOn by CalmScene.discoverOn.collectAsState()
    val discoverSky = CalmScene.ownDiscover(if (TimeOfDay.on.value) AppTheme.STARRY else theme, discoverOn)
    // After a Calm tool, one optional "how do you feel now?" (when it was used for at least a minute).
    var rateTool by remember { mutableStateOf<String?>(null) }
    // A ritual that opened one of the tools as a step, to go back to when that tool closes.
    var ritualResume by rememberSaveable { mutableStateOf<String?>(null) }
    var lastTool by remember { mutableStateOf<String?>(null) }
    /** Where a tool opened from another one goes back to. */
    var toolAfter by remember { mutableStateOf<String?>(null) }
    var toolSince by remember { mutableStateOf(0L) }
    LaunchedEffect(tool) {
        tool?.let { Explore.noteOpened(prefs, "tool:$it") }
        val now = System.currentTimeMillis()
        val t = tool
        if (t != null) {
            lastTool = t
            toolSince = now
        } else {
            toolAfter = null
            val back = ritualResume
            if (back != null) {
                // Back into the ritual: no "how do you feel now?" in the middle of it.
                ritualResume = null
                lastTool = null
                rateTool = null
                tool = back
                return@LaunchedEffect
            }
            val was = lastTool
            if (was != null && rateTool == null && CalmLog.rated(was) && now - toolSince >= 60_000L) rateTool = was
            // Half a minute or more in one of Haven's tools counts as having done it: a light rests on the lake.
            if (was != null && page == Page.TOOLBOX && !was.startsWith("help") && was != "guide" && now - toolSince >= HavenLake.FINISHED_AFTER_MS) HavenLake.finished(prefs)
            lastTool = null
        }
    }
    DisposableEffect(Unit) { onDispose { CalmScene.active.value = false; CalmScene.discover.value = false } }
    val scope = rememberCoroutineScope()
    val currentBuild = remember { Updater.currentBuild(context) }
    var updateCheck by remember { mutableStateOf(prefs.updateCheck) }
    var latest by remember { mutableStateOf<Release?>(null) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var updateBusy by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }
    var downloaded by remember { mutableStateOf<java.io.File?>(null) }
    var updateFailed by remember { mutableStateOf(false) }

    fun failureText(e: Exception, what: String): String = when (e) {
        is java.net.UnknownHostException ->
            "Your phone couldn't reach github.com for this app. Turn on network access for it in Settings > Apps > " +
                "Quotes on Lock (\"Allow network usage\", or Mobile data and Wi-Fi), and check that Private DNS or an " +
                "ad blocker isn't blocking GitHub. Or download it in your browser below."
        is java.net.SocketTimeoutException -> "GitHub took too long to answer. Try again, or download it in your browser below."
        else -> "Couldn't $what: ${e.message ?: e.javaClass.simpleName}"
    }
    var wallpaperQuote by remember { mutableStateOf(prefs.wallpaperShowQuote) }
    var wallpaperOnWords by remember { mutableStateOf(prefs.wallpaperQuoteOnWords) }
    var wallpaperPosition by remember { mutableStateOf(prefs.wallpaperQuotePosition) }
    var wallpaperHome by remember { mutableStateOf(prefs.wallpaperHome) }
    var wallpaperTap by remember { mutableStateOf(prefs.wallpaperDoubleTap) }
    var wallpaperMotion by remember { mutableStateOf(prefs.wallpaperMotion) }
    val sources = remember { readSources(context) }
    // The sources split at their headings: (heading, its lines).
    val sourceSections = remember(sources) {
        val out = mutableListOf<Pair<String, MutableList<Pair<Int, String>>>>()
        sources.forEach { (kind, text) ->
            if (kind == 0) out.add(text to mutableListOf()) else {
                if (out.isEmpty()) out.add("Sources" to mutableListOf())
                out.last().second.add(kind to text)
            }
        }
        out.filter { it.second.isNotEmpty() }.map { (title, lines) ->
            (if (title == "Sources") "Public-domain texts and translations" else title) to lines.toList()
        }
    }
    // Open pages of the quote browser, innermost last; empty means the main screen.
    var browse by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.listSaver<List<String>, String>(save = { it }, restore = { it })) { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(browse) { browse.lastOrNull()?.let { Explore.noteOpened(prefs, "browse:$it") } }
    // Opening a tool, a book or a page under Settings rises into place; going back settles down. Tabs don't move.
    ScreenChange(
        key = tool?.let { "tool:$it" } ?: browse.lastOrNull()?.let { "browse:${browse.size}:$it" } ?: "page:${page.name}",
        // A tool sits over everything; below it, each page opened from Discover or Settings is one step deeper.
        depth = (if (tool != null) 100 else 0) + browse.size + (if (page in TABS) 0 else 1),
    )
    // The question under the home quote; its switch is in Notes & journal, so read it again on coming back.
    val reflectOn = remember(page, browse) { prefs.reflectPrompt }
    val libraryRequest by LibraryLinks.open.collectAsState()
    LaunchedEffect(libraryRequest) {
        libraryRequest?.let { route ->
            LibraryLinks.open.value = null
            browse = if (page == Page.DISCOVER) browse + route else listOf(route)
            page = Page.DISCOVER
        }
    }
    LaunchedEffect(affirmRequest) {
        if (affirmRequest > 0) {
            page = Page.TOOLBOX
            browse = emptyList()
            tool = "affirm:today"
        }
    }
    LaunchedEffect(toolRequest) {
        val (name, _) = toolRequest ?: return@LaunchedEffect
        if (name.startsWith("route:")) return@LaunchedEffect // handled below, once routes are known
        quotePage = null
        browse = emptyList()
        if (name == "today") { tool = null; page = Page.HOME } else { page = Page.TOOLBOX; tool = name }
    }
    LaunchedEffect(worryRequest) {
        if (worryRequest > 0) {
            page = Page.TOOLBOX
            browse = emptyList()
            tool = "worrytime"
        }
    }
    LaunchedEffect(learnRequest) {
        if (learnRequest > 0) {
            page = Page.DISCOVER
            browse = listOf("learn")
        }
    }

    // The notification's "Next quote" button changes the quote while the app is in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        current = repo.current(now = true)
        canGoBack = repo.hasPrevious()
        favorites = repo.favorites(now = true); favInfo = repo.favoriteInfo(); collections = repo.collections()
    }
    var collectionRead by remember { mutableStateOf(repo.ready) }
    LaunchedEffect(Unit) {
        if (collectionRead) return@LaunchedEffect
        repo.read()
        current = repo.current(); favorites = repo.favorites(); collectionRead = true
    }
    // Leaving the app: draw any look changes onto the home-screen widgets.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { QuoteWidgets.refresh(context) }

    // The welcome for someone new, or a page of what is new for someone back after a big update.
    var news by rememberSaveable { mutableStateOf(WhatsNew.pageDue(prefs)) }
    var welcome by rememberSaveable { mutableStateOf(!prefs.welcomeDone || news) }
    // Someone who came for something (a shortcut, a reminder) gets that alone; the news waits for the next time the app is simply opened.
    LaunchedEffect(toolRequest, learnRequest, worryRequest, affirmRequest) {
        if (news && (toolRequest != null || learnRequest > 0 || worryRequest > 0 || affirmRequest > 0)) { news = false; welcome = !prefs.welcomeDone }
    }
    // Simple or Everything: how much each page shows. Settled once, before the welcome (see AppMode).
    var simple by remember { AppMode.settle(prefs); mutableStateOf(AppMode.simple(prefs)) }
    // In Simple, "More" on a page shows that page in full until you leave it.
    var discoverMore by rememberSaveable { mutableStateOf(false) }
    var solaceMore by rememberSaveable { mutableStateOf(false) }
    // Asks Haven's list to glide down to its tools (the All tools shortcut in Everything).
    var havenToTools by remember { mutableIntStateOf(0) }
    var askEverything by remember { mutableStateOf(false) }
    fun setSimple(on: Boolean) {
        AppMode.set(prefs, on); simple = on
        discoverMore = false; solaceMore = false
    }
    var widgetTheme by remember { mutableStateOf(prefs.widgetTheme) }
    var lastBackup by remember { mutableStateOf(prefs.lastBackup) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    // The text of a backup whose quotes were restored, while asking whether to restore its settings too.
    var pendingSettings by remember { mutableStateOf<String?>(null) }

    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupStatus = try {
                withContext(Dispatchers.IO) {
                    val text = Backup.export(context)
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
                }
                prefs.lastBackup = System.currentTimeMillis()
                lastBackup = prefs.lastBackup
                "Backup saved."
            } catch (e: Exception) {
                "Couldn't save the backup: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
                }
                val result = Backup.restoreQuotes(context, text)
                favorites = repo.favorites(); favInfo = repo.favoriteInfo(); collections = repo.collections()
                custom = repo.custom()
                backupStatus = "Restored ${result.favoritesAdded} saved quote" + (if (result.favoritesAdded == 1) "" else "s") +
                    " and ${result.customAdded} of your own quote" + (if (result.customAdded == 1) "" else "s") +
                    " (ones you already had were kept as they are)." +
                    if (result.writingAdded) " Your lifeline, contacts, worries, kept lines and reading places were added to what is here." else ""
                if (result.hasSettings) pendingSettings = text
            } catch (e: Exception) {
                backupStatus = e.message ?: "Couldn't read that file."
            }
        }
    }

    fun turnOn() {
        prefs.enabled = true
        enabled = true
        val quote = repo.current() ?: repo.advance()
        current = quote
        QuoteScheduler.schedule(context, interval)
        quote?.let { QuoteNotifier.show(context, it) }
    }

    fun turnOff() {
        prefs.enabled = false
        enabled = false
        // Home-screen widgets keep changing on the schedule even with the lock screen off.
        if (!QuoteWidgets.hasAny(context)) QuoteScheduler.cancel(context)
        QuoteNotifier.cancel(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) turnOn() }

    fun onToggle(on: Boolean) {
        if (!on) return turnOff()
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            turnOn()
        }
    }

    // The card's switch in Settings: with the morning picture up, it asks whether to have both.
    var cardOrPicture by remember { mutableStateOf(false) }
    fun switchCard(on: Boolean) = if (on && DailyPicture.on(prefs)) cardOrPicture = true else onToggle(on)
    if (cardOrPicture) CardOrPictureDialog(scope, onCard = { onToggle(true) }) { cardOrPicture = false }

    // Read from Compose state so the hints below update when quotes or types change.
    fun countOf(category: Category) =
        if (category == Category.CUSTOM) custom.size else repo.count(category)
    // (Every built-in type has quotes, so this needs no waiting for the collection.)
    val poolEmpty = categories.none { it != Category.CUSTOM || custom.isNotEmpty() }

    fun refreshNotification() {
        if (enabled) current?.let { QuoteNotifier.show(context, it) }
    }

    fun chooseFont(font: QuoteFont) {
        quoteFont = font
        prefs.font = font
        refreshNotification()
    }

    fun chooseSize(size: QuoteSize) {
        quoteSize = size
        prefs.size = size
        refreshNotification()
    }

    fun chooseColor(color: Int?) {
        quoteColor = color
        prefs.textColor = color
        refreshNotification()
    }

    fun nextQuote() {
        val quote = repo.advance() ?: return
        current = quote
        canGoBack = repo.hasPrevious()
        QuoteWake.newQuoteInApp(prefs)
        VincentVisits.newQuoteInApp(prefs, theme, quote.text, moving = animate && Motion.allowed(context))
        if (enabled) QuoteNotifier.show(context, quote)
    }

    fun checkForUpdate() {
        updateBusy = true
        updateFailed = false
        updateStatus = "Checking GitHub…"
        scope.launch {
            try {
                val release = withContext(Dispatchers.IO) { Updater.fetchLatest() }
                latest = release
                updateStatus = if (release.build > currentBuild) {
                    "Build ${release.build} is available."
                } else {
                    "You have the latest build."
                }
            } catch (e: Exception) {
                updateStatus = failureText(e, "check GitHub")
                updateFailed = true
            }
            updateBusy = false
        }
    }

    fun installUpdate(release: Release) {
        downloaded?.let { apk ->
            if (Updater.canInstall(context)) Updater.install(context, apk) else Updater.openInstallPermission(context)
            return
        }
        updateBusy = true
        downloadProgress = 0f
        updateStatus = "Downloading build ${release.build}…"
        scope.launch {
            try {
                val apk = withContext(Dispatchers.IO) {
                    Updater.download(context, release) { downloadProgress = it }
                }
                downloaded = apk
                if (Updater.canInstall(context)) {
                    updateStatus = "Downloaded. Confirm the install when Android asks."
                    Updater.install(context, apk)
                } else {
                    updateStatus = "Downloaded. Allow \"Install unknown apps\" for Quotes on Lock, then come back and tap Install."
                    Updater.openInstallPermission(context)
                }
            } catch (e: Exception) {
                updateStatus = failureText(e, "download the update")
                updateFailed = true
            }
            downloadProgress = null
            updateBusy = false
        }
    }

    fun previousQuote() {
        val quote = repo.previous() ?: return
        SpaceTrip.arrive(context, prefs, quote.text, back = true)
        current = quote
        canGoBack = repo.hasPrevious()
        if (enabled) QuoteNotifier.show(context, quote)
    }

    fun toggleCategory(category: Category, on: Boolean) {
        categories = if (on) categories + category else categories - category
        prefs.enabledCategories = categories
        // Swap out a quote that no longer belongs to a selected category.
        val shown = current
        if (shown == null || repo.pool().none { it.text == shown.text }) nextQuote()
    }

    fun setCategories(list: List<Category>, on: Boolean) {
        categories = if (on) categories + list else categories - list.toSet()
        prefs.enabledCategories = categories
        val shown = current
        if (shown == null || repo.pool().none { it.text == shown.text }) nextQuote()
    }

    fun refreshFavorites() {
        favorites = repo.favorites()
        favInfo = repo.favoriteInfo()
        collections = repo.collections()
        if (favFilter != null && favFilter !in collections) favFilter = null
    }

    fun toggleFavorite(quote: Quote) {
        val saving = favorites.none { it.text == quote.text }
        repo.toggleFavorite(quote)
        refreshFavorites()
        // The fifth saved line is a good moment to ask, once, for a rating.
        if (saving && favorites.size >= 5) Rating.goodMoment(context)
    }

    writingPair?.let { (a, b) ->
        val prompt = "Alongside “${b.text.take(90).trimEnd()}${if (b.text.length > 90) "…" else ""}” (${authorName(b.byline) ?: b.byline.orEmpty()}): what do these two lines say to each other?"
        JournalDialog(
            quoteText = a.shownText,
            prompt = prompt,
            initial = "",
            onSave = { text -> Journal.add(prefs, a, prompt, text); writingPair = null },
            onDelete = null,
            onDismiss = { writingPair = null },
        )
    }
    writingAbout?.let { q ->
        val prompt = Journal.promptFor(q)
        JournalDialog(
            quoteText = q.shownText,
            prompt = prompt,
            initial = "",
            onSave = { text -> Journal.add(prefs, q, prompt, text); writingAbout = null },
            onDelete = null,
            onDismiss = { writingAbout = null },
        )
    }
    // Today keeps the picture full and bright; everywhere else it steps back.
    val onToday = quotePage == null && !welcome && tool == null && browse.isEmpty() && page == Page.HOME
    // Read here, in composition, so a new quote (a swipe redraws only the card) brings or removes its colours.
    val folkNow = if (onToday) Folk.paletteFor(current) else null
    // Haven's own page keeps its lake clear too; its tools step back from it.
    val onHaven = quotePage == null && !welcome && tool == null && browse.isEmpty() && page == Page.TOOLBOX
    // So does Discover, with its own wallpaper.
    val onDiscover = discoverSky && quotePage == null && !welcome && tool == null && browse.isEmpty() && page == Page.DISCOVER
    SideEffect {
        val clear = onToday || onHaven || onDiscover
        Backdrop.recede.value = !clear
        Backdrop.today.value = onToday
        Backdrop.filled.value = !simple
        if (!clear) Backdrop.cleared.value = false
        Folk.shown.value = folkNow
    }
    // Focus lies over Today; anything that takes Today away closes it.
    var focusing by rememberSaveable { mutableStateOf(false) }
    /** The quote Focus ended on is the one on Today and the lock screen from then on. */
    fun takeFromFocus(q: Quote) {
        current = repo.show(q)
        canGoBack = repo.hasPrevious()
        refreshNotification()
    }
    LaunchedEffect(onToday) {
        // (taken somewhere else in the middle of it, by a reminder or a shortcut)
        if (!onToday && focusing) { focusing = false; if (FocusWalk.hasBack) FocusWalk.here?.let { takeFromFocus(it) } }
    }
    // The day's first look at Today: a short reveal of the quote, skipped with a tap.
    var revealing by remember { mutableStateOf<Quote?>(null) }
    LaunchedEffect(onToday, current) {
        val q = current
        if (onToday && q != null && revealing == null && DailyReveal.due(context, prefs)) {
            DailyReveal.played(prefs)
            revealing = q
        }
    }
    revealing?.let { q -> DailyRevealOverlay(q) { revealing = null } }

    puttingUp?.let { PutOnPhoneSheet(it, theme, prefs, cardOn = enabled, onCardOff = { onToggle(false) }, onLive = { lockTheme = prefs.lockTheme; wallpaperMotion = prefs.wallpaperMotion; onAnimate(prefs.animateBackground) }) { puttingUp = null } }
    quotePage?.let { (q, startTab) ->
        QuotePageSheet(
            quote = q,
            onDismiss = { quotePage = null },
            onShowOnLock = { shown ->
                current = repo.show(shown)
                canGoBack = repo.hasPrevious()
                if (enabled) QuoteNotifier.show(context, shown)
                browse = emptyList()
                page = Page.HOME
            },
            onChanged = { refreshFavorites() },
            onOpenAuthor = { browse = listOf(BrowsePage.author(it)) },
            startTab = startTab,
        )
    }
    noteFor?.let { q ->
        FavoriteNoteDialog(
            quote = q,
            initial = favInfo[QuoteData.wordsKey(q.text)]?.note.orEmpty(),
            onSave = { text -> repo.setFavoriteNote(q, text); noteFor = null; refreshFavorites() },
            onDismiss = { noteFor = null },
        )
    }
    listsFor?.let { q ->
        FavoriteCollectionsDialog(
            all = collections,
            selected = favInfo[QuoteData.wordsKey(q.text)]?.collections.orEmpty(),
            onSave = { chosen, created ->
                created.forEach { repo.addCollection(it) }
                repo.setFavoriteCollections(q, chosen)
                listsFor = null
                refreshFavorites()
            },
            onDismiss = { listsFor = null },
        )
    }

    // Each time the app comes to the front, quietly ask GitHub for a newer build and offer it once per visit.
    var offered by remember { mutableStateOf<Release?>(null) }
    var declinedBuild by remember { mutableStateOf(0L) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (BuildConfig.UPDATES && prefs.updateCheck && !updateBusy) scope.launch {
            val release = runCatching { withContext(Dispatchers.IO) { Updater.fetchLatest() } }.getOrNull() ?: return@launch
            if (release.build > currentBuild) {
                latest = release
                if (updateStatus == null) updateStatus = "Build ${release.build} is available."
                if (release.build > declinedBuild && downloadProgress == null) offered = release
            }
        }
    }
    offered?.let { release ->
        AlertDialog(
            onDismissRequest = { declinedBuild = release.build; offered = null },
            title = { Text("Update available") },
            text = {
                Text(
                    "Build ${release.build} is ready on GitHub." +
                        release.notes.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("Build ") }
                            .take(3).joinToString("") { "\n• " + it.removePrefix("- ").removePrefix("* ") } +
                        "\n\nAndroid will ask you to confirm the install."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    offered = null
                    page = Page.ABOUT
                    installUpdate(release)
                }) { Text("Update now") }
            },
            dismissButton = { TextButton(onClick = { declinedBuild = release.build; offered = null }) { Text("Later") } },
        )
    }

    fun setFavoritesOnly(on: Boolean) {
        favoritesOnly = on
        prefs.favoritesOnly = on
        val shown = current
        if (on && (shown == null || favorites.none { it.text == shown.text })) nextQuote()
    }

    pendingSettings?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingSettings = null },
            title = { Text("Restore settings too?") },
            text = {
                Text(
                    "The backup also has settings: which authors are on, the theme and lock-screen look, the schedule " +
                        "and text style. Replace your current settings with them?\n\nYour lifeline, contacts, worries and notes are kept either way."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingSettings = null
                    Backup.restoreSettings(context, text)
                    // Reload every screen from the restored settings.
                    (context as? android.app.Activity)?.recreate()
                }) { Text("Replace settings") }
            },
            dismissButton = { TextButton(onClick = { pendingSettings = null }) { Text("Keep mine") } },
        )
    }

    // A tool asked for by a shortcut (for example "It's too much right now") opens even before the welcome is done.
    if (welcome && tool == null) {
        fun done(around: Boolean) {
            prefs.welcomeDone = true
            WhatsNew.markPage(prefs)
            welcome = false; news = false
            if (current == null) nextQuote()
            page = Page.HOME
            if (around) tool = "help:around"
        }
        WelcomeFlow(
            prefs, if (collectionRead) remember { repo.bundled() } else emptyList(), animate, enabled, scope,
            onPicture = { if (it != theme) { prefs.theme = it; onTheme(it); refreshNotification() } },
            onLine = { current = repo.show(it); canGoBack = repo.hasPrevious(); refreshNotification() },
            onCard = { if (it) onToggle(true) else turnOff() },
            onDone = { done(it) },
            news = news, now = current,
        )
        return
    }

    // Appearance: which tab is open (remembered); 3 is the Reading voice page.
    var apTab by remember { mutableIntStateOf(prefs.raw.getInt("ap_tab", 0).coerceIn(0, 3)) }
    LaunchedEffect(page) { if (page == Page.THEMES) apTab = prefs.raw.getInt("ap_tab", apTab).coerceIn(0, 3) }

    /** Opens a place in the app from Help or search: page:, appearance:<tab>, tool:, browse:, phone:, url:, help:. */
    fun goRoute(r: String) {
        val kind = r.substringBefore(':')
        val v = r.substringAfter(':', "")
        fun toPage(p: Page) {
            tool = null; browse = emptyList()
            if (p in TABS) { page = p; return }
            if (page in TABS) lastTab = page
            appearanceFromTab = false
            if (p == Page.THEMES) apTab = prefs.raw.getInt("ap_tab", 0).coerceIn(0, 3)
            page = p
        }
        when (kind) {
            "page" -> when (v) {
                "settings" -> toPage(Page.SETTINGS); "schedule" -> toPage(Page.SCHEDULE); "quotes" -> toPage(Page.QUOTES)
                "appearance" -> { if (prefs.raw.getInt("ap_tab", 0) == 3) prefs.raw.edit().putInt("ap_tab", 0).apply(); toPage(Page.THEMES) }; "about" -> toPage(Page.ABOUT); "favorites" -> toPage(Page.FAVORITES)
                "mine" -> toPage(Page.MINE); "discover" -> toPage(Page.DISCOVER); "yours" -> toPage(Page.YOURS)
                "solace" -> toPage(Page.TOOLBOX); else -> toPage(Page.HOME)
            }
            "appearance" -> { prefs.raw.edit().putInt("ap_tab", v.toIntOrNull()?.coerceIn(0, 3) ?: 0).apply(); toPage(Page.THEMES) }
            "tool" -> { browse = emptyList(); page = Page.TOOLBOX; tool = v }
            "browse" -> { tool = null; browse = listOf(v) }
            "phone" -> if (v == "app") PhoneSettings.app(context) else PhoneSettings.notifications(context)
            "url" -> writeToUs(context)
            "help" -> tool = r
            "focus" -> { toPage(Page.HOME); focusing = current != null }
        }
    }

    // A shortcut may also ask for any place in the app by its route ("route:page:settings", "route:browse:essays").
    LaunchedEffect(toolRequest) {
        val (name, _) = toolRequest ?: return@LaunchedEffect
        if (name.startsWith("route:")) { quotePage = null; goRoute(name.removePrefix("route:")) }
    }

    // The toolbox's tools open full screen, over the page.
    val askWorryNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun askNotify() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            askWorryNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    tool?.let { t ->
        when (t) {
            "smallstep" -> SmallStepScreen(prefs, onBack = { tool = null }, onWalk = { tool = "walk" }, askNotifications = { askNotify() })
            "walk" -> WalkScreen(prefs) { tool = null }
            "sleepbetter" -> SleepBetterScreen(prefs, onBack = { tool = "sleephub" }, onTool = { toolAfter = "sleepbetter"; tool = it }, askNotifications = { askNotify() })
            "sleepmorning" -> SleepMorningScreen(prefs) { tool = "sleepbetter" }
            "situp" -> SitUpScreen(repo) { tool = "sleepbetter" }
            "problem" -> WorkItThroughScreen(prefs, null, onBack = { tool = null }, onDone = { tool = "worry" })
            "sayit" -> SayItScreen(prefs) { tool = null }
            "dream" -> DreamScreen(prefs) { tool = "sleephub" }
            "guide", "help" -> HelpScreen("", enabled, onLock = { switchCard(it) }, onRoute = { goRoute(it) }, onBack = { tool = null })
            "privacy" -> PrivacyScreen(onBack = { tool = null })
            "sos" -> SosScreen(onBack = { tool = null }, onTool = { tool = it })
            "worry" -> WorryScreen(
                prefs, onBack = { tool = toolAfter; toolAfter = null }, onStart = { tool = "worrytime" }, onTool = { guideBack = null; tool = it },
                askNotifications = {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) askWorryNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            )
            "worrytime" -> WorryTimeScreen(prefs) { tool = null }
            "affirm", "affirm:today" -> AffirmScreen(
                prefs, onBack = { tool = null }, onFinished = { rateTool = "affirm"; tool = null },
                startWithToday = t == "affirm:today",
                askNotifications = {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) askWorryNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            )
            "unstuck" -> UnstuckScreen(
                prefs, onBack = { tool = null }, onTool = { tool = it },
                onRoute = { tool = null; LibraryLinks.open.value = it },
                onFinished = { rateTool = "unstuck"; tool = null },
            )
            "breathe" -> BreatheScreen(repo) { tool = null }
            "ground" -> GroundScreen(onBack = { tool = null }, onBreathe = { tool = "breathe" })
            "reframe" -> ReframeScreen(prefs) { tool = null }
            "reframe:sleep" -> ReframeScreen(prefs, start = "If I don't sleep, tomorrow is ruined") { tool = "sleepbetter" }
            "sounds" -> SoundsScreen(prefs, onSleep = { tool = "sleep" }) { tool = null }
            "sleep" -> SleepScreen(repo) { tool = "sounds" }
            "evey" -> EveyRoom { tool = null }
            "lifeline" -> LifelineScreen(prefs, repo) { tool = null; favorites = repo.favorites(); favInfo = repo.favoriteInfo(); collections = repo.collections() }
            "winddown" -> WindDownScreen(repo) { tool = null }
            "sleephub" -> SleepHubScreen(prefs, onBack = { guideBack = null; tool = null }) { t ->
                if (t.startsWith("guide")) guideBack = "sleephub"
                tool = t
            }
            "guided" -> GuidedLibraryScreen(onBack = { guideBack = null; tool = null }, onOpen = { guideBack = "guided"; tool = it })
            else -> when {
                t.startsWith("guide:") -> Guides.byKey(context, t.removePrefix("guide:"))
                    ?.let { g -> GuideScreen(g, onBack = { tool = guideBack }, onFinished = { rateTool = t; tool = guideBack }) }
                    ?: run { tool = null }
                // Played straight from a card: "guideplay:key" or "guideplay:key:long".
                t.startsWith("guideplay:") -> t.removePrefix("guideplay:").split(':').let { parts ->
                    Guides.byKey(context, parts[0])?.let { g ->
                        GuideScreen(
                            g, onBack = { tool = guideBack }, onFinished = { rateTool = "guide:" + g.key; tool = guideBack },
                            autoStart = true, startLong = parts.getOrNull(1) == "long",
                        )
                    } ?: run { tool = null }
                }
                t.startsWith("look:") -> Looking.all(context).firstOrNull { it.key == t.removePrefix("look:") }
                    ?.let { sc -> LookScreen(sc, onBack = { tool = null }, onFinished = { rateTool = t; tool = null }) }
                    ?: run { tool = null }
                t.startsWith("ritual:") -> RitualKind.fromKey(t.removePrefix("ritual:"))
                    ?.let { kind ->
                        RitualScreen(
                            kind, repo, current,
                            onOpenTool = { next -> ritualResume = t; tool = next },
                            onEdit = { tool = "ritualedit:" + kind.key },
                            onClose = { tool = null },
                        )
                    }
                    ?: run { tool = null }
                t.startsWith("ritualedit:") -> RitualKind.fromKey(t.removePrefix("ritualedit:"))
                    ?.let { kind ->
                        RitualEditScreen(
                            kind, onBack = { tool = null },
                            askNotifications = {
                                if (Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) askWorryNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                        )
                    }
                    ?: run { tool = null }
                // help:<article key> or help:topic:<topic>
                t.startsWith("help:") -> androidx.compose.runtime.key(t) {
                    HelpScreen(t.removePrefix("help:"), enabled, onLock = { switchCard(it) }, onRoute = { goRoute(it) }, onBack = { tool = null })
                }
                t.startsWith("practice:") -> Practices.byKey(t.removePrefix("practice:"))
                    ?.let { pr -> PracticeScreen(pr, repo, current, onBack = { tool = null }, onFinished = { rateTool = t; tool = null }) }
                    ?: run { tool = null }
                else -> tool = null
            }
        }
        return
    }

    browse.lastOrNull()?.takeIf { it.startsWith("occasion:") }?.let { r ->
        val occasion = Occasion.fromKey(r.removePrefix("occasion:"))
        if (occasion == null) { browse = browse.dropLast(1); return }
        OccasionShelfScreen(occasion, repo, onBack = { browse = browse.dropLast(1) }, onShow = { q ->
            current = repo.show(q)
            browse = emptyList()
            page = Page.HOME
        })
        return
    }
    when (browse.lastOrNull()) {
        "dialogues" -> {
            DialoguesScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
        "trails" -> {
            TrailsScreen(onBack = { browse = browse.dropLast(1) }, onOpen = { browse = browse + it })
            return
        }
        "onthisday" -> {
            OnThisDayScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
        "connections" -> {
            ToolScreen("How the voices connect", onBack = { browse = browse.dropLast(1) }) {
                item { Text("The same questions asked across centuries, and the threads between the people who asked them.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item { ToolRow(R.drawable.ic_hub, "One idea, many hands", "Great themes across the centuries") { browse = browse + "themes" } }
                item { ToolRow(R.drawable.ic_explore, "Influences", "Threads of who read whom") { browse = browse + "influences" } }
                item { ToolRow(R.drawable.ic_format_quote, "Conversations across time", "Voices answering one another across the centuries") { browse = browse + "dialogues" } }
                item { ToolRow(R.drawable.ic_schedule, "Who was alive together", "Every author on one timeline") { browse = browse + "timeline" } }
            }
            return
        }
        "myths", "ideas" -> {
            androidx.compose.runtime.key(browse.last()) {
                ShelvesScreen(
                    myths = browse.last() == "myths",
                    onBack = { browse = browse.dropLast(1) },
                    onOpenAuthor = { browse = browse + BrowsePage.author(it) },
                    onShowOnLock = { quote ->
                        current = repo.show(quote)
                        canGoBack = repo.hasPrevious()
                        if (enabled) QuoteNotifier.show(context, quote)
                        browse = emptyList()
                        page = Page.HOME
                    },
                )
            }
            return
        }
        "timeline" -> {
            TimelineScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
        "learn" -> {
            LearnScreen(
                onBack = { browse = browse.dropLast(1) },
                onOpenAuthor = { browse = browse + BrowsePage.author(it) },
                onOpenPaths = { browse = browse + "paths" },
            )
            return
        }
        "notes" -> {
            NotesScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
        "things" -> {
            HowThingsScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
        "paths" -> {
            ReadingPathsScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
        "essays" -> {
            EssaysScreen(
                onBack = { browse = browse.dropLast(1) },
                onOpenAuthor = { browse = browse + BrowsePage.author(it) },
                onOpenPath = { browse = browse + if (it == "letters" || it == "leonardo" || it == "plato") it else "paths:$it" },
            )
            return
        }
        "letters" -> {
            LettersScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
        "occasions" -> {
            OccasionsScreen(repo, onBack = { browse = browse.dropLast(1) }, onOpen = { browse = browse + "occasion:${it.key}" })
            return
        }
        "library" -> {
            LibraryScreen(onBack = { browse = browse.dropLast(1) }, onOpen = { browse = browse + it })
            return
        }
        "themes" -> {
            ThemesScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) })
            return
        }
    }
    browse.lastOrNull()?.takeIf { it == "find" }?.let {
        FindScreen(
            onBack = { browse = browse.dropLast(1) },
            onOpenEssay = { browse = browse + "essays:$it" },
            onOpenLetter = { browse = browse + "letters:$it" },
            onOpenThing = { browse = browse + "things:$it" },
            onOpenPath = { browse = browse + "paths:$it" },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
            onOpenPage = { browse = browse + it },
            onShow = { quote ->
                current = repo.show(quote)
                canGoBack = repo.hasPrevious()
                if (enabled) QuoteNotifier.show(context, quote)
                browse = emptyList()
                page = Page.HOME
            },
            lockOn = enabled,
            onLock = { switchCard(it) },
            onRoute = { goRoute(it) },
        )
        return
    }
    browse.lastOrNull()?.takeIf { it == "start" }?.let {
        LaunchedEffect(Unit) { prefs.raw.edit().putBoolean("start_seen", true).apply() }
        LaunchedEffect(Unit) { prefs.startUsed = true }
        StartHereScreen(
            onBack = { browse = browse.dropLast(1) },
            onGo = { browse = browse + it },
            onCalm = { browse = emptyList(); page = Page.TOOLBOX },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
            onHelp = { tool = "help" },
        )
        return
    }
    browse.lastOrNull()?.takeIf { it.startsWith("essays:") }?.let { route ->
        EssaysScreen(
            onBack = { browse = browse.dropLast(1) },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
            onOpenPath = { browse = browse + if (it == "letters" || it == "leonardo" || it == "plato") it else "paths:$it" },
            start = route.removePrefix("essays:"),
        )
        return
    }
    browse.lastOrNull()?.takeIf { it.startsWith("learncourse:") }?.let { route ->
        androidx.compose.runtime.key(route) {
            LearnScreen(
                onBack = { browse = browse.dropLast(1) },
                onOpenAuthor = { browse = browse + BrowsePage.author(it) },
                onOpenPaths = { browse = browse + "paths" },
                startTopic = route.removePrefix("learncourse:"),
            )
        }
        return
    }
    browse.lastOrNull()?.takeIf { it.startsWith("trail:") }?.let { route ->
        val r = route.removePrefix("trail:")
        androidx.compose.runtime.key(r) {
            TrailScreen(
                trailId = r.substringBefore('/'),
                start = r.substringAfter('/', "0").toIntOrNull() ?: 0,
                onBack = { browse = browse.dropLast(1) },
                onOpenAuthor = { browse = browse + BrowsePage.author(it) },
                onOpen = { browse = browse + it },
            )
        }
        return
    }
    browse.lastOrNull()?.takeIf { it.startsWith("book:") }?.let { route ->
        val r = route.removePrefix("book:")
        androidx.compose.runtime.key(r) {
            BookScreen(
                bookId = r.substringBefore('/'),
                onBack = { browse = browse.dropLast(1) },
                onOpenEssay = { browse = browse + "essays:$it" },
                start = r.substringAfter('/', "").ifEmpty { null },
            )
        }
        return
    }
    browse.lastOrNull()?.takeIf { it == "plato" || it.startsWith("plato:") }?.let { route ->
        PlatoScreen(
            onBack = { browse = browse.dropLast(1) },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
            start = route.substringAfter(':', "").ifEmpty { null },
            onOpenEssay = { browse = browse + "essays:$it" },
        )
        return
    }
    browse.lastOrNull()?.takeIf { it == "leonardo" || it.startsWith("leonardo:") }?.let { route ->
        LeonardoScreen(
            onBack = { browse = browse.dropLast(1) },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
            start = route.substringAfter(':', "").ifEmpty { null },
        )
        return
    }
    browse.lastOrNull()?.takeIf { it.startsWith("letters:") }?.let { route ->
        LettersScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) }, start = route.removePrefix("letters:"))
        return
    }
    browse.lastOrNull()?.takeIf { it.startsWith("things:") }?.let { route ->
        HowThingsScreen(onBack = { browse = browse.dropLast(1) }, onOpenAuthor = { browse = browse + BrowsePage.author(it) }, start = route.removePrefix("things:"))
        return
    }
    browse.lastOrNull()?.takeIf { it.startsWith("paths:") }?.let { route ->
        ReadingPathsScreen(
            onBack = { browse = browse.dropLast(1) },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
            start = route.removePrefix("paths:"),
        )
        return
    }
    browse.lastOrNull()?.takeIf { it == "influences" || it.startsWith("influences:") }?.let { route ->
        InfluencesScreen(
            start = route.substringAfter(':', "").toIntOrNull(),
            onBack = { browse = browse.dropLast(1) },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
        )
        return
    }
    browse.lastOrNull()?.let { bp ->
        QuoteBrowser(
            page = bp,
            repo = repo,
            onBack = {
                browse = browse.dropLast(1)
                favorites = repo.favorites(); favInfo = repo.favoriteInfo(); collections = repo.collections()
            },
            onShow = { quote ->
                current = repo.show(quote)
                canGoBack = repo.hasPrevious()
                if (enabled) QuoteNotifier.show(context, quote)
                browse = emptyList()
                favorites = repo.favorites(); favInfo = repo.favoriteInfo(); collections = repo.collections()
                page = Page.HOME
            },
            onOpenAuthor = { browse = browse + BrowsePage.author(it) },
            onOpenSubject = { browse = browse + BrowsePage.subject(it) },
            onOpenPage = { browse = browse + it },
            onSwitchPage = { browse = browse.dropLast(1) + it },
        )
        return
    }

    fun up(): Page = if (page == Page.THEMES && appearanceFromTab) lastTab else parentOf(page, lastTab)
    BackHandler(enabled = page != Page.HOME) { page = up() }
    BackHandler(enabled = simple && ((page == Page.DISCOVER && discoverMore) || (page == Page.TOOLBOX && solaceMore))) {
        when (page) { Page.DISCOVER -> discoverMore = false; else -> solaceMore = false }
    }
    // Leaving a page shown in full folds it back to its simple form.
    LaunchedEffect(page) {
        if (page != Page.DISCOVER) discoverMore = false
        if (page != Page.TOOLBOX) solaceMore = false
    }
    if (askEverything) {
        AlertDialog(
            onDismissRequest = { askEverything = false },
            title = { Text("Show everything?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("These will appear:")
                    AppMode.addedByEverything.forEach { (where, what) ->
                        Text(
                            androidx.compose.ui.text.buildAnnotatedString {
                                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)); append(where); pop()
                                append(" · $what")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text("Your own quotes, everything you saved and your settings stay exactly as they are.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { askEverything = false; setSimple(false) }) { Text("Show everything") } },
            dismissButton = { TextButton(onClick = { askEverything = false }) { Text("Not now") } },
        )
    }

    fun LazyListScope.header() {
        item(key = "header-${page.name}") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable(onClickLabel = "Back") { page = up() },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                Text(
                    if (page == Page.THEMES && apTab == 3) "Reading voice" else page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(start = 14.dp).weight(1f),
                )
                // Help for this page, opened on its topic.
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f))
                        .clickable(onClickLabel = "Help with " + page.title) { tool = "help:" + helpTopicFor(page.name) },
                    contentAlignment = Alignment.Center,
                ) { Text("?", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            }
        }
    }

    /** Once, the first time Haven opens: what lives here, since the name alone doesn't say. */
    fun LazyListScope.havenHint() {
        if (!prefs.raw.getBoolean("haven_hint_seen", false)) item(key = "haven-hint") {
            var shown by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) { prefs.raw.edit().putBoolean("haven_hint_seen", true).apply() }
            if (shown) Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sounds, rituals and sleep live here.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(48.dp).clickable(onClickLabel = "Close the hint") { shown = false },
                    contentAlignment = Alignment.Center,
                ) { Text("✕", modifier = Modifier.says("Close the hint"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }

    // Today's picture chooser, and the note after a surprise: what was there before, until the note goes.
    var lookOpen by rememberSaveable { mutableStateOf(false) }
    var lookBefore by remember { mutableStateOf<AppTheme?>(null) }
    LaunchedEffect(lookBefore, theme) { if (lookBefore != null) { kotlinx.coroutines.delay(LOOK_NOTICE_MS); lookBefore = null } }
    fun useLook(t: AppTheme) {
        // Choosing a painting by hand stops the time-of-day changes.
        if (TimeOfDay.on.value) TimeOfDay.set(prefs, false)
        ThemeGroups.remember(prefs, theme)
        ThemeGroups.remember(prefs, t)
        prefs.theme = t
        onTheme(t)
        refreshNotification()
    }
    fun surprise() { Looks.next(Looks.of(Looks.ALL, prefs), theme)?.let { t -> val was = theme; useLook(t); lookBefore = was } }

    /** The title of a tab, with the settings gear. */
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    fun LazyListScope.tabHeader(title: String, greeting: String? = null, said: (@Composable () -> String)? = null) {
        item(key = "tab-header-$title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val under = greeting ?: said?.invoke()
                if (under == null) Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                else Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium)
                    Text(under, fontFamily = BookSerif, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontSize = 17.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))
                }
                // Search everything, from any tab. Discover has its own search bar, so not twice there.
                if (page != Page.DISCOVER) Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f))
                        .combinedClickable(
                            onClickLabel = "Search everything",
                            onLongClick = { android.widget.Toast.makeText(context, "Search everything", android.widget.Toast.LENGTH_SHORT).show() },
                        ) { browse = listOf("find") },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_search), contentDescription = "Search", tint = MaterialTheme.colorScheme.primary) }
                if (page != Page.DISCOVER) Spacer(Modifier.width(8.dp))
                // The picture, one tap away: on Today to choose or be surprised, in both modes; elsewhere Appearance (Everything mode).
                // On Solace it chooses Solace's own scene. A long press says what it does.
                val solace = page == Page.TOOLBOX
                if (page == Page.HOME) { LookButton({ lookOpen = true }, { surprise() }); Spacer(Modifier.width(8.dp)) }
                if (!simple && page != Page.HOME) Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f))
                        .combinedClickable(
                            onClickLabel = if (solace) "Haven's scene" else "Appearance",
                            onLongClick = { android.widget.Toast.makeText(context, if (solace) "Change Haven's scene" else "Change the look", android.widget.Toast.LENGTH_SHORT).show() },
                        ) {
                            if (solace) solaceScene = true else { lastTab = page; appearanceFromTab = true; if (prefs.raw.getInt("ap_tab", 0) == 3) prefs.raw.edit().putInt("ap_tab", 0).apply(); page = Page.THEMES }
                        },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_palette), contentDescription = if (solace) "Haven's scene" else "Appearance", tint = MaterialTheme.colorScheme.primary) }
                if (!simple && page != Page.HOME) Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f))
                        .combinedClickable(
                            onClickLabel = "Settings",
                            onLongClick = { android.widget.Toast.makeText(context, "Settings", android.widget.Toast.LENGTH_SHORT).show() },
                        ) { lastTab = page; appearanceFromTab = false; page = Page.SETTINGS },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings", tint = MaterialTheme.colorScheme.primary) }
            }
        }
    }

    fun LazyListScope.homePage() {
        tabHeader("Today")
        // The first days: one small tip at a time.
        // While paused, a small line with Resume takes the tip's place.
        if (pausedUntil != 0L) {
            item(key = "home-paused") { TodayPauseLine(pausedUntil) }
        } else {
            // Whether quotes are reaching the lock screen, at a glance, with one tap to fix it when they aren't.
            item(key = "home-lock") {
                val pictureState by DailyPicture.state.collectAsState()
                val blocked = enabled && remember(tool, page) { !androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled() }
                LockStatusLine(
                    on = enabled, blocked = blocked,
                    every = everyWord(interval),
                    onOpen = { lastTab = Page.HOME; appearanceFromTab = false; page = if (enabled) Page.SCHEDULE else Page.SETTINGS },
                    picture = pictureState == DailyPicture.State.ON,
                    onTurnOn = { onToggle(true) },
                    onFix = { tool = "help:lockoff" },
                )
            }
            Occasions.today(OccasionDay.date())?.let { day ->
                item(key = "home-occasion") { OccasionTodayPill(day) { browse = listOf("occasion:${day.key}") } }
            }
            if (!simple && TodayTips.current(prefs) >= 0) item(key = "home-tip") { TodayTipCard(prefs) { tool = "help" } }
        }
        // The ritual of the hour: Open the day in the morning, Close the day in the evening. Late at night it and
        // the bedtime session are one Tonight card.
        if (!simple) item(key = "home-ritual") {
            var tonightTick by remember { mutableIntStateOf(0) }
            val merged = remember(tool, tonightTick) { Tonight.merged(context, prefs) }
            if (merged) {
                TonightCard(
                    prefs, refresh = tool to tonightTick,
                    onRitual = { tool = "ritual:evening" },
                    onPlay = { page = Page.TOOLBOX; guideBack = null; tool = it },
                    onHidden = { tonightTick++ },
                    onAll = { tool = "sleephub" },
                )
            } else {
                RitualTodayCard(prefs, refresh = tool, onBegin = { tool = "ritual:" + it.key }, onEdit = { tool = "ritualedit:" + it.key })
            }
        }
        // On a tall phone the quote sits lower, in the painting, rather than pressed against the top.
        item(key = "home-space") {
            val cfg = androidx.compose.ui.platform.LocalConfiguration.current
            if (cfg.screenHeightDp > cfg.screenWidthDp && cfg.screenHeightDp >= 640) Spacer(Modifier.height((cfg.screenHeightDp * 0.16f).dp))
        }
        item(key = "home-quote") {
            // Swiping the card: it follows the finger, and past the threshold flies off and the next
            // (left) or previous (right) quote slides in from the other side.
            val swipe = remember { Animatable(0f) }
            var savePulse by remember { mutableIntStateOf(0) }
            val cardView = androidx.compose.ui.platform.LocalView.current
            // A new quote that didn't come by swiping (Next, the morning's quote, Show on Today) fades in and rises a little.
            val swiped = remember { booleanArrayOf(false) }
            var lastText by rememberSaveable { mutableStateOf(current?.text) }
            val arrive = remember(current?.text) {
                val play = current?.text != lastText && !swiped[0] && !Moves.still.value
                lastText = current?.text
                swiped[0] = false
                Animatable(if (play) 0f else 1f)
            }
            LaunchedEffect(arrive) { arrive.animateTo(1f, Moves.enter()) }
            // A short drag (about a fingertip) or a quick flick of any length changes the quote.
            val threshold = with(LocalDensity.current) { 36.dp.toPx() }
            val flick = with(LocalDensity.current) { 350.dp.toPx() } // per second
            val swipeModifier = if (!swipeCard) Modifier else Modifier.pointerInput(Unit) {
                val tracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        // Nothing to go back to: the card only gives a little, then springs back.
                        val step = if (amount > 0 && swipe.value >= 0f && !canGoBack) amount * 0.25f else amount
                        scope.launch { swipe.snapTo(swipe.value + step) }
                    },
                    onDragEnd = {
                        val width = size.width.toFloat()
                        val velocity = tracker.calculateVelocity().x
                        scope.launch {
                            val offset = swipe.value
                            val left = offset < -threshold || (velocity < -flick && offset < 0f)
                            val right = offset > threshold || (velocity > flick && offset > 0f)
                            when {
                                left -> {
                                    cardView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                    prefs.raw.edit().putInt("swipes", prefs.raw.getInt("swipes", 0) + 1).apply()
                                    swipe.animateTo(-width, tween(150))
                                    swiped[0] = true
                                    nextQuote()
                                    swipe.snapTo(width * 0.5f)
                                    swipe.animateTo(0f, tween(220))
                                }
                                right && canGoBack -> {
                                    cardView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                    prefs.raw.edit().putInt("swipes", prefs.raw.getInt("swipes", 0) + 1).apply()
                                    swipe.animateTo(width, tween(150))
                                    swiped[0] = true
                                    previousQuote()
                                    swipe.snapTo(-width * 0.5f)
                                    swipe.animateTo(0f, tween(220))
                                }
                                else -> swipe.animateTo(0f, spring())
                            }
                        }
                    },
                    onDragCancel = { scope.launch { swipe.animateTo(0f, spring()) } },
                )
            }
            SoftCard(
                modifier = Modifier.fillMaxWidth()
                    .then(swipeModifier)
                    .graphicsLayer {
                        translationX = swipe.value
                        alpha = 1f - (kotlin.math.abs(swipe.value) / size.width.coerceAtLeast(1f)).coerceIn(0f, 0.7f)
                    }
                    .then(
                    // The thin outline suits a solid card; a soft edge fades out, so it has none.
                if (theme == AppTheme.CLASSIC || cardSoftness >= 0.03f) Modifier
                    else Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CardDefaults.shape)
                ),
            ) {
                Column(Modifier.padding(18.dp).graphicsLayer { alpha = arrive.value; translationY = (1f - arrive.value) * 8.dp.toPx() }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val quote = current
                    if (quote == null) {
                        Text(
                            if (poolEmpty) {
                                "No quotes available. Turn on a quote type in Quotes and authors, or add your own."
                            } else {
                                if (swipeCard) "Swipe the card for a quote." else "Press \"Next\" to pick a quote."
                            }
                        )
                    } else {
                        val family = fontFamilyOf(quoteFont)
                        // a custom quote colour is set for the wallpaper; over a folktale's colours the card's own reads best
                        val textColor = quoteColor?.takeIf { Folk.shown.value == null }?.let { Color(it) } ?: Color.Unspecified
                        quote.title?.let { title ->
                            Column {
                                // Tap the label to see every idea or myth of this type.
                                val kind = quote.category
                                Text(
                                    ((kind?.group?.title ?: "Great ideas") + " · " + (kind?.label ?: "") + if (kind != null) " ›" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = if (kind != null) {
                                        Modifier.clickable(onClickLabel = "All ${kind.label}") { browse = listOf(BrowsePage.category(kind)) }
                                    } else Modifier,
                                )
                                Text(title, fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = (quoteSize.sizeSp + 5).sp, color = textColor)
                            }
                        }
                        // Short lines are set larger, long ones a little smaller, so each looks deliberately set.
                        val len = quote.text.length
                        val lift = when {
                            quote.explained -> 0
                            len <= 50 -> 8
                            len <= 100 -> 5
                            len <= 220 -> 2
                            len <= 400 -> 1
                            else -> 0
                        }
                        // "Reveal every quote": each new quote comes up word by word; a tap shows it all at once.
                        val everyReveal = remember(revealMode, quote.text) { revealMode == "every" && quote.text != Focus.brought && DailyReveal.everyQuote(context, prefs) }
                        val reveal = rememberWordReveal(quote.text, quote.shownText.split(' ').size, everyReveal)
                        val revealBase = if (textColor != Color.Unspecified) textColor else androidx.compose.material3.LocalContentColor.current
                        Text(
                            reveal.apply(readingText(quote), revealBase),
                            fontFamily = if (quote.explained) null else family,
                            fontSize = (quoteSize.sizeSp + lift).sp,
                            lineHeight = ((quoteSize.sizeSp + lift) * 1.32f).sp,
                            color = textColor,
                            onTextLayout = { Focus.cardLaidOut(quote.text, it) },
                            modifier = Modifier.onGloballyPositioned { Focus.cardPlaced(it) }.graphicsLayer { alpha = if (Focus.lifting.value) 0f else 1f }.opensQuote { if (reveal.running) reveal.skip() else { quotePage = quote to null } },
                        )
                        // The byline, with the read-aloud button at its end.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                quote.byline?.let { author ->
                                    val name = authorName(author)
                                    Text(
                                        if (name != null) "— $author ›" else "— $author",
                                        fontFamily = family,
                                        fontSize = (quoteSize.sizeSp * 0.9f).sp,
                                        color = if (quoteColor == null && theme != AppTheme.CLASSIC) MaterialTheme.colorScheme.primary else textColor,
                                        // Tap the author to see all of their quotes.
                                        modifier = if (name != null) {
                                            Modifier.clickable(onClickLabel = "All quotes by $name") { browse = listOf(BrowsePage.author(name)) }
                                        } else Modifier,
                                    )
                                }
                            }
                            ReadAloudButton(quote)
                        }
                        Folk.paletteFor(quote)?.let { FolkChip(it) }
                        quote.brief?.let { brief ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            Text("In brief", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(brief, style = MaterialTheme.typography.bodyMedium, color = textColor)
                        }
                        quote.more?.let { MoreAbout(quote.text, it, textColor) }
                        if (quote.isIdea) {
                            Text(
                                if (quote.explained) "Written for the app" else "Explanation written for the app",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!simple) current?.let { q -> EchoNote(q, favorites) { a, b -> writingPair = a to b } }
                    val favorite = quote != null && favorites.any { it.text == quote.text }
                    QuoteActions(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        // Without swiping, the card keeps its own Previous and Next.
                        if (!swipeCard) {
                            QuoteAction(R.drawable.ic_arrow_back, "Previous", enabled = canGoBack) { previousQuote() }
                            QuoteAction(R.drawable.ic_arrow_forward, "Next") { nextQuote() }
                        }
                        QuoteAction(
                            if (favorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                            if (favorite) "Saved" else "Save",
                            enabled = quote != null,
                            tint = if (favorite) Color(0xFFE0566B) else null,
                            pulse = savePulse,
                        ) {
                            quote?.let {
                                val saving = !favorite
                                toggleFavorite(it)
                                if (saving) {
                                    savePulse++
                                    cardView.performHapticFeedback(
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) android.view.HapticFeedbackConstants.CONFIRM
                                        else android.view.HapticFeedbackConstants.KEYBOARD_TAP,
                                    )
                                }
                            }
                        }
                        // Simple has Next where Everything has More like this.
                        if (!simple) MoreLikeThisAction(quote) { refreshFavorites() }
                        else if (swipeCard) QuoteAction(R.drawable.ic_arrow_forward, "Next") { nextQuote() }
                        // With Previous and Next in the row there is no room for a sixth, so Focus moves into More.
                        if (swipeCard) QuoteAction(R.drawable.ic_format_quote, "Focus", enabled = quote != null) { focusing = true }
                        if (swipeCard) QuoteAction(R.drawable.ic_wallpaper, "Wallpaper", enabled = quote != null) { puttingUp = quote }
                        Box {
                            var sharingCard by remember { mutableStateOf(false) }
                            QuoteAction(R.drawable.ic_more_horiz, "More", enabled = quote != null) { cardMenu = true }
                            if (quote != null) androidx.compose.material3.DropdownMenu(expanded = cardMenu, onDismissRequest = { cardMenu = false }) {
                                if (!swipeCard) androidx.compose.material3.DropdownMenuItem(text = { Text("Focus") }, onClick = { cardMenu = false; focusing = true })
                                if (!swipeCard) androidx.compose.material3.DropdownMenuItem(text = { Text("Use as wallpaper") }, onClick = { cardMenu = false; puttingUp = quote })
                                androidx.compose.material3.DropdownMenuItem(text = { Text("Open the quote page") }, onClick = { cardMenu = false; quotePage = quote to null })
                                if (simple) {
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Previous quote") }, enabled = canGoBack, onClick = { cardMenu = false; previousQuote() })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Share or copy…") }, onClick = { cardMenu = false; sharingCard = true })
                                } else {
                                    if (QuoteContext.has(context, quote)) androidx.compose.material3.DropdownMenuItem(text = { Text("Read it in context") }, onClick = { cardMenu = false; quotePage = quote to "Context" })
                                    androidx.compose.material3.DropdownMenuItem(text = { val reading by QuoteVoice.speaking.collectAsState(); Text(if (reading == quote.text) "Stop reading" else "Read aloud") }, onClick = { cardMenu = false; QuoteVoice.toggle(context, quote) })
                                    if (swipeCard && canGoBack) androidx.compose.material3.DropdownMenuItem(text = { Text("Previous quote") }, onClick = { cardMenu = false; previousQuote() })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Copy text") }, onClick = { cardMenu = false; QuoteClipboard.copy(context, quote) })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Share as a picture") }, onClick = { cardMenu = false; QuoteShare.share(context, quote) })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Share as a story (tall)") }, onClick = { cardMenu = false; QuoteShare.share(context, quote, story = true) })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Share as text") }, onClick = { cardMenu = false; shareText(context, quote) })
                                    androidx.compose.material3.DropdownMenuItem(text = { Text("Send to someone…") }, onClick = { cardMenu = false; sendingTo = quote })
                                }
                            }
                            if (quote != null) ShareMenu(quote, sharingCard) { sharingCard = false }
                            sendingTo?.let { q -> SendToSomeoneDialog(q) { sendingTo = null } }
                        }
                    }
                    // A quiet question to think with, inside the card where it reads easily; writing stays on the phone.
                    // A quote with a comment of its own carries it here instead, so the line never arrives without it.
                    val comment = rememberComment(quote)
                    if (comment != null) quote?.let { q ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Read the comment") { quotePage = q to "About" }.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(comment.first, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text("Read on ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    } else if (reflectOn && !simple) quote?.let { q ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                Journal.promptFor(q),
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { writingAbout = q }) { Text("Reflect") }
                        }
                    }
                }
            }
        }
        // The hint is for newcomers: shown for the first three days, then the card speaks for itself.
        val hintSince = prefs.homeHintSince.let { if (it == 0L) System.currentTimeMillis().also { now -> prefs.homeHintSince = now } else it }
        // ...or until they've swiped five times, whichever comes first.
        val showHint = System.currentTimeMillis() - hintSince < 3L * 24 * 60 * 60 * 1000 && prefs.raw.getInt("swipes", 0) < 5
        if (current != null && showHint) item(key = "home-hint") {
            Text(
                if (swipeCard) "Swipe for the next quote · tap it to open" else "Tap the quote to open it",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth().wrapContentWidth()
                    .clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        // One new thing: a card offered once, when something just done makes a feature useful. While it's up,
        // Simple's time-of-day line waits, so there's never more than one thing under the quote.
        // With the lake as the app's theme, the quote leaves room under it for the bank, and Evey on it.
        if (theme == AppTheme.HAVEN && !TimeOfDay.on.value && CalmScene.settings.value.evey && Folk.shown.value == null) item(key = "home-bank") { Spacer(Modifier.fillMaxWidth().height(FOOT_DP.dp)) }
        item(key = "home-new") {
            var answered by remember { mutableIntStateOf(0) }
            val thing = remember(answered, favorites.size, favoritesOnly, simple, collectionRead) {
                Discovery.noteVisit(prefs)
                // On an author's birthday the card waits for the collection to be read; the screen never does.
                var early = false
                val u = Discovery.usage(context, prefs, favorites.size, favoritesOnly, simple) { name ->
                    if (!collectionRead) { early = true; false } else repo.bundled().any { !it.isIdea && authorName(it.author) == name }
                }
                if (early) null else Discovery.choose(u, Discovery.done(prefs), Discovery.todays(prefs))?.also { Discovery.markShown(prefs, it.key, u.day) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val update by StoreUpdate.state
                var updateHidden by remember { mutableStateOf(StoreUpdate.hiddenToday(prefs)) }
                val updateLater by StoreUpdate.laterThisVisit
                // The Play build's one-time What's new card, for a build that has notes and has not been dismissed.
                var whatsNew by remember {
                    mutableStateOf(
                        if (BuildConfig.UPDATES) null else BuildConfig.VERSION_CODE.toLong().let { WhatsNew.notesFor(it, WhatsNew.seenBuild(WhatsNew.seen(prefs), prefs.welcomeDone, it)) },
                    )
                }
                // Whichever card holds this spot fades out when it's dismissed, and what's below slides up into its place.
                // The last notes and new thing are kept so a card can still draw itself while it fades.
                val keptNotes = remember { arrayOfNulls<WhatsNew.Notes>(1) }
                val keptThing = remember { arrayOfNulls<NewThing>(1) }
                whatsNew?.let { keptNotes[0] = it }
                thing?.let { keptThing[0] = it }
                val slot = when {
                    StoreUpdate.shows(update, updateHidden, updateLater) -> "update"
                    whatsNew != null -> "whatsnew"
                    thing != null -> "thing:" + thing.key
                    simple -> "day"
                    else -> ""
                }
                androidx.compose.animation.AnimatedContent(
                    targetState = slot,
                    transitionSpec = {
                        (androidx.compose.animation.fadeIn(Moves.enter()) togetherWith androidx.compose.animation.fadeOut(Moves.quick()))
                            .using(androidx.compose.animation.SizeTransform(clip = false) { _, _ -> Moves.enter() })
                    },
                    contentAlignment = Alignment.TopCenter,
                    label = "home-new",
                ) { shown ->
                if (shown == "update") {
                    // A waiting update takes this spot while it lasts, then gives it back.
                    StoreUpdateCard(
                        update,
                        onUpdate = { (context as? android.app.Activity)?.let { StoreUpdates.start(it) } },
                        onLater = { StoreUpdate.hideToday(prefs); updateHidden = true },
                        onRestart = { (context as? android.app.Activity)?.let { StoreUpdates.finish(it) } },
                        onRestartLater = { StoreUpdate.laterThisVisit.value = true },
                    )
                } else if (shown == "whatsnew") {
                    WhatsNewCard(
                        keptNotes[0]!!,
                        onShow = { WhatsNew.markSeen(prefs, BuildConfig.VERSION_CODE.toLong()); whatsNew = null; page = Page.TOOLBOX; tool = "help:features" },
                        onDismiss = { WhatsNew.markSeen(prefs, BuildConfig.VERSION_CODE.toLong()); whatsNew = null },
                    )
                } else if (shown.startsWith("thing:")) {
                    val thing = keptThing[0]!!
                    NewThingCard(
                        thing,
                        onShow = {
                            Discovery.answer(prefs, thing.key); answered++
                            val a = thing.action
                            when {
                                a == "favorites" -> { lastTab = Page.HOME; appearanceFromTab = false; page = Page.FAVORITES }
                                a.startsWith("author:") -> browse = listOf(BrowsePage.author(a.removePrefix("author:")))
                                a.startsWith("ritual:") -> tool = a
                                a == "learn" -> browse = listOf("learn")
                            }
                        },
                        onNotNow = { Discovery.answer(prefs, thing.key); answered++ },
                    )
                } else if (shown == "day") {
                    DayLine(prefs, onAffirm = { page = Page.TOOLBOX; tool = "affirm:today" }, onOnThisDay = { LibraryLinks.open.value = "onthisday" })
                }
                }
            }
        }
        item(key = "home-tonight") {
            if (simple || !remember(tool) { Tonight.merged(context, prefs) }) TonightGuideCard(onAll = { tool = "sleephub" }) { page = Page.TOOLBOX; guideBack = null; tool = it }
        }
        if (!simple) item(key = "home-otd") { OnThisDayCard { LibraryLinks.open.value = "onthisday" } }
        if (!simple && prefs.raw.getBoolean("affirm_today", false)) item(key = "home-affirm") { AffirmTodayCard { page = Page.TOOLBOX; tool = "affirm:today" } }
        // Room at the end, so the last card scrolls clear of the floating tab bar.
        item(key = "home-end") { Spacer(Modifier.height(28.dp)) }
    }

    /** The top of a page opened from Simple's "More to explore" or "All tools": its own name, and a way back. */
    fun LazyListScope.moreHeader(title: String, onBack: () -> Unit) {
        item(key = "more-header-$title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable(onClickLabel = "Back", onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 14.dp))
            }
        }
    }

    /** Simple Discover: search, three ways to begin, one thing to read today, and More to explore. */
    fun LazyListScope.simpleDiscoverPage() {
        tabHeader("Discover", greeting = if (discoverSky) "What are you curious about today?" else null)
        item(key = "ds-search") {
            SoftCard(Modifier.fillMaxWidth(), onClick = { browse = listOf("find") }) {
                Row(Modifier.heightIn(min = 52.dp).padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Search quotes, authors, feelings", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp).weight(1f))
                }
            }
        }
        if (discoverSky) item(key = "ds-sky") { Spacer(Modifier.height(DISCOVER_SKY_DP.dp)) }
        item(key = "ds-begin") { Text("Where would you like to begin?", fontFamily = BookSerif, fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground, modifier = (if (discoverSky) Modifier.fillMaxWidth().softBand(Color(0xFF0A0712)) else Modifier).semantics { heading() }) }
        item(key = "ds-m1") { MoodCard("I have two minutes", "One small idea to keep, and a question", R.drawable.ic_schedule, Color(0xFF7A5524)) { browse = listOf("learn") } }
        item(key = "ds-m2") { MoodCard("I want something to read", "Short essays: many voices, one question", R.drawable.ic_menu_book, Color(0xFF3F4A8C)) { browse = listOf("essays") } }
        item(key = "ds-m3") { MoodCard("I'm going through something", "Gentle words, a breathing space", R.drawable.ic_spa, Color(0xFF7A3F63)) { page = Page.TOOLBOX } }
        item(key = "ds-read") {
            val essay = remember { AppMode.ofTheDay(runCatching { Essays.all(context) }.getOrDefault(emptyList()), java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)) }
            // Partway through something come back to on two or more days: the same card offers to carry on.
            val carry = remember(page, browse) {
                if (Adapt.on(prefs)) Adapt.choose(Adapt.candidates(context, prefs), Adapt.days(prefs), Discovery.today()) else null
            }
            if (carry != null) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverLabel("Carry on")
                CarryOnCard(carry, essay?.title, onOpen = { browse = listOf(carry.route) }, onEssay = { essay?.let { browse = listOf("essays:" + it.title) } })
            } else if (essay != null) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverLabel("To read today")
                SoftCard(Modifier.fillMaxWidth(), onClick = { browse = listOf("essays:" + essay.title) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Essay · ${essay.minutes} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(essay.title, fontFamily = BookSerif, fontSize = 22.sp)
                        Text(essay.voices, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item(key = "ds-more") { MoreRow("More to explore", "Read · Learn · People") { discoverMore = true } }
        item(key = "ds-end") { Spacer(Modifier.height(28.dp)) }
    }

    fun LazyListScope.discoverPage() {
        if (simple && !discoverMore) return simpleDiscoverPage()
        if (simple) moreHeader("More to explore") { discoverMore = false }
        else tabHeader("Discover", greeting = if (discoverSky) "What are you curious about today?" else null)
        if (!simple) item(key = "d-search") {
            SoftCard(Modifier.fillMaxWidth(), onClick = { browse = listOf("find") }) {
                Row(Modifier.heightIn(min = 52.dp).padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Search quotes, authors, feelings",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp).weight(1f),
                    )
                }
            }
        }
        if (discoverSky && !simple) item(key = "d-sky") { Spacer(Modifier.height(DISCOVER_SKY_DP.dp)) }
        // New here? A card until "Start here" has been opened once; after that, a small link at the end of the page.
        if (!prefs.raw.getBoolean("start_seen", false)) item(key = "d-start") { StartHereCard { browse = listOf("start") } }
        item(key = "d-resume") {
            // Continue: the latest place in each Library room, a reading path in progress, and today's lesson if not yet done.
            val resume = remember(page, browse) {
                buildList {
                    val places = Reading.recent(prefs)
                    places.take(2).forEach { p ->
                        add(Triple(p.title, p.subtitle + if (p.total > 1) " · ${p.index + 1} of ${p.total}" else "", p.route))
                    }
                    if (places.none { it.room == "letters" }) {
                        val letters = runCatching { Letters.groups(context).flatMap { it.letters } }.getOrDefault(emptyList())
                        prefs.lastLetter?.let { id -> letters.firstOrNull { it.id == id && id !in prefs.lettersRead } }?.let { l ->
                            add(Triple(l.title, "Van Gogh's letters · ${l.minutes} min", "letters:" + l.id))
                        }
                    }
                    prefs.lastPath?.takeIf { it !in prefs.pathsDone }?.let { add(Triple(it, "Reading path", "paths:$it")) }
                    if (!Learn.todayDone(prefs)) runCatching { Learn.todays(prefs, context) }.getOrNull()?.let { add(Triple("Today's lesson: ${it.ref}", "Learn · 2 min", "learn")) }
                }
            }
            // Continue folds to one line (the first place and how many more); the choice is remembered.
            var folded by remember { mutableStateOf(prefs.raw.getBoolean("fold_continue", false)) }
            if (resume.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .then(if (folded) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier)
                        .clickable(onClickLabel = if (folded) "Show Continue" else "Hide Continue") {
                            folded = !folded; prefs.raw.edit().putBoolean("fold_continue", folded).apply()
                        }
                        .padding(start = if (folded) 12.dp else 0.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DiscoverLabel("Continue")
                    if (folded) Text(
                        "  ·  " + resume.first().first + if (resume.size > 1) " · ${resume.size - 1} more" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    ) else Spacer(Modifier.weight(1f))
                    Box(Modifier.padding(horizontal = 10.dp).padding(top = 10.dp, bottom = 4.dp)) { FoldWord(folded) }
                }
                if (!folded) resume.forEach { (t, m, route) -> ResumeRow(t, m) { browse = listOf(route) } }
            }
        }
        // Ten ways in, sorted by what you want to do: read something, learn something, or meet the people.
        // Each subtitle says what you get, not what the thing is called.
        item(key = "d-read") { DiscoverLabel("Read") }
        item(key = "d-library") { PictureWay(R.drawable.bookshop_frame, "Library", "Whole books and letters, free to read") { browse = listOf("library") } }
        item(key = "d-reads") {
            RowGroup(listOf(
                Way(R.drawable.ic_article, "Essays", "Short reads: many voices, one question") { browse = listOf("essays") },
                Way(R.drawable.ic_explore, "Reading paths", "Short guided journeys, a few minutes a day") { browse = listOf("paths") },
                Way(R.drawable.ic_volunteer_activism, "For an occasion", "Birthdays, Christmas, Divali, Eid and more") { browse = listOf("occasions") },
            ))
        }
        item(key = "d-myths") {
            val tales = remember { repo.bundled().filter { it.category?.group == QuoteGroup.MYTHS || it.category?.group == QuoteGroup.FOLKLORE } }
            val drawn = remember { DayDrawings.of(Discovery.today(), DayDrawings.tales) }
            SketchWay(drawn, "Myths & tales", "%,d stories from around the world".format(tales.size), Modifier.fillMaxWidth(), wide = true) { browse = listOf("myths") }
        }
        item(key = "d-learn") { DiscoverLabel("Learn") }
        item(key = "d-drawn") {
            val ideas = remember { repo.bundled().filter { it.category?.group == QuoteGroup.IDEAS && it.category != Category.IDEA_THINGS } }
            val things = remember { repo.bundled().filter { it.category == Category.IDEA_THINGS } }
            val idea = remember { DayDrawings.of(Discovery.today(), DayDrawings.ideas) }
            val thing = remember { DayDrawings.of(Discovery.today(), DayDrawings.things) }
            Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SketchWay(thing, "How things work", "%,d everyday things, explained".format(things.size), Modifier.weight(1f).fillMaxHeight()) { browse = listOf("things") }
                SketchWay(idea, "Great ideas", "%,d ideas that changed how people think".format(ideas.size), Modifier.weight(1f).fillMaxHeight()) { browse = listOf("ideas") }
            }
        }
        item(key = "d-learns") {
            RowGroup(listOf(
                Way(R.drawable.ic_today, "Today's lesson", "One idea in two minutes") { browse = listOf("learn") },
                Way(R.drawable.ic_hub, "Curiosity trails", "${remember { Trails.all(context).size }} ways to hop from idea to idea") { browse = listOf("trails") },
            ))
        }
        item(key = "d-people") { DiscoverLabel("People") }
        item(key = "d-peoples") {
            RowGroup(listOf(
                Way(R.drawable.ic_format_quote, "Authors", "%,d voices, with a page for each".format(remember { repo.bundled().mapNotNull { if (it.isIdea) null else authorName(it.author) }.distinct().size })) { browse = listOf(BrowsePage.SEARCH) },
                Way(R.drawable.ic_visibility, "Who read whom", "Who influenced whom, writer to writer") { browse = listOf("connections") },
            ))
        }
        if (prefs.raw.getBoolean("start_seen", false)) item(key = "d-start-link") {
            Text(
                "Not sure where to begin? Start here ›",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { browse = listOf("start") }.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
    }
    fun LazyListScope.yoursPage() {
        tabHeader("Yours")
        // A kind welcome while it's empty, instead of bare rows.
        val emptyYet = favorites.isEmpty() && custom.isEmpty() && noteCount(context) == 0
        if (emptyYet) item(key = "y-welcome") {
            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(20.dp))) {
                Image(
                    painterResource(R.drawable.paint_lakedusk_frame), contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.2f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))))
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text("Your own corner", color = Color.White, fontFamily = BookSerif, fontSize = 24.sp)
                    Text(
                        "Everything you save, write or add lives here, and stays on this phone.",
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodySmall.copy(shadow = null),
                    )
                }
            }
        }
        // The line saved most recently, at the top: what you keep is the first thing you see.
        favorites.lastOrNull()?.let { latest ->
            item(key = "y-latest") {
                SoftCard(Modifier.fillMaxWidth(), onClick = { quotePage = latest to null }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Latest saved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(inCurly(latest.text), fontFamily = fontFamilyOf(quoteFont), fontSize = 17.sp, lineHeight = 23.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        latest.byline?.let { Text("— $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
        val saved = {
            Way(
                R.drawable.ic_favorite_border, "Saved quotes",
                if (favorites.isEmpty()) "Tap ♡ Save on any quote"
                else "${favorites.size} saved" + (if (collections.isNotEmpty()) " in ${collections.size} collection" + (if (collections.size == 1) "" else "s") else "") + if (favoritesOnly) ", playing on the lock screen" else "",
            ) { favFilter = null; page = Page.FAVORITES }
        }
        // One card for the places; with collections, they sit straight under the saved quotes they belong to.
        if (collections.isNotEmpty()) item(key = "y-fav") { RowGroup(listOf(saved())) }
        if (collections.isNotEmpty()) {
            item(key = "y-coll-title") { Text("Collections", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
            collections.chunked(2).forEachIndexed { i, pair ->
                item(key = "y-coll-$i") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { name ->
                            val n = favInfo.values.count { name in it.collections }
                            TileCard(Tile(R.drawable.ic_label, name, "$n line" + if (n == 1) "" else "s") { favFilter = name; page = Page.FAVORITES }, Modifier.weight(1f))
                        }
                        if (pair.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }
        item(key = "y-group") {
            val n = remember(page, browse) { noteCount(context) }
            val pages = remember(page, browse) { prefs.readerBookmarks.size }
            RowGroup(
                (if (collections.isEmpty()) listOf(saved()) else emptyList()) + listOf(
                    Way(R.drawable.ic_edit_note, "Notes & journal", if (n == 0) "Your thoughts, lists and reflections" else "$n note" + (if (n == 1) "" else "s") + " in your notebook") { browse = listOf("notes") },
                    Way(R.drawable.ic_bookmark, "Saved pages", if (pages == 0) "Tap ☆ Save page while reading a book" else "$pages saved page" + if (pages == 1) "" else "s") { page = Page.DISCOVER; browse = listOf("library") },
                    Way(R.drawable.ic_edit, "My quotes", if (custom.isEmpty()) "Add lines of your own" else "${custom.size} added") { page = Page.MINE },
                ),
            )
        }
        item(key = "y-evey") { EveyCard { tool = "evey" } }
    }

    /** Simple or Everything, at the bottom of Settings. Everything asks first, listing what will appear. */
    @Composable
    fun ModeSwitch() {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
            DiscoverLabel("How much the app shows")
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(4.dp),
            ) {
                listOf(true to "Simple", false to "Everything").forEach { (isSimple, label) ->
                    val on = simple == isSimple
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                            .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .selectable(selected = on, role = androidx.compose.ui.semantics.Role.RadioButton) {
                                if (!on) { if (isSimple) setSimple(true) else askEverything = true }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, style = androidx.compose.material3.LocalTextStyle.current.let { if (on) it.copy(shadow = null) else it }, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) }
                }
            }
            Text(
                if (simple) "Simple keeps the essentials on each page. The rest is one tap behind More." else "Every page shows all it has. Simple keeps only the essentials.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (simple) {
                var adapt by remember { mutableStateOf(Adapt.on(prefs)) }
                SoftCard(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Let Simple adapt to what I use", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Discover can offer to carry on where you left off, and Haven's suggestion leans on what has helped. Nothing is added to the pages.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(modifier = Modifier.switchFor("Let Simple adapt to what I use", gap = false), checked = adapt, onCheckedChange = { adapt = it; Adapt.setOn(prefs, it) })
                    }
                }
            }
        }
    }

    /** One row of a Simple Settings group. */
    @Composable
    fun SettingRow(icon: Int, title: String, subtitle: String, first: Boolean = false, onClick: () -> Unit) {
        if (!first) HorizontalDivider(Modifier.padding(start = 40.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
        Row(Modifier.fillMaxWidth().clickable(onClickLabel = title, onClick = onClick).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
        }
    }

    /** Rows that belong together under one name. */
    fun LazyListScope.settingGroup(key: String, title: String, rows: @Composable () -> Unit) = item(key = key) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DiscoverLabel(title)
            SoftCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(horizontal = 16.dp)) { rows() } }
        }
    }

    /** Simple Settings: the same places as Everything, in three groups, with Help and the mode under them. */
    fun LazyListScope.simpleSettingsPage() {
        settingGroup("ss-lock", "Lock screen") {
            Box(Modifier.padding(vertical = 13.dp)) { MorningPictureSetting(prefs, enabled, onCardOff = { turnOff() }) { current = repo.current(); canGoBack = repo.hasPrevious() } }
            HorizontalDivider(Modifier.padding(start = 40.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            Column(Modifier.padding(vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("A quote card", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(if (enabled) "On · over your own wallpaper" else "Off · a small card over your own wallpaper", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(modifier = Modifier.switchFor("A quote card", gap = false), checked = enabled, onCheckedChange = { switchCard(it) })
                }
                if (enabled) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    INTERVALS.filter { it.first in setOf(30L, 60L, 180L, 1440L) }.forEach { (minutes, label) ->
                        FilterChip(
                            selected = interval == minutes,
                            onClick = {
                                interval = minutes
                                prefs.intervalMinutes = minutes
                                if (enabled || QuoteWidgets.hasAny(context)) QuoteScheduler.schedule(context, minutes)
                            },
                            label = { Text(label) },
                        )
                    }
                }
                val pausedUntil by Pause.until.collectAsState()
                if (enabled || pausedUntil != 0L) PauseLine()
            }
            // Only once something is on the lock screen: before that there is nothing to time.
            if (enabled || QuoteWidgets.hasAny(context)) SettingRow(R.drawable.ic_schedule, "Schedule and daily quote", "When quotes change, and the first of the day") { page = Page.SCHEDULE }
        }
        settingGroup("ss-look", "Make it yours") {
            val typeCount = Category.entries.count { it != Category.CUSTOM && countOf(it) > 0 }
            val onCount = Category.entries.count { it in categories && countOf(it) > 0 }
            SettingRow(R.drawable.ic_palette, "Appearance", theme.label + " · picture, text and wallpaper", first = true) { prefs.raw.edit().putInt("ap_tab", 0).apply(); appearanceFromTab = false; page = Page.THEMES }
            SettingRow(R.drawable.ic_volume_up, "Reading voice", "Who reads aloud, and how fast") { prefs.raw.edit().putInt("ap_tab", 3).apply(); appearanceFromTab = false; page = Page.THEMES }
            SettingRow(R.drawable.ic_format_quote, "Quotes and authors", if (onCount == typeCount) "Choose which kinds you see" else "$onCount of $typeCount kinds are on") { page = Page.QUOTES }
        }
        item(key = "ss-help") {
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    SettingRow(R.drawable.ic_help, "Help", "Search help, common questions", first = true) { tool = "help" }
                    SettingRow(R.drawable.ic_info, "About and backup", "Keep what you've saved, what's new, privacy") { page = Page.ABOUT }
                }
            }
        }
        item(key = "ss-mode") { ModeSwitch() }
    }

    fun LazyListScope.settingsPage() {
        if (simple) return simpleSettingsPage()
        item(key = "s-picture") { SoftCard(Modifier.fillMaxWidth()) { Box(Modifier.padding(16.dp)) { MorningPictureSetting(prefs, enabled, onCardOff = { turnOff() }) { current = repo.current(); canGoBack = repo.hasPrevious() } } } }
        item(key = "s-lock") {
            SoftCard(Modifier.fillMaxWidth(), onClick = { page = Page.SCHEDULE }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text("Lock screen", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                (if (enabled) "On · every " + everyWord(interval) else "Off") + " · today's quote, schedule",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(modifier = Modifier.switchFor("Lock screen", gap = false), checked = enabled, onCheckedChange = { switchCard(it) })
                    }
                    // Pause only makes sense once there's something running to pause.
                    val pausedUntil by Pause.until.collectAsState()
                    if (enabled || pausedUntil != 0L) PauseLine()
                }
            }
        }
        item(key = "s-quotes") {
            val typeCount = Category.entries.count { it != Category.CUSTOM && countOf(it) > 0 }
            val onCount = Category.entries.count { it in categories && countOf(it) > 0 }
            ToolRow(R.drawable.ic_format_quote, "Quotes and authors", if (onCount == typeCount) "Every kind of quote is on" else "$onCount of $typeCount kinds of quote are on") { page = Page.QUOTES }
        }
        item(key = "s-look") {
            ToolRow(R.drawable.ic_palette, "Appearance", theme.label + " · picture, text and card, widgets") { prefs.raw.edit().putInt("ap_tab", 0).apply(); appearanceFromTab = false; page = Page.THEMES }
        }
        item(key = "s-voice") {
            ToolRow(R.drawable.ic_volume_up, "Reading voice", "Who reads aloud, and how fast") { prefs.raw.edit().putInt("ap_tab", 3).apply(); appearanceFromTab = false; page = Page.THEMES }
        }
        item(key = "s-guide") {
            ToolRow(R.drawable.ic_help, "Help", "Search help, common questions, the lock screen step by step") { tool = "help" }
        }
        item(key = "s-about") {
            ToolRow(
                R.drawable.ic_info,
                Page.ABOUT.title,
                latest?.takeIf { it.build > currentBuild }?.let { "Update available: build ${it.build}" } ?: "Keep a copy of what you've saved, updates, sources",
            ) { page = Page.ABOUT }
        }
        item(key = "s-mode") { ModeSwitch() }
    }

    fun LazyListScope.quotesPage() {
        if (poolEmpty) item(key = "q-empty") {
            Text("Turn on at least one type to get quotes.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        item(key = "type-search") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                    placeholder = { Text("Find an author or theme") },
                    shape = RoundedCornerShape(16.dp),
                )
                FilterChip(
                    selected = onlyOn,
                    onClick = { onlyOn = !onlyOn },
                    label = { Text("Only the ones that are on") },
                )
            }
        }
        item(key = "q-mix") {
            // How often great ideas and myths come up, compared with their natural share of the pool.
            val (ideasShare, mythsShare) = remember(categories, custom.size) {
                val counts = repo.bundled().groupingBy { it.category }.eachCount()
                fun count(c: Category) = if (c == Category.CUSTOM) custom.size else counts[c] ?: 0
                val onTotal = Category.entries.filter { it in categories }.sumOf { count(it) }.coerceAtLeast(1)
                fun share(vararg groups: QuoteGroup): Int {
                    val n = Category.entries.filter { it.group in groups && it in categories }.sumOf { count(it) }
                    return if (n == 0) 0 else (onTotal / n).coerceAtLeast(1)
                }
                share(QuoteGroup.IDEAS) to share(QuoteGroup.MYTHS, QuoteGroup.FOLKLORE)
            }
            var why by remember { mutableStateOf(false) }
            if (ideasShare > 0 || mythsShare > 0) {
                SoftCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("How often", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).clickable(onClickLabel = if (why) "Hide the explanation" else "What this means") { why = !why },
                                contentAlignment = Alignment.Center,
                            ) { Icon(painterResource(R.drawable.ic_info), contentDescription = "What this means", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                        }
                        if (why) Text(
                            "How often great ideas, and myths and folktales, come up on the lock screen and in the app. " +
                                "Usual gives them their natural share of everything switched on (about 1 in $ideasShare for ideas" +
                                (if (mythsShare > 0) ", 1 in $mythsShare for myths" else "") + "); Less halves it; More makes them about three times as common.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        listOf(
                            Triple("Great ideas", ideasShare, ideasMix),
                            Triple("Myths & folklore", mythsShare, mythsMix),
                        ).forEach { (label, natural, value) ->
                            if (natural == 0) return@forEach
                            val chosen = when {
                                value == 0 -> 1
                                value > natural -> 0
                                else -> 2
                            }
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Less" to natural * 2, "Usual" to 0, "More" to (natural / 3).coerceAtLeast(2)).forEachIndexed { i, (name, n) ->
                                    FilterChip(
                                        selected = chosen == i,
                                        onClick = {
                                            if (label == "Great ideas") { ideasMix = n; prefs.ideasMix = n } else { mythsMix = n; prefs.mythsMix = n }
                                        },
                                        label = { Text(name, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "modern-authors") {
            SoftCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Modern authors", style = MaterialTheme.typography.titleSmall)
                        Text("Short excerpts from writers still in copyright", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        modifier = Modifier.switchFor("Modern authors"),
                        checked = Category.MODERN.all { it in categories },
                        onCheckedChange = { setCategories(Category.MODERN, it) },
                    )
                }
            }
        }
        item(key = "traced-only") {
            var tracedOnly by remember { mutableStateOf(prefs.tracedOnly) }
            SoftCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Only lines traced to a source", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Skip lines that are only credited by name, or whose attribution is doubtful. Each quote's Source tab says how it was checked.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(modifier = Modifier.switchFor("Only lines traced to a source"), checked = tracedOnly, onCheckedChange = { tracedOnly = it; prefs.tracedOnly = it })
                }
            }
        }
        QuoteGroup.entries.forEach { group ->
            // Authors A–Z (ignoring a leading "The"); the themes keep their own order.
            val inGroup = Category.entries
                .filter { it.group == group && (it == Category.CUSTOM || countOf(it) > 0) }
                .let { list -> if (group == QuoteGroup.THEME || group == QuoteGroup.MINE) list else list.sortedBy { it.label.removePrefix("The ").lowercase() } }
            val shown = inGroup.filter {
                (query.isBlank() || it.label.contains(query.trim(), ignoreCase = true)) && (!onlyOn || it in categories)
            }
            if (shown.isEmpty()) return@forEach
            val open = query.isNotBlank() || onlyOn || group == QuoteGroup.MINE || group.name in expandedGroups
            val groupOn = inGroup.count { it in categories }
            // Each group is one card: its name (tap to open), then its switches.
            item(key = "group-${group.name}") {
                SoftCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(enabled = query.isBlank() && !onlyOn && group != QuoteGroup.MINE, onClickLabel = if (open) "Collapse" else "Expand") {
                                    expandedGroups = if (group.name in expandedGroups) expandedGroups - group.name else expandedGroups + group.name
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(group.title, style = MaterialTheme.typography.titleMedium)
                                Text("$groupOn of ${inGroup.size} on", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (group != QuoteGroup.MINE) Text(if (open) "▾" else "▸", style = MaterialTheme.typography.titleLarge)
                        }
                        if (open) {
                            if (group != QuoteGroup.MINE) ButtonRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { setCategories(shown, true) }) { Text("All on") }
                                TextButton(onClick = { setCategories(shown, false) }) { Text("All off") }
                            }
                            shown.forEach { category ->
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .clickable(enabled = countOf(category) > 0, onClickLabel = "Read ${category.label}") {
                                                browse = listOf(BrowsePage.category(category))
                                            }
                                            .padding(vertical = 8.dp),
                                    ) {
                                        Text(category.label)
                                        Text(
                                            "${countOf(category)} quotes · View ›",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Switch(
                                        modifier = Modifier.switchFor(category.label),
                                        checked = category in categories,
                                        onCheckedChange = { toggleCategory(category, it) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Whether the pinned preview on Appearance shows (remembered).
    var apPreview by remember { mutableStateOf(prefs.raw.getBoolean("ap_preview", true)) }

    /** The pinned preview: the theme's picture with the card and quote as they'll look; the lock screen on that tab. */
    @Composable
    fun AppearancePreview(onHide: () -> Unit) {
        val lock = apTab == 2
        val byTime by TimeOfDay.on
        val shown = when {
            lock -> lockTheme ?: theme
            byTime -> TimeOfDay.theme(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
            else -> theme
        }
        val shape = RoundedCornerShape(18.dp)
        Box(Modifier.fillMaxWidth().clip(shape).border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), shape)) {
            val pic = themePicture(shown)
            if (pic != null) {
                Image(painterResource(pic), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            } else {
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0xFFE8E4F4), Color(0xFFCFD6EE)))))
            }
            val pale = ThemeGroups.light(shown)
            val label = if (pale) Color(0xFF2A2433) else Color.White
            val shade = androidx.compose.ui.graphics.Shadow((if (pale) Color.White else Color.Black).copy(alpha = 0.8f), blurRadius = 6f)
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ("Preview · " + (if (lock) "Lock screen · " else "") + shown.label),
                        style = MaterialTheme.typography.labelSmall.copy(shadow = shade), color = label, 
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onHide, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_forward), contentDescription = "Hide the preview", tint = label,
                            modifier = Modifier.size(16.dp).rotate(-90f),
                        )
                    }
                }
                if (lock) Text(
                    java.text.SimpleDateFormat("H:mm", java.util.Locale.getDefault()).format(java.util.Date()),
                    style = MaterialTheme.typography.headlineMedium.copy(shadow = shade), color = label,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), textAlign = TextAlign.Center,
                )
                SoftCard(Modifier.fillMaxWidth().padding(end = 8.dp, start = if (lock) 20.dp else 0.dp).padding(end = if (lock) 20.dp else 0.dp)) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val family = fontFamilyOf(quoteFont)
                        val textColor = quoteColor?.let { Color(it) } ?: Color.Unspecified
                        Text(
                            inCurly(current?.text ?: "The unexamined life is not worth living."),
                            fontFamily = family,
                            fontSize = (quoteSize.sizeSp * 0.85f).sp,
                            lineHeight = (quoteSize.sizeSp * 0.85f * 1.25f).sp,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            maxLines = if (lock) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "— ${current?.author ?: "Socrates"}",
                            fontFamily = family,
                            fontSize = (quoteSize.sizeSp * 0.7f).sp,
                            color = if (quoteColor == null && theme != AppTheme.CLASSIC) MaterialTheme.colorScheme.primary else textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    fun LazyListScope.appearanceThemeTab() {
        item(key = "ap-theme") {
            SettingsCard("Theme") {
                val recentThemes = remember(theme) { ThemeGroups.recent(prefs) }
                ThemePicker(
                    selected = theme, appTheme = theme, recent = recentThemes, allowSame = false, rows = true, guided = true,
                    onTryOn = { t -> LockTryOn.start(context, t); lockTheme = prefs.lockTheme },
                ) { picked ->
                    useLook(picked ?: return@ThemePicker)
                }
            }
        }
        item(key = "ap-try-on") {
            val trying by LockTryOn.trying.collectAsState()
            FoldedSetting("Try it on your lock screen", if (trying != null) "Trying it now" else "${LockTryOn.MINUTES} minutes, over your own wallpaper") {
                if (trying != null) {
                    LockTryOnBanner(onChanged = { lockTheme = prefs.lockTheme })
                } else {
                    Text(
                        "Put ${theme.label} on your own lock screen for ${LockTryOn.MINUTES} minutes, over your own wallpaper, before you decide. Nothing changes for good unless you keep it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    androidx.compose.material3.OutlinedButton(onClick = { LockTryOn.start(context, theme); lockTheme = prefs.lockTheme }) {
                        Icon(painterResource(R.drawable.ic_lock), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Try ${theme.label} on my lock screen")
                    }
                }
            }
        }
        if (theme.motionLabel != null || theme == AppTheme.AURORA || lockTheme == AppTheme.AURORA) item(key = "ap-this") {
            FoldedSetting("Movement", if (animate) "On" else "Off") {
                theme.motionLabel?.let { label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(label)
                            Text(
                                if (theme in listOf(AppTheme.STARRY, AppTheme.AURORA, AppTheme.WATER, AppTheme.DROP, AppTheme.JELLY, AppTheme.RAIN) &&
                                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                                ) {
                                    "Needs Android 13 or newer; this phone shows a still picture."
                                } else {
                                    if (SkyPace.has(theme)) "Only moves while it's on screen, and rests after a while to save battery. A touch or a new quote wakes it." else "Only moves while it's on screen."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            modifier = Modifier.switchFor(label),
                            checked = animate,
                            onCheckedChange = {
                                prefs.animateBackground = it
                                onAnimate(it)
                            },
                        )
                    }
                    // What moving themes do in battery saver, when the phone's animations are off, and on an older phone.
                    val choiceVersion by Motion.choices.collectAsState()
                    val older = remember { Motion.olderPhone(context) }
                    (listOf(Motion.Hold.BATTERY_SAVER to "In battery saver", Motion.Hold.ANIMATIONS_OFF to "With animations off") +
                        (if (older) listOf(Motion.Hold.OLDER_PHONE to "On this phone") else emptyList())).forEach { (mode, label) ->
                        val current = remember(choiceVersion) { Motion.choice(context, mode) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            listOf("still" to "Still", "move" to "Moving").forEach { (k, l) ->
                                FilterChip(
                                    selected = current == k, onClick = { Motion.choose(context, mode, k) }, label = { Text(l) },
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                    }
                    if (animate) {
                        LabeledSlider(
                            "Speed",
                            String.format(java.util.Locale.US, "%.2f", motionSpeed).trimEnd('0').trimEnd('.') + "×",
                            motionSpeed, 0.25f..2f, onMotionSpeed,
                        ) { prefs.motionSpeed = motionSpeed }
                    }
                    if (animate && (VincentVisits.calls(theme) || lockTheme?.let { VincentVisits.calls(it) } == true)) {
                        var visits by remember { mutableStateOf(prefs.vincentVisits) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Van Gogh drops in")
                                Text(
                                    "Now and then, with a new quote. Never more than once a day.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(modifier = Modifier.switchFor("Van Gogh drops in"), checked = visits, onCheckedChange = { visits = it; prefs.vincentVisits = it })
                        }
                    }
                }
                if (theme == AppTheme.AURORA || lockTheme == AppTheme.AURORA) {
                    LabeledSlider("Lights", "${(auroraIntensity * 100).toInt()}%", auroraIntensity, 0.5f..2f, onAuroraIntensity) {
                        prefs.auroraIntensity = auroraIntensity
                    }
                }
            }
        }
        // The nebulas are other people's photographs, credited in their own words.
        if (theme == AppTheme.SPACE || lockTheme == AppTheme.SPACE) item(key = "ap-nebulas") {
            FoldedSetting("The nebulas", "Photographs by Hubble and Webb") {
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                Text(
                    "Published by ESA/Hubble and ESA/Webb under CC BY 4.0. Cropped, with their edges faded into the dark. Tap one to see the original.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Sight.CREDITS.forEach { (sight, credit) ->
                    Column(Modifier.fillMaxWidth().clickable { runCatching { uri.openUri("https://${credit.second}/") } }.padding(vertical = 6.dp)) {
                        Text(sight.called.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                        Text(credit.first, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item(key = "ap-auto") {
            FoldedSetting("Changing on its own", listOfNotNull(if (TimeOfDay.on.value) "by time of day" else null, if (NightLight.on.value) "dim at night" else null, if (prefs.randomTheme != "off") "random" else null).joinToString(", ").replaceFirstChar { it.uppercase() }.ifEmpty { "Off" }) {
                val byTime by TimeOfDay.on
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Follow the time of day")
                        Text(
                            "Dawn, day, golden hour, dusk and night paintings. In the app only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = byTime, onCheckedChange = { TimeOfDay.set(prefs, it) }, modifier = Modifier.switchFor("Follow the time of day"))
                }
                val nightLight by NightLight.on
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dim at night")
                        Text(
                            "From 9 pm to 6 am the picture gets darker and warmer and moving themes slow down. On the live wallpaper too.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = nightLight, onCheckedChange = { NightLight.set(prefs, it) }, modifier = Modifier.switchFor("Dim at night"))
                }
                var randomTheme by remember { mutableStateOf(prefs.randomTheme) }
                Text("Random theme")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("off" to "Off", "daily" to "Each day", "open" to "Each time I open").forEach { (key, label) ->
                        FilterChip(
                            selected = randomTheme == key,
                            onClick = {
                                randomTheme = key
                                prefs.randomTheme = key
                                if (key == "daily") prefs.randomThemeDay = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                            },
                            label = { Text(label) },
                        )
                    }
                    OutlinedButton(onClick = {
                        surprise()
                    }) { Text("Surprise me") }
                }
            }
        }
    }

    fun LazyListScope.appearanceCardTab() {
        item(key = "ap-card") {
            SettingsCard("Card") {
                LabeledSlider("Opacity", "${(cardOpacity * 100).toInt()}%", cardOpacity, 0f..1f, onCardOpacity) {
                    prefs.cardOpacity = cardOpacity
                    refreshNotification()
                }
                LabeledSlider("Soft edge", "${(cardSoftness * 100).toInt()}%", cardSoftness, 0f..1f, onCardSoftness) {
                    prefs.cardSoftness = cardSoftness
                    refreshNotification()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Swipe the card to change quotes")
                        Text("Left for the next quote, right for the one before.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(modifier = Modifier.switchFor("Swipe the card to change quotes"), checked = swipeCard, onCheckedChange = {
                        swipeCard = it
                        prefs.swipeCard = it
                    })
                }
            }
        }
        item(key = "ap-text") {
            SettingsCard("Text") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuoteFont.entries.forEach { font ->
                        FilterChip(
                            selected = quoteFont == font,
                            onClick = { chooseFont(font) },
                            label = { Text(font.label, fontFamily = fontFamilyOf(font)) },
                        )
                    }
                }
                ButtonRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuoteSize.entries.forEach { size ->
                        FilterChip(
                            selected = quoteSize == size,
                            onClick = { chooseSize(size) },
                            label = { Text(size.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorSwatch("The theme's own colour", null, quoteColor == null) {
                        hex = ""
                        chooseColor(null)
                    }
                    COLOR_PRESETS.forEach { (name, argb) ->
                        ColorSwatch(name, Color(argb), quoteColor == argb) {
                            hex = ""
                            chooseColor(argb)
                        }
                    }
                }
                var customOpen by rememberSaveable { mutableStateOf(hex.isNotEmpty()) }
                if (customOpen) {
                    OutlinedTextField(
                        value = hex,
                        onValueChange = { input ->
                            hex = input.trim().removePrefix("#").take(6)
                            if (HEX_COLOR.matches(hex)) chooseColor(0xFF000000.toInt() or hex.toInt(16))
                        },
                        label = { Text("Custom colour (hex, e.g. FFC107)") },
                        isError = hex.isNotEmpty() && !HEX_COLOR.matches(hex),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    TextButton(onClick = { customOpen = true }, contentPadding = PaddingValues(0.dp)) { Text("Custom colour…") }
                }
                Text(
                    "A uses the theme's own colour, which always stays readable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "ap-card-note") {
            Text(
                "These follow you everywhere: the app, the lock-screen card, the live wallpaper and pictures you share.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    fun LazyListScope.appearanceElsewhereTab() {
        item(key = "ap-where") {
            SettingsCard("Where it shows") {
                var lockOpen by rememberSaveable { mutableStateOf(false) }
                ThemePlaceRow("Lock screen & live wallpaper", lockTheme, theme, lockOpen) { lockOpen = !lockOpen }
                if (lockOpen) ThemePicker(selected = lockTheme, appTheme = theme, recent = emptyList(), allowSame = true, rows = true) { option ->
                    prefs.lockTheme = option
                    lockTheme = option
                    refreshNotification()
                }
                var widgetOpen by rememberSaveable { mutableStateOf(false) }
                ThemePlaceRow("Home-screen widget", widgetTheme, theme, widgetOpen) { widgetOpen = !widgetOpen }
                if (widgetOpen) {
                    ThemePicker(selected = widgetTheme, appTheme = theme, recent = emptyList(), allowSame = true, rows = true) { option ->
                        prefs.widgetTheme = option
                        widgetTheme = option
                        QuoteWidgets.refresh(context)
                    }
                    Text("Moving themes show a still picture on the widget.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                var solaceOpen by rememberSaveable { mutableStateOf(false) }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
                        .clickable(onClickLabel = if (solaceOpen) "Close" else "Choose Haven's scene") { solaceOpen = !solaceOpen }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Haven", style = MaterialTheme.typography.titleSmall)
                        Text("A slow, calm scene behind the Haven tab", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (solaceOpen) "⌃" else "›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                if (solaceOpen) CalmWallpaperSettings()
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
                        .toggleable(value = discoverOn, role = androidx.compose.ui.semantics.Role.Switch) { CalmScene.saveDiscover(context, it) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Discover", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (theme == AppTheme.BLACK) "Pure black keeps Discover black too" else "The library galaxy behind the Discover tab. Off, it keeps your app theme.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = discoverOn, onCheckedChange = null)
                }
            }
        }
        item(key = "t-wallpaper") {
            SettingsCard("Live wallpaper") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Set as wallpaper")
                        Text(
                            "The theme with today's quote, behind your apps and on the lock screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(onClick = { openWallpaperPicker(context) }, modifier = Modifier.padding(start = 12.dp)) { Text("Set") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Show the quote on the wallpaper", modifier = Modifier.weight(1f))
                    Switch(
                        modifier = Modifier.switchFor("Show the quote on the wallpaper"),
                        checked = wallpaperQuote,
                        onCheckedChange = {
                            wallpaperQuote = it
                            prefs.wallpaperShowQuote = it
                        },
                    )
                }
                if (wallpaperQuote && WallpaperPlace.hasWords(prefs.lockTheme ?: theme)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("On pictures with their own words too")
                            Text("This one already says something, so the quote is left off", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(modifier = Modifier.switchFor("On pictures with their own words too"), checked = wallpaperOnWords, onCheckedChange = { wallpaperOnWords = it; prefs.wallpaperQuoteOnWords = it })
                    }
                }
                if (wallpaperQuote) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(QuotePrefs.QUOTE_BEST to "Best", 0.4f to "Higher", 0.55f to "Middle", 0.72f to "Lower").forEach { (pos, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(wallpaperPosition - pos) < 0.01f,
                                onClick = {
                                    wallpaperPosition = pos
                                    prefs.wallpaperQuotePosition = pos
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                    Text("\"Best\" keeps clear of the main part of each picture. Move it if it overlaps your notifications.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("On the home screen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                    ButtonRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("top" to "Quote at the top", "none" to "Picture only").forEach { (v, label) ->
                            FilterChip(selected = wallpaperHome == v, onClick = { wallpaperHome = v; prefs.wallpaperHome = v }, label = { Text(label) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Double-tap for the next quote")
                            Text("On an empty spot of the home screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(modifier = Modifier.switchFor("Double-tap for the next quote"), checked = wallpaperTap, onCheckedChange = { wallpaperTap = it; prefs.wallpaperDoubleTap = it })
                    }
                }
                if (theme.motionLabel != null || prefs.lockTheme?.motionLabel != null) {
                    Text("Moving picture", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all" to "Everywhere", "lock" to "Lock screen only", "still" to "Still").forEach { (v, label) ->
                            FilterChip(selected = wallpaperMotion == v, onClick = { wallpaperMotion = v; prefs.wallpaperMotion = v }, label = { Text(label) })
                        }
                    }
                    Text("\"Lock screen only\" keeps the picture still behind your apps, which saves battery.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item(key = "ap-widget") {
            SettingsCard("Widget") {
                Text(
                    "Today's quote on your home screen, large (with a heart and next) or small.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ButtonRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "Add large", true to "Add small").forEach { (small, label) ->
                        OutlinedButton(onClick = {
                            if (!QuoteWidgets.requestPin(context, small)) {
                                Toast.makeText(
                                    context,
                                    "Long-press an empty spot on your home screen, tap Widgets, and find Quotes on Lock.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }) { Text(label) }
                    }
                }
            }
        }
    }

    /**
     * Appearance: a small preview pinned at the top while you scroll, three short tabs
     * (Picture, Text and card, Lock screen) instead of one long page. The reading voice has its own row in Settings and
     * shows here without them.
     */
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    fun LazyListScope.themesPage() {
        if (apTab == 3) { item(key = "ap-voice") { ReadAloudSettings(prefs) { refreshNotification() } }; return }
        stickyHeader(key = "ap-top") {
            // Full width under the page's side margins, on a backing that hides what scrolls beneath it.
            val edge = 16.dp
            Column(
                Modifier
                    .layout { measurable, constraints ->
                        val extra = edge.roundToPx()
                        val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra))
                        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
                    }
                    .background(
                        // solid behind the preview and tabs, fading out just below them
                        (if (ThemeGroups.light(theme)) Color(0xFFF4F2EE) else Color(0xFF12151A)).let { band ->
                            Brush.verticalGradient(0f to band, 0.88f to band, 1f to band.copy(alpha = 0f))
                        },
                    )
                    .padding(start = edge, end = edge, top = 4.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (apPreview) AppearancePreview(onHide = { apPreview = false; prefs.raw.edit().putBoolean("ap_preview", false).apply() })
                // Three tabs that always fit, so none hides off the edge; with large text they share the width equally.
                val even = textRoom() < 250
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("Picture", "Text and card", "Lock screen").forEachIndexed { i, label ->
                        val on = apTab == i
                        val pill = RoundedCornerShape(18.dp)
                        Box(
                            Modifier.weight(if (!even && (i == 1 || i == 2)) 1.3f else 1f).fillMaxHeight().clip(pill)
                                .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .border(1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), pill)
                                .selectable(selected = on, role = androidx.compose.ui.semantics.Role.Tab) { apTab = i; prefs.raw.edit().putInt("ap_tab", i).apply() }
                                .padding(horizontal = if (even) 2.dp else 6.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label, maxLines = if (even) 3 else 2, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge.let { if (on) it.copy(shadow = null) else it },
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                if (!apPreview) TextButton(
                    onClick = { apPreview = true; prefs.raw.edit().putBoolean("ap_preview", true).apply() },
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) { Text("Show the preview") }
            }
        }
        when (apTab) {
            0 -> appearanceThemeTab()
            1 -> appearanceCardTab()
            else -> appearanceElsewhereTab()
        }
    }

    fun LazyListScope.schedulePage() {
        item(key = "sch-playlist") {
            ToolRow(
                R.drawable.ic_favorite_border, "Lock-screen playlist",
                if (favoritesOnly) (prefs.playlistSource.ifEmpty { "All saved quotes" }) + " · " + (if (prefs.playlistInOrder) "in order, repeating" else "shuffled")
                else "Off · cycle through quotes you've saved",
            ) { page = Page.FAVORITES }
        }
        item(key = "sch-interval") {
            SettingsCard("Change the quote every") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    INTERVALS.forEach { (minutes, label) ->
                        FilterChip(
                            selected = interval == minutes,
                            onClick = {
                                interval = minutes
                                prefs.intervalMinutes = minutes
                                if (enabled || QuoteWidgets.hasAny(context)) QuoteScheduler.schedule(context, minutes)
                            },
                            label = { Text(label) },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Allow repeats")
                        Text(
                            if (allowRepeats) {
                                "Any quote can come up again at any time (never twice in a row)."
                            } else {
                                "Quotes never repeat until every enabled quote has been shown."
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(modifier = Modifier.switchFor("Allow repeats"), checked = allowRepeats, onCheckedChange = {
                        allowRepeats = it
                        prefs.allowRepeats = it
                    })
                }
            }
        }
        item(key = "sch-daily") {
            var daily by remember { mutableStateOf(prefs.dailyEnabled) }
            var hour by remember { mutableIntStateOf(prefs.dailyHour) }
            var minute by remember { mutableIntStateOf(prefs.dailyMinute) }
            // Its own permission prompt: granting it here must not switch on the lock-screen card.
            val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            SettingsCard("Today's quote") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Reveal quotes word by word")
                    Text(
                        "The quote comes up one word at a time; tap to see it all at once.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("off" to "Off", "daily" to "First of the day", "every" to "Every quote").forEach { (k, label) ->
                            FilterChip(selected = revealMode == k, onClick = { revealMode = k; prefs.revealMode = k }, label = { Text(label) })
                        }
                    }
                    if (revealMode != "off") {
                        var always by remember { mutableStateOf(prefs.revealAlways) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Also in battery saver and with animations off", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Off: it steps aside then, to save battery and for anyone who finds motion uncomfortable.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Switch(modifier = Modifier.switchFor("Also in battery saver and with animations off"), checked = always, onCheckedChange = { always = it; prefs.revealAlways = it })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("A quote each day")
                        Text(
                            "One gentle notification a day with a quote from the types you have on, separate from the lock-screen card.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(modifier = Modifier.switchFor("A quote each day"), checked = daily, onCheckedChange = { on ->
                        daily = on
                        prefs.dailyEnabled = on
                        DailyQuote.schedule(context)
                        if (on && Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                    })
                }
                if (daily) {
                    OutlinedButton(onClick = {
                        android.app.TimePickerDialog(context, { _, h, m ->
                            hour = h; minute = m
                            prefs.dailyHour = h; prefs.dailyMinute = m
                            DailyQuote.schedule(context)
                        }, hour, minute, android.text.format.DateFormat.is24HourFormat(context)).show()
                    }) {
                        val cal = java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, hour); set(java.util.Calendar.MINUTE, minute) }
                        Text("At " + android.text.format.DateFormat.getTimeFormat(context).format(cal.time))
                    }
                }
            }
        }
        item(key = "sch-notif") {
            SettingsCard("Lock screen") {
                Text(
                    "The quote is an ongoing notification. For it to appear on the lock screen, " +
                        "set Settings > Notifications > Notifications on lock screen to show " +
                        "content and keep silent notifications enabled. Pull the notification " +
                        "down to read long quotes in full.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }) { Text("Notification settings") }
            }
        }
    }

    fun LazyListScope.minePage() {
        item(key = "m-add") {
            SettingsCard("Add your own quote") {
                OutlinedTextField(
                    value = newText,
                    onValueChange = { newText = it },
                    label = { Text("Quote") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newAuthor,
                    onValueChange = { newAuthor = it },
                    label = { Text("Author (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = newText.isNotBlank(),
                    onClick = {
                        repo.addCustom(newText.trim(), newAuthor.trim().ifBlank { null })
                        custom = repo.custom()
                        newQuote.clear(); newBy.clear()
                    },
                ) { Text("Add") }
                Text(
                    "Your quotes join the rotation while \"My own quotes\" is on in Quotes and authors.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (custom.isEmpty()) {
            item(key = "m-empty") {
                EmptyRoom(R.drawable.ic_edit, "Lines of your own", "Something your grandmother used to say, a verse, a line from a letter. Add one above and it takes its turn with the others.")
            }
        }
        items(custom, key = { it.id }) { quote ->
            SoftCard(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(quote.text)
                        quote.author?.let { Text("— $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    TextButton(onClick = {
                        repo.removeCustom(quote.id)
                        custom = repo.custom()
                    }) { Text("Delete") }
                }
            }
        }
    }

    fun LazyListScope.favoritesPage() {
        if (favorites.isNotEmpty() || favoritesOnly) item(key = "f-only") {
            SettingsCard("Lock-screen playlist") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Play my saved quotes", style = MaterialTheme.typography.bodyLarge)
                        Text("The lock screen cycles through the quotes you choose, again and again.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(modifier = Modifier.switchFor("Play my saved quotes"), checked = favoritesOnly, onCheckedChange = { setFavoritesOnly(it) })
                }
                if (favoritesOnly) {
                    var source by remember { mutableStateOf(prefs.playlistSource) }
                    var inOrder by remember { mutableStateOf(prefs.playlistInOrder) }
                    Text("From", style = MaterialTheme.typography.labelLarge)
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf("" to "All saved quotes") + collections.map { it to it }).forEach { (k, label) ->
                            FilterChip(
                                selected = source == k,
                                onClick = { source = k; prefs.playlistSource = k; refreshNotification() },
                                label = { Text(label + " · " + repo.playlist(k).size) },
                            )
                        }
                    }
                    Text("Order", style = MaterialTheme.typography.labelLarge)
                    ButtonRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = inOrder, onClick = { inOrder = true; prefs.playlistInOrder = true }, label = { Text("In order, repeating") })
                        FilterChip(selected = !inOrder, onClick = { inOrder = false; prefs.playlistInOrder = false }, label = { Text("Shuffled") })
                    }
                    Text(
                        if (repo.playlist(source).isEmpty()) "Nothing saved here yet, so all your quote types are used for now."
                        else "How often it changes is set in Settings › Lock screen.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (favorites.isEmpty()) {
            item(key = "f-empty") {
                EmptyRoom(R.drawable.ic_favorite_border, "Nothing saved yet", "When a line stays with you, tap Save under it and it will be kept here, on this phone.") {
                    current?.let { q ->
                        SoftCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Start with today's", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(inCurly(q.text), fontFamily = BookSerif, fontSize = 20.sp, lineHeight = 27.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
                                q.byline?.let { Text("— $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                TextButton(onClick = { repo.toggleFavorite(q); favorites = repo.favorites(); favInfo = repo.favoriteInfo() }, contentPadding = PaddingValues(0.dp)) {
                                    Icon(painterResource(R.drawable.ic_favorite_border), contentDescription = null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Save this one")
                                }
                            }
                        }
                    }
                    TextButton(onClick = { browse = listOf(BrowsePage.SEARCH) }) { Text("Find quotes by author or subject ›") }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            item(key = "f-collections") {
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = favFilter == null, onClick = { favFilter = null }, label = { Text("All (${favorites.size})") })
                    collections.forEach { name ->
                        val n = favInfo.values.count { name in it.collections }
                        FilterChip(
                            selected = favFilter == name,
                            onClick = { favFilter = if (favFilter == name) null else name },
                            label = { Text("$name ($n)") },
                        )
                    }
                }
                if (favFilter != null) {
                    TextButton(onClick = {
                        repo.deleteCollection(favFilter!!)
                        favFilter = null
                        refreshFavorites()
                    }) { Text("Delete this collection (its quotes stay saved)") }
                }
            }
        }
        val shownFavorites = favorites.asReversed().filter { q ->
            favFilter == null || favInfo[QuoteData.wordsKey(q.text)]?.collections?.contains(favFilter) == true
        }
        items(shownFavorites, key = { "fav-" + it.text.hashCode() + it.author }) { quote ->
            val info = favInfo[QuoteData.wordsKey(quote.text)]
            var similar by remember(quote.text) { mutableStateOf(false) }
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    quote.title?.let { Text(it, fontWeight = FontWeight.SemiBold) }
                    Text(readingText(quote), modifier = Modifier.opensQuote { quotePage = quote to null })
                    quote.byline?.let { label ->
                        val name = authorName(label)
                        Text(
                            "— $label",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (name != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = if (name != null) Modifier.clickable { browse = listOf(BrowsePage.author(name)) } else Modifier,
                        )
                    }
                    info?.note?.takeIf { it.isNotBlank() }?.let { note ->
                        Text(
                            note,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp).clickable(onClickLabel = "Edit your note") { noteFor = quote },
                        )
                    }
                    info?.collections?.takeIf { it.isNotEmpty() }?.let { lists ->
                        Text(lists.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        ListAction(R.drawable.ic_edit_note, if (info?.note.isNullOrBlank()) "Add a note" else "Edit your note") { noteFor = quote }
                        ListAction(R.drawable.ic_label, "Collections") { listsFor = quote }
                        ListAction(R.drawable.ic_lock, "Show on the lock screen now") {
                            current = repo.show(quote)
                            canGoBack = repo.hasPrevious()
                            if (enabled) QuoteNotifier.show(context, quote)
                            page = Page.HOME
                        }
                        ReadAloudButton(quote)
                        ContextListAction(quote)
                        MoreLikeThisListAction(quote, similar) { similar = !similar }
                        ShareListAction(quote)
                        ListAction(R.drawable.ic_favorite, "Remove from saved quotes", tint = Color(0xFFE0566B)) { toggleFavorite(quote) }
                    }
                    if (similar) MoreLikeThisRow(quote) { refreshFavorites() }
                }
            }
        }
    }

    /** The top of Haven in both modes: the greeting over the lake, four shortcuts, then the three cards. */
    fun LazyListScope.havenTop() {
        val part = HavenLake.part()
        tabHeader("Haven", said = { if (CalmScene.shown(theme, true).first == AppTheme.HAVEN) part.greeting else part.away })
        havenHint()
        item(key = "hv-shortcuts") {
            HavenShortcuts(
                onBreathe = { tool = "breathe" },
                onSounds = { tool = "sounds" },
                onSleep = { tool = "sleephub" },
                onAll = { if (simple && !solaceMore) solaceMore = true else havenToTools++ },
            )
        }
        item(key = "hv-playing") {
            val sound by SoundPlayer.state.collectAsState()
            sound.sound?.takeIf { !sound.forBreathe }?.let { _ ->
                ToolRow(
                    if (sound.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                    SoundMix.label(sound.layers),
                    if (sound.playing) "Playing · tap for sounds" else "Paused · tap for sounds",
                ) { tool = "sounds" }
            }
        }
        // Room for the lake: the cards start a little over a third of the way down.
        item(key = "hv-lake") {
            val h = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
            Spacer(Modifier.height((h * 0.36f - 250f).coerceIn(0f, 120f).dp))
        }
        // The most important thing on this page, so it's the first card in both modes.
        item(key = "hv-sos") { HavenSosCard { tool = "sos" } }
        item(key = "hv-hour") {
            // Simple has this one suggestion, so when a session has helped at this part of the day, it is the one offered.
            val helped = remember { if (simple && Adapt.on(prefs)) GuideShelf.helpedPick(context, runCatching { Guides.all(context) }.getOrDefault(emptyList())) else null }
            HavenHourCard(part, helped?.let { (g, why) -> HourOffer(g.title, why, "guide:" + g.key) } ?: hourOffer(part)) { guideBack = null; tool = it }
        }
        item(key = "hv-checkin") { CheckInCard(short = simple, onOpen = { tool = it }, onWords = { browse = listOf(BrowsePage.feeling(it)) }, linesFor = { Comfort.quotes(context, repo, it) }) }
    }

    /** Simple Haven: the top, one guided session for right now, and a person to talk to. */
    fun LazyListScope.simpleToolboxPage() {
        havenTop()
        // A person to talk to stays in sight in both modes.
        item(key = "ts-talk") { TalkCard() }
        item(key = "ts-end") { Spacer(Modifier.height(28.dp)) }
    }

    /** Everything: the top, then four groups (Practices, Tools, Keep, and a person to talk to). */
    fun LazyListScope.toolboxPage() {
        if (simple && !solaceMore) return simpleToolboxPage()
        val part = HavenLake.part()
        if (simple) moreHeader("All tools") { solaceMore = false } else havenTop()
        item(key = "tb-practices") { HavenGroupTitle("Practices") }
        // Guided sessions, read aloud, by need.
        item(key = "tb-listen") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { DiscoverLabel("Guided, read aloud") }
                    Text(
                        "All ${remember { runCatching { Guides.all(context).size }.getOrDefault(0) }} ›",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "All guided sessions") { guideBack = null; tool = "guided" }.padding(4.dp),
                    )
                }
                GuidedNeedShelf { guideBack = null; tool = it }
            }
        }
        item(key = "tb-wise") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverLabel("From the wise")
                PracticesShelf { guideBack = null; tool = it }
            }
        }
        item(key = "tb-rituals") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverLabel("Rituals")
                RitualTrio(part) { tool = it }
            }
        }
        item(key = "tb-tools") { HavenGroupTitle("Tools") }
        item(key = "tb-main") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TileCard(Tile(R.drawable.ic_format_quote, "Words to stand on", "Affirmations") { tool = "affirm" }, Modifier.weight(1f))
                TileCard(Tile(R.drawable.ic_edit, "Unstuck", "When you can't start") { tool = "unstuck" }, Modifier.weight(1f))
            }
        }
        item(key = "tb-quick") {
            val n = remember(page, tool) { Worries.all(prefs).size }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverLabel("Quick tools")
                QuickToolsShelf(n) { tool = it }
            }
        }
        item(key = "tb-look") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverLabel("Slow looking")
                LookingShelf { tool = "look:$it" }
            }
        }
        item(key = "tb-keep") { HavenGroupTitle("Keep") }
        item(key = "tb-lifeline") { ToolRow(R.drawable.ic_volunteer_activism, "My lifeline", "A letter to yourself, kept thoughts, what helps") { tool = "lifeline" } }
        item(key = "tb-helps") { WhatHelpsCard() }
        // A person to talk to, by text first, always on the page.
        item(key = "tb-talk") { TalkCard() }
        item(key = "tb-note") {
            Text(
                "These are gentle companions, not a replacement for care from people who know you or from a professional.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    fun LazyListScope.aboutPage() {
        // The Play build is kept up to date by Google Play; it just shows its version.
        if (!BuildConfig.UPDATES) item(key = "a-version") {
            SettingsCard("Version") {
                Text("Quotes on Lock ${BuildConfig.VERSION_NAME}. Updates come through Google Play.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (BuildConfig.UPDATES) item(key = "a-update") {
            SettingsCard("App updates") {
                Text("You have build $currentBuild.", style = MaterialTheme.typography.bodyMedium)
                val release = latest
                updateStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }
                if (release != null && release.build > currentBuild) {
                    val notes = release.notes
                    if (notes.isNotEmpty()) Text(notes, style = MaterialTheme.typography.bodySmall)
                    // Said here, next to Install, where it matters (it used to sit on the welcome screen).
                    if (!Updater.canInstall(context)) Text(
                        "The first time, Android asks you to allow \"Install unknown apps\" for Quotes on Lock. " +
                            "That's normal for apps from GitHub: tap Allow, then come back.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                downloadProgress?.let { target ->
                    val shown by androidx.compose.animation.core.animateFloatAsState(target, Moves.enter(), label = "download")
                    LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth())
                }
                ButtonRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (release != null && release.build > currentBuild) {
                        Button(onClick = { installUpdate(release) }, enabled = !updateBusy) {
                            Text(if (downloaded != null) "Install" else "Download & install")
                        }
                    }
                    OutlinedButton(onClick = { checkForUpdate() }, enabled = !updateBusy) { Text("Check for updates") }
                }
                if (updateFailed) {
                    // The browser can often reach GitHub when the app can't (it may use its own secure DNS).
                    TextButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.APK_DOWNLOAD)))
                    }) { Text("Download in browser") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Check when the app opens")
                        Text(
                            "Each time you open the app it asks GitHub for a newer build and offers to install it. Android always asks you to confirm an install.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(modifier = Modifier.switchFor("Check when the app opens"), checked = updateCheck, onCheckedChange = {
                        updateCheck = it
                        prefs.updateCheck = it
                        Updater.schedule(context, it)
                    })
                }
            }
        }
        item(key = "a-backup") {
            SettingsCard("Backup & restore") {
                Text(
                    "${favorites.size} saved quote" + (if (favorites.size == 1) "" else "s") + ", ${custom.size} of your own quote" +
                        (if (custom.size == 1) "" else "s") + ", what you wrote in Haven, your reading places and your settings.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val day = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                        saveBackup.launch("quotes-on-lock-backup-$day.json")
                    }) { Text("Save backup file") }
                    OutlinedButton(onClick = { openBackup.launch(arrayOf("*/*")) }) { Text("Restore…") }
                }
                backupStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }
                Text(
                    "Saves one small file wherever you choose (Downloads, Drive…). Restoring only ever adds to what you've " +
                        "saved and written here, then asks before replacing settings.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (lastBackup > 0) {
                    Text(
                        "Last backup: " + android.text.format.DateUtils.getRelativeTimeSpanString(
                            lastBackup, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item(key = "a-news") {
            ToolRow(R.drawable.ic_sunny, "What's new", "The morning picture, Evey, the lake, and drawings") { news = true; welcome = true }
        }
        item(key = "a-privacy") {
            ToolRow(R.drawable.ic_lock, "Privacy", "What stays on your phone, and what each permission is for") { tool = "privacy" }
        }
        item(key = "a-feedback") {
            SettingsCard("Feedback") {
                Text("Found a typo in a quote, or have an idea?", style = MaterialTheme.typography.bodyMedium)
                ButtonRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        writeToUs(context)
                    }) { Text("Send feedback") }
                    TextButton(onClick = {
                        prefs.welcomeDone = false
                        welcome = true
                    }) { Text("Show the welcome") }
                }
            }
        }
        item(key = "a-intro") {
            SettingsCard("How the quotes are chosen") {
                Text(
                    "Public-domain authors are cut word for word from the editions listed below, mostly from " +
                        "Project Gutenberg and the Internet Archive. Lines marked \"(tr. Claude)\" are new, plain " +
                        "translations from the original language. Authors still in copyright appear as brief excerpts, " +
                        "never more than 300 characters, gathered from Goodreads and checked by hand. Each one comes " +
                        "with a comment written for this app: see About this line on the quote's page, or read a writer " +
                        "through under Discover, Essays, One writer. A cut that ends mid-sentence shows \u201c\u2026\u201d. " +
                        "They can be switched off together in Quotes and authors.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        item(key = "src-search") {
            OutlinedTextField(
                value = sourceQuery,
                onValueChange = { sourceQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search the sources (an author, a book, a translator)") },
            )
        }
        val q = sourceQuery.trim()
        sourceSections.forEachIndexed { si, (title, entries) ->
            val matching = if (q.isEmpty()) entries else entries.filter { it.second.contains(q, ignoreCase = true) }
            if (matching.isEmpty()) return@forEachIndexed
            val open = q.isNotEmpty() || title in openSources
            item(key = "src-h-$si") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(enabled = q.isEmpty(), onClickLabel = if (open) "Collapse" else "Expand") {
                            openSources = if (title in openSources) openSources - title else openSources + title
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text("${matching.size} " + if (matching.size == 1) "entry" else "entries", style = MaterialTheme.typography.bodySmall)
                    }
                    if (q.isEmpty()) Text(if (open) "▾" else "▸", style = MaterialTheme.typography.titleLarge)
                }
            }
            if (open) {
                items(matching.size, key = { "src-$si-$it" }) { i ->
                    val (kind, text) = matching[i]
                    Text(
                        text,
                        style = if (kind == 2) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
        }
    }

    rateTool?.let { t -> FeelNowDialog(t) { rateTool = null } }
    if (solaceScene) SolaceSceneSheet(
        everywhere = theme == AppTheme.HAVEN && !TimeOfDay.on.value,
        onEverywhere = { on ->
            useLook(if (on) AppTheme.HAVEN else ThemeGroups.recent(prefs).firstOrNull { it != AppTheme.HAVEN } ?: AppTheme.CLASSIC)
        },
    ) { solaceScene = false }

    // Each page opens at its top (About starts at the update card, not wherever the home screen was scrolled to).
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(page, discoverMore, solaceMore) { listState.scrollToItem(0) }
    // A new Appearance tab opens at its top, with the preview in view.
    LaunchedEffect(apTab) { if (page == Page.THEMES) listState.scrollToItem(0) }
    // Haven's lake: it settles while you stay, drifts toward the water inside a tool, keeps a light for each thing
    // finished today, rings where it is touched, and lifts a little as the page scrolls.
    val inHaven = page == Page.TOOLBOX
    LaunchedEffect(Unit) { HavenLake.load(prefs) }
    LaunchedEffect(inHaven) {
        if (!inHaven) { HavenLake.settle = 0f; return@LaunchedEffect }
        val began = android.os.SystemClock.uptimeMillis()
        while (true) {
            HavenLake.settle = ((android.os.SystemClock.uptimeMillis() - began) / 1000f / HavenLake.SETTLE_SECONDS).coerceIn(0f, 1f)
            if (HavenLake.settle >= 1f) break
            kotlinx.coroutines.delay(1000)
        }
    }
    val into by androidx.compose.animation.core.animateFloatAsState(
        if (tool != null && tool?.startsWith("ritual") != true) 1f else 0f,
        if (Moves.still.value) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "haven-into",
    )
    SideEffect { HavenLake.into = into }
    // Rest mode: left alone for a minute, Haven's cards fade and only the lake remains; one touch brings them back.
    val a11y = remember { context.getSystemService(android.view.accessibility.AccessibilityManager::class.java) }
    var touches by remember { mutableIntStateOf(0) }
    var resting by remember { mutableStateOf(false) }
    val cleared by Backdrop.cleared
    LaunchedEffect(onHaven, touches, cleared) {
        resting = false
        if (!onHaven || cleared || Moves.still.value || a11y?.isTouchExplorationEnabled == true) return@LaunchedEffect
        kotlinx.coroutines.delay(HavenLake.REST_AFTER_MS)
        resting = true
    }
    val rest by androidx.compose.animation.core.animateFloatAsState(
        if (resting && onHaven) 1f else 0f,
        androidx.compose.animation.core.tween(if (resting) 3500 else 600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "haven-rest",
    )
    // Evey rests on the lake's near bank whenever the cards are away: by themselves, or after a press and hold,
    // on Haven or, with the lake as the app's theme, on Today.
    val eveyHere = CalmScene.shown(theme, true).first == AppTheme.HAVEN && CalmScene.settings.collectAsState().value.evey
    val away by androidx.compose.animation.core.animateFloatAsState(
        if (cleared) 1f else 0f, androidx.compose.animation.core.tween(if (cleared) 1200 else 300), label = "haven-away",
    )
    LaunchedEffect(eveyHere, onHaven, onToday) {
        androidx.compose.runtime.snapshotFlow {
            // how much of the bank at the foot of Haven's page is in view; on Today it is always there, with the cards passing over it
            val info = listState.layoutInfo
            val foot = if (onHaven) info.visibleItemsInfo.firstOrNull { it.key == FOOT } else null
            val seen = if (onToday) 1f else foot?.let { ((info.viewportEndOffset - info.afterContentPadding - it.offset).toFloat() / it.size).coerceIn(0f, 1f) } ?: 0f
            seen to maxOf(rest, away)
        }.collect { (seen, clear) ->
            HavenLake.foot = if (seen > 0f) 1f - clear else 0f
            HavenLake.evey = if (eveyHere) maxOf(clear, ((seen - .35f) / .65f).coerceIn(0f, 1f)) else 0f
        }
    }
    val havenTouch = Modifier.pointerInput(onHaven) {
        if (!onHaven) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                // the first finger down: wakes Haven (and, while it rests, does nothing else), unless it is for Evey
                val down = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial).changes.firstOrNull { it.changedToDown() } ?: continue
                val wasResting = resting
                fun onEvey(at: androidx.compose.ui.geometry.Offset) = SketchArt.touch(AppTheme.HAVEN, at.x, at.y, size.width.toFloat(), size.height.toFloat())
                val petting = wasResting && onEvey(down.position)
                if (!petting) touches++
                if (wasResting) down.consume()
                // a short tap that nothing else took lands on the water
                var up: androidx.compose.ui.input.pointer.PointerInputChange? = null
                var moved = false
                try {
                    while (up == null) {
                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                        if (petting && c.pressed) onEvey(c.position)
                        if (!c.pressed) up = c
                    }
                } finally {
                    if (petting) SketchArt.untouch(AppTheme.HAVEN)
                }
                val u = up ?: continue
                if (!petting && !moved && (wasResting || !u.isConsumed) && u.uptimeMillis - down.uptimeMillis < 500 && !Moves.still.value) {
                    HavenLake.touch(u.position.x / size.width, u.position.y / size.height)
                }
            }
        }
    }
    // While Focus lies over it, a screen reader shouldn't find Today underneath.
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = Focus.page.floatValue }.then(havenTouch).then(if (focusing && onToday) Modifier.clearAndSetSemantics {} else Modifier)) {
    Scaffold(
        bottomBar = {
            if (page in TABS) Box(Modifier.graphicsLayer { alpha = 1f - 0.55f * rest }) {
                FloatingTabBar(
                    listOf(
                        TabItem(R.drawable.ic_today, "Today"),
                        TabItem(R.drawable.ic_explore, "Discover"),
                        TabItem(R.drawable.ic_favorite_border, "Yours"),
                        TabItem(R.drawable.ic_spa, "Haven"),
                    ),
                    selected = listOf(Page.HOME, Page.DISCOVER, Page.YOURS, Page.TOOLBOX).indexOf(page),
                ) { i -> listOf(Page.HOME, Page.DISCOVER, Page.YOURS, Page.TOOLBOX)[i].let { page = it; lastTab = it } }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            // The list runs under the floating tab bar and stops just clear of it.
            modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()).graphicsLayer { alpha = 1f - rest },
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + innerPadding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (page !in TABS) header()
            when (page) {
                Page.HOME -> homePage()
                Page.DISCOVER -> discoverPage()
                Page.YOURS -> yoursPage()
                Page.SETTINGS -> settingsPage()
                Page.QUOTES -> quotesPage()
                Page.THEMES -> themesPage()
                Page.SCHEDULE -> schedulePage()
                Page.FAVORITES -> favoritesPage()
                Page.MINE -> minePage()
                Page.TOOLBOX -> {
                    toolboxPage()
                    // The foot of the page is the lake's near bank: room for Evey, who is there when you reach it.
                    if (eveyHere) item(key = FOOT) { Spacer(Modifier.fillMaxWidth().height(FOOT_DP.dp)) }
                }
                Page.ABOUT -> aboutPage()
            }
        }
    }
    LaunchedEffect(page) { if (page != Page.HOME) { lookOpen = false; lookBefore = null } }
    if (page == Page.HOME) {
        LaunchedEffect(lookOpen) { if (lookOpen) { lookBefore = null; listState.animateScrollToItem(0) } }
        LookSheet(lookOpen, theme, prefs, { useLook(it) }, onEverything = {
            lookOpen = false; lastTab = page; appearanceFromTab = true
            if (prefs.raw.getInt("ap_tab", 0) == 3) prefs.raw.edit().putInt("ap_tab", 0).apply()
            page = Page.THEMES
        }) { lookOpen = false }
        lookBefore?.let { was ->
            var hearts by remember { mutableIntStateOf(0) }
            val loved = remember(hearts, theme) { theme in Looks.loved(prefs) }
            Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp, start = 16.dp, end = 16.dp)) {
                LookNotice(theme, loved, { Looks.love(prefs, theme, !loved); hearts++ }) { useLook(was); lookBefore = null }
            }
        }
    }
    }
    if (focusing && onToday) current?.let { q ->
        // An idea or a tale is too long for this page: begin with a quote instead.
        val first = remember { if (q.explained || q.isIdea) repo.wander(q) ?: q else q }
        FocusOverlay(
            theme, first, repo, prefs, fontFamilyOf(quoteFont),
            saved = { f -> favorites.any { it.text == f.text } },
            // (without the rating question, which has no place in here)
            onSave = { repo.toggleFavorite(it); refreshFavorites() },
            onTake = { takeFromFocus(it) },
            onGone = { focusing = false },
        )
    }
    // The All tools shortcut: glide down until Tools is in view, then settle on it.
    LaunchedEffect(havenToTools) {
        if (havenToTools == 0) return@LaunchedEffect
        repeat(12) {
            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "tb-tools" }?.let { listState.animateScrollToItem(it.index); return@LaunchedEffect }
            listState.animateScrollBy(listState.layoutInfo.viewportSize.height * 0.8f)
        }
    }
    // Its picture is painted while another tab is open, so Discover opens smoothly.
    val screen = androidx.compose.ui.platform.LocalView.current
    if (discoverSky) LaunchedEffect(page) {
        if (page != Page.HOME && page != Page.YOURS) return@LaunchedEffect
        kotlinx.coroutines.delay(1500)
        val w = screen.width.toFloat(); val h = screen.height.toFloat()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { SketchArt.prepare(AppTheme.LIBRARY, w, h) }
    }
    // While Discover scrolls, its stars dim behind the page.
    LaunchedEffect(page, discoverSky, discoverMore) {
        if (page != Page.DISCOVER || !discoverSky) { Backdrop.dusk.floatValue = 0f; return@LaunchedEffect }
        // "More to explore" is a page to read, without the open sky.
        if (discoverMore) { Backdrop.dusk.floatValue = 1f; return@LaunchedEffect }
        androidx.compose.runtime.snapshotFlow {
            val sky = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "d-sky" || it.key == "ds-sky" }
            // all there by the time the open sky under the search has gone
            val top = listState.layoutInfo.viewportStartOffset
            if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) 0f
            else if (sky == null) 1f else 1f - ((sky.offset + sky.size - top).toFloat() / (sky.size * 2f)).coerceIn(0f, 1f)
        }.collect { Backdrop.dusk.floatValue = it }
    }
    // While Haven scrolls, its lake lifts a little, more slowly than the cards.
    LaunchedEffect(page) {
        if (page != Page.TOOLBOX) { HavenLake.lift = 0f; Backdrop.mist.floatValue = 0f; Backdrop.bank.floatValue = 0f; return@LaunchedEffect }
        launch {
            androidx.compose.runtime.snapshotFlow {
                val info = listState.layoutInfo; val screen = info.viewportSize.height.coerceAtLeast(1)
                val gone = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else null
                val group = info.visibleItemsInfo.firstOrNull { it.key == "tb-practices" }?.offset
                val foot = info.visibleItemsInfo.firstOrNull { it.key == FOOT }
                // it rises as the first heading comes up the water, and is all there by the middle of the screen
                val up = if (group != null) (.86f - group.toFloat() / screen) / .3f else if (gone != null || info.visibleItemsInfo.any { it.key == "hv-sos" }) 0f else 1f
                up.coerceIn(0f, 1f) to (foot?.let { (info.viewportEndOffset - it.offset).toFloat() / (it.size + info.afterContentPadding) } ?: 0f).coerceIn(0f, 1f)
            }.collect { (up, bank) -> Backdrop.mist.floatValue = up; Backdrop.bank.floatValue = bank }
        }
        var top = -1
        androidx.compose.runtime.snapshotFlow { listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "hv-sos" }?.offset ?: Int.MIN_VALUE }.collect { o ->
            val screen = listState.layoutInfo.viewportSize.height.takeIf { it > 0 } ?: return@collect
            if (o == Int.MIN_VALUE) { if (listState.firstVisibleItemIndex > 3) HavenLake.lift = 90f; return@collect }
            if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) top = o
            if (top < 0) return@collect
            HavenLake.lift = ((top - o).coerceAtLeast(0) * 0.15f / (screen / MH)).coerceIn(0f, 90f)
        }
    }
}

/** Haven's last item, clear of cards, where the lake's bank and Evey show; Today leaves the same room under its quote. */
private const val FOOT = "hv-foot"
private const val FOOT_DP = 176

/** The open room under Discover's search, where the galaxy shows. */
private const val DISCOVER_SKY_DP = 146

/** The pages reachable from the home screen's tiles. */
private enum class Page(val title: String) {
    HOME("Today"),
    DISCOVER("Discover"),
    YOURS("Yours"),
    TOOLBOX("Haven"),
    SETTINGS("Settings"),
    QUOTES("Quotes and authors"),
    THEMES("Appearance"),
    SCHEDULE("Lock screen"),
    FAVORITES("Saved quotes"),
    MINE("My quotes"),
    ABOUT("About and backup"),
}

/** The four places along the bottom bar. */
private val TABS = setOf(Page.HOME, Page.DISCOVER, Page.YOURS, Page.TOOLBOX)

/** Where Back goes from [page]: settings pages to Settings, your things to Yours, Settings to the tab it was opened from. */
private fun parentOf(page: Page, lastTab: Page): Page = when (page) {
    Page.QUOTES, Page.THEMES, Page.SCHEDULE, Page.ABOUT -> Page.SETTINGS
    Page.FAVORITES, Page.MINE -> Page.YOURS
    Page.SETTINGS -> lastTab
    else -> Page.HOME
}

/** A section label on Discover. */
@Composable
private fun DiscoverLabel(text: String) = RoomLabel(text)

/** Where closed-test testers meet and leave feedback. */
internal const val TESTERS_GROUP = "https://groups.google.com/g/quotes-on-lock-testers"
