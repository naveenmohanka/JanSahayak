package com.kiit.jansahayak

import com.kiit.jansahayak.features.eligibility.canonicalIssueCategory
import com.kiit.jansahayak.features.eligibility.eligibilityErrorText
import com.kiit.jansahayak.features.eligibility.components.ruleStatusLabel
import org.junit.Assert.*
import org.junit.Test

class EligibilityLanguageTest {
    @Test
    fun explicitlySupportedHindiAndEnglishCategoriesMapWithoutGuessing() {
        listOf("कृषि", "खेती", "फसल बीमा", " Crop Insurance ", "agriculture").forEach {
            assertEquals("agriculture", canonicalIssueCategory(it))
        }
        assertEquals("education", canonicalIssueCategory("education"))
        assertEquals("other request", canonicalIssueCategory("other request"))
    }

    @Test
    fun hindiExclusionUsesNegativeMeaningAndErrorsAreTranslated() {
        assertEquals("अपात्रता की शर्त लागू होती है", ruleStatusLabel("MET", "exclusion", true))
        assertEquals("Exclusion applies", ruleStatusLabel("MET", "exclusion"))
        assertEquals("राज्य भरना आवश्यक है।", eligibilityErrorText("State is required", true))
        assertNull(eligibilityErrorText(null, true))
    }
}
