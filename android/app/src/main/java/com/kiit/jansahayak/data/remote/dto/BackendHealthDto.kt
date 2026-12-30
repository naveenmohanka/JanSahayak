package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BackendHealthDto(
    @SerializedName("status") val status: String? = null,
    @SerializedName("capabilities") val capabilities: List<String>? = null
) {
    fun supportsFarmerProfile(): Boolean =
        status == "healthy" && capabilities.orEmpty().contains("farmer_profile_v1")
}
