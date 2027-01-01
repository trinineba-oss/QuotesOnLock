package com.trinineba.quotesonlock

import android.app.Activity
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/*
 * Focus: one quote on a plain page in the theme's own colour, and a swipe to the next. No picture, no sound, no tab
 * bar, nothing counted. It lies over Today, and while it is open Today and the lock screen stay as they are; on leaving
 * they take the quote it ended on.
 *
 * It opens in one of two ways, both silent. The first time each day the picture gathers into a soft circle, takes one
 * breath, and the words come out of it; after that the words simply lift off the card and settle. Leaving plays the
 * second one backwards.
 */

/** How Focus opens. [seconds] is the length of its clock. */
internal enum class FocusOpening(val seconds: Float) {
    /** The words travel from the card to the page while the picture closes in behind them. */
    LIFT(2.4f),
    /** The picture gathers, breathes in and out, and the words come up as it goes. */
    BREATH(6.4f),
    /** A plain fade, in battery saver and with animations off. */
    PLAIN(0.3f),
}

internal object Focus {
    private const val BREATH_DAY = "focus_breath_day"
    private const val HINT = "focus_swiped"

    /** How much of Today is still there while Focus opens (1 to 0). */
    val page = mutableFloatStateOf(1f)

    /** The card's own words are hidden, because Focus is drawing them on their way. */
    val lifting = mutableStateOf(false)

    /** The quote Today was last given by Focus: already read, so it is not revealed word by word again. */
    @Volatile var brought: String? = null

    /** How far the picture has moved down, in pixels, to bring its best part to the middle. */
    val drift = mutableFloatStateOf(0f)

    /** The quote as it is laid out on Today's card. */
    class CardWords(val quote: String, val layout: TextLayoutResult, val at: Offset)

    private var layout: Pair<String, TextLayoutResult>? = null
    private var place: LayoutCoordinates? = null
    fun cardLaidOut(quote: String, l: TextLayoutResult) { layout = quote to l }
    fun cardPlaced(c: LayoutCoordinates) { place = c }
    fun card(quote: String): CardWords? {
        val (q, l) = layout ?: return null
        val c = place?.takeIf { it.isAttached } ?: return null
        return if (q == quote) CardWords(q, l, c.positionInRoot()) else null
    }

    /** The breath opens the first Focus of the day, the lift every other one. */
    fun opening(allowed: Boolean, lastBreath: Long, today: Long): FocusOpening = when {
        !allowed -> FocusOpening.PLAIN
        lastBreath != today -> FocusOpening.BREATH
        else -> FocusOpening.LIFT
    }

    /** Not in battery saver or with animations off. On an older phone it still plays: the picture behind is a still one there. */
    fun moves(context: Context, prefs: QuotePrefs): Boolean =
        prefs.revealAlways || Motion.check(context).let { it == Motion.Hold.NONE || it == Motion.Hold.OLDER_PHONE }

    fun openingNow(context: Context, prefs: QuotePrefs): FocusOpening {
        val today = java.time.LocalDate.now().toEpochDay()
        return opening(moves(context, prefs), prefs.raw.getLong(BREATH_DAY, -1L), today)
            .also { if (it == FocusOpening.BREATH) prefs.raw.edit().putLong(BREATH_DAY, today).apply() }
    }

    fun knowsSwipe(prefs: QuotePrefs) = prefs.raw.getBoolean(HINT, false)
    fun swiped(prefs: QuotePrefs) { if (!knowsSwipe(prefs)) prefs.raw.edit().putBoolean(HINT, true).apply() }

    /** 0 to 1 as [t] goes from [a] to [b], easing at both ends. */
    fun seg(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

    /** How much of Today is left, [p] seconds into [o]. */
    fun pageAt(o: FocusOpening, p: Float): Float = 1f - if (o == FocusOpening.PLAIN) seg(p, 0f, 0.3f) else seg(p, 0f, 0.7f)

    /** The author's line, [p] seconds into [o]. */
    fun bylineAt(o: FocusOpening, p: Float): Float = when (o) {
        FocusOpening.LIFT -> seg(p, 1.7f, 2.4f)
        FocusOpening.BREATH -> seg(p, 5.7f, 6.4f)
        FocusOpening.PLAIN -> seg(p, 0f, 0.3f)
    }

    /** The page, the words and the author's colour for [theme], or null for a theme without its own (Classic). */
    fun colours(theme: AppTheme): Triple<Color, Color, Color>? {
        val ground = theme.cardColor?.let { Color(it) } ?: return null
        val ink = theme.notificationText?.let { Color(it) } ?: return null
        return Triple(ground, ink, readable(theme.notificationAuthor?.let { Color(it) } ?: ink, ink, ground))
    }

    fun contrast(a: Color, b: Color): Float {
        val x = a.luminance() + 0.05f
        val y = b.luminance() + 0.05f
        return maxOf(x, y) / minOf(x, y)
    }

    /** [accent] moved toward [ink] only as far as it takes to be read on [ground] in small type. */
    private fun readable(accent: Color, ink: Color, ground: Color): Color {
        for (i in 0..10) lerp(accent, ink, i / 10f).let { if (contrast(it, ground) >= 4.5f) return it }
        return ink
    }
}

/** The quotes read in one sitting, so a swipe down goes back through them. Kept while the screen turns. */
internal object FocusWalk {
    private val read = mutableListOf<Quote>()
    private var at = 0
    val here: Quote? get() = read.getOrNull(at)
    val hasBack: Boolean get() = at > 0

    fun begin(q: Quote) { read.clear(); read += q; at = 0 }

    /** The quote after this one: read again if we had gone back, otherwise [fresh]. */
    fun forward(fresh: () -> Quote?): Quote? {
        if (at < read.lastIndex) return read[++at]
        val q = fresh() ?: return null
        read += q
        // an evening of reading need not be remembered whole
        if (read.size > 200) read.removeAt(0)
        at = read.lastIndex
        return q
    }

    fun back(): Quote? = if (at > 0) read[--at] else null
}

/** A word on its way: where it lands, where it was on the card (if it was) and how small it was there. */
private class FlyingWord(val whole: TextLayoutResult, val toX: Float, val toBase: Float, val fromX: Float?, val fromBase: Float, val sameLine: Boolean, val line: Int, val small: Float, val stays: Boolean = true)

private val SIZES = listOf(35, 30, 25, 21, 19, 17)

/**
 * Focus over Today, starting from [start]. [onSave] keeps or lets go of a quote; [onTake] is given the quote it ends on, if that is another than
 * [start], as it begins to close; [onGone] is called once it has closed.
 */
@Composable
internal fun FocusOverlay(theme: AppTheme, start: Quote, repo: QuoteRepository, prefs: QuotePrefs, family: FontFamily, saved: (Quote) -> Boolean, onSave: (Quote) -> Unit, onTake: (Quote) -> Unit, onGone: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = view.resources.displayMetrics.density
    var begun by rememberSaveable { mutableStateOf(false) }
    var hushed by rememberSaveable { mutableStateOf(false) }
    val resumed = remember { begun && FocusWalk.here != null }
    val opening = remember { if (resumed) FocusOpening.PLAIN else Focus.openingNow(context, prefs) }
    if (!resumed) remember { FocusWalk.begin(start); true }
    var quote by remember { mutableStateOf(FocusWalk.here ?: start) }
    // The clock of the opening. Leaving runs the lift's clock backwards, whichever way it opened.
    val clock = remember { Animatable(if (resumed) opening.seconds else 0f) }
    var way by remember { mutableStateOf(opening) }
    var open by remember { mutableStateOf(resumed) }
    var leaving by remember { mutableStateOf(false) }
    var home by remember { mutableStateOf(if (resumed) null else Focus.card(start.text)) }

    val own = remember(theme) { Focus.colours(theme) }
    val scheme = MaterialTheme.colorScheme
    val night = NightLight.on.value && NightLight.now(prefs)
    fun dim(c: Color) = if (night) Color(NightLight.VEIL).compositeOver(c) else c
    val ground = dim(own?.first ?: scheme.surface.copy(alpha = 1f))
    val ink = dim(own?.second ?: scheme.onSurface)
    val accent = dim(own?.third ?: scheme.primary)

    // The page as it will be: laid out from the start, so the words know where they are going.
    var laid by remember { mutableStateOf<Pair<String, TextLayoutResult>?>(null) }
    var laidAt by remember { mutableStateOf<Offset?>(null) }
    var spot by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val measurer = rememberTextMeasurer(cacheSize = 0)

    // Turning the page: how far the quote has moved, and how much of it shows.
    val shift = remember { Animatable(0f) }
    val shown = remember { Animatable(1f) }
    val scroll = remember(quote) { ScrollState(0) }
    var turning by remember { mutableStateOf(false) }
    var ahead by remember { mutableStateOf<Quote?>(null) }
    LaunchedEffect(quote) {
        ahead = null
        ahead = withContext(Dispatchers.IO) { runCatching { repo.wander(quote) }.getOrNull() }
    }

    val explore = remember { (context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager)?.isTouchExplorationEnabled == true }
    var taps by remember { mutableIntStateOf(0) }
    var controls by remember { mutableStateOf(false) }
    LaunchedEffect(taps, controls) { if (controls) { delay(3500); controls = false } }
    var knows by remember { mutableStateOf(Focus.knowsSwipe(prefs)) }

    val bars = remember(view) { (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) } }
    fun settle() {
        Focus.page.floatValue = 0f
        Focus.lifting.value = false
        Focus.drift.floatValue = 0f
        // nothing of the picture shows, so it need not be drawn
        Backdrop.covered.value = true
        bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars?.hide(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(Unit) {
        onDispose {
            Focus.page.floatValue = 1f
            Focus.lifting.value = false
            Focus.drift.floatValue = 0f
            Backdrop.covered.value = false
            bars?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(Unit) {
        QuoteVoice.stop()
        if (resumed) { settle(); return@LaunchedEffect }
        begun = true
        if (SoundPlayer.state.value.playing) { hushed = true; SoundPlayer.pause(context) }
        snapshotFlow { laid != null && laidAt != null }.first { it }
        if (opening == FocusOpening.LIFT && home != null) Focus.lifting.value = true
        withContext(DailyReveal.ownPace) {
            clock.animateTo(opening.seconds, tween((opening.seconds * 1000).toInt(), easing = LinearEasing)) { Focus.page.floatValue = Focus.pageAt(opening, value) }
        }
        if (!leaving) { settle(); open = true }
    }

    fun leave() {
        if (leaving) return
        leaving = true
        controls = false
        scope.launch {
            Backdrop.covered.value = false
            bars?.show(WindowInsetsCompat.Type.systemBars())
            shift.snapTo(0f); shown.snapTo(1f)
            // Today has the quote it ended on waiting, and its words go back to their places on the card.
            if (quote.text != start.text) { Focus.brought = quote.text; onTake(quote); home = null }
            // the quote may have been turned since it was last placed
            withFrameNanos { }
            if (home == null) for (n in 1..12) { home = Focus.card(quote.text); if (home != null) break; withFrameNanos { } }
            spot?.takeIf { it.isAttached }?.let { laidAt = it.positionInRoot() }
            val moves = Focus.moves(context, prefs)
            val time = when {
                // caught in the middle of the breath, it breathes back out to Today
                moves && !open && way == FocusOpening.BREATH -> 900
                moves -> {
                    if (way != FocusOpening.LIFT) { clock.snapTo(FocusOpening.LIFT.seconds); way = FocusOpening.LIFT }
                    Focus.lifting.value = home?.quote == quote.text
                    (clock.value / 1.5f * 1000).toInt().coerceAtLeast(1)
                }
                else -> { clock.snapTo(FocusOpening.PLAIN.seconds); way = FocusOpening.PLAIN; 300 }
            }
            open = false
            withContext(DailyReveal.ownPace) {
                clock.animateTo(0f, tween(time, easing = LinearEasing)) { Focus.page.floatValue = Focus.pageAt(way, value) }
            }
            if (hushed) { hushed = false; if (!SoundPlayer.state.value.playing) SoundPlayer.resume(context) }
            onGone()
        }
    }
    BackHandler { leave() }

    fun turn(next: Boolean) {
        if (turning || !open) return
        turning = true
        controls = false
        scope.launch {
            val to = if (next) FocusWalk.forward { ahead ?: runCatching { repo.wander(quote) }.getOrNull() } else FocusWalk.back()
            if (to == null) {
                launch { shown.animateTo(1f, Moves.enter()) }
                shift.animateTo(0f, Moves.enter())
            } else {
                if (next) { repo.wandered(to); Focus.swiped(prefs); knows = true }
                val out = if (next) -130f * density else 130f * density
                if (Moves.still.value) { shift.snapTo(0f); shown.snapTo(1f); quote = to } else {
                    launch { shown.animateTo(0f, tween(220)) }
                    shift.animateTo(out, tween(240, easing = Moves.ease))
                    shown.snapTo(0f)
                    quote = to
                    shift.snapTo(-out * 0.3f)
                    launch { shown.animateTo(1f, tween(480)) }
                    shift.animateTo(0f, tween(520, easing = Moves.ease))
                }
            }
            turning = false
        }
    }

    val turnNow by rememberUpdatedState(::turn)
    val scrollNow by rememberUpdatedState(scroll)
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(Unit) {
                detectTapGestures {
                    if (open) { taps++; controls = !controls } else if (!leaving) scope.launch {
                        // a tap skips the rest of the opening
                        clock.snapTo(way.seconds); settle(); open = true
                    }
                }
            }
            .pointerInput(Unit) {
                val tracker = VelocityTracker()
                var along = 0 // 0 undecided, 1 up and down, 2 sideways
                var moved = 0f
                var top = true
                var bottom = true
                detectDragGestures(
                    onDragStart = { tracker.resetTracking(); along = 0; moved = 0f; top = !scrollNow.canScrollBackward; bottom = !scrollNow.canScrollForward },
                    onDragCancel = { scope.launch { shift.animateTo(0f, Moves.enter()); shown.snapTo(1f) } },
                    onDragEnd = {
                        if (!open || turning) return@detectDragGestures
                        val v = tracker.calculateVelocity().let { if (along == 2) it.x else it.y }
                        val far = 40f * density
                        val flick = 350f * density
                        when {
                            moved < -far || moved < 0f && v < -flick -> turnNow(true)
                            (moved > far || moved > 0f && v > flick) && FocusWalk.hasBack -> turnNow(false)
                            else -> scope.launch { launch { shown.animateTo(1f, Moves.enter()) }; shift.animateTo(0f, Moves.enter()) }
                        }
                    },
                ) { change, by ->
                    change.consume()
                    if (!open || turning) return@detectDragGestures
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (along == 0) along = if (abs(by.x) > abs(by.y)) 2 else 1
                    val d = if (along == 2) by.x else by.y
                    // A long quote is read to its end first; the next swipe turns the page.
                    if (along == 1 && (d < 0 && !bottom || d > 0 && !top)) { scrollNow.dispatchRawDelta(-d); return@detectDragGestures }
                    moved += d
                    val give = if (moved > 0 && !FocusWalk.hasBack) 0.15f else 0.6f
                    scope.launch { shift.snapTo(moved * give); shown.snapTo(1f - (abs(moved * give) / (180f * density)).coerceIn(0f, 0.7f)) }
                }
            }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Next quote") { turn(true); true },
                    CustomAccessibilityAction("Previous quote") { turn(false); true },
                    CustomAccessibilityAction("Leave focus") { leave(); true },
                )
            },
    ) {
        val flying = remember(laid, laidAt, home, way, origin) {
            val l = laid?.takeIf { it.first == quote.text }?.second
            val at = laidAt
            if (l == null || at == null || way == FocusOpening.PLAIN) emptyList() else fly(measurer, l, at - origin, home?.takeIf { it.quote == quote.text }, origin)
        }
        Canvas(Modifier.fillMaxSize()) {
            if (open) { drawRect(ground); return@Canvas }
            val p = clock.value
            val mid = Offset(size.width / 2f, size.height / 2f - 24.dp.toPx())
            val far = size.height * 0.8f
            when (way) {
                FocusOpening.PLAIN -> drawRect(ground, alpha = Focus.seg(p, 0f, 0.3f))
                FocusOpening.LIFT -> iris(ground, mid, far * (1f - Focus.seg(p, 0.1f, 2f)), Focus.seg(p, 0f, 0.35f), 0f)
                FocusOpening.BREATH -> {
                    val small = 92.dp.toPx()
                    val r = far + (small - far) * Focus.seg(p, 0.3f, 2f) + 46.dp.toPx() * Focus.seg(p, 2.1f, 3.9f) - 40.dp.toPx() * Focus.seg(p, 4f, 6f)
                    val lift = mid.y - size.height * 0.285f
                    val k = Focus.seg(p, 1.5f, 2.7f)
                    val c = Offset(mid.x, mid.y - lift * (1f - k))
                    iris(ground, c, r, Focus.seg(p, 0f, 0.35f), Focus.seg(p, 4.1f, 5.7f))
                    val g = Focus.seg(p, 1.7f, 2.6f) * (1f - Focus.seg(p, 4.1f, 5.9f))
                    if (g > 0f) {
                        val soft = Brush.radialGradient(0f to accent.copy(alpha = 0.26f * g), 0.5f to accent.copy(alpha = 0.09f * g), 1f to accent.copy(alpha = 0f), center = c, radius = r * 1.5f)
                        // a light page is tinted by the glow, a dark one lit by it
                        drawCircle(soft, r * 1.5f, c, blendMode = if (ground.luminance() > 0.5f) BlendMode.SrcOver else BlendMode.Screen)
                    }
                }
            }
            flying.forEachIndexed { i, w -> word(w, i, flying.size, way, p, ink) }
        }
        // The picture follows its circle to the middle of the page.
        if (way == FocusOpening.BREATH && !open) LaunchedEffect(Unit) {
            snapshotFlow { clock.value }.collect { p ->
                val h = view.height.toFloat()
                Focus.drift.floatValue = (h * 0.215f - 24f * density) * Focus.seg(p, 1.5f, 2.7f)
            }
        }

        BoxWithConstraints(
            Modifier.fillMaxSize().graphicsLayer { translationY = shift.value; alpha = shown.value }
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            val by = TextStyle(color = accent, fontFamily = family, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
            val room = constraints.maxHeight - (210 * density).toInt()
            val wide = constraints.maxWidth - (68 * density).toInt()
            val style = remember(quote.text, room, wide, family, ink) { fit(measurer, quote.text, family, ink, wide, room) }
            Column(
                Modifier.padding(bottom = 48.dp).verticalScroll(scroll, enabled = false).fillMaxWidth().padding(horizontal = 34.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // While the words are on their way they are drawn above; here they only hold their places.
                Text(
                    quote.text, style = style,
                    onTextLayout = { laid = quote.text to it },
                    modifier = Modifier.onGloballyPositioned { spot = it; if (!open) laidAt = it.positionInRoot() }
                        .graphicsLayer { alpha = if (open) 1f else if (way == FocusOpening.PLAIN) Focus.seg(clock.value, 0f, 0.3f) else 0f },
                )
                quote.byline?.let { Text("— $it", style = by, modifier = Modifier.graphicsLayer { alpha = if (open) 1f else Focus.bylineAt(way, clock.value) }) }
            }
        }

        val hint by animateFloatAsState(if (open && !knows && !controls && !leaving && !scroll.canScrollForward) 0.75f else 0f, tween(500), label = "focus-hint")
        if (hint > 0f) Text(
            "Swipe up for the next one", style = MaterialTheme.typography.bodyMedium.copy(shadow = null), color = ink,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 56.dp).graphicsLayer { alpha = hint },
        )
        val on by animateFloatAsState(if (open && !leaving && (controls || explore)) 1f else 0f, tween(300), label = "focus-controls")
        if (on > 0f) Row(
            // a long quote runs under the buttons, so they stand on the page's own colour
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { alpha = on }
                .background(Brush.verticalGradient(0f to ground.copy(alpha = 0f), 0.3f to ground))
                .navigationBarsPadding().padding(top = 40.dp, bottom = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        ) {
            val kept = saved(quote)
            FocusButton(if (kept) R.drawable.ic_favorite else R.drawable.ic_favorite_border, if (kept) "Saved" else "Save", if (kept) Color(0xFFE0566B) else accent, ink) { taps++; onSave(quote) }
            FocusButton(R.drawable.ic_arrow_back, "Leave", accent, ink) { leave() }
        }
    }
}

@Composable
private fun FocusButton(icon: Int, label: String, tint: Color, ink: Color, onClick: () -> Unit) {
    Column(
        Modifier.size(width = 76.dp, height = 84.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(ink.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Text(label, style = MaterialTheme.typography.labelMedium.copy(shadow = null), color = ink, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
    }
}

/** The largest type [text] can be set in: short lines large, long ones smaller, and smaller still if it must to fit [room]. */
private fun fit(m: TextMeasurer, text: String, family: FontFamily, ink: Color, wide: Int, room: Int): TextStyle {
    val from = when { text.length <= 60 -> 0; text.length <= 120 -> 1; text.length <= 240 -> 2; else -> 3 }
    fun style(size: Int) = TextStyle(color = ink, fontFamily = family, fontSize = size.sp, lineHeight = (size * 1.38f).sp, textAlign = TextAlign.Center, lineBreak = LineBreak.Heading)
    // Verse keeps its own lines, if they can be kept whole in a size that is still easy to read.
    val lines = text.count { it == '\n' } + 1
    if (lines > 1) SIZES.drop(from).filter { it >= 19 }.firstOrNull { s -> m.measure(text, style(s), constraints = Constraints(maxWidth = wide.coerceAtLeast(1))).let { it.lineCount == lines && it.size.height <= room } }?.let { return style(it) }
    val size = SIZES.drop(from).firstOrNull { m.measure(text, style(it), constraints = Constraints(maxWidth = wide.coerceAtLeast(1))).size.height <= room } ?: SIZES.last()
    return style(size)
}

/** Each word of the page, where it lands and, if [home] is the same quote on the card, where it comes from. */
private fun fly(m: TextMeasurer, l: TextLayoutResult, at: Offset, home: Focus.CardWords?, origin: Offset): List<FlyingWord> {
    val text = l.layoutInput.text.text
    val style = l.layoutInput.style.copy(textAlign = TextAlign.Start, lineBreak = LineBreak.Simple)
    val small = if (home == null) 1f else home.layout.layoutInput.style.fontSize.value / l.layoutInput.style.fontSize.value
    // the card sets the quote inside quotation marks
    val lead = home?.layout?.layoutInput?.text?.text?.indexOf(text) ?: -1
    // which has no marks on the page: they fade where they stand
    val marks = if (home == null || lead < 0) emptyList() else {
        val whole = home.layout.layoutInput.text.text
        listOf(lead - 1, lead + text.length).filter { it in whole.indices && !whole[it].isWhitespace() }.map { i ->
            val x = home.at.x - origin.x + home.layout.getBoundingBox(i).left
            val base = home.at.y - origin.y + home.layout.getLineBaseline(home.layout.getLineForOffset(i))
            FlyingWord(m.measure(whole[i].toString(), style), x, base, x, base, sameLine = false, line = 0, small = small, stays = false)
        }
    }
    return Regex("\\S+").findAll(text).map { w ->
        val i = w.range.first
        val line = l.getLineForOffset(i)
        val from = home?.takeIf { lead >= 0 }
        val was = from?.layout?.getLineForOffset(lead + i) ?: 0
        FlyingWord(
            m.measure(w.value, style),
            toX = at.x + l.getBoundingBox(i).left, toBase = at.y + l.getLineBaseline(line),
            fromX = from?.let { it.at.x - origin.x + it.layout.getBoundingBox(lead + i).left },
            fromBase = from?.let { it.at.y - origin.y + it.layout.getLineBaseline(was) } ?: 0f,
            sameLine = was == line, line = was, small = small,
        )
    }.toList() + marks
}

private fun DrawScope.word(w: FlyingWord, i: Int, of: Int, way: FocusOpening, p: Float, ink: Color) {
    fun put(x: Float, base: Float, s: Float, a: Float) {
        if (a > 0f) withTransform({ translate(x, base); scale(s, s, Offset.Zero) }) { drawText(w.whole, color = ink, topLeft = Offset(0f, -w.whole.firstBaseline), alpha = a) }
    }
    if (!w.stays) {
        if (way == FocusOpening.LIFT) put(w.toX, w.toBase, w.small, 1f - Focus.seg(p, 0f, 0.5f))
        return
    }
    when (way) {
        FocusOpening.PLAIN -> Unit
        // They come up one after another, all within the same breath out however many there are.
        FocusOpening.BREATH -> {
            val each = minOf(0.16f, 1.3f / of)
            val u = Focus.seg(p, 4.1f + i * each, 4.9f + i * each)
            put(w.toX, w.toBase + 6.dp.toPx() * (1f - u), 1f, u)
        }
        FocusOpening.LIFT -> {
            val late = minOf(w.line * 0.08f, 0.4f)
            val u = Focus.seg(p, 0.25f + late, 1.6f + late)
            val x = w.fromX
            // Each line travels whole; a word that belongs to another line on the page fades out of one and into the other.
            if (x != null && w.sameLine) put(x + (w.toX - x) * u, w.fromBase + (w.toBase - w.fromBase) * u, w.small + (1f - w.small) * u, 1f)
            else {
                if (x != null) put(x, w.fromBase + (w.toBase - w.fromBase) * u * 0.3f, w.small, 1f - Focus.seg(p, 0.15f, 0.75f))
                put(w.toX, w.toBase, 1f, Focus.seg(p, 1.25f, 1.9f))
            }
        }
    }
}

/** The page's [ground] with a soft round opening of radius [r] at [c] onto the picture behind; [on] fades it in, [veil] fills the opening. */
private fun DrawScope.iris(ground: Color, c: Offset, r: Float, on: Float, veil: Float) {
    if (r <= 1f || veil >= 1f) { drawRect(ground); return }
    val stops = Array(10) { i ->
        if (i == 0) 0f to ground.copy(alpha = veil)
        else { val u = (i - 1) / 8f; (0.45f + 0.55f * u) to ground.copy(alpha = maxOf(veil, on * u * u * (3f - 2f * u))) }
    }
    drawRect(Brush.radialGradient(*stops, center = c, radius = r * 1.35f))
}
