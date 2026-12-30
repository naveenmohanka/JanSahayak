package com.kiit.jansahayak.data.remote.dto

import com.google.gson.JsonObject
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class NormalizedPageDto(
    val total: Int,
    val limit: Int,
    val offset: Int,
    val items: List<NormalizedSchemeDto>,
    @SerializedName("search_mode") val searchMode: String? = null,
    @SerializedName("search_truncated") val searchTruncated: Boolean = false
)

data class NormalizedSchemeDto(
    @SerializedName("canonical_id") val id: String,
    @SerializedName("canonical_name") val name: String,
    val classification: String,
    @SerializedName("government_level") val governmentLevel: String,
    @SerializedName("applicable_states") val states: List<String>,
    @SerializedName("applicable_districts") val districts: List<String>,
    @SerializedName("geographic_scope_known") val scopeKnown: Boolean,
    val category: String?,
    val description: String?,
    val benefits: List<String>,
    @SerializedName("required_documents") val documents: List<String>,
    @SerializedName("eligibility_evidence") val evidence: List<String>,
    @SerializedName("eligibility_conditions") val conditions: List<JsonObject>,
    @SerializedName("eligibility_rule_groups") val groups: List<JsonObject>,
    @SerializedName("official_information_url") val informationUrl: String?,
    @SerializedName("official_application_url") val applicationUrl: String?,
    @SerializedName("application_deadline") val deadline: String?,
    @SerializedName("source_references") val sources: List<JsonObject>,
    @SerializedName("last_verified_at") val verifiedAt: String?,
    @SerializedName("freshness_at") val freshness: String?,
    @SerializedName("application_lifecycle") val applicationLifecycle: ApplicationLifecycleDto? = null,
    @SerializedName("verification_method") val verificationMethod: String? = null,
    @SerializedName("application_steps") val applicationSteps: List<JsonElement>? = null
)

data class NormalizedEligibilityDto(
    val outcome: String,
    val explanation: String,
    @SerializedName("matched_conditions") val matched: List<JsonObject>,
    @SerializedName("unmatched_conditions") val unmatched: List<JsonObject>,
    @SerializedName("missing_information") val missing: List<String>,
    @SerializedName("source_references") val sources: List<JsonObject>
)
