package com.trinineba.quotesonlock

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Today's quote, in the picture it is on, as the phone's own wallpaper: on the lock screen, the home screen, or both.
 * It is a still picture, painted once (see [DailyPicture.render]); it stays until the person changes it.
 */
object PutOnPhone {
    /** On the home screen the words stand above the icons, which most phones keep in the lower part. */
    const val HOME_SPOT = .30f

    /** The picture as it is on Today just now: in Deep space, with the sight that is in view. */
    fun paint(context: Context, quote: Quote?, theme: AppTheme, prefs: QuotePrefs, w: Int, h: Int, spot: Float): Bitmap =
        DailyPicture.render(context, quote, theme, prefs, w, h, spot, inView = true)

    /** Puts it up. False if the phone wouldn't let it. Not on the main thread. */
    fun put(context: Context, quote: Quote, theme: AppTheme, lock: Boolean, home: Boolean, wordsAtHome: Boolean): Boolean {
        val app = context.applicationContext; val prefs = QuotePrefs(app)
        val onLock = !lock || DailyPicture.putNow(app, theme, quote)
        val atHome = !home || runCatching {
            val wm = WallpaperManager.getInstance(app)
            if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) return false
            val (w, h) = DailyPicture.screen(app)
            val b = paint(app, quote.takeIf { wordsAtHome }, theme, prefs, w, h, HOME_SPOT)
            try { wm.setBitmap(b, null, true, WallpaperManager.FLAG_SYSTEM) } finally { b.recycle() } != 0
        }.getOrDefault(false)
        return onLock && atHome
    }

    /** Whether the lock screen has no wallpaper of its own, so it shows whatever is put on the home screen. */
    fun lockFollows(context: Context): Boolean = runCatching { WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_LOCK) < 0 }.getOrDefault(false)

    /**
     * Readies the live wallpaper to show what is on Today and to move, on the home screen as well: some phones allow
     * it nowhere else. Whoever chose "Lock screen only" keeps that. The phone's own preview asks the rest.
     */
    fun readyToMove(prefs: QuotePrefs, theme: AppTheme) {
        if (prefs.lockTheme != null && prefs.lockTheme != theme) prefs.lockTheme = null
        if (theme.motionLabel == null) return
        if (!prefs.animateBackground) prefs.animateBackground = true
        if (prefs.raw.getString("wallpaper_motion", null) != "lock") prefs.wallpaperMotion = "all"
    }

    fun said(lock: Boolean, home: Boolean) = when { lock && home -> "both screens"; lock -> "your lock screen"; else -> "your home screen" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PutOnPhoneSheet(quote: Quote, theme: AppTheme, prefs: QuotePrefs, cardOn: Boolean, onCardOff: () -> Unit, onLive: () -> Unit = {}, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lock by rememberSaveable { mutableStateOf(true) }
    var home by rememberSaveable { mutableStateOf(false) }
    var words by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var moving by rememberSaveable { mutableStateOf(false) }
    var morning by remember { mutableStateOf(DailyPicture.on(prefs)) }
    val (w, h) = remember { DailyPicture.screen(context.applicationContext) }
    val low = remember { DailyPicture.low(prefs) }
    val follows = remember { PutOnPhone.lockFollows(context) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Use as wallpaper", style = MaterialTheme.typography.headlineSmall)
            // A picture that keeps still in the app can still change with the quote.
            val moves = theme.motionLabel != null
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .10f)).padding(4.dp)) {
                listOf(false to "Still picture", true to if (moves) "Moving" else "Changing").forEach { (live, label) ->
                    val chosen = moving == live
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (chosen) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .selectable(selected = chosen, role = Role.RadioButton) { moving = live }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, style = LocalTextStyle.current.copy(shadow = null), color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) }
                }
            }
            Text(
                if (!moving) "This quote, painted into the picture. It stays until you change it, and uses almost no battery." + (if (theme == AppTheme.RAIN) " For the street to follow the time of day, choose Moving." else "")
                else if (moves) "The picture moves, and the words change with each quote. It uses more battery than a still one" + (if (SkyPace.has(theme)) ", though it rests after a while." else ".") + (if (theme == AppTheme.RAIN) " The street's light follows the time of day." else "")
                else "The words change with each quote. This picture itself keeps still.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (moving) Moving(quote, theme, prefs, w, h, low, morning = morning, onMorningOff = {
                morning = false; scope.launch(Dispatchers.Default) { DailyPicture.turnOff(context) }
            }) { PutOnPhone.readyToMove(prefs, theme); onLive(); onDismiss(); openWallpaperPicker(context) } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
                    Screen("Lock screen", lock, { lock = it }, quote, theme, prefs, w, h, DailyPicture.spot(theme, low)) { LockFace(DailyPicture.darkInk(theme)) }
                    Screen("Home screen", home, { home = it }, quote.takeIf { words }, theme, prefs, w, h, PutOnPhone.HOME_SPOT) { HomeFace() }
                }
                if (home) Row(Modifier.fillMaxWidth().toggleable(words, role = Role.Switch) { words = it }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("The quote on the home screen too", style = MaterialTheme.typography.bodyLarge)
                        Text("Off leaves only the picture behind your apps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = words, onCheckedChange = null)
                }
                if (lock && cardOn) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("The quote card is on too, so your lock screen would show two lines.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = onCardOff) { Text("Turn the card off") }
                }
                Text(
                    "It takes the place of the wallpaper you have there. The app can't put that one back, so keep a copy if you'd miss it." +
                        if (lock && DailyPicture.on(prefs)) " Tomorrow's morning picture will follow it." else if (home && !lock && follows) " Your lock screen has no wallpaper of its own, so it will change too." else "",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    enabled = (lock || home) && !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    onClick = {
                        busy = true
                        scope.launch {
                            val done = withContext(Dispatchers.Default) { PutOnPhone.put(context, quote, theme, lock, home, words) }
                            withContext(Dispatchers.Main) { Toast.makeText(context, if (done) "Set on ${PutOnPhone.said(lock, home)}" else "This phone didn't let the app change the wallpaper.", Toast.LENGTH_LONG).show() }
                            busy = false
                            if (done) onDismiss()
                        }
                    },
                ) { Text(if (busy) "One moment…" else if (lock || home) "Set on ${PutOnPhone.said(lock, home)}" else "Choose a screen", style = LocalTextStyle.current.copy(shadow = null)) }
            }
        }
    }
}

/** The rest of the sheet for the live wallpaper: the phone itself asks where it goes, so there is nothing to tick here. */
@Composable
private fun Moving(quote: Quote, theme: AppTheme, prefs: QuotePrefs, w: Int, h: Int, low: Boolean, morning: Boolean, onMorningOff: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Screen(null, true, null, quote, theme, prefs, w, h, DailyPicture.spot(theme, low)) { LockFace(DailyPicture.darkInk(theme)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Your phone does the rest", style = MaterialTheme.typography.titleMedium)
            listOf(if (theme.motionLabel != null) "It opens a preview, already moving." else "It opens a preview.", "Tap its Set button.", "Choose \u201CHome and lock screens\u201D.").forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${i + 1}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(12.dp))
                    Text(step, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
    // Battery saver and the like hold every picture still until the person says otherwise.
    Motion.choices.collectAsState().value
    val hold = remember { Motion.check(context) }
    if (theme.motionLabel != null && !Motion.allowed(context)) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val why = when (hold) {
            Motion.Hold.BATTERY_SAVER -> "Battery saver is on, so the picture would keep still."
            Motion.Hold.ANIMATIONS_OFF -> "Animations are turned off on your phone, so the picture would keep still."
            else -> "The app keeps pictures still on this phone, because moving ones may run slowly."
        }
        Text(why, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = { Motion.choose(context, hold, "move") }) { Text("Let it move") }
    }
    if (morning) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Your morning picture is on. It is a still one, and would cover this.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onMorningOff) { Text("Turn it off") }
    }
    Text(
        "Some phones only allow this on the home screen. If yours does, use a still picture for the lock screen.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Open my phone's preview", style = LocalTextStyle.current.copy(shadow = null)) }
}

/** One of the phone's screens, small, as it would look; a tap chooses it or leaves it out. */
@Composable
private fun Screen(name: String?, on: Boolean, onChange: ((Boolean) -> Unit)?, quote: Quote?, theme: AppTheme, prefs: QuotePrefs, w: Int, h: Int, spot: Float, face: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val shape = RoundedCornerShape(16.dp)
    val picture by produceState<Bitmap?>(null, quote, theme, spot) { value = withContext(Dispatchers.Default) { PutOnPhone.paint(context, quote, theme, prefs, w / 2, h / 2, spot) } }
    Column(Modifier.width(132.dp).then(if (onChange != null) Modifier.toggleable(on, role = Role.Checkbox, onValueChange = onChange) else Modifier), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(w / h.toFloat().coerceAtLeast(1f)).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
                .border(if (on) 2.5.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape),
        ) {
            Box(Modifier.fillMaxSize().alpha(if (on) 1f else .45f).clearAndSetSemantics {}) {
                picture?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                face()
            }
        }
        if (name != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Checkbox(checked = on, onCheckedChange = null)
            Text(name, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun LockFace(dark: Boolean) {
    val ink = if (dark) Color(0xDD20242E) else Color(0xEEFFFFFF)
    Column(Modifier.fillMaxWidth().padding(top = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("9:41", color = ink, fontFamily = UiSans, fontSize = 30.sp, lineHeight = 32.sp)
        Text("Your clock", color = ink, fontFamily = UiSans, fontSize = 8.sp, lineHeight = 10.sp)
    }
}

@Composable
private fun HomeFace() {
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.weight(1f))
        repeat(3) { row ->
            if (row == 2) Spacer(Modifier.size(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { repeat(4) { Box(Modifier.size(19.dp).background(Color(0x66FFFFFF), RoundedCornerShape(6.dp))) } }
        }
    }
}
