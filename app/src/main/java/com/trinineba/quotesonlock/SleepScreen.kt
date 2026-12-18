package com.trinineba.quotesonlock

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** How the sleep screen fades: the clock goes first, the picture darkens to black, and the quote goes last. */
object SleepDim {
    /** The whole fade, from the picture to a black screen. */
    const val FADE_MS = 45_000L

    /** How dark the screen is at [p] (0 to 1 through the fade): fully black at 80%. */
    fun black(p: Float): Float = (p / 0.8f).coerceIn(0f, 1f)

    /** The clock and its line, gone by halfway. */
    fun clock(p: Float): Float = 1f - (p / 0.5f).coerceIn(0f, 1f)

    /** The quote, which stays until the end and is the last thing to go. */
    fun quote(p: Float): Float = 1f - ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
}

/**
 * A screen to fall asleep to: the theme's picture with the clock and the current quote, which over [SleepDim.FADE_MS]
 * darkens to pure black (no light to keep anyone awake, and on OLED screens black costs no battery). The quote fades
 * last. A tap brings it all back and starts the fade again. The screen stays on only while it fades.
 */
@Composable
fun SleepScreen(repo: QuoteRepository, onBack: () -> Unit) {
    HushUiSounds()
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val quote = remember { repo.current() }
    val sound by SoundPlayer.state.collectAsState()
    var wokeAt by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(wokeAt) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            if (now - wokeAt > SleepDim.FADE_MS) break
            delay(100)
        }
    }
    val p = ((now - wokeAt).toFloat() / SleepDim.FADE_MS).coerceIn(0f, 1f)
    val view = LocalView.current
    val fading = p < 1f
    DisposableEffect(fading) {
        view.keepScreenOn = fading
        onDispose { view.keepScreenOn = false }
    }
    val time = remember(now / 30_000) { android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date()) }
    val stops = if (sound.playing && sound.endsAt > 0) {
        "Sounds stop at " + android.text.format.DateFormat.getTimeFormat(context)
            .format(java.util.Date(System.currentTimeMillis() + (sound.endsAt - SystemClock.elapsedRealtime())))
    } else null
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    wokeAt = SystemClock.elapsedRealtime()
                    now = wokeAt
                }
            },
    ) {
        // The theme's own picture is behind this screen; it darkens to black.
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f + 0.75f * SleepDim.black(p))))
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.alpha(SleepDim.clock(p)), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(40.dp))
                Text(time, color = Color(0xFFF6EFE4), fontSize = 64.sp, fontWeight = FontWeight.Light)
                stops?.let { Text(it, color = Color(0xFFE3D6C4), fontSize = 14.sp) }
            }
            Spacer(Modifier.weight(1f))
            quote?.let { q ->
                Column(
                    Modifier
                        .alpha(SleepDim.quote(p))
                        .fillMaxWidth()
                        .background(Color(0x991C140F), RoundedCornerShape(18.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(q.text, color = Color(0xFFF6EFE4), fontFamily = BookSerif, fontStyle = FontStyle.Italic, fontSize = 18.sp, lineHeight = 26.sp)
                    q.author?.let { Text(it, color = Color(0xFFD9C9B2), fontSize = 13.sp) }
                }
            }
            Text(
                "Darkens to black for sleep · tap to see it again",
                color = Color(0xFFBFB4A6),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(SleepDim.clock(p)).padding(top = 16.dp),
            )
        }
    }
}
