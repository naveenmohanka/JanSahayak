package com.kiit.jansahayak

import com.google.gson.Gson
import com.kiit.jansahayak.data.remote.dto.*
import com.kiit.jansahayak.features.prescreen.buildPrescreenRequest
import com.kiit.jansahayak.features.prescreen.needsConsent
import com.kiit.jansahayak.features.prescreen.statusLabel
import org.junit.Assert.*
import org.junit.Test

class BiharPrescreenContractTest {
    private val rule = Gson().fromJson("""
        {"rule_id":"test","scheme_name":"Test","evaluation_enabled":true,"input_fields":[
          {"field":"resident","label":"Resident","type":"boolean","evaluated_automatically":true,"sensitivity":"ordinary"},
          {"field":"age","label":"Age","type":"number","evaluated_automatically":true,"sensitivity":"ordinary",
            "numeric_constraints":{"minimum":0,"maximum":100,"integer_only":true}},
          {"field":"category","label":"Category","type":"enum","evaluated_automatically":true,
            "enum_options":["A","OTHER"],"sensitivity":"sensitive"},
          {"field":"manual","label":"Manual","type":"string","evaluated_automatically":false,"sensitivity":"ordinary"}
        ]}
        """.trimIndent(), BiharPrescreenRuleDto::class.java)

    @Test fun serializesTypedAnswersAndSkipsManualAndUnknown() {
        val request = buildPrescreenRequest(rule, mapOf(
            "resident" to "false", "age" to "21", "category" to "",
            "manual" to "do not send", "unrecognised" to "do not send"
        ), true)
        assertEquals(mapOf("resident" to false, "age" to 21.0), request.profile)
        assertTrue(request.consent)
        val json = Gson().toJson(request)
        assertTrue(json.contains("\"sensitive_data_consent\":true"))
        assertFalse(json.contains("do not send"))
    }

    @Test fun requiresExplicitConsentAndEnabledCycle() {
        assertTrue(needsConsent(rule))
        assertThrows(IllegalArgumentException::class.java) {
            buildPrescreenRequest(rule, emptyMap(), false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            buildPrescreenRequest(rule.copy(enabled = false), emptyMap(), true)
        }
    }

    @Test fun rejectsImpossibleNumbersAndUnknownEnumCodes() {
        listOf("-1", "101", "2.5", "NaN", "Infinity").forEach { answer ->
            assertThrows(IllegalArgumentException::class.java) {
                buildPrescreenRequest(rule, mapOf("age" to answer), true)
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            buildPrescreenRequest(rule, mapOf("category" to "unknown"), true)
        }
        assertEquals("OTHER", buildPrescreenRequest(rule, mapOf("category" to "OTHER"), true).profile["category"])
    }

    @Test fun unknownStatusNeverBecomesEligible() {
        assertEquals("Not confirmed", statusLabel("unexpected", false))
        assertEquals("Department review required", statusLabel("MANUAL_REVIEW", false))
    }
}
