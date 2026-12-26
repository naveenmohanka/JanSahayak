package com.kiit.jansahayak.data.repository

import android.content.Context
import android.util.AtomicFile
import com.google.gson.Gson
import com.kiit.jansahayak.data.remote.api.NormalizedCatalogueApi
import com.kiit.jansahayak.data.remote.dto.NormalizedPageDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class NormalizedQuery(
    val query: String = "",
    val state: String = "",
    val district: String = "",
    val category: String = "",
    val classification: String = "VERIFIED_SCHEME",
    val confirmedOnly: Boolean = false
)

data class NormalizedPageResult(val page: NormalizedPageDto, val cached: Boolean)

class NormalizedCatalogueRepository(context: Context, private val api: NormalizedCatalogueApi) {
    private val directory = File(context.applicationContext.cacheDir, "normalized-current-pages-v1")
    private val gson = Gson()

    suspend fun page(query: NormalizedQuery, offset: Int): NormalizedPageResult =
        withContext(Dispatchers.IO) {
            val key = MessageDigest.getInstance("SHA-256")
                .digest(gson.toJson(query).plus("|").plus(com.kiit.jansahayak.data.model.indiaToday()).plus("|").plus(offset).toByteArray())
                .joinToString("") { "%02x".format(it) }
            val file = AtomicFile(File(directory, key))
            try {
                val result = api.normalized(
                    30, offset, query.query.trim().take(200).ifBlank { null },
                    query.state.trim().take(100).ifBlank { null },
                    query.district.trim().take(100).ifBlank { null },
                    query.category.trim().take(80).ifBlank { null },
                    "VERIFIED_SCHEME", if (query.confirmedOnly) "open" else "current",
                    if (query.query.isBlank()) "keyword" else "smart"
                )
                try {
                    directory.mkdirs()
                    val stream = file.startWrite()
                    try {
                        stream.write(gson.toJson(result).toByteArray(Charsets.UTF_8))
                        file.finishWrite(stream)
                    } catch (error: Exception) {
                        file.failWrite(stream)
                        throw error
                    }
                    directory.listFiles()?.filter { it.name.length == 64 }
                        ?.sortedByDescending { it.lastModified() }
                        ?.drop(24)?.forEach { it.delete() }
                } catch (_: Exception) { /* Public cache is best effort. */ }
                NormalizedPageResult(result, false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val cached = try {
                    file.openRead().bufferedReader().use {
                        gson.fromJson(it, NormalizedPageDto::class.java)
                    }
                } catch (_: Exception) { null }
                if (cached == null) throw error
                NormalizedPageResult(cached, true)
            }
        }
}
