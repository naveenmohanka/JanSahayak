package com.kiit.jansahayak.features.profile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.schemes.DetailSection
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun ProfileHero(state: ProfileUiState, hindi: Boolean, onEdit: () -> Unit) {
    fun t(en: String, hi: String) = if (hindi) hi else en
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = CivicDeep)) {
        Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(CivicDeep, CivicGreen)))
            .padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(shape = CircleShape, color = HomeNavMint) {
                    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        if (state.name.isBlank()) CivicIcon("profile", CivicDeep, Modifier.size(34.dp))
                        else Text(state.name.trim().firstOrNull()?.uppercase().orEmpty(),
                            style = MaterialTheme.typography.headlineMedium, color = CivicDeep)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.name.ifBlank { t("Your profile", "आपकी प्रोफ़ाइल") },
                        color = Color.White, style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (state.mobileNumber.isBlank()) t("Phone number not added", "मोबाइल नंबर नहीं जोड़ा गया")
                        else state.mobileNumber + " " + t("(unverified)", "(असत्यापित)"),
                        color = CivicMint, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(onClick = onEdit, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
                CivicIcon("edit", CivicDeep, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("Edit Profile", "प्रोफ़ाइल बदलें"), modifier = Modifier.weight(1f))
                CivicIcon("arrow", CivicDeep, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun ProfileCard(title: String, icon: String, content: @Composable ColumnScope.() -> Unit) {
    DetailSection(title, icon, content)
}

@Composable
internal fun ProfileRow(label: String, value: String, hindi: Boolean) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = CivicMuted)
        Text(value.ifBlank { if (hindi) "अभी नहीं जोड़ा गया" else "Not added yet" },
            style = MaterialTheme.typography.bodyLarge, color = CivicDeep)
    }
}

@Composable
internal fun ProfileOption(title: String, icon: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp)
        .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = CircleShape, color = CivicMint) {
            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                CivicIcon(icon, CivicGreen, Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CivicMuted) }
        }
        CivicIcon("arrow", CivicGreen, Modifier.size(18.dp))
    }
}

@Composable
internal fun ProfileDivider() {
    HorizontalDivider(color = CivicLine)
}

/** Open Android's user-controlled permissions and storage page, never erase automatically. */
internal fun appDetailsSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
