package com.kiit.jansahayak.data.remote.api

import com.kiit.jansahayak.features.mitra.AssistantTurn
import com.kiit.jansahayak.features.mitra.AssistantAnswer
import com.kiit.jansahayak.features.mitra.GuideRequest
import com.kiit.jansahayak.features.mitra.GuideAnswer
import retrofit2.http.Body
import retrofit2.http.POST

interface MitraAssistantApi {
    @POST("mitra/guide")
    suspend fun guide(@Body request: GuideRequest): GuideAnswer

    @POST("mitra/interpret")
    suspend fun interpret(@Body request: AssistantTurn): AssistantAnswer
}
