package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import android.net.Uri
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.mitra.components.MitraSymbol
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraChatArea(
    state: MitraUiState, language: String, listState: LazyListState,
    onToggleListening: () -> Unit, onQuestion: (String) -> Unit, modifier: Modifier = Modifier,
    onDiscoverSchemes: () -> Unit
) {
    val hindi = language == "Hindi"
    val needsDiscovery = state.availableSchemes.isEmpty() && state.messages.isEmpty()
    LazyColumn(
        state = listState, modifier = modifier.fillMaxWidth().testTag("mitra_chat"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = if (needsDiscovery) Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
            else Arrangement.spacedBy(14.dp)
    ) {
        item { MitraPrivacyNotice(hindi) }
        if (state.messages.isEmpty()) {
            item { MitraWelcome(state, hindi, onToggleListening, onDiscoverSchemes) }
            if (state.availableSchemes.isNotEmpty()) {
                item { MitraSuggestions(state, language, onQuestion) }
            }
        } else {
            items(state.messages) { message -> MitraMessageBubble(message, hindi) }
        }
        if (state.isLoading) item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(Modifier.size(20.dp), color = CivicGreen, strokeWidth = 2.dp)
                Text(if (hindi) "जवाब तैयार हो रहा है…" else "Preparing your answer…",
                    style = MaterialTheme.typography.bodySmall, color = CivicMuted)
            }
        }
    }
}

@Composable
private fun MitraWelcome(
    state: MitraUiState, hindi: Boolean, onToggleListening: () -> Unit,
    onDiscoverSchemes: () -> Unit
) {
    val active = state.voiceStatus == VoiceStatus.LISTENING || state.voiceStatus == VoiceStatus.SPEAKING
    Surface(shape = RoundedCornerShape(24.dp), color = CivicDeep, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.background(Brush.linearGradient(listOf(CivicDeep, CivicGreen))).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = CivicGold) {
                Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                    MitraSymbol(Modifier.size(42.dp), CivicDeep)
                }
            }
            Text(if (hindi) "नमस्ते! मैं मित्र हूँ।" else "Hello, I’m Mitra.",
                style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(if (hindi) "योजनाओं के लाभ, पात्रता और आवेदन की जानकारी पूछें।"
                else "Understand scheme benefits, eligibility and how to apply.",
                style = MaterialTheme.typography.bodyMedium, color = CivicMint)
            if (state.availableSchemes.isEmpty()) {
                Text(if (hindi) "अपना स्थान और ज़रूरत बताकर योजनाएँ खोजें। फिर मित्र की मदद से किसी योजना को समझें।"
                    else "Check your eligibility to find schemes for your location and needs. Then return to Mitra to ask about a scheme.",
                    color = Color.White, style = MaterialTheme.typography.bodyMedium)
            } else if (state.selectedSchemeId.isBlank()) {
                Text(if (hindi) "ऊपर से एक योजना चुनें।" else "Choose a scheme above to begin.",
                    color = CivicGold, style = MaterialTheme.typography.bodySmall)
            }
            if (state.availableSchemes.isEmpty()) {
                Button(
                    onClick = onDiscoverSchemes,
                    modifier = Modifier.fillMaxWidth().testTag("mitra_discover"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)
                ) {
                    CivicIcon("search", CivicDeep, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (hindi) "योजनाएँ खोजें" else "Find schemes")
                    Spacer(Modifier.weight(1f))
                    CivicIcon("arrow", CivicDeep, Modifier.size(20.dp))
                }
            } else Button(
                onClick = onToggleListening,
                enabled = !state.isLoading && state.selectedSchemeId.isNotBlank() &&
                    state.voiceStatus != VoiceStatus.PROCESSING,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep,
                    disabledContainerColor = CivicMint, disabledContentColor = CivicMuted)
            ) {
                CivicIcon(if (active) "stop" else "mic", CivicDeep, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (active) { if (hindi) "रोकें" else "Stop" } else {
                    if (hindi) "बोलकर पूछें" else "Tap to speak"
                })
            }
        }
    }
}

@Composable
internal fun MitraMessageBubble(message: MitraMessage, hindi: Boolean) {
    val user = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        if (!user) {
            Surface(shape = CircleShape, color = CivicGold) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    MitraSymbol(Modifier.size(22.dp), CivicDeep)
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.fillMaxWidth(if (user) .85f else 1f),
            horizontalAlignment = if (user) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(if (user) { if (hindi) "आप" else "You" } else { if (hindi) "मित्र" else "Mitra" },
                color = CivicMuted, style = MaterialTheme.typography.labelSmall)
            Surface(
                shape = if (user) RoundedCornerShape(20.dp, 5.dp, 20.dp, 20.dp)
                    else RoundedCornerShape(5.dp, 20.dp, 20.dp, 20.dp),
                color = if (user) CivicGreen else Color.White,
                border = if (user) null else BorderStroke(1.dp, CivicLine)
            ) {
                Text(message.content, Modifier.padding(14.dp), color = if (user) Color.White else CivicInk,
                    style = MaterialTheme.typography.bodyLarge)
            }
            if (!user && message.sources.isNotEmpty()) MitraSourceLinks(message, hindi)
        }
    }
}

@Composable
private fun MitraSourceLinks(message: MitraMessage, hindi: Boolean) {
    val handler = LocalUriHandler.current
    Text(if (hindi) "आधिकारिक स्रोत" else "Official sources",
        style = MaterialTheme.typography.labelSmall, color = CivicMuted)
    message.sources.take(5).forEach { source ->
        val uri = Uri.parse(source.url)
        if (uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null) {
            TextButton(onClick = { runCatching { handler.openUri(source.url) } }) {
                Text(listOfNotNull(uri.host, source.verifiedOn).joinToString(" · "),
                    color = CivicGreen, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
