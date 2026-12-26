package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

internal fun LazyListScope.schemeResultItems(
    filteredSchemes: List<Scheme>, allSchemesEmpty: Boolean, isLoading: Boolean,
    isHindi: Boolean, onSchemeClick: (String) -> Unit, onClearFilters: () -> Unit
) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (isHindi) "सत्यापित योजना रिकॉर्ड" else "Verified scheme records",
                style = MaterialTheme.typography.titleLarge, color = CivicDeep)
            Text(if (isHindi) "${filteredSchemes.size} परिणाम • इस सूची में"
                else "${filteredSchemes.size} results in this catalogue",
                style = MaterialTheme.typography.bodySmall, color = CivicMuted)
        }
    }
    if (filteredSchemes.isEmpty() && !isLoading) {
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CivicIcon("search", CivicGreen)
                    Text(if (allSchemesEmpty) {
                        if (isHindi) "अभी कोई योजना उपलब्ध नहीं है" else "No schemes available"
                    } else {
                        if (isHindi) "कोई योजना नहीं मिली" else "No matching schemes found"
                    }, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                    Text(if (allSchemesEmpty) {
                        if (isHindi) "दोबारा प्रयास करें या बाद में देखें।" else "Retry the catalogue or check back later."
                    } else {
                        if (isHindi) "दूसरा शब्द या श्रेणी चुनें।" else "Try another category or search."
                    }, style = MaterialTheme.typography.bodyMedium, color = CivicMuted)
                    if (!allSchemesEmpty) FilledTonalButton(onClick = onClearFilters) {
                        Text(if (isHindi) "फ़िल्टर हटाएँ" else "Clear filters")
                    }
                }
            }
        }
    } else {
        items(filteredSchemes, key = { it.id }) { scheme ->
            SchemeBrowseCard(scheme, isHindi) { onSchemeClick(scheme.id) }
        }
    }
}

@Composable
private fun SchemeBrowseCard(scheme: Scheme, hindi: Boolean, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("scheme_card_${scheme.id}"),
        shape = RoundedCornerShape(22.dp), colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            SchemeCategoryLabel(scheme.category, hindi)
            Text(scheme.name, color = CivicDeep, style = MaterialTheme.typography.titleMedium,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            ApplicationLifecycleBadge(scheme.applicationLifecycle, hindi)
            Text(scheme.description, color = CivicMuted, style = MaterialTheme.typography.bodyMedium,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (hindi) "विवरण देखें" else "View details",
                    color = CivicGreen, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                CivicIcon("arrow", CivicGreen, Modifier.size(21.dp))
            }
        }
    }
}
