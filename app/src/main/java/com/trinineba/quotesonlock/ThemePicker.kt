package com.trinineba.quotesonlock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** The themes grouped by mood, for the picker. A theme added later and not listed here appears under "More". */
object ThemeGroups {
    val groups: List<Pair<String, List<AppTheme>>> by lazy {
        val listed = listOf(
            "Night skies" to listOf(AppTheme.STARRY, AppTheme.AURORA, AppTheme.SPACE, AppTheme.LANTERNS, AppTheme.NIGHT_DRIVE, AppTheme.NIGHT_TRAIN, AppTheme.ORRERY),
            "Water" to listOf(AppTheme.WATER, AppTheme.RAIN, AppTheme.RAIN_NIGHT, AppTheme.NOOK, AppTheme.DROP, AppTheme.JELLY, AppTheme.SEA, AppTheme.LIGHTHOUSE, AppTheme.WHALE),
            "Nature" to listOf(AppTheme.BUTTERFLY, AppTheme.PINKFLIES, AppTheme.FIREFLIES, AppTheme.BAMBOO, AppTheme.BLOSSOM, AppTheme.MOUNTAINS, AppTheme.LEAVES),
            "Art & quiet" to listOf(AppTheme.CLOUDS, AppTheme.MELTING, AppTheme.L_KISS, AppTheme.ZEN, AppTheme.CANDLE, AppTheme.BOOK, AppTheme.VITRUVIAN, AppTheme.MORNING, AppTheme.CRANES),
            "Prints & drawings" to listOf(AppTheme.ONE_LINE, AppTheme.INK_WASH, AppTheme.WOODBLOCK, AppTheme.WOODCUT, AppTheme.ENGRAVING, AppTheme.CYANOTYPE, AppTheme.RISO, AppTheme.WIND, AppTheme.MANUSCRIPT),
            "Light & glow" to listOf(AppTheme.LIGHTBOX, AppTheme.GLASS, AppTheme.PUPPETS, AppTheme.NEON, AppTheme.DECO, AppTheme.SUNSET, AppTheme.FIREFLY_SHAPES, AppTheme.TERMINAL, AppTheme.L_BAR),
            "Motivation" to listOf(AppTheme.WORDS, AppTheme.AFFIRM, AppTheme.YOU_ARE, AppTheme.IRON_HOUR),
            "Yoga & stillness" to listOf(AppTheme.OM, AppTheme.CHAKRA, AppTheme.LOTUS, AppTheme.ASHRAM, AppTheme.YANTRA),
            "Literary" to listOf(AppTheme.LIBRARY, AppTheme.BOOKSHOP, AppTheme.ATTIC, AppTheme.STUDY, AppTheme.MOORS, AppTheme.SECRET_GARDEN, AppTheme.RABBIT_HOLE, AppTheme.WIZARD),
            "Caribbean" to listOf(AppTheme.PAPA_BOIS, AppTheme.LA_DIABLESSE, AppTheme.SOUCOUYANT, AppTheme.DIVALI),
            "Haven and Evey" to listOf(AppTheme.HAVEN, AppTheme.EVEY),
            "Plain" to listOf(AppTheme.CLASSIC, AppTheme.BLACK),
            "Painted" to listOf(AppTheme.P_TETONS, AppTheme.P_MAROON, AppTheme.P_BIGSUR, AppTheme.P_MONUMENT, AppTheme.P_LAKEDUSK, AppTheme.P_AUTUMN, AppTheme.P_SNOW, AppTheme.P_SUNFLOWERS, AppTheme.P_PLAINS),
            "Living paintings" to listOf(AppTheme.LAVENDER, AppTheme.SNOW, AppTheme.WAVES, AppTheme.L_BLOSSOM, AppTheme.L_LANTERNS, AppTheme.L_MEADOW, AppTheme.L_CANDLE, AppTheme.L_SPACE),
        )
        val rest = AppTheme.entries.filter { t -> listed.none { t in it.second } }
        (if (rest.isEmpty()) listed else listed + ("More" to rest)).filter { it.second.isNotEmpty() }
    }

    /** Light themes show dark text. */
    fun light(t: AppTheme): Boolean = t.isLight || t == AppTheme.CLASSIC

    /** Pictures bright, busy or framed behind a page's title, where it needs a soft shade of the theme's own card colour to be read. */
    private val BUSY_TOP = setOf(
        AppTheme.WATER, AppTheme.RAIN, AppTheme.CYANOTYPE, AppTheme.PUPPETS, AppTheme.ENGRAVING, AppTheme.MANUSCRIPT, AppTheme.RISO, AppTheme.WOODBLOCK,
        AppTheme.LIGHTBOX, AppTheme.RABBIT_HOLE, AppTheme.CLOUDS, AppTheme.BAMBOO, AppTheme.LEAVES, AppTheme.SEA, AppTheme.P_SUNFLOWERS,
        AppTheme.L_BLOSSOM, AppTheme.L_MEADOW, AppTheme.L_KISS, AppTheme.VITRUVIAN, AppTheme.LIBRARY,
    )

    /** Pale, quiet pictures, where half of it is enough. */
    private val PALE_TOP = setOf(
        AppTheme.WIND, AppTheme.EVEY, AppTheme.P_BIGSUR, AppTheme.P_LAKEDUSK, AppTheme.P_AUTUMN, AppTheme.P_PLAINS, AppTheme.CRANES, AppTheme.AFFIRM, AppTheme.YOU_ARE,
    )

    /** How much of the shade a picture needs behind the title (0 to 1). */
    fun topShade(t: AppTheme): Float = when (t) { in BUSY_TOP -> 1f; in PALE_TOP -> .5f; else -> 0f }

    /** The shade: strongest at the very top, gone before the picture's own middle, eased so no edge shows. */
    fun topShade(ground: Color): Brush = Brush.verticalGradient(
        0f to ground.copy(alpha = .62f), .3f to ground.copy(alpha = .52f), .55f to ground.copy(alpha = .3f), .8f to ground.copy(alpha = .09f), 1f to ground.copy(alpha = 0f),
    )

    fun moving(t: AppTheme): Boolean = t.motionLabel != null

    /** The last few app themes chosen, newest first, kept in prefs. */
    fun recent(prefs: QuotePrefs): List<AppTheme> =
        (prefs.raw.getString("recent_themes", "") ?: "").split(',').mapNotNull { k -> AppTheme.entries.firstOrNull { it.key == k } }

    /** A name for the picks row and three themes that suit the hour, leaving out [skip] (the current and recent ones). */
    fun forNow(hour: Int, skip: Collection<AppTheme>): Pair<String, List<AppTheme>> {
        val (name, list) = when (hour) {
            in 5..10 -> "This morning" to listOf(AppTheme.BLOSSOM, AppTheme.MOUNTAINS, AppTheme.SECRET_GARDEN, AppTheme.INK_WASH, AppTheme.P_SUNFLOWERS, AppTheme.MORNING, AppTheme.IRON_HOUR)
            in 11..16 -> "This afternoon" to listOf(AppTheme.WATER, AppTheme.BUTTERFLY, AppTheme.CYANOTYPE, AppTheme.ONE_LINE, AppTheme.P_BIGSUR)
            in 17..20 -> "This evening" to listOf(AppTheme.BOOKSHOP, AppTheme.CANDLE, AppTheme.LANTERNS, AppTheme.ATTIC, AppTheme.SUNSET)
            else -> "Tonight" to listOf(AppTheme.EVEY, AppTheme.NIGHT_DRIVE, AppTheme.ZEN, AppTheme.NOOK, AppTheme.RAIN_NIGHT, AppTheme.STARRY)
        }
        return name to list.filter { it !in skip }.take(3)
    }

    /** The group a theme sits in, for the preview. */
    fun groupOf(t: AppTheme): String? = groups.firstOrNull { t in it.second }?.first

    fun remember(prefs: QuotePrefs, t: AppTheme) {
        val list = (listOf(t) + recent(prefs).filter { it != t }).take(3)
        prefs.raw.edit().putString("recent_themes", list.joinToString(",") { it.key }).apply()
    }
}

/** Haven's lake, offered for the whole app: a wide picture with its name and what it does. */
@Composable
private fun LakeCard(selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.fillMaxWidth().height(116.dp * grown()).clip(shape)
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = "See ${AppTheme.HAVEN.label}", onClick = onClick),
    ) {
        Image(painterResource(R.drawable.haven_frame), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9081024)))).padding(start = 14.dp, end = 14.dp, top = 26.dp, bottom = 10.dp),
        ) {
            Text(if (selected) "Haven's lake is your theme" else "Haven's lake, all through the app", fontFamily = BookSerif, fontSize = 18.sp, color = Color.White)
            Text("Dawn, day and moonlight, with Evey on the bank", style = MaterialTheme.typography.bodySmall.copy(shadow = null), color = Color(0xFFE6E2F0))
        }
    }
}

/** One theme as a tile: its picture, a sample quote in its own colours, and its name. [option] null means "same as the app". */
@Composable
private fun ThemeTile(option: AppTheme?, selected: Boolean, sameAs: AppTheme?, modifier: Modifier, height: androidx.compose.ui.unit.Dp = 96.dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val shown = option ?: sameAs
    val light = shown?.let { ThemeGroups.light(it) } ?: false
    Box(
        modifier.height(height).clip(shape)
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = "Use ${option?.label ?: "the same theme as the app"}", onClick = onClick),
    ) {
        val image = shown?.let { themePicture(it) }
        if (image != null) {
            Image(painterResource(image), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE8E4F4), Color(0xFFCFD6EE)))))
        }
        if (option == null) Box(Modifier.fillMaxSize().background(Color(0x66000000)))
        // The picture speaks for itself; only "same as the app" needs words on it.
        if (option == null) Text(
            "Same as\nthe app",
            fontFamily = BookSerif, fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center,
            color = Color.White,
            modifier = Modifier.align(Alignment.Center).padding(bottom = 14.dp),
        )
        Text(
            option?.shortLabel ?: (sameAs?.shortLabel ?: "Same"),
            style = MaterialTheme.typography.labelSmall.copy(shadow = null, letterSpacing = 0.sp),
            color = if (option != null && light) Color(0xFF2E2012) else Color.White,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(if (option != null && light) Color(0x88FFFFFF) else Color(0x99000000)).padding(vertical = 4.dp),
        )
    }
}

@Composable
private fun TileRows(items: List<AppTheme?>, selected: AppTheme?, sameAs: AppTheme?, onPick: (AppTheme?) -> Unit) {
    items.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { t -> ThemeTile(t, selected == t, sameAs, Modifier.weight(1f)) { onPick(t) } }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** One group as a row swiped sideways, opening scrolled to the chosen theme if it is in the row. */
@Composable
private fun TileStrip(items: List<AppTheme?>, selected: AppTheme?, sameAs: AppTheme?, onPick: (AppTheme?) -> Unit) {
    val at = items.indexOf(selected).coerceAtLeast(0)
    val state = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (at - 1).coerceAtLeast(0))
    androidx.compose.foundation.lazy.LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items.size) { i ->
            val t = items[i]
            ThemeTile(t, selected == t, sameAs, Modifier.width(112.dp), height = 80.dp) { onPick(t) }
        }
    }
}

/** A group's name, with how many themes it holds when they run off the side. */
@Composable
private fun GroupLabel(name: String, count: Int, rows: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        if (rows && count > 3) Text("$count ›", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A folded group: three small pictures, its name and count, and a chevron. The whole row is the touch target. */
@Composable
private fun GroupRow(name: String, themes: List<AppTheme>, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = if (open) "Fold $name" else "Open $name", onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(64.dp).height(44.dp)) {
            themes.take(3).forEachIndexed { i, t ->
                val pic = themePicture(t)
                Box(
                    Modifier.padding(start = (i * 14).dp).width(30.dp).height(44.dp).clip(RoundedCornerShape(7.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(7.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFE8E4F4), Color(0xFFCFD6EE)))),
                ) { if (pic != null) Image(painterResource(pic), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            }
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(if (themes.size == 1) "1 picture" else "${themes.size} pictures", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(if (open) "⌃" else "›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
    }
}

/**
 * A theme seen whole before it is chosen: its picture full screen with a sample quote, its name and group, one bright
 * button to try it on the lock screen for a few minutes ([onTryOn], when given) and a quiet one to use it now.
 */
@Composable
private fun ThemePreview(t: AppTheme, onTryOn: (() -> Unit)?, onUse: () -> Unit, onClose: () -> Unit) {
    FullScreenDialog(onDismissRequest = onClose) { bars ->
        // Clear of the status bar and the phone's own buttons or gesture bar: the picture takes what height is left.
        Column(
            Modifier.fillMaxSize().background(Color(0xFF0C0E1C)).padding(bars),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val pic = themePicture(t)
            Box(Modifier.fillMaxWidth().padding(top = 10.dp, end = 14.dp), contentAlignment = Alignment.CenterEnd) {
                Box(
                    Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color(0x66000000)).clickable(onClickLabel = "Close", onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { Text("✕", modifier = Modifier.says("Close"), color = Color.White, fontSize = 16.sp) }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth(0.62f).padding(top = 4.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFE8E4F4), Color(0xFFCFD6EE)))),
            ) {
                if (pic != null) Image(painterResource(pic), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Column(
                    Modifier.align(Alignment.Center).padding(14.dp).clip(RoundedCornerShape(14.dp))
                        .background(Color(0xB0140E1A)).padding(12.dp),
                ) {
                    Text("“Adopt the pace of nature: her secret is patience.”", fontFamily = BookSerif, fontSize = 14.sp, lineHeight = 19.sp, color = Color.White)
                    Text("Ralph Waldo Emerson", fontSize = 11.sp, color = Color(0xFFE8D8B0), modifier = Modifier.padding(top = 6.dp))
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(t.label, fontFamily = BookSerif, fontSize = 24.sp, color = Color.White)
                Text(
                    listOfNotNull(ThemeGroups.groupOf(t), if (ThemeGroups.moving(t)) "moves gently" else "still", if (ThemeGroups.light(t)) "light" else null).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFFD8D0E0),
                )
                if (onTryOn != null) {
                    Button(onClick = onTryOn, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text("Try it on my lock screen · ${LockTryOn.MINUTES} min")
                    }
                    androidx.compose.material3.OutlinedButton(onClick = onUse, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text("Use it now", color = Color.White)
                    }
                } else {
                    Button(onClick = onUse, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Use it now") }
                }
            }
        }
    }
}

/**
 * The theme picker: filters (all, light, dark, moving, still), the themes grouped by mood with a sample quote on each,
 * recently used ones first, and an undo after each change. With [allowSame] (lock screen, widget) the first choice is
 * "same as the app", which is [selected] null. [appTheme] is what "same as the app" currently means.
 */
@Composable
fun ThemePicker(
    selected: AppTheme?,
    appTheme: AppTheme,
    recent: List<AppTheme>,
    allowSame: Boolean,
    /** Each group as one row swiped sideways (Appearance), instead of a grid. */
    rows: Boolean = false,
    /**
     * The app's own picker: a few picks for the hour first, the groups folded until opened, and each theme seen whole
     * before it is chosen, with [onTryOn] to put it on the lock screen for a few minutes.
     */
    guided: Boolean = false,
    onTryOn: ((AppTheme) -> Unit)? = null,
    onPick: (AppTheme?) -> Unit,
) {
    var previewing by remember { mutableStateOf<AppTheme?>(null) }
    var openGroups by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    var undo by remember { mutableStateOf<Pair<AppTheme?, String>?>(null) }
    LaunchedEffect(undo) { if (undo != null) { delay(6000); undo = null } }
    fun pick(t: AppTheme?) {
        if (t == selected) return
        undo = selected to (t?.label ?: "the same theme as the app")
        onPick(t)
    }
    // In the guided picker a tap opens the preview; choosing happens there.
    fun tap(t: AppTheme?) { if (guided && t != null) previewing = t else pick(t) }
    previewing?.let { t ->
        ThemePreview(
            t,
            onTryOn = onTryOn?.let { f -> { f(t); previewing = null } },
            onUse = { pick(t); previewing = null },
            onClose = { previewing = null },
        )
    }
    val keep: (AppTheme) -> Boolean = { t ->
        when (filter) {
            "light" -> ThemeGroups.light(t)
            "dark" -> !ThemeGroups.light(t)
            "moving" -> ThemeGroups.moving(t)
            "still" -> !ThemeGroups.moving(t)
            else -> true
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        undo?.let { (before, now) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.inverseSurface).padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Now using $now", color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { onPick(before); undo = null }) { Text("Undo", color = MaterialTheme.colorScheme.inversePrimary) }
            }
        }
        val tiles: @Composable (List<AppTheme?>) -> Unit = { list -> if (rows) TileStrip(list, selected, appTheme, ::tap) else TileRows(list, selected, appTheme, ::tap) }
        if (allowSame) TileRows(listOf(null), selected, appTheme, ::pick)
        if (guided && filter == "all") LakeCard(selected == AppTheme.HAVEN) { tap(AppTheme.HAVEN) }
        val recentShown = recent.filter(keep).take(3)
        if (guided && filter == "all") {
            val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
            val (name, picks) = remember(selected, recentShown) { ThemeGroups.forNow(hour, recentShown + listOfNotNull(selected)) }
            if (picks.isNotEmpty()) {
                GroupLabel(name, picks.size, false)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    picks.forEach { t -> ThemeTile(t, selected == t, appTheme, Modifier.weight(1f), height = 132.dp) { tap(t) } }
                    repeat(3 - picks.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (!allowSame && recentShown.isNotEmpty() && filter == "all") {
            GroupLabel(if (guided) "Your last three" else "Recently used", recentShown.size, rows)
            if (guided) TileRows(recentShown, selected, appTheme, ::tap) else tiles(recentShown)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("all" to "All", "light" to "Light", "dark" to "Dark", "moving" to "Moving", "still" to "Still").forEach { (k, label) ->
                FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(label) })
            }
        }
        if (guided && filter == "all") GroupLabel("All ${AppTheme.entries.size} themes", 0, false)
        if (guided && filter == "all") {
            // Two groups side by side (one, where the phone is narrow for its type size); the one you open shows its themes right under it.
            val across = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale < 380) 1 else 2
            ThemeGroups.groups.chunked(across).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    pair.forEach { (name, themes) ->
                        Box(Modifier.weight(1f)) { GroupRow(name, themes, name == openGroups) { openGroups = if (openGroups == name) "" else name } }
                    }
                    if (pair.size < across) Spacer(Modifier.weight(1f))
                }
                pair.firstOrNull { it.first == openGroups }?.let { TileRows(it.second, selected, appTheme, ::tap) }
            }
        } else ThemeGroups.groups.forEach { (name, themes) ->
            val shown = themes.filter(keep)
            if (shown.isNotEmpty()) {
                if (guided && filter == "all") {
                    // Folded until opened, so the page shows a dozen rows instead of every theme at once.
                    val open = name in openGroups.split('|')
                    GroupRow(name, shown, open) {
                        val set = openGroups.split('|').filter { it.isNotEmpty() }.toMutableSet()
                        if (!set.add(name)) set.remove(name)
                        openGroups = set.joinToString("|")
                    }
                    if (open) TileRows(shown, selected, appTheme, ::tap)
                } else {
                    GroupLabel(name, shown.size, rows)
                    tiles(shown)
                }
            }
        }
    }
}

/** A line for the lock screen or widget: what it uses now; tapping opens the same picker below it. */
@Composable
fun ThemePlaceRow(title: String, current: AppTheme?, appTheme: AppTheme, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
            .clickable(onClickLabel = if (open) "Close" else "Choose a theme for $title", onClick = onToggle).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(current?.label ?: "Same as the app (${appTheme.label})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(if (open) "⌃" else "›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}
