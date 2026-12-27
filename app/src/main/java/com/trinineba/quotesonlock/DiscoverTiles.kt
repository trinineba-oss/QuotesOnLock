package com.trinineba.quotesonlock

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One line of a [RowGroup]. */
internal class Way(@DrawableRes val icon: Int, val title: String, val subtitle: String, val onClick: () -> Unit)

/** Several ways in on one card, a hairline between them, instead of a card each. */
@Composable
internal fun RowGroup(ways: List<Way>) {
    SoftCard(Modifier.fillMaxWidth()) {
        ways.forEachIndexed { i, w ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp, end = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = w.title, onClick = w.onClick).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(w.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Column(Modifier.padding(start = 16.dp)) {
                    Text(w.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(w.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** A place that has a picture of its own. */
@Composable
internal fun PictureWay(@DrawableRes picture: Int, title: String, subtitle: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 132.dp).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = title, onClick = onClick)) {
        Image(painterResource(picture), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))))
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(title, fontFamily = BookSerif, fontSize = 24.sp, lineHeight = 28.sp, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(shadow = null), color = Color.White.copy(alpha = 0.88f))
        }
    }
}

/** A place shown by one of the app's own drawings, a different one each day: [ref] is the idea, thing or tale drawn. */
@Composable
internal fun SketchWay(ref: String?, title: String, subtitle: String, modifier: Modifier = Modifier, wide: Boolean = false, onClick: () -> Unit) {
    val scene = ref?.let { HowMotion.of(it) }
    SoftCard(modifier, onClick = onClick) {
        val words: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                Text(title, fontFamily = BookSerif, fontSize = 20.sp, lineHeight = 24.sp)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (wide) Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            words(Modifier.weight(1f))
            if (scene != null) SceneStill(ref, scene, Modifier.width(140.dp), words = false)
        } else Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (scene != null) SceneStill(ref, scene, Modifier.fillMaxWidth(), words = false)
            words(Modifier)
        }
    }
}

/** The drawings that read at a glance on Discover's cards: one of each kind a day. */
internal object DayDrawings {
    val tales = listOf("How Anansi Got the Stories", "La Diablesse", "Papa Bois", "The Soucouyant", "The Lagahoo", "Baba Yaga", "The Moongazer", "Mama Dlo")
    val things = listOf(
        "Bridges", "Guitar Strings", "The Refrigerator", "The Hybrid Car", "The Microwave Oven", "The Internet", "Volcanoes", "The Electric Kettle",
        "The Zip", "The Hot-Air Balloon", "The Compass", "Fingerprint Sensors", "The Dishwasher", "Water Towers", "The Car Engine", "The Heart",
        "The Pin Tumbler Lock", "Hydroelectric Power", "The Washing Machine", "The Lightning Rod", "The Digital Camera",
    )
    val ideas = listOf(
        "Heliocentrism", "The Ship of Theseus", "The Double Helix", "Black Holes", "Spacetime Curves", "Survivorship Bias", "Indra's Net", "Kepler's Laws", "The Bell Curve",
        "Schrödinger's Cat", "Kintsugi", "Murmurations",
    )

    /** The same all day, another tomorrow. */
    fun of(day: Long, refs: List<String>): String = refs[Math.floorMod(day, refs.size.toLong()).toInt()]
}
