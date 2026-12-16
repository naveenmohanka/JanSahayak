
package com.kiit.jansahayak.features.mitra

import com.kiit.jansahayak.data.model.Scheme

data class MitraMessage(
    val role: String,
    val content: String
)

data class MitraUiState(
    val welcomeMessage: String =
        "Hello! I am Mitra. How can I help you?",
    val availableSchemes: List<Scheme> = emptyList(),
    val selectedSchemeId: String = "",
    val messages: List<MitraMessage> = emptyList(),
    val messageInput: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)
