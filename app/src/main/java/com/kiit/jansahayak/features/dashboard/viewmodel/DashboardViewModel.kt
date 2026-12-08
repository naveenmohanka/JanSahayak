
package com.kiit.jansahayak.features.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import com.kiit.jansahayak.data.model.Household
import com.kiit.jansahayak.data.repository.HouseholdRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DashboardViewModel : ViewModel() {

    private val repository = HouseholdRepository()

    private val _households = MutableStateFlow(
        repository.getHouseholds()
    )

    val households: StateFlow<List<Household>> = _households

    fun addHousehold(name: String, location: String) {

        if (name.isBlank() || location.isBlank()) return

        val newHousehold = Household(
            name = name.trim(),
            members = 0,
            location = location.trim()
        )

        _households.value = _households.value + newHousehold
    }
}
