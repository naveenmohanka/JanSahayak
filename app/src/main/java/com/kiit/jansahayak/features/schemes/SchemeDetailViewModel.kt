package com.kiit.jansahayak.features.schemes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import com.kiit.jansahayak.data.repository.SchemeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SchemeDetailUiState(
    val isLoading: Boolean = true,
    val scheme: Scheme? = null
)

class SchemeDetailViewModel(
    private val repository: SchemeRepository = AppContainer.schemeRepository,
    private val discoveryRepository: SchemeDiscoveryRepository = AppContainer.schemeDiscoveryRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SchemeDetailUiState())
    val uiState = _uiState.asStateFlow()
    private var loadedId: String? = null

    fun load(schemeId: String) {
        if (loadedId == schemeId) return
        loadedId = schemeId
        viewModelScope.launch {
            val remote = (discoveryRepository.latestResult.value as? SchemeDiscoveryResult.Success)
                ?.schemes?.firstOrNull { it.id == schemeId }
            val scheme = remote ?: repository.getSchemes().firstOrNull { it.id == schemeId }
            _uiState.value = SchemeDetailUiState(isLoading = false, scheme = scheme)
        }
    }
}
