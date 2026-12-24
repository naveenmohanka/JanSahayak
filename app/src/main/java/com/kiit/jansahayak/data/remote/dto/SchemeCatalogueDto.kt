package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SchemeCatalogueDto(
    @SerializedName("total_schemes") val totalSchemes: Int? = null,
    @SerializedName("schemes") val schemes: List<SchemeRecommendationDto>? = null
)
