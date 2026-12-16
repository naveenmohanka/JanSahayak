
package com.kiit.jansahayak.features.eligibility

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class EligibilityResultsViewModel : ViewModel() {

    private val _uiState =
        MutableStateFlow(EligibilityResultUiState())

    val uiState = _uiState.asStateFlow()

    fun showLoading() {
        _uiState.update {
            it.copy(isLoading = true, errorMessage = null)
        }
    }

    fun showResults(results: List<EligibilityResult>) {
        _uiState.update {
            it.copy(
                results = results,
                isLoading = false,
                errorMessage = null,
                isSampleData = false
            )
        }
    }

    fun showError(message: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = message
            )
        }
    }

    fun clearResults() {
        _uiState.value = EligibilityResultUiState()
    }
}
