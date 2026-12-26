
package com.kiit.jansahayak.features.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SavedViewModel : ViewModel() {

    private val repository = AppContainer.savedSchemesRepository

    val savedSchemes = repository.savedSchemes.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _removingIds = MutableStateFlow<Set<String>>(emptySet())
    val removingIds = _removingIds.asStateFlow()
    private val _removalError = MutableStateFlow(false)
    val removalError = _removalError.asStateFlow()

    fun saveScheme(scheme: Scheme) {
        viewModelScope.launch {
            repository.saveScheme(scheme)
        }
    }

    fun unsaveScheme(schemeId: String) {
        if (schemeId in _removingIds.value) return
        _removingIds.update { it + schemeId }
        _removalError.value = false
        viewModelScope.launch {
            try {
                repository.unsaveScheme(schemeId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _removalError.value = true
            } finally {
                _removingIds.update { it - schemeId }
            }
        }
    }
}
