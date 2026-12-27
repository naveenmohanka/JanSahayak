package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RecommendationFieldDto(
    val name: String,
    val kind: String,
    val guidance: List<String>,
    val categories: List<String>
)

data class RecommendationFieldsDto(
    val categories: List<String>,
    val fields: List<RecommendationFieldDto>,
    val scope: String
)

data class RecommendationRequestDto(
    val state: String?,
    val district: String?,
    val category: String?,
    val profile: Map<String, @JvmSuppressWildcards Any>,
    val q: String? = null,
    val occupation: String? = null
)

data class RecommendationRowDto(
    val scheme: NormalizedSchemeDto,
    val outcome: String,
    val geography: String,
    @SerializedName("missing_information") val missing: List<String>,
    val explanation: String,
    val eligibility: NormalizedEligibilityDto?
)

data class RecommendationResultDto(
    val scope: String,
    val considered: Int,
    @SerializedName("outside_location") val outsideLocation: Int,
    val counts: Map<String, Int>,
    val items: List<RecommendationRowDto>,
    @SerializedName("search_mode") val searchMode: String? = null,
    @SerializedName("search_truncated") val searchTruncated: Boolean = false
)
