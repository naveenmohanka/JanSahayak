package com.kiit.jansahayak.data.repository

import android.content.Context
import android.util.AtomicFile
import com.google.gson.GsonBuilder
import com.kiit.jansahayak.data.mapper.toDomain
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.asPublicSnapshot
import com.kiit.jansahayak.data.remote.api.SchemeCatalogueApi
import com.kiit.jansahayak.data.remote.dto.SchemeCatalogueDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class CachedCatalogue(val fetchedAtMillis: Long, val response: SchemeCatalogueDto)

interface CatalogueCache {
    suspend fun read(): CachedCatalogue?
    suspend fun write(value: CachedCatalogue)
}

/** Separate no-backup file, containing public scheme metadata only. */
class FileCatalogueCache(context: Context) : CatalogueCache {
    private val file = AtomicFile(File(context.applicationContext.noBackupFilesDir, "public-catalogue.json"))
    private val gson = GsonBuilder().serializeNulls().create()

    override suspend fun read(): CachedCatalogue? = withContext(Dispatchers.IO) {
        try {
            file.openRead().bufferedReader().use {
                gson.fromJson(it, CachedCatalogue::class.java)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun write(value: CachedCatalogue): Unit = withContext(Dispatchers.IO) {
        val stream = file.startWrite()
        try {
            stream.write(gson.toJson(value).toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Throwable) {
            file.failWrite(stream)
            throw error
        }
    }
}

class RemoteCatalogueRepository(
    private val api: SchemeCatalogueApi,
    private val cache: CatalogueCache,
    private val now: () -> Long = System::currentTimeMillis
) : SchemeRepository {
    private val mutex = Mutex()
    private val disk = Mutex()
    private var memory: CachedCatalogue? = null

    override suspend fun offlineCatalogue(): CatalogueSnapshot = withContext(Dispatchers.IO) {
        try {
            val local = disk.withLock { cache.read() } ?: return@withContext CatalogueSnapshot()
            val schemes = local.response.validatedPublicSchemes() ?: return@withContext CatalogueSnapshot()
            CatalogueSnapshot(schemes, CatalogueSource.CACHED, local.fetchedAtMillis)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            CatalogueSnapshot()
        }
    }

    override suspend fun getCatalogue(forceRefresh: Boolean): CatalogueSnapshot = mutex.withLock {
        val last = memory ?: try {
            disk.withLock { cache.read() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        val cachedSchemes = last?.response?.validatedPublicSchemes()
        val age = last?.let { now() - it.fetchedAtMillis }
        if (!forceRefresh && cachedSchemes != null && last != null && age != null && age in 0..FRESH_CACHE_MILLIS) {
            return@withLock CatalogueSnapshot(cachedSchemes, CatalogueSource.CACHED, last.fetchedAtMillis)
        }
        try {
            val response = api.getCatalogue()
            val body = response.body()
            val schemes = if (response.isSuccessful) body?.validatedPublicSchemes() else null
            if (schemes != null && body != null) {
                val entry = CachedCatalogue(now(), body)
                memory = entry
                try {
                    disk.withLock { cache.write(entry) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // A failed cache write does not invalidate a fresh online response.
                }
                return@withLock CatalogueSnapshot(schemes, CatalogueSource.LIVE, entry.fetchedAtMillis)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Use a previously validated PUBLIC snapshot only, never sample schemes or eligibility history.
        }
        if (cachedSchemes != null && last != null) {
            CatalogueSnapshot(cachedSchemes, CatalogueSource.CACHED, last.fetchedAtMillis)
        } else CatalogueSnapshot()
    }

    private companion object {
        const val FRESH_CACHE_MILLIS = 15 * 60 * 1000L
    }
}

/** Reject inconsistent, personalized or invalid responses before caching. */
internal fun SchemeCatalogueDto.validatedPublicSchemes(): List<Scheme>? = runCatching {
    val items = requireNotNull(schemes)
    require(totalSchemes == items.size)
    require(items.map { it.schemeId }.toSet().size == items.size)
    require(items.all {
        it.hasExpectedStructure() &&
            it.status == "active" &&
            it.eligibilityStatus == "UNKNOWN" &&
            it.conditionResults.orEmpty().isEmpty() &&
            it.eligibilityGroupResults.orEmpty().isEmpty() &&
            it.missingInformation.orEmpty().isEmpty() &&
            it.availabilityStatus == "UNKNOWN" &&
            it.availabilityMatchNote.isNullOrBlank()
    })
    items.map { it.toDomain().asPublicSnapshot() }
}.getOrNull()
