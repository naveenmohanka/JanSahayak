
package com.kiit.jansahayak.features.home

import com.kiit.jansahayak.data.model.Scheme

data class HomeUiState(
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val schemes: List<Scheme> = emptyList(),
    val error: String? = null
)
