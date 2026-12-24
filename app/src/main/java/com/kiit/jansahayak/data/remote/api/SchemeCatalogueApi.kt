package com.kiit.jansahayak.data.remote.api

import com.kiit.jansahayak.data.remote.dto.SchemeCatalogueDto
import retrofit2.Response
import retrofit2.http.GET

interface SchemeCatalogueApi {
    @GET("catalogue")
    suspend fun getCatalogue(): Response<SchemeCatalogueDto>
}
