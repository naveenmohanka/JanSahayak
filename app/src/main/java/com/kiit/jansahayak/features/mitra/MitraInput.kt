package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
internal fun MitraInput(state: MitraUiState, language: String, viewModel: MitraViewModel, onToggleListening: () -> Unit) {
    val hindi = language == "Hindi"
    val selected = state.selectedSchemeId.isNotBlank()
    val active = state.voiceStatus == VoiceStatus.LISTENING || state.voiceStatus == VoiceStatus.SPEAKING
    val micLabel = if (active) { if (hindi) "रोकें" else "Stop voice" } else { if (hindi) "बोलें" else "Speak" }
    val sendLabel = if (hindi) "भेजें" else "Send message"
    Surface(color = Color.White) {
        Column {
            HorizontalDivider(color = CivicLine)
            state.error?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(
                    onClick = onToggleListening,
                    enabled = !state.isLoading && selected && state.voiceStatus != VoiceStatus.PROCESSING,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = micLabel }
                ) {
                    CivicIcon(if (active) "stop" else "mic", if (selected) CivicGreen else CivicMuted)
                }
                OutlinedTextField(
                    value = state.messageInput, onValueChange = viewModel::onMessageChange,
                    modifier = Modifier.weight(1f), maxLines = 3,
                    enabled = selected && !state.isLoading,
                    placeholder = { Text(if (hindi) "मित्र से पूछें…" else "Ask about this scheme…",
                        style = MaterialTheme.typography.bodyMedium) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = CivicLine)
                )
                val canSend = state.messageInput.isNotBlank() && selected &&
                    state.voiceStatus != VoiceStatus.LISTENING && !state.isLoading
                FilledIconButton(onClick = viewModel::sendMessage, enabled = canSend,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = sendLabel }) {
                    CivicIcon("send", if (canSend) Color.White else CivicMuted)
                }
            }
        }
    }
}
