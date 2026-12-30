
package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MitraChatRequestDto(
    @SerializedName("state")
    val state: String,

    @SerializedName("district")
    val district: String,

    @SerializedName("issue")
    val issue: String,

    @SerializedName("scheme_id")
    val schemeId: String,

    @SerializedName("panchayat")
    val panchayat: String? = null,

    @SerializedName("income")
    val income: Double? = null,

    @SerializedName("occupation")
    val occupation: String? = null,

    @SerializedName("message")
    val message: String,

    @SerializedName("history")
    val history: List<MitraChatMessageDto> = emptyList(),

    @SerializedName("farmer_profile") val farmerProfile: FarmerProfileDto? = null
)

data class MitraChatMessageDto(
    @SerializedName("role")
    val role: String,

    @SerializedName("content")
    val content: String
)
