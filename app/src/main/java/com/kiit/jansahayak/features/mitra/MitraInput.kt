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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraInput(
    state: MitraUiState, language: String, onMessageChange: (String) -> Unit,
    onSend: () -> Unit, onToggleListening: () -> Unit
) {
    val hindi = language == "Hindi"
    val selected = state.selectedSchemeId.isNotBlank()
    val active = state.voiceStatus == VoiceStatus.LISTENING || state.voiceStatus == VoiceStatus.SPEAKING
    val micLabel = if (active) { if (hindi) "रोकें" else "Stop voice" } else { if (hindi) "बोलें" else "Speak" }
    val sendLabel = if (hindi) "भेजें" else "Send message"
    val canSend = state.messageInput.isNotBlank() && selected &&
        state.voiceStatus != VoiceStatus.LISTENING && !state.isLoading
    Surface(color = Color.White, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, CivicLine), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.error?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(
                    onClick = onToggleListening,
                    enabled = !state.isLoading && selected && state.voiceStatus != VoiceStatus.PROCESSING,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = CivicMint),
                    modifier = Modifier.size(48.dp).semantics { contentDescription = micLabel }
                ) {
                    CivicIcon(if (active) "stop" else "mic", if (selected) CivicGreen else CivicMuted)
                }
                OutlinedTextField(
                    value = state.messageInput, onValueChange = onMessageChange,
                    modifier = Modifier.weight(1f).testTag("mitra_input"), maxLines = 3,
                    enabled = selected && !state.isLoading,
                    placeholder = {
                        Text(if (selected) {
                            if (hindi) "मित्र से पूछें…" else "Ask about this scheme…"
                        } else {
                            if (hindi) "पहले योजना चुनें" else "Select a scheme first"
                        }, style = MaterialTheme.typography.bodyMedium)
                    },
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = CivicLine, focusedBorderColor = CivicGreen,
                        unfocusedContainerColor = CivicPaper, focusedContainerColor = CivicPaper)
                )
                FilledIconButton(
                    onClick = onSend, enabled = canSend,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = CivicGreen),
                    modifier = Modifier.size(48.dp).semantics { contentDescription = sendLabel }
                ) {
                    CivicIcon("send", if (canSend) Color.White else CivicMuted)
                }
            }
        }
    }
}
