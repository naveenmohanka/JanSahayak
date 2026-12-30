package com.kiit.jansahayak

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.mitra.*
import org.junit.Assert.*
import org.junit.Test

class MitraGuideTest {
    private val first = Scheme("one", "First", "education", "Info", "", emptyList(), emptyList())
    private val second = first.copy(id = "two", name = "Next", eligibilityStatus = "NOT_MET")
    private val state = AssistantState(draft = AssistantDraft("Bihar", "Patna", "education"),
        results = listOf(first, second), focus = listOf("two"))

    @Test fun followUpRequiresResultsAndKeepsOrder() {
        assertNull(state.copy(results = null).guideRequest(false, "auto", "Help", emptyList()))
        assertNull(state.guideRequest(true, "steps", "Help", listOf("unknown")))
        val request = requireNotNull(state.guideRequest(true, "auto", "दूसरी", emptyList()))
        assertEquals(listOf("one", "two"), request.ids)
        assertEquals(listOf("two"), request.focus)
        assertEquals("hi", request.language)
        assertEquals(first, orderMatches(listOf(second, first)).first())
    }

    @Test fun selectedActionCannotReturnADifferentScheme() {
        val request = requireNotNull(state.guideRequest(false, "steps", "Steps", listOf("one")))
        val item = GuideItem("two", "Next", emptyList(), "https://example.gov.in", null, null)
        assertFalse(GuideAnswer("steps", "Info", listOf(item)).validFor(request))
        assertTrue(GuideAnswer("steps", "Info", listOf(item.copy(id = "one"))).validFor(request))
    }
}
