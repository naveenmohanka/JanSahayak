package com.kiit.jansahayak.data.remote.api

import com.kiit.jansahayak.data.remote.dto.BiharDiscoveryPage
import com.kiit.jansahayak.data.remote.dto.NormalizedPageDto
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import com.kiit.jansahayak.data.remote.dto.NormalizedEligibilityDto
import com.kiit.jansahayak.data.remote.dto.RecommendationFieldsDto
import com.kiit.jansahayak.data.remote.dto.RecommendationRequestDto
import com.kiit.jansahayak.data.remote.dto.RecommendationResultDto
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.GET

interface NormalizedCatalogueApi {
    @GET("v2/schemes/recommendation-fields")
    suspend fun recommendationFields(): RecommendationFieldsDto

    @POST("v2/schemes/recommendations")
    suspend fun recommendations(@Body request: RecommendationRequestDto): RecommendationResultDto

    @GET("v2/schemes")
    suspend fun normalized(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Query("q") query: String?,
        @Query("state") state: String?,
        @Query("district") district: String?,
        @Query("category") category: String?,
        @Query("classification") classification: String?,
        @Query("visibility") visibility: String = "current",
        @Query("mode") mode: String = "keyword"
    ): NormalizedPageDto

    @GET("v2/schemes/bihar-discovery")
    suspend fun biharDiscovery(@Query("limit") limit: Int, @Query("offset") offset: Int): BiharDiscoveryPage

    @GET("v2/schemes/{id}")
    suspend fun normalizedDetail(@Path("id") id: String): NormalizedSchemeDto

    @POST("v2/schemes/{id}/eligibility")
    suspend fun normalizedEligibility(
        @Path("id") id: String,
        @Body profile: Map<String, @JvmSuppressWildcards Any>
    ): NormalizedEligibilityDto
}
