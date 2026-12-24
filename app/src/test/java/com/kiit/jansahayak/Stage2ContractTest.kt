package com.kiit.jansahayak

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.kiit.jansahayak.data.mapper.toDomain
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesResponseDto
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto
import com.kiit.jansahayak.data.repository.SuccessfulSchemeDiscovery
import com.kiit.jansahayak.features.mitra.MitraMessage
import com.kiit.jansahayak.features.mitra.toChatRequest
import com.kiit.jansahayak.features.eligibility.components.ruleStatusLabel
import org.junit.Assert.*
import org.junit.Test

class Stage2ContractTest {
    private val gson = GsonBuilder().serializeNulls().create()

    @Test
    fun farmerProfilePreservesExplicitFalseAndUnknownAcrossMitraAndDiscovery() {
        val profile = FarmerProfileDto(
            state = "Bihar", district = "Patna",
            familyHasCultivableLand = true,
            familyHasIncomeTaxPayer = false
        )
        val request = DiscoverSchemesRequestDto(
            state = "Bihar", district = "Patna",
            issue = "agriculture", farmerProfile = profile
        )
        val discoveryJson = JsonParser.parseString(gson.toJson(request)).asJsonObject
        val farmer = discoveryJson.getAsJsonObject("farmer_profile")
        assertTrue(farmer["family_has_cultivable_land"].asBoolean)
        assertFalse(farmer["family_has_income_tax_payer"].asBoolean)
        assertTrue(farmer["family_has_excluded_pensioner"].isJsonNull)

        val snapshot = SuccessfulSchemeDiscovery(request, emptyList())
        val chat = snapshot.toChatRequest("PM-KISAN-001", "What is missing?",
            List(12) { MitraMessage("user", "Question $it") })
        val chatJson = JsonParser.parseString(gson.toJson(chat)).asJsonObject
        assertEquals(farmer, chatJson.getAsJsonObject("farmer_profile"))
        assertEquals(10, chat.history.size)
        assertEquals("Question 2", chat.history.first().content)
        assertEquals("PM-KISAN-001", chat.schemeId)
    }

    @Test
    fun actualStage2ResponseFixtureParsesAndMaps() {
        val json = requireNotNull(javaClass.getResourceAsStream("/stage2_discovery_fixture.json"))
            .bufferedReader().use { it.readText() }
        val response = gson.fromJson(json, DiscoverSchemesResponseDto::class.java)
        val schemes = requireNotNull(response.recommendations).map { it.toDomain() }
        val kisan = schemes.first { it.id == "PM-KISAN-001" }
        val details = requireNotNull(kisan.assessmentDetails)
        assertEquals("UNKNOWN", kisan.eligibilityStatus)
        assertFalse(requireNotNull(details.missingInformation).contains("family_has_income_tax_payer"))
        assertTrue(details.missingInformation!!.contains("family_is_institutional_landholder"))
        assertTrue(details.eligibilityGroupResults.any { it.ruleType == "exclusion" })
        assertTrue(details.eligibilityRuleGroups.isNotEmpty())
        assertTrue(details.requiredDocumentDetails.isNotEmpty())
        assertTrue(details.sourceReferences.isNotEmpty())
        assertTrue(kisan.conditionResults.any { it.conditionId != null })
        assertEquals("UNKNOWN", schemes.first { it.id == "PMFBY-001" }.assessmentDetails?.availabilityStatus)
        assertTrue(response.excludedSchemes.orEmpty().any { it.schemeId == "PM-KUSUM-001" })
    }

    @Test
    fun exclusionIsNotDisplayedAsSuccessfulEligibility() {
        assertEquals("Exclusion applies", ruleStatusLabel("MET", "exclusion"))
        assertEquals("Exclusion does not apply", ruleStatusLabel("NOT_MET", "exclusion"))
        assertEquals("Exclusion not confirmed", ruleStatusLabel("UNKNOWN", "exclusion"))
        assertEquals("Requirement met", ruleStatusLabel("MET", "inclusion"))
    }
}
