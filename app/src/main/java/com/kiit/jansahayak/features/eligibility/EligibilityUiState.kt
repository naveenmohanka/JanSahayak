
package com.kiit.jansahayak.features.eligibility

import com.kiit.jansahayak.data.model.Scheme

data class EligibilityUiState(
    val state: String = "",
    val district: String = "",
    val panchayat: String = "",
    val issue: String = "",
    val income: String = "",
    val occupation: String = "",

    // Field validation
    val stateError: String? = null,
    val districtError: String? = null,
    val issueError: String? = null,
    val incomeError: String? = null,

    // API discovery state
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val validationError: String? = null,
    val error: String? = null,
    val schemes: List<Scheme> = emptyList()
)
