package com.trinineba.quotesonlock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "Send to someone": the quote as a picture with an optional "For [name]" line above it, or as words, through
 * Android's share sheet. The preview redraws as the name is typed.
 */
@Composable
internal fun SendToSomeoneDialog(quote: Quote, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    val prefs = remember { QuotePrefs(context) }
    val preview = remember(name) { QuoteShare.render(context, quote, prefs, forName = name).asImageBitmap() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send to someone", fontFamily = BookSerif) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(preview, contentDescription = "The picture you'll send", modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(10.dp)))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    label = { Text("For (optional)") },
                    placeholder = { Text("Their name") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onDismiss(); QuoteShare.share(context, quote, forName = name) }) { Text("Send picture") } },
        dismissButton = { TextButton(onClick = { onDismiss(); sendWords(context, quote, name) }) { Text("Send words") } },
    )
}

private fun sendWords(context: android.content.Context, quote: Quote, name: String) {
    val words = (if (quote.isIdea) quote.fullText() else inCurly(quote.text) + (quote.byline?.let { " — $it" } ?: ""))
    val text = Occasions.forLine(name)?.let { "$it\n\n$words" } ?: words
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
    context.startActivity(android.content.Intent.createChooser(send, "Send to someone").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Library › For an occasion: the ten occasions, each with its count. */
@Composable
internal fun OccasionsScreen(repo: QuoteRepository, onBack: () -> Unit, onOpen: (Occasion) -> Unit) {
    val context = LocalContext.current
    val shelves = remember { Occasions.shelves(context, repo.bundled()) }
    ToolScreen("For an occasion", onBack) {
        // For someone (a birthday, a loss), then the year's days in calendar order.
        listOf("For someone" to Occasion.entries.filterNot { it.ofTheYear }, "Through the year" to Occasion.entries.filter { it.ofTheYear }).forEach { (title, group) ->
            item(key = title) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
            }
            item(key = "$title-rows") {
                SoftCard(Modifier.fillMaxWidth()) {
                    group.forEachIndexed { i, o ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        Row(
                            Modifier.fillMaxWidth().clickable(onClickLabel = "Open ${o.label}") { onOpen(o) }.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(o.label, fontFamily = BookSerif, fontSize = 17.sp, modifier = Modifier.weight(1f))
                            Text("${shelves[o].orEmpty().size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** One occasion's shelf: show any line on Today, or send it. */
@Composable
internal fun OccasionShelfScreen(occasion: Occasion, repo: QuoteRepository, onBack: () -> Unit, onShow: (Quote) -> Unit) {
    val context = LocalContext.current
    val quotes = remember(occasion) { Occasions.shelves(context, repo.bundled())[occasion].orEmpty() }
    var sending by remember { mutableStateOf<Quote?>(null) }
    ToolScreen(occasion.label, onBack) {
        item {
            Text("${quotes.size} lines. Show one on Today, or send it with a name above it.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        quotes.forEach { q ->
            item(key = q.text.hashCode()) {
                SoftCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)) {
                        Text(q.shownText, fontFamily = BookSerif, fontSize = 17.sp, lineHeight = 25.sp, maxLines = 8, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 8.dp))
                        Text(q.byline.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, end = 8.dp))
                        ButtonRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onShow(q) }) { Text("Show on Today") }
                            TextButton(onClick = { sending = q }) { Text("Send") }
                        }
                    }
                }
            }
        }
    }
    sending?.let { q -> SendToSomeoneDialog(q) { sending = null } }
}

/** On the day itself, a small line on Today: "Christmas  Lines for today". */
@Composable
internal fun OccasionTodayPill(occasion: Occasion, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f))
            .clickable(onClickLabel = "Read lines for ${occasion.label}", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(occasion.label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Text("  Lines for today", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
    }
}

