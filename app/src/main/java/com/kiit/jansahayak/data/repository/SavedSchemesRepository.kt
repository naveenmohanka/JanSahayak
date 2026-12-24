
package com.kiit.jansahayak.data.repository

import com.google.gson.GsonBuilder
import com.kiit.jansahayak.data.local.dao.SavedSchemesDao
import com.kiit.jansahayak.data.local.entity.SavedSchemeEntity
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.asPublicSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SavedSchemesRepository(
    private val savedSchemesDao: SavedSchemesDao
) {
    private val gson = GsonBuilder()
        .serializeNulls()
        .create()

    val savedSchemes: Flow<List<Scheme>> =
        savedSchemesDao.observeSavedSchemes().map { entities ->
            entities.mapNotNull { entity ->
                runCatching {
                    gson.fromJson(
                        entity.schemeJson,
                        Scheme::class.java
                    )?.asPublicSnapshot()
                }.getOrNull()
            }
        }

    suspend fun getSavedScheme(schemeId: String): Scheme? =
        savedSchemesDao.getSavedScheme(schemeId)?.let { entity ->
            runCatching { gson.fromJson(entity.schemeJson, Scheme::class.java)?.asPublicSnapshot() }.getOrNull()
        }

    fun isSaved(schemeId: String): Flow<Boolean> {
        return savedSchemesDao.observeIsSaved(schemeId)
    }

    suspend fun saveScheme(scheme: Scheme) {
        if (scheme.id.isBlank()) return

        val json = gson.toJson(scheme.asPublicSnapshot())

        savedSchemesDao.saveScheme(
            SavedSchemeEntity(
                schemeId = scheme.id,
                schemeJson = json
            )
        )
    }

    suspend fun unsaveScheme(schemeId: String) {
        savedSchemesDao.unsaveScheme(schemeId)
    }
}
