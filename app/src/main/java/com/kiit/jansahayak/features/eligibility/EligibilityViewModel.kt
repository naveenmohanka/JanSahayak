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
    private val repository: SchemeDiscoveryRepository = AppContainer.schemeDiscoveryRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(EligibilityUiState())
    val uiState = _uiState.asStateFlow()

    fun onStateChanged(value: String) = updateForm { copy(state = value) }
    fun onDistrictChanged(value: String) = updateForm { copy(district = value) }
    fun onPanchayatChanged(value: String) = updateForm { copy(panchayat = value) }
    fun onIssueChanged(value: String) = updateForm { copy(issue = value) }
    fun onIncomeChanged(value: String) = updateForm { copy(income = value) }
    fun onOccupationChanged(value: String) = updateForm { copy(occupation = value) }

    fun discoverSchemes() {
        val form = _uiState.value
        val income = if (form.income.isBlank()) null else form.income.toDoubleOrNull()
        if (form.state.isBlank() || form.district.isBlank() || form.issue.isBlank()) {
            update { copy(validationError = "State, district and issue are required.", hasSearched = false, schemes = emptyList()) }
            return
        }
        if (form.income.isNotBlank() && (income == null || !income.isFinite() || income < 0)) {
            update { copy(validationError = "Enter a valid non-negative annual income.", hasSearched = false, schemes = emptyList()) }
            return
        }

        val request = DiscoverSchemesRequestDto(
            state = form.state.trim(),
            district = form.district.trim(),
            panchayat = form.panchayat.trim().takeIf(String::isNotEmpty),
            issue = form.issue.trim(),
            income = income,
            occupation = form.occupation.trim().takeIf(String::isNotEmpty)
        )

        viewModelScope.launch {
            update {
                copy(isLoading = true, hasSearched = false, error = null, validationError = null)
            }
            when (val result = repository.discoverSchemes(request)) {
                is SchemeDiscoveryResult.Success -> update {
                    copy(
                        isLoading = false,
                        hasSearched = true,
                        schemes = result.schemes.filter { it.status.equals("active", true) }
                    )
                }
                is SchemeDiscoveryResult.HttpError -> update {
                    copy(isLoading = false, error = "The server returned HTTP ${result.statusCode}.")
                }
                is SchemeDiscoveryResult.NetworkError -> update {
                    copy(
                        isLoading = false,
                        error = "Network error: ${result.message ?: "Unknown connection error"}"
                    )
                }
                SchemeDiscoveryResult.UnexpectedResponse -> update {
                    copy(isLoading = false, error = "The server returned an unexpected response. Please try again later.")
                }
            }
        }
    }

    private fun updateForm(transform: EligibilityUiState.() -> EligibilityUiState) {
        _uiState.update {
            transform(it).copy(
                hasSearched = false,
                schemes = emptyList(),
                error = null,
                validationError = null
            )
        }
    }

    private fun update(transform: EligibilityUiState.() -> EligibilityUiState) {
        _uiState.update { transform(it) }
    }
}
