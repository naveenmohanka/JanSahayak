
package com.kiit.jansahayak.features.mitra

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.remote.dto.MitraSourceDto

data class MitraMessage(
    val role: String,
    val content: String,
    @Transient val sources: List<MitraSourceDto> = emptyList()
)

enum class VoiceStatus {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class MitraUiState(
    val welcomeMessage: String =
        "Hello! I am Mitra. How can I help you?",
    val availableSchemes: List<Scheme> = emptyList(),
    val selectedSchemeId: String = "",
    val messages: List<MitraMessage> = emptyList(),
    val messageInput: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,

    // Voice assistant state
    val voiceStatus: VoiceStatus = VoiceStatus.IDLE,
    val isVoiceEnabled: Boolean = true
)

/** A recognition result is local draft text, not a sent message. */
internal fun MitraUiState.withVoiceTranscript(text: String): MitraUiState {
    if (isLoading) return copy(voiceStatus = VoiceStatus.IDLE)
    val draft = listOf(messageInput.trim(), text.trim()).filter { it.isNotBlank() }.joinToString(" ")
    return copy(messageInput = draft, voiceStatus = VoiceStatus.IDLE)
}
