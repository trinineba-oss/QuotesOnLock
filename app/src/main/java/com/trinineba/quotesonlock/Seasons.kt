package com.trinineba.quotesonlock

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A theme made for one season, and the art tradition it is drawn in, credited on the pass and on the tile. */
data class SeasonalTheme(
    val theme: AppTheme,
    /** "Winter 2026", shown as the group it belongs to. */
    val season: String,
    /** The craft or art style behind it, e.g. "Japanese woodblock prints (ukiyo-e)". */
    val artStyle: String,
    /** A line on the tradition and what the theme borrows from it. */
    val credit: String,
)

/**
 * The Seasons pass: a yearly subscription for the new themes made each season. Every theme in the app before
 * the pass stays free for everyone, nothing else is held back, and nothing about the pass is ever shown on the
 * lock screen, the widgets or the live wallpaper (see NoAdsTest).
 *
 * The store side is per build: the Play build buys through Google Play ([SeasonsStores] in src/play), the
 * GitHub build has no store and says so.
 */
object Seasons {
    /** The subscription's product ID in Play Console. */
    const val PRODUCT_ID = "seasons_yearly"

    /**
     * The seasonal themes, newest first. Empty until the first one ships; while it is empty the pass is not
     * offered anywhere, so nobody is asked to pay for nothing.
     */
    val themes: List<SeasonalTheme> = if (BuildConfig.PREVIEW) samples() else emptyList()

    /**
     * The test build ("Quotes test") only: four of the new themes shown as if they were a season's, so the pass, its
     * locked tiles, try-on and buying (with a pretend store, no charge) can be tried. In the real app they are free.
     */
    private fun samples() = listOf(
        SeasonalTheme(AppTheme.WOODBLOCK, "Winter 2026 (sample)", "Japanese woodblock prints (ukiyo-e)",
            "Flat colour cut from carved blocks and pressed by hand, as in Hokusai's and Hiroshige's landscapes of the 1830s."),
        SeasonalTheme(AppTheme.CYANOTYPE, "Winter 2026 (sample)", "cyanotype sun prints",
            "The Prussian-blue prints Anna Atkins made of seaweeds and ferns in 1843, laid on treated paper and printed by sunlight."),
        SeasonalTheme(AppTheme.MANUSCRIPT, "Winter 2026 (sample)", "medieval illuminated manuscripts",
            "Gold leaf, lapis blues and vine borders, after the hand-painted books of monasteries and court workshops."),
        SeasonalTheme(AppTheme.GLASS, "Winter 2026 (sample)", "Gothic stained glass",
            "Pieces of coloured glass held in lead lines, lit from behind, as in the windows of Chartres and Sainte-Chapelle."),
    )

    val offered: Boolean get() = themes.isNotEmpty()

    fun of(theme: AppTheme?): SeasonalTheme? = themes.firstOrNull { it.theme == theme }

    private val ownedState = MutableStateFlow<Boolean?>(null)

    /** True when the pass is active, from the store's last answer (kept between launches for offline use). */
    val owned: StateFlow<Boolean?> get() = ownedState

    fun load(context: Context) {
        if (ownedState.value == null) ownedState.value = QuotePrefs(context).raw.getBoolean(KEY, false)
    }

    fun isLocked(context: Context, theme: AppTheme?): Boolean {
        load(context)
        return of(theme) != null && ownedState.value != true
    }

    /** Called with the store's answer. A pass that has ended takes seasonal themes off, back to the default. */
    fun setOwned(context: Context, owned: Boolean) {
        val prefs = QuotePrefs(context)
        prefs.raw.edit().putBoolean(KEY, owned).apply()
        ownedState.value = owned
        if (!owned && offered) {
            var changed = false
            if (of(prefs.theme) != null) { prefs.theme = AppTheme.STARRY; changed = true }
            if (of(prefs.lockTheme) != null && LockTryOn.trying.value == null) { prefs.lockTheme = null; changed = true }
            if (of(prefs.widgetTheme) != null) { prefs.widgetTheme = null; changed = true }
            if (changed) QuoteWidgets.refresh(context)
        }
    }

    /** Opens Google Play's page for managing (or cancelling) the subscription. */
    fun manage(context: Context) {
        val uri = Uri.parse("https://play.google.com/store/account/subscriptions?sku=$PRODUCT_ID&package=${context.packageName}")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private const val KEY = "seasons_pass"
}

/** What a build can do to sell the pass. */
interface SeasonsStore {
    /** False in builds without a store (GitHub). */
    val available: Boolean

    /** Asks the store whether the pass is active and passes the answer to [Seasons.setOwned]. */
    fun refresh(context: Context)

    /** The yearly price as the store shows it ("$9.99"), or null while unknown. */
    fun price(context: Context, onPrice: (String?) -> Unit)

    /** Starts the store's purchase screen. */
    fun buy(activity: Activity)
}

/** The Seasons pass sheet: what it is, the seasonal themes and the art behind each, and the price. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonsPassSheet(onDismiss: () -> Unit, onTryOn: (AppTheme) -> Unit) {
    val context = LocalContext.current
    val store = remember { SeasonsStores.create(context) }
    val owned by Seasons.owned.collectAsState()
    var price by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { if (store.available) store.price(context) { price = it } }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Seasons pass", style = MaterialTheme.typography.titleLarge, fontFamily = BookSerif)
            Text(
                "New themes each season, each drawn in a craft or art tradition and credited to it. " +
                    "Every theme you have now stays free, and there are never any ads.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Seasons.themes.groupBy { it.season }.forEach { (season, list) ->
                Text(season.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                list.forEach { s ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(s.theme.label, style = MaterialTheme.typography.titleSmall)
                        Text("In the style of ${s.artStyle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text(s.credit, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { onTryOn(s.theme) }) { Text("Try it on my lock screen") }
                    }
                }
            }
            when {
                owned == true -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your pass is active. Thank you.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(top = 12.dp))
                    TextButton(onClick = { Seasons.manage(context) }) { Text("Manage") }
                }
                !store.available -> Text(
                    "The Seasons pass is sold through Google Play. This copy of the app was installed from GitHub, so it can't be bought here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> {
                    Button(onClick = { (context as? Activity)?.let { store.buy(it) } }, modifier = Modifier.fillMaxWidth()) {
                        Text(price?.let { "Get the pass for $it a year" } ?: "Get the pass")
                    }
                    Text(
                        "Renews every year until you cancel. Cancel any time in Google Play; the seasonal themes stay until the year you paid for ends.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { store.refresh(context) }) { Text("Restore my pass") }
                }
            }
            if (BuildConfig.PREVIEW) {
                Text(
                    "Test build: these sample themes are free in the real app, and buying here uses a pretend store with no charge.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (owned == true) TextButton(onClick = { Seasons.setOwned(context, false) }) { Text("Test build: take the pass away again") }
            }
        }
    }
}
