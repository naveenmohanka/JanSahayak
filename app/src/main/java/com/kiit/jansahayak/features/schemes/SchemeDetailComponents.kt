package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun DetailHero(name: String, category: String?, metadata: String, hindi: Boolean) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CivicDeep)) {
        Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(CivicDeep, CivicGreen)))
            .padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            category?.takeIf { it.isNotBlank() }?.let { SchemeCategoryLabel(it, hindi) }
            Text(name, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            if (metadata.isNotBlank()) Text(metadata, color = CivicMint,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun DetailSection(title: String, icon: String, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = CircleShape, color = CivicMint) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        CivicIcon(icon, CivicGreen, Modifier.size(20.dp))
                    }
                }
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    color = CivicDeep)
            }
            CompositionLocalProvider(LocalContentColor provides CivicInk) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { content() }
            }
        }
    }
}

@Composable
internal fun DetailNotice(message: String, positive: Boolean = false, negative: Boolean = false) {
    val color = when {
        positive -> HomeNavMint
        negative -> Color(0xFFFFE2E1)
        else -> Color(0xFFFFEBCD)
    }
    val tint = when {
        positive -> CivicDeep
        negative -> Color(0xFF873D3D)
        else -> Color(0xFF80520B)
    }
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = color) {
        Text(message, modifier = Modifier.padding(13.dp), color = tint,
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun DetailBullets(values: List<String>, emptyText: String) {
    val items = values.filter { it.isNotBlank() }
    if (items.isEmpty()) Text(emptyText, color = CivicMuted)
    else items.forEach { value ->
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.padding(top = 8.dp).size(7.dp).background(CivicGreen, CircleShape))
            Text(value, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
internal fun DetailEligibilityAction(hindi: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
        Text(if (hindi) "मेरी पात्रता जाँचें" else "Check my eligibility", modifier = Modifier.weight(1f))
        CivicIcon("arrow", CivicDeep, Modifier.size(20.dp))
    }
}

@Composable
internal fun DetailSaveAction(saved: Boolean, saving: Boolean, hindi: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = !saving,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        CivicIcon("saved", CivicGreen, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (saved) {
            if (hindi) "सहेजी सूची से हटाएँ" else "Remove from Saved"
        } else {
            if (hindi) "योजना सहेजें" else "Save Scheme"
        })
    }
}
