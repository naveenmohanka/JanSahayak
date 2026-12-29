package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

internal val MitraControlOutline = Color(0xFF819181)

internal fun mitraPageBrush() = Brush.verticalGradient(
    0f to HomeCream, .25f to CivicMint, .60f to CivicPaper, 1f to HomeGarden
)

@Composable
internal fun AssistantQuickActions(
    hi: Boolean, enabled: Boolean, family: () -> Unit, scheme: () -> Unit, reset: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AssistantAction(if (hi) "परिवार योजना" else "Family planner", "profile", "mitra_family",
            enabled, Modifier.weight(1f), family)
        AssistantAction(if (hi) "योजना चैट" else "Scheme chat", "schemes", "mitra_scheme_chat",
            enabled, Modifier.weight(1f), scheme)
        AssistantAction(if (hi) "नई चैट" else "New chat", null, "mitra_new_chat",
            enabled, Modifier.weight(1f), reset)
    }
}

@Composable
private fun AssistantAction(
    label: String, icon: String?, tag: String, enabled: Boolean,
    modifier: Modifier, onClick: () -> Unit
) {
    Surface(
        onClick = onClick, enabled = enabled, modifier = modifier.testTag(tag),
        shape = RoundedCornerShape(16.dp), color = Color.White,
        border = BorderStroke(1.dp, CivicLine)
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                CivicIcon(icon, if (enabled) CivicGreen else CivicMuted, Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center, color = if (enabled) CivicDeep else CivicMuted)
        }
    }
}

@Composable
internal fun AssistantWelcome(
    hi: Boolean, voiceEnabled: Boolean, onVoice: () -> Unit,
    showExamples: Boolean, onExample: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = CivicDeep, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (hi) "नमस्ते, मैं मित्र हूँ।" else "Hello, I’m Mitra.",
                    color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Text(if (hi) "अपनी ज़रूरत बताइए। मैं योजनाएँ खोजने में मदद करूँगा।"
                    else "Tell me what you need. I’ll help you find relevant government schemes.",
                    color = CivicMint, style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = onVoice, enabled = voiceEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)
                ) {
                    CivicIcon("mic", CivicDeep, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (hi) "बोलकर शुरू करें" else "Start with voice")
                }
            }
        }
        if (showExamples) {
            Text(if (hi) "या अपनी ज़रूरत चुनें" else "Or start with a need",
                style = MaterialTheme.typography.titleMedium, color = CivicDeep)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExampleChip(if (hi) "छात्रवृत्ति" else "Scholarship", "book", "mitra_example_student",
                    Modifier.weight(1f)) { onExample(if (hi) "मुझे छात्रवृत्ति चाहिए" else "I need a scholarship") }
                ExampleChip(if (hi) "किसान मदद" else "Farmer aid", "leaf", "mitra_example_farmer",
                    Modifier.weight(1f)) { onExample(if (hi) "मुझे खेती के लिए सहायता चाहिए" else "I need farming support") }
                ExampleChip(if (hi) "पेंशन" else "Pension", "profile", "mitra_example_pension",
                    Modifier.weight(1f)) { onExample(if (hi) "मुझे पेंशन चाहिए" else "I need pension support") }
            }
        }
    }
}

@Composable
private fun ExampleChip(label: String, icon: String, tag: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.testTag(tag),
        color = Color.White, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, CivicLine)) {
        Column(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            CivicIcon(icon, CivicGreen, Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, color = CivicDeep, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}
