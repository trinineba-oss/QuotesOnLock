package com.trinineba.quotesonlock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/*
 * On the first days, one small tip at a time on Today, and the way to this app's pages in the phone's own settings.
 * The help itself is in Help.kt.
 */

private val GuideGold = Color(0xFFF2D49A)

/** The first days' tips on Today: one at a time, each dismissed with ✕ or moved on with Next tip. */
object TodayTips {
    val all = listOf(
        "At the top: search, the palette to change the picture, the crossed arrows for a random one, and settings.",
        "Swipe the quote left for the next one, right to go back. Tap the words to open its page.",
        "Tap ♡ Save to keep a line in Yours, or ✳ More like this for lines that echo it.",
        "The small line at the top says whether quotes reach your lock screen. Tap it to turn them on, or to change how often.",
        "On a hard day, Haven is at the bottom right: breathing, calm sounds and gentle words.",
    )

    /** The tip to show now, or -1 once they're all seen or turned off. */
    fun current(prefs: QuotePrefs): Int =
        if (prefs.raw.getBoolean("tips_off", false)) -1 else prefs.raw.getInt("tip_index", 0).takeIf { it < all.size } ?: -1

    fun advance(prefs: QuotePrefs) = prefs.raw.edit().putInt("tip_index", prefs.raw.getInt("tip_index", 0) + 1).apply()

    fun turnOff(prefs: QuotePrefs) = prefs.raw.edit().putBoolean("tips_off", true).apply()
}

/** The tip card on Today. ✕ hides it until the app next opens (then the next tip shows). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayTipCard(prefs: QuotePrefs, onOpenGuide: () -> Unit) {
    var index by remember { mutableIntStateOf(TodayTips.current(prefs)) }
    var hidden by remember { mutableStateOf(false) }
    if (hidden || index < 0) return
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(GuideGold.copy(alpha = 0.22f), Color(0xFF2B4C8C).copy(alpha = 0.55f))))
            .border(1.dp, GuideGold.copy(alpha = 0.45f), shape)
            .padding(start = 14.dp, top = 10.dp, bottom = 6.dp, end = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = GuideGold, fontWeight = FontWeight.SemiBold)) { append("Tip ${index + 1} of ${TodayTips.all.size} · ") }
                    append(TodayTips.all[index])
                },
                style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f).padding(top = 2.dp),
            )
            Text(
                "✕", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp,
                modifier = Modifier.says("Close").clip(CircleShape).clickable(onClickLabel = "Dismiss this tip") { TodayTips.advance(prefs); hidden = true }.padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        // The buttons wrap onto a second line at large text sizes, so none is pushed off the card.
        FlowRow(verticalArrangement = Arrangement.Center) {
            if (index < TodayTips.all.size - 1) TextButton(onClick = { TodayTips.advance(prefs); index = TodayTips.current(prefs) }) { Text("Next tip", color = GuideGold) }
            TextButton(onClick = onOpenGuide) { Text("Open help ›", color = GuideGold) }
            TextButton(onClick = { TodayTips.turnOff(prefs); hidden = true }) { Text("Turn off tips", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp) }
        }
    }
}

/** Opens this app's pages in the phone's own settings. */
object PhoneSettings {
    fun notifications(context: android.content.Context) {
        val i = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        open(context, i)
    }

    fun app(context: android.content.Context) {
        open(context, android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName)))
    }

    private fun open(context: android.content.Context, intent: android.content.Intent) {
        runCatching { context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
}
