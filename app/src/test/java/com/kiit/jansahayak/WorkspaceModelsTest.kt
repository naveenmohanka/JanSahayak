package com.kiit.jansahayak

import com.kiit.jansahayak.features.mitra.workspace.FamilyInput
import org.junit.Assert.*
import org.junit.Test

class WorkspaceModelsTest {
    @Test fun optionalProfileDoesNotInventAnswers() {
        assertTrue(FamilyInput("Father", "farming").member().profile.isEmpty())
        val member = FamilyInput("Student", "fees", "21", "200000").member()
        assertEquals(21, member.profile["age"])
        assertEquals(200000.0, member.profile["annual_family_income"])
    }

    @Test fun invalidInputsCannotBeSubmitted() {
        assertFalse(FamilyInput("A", "farm", "121").valid())
        assertFalse(FamilyInput("A", "farm", income = "NaN").valid())
        assertFalse(FamilyInput("", "farm").valid())
        assertTrue(FamilyInput("A", "farm").valid())
    }
}
