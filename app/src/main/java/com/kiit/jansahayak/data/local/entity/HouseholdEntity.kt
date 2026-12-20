package com.kiit.jansahayak.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "households")
data class HouseholdEntity(
    @PrimaryKey
    val householdId: String = "primary",
    val name: String,
    val location: String
)
