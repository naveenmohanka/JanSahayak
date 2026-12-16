
package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import kotlinx.coroutines.flow.StateFlow

sealed interface SchemeDiscoveryResult {
    data class Success(
        val schemes: List<Scheme>,
        val totalCount: Int,
        val statusCode: Int
    ) : SchemeDiscoveryResult

    data class HttpError(val statusCode: Int) : SchemeDiscoveryResult
    data class NetworkError(val message: String?) : SchemeDiscoveryResult
    data object UnexpectedResponse : SchemeDiscoveryResult
}

interface SchemeDiscoveryRepository {
    val latestResult: StateFlow<SchemeDiscoveryResult?>

    // Stores the request associated with the latest successful discovery.
    val latestRequest: StateFlow<DiscoverSchemesRequestDto?>

    suspend fun discoverSchemes(
        request: DiscoverSchemesRequestDto
    ): SchemeDiscoveryResult
}
