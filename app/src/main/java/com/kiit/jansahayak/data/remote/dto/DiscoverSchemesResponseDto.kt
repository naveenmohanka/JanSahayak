package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DiscoverSchemesResponseDto(
    @SerializedName("total_schemes_found") val totalSchemesFound: Int? = null,
    @SerializedName("recommendations") val recommendations: List<SchemeRecommendationDto>? = null
)

data class SchemeRecommendationDto(
    @SerializedName("scheme_id") val schemeId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("government_level") val governmentLevel: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("benefits") val benefits: List<String>? = emptyList(),
    @SerializedName("issue_categories") val issueCategories: List<String>? = emptyList(),
    @SerializedName("required_documents") val requiredDocuments: List<String>? = emptyList(),
    @SerializedName("official_source") val officialSource: String? = null,
    @SerializedName("last_verified") val lastVerified: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("eligibility_status") val eligibilityStatus: String? = null,
    @SerializedName("condition_results") val conditionResults: List<ConditionResultDto>? = emptyList(),
    @SerializedName("final_government_decision") val finalGovernmentDecision: String? = null
)

data class ConditionResultDto(
    @SerializedName("field") val field: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("status") val status: String? = null
)
