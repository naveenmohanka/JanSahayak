package com.kiit.jansahayak.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kiit.jansahayak.data.local.dao.HouseholdDao
import com.kiit.jansahayak.data.local.dao.SavedSchemesDao
import com.kiit.jansahayak.data.local.entity.FamilyMemberEntity
import com.kiit.jansahayak.data.local.entity.HouseholdEntity
import com.kiit.jansahayak.data.local.entity.SavedSchemeEntity

@Database(
    entities = [
        HouseholdEntity::class,
        FamilyMemberEntity::class,
        SavedSchemeEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class JanSahayakDatabase : RoomDatabase() {

    abstract fun householdDao(): HouseholdDao

    abstract fun savedSchemesDao(): SavedSchemesDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_schemes (
                        schemeId TEXT NOT NULL,
                        schemeJson TEXT NOT NULL,
                        savedAt INTEGER NOT NULL,
                        PRIMARY KEY(schemeId)
                    )
                    """.trimIndent()
                )
            }
        }
    }
}