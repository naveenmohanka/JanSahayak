package com.kiit.jansahayak.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "family_members",
    foreignKeys = [
        ForeignKey(
            entity = HouseholdEntity::class,
            parentColumns = ["householdId"],
            childColumns = ["householdId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("householdId")]
)
data class FamilyMemberEntity(
    @PrimaryKey
    val id: String,
    val householdId: String = "primary",
    val name: String,
    val relationship: String,
    val age: Int? = null,
    val gender: String? = null,
    val occupation: String? = null,
    val annualIncome: Double? = null
)
