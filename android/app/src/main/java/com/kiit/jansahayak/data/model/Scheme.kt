
package com.kiit.jansahayak.data.model

data class Scheme(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val benefits: String,
    val eligibility: List<String>,
    val requiredDocuments: List<String>,
    val state: String = "All India",
    val officialUrl: String = "",
    val applyMode: String = "Online",
    val benefitItems: List<String> = emptyList(),
    val issueCategories: List<String> = emptyList(),
    val governmentLevel: String = "central",
    val status: String = "active",
    val eligibilityStatus: String = "UNKNOWN",
    val conditionResults: List<SchemeCondition> = emptyList(),
    val finalGovernmentDecision: String = "",
    val lastVerified: String? = null,
    val assessmentDetails: SchemeAssessmentDetails? = null,
    val isPersonalized: Boolean = false,
    val applicationLifecycle: ApplicationLifecycle? = null
)

data class SchemeCondition(
    val field: String,
    val description: String,
    val status: String,
    val conditionId: String? = null,
    val sourceReferenceId: String? = null
)


/** Saved or browsed metadata must never imply a current individual assessment. */
fun Scheme.asPublicSnapshot(): Scheme = copy(
    isPersonalized = false,
    eligibilityStatus = "UNKNOWN",
    conditionResults = emptyList(),
    eligibility = assessmentDetails?.eligibilityCriteria.orEmpty().map { it.description }.distinct(),
    assessmentDetails = assessmentDetails?.copy(
        missingInformation = null,
        eligibilityGroupResults = emptyList(),
        availabilityStatus = "UNKNOWN",
        availabilityMatchNote = null
    )
)
