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
internal fun MitraChatArea(
    state: MitraUiState,
    language: String,
    listState: LazyListState,
    onToggleListening: () -> Unit,
    modifier: Modifier = Modifier
) {
            // Chat area
            LazyColumn(
                state = listState,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 17.dp, vertical = 10.dp),
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.messages.isEmpty()) {
                    item {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .fillParentMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                Modifier
                                    .sizeIn(
                                        maxWidth = 190.dp,
                                        maxHeight = 190.dp
                                    )
                                    .fillMaxWidth(.56f)
                                    .aspectRatio(1f)
                                    .shadow(16.dp, CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFFD9E8D1),
                                                Color(0xFF8DB6A0),
                                                Color(0xFF245C48)
                                            )
                                        ),
                                        CircleShape
                                    )
                                    .clickable(
                                        enabled = !state.isLoading &&
                                                state.selectedSchemeId.isNotBlank()
                                    ) {
                                        onToggleListening()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        Modifier
                                            .size(49.dp)
                                            .background(
                                                Color.White.copy(alpha = .18f),
                                                CircleShape
                                            )
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = .3f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "🎙",
                                            fontSize = 23.sp,
                                            color = Color.White
                                        )
                                    }

                                    Text(
                                        "〰〰〰",
                                        color = Color.White,
                                        fontSize = 16.sp
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            Text(
                                if (language == "Hindi") {
                                    "नमस्ते! मैं मित्र हूँ।"
                                } else {
                                    "Hello! I'm Mitra."
                                },
                                color = Color(0xFF171717),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(Modifier.height(5.dp))

                            Text(
                                when (state.voiceStatus) {
                                    VoiceStatus.LISTENING ->
                                        if (language == "Hindi") "सुन रहा हूँ…"
                                        else "Listening…"

                                    VoiceStatus.PROCESSING ->
                                        if (language == "Hindi") "जवाब तैयार हो रहा है…"
                                        else "Processing your question…"

                                    VoiceStatus.SPEAKING ->
                                        if (language == "Hindi") "मित्र बोल रहा है…"
                                        else "Mitra is speaking…"

                                    else ->
                                        if (language == "Hindi") {
                                            "बोलना शुरू करने के लिए टैप करें"
                                        } else {
                                            "Tap to start speaking"
                                        }
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SageGreen)
                                    .padding(
                                        horizontal = 13.dp,
                                        vertical = 5.dp
                                    ),
                                color = ForestGreen,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                if (language == "Hindi") {
                                    "बोलकर सरकारी योजनाओं के बारे में जानें।"
                                } else {
                                    "Tap to speak and discover\ngovernment schemes."
                                },
                                color = ForestGreen,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                } else {
                    items(state.messages) { message ->
                        val isUser = message.role == "user"

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) {
                                Arrangement.End
                            } else {
                                Arrangement.Start
                            }
                        ) {
                            Surface(
                                color = if (isUser) ForestGreen else Color.White,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.widthIn(max = 290.dp)
                            ) {
                                Text(
                                    message.content,
                                    modifier = Modifier.padding(14.dp),
                                    color = if (isUser) Color.White else ForestGreen
                                )
                            }
                        }
                    }

                    if (state.isLoading) {
                        item {
                            CircularProgressIndicator(
                                Modifier.size(24.dp),
                                color = ForestGreen
                            )
                        }
                    }
                }
            }


}
