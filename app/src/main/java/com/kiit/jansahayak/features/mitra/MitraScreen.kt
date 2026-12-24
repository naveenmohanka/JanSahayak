
package com.kiit.jansahayak.features.mitra

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B2F)
private val SageGreen = Color(0xFFE8F0D9)
private val SoftGreen = Color(0xFFB9D3BD)

@Composable
fun MitraScreen(
    onBack: () -> Unit,
    selectedLanguage: String = "English",
    viewModel: MitraViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var expanded by remember { mutableStateOf(false) }

    var language by remember(selectedLanguage) {
        mutableStateOf(
            if (selectedLanguage.equals("Hindi", true)) {
                "Hindi"
            } else {
                "English"
            }
        )
    }

    val listState = rememberLazyListState()
    val context = LocalContext.current
    val languageTag = if (language == "Hindi") "hi-IN" else "en-IN"

    val voiceController = remember(context, viewModel) {
        MitraVoiceController(
            context = context,

            onResult = { spokenText ->
                // Let the user review or edit the recognition result before sending.
                viewModel.onVoiceTranscription(spokenText)
            },

            onError = { message ->
                viewModel.setVoiceError(message)
            },

            onListeningChanged = { listening ->
                if (listening) {
                    viewModel.updateVoiceStatus(VoiceStatus.LISTENING)
                }
            },

            onSpeakingChanged = { speaking ->
                if (speaking) {
                    viewModel.updateVoiceStatus(VoiceStatus.SPEAKING)
                } else {
                    viewModel.resetVoiceStatus()
                }
            }
        )
    }

    DisposableEffect(voiceController) {
        onDispose {
            voiceController.destroy()
        }
    }

    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.clearError()
            viewModel.updateVoiceStatus(VoiceStatus.LISTENING)
            voiceController.startListening(languageTag)
        } else {
            viewModel.setVoiceError(
                "Microphone permission is required to use voice chat."
            )
        }
    }

    fun toggleListening() {
        when (state.voiceStatus) {
            VoiceStatus.LISTENING -> {
                voiceController.stopListening()
            }

            VoiceStatus.SPEAKING -> {
                voiceController.stopSpeaking()
            }

            VoiceStatus.PROCESSING -> {
                // Wait until Mitra finishes processing.
            }

            else -> {
                if (state.isLoading || state.selectedSchemeId.isBlank()) {
                    return
                }

                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                if (granted) {
                    viewModel.clearError()
                    viewModel.updateVoiceStatus(VoiceStatus.LISTENING)
                    voiceController.startListening(languageTag)
                } else {
                    microphonePermission.launch(
                        Manifest.permission.RECORD_AUDIO
                    )
                }
            }
        }
    }

    // Speak only when a new assistant message arrives.
    // Changing the selected language won't replay old responses.
    LaunchedEffect(state.messages.size) {
        val lastMessage = state.messages.lastOrNull()

        if (
            lastMessage?.role == "assistant" &&
            state.isVoiceEnabled
        ) {
            voiceController.speak(
                lastMessage.content,
                languageTag
            )
        }
    }

    LaunchedEffect(state.messages.size, state.isLoading) {
        val lastIndex = state.messages.size - 1

        if (lastIndex >= 0) {
            listState.animateScrollToItem(lastIndex)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF17191A))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(WarmIvory)
        ) {

            // Header
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 14.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Text("←", color = ForestGreen, fontSize = 23.sp)
                }

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Mitra",
                            color = ForestGreen,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            "JanSahayak",
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SageGreen)
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            color = ForestGreen,
                            fontSize = 11.sp
                        )
                    }

                    Text(
                        if (language == "Hindi") "आपका योजना सहायक" else "Your scheme assistant",
                        color = ForestGreen,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(
                            1.dp,
                            Color(0xFFD8D2C9),
                            CircleShape
                        )
                        .padding(3.dp)
                ) {
                    listOf("English", "हिन्दी").forEachIndexed { index, label ->
                        val isSelected =
                            if (index == 0) language == "English"
                            else language == "Hindi"

                        Text(
                            label,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) ForestGreen
                                    else Color.Transparent
                                )
                                .clickable {
                                    language =
                                        if (index == 0) "English" else "Hindi"
                                }
                                .padding(
                                    horizontal = 11.dp,
                                    vertical = 7.dp
                                ),
                            color = if (isSelected) Color.White else ForestGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = SageGreen)

            Text(
                if (language == "Hindi") {
                    "Google Gemini से AI जवाब मिलते हैं। बोलकर लिखे पाठ को भेजने से पहले जाँचें। आधार, बैंक विवरण, पासवर्ड या OTP न डालें।"
                } else {
                    "AI replies use Google Gemini. Review voice text before sending; do not share Aadhaar, bank details, passwords or OTPs."
                },
                modifier = Modifier.padding(
                    start = 20.dp,
                    top = 9.dp,
                    bottom = 5.dp
                ),
                color = ForestGreen,
                fontSize = 13.sp
            )

            // Scheme selector
            Box(
                Modifier
                    .padding(horizontal = 18.dp)
                    .fillMaxWidth()
            ) {
                Surface(
                    onClick = { expanded = true },
                    enabled = state.availableSchemes.isNotEmpty(),
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 11.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("♙", color = ForestGreen, fontSize = 18.sp)

                        Spacer(Modifier.width(12.dp))

                        val selected = state.availableSchemes.firstOrNull {
                            it.id == state.selectedSchemeId
                        }

                        Text(
                            selected?.name
                                ?: if (language == "Hindi") {
                                    "योजना चुनें या खोजें"
                                } else {
                                    "Discover or select a scheme"
                                },
                            modifier = Modifier.weight(1f),
                            color = Color(0xFF242424),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text("⌄", color = ForestGreen, fontSize = 20.sp)
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    state.availableSchemes.forEach { scheme ->
                        DropdownMenuItem(
                            text = { Text(scheme.name) },
                            onClick = {
                                viewModel.selectScheme(scheme.id)
                                expanded = false
                            }
                        )
                    }
                }
            }

            if (state.availableSchemes.isEmpty()) {
                Text(
                    if (language == "Hindi") {
                        "बातचीत शुरू करने के लिए पहले योजनाएँ खोजें।"
                    } else {
                        "Discover schemes first to start a conversation with Mitra."
                    },
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 6.dp
                    ),
                    color = Color.DarkGray,
                    fontSize = 12.sp
                )
            }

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

            // Chat area
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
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
                                        toggleListening()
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
                    onClick = { toggleListening() },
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
    }
}


