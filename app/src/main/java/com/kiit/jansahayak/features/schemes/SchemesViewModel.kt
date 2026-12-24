package com.kiit.jansahayak.features.schemes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.CatalogueSource
import com.kiit.jansahayak.data.repository.SchemeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SchemesUiState(
    val schemes: List<Scheme> = emptyList(),
    val isLoading: Boolean = true,
    val source: CatalogueSource = CatalogueSource.UNAVAILABLE,
    val errorMessage: String? = null
)

class SchemesViewModel(
    private val repository: SchemeRepository = AppContainer.schemeRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SchemesUiState())
    val uiState = _uiState.asStateFlow()

    init { loadCatalogue(false) }

    fun retryCatalogue() {
        if (!_uiState.value.isLoading) loadCatalogue(true)
    }

    private fun loadCatalogue(forceRefresh: Boolean) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val snapshot = repository.getCatalogue(forceRefresh)
                _uiState.value = SchemesUiState(
                    schemes = snapshot.schemes,
                    isLoading = false,
                    source = snapshot.source,
                    errorMessage = if (snapshot.source == CatalogueSource.UNAVAILABLE)
                        "Catalogue unavailable. Check your connection and retry." else null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Unable to load catalogue.") }
            }
        }
    }
}
