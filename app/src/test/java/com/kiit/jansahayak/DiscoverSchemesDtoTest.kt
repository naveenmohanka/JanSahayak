package com.kiit.jansahayak

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesRequestDto
import com.kiit.jansahayak.data.remote.dto.DiscoverSchemesResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverSchemesDtoTest {
    private val gson = GsonBuilder().serializeNulls().create()

    @Test
    fun request_serializesBackendFieldNamesAndNullOptionals() {
        val request = DiscoverSchemesRequestDto(
            state = "Bihar",
            district = "Supaul",
            panchayat = null,
            issue = "agriculture",
            income = 150000.0,
            occupation = "farmer"
        )

        val json = JsonParser.parseString(gson.toJson(request)).asJsonObject

        assertEquals("Bihar", json.get("state").asString)
        assertEquals("Supaul", json.get("district").asString)
        assertTrue(json.has("panchayat"))
        assertTrue(json.get("panchayat").isJsonNull)
        assertEquals("agriculture", json.get("issue").asString)
        assertEquals(150000.0, json.get("income").asDouble, 0.0)
        assertEquals("farmer", json.get("occupation").asString)
    }

    @Test
    fun response_deserializesSnakeCaseContract() {
        val response = gson.fromJson(
            """{"total_schemes_found":1,"recommendations":[{"scheme_name":"Example Scheme","eligibility_status":"MET","condition_results":[{"field":"income","description":"Income condition","status":"MET"}],"final_government_decision":"Not determined"}]}""",
            DiscoverSchemesResponseDto::class.java
        )

        assertEquals(1, response.totalSchemesFound)
        assertEquals("Example Scheme", response.recommendations?.single()?.schemeName)
        assertEquals("MET", response.recommendations?.single()?.eligibilityStatus)
        assertEquals("income", response.recommendations?.single()?.conditionResults?.single()?.field)
        assertEquals("Not determined", response.recommendations?.single()?.finalGovernmentDecision)
    }
}
