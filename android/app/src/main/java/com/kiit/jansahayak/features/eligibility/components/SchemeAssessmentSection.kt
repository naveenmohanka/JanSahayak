package com.kiit.jansahayak.features.eligibility.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.model.officialSchemeUrl
import com.kiit.jansahayak.features.schemes.OfficialSchemeInformationLink
import com.kiit.jansahayak.data.model.ApplicationStep
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.SchemeCondition
import java.net.URI

/** Use the rule's own meaning. MET is not positive when an exclusion matches. */
internal fun ruleStatusLabel(status: String, type: String?, isHindi: Boolean = false): String {
    val label = when (type?.lowercase()) {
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
    if (!isHindi) return label
    return when (label) {
        "Exclusion applies" -> "अपात्रता की शर्त लागू होती है"
        "Exclusion does not apply" -> "अपात्रता की शर्त लागू नहीं होती"
        "Exclusion not confirmed" -> "अपात्रता की शर्त की पुष्टि नहीं हुई"
        "For information / manual verification" -> "जानकारी / मैन्युअल सत्यापन"
        "Requirement met" -> "शर्त पूरी है"
        "Requirement not met" -> "शर्त पूरी नहीं है"
        "Requirement not confirmed" -> "शर्त की पुष्टि नहीं हुई"
        "Rule matched" -> "नियम मेल खाता है"
        "Rule did not match" -> "नियम मेल नहीं खाता"
        else -> "नियम की पुष्टि नहीं हुई"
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
fun SchemeAssessmentSection(scheme: Scheme, showApplicationDetails: Boolean = true, isHindi: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SchemeEligibilityContent(scheme, showApplicationDetails, isHindi)
        if (showApplicationDetails) {
            SchemeDocumentsContent(scheme, isHindi)
            SchemeApplicationContent(scheme, isHindi)
            SchemeSourcesContent(scheme, isHindi)
        }
    }
}

@Composable
internal fun SchemeEligibilityContent(scheme: Scheme, showRequirements: Boolean, isHindi: Boolean) {
    fun t(en: String, hi: String) = if (isHindi) hi else en
    val details = scheme.assessmentDetails
    if (details != null) {
        Text(t("Availability", "उपलब्धता"), style = MaterialTheme.typography.titleSmall)
        Text(when (details.availabilityStatus?.uppercase()) {
            "AVAILABLE" -> t("Availability confirmed for the matched context", "दी गई जानकारी के अनुसार उपलब्धता की पुष्टि हुई है")
            "UNAVAILABLE" -> t("Unavailable for the matched context", "दी गई जानकारी के अनुसार उपलब्ध नहीं")
            else -> t("Availability not confirmed", "उपलब्धता की पुष्टि नहीं हुई")
        })
        details.availabilityMatchNote?.takeIf(String::isNotBlank)?.let { Text(it) }
        details.availabilityNote?.takeIf(String::isNotBlank)?.let { Text(it) }

        details.missingInformation?.takeIf { it.isNotEmpty() }?.let { fields ->
            Text(t("Unanswered information", "अनुत्तरित जानकारी"), style = MaterialTheme.typography.titleSmall)
            fields.distinct().forEach { field ->
                val description = scheme.conditionResults.firstOrNull { it.field == field }?.description
                Text("• " + (description ?: field.replace('_', ' ')))
            }
            Text(t("Go back and update your answers, or leave them unknown if unsure.", "उत्तर बदलने के लिए वापस जाएँ; यदि पता न हो तो अज्ञात रखें।"),
                style = MaterialTheme.typography.bodySmall)
        }
        if (details.eligibilityGroupResults.isNotEmpty()) {
            Text(t("Rule groups", "नियम समूह"), style = MaterialTheme.typography.titleSmall)
            details.eligibilityGroupResults.forEach { result ->
                val ruleGroup = details.eligibilityRuleGroups.firstOrNull { it.groupId == result.groupId }
                val title = ruleGroup?.description ?: result.groupId.replace('-', ' ')
                Text("$title: ${ruleStatusLabel(result.status, result.ruleType, isHindi)}")
            }
        }
    }

    if (scheme.conditionResults.isNotEmpty()) {
        Text(t("Condition results", "शर्तों के परिणाम"), style = MaterialTheme.typography.titleSmall)
        scheme.conditionResults.forEach { condition ->
            Text("• ${condition.description}: ${ruleStatusLabel(condition.status, scheme.ruleType(condition), isHindi)}")
            details?.sourceReferences?.firstOrNull { it.sourceId == condition.sourceReferenceId }?.let {
                OfficialLink(it.url, "Source: ${it.sourceName}")
            }
        }
    }
    if (!scheme.isPersonalized && showRequirements) {
        val groups = details?.eligibilityRuleGroups.orEmpty()
        val criteria = details?.eligibilityCriteria.orEmpty()
        if (groups.isNotEmpty() || criteria.isNotEmpty()) {
            Text(t("Eligibility requirements — not assessed", "पात्रता की शर्तें — अभी जाँची नहीं गईं"), style = MaterialTheme.typography.titleSmall)
            if (groups.isNotEmpty()) groups.forEach { group ->
                group.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                group.conditions.forEach { Text("• ${it.description}") }
            } else criteria.forEach { Text("• ${it.description}") }
        }
    }
}

@Composable
internal fun SchemeDocumentsContent(scheme: Scheme, isHindi: Boolean, showTitle: Boolean = true) {
    fun t(en: String, hi: String) = if (isHindi) hi else en
    val details = scheme.assessmentDetails
    if (showTitle) Text(t("Required documents", "आवश्यक दस्तावेज़"), style = MaterialTheme.typography.titleSmall)
    if (details != null && details.requiredDocumentDetails.isNotEmpty()) {
        details.requiredDocumentDetails.forEach { doc ->
            val requirement = when (doc.mandatory) {
                true -> t("Required", "आवश्यक")
                false -> t("Not mandatory", "अनिवार्य नहीं")
                null -> t("Requirement not specified", "आवश्यकता स्पष्ट नहीं")
            }
            Text("• ${doc.name} — $requirement")
            doc.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            doc.applicability?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    } else {
        Text(scheme.requiredDocuments.joinToString("\n") { "• $it" }
            .ifBlank { t("Document list not available.", "दस्तावेज़ सूची उपलब्ध नहीं है।") })
    }
}

@Composable
internal fun SchemeApplicationContent(scheme: Scheme, isHindi: Boolean) {
    fun t(en: String, hi: String) = if (isHindi) hi else en
    val details = scheme.assessmentDetails
    if (details != null) {
        details.departmentName?.let { Text("Department: $it") }
        if (details.applicableStates.isNotEmpty()) {
            Text("Applicable states: ${details.applicableStates.joinToString()}")
        }
        details.applicableDistricts?.takeIf { it.isNotEmpty() }?.let {
            Text("Applicable districts: ${it.joinToString()}")
        }
        ApplicationSteps(t("Online application guidance", "ऑनलाइन आवेदन मार्गदर्शन"), details.onlineApplicationSteps)
        ApplicationSteps(t("Offline application guidance", "ऑफ़लाइन आवेदन मार्गदर्शन"), details.offlineApplicationSteps)
        details.applicationUrl?.let { OfficialLink(it, t("Open application website", "आवेदन वेबसाइट खोलें")) }
        details.officeDetails?.let { office ->
            val address = listOfNotNull(office.officeName, office.address, office.district, office.state)
            if (address.isNotEmpty()) Text("Office: ${address.joinToString()}")
        }
        details.contactDetails?.let { contact ->
            contact.phone?.let { Text("Phone: $it") }
            contact.email?.let { Text("Email: $it") }
            contact.website?.let { OfficialLink(it, t("Contact website", "संपर्क वेबसाइट")) }
        }
    }
}

@Composable
internal fun SchemeSourcesContent(scheme: Scheme, isHindi: Boolean, showTitle: Boolean = true) {
    fun t(en: String, hi: String) = if (isHindi) hi else en
    val details = scheme.assessmentDetails
    if (details != null) {
        if (details.sourceReferences.isNotEmpty()) {
            if (showTitle) Text(t("Sources", "स्रोत"), style = MaterialTheme.typography.titleSmall)
            details.sourceReferences.forEach { source ->
                OfficialLink(source.url, source.sourceName)
                Text("Verified on: ${source.verifiedOn}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    Text("Last verified: ${scheme.lastVerified ?: "Not available"}")
    val official = officialSchemeUrl(scheme.officialUrl, details?.sourceReferences.orEmpty()
        .map { "official_information" to it.url })
    if (official != null) OfficialSchemeInformationLink(official, isHindi)
    else Text(t("Official scheme link unavailable.", "आधिकारिक योजना लिंक उपलब्ध नहीं है।"),
        style = MaterialTheme.typography.bodySmall)
    Text(scheme.finalGovernmentDecision.ifBlank {
        t("Final approval is determined by the concerned government authority, not by JanSahayak.", "अंतिम मंज़ूरी संबंधित सरकारी प्राधिकरण तय करता है, जनसहायक नहीं।")
    }, style = MaterialTheme.typography.bodySmall)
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
