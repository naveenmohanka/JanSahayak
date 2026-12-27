package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.mitra.components.MitraSymbol
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraHeader(language: String, onLanguageChange: (String) -> Unit, onBack: () -> Unit) {
    val hindi = language == "Hindi"
    val back = if (hindi) "वापस" else "Back"
    Column(Modifier.fillMaxWidth().background(HomeCream).testTag("mitra_header")) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = Color.White) {
                IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = back }) {
                    CivicIcon("back", CivicGreen)
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(shape = CircleShape, color = CivicGold) {
                Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    MitraSymbol(Modifier.size(27.dp), CivicDeep)
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(if (hindi) "मित्र" else "Ask Mitra", color = CivicDeep,
                    style = MaterialTheme.typography.titleLarge)
                Text(if (hindi) "योजना सहायक" else "Scheme assistant",
                    color = CivicMuted, style = MaterialTheme.typography.bodySmall)
            }
            Surface(shape = RoundedCornerShape(24.dp), color = CivicMint) {
                Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MitraLanguageChip("EN", !hindi) { onLanguageChange("English") }
                    MitraLanguageChip("हिन्दी", hindi) { onLanguageChange("Hindi") }
                }
            }
        }
    }
}

@Composable
private fun MitraLanguageChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            labelColor = CivicDeep, selectedContainerColor = CivicGold,
            selectedLabelColor = CivicDeep
        ),
        border = null
    )
}

@Composable
internal fun MitraPrivacyNotice(hindi: Boolean, handsFreeAvailable: Boolean = false) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("mitra_privacy"),
        shape = RoundedCornerShape(16.dp), color = HomeCream
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CivicIcon("shield", CivicGreen, Modifier.size(20.dp))
            Text(
                if (handsFreeAvailable && hindi) "AI जवाब Google Gemini से मिलते हैं। सामान्य वॉइस में भेजने से पहले पाठ जाँचें; हैंड्स-फ्री में पहचाने गए शब्द स्वतः भेजे जाते हैं। आधार, बैंक विवरण, पासवर्ड या OTP न डालें।"
                else if (handsFreeAvailable) "AI replies use Google Gemini. Review normal voice drafts before sending; hands-free sends recognized speech automatically. Do not share Aadhaar, bank details, passwords or OTPs."
                else if (hindi) "Google Gemini से AI जवाब मिलते हैं। बोलकर लिखे पाठ को भेजने से पहले जाँचें। आधार, बैंक विवरण, पासवर्ड या OTP न डालें।"
                else "AI replies use Google Gemini. Review voice text before sending; do not share Aadhaar, bank details, passwords or OTPs.",
                modifier = Modifier.weight(1f), color = CivicDeep, style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
