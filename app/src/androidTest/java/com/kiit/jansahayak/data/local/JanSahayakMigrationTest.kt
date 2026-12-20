
package com.kiit.jansahayak.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JanSahayakMigrationTest {

    @Test
    fun migrate1To2_preservesHouseholdAndFamilyMembers() {
        val context =
            InstrumentationRegistry.getInstrumentation().targetContext

        val dbName = "migration-test.db"
        context.deleteDatabase(dbName)

        val configuration =
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE households (
                                householdId TEXT NOT NULL PRIMARY KEY,
                                name TEXT NOT NULL,
                                location TEXT NOT NULL
                            )
                            """.trimIndent()
                        )

                        db.execSQL(
                            """
                            CREATE TABLE family_members (
                                id TEXT NOT NULL PRIMARY KEY,
                                householdId TEXT NOT NULL,
                                name TEXT NOT NULL,
                                relationship TEXT NOT NULL,
                                age INTEGER,
                                gender TEXT,
                                occupation TEXT,
                                annualIncome REAL,
                                FOREIGN KEY(householdId)
                                REFERENCES households(householdId)
                                ON UPDATE NO ACTION ON DELETE CASCADE
                            )
                            """.trimIndent()
                        )

                        db.execSQL(
                            """
                            CREATE INDEX index_family_members_householdId
                            ON family_members(householdId)
                            """.trimIndent()
                        )

                        db.execSQL(
                            """
                            INSERT INTO households
                            VALUES ('primary', 'Test Family', 'Supaul')
                            """.trimIndent()
                        )

                        db.execSQL(
                            """
                            INSERT INTO family_members
                            (id, householdId, name, relationship)
                            VALUES ('member-1', 'primary', 'Test Member', 'Daughter')
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(
                        db: SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) {}
                })
                .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)

        try {
            val db = helper.writableDatabase

            JanSahayakDatabase.MIGRATION_1_2.migrate(db)

            db.query(
                "SELECT name FROM households WHERE householdId = 'primary'"
            ).use {
                assertTrue(it.moveToFirst())
                assertEquals("Test Family", it.getString(0))
            }

            db.query(
                "SELECT name FROM family_members WHERE id = 'member-1'"
            ).use {
                assertTrue(it.moveToFirst())
                assertEquals("Test Member", it.getString(0))
            }

            db.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='saved_schemes'"
            ).use {
                assertTrue(it.moveToFirst())
            }

            helper.close()
        } finally {
            context.deleteDatabase(dbName)
        }
    }
}
