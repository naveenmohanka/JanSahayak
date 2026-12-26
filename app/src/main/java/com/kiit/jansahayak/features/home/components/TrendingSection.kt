package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.home.HomeUiState
import com.kiit.jansahayak.features.schemes.schemeCategoryText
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
    // Equal card dimensions at every font scale; long titles cannot stretch a card.
    val cardHeight = (194f * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(6.dp).height(24.dp).clip(CircleShape)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(HomeSaffron, HomeSaffron, CivicGreen, CivicGreen)
                )))
            Spacer(Modifier.width(8.dp))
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
            if (!uiState.isLoading) FilledTonalButton(
                onClick = onRetry,
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = HomeNavMint, contentColor = CivicDeep)
            ) {
                CivicIcon("refresh", CivicGreen, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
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
            else -> LazyRow(
                modifier = Modifier.testTag("home_scheme_carousel"),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.schemes, key = { it.id }) { scheme ->
                    ElevatedCard(
                        onClick = { onSchemeClick(scheme.id) },
                        modifier = Modifier.width(252.dp).height(cardHeight)
                            .testTag("home_scheme_${scheme.id}"),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.fillMaxSize().padding(16.dp)) {
                            HomeCategoryChip(scheme.category, hindi)
                            Spacer(Modifier.height(10.dp))
                            Text(scheme.name, style = MaterialTheme.typography.titleMedium,
                                color = CivicInk, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(6.dp))
                            Text(scheme.description, style = MaterialTheme.typography.bodyMedium,
                                color = CivicMuted, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.weight(1f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (hindi) "पूरी जानकारी" else "View details",
                                    color = CivicGreen, style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                CivicIcon("arrow", CivicGreen, Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryChip(category: String, hindi: Boolean) {
    val type = category.lowercase()
    val (icon, background, tint) = when {
        "health" in type || "medical" in type -> Triple("health", Color(0xFFFFE2E1), Color(0xFFB62A38))
        "education" in type || "scholarship" in type -> Triple("book", Color(0xFFE2EBFF), Color(0xFF294B96))
        "housing" in type -> Triple("home", Color(0xFFFFEBCD), Color(0xFF86500B))
        "agricultur" in type || "farm" in type -> Triple("leaf", HomeNavMint, CivicGreen)
        "pension" in type -> Triple("profile", HomeNavMint, CivicGreen)
        else -> Triple("schemes", CivicMint, CivicGreen)
    }
    Surface(shape = CircleShape, color = background) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CivicIcon(icon, tint, Modifier.size(17.dp))
            Text(schemeCategoryText(category, hindi).ifBlank { if (hindi) "योजना" else "Scheme" },
                color = CivicInk, style = MaterialTheme.typography.labelMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
