package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

internal fun schemePageBrush() = Brush.verticalGradient(
    0f to HomeCream, .30f to CivicMint, .70f to CivicPaper, 1f to HomeGarden
)

@Composable
internal fun SchemePageHeader(title: String, subtitle: String, hindi: Boolean, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = CircleShape, color = Color.White, shadowElevation = 2.dp) {
            IconButton(onClick = onBack,
                modifier = Modifier.semantics { contentDescription = if (hindi) "वापस" else "Back" }) {
                CivicIcon("back", CivicGreen)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = CivicDeep)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CivicMuted)
        }
    }
}

@Composable
internal fun SchemeSearchField(
    query: String, onChange: (String) -> Unit, hindi: Boolean, placeholder: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(value = query, onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { CivicIcon("search", CivicGreen) },
        trailingIcon = {
            if (query.isNotEmpty()) TextButton(onClick = { onChange("") }) {
                Text(if (hindi) "हटाएँ" else "Clear")
            }
        },
        singleLine = true, shape = RoundedCornerShape(30.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CivicGreen,
            unfocusedBorderColor = CivicLine, focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White))
}

private fun categoryAppearance(category: String): Triple<String, Color, Color> {
    val type = category.lowercase()
    return when {
        "health" in type || "medical" in type -> Triple("health", Color(0xFFFFE2E1), Color(0xFFB62A38))
        "education" in type || "scholarship" in type -> Triple("book", Color(0xFFE2EBFF), Color(0xFF294B96))
        "housing" in type -> Triple("home", Color(0xFFFFEBCD), Color(0xFF86500B))
        "agricultur" in type || "farm" in type -> Triple("leaf", HomeNavMint, CivicGreen)
        "pension" in type -> Triple("profile", HomeNavMint, CivicGreen)
        else -> Triple("schemes", CivicMint, CivicGreen)
    }
}

@Composable
internal fun SchemeCategoryFilter(category: String, selected: Boolean, hindi: Boolean, onClick: () -> Unit) {
    val (icon, _, tint) = categoryAppearance(category)
    FilterChip(selected = selected, onClick = onClick,
        label = { Text(if (category == "All") { if (hindi) "सभी" else "All" } else schemeCategoryText(category, hindi)) },
        modifier = Modifier.testTag("scheme_category_$category"),
        leadingIcon = { CivicIcon(icon, if (selected) Color.White else tint, Modifier.size(18.dp)) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(containerColor = Color.White,
            labelColor = CivicDeep, selectedContainerColor = CivicGreen, selectedLabelColor = Color.White))
}

@Composable
internal fun SchemeCategoryLabel(category: String, hindi: Boolean) {
    val (icon, bg, tint) = categoryAppearance(category)
    Surface(shape = CircleShape, color = bg) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CivicIcon(icon, tint, Modifier.size(16.dp))
            Text(schemeCategoryText(category, hindi).ifBlank { if (hindi) "योजना" else "Scheme" }, maxLines = 1,
                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium, color = CivicInk)
        }
    }
}

@Composable
internal fun SchemeSourceCard(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = CivicMint) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { CivicIcon(icon, CivicGreen) }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CivicMuted)
            }
            CivicIcon("arrow", CivicGreen, Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun SchemeNotice(message: String, action: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = CivicMuted)
            TextButton(onClick = onClick, enabled = enabled) {
                CivicIcon("refresh", CivicGreen, Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(action)
            }
        }
    }
}
