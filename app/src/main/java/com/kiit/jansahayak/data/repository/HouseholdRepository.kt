package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.local.dao.HouseholdDao
import com.kiit.jansahayak.data.local.entity.FamilyMemberEntity
import com.kiit.jansahayak.data.local.entity.HouseholdEntity
import com.kiit.jansahayak.data.model.FamilyMember
import com.kiit.jansahayak.data.model.FamilyMemberDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class HouseholdRepository(
    private val householdDao: HouseholdDao
) {
    val household = householdDao.observeHousehold()

    val familyMembers = householdDao.observeFamilyMembers().map { entities ->
        entities.map { entity ->
            FamilyMember(
                id = entity.id,
                name = entity.name,
                relationship = entity.relationship,
                age = entity.age,
                gender = entity.gender,
                occupation = entity.occupation,
                annualIncome = entity.annualIncome
            )
        }
    }

    suspend fun saveHousehold(name: String, location: String) {
        require(name.isNotBlank() && location.isNotBlank()) {
            "Please enter the household name and location."
        }
        householdDao.saveHousehold(
            HouseholdEntity(name = name.trim(), location = location.trim())
        )
    }

    suspend fun addFamilyMember(draft: FamilyMemberDraft) {
        val member = draft.toMember(UUID.randomUUID().toString())
        check(household.first() != null) {
            "Please save your household before adding members."
        }
        householdDao.saveFamilyMember(
            FamilyMemberEntity(
                id = member.id,
                name = member.name,
                relationship = member.relationship,
                age = member.age,
                gender = member.gender,
                occupation = member.occupation,
                annualIncome = member.annualIncome
            )
        )
    }

    suspend fun updateFamilyMember(memberId: String, draft: FamilyMemberDraft) {
        val member = draft.toMember(memberId)
        val updated = householdDao.updateFamilyMember(
            member.id, member.name, member.relationship, member.age,
            member.gender, member.occupation, member.annualIncome
        )
        check(updated == 1) { "This family member is no longer available." }
    }

    suspend fun deleteFamilyMember(memberId: String) {
        check(householdDao.deleteFamilyMemberById(memberId) == 1) {
            "This family member is no longer available."
        }
    }
}
