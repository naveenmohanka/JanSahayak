package com.kiit.jansahayak.features.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import com.kiit.jansahayak.data.model.Household
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DashboardViewModel : ViewModel() {

    private val _households = MutableStateFlow<List<Household>>(emptyList())

    val households: StateFlow<List<Household>> = _households

    // Dashboard is a preview-only screen.
    // Household creation is handled by the Profile -> Household flow.
    fun addHousehold(name: String, location: String) {
        // Intentionally no operation.
    }
}
