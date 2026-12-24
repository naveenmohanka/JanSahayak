package com.kiit.jansahayak.features.schemes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import com.kiit.jansahayak.data.repository.SchemeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SchemesUiState(
    val schemes: List<Scheme> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class SchemesViewModel(
    private val repository: SchemeRepository = AppContainer.schemeRepository,
    private val discoveryRepository: SchemeDiscoveryRepository =
        AppContainer.schemeDiscoveryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SchemesUiState())
    val uiState = _uiState.asStateFlow()

    private var localSchemes: List<Scheme> = emptyList()

    init {
        viewModelScope.launch {
            localSchemes = try {
                repository.getSchemes()
            } catch (_: Exception) {
                emptyList()
            }

            _uiState.update { it.copy(schemes = localSchemes, isLoading = false) }

            discoveryRepository.latestResult.collect { result ->
                when (result) {
                    null -> Unit
                    is SchemeDiscoveryResult.Success -> {
                        _uiState.update {
                            it.copy(
                                schemes = result.schemes.filter { scheme ->
                                    scheme.status.equals("active", ignoreCase = true)
                                },
                                isLoading = false,
                                errorMessage = null
                            )
                        }
                    }
                    is SchemeDiscoveryResult.HttpError -> showRemoteError(
                        "Remote schemes could not be loaded (HTTP ${result.statusCode}). Showing available schemes."
                    )
                    is SchemeDiscoveryResult.NetworkError -> showRemoteError(
                        "Remote schemes could not be loaded. Check your connection and retry. Showing available schemes."
                    )
                    SchemeDiscoveryResult.FarmerContractUnavailable -> showRemoteError(
                        "Farmer scheme checks are not available on this server yet. Showing previously available schemes."
                    )
                    SchemeDiscoveryResult.UnexpectedResponse -> showRemoteError(
                        "Remote schemes could not be loaded because the server response was invalid. Showing available schemes."
                    )
                }
            }
        }
    }

    fun retryDiscovery() {
        if (_uiState.value.isLoading) return

        val request = discoveryRepository.latestAttemptedRequest.value
        if (request == null) {
            showRemoteError("Run scheme discovery from Eligibility before retrying remote schemes.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                discoveryRepository.discoverSchemes(request)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showRemoteError(
                    "Remote schemes could not be loaded. ${error.message ?: "Please retry."}"
                )
            }
        }
    }

    private fun showRemoteError(message: String) {
        _uiState.update {
            it.copy(
                schemes = it.schemes.ifEmpty { localSchemes },
                isLoading = false,
                errorMessage = message
            )
        }
    }
}
