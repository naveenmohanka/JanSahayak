package com.kiit.jansahayak.data.local

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class JanSahayakMigrationTest {

    @Test
    fun migrate1To2_preservesDataAndMatchesCurrentRoomSchema() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "jansahayak-migration-${UUID.randomUUID()}.db"
        context.deleteDatabase(databaseName)

        // Reconstruct the exact exported Room v1 schema using Android SQLite.
        // Room's MigrationTestHelper currently has an incompatible transitive
        // kotlinx.serialization dependency on the test runner.
        createDatabase(context, databaseName, 1).use { version1 ->
            version1.execSQL(
                "INSERT INTO households (householdId, name, location) VALUES (?, ?, ?)",
                arrayOf<Any?>("primary", "Test Family", "Supaul")
            )
            version1.execSQL(
                "INSERT INTO family_members (id, householdId, name, relationship, age, gender, occupation, annualIncome) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>("member-1", "primary", "Asha", "Daughter", 19, "Female", "Student", 0.0)
            )
            version1.execSQL(
                "INSERT INTO family_members (id, householdId, name, relationship, age) VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any?>("member-2", "primary", "Ravi", "Son", 16)
            )
        }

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
            assertEquals(2, migrated.version)

            migrated.query(
                "SELECT name, location FROM households WHERE householdId = 'primary'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Test Family", cursor.getString(0))
                assertEquals("Supaul", cursor.getString(1))
            }

            migrated.query(
                "SELECT name, relationship, age, gender, occupation, annualIncome FROM family_members ORDER BY id"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Asha", cursor.getString(0))
                assertEquals("Daughter", cursor.getString(1))
                assertEquals(19, cursor.getInt(2))
                assertEquals("Female", cursor.getString(3))
                assertEquals("Student", cursor.getString(4))
                assertEquals(0.0, cursor.getDouble(5), 0.0)
                assertTrue(cursor.moveToNext())
                assertEquals("Ravi", cursor.getString(0))
                assertEquals("Son", cursor.getString(1))
                assertEquals(16, cursor.getInt(2))
                assertTrue(cursor.isNull(3) && cursor.isNull(4) && cursor.isNull(5))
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

    @Test
    fun release100Room2_reopensWithoutLosingHouseholdOrSavedScheme() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "release-100-${UUID.randomUUID()}.db"
        try {
            createDatabase(context, name, 2).use { db ->
                db.execSQL("INSERT INTO households (householdId,name,location) VALUES ('h','Demo','Patna')")
                db.execSQL("INSERT INTO family_members (id,householdId,name,relationship,age) VALUES ('m','h','Test','Self',20)")
                db.execSQL("INSERT INTO saved_schemes VALUES ('BR-BSCC-001','{}',123)")
            }
            val room = Room.databaseBuilder(context, JanSahayakDatabase::class.java, name)
                .addMigrations(JanSahayakDatabase.MIGRATION_1_2).allowMainThreadQueries().build()
            try {
                val db = room.openHelper.writableDatabase
                assertEquals(2, db.version)
                db.query("SELECT location,age FROM households JOIN family_members USING(householdId)").use {
                    assertTrue(it.moveToFirst())
                    assertEquals("Patna", it.getString(0))
                    assertEquals(20, it.getInt(1))
                }
                db.query("SELECT schemeId,schemeJson,savedAt FROM saved_schemes").use {
                    assertTrue(it.moveToFirst())
                    assertEquals("BR-BSCC-001", it.getString(0))
                    assertEquals("{}", it.getString(1))
                    assertEquals(123L, it.getLong(2))
                }
                assertFamilyMemberForeignKey(db)
            } finally { room.close() }
        } finally { context.deleteDatabase(name) }
    }

    private fun createDatabase(context: Context, name: String, version: Int): SQLiteDatabase {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val schemaPath = "${JanSahayakDatabase::class.java.name}/$version.json"
        val exported = assets.open(schemaPath).bufferedReader().use { JSONObject(it.readText()) }
        val schema = exported.getJSONObject("database")
        assertEquals(version, schema.getInt("version"))
        if (version == 2) assertEquals("499c1132bfcfa5f27379eb776b43d013", schema.getString("identityHash"))
        val path = context.getDatabasePath(name)
        check(path.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        try {
            db.setForeignKeyConstraintsEnabled(true)
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices")
                if (indices != null) for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.version = schema.getInt("version")
            return db
        } catch (error: Throwable) {
            db.close()
            context.deleteDatabase(name)
            throw error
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
