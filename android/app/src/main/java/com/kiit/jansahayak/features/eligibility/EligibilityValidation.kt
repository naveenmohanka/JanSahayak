package com.kiit.jansahayak.features.eligibility

import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto

internal data class EligibilityInputErrors(
    val stateError: String?,
    val districtError: String?,
    val issueError: String?,
    val incomeError: String?
) {
    val isValid: Boolean
        get() = stateError == null && districtError == null &&
            issueError == null && incomeError == null
}

internal fun validateEligibilityInputs(form: EligibilityUiState): EligibilityInputErrors {
    val income = form.income.trim().toDoubleOrNull()
    val incomeError = when {
        form.income.isBlank() -> null
        income == null || !income.isFinite() -> "Enter a valid income amount"
        income < 0 -> "Income cannot be negative"
        else -> null
    }
    return EligibilityInputErrors(
        stateError = if (form.state.isBlank()) "State is required" else null,
        districtError = if (form.district.isBlank()) "District is required" else null,
        issueError = if (form.issue.isBlank()) "Issue is required" else null,
        incomeError = incomeError
    )
}

internal fun FarmerProfileDto.withoutNotificationAnswers() = copy(
        farmerGrowsNotifiedCrop = null,
        farmIsInNotifiedArea = null,
        farmerHasInsurableInterest = null,
        insuranceUnit = null
    )

