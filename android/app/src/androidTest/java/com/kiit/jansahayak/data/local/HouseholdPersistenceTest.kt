package com.kiit.jansahayak.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.data.model.FamilyMemberDraft
import com.kiit.jansahayak.data.repository.HouseholdRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class HouseholdPersistenceTest {
    @Test
    fun updateHouseholdPreservesMembersAndMemberDetailsSurviveDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "household-test-${UUID.randomUUID()}"
        fun open() = Room.databaseBuilder(context, JanSahayakDatabase::class.java, databaseName)
            .addMigrations(JanSahayakDatabase.MIGRATION_1_2).build()

        lateinit var memberId: String
        try {
            val firstDatabase = open()
            try {
                val repository = HouseholdRepository(firstDatabase.householdDao())
                repository.saveHousehold("Example Household", "Patna")
                repository.addFamilyMember(FamilyMemberDraft(
                    name = "Example member", relationship = "Child", age = "12",
                    gender = "Female", occupation = "Student", annualIncome = "0"
                ))
                repository.addFamilyMember(FamilyMemberDraft(name = "Other member", relationship = "Parent"))
                memberId = repository.familyMembers.first().first { it.name == "Example member" }.id

                // This formerly cascaded a DELETE to every existing member.
                repository.saveHousehold("Renamed Household", "Patna")
                assertEquals(2, repository.familyMembers.first().size)
                repository.updateFamilyMember(memberId, FamilyMemberDraft(
                    name = "Example member", relationship = "Child", age = "13",
                    gender = "Female", occupation = "Student", annualIncome = "0"
                ))
            } finally {
                firstDatabase.close()
            }
            val reopenedDatabase = open()
            try {
                val repository = HouseholdRepository(reopenedDatabase.householdDao())
                assertEquals("Renamed Household", repository.household.first()?.name)
                val members = repository.familyMembers.first()
                assertEquals(2, members.size)
                val saved = members.single { it.id == memberId }
                assertEquals(13, requireNotNull(saved.age))
                assertEquals("Female", saved.gender)
                assertEquals("Student", saved.occupation)
                assertEquals(0.0, requireNotNull(saved.annualIncome), 0.0)
                assertNull(members.single { it.name == "Other member" }.age)
                assertNull(members.single { it.name == "Other member" }.annualIncome)
                repository.deleteFamilyMember(memberId)
                assertEquals(listOf("Other member"), repository.familyMembers.first().map { it.name })
            } finally {
                reopenedDatabase.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
        Unit
    }
}
