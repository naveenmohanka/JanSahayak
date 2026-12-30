package com.kiit.jansahayak.features.schemes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NormalizedEligibilityFormTest {
    private val fields = listOf(
        EligibilityField("age", "number", emptyList()),
        EligibilityField("has_bank_account", "boolean", emptyList()),
        EligibilityField("gender", "text", emptyList()),
        EligibilityField("income", "number", emptyList())
    )

    @Test
    fun explicitFalseAndZeroArePreserved() {
        val profile = profileFromAnswers(fields, mapOf(
            "has_bank_account" to "false", "income" to "0", "gender" to "Female"
        ))
        assertEquals(false, profile["has_bank_account"])
        assertEquals(0.0, profile["income"])
        assertEquals("female", profile["gender"])
        assertFalse(profile.containsKey("age"))
    }

    @Test
    fun unknownAndMalformedValuesAreOmitted() {
        val profile = profileFromAnswers(fields, mapOf(
            "age" to "NaN", "income" to "-1", "has_bank_account" to "",
            "gender" to "  ", "unrequested_field" to "true"
        ))
        assertEquals(emptyMap<String, Any>(), profile)
    }
}
