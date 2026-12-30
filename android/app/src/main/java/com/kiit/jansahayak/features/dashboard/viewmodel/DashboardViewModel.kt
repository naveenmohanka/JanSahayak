package com.kiit.jansahayak.features.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.local.entity.HouseholdEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data class Content(
        val household: HouseholdEntity?,
        val familyMemberCount: Int
    ) : DashboardUiState

    data class Error(val message: String) : DashboardUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel : ViewModel() {

    private val repository = AppContainer.householdRepository
    private val refreshRequests = MutableStateFlow(0)

    val uiState = refreshRequests
        .flatMapLatest {
            combine(
                    repository.household,
                    repository.familyMembers
                ) { household, members ->
                    val content: DashboardUiState =
                        DashboardUiState.Content(household, members.size)
                    content
                }
                .onStart { emit(DashboardUiState.Loading) }
                .catch { error ->
                    emit(
                        DashboardUiState.Error(
                            error.message ?: "Unable to load household information."
                        )
                    )
                }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            DashboardUiState.Loading
        )

    fun retry() {
        refreshRequests.value += 1
    }
}
