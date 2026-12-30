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

    fun said(lock: Boolean, home: Boolean) = when { lock && home -> "both screens"; lock -> "your lock screen"; else -> "your home screen" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PutOnPhoneSheet(quote: Quote, theme: AppTheme, prefs: QuotePrefs, cardOn: Boolean, onCardOff: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lock by rememberSaveable { mutableStateOf(true) }
    var home by rememberSaveable { mutableStateOf(false) }
    var words by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val (w, h) = remember { DailyPicture.screen(context.applicationContext) }
    val low = remember { DailyPicture.low(prefs) }
    val follows = remember { PutOnPhone.lockFollows(context) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Use as wallpaper", style = MaterialTheme.typography.headlineSmall)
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
            TextButton(onClick = { onDismiss(); openWallpaperPicker(context) }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Have it move, and change with each quote ›") }
        }
    }
}

/** One of the phone's screens, small, as it would look; a tap chooses it or leaves it out. */
@Composable
private fun Screen(name: String, on: Boolean, onChange: (Boolean) -> Unit, quote: Quote?, theme: AppTheme, prefs: QuotePrefs, w: Int, h: Int, spot: Float, face: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val shape = RoundedCornerShape(16.dp)
    val picture by produceState<Bitmap?>(null, quote, theme, spot) { value = withContext(Dispatchers.Default) { PutOnPhone.paint(context, quote, theme, prefs, w / 2, h / 2, spot) } }
    Column(Modifier.width(132.dp).toggleable(on, role = Role.Checkbox, onValueChange = onChange), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(w / h.toFloat().coerceAtLeast(1f)).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
                .border(if (on) 2.5.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape),
        ) {
            Box(Modifier.fillMaxSize().alpha(if (on) 1f else .45f).clearAndSetSemantics {}) {
                picture?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                face()
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
