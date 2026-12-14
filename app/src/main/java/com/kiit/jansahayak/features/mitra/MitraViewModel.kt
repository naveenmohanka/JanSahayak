package com.kiit.jansahayak.features.mitra

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MitraViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MitraUiState())
    val uiState = _uiState.asStateFlow()
}
