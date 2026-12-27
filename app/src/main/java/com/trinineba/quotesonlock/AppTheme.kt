package com.trinineba.quotesonlock

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** The look of the app (and of the lock-screen card). */
enum class AppTheme(
    val key: String,
    val label: String,
    /** Label of the "make it move" switch, or null if the theme doesn't move. */
    val motionLabel: String?,
    /** Artwork framing the expanded lock-screen card, or null for the system's plain background. */
    @DrawableRes val notificationFrame: Int?,
    /** Colour of the card behind the quote (inside the frame); its opacity is the user's choice. */
    val cardColor: Int?,
    /** Default notification text and author colours when the user hasn't picked a colour. */
    val notificationText: Int?,
    val notificationAuthor: Int?,
) {
    CLASSIC("classic", "Classic", null, null, null, null, null),
    /** True black and nothing moving: on OLED screens black pixels are off, so this uses the least battery. */
    BLACK(
        "black", "Pure black", null, R.drawable.notif_frame_black, 0xFF000000.toInt(),
        0xFFE2DFD9.toInt(), 0xFFC9A66B.toInt(),
    ),
    STARRY(
        "starry", "Starry Night", "Moving swirls", R.drawable.notif_frame_starry, 0xFF0B1A3D.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF4C94A.toInt(),
    ),
    AURORA(
        "aurora", "Northern lights", "Moving lights", R.drawable.notif_frame_aurora, 0xFF040915.toInt(),
        0xFFFFFFFF.toInt(), 0xFF6CF5C8.toInt(),
    ),
    BOOK(
        "book", "Old book", "Window light, dust and a lifting page", R.drawable.notif_frame_book, 0xFFF1E4C6.toInt(),
        0xFF3B2A1A.toInt(), 0xFF7A2E1F.toInt(),
    ),
    BUTTERFLY(
        "butterfly", "Butterfly garden", "Butterflies drifting through the garden", R.drawable.notif_frame_butterfly, 0xFFFFF1F7.toInt(),
        0xFF4A1C33.toInt(), 0xFFC2185B.toInt(),
    ),
    PINKFLIES(
        "pinkflies", "Monarchs & glasswings", "Flying butterflies", R.drawable.notif_frame_butterfly, 0xFFFFF1F7.toInt(),
        0xFF4A1C33.toInt(), 0xFFC2185B.toInt(),
    ),
    SPACE(
        "space", "Deep space", "Drifting stars", R.drawable.notif_frame_space, 0xFF0A0B22.toInt(),
        0xFFFFFFFF.toInt(), 0xFFC8B8FF.toInt(),
    ),
    WATER(
        "water", "Calm water", "Gentle ripples", R.drawable.notif_frame_water, 0xFF0B1A30.toInt(),
        0xFFFFFFFF.toInt(), 0xFFFFD39A.toInt(),
    ),
    RAIN(
        "rain", "Rainy day", "Rain on the glass", R.drawable.notif_frame_rain, 0xFF263038.toInt(),
        0xFFFFFFFF.toInt(), 0xFFC9DCEB.toInt(),
    ),
    RAIN_NIGHT(
        "rainnight", "Rainy night", "Rain on the glass", R.drawable.notif_frame_rain_night, 0xFF141A2A.toInt(),
        0xFFFFFFFF.toInt(), 0xFFFFC27A.toInt(),
    ),
    /** A window streaming with rain, a cat watching it, a steaming mug and one warm lamp ([NookScene]). */
    NOOK(
        "nook", "Reading nook", "Rain, steam and a sleeping cat", R.drawable.notif_frame_nook, 0xFF1A120D.toInt(),
        0xFFFFF2E2.toInt(), 0xFFF3A957.toInt(),
    ),
    // Drawn in code from the design sketches ([SketchArt]).
    ONE_LINE(
        "oneline", "One line", "A single line drawing itself", R.drawable.notif_frame_oneline, 0xFFF5F0E6.toInt(),
        0xFF1E1B18.toInt(), 0xFF8A5A3A.toInt(),
    ),
    CYANOTYPE(
        "cyanotype", "Cyanotype", "Seeds drifting in a sun print", R.drawable.notif_frame_cyanotype, 0xFF0E2C5A.toInt(),
        0xFFF2F5FB.toInt(), 0xFFBFD6F2.toInt(),
    ),
    PUPPETS(
        "puppets", "Shadow puppets", "A crane walking before the lamp", R.drawable.notif_frame_puppets, 0xFF3C1A0A.toInt(),
        0xFFFFF0DC.toInt(), 0xFFF3B562.toInt(),
    ),
    NEON(
        "neon", "Neon in the rain", "Flickering neon and falling rain", R.drawable.notif_frame_neon, 0xFF0C0814.toInt(),
        0xFFF4ECFF.toInt(), 0xFFFF6FC0.toInt(),
    ),
    WOODCUT(
        "woodcut", "Woodcut", "A lighthouse beam turning", R.drawable.notif_frame_woodcut, 0xFF14100D.toInt(),
        0xFFEFE6D2.toInt(), 0xFFE8C27A.toInt(),
    ),
    ENGRAVING(
        "engraving", "Copper engraving", "A boat on moonlit water", R.drawable.notif_frame_engraving, 0xFFF2E9D5.toInt(),
        0xFF21180F.toInt(), 0xFF7A4E2A.toInt(),
    ),
    DECO(
        "deco", "Art deco", "Searchlights and chasing bulbs", R.drawable.notif_frame_deco, 0xFF08090E.toInt(),
        0xFFF6E6BF.toInt(), 0xFFD9B25F.toInt(),
    ),
    MANUSCRIPT(
        "manuscript", "Illuminated manuscript", "Gold that glints, a deer grazing", R.drawable.notif_frame_manuscript, 0xFFEEE0BF.toInt(),
        0xFF1B1410.toInt(), 0xFF9E2A1E.toInt(),
    ),
    RISO(
        "riso", "Risograph", "Two inks, slightly off register", R.drawable.notif_frame_riso, 0xFFF4EDDC.toInt(),
        0xFF1D2A55.toInt(), 0xFFD8436F.toInt(),
    ),
    SUNSET(
        "sunset", "Sunset silhouettes", "Palms swaying as the sun goes down", R.drawable.notif_frame_sunset, 0xFF160A18.toInt(),
        0xFFFFF2E0.toInt(), 0xFFFFB070.toInt(),
    ),
    INK_WASH(
        "inkwash", "Ink wash", "Mist drifting between mountains", R.drawable.notif_frame_inkwash, 0xFFF2EBDB.toInt(),
        0xFF2A2622.toInt(), 0xFFA8322A.toInt(),
    ),
    FIREFLY_SHAPES(
        "fireflyshapes", "Gathering fireflies", "Fireflies that gather into shapes", R.drawable.notif_frame_fireflyshapes, 0xFF08100A.toInt(),
        0xFFEEF3DC.toInt(), 0xFFE4F59A.toInt(),
    ),
    WIND(
        "wind", "Wind lines", "The wind drawn in ink", R.drawable.notif_frame_wind, 0xFFEFE4CC.toInt(),
        0xFF1C283E.toInt(), 0xFFB5452F.toInt(),
    ),
    GLASS(
        "glass", "Stained glass", "Sunlight moving through glass", R.drawable.notif_frame_glass, 0xFF14100C.toInt(),
        0xFFF2E8D8.toInt(), 0xFFE8B04A.toInt(),
    ),
    WOODBLOCK(
        "woodblock", "Woodblock print", "Rain over the bridge", R.drawable.notif_frame_woodblock, 0xFFEFE3C8.toInt(),
        0xFF1D1A17.toInt(), 0xFFB23A2A.toInt(),
    ),
    LIGHTBOX(
        "lightbox", "Paper-cut lightbox", "Paper layers lit from behind", R.drawable.notif_frame_lightbox, 0xFF28140C.toInt(),
        0xFFFFF4E0.toInt(), 0xFFF0B060.toInt(),
    ),
    // The literary themes and the Wizard's library, drawn in code ([SketchArt]).
    BOOKSHOP(
        "bookshop", "Bookshop after dark", "Rain on a little bookshop window", R.drawable.notif_frame_bookshop, 0xFF0B1020.toInt(),
        0xFFFFF2E2.toInt(), 0xFFD8B56A.toInt(),
    ),
    ATTIC(
        "attic", "Writer's attic", "Candlelight and rain on the skylight", R.drawable.notif_frame_attic, 0xFF21150D.toInt(),
        0xFFFFF0DC.toInt(), 0xFFF3B562.toInt(),
    ),
    MOORS(
        "moors", "Wuthering moors", "Wind over the heather at dusk", R.drawable.notif_frame_moors, 0xFF1E1C34.toInt(),
        0xFFF6ECF2.toInt(), 0xFFE09A68.toInt(),
    ),
    RABBIT_HOLE(
        "rabbithole", "Down the rabbit hole", "Falling slowly past shelves and teacups", R.drawable.notif_frame_rabbithole, 0xFF1A0F08.toInt(),
        0xFFFFF2E2.toInt(), 0xFFE6A040.toInt(),
    ),
    STUDY(
        "study", "Baker Street study", "A fire, a violin and fog outside", R.drawable.notif_frame_study, 0xFF1C2A22.toInt(),
        0xFFF2EBDA.toInt(), 0xFFC9A050.toInt(),
    ),
    SECRET_GARDEN(
        "secretgarden", "The secret garden", "A door in the wall swings open", R.drawable.notif_frame_secretgarden, 0xFFF4E8CC.toInt(),
        0xFF1F2A18.toInt(), 0xFFB8344A.toInt(),
    ),
    WIZARD(
        "wizard", "Wizard's library", "Floating candles and an owl at the window", R.drawable.notif_frame_wizard, 0xFF11131E.toInt(),
        0xFFF4EEDF.toInt(), 0xFFE8B860.toInt(),
    ),
    /** Evey, the developer's dog, asleep in her bed; drawn in code from family photos. */
    EVEY(
        "evey", "Evey", "Asleep in her bed, one eye on you", R.drawable.notif_frame_evey, 0xFF2C1C12.toInt(),
        0xFFFFF2E2.toInt(), 0xFFE8B070.toInt(),
    ),
    /** Soft clocks melting over a branch and a stone slab in a dreaming desert; an original scene in the spirit of the surrealists. */
    MELTING(
        "melting_hours", "Melting hours", "Soft clocks in a dreaming desert", R.drawable.notif_frame_melting, 0xFF2A1A10.toInt(),
        0xFFFFF4E2.toInt(), 0xFFF2C46A.toInt(),
    ),
    /** From the driver's seat on an endless road at night, under the Milky Way. */
    NIGHT_DRIVE(
        "night_drive", "Night drive", "An endless road under the Milky Way", R.drawable.notif_frame_night_drive, 0xFF0B1026.toInt(),
        0xFFFFFFFF.toInt(), 0xFFFFB46A.toInt(),
    ),
    /** A green phosphor terminal: a turning globe of dots and a quiet log, with a nod to browwwsers. */
    TERMINAL(
        "terminal_glow", "Terminal glow", "A phosphor globe and a quiet log", R.drawable.notif_frame_terminal, 0xFF020A06.toInt(),
        0xFFE6FFEE.toInt(), 0xFF6EFFAA.toInt(),
    ),
    /** A figure in meditation by still water; seven lights climb the spine with each breath. */
    CHAKRA(
        "chakra_rise", "Chakra rise", "Seven lights climb with the breath", R.drawable.notif_frame_chakra, 0xFF0C0A24.toInt(),
        0xFFF4EEFF.toInt(), 0xFFC89CFF.toInt(),
    ),
    /** A lotus opening on a still pond at sunrise, with koi under the water and a dragonfly passing. */
    LOTUS(
        "lotus_dawn", "Lotus pond at dawn", "A lotus opens on a still pond", R.drawable.notif_frame_lotus, 0xFF2E2742.toInt(),
        0xFFFFF4F6.toInt(), 0xFFF39FB9.toInt(),
    ),
    /** A gold Om paced to 4-7-8 breathing, with a mala that moves on a bead each breath. */
    OM(
        "om_breath", "Om in breath", "Breathe in 4, hold 7, out 8", R.drawable.notif_frame_om, 0xFF260909.toInt(),
        0xFFFFF2E0.toInt(), 0xFFF4C45A.toInt(),
    ),
    /** Dawn on a Himalayan peak from an ashram roof: prayer flags, prayer wheels and butter lamps. */
    ASHRAM(
        "himalayan_ashram", "Himalayan ashram", "Sunrise on the snow, flags in the wind", R.drawable.notif_frame_ashram, 0xFF1C1C30.toInt(),
        0xFFFFF4EC.toInt(), 0xFFE8B860.toInt(),
    ),
    /** The Sri Yantra drawn in gold, line by line from the bindu outward. */
    YANTRA(
        "sri_yantra", "Sri Yantra", "Drawn in gold from the centre out", R.drawable.notif_frame_yantra, 0xFF0B1030.toInt(),
        0xFFFFF4E0.toInt(), 0xFFF0C464.toInt(),
    ),
    SNOW(
        "snow", "Snowy night", "Falling snow", R.drawable.notif_frame_snow, 0xFF141A30.toInt(),
        0xFFFFFFFF.toInt(), 0xFFCFE0F5.toInt(),
    ),
    CANDLE(
        "candle", "Candlelight", "Flickering flame", R.drawable.notif_frame_candle, 0xFF140C06.toInt(),
        0xFFFFF4E6.toInt(), 0xFFFFC27A.toInt(),
    ),
    FIREFLIES(
        "fireflies", "Enchanted forest", "Drifting fireflies", R.drawable.notif_frame_fireflies, 0xFF0C1A24.toInt(),
        0xFFFFFFFF.toInt(), 0xFFE4F59A.toInt(),
    ),
    LAVENDER(
        "lavender", "Lavender field", "Wind across the field", R.drawable.notif_frame_lavender, 0xFF241B30.toInt(),
        0xFFFFFFFF.toInt(), 0xFFE3C8F5.toInt(),
    ),
    CLOUDS(
        "clouds", "Van Gogh's clouds", "Clouds drifting over van Gogh's wheat field", R.drawable.notif_frame_clouds, 0xFFF4F8FC.toInt(),
        0xFF24364A.toInt(), 0xFF3E6E9E.toInt(),
    ),
    WAVES(
        "waves", "Waves at sunrise", "Waves on the sand", R.drawable.notif_frame_waves, 0xFF2A2030.toInt(),
        0xFFFFFFFF.toInt(), 0xFFFFD9A0.toInt(),
    ),
    BAMBOO(
        "bamboo", "Bamboo grove", "Bamboo in the wind", R.drawable.notif_frame_bamboo, 0xFFF2F7EE.toInt(),
        0xFF1F3324.toInt(), 0xFF3F6E33.toInt(),
    ),
    ZEN(
        "zen", "Inside the temple", "Candlelight and incense smoke", R.drawable.notif_frame_zen, 0xFF2A1E14.toInt(),
        0xFFF3EEE4.toInt(), 0xFFF0B98C.toInt(),
    ),
    DROP(
        "drop", "A single drop", "A drop falling into still water", R.drawable.notif_frame_drop, 0xFF0A1A24.toInt(),
        0xFFF2F4F2.toInt(), 0xFFF2B66B.toInt(),
    ),
    JELLY(
        "jelly", "The deep", "A jellyfish swimming in the deep", R.drawable.notif_frame_jelly, 0xFF030A14.toInt(),
        0xFFEEF4FA.toInt(), 0xFF8FD6FF.toInt(),
    ),
    BLOSSOM(
        "blossom", "Falling blossoms", "Petals drifting down", R.drawable.notif_frame_blossom, 0xFFFBF1F5.toInt(),
        0xFF4A2A38.toInt(), 0xFFB0446A.toInt(),
    ),
    MOUNTAINS(
        "mountains", "Misty mountains", "Mist drifting through the valleys", R.drawable.notif_frame_mountains, 0xFF2B2A38.toInt(),
        0xFFF4EEF2.toInt(), 0xFFF3C9A4.toInt(),
    ),
    LANTERNS(
        "lanterns", "Floating lanterns", "Lanterns rising over the lake", R.drawable.notif_frame_lanterns, 0xFF141A3A.toInt(),
        0xFFFFF4E6.toInt(), 0xFFFFC27A.toInt(),
    ),
    LEAVES(
        "leaves", "Autumn leaves", "Leaves twirling down", R.drawable.notif_frame_leaves, 0xFF3A2414.toInt(),
        0xFFFFF4E6.toInt(), 0xFFF2B266.toInt(),
    ),
    SEA(
        "sea", "Light under the sea", "Sunbeams and swaying kelp", R.drawable.notif_frame_sea, 0xFF082A40.toInt(),
        0xFFEFFAFF.toInt(), 0xFF9FE3F2.toInt(),
    ),
    P_TETONS(
        "paint_tetons", "Mountain lake", "A slow, gentle drift", R.drawable.notif_frame_paint_tetons, 0xFF1E2A33.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF2D49A.toInt(),
    ),
    P_MAROON(
        "paint_maroon", "Alpine lake", "A slow, gentle drift", R.drawable.notif_frame_paint_maroon, 0xFF1F2A2A.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF2D49A.toInt(),
    ),
    P_BIGSUR(
        "paint_bigsur", "Wild coast", "A slow, gentle drift", R.drawable.notif_frame_paint_bigsur, 0xFF14223A.toInt(),
        0xFFFFFFFF.toInt(), 0xFFBFD8F2.toInt(),
    ),
    P_MONUMENT(
        "paint_monument", "Desert light", "A slow, gentle drift", R.drawable.notif_frame_paint_monument, 0xFF2E1A14.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF2C08A.toInt(),
    ),
    P_LAKEDUSK(
        "paint_lakedusk", "Lake at dusk", "A slow, gentle drift", R.drawable.notif_frame_paint_lakedusk, 0xFF1C1A20.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF2B8A8.toInt(),
    ),
    P_AUTUMN(
        "paint_autumn", "Autumn river", "A slow, gentle drift", R.drawable.notif_frame_paint_autumnriver, 0xFF2A2418.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF2C46A.toInt(),
    ),
    P_SNOW(
        "paint_snow", "Winter pines", "A slow, gentle drift", R.drawable.notif_frame_paint_snowpines, 0xFF1A2230.toInt(),
        0xFFFFFFFF.toInt(), 0xFFCFE0F5.toInt(),
    ),
    P_SUNFLOWERS(
        "paint_sunflowers", "Sunflower field", "Flowers swaying in the breeze", R.drawable.notif_frame_paint_sunflowers, 0xFF1A2414.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF7D454.toInt(),
    ),
    P_PLAINS(
        "paint_plains", "Golden plains", "A slow, gentle drift", R.drawable.notif_frame_paint_plains, 0xFF2A2214.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF2C46A.toInt(),
    ),
    L_BLOSSOM(
        "living_blossom", "Blossom by the water", "Falling petals, a trembling reflection", R.drawable.notif_frame_living_blossom, 0xFF2A2430.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF5C6D6.toInt(),
    ),
    L_LANTERNS(
        "living_lanterns", "Lanterns on the lake", "Lanterns rising from the water", R.drawable.notif_frame_living_lanterns, 0xFF121A2C.toInt(),
        0xFFFFFFFF.toInt(), 0xFFFFC27A.toInt(),
    ),
    L_MEADOW(
        "living_meadow", "Butterfly meadow", "Wind in the grass, butterflies", R.drawable.notif_frame_living_meadow, 0xFF1E2614.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF7D454.toInt(),
    ),
    L_CANDLE(
        "living_candle", "Candle on the table", "A living, flickering flame", R.drawable.notif_frame_living_candle, 0xFF140C06.toInt(),
        0xFFFFF4E6.toInt(), 0xFFFFC27A.toInt(),
    ),
    L_SPACE(
        "living_space", "Mystic Mountain", "A slow drift through the nebula", R.drawable.notif_frame_living_space, 0xFF0E0A18.toInt(),
        0xFFFFFFFF.toInt(), 0xFFF2C48A.toInt(),
    ),
    /** A classy cocktail bar after hours, with the Green Bartender logo glowing as a neon sign; drawn in code. Keeps its old id. */
    L_BAR(
        "living_bar", "The Green Bartender", "A neon sign over the back bar", R.drawable.notif_frame_living_bar, 0xFF07110D.toInt(),
        0xFFFFF2E2.toInt(), 0xFF78FF8C.toInt(),
    ),
    /** Klimt's The Kiss (1907–08), close on the couple; light passes slowly over the gold leaf and its flecks glint. */
    L_KISS(
        "living_kiss", "The Kiss · Klimt", "Light moving over the gold", R.drawable.notif_frame_living_kiss, 0xFF2B2112.toInt(),
        0xFFFFF6E0.toInt(), 0xFFE8C766.toInt(),
    ),
    /** A sleeper carriage at night: hills, a lake and village lights slide past the window. */
    NIGHT_TRAIN(
        "night_train", "Night train", "Hills and lights slide past the window", R.drawable.notif_frame_night_train, 0xFF22120C.toInt(),
        0xFFF6E8CF.toInt(), 0xFFE0B878.toInt(),
    ),
    /** Inside a lighthouse lamp room: the Fresnel lens turns and its beams sweep the night sea. */
    LIGHTHOUSE(
        "lighthouse_keeper", "Lighthouse keeper", "The great lens turns over the sea", R.drawable.notif_frame_lighthouse, 0xFF08101C.toInt(),
        0xFFE9F0F7.toInt(), 0xFFF2D08A.toInt(),
    ),
    /** A brass orrery on a desk at night, its planets turning by candlelight. */
    ORRERY(
        "brass_orrery", "Brass orrery", "Planets turning in brass", R.drawable.notif_frame_orrery, 0xFF1C160E.toInt(),
        0xFFF3E3C3.toInt(), 0xFFD9B060.toInt(),
    ),
    /** A humpback gliding under the surface as the moon rises. */
    WHALE(
        "whale_moonrise", "Whale at moonrise", "A whale glides under the moon", R.drawable.notif_frame_whale, 0xFF041422.toInt(),
        0xFFE4F2F6.toInt(), 0xFF9FD4E6.toInt(),
    ),
    /** A sunny kitchen table: coffee dripping, steam rising, a sparrow at the window. */
    MORNING(
        "morning_pourover", "Morning pour-over", "Coffee, steam and a sunbeam", R.drawable.notif_frame_morning, 0xFFFFF8EC.toInt(),
        0xFF4A301C.toInt(), 0xFF9A5A2E.toInt(),
    ),
    /** Folded paper cranes turning on threads in front of a bright window. */
    CRANES(
        "paper_cranes", "Paper cranes", "Folded cranes turning in the light", R.drawable.notif_frame_cranes, 0xFFFFFCF7.toInt(),
        0xFF4A4038.toInt(), 0xFFB0604A.toInt(),
    ),
    /** One motivating word at a time, spelled by a swarm of sparks over a dawn sky. */
    WORDS(
        "motivational_words", "Motivational words", "Sparks spell a new word", R.drawable.notif_frame_words, 0xFF14102A.toInt(),
        0xFFF4E8D6.toInt(), 0xFFFFB46A.toInt(),
    ),
    /** One affirmation per breath, inside a breathing halo over a pastel sea. */
    AFFIRM(
        "affirmations", "Affirmations", "One affirmation per breath", R.drawable.notif_frame_affirm, 0xFF3A2A48.toInt(),
        0xFFFFF7F0.toInt(), 0xFFF6C4B8.toInt(),
    ),
    /** Compliments written in lipstick on a vanity mirror, with butterflies. */
    YOU_ARE(
        "you_are", "You are", "Compliments in lipstick on the mirror", R.drawable.notif_frame_you_are, 0xFF4A1E2C.toInt(),
        0xFFFFF2F0.toInt(), 0xFFF2A7B8.toInt(),
    ),
    /** Workout motivation in a concrete gym at dawn, a phrase for every set, pulsing on a heartbeat. */
    IRON_HOUR(
        "iron_hour", "Iron hour", "A phrase for every set, on the beat", R.drawable.notif_frame_iron_hour, 0xFF101012.toInt(),
        0xFFEEEAE4.toInt(), 0xFFE8572E.toInt(),
    ),
    /** The old guardian of the Trinidad forest with his cow horn and a deer beside him, leaves and a blue morpho drifting past. */
    PAPA_BOIS(
        "papa_bois", "Papa Bois", "Leaves fall and a morpho drifts by", R.drawable.notif_frame_papa_bois, 0xFF0B2012.toInt(),
        0xFFEFF7E6.toInt(), 0xFFD8E88A.toInt(),
    ),
    /** La Diablesse on the cane road by moonlight, her wide hat low and one cow foot under the lace. */
    LA_DIABLESSE(
        "la_diablesse", "La Diablesse", "Cane sways under a full moon", R.drawable.notif_frame_la_diablesse, 0xFF121A38.toInt(),
        0xFFF0F2FF.toInt(), 0xFFE9B7A0.toInt(),
    ),
    /** A village of board houses at nightfall, and the soucouyant crossing over the roofs as a ball of fire. */
    SOUCOUYANT(
        "soucouyant", "Soucouyant", "A ball of fire over the village", R.drawable.notif_frame_soucouyant, 0xFF1E1230.toInt(),
        0xFFFFF0E4.toInt(), 0xFFFFAE70.toInt(),
    ),
    /** Divali: bamboo arches of lit deyas, a rangoli, and a mother and child lighting one more. */
    DIVALI(
        "divali_night", "Divali night", "Deyas flicker round the rangoli", R.drawable.notif_frame_divali_night, 0xFF1C0E14.toInt(),
        0xFFFFF3E2.toInt(), 0xFFFFC873.toInt(),
    ),
    /** Leonardo's Vitruvian Man, from a photograph of the drawing; the circle and square can glow softly, as if by candlelight. */
    VITRUVIAN(
        "vitruvian", "Vitruvian Man", "A slow breath of candlelight", R.drawable.notif_frame_vitruvian, 0xFFF6ECD6.toInt(),
        0xFF2E2012.toInt(), 0xFF7A4A1E.toInt(),
    ),
    /** Haven's own place: a still lake whose light follows the time of day and breathes once a breath (see SketchHaven.kt). */
    HAVEN(
        "haven_lake", "Haven lake", "The light breathes on still water", R.drawable.notif_frame_haven, 0xFF141C38.toInt(),
        0xFFFFFFFF.toInt(), 0xFFE9BD73.toInt(),
    ),
    /** Discover's own place: an endless library whose shelves wind up into a galaxy (see SketchCosmicLibrary.kt). */
    LIBRARY(
        "library_galaxy", "Library galaxy", "Endless shelves wind up into the stars", R.drawable.notif_frame_library, 0xFF1C1428.toInt(),
        0xFFF8F0E4.toInt(), 0xFFF6CD8E.toInt(),
    );

    /** A name short enough for a small tile; the full [label] shows where there is room. */
    val shortLabel: String get() = when (this) {
        L_BLOSSOM -> "Blossom"
        L_LANTERNS -> "Lake lanterns"
        L_CANDLE -> "Candle"
        L_BAR -> "Green Bartender"
        L_KISS -> "The Kiss"
        SEA -> "Under the sea"
        else -> label
    }

    /** The calm themes drawn by [CalmArt]. */
    val isPainted: Boolean get() = PaintedArt.res(this) != null

    val isCalm: Boolean get() = isPainted || LivingPaintArt.res(this) != null || this == SNOW || this == CANDLE || this == FIREFLIES || this == LAVENDER || this == CLOUDS || this == WAVES || this == BAMBOO || this == ZEN

    /** Light themes use dark text. */
    val isLight: Boolean get() = this == VITRUVIAN || this == BLOSSOM || this == BOOK || this == BUTTERFLY || this == PINKFLIES || this == CLOUDS || this == BAMBOO ||
        this == ONE_LINE || this == ENGRAVING || this == MANUSCRIPT || this == RISO || this == INK_WASH || this == WIND || this == WOODBLOCK ||
        this == SECRET_GARDEN || this == MORNING || this == CRANES || (this == HAVEN && !HavenLake.dark())

    companion object {
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

private val Night = Color(0xFF0B1A3D)
private val AuroraNight = Color(0xFF040915)

/** [cardOpacity] (0–1) is how solid the cards behind the text are over the theme's artwork. */
fun AppTheme.colorScheme(cardOpacity: Float): ColorScheme? = when (this) {
    AppTheme.CLASSIC -> null
    AppTheme.BLACK -> darkColorScheme(
        primary = Color(0xFFC9A66B),
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF1A1714),
        onPrimaryContainer = Color(0xFFE2DFD9),
        secondary = Color(0xFFBDB9B2),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF141311),
        onSecondaryContainer = Color(0xFFE2DFD9),
        background = Color.Black,
        onBackground = Color(0xFFE2DFD9),
        surface = Color.Black,
        onSurface = Color(0xFFE2DFD9),
        onSurfaceVariant = Color(0xFFBDB9B2),
        surfaceVariant = Color(0xFF141311),
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color.Black,
        surfaceContainer = Color.Black,
        surfaceContainerHigh = Color.Black,
        surfaceContainerHighest = Color.Black,
        outline = Color(0xFF3A3733),
        outlineVariant = Color(0xFF2A2825),
    )
    AppTheme.STARRY -> darkColorScheme(
        primary = Color(0xFFF4C94A),
        onPrimary = Color(0xFF1A1300),
        primaryContainer = Color(0xFF3A64B0),
        onPrimaryContainer = Color.White,
        secondary = Color(0xFF8FB3E0),
        onSecondary = Night,
        secondaryContainer = Color(0xFF3A64B0),
        onSecondaryContainer = Color.White,
        background = Color.Transparent,
        onBackground = Color(0xFFEEF3FF),
        surface = Night,
        onSurface = Color(0xFFEEF3FF),
        onSurfaceVariant = Color(0xFFC9D6EE),
        surfaceContainerHighest = Color(0xFF102A66).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFF22305A),
        outline = Color(0xFF8FB3E0),
        outlineVariant = Color(0x663A64B0),
    )
    AppTheme.AURORA -> darkColorScheme(
        primary = Color(0xFF6CF5C8),
        onPrimary = Color(0xFF002A1D),
        primaryContainer = Color(0xFF1F6E6A),
        onPrimaryContainer = Color.White,
        secondary = Color(0xFFB79CFF),
        onSecondary = Color(0xFF1C0F3D),
        secondaryContainer = Color(0xFF2B5F6E),
        onSecondaryContainer = Color.White,
        background = Color.Transparent,
        onBackground = Color(0xFFEAF7F4),
        surface = AuroraNight,
        onSurface = Color(0xFFEAF7F4),
        onSurfaceVariant = Color(0xFFB4D2CC),
        surfaceContainerHighest = Color(0xFF0A1A2A).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFF1C2E3A),
        outline = Color(0xFF6CF5C8),
        outlineVariant = Color(0x662B5F6E),
    )
    AppTheme.VITRUVIAN -> lightColorScheme(
        primary = Color(0xFF7A4A1E),
        onPrimary = Color(0xFFF7EEDB),
        primaryContainer = Color(0xFFDCC59C),
        onPrimaryContainer = Color(0xFF2E2012),
        secondary = Color(0xFF6B4F2A),
        onSecondary = Color(0xFFF7EEDB),
        secondaryContainer = Color(0xFFDCC59C),
        onSecondaryContainer = Color(0xFF2E2012),
        background = Color.Transparent,
        onBackground = Color(0xFF2E2012),
        surface = Color(0xFFF3E7CC),
        onSurface = Color(0xFF2E2012),
        onSurfaceVariant = Color(0xFF55402A),
        surfaceContainerHighest = Color(0xFFF8EFDA).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFFE4D3AE),
        outline = Color(0xFF8B6B45),
        outlineVariant = Color(0x668B6B45),
    )
    AppTheme.BOOK -> lightColorScheme(
        primary = Color(0xFF7A2E1F),
        onPrimary = Color(0xFFF7EEDB),
        primaryContainer = Color(0xFFD9C29A),
        onPrimaryContainer = Color(0xFF2E2012),
        secondary = Color(0xFF6B4F2A),
        onSecondary = Color(0xFFF7EEDB),
        secondaryContainer = Color(0xFFD9C29A),
        onSecondaryContainer = Color(0xFF2E2012),
        background = Color.Transparent,
        onBackground = Color(0xFF3B2A1A),
        surface = Color(0xFFF1E4C6),
        onSurface = Color(0xFF3B2A1A),
        onSurfaceVariant = Color(0xFF5E4A30),
        surfaceContainerHighest = Color(0xFFF7EDD5).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFFE2D0A8),
        outline = Color(0xFF8B6B45),
        outlineVariant = Color(0x668B6B45),
    )
    AppTheme.SPACE -> darkColorScheme(
        primary = Color(0xFFC8B8FF),
        onPrimary = Color(0xFF1C1240),
        primaryContainer = Color(0xFF4B3A9C),
        onPrimaryContainer = Color.White,
        secondary = Color(0xFF8FD3E8),
        onSecondary = Color(0xFF06222C),
        secondaryContainer = Color(0xFF2B4C6E),
        onSecondaryContainer = Color.White,
        background = Color.Transparent,
        onBackground = Color(0xFFEDEBFF),
        surface = Color(0xFF05061A),
        onSurface = Color(0xFFEDEBFF),
        onSurfaceVariant = Color(0xFFC9C3EA),
        surfaceContainerHighest = Color(0xFF0A0B22).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFF1E1B3E),
        outline = Color(0xFFC8B8FF),
        outlineVariant = Color(0x664B3A9C),
    )
    AppTheme.HAVEN -> when (HavenLake.part()) {
        HavenLake.Part.MORNING -> calmScheme(false, 0xFF774860, 0xFFFFFBF7, 0xFF3A3350, 0xFF5E5672, cardOpacity.coerceAtMost(0.72f))
        HavenLake.Part.AFTERNOON -> calmScheme(false, 0xFF255750, 0xFFFCFBF5, 0xFF24363A, 0xFF4C6064, cardOpacity.coerceAtMost(0.72f))
        else -> if (HavenLake.dark()) calmScheme(true, 0xFFE9BD73, 0xFF1C2546, 0xFFF2EAD8, 0xFFC3BDB0, cardOpacity.coerceAtMost(0.7f))
        else calmScheme(false, 0xFF8A5A3E, 0xFFFFF8F0, 0xFF3A2E28, 0xFF5E5048, cardOpacity.coerceAtMost(0.72f))
    }
    AppTheme.WATER -> darkColorScheme(
        primary = Color(0xFFFFD39A),
        onPrimary = Color(0xFF2B1A05),
        primaryContainer = Color(0xFF7A4E2A),
        onPrimaryContainer = Color.White,
        secondary = Color(0xFFE6A6B0),
        onSecondary = Color(0xFF2E1218),
        secondaryContainer = Color(0xFF26405E),
        onSecondaryContainer = Color.White,
        background = Color.Transparent,
        onBackground = Color(0xFFF4EEE8),
        surface = Color(0xFF0B1A30),
        onSurface = Color(0xFFF4EEE8),
        onSurfaceVariant = Color(0xFFD9CFC8),
        surfaceContainerHighest = Color(0xFF0B1A30).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFF1C2C44),
        outline = Color(0xFFFFD39A),
        outlineVariant = Color(0x667A4E2A),
    )
    AppTheme.RAIN -> darkColorScheme(
        primary = Color(0xFFC9DCEB),
        onPrimary = Color(0xFF14202A),
        primaryContainer = Color(0xFF3E5566),
        onPrimaryContainer = Color.White,
        secondary = Color(0xFFB7C4CC),
        onSecondary = Color(0xFF1A2228),
        secondaryContainer = Color(0xFF3A4650),
        onSecondaryContainer = Color.White,
        background = Color.Transparent,
        onBackground = Color(0xFFF1F4F6),
        surface = Color(0xFF263038),
        onSurface = Color(0xFFF1F4F6),
        onSurfaceVariant = Color(0xFFD4DCE1),
        surfaceContainerHighest = Color(0xFF263038).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFF34404A),
        outline = Color(0xFFC9DCEB),
        outlineVariant = Color(0x663E5566),
    )
    AppTheme.RAIN_NIGHT -> darkColorScheme(
        primary = Color(0xFFFFC27A),
        onPrimary = Color(0xFF2B1A05),
        primaryContainer = Color(0xFF5A4030),
        onPrimaryContainer = Color.White,
        secondary = Color(0xFF9CC8EC),
        onSecondary = Color(0xFF0C1D2C),
        secondaryContainer = Color(0xFF2A3A55),
        onSecondaryContainer = Color.White,
        background = Color.Transparent,
        onBackground = Color(0xFFF2EEF0),
        surface = Color(0xFF141A2A),
        onSurface = Color(0xFFF2EEF0),
        onSurfaceVariant = Color(0xFFD2CCD6),
        surfaceContainerHighest = Color(0xFF141A2A).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFF242C40),
        outline = Color(0xFFFFC27A),
        outlineVariant = Color(0x665A4030),
    )
    AppTheme.NOOK -> calmScheme(true, 0xFFF3A957, 0xFF1A120D, 0xFFFFF4E6, 0xFFE3CDB4, cardOpacity)
    AppTheme.ONE_LINE -> calmScheme(false, 0xFF8A5A3A, 0xFFF5F0E6, 0xFF1E1B18, 0xFF4A4440, cardOpacity)
    AppTheme.CYANOTYPE -> calmScheme(true, 0xFFBFD6F2, 0xFF0E2C5A, 0xFFF2F5FB, 0xFFC9D6EA, cardOpacity)
    AppTheme.PUPPETS -> calmScheme(true, 0xFFF3B562, 0xFF3C1A0A, 0xFFFFF0DC, 0xFFE6D2BC, cardOpacity)
    AppTheme.NEON -> calmScheme(true, 0xFFFF6FC0, 0xFF0C0814, 0xFFF4ECFF, 0xFFD6CCE6, cardOpacity)
    AppTheme.WOODCUT -> calmScheme(true, 0xFFE8C27A, 0xFF14100D, 0xFFEFE6D2, 0xFFD4C8B2, cardOpacity)
    AppTheme.ENGRAVING -> calmScheme(false, 0xFF7A4E2A, 0xFFF2E9D5, 0xFF21180F, 0xFF4E4234, cardOpacity)
    AppTheme.DECO -> calmScheme(true, 0xFFD9B25F, 0xFF08090E, 0xFFF6E6BF, 0xFFD8CCAE, cardOpacity)
    AppTheme.MANUSCRIPT -> calmScheme(false, 0xFF9E2A1E, 0xFFEEE0BF, 0xFF1B1410, 0xFF4A3C30, cardOpacity)
    AppTheme.RISO -> calmScheme(false, 0xFFD8436F, 0xFFF4EDDC, 0xFF1D2A55, 0xFF3E4A72, cardOpacity)
    AppTheme.SUNSET -> calmScheme(true, 0xFFFFB070, 0xFF160A18, 0xFFFFF2E0, 0xFFE6D2C4, cardOpacity)
    AppTheme.INK_WASH -> calmScheme(false, 0xFFA8322A, 0xFFF2EBDB, 0xFF2A2622, 0xFF55504A, cardOpacity)
    AppTheme.FIREFLY_SHAPES -> calmScheme(true, 0xFFE4F59A, 0xFF08100A, 0xFFEEF3DC, 0xFFC8D2BC, cardOpacity)
    AppTheme.WIND -> calmScheme(false, 0xFFB5452F, 0xFFEFE4CC, 0xFF1C283E, 0xFF44506A, cardOpacity)
    AppTheme.GLASS -> calmScheme(true, 0xFFE8B04A, 0xFF14100C, 0xFFF2E8D8, 0xFFD6CCBC, cardOpacity)
    AppTheme.WOODBLOCK -> calmScheme(false, 0xFFB23A2A, 0xFFEFE3C8, 0xFF1D1A17, 0xFF4C463E, cardOpacity)
    AppTheme.LIGHTBOX -> calmScheme(true, 0xFFF0B060, 0xFF28140C, 0xFFFFF4E0, 0xFFE0CCB4, cardOpacity)
    AppTheme.BOOKSHOP -> calmScheme(true, 0xFFD8B56A, 0xFF0B1020, 0xFFFFF2E2, 0xFFE3D2BC, cardOpacity)
    AppTheme.ATTIC -> calmScheme(true, 0xFFF3B562, 0xFF21150D, 0xFFFFF0DC, 0xFFE6D2BC, cardOpacity)
    AppTheme.MOORS -> calmScheme(true, 0xFFE09A68, 0xFF1E1C34, 0xFFF6ECF2, 0xFFD8CCDA, cardOpacity)
    AppTheme.RABBIT_HOLE -> calmScheme(true, 0xFFE6A040, 0xFF1A0F08, 0xFFFFF2E2, 0xFFE3CDB4, cardOpacity)
    AppTheme.STUDY -> calmScheme(true, 0xFFC9A050, 0xFF1C2A22, 0xFFF2EBDA, 0xFFD6CCB8, cardOpacity)
    AppTheme.SECRET_GARDEN -> calmScheme(false, 0xFFB8344A, 0xFFF4E8CC, 0xFF1F2A18, 0xFF46503C, cardOpacity)
    AppTheme.WIZARD -> calmScheme(true, 0xFFE8B860, 0xFF11131E, 0xFFF4EEDF, 0xFFD4CCBC, cardOpacity)
    AppTheme.EVEY -> calmScheme(true, 0xFFE8B070, 0xFF2C1C12, 0xFFFFF2E2, 0xFFE6D2BC, cardOpacity)
    AppTheme.MELTING -> calmScheme(true, 0xFFF2C46A, 0xFF2A1A10, 0xFFFFF4E2, 0xFFE6D2BC, cardOpacity)
    AppTheme.NIGHT_TRAIN -> calmScheme(true, 0xFFE0B878, 0xFF22120C, 0xFFF6E8CF, 0xFFDCC8A6, cardOpacity)
    AppTheme.LIGHTHOUSE -> calmScheme(true, 0xFFF2D08A, 0xFF08101C, 0xFFE9F0F7, 0xFFB9C8D8, cardOpacity)
    AppTheme.LIBRARY -> calmScheme(true, 0xFFF6CD8E, 0xFF1C1428, 0xFFF8F0E4, 0xFFD2C6D6, cardOpacity)
    AppTheme.ORRERY -> calmScheme(true, 0xFFD9B060, 0xFF1C160E, 0xFFF3E3C3, 0xFFD4BF98, cardOpacity)
    AppTheme.WHALE -> calmScheme(true, 0xFF9FD4E6, 0xFF041422, 0xFFE4F2F6, 0xFFA9CBD6, cardOpacity)
    AppTheme.MORNING -> calmScheme(false, 0xFF9A5A2E, 0xFFFFF8EC, 0xFF4A301C, 0xFF6E5038, cardOpacity)
    AppTheme.CRANES -> calmScheme(false, 0xFFB0604A, 0xFFFFFCF7, 0xFF4A4038, 0xFF6E645A, cardOpacity)
    AppTheme.WORDS -> calmScheme(true, 0xFFFFB46A, 0xFF14102A, 0xFFF4E8D6, 0xFFE2CFB4, cardOpacity)
    AppTheme.AFFIRM -> calmScheme(true, 0xFFF6C4B8, 0xFF3A2A48, 0xFFFFF7F0, 0xFFE8D6E4, cardOpacity)
    AppTheme.YOU_ARE -> calmScheme(true, 0xFFF2A7B8, 0xFF4A1E2C, 0xFFFFF2F0, 0xFFF0D0D6, cardOpacity)
    AppTheme.IRON_HOUR -> calmScheme(true, 0xFFE8572E, 0xFF101012, 0xFFEEEAE4, 0xFFC9C2B8, cardOpacity)
    AppTheme.PAPA_BOIS -> calmScheme(true, 0xFFD8E88A, 0xFF0B2012, 0xFFEFF7E6, 0xFFC6D8BC, cardOpacity)
    AppTheme.LA_DIABLESSE -> calmScheme(true, 0xFFE9B7A0, 0xFF121A38, 0xFFF0F2FF, 0xFFC9D0EA, cardOpacity)
    AppTheme.SOUCOUYANT -> calmScheme(true, 0xFFFFAE70, 0xFF1E1230, 0xFFFFF0E4, 0xFFE2CCD0, cardOpacity)
    AppTheme.DIVALI -> calmScheme(true, 0xFFFFC873, 0xFF1C0E14, 0xFFFFF3E2, 0xFFE6CFBC, cardOpacity)
    AppTheme.NIGHT_DRIVE -> calmScheme(true, 0xFFFFB46A, 0xFF0B1026, 0xFFFFFFFF, 0xFFD6D4E4, cardOpacity)
    AppTheme.TERMINAL -> calmScheme(true, 0xFF6EFFAA, 0xFF020A06, 0xFFE6FFEE, 0xFFA8D8B8, cardOpacity)
    AppTheme.CHAKRA -> calmScheme(true, 0xFFC89CFF, 0xFF0C0A24, 0xFFF4EEFF, 0xFFD2C8EE, cardOpacity)
    AppTheme.LOTUS -> calmScheme(true, 0xFFF39FB9, 0xFF2E2742, 0xFFFFF4F6, 0xFFE8D4DE, cardOpacity)
    AppTheme.OM -> calmScheme(true, 0xFFF4C45A, 0xFF260909, 0xFFFFF2E0, 0xFFE8D0B4, cardOpacity)
    AppTheme.ASHRAM -> calmScheme(true, 0xFFE8B860, 0xFF1C1C30, 0xFFFFF4EC, 0xFFDCD2D4, cardOpacity)
    AppTheme.YANTRA -> calmScheme(true, 0xFFF0C464, 0xFF0B1030, 0xFFFFF4E0, 0xFFDCD2BC, cardOpacity)
    AppTheme.SNOW -> calmScheme(true, 0xFFE6D2EE, 0xFF141A30, 0xFFF4F2FA, 0xFFD2CCE0, cardOpacity)
    AppTheme.CANDLE -> calmScheme(true, 0xFFFFC27A, 0xFF140C06, 0xFFFFF4E6, 0xFFE3CDB4, cardOpacity)
    AppTheme.FIREFLIES -> calmScheme(true, 0xFFE4F59A, 0xFF0C1A24, 0xFFEFF6EC, 0xFFC4D6C6, cardOpacity)
    AppTheme.LAVENDER -> calmScheme(true, 0xFFE3C8F5, 0xFF241B30, 0xFFF6F0FA, 0xFFD8CCE0, cardOpacity)
    AppTheme.CLOUDS -> calmScheme(false, 0xFF3E6E9E, 0xFFF4F8FC, 0xFF24364A, 0xFF4A5E74, cardOpacity)
    AppTheme.WAVES -> calmScheme(true, 0xFFFFD9A0, 0xFF2A2030, 0xFFFFF6EE, 0xFFE6D6CC, cardOpacity)
    AppTheme.BAMBOO -> calmScheme(false, 0xFF3F6E33, 0xFFF2F7EE, 0xFF1F3324, 0xFF45604A, cardOpacity)
    AppTheme.BLOSSOM -> calmScheme(false, 0xFFB0446A, 0xFFFBF1F5, 0xFF4A2A38, 0xFF6E4A5A, cardOpacity)
    AppTheme.MOUNTAINS -> calmScheme(true, 0xFFF3C9A4, 0xFF2B2A38, 0xFFF4EEF2, 0xFFD6CCD6, cardOpacity)
    AppTheme.LANTERNS -> calmScheme(true, 0xFFFFC27A, 0xFF141A3A, 0xFFFFF4E6, 0xFFDCD2C8, cardOpacity)
    AppTheme.P_TETONS -> calmScheme(true, 0xFFF2D49A, 0xFF1E2A33, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_MAROON -> calmScheme(true, 0xFFF2D49A, 0xFF1F2A2A, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_BIGSUR -> calmScheme(true, 0xFFBFD8F2, 0xFF14223A, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_MONUMENT -> calmScheme(true, 0xFFF2C08A, 0xFF2E1A14, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_LAKEDUSK -> calmScheme(true, 0xFFF2B8A8, 0xFF1C1A20, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_AUTUMN -> calmScheme(true, 0xFFF2C46A, 0xFF2A2418, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_SNOW -> calmScheme(true, 0xFFCFE0F5, 0xFF1A2230, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_SUNFLOWERS -> calmScheme(true, 0xFFF7D454, 0xFF1A2414, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.P_PLAINS -> calmScheme(true, 0xFFF2C46A, 0xFF2A2214, 0xFFFFFFFF, 0xFFE4E0D8, cardOpacity)
    AppTheme.L_BLOSSOM -> calmScheme(true, 0xFFF5C6D6, 0xFF2A2430, 0xFFFFFFFF, 0xFFE6DCE2, cardOpacity)
    AppTheme.L_LANTERNS -> calmScheme(true, 0xFFFFC27A, 0xFF121A2C, 0xFFFFF4E6, 0xFFD8D2CC, cardOpacity)
    AppTheme.L_MEADOW -> calmScheme(true, 0xFFF7D454, 0xFF1E2614, 0xFFFFFFFF, 0xFFE2E6D8, cardOpacity)
    AppTheme.L_CANDLE -> calmScheme(true, 0xFFFFC27A, 0xFF140C06, 0xFFFFF4E6, 0xFFE3CDB4, cardOpacity)
    AppTheme.L_SPACE -> calmScheme(true, 0xFFF2C48A, 0xFF0E0A18, 0xFFFFFFFF, 0xFFDCD4E4, cardOpacity)
    AppTheme.L_BAR -> calmScheme(true, 0xFF78FF8C, 0xFF07110D, 0xFFFFF2E2, 0xFFD6DCCB, cardOpacity)
    AppTheme.L_KISS -> calmScheme(true, 0xFFE8C766, 0xFF2B2112, 0xFFFFF6E0, 0xFFE0D3B5, cardOpacity)
    AppTheme.LEAVES -> calmScheme(true, 0xFFF2B266, 0xFF3A2414, 0xFFFFF4E6, 0xFFE6D2BC, cardOpacity)
    AppTheme.SEA -> calmScheme(true, 0xFF9FE3F2, 0xFF082A40, 0xFFEFFAFF, 0xFFC4DCE6, cardOpacity)
    AppTheme.DROP -> calmScheme(true, 0xFFF2B66B, 0xFF0A1A24, 0xFFF0F2F0, 0xFFC9D3D6, cardOpacity)
    AppTheme.JELLY -> calmScheme(true, 0xFF8FD6FF, 0xFF030A14, 0xFFEEF4FA, 0xFFBFCCDA, cardOpacity)
    AppTheme.ZEN -> calmScheme(true, 0xFFF0B98C, 0xFF2A1E14, 0xFFF3EEE4, 0xFFD8C9B2, cardOpacity)
    AppTheme.BUTTERFLY, AppTheme.PINKFLIES -> lightColorScheme(
        primary = Color(0xFFC2185B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF8BBD9),
        onPrimaryContainer = Color(0xFF4A1C33),
        secondary = Color(0xFF8E3A8C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF3C6EC),
        onSecondaryContainer = Color(0xFF4A1C33),
        background = Color.Transparent,
        onBackground = Color(0xFF4A1C33),
        surface = Color(0xFFFFE4F0),
        onSurface = Color(0xFF4A1C33),
        onSurfaceVariant = Color(0xFF7A3E5C),
        surfaceContainerHighest = Color(0xFFFFF1F7).copy(alpha = cardOpacity),
        surfaceVariant = Color(0xFFF8D3E4),
        outline = Color(0xFFC2185B),
        outlineVariant = Color(0x66C2185B),
    )
}

/** A colour scheme for a calm theme from its accent, card colour and text colours. */
private fun calmScheme(dark: Boolean, accent: Long, card: Long, text: Long, textVariant: Long, cardOpacity: Float): ColorScheme {
    val a = Color(accent)
    val c = Color(card)
    val on = Color(text)
    val onVariant = Color(textVariant)
    return if (dark) darkColorScheme(
        primary = a, onPrimary = c, primaryContainer = a.copy(alpha = 0.35f), onPrimaryContainer = on,
        secondary = onVariant, onSecondary = c, secondaryContainer = a.copy(alpha = 0.25f), onSecondaryContainer = on,
        background = Color.Transparent, onBackground = on, surface = c, onSurface = on, onSurfaceVariant = onVariant,
        surfaceContainerHighest = c.copy(alpha = cardOpacity), surfaceVariant = c.copy(alpha = 0.8f),
        outline = a, outlineVariant = a.copy(alpha = 0.4f),
    ) else lightColorScheme(
        primary = a, onPrimary = Color.White, primaryContainer = a.copy(alpha = 0.25f), onPrimaryContainer = on,
        secondary = onVariant, onSecondary = Color.White, secondaryContainer = a.copy(alpha = 0.2f), onSecondaryContainer = on,
        background = Color.Transparent, onBackground = on, surface = c, onSurface = on, onSurfaceVariant = onVariant,
        surfaceContainerHighest = c.copy(alpha = cardOpacity), surfaceVariant = c.copy(alpha = 0.8f),
        outline = a, outlineVariant = a.copy(alpha = 0.4f),
    )
}

/** Night themes get a soft shadow under all text so it reads over the painting; the book page gets serif type. */
fun AppTheme.typography(base: Typography): Typography = when (this) {
    AppTheme.CLASSIC -> base
    AppTheme.BLACK -> base.map(headings = { it.copy(fontFamily = BookSerif) }, all = { it })
    AppTheme.HAVEN -> base.map(
        headings = { it.copy(fontFamily = BookSerif) },
        all = { if (HavenLake.dark()) it.copy(shadow = Shadow(Color(0x99000000), Offset(0f, 1f), 6f)) else it },
    )
    AppTheme.STARRY, AppTheme.AURORA, AppTheme.SPACE, AppTheme.WATER, AppTheme.RAIN, AppTheme.RAIN_NIGHT, AppTheme.NOOK,
    AppTheme.CYANOTYPE, AppTheme.PUPPETS, AppTheme.NEON, AppTheme.WOODCUT, AppTheme.DECO, AppTheme.SUNSET, AppTheme.FIREFLY_SHAPES, AppTheme.GLASS, AppTheme.LIGHTBOX,
    AppTheme.BOOKSHOP, AppTheme.ATTIC, AppTheme.MOORS, AppTheme.RABBIT_HOLE, AppTheme.STUDY, AppTheme.WIZARD, AppTheme.EVEY, AppTheme.MELTING, AppTheme.NIGHT_DRIVE, AppTheme.TERMINAL, AppTheme.CHAKRA, AppTheme.LOTUS, AppTheme.OM, AppTheme.ASHRAM, AppTheme.YANTRA, AppTheme.NIGHT_TRAIN, AppTheme.LIGHTHOUSE, AppTheme.ORRERY, AppTheme.WHALE, AppTheme.WORDS, AppTheme.AFFIRM, AppTheme.YOU_ARE, AppTheme.IRON_HOUR, AppTheme.PAPA_BOIS, AppTheme.LA_DIABLESSE, AppTheme.SOUCOUYANT, AppTheme.DIVALI, AppTheme.LIBRARY,
    AppTheme.SNOW, AppTheme.CANDLE, AppTheme.FIREFLIES, AppTheme.LAVENDER, AppTheme.WAVES, AppTheme.DROP, AppTheme.JELLY, AppTheme.MOUNTAINS, AppTheme.LANTERNS, AppTheme.LEAVES, AppTheme.SEA, AppTheme.P_TETONS, AppTheme.P_MAROON, AppTheme.P_BIGSUR, AppTheme.P_MONUMENT, AppTheme.P_LAKEDUSK, AppTheme.P_AUTUMN, AppTheme.P_SNOW, AppTheme.P_SUNFLOWERS, AppTheme.P_PLAINS, AppTheme.L_BLOSSOM, AppTheme.L_LANTERNS, AppTheme.L_MEADOW, AppTheme.L_CANDLE, AppTheme.L_SPACE, AppTheme.L_BAR, AppTheme.L_KISS -> base.map(
        headings = { it.copy(fontFamily = BookSerif) },
        all = { it.copy(shadow = Shadow(Color(0xE6000000), Offset(0f, 2f), 8f)) },
    )
    AppTheme.BOOK -> base.map(headings = { it }, all = { it.copy(fontFamily = BookSerif) })
    AppTheme.BUTTERFLY, AppTheme.PINKFLIES, AppTheme.CLOUDS, AppTheme.BAMBOO, AppTheme.ZEN, AppTheme.BLOSSOM, AppTheme.VITRUVIAN,
    AppTheme.ONE_LINE, AppTheme.ENGRAVING, AppTheme.MANUSCRIPT, AppTheme.RISO, AppTheme.INK_WASH, AppTheme.WIND, AppTheme.WOODBLOCK, AppTheme.SECRET_GARDEN, AppTheme.MORNING, AppTheme.CRANES -> base.map(headings = { it.copy(fontFamily = BookSerif) }, all = { it })
}

private fun Typography.map(headings: (TextStyle) -> TextStyle, all: (TextStyle) -> TextStyle) = Typography(
    displayLarge = all(headings(displayLarge)),
    displayMedium = all(headings(displayMedium)),
    displaySmall = all(headings(displaySmall)),
    headlineLarge = all(headings(headlineLarge)),
    headlineMedium = all(headings(headlineMedium)),
    headlineSmall = all(headings(headlineSmall)),
    titleLarge = all(headings(titleLarge)),
    titleMedium = all(headings(titleMedium)),
    titleSmall = all(titleSmall),
    bodyLarge = all(bodyLarge),
    bodyMedium = all(bodyMedium),
    bodySmall = all(bodySmall),
    labelLarge = all(labelLarge),
    labelMedium = all(labelMedium),
    labelSmall = all(labelSmall),
)

/** Draws the theme's background behind the whole app. */
@Composable
fun ThemedBackground(theme: AppTheme, animate: Boolean, auroraIntensity: Float = 1f) {
    ThemeArtwork(theme, animate, auroraIntensity)
    // A new quote wakes the painted, photographed and shader scenes (the drawn ones wake themselves).
    if (animate && WakeArt.has(theme)) WakeOverlay(theme)
    if (animate && VincentVisits.calls(theme, app = true)) VincentOverlay(theme)
}

/** Draws Van Gogh's visit to [theme] (see [VincentVisits]) over its artwork while there is one. */
@Composable
private fun VincentOverlay(theme: AppTheme) {
    val visit by VincentVisits.inApp
    val v = visit?.takeIf { it.theme == theme } ?: return
    val context = androidx.compose.ui.platform.LocalContext.current
    val u = remember(v) { mutableFloatStateOf(VincentVisits.progress(v)) }
    LaunchedEffect(v) {
        while (u.floatValue >= 0f) withFrameNanos { u.floatValue = VincentVisits.progress(v) }
    }
    if (u.floatValue < 0f) return
    Canvas(Modifier.fillMaxSize()) {
        val t = u.floatValue
        drawIntoCanvas { VincentVisits.draw(context, theme, it.nativeCanvas, size.width, size.height, t, v.up) }
    }
}

/** Plays [theme]'s wake (see [QuoteWake]) over its artwork each time the app shows a new quote. */
@Composable
private fun WakeOverlay(theme: AppTheme) {
    val start by QuoteWake.appStart
    val u = remember { mutableFloatStateOf(-1f) }
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(start) {
        if (start == 0L) return@LaunchedEffect
        val began = withFrameNanos { it }
        while (true) {
            val p = withFrameNanos { now -> clock.floatValue = (now - began) / 1e9f; QuoteWake.progress(start) }
            u.floatValue = p
            if (p < 0f) break
        }
    }
    if (u.floatValue < 0f) return
    Canvas(Modifier.fillMaxSize()) {
        val w = u.floatValue
        drawIntoCanvas { WakeArt.draw(theme, it.nativeCanvas, size.width, size.height, w, clock.floatValue, density) }
    }
}

@Composable
private fun ThemeArtwork(theme: AppTheme, animate: Boolean, auroraIntensity: Float) {
    when (theme) {
        AppTheme.CLASSIC -> Unit
        AppTheme.BLACK -> Box(Modifier.fillMaxSize().background(Color.Black))
        AppTheme.STARRY -> StarryBackground(animate)
        AppTheme.VITRUVIAN -> VitruvianBackground(animate)
        AppTheme.AURORA -> AuroraBackground(animate, auroraIntensity)
        AppTheme.BOOK -> CalmBackground(theme, animate)
        AppTheme.PINKFLIES -> ButterflyBackground(animate)
        AppTheme.BUTTERFLY, AppTheme.ONE_LINE, AppTheme.CYANOTYPE, AppTheme.PUPPETS, AppTheme.NEON, AppTheme.WOODCUT, AppTheme.ENGRAVING, AppTheme.DECO, AppTheme.MANUSCRIPT, AppTheme.RISO, AppTheme.SUNSET, AppTheme.INK_WASH, AppTheme.FIREFLY_SHAPES, AppTheme.WIND, AppTheme.GLASS, AppTheme.WOODBLOCK, AppTheme.LIGHTBOX,
        AppTheme.BOOKSHOP, AppTheme.ATTIC, AppTheme.MOORS, AppTheme.RABBIT_HOLE, AppTheme.STUDY, AppTheme.SECRET_GARDEN, AppTheme.WIZARD, AppTheme.EVEY, AppTheme.MELTING, AppTheme.NIGHT_DRIVE, AppTheme.TERMINAL, AppTheme.CHAKRA, AppTheme.LOTUS, AppTheme.OM, AppTheme.ASHRAM, AppTheme.YANTRA, AppTheme.L_BAR,
        AppTheme.NIGHT_TRAIN, AppTheme.LIGHTHOUSE, AppTheme.ORRERY, AppTheme.WHALE, AppTheme.MORNING, AppTheme.CRANES, AppTheme.WORDS, AppTheme.AFFIRM, AppTheme.YOU_ARE, AppTheme.IRON_HOUR, AppTheme.PAPA_BOIS, AppTheme.LA_DIABLESSE, AppTheme.SOUCOUYANT, AppTheme.DIVALI, AppTheme.HAVEN, AppTheme.LIBRARY -> SketchBackground(theme, animate)
        AppTheme.SPACE -> SpaceBackground(animate)
        AppTheme.WATER -> WaterBackground(animate)
        AppTheme.DROP -> DropBackground(animate)
        AppTheme.JELLY -> JellyBackground(animate)
        AppTheme.RAIN -> RainBackground(animate, night = false)
        AppTheme.RAIN_NIGHT -> RainBackground(animate, night = true)
        AppTheme.NOOK -> NookBackground(animate)
        AppTheme.SNOW, AppTheme.CANDLE, AppTheme.FIREFLIES, AppTheme.LAVENDER, AppTheme.CLOUDS, AppTheme.WAVES, AppTheme.BAMBOO, AppTheme.ZEN, AppTheme.BLOSSOM, AppTheme.MOUNTAINS, AppTheme.LANTERNS, AppTheme.LEAVES, AppTheme.SEA, AppTheme.P_TETONS, AppTheme.P_MAROON, AppTheme.P_BIGSUR, AppTheme.P_MONUMENT, AppTheme.P_LAKEDUSK, AppTheme.P_AUTUMN, AppTheme.P_SNOW, AppTheme.P_SUNFLOWERS, AppTheme.P_PLAINS, AppTheme.L_BLOSSOM, AppTheme.L_LANTERNS, AppTheme.L_MEADOW, AppTheme.L_CANDLE, AppTheme.L_SPACE, AppTheme.L_KISS -> CalmBackground(theme, animate)
    }
}

@Composable
private fun RainBackground(animate: Boolean, night: Boolean) {
    // If the GPU can't build the shader, show the still rain rather than fail.
    val shader = if (animate && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { runCatching { RuntimeShader(RainArt.SHADER) }.getOrNull() }
    } else {
        null
    }
    if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RainOnGlass(shader, night)
    } else {
        Image(
            painter = painterResource(if (night) R.drawable.rain_night_still else R.drawable.rain_still),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun RainOnGlass(shader: RuntimeShader, night: Boolean) {
    val scene = ImageBitmap.imageResource(if (night) R.drawable.rain_night_scene else R.drawable.rain_scene)
    val fog = ImageBitmap.imageResource(if (night) R.drawable.rain_night_fog else R.drawable.rain_fog)
    val sceneShader = remember(scene) { BitmapShader(scene.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    val fogShader = remember(fog) { BitmapShader(fog.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    val brush = remember(shader) { ShaderBrush(shader) }
    // A loop of 2π·1000 ms makes the value plain seconds.
    val time by rememberLoopAngle(2000f * PI.toFloat())
    Canvas(Modifier.fillMaxSize()) {
        RainArt.bind(
            shader, sceneShader, fogShader, scene.width, scene.height, size.width, size.height, time,
            streaks = if (night) 0f else 1f, lensLift = if (night) 0.6f else 0f,
        )
        drawRect(brush)
    }
}

@Composable
private fun DropBackground(animate: Boolean) {
    // If the GPU can't build the shader, show the still picture rather than fail.
    val shader = if (animate && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { runCatching { RuntimeShader(DropArt.SHADER) }.getOrNull() }
    } else {
        null
    }
    if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        FallingDrop(shader)
    } else {
        Image(
            painter = painterResource(R.drawable.drop_still),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun JellyBackground(animate: Boolean) {
    // If the GPU can't build the shader, show the still picture rather than fail.
    val shader = if (animate && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { runCatching { RuntimeShader(JellyArt.SHADER) }.getOrNull() }
    } else {
        null
    }
    if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        FallingDrop(shader)
    } else {
        Box(Modifier.fillMaxSize().background(Color(0xFF02060D))) {
            Image(
                painter = painterResource(R.drawable.jelly_still),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                // Fit, not crop, so a wide screen keeps the whole jellyfish in a wider dark.
                contentScale = ContentScale.Fit,
            )
        }
    }
}

/** Draws a time-driven GPU scene (the drop, the jellyfish): uniforms res and time, in seconds. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun FallingDrop(shader: RuntimeShader) {
    val brush = remember(shader) { ShaderBrush(shader) }
    // A loop of 2π·1000 ms makes the value plain seconds.
    val time by rememberLoopAngle(2000f * PI.toFloat())
    Canvas(Modifier.fillMaxSize()) {
        shader.setFloatUniform("res", size.width, size.height)
        shader.setFloatUniform("time", time % 3600f)
        drawRect(brush)
    }
}

@Composable
private fun WaterBackground(animate: Boolean) {
    // If the GPU can't build the shader, show the still water rather than fail.
    val shader = if (animate && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember { runCatching { RuntimeShader(WaterArt.SHADER) }.getOrNull() }
    } else {
        null
    }
    if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RipplingWater(shader)
    } else {
        Image(
            painter = painterResource(R.drawable.water),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun RipplingWater(shader: RuntimeShader) {
    val brush = remember(shader) { ShaderBrush(shader) }
    // A loop of 2π·1000 ms makes the value plain seconds; every wave repeats in LOOP_SECONDS.
    val time by rememberLoopAngle(2000f * PI.toFloat())
    Canvas(Modifier.fillMaxSize()) {
        shader.setFloatUniform("res", size.width, size.height)
        shader.setFloatUniform("time", time % WaterArt.LOOP_SECONDS)
        drawRect(brush)
    }
}

@Composable
private fun SpaceBackground(animate: Boolean) {
    val nebula = ImageBitmap.imageResource(R.drawable.nebula).asAndroidBitmap()
    // A loop of 2π·1000 ms makes the value plain seconds.
    val time: State<Float> = if (animate) rememberLoopAngle(2000f * PI.toFloat()) else remember { mutableFloatStateOf(20f) }
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        drawIntoCanvas { SpaceArt.draw(it.nativeCanvas, size.width, size.height, t, density, nebula) }
    }
}

@Composable
private fun CalmBackground(theme: AppTheme, animate: Boolean) {
    // A loop of 2π·1000 ms makes the value plain seconds.
    val time: State<Float> = if (animate) rememberLoopAngle(2000f * PI.toFloat()) else remember(theme) { mutableFloatStateOf(CalmArt.stillTime(theme)) }
    val context = androidx.compose.ui.platform.LocalContext.current
    // before the first frame is drawn (cheap, and only the first call stores anything)
    CalmArt.attach(context)
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        // CalmArt never leaves the frame blank: a failed frame is retried, then shown as a plain sky.
        drawIntoCanvas { CalmArt.draw(theme, it.nativeCanvas, size.width, size.height, t, density) }
    }
}

/** A theme drawn in code ([SketchArt]); still themes show their chosen moment. */
@Composable
internal fun SketchBackground(theme: AppTheme, animate: Boolean) {
    // A loop of 2π·1000 ms makes the value plain seconds.
    val time: State<Float> = if (animate) rememberLoopAngle(2000f * PI.toFloat()) else remember(theme) { mutableFloatStateOf(SketchArt.stillTime(theme)) }
    // Evey is somewhere different in her evening each time.
    val from = remember(theme, animate) { if (theme == AppTheme.EVEY && animate) EveyPlan.shared.somewhere() else 0f }
    SketchArt.attach(androidx.compose.ui.platform.LocalContext.current)
    // A new quote wakes the scene; the moving clock keeps it redrawing meanwhile.
    val wake by QuoteWake.appStart
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        val u = if (animate) QuoteWake.progress(wake) else -1f
        drawIntoCanvas { SketchArt.draw(theme, it.nativeCanvas, size.width, size.height, from + t, u) }
    }
}

@Composable
private fun NookBackground(animate: Boolean) {
    // A loop of 2π·1000 ms makes the value plain seconds.
    val time: State<Float> = if (animate) rememberLoopAngle(2000f * PI.toFloat()) else remember { mutableFloatStateOf(4f) }
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        drawIntoCanvas { NookArt.draw(it.nativeCanvas, size.width, size.height, t, density) }
    }
}

/** Monarchs, glasswings and the pink storybook butterflies (see ButterflyArt). */
@Composable
private fun ButterflyBackground(animate: Boolean) {
    // A loop of 2π·1000 ms makes the value plain seconds.
    val time: State<Float> = if (animate) rememberLoopAngle(2000f * PI.toFloat()) else remember { mutableFloatStateOf(3f) }
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        drawIntoCanvas { ButterflyArt.draw(it.nativeCanvas, size.width, size.height, t, density) }
    }
}

/** The Vitruvian Man; when moving, the circle and square slowly brighten and fade, about one breath every nine seconds. */
@Composable
private fun VitruvianBackground(animate: Boolean) {
    Box(Modifier.fillMaxSize().background(Color(0xFFC9B48C))) {
        Image(
            painter = painterResource(R.drawable.vitruvian),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        if (animate) {
            val breath by androidx.compose.animation.core.rememberInfiniteTransition(label = "breath").animateFloat(
                initialValue = 0.12f,
                targetValue = 0.55f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(4500, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                    androidx.compose.animation.core.RepeatMode.Reverse,
                ),
                label = "glow",
            )
            Image(
                painter = painterResource(R.drawable.vitruvian_glow),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().then(Modifier.graphicsLayer { alpha = breath }),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun StarryBackground(animate: Boolean) {
    Box(Modifier.fillMaxSize().background(Night)) {
        // A phone whose graphics driver refuses the shader shows the still painting instead.
        val shader = if (animate && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            remember { runCatching { RuntimeShader(SWIRL_SHADER) }.getOrNull() }
        } else null
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SwirlingStarryNight(shader)
        } else {
            Image(
                painter = painterResource(R.drawable.starry_night),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
        }
        // The painting shows at the top and fades into night blue so the lists stay readable.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Night.copy(alpha = 0.13f),
                    0.32f to Night.copy(alpha = 0.6f),
                    0.52f to Night.copy(alpha = 0.95f),
                    0.7f to Night,
                )
            )
        )
    }
}

/**
 * Turns the big vortex and two of the stars gently back and forth and lets the brushstrokes
 * shimmer, in the sky only: [sky] is white where the sky is and black for the cypress, the hills and
 * the village, which stay still. Runs on the GPU and only while it is on screen.
 * [StarryStars] fills `stars` (x, y, radius, brightness) while the stars wake for a new quote: each
 * lit star's halo turns a little and its core flares warm.
 */
internal const val SWIRL_SHADER = """
uniform shader image;
uniform shader sky;
uniform float time;
uniform float k;
uniform float4 c0;
uniform float4 c1;
uniform float4 c2;
uniform float4 stars[12];

float2 swirl(float2 p, float4 c, float t) {
    float2 d = p - c.xy;
    float r = length(d) / c.z;
    float a = c.w * sin(t) * exp(-r * r);
    float ca = cos(a);
    float sa = sin(a);
    return c.xy + float2(ca * d.x - sa * d.y, sa * d.x + ca * d.y);
}

half4 main(float2 p) {
    float2 q = swirl(p, c0, time);
    q = swirl(q, c1, time + 1.3);
    q = swirl(q, c2, time + 2.6);
    for (int i = 0; i < 12; i++) {
        float4 s = stars[i];
        if (s.w > 0.0) {
            float2 d = q - s.xy;
            float r = length(d) / (s.z * 1.1);
            float a = 0.8 * s.w * exp(-r * r);
            q = s.xy + float2(cos(a) * d.x - sin(a) * d.y, sin(a) * d.x + cos(a) * d.y);
        }
    }
    q += float2(sin(p.y * k / 37.0 + time), cos(p.x * k / 41.0 + time)) * (3.0 / k);
    // Move only where both the point and the place it samples from are sky, so no tree or roof is smeared.
    float m = sky.eval(p).r * sky.eval(q).r;
    half4 col = mix(image.eval(p), image.eval(q), m);
    for (int i = 0; i < 12; i++) {
        float4 s = stars[i];
        if (s.w > 0.0) {
            float2 d = p - s.xy;
            float d2 = dot(d, d) / (s.z * s.z);
            float lum = clamp((col.r + col.g + col.b) / 3.0 * 1.6, 0.4, 1.4);
            col.rgb += half3(0.43, 0.37, 0.16) * (exp(-d2 * 1.2) * s.w * lum) + half3(0.16, 0.15, 0.07) * (exp(-d2 * 0.25) * s.w);
        }
    }
    return half4(clamp(col.rgb, 0.0, 1.0), col.a);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun SwirlingStarryNight(shader: RuntimeShader) {
    val image = ImageBitmap.imageResource(R.drawable.starry_night)
    val mask = ImageBitmap.imageResource(R.drawable.starry_sky)
    val bitmapShader = remember(image) {
        BitmapShader(image.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    val maskShader = remember(mask) {
        BitmapShader(mask.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    val time by rememberLoopAngle(6000f)
    val wake by QuoteWake.appStart
    val brush = remember(shader) { ShaderBrush(shader) }
    Canvas(Modifier.fillMaxSize()) {
        val bw = image.width.toFloat()
        val bh = image.height.toFloat()
        // Same framing as the still image: cover the screen, anchored at the top.
        val s = max(size.width / bw, size.height / bh)
        val tx = (size.width - bw * s) / 2f
        bitmapShader.setLocalMatrix(Matrix().apply { setScale(s, s); postTranslate(tx, 0f) })
        shader.setInputShader("image", bitmapShader)
        val ms = s * bw / mask.width
        maskShader.setLocalMatrix(Matrix().apply { setScale(ms, ms); postTranslate(tx, 0f) })
        shader.setInputShader("sky", maskShader)
        val iw = bw * s
        val ih = bh * s
        shader.setFloatUniform("time", time)
        shader.setFloatUniform("k", 900f / ih)
        shader.setFloatUniform("c0", tx + 0.47f * iw, 0.36f * ih, 0.167f * ih, 0.38f)
        shader.setFloatUniform("c1", tx + 0.30f * iw, 0.20f * ih, 0.067f * ih, 0.5f)
        shader.setFloatUniform("c2", tx + 0.62f * iw, 0.12f * ih, 0.061f * ih, 0.5f)
        // A new quote wakes the stars; [time] changing every frame keeps this redrawing meanwhile.
        val u = StarryStars.progress(wake)
        shader.setFloatUniform("stars", StarryStars.uniform(u, tx, 0f, iw, ih, size.width))
        drawRect(brush)
        if (u >= 0f) drawIntoCanvas { StarryStars.drawRings(it.nativeCanvas, u, tx, 0f, iw, ih, size.width) }
    }
}

/**
 * Seconds-based clock driven by the screen's frame clock. Unlike Compose's animation specs it keeps
 * running when battery saver or "Remove animations" sets the system animation scale to zero.
 * Returns an ever-growing angle (radians) that completes one cycle per [periodMs].
 */
@Composable
private fun rememberLoopAngle(periodMs: Float): State<Float> {
    val angle = remember { mutableFloatStateOf(0f) }
    // Read the speed each frame and add up small steps, so changing it never makes the scene jump.
    val speed by rememberUpdatedState(LocalMotionSpeed.current)
    LaunchedEffect(periodMs) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val ms = (now - last) / 1_000_000f
                // At most 30 frames a second: the scene only changes (and redraws) every 33 ms or so, which
                // looks the same for slow, calm motion and roughly halves the drawing work and battery use.
                if (ms >= FRAME_MS) {
                    last = now
                    angle.floatValue += ms.coerceAtMost(100f) * speed / periodMs * 2f * PI.toFloat()
                }
            }
        }
    }
    return angle
}

/** Moving backgrounds advance at most this often (30 frames a second, a little under 33.3 ms for display jitter). */
private const val FRAME_MS = 32f

/** The "Motion speed" setting (0.25–2), read by every moving background. */
val LocalMotionSpeed = compositionLocalOf { 1f }

private class Star(val x: Float, val y: Float, val r: Float, val a: Float, val phase: Float)

@Composable
private fun AuroraBackground(animate: Boolean, intensity: Float) {
    val time: State<Float> = if (animate) rememberLoopAngle(10000f) else remember { mutableFloatStateOf(1.2f) }
    val stars = remember {
        val rnd = Random(11)
        List(140) { Star(rnd.nextFloat(), rnd.nextFloat() * 0.75f, 0.6f + rnd.nextFloat() * 1.4f, 0.3f + rnd.nextFloat() * 0.7f, rnd.nextFloat() * 6.28f) }
    }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF02040C), Color(0xFF061024), Color(0xFF0A1A2C))))
            val t = time.value
            stars.forEach { st ->
                val twinkle = if (animate) 0.75f + 0.25f * sin(t * 6 + st.phase) else 1f
                drawCircle(Color.White.copy(alpha = st.a * twinkle), st.r * density, Offset(st.x * size.width, st.y * size.height))
            }
        }
        // The curtains of light: bright lower edges fading upwards, softened by blur.
        Canvas(Modifier.fillMaxSize().blur(18.dp)) {
            val t = time.value
            val w = size.width
            val h = size.height
            val ribbons = listOf(
                Triple(Color(0xFF46FFAA), 0.30f, 0f),
                Triple(Color(0xFF28D2DC), 0.38f, 1.7f),
                Triple(Color(0xFF965AFF), 0.22f, 3.1f),
            )
            ribbons.forEachIndexed { i, (color, base, phase) ->
                // Stronger lights are taller, wave more and glow brighter.
                val amp = h * (0.05f - 0.01f * i) * (0.8f + 0.2f * intensity)
                val tail = h * (0.22f - 0.04f * i) * (0.6f + 0.4f * intensity)
                val steps = 48
                val path = Path()
                for (j in 0..steps) {
                    val x = w * j / steps
                    val u = x / w * 2f * PI.toFloat()
                    val y = h * base + amp * sin(u * (1.1f + 0.5f * i) + phase + t * (1f + 0.3f * i)) +
                        amp * 0.4f * sin(u * 4.3f - t * 0.8f + phase)
                    if (j == 0) path.moveTo(x, y - tail) else path.lineTo(x, y - tail)
                }
                for (j in steps downTo 0) {
                    val x = w * j / steps
                    val u = x / w * 2f * PI.toFloat()
                    val y = h * base + amp * sin(u * (1.1f + 0.5f * i) + phase + t * (1f + 0.3f * i)) +
                        amp * 0.4f * sin(u * 4.3f - t * 0.8f + phase)
                    path.lineTo(x, y)
                }
                drawPath(
                    path,
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.75f to color.copy(alpha = (0.35f * intensity).coerceAtMost(0.8f)),
                        1f to color.copy(alpha = (0.75f * intensity).coerceAtMost(1f)),
                        startY = h * base - amp - tail,
                        endY = h * base + amp,
                    ),
                )
            }
        }
        // Darken the lower part so the settings below stay readable (less so for stronger lights).
        val shade = (1.25f - 0.25f * intensity).coerceIn(0.75f, 1.1f)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.4f to AuroraNight.copy(alpha = (0.55f * shade).coerceAtMost(1f)),
                    0.62f to AuroraNight.copy(alpha = (0.92f * shade).coerceAtMost(1f)),
                    1f to AuroraNight,
                )
            )
        )
    }
}
