
package com.kiit.jansahayak.features.eligibility

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto
import com.kiit.jansahayak.data.repository.ProfilePreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EligibilityViewModel(
    private val repository: SchemeDiscoveryRepository =
        AppContainer.schemeDiscoveryRepository,
    private val profileRepository: ProfilePreferencesRepository =
        AppContainer.profilePreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EligibilityUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadFarmerProfile()
    }

    fun loadFarmerProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(farmerProfileLoaded = false, farmerProfileError = null) }
            try {
                val saved = profileRepository.farmerProfile.first()
                _uiState.update { current ->
                    val state = current.state.ifBlank { saved?.state.orEmpty() }
                    val district = current.district.ifBlank { saved?.district.orEmpty() }
                    val profile = saved ?: FarmerProfileDto()
                    val matchesLocation = state.equals(profile.state.orEmpty(), true) &&
                            district.equals(profile.district.orEmpty(), true)
                    current.copy(
                        state = state,
                        district = district,
                        farmerProfile = if (matchesLocation) profile else profile.withoutNotificationAnswers(),
                        farmerProfileLoaded = true
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(farmerProfileError = "Saved farmer details could not be loaded. Retry before including farmer information.")
                }
            }
        }
    }

    fun onIncludeFarmerProfileChanged(include: Boolean) =
        updateForm { copy(includeFarmerProfile = include && farmerProfileLoaded) }

    fun onFarmerProfileChanged(value: FarmerProfileDto) =
        updateForm {
            val notificationChanged = farmerProfile.crop != value.crop ||
                    farmerProfile.season != value.season ||
                    farmerProfile.cropYear != value.cropYear ||
                    farmerProfile.insuranceUnit != value.insuranceUnit
            copy(farmerProfile = if (notificationChanged) value.copy(
                farmerGrowsNotifiedCrop = null,
                farmIsInNotifiedArea = null,
                farmerHasInsurableInterest = null
            ) else value)
        }

    fun onStateChanged(value: String) =
        updateForm {
            copy(state = value, stateError = null,
                farmerProfile = if (state.trim().equals(value.trim(), true)) farmerProfile
                else farmerProfile.withoutNotificationAnswers())
        }

    fun onDistrictChanged(value: String) =
        updateForm {
            copy(district = value, districtError = null,
                farmerProfile = if (district.trim().equals(value.trim(), true)) farmerProfile
                else farmerProfile.withoutNotificationAnswers())
        }

    private fun FarmerProfileDto.withoutNotificationAnswers() = copy(
        farmerGrowsNotifiedCrop = null,
        farmIsInNotifiedArea = null,
        farmerHasInsurableInterest = null,
        insuranceUnit = null
    )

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
        if (_uiState.value.isLoading) return
        if (!validateInputs()) {
            _uiState.update {
                it.copy(
                    validationError = "Please correct the highlighted fields.",
                    hasSearched = false,
                    schemes = emptyList(),
                    excludedSchemes = emptyList()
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
            issue = canonicalIssueCategory(form.issue),
            income = form.income.trim().toDoubleOrNull(),
            occupation = form.occupation.trim()
                .takeIf(String::isNotEmpty),
            farmerProfile = form.farmerProfile.takeIf { form.includeFarmerProfile && form.farmerProfileLoaded }
                ?.copy(state = form.state.trim(), district = form.district.trim())
        )

        _uiState.update {
            it.copy(
                isLoading = true,
                hasSearched = false,
                error = null,
                validationError = null,
                schemes = emptyList(),
                excludedSchemes = emptyList()
            )
        }

        viewModelScope.launch {
            try {
                request.farmerProfile?.let { profile ->
                    profileRepository.saveFarmerProfile(profile)
                    _uiState.update { it.copy(farmerProfile = profile) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "Could not save farmer details. Please retry.")
                }
                return@launch
            }

            when (val result = repository.discoverSchemes(request)) {
                is SchemeDiscoveryResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasSearched = true,
                            excludedSchemes = result.excludedSchemes,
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

                SchemeDiscoveryResult.FarmerContractUnavailable -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "Farmer scheme checks require an updated server. Your answers are saved; try again later or turn off farmer information for a general search."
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
            if (it.isLoading) return@update it
            transform(it).copy(
                hasSearched = false,
                schemes = emptyList(),
                excludedSchemes = emptyList(),
                error = null,
                validationError = null
            )
        }
    }
}
