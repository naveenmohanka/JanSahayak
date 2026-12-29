package com.kiit.jansahayak

import com.google.gson.Gson
import com.kiit.jansahayak.data.mapper.toDomain
import com.kiit.jansahayak.data.model.asPublicSnapshot
import com.kiit.jansahayak.data.remote.api.SchemeCatalogueApi
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesResponseDto
import com.kiit.jansahayak.data.remote.dto.SchemeCatalogueDto
import com.kiit.jansahayak.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class PublicCatalogueTest {
    private fun discovery() = requireNotNull(
        Gson().fromJson(
            requireNotNull(javaClass.getResourceAsStream("/stage2_discovery_fixture.json")).bufferedReader().use { it.readText() },
            DiscoverSchemesResponseDto::class.java
        ).recommendations
    )

    private fun publicDto(): SchemeCatalogueDto {
        val entries = discovery().map {
            it.copy(
                eligibilityStatus = "UNKNOWN", conditionResults = emptyList(), eligibilityGroupResults = emptyList(),
                missingInformation = emptyList(), availabilityStatus = "UNKNOWN", availabilityMatchNote = null
            )
        }
        return SchemeCatalogueDto(entries.size, entries)
    }

    @Test
    fun publicCatalogueRejectsPersonalizedOrDuplicatedEntriesAndBadCounts() {
        val valid = publicDto()
        assertNotNull(valid.validatedPublicSchemes())
        assertNull(valid.copy(totalSchemes = -1).validatedPublicSchemes())
        val item = requireNotNull(valid.schemes).first()
        assertNull(SchemeCatalogueDto(2, listOf(item, item)).validatedPublicSchemes())
        assertNull(SchemeCatalogueDto(1, listOf(item.copy(eligibilityStatus = "MET"))).validatedPublicSchemes())
        assertNull(SchemeCatalogueDto(1, listOf(item.copy(availabilityStatus = "AVAILABLE"))).validatedPublicSchemes())
    }

    @Test
    fun districtSchemesAreAcceptedWithoutInventingDocumentsOrEligibility() {
        val entry = publicDto().schemes!!.first().copy(
            schemeId = "DISC-DISTRICT-TEST", governmentLevel = "district",
            applicableStates = listOf("Tamil Nadu"), applicableDistricts = listOf("Ariyalur"),
            requiredDocuments = emptyList(), conditionResults = emptyList(), eligibilityStatus = "UNKNOWN"
        )
        assertTrue(entry.hasExpectedStructure())
        val schemes = SchemeCatalogueDto(1, listOf(entry)).validatedPublicSchemes()
        assertEquals("district", schemes?.single()?.governmentLevel)
        assertEquals("UNKNOWN", schemes?.single()?.eligibilityStatus)
        assertTrue(schemes?.single()?.requiredDocuments.orEmpty().isEmpty())
        assertNull(SchemeCatalogueDto(1, listOf(entry.copy(governmentLevel = "invalid"))).validatedPublicSchemes())
    }

    @Test
    fun bookmarksDropPersonalAssessmentButPreservePublicDetails() {
        val original = discovery().first { it.schemeId == "PM-KISAN-001" }.toDomain()
        assertTrue(original.isPersonalized)
        assertTrue(original.conditionResults.isNotEmpty())
        val bookmark = original.asPublicSnapshot()
        assertFalse(bookmark.isPersonalized)
        assertEquals("UNKNOWN", bookmark.eligibilityStatus)
        assertTrue(bookmark.conditionResults.isEmpty())
        assertNull(bookmark.assessmentDetails?.missingInformation)
        assertTrue(bookmark.assessmentDetails!!.eligibilityGroupResults.isEmpty())
        assertTrue(bookmark.assessmentDetails!!.eligibilityRuleGroups.isNotEmpty())
        assertEquals(original.requiredDocuments, bookmark.requiredDocuments)
        assertEquals(original.officialUrl, bookmark.officialUrl)
    }

    @Test
    fun repositoryUsesLastValidatedPublicCatalogueWhenOfflineAndNoSamplesWithoutCache() = runBlocking {
        var stored: CachedCatalogue? = null
        var available = false
        var calls = 0
        val cache = object : CatalogueCache {
            override suspend fun read() = stored
            override suspend fun write(value: CachedCatalogue) { stored = value }
        }
        val api = object : SchemeCatalogueApi {
            override suspend fun getCatalogue(): Response<SchemeCatalogueDto> {
                calls++
                if (!available) throw IOException("offline")
                return Response.success(publicDto())
            }
        }
        val repository = RemoteCatalogueRepository(api, cache) { 100_000L }
        assertEquals(CatalogueSource.UNAVAILABLE, repository.offlineCatalogue().source)
        assertEquals(0, calls)
        assertEquals(CatalogueSource.UNAVAILABLE, repository.getCatalogue().source)
        assertTrue(repository.getCatalogue().schemes.isEmpty())
        available = true
        val online = repository.getCatalogue(forceRefresh = true)
        assertEquals(CatalogueSource.LIVE, online.source)
        assertTrue(online.schemes.isNotEmpty())
        assertTrue(online.schemes.none { it.isPersonalized })
        assertNotNull(stored)
        available = false
        val reopened = RemoteCatalogueRepository(api, cache) { 1_100_000L }
        val diskOnly = reopened.offlineCatalogue()
        assertEquals(online.schemes, diskOnly.schemes)
        assertEquals(online.fetchedAtMillis, diskOnly.fetchedAtMillis)
        assertEquals(CatalogueSource.CACHED, diskOnly.source)
        assertEquals(3, calls)
        val offline = reopened.getCatalogue(forceRefresh = true)
        assertEquals(CatalogueSource.CACHED, offline.source)
        assertEquals(online.schemes, offline.schemes)
        assertEquals(4, calls)
        stored = CachedCatalogue(50L, publicDto().copy(totalSchemes = -1))
        assertEquals(CatalogueSource.UNAVAILABLE, reopened.offlineCatalogue().source)
        assertEquals(4, calls)
    }
}
