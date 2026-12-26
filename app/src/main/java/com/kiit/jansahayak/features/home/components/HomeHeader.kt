package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.mitra.components.MitraSymbol
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
fun HomeHeader(selectedLanguage: String, onProfileClick: () -> Unit) {
    val hindi = selectedLanguage.equals("Hindi", true)
    val profileLabel = if (hindi) "प्रोफ़ाइल" else "Profile"
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Surface(shape = CircleShape, color = CivicMint) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                MitraSymbol(Modifier.size(29.dp), petalColor = CivicGreen)
            }
        }
        Column(Modifier.weight(1f)) {
            Text("JanSahayak", style = MaterialTheme.typography.titleLarge, color = CivicDeep)
            Text(if (hindi) "आपका योजना साथी" else "Your scheme companion",
                style = MaterialTheme.typography.bodySmall, color = CivicMuted)
        }
        FilledTonalIconButton(onClick = onProfileClick,
            modifier = Modifier.size(48.dp).semantics { contentDescription = profileLabel },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.White)) {
            CivicIcon("profile", CivicGreen)
        }
    }
}
