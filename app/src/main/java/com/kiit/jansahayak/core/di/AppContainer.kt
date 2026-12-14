package com.kiit.jansahayak.core.di

import com.kiit.jansahayak.data.repository.FakeSchemeRepository
import com.kiit.jansahayak.data.repository.RemoteSchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeRepository

object AppContainer {
    val schemeRepository: SchemeRepository by lazy { FakeSchemeRepository() }
    val schemeDiscoveryRepository: SchemeDiscoveryRepository by lazy {
        RemoteSchemeDiscoveryRepository()
    }
}
