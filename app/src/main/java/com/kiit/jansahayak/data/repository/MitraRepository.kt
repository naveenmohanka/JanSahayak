package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.remote.api.JanSahayakApi
import com.kiit.jansahayak.data.remote.dto.MitraChatRequestDto
import com.kiit.jansahayak.data.remote.dto.MitraChatResponseDto

class MitraRepository(
    private val api: JanSahayakApi
) {
    suspend fun sendMessage(
        request: MitraChatRequestDto
    ): MitraChatResponseDto {
        val response = api.chatWithMitra(request)

        if (response.isSuccessful) {
            return response.body()
                ?: throw Exception("Mitra returned an empty response.")
        }

        throw Exception(
            response.errorBody()?.string()
                ?: "Mitra request failed: ${response.code()}"
        )
    }
}
