package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * The day's first look at Today opens with a short reveal: the quote's words come up one by one over the theme,
 * then the author, and it steps aside by itself. A tap anywhere skips it at once. It plays once a day, never when
 * the phone has animations turned off or is in battery saver, and can be turned off in Settings.
 */
object DailyReveal {
    /** How long the words take to come up, whatever the length: short lines go slower, long ones faster. */
    fun wordsMillis(words: Int): Long = (words * 110L).coerceIn(1200L, 2600L)

    fun due(context: Context, prefs: QuotePrefs, today: Long = LocalDate.now().toEpochDay()): Boolean =
        prefs.revealMode == "daily" && prefs.revealDay != today && allowed(context, prefs)

    /** Every quote on Today comes up word by word in its card. */
    fun everyQuote(context: Context, prefs: QuotePrefs): Boolean =
        prefs.revealMode == "every" && allowed(context, prefs)

    /** Held back in battery saver and with animations off, unless the person asked for it to play anyway. */
    fun allowed(context: Context, prefs: QuotePrefs): Boolean = prefs.revealAlways || Motion.check(context) == Motion.Hold.NONE

    /**
     * Compose slows its animations by the phone's animator scale, so with animations off a reveal would end at once.
     * The reveal is only played when allowed (above), so it always runs at its own pace.
     */
    val ownPace = object : androidx.compose.ui.MotionDurationScale { override val scaleFactor = 1f }

    fun played(prefs: QuotePrefs, today: Long = LocalDate.now().toEpochDay()) {
        prefs.revealDay = today
    }
}

@Composable
fun DailyRevealOverlay(quote: Quote, onDone: () -> Unit) {
    val words = remember(quote.text) { quote.shownText.split(' ') }
    val shown = remember { Animatable(0f) }
    val byline = remember { Animatable(0f) }
    val scrim = remember { Animatable(0f) }
    LaunchedEffect(quote.text) { kotlinx.coroutines.withContext(DailyReveal.ownPace) {
        launch { scrim.animateTo(1f, tween(400)) }
        delay(250)
        shown.animateTo(words.size.toFloat(), tween(DailyReveal.wordsMillis(words.size).toInt(), easing = LinearEasing))
        byline.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        delay(1400)
        onDone()
    } }
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = scrim.value }
                // The painted themes have a see-through background, so the veil uses the card colour.
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.97f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Skip", onClick = onDone),
        ) {
            TextButton(onClick = onDone, modifier = Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(8.dp)) { Text("Skip") }
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "TODAY",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 3.sp,
                    modifier = Modifier.graphicsLayer { alpha = (shown.value * 2f).coerceAtMost(1f) },
                )
                quote.title?.let { Text(it, style = MaterialTheme.typography.titleLarge, fontFamily = BookSerif, textAlign = TextAlign.Center) }
                // Every word is laid out from the start, so nothing shifts as they appear; each fades in turn.
                val color = MaterialTheme.colorScheme.onSurface
                Text(
                    buildAnnotatedString {
                        words.forEachIndexed { i, w ->
                            val a = (shown.value - i).coerceIn(0f, 1f)
                            withStyle(SpanStyle(color = color.copy(alpha = a))) { append(w) }
                            if (i < words.lastIndex) append(' ')
                        }
                    },
                    fontFamily = BookSerif,
                    fontSize = if (quote.text.length <= 120) 26.sp else 21.sp,
                    lineHeight = if (quote.text.length <= 120) 36.sp else 30.sp,
                    textAlign = TextAlign.Center,
                )
                quote.byline?.let {
                    Text(
                        "— $it",
                        fontFamily = BookSerif,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer { alpha = byline.value; translationY = (1f - byline.value) * 12f },
                    )
                }
            }
        }
    }
}

/**
 * The word-by-word reveal inside a card: [apply] fades the words of a text in one by one; [skip] shows it all at once.
 * The text is laid out whole from the start, so nothing moves as words appear.
 */
class WordReveal internal constructor(private val progress: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, private val scope: kotlinx.coroutines.CoroutineScope) {
    val running: Boolean get() = progress.value < 1f

    fun skip() { scope.launch { progress.snapTo(1f) } }

    /** [base] is the text's colour; words not yet shown are transparent, the one coming up partly drawn. */
    fun apply(text: androidx.compose.ui.text.AnnotatedString, base: androidx.compose.ui.graphics.Color): androidx.compose.ui.text.AnnotatedString {
        if (!running) return text
        val words = Regex("\\S+").findAll(text.text).toList()
        if (words.isEmpty()) return text
        val shown = progress.value * words.size
        return androidx.compose.ui.text.AnnotatedString.Builder(text).apply {
            words.forEachIndexed { i, w ->
                val a = (shown - i).coerceIn(0f, 1f)
                if (a < 1f) addStyle(SpanStyle(color = base.copy(alpha = base.alpha * a)), w.range.first, w.range.last + 1)
            }
        }.toAnnotatedString()
    }
}

/** A reveal that plays each time [key] changes, when [enabled]; otherwise everything shows at once. */
@Composable
fun rememberWordReveal(key: Any?, words: Int, enabled: Boolean): WordReveal {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(key, enabled) {
        if (!enabled || key == null) { progress.snapTo(1f); return@LaunchedEffect }
        progress.snapTo(0f)
        kotlinx.coroutines.withContext(DailyReveal.ownPace) {
            delay(150)
            progress.animateTo(1f, tween(DailyReveal.wordsMillis(words).toInt(), easing = LinearEasing))
        }
    }
    return remember(progress, scope) { WordReveal(progress, scope) }
}
