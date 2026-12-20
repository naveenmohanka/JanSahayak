
package com.kiit.jansahayak.features.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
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

    fun saveScheme(scheme: Scheme) {
        viewModelScope.launch {
            repository.saveScheme(scheme)
        }
    }

    fun unsaveScheme(schemeId: String) {
        viewModelScope.launch {
            repository.unsaveScheme(schemeId)
        }
    }
}
