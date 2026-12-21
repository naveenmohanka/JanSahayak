package com.kiit.jansahayak.features.mitra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.remote.dto.MitraChatMessageDto
import com.kiit.jansahayak.data.remote.dto.MitraChatRequestDto
import com.kiit.jansahayak.data.repository.MitraRepository
import com.kiit.jansahayak.data.repository.MitraRequestException
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SuccessfulSchemeDiscovery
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
    private val mitraRepository: MitraRepository = AppContainer.mitraRepository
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
                        error = null
                    )
                }
            }
        }
    }

    fun selectScheme(schemeId: String) {
        _uiState.update {
            it.copy(selectedSchemeId = schemeId, error = null)
        }
    }

    fun onMessageChange(message: String) {
        _uiState.update { it.copy(messageInput = message) }
    }

    fun sendMessage() {
        if (!submissionMutex.tryLock()) return

        val currentState = _uiState.value
        val message = currentState.messageInput.trim()
        if (message.isBlank() || currentState.isLoading) {
            submissionMutex.unlock()
            return
        }

        val discovery = schemeDiscoveryRepository.latestSuccessfulDiscovery.value
        val selectedScheme = discovery?.schemes?.firstOrNull {
            it.id == currentState.selectedSchemeId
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
                messages = it.messages + MitraMessage(role = "user", content = message),
                messageInput = "",
                isLoading = true,
                error = null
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
                    it.copy(
                        messages = it.messages + MitraMessage(
                            role = "assistant",
                            content = response.reply
                        )
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                showError("Couldn't connect to Mitra. Check your connection and try again.")
            } catch (error: MitraRequestException) {
                showError(error.userMessage)
            } catch (_: Exception) {
                showError("Mitra couldn't complete that request. Please try again.")
            } finally {
                _uiState.update { it.copy(isLoading = false) }
                submissionMutex.unlock()
            }
        }
    }

    private fun SuccessfulSchemeDiscovery.toChatRequest(
        schemeId: String,
        message: String,
        history: List<MitraMessage>
    ) = MitraChatRequestDto(
        state = request.state,
        district = request.district,
        panchayat = request.panchayat,
        issue = request.issue,
        income = request.income,
        occupation = request.occupation,
        schemeId = schemeId,
        message = message,
        history = history.map { MitraChatMessageDto(role = it.role, content = it.content) }
    )

    private fun showError(message: String) {
        _uiState.update { it.copy(error = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
