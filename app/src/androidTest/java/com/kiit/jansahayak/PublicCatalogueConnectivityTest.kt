package com.kiit.jansahayak

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PublicCatalogueConnectivityTest {
    @Test
    fun realPublicCatalogueIsAvailableAndContainsNoPersonalAssessment() = runBlocking {
        var cached: CachedCatalogue? = null
        val cache = object : CatalogueCache {
            override suspend fun read() = cached
            override suspend fun write(value: CachedCatalogue) { cached = value }
        }
        val repository = RemoteCatalogueRepository(RetrofitClient.schemeCatalogueApi, cache)
        val result = repository.getCatalogue(forceRefresh = true)
        assertEquals(CatalogueSource.LIVE, result.source)
        assertTrue(result.schemes.any { it.id == "PM-KISAN-001" })
        assertTrue(result.schemes.any { it.id == "PMFBY-001" })
        assertTrue(result.schemes.none { it.id == "PM-KUSUM-001" || it.isPersonalized || it.status != "active" })
        assertTrue(result.schemes.all { it.eligibilityStatus == "UNKNOWN" && it.conditionResults.isEmpty() })
        assertNotNull(cached)
    }
}
