package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
internal fun AssistantComposer(state: AssistantState, hi: Boolean, voice: AssistantVoiceUi,
    change: (String) -> Unit, send: () -> Unit) {
    var consent by remember { mutableStateOf(false) }
    if (consent) {
        AlertDialog(
            onDismissRequest = { consent = false },
            title = { Text(if (hi) "हैंड्स-फ्री मित्र" else "Hands-free Mitra") },
            text = { Text(if (hi) "बोले गए शब्द स्वतः भेजे जाएंगे। मित्र जवाब बोलेगा और फिर सुनेगा। खोज की पुष्टि आपको करनी होगी। आधार, बैंक या अन्य निजी जानकारी न बोलें। कभी भी रोक सकते हैं।"
                else "Your recognized speech will be sent automatically. Mitra will speak its answer and listen again. You must confirm the search yourself. Do not speak Aadhaar, bank or other sensitive details. Stop at any time.") },
            confirmButton = { TextButton(onClick = { consent = false; voice.startHandsFree() }) { Text(if (hi) "शुरू करें" else "Start hands-free") } },
            dismissButton = { TextButton(onClick = { consent = false }) { Text(if (hi) "रद्द करें" else "Cancel") } }
        )
    }
    Surface(color = Color.White, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth(), shadowElevation = 3.dp) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (voice.enabled) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(when {
                        voice.listening -> if (hi) "सुन रहा हूँ…" else "Listening…"
                        voice.speaking -> if (hi) "मित्र बोल रहा है…" else "Mitra is speaking…"
                        state.busy -> if (hi) "जवाब तैयार हो रहा है…" else "Preparing a reply…"
                        voice.mode == AssistantVoiceMode.PAUSED -> if (hi) "वॉइस रुका हुआ है" else "Voice paused"
                        else -> if (hi) "वॉइस मोड चालू" else "Voice mode on"
                    }, Modifier.weight(1f), color = CivicGreen)
                    TextButton(onClick = voice.disable) { Text(if (hi) "बंद करें" else "End voice mode") }
                }
            }
            if (!voice.handsFree && !voice.listening && !voice.speaking && !state.busy &&
                state.draft.nextField() != "review" && state.input.isBlank()) {
                OutlinedButton(onClick = { consent = true },
                    modifier = Modifier.fillMaxWidth().testTag("mitra_hands_free"),
                    shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, CivicLine)) {
                    CivicIcon("mic", CivicGreen, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (hi) "हैंड्स-फ्री बातचीत" else "Hands-free conversation", color = CivicGreen)
                }
            }
            voice.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            val canSend = state.input.isNotBlank() && !state.busy && !voice.listening && !voice.speaking && !voice.handsFree
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(onClick = voice.toggle,
                    enabled = !state.busy || voice.listening || voice.speaking || voice.handsFree,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = CivicMint),
                    modifier = Modifier.size(48.dp).semantics { contentDescription = if (voice.listening || voice.speaking || voice.handsFree) {
                        if (hi) "वॉइस रोकें" else "Pause voice"
                    } else if (hi) "बोलें" else "Voice input" }) {
                    CivicIcon(if (voice.listening || voice.speaking || voice.handsFree) "stop" else "mic", CivicGreen)
                }
                OutlinedTextField(state.input, change, enabled = !state.busy && !voice.handsFree && !voice.listening,
                    maxLines = 3, modifier = Modifier.weight(1f).testTag("mitra_assistant_input"),
                    placeholder = { Text(if (hi) "मित्र से पूछें…" else "Ask Mitra…") },
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CivicGreen,
                        unfocusedBorderColor = MitraControlOutline, focusedContainerColor = Color.White,
                        unfocusedContainerColor = CivicPaper))
                FilledIconButton(onClick = send,
                    enabled = canSend,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = CivicGreen,
                        disabledContainerColor = CivicMint, disabledContentColor = CivicMuted),
                    modifier = Modifier.size(48.dp).semantics { contentDescription = if (hi) "भेजें" else "Send message" }) {
                    CivicIcon("send", if (canSend) Color.White else CivicMuted)
                }
            }
        }
    }
}
