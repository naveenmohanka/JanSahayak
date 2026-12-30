package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import com.kiit.jansahayak.data.repository.NormalizedQuery
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun FullCatalogueHero(hindi: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CivicDeep)) {
        Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(CivicDeep, CivicGreen)))
            .padding(18.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(if (hindi) "वर्तमान योजनाएँ खोजें" else "Explore current schemes",
                    color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text(if (hindi) "राज्य, जिला और श्रेणी से खोजें" else "Search by state, district and category",
                    color = CivicMint, style = MaterialTheme.typography.bodyMedium)
            }
            Surface(shape = CircleShape, color = CivicGold) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CivicIcon("arrow", CivicDeep, Modifier.size(26.dp))
                }
            }
        }
    }
}

@Composable
internal fun CatalogueSearchActions(
    hindi: Boolean, filtersOpen: Boolean, onSearch: () -> Unit,
    onToggleFilters: () -> Unit, onClear: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CatalogueModeButton(if (hindi) "खोजें" else "Search", !filtersOpen,
            Modifier.weight(1f).testTag("catalogue_search"), onSearch)
        CatalogueModeButton(if (hindi) "फ़िल्टर" else "Filters", filtersOpen,
            Modifier.weight(1f).testTag("catalogue_filters"), onToggleFilters)
        TextButton(onClick = onClear, modifier = Modifier.testTag("catalogue_clear")) {
            Text(if (hindi) "हटाएँ" else "Clear")
        }
    }
}

@Composable
private fun CatalogueModeButton(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accessibleModifier = modifier.semantics { selected = active }
    if (active) {
        Button(onClick = onClick, modifier = accessibleModifier,
            colors = ButtonDefaults.buttonColors(containerColor = CivicGreen, contentColor = Color.White)) {
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = accessibleModifier,
            border = BorderStroke(1.dp, CivicGreen.copy(alpha = .45f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CivicGreen)) {
            Text(label)
        }
    }
}

@Composable
internal fun NormalizedFilters(query: NormalizedQuery, change: (NormalizedQuery) -> Unit, hindi: Boolean, onApply: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (hindi) "स्थान और श्रेणी" else "Location and category",
                color = CivicDeep, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(query.state, { change(query.copy(state = it)) },
                label = { Text(if (hindi) "राज्य" else "State") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(query.district, { change(query.copy(district = it)) },
                label = { Text(if (hindi) "जिला" else "District") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(query.category, { change(query.copy(category = it)) },
                label = { Text(if (hindi) "श्रेणी (सटीक नाम)" else "Category (exact name)") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = onApply, modifier = Modifier.fillMaxWidth()) {
                Text(if (hindi) "फ़िल्टर लागू करें" else "Apply filters")
            }
        }
    }
}

@Composable
internal fun AppliedCatalogueFilters(query: NormalizedQuery, hindi: Boolean) {
    val active = listOf(query.state, query.district, query.category,
        query.classification.takeIf { it.isNotBlank() }?.let { classificationLabel(it, hindi) }.orEmpty())
        .filter { it.isNotBlank() }
    if (active.isNotEmpty()) {
        Text((if (hindi) "लागू फ़िल्टर: " else "Applied filters: ") + active.joinToString(" · "),
            color = CivicMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun NormalizedBrowseCard(entry: NormalizedSchemeDto, hindi: Boolean, onClick: () -> Unit) {
    val verified = entry.classification == "VERIFIED_SCHEME"
    val expired = entry.classification == "EXPIRED"
    val background = when {
        verified -> HomeNavMint
        expired -> Color(0xFFF1E5E5)
        else -> Color(0xFFFFEBCD)
    }
    val tint = when {
        verified -> CivicDeep
        expired -> Color(0xFF873D3D)
        else -> Color(0xFF80520B)
    }
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = CircleShape, color = background) {
                Text(classificationLabel(entry.classification, hindi), color = tint,
                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            Text(entry.name, color = CivicDeep, style = MaterialTheme.typography.titleMedium)
            ApplicationLifecycleBadge(entry.applicationLifecycle?.toDomain(), hindi)
            entry.category?.takeIf { it.isNotBlank() }?.let { SchemeCategoryLabel(it, hindi) }
            entry.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = CivicMuted,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (hindi) "विवरण देखें" else "View details",
                    modifier = Modifier.weight(1f), color = CivicGreen, style = MaterialTheme.typography.labelLarge)
                CivicIcon("arrow", CivicGreen, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun SearchModeNotice(mode: String?, truncated: Boolean, hindi: Boolean) {
    val label = when (mode) {
        "hybrid_reranked" -> if (hindi) "शब्द और अर्थ से खोज · AI ने क्रम तय करने में मदद की" else "Keyword and meaning matches · AI-assisted ranking"
        "hybrid" -> if (hindi) "शब्द और अर्थ से खोज" else "Keyword and meaning matches"
        "ai_intent" -> if (hindi) "AI ने आपकी खोज का अर्थ समझा" else "AI-assisted relevance search"
        "local_relevance" -> if (hindi) "स्थानीय शब्द-मिलान से खोज" else "Local relevance search"
        else -> if (hindi) "शब्दों से खोज" else "Keyword search"
    }
    Text(label, color = CivicMuted, style = MaterialTheme.typography.bodySmall)
    if (truncated) Text(
        if (hindi) "खोज सीमित है। स्थान या श्रेणी फ़िल्टर लगाएँ।"
        else "Search coverage is limited. Narrow the location or category.",
        color = CivicMuted, style = MaterialTheme.typography.bodySmall)
}
