package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.mitra.components.MitraSymbol
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraChatArea(
    state: MitraUiState, language: String, listState: LazyListState,
    onToggleListening: () -> Unit, modifier: Modifier = Modifier
) {
    val hindi = language == "Hindi"
    LazyColumn(
        state = listState, modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (state.messages.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = CircleShape, color = CivicMint) {
                        Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                            MitraSymbol(Modifier.size(54.dp), CivicGreen)
                        }
                    }
                    Text(if (hindi) "नमस्ते! मैं मित्र हूँ।" else "Hello, I’m Mitra.",
                        style = MaterialTheme.typography.headlineMedium, color = CivicDeep,
                        textAlign = TextAlign.Center)
                    Text(if (hindi) "योजना चुनकर उसके लाभ, पात्रता या आवेदन के बारे में पूछें।"
                        else "Select a scheme, then ask about benefits, eligibility or how to apply.",
                        style = MaterialTheme.typography.bodyMedium, color = CivicMuted,
                        textAlign = TextAlign.Center)
                    val active = state.voiceStatus == VoiceStatus.LISTENING ||
                        state.voiceStatus == VoiceStatus.SPEAKING
                    Button(
                        onClick = onToggleListening,
                        enabled = !state.isLoading && state.selectedSchemeId.isNotBlank() &&
                            state.voiceStatus != VoiceStatus.PROCESSING,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        CivicIcon(if (active) "stop" else "mic", Color.White, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (active) {
                            if (hindi) "रोकें" else "Stop"
                        } else {
                            if (hindi) "बोलकर पूछें" else "Tap to speak"
                        })
                    }
                    if (state.selectedSchemeId.isBlank()) Text(
                        if (hindi) "पहले एक योजना चुनें।" else "Choose a scheme above first.",
                        style = MaterialTheme.typography.bodySmall, color = CivicMuted)
                }
            }
        } else {
            items(state.messages) { message ->
                val user = message.role == "user"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
                    if (!user) {
                        Surface(shape = CircleShape, color = CivicMint) {
                            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                MitraSymbol(Modifier.size(22.dp), CivicGreen)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Surface(
                        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(if (user) .85f else .95f),
                        shape = RoundedCornerShape(18.dp),
                        color = if (user) CivicGreen else Color.White,
                        border = if (user) null else BorderStroke(1.dp, CivicLine)
                    ) {
                        Text(message.content, Modifier.padding(14.dp),
                            color = if (user) Color.White else CivicInk,
                            style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            if (state.isLoading) item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(if (hindi) "जवाब तैयार हो रहा है…" else "Preparing your answer…",
                        style = MaterialTheme.typography.bodySmall, color = CivicMuted)
                }
            }
        }
    }
}
