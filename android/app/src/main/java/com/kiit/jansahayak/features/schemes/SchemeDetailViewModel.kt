package com.kiit.jansahayak.features.schemes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.CatalogueSource
import com.kiit.jansahayak.data.repository.SavedSchemesRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SchemeDetailUiState(
    val isLoading: Boolean = true,
    val scheme: Scheme? = null,
    val isSaved: Boolean = false,
    val isSaving: Boolean = false,
    val isSnapshot: Boolean = false,
    val error: String? = null
)

class SchemeDetailViewModel(
    private val repository: SchemeRepository = AppContainer.schemeRepository,
    private val discoveryRepository: SchemeDiscoveryRepository = AppContainer.schemeDiscoveryRepository,
    private val savedRepository: SavedSchemesRepository = AppContainer.savedSchemesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SchemeDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadedKey: Pair<String, String>? = null

    fun load(schemeId: String, origin: String, force: Boolean = false) {
        val key = schemeId to origin
        if (!force && key == loadedKey) return
        loadedKey = key
        loadJob?.cancel()
        _uiState.value = SchemeDetailUiState()

        loadJob = viewModelScope.launch {
            try {
                val discovery = discoveryRepository.latestSuccessfulDiscovery.value
                val personal = if (origin == "assessment" && discovery?.request != null &&
                    discovery.request == discoveryRepository.latestAttemptedRequest.value) {
                    discovery.schemes.firstOrNull { it.id == schemeId }
                } else null
                val saved = if (origin == "saved") savedRepository.getSavedScheme(schemeId) else null
                val catalogue = if (personal == null && saved == null) repository.getCatalogue(force) else null
                val publicScheme = catalogue?.schemes?.firstOrNull { it.id == schemeId }
                val bookmark = if (personal == null && publicScheme == null) saved ?: savedRepository.getSavedScheme(schemeId) else null
                val scheme = personal ?: publicScheme ?: bookmark
                _uiState.update { it.copy(
                    isLoading = false,
                    scheme = scheme,
                    isSnapshot = bookmark != null || (publicScheme != null && catalogue?.source == CatalogueSource.CACHED),
                    error = if (scheme == null) "Scheme details unavailable. Try refreshing the catalogue." else null
                ) }
                savedRepository.isSaved(schemeId).collectLatest { isSaved ->
                    _uiState.update { it.copy(isSaved = isSaved) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, error = "Unable to load scheme details.") }
            }
        }
    }

    fun toggleSaved() {
        val current = _uiState.value
        val scheme = current.scheme ?: return
        if (current.isSaving) return
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                if (current.isSaved) savedRepository.unsaveScheme(scheme.id)
                else savedRepository.saveScheme(scheme)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(error = "Unable to update saved schemes. Please retry.") }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}
