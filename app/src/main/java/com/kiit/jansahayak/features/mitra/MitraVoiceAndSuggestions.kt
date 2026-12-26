package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraVoiceStatus(state: MitraUiState, language: String) {
    if (state.voiceStatus == VoiceStatus.IDLE) return
    val hindi = language == "Hindi"
    val text = when (state.voiceStatus) {
        VoiceStatus.LISTENING -> if (hindi) "सुन रहा हूँ…" else "Listening…"
        VoiceStatus.PROCESSING -> if (hindi) "मित्र जवाब तैयार कर रहा है…" else "Mitra is thinking…"
        VoiceStatus.SPEAKING -> if (hindi) "मित्र बोल रहा है…" else "Mitra is speaking…"
        VoiceStatus.ERROR -> if (hindi) "आवाज़ में समस्या हुई" else "Voice interaction error"
        VoiceStatus.IDLE -> ""
    }
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp), color = CivicMint
    ) {
        Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.voiceStatus == VoiceStatus.PROCESSING) {
                CircularProgressIndicator(Modifier.size(16.dp), color = CivicGreen, strokeWidth = 2.dp)
            } else CivicIcon("mic", CivicGreen, Modifier.size(18.dp))
            Text(text, color = CivicDeep, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun MitraSuggestions(state: MitraUiState, language: String, onQuestion: (String) -> Unit) {
    val hindi = language == "Hindi"
    val suggestions = if (hindi) listOf(
        "इस योजना के क्या लाभ हैं?", "क्या मैं इस योजना के लिए पात्र हूँ?", "कौन से दस्तावेज़ चाहिए?"
    ) else listOf(
        "What are the benefits of this scheme?", "Am I eligible for this scheme?", "What documents do I need?"
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (hindi) "पूछकर शुरू करें" else "Start with a question",
            style = MaterialTheme.typography.titleMedium, color = CivicDeep)
        suggestions.forEachIndexed { index, question ->
            Surface(
                onClick = { onQuestion(question) },
                enabled = state.selectedSchemeId.isNotBlank() && !state.isLoading &&
                    state.voiceStatus != VoiceStatus.LISTENING,
                shape = RoundedCornerShape(16.dp), color = Color.White,
                border = BorderStroke(1.dp, CivicLine),
                modifier = Modifier.fillMaxWidth().testTag("mitra_question_" + index)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = CivicMint) {
                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            CivicIcon(listOf("book", "profile", "schemes")[index], CivicGreen, Modifier.size(19.dp))
                        }
                    }
                    Text(question, modifier = Modifier.weight(1f), color = if (state.selectedSchemeId.isBlank())
                        CivicMuted else CivicInk, style = MaterialTheme.typography.bodyMedium)
                    CivicIcon("arrow", CivicGreen, Modifier.size(17.dp))
                }
            }
        }
    }
}
