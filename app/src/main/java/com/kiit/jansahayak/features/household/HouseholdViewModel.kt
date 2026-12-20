
package com.kiit.jansahayak.features.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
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

    fun addFamilyMember(
        name: String,
        relationship: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            try {
                if (name.isBlank() || relationship.isBlank()) {
                    throw IllegalArgumentException(
                        "Please enter the member name and relationship."
                    )
                }

                val currentHousehold = repository.household.first()

                if (currentHousehold == null) {
                    throw IllegalStateException(
                        "Please save your household before adding members."
                    )
                }

                repository.addFamilyMember(name, relationship)

                onResult(Result.success(Unit))

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                onResult(Result.failure(exception))
            }
        }
    }

    fun deleteFamilyMember(memberId: String) {
        viewModelScope.launch {
            repository.deleteFamilyMember(memberId)
        }
    }
}
