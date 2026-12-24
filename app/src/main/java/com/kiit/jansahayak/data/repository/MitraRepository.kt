package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.remote.api.JanSahayakApi
import com.kiit.jansahayak.data.remote.dto.MitraChatRequestDto
import com.kiit.jansahayak.data.remote.dto.MitraChatResponseDto

class MitraRequestException(
    val userMessage: String,
    cause: Throwable? = null
) : Exception(userMessage, cause)

class MitraRepository(
    private val api: JanSahayakApi
) {
    suspend fun sendMessage(
        request: MitraChatRequestDto
    ): MitraChatResponseDto {
        if (request.farmerProfile != null) {
            val health = api.health()
            if (!health.isSuccessful || health.body()?.supportsFarmerProfile() != true) {
                throw MitraRequestException(
                    "Farmer-specific Mitra advice is not available on this server yet. Please try again after the service update."
                )
            }
        }
        val response = api.chatWithMitra(request)

        if (response.isSuccessful) {
            return response.body()
                ?: throw MitraRequestException(
                    "Mitra returned an empty response. Please try again."
                )
        }

        val message = when {
            response.code() == 429 ->
                "Mitra is busy right now. Please wait a moment and try again."
            response.code() >= 500 ->
                "Mitra is temporarily unavailable. Please try again shortly."
            else ->
                "Mitra couldn't process that request (HTTP ${response.code()}). Please try again."
        }
        throw MitraRequestException(message)
    }
}
