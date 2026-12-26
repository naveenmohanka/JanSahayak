
package com.kiit.jansahayak.data.repository

import com.google.gson.JsonParseException
import com.kiit.jansahayak.data.mapper.toDomain
import com.kiit.jansahayak.data.remote.api.JanSahayakApi
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesResponseDto
import com.kiit.jansahayak.data.remote.dto.SchemeRecommendationDto
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Response
import java.io.IOException
import java.net.URI
import java.time.LocalDate
import java.util.Locale

class RemoteSchemeDiscoveryRepository(
    private val api: JanSahayakApi = RetrofitClient.janSahayakApi
) : SchemeDiscoveryRepository {

    private val _latestResult = MutableStateFlow<SchemeDiscoveryResult?>(null)
    override val latestResult = _latestResult.asStateFlow()

    private val _latestRequest =
        MutableStateFlow<DiscoverSchemesRequestDto?>(null)
    override val latestRequest = _latestRequest.asStateFlow()

    private val _latestAttemptedRequest =
        MutableStateFlow<DiscoverSchemesRequestDto?>(null)
    override val latestAttemptedRequest = _latestAttemptedRequest.asStateFlow()

    private val _latestSuccessfulDiscovery =
        MutableStateFlow<SuccessfulSchemeDiscovery?>(null)
    override val latestSuccessfulDiscovery =
        _latestSuccessfulDiscovery.asStateFlow()

    override suspend fun discoverSchemes(
        request: DiscoverSchemesRequestDto
    ): SchemeDiscoveryResult {
        _latestAttemptedRequest.value = request

        val result = try {
            if (request.farmerProfile != null) {
                val health = api.health()
                if (!health.isSuccessful) {
                    SchemeDiscoveryResult.HttpError(health.code())
                } else if (health.body()?.supportsFarmerProfile() != true) {
                    SchemeDiscoveryResult.FarmerContractUnavailable
                } else {
                    api.discoverSchemes(request).toDiscoveryResult(requireFarmerContract = true)
                }
            } else {
                api.discoverSchemes(request).toDiscoveryResult()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IOException) {
            SchemeDiscoveryResult.NetworkError(error.message)
        } catch (_: JsonParseException) {
            SchemeDiscoveryResult.UnexpectedResponse
        } catch (_: Exception) {
            SchemeDiscoveryResult.UnexpectedResponse
        }

        if (result is SchemeDiscoveryResult.Success) {
            _latestRequest.value = request
            _latestSuccessfulDiscovery.value = SuccessfulSchemeDiscovery(
                request = request,
                schemes = result.schemes,
                excludedSchemes = result.excludedSchemes
            )
        }

        _latestResult.value = result

        return result
    }
}

private fun Response<DiscoverSchemesResponseDto>.toDiscoveryResult(
    requireFarmerContract: Boolean = false
): SchemeDiscoveryResult {
    if (!isSuccessful) return SchemeDiscoveryResult.HttpError(code())

    val body = body() ?: return SchemeDiscoveryResult.UnexpectedResponse
    if (requireFarmerContract && body.farmerProfileProcessed != true) {
        return SchemeDiscoveryResult.FarmerContractUnavailable
    }
    val recommendations = body.recommendations
        ?: return SchemeDiscoveryResult.UnexpectedResponse
    val total = body.totalSchemesFound
        ?: return SchemeDiscoveryResult.UnexpectedResponse

    if (total < 0 || total != recommendations.size) {
        return SchemeDiscoveryResult.UnexpectedResponse
    }

    if (!recommendations.all(SchemeRecommendationDto::hasExpectedStructure)) {
        return SchemeDiscoveryResult.UnexpectedResponse
    }

    return SchemeDiscoveryResult.Success(
        schemes = recommendations.map(SchemeRecommendationDto::toDomain),
        totalCount = total,
        statusCode = code(),
        excludedSchemes = body.excludedSchemes.orEmpty().map { it.toDomain() }
    )
}

internal fun SchemeRecommendationDto.hasExpectedStructure(): Boolean {
    val validGovernmentLevels = setOf("central", "state", "district")
    val validSchemeStatuses = setOf("active", "inactive", "under_review")
    val validEligibilityStatuses = setOf("MET", "NOT_MET", "UNKNOWN")

    if (schemeId.isNullOrBlank() || name.isNullOrBlank() || description.isNullOrBlank()) return false
    if (governmentLevel.normalized() !in validGovernmentLevels) return false
    if (status.normalized() !in validSchemeStatuses) return false
    if (eligibilityStatus.normalizedStatus() !in validEligibilityStatuses) return false
    if (finalGovernmentDecision.isNullOrBlank()) return false
    if (issueCategories.isNullOrEmpty() || issueCategories.any(String::isBlank)) return false

    val benefits = benefits ?: return false
    val documents = requiredDocuments ?: return false
    val conditions = conditionResults ?: return false

    if (benefits.any(String::isBlank) || documents.any(String::isBlank)) return false

    val sourceIsValid = runCatching {
        val uri = URI(requireNotNull(officialSource))
        uri.scheme.lowercase(Locale.ROOT) in setOf("http", "https") &&
                !uri.host.isNullOrBlank()
    }.getOrDefault(false)

    val dateIsValid = lastVerified == null ||
            runCatching {
                LocalDate.parse(lastVerified)
            }.isSuccess

    return sourceIsValid && dateIsValid && conditions.all { condition ->
        !condition.field.isNullOrBlank() &&
                !condition.description.isNullOrBlank() &&
                condition.status.normalizedStatus() in validEligibilityStatuses
    }
}

private fun String?.normalized(): String =
    this.orEmpty().trim().lowercase(Locale.ROOT)

private fun String?.normalizedStatus(): String =
    this.orEmpty().trim().uppercase(Locale.ROOT)
