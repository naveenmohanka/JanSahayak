package com.kiit.jansahayak.core.di

import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.data.repository.FakeSchemeRepository
import com.kiit.jansahayak.data.repository.MitraRepository
import com.kiit.jansahayak.data.repository.RemoteSchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeRepository

object AppContainer {

    val schemeRepository: SchemeRepository by lazy {
        FakeSchemeRepository()
    }

    val schemeDiscoveryRepository: SchemeDiscoveryRepository by lazy {
        RemoteSchemeDiscoveryRepository()
    }

    val mitraRepository: MitraRepository by lazy {
        MitraRepository(RetrofitClient.janSahayakApi)
    }
}
