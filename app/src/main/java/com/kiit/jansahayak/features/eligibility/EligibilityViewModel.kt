
package com.kiit.jansahayak.features.eligibility

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EligibilityViewModel(
    private val repository: SchemeDiscoveryRepository =
        AppContainer.schemeDiscoveryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EligibilityUiState())
    val uiState = _uiState.asStateFlow()

    fun onStateChanged(value: String) =
        updateForm { copy(state = value, stateError = null) }

    fun onDistrictChanged(value: String) =
        updateForm { copy(district = value, districtError = null) }

    fun onPanchayatChanged(value: String) =
        updateForm { copy(panchayat = value) }

    fun onIssueChanged(value: String) =
        updateForm { copy(issue = value, issueError = null) }

    fun onIncomeChanged(value: String) =
        updateForm { copy(income = value, incomeError = null) }

    fun onOccupationChanged(value: String) =
        updateForm { copy(occupation = value) }

    fun validateInputs(): Boolean {
        val current = _uiState.value
        val income = current.income.trim().toDoubleOrNull()

        val stateError =
            if (current.state.isBlank()) "State is required" else null

        val districtError =
            if (current.district.isBlank()) "District is required" else null

        val issueError =
            if (current.issue.isBlank()) "Issue is required" else null

        val incomeError = when {
            current.income.isBlank() -> null
            income == null || !income.isFinite() ->
                "Enter a valid income amount"
            income < 0 -> "Income cannot be negative"
            else -> null
        }

        _uiState.update {
            it.copy(
                stateError = stateError,
                districtError = districtError,
                issueError = issueError,
                incomeError = incomeError
            )
        }

        return stateError == null &&
                districtError == null &&
                issueError == null &&
                incomeError == null
    }

    fun discoverSchemes() {
        if (!validateInputs()) {
            _uiState.update {
                it.copy(
                    validationError = "Please correct the highlighted fields.",
                    hasSearched = false,
                    schemes = emptyList()
                )
            }
            return
        }

        val form = _uiState.value

        val request = DiscoverSchemesRequestDto(
            state = form.state.trim(),
            district = form.district.trim(),
            panchayat = form.panchayat.trim()
                .takeIf(String::isNotEmpty),
            issue = form.issue.trim(),
            income = form.income.trim().toDoubleOrNull(),
            occupation = form.occupation.trim()
                .takeIf(String::isNotEmpty)
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    hasSearched = false,
                    error = null,
                    validationError = null,
                    schemes = emptyList()
                )
            }

            when (val result = repository.discoverSchemes(request)) {
                is SchemeDiscoveryResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasSearched = true,
                            schemes = result.schemes.filter { scheme ->
                                scheme.status.equals("active", true)
                            }
                        )
                    }
                }

                is SchemeDiscoveryResult.HttpError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "The server returned HTTP ${result.statusCode}."
                        )
                    }
                }

                is SchemeDiscoveryResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "Network error: ${result.message ?: "Unknown connection error"}"
                        )
                    }
                }

                SchemeDiscoveryResult.UnexpectedResponse -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "Unexpected server response. Please try again."
                        )
                    }
                }
            }
        }
    }

    fun markResultsNavigationHandled() {
        _uiState.update {
            it.copy(hasSearched = false)
        }
    }

    private fun updateForm(
        transform: EligibilityUiState.() -> EligibilityUiState
    ) {
        _uiState.update {
            transform(it).copy(
                hasSearched = false,
                schemes = emptyList(),
                error = null,
                validationError = null
            )
        }
    }
}
