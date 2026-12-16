
package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MitraChatResponseDto(
    @SerializedName("reply")
    val reply: String,

    @SerializedName("scheme_id")
    val schemeId: String,

    @SerializedName("scheme_name")
    val schemeName: String,

    @SerializedName("language")
    val language: String
)

