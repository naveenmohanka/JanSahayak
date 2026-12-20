package com.kiit.jansahayak.features.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HouseholdViewModel : ViewModel() {

    private val repository = AppContainer.householdRepository

    val household = repository.household.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )

    val familyMembers = repository.familyMembers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    fun saveHousehold(name: String, location: String) {
        viewModelScope.launch {
            repository.saveHousehold(name, location)
        }
    }

    fun addFamilyMember(name: String, relationship: String) {
        viewModelScope.launch {
            if (household.value != null) {
                repository.addFamilyMember(name, relationship)
            }
        }
    }

    fun deleteFamilyMember(memberId: String) {
        viewModelScope.launch {
            repository.deleteFamilyMember(memberId)
        }
    }
}
