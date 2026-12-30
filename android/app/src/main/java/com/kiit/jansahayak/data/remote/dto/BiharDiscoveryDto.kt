package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BiharDiscoveryPage(
    val total: Int,
    val limit: Int,
    val offset: Int,
    val items: List<BiharDiscoveryItem>
)

data class BiharDiscoveryItem(
    val id: String,
    val name: String,
    @SerializedName("official_url") val officialUrl: String,
    val verified: Boolean
)
