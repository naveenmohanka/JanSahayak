
package com.kiit.jansahayak.data.repository

import android.content.Context
import com.google.gson.GsonBuilder
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.profileDataStore by preferencesDataStore(
    name = "profile_preferences"
)

data class ProfilePreferences(
    val name: String = "",
    val mobileNumber: String = "",
    val address: String = "",
    val language: String = "English",
    val onboardingCompleted: Boolean = false
)

class ProfilePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.profileDataStore)

    private object Keys {
        val FARMER_PROFILE = stringPreferencesKey("farmer_profile_json")
        val NAME = stringPreferencesKey("name")
        val MOBILE = stringPreferencesKey("mobile_number")
        val ADDRESS = stringPreferencesKey("address")
        val LANGUAGE = stringPreferencesKey("language")
        val ONBOARDING_COMPLETED =
            booleanPreferencesKey("onboarding_completed")
    }

    val profile: Flow<ProfilePreferences> =
        dataStore.data.map { preferences ->
            ProfilePreferences(
                name = preferences[Keys.NAME] ?: "",
                mobileNumber = preferences[Keys.MOBILE] ?: "",
                address = preferences[Keys.ADDRESS] ?: "",
                language = preferences[Keys.LANGUAGE] ?: "English",
                onboardingCompleted =
                    preferences[Keys.ONBOARDING_COMPLETED] ?: false
            )
        }

    private val farmerGson = GsonBuilder().serializeNulls().create()

    val farmerProfile: Flow<FarmerProfileDto?> =
        dataStore.data.map { preferences ->
            preferences[Keys.FARMER_PROFILE]?.let { json ->
                farmerGson.fromJson(json, FarmerProfileDto::class.java)
            }
        }

    suspend fun saveFarmerProfile(profile: FarmerProfileDto) {
        dataStore.edit { preferences ->
            preferences[Keys.FARMER_PROFILE] = farmerGson.toJson(profile)
        }
    }

    suspend fun clearLocalUserData() {
        dataStore.edit { it.clear() }
    }

    suspend fun clearFarmerProfile() {
        dataStore.edit { preferences ->
            preferences.remove(Keys.FARMER_PROFILE)
        }
    }

    suspend fun saveProfile(
        name: String,
        mobileNumber: String,
        address: String
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.NAME] = name.trim()
            preferences[Keys.MOBILE] = mobileNumber.trim()
            preferences[Keys.ADDRESS] = address.trim()
        }
    }

    suspend fun saveLanguage(language: String) {
        dataStore.edit { preferences ->
            preferences[Keys.LANGUAGE] = language
        }
    }

    suspend fun completeGuestOnboarding() {
        dataStore.edit { preferences ->
            preferences[Keys.ONBOARDING_COMPLETED] = true
        }
    }
}
