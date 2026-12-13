package com.kiit.jansahayak.data.remote.network

import com.google.gson.GsonBuilder
import com.kiit.jansahayak.data.remote.api.JanSahayakApi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val DEVELOPMENT_BASE_URL = "http://10.0.2.2:8000/"

    private val gson = GsonBuilder()
        .serializeNulls()
        .create()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // BASIC logs request/response lines without logging personal request bodies.
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    val janSahayakApi: JanSahayakApi by lazy {
        Retrofit.Builder()
            .baseUrl(DEVELOPMENT_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(JanSahayakApi::class.java)
    }
}
