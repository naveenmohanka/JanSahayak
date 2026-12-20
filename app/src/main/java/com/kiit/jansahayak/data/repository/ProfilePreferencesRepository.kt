
package com.kiit.jansahayak.data.repository

import android.content.Context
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

class ProfilePreferencesRepository(context: Context) {

    private val dataStore: DataStore<Preferences> =
        context.applicationContext.profileDataStore

    private object Keys {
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

    suspend fun completeDemoOnboarding(phoneNumber: String) {
        dataStore.edit { preferences ->
            preferences[Keys.MOBILE] = phoneNumber.trim()
            preferences[Keys.ONBOARDING_COMPLETED] = true
        }
    }
}
