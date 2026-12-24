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
internal fun MitraInput(
    state: MitraUiState,
    language: String,
    viewModel: MitraViewModel,
    onToggleListening: () -> Unit
) {
            // Error message
            state.error?.let { error ->
                Text(
                    error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 3.dp
                    ),
                    fontSize = 12.sp
                )
            }

            HorizontalDivider(color = SageGreen)

            // Persistent input row with microphone
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onToggleListening() },
                    enabled = !state.isLoading &&
                            state.selectedSchemeId.isNotBlank() &&
                            state.voiceStatus != VoiceStatus.PROCESSING,
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            when (state.voiceStatus) {
                                VoiceStatus.LISTENING -> Color(0xFFB33A3A)
                                VoiceStatus.SPEAKING -> Color(0xFF477D5E)
                                else -> ForestGreen
                            },
                            CircleShape
                        )
                ) {
                    Text(
                        when (state.voiceStatus) {
                            VoiceStatus.LISTENING -> "■"
                            VoiceStatus.SPEAKING -> "■"
                            else -> "🎙"
                        },
                        color = Color.White,
                        fontSize = 19.sp
                    )
                }

                Spacer(Modifier.width(8.dp))

                OutlinedTextField(
                    value = state.messageInput,
                    onValueChange = viewModel::onMessageChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            if (language == "Hindi") {
                                "मित्र से कुछ पूछें…"
                            } else {
                                "Ask Mitra anything…"
                            },
                            fontSize = 14.sp
                        )
                    },
                    shape = RoundedCornerShape(28.dp),
                    enabled = state.selectedSchemeId.isNotBlank() &&
                            !state.isLoading,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    )
                )

                Spacer(Modifier.width(9.dp))

                IconButton(
                    onClick = viewModel::sendMessage,
                    enabled = state.messageInput.isNotBlank() &&
                            state.selectedSchemeId.isNotBlank() &&
                            state.voiceStatus != VoiceStatus.LISTENING &&
                            !state.isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .background(ForestGreen, CircleShape)
                ) {
                    Text(
                        "↑",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

}
