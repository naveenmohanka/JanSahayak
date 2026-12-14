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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class SchemesViewModel(
    private val repository: SchemeRepository = AppContainer.schemeRepository,
    private val discoveryRepository: SchemeDiscoveryRepository = AppContainer.schemeDiscoveryRepository
) : ViewModel() {
    private val _schemes = MutableStateFlow<List<Scheme>>(emptyList())
    val schemes = _schemes.asStateFlow()

    init {
        viewModelScope.launch {
            val mockSchemes = repository.getSchemes()
            discoveryRepository.latestResult.collect { result ->
                _schemes.value = when (result) {
                    null -> mockSchemes
                    is SchemeDiscoveryResult.Success -> result.schemes.filter {
                        it.status.equals("active", ignoreCase = true)
                    }
                    else -> emptyList()
                }
            }
        }
    }
}
