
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

            MitraHeader(language = language, onLanguageChange = { language = it }, onBack = onBack)
            MitraSchemeSelector(state = state, language = language, viewModel = viewModel)
            MitraVoiceStatus(state = state, language = language)
            MitraChatArea(
                state = state, language = language, listState = listState,
                onToggleListening = { toggleListening() }, modifier = Modifier.weight(1f)
            )
            MitraSuggestions(state = state, language = language, viewModel = viewModel)
            MitraInput(state = state, language = language, viewModel = viewModel,
                onToggleListening = { toggleListening() })
        }
    }
}


