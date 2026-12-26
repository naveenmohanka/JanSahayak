package com.kiit.jansahayak.data.remote.network

import com.kiit.jansahayak.BuildConfig
import com.google.gson.GsonBuilder
import com.kiit.jansahayak.data.remote.api.JanSahayakApi
import com.kiit.jansahayak.data.remote.api.SchemeCatalogueApi
import com.kiit.jansahayak.data.remote.api.NormalizedCatalogueApi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private val gson = GsonBuilder()
        .serializeNulls()
        .create()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // BASIC logs request/response lines without logging personal request bodies.
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val okHttpClient = OkHttpClient.Builder()
        // Allow time for hosted cold starts and Mitra's server-side retry budget.
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(105, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    val mitraAssistantApi by lazy { retrofit.create(com.kiit.jansahayak.data.remote.api.MitraAssistantApi::class.java) }
    val janSahayakApi: JanSahayakApi by lazy { retrofit.create(JanSahayakApi::class.java) }
    val normalizedCatalogueApi: NormalizedCatalogueApi by lazy { retrofit.create(NormalizedCatalogueApi::class.java) }
    val schemeCatalogueApi: SchemeCatalogueApi by lazy {
        retrofit.create(SchemeCatalogueApi::class.java)
    }
}
