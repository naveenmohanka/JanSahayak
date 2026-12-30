package com.kiit.jansahayak.data.mapper

import com.kiit.jansahayak.data.model.*
import com.kiit.jansahayak.data.remote.dto.*

fun SchemeRecommendationDto.toAssessmentDetails() = SchemeAssessmentDetails(
    missingInformation = missingInformation,
    eligibilityGroupResults = eligibilityGroupResults.orEmpty().map { it.toDomain() },
    requiredDocumentDetails = requiredDocumentDetails.orEmpty().map { it.toDomain() },
    applicableStates = applicableStates.orEmpty(),
    applicableDistricts = applicableDistricts,
    eligibilityCriteria = eligibilityCriteria.orEmpty().map { it.toDomain() },
    eligibilityRuleGroups = eligibilityRuleGroups.orEmpty().map { it.toDomain() },
    availabilityRecords = availabilityRecords.orEmpty().map { it.toDomain() },
    availabilityNote = availabilityNote,
    availabilityStatus = availabilityStatus,
    availabilityMatchNote = availabilityMatchNote,
    applicationUrl = applicationUrl,
    onlineApplicationSteps = onlineApplicationSteps.orEmpty().map { it.toDomain() },
    offlineApplicationSteps = offlineApplicationSteps.orEmpty().map { it.toDomain() },
    departmentName = departmentName,
    officeDetails = officeDetails?.toDomain(),
    contactDetails = contactDetails?.toDomain(),
    sourceReferences = sourceReferences.orEmpty().map { it.toDomain() }
)

fun EligibilityGroupResultDto.toDomain() = EligibilityGroupResult(
    groupId = requireNotNull(groupId),
    ruleType = requireNotNull(ruleType),
    operator = requireNotNull(operator),
    status = requireNotNull(status)
)

fun EligibilityRuleDto.toDomain() = EligibilityRule(
    conditionId = conditionId,
    field = requireNotNull(field),
    operator = operator,
    value = value,
    description = requireNotNull(description),
    evaluationMode = evaluationMode,
    ruleType = ruleType,
    sourceReferenceId = sourceReferenceId
)

fun EligibilityRuleGroupDto.toDomain() = EligibilityRuleGroup(
    groupId = requireNotNull(groupId),
    ruleType = ruleType,
    operator = operator,
    description = description,
    conditions = conditions.orEmpty().map { it.toDomain() }
)

fun RequiredDocumentDetailDto.toDomain() = RequiredDocumentDetail(
    documentId = requireNotNull(documentId),
    name = requireNotNull(name),
    description = description,
    mandatory = mandatory,
    applicability = applicability,
    sourceReferenceId = sourceReferenceId
)

fun ApplicationStepDto.toDomain() = ApplicationStep(
    stepId = requireNotNull(stepId),
    stepNumber = requireNotNull(stepNumber),
    title = requireNotNull(title),
    description = requireNotNull(description),
    url = url,
    sourceReferenceId = sourceReferenceId
)

fun SourceReferenceDto.toDomain() = SourceReference(
    sourceId = requireNotNull(sourceId),
    field = requireNotNull(field),
    sourceName = requireNotNull(sourceName),
    url = requireNotNull(url),
    verifiedOn = requireNotNull(verifiedOn),
    applicableStates = applicableStates,
    applicableDistricts = applicableDistricts,
    applicablePeriod = applicablePeriod
)

fun SchemeAvailabilityDto.toDomain() = SchemeAvailability(
    state = state,
    district = district,
    insuranceUnit = insuranceUnit,
    crop = crop,
    season = season,
    cropYear = cropYear,
    status = status,
    notificationReferenceId = notificationReferenceId,
    verifiedOn = verifiedOn
)

fun OfficeDetailsDto.toDomain() = OfficeDetails(
    officeName = officeName,
    address = address,
    state = state,
    district = district
)

fun ContactDetailsDto.toDomain() = ContactDetails(
    phone = phone,
    email = email,
    website = website
)

fun ExcludedSchemeDto.toDomain() = ExcludedScheme(
    schemeId = requireNotNull(schemeId),
    name = requireNotNull(name),
    status = requireNotNull(status),
    exclusionReason = requireNotNull(exclusionReason),
    officialSource = requireNotNull(officialSource),
    lastVerified = lastVerified
)
