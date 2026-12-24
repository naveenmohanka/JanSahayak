package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DiscoverSchemesRequestDto(
    @SerializedName("state") val state: String,
    @SerializedName("district") val district: String,
    @SerializedName("panchayat") val panchayat: String? = null,
    @SerializedName("issue") val issue: String,
    @SerializedName("income") val income: Double? = null,
    @SerializedName("occupation") val occupation: String? = null,

    @SerializedName("farmer_profile") val farmerProfile: FarmerProfileDto? = null
)
