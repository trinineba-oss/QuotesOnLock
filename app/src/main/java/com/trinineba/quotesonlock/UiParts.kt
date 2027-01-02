package com.trinineba.quotesonlock

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import android.Manifest
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Typography
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/* Building blocks shared by the app's pages: cards, tiles, sliders, theme previews and the sources reader. */


internal class Tile(@DrawableRes val icon: Int, val title: String, val subtitle: String, val onClick: () -> Unit)

/** The actions in a row. On a narrow phone with large type they take two lines, so no name is ever cut. */
@Composable
internal fun QuoteActions(modifier: Modifier, content: @Composable () -> Unit) {
    val room = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 64
    val tight = room / androidx.compose.ui.platform.LocalDensity.current.fontScale < 262
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        modifier, horizontalArrangement = Arrangement.SpaceAround, verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = if (tight) 3 else Int.MAX_VALUE,
    ) { content() }
}

/** A round icon button with a small label underneath, for the actions under the home quote. */
@Composable
internal fun QuoteAction(
    @DrawableRes icon: Int,
    label: String,
    enabled: Boolean = true,
    tint: Color? = null,
    /** Each time this goes up, the button gives a small press: it dips and comes back, confirming the tap. */
    pulse: Int = 0,
    /** The widest its name may be before it takes a second line. */
    wide: Int = 64,
    onClick: () -> Unit,
) {
    val color by androidx.compose.animation.animateColorAsState(
        (tint ?: MaterialTheme.colorScheme.primary).copy(alpha = if (enabled) 1f else 0.38f), Moves.quick(), label = "action",
    )
    val bloom = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(pulse) {
        if (pulse > 0) {
            bloom.snapTo(0f)
            if (!Moves.still.value) {
                bloom.animateTo(1f, androidx.compose.animation.core.tween(Moves.QUICK / 2, easing = Moves.ease))
                bloom.animateTo(0f, Moves.quick())
            }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer { scaleX = 1f - 0.1f * bloom.value; scaleY = 1f - 0.1f * bloom.value }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CircleShape)
                .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(icon), contentDescription = label, tint = color, modifier = Modifier.size(22.dp)) }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 4.dp).widthIn(max = (wide * maxOf(1f, androidx.compose.ui.platform.LocalDensity.current.fontScale)).dp),
        )
    }
}

@Composable
internal fun TileCard(tile: Tile, modifier: Modifier, wide: Boolean = false) {
    SoftCard(onClick = tile.onClick, modifier = modifier.heightIn(min = if (wide) 64.dp else 104.dp)) {
        if (wide) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(tile.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                Column(Modifier.padding(start = 14.dp)) {
                    Text(tile.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(tile.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Column(Modifier.padding(16.dp)) {
                Icon(painterResource(tile.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.height(10.dp))
                Text(tile.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    tile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * A card on Today that can be minimised to one line (its label and a short [teaser]) with the arrow at its corner,
 * and opened again the same way; the choice is remembered under [foldKey]. Tapping the open card runs [onOpen].
 */
@Composable
internal fun FoldingCard(
    label: String,
    foldKey: String,
    teaser: String?,
    openLabel: String,
    onOpen: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("quotesonlock", Context.MODE_PRIVATE) }
    var folded by remember { mutableStateOf(store.getBoolean(foldKey, false)) }
    fun fold(v: Boolean) { folded = v; store.edit().putBoolean(foldKey, v).apply() }
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    Column(
        // The same backing as the quote card (so it reads on any picture), with a touch of the accent.
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest).background(accent.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .animateContentSize()
            .clickable(onClickLabel = if (folded) "Show $label" else openLabel) { if (folded) fold(false) else onOpen() }
            .padding(start = 14.dp, end = 4.dp, bottom = if (folded) 0.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val room = textRoom() > 260
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = if (room) 1 else 2, modifier = if (room) Modifier else Modifier.weight(1f))
            if (!room) Unit else if (folded && teaser != null) {
                Text(
                    "  ·  $teaser",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Box(
                Modifier.height(40.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = if (folded) "Show $label" else "Hide $label") { fold(!folded) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) { FoldWord(folded) }
        }
        if (!folded) Column(Modifier.padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    }
}

/** "Hide" on an open card, "Show" on a folded one: a word, so it can't be mistaken for "back to top". */
@Composable
internal fun FoldWord(folded: Boolean) {
    Text(if (folded) "Show" else "Hide", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

/** A small tile: a title and an optional short line, in the same card style as everything else. */
@Composable
internal fun MiniTile(title: String, subtitle: String?, modifier: Modifier, onClick: () -> Unit) {
    SoftCard(onClick = onClick, modifier = modifier.heightIn(min = 72.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
internal fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

/** A settings card folded to one line, its name and what it is set to now, until it is tapped. */
@Composable
internal fun FoldedSetting(title: String, now: String, content: @Composable ColumnScope.() -> Unit) {
    var open by androidx.compose.runtime.saveable.rememberSaveable(title) { mutableStateOf(false) }
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClickLabel = if (open) "Close" else "Open") { open = !open }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge)
                    if (!open) Text(now, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (open) "⌃" else "⌄", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (open) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

/**
 * A room with nothing in it yet: a small drawing, what will live here in a line or two, and the first thing to do.
 */
@Composable
internal fun EmptyRoom(@DrawableRes icon: Int, title: String, about: String, action: (@Composable ColumnScope.() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val ink = MaterialTheme.colorScheme.onSurface; val accent = MaterialTheme.colorScheme.primary
        Box(Modifier.size(width = 120.dp, height = 92.dp), contentAlignment = Alignment.Center) {
            // a little stack of cards, the top one waiting for something to be put on it
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val st = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                fun card(deg: Float, a: Float) = withTransform({ rotate(deg, center) }) {
                    drawRoundRect(ink.copy(alpha = a * .10f), androidx.compose.ui.geometry.Offset(size.width * .16f, size.height * .14f), androidx.compose.ui.geometry.Size(size.width * .68f, size.height * .72f), androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()))
                    drawRoundRect(ink.copy(alpha = a), androidx.compose.ui.geometry.Offset(size.width * .16f, size.height * .14f), androidx.compose.ui.geometry.Size(size.width * .68f, size.height * .72f), androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()), style = st)
                }
                card(-9f, .35f); card(5f, .8f)
            }
            Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
        }
        Text(title, fontFamily = BookSerif, fontSize = 24.sp, lineHeight = 30.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(about, style = MaterialTheme.typography.bodyMedium, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.widthIn(max = 320.dp))
        action?.invoke(this)
    }
}

/** The picture used for a theme's preview tile and lock-screen frame (null: Classic, drawn as a gradient). */
@DrawableRes
internal fun themePicture(option: AppTheme): Int? = when (option) {
    AppTheme.STARRY -> R.drawable.starry_frame
    AppTheme.AURORA -> R.drawable.aurora_frame
    AppTheme.BOOK -> R.drawable.paper
    AppTheme.BUTTERFLY -> R.drawable.butterfly_frame
    AppTheme.PINKFLIES -> R.drawable.pinkflies_frame
    AppTheme.SPACE -> R.drawable.space_frame
    AppTheme.WATER -> R.drawable.water_frame
    AppTheme.RAIN -> R.drawable.rain_frame
    AppTheme.RAIN_NIGHT -> R.drawable.rain_night_frame
    AppTheme.NOOK -> R.drawable.nook_frame
    AppTheme.ONE_LINE -> R.drawable.oneline_frame
    AppTheme.CYANOTYPE -> R.drawable.cyanotype_frame
    AppTheme.PUPPETS -> R.drawable.puppets_frame
    AppTheme.NEON -> R.drawable.neon_frame
    AppTheme.WOODCUT -> R.drawable.woodcut_frame
    AppTheme.ENGRAVING -> R.drawable.engraving_frame
    AppTheme.DECO -> R.drawable.deco_frame
    AppTheme.MANUSCRIPT -> R.drawable.manuscript_frame
    AppTheme.RISO -> R.drawable.riso_frame
    AppTheme.SUNSET -> R.drawable.sunset_frame
    AppTheme.INK_WASH -> R.drawable.inkwash_frame
    AppTheme.FIREFLY_SHAPES -> R.drawable.fireflyshapes_frame
    AppTheme.WIND -> R.drawable.wind_frame
    AppTheme.GLASS -> R.drawable.glass_frame
    AppTheme.WOODBLOCK -> R.drawable.woodblock_frame
    AppTheme.LIGHTBOX -> R.drawable.lightbox_frame
    AppTheme.BOOKSHOP -> R.drawable.bookshop_frame
    AppTheme.ATTIC -> R.drawable.attic_frame
    AppTheme.MOORS -> R.drawable.moors_frame
    AppTheme.RABBIT_HOLE -> R.drawable.rabbithole_frame
    AppTheme.STUDY -> R.drawable.study_frame
    AppTheme.SECRET_GARDEN -> R.drawable.secretgarden_frame
    AppTheme.WIZARD -> R.drawable.wizard_frame
    AppTheme.EVEY -> R.drawable.evey_frame
    AppTheme.MELTING -> R.drawable.melting_frame
    AppTheme.NIGHT_DRIVE -> R.drawable.night_drive_frame
    AppTheme.NIGHT_TRAIN -> R.drawable.night_train_frame
    AppTheme.LIGHTHOUSE -> R.drawable.lighthouse_frame
    AppTheme.ORRERY -> R.drawable.orrery_frame
    AppTheme.LIBRARY -> R.drawable.library_frame
    AppTheme.WHALE -> R.drawable.whale_frame
    AppTheme.MORNING -> R.drawable.morning_frame
    AppTheme.CRANES -> R.drawable.cranes_frame
    AppTheme.WORDS -> R.drawable.words_frame
    AppTheme.AFFIRM -> R.drawable.affirm_frame
    AppTheme.YOU_ARE -> R.drawable.you_are_frame
    AppTheme.IRON_HOUR -> R.drawable.iron_hour_frame
    AppTheme.HAVEN -> if (HavenLake.dark()) R.drawable.haven_night_frame else R.drawable.haven_frame
    AppTheme.PAPA_BOIS -> R.drawable.papa_bois_frame
    AppTheme.LA_DIABLESSE -> R.drawable.la_diablesse_frame
    AppTheme.SOUCOUYANT -> R.drawable.soucouyant_frame
    AppTheme.DIVALI -> R.drawable.divali_night_frame
    AppTheme.TERMINAL -> R.drawable.terminal_frame
    AppTheme.CHAKRA -> R.drawable.chakra_frame
    AppTheme.LOTUS -> R.drawable.lotus_frame
    AppTheme.OM -> R.drawable.om_frame
    AppTheme.ASHRAM -> R.drawable.ashram_frame
    AppTheme.YANTRA -> R.drawable.yantra_frame
    AppTheme.SNOW -> R.drawable.snow_frame
    AppTheme.CANDLE -> R.drawable.candle_frame
    AppTheme.FIREFLIES -> R.drawable.fireflies_frame
    AppTheme.LAVENDER -> R.drawable.lavender_frame
    AppTheme.CLOUDS -> R.drawable.clouds_frame
    AppTheme.WAVES -> R.drawable.waves_frame
    AppTheme.BAMBOO -> R.drawable.bamboo_frame
    AppTheme.ZEN -> R.drawable.zen_frame
    AppTheme.DROP -> R.drawable.drop_frame
    AppTheme.JELLY -> R.drawable.jelly_frame
    AppTheme.BLOSSOM -> R.drawable.blossom_frame
    AppTheme.MOUNTAINS -> R.drawable.mountains_frame
    AppTheme.LANTERNS -> R.drawable.lanterns_frame
    AppTheme.LEAVES -> R.drawable.leaves_frame
    AppTheme.P_TETONS -> R.drawable.paint_tetons_frame
    AppTheme.P_MAROON -> R.drawable.paint_maroon_frame
    AppTheme.P_BIGSUR -> R.drawable.paint_bigsur_frame
    AppTheme.P_MONUMENT -> R.drawable.paint_monument_frame
    AppTheme.P_LAKEDUSK -> R.drawable.paint_lakedusk_frame
    AppTheme.P_AUTUMN -> R.drawable.paint_autumnriver_frame
    AppTheme.P_SNOW -> R.drawable.paint_snowpines_frame
    AppTheme.P_SUNFLOWERS -> R.drawable.paint_sunflowers_frame
    AppTheme.P_PLAINS -> R.drawable.paint_plains_frame
    AppTheme.L_BLOSSOM -> R.drawable.living_blossom_frame
    AppTheme.L_LANTERNS -> R.drawable.living_lanterns_frame
    AppTheme.L_MEADOW -> R.drawable.living_meadow_frame
    AppTheme.L_CANDLE -> R.drawable.living_candle_frame
    AppTheme.L_SPACE -> R.drawable.living_space_frame
    AppTheme.L_BAR -> R.drawable.living_bar_frame
    AppTheme.L_KISS -> R.drawable.living_kiss_frame
    AppTheme.SEA -> R.drawable.sea_frame
    AppTheme.VITRUVIAN -> R.drawable.vitruvian_frame
    AppTheme.BLACK -> R.drawable.black_frame
    AppTheme.CLASSIC -> null
}

/** A small lock-screen theme tile; [option] null means "same as the app". */
@Composable
internal fun LockThemeTile(option: AppTheme?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = "Lock screen: ${option?.label ?: "same as app"}", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val image = option?.let { themePicture(it) }
        when {
            image != null -> Image(painterResource(image), contentDescription = option.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            option == AppTheme.CLASSIC -> Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE8E4F4), Color(0xFFCFD6EE)))))
            else -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Text("Same", style = MaterialTheme.typography.labelSmall.copy(shadow = null), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/** A slider with its label on the left and the current value on the right. */
@Composable
internal fun LabeledSlider(
    label: String,
    value: String,
    current: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(78.dp))
        Slider(value = current, onValueChange = onChange, onValueChangeFinished = onDone, valueRange = range, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(66.dp), textAlign = TextAlign.End, maxLines = 1, softWrap = false)
    }
}

/** A small picture of each theme to tap. */
@Composable
internal fun ThemePreview(option: AppTheme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(76.dp)
            .clip(shape)
            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = "Use ${option.label}", onClick = onClick),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val image = themePicture(option)
        if (image != null) {
            Image(painterResource(image), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE8E4F4), Color(0xFFCFD6EE)))))
        }
        Text(
            option.label,
            style = MaterialTheme.typography.labelSmall.copy(shadow = null),
            color = if (option == AppTheme.CLASSIC || option.isLight) Color(0xFF2E2012) else Color.White,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (option == AppTheme.CLASSIC || option.isLight) Color(0x66FFFFFF) else Color(0x88000000)
                )
                .padding(vertical = 4.dp),
            textAlign = TextAlign.Center,
        )
    }
}

/** Opens Android's live-wallpaper preview with ours selected; the user confirms with "Set wallpaper". */
internal fun openWallpaperPicker(context: Context) {
    val component = ComponentName(context, QuoteWallpaperService::class.java)
    val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
        .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
    try {
        context.startActivity(direct)
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "This phone doesn't support live wallpapers.", Toast.LENGTH_LONG).show()
        }
    }
}

/** SOURCES.md, flattened for the About page: 0 = heading, 1 = text, 2 = list entry. */
internal fun readSources(context: Context): List<Pair<Int, String>> {
    fun clean(s: String) = s.replace("**", "").replace("`", "").replace("*", "").replace("_", " ").trim()
    val out = mutableListOf<Pair<Int, String>>()
    context.resources.openRawResource(R.raw.sources).bufferedReader().useLines { lines ->
        lines.map { it.trim() }.forEach { l ->
            when {
                l.isEmpty() -> out.add(-1 to "")
                l.matches(Regex("^\\|[\\s:|-]+\\|$")) -> Unit
                l.startsWith("#") -> out.add(0 to clean(l.trimStart('#')))
                l.startsWith("|") -> {
                    val cells = l.trim('|').split("|").map { clean(it) }.filter { it.isNotEmpty() }
                    if (cells.firstOrNull() != "Author") out.add(2 to cells.joinToString(" · "))
                }
                else -> {
                    // Join wrapped paragraph lines.
                    val last = out.lastOrNull()
                    if (last != null && last.first == 1) out[out.size - 1] = 1 to (last.second + " " + clean(l))
                    else out.add(1 to clean(l))
                }
            }
        }
    }
    return out.filter { it.first >= 0 }
}

internal val HEX_COLOR = Regex("[0-9A-Fa-f]{6}")

internal fun fontFamilyOf(font: QuoteFont) = when (font) {
    QuoteFont.SERIF -> BookSerif
    QuoteFont.SANS -> UiSans
    else -> FontFamily(Typeface.create(font.family, Typeface.NORMAL))
}

@Composable
internal fun ColorSwatch(label: String, color: Color?, selected: Boolean, onClick: () -> Unit) {
    val ring = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color ?: MaterialTheme.colorScheme.surfaceVariant)
            .border(if (selected) 3.dp else 1.dp, ring, CircleShape)
            .clickable(onClickLabel = label, onClick = onClick).semantics { contentDescription = label; this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        if (color == null) Text("A", style = MaterialTheme.typography.labelLarge)
    }
}

/** A large card for one of Discover's journeys, tinted with its own colour. */
@Composable
internal fun JourneyCard(title: String, subtitle: String, tint: Color, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(tint.copy(alpha = 0.55f), MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)),
                    ),
                )
                .heightIn(min = 76.dp)
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontFamily = BookSerif, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** The round back arrow at the top of inner pages. */
@Composable
internal fun BackArrow(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f))
            .clickable(onClickLabel = "Back", onClick = onBack),
        contentAlignment = Alignment.Center,
    ) { androidx.compose.material3.Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
}

/** One place on the floating tab bar. */
internal data class TabItem(@DrawableRes val icon: Int, val label: String)

/**
 * The tab bar: a rounded, softly translucent bar that floats above the bottom edge, the chosen tab marked
 * by a pill behind its icon. Each tab is a full-height touch target.
 */
@Composable
internal fun FloatingTabBar(items: List<TabItem>, selected: Int, onSelect: (Int) -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp, top = 4.dp),
    ) {
        // One highlight for the whole bar: it slides to the tab you tap instead of jumping.
        var barAt by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val pills = remember { androidx.compose.runtime.mutableStateMapOf<Int, androidx.compose.ui.geometry.Rect>() }
        val target = pills[selected]
        val slide = remember { androidx.compose.animation.core.Animatable(-1f) }
        LaunchedEffect(target?.left) {
            val left = target?.left ?: return@LaunchedEffect
            if (slide.value < 0f || Moves.still.value) slide.snapTo(left) else slide.animateTo(left, Moves.enter())
        }
        val density = androidx.compose.ui.platform.LocalDensity.current
        Box(
            Modifier.fillMaxWidth().height(66.dp)
                .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer) // solid: words scrolling under it would show through the names
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), shape)
                .onGloballyPositioned { barAt = it.positionInRoot() },
        ) {
            if (target != null && slide.value >= 0f) {
                with(density) {
                    Box(
                        Modifier
                            .offset { androidx.compose.ui.unit.IntOffset((slide.value - barAt.x).toInt(), (target.top - barAt.y).toInt()) }
                            .size(target.width.toDp(), target.height.toDp())
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    )
                }
            }
            Row(Modifier.fillMaxSize().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { i, item ->
                    val on = i == selected
                    val color by androidx.compose.animation.animateColorAsState(
                        if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, Moves.enter(), label = "tab",
                    )
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .selectable(selected = on, role = androidx.compose.ui.semantics.Role.Tab) {
                                if (!on) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                onSelect(i)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            Modifier.onGloballyPositioned { c ->
                                val at = c.positionInRoot()
                                pills[i] = androidx.compose.ui.geometry.Rect(at, androidx.compose.ui.geometry.Size(c.size.width.toFloat(), c.size.height.toFloat()))
                            }.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) { Icon(painterResource(item.icon), contentDescription = null, tint = color, modifier = Modifier.size(22.dp)) }
                        // (four names share one line, so they grow with the text only as far as they all still fit)
                        val most = minOf(1f, 1.45f / androidx.compose.ui.platform.LocalDensity.current.fontScale)
                        Text(item.label, style = MaterialTheme.typography.labelSmall.let { it.copy(fontSize = it.fontSize * most, lineHeight = it.lineHeight * most) }, color = color, modifier = Modifier.padding(top = 3.dp), maxLines = 1)
                    }
                }
            }
        }
    }
}

/** "More to explore ›", "All tools ›": the way from a simple page to the whole of it. */
@Composable
internal fun MoreRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClickLabel = title, onClick = onClick).padding(vertical = 13.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$title ›", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Rows that belong together, in one quiet panel with hairlines between them instead of a card each. */
@Composable
internal fun RowPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp),
        content = content,
    )
}

/** One row in a [RowPanel]: a line icon, a title and what it is, and a chevron. [first] has no hairline above. */
@Composable
internal fun PanelRow(@DrawableRes icon: Int, title: String, subtitle: String, first: Boolean = false, onClick: () -> Unit) {
    if (!first) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClickLabel = title, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
    }
}

/** The one section heading, in every room: sentence case, quiet, in the theme's accent. */
@Composable
internal fun RoomLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = modifier.padding(top = 6.dp).semantics { heading() })
}

/**
 * The one card for something to read or follow: a title in the book face, what it is, a line of [meta], and at the side
 * a still from one of the app's own drawings when [refs] (idea titles, in order) has one. [progress] is 0 to 1, or null.
 */
@Composable
internal fun RoomCard(title: String, about: String, meta: String, refs: List<String> = emptyList(), progress: Float? = null, onClickLabel: String = "Open $title", action: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val drawn = remember(refs) { refs.firstOrNull { HowMotion.of(it) != null } }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f))
            .clickable(onClickLabel = onClickLabel, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontFamily = BookSerif, fontSize = 20.sp, lineHeight = 25.sp)
                Text(about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            drawn?.let { SceneStill(it, HowMotion.of(it)!!, Modifier.padding(start = 12.dp).width(104.dp), words = false) }
        }
        progress?.let { p ->
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.outlineVariant)) {
                Box(Modifier.fillMaxWidth(p.coerceIn(0.04f, 1f)).height(3.dp).background(MaterialTheme.colorScheme.primary))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            action?.invoke()
        }
    }
}

/** Behind long reading: the picture stays, but dimmed enough that a page of small serif type is easy on the eyes. */
@Composable
internal fun readingPaper(): Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)

/** The faint wash behind a room's list, so its first lines and headings read over a bright patch of the picture. */
@Composable
internal fun roomVeil(): Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.34f)

/** The filled button, without the soft text shadow the picture themes use: on a solid button it only looks smudged. */
@Composable
internal fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.ButtonDefaults.shape,
    colors: androidx.compose.material3.ButtonColors = androidx.compose.material3.ButtonDefaults.buttonColors(),
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.material3.ButtonDefaults.ContentPadding,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) = androidx.compose.material3.Button(onClick, modifier, enabled, shape, colors, contentPadding = contentPadding) {
    val row = this
    androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow.None)) { row.content() }
}

/** A switch beside its words: its name for a screen reader, and a little air between the two ([gap], unless the words leave it). */
internal fun Modifier.switchFor(title: String, gap: Boolean = true): Modifier = (if (gap) padding(start = 12.dp) else this).semantics { contentDescription = title }

/** What a screen reader says for a sign such as ✕, which would otherwise be read as "multiplication sign". */
internal fun Modifier.says(what: String): Modifier = this.clearAndSetSemantics { contentDescription = what }

/** Whether this phone's own emoji include [sign]: an older Android would show an empty box instead. */
internal fun canShow(sign: String): Boolean = android.graphics.Paint().hasGlyph(sign)

/** A soft band of [ground] behind a heading that sits straight on a picture, reaching past it on every side so it has no edge. */
internal fun Modifier.softBand(ground: Color): Modifier = drawBehind {
    val more = 18.dp.toPx(); val side = 24.dp.toPx()
    drawRect(
        Brush.verticalGradient(0f to ground.copy(alpha = 0f), .3f to ground.copy(alpha = .6f), .7f to ground.copy(alpha = .6f), 1f to ground.copy(alpha = 0f), startY = -more, endY = size.height + more),
        topLeft = androidx.compose.ui.geometry.Offset(-side, -more), size = androidx.compose.ui.geometry.Size(size.width + side * 2, size.height + more * 2),
    )
}

/** How many widths of ordinary text the screen has room for: its width in dp, less as the text is set larger. */
@Composable
internal fun textRoom(): Float = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale

/** Buttons or chips side by side that go on to another line when there isn't room, rather than squeezing the last one. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun ButtonRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: androidx.compose.foundation.layout.Arrangement.Horizontal = androidx.compose.foundation.layout.Arrangement.Start,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) = androidx.compose.foundation.layout.FlowRow(modifier, horizontalArrangement, androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) { content() }
