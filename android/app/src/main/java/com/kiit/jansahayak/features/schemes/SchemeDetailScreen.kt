package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.canUseApplicationLink
import com.kiit.jansahayak.features.eligibility.components.eligibilityLabel
import com.kiit.jansahayak.features.eligibility.components.SchemeEligibilityContent
import com.kiit.jansahayak.features.eligibility.components.SchemeDocumentsContent
import com.kiit.jansahayak.features.eligibility.components.SchemeApplicationContent
import com.kiit.jansahayak.features.eligibility.components.SchemeSourcesContent
import com.kiit.jansahayak.ui.components.mitraButtonDiameter
import com.kiit.jansahayak.ui.theme.*
import com.kiit.jansahayak.features.documents.DocumentAssistantButton

@Composable
fun SchemeDetailScreen(
    schemeId: String,
    onBack: () -> Unit,
    origin: String = "catalogue",
    onCheckEligibility: () -> Unit = {},
    selectedLanguage: String = "English",
    viewModel: SchemeDetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(schemeId, origin) { viewModel.load(schemeId, origin) }
    SchemeDetailContent(state, selectedLanguage.equals("Hindi", true), onBack,
        { viewModel.load(schemeId, origin, force = true) }, onCheckEligibility, viewModel::toggleSaved)
}

@Composable
internal fun SchemeDetailContent(
    state: SchemeDetailUiState, hindi: Boolean, onBack: () -> Unit,
    onRetry: () -> Unit, onCheckEligibility: () -> Unit, onToggleSaved: () -> Unit
) {
    val bottomSpace = mitraButtonDiameter() + 24.dp +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(schemePageBrush())) {
        SchemePageHeader(if (hindi) "योजना की जानकारी" else "Scheme details", "", hindi, onBack)
        LazyColumn(modifier = Modifier.fillMaxSize().testTag("scheme_detail_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomSpace),
            verticalArrangement = Arrangement.spacedBy(13.dp)) {
            val scheme = state.scheme
            when {
                state.isLoading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                scheme == null -> item {
                    SchemeNotice(if (hindi) "योजना की जानकारी उपलब्ध नहीं है।" else "Scheme details are not available.",
                        if (hindi) "दोबारा प्रयास करें" else "Retry", onClick = onRetry)
                }
                else -> {
                    item {
                        val level = if (hindi) when (scheme.governmentLevel.lowercase()) {
                            "central" -> "केंद्र सरकार"
                            "state" -> "राज्य सरकार"
                            else -> scheme.governmentLevel
                        } else scheme.governmentLevel.replace('_', ' ').replaceFirstChar { it.uppercase() }
                        val status = if (hindi) when (scheme.status.lowercase()) {
                            "active" -> "सक्रिय"
                            "inactive" -> "निष्क्रिय"
                            "under_review" -> "समीक्षा में"
                            else -> scheme.status
                        } else scheme.status
                        DetailHero(scheme.name, scheme.category,
                            if (hindi) "$level • सूची की स्थिति: $status"
                            else "$level government • Catalogue status: ${scheme.status}", hindi)
                    }
                    item {
                        ApplicationLifecycleBadge(scheme.applicationLifecycle, hindi, detail = true)
                        OfficialCatalogueLink(scheme.applicationLifecycle?.sourceUrl,
                            if (hindi) "आवेदन अवधि का आधिकारिक स्रोत" else "Application-window source", hindi)
                    }
                    if (state.isSnapshot) item {
                        DetailNotice(if (hindi) "सहेजी हुई जानकारी है; आधिकारिक स्रोत से नवीनतम जानकारी जाँचें।"
                            else "Saved information; check the official source for current details.")
                    }
                    if (state.error != null) item {
                        DetailNotice(if (hindi) "सहेजी सूची बदलने में समस्या हुई। पुनः प्रयास करें।"
                            else state.error, negative = true)
                    }
                    item {
                        DetailSection(if (hindi) "पात्रता की स्थिति" else "Eligibility status", "profile") {
                            PublicEligibilityNotice(scheme, hindi)
                            if (!scheme.isPersonalized && scheme.applicationLifecycle.canUseApplicationLink()) DetailEligibilityAction(hindi, onCheckEligibility)
                        }
                    }
                    item { DetailSaveAction(state.isSaved, state.isSaving, hindi, onToggleSaved) }
                    if (scheme.description.isNotBlank()) item {
                        DetailSection(if (hindi) "योजना के बारे में" else "About the scheme", "schemes") {
                            Text(scheme.description)
                        }
                    }
                    item {
                        DetailSection(if (hindi) "लाभ" else "Benefits", "leaf") {
                            DetailBullets(scheme.benefitItems.filter { it.isNotBlank() }.ifEmpty { listOf(scheme.benefits) },
                                if (hindi) "लाभ सूची उपलब्ध नहीं है।" else "Benefits not listed.")
                        }
                    }
                    item {
                        DetailSection(if (hindi) "पात्रता और उपलब्धता" else "Eligibility & availability", "profile") {
                            SchemeEligibilityContent(scheme, true, hindi)
                            if (scheme.assessmentDetails == null && scheme.conditionResults.isEmpty()) {
                                if (!scheme.isPersonalized && scheme.eligibility.isNotEmpty()) {
                                    Text(if (hindi) "अभी जाँची नहीं गईं" else "Requirements not assessed", color = CivicMuted)
                                    DetailBullets(scheme.eligibility, "")
                                } else Text(if (hindi) "विस्तृत पात्रता की जानकारी उपलब्ध नहीं है।"
                                    else "Detailed requirements are not available.", color = CivicMuted)
                            }
                        }
                    }
                    item {
                        DetailSection(if (hindi) "आवश्यक दस्तावेज़" else "Required documents", "schemes") {
                            SchemeDocumentsContent(scheme, hindi, showTitle = false)
                            DocumentAssistantButton(scheme, hindi)
                        }
                    }
                    if (scheme.applicationLifecycle.canUseApplicationLink()) item {
                        DetailSection(if (hindi) "आवेदन कैसे करें" else "How to apply", "arrow") {
                            SchemeApplicationContent(scheme, hindi)
                            val details = scheme.assessmentDetails
                            if (details == null || (details.applicationUrl.isNullOrBlank() &&
                                details.onlineApplicationSteps.isEmpty() && details.offlineApplicationSteps.isEmpty())) {
                                Text(if (hindi) "आवेदन के लिए नीचे दिए आधिकारिक स्रोत की जानकारी देखें।"
                                    else "Check the official information below for application instructions.", color = CivicMuted)
                            }
                        }
                    }
                    item {
                        DetailSection(if (hindi) "आधिकारिक स्रोत" else "Official sources", "book") {
                            SchemeSourcesContent(scheme, hindi, showTitle = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicEligibilityNotice(scheme: Scheme, hindi: Boolean) {
    val label = if (scheme.isPersonalized) {
        if (hindi) when(scheme.eligibilityStatus) {
            "MET" -> "पात्रता की शर्तें पूरी हैं"
            "NOT_MET" -> "पात्रता की शर्तें पूरी नहीं हैं"
            else -> "पात्रता की पुष्टि नहीं हुई"
        } else eligibilityLabel(scheme.eligibilityStatus)
    } else if (hindi) "व्यक्तिगत पात्रता अभी जाँची नहीं गई है।"
    else "Personal eligibility has not been checked."
    DetailNotice(label, positive = scheme.isPersonalized && scheme.eligibilityStatus == "MET",
        negative = scheme.isPersonalized && scheme.eligibilityStatus == "NOT_MET")
}
