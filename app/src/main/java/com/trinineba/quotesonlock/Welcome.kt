package com.trinineba.quotesonlock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The colours of the welcome over the lake, by day and by night. */
private class Ink(val text: Color, val soft: Color, val panel: Color, val chosen: Color, val button: Color, val onButton: Color, val onText: Color)
private val DAY = Ink(Color(0xFF222C47), Color(0xFF3B4460), Color(0x8CFFFFFF), Color(0xF2FFFFFF), Color(0xFF26324F), Color(0xFFFFF7EA), Color.White)
private val NIGHT = Ink(Color(0xFFFFF9EF), Color(0xFFD3D8EA), Color(0x24FFFFFF), Color(0xE61F2B52), Color(0xFFE9BD73), Color(0xFF1B2138), Color(0xFF1B2138))

/** The pictures offered for the first line. */
internal val FIRST_PICTURES = listOf(AppTheme.HAVEN, AppTheme.EVEY, AppTheme.STARRY, AppTheme.LAVENDER, AppTheme.SNOW)

/**
 * The welcome, in five short screens: what this is, one question about them, their first line in a picture they choose, that
 * picture on their lock screen (or the card, or neither), and where to find it all again.
 */
@Composable
internal fun WelcomeFlow(
    prefs: QuotePrefs, all: List<Quote>, moving: Boolean, cardOn: Boolean, scope: CoroutineScope,
    onPicture: (AppTheme) -> Unit, onLine: (Quote) -> Unit, onCard: (Boolean) -> Unit, onDone: (showAround: Boolean) -> Unit,
    startStep: Int = 0,
) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(startStep) }
    var chosen by rememberSaveable { mutableStateOf(Wish.of(prefs).map { it.key }) }
    val wishes = remember(chosen) { Wish.entries.filter { it.key in chosen }.toSet() }
    // (While the collection is still being read, the words alone: nobody has got as far as this page yet.)
    val lines = remember(wishes, all) { Wish.firstLines(all, wishes).ifEmpty { Wish.ANYONE.map { Quote(it, null) } } }
    var lineAt by rememberSaveable { mutableIntStateOf(0) }
    val line = lines[lineAt.mod(lines.size)]
    var pictureKey by rememberSaveable { mutableStateOf(prefs.theme.takeIf { it in FIRST_PICTURES && prefs.welcomeDone }?.key ?: FIRST_PICTURES[0].key) }
    val picture = AppTheme.fromKey(pictureKey)
    var putting by remember { mutableStateOf(false) }
    val state by DailyPicture.state.collectAsState()
    // The picture is offered first, except to someone seeing the welcome again who already has the card.
    var daily by rememberSaveable { mutableStateOf(!cardOn || state == DailyPicture.State.ON) }
    val ink = if (HavenLake.dark()) NIGHT else DAY

    BackHandler(step in 1..3) { step-- }
    BackHandler(step == 4) { onDone(false) }
    // Evey is on the near bank of the lake behind the welcome
    DisposableEffect(Unit) { HavenLake.evey = 1f; onDispose { HavenLake.evey = 0f } }

    fun keep() { onPicture(picture); onLine(line) }
    fun put() {
        keep(); putting = daily; step = 4
        if (daily) {
            scope.launch {
                val there = withContext(Dispatchers.Default) { DailyPicture.turnOn(context, picture, line) }
                if (there && cardOn) onCard(false) // a card that was on stays, if the phone said no
                putting = false
            }
        } else {
            scope.launch { if (state == DailyPicture.State.ON) withContext(Dispatchers.Default) { DailyPicture.turnOff(context) }; onCard(true) }
        }
    }

    // (The picture themes' soft shadow belongs under pale words on a dark picture; here it only smudges dark ones.)
    androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow.None)) { Box(Modifier.fillMaxSize()) {
        if (step != 2) Box(Modifier.fillMaxSize().clearAndSetSemantics { }) { SketchBackground(AppTheme.HAVEN, moving) }
        when (step) {
            0 -> Arrive(ink) { step = 1 }
            1 -> Wishes(ink, wishes, { w -> chosen = if (w.key in chosen) chosen - w.key else chosen + w.key; lineAt = 0 }) { Wish.save(prefs, wishes); step = 2 }
            2 -> FirstLine(line, picture, prefs, { pictureKey = it.key }, { lineAt++ }) { step = 3 }
            3 -> OnTheLock(ink, line, picture, prefs, daily, { daily = it }, { put() }) { keep(); onDone(false) }
            else -> ItIsThere(
                ink,
                when {
                    putting -> Outcome.WAITING
                    daily -> if (state == DailyPicture.State.ON) Outcome.PICTURE else Outcome.REFUSED
                    else -> if (cardOn) Outcome.CARD else Outcome.NOT_ALLOWED
                },
                { onDone(true) },
            ) { onDone(false) }
        }
    } }
}

/** A page of the welcome: [content] scrolls if it must (small screens, large type), and the button stays at the foot. */
@Composable
private fun Page(ink: Ink, label: String, under: String? = null, onUnder: (() -> Unit)? = null, onClick: () -> Unit, content: @Composable ColumnScope.(tall: androidx.compose.ui.unit.Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        val tall = maxHeight
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) { content(tall) }
            Foot(ink, label, under, onUnder, onClick)
        }
    }
}

@Composable
private fun Foot(ink: Ink, label: String, under: String? = null, onUnder: (() -> Unit)? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(27.dp)).background(ink.button).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text(label, color = ink.onButton, fontFamily = UiSans, fontWeight = FontWeight.Medium, fontSize = 17.sp, textAlign = TextAlign.Center) }
        Box(
            Modifier.heightIn(min = 48.dp).then(if (onUnder != null) Modifier.clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onUnder).padding(horizontal = 20.dp) else Modifier),
            contentAlignment = Alignment.Center,
        ) { under?.let { Text(it, color = Color(0xFFF1F0F4), fontFamily = UiSans, fontSize = if (onUnder != null) 15.sp else 13.sp, textAlign = TextAlign.Center) } }
    }
}

/** A few large words over the sky, and a paragraph on the water. */
@Composable
private fun Said(ink: Ink, tall: androidx.compose.ui.unit.Dp, title: String, body: String) {
    Box(Modifier.heightIn(min = tall * .37f).padding(start = 28.dp, end = 20.dp, top = 40.dp, bottom = 16.dp)) {
        Text(title, color = ink.text, fontFamily = BookSerif, fontWeight = FontWeight.Medium, fontSize = 40.sp, lineHeight = 45.sp)
    }
    Text(body, color = ink.text, fontFamily = UiSans, fontSize = 17.sp, lineHeight = 26.sp, modifier = Modifier.padding(start = 28.dp, end = 44.dp, bottom = 16.dp))
}

/** One: the lake as it is now, and what this is. */
@Composable
private fun Arrive(ink: Ink, onNext: () -> Unit) {
    Page(ink, "Begin", "No account. No ads. No tracking.", onClick = onNext) { tall ->
        Said(ink, tall, "A line a day,\nsomewhere quiet.", "Good words, painted into a new picture each morning. A still lake for the hard days. And a dog called Evey.")
        Text(
            "What you save stays on your phone. Only reading aloud may go online, for the most natural voice. You can turn that off in Settings.",
            color = ink.text, fontFamily = UiSans, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 28.dp, end = 44.dp, top = 4.dp, bottom = 16.dp),
        )
    }
}

/** Two: one question, and it is about them. */
@Composable
private fun Wishes(ink: Ink, chosen: Set<Wish>, onToggle: (Wish) -> Unit, onNext: () -> Unit) {
    Page(ink, "Continue", onClick = onNext) {
        Column(Modifier.padding(horizontal = 24.dp).padding(top = 36.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("What would you like\nmore of?", color = ink.text, fontFamily = BookSerif, fontWeight = FontWeight.Medium, fontSize = 35.sp, lineHeight = 40.sp, modifier = Modifier.padding(start = 4.dp))
            Text("As many as you like. It shapes the lines you see.", color = ink.soft, fontFamily = UiSans, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
            Wish.entries.forEach { w ->
                val on = w in chosen
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(18.dp)).background(if (on) ink.chosen else ink.panel)
                        .then(if (on) Modifier.border(1.5.dp, ink.text, RoundedCornerShape(18.dp)) else Modifier)
                        .toggleable(on, role = Role.Checkbox) { onToggle(w) }.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(w.label, color = ink.text, fontFamily = BookSerif, fontWeight = FontWeight.Medium, fontSize = 22.sp, modifier = Modifier.weight(1f))
                    if (on) Box(Modifier.size(24.dp).clip(CircleShape).background(ink.text).clearAndSetSemantics { }, contentAlignment = Alignment.Center) { Text("✓", color = ink.onText, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** One picture is painted at a time, off the main thread. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val painting = Dispatchers.Default.limitedParallelism(1)

/** The five first pictures as [DailyPicture] paints them, small and without words, so there is something to see at once. */
@Composable
private fun Small(theme: AppTheme) {
    val id = when (theme) {
        AppTheme.HAVEN -> R.drawable.first_haven
        AppTheme.EVEY -> R.drawable.first_evey
        AppTheme.STARRY -> R.drawable.first_starry
        AppTheme.LAVENDER -> R.drawable.first_lavender
        AppTheme.SNOW -> R.drawable.first_snow
        else -> return
    }
    Image(painterResource(id), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

/** [theme]'s picture with [line] written on it at [spot]. Until it is painted, the picture without the words. */
@Composable
internal fun PictureOf(theme: AppTheme, line: Quote, prefs: QuotePrefs, w: Int, h: Int, spot: Float) {
    val painted = rememberPicture(theme, line, prefs, w, h, spot)
    val shown by androidx.compose.animation.core.animateFloatAsState(if (painted != null) 1f else 0f, androidx.compose.animation.core.tween(400), label = "painted")
    if (shown < 1f) Small(theme)
    painted?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayer { alpha = shown }, contentScale = ContentScale.Crop) }
}

@Composable
private fun rememberPicture(theme: AppTheme, line: Quote, prefs: QuotePrefs, w: Int, h: Int, spot: Float): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    // keyed, so one picture is never shown under another's name while the next is painted
    return key(theme, line, w, spot) {
        produceState<ImageBitmap?>(null) { value = withContext(painting) { DailyPicture.render(context, line, theme, prefs, w, h, spot).asImageBitmap() } }.value
    }
}

/** Three: a line chosen for them, in a picture they choose. What they see is what they will find on their lock screen. */
@Composable
private fun FirstLine(line: Quote, picture: AppTheme, prefs: QuotePrefs, onPicture: (AppTheme) -> Unit, onAnother: () -> Unit, onNext: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xFF141A30)).semantics { contentDescription = line.text + " " + line.author.orEmpty() }) {
        val (w, h) = LocalContext.current.applicationContext.let { remember { DailyPicture.screen(it) } }
        key(picture, line) { PictureOf(picture, line, prefs, w, h, .40f) }
        Box(Modifier.fillMaxWidth().height(170.dp).background(Brush.verticalGradient(listOf(Color(0x8C0A1024), Color.Transparent))))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(390.dp).background(Brush.verticalGradient(0f to Color.Transparent, .38f to Color(0xA60A1024), 1f to Color(0xE60A1024))))
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 520.dp).fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Text("Here is your first line", color = Color(0xFFFFF9EF), fontFamily = UiSans, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 28.dp))
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Choose a picture for it", color = Color(0xFFFFF9EF), fontFamily = UiSans, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onAnother).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                    Text("Another line", color = NIGHT.button, fontFamily = UiSans, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                }
            }
            Row(Modifier.padding(horizontal = 24.dp).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FIRST_PICTURES.forEach { t ->
                    val on = t == picture; val shape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier.weight(1f).height(104.dp).clip(shape).background(Color(0xFF1C2440)).then(if (on) Modifier.border(2.5.dp, NIGHT.button, shape) else Modifier)
                            .selectable(on, role = Role.RadioButton) { onPicture(t) }.semantics { contentDescription = t.label },
                    ) { Box(Modifier.fillMaxSize().padding(if (on) 2.5.dp else 0.dp).clip(shape)) { Small(t) } }
                }
            }
            Foot(NIGHT, "I like this one", onClick = onNext)
        }
    }
}

/** Four: the picture on their own phone, or the card, or neither. */
@Composable
private fun OnTheLock(ink: Ink, line: Quote, picture: AppTheme, prefs: QuotePrefs, daily: Boolean, onDaily: (Boolean) -> Unit, onSet: () -> Unit, onSkip: () -> Unit) {
    Page(ink, "Put it on my lock screen", "Not now", onSkip, onSet) { tall ->
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Wake up to it", color = ink.text, fontFamily = BookSerif, fontWeight = FontWeight.Medium, fontSize = 35.sp, lineHeight = 40.sp, textAlign = TextAlign.Center)
            LockPreview(line, picture, prefs, daily, (tall * .40f).coerceIn(230.dp, 380.dp))
            Choice(ink, "A new picture each morning", "It takes the place of your lock screen wallpaper. Keep a copy of that one if you'd miss it.", daily) { onDaily(true) }
            Spacer(Modifier.height(8.dp))
            Choice(ink, "Only a small card", "A quiet notification with a line that changes through the day, over the wallpaper you have now.", !daily) { onDaily(false) }
        }
    }
}

/** Their lock screen in small: today's picture, or the card on a plain wallpaper. */
@Composable
private fun LockPreview(line: Quote, picture: AppTheme, prefs: QuotePrefs, daily: Boolean, high: androidx.compose.ui.unit.Dp) {
    val outer = RoundedCornerShape(24.dp); val k = high / 366.dp
    val said = if (daily) "Your lock screen with the picture on it" else "Your lock screen with the card on it"
    Box(Modifier.padding(top = 12.dp, bottom = 14.dp).size(high * .47f, high).shadow(18.dp, outer).clip(outer).background(Color(0xFF05070F)).padding(4.dp).clearAndSetSemantics { contentDescription = said }) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFF43506F), Color(0xFF77809A))))) {
            val (w, h) = LocalContext.current.applicationContext.let { remember { DailyPicture.screen(it) } }
            if (daily) key(picture, line) { PictureOf(picture, line, prefs, w / 2, h / 2, DailyPicture.spot(picture, false)) }
            val c = if (daily && DailyPicture.darkInk(picture)) DAY.text else Color.White
            val now = remember { java.util.Date() }
            // drawn small, so it keeps its size whatever the phone's own type size is
            val plain = androidx.compose.ui.unit.Density(androidx.compose.ui.platform.LocalDensity.current.density * k, 1f)
            CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides plain) {
                Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(remember { java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(now).substringBefore(' ').substringBefore('\u202F') }, color = c, fontFamily = UiSans, fontWeight = FontWeight.Medium, fontSize = 34.sp, lineHeight = 36.sp)
                    Text(remember { java.text.SimpleDateFormat("EEEE", java.util.Locale.getDefault()).format(now) }, color = c, fontFamily = UiSans, fontSize = 9.sp, lineHeight = 11.sp)
                    if (!daily) Column(Modifier.padding(horizontal = 9.dp).padding(top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Color(0xF2F4F1F8)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text("“" + line.text.replace("\\n", "\n") + "”", color = DAY.text, fontFamily = BookSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 13.sp)
                        line.author?.let { Text(it.substringBefore(','), color = DAY.soft, fontFamily = UiSans, fontSize = 7.sp, lineHeight = 10.sp) }
                    }
                }
            }
        }
    }
}

/** How step four turned out. */
private enum class Outcome { WAITING, PICTURE, CARD, REFUSED, NOT_ALLOWED }

/** Five: it is done; where to look, and how to undo it. Or it isn't, and what to do about that. */
@Composable
private fun ItIsThere(ink: Ink, outcome: Outcome, onAround: () -> Unit, onNext: () -> Unit) {
    Page(ink, "Read today's line", "Show me around first", onAround, onNext) { tall ->
        val thanks = if (BuildConfig.TESTING) "\n\nYou're one of the first people to try this. Thank you." else ""
        when (outcome) {
            Outcome.WAITING -> Said(ink, tall, "One moment.", "Painting it onto your lock screen.")
            Outcome.PICTURE -> Said(ink, tall, "It's there.\nHave a look.", "Press the power button and wake your phone. A new picture comes each morning.\n\nChange it or turn it off any time in Settings.$thanks")
            Outcome.CARD -> Said(ink, tall, "It's there.\nHave a look.", "Press the power button and wake your phone. The line changes through the day.\n\nChoose how often, or turn it off, in Settings.$thanks")
            Outcome.REFUSED -> Said(ink, tall, "Your phone\nsaid no.", "It didn't let the app change the lock screen. The small card may work instead: turn it on in Settings.$thanks")
            Outcome.NOT_ALLOWED -> Said(ink, tall, "Not there yet.", "The card is a quiet notification, and your phone hasn't allowed it. You can turn it on any time in Settings.$thanks")
        }
    }
}

@Composable
private fun Choice(ink: Ink, title: String, about: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(if (on) ink.chosen else ink.panel).then(if (on) Modifier.border(1.5.dp, ink.button, shape) else Modifier)
            .selectable(on, role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(title, color = ink.text, fontFamily = UiSans, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        Text(about, color = ink.soft, fontFamily = UiSans, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}
