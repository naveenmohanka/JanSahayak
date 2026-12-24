package com.kiit.jansahayak.features.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.local.entity.HouseholdEntity
import com.kiit.jansahayak.data.model.FamilyMember
import com.kiit.jansahayak.data.model.FamilyMemberDraft
import com.kiit.jansahayak.data.repository.HouseholdRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HouseholdUiState(
    val isLoading: Boolean = true,
    val household: HouseholdEntity? = null,
    val members: List<FamilyMember> = emptyList(),
    val error: String? = null
)

data class HouseholdSaveState(
    val isSaving: Boolean = false,
    val notice: String? = null,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class HouseholdViewModel(
    private val repository: HouseholdRepository = AppContainer.householdRepository
) : ViewModel() {

    private val refresh = MutableStateFlow(0)
    val uiState = refresh.flatMapLatest {
        combine(repository.household, repository.familyMembers) { household, members ->
            HouseholdUiState(isLoading = false, household = household, members = members)
        }.onStart { emit(HouseholdUiState()) }
            .catch { emit(HouseholdUiState(isLoading = false, error = "Unable to read household details. Please retry.")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HouseholdUiState())

    private val _saveState = MutableStateFlow(HouseholdSaveState())
    val saveState = _saveState.asStateFlow()

    fun retry() { refresh.update { it + 1 } }

    fun clearFeedback() {
        if (!_saveState.value.isSaving) _saveState.value = HouseholdSaveState()
    }

    fun saveHousehold(name: String, location: String) =
        submit("Household saved.") { repository.saveHousehold(name, location) }

    fun saveMember(draft: FamilyMemberDraft, memberId: String?, onSaved: () -> Unit) =
        submit("Family member saved.", onSaved) {
            if (memberId == null) repository.addFamilyMember(draft)
            else repository.updateFamilyMember(memberId, draft)
        }

    fun deleteFamilyMember(memberId: String, onDeleted: () -> Unit) =
        submit("Family member removed.", onDeleted) { repository.deleteFamilyMember(memberId) }

    private fun submit(
        successMessage: String,
        onSuccess: () -> Unit = {},
        action: suspend () -> Unit
    ) {
        if (_saveState.value.isSaving) return
        _saveState.value = HouseholdSaveState(isSaving = true)
        viewModelScope.launch {
            try {
                action()
                _saveState.value = HouseholdSaveState(notice = successMessage)
                onSuccess()
            } catch (cancelled: CancellationException) {
                _saveState.value = HouseholdSaveState()
                throw cancelled
            } catch (invalid: IllegalArgumentException) {
                _saveState.value = HouseholdSaveState(error = invalid.message ?: "Invalid household information.")
            } catch (invalid: IllegalStateException) {
                _saveState.value = HouseholdSaveState(error = invalid.message ?: "Unable to save household information.")
            } catch (_: Exception) {
                // Avoid displaying SQL exceptions which could contain personal data.
                _saveState.value = HouseholdSaveState(error = "Unable to save household information. Please retry.")
            }
        }
    }
}
