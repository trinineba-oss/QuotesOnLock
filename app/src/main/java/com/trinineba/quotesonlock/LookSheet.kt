package com.trinineba.quotesonlock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/** Favourite pictures, the moods they are sorted by, and a random one. */
object Looks {
    private const val LOVED = "loved_themes"
    const val ALL = "All"
    const val FAVOURITES = "Favourites"

    fun loved(prefs: QuotePrefs): List<AppTheme> =
        (prefs.raw.getString(LOVED, "") ?: "").split(',').mapNotNull { k -> AppTheme.entries.firstOrNull { it.key == k } }

    fun love(prefs: QuotePrefs, t: AppTheme, on: Boolean) {
        val list = loved(prefs).filter { it != t }
        prefs.raw.edit().putString(LOVED, (if (on) listOf(t) + list else list).joinToString(",") { it.key }).apply()
    }

    /** The pictures under [mood]: all of them, the favourites, or one of the groups. */
    fun of(mood: String, prefs: QuotePrefs): List<AppTheme> = when (mood) {
        ALL -> ThemeGroups.groups.flatMap { it.second }
        FAVOURITES -> loved(prefs)
        else -> ThemeGroups.groups.firstOrNull { it.first == mood }?.second ?: emptyList()
    }

    /** Any picture from [pool] but [now], and never a plain page by surprise; null when there is no other. */
    fun next(pool: List<AppTheme>, now: AppTheme, random: Random = Random): AppTheme? =
        pool.filter { it != now && it != AppTheme.CLASSIC && it != AppTheme.BLACK }.randomOrNull(random)
}

/** One control with two halves, on Today: choose a picture, or take the next one by surprise. */
@Composable
fun LookButton(onChoose: () -> Unit, onShuffle: () -> Unit) {
    Row(
        Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = .7f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(46.dp).height(44.dp).clickable(onClickLabel = "Choose a picture", role = Role.Button, onClick = onChoose), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_palette), contentDescription = "Choose a picture", tint = MaterialTheme.colorScheme.primary)
        }
        Box(Modifier.width(1.dp).height(20.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .3f)))
        Box(Modifier.width(46.dp).height(44.dp).clickable(onClickLabel = "Surprise me with another picture", role = Role.Button, onClick = onShuffle), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_shuffle), contentDescription = "Surprise me", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** After a surprise: what it is, a way back, and a heart to keep it by. Gone in a few seconds. */
@Composable
fun LookNotice(theme: AppTheme, loved: Boolean, onLove: () -> Unit, onBack: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 1f)) // the theme's own card colours let the page through
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = .7f), RoundedCornerShape(26.dp))
            .semantics { liveRegion = LiveRegionMode.Polite }.padding(start = 20.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(theme.label, fontFamily = BookSerif, fontSize = 19.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(6.dp))
        Heart(loved, onLove)
        TextButton(onClick = onBack) { Text("Go back") }
    }
}

@Composable
private fun Heart(on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(if (on) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
            contentDescription = if (on) "In your favourite pictures" else "Add to your favourite pictures",
            tint = if (on) Color(0xFFE0566B) else MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * The picture chooser on Today: it covers only the foot of the screen, so the picture behind changes, with your quote on
 * it, as you tap. The mood chosen is also what "Surprise me" picks from.
 */
@Composable
fun BoxScope.LookSheet(
    open: Boolean, theme: AppTheme, prefs: QuotePrefs, onPick: (AppTheme) -> Unit, onEverything: () -> Unit, onClose: () -> Unit,
) {
    AnimatedVisibility(
        open, Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(280)) { it } + fadeIn(tween(200)), exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(200)),
    ) {
        BackHandler { onClose() }
        var chosen by rememberSaveable { mutableStateOf(Looks.ALL) }
        var hearts by remember { mutableIntStateOf(0) }
        val loved = remember(hearts) { Looks.loved(prefs) }
        // with the last heart taken away, back to all of them
        val mood = if (chosen == Looks.FAVOURITES && loved.isEmpty()) Looks.ALL else chosen
        val shown = remember(mood, loved) { Looks.of(mood, prefs) }
        val row = rememberLazyListState((shown.indexOf(theme) - 1).coerceAtLeast(0))
        LaunchedEffect(mood) { row.scrollToItem((shown.indexOf(theme) - 1).coerceAtLeast(0)) }
        LaunchedEffect(theme) {
            val at = shown.indexOf(theme)
            if (at >= 0 && row.layoutInfo.visibleItemsInfo.none { it.index == at && it.offset >= 0 && it.offset + it.size <= row.layoutInfo.viewportEndOffset }) row.animateScrollToItem((at - 1).coerceAtLeast(0))
        }
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 1f)) // the theme's own card colours let the page through
                .pointerInput(Unit) { detectTapGestures { } } // a tap between the pictures is not for the page behind
                .navigationBarsPadding().padding(bottom = 14.dp),
        ) {
            // pulled down by its top, it closes
            Column(Modifier.fillMaxWidth().pointerInput(Unit) {
                var down = 0f
                detectVerticalDragGestures(onDragStart = { down = 0f }, onDragEnd = { if (down > 40.dp.toPx()) onClose() }) { _, y -> down += y }
            }) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).width(36.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .4f)))
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(theme.label, fontFamily = BookSerif, fontSize = 24.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Heart(theme in loved) { Looks.love(prefs, theme, theme !in loved); hearts++ }
                TextButton(onClick = onClose) { Text("Done") }
            }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf(Looks.ALL) + (if (loved.isEmpty()) emptyList() else listOf(Looks.FAVOURITES)) + ThemeGroups.groups.map { it.first }).forEach { m ->
                    FilterChip(selected = mood == m, onClick = { chosen = m }, label = { Text(m) })
                }
            }
            LazyRow(state = row, contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                itemsIndexed(shown, key = { _, t -> t.key }) { _, t -> Picture(t, t == theme, t in loved) { onPick(t) } }
            }
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { Looks.next(shown, theme)?.let(onPick) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Surprise me", style = MaterialTheme.typography.labelLarge.copy(shadow = null), textAlign = TextAlign.Center)
                }
                Alone(prefs, Modifier.weight(1f))
            }
            TextButton(onClick = onEverything, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Text, card and more") }
            }
        }
    }
}

/** One picture to tap: tall like the screen it will fill. */
@Composable
private fun Picture(t: AppTheme, on: Boolean, loved: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.width(78.dp).height(124.dp).clip(shape)
            .then(if (on) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .selectable(on, role = Role.RadioButton, onClick = onClick).semantics { contentDescription = t.label },
    ) {
        // these two have their subject low in the picture, where a crop from the middle would miss it
        val image = when (t) { AppTheme.HAVEN -> R.drawable.first_haven; AppTheme.EVEY -> R.drawable.first_evey; else -> themePicture(t) }
        val m = Modifier.fillMaxSize().padding(if (on) 5.dp else 0.dp).clip(RoundedCornerShape(if (on) 9.dp else 14.dp))
        if (image != null) Image(painterResource(image), null, m, contentScale = ContentScale.Crop, alignment = if (t == AppTheme.EVEY) Alignment.BottomCenter else Alignment.Center)
        else Box(m.background(if (t == AppTheme.BLACK) Brush.verticalGradient(listOf(Color.Black, Color.Black)) else Brush.verticalGradient(listOf(Color(0xFFE8E4F4), Color(0xFFCFD6EE)))))
        if (loved) Icon(painterResource(R.drawable.ic_favorite), null, Modifier.align(Alignment.TopEnd).padding(9.dp).size(14.dp), tint = Color.White)
    }
}

/** "By itself": the random theme setting, in reach. */
@Composable
private fun Alone(prefs: QuotePrefs, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    var how by remember { mutableStateOf(prefs.randomTheme) }
    Box(modifier) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 10.dp)) {
            Text("Auto-change: " + when (how) { "daily" -> "daily"; "open" -> "each visit"; else -> "off" }, textAlign = TextAlign.Center)
        }
        DropdownMenu(open, { open = false }) {
            listOf("off" to "Off: it stays until I change it", "daily" to "A new one each day", "open" to "A new one each time I open the app").forEach { (k, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    how = k; prefs.randomTheme = k; open = false
                    if (k == "daily") prefs.randomThemeDay = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                })
            }
        }
    }
}

/** How long the note after a surprise stays. */
const val LOOK_NOTICE_MS = 6000L
