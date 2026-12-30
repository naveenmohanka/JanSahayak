package com.kiit.jansahayak.data.model

import com.google.gson.JsonElement

/** Structured metadata from Stage 2. Null fields were not supplied by the backend. */
data class SchemeAssessmentDetails(
    val missingInformation: List<String>? = null,
    val eligibilityGroupResults: List<EligibilityGroupResult> = emptyList(),
    val requiredDocumentDetails: List<RequiredDocumentDetail> = emptyList(),
    val applicableStates: List<String> = emptyList(),
    val applicableDistricts: List<String>? = null,
    val eligibilityCriteria: List<EligibilityRule> = emptyList(),
    val eligibilityRuleGroups: List<EligibilityRuleGroup> = emptyList(),
    val availabilityRecords: List<SchemeAvailability> = emptyList(),
    val availabilityNote: String? = null,
    val availabilityStatus: String? = null,
    val availabilityMatchNote: String? = null,
    val applicationUrl: String? = null,
    val onlineApplicationSteps: List<ApplicationStep> = emptyList(),
    val offlineApplicationSteps: List<ApplicationStep> = emptyList(),
    val departmentName: String? = null,
    val officeDetails: OfficeDetails? = null,
    val contactDetails: ContactDetails? = null,
    val sourceReferences: List<SourceReference> = emptyList()
)

data class EligibilityGroupResult(
    val groupId: String,
    val ruleType: String,
    val operator: String,
    val status: String
)

data class EligibilityRule(
    val conditionId: String? = null,
    val field: String,
    val operator: String? = null,
    val value: JsonElement? = null,
    val description: String,
    val evaluationMode: String? = null,
    val ruleType: String? = null,
    val sourceReferenceId: String? = null
)

data class EligibilityRuleGroup(
    val groupId: String,
    val ruleType: String? = null,
    val operator: String? = null,
    val description: String? = null,
    val conditions: List<EligibilityRule> = emptyList()
)

data class RequiredDocumentDetail(
    val documentId: String,
    val name: String,
    val description: String? = null,
    val mandatory: Boolean? = null,
    val applicability: String? = null,
    val sourceReferenceId: String? = null
)

data class ApplicationStep(
    val stepId: String,
    val stepNumber: Int,
    val title: String,
    val description: String,
    val url: String? = null,
    val sourceReferenceId: String? = null
)

data class SourceReference(
    val sourceId: String,
    val field: String,
    val sourceName: String,
    val url: String,
    val verifiedOn: String,
    val applicableStates: List<String>? = null,
    val applicableDistricts: List<String>? = null,
    val applicablePeriod: String? = null
)

data class SchemeAvailability(
    val state: String? = null,
    val district: String? = null,
    val insuranceUnit: String? = null,
    val crop: String? = null,
    val season: String? = null,
    val cropYear: String? = null,
    val status: String? = null,
    val notificationReferenceId: String? = null,
    val verifiedOn: String? = null
)

data class OfficeDetails(
    val officeName: String? = null,
    val address: String? = null,
    val state: String? = null,
    val district: String? = null
)

data class ContactDetails(
    val phone: String? = null,
    val email: String? = null,
    val website: String? = null
)

data class ExcludedScheme(
    val schemeId: String,
    val name: String,
    val status: String,
    val exclusionReason: String,
    val officialSource: String,
    val lastVerified: String? = null
)
