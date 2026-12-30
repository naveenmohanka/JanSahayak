package com.kiit.jansahayak.features.mitra

import com.kiit.jansahayak.data.remote.dto.MitraChatMessageDto
import com.kiit.jansahayak.data.remote.dto.MitraChatRequestDto
import com.kiit.jansahayak.data.repository.SuccessfulSchemeDiscovery

internal fun SuccessfulSchemeDiscovery.toChatRequest(
    schemeId: String,
    message: String,
    history: List<MitraMessage>
) = MitraChatRequestDto(
    state = request.state,
    district = request.district,
    panchayat = request.panchayat,
    issue = request.issue,
    income = request.income,
    occupation = request.occupation,
    farmerProfile = request.farmerProfile,
    schemeId = schemeId,
    message = message,
    history = history.filter { it.content.isNotBlank() }.takeLast(10).map {
        MitraChatMessageDto(
            role = it.role,
            content = it.content.take(3000)
        )
    }
)

