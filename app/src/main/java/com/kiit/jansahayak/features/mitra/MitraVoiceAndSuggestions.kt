package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B2F)
private val SageGreen = Color(0xFFE8F0D9)
private val WarmIvory = Color(0xFFF7EBDD)

@Composable
internal fun MitraVoiceStatus(state: MitraUiState, language: String) {
            // Voice status
            if (state.voiceStatus != VoiceStatus.IDLE) {
                Text(
                    text = when (state.voiceStatus) {
                        VoiceStatus.LISTENING ->
                            if (language == "Hindi") "सुन रहा हूँ…" else "Listening…"

                        VoiceStatus.PROCESSING ->
                            if (language == "Hindi") "मित्र जवाब तैयार कर रहा है…"
                            else "Mitra is thinking…"

                        VoiceStatus.SPEAKING ->
                            if (language == "Hindi") "मित्र बोल रहा है…"
                            else "Mitra is speaking…"

                        VoiceStatus.ERROR ->
                            if (language == "Hindi") "आवाज़ में समस्या हुई"
                            else "Voice interaction error"

                        VoiceStatus.IDLE -> ""
                    },
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 5.dp
                    ),
                    color = ForestGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }


}

@Composable
internal fun MitraSuggestions(state: MitraUiState, language: String, viewModel: MitraViewModel) {
            // Suggested questions
            if (state.messages.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 17.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val suggestions = if (language == "Hindi") {
                        listOf(
                            "मैं किन योजनाओं के लिए पात्र हूँ?",
                            "कौन से दस्तावेज़ चाहिए?",
                            "पीएम-किसान के बारे में बताएं।"
                        )
                    } else {
                        listOf(
                            "Which schemes am I eligible for?",
                            "What documents do I need?",
                            "Tell me about PM-KISAN."
                        )
                    }

                    suggestions.forEach { question ->
                        Surface(
                            onClick = {
                                viewModel.onMessageChange(question)
                                viewModel.sendMessage()
                            },
                            enabled = state.selectedSchemeId.isNotBlank() &&
                                    !state.isLoading,
                            shape = CircleShape,
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color(0xFFD9D4CD)
                            ),
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Text(
                                question,
                                modifier = Modifier.padding(
                                    horizontal = 14.dp,
                                    vertical = 9.dp
                                ),
                                color = Color(0xFF171717),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }


}
