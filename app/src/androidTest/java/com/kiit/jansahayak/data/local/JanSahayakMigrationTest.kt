package com.kiit.jansahayak.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JanSahayakMigrationTest {

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        JanSahayakDatabase::class.java
    )

    @Test
    fun migrate1To2_preservesDataAndMatchesCurrentRoomSchema() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "jansahayak-migration-1-2-test"
        context.deleteDatabase(databaseName)

        val version1 = migrationHelper.createDatabase(databaseName, 1)
        version1.execSQL(
            "INSERT INTO households (householdId, name, location) VALUES (?, ?, ?)",
            arrayOf<Any?>("primary", "Test Family", "Supaul")
        )
        version1.execSQL(
            "INSERT INTO family_members (id, householdId, name, relationship, age) VALUES (?, ?, ?, ?, ?)",
            arrayOf<Any?>("member-1", "primary", "Asha", "Daughter", 19)
        )
        version1.execSQL(
            "INSERT INTO family_members (id, householdId, name, relationship, age) VALUES (?, ?, ?, ?, ?)",
            arrayOf<Any?>("member-2", "primary", "Ravi", "Son", 16)
        )
        version1.close()

        val roomDatabase = Room.databaseBuilder(
            context,
            JanSahayakDatabase::class.java,
            databaseName
        )
            .addMigrations(JanSahayakDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            // Opening through Room executes MIGRATION_1_2 and validates the v2 entity schema.
            val migrated = roomDatabase.openHelper.writableDatabase

            migrated.query(
                "SELECT name, location FROM households WHERE householdId = 'primary'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Test Family", cursor.getString(0))
                assertEquals("Supaul", cursor.getString(1))
            }

            migrated.query(
                "SELECT name, relationship, age FROM family_members ORDER BY id"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Asha", cursor.getString(0))
                assertEquals("Daughter", cursor.getString(1))
                assertEquals(19, cursor.getInt(2))
                assertTrue(cursor.moveToNext())
                assertEquals("Ravi", cursor.getString(0))
                assertEquals("Son", cursor.getString(1))
                assertEquals(16, cursor.getInt(2))
                assertTrue(!cursor.moveToNext())
            }

            assertSavedSchemesSchema(migrated)
            assertFamilyMemberForeignKey(migrated)

            val orphanInsert = runCatching {
                migrated.execSQL(
                    "INSERT INTO family_members (id, householdId, name, relationship) VALUES ('orphan', 'missing', 'Invalid', 'Unknown')"
                )
            }
            assertTrue(
                "Room should enforce the preserved household foreign key",
                orphanInsert.exceptionOrNull() is SQLiteConstraintException
            )
        } finally {
            roomDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun assertSavedSchemesSchema(
        database: androidx.sqlite.db.SupportSQLiteDatabase
    ) {
        database.query("PRAGMA table_info(saved_schemes)").use { cursor ->
            val columns = mutableMapOf<String, Int>()
            while (cursor.moveToNext()) {
                columns[cursor.getString(cursor.getColumnIndexOrThrow("name"))] =
                    cursor.getInt(cursor.getColumnIndexOrThrow("pk"))
            }
            assertEquals(mapOf("schemeId" to 1, "schemeJson" to 0, "savedAt" to 0), columns)
        }
    }

    private fun assertFamilyMemberForeignKey(
        database: androidx.sqlite.db.SupportSQLiteDatabase
    ) {
        database.query("PRAGMA foreign_key_list(family_members)").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("households", cursor.getString(cursor.getColumnIndexOrThrow("table")))
            assertEquals("householdId", cursor.getString(cursor.getColumnIndexOrThrow("from")))
            assertEquals("householdId", cursor.getString(cursor.getColumnIndexOrThrow("to")))
            assertEquals("CASCADE", cursor.getString(cursor.getColumnIndexOrThrow("on_delete")))
        }

        database.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_family_members_householdId'"
        ).use { cursor ->
            assertTrue("Expected family-member household index", cursor.moveToFirst())
        }
    }
}
