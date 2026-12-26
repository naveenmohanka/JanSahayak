package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraHeader(language: String, onLanguageChange: (String) -> Unit, onBack: () -> Unit) {
    val hindi = language == "Hindi"
    val back = if (hindi) "वापस" else "Back"
    Surface(color = Color.White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = back }) {
                    CivicIcon("back", CivicDeep)
                }
                Column(Modifier.weight(1f)) {
                    Text("Mitra", style = MaterialTheme.typography.titleLarge, color = CivicDeep)
                    Text(if (hindi) "आपका योजना सहायक" else "Scheme assistant",
                        style = MaterialTheme.typography.bodySmall, color = CivicMuted)
                }
                FilterChip(selected = !hindi, onClick = { onLanguageChange("English") },
                    label = { Text("EN") })
                Spacer(Modifier.width(4.dp))
                FilterChip(selected = hindi, onClick = { onLanguageChange("Hindi") },
                    label = { Text("हिन्दी") })
            }
            Text(
                if (hindi) "Google Gemini से AI जवाब मिलते हैं। बोलकर लिखे पाठ को भेजने से पहले जाँचें। आधार, बैंक विवरण, पासवर्ड या OTP न डालें।"
                else "AI replies use Google Gemini. Review voice text before sending; do not share Aadhaar, bank details, passwords or OTPs.",
                color = CivicMuted, style = MaterialTheme.typography.bodySmall
            )
        }
    }
    HorizontalDivider(color = CivicLine)
}
