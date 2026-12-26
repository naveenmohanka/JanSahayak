package com.kiit.jansahayak.features.eligibility

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.eligibility.components.SchemeAssessmentSection
import com.kiit.jansahayak.features.eligibility.components.OfficialLink
import com.kiit.jansahayak.features.schemes.*
import com.kiit.jansahayak.ui.components.mitraButtonDiameter
import com.kiit.jansahayak.ui.theme.*

@Composable
fun EligibilityResultsScreen(
    uiState: EligibilityResultUiState,
    onBack: () -> Unit,
    onSchemeClick: ((String) -> Unit)? = null,
    selectedLanguage: String = "English"
) {
    val hindi = selectedLanguage.equals("Hindi", true) || selectedLanguage in listOf("हिंदी", "हिन्दी")
    val bottomSpace = mitraButtonDiameter() + 24.dp +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(schemePageBrush())) {
        SchemePageHeader(if (hindi) "योजनाओं के परिणाम" else "Scheme Results", "", hindi, onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomSpace),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when {
                uiState.isLoading -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(if (hindi) "योजनाएँ खोजी जा रही हैं…" else "Finding relevant schemes...",
                        color = CivicMuted)
                }
                uiState.errorMessage != null -> {
                    DetailSection(if (hindi) "कुछ समस्या आई" else "Something went wrong", "refresh") {
                        Text(eligibilityErrorText(uiState.errorMessage, hindi) ?: uiState.errorMessage)
                        TextButton(onClick = onBack) { Text(if (hindi) "वापस जाएँ" else "Go back") }
                    }
                }
                uiState.results.isEmpty() -> {
                    DetailSection(if (hindi) "मेल खाने वाली योजना नहीं मिली" else "No matching schemes found", "search") {
                        Text(if (hindi) "दी गई जानकारी से मेल खाने वाली सक्रिय योजना नहीं मिली। वापस जाकर जानकारी जाँच सकते हैं।"
                            else "We could not find any active schemes matching the details submitted. You can go back and review your information.")
                        DetailNotice(if (hindi) "पात्रता का कोई निर्णय अभी नहीं हुआ है।"
                            else "No eligibility decision has been made yet.")
                        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text(if (hindi) "उत्तर बदलें" else "Review answers")
                        }
                    }
                }
                else -> {
                    DetailHero(if (hindi) "${uiState.results.size} योजना परिणाम" else "${uiState.results.size} scheme results",
                        null, if (hindi) "आपकी दी गई जानकारी के आधार पर" else "Based on the details you submitted", hindi)
                    DetailNotice(if (hindi) "पात्रता परिणाम प्रारंभिक संकेत हैं, सरकारी मंज़ूरी नहीं।"
                        else "Eligibility results are preliminary indicators, not final government approval.")
                    if (uiState.isSampleData) DetailNotice(if (hindi) "उदाहरण परिणाम" else "Sample results")
                    uiState.results.forEach { result -> ResultCard(result, onBack, onSchemeClick, hindi) }
                }
            }
            if (!uiState.isLoading && uiState.errorMessage == null && uiState.excludedSchemes.isNotEmpty()) {
                Text(if (hindi) "शामिल न की गई अन्य योजनाएँ" else "Other schemes not included",
                    style = MaterialTheme.typography.titleLarge, color = CivicDeep)
                uiState.excludedSchemes.forEach {
                    DetailSection(it.name, "schemes") {
                        Text(it.exclusionReason)
                        OfficialLink(it.officialSource, if (hindi) "आधिकारिक जानकारी" else "Official information")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCard(result: EligibilityResult, onBack: () -> Unit, onSchemeClick: ((String) -> Unit)?, hindi: Boolean) {
    DetailSection(result.schemeName, "schemes") {
        SchemeCategoryLabel(result.category, hindi)
        val status = when (result.status) {
            EligibilityStatus.ELIGIBLE -> if (hindi) "पात्रता की शर्तें पूरी हैं" else "Eligibility conditions met"
            EligibilityStatus.NOT_ELIGIBLE -> if (hindi) "पात्रता की शर्तें पूरी नहीं हैं" else "Eligibility conditions not met"
            EligibilityStatus.UNKNOWN -> if (hindi) "पात्रता की पुष्टि नहीं हुई" else "Eligibility not confirmed"
        }
        DetailNotice(status, positive = result.status == EligibilityStatus.ELIGIBLE,
            negative = result.status == EligibilityStatus.NOT_ELIGIBLE)
        Text(if (hindi) "लाभ" else "Benefits", style = MaterialTheme.typography.titleMedium, color = CivicDeep)
        Text(result.benefits.ifBlank { if (hindi) "लाभ सूची उपलब्ध नहीं है।" else "Benefits not listed." })
        if (result.scheme != null) {
            SchemeAssessmentSection(result.scheme, showApplicationDetails = false, isHindi = hindi)
            if (result.status == EligibilityStatus.UNKNOWN) {
                TextButton(onClick = onBack) { Text(if (hindi) "उत्तर बदलें" else "Update answers") }
            }
            if (onSchemeClick != null) Button(onClick = { onSchemeClick(result.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (hindi) "दस्तावेज़ और आवेदन प्रक्रिया देखें" else "View documents and application steps")
            }
        } else {
            ResultList(if (hindi) "शर्तें" else "Conditions", result.conditions)
            ResultList(if (hindi) "आवश्यक दस्तावेज़" else "Required Documents", result.documents)
            OfficialLink(result.officialUrl, if (hindi) "आधिकारिक जानकारी" else "Official information")
        }
    }
}

@Composable
private fun ResultList(title: String, items: List<String>) {
    if (items.isNotEmpty()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
        DetailBullets(items, "")
    }
}
