package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.kiit.jansahayak.data.model.ApplicationLifecycle

data class ApplicationLifecycleDto(
    val status: String? = null,
    @SerializedName("opens_on") val opensOn: String? = null,
    @SerializedName("closes_on") val closesOn: String? = null,
    @SerializedName("verified_on") val verifiedOn: String? = null,
    @SerializedName("source_url") val sourceUrl: String? = null,
    @SerializedName("as_of") val asOf: String? = null
) {
    fun toDomain() = ApplicationLifecycle(status, opensOn, closesOn, verifiedOn, sourceUrl, asOf)
}
