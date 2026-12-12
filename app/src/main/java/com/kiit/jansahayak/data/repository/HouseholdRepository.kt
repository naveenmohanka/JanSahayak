
package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.model.Household
import com.kiit.jansahayak.data.model.FamilyMember

class HouseholdRepository {

    private val households = mutableListOf(
        Household("Sharma Family", 4, "Supaul, Bihar"),
        Household("Kumar Family", 3, "Saharsa, Bihar"),
        Household("Singh Family", 5, "Patna, Bihar")
    )

    private val familyMembers =
        mutableMapOf<String, MutableList<FamilyMember>>()

    init {
        familyMembers["Sharma Family"] = mutableListOf(

            FamilyMember(
                id = "1",
                name = "Ramesh Sharma",
                age = 45,
                gender = "Male",
                relationship = "Head",
                occupation = "Farmer",
                annualIncome = 80000.0
            ),

            FamilyMember(
                id = "2",
                name = "Sunita Sharma",
                age = 40,
                gender = "Female",
                relationship = "Spouse",
                occupation = "Homemaker",
                annualIncome = 0.0
            ),

            FamilyMember(
                id = "3",
                name = "Aarav Sharma",
                age = 18,
                gender = "Male",
                relationship = "Son",
                occupation = "Student",
                annualIncome = 0.0
            ),

            FamilyMember(
                id = "4",
                name = "Ananya Sharma",
                age = 14,
                gender = "Female",
                relationship = "Daughter",
                occupation = "Student",
                annualIncome = 0.0
            )
        )
    }

    fun getHouseholds(): List<Household> {
        return households.toList()
    }

    fun getFamilyMembers(
        householdName: String
    ): List<FamilyMember> {
        return familyMembers[householdName]?.toList()
            ?: emptyList()
    }

    fun addFamilyMember(
        householdName: String,
        member: FamilyMember
    ) {
        val householdIndex = households.indexOfFirst {
            it.name == householdName
        }

        if (householdIndex == -1) return

        familyMembers.getOrPut(householdName) {
            mutableListOf()
        }.add(member)

        val household = households[householdIndex]

        households[householdIndex] = household.copy(
            members = household.members + 1
        )
    }
}
