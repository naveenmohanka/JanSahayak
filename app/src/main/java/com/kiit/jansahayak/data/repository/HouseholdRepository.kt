
package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.model.Household

class HouseholdRepository {

    private val households = mutableListOf(
        Household("Sharma Family", 4, "Supaul, Bihar"),
        Household("Kumar Family", 3, "Saharsa, Bihar"),
        Household("Singh Family", 5, "Patna, Bihar")
    )

    fun getHouseholds(): List<Household> {
        return households.toList()
    }
}
