
package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.ExcludedScheme
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import kotlinx.coroutines.flow.StateFlow

sealed interface SchemeDiscoveryResult {
    data class Success(
        val schemes: List<Scheme>,
        val totalCount: Int,
        val statusCode: Int,
        val excludedSchemes: List<ExcludedScheme> = emptyList()
    ) : SchemeDiscoveryResult

    data class HttpError(val statusCode: Int) : SchemeDiscoveryResult
    data class NetworkError(val message: String?) : SchemeDiscoveryResult
    data object FarmerContractUnavailable : SchemeDiscoveryResult
    data object UnexpectedResponse : SchemeDiscoveryResult
}

data class SuccessfulSchemeDiscovery(
    val request: DiscoverSchemesRequestDto,
    val schemes: List<Scheme>,
    val excludedSchemes: List<ExcludedScheme> = emptyList()
)

interface SchemeDiscoveryRepository {
    val latestResult: StateFlow<SchemeDiscoveryResult?>

    // Stores the request associated with the latest successful discovery.
    val latestRequest: StateFlow<DiscoverSchemesRequestDto?>

    // Stores the most recent request, including attempts that failed.
    val latestAttemptedRequest: StateFlow<DiscoverSchemesRequestDto?>

    // Request and schemes are published together and remain unchanged on failure.
    val latestSuccessfulDiscovery: StateFlow<SuccessfulSchemeDiscovery?>

    suspend fun discoverSchemes(
        request: DiscoverSchemesRequestDto
    ): SchemeDiscoveryResult
}
