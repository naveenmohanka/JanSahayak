
package com.kiit.jansahayak.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.FakeSchemeRepository
import com.kiit.jansahayak.data.repository.SchemeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: SchemeRepository = FakeSchemeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var allSchemes: List<Scheme> = emptyList()

    init {
        loadSchemes()
    }

    private fun loadSchemes() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            try {
                allSchemes = repository.getSchemes()
                updateFilteredSchemes()
            } catch (e: Exception) {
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
                )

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
                isLoading = false,
                schemes = filtered
            )
        }
    }
}
