package com.kiit.jansahayak.data.repository

import com.google.gson.JsonParseException
import com.kiit.jansahayak.data.remote.api.JanSahayakApi
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesResponseDto
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

sealed interface SchemeDiscoveryResult {
    data class Success(
        val response: DiscoverSchemesResponseDto,
        val statusCode: Int
    ) : SchemeDiscoveryResult
    data class HttpError(val statusCode: Int) : SchemeDiscoveryResult
    data object NetworkError : SchemeDiscoveryResult
    data object UnexpectedResponse : SchemeDiscoveryResult
}

class RemoteSchemeDiscoveryRepository(
    private val api: JanSahayakApi = RetrofitClient.janSahayakApi
) {
    suspend fun discoverSchemes(
        request: DiscoverSchemesRequestDto
    ): SchemeDiscoveryResult = try {
        api.discoverSchemes(request).toDiscoveryResult()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: IOException) {
        SchemeDiscoveryResult.NetworkError
    } catch (_: JsonParseException) {
        SchemeDiscoveryResult.UnexpectedResponse
    } catch (_: Exception) {
        SchemeDiscoveryResult.UnexpectedResponse
    }
}

private fun Response<DiscoverSchemesResponseDto>.toDiscoveryResult(): SchemeDiscoveryResult {
    if (!isSuccessful) return SchemeDiscoveryResult.HttpError(code())

    val body = body() ?: return SchemeDiscoveryResult.UnexpectedResponse
    if (!body.hasExpectedStructure()) return SchemeDiscoveryResult.UnexpectedResponse

    return SchemeDiscoveryResult.Success(body, code())
}

private fun DiscoverSchemesResponseDto.hasExpectedStructure(): Boolean {
    if ((totalSchemesFound ?: -1) < 0) return false

    val items = recommendations ?: return false
    if (totalSchemesFound != items.size) return false

    return items.all { recommendation ->
        recommendation.schemeName != null &&
            recommendation.eligibilityStatus != null &&
            recommendation.finalGovernmentDecision != null &&
            recommendation.conditionResults?.all { condition ->
                condition.field != null &&
                    condition.description != null &&
                    condition.status != null
            } == true
    }
}
