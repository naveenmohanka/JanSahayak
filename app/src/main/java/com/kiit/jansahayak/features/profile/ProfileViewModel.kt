
package com.kiit.jansahayak.features.profile

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProfileUiState(
    val name: String = "",
    val mobileNumber: String = "",
    val address: String = "",
    val language: String = "English",
    val isLoading: Boolean = false
)

class ProfileViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    fun updateProfile(
        name: String,
        mobileNumber: String,
        address: String
    ) {
        _uiState.update {
            it.copy(
                name = name.trim(),
                mobileNumber = mobileNumber.trim(),
                address = address.trim()
            )
        }
    }

    fun updateLanguage(language: String) {
        _uiState.update {
            it.copy(language = language)
        }
    }

    fun clearProfile() {
        _uiState.value = ProfileUiState()
    }
}
