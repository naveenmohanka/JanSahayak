package com.kiit.jansahayak.features.schemes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.FakeSchemeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SchemesViewModel : ViewModel() {
    private val _schemes = MutableStateFlow<List<Scheme>>(emptyList())
    val schemes = _schemes.asStateFlow()

    init {
        viewModelScope.launch { _schemes.value = FakeSchemeRepository().getSchemes() }
    }
}
