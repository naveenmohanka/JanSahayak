package com.kiit.jansahayak.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_schemes")
data class SavedSchemeEntity(
    @PrimaryKey
    val schemeId: String,
    val schemeJson: String,
    val savedAt: Long = System.currentTimeMillis()
)