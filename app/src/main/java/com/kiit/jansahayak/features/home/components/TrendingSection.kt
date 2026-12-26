package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.home.HomeUiState
import com.kiit.jansahayak.data.repository.CatalogueSource
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
fun TrendingSection(
    uiState: HomeUiState, selectedLanguage: String,
    onSchemeClick: (String) -> Unit, onRetry: () -> Unit,
    onBrowseAll: () -> Unit = {}
) {
    val hindi = selectedLanguage.equals("Hindi", true)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (hindi) "सरकारी योजनाएँ" else "Explore schemes",
                style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onBrowseAll) {
                Text(if (hindi) "सभी देखें" else "View all")
                Spacer(Modifier.width(4.dp))
                CivicIcon("arrow", CivicGreen, Modifier.size(16.dp))
            }
        }
        if (uiState.source == CatalogueSource.CACHED) {
            Text(if (hindi) "सहेजी गई सूची • नवीनतम जानकारी के लिए रिफ्रेश करें।"
                else "Saved catalogue • Refresh for current information.",
                color = CivicMuted, style = MaterialTheme.typography.bodySmall)
            if (!uiState.isLoading) TextButton(onClick = onRetry) {
                Text(if (hindi) "रिफ्रेश करें" else "Refresh")
            }
        }
        when {
            uiState.isLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            uiState.error != null -> {
                Text(if (hindi) "योजना सूची उपलब्ध नहीं है।" else uiState.error,
                    color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text(if (hindi) "दोबारा प्रयास करें" else "Retry") }
            }
            uiState.schemes.isEmpty() -> Text(
                if (hindi) "कोई योजना नहीं मिली। कुछ और खोजें।" else "No schemes found. Try another search.",
                color = CivicMuted
            )
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(uiState.schemes, key = { it.id }) { scheme ->
                    OutlinedCard(
                        onClick = { onSchemeClick(scheme.id) },
                        modifier = Modifier.width(252.dp),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, CivicLine),
                        colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(shape = RoundedCornerShape(10.dp), color = CivicMint) {
                                Text(scheme.category.ifBlank { if (hindi) "योजना" else "Scheme" },
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    color = CivicDeep, style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(scheme.name, style = MaterialTheme.typography.titleMedium,
                                color = CivicInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(scheme.description, style = MaterialTheme.typography.bodyMedium,
                                color = CivicMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (hindi) "पूरी जानकारी" else "View details",
                                    color = CivicGreen, style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f))
                                CivicIcon("arrow", CivicGreen, Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
