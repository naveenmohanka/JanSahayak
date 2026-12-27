package com.kiit.jansahayak.features.schemes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.remote.api.NormalizedCatalogueApi
import com.kiit.jansahayak.data.remote.dto.BiharDiscoveryPage
import com.kiit.jansahayak.ui.theme.*
import kotlinx.coroutines.CancellationException

@Composable
internal fun BiharDiscoveryScreen(hindi: Boolean, api: NormalizedCatalogueApi, back: () -> Unit) {
    var offset by remember { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var page by remember { mutableStateOf<BiharDiscoveryPage?>(null) }
    var failed by remember { mutableStateOf(false) }
    BackHandler { back() }
    LaunchedEffect(offset, retry) {
        page = null
        failed = false
        try {
            page = api.biharDiscovery(30, offset)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding()) {
        SchemePageHeader(if (hindi) "बिहार की खोज सूची" else "Bihar source listings", "", hindi, back)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column {
                    DetailNotice(if (hindi) "इन सूचियों की पात्रता और आवेदन की स्थिति अलग से जाँचें।"
                        else "Listings link to government pages. Eligibility and application status may need verification.")
                    Text(if (hindi) "स्रोत से बिहार की सूचियाँ चुनी गई हैं।"
                        else "Bihar listings selected from Indian Government Schemes 2025.",
                        style = MaterialTheme.typography.bodySmall, color = CivicMuted)
                    OfficialCatalogueLink("https://huggingface.co/datasets/smartduketech/indian-government-schemes-2025",
                        "SmartDuke Technologies · dataset", hindi)
                    OfficialCatalogueLink("https://creativecommons.org/licenses/by/4.0/", "CC BY 4.0", hindi)
                }
            }
            val current = page
            when {
                failed -> item {
                    SchemeNotice(if (hindi) "सूची उपलब्ध नहीं है।" else "Listings unavailable.",
                        if (hindi) "पुनः प्रयास" else "Retry") { retry++ }
                }
                current == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                else -> {
                    item { Text(if (hindi) "${current.total} परिणाम" else "${current.total} listings",
                        style = MaterialTheme.typography.titleLarge, color = CivicDeep) }
                    items(current.items, key = { it.id }) { entry ->
                        DetailSection(entry.name, "schemes") {
                            Text(if (entry.verified) {
                                if (hindi) "स्रोत से जाँची गई" else "Source-checked"
                            } else {
                                if (hindi) "सत्यापन बाकी है" else "Verification pending"
                            }, color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                            OfficialSchemeInformationLink(entry.officialUrl, hindi)
                        }
                    }
                    if (current.items.isEmpty()) item {
                        Text(if (hindi) "कोई सूची उपलब्ध नहीं है।" else "No listings available.")
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(enabled = offset > 0, onClick = { offset = (offset - current.limit).coerceAtLeast(0) }) {
                                Text(if (hindi) "पिछला" else "Previous")
                            }
                            TextButton(enabled = offset + current.limit < current.total,
                                onClick = { offset += current.limit }) { Text(if (hindi) "अगला" else "Next") }
                        }
                    }
                }
            }
        }
    }
}
