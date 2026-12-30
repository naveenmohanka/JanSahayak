package com.kiit.jansahayak.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.kiit.jansahayak.data.local.entity.FamilyMemberEntity
import com.kiit.jansahayak.data.local.entity.HouseholdEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HouseholdDao {

    @Query("SELECT * FROM households WHERE householdId = 'primary' LIMIT 1")
    fun observeHousehold(): Flow<HouseholdEntity?>

    @Query("SELECT * FROM family_members WHERE householdId = 'primary' ORDER BY name")
    fun observeFamilyMembers(): Flow<List<FamilyMemberEntity>>

    // REPLACE deletes the old parent row; ON DELETE CASCADE would delete its members.
    // Upsert inserts a new household or updates the existing row in place.
    @Upsert
    suspend fun saveHousehold(household: HouseholdEntity)

    @Insert
    suspend fun saveFamilyMember(member: FamilyMemberEntity)

    @Query("""
        UPDATE family_members
        SET name = :name, relationship = :relationship, age = :age,
            gender = :gender, occupation = :occupation, annualIncome = :annualIncome
        WHERE id = :memberId AND householdId = 'primary'
    """)
    suspend fun updateFamilyMember(
        memberId: String,
        name: String,
        relationship: String,
        age: Int?,
        gender: String?,
        occupation: String?,
        annualIncome: Double?
    ): Int

    @Query("DELETE FROM family_members WHERE id = :memberId AND householdId = 'primary'")
    suspend fun deleteFamilyMemberById(memberId: String): Int
}
