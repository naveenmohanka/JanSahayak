
package com.kiit.jansahayak.features.eligibility

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.ExcludedScheme

data class EligibilityResult(
    val id: String,
    val schemeName: String,
    val category: String,
    val status: EligibilityStatus,
    val benefits: String,
    val conditions: List<String>,
    val documents: List<String>,
    val officialUrl: String,
    val scheme: Scheme? = null
)

enum class EligibilityStatus {
    ELIGIBLE,
    NOT_ELIGIBLE,
    UNKNOWN
}

data class EligibilityResultUiState(
    val results: List<EligibilityResult> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSampleData: Boolean = false,
    val excludedSchemes: List<ExcludedScheme> = emptyList()
)
