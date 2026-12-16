
package com.kiit.jansahayak.features.mitra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.remote.dto.MitraChatMessageDto
import com.kiit.jansahayak.data.remote.dto.MitraChatRequestDto
import com.kiit.jansahayak.data.repository.MitraRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MitraViewModel(
    private val schemeDiscoveryRepository: SchemeDiscoveryRepository =
        AppContainer.schemeDiscoveryRepository,
    private val mitraRepository: MitraRepository =
        AppContainer.mitraRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MitraUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadAvailableSchemes()
    }

    private fun loadAvailableSchemes() {
        val result = schemeDiscoveryRepository.latestResult.value

        if (result is SchemeDiscoveryResult.Success) {
            _uiState.value = _uiState.value.copy(
                availableSchemes = result.schemes
            )
        }
    }

    fun selectScheme(schemeId: String) {
        _uiState.value = _uiState.value.copy(
            selectedSchemeId = schemeId,
            error = null
        )
    }

    fun onMessageChange(message: String) {
        _uiState.value = _uiState.value.copy(
            messageInput = message
        )
    }

    fun sendMessage() {
        val currentState = _uiState.value
        val message = currentState.messageInput.trim()

        if (message.isBlank() || currentState.isLoading) return

        val requestContext = schemeDiscoveryRepository.latestRequest.value
        val selectedScheme = currentState.availableSchemes
            .firstOrNull { it.id == currentState.selectedSchemeId }

        if (requestContext == null || selectedScheme == null) {
            _uiState.value = currentState.copy(
                error = "Please discover schemes and select a scheme before chatting."
            )
            return
        }

        val updatedMessages = currentState.messages +
                MitraMessage(role = "user", content = message)

        _uiState.value = currentState.copy(
            messages = updatedMessages,
            messageInput = "",
            isLoading = true,
            error = null
        )

        viewModelScope.launch {
            try {
                val request = MitraChatRequestDto(
                    state = requestContext.state,
                    district = requestContext.district,
                    panchayat = requestContext.panchayat,
                    issue = requestContext.issue,
                    income = requestContext.income,
                    occupation = requestContext.occupation,
                    schemeId = selectedScheme.id,
                    message = message,
                    history = currentState.messages.map {
                        MitraChatMessageDto(
                            role = it.role,
                            content = it.content
                        )
                    }
                )

                val response = mitraRepository.sendMessage(request)

                _uiState.value = _uiState.value.copy(
                    messages = _uiState.value.messages +
                            MitraMessage(
                                role = "assistant",
                                content = response.reply
                            ),
                    isLoading = false
                )
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = exception.message ?: "Mitra is temporarily unavailable."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
