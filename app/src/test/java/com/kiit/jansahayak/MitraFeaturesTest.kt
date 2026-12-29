package com.kiit.jansahayak

import com.kiit.jansahayak.data.model.ApplicationLifecycle
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.mitra.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class MitraFeaturesTest {
    private val scholarship = Scheme("s", "State Scholarship", "Education", "College tuition",
        "Fees covered", emptyList(), emptyList(), state = "Bihar")

    @Test fun ranksIndianVoicesByQualityThenLatencyAndKeepsLanguagesSeparate() {
        val india = Locale.forLanguageTag("en-IN")
        val regular = MitraVoice("base", india, 300, 100)
        val best = MitraVoice("best", india, 500, 200)
        val abroad = MitraVoice("other", Locale.UK, 500, 100)
        val hindi = MitraVoice("hindi", Locale.forLanguageTag("hi-IN"), 500, 100)
        val slow = best.copy(id = "slow", latency = 400)
        assertEquals(listOf(best, slow, regular, abroad),
            listOf(abroad, regular, slow, hindi, best).rankedFor(india))
        assertTrue(listOf(regular, best).rankedFor(hindi.locale).isEmpty())
    }

    @Test fun spokenCopySkipsMarkupAndUrlsButKeepsAmounts() {
        assertEquals("लाभ ₹5,000 … आवेदन करें", speechText("**लाभ** ₹5,000\n[आवेदन करें](https://example.gov.in/a)"))
        assertEquals("See details", speechText("See details https://example.gov.in"))
        assertEquals("-500", speechText("-500"))
    }

    @Test fun localSearchCombinesTopicAndTextAndSkipsArchivedOrPersonalizedRows() {
        val today = LocalDate.parse("2026-12-29")
        val expired = scholarship.copy(id = "expired", applicationLifecycle = ApplicationLifecycle(
            closesOn = "2026-09-30", verifiedOn = "2026-09-01"))
        val items = listOf(scholarship, expired, scholarship.copy(id = "private", isPersonalized = true))
        assertEquals(listOf(scholarship), localMatches(items, LifeEvent.COLLEGE, "BIHAR", today))
        assertTrue(localMatches(items, LifeEvent.JOB, "", today).isEmpty())
        assertTrue(localMatches(items, LifeEvent.COLLEGE, "Odisha", today).isEmpty())
        assertTrue(localMatches(emptyList(), null, "", today).isEmpty())
    }

    @Test fun hindiTopicMatchIsLocalAndDoesNotClaimEligibility() {
        val pension = scholarship.copy(name = "वृद्धावस्था पेंशन", category = "", description = "")
        assertEquals(listOf(pension), localMatches(listOf(pension), LifeEvent.RETIRE, "पेंशन"))
        assertEquals("UNKNOWN", pension.eligibilityStatus)
        assertTrue(LifeEvent.RETIRE.question(true).contains("पेंशन"))
    }
}
