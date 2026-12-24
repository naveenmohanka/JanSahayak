package com.kiit.jansahayak.features.profile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B37)

@Composable
internal fun ProfileSectionTitle(title: String) {
    Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold,
        color = ForestGreen)
}

@Composable
internal fun ProfileCard(
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() }
            else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
internal fun ProfileRow(label: String, value: String, hindi: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = ForestGreen, fontWeight = FontWeight.SemiBold)
        Text(
            value.ifBlank { if (hindi) "अभी नहीं जोड़ा गया" else "Not added yet" },
            color = Color.DarkGray,
            fontSize = 14.sp
        )
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
internal fun ProfileOption(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = ForestGreen, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        Text("›", color = ForestGreen, fontSize = 24.sp)
    }
}

@Composable
internal fun ProfileDivider() {
    HorizontalDivider(
        color = Color(0xFFE8E8E8),
        modifier = Modifier.padding(vertical = 10.dp)
    )
}

/** Open Android's user-controlled permissions and storage page, never erase automatically. */
internal fun appDetailsSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
