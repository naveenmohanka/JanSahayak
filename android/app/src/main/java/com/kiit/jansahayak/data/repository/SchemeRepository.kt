package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.model.Scheme

enum class CatalogueSource { LIVE, CACHED, UNAVAILABLE }

data class CatalogueSnapshot(
    val schemes: List<Scheme> = emptyList(),
    val source: CatalogueSource = CatalogueSource.UNAVAILABLE,
    val fetchedAtMillis: Long? = null
)

interface SchemeRepository {
    /** Local public file only. Never contacts the API, even for an old or missing snapshot. */
    suspend fun offlineCatalogue(): CatalogueSnapshot = CatalogueSnapshot()
    suspend fun getCatalogue(forceRefresh: Boolean = false): CatalogueSnapshot
}
