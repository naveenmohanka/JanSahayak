package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.kiit.jansahayak.data.model.governmentSchemeUrl
import com.kiit.jansahayak.ui.theme.CivicMuted
import java.net.URI

@Composable
internal fun OfficialSchemeInformationLink(raw: String?, hindi: Boolean) {
    val url = governmentSchemeUrl(raw) ?: return
    val handler = LocalUriHandler.current
    var failed by remember(url) { mutableStateOf(false) }
    Column {
        TextButton(onClick = { failed = runCatching { handler.openUri(url) }.isFailure }) {
            Text(if (hindi) "योजना की आधिकारिक जानकारी खोलें" else "Official scheme information")
        }
        Text(URI(url).host.orEmpty(), style = MaterialTheme.typography.bodySmall, color = CivicMuted)
        if (failed) Text(if (hindi) "लिंक नहीं खुला। फिर प्रयास करें।" else "Could not open the link. Please retry.")
    }
}
