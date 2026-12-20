
package com.kiit.jansahayak.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val mobileNumber: String = "",
    val address: String = "",
    val language: String = "English",
    val isLoading: Boolean = false
)

class ProfileViewModel : ViewModel() {

    private val repository =
        AppContainer.profilePreferencesRepository

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.profile.collect { profile ->
                _uiState.update {
                    it.copy(
                        name = profile.name,
                        mobileNumber = profile.mobileNumber,
                        address = profile.address,
                        language = profile.language
                    )
                }
            }
        }
    }

    fun updateProfile(
        name: String,
        mobileNumber: String,
        address: String
    ) {
        val cleanName = name.trim()
        val cleanMobile = mobileNumber.trim()
        val cleanAddress = address.trim()

        _uiState.update {
            it.copy(
                name = cleanName,
                mobileNumber = cleanMobile,
                address = cleanAddress
            )
        }

        viewModelScope.launch {
            repository.saveProfile(
                cleanName,
                cleanMobile,
                cleanAddress
            )
        }
    }

    fun updateLanguage(language: String) {
        _uiState.update {
            it.copy(language = language)
        }

        viewModelScope.launch {
            repository.saveLanguage(language)
        }
    }

    fun clearProfile() {
        updateProfile("", "", "")
        updateLanguage("English")
    }
}
