
package com.kiit.jansahayak.features.home

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.CatalogueSource

data class HomeUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val schemes: List<Scheme> = emptyList(),
    val source: CatalogueSource = CatalogueSource.UNAVAILABLE,
    val error: String? = null
)
