package com.kiit.jansahayak.features.mitra

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun GuideActions(count: Int, hi: Boolean, enabled: Boolean,
    run: (String, String) -> Unit, edit: () -> Unit) {
    val compare = if (hi) "पहली दो की तुलना" else "Compare first two"
    val open = if (hi) "कौन सी खुली हैं?" else "Which are open?"
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (count > 1) item {
            FilledTonalButton(onClick = { run("compare", compare) }, enabled = enabled,
                modifier = Modifier.testTag("guide_compare")) { Text(compare) }
        }
        item { OutlinedButton(onClick = { run("open", open) }, enabled = enabled) { Text(open) } }
        item { TextButton(onClick = edit, enabled = enabled) {
            Text(if (hi) "खोज बदलें" else "Edit search")
        } }
    }
}

@Composable
internal fun GuideChoices(number: Int, hi: Boolean, enabled: Boolean, run: (String, String) -> Unit) {
    val options = listOf(
        "documents" to if (hi) "दस्तावेज़" else "Documents",
        "steps" to if (hi) "आवेदन के चरण" else "How to apply",
        "eligibility" to if (hi) "पात्रता" else "Eligibility"
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (action, label) ->
            item {
                AssistChip(onClick = { run(action, "#$number · $label") }, enabled = enabled,
                    label = { Text(label) }, modifier = Modifier.testTag("guide_${action}_$number"))
            }
        }
    }
}

@Composable
internal fun GuideCard(item: GuideItem, number: Int, hi: Boolean, enabled: Boolean,
    run: (String, String) -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$number. ${item.name}", style = MaterialTheme.typography.titleMedium, color = CivicDeep)
            item.lines.forEach { Text(it, color = CivicInk, style = MaterialTheme.typography.bodyMedium) }
            GuideChoices(number, hi, enabled, run)
            GuideLink(item.source, if (hi) "आधिकारिक स्रोत" else "Official source", hi)
            item.verified?.let {
                Text(if (hi) "स्रोत जाँच की तारीख · $it" else "Source checked · $it",
                    style = MaterialTheme.typography.bodySmall, color = CivicMuted)
            }
            item.application?.let { GuideLink(it, if (hi) "आवेदन पोर्टल" else "Application portal", hi) }
        }
    }
}

@Composable
internal fun GuideLink(url: String, label: String, hi: Boolean) {
    val uri = Uri.parse(url)
    val handler = LocalUriHandler.current
    var failed by remember(url) { mutableStateOf(false) }
    if (uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null) {
        TextButton(onClick = { failed = runCatching { handler.openUri(url) }.isFailure }) {
            Text("$label · ${uri.host}", color = CivicGreen)
        }
        if (failed) Text(if (hi) "लिंक नहीं खुला।" else "Could not open this link.",
            color = MaterialTheme.colorScheme.error)
    }
}
