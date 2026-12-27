package com.trinineba.quotesonlock

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/** Where notes to the developer go. If it is blank, they go to the project's page on GitHub. */
internal const val CONTACT_EMAIL = "eveysoft@gmail.com"
private const val CONTACT_PAGE = "https://github.com/trinineba-oss/QuotesOnLock/issues/new"

/** Opens the phone's email app on a new note; with none set up, the address is copied instead. */
internal fun writeToUs(context: Context) {
    if (CONTACT_EMAIL.isEmpty()) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_PAGE))) }
        return
    }
    val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CONTACT_EMAIL?subject=" + Uri.encode("Quotes on Lock ${BuildConfig.VERSION_NAME}")))
    try {
        context.startActivity(mail)
    } catch (e: ActivityNotFoundException) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Email address", CONTACT_EMAIL))
        Toast.makeText(context, "No email app here, so the address is copied: $CONTACT_EMAIL", Toast.LENGTH_LONG).show()
    }
}

/** The privacy policy (res/raw/privacy.txt, the same words as docs/privacy-policy.md), read a section at a time. */
object PrivacyPolicy {
    class Section(val title: String, val lines: List<String>)

    fun parse(text: String): Pair<String, List<Section>> {
        val updated = text.lines().firstOrNull { it.startsWith("*Last updated") }?.trim('*').orEmpty()
        val sections = text.split("\n## ").drop(1).map { s ->
            Section(s.substringBefore('\n').trim(), s.substringAfter('\n').lines().map { it.trim() }.filter { it.isNotEmpty() })
        }
        return updated to sections
    }

    /** **Bold** words in a line. */
    fun words(line: String): AnnotatedString = buildAnnotatedString {
        line.split("**").forEachIndexed { i, part -> if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(part) } else append(part) }
    }
}

@Composable
internal fun PrivacyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val (updated, sections) = remember { PrivacyPolicy.parse(context.resources.openRawResource(R.raw.privacy).bufferedReader().use { it.readText() }) }
    ToolScreen("Privacy", onBack) {
        item(key = "pv-short") {
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("What you do here stays on your phone.", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text("No account, no ads, no tracking. Nobody else can read what you save or write. Only reading aloud may go online, if you leave online voices on.", style = MaterialTheme.typography.bodyMedium)
                    Text(updated, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        sections.forEachIndexed { i, s ->
            item(key = "pv-$i") {
                SettingsCard(s.title) {
                    s.lines.forEach { l ->
                        if (l.startsWith("- ")) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("•", style = MaterialTheme.typography.bodyMedium)
                            Text(PrivacyPolicy.words(l.removePrefix("- ")), style = MaterialTheme.typography.bodyMedium)
                        } else Text(PrivacyPolicy.words(l), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (i == sections.lastIndex) OutlinedButton(onClick = { writeToUs(context) }) { Text("Write to us") }
                }
            }
        }
    }
}
