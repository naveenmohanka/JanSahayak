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

class DiscoverSchemesDtoTest {
    private val gson = GsonBuilder().serializeNulls().create()

    @Test
    fun requestSerializesExactBackendFieldNames() {
        val request = DiscoverSchemesRequestDto(
            state = "Jharkhand", district = "East Singhbhum", panchayat = "Mango",
            issue = "agriculture", income = 200000.0, occupation = "farmer"
        )
        val json = JsonParser.parseString(gson.toJson(request)).asJsonObject

        assertEquals(
            setOf("state", "district", "panchayat", "issue", "income", "occupation", "farmer_profile"),
            json.keySet()
        )
        assertTrue(json.get("farmer_profile").isJsonNull)
        assertEquals("Jharkhand", json.get("state").asString)
        assertEquals(200000.0, json.get("income").asDouble, 0.0)
    }

    @Test
    fun expandedResponseDeserializesNameAndNestedConditions() {
        val response = gson.fromJson(responseJson(condition = true), DiscoverSchemesResponseDto::class.java)
        val scheme = response.recommendations!!.single()
        val condition = scheme.conditionResults!!.single()

        assertEquals(1, response.totalSchemesFound)
        assertEquals("PM-KISAN-001", scheme.schemeId)
        assertEquals("Pradhan Mantri Kisan Samman Nidhi (PM-KISAN)", scheme.name)
        assertEquals("central", scheme.governmentLevel)
        assertEquals("income", condition.field)
        assertEquals("MET", condition.status)
    }

    @Test
    fun acceptsEmptyRecommendationsAndEmptyOptionalCollectionsWithUnknownEligibility() {
        val empty = gson.fromJson(
            """{"total_schemes_found":0,"recommendations":[]}""",
            DiscoverSchemesResponseDto::class.java
        )
        val recommendation = gson.fromJson(responseJson(condition = false, emptyLists = true), DiscoverSchemesResponseDto::class.java)
            .recommendations!!.single()

        assertTrue(empty.recommendations!!.isEmpty())
        assertTrue(recommendation.benefits!!.isEmpty())
        assertTrue(recommendation.requiredDocuments!!.isEmpty())
        assertTrue(recommendation.conditionResults!!.isEmpty())
        assertEquals("UNKNOWN", recommendation.eligibilityStatus)
    }

    @Test
    fun mapperPreservesAllUsefulSchemeFields() {
        val dto = gson.fromJson(responseJson(condition = true), DiscoverSchemesResponseDto::class.java)
            .recommendations!!.single()
        val scheme = dto.toDomain()

        assertEquals("PM-KISAN-001", scheme.id)
        assertEquals(dto.name, scheme.name)
        assertEquals("agriculture", scheme.category)
        assertEquals(dto.benefits, scheme.benefitItems)
        assertEquals(dto.requiredDocuments, scheme.requiredDocuments)
        assertEquals(dto.officialSource, scheme.officialUrl)
        assertEquals("central", scheme.governmentLevel)
        assertEquals("active", scheme.status)
        assertEquals("UNKNOWN", scheme.eligibilityStatus)
        assertEquals("income", scheme.conditionResults.single().field)
        assertEquals(dto.finalGovernmentDecision, scheme.finalGovernmentDecision)
        assertEquals("2026-12-14", scheme.lastVerified)
    }


}
