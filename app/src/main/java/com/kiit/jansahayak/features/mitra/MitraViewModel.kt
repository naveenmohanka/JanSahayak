
package com.kiit.jansahayak.features.mitra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.repository.MitraRepository
import com.kiit.jansahayak.data.repository.MitraRequestException
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.io.IOException

class MitraViewModel(
    private val schemeDiscoveryRepository: SchemeDiscoveryRepository =
        AppContainer.schemeDiscoveryRepository,
    private val mitraRepository: MitraRepository =
        AppContainer.mitraRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MitraUiState())
    val uiState = _uiState.asStateFlow()

    private val submissionMutex = Mutex()

    init {
        observeSchemeDiscovery()
    }

    private fun observeSchemeDiscovery() {
        viewModelScope.launch {
            schemeDiscoveryRepository.latestSuccessfulDiscovery.collect { discovery ->
                if (discovery == null) return@collect

                _uiState.update { state ->
                    val selectedStillAvailable = discovery.schemes.any {
                        it.id == state.selectedSchemeId
                    }

                    state.copy(
                        availableSchemes = discovery.schemes,
                        selectedSchemeId = if (selectedStillAvailable) {
                            state.selectedSchemeId
                        } else {
                            ""
                        },
                        messages = emptyList(),
                        error = null
                    )
                }
            }
        }
    }

    fun selectScheme(schemeId: String) {
        _uiState.update {
            if (it.isLoading || it.selectedSchemeId == schemeId) return@update it
            it.copy(selectedSchemeId = schemeId, error = null, messages = emptyList())
        }
    }

    fun onMessageChange(message: String) {
        _uiState.update {
            it.copy(messageInput = message)
        }
    }

    // Voice recognition only prepares an editable draft; explicit send is required.
    fun onVoiceTranscription(text: String) {
        _uiState.update { it.withVoiceTranscript(text) }
    }

    // Voice state management
    fun updateVoiceStatus(status: VoiceStatus) {
        _uiState.update {
            it.copy(
                voiceStatus = status,
                error = if (status == VoiceStatus.ERROR) it.error else null
            )
        }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isVoiceEnabled = enabled,
                voiceStatus = if (enabled) {
                    VoiceStatus.IDLE
                } else {
                    VoiceStatus.IDLE
                }
            )
        }
    }

    fun setVoiceError(message: String) {
        _uiState.update {
            it.copy(
                voiceStatus = VoiceStatus.ERROR,
                error = message
            )
        }
    }

    fun resetVoiceStatus() {
        _uiState.update {
            it.copy(voiceStatus = VoiceStatus.IDLE)
        }
    }

    fun sendMessage() {
        if (!submissionMutex.tryLock()) return

        val currentState = _uiState.value
        val message = currentState.messageInput.trim()

        if (message.isBlank() || currentState.isLoading) {
            submissionMutex.unlock()
            return
        }

        if (message.length > 2000) {
            showError("Please shorten your message to 2,000 characters or fewer.")
            submissionMutex.unlock()
            return
        }

        val discovery =
            schemeDiscoveryRepository.latestSuccessfulDiscovery.value

        val selectedScheme = discovery?.schemes?.firstOrNull {
            it.id == currentState.selectedSchemeId
        }

        if (discovery != null && schemeDiscoveryRepository.latestAttemptedRequest.value != discovery.request) {
            showError("The latest scheme search did not succeed. Discover schemes again before chatting.")
            submissionMutex.unlock()
            return
        }

        if (discovery == null || selectedScheme == null) {
            _uiState.update {
                it.copy(
                    error = "Please discover schemes and select an available scheme before chatting."
                )
            }
            submissionMutex.unlock()
            return
        }

        _uiState.update {
            it.copy(
                messages = it.messages + MitraMessage(
                    role = "user",
                    content = message
                ),
                messageInput = "",
                isLoading = true,
                error = null,
                voiceStatus = if (it.voiceStatus == VoiceStatus.PROCESSING) {
                    VoiceStatus.PROCESSING
                } else {
                    VoiceStatus.IDLE
                }
            )
        }

        viewModelScope.launch {
            try {
                val request = discovery.toChatRequest(
                    schemeId = selectedScheme.id,
                    message = message,
                    history = currentState.messages
                )

                val response = mitraRepository.sendMessage(request)

                _uiState.update {
                    if (schemeDiscoveryRepository.latestSuccessfulDiscovery.value != discovery ||
                        it.selectedSchemeId != selectedScheme.id) return@update it
                    it.copy(
                        messages = it.messages + MitraMessage(
                            role = "assistant",
                            content = response.reply,
                            sources = response.sources.orEmpty()
                        )
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                showError(
                    "Couldn't connect to Mitra. Check your connection and try again."
                )
            } catch (error: MitraRequestException) {
                showError(error.userMessage)
            } catch (_: Exception) {
                showError(
                    "Mitra couldn't complete that request. Please try again."
                )
            } finally {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        voiceStatus = if (
                            it.voiceStatus == VoiceStatus.PROCESSING
                        ) {
                            if (it.error != null) {
                                VoiceStatus.ERROR
                            } else {
                                VoiceStatus.PROCESSING
                            }
                        } else {
                            it.voiceStatus
                        }
                    )
                }

                submissionMutex.unlock()
            }
        }
    }

    private fun showError(message: String) {
        _uiState.update {
            it.copy(
                error = message,
                voiceStatus = if (
                    it.voiceStatus == VoiceStatus.PROCESSING
                ) {
                    VoiceStatus.ERROR
                } else {
                    it.voiceStatus
                }
            )
        }
    }

    fun clearError() {
        _uiState.update {
            it.copy(error = null)
        }
    }
}
