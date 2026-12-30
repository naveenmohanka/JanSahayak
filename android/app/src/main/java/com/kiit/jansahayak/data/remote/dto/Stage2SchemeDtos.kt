package com.kiit.jansahayak.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class EligibilityGroupResultDto(
    @SerializedName("group_id") val groupId: String? = null,
    @SerializedName("rule_type") val ruleType: String? = null,
    @SerializedName("operator") val operator: String? = null,
    @SerializedName("status") val status: String? = null
)

data class EligibilityRuleDto(
    @SerializedName("condition_id") val conditionId: String? = null,
    @SerializedName("field") val field: String? = null,
    @SerializedName("operator") val operator: String? = null,
    @SerializedName("value") val value: JsonElement? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("evaluation_mode") val evaluationMode: String? = null,
    @SerializedName("rule_type") val ruleType: String? = null,
    @SerializedName("source_reference_id") val sourceReferenceId: String? = null
)

data class EligibilityRuleGroupDto(
    @SerializedName("group_id") val groupId: String? = null,
    @SerializedName("rule_type") val ruleType: String? = null,
    @SerializedName("operator") val operator: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("conditions") val conditions: List<EligibilityRuleDto>? = null
)

data class RequiredDocumentDetailDto(
    @SerializedName("document_id") val documentId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("mandatory") val mandatory: Boolean? = null,
    @SerializedName("applicability") val applicability: String? = null,
    @SerializedName("source_reference_id") val sourceReferenceId: String? = null
)

data class ApplicationStepDto(
    @SerializedName("step_id") val stepId: String? = null,
    @SerializedName("step_number") val stepNumber: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("source_reference_id") val sourceReferenceId: String? = null
)

data class SourceReferenceDto(
    @SerializedName("source_id") val sourceId: String? = null,
    @SerializedName("field") val field: String? = null,
    @SerializedName("source_name") val sourceName: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("verified_on") val verifiedOn: String? = null,
    @SerializedName("applicable_states") val applicableStates: List<String>? = null,
    @SerializedName("applicable_districts") val applicableDistricts: List<String>? = null,
    @SerializedName("applicable_period") val applicablePeriod: String? = null
)

data class SchemeAvailabilityDto(
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("insurance_unit") val insuranceUnit: String? = null,
    @SerializedName("crop") val crop: String? = null,
    @SerializedName("season") val season: String? = null,
    @SerializedName("crop_year") val cropYear: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("notification_reference_id") val notificationReferenceId: String? = null,
    @SerializedName("verified_on") val verifiedOn: String? = null
)

data class OfficeDetailsDto(
    @SerializedName("office_name") val officeName: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null
)

data class ContactDetailsDto(
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("website") val website: String? = null
)

data class ExcludedSchemeDto(
    @SerializedName("scheme_id") val schemeId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("exclusion_reason") val exclusionReason: String? = null,
    @SerializedName("official_source") val officialSource: String? = null,
    @SerializedName("last_verified") val lastVerified: String? = null
)
