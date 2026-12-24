package com.kiit.jansahayak.features.eligibility.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.model.ApplicationStep
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.SchemeCondition
import java.net.URI

/** Use the rule's own meaning. MET is not positive when an exclusion matches. */
internal fun ruleStatusLabel(status: String, type: String?): String = when (type?.lowercase()) {
    "exclusion" -> when (status.uppercase()) {
        "MET" -> "Exclusion applies"
        "NOT_MET" -> "Exclusion does not apply"
        else -> "Exclusion not confirmed"
    }
    "informational" -> "For information / manual verification"
    "inclusion" -> when (status.uppercase()) {
        "MET" -> "Requirement met"
        "NOT_MET" -> "Requirement not met"
        else -> "Requirement not confirmed"
    }
    else -> when (status.uppercase()) {
        "MET" -> "Rule matched"
        "NOT_MET" -> "Rule did not match"
        else -> "Rule not confirmed"
    }
}

private fun Scheme.ruleType(condition: SchemeCondition): String? {
    val details = assessmentDetails ?: return null
    val matchedGroup = details.eligibilityRuleGroups.firstOrNull { group ->
        group.conditions.any { rule ->
            condition.conditionId != null && rule.conditionId == condition.conditionId
        }
    }
    if (matchedGroup != null) return matchedGroup.ruleType
    val legacyRule = details.eligibilityCriteria.firstOrNull { rule ->
        condition.conditionId != null && rule.conditionId == condition.conditionId
    }
    return legacyRule?.ruleType
}

@Composable
fun SchemeAssessmentSection(scheme: Scheme, showApplicationDetails: Boolean = true) {
    val details = scheme.assessmentDetails
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (details != null) {
            Text("Availability", style = MaterialTheme.typography.titleSmall)
            Text(when (details.availabilityStatus?.uppercase()) {
                "AVAILABLE" -> "Availability confirmed for the matched context"
                "UNAVAILABLE" -> "Unavailable for the matched context"
                else -> "Availability not confirmed"
            })
            details.availabilityMatchNote?.takeIf(String::isNotBlank)?.let { Text(it) }
            details.availabilityNote?.takeIf(String::isNotBlank)?.let { Text(it) }

            details.missingInformation?.takeIf { it.isNotEmpty() }?.let { fields ->
                Text("Unanswered information", style = MaterialTheme.typography.titleSmall)
                fields.distinct().forEach { field ->
                    val description = scheme.conditionResults.firstOrNull { it.field == field }?.description
                    Text("• " + (description ?: field.replace('_', ' ')))
                }
                Text("Go back and update your answers, or leave them unknown if unsure.",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (details.eligibilityGroupResults.isNotEmpty()) {
                Text("Rule groups", style = MaterialTheme.typography.titleSmall)
                details.eligibilityGroupResults.forEach { result ->
                    val ruleGroup = details.eligibilityRuleGroups.firstOrNull { it.groupId == result.groupId }
                    val title = ruleGroup?.description ?: result.groupId.replace('-', ' ')
                    Text("$title: ${ruleStatusLabel(result.status, result.ruleType)}")
                }
            }
        }

        if (scheme.conditionResults.isNotEmpty()) {
            Text("Condition results", style = MaterialTheme.typography.titleSmall)
            scheme.conditionResults.forEach { condition ->
                Text("• ${condition.description}: ${ruleStatusLabel(condition.status, scheme.ruleType(condition))}")
                details?.sourceReferences?.firstOrNull { it.sourceId == condition.sourceReferenceId }?.let {
                    OfficialLink(it.url, "Source: ${it.sourceName}")
                }
            }
        }
        if (!scheme.isPersonalized && showApplicationDetails) {
            val groups = details?.eligibilityRuleGroups.orEmpty()
            val criteria = details?.eligibilityCriteria.orEmpty()
            if (groups.isNotEmpty() || criteria.isNotEmpty()) {
                Text("Eligibility requirements — not assessed", style = MaterialTheme.typography.titleSmall)
                if (groups.isNotEmpty()) groups.forEach { group ->
                    group.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    group.conditions.forEach { Text("• ${it.description}") }
                } else criteria.forEach { Text("• ${it.description}") }
            }
        }
        if (showApplicationDetails) {
            Text("Required documents", style = MaterialTheme.typography.titleSmall)
            if (details != null && details.requiredDocumentDetails.isNotEmpty()) {
                details.requiredDocumentDetails.forEach { doc ->
                    val requirement = when (doc.mandatory) {
                        true -> "Required"
                        false -> "Not mandatory"
                        null -> "Requirement not specified"
                    }
                    Text("• ${doc.name} — $requirement")
                    doc.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    doc.applicability?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            } else {
                Text(scheme.requiredDocuments.joinToString("\n") { "• $it" }
                    .ifBlank { "Document list not available." })
            }

            if (details != null) {
                details.departmentName?.let { Text("Department: $it") }
                if (details.applicableStates.isNotEmpty()) {
                    Text("Applicable states: ${details.applicableStates.joinToString()}")
                }
                details.applicableDistricts?.takeIf { it.isNotEmpty() }?.let {
                    Text("Applicable districts: ${it.joinToString()}")
                }
                ApplicationSteps("Online application guidance", details.onlineApplicationSteps)
                ApplicationSteps("Offline application guidance", details.offlineApplicationSteps)
                details.applicationUrl?.let { OfficialLink(it, "Open application website") }
                details.officeDetails?.let { office ->
                    val address = listOfNotNull(office.officeName, office.address, office.district, office.state)
                    if (address.isNotEmpty()) Text("Office: ${address.joinToString()}")
                }
                details.contactDetails?.let { contact ->
                    contact.phone?.let { Text("Phone: $it") }
                    contact.email?.let { Text("Email: $it") }
                    contact.website?.let { OfficialLink(it, "Contact website") }
                }
                if (details.sourceReferences.isNotEmpty()) {
                    Text("Sources", style = MaterialTheme.typography.titleSmall)
                    details.sourceReferences.forEach { source ->
                        OfficialLink(source.url, source.sourceName)
                        Text("Verified on: ${source.verifiedOn}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("Last verified: ${scheme.lastVerified ?: "Not available"}")
            OfficialLink(scheme.officialUrl, "Official scheme information")
            Text(scheme.finalGovernmentDecision.ifBlank {
                "Final approval is determined by the concerned government authority, not by JanSahayak."
            }, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ApplicationSteps(title: String, steps: List<ApplicationStep>) {
    if (steps.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleSmall)
    steps.sortedBy { it.stepNumber }.forEach { step ->
        Text("${step.stepNumber}. ${step.title}")
        Text(step.description, style = MaterialTheme.typography.bodySmall)
        step.url?.let { OfficialLink(it, "Step information") }
    }
}

@Composable
fun OfficialLink(url: String, label: String) {
    val handler = LocalUriHandler.current
    val safe = runCatching {
        val uri = URI(url)
        uri.scheme?.lowercase() in setOf("https", "http") &&
                !uri.host.isNullOrBlank() && uri.userInfo == null
    }.getOrDefault(false)
    if (safe) {
        val failed = androidx.compose.runtime.remember(url) { androidx.compose.runtime.mutableStateOf(false) }
        TextButton(onClick = {
            failed.value = runCatching { handler.openUri(url) }.isFailure
        }) { Text(label, color = Color(0xFF174B37)) }
        if (failed.value) Text("Unable to open link: $url")
    }
}
