package com.kiit.jansahayak.data.model

data class FamilyMember(
    val id: String,
    val name: String,
    val age: Int? = null,
    val gender: String? = null,
    val relationship: String,
    val occupation: String? = null,
    val annualIncome: Double? = null
)

/** Blank optional answers remain null. Do not infer any scheme-specific eligibility facts. */
data class FamilyMemberDraft(
    val name: String = "",
    val relationship: String = "",
    val age: String = "",
    val gender: String = "",
    val occupation: String = "",
    val annualIncome: String = ""
) {
    fun toMember(id: String): FamilyMember {
        require(name.isNotBlank() && relationship.isNotBlank()) {
            "Please enter the member name and relationship."
        }
        val parsedAge = age.trim().takeIf(String::isNotEmpty)?.let {
            val ageValue = it.toIntOrNull()
            require(ageValue != null && ageValue in 0..130) {
                "Enter a whole-number age from 0 to 130, or leave it blank."
            }
            ageValue
        }
        val parsedIncome = annualIncome.trim().takeIf(String::isNotEmpty)?.let {
            val incomeValue = it.toDoubleOrNull()
            require(incomeValue != null && incomeValue.isFinite() && incomeValue >= 0) {
                "Enter a valid non-negative annual income, or leave it blank."
            }
            incomeValue
        }
        return FamilyMember(
            id = id,
            name = name.trim(),
            relationship = relationship.trim(),
            age = parsedAge,
            gender = gender.trim().takeIf(String::isNotEmpty),
            occupation = occupation.trim().takeIf(String::isNotEmpty),
            annualIncome = parsedIncome
        )
    }

    companion object {
        fun from(member: FamilyMember) = FamilyMemberDraft(
            name = member.name,
            relationship = member.relationship,
            age = member.age?.toString().orEmpty(),
            gender = member.gender.orEmpty(),
            occupation = member.occupation.orEmpty(),
            annualIncome = member.annualIncome?.toString().orEmpty()
        )
    }
}
