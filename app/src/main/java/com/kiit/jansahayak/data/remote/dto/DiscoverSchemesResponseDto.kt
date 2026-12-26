package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DiscoverSchemesResponseDto(
    @SerializedName("total_schemes_found") val totalSchemesFound: Int? = null,
    @SerializedName("recommendations") val recommendations: List<SchemeRecommendationDto>? = null,
    @SerializedName("excluded_schemes") val excludedSchemes: List<ExcludedSchemeDto>? = null,
    @SerializedName("farmer_profile_processed") val farmerProfileProcessed: Boolean? = null
)

data class SchemeRecommendationDto(
    @SerializedName("scheme_id") val schemeId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("government_level") val governmentLevel: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("benefits") val benefits: List<String>? = emptyList(),
    @SerializedName("issue_categories") val issueCategories: List<String>? = emptyList(),
    @SerializedName("required_documents") val requiredDocuments: List<String>? = emptyList(),
    @SerializedName("official_source") val officialSource: String? = null,
    @SerializedName("last_verified") val lastVerified: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("eligibility_status") val eligibilityStatus: String? = null,
    @SerializedName("condition_results") val conditionResults: List<ConditionResultDto>? = emptyList(),
    @SerializedName("final_government_decision") val finalGovernmentDecision: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("missing_information") val missingInformation: List<String>? = null,
    @SerializedName("eligibility_group_results") val eligibilityGroupResults: List<EligibilityGroupResultDto>? = null,
    @SerializedName("required_document_details") val requiredDocumentDetails: List<RequiredDocumentDetailDto>? = null,
    @SerializedName("applicable_states") val applicableStates: List<String>? = null,
    @SerializedName("applicable_districts") val applicableDistricts: List<String>? = null,
    @SerializedName("eligibility_criteria") val eligibilityCriteria: List<EligibilityRuleDto>? = null,
    @SerializedName("eligibility_rule_groups") val eligibilityRuleGroups: List<EligibilityRuleGroupDto>? = null,
    @SerializedName("availability_records") val availabilityRecords: List<SchemeAvailabilityDto>? = null,
    @SerializedName("availability_note") val availabilityNote: String? = null,
    @SerializedName("availability_status") val availabilityStatus: String? = null,
    @SerializedName("availability_match_note") val availabilityMatchNote: String? = null,
    @SerializedName("application_url") val applicationUrl: String? = null,
    @SerializedName("online_application_steps") val onlineApplicationSteps: List<ApplicationStepDto>? = null,
    @SerializedName("offline_application_steps") val offlineApplicationSteps: List<ApplicationStepDto>? = null,
    @SerializedName("department_name") val departmentName: String? = null,
    @SerializedName("office_details") val officeDetails: OfficeDetailsDto? = null,
    @SerializedName("contact_details") val contactDetails: ContactDetailsDto? = null,
    @SerializedName("source_references") val sourceReferences: List<SourceReferenceDto>? = null,
    @SerializedName("application_lifecycle") val applicationLifecycle: ApplicationLifecycleDto? = null
)

data class ConditionResultDto(
    @SerializedName("field") val field: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("condition_id") val conditionId: String? = null,
    @SerializedName("source_reference_id") val sourceReferenceId: String? = null
)
