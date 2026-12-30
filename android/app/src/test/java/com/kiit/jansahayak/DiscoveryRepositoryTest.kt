package com.kiit.jansahayak

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.kiit.jansahayak.data.mapper.toDomain
import com.kiit.jansahayak.data.remote.api.JanSahayakApi
import com.kiit.jansahayak.data.remote.dto.BackendHealthDto
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesResponseDto
import com.kiit.jansahayak.data.remote.dto.MitraChatRequestDto
import com.kiit.jansahayak.data.remote.dto.MitraChatResponseDto
import com.kiit.jansahayak.data.remote.dto.SchemeRecommendationDto
import com.kiit.jansahayak.data.repository.MitraRepository
import com.kiit.jansahayak.data.repository.MitraRequestException
import com.kiit.jansahayak.data.repository.RemoteSchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class DiscoveryRepositoryTest {
    private val gson = GsonBuilder().serializeNulls().create()

    @Test
    fun repositoryRejectsCountMismatchAndMissingRequiredFields() = runBlocking {
        val mismatch = DiscoverSchemesResponseDto(2, emptyList())
        val missingName = gson.fromJson(
            responseJson(condition = false).replace("\"name\":\"Pradhan Mantri Kisan Samman Nidhi (PM-KISAN)\",", ""),
            DiscoverSchemesResponseDto::class.java
        )

        assertTrue(repository(Response.success(mismatch)).discoverSchemes(request()) is SchemeDiscoveryResult.UnexpectedResponse)
        assertTrue(repository(Response.success(missingName)).discoverSchemes(request()) is SchemeDiscoveryResult.UnexpectedResponse)
    }

    @Test
    fun repositoryAcceptsEmptyAndUnknownEligibilityResponse() = runBlocking {
        val body = gson.fromJson(responseJson(condition = false, emptyLists = true), DiscoverSchemesResponseDto::class.java)
        val result = repository(Response.success(body)).discoverSchemes(request()) as SchemeDiscoveryResult.Success

        assertEquals("UNKNOWN", result.schemes.single().eligibilityStatus)
        assertTrue(result.schemes.single().benefitItems.isEmpty())
        assertTrue(result.schemes.single().conditionResults.isEmpty())
    }

    @Test
    fun repositoryAcceptsNotMetStatusesAndEmptyCatalogue() = runBlocking {
        val notMetBody = gson.fromJson(
            responseJson(condition = true)
                .replace("\"eligibility_status\":\"UNKNOWN\"", "\"eligibility_status\":\"NOT_MET\"")
                .replace("\"status\":\"MET\"", "\"status\":\"NOT_MET\""),
            DiscoverSchemesResponseDto::class.java
        )
        val notMet = repository(Response.success(notMetBody)).discoverSchemes(request()) as SchemeDiscoveryResult.Success
        val empty = repository(Response.success(DiscoverSchemesResponseDto(0, emptyList())))
            .discoverSchemes(request()) as SchemeDiscoveryResult.Success

        assertEquals("NOT_MET", notMet.schemes.single().eligibilityStatus)
        assertEquals("NOT_MET", notMet.schemes.single().conditionResults.single().status)
        assertEquals(0, empty.totalCount)
        assertTrue(empty.schemes.isEmpty())
    }

    @Test
    fun repositoryKeepsLastSuccessfulContextWhenLaterDiscoveryFails() = runBlocking {
        var callCount = 0
        val api = object : JanSahayakApi {
            override suspend fun health(): Response<BackendHealthDto> = error("General discovery should not call health")
            override suspend fun discoverSchemes(
                request: DiscoverSchemesRequestDto
            ): Response<DiscoverSchemesResponseDto> {
                callCount++
                return if (callCount == 1) {
                    val body = gson.fromJson(
                        responseJson(condition = true),
                        DiscoverSchemesResponseDto::class.java
                    )
                    Response.success(body)
                } else {
                    Response.error(
                        503,
                        "unavailable".toResponseBody("text/plain".toMediaType())
                    )
                }
            }

            override suspend fun chatWithMitra(
                request: MitraChatRequestDto
            ): Response<MitraChatResponseDto> = error("Not used by this test")
        }
        val repository = RemoteSchemeDiscoveryRepository(api)
        val successfulRequest = request()
        val failedRequest = request().copy(state = "Bihar", issue = "health")

        assertTrue(repository.discoverSchemes(successfulRequest) is SchemeDiscoveryResult.Success)
        val successfulContext = repository.latestSuccessfulDiscovery.value

        assertEquals(SchemeDiscoveryResult.HttpError(503), repository.discoverSchemes(failedRequest))
        assertEquals(successfulContext, repository.latestSuccessfulDiscovery.value)
        assertEquals(successfulRequest, repository.latestRequest.value)
        assertEquals(failedRequest, repository.latestAttemptedRequest.value)
    }

    @Test
    fun repositoryPreservesHttpErrorsAndMapsNetworkFailures() = runBlocking {
        val httpError = Response.error<DiscoverSchemesResponseDto>(
            503, "unavailable".toResponseBody("text/plain".toMediaType())
        )
        assertEquals(SchemeDiscoveryResult.HttpError(503), repository(httpError).discoverSchemes(request()))

        val networkRepository = RemoteSchemeDiscoveryRepository(object : JanSahayakApi {
            override suspend fun health(): Response<BackendHealthDto> = error("General discovery should not call health")
            override suspend fun discoverSchemes(request: DiscoverSchemesRequestDto): Response<DiscoverSchemesResponseDto> {
                throw IOException("offline")
            }

            override suspend fun chatWithMitra(request: MitraChatRequestDto): Response<MitraChatResponseDto> =
                error("Not used by this test")
        })
        assertEquals(SchemeDiscoveryResult.NetworkError("offline"), networkRepository.discoverSchemes(request()))
    }

    @Test
    fun repositoryMapsMalformedJsonAndRethrowsCancellation() = runBlocking {
        val malformedRepository = RemoteSchemeDiscoveryRepository(object : JanSahayakApi {
            override suspend fun health(): Response<BackendHealthDto> = error("General discovery should not call health")
            override suspend fun discoverSchemes(request: DiscoverSchemesRequestDto): Response<DiscoverSchemesResponseDto> {
                throw JsonSyntaxException("bad json")
            }

            override suspend fun chatWithMitra(request: MitraChatRequestDto): Response<MitraChatResponseDto> =
                error("Not used by this test")
        })
        assertEquals(SchemeDiscoveryResult.UnexpectedResponse, malformedRepository.discoverSchemes(request()))

        val cancelledRepository = RemoteSchemeDiscoveryRepository(object : JanSahayakApi {
            override suspend fun health(): Response<BackendHealthDto> = error("General discovery should not call health")
            override suspend fun discoverSchemes(request: DiscoverSchemesRequestDto): Response<DiscoverSchemesResponseDto> {
                throw CancellationException("cancel")
            }

            override suspend fun chatWithMitra(request: MitraChatRequestDto): Response<MitraChatResponseDto> =
                error("Not used by this test")
        })
        try {
            cancelledRepository.discoverSchemes(request())
            throw AssertionError("CancellationException should be rethrown")
        } catch (_: CancellationException) {
            // Expected: repository cancellation remains cooperative.
        }
    }

    @Test
    fun farmerRequestsRequireAnUpdatedServerAndExplicitProcessingAcknowledgement() = runBlocking {
        var discoverCalls = 0
        var capability = BackendHealthDto(status = "healthy")
        var processed: Boolean? = null
        val api = object : JanSahayakApi {
            override suspend fun health() = Response.success(capability)
            override suspend fun discoverSchemes(request: DiscoverSchemesRequestDto): Response<DiscoverSchemesResponseDto> {
                discoverCalls++
                return Response.success(DiscoverSchemesResponseDto(
                    totalSchemesFound = 0, recommendations = emptyList(), farmerProfileProcessed = processed
                ))
            }
            override suspend fun chatWithMitra(request: MitraChatRequestDto): Response<MitraChatResponseDto> =
                error("Not used by this test")
        }
        val repository = RemoteSchemeDiscoveryRepository(api)
        val farmerRequest = request().copy(farmerProfile = FarmerProfileDto(familyHasIncomeTaxPayer = false))
        assertEquals(SchemeDiscoveryResult.FarmerContractUnavailable, repository.discoverSchemes(farmerRequest))
        assertEquals(0, discoverCalls)
        capability = BackendHealthDto("healthy", listOf("farmer_profile_v1"))
        assertEquals(SchemeDiscoveryResult.FarmerContractUnavailable, repository.discoverSchemes(farmerRequest))
        assertEquals(1, discoverCalls)
        processed = true
        assertTrue(repository.discoverSchemes(farmerRequest) is SchemeDiscoveryResult.Success)
        assertEquals(farmerRequest, repository.latestSuccessfulDiscovery.value?.request)
        assertEquals(2, discoverCalls)
    }

    @Test
    fun farmerMitraDoesNotSendContextToAnOlderServer() = runBlocking {
        var chatCalls = 0
        val api = object : JanSahayakApi {
            override suspend fun health() = Response.success(BackendHealthDto("healthy"))
            override suspend fun discoverSchemes(request: DiscoverSchemesRequestDto): Response<DiscoverSchemesResponseDto> =
                error("Not used by this test")
            override suspend fun chatWithMitra(request: MitraChatRequestDto): Response<MitraChatResponseDto> {
                chatCalls++
                error("Farmer profile should not be sent to an older server")
            }
        }
        val request = MitraChatRequestDto(
            state = "Bihar", district = "Patna", issue = "agriculture",
            schemeId = "PM-KISAN-001", message = "Am I eligible?",
            farmerProfile = FarmerProfileDto(familyHasIncomeTaxPayer = false)
        )
        try {
            MitraRepository(api).sendMessage(request)
            throw AssertionError("Expected a farmer contract error")
        } catch (expected: MitraRequestException) {
            assertTrue(expected.userMessage.contains("not available"))
        }
        assertEquals(0, chatCalls)
    }


    private fun repository(response: Response<DiscoverSchemesResponseDto>) =
        RemoteSchemeDiscoveryRepository(object : JanSahayakApi {
            override suspend fun health(): Response<BackendHealthDto> = error("General discovery should not call health")
            override suspend fun discoverSchemes(request: DiscoverSchemesRequestDto) = response

            override suspend fun chatWithMitra(request: MitraChatRequestDto): Response<MitraChatResponseDto> =
                error("Not used by this test")
        })

    private fun request() = DiscoverSchemesRequestDto("Jharkhand", "East Singhbhum", "Mango", "agriculture", 200000.0, "farmer")


}
