
package com.kiit.jansahayak.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.SchemeRepository
import com.kiit.jansahayak.data.repository.CatalogueSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: SchemeRepository = AppContainer.schemeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var allSchemes: List<Scheme> = emptyList()

    init {
        loadSchemes()
    }

    fun retryCatalogue() {
        if (!_uiState.value.isLoading) loadSchemes(forceRefresh = true)
    }

    private fun loadSchemes(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            try {
                val snapshot = repository.getCatalogue(forceRefresh)
                allSchemes = snapshot.schemes
                _uiState.update { it.copy(source = snapshot.source, error = if (snapshot.source == CatalogueSource.UNAVAILABLE) "Catalogue unavailable. Check your connection and retry." else null) }
                updateFilteredSchemes()
                _uiState.update { it.copy(isLoading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Unable to load schemes."
                    )
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(searchQuery = query)
        }
        updateFilteredSchemes()
    }

    fun onCategorySelected(category: String) {
        _uiState.update {
            it.copy(selectedCategory = category)
        }
        updateFilteredSchemes()
    }

    private fun updateFilteredSchemes() {
        val currentState = _uiState.value

        val filtered = allSchemes.filter { scheme ->
            val matchesSearch =
                scheme.name.contains(
                    currentState.searchQuery,
                    ignoreCase = true
                ) || scheme.category.contains(
                    currentState.searchQuery,
                    ignoreCase = true
                ) || scheme.description.contains(currentState.searchQuery, ignoreCase = true) ||
                    scheme.issueCategories.any { it.contains(currentState.searchQuery, ignoreCase = true) }

            val matchesCategory =
                currentState.selectedCategory == "All" ||
                        scheme.category.equals(
                            currentState.selectedCategory,
                            ignoreCase = true
                        )

            matchesSearch && matchesCategory
        }

        _uiState.update {
            it.copy(
                schemes = filtered
            )
        }
    }
}
