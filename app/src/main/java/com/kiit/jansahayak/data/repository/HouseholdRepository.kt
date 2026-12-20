package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.local.dao.HouseholdDao
import com.kiit.jansahayak.data.local.entity.FamilyMemberEntity
import com.kiit.jansahayak.data.local.entity.HouseholdEntity

class HouseholdRepository(
    private val householdDao: HouseholdDao
) {

    val household = householdDao.observeHousehold()

    val familyMembers = householdDao.observeFamilyMembers()

    suspend fun saveHousehold(name: String, location: String) {
        if (name.isBlank() || location.isBlank()) return

        householdDao.saveHousehold(
            HouseholdEntity(
                name = name.trim(),
                location = location.trim()
            )
        )
    }

    suspend fun addFamilyMember(
        name: String,
        relationship: String
    ) {
        if (name.isBlank() || relationship.isBlank()) return

        householdDao.saveFamilyMember(
            FamilyMemberEntity(
                id = java.util.UUID.randomUUID().toString(),
                name = name.trim(),
                relationship = relationship.trim()
            )
        )
    }

    suspend fun deleteFamilyMember(memberId: String) {
        householdDao.deleteFamilyMemberById(memberId)
    }
}
