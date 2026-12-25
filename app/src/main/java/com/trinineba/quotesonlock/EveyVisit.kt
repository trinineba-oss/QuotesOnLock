package com.trinineba.quotesonlock

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor

/** Evey's evening runs on the phone's own clock, so the card in Yours and her room show the same moment. */
private fun eveyNow(): Float = (SystemClock.elapsedRealtime() % 21_600_000L) / 1000f

/** The longest she sleeps on while somebody is with her, and how long one of her breaths takes (see [EveyScene]), in seconds. */
private const val NAP = 9f
private const val BREATH = 5.02655f

/** How much of her sleep has been skipped because somebody came to see her. */
private val eveyAhead = mutableFloatStateOf(0f)

/**
 * Seconds on Evey's clock, about 30 times a second. Her card keeps to what was chosen for moving pictures when the phone's
 * animations are off; on a [visit] she always moves, as she is what they came to see, and never naps for long.
 */
@Composable
private fun rememberEveyClock(visit: Boolean): State<Float> {
    val context = LocalContext.current; val choices by Motion.choices.collectAsState()
    val off = Moves.still.value
    val still = remember(off, choices, visit) { !visit && off && Motion.choice(context, Motion.Hold.ANIMATIONS_OFF) != "move" }
    if (visit) remember { eveyAhead.floatValue += SketchArt.eveySleepsFor(eveyNow() + eveyAhead.floatValue, 4f); true }
    val t = remember(still) { mutableFloatStateOf(if (still) 2f else eveyNow() + eveyAhead.floatValue) }
    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        val from = withFrameNanos { it }
        val base = eveyNow()
        var last = from; var looked = from
        while (true) withFrameNanos { now ->
            if (now - last < 32_000_000L) return@withFrameNanos
            last = now; t.floatValue = base + eveyAhead.floatValue + (now - from) / 1e9f
            // by whole breaths, so that nothing jumps
            if (visit && now - looked > 1_000_000_000L) { looked = now; eveyAhead.floatValue += BREATH * floor(SketchArt.eveySleepsFor(t.floatValue, NAP) / BREATH) }
        }
    }
    return t
}

/** In Yours: a small window onto her bed as it is now, what she is up to, and a way in. */
@Composable
internal fun EveyCard(onVisit: () -> Unit) {
    SketchArt.attach(LocalContext.current)
    val time = rememberEveyClock(visit = false)
    val doing by remember(time) { derivedStateOf { SketchArt.eveyDoing(time.value) } }
    SoftCard(Modifier.fillMaxWidth(), onClick = onVisit) {
        Box(Modifier.fillMaxWidth().height(240.dp).clipToBounds()) {
            Canvas(Modifier.fillMaxSize()) {
                // the whole scene at the card's width, moved up so that her bed fills the window
                val h = size.width * SH / SW
                drawIntoCanvas { c ->
                    c.save(); c.translate(0f, -h * BED_TOP)
                    SketchArt.draw(AppTheme.EVEY, c.nativeCanvas, size.width, h, time.value)
                    c.restore()
                }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Check in on Evey", style = MaterialTheme.typography.titleMedium)
                Text(doing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Visit ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** How far down her scene the card's window starts. */
private const val BED_TOP = 0.583f

/** Her room, with nothing in the way: watch her, or pet her. */
@Composable
internal fun EveyRoom(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    SketchArt.attach(LocalContext.current)
    DisposableEffect(Unit) { Backdrop.covered.value = true; onDispose { Backdrop.covered.value = false } }
    val time = rememberEveyClock(visit = true)
    val doing by remember(time) { derivedStateOf { SketchArt.eveyDoing(time.value) } }
    val pets = remember { mutableStateOf(false) }
    if (doing == "She likes that") LaunchedEffect(Unit) { pets.value = true }
    Box(Modifier.fillMaxSize().touchPicture(AppTheme.EVEY, true, open = { true })) {
        Canvas(Modifier.fillMaxSize()) { drawIntoCanvas { SketchArt.draw(AppTheme.EVEY, it.nativeCanvas, size.width, size.height, time.value) } }
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(
                Modifier.padding(16.dp).size(44.dp).clip(CircleShape).background(Color(0x991C140F)).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back", tint = Color(0xFFF6EFE4)) }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 28.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Crossfade(doing, animationSpec = tween(350), label = "doing") {
                    Text(it, color = Color(0xFFF6EFE4), fontFamily = BookSerif, fontSize = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Text(
                    "Stroke her head, or just sit with her", color = Color(0xFFCDBFAC), fontSize = 13.sp,
                    modifier = Modifier.alpha(if (pets.value) 0f else 1f),
                )
            }
        }
    }
}

/** While Today's page, or Haven's, is aside: how to bring it back, for a few seconds, and Back doing the same. */
@Composable
internal fun PageAside(theme: AppTheme) {
    BackHandler { Backdrop.cleared.value = false }
    var told by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(3500); told = true
        // on Haven there is no hurry: the lake stays until it is tapped
        if (CalmScene.active.value) return@LaunchedEffect
        // left alone for a while, the page comes back by itself
        var quiet = 0
        while (quiet < 30) { kotlinx.coroutines.delay(1000); quiet = if (SketchArt.engaged(theme)) 0 else quiet + 1 }
        Backdrop.cleared.value = false
    }
    val a by animateFloatAsState(if (told) 0f else 1f, tween(600), label = "told")
    Box(Modifier.fillMaxSize().systemBarsPadding().alpha(a), contentAlignment = Alignment.BottomCenter) {
        Text(
            if (theme == AppTheme.EVEY || (theme == AppTheme.HAVEN && HavenLake.evey > 0f)) "Tap away from Evey to bring the page back" else "Tap to bring the page back",
            color = Color(0xFFF6EFE4), fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 26.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xB31C140F)).padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}
