package com.kiit.jansahayak.data.mapper

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.SchemeCondition
import com.kiit.jansahayak.data.remote.dto.SchemeRecommendationDto

fun SchemeRecommendationDto.toDomain(): Scheme {
    val mappedBenefits = benefits.orEmpty()
    val mappedIssues = issueCategories.orEmpty()
    val mappedConditions = conditionResults.orEmpty().map { condition ->
        SchemeCondition(
            field = requireNotNull(condition.field),
            description = requireNotNull(condition.description),
            status = requireNotNull(condition.status),
            conditionId = condition.conditionId,
            sourceReferenceId = condition.sourceReferenceId
        )
    }

    return Scheme(
        id = requireNotNull(schemeId),
        name = requireNotNull(name),
        category = category?.takeIf { it.isNotBlank() } ?: mappedIssues.joinToString(", "),
        description = requireNotNull(description),
        benefits = mappedBenefits.joinToString("\n"),
        eligibility = mappedConditions.map { it.description },
        requiredDocuments = requiredDocuments.orEmpty(),
        state = applicableStates.orEmpty().joinToString(", "),
        officialUrl = requireNotNull(officialSource),
        benefitItems = mappedBenefits,
        issueCategories = mappedIssues,
        governmentLevel = requireNotNull(governmentLevel),
        status = requireNotNull(status),
        eligibilityStatus = requireNotNull(eligibilityStatus),
        conditionResults = mappedConditions,
        finalGovernmentDecision = requireNotNull(finalGovernmentDecision),
        lastVerified = lastVerified,
        assessmentDetails = toAssessmentDetails(),
        isPersonalized = true,
        applicationLifecycle = applicationLifecycle?.toDomain()
    )
}
