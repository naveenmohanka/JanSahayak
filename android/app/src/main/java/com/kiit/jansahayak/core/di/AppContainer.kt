
package com.kiit.jansahayak.core.di

import android.content.Context
import androidx.room.Room
import com.kiit.jansahayak.data.local.JanSahayakDatabase
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.data.repository.RemoteCatalogueRepository
import com.kiit.jansahayak.data.repository.FileCatalogueCache
import com.kiit.jansahayak.data.repository.HouseholdRepository
import com.kiit.jansahayak.data.repository.MitraRepository
import com.kiit.jansahayak.data.repository.ProfilePreferencesRepository
import com.kiit.jansahayak.data.repository.RemoteSchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SavedSchemesRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeRepository

object AppContainer {

    private lateinit var applicationContext: Context

    fun initialize(context: Context) {
        applicationContext = context.applicationContext
    }

    val database: JanSahayakDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            JanSahayakDatabase::class.java,
            "jansahayak_database"
        )
            .addMigrations(JanSahayakDatabase.MIGRATION_1_2)
            .build()
    }

    val householdRepository: HouseholdRepository by lazy {
        HouseholdRepository(database.householdDao())
    }

    val savedSchemesRepository: SavedSchemesRepository by lazy {
        SavedSchemesRepository(database.savedSchemesDao())
    }

    val profilePreferencesRepository: ProfilePreferencesRepository by lazy {
        ProfilePreferencesRepository(applicationContext)
    }

    val schemeRepository: SchemeRepository by lazy {
        RemoteCatalogueRepository(RetrofitClient.schemeCatalogueApi, FileCatalogueCache(applicationContext))
    }

    val schemeDiscoveryRepository: SchemeDiscoveryRepository by lazy {
        RemoteSchemeDiscoveryRepository()
    }

    val mitraRepository: MitraRepository by lazy {
        MitraRepository(RetrofitClient.janSahayakApi)
    }
}
