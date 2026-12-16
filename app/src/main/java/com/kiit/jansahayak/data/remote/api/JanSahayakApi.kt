package com.kiit.jansahayak.data.remote.api

import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import com.kiit.jansahayak.data.remote.dto.MitraChatRequestDto
import com.kiit.jansahayak.data.remote.dto.MitraChatResponseDto
interface JanSahayakApi {
    @POST("discover-schemes")
    suspend fun discoverSchemes(
        @Body request: DiscoverSchemesRequestDto

    ): Response<DiscoverSchemesResponseDto>
    @POST("mitra/chat")
    suspend fun chatWithMitra(
        @Body request: MitraChatRequestDto
    ): Response<MitraChatResponseDto>
}
