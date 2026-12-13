package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DiscoverSchemesResponseDto(
    @SerializedName("total_schemes_found") val totalSchemesFound: Int? = null,
    @SerializedName("recommendations") val recommendations: List<SchemeRecommendationDto>? = null
)

data class SchemeRecommendationDto(
    @SerializedName("scheme_name") val schemeName: String? = null,
    @SerializedName("eligibility_status") val eligibilityStatus: String? = null,
    @SerializedName("condition_results") val conditionResults: List<ConditionResultDto>? = null,
    @SerializedName("final_government_decision") val finalGovernmentDecision: String? = null
)

data class ConditionResultDto(
    @SerializedName("field") val field: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("status") val status: String? = null
)
