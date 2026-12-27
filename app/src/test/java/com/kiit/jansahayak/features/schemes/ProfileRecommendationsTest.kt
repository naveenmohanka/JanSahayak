package com.kiit.jansahayak.features.schemes

import com.google.gson.JsonParser
import com.kiit.jansahayak.data.remote.dto.RecommendationFieldDto
import com.kiit.jansahayak.data.remote.dto.RecommendationFieldsDto
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileRecommendationsTest {
    @Test
    fun optionalSearchStaysSeparateFromEligibilityAnswers() {
        val gson = com.google.gson.Gson()
        val request = com.kiit.jansahayak.data.remote.dto.RecommendationRequestDto(
            "Bihar", null, null, mapOf("age" to 22), "fees bharni hai", "student")
        val body = gson.toJsonTree(request).asJsonObject
        assertEquals("student", body["occupation"].asString)
        assertEquals("fees bharni hai", body["q"].asString)
        assertEquals(setOf("age"), body["profile"].asJsonObject.keySet())
        val blank = gson.toJsonTree(request.copy(q = null, occupation = null)).asJsonObject
        assertEquals(false, blank.has("q"))
        assertEquals(false, blank.has("occupation"))
    }

    private val contract = RecommendationFieldsDto(
        listOf("agriculture", "pension"),
        listOf(
            RecommendationFieldDto("age", "number", emptyList(), listOf("pension")),
            RecommendationFieldDto("family_has_cultivable_land", "boolean", emptyList(), listOf("agriculture")),
            RecommendationFieldDto("farm_is_in_notified_area", "boolean", emptyList(), listOf("agriculture")),
            RecommendationFieldDto("family_has_income_tax_payer", "boolean", emptyList(), listOf("agriculture"))
        ), "curated_active"
    )

    @Test
    fun categoryOnlySelectsRelevantFields() {
        assertEquals(listOf("age"), profileFields(contract, "pension").map { it.name })
        assertEquals(4, profileFields(contract, "").size)
    }

    @Test
    fun savedFarmerImportOnlyCopiesExplicitNonContextualBooleans() {
        val saved = JsonParser.parseString("""
            {"family_has_cultivable_land":false,"farm_is_in_notified_area":true,
             "family_has_income_tax_payer":null,"age":40,"mobile":"private"}
        """).asJsonObject
        assertEquals(mapOf("family_has_cultivable_land" to "false"),
            savedFarmerAnswers(saved, profileFields(contract, "")))
    }
}
