package com.kiit.jansahayak

import com.kiit.jansahayak.features.mitra.AssistantDraft
import com.kiit.jansahayak.features.mitra.guidedIntake
import org.junit.Assert.*
import org.junit.Test

class MitraAssistantDraftTest {
    @Test fun incompleteDraftCannotSearch() {
        assertNull(AssistantDraft(issue = "agriculture").request())
    }

    @Test fun guidedIntakeCollectsExplicitAnswers() {
        val first = guidedIntake(AssistantDraft(), "खेती")
        assertEquals("state", first.nextField())
        val second = guidedIntake(first, "Bihar")
        val third = guidedIntake(second, "Patna")
        assertEquals("review", third.nextField())
        assertEquals("agriculture", third.request()?.issue)
        assertEquals("Patna", third.request()?.district)
    }

    @Test fun invalidIncomeCannotSearch() {
        assertNull(AssistantDraft("Bihar", "Patna", "agriculture", income = Double.NaN).request())
    }
}
