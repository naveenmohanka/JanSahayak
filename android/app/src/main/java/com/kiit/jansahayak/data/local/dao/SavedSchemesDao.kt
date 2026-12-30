package com.kiit.jansahayak.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kiit.jansahayak.data.local.entity.SavedSchemeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedSchemesDao {

    @Query("SELECT * FROM saved_schemes ORDER BY savedAt DESC")
    fun observeSavedSchemes(): Flow<List<SavedSchemeEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_schemes WHERE schemeId = :schemeId)")
    fun observeIsSaved(schemeId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun saveScheme(scheme: SavedSchemeEntity): Long

    @Query("DELETE FROM saved_schemes WHERE schemeId = :schemeId")
    suspend fun unsaveScheme(schemeId: String)

    @Query("SELECT * FROM saved_schemes WHERE schemeId = :schemeId LIMIT 1")
    suspend fun getSavedScheme(schemeId: String): SavedSchemeEntity?
}