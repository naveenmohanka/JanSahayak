package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BiharPrescreenRulesDto(
    @SerializedName("rules") val rules: List<BiharPrescreenRuleDto>?
)

data class BiharPrescreenRuleDto(
    @SerializedName("rule_id") val id: String,
    @SerializedName("scheme_name") val name: String,
    @SerializedName("evaluation_enabled") val enabled: Boolean,
    @SerializedName("input_fields") val fields: List<BiharPrescreenFieldDto>?,
    @SerializedName("scheme_cycle_note") val cycleNote: String?,
    @SerializedName("benefit_summary") val benefit: String?,
    @SerializedName("documents_to_confirm") val documents: List<String>?,
    @SerializedName("unknowns") val unknowns: List<String>?,
    @SerializedName("sources") val sources: List<BiharPrescreenSourceDto>?
)

data class BiharPrescreenFieldDto(
    @SerializedName("field") val key: String,
    @SerializedName("label") val label: String,
    @SerializedName("type") val type: String,
    @SerializedName("evaluated_automatically") val automatic: Boolean,
    @SerializedName("sensitivity") val sensitivity: String?,
    @SerializedName("enum_options") val options: List<String>?,
    @SerializedName("numeric_constraints") val bounds: BiharPrescreenBoundsDto?
)

data class BiharPrescreenBoundsDto(
    @SerializedName("minimum") val minimum: Double,
    @SerializedName("maximum") val maximum: Double,
    @SerializedName("integer_only") val integerOnly: Boolean
)

data class BiharPrescreenSourceDto(
    @SerializedName("source_name") val name: String?,
    @SerializedName("source_url") val url: String?
)

data class BiharPrescreenRequestDto(
    @SerializedName("profile") val profile: Map<String, Any>,
    @SerializedName("sensitive_data_consent") val consent: Boolean
)

data class BiharPrescreenResultDto(
    @SerializedName("screening_status") val status: String?,
    @SerializedName("missing_information") val missing: List<String>?,
    @SerializedName("application_window_status") val applicationWindow: String?,
    @SerializedName("review_reasons") val reviewReasons: List<String>?,
    @SerializedName("sources") val sources: List<BiharPrescreenSourceDto>?
)
