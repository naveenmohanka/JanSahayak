package com.kiit.jansahayak.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.repository.ProfilePreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val mobileNumber: String = "",
    val address: String = "",
    val language: String = "English",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false
)

class ProfileViewModel(
    private val repository: ProfilePreferencesRepository = AppContainer.profilePreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.profile.collect { profile ->
                _uiState.update {
                    it.copy(name = profile.name, mobileNumber = profile.mobileNumber,
                        address = profile.address, language = profile.language)
                }
            }
        }
    }

    fun clearSaveFeedback() {
        if (!_uiState.value.isSaving) _uiState.update { it.copy(saveFailed = false) }
    }

    fun updateProfile(name: String, mobileNumber: String, address: String, onSaved: () -> Unit = {}) {
        persist(onSaved) {
            repository.saveProfile(name.trim(), mobileNumber.trim(), address.trim())
        }
    }

    fun updateLanguage(language: String, onSaved: () -> Unit = {}) {
        persist(onSaved) { repository.saveLanguage(language) }
    }

    fun clearProfile() {
        persist({}) {
            repository.saveProfile("", "", "")
            repository.saveLanguage("English")
        }
    }

    private fun persist(onSaved: () -> Unit, write: suspend () -> Unit) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val saved = try {
                write()
                true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(saveFailed = true) }
                false
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
            if (saved) onSaved()
        }
    }
}
