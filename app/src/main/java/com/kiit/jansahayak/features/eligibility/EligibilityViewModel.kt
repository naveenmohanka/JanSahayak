package com.kiit.jansahayak.features.eligibility

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class EligibilityViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(EligibilityUiState())
    val uiState = _uiState.asStateFlow()
}
