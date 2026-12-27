package com.kiit.jansahayak.features.mitra

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
private fun MitraSchemeScreen(
    onBack: () -> Unit,
    selectedLanguage: String = "English",
    viewModel: MitraViewModel = viewModel(),
    onDiscoverSchemes: () -> Unit = {},
    onGeneralMode: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var language by remember(selectedLanguage) {
        mutableStateOf(
            if (selectedLanguage.equals("Hindi", true) || selectedLanguage in setOf("हिंदी", "हिन्दी")) {
                "Hindi"
            } else {
                "English"
            }
        )
    }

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

    MitraContent(
        state = state, language = language, onLanguageChange = { language = it },
        onBack = onBack, onSelect = viewModel::selectScheme,
        onMessageChange = viewModel::onMessageChange, onSend = viewModel::sendMessage,
        onToggleListening = { toggleListening() },
        onDiscoverSchemes = onDiscoverSchemes,
        onGeneralMode = onGeneralMode,
        onQuestion = { question ->
            viewModel.onMessageChange(question)
            viewModel.sendMessage()
        }
    )
}

@Composable
fun MitraScreen(
    onBack: () -> Unit,
    selectedLanguage: String = "English",
    viewModel: MitraViewModel = viewModel(),
    onDiscoverSchemes: () -> Unit = {},
    onPrescreen: (() -> Unit)? = null
) {
    val assistant: MitraAssistantViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    var general by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    if (general) {
        MitraAssistantScreen(assistant, selectedLanguage, onBack, onDiscoverSchemes,
            onPrescreen = onPrescreen,
            onSchemeChat = { id ->
                if (id != null) viewModel.selectScheme(id)
                general = false
            })
    } else {
        MitraSchemeScreen(onBack, selectedLanguage, viewModel, onDiscoverSchemes) { general = true }
    }
}
