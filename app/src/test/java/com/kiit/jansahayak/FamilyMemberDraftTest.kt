package com.kiit.jansahayak

import com.kiit.jansahayak.data.model.FamilyMemberDraft
import org.junit.Assert.*
import org.junit.Test

class FamilyMemberDraftTest {
    @Test
    fun blankOptionalFieldsStayUnknown() {
        val member = FamilyMemberDraft(name = "  Example  ", relationship = " Child ").toMember("m1")
        assertEquals("Example", member.name)
        assertEquals("Child", member.relationship)
        assertNull(member.age)
        assertNull(member.gender)
        assertNull(member.occupation)
        assertNull(member.annualIncome)
    }

    @Test
    fun explicitlyZeroValuesAndOtherFieldsArePreserved() {
        val member = FamilyMemberDraft(
            name = "Example", relationship = "Child",
            age = "0", gender = "Female", occupation = "None", annualIncome = "0"
        ).toMember("m2")
        assertEquals(0, requireNotNull(member.age))
        assertEquals(0.0, requireNotNull(member.annualIncome), 0.0)
        assertEquals("Female", member.gender)
        assertEquals("None", member.occupation)
        assertEquals(member, FamilyMemberDraft.from(member).toMember(member.id))
    }

    @Test
    fun invalidAgeAndIncomeAreRejected() {
        val draft = FamilyMemberDraft(name = "Example", relationship = "Member")
        listOf("-1", "131", "4.5", "unknown").forEach {
            assertThrows(IllegalArgumentException::class.java) { draft.copy(age = it).toMember("m") }
        }
        listOf("-1", "NaN", "Infinity", "invalid").forEach {
            assertThrows(IllegalArgumentException::class.java) { draft.copy(annualIncome = it).toMember("m") }
        }
        assertThrows(IllegalArgumentException::class.java) { draft.copy(name = "").toMember("m") }
    }
}
