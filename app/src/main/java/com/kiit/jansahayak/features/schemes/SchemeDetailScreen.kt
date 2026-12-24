package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.eligibility.components.eligibilityLabel
import com.kiit.jansahayak.features.eligibility.components.SchemeAssessmentSection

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
    val hindi = selectedLanguage.equals("Hindi", true)
    LaunchedEffect(schemeId, origin) { viewModel.load(schemeId, origin) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF7EBDD))
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text(if (hindi) "← वापस" else "← Back") }
        when {
            state.isLoading -> CircularProgressIndicator()
            state.scheme == null -> {
                Text(if (hindi) "योजना की जानकारी उपलब्ध नहीं है।" else "Scheme details are not available.")
                TextButton(onClick = { viewModel.load(schemeId, origin, force = true) }) {
                    Text(if (hindi) "दोबारा प्रयास करें" else "Retry")
                }
            }
            else -> {
                val scheme = requireNotNull(state.scheme)
                Text(scheme.name, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = Color(0xFF174B37))
                if (state.isSnapshot) {
                    Text(if (hindi) "सहेजी हुई जानकारी है; आधिकारिक स्रोत से नवीनतम जानकारी जाँचें।"
                        else "Saved information; check the official source for current details.")
                }
                SchemeDetails(scheme, hindi)
                if (!scheme.isPersonalized) {
                    Button(onClick = onCheckEligibility, modifier = Modifier.fillMaxWidth()) {
                        Text(if (hindi) "पात्रता जाँचें" else "Check my eligibility")
                    }
                }
                OutlinedButton(onClick = viewModel::toggleSaved, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.isSaved) {
                        if (hindi) "सहेजी सूची से हटाएँ" else "Remove from Saved"
                    } else {
                        if (hindi) "योजना सहेजें" else "Save Scheme"
                    })
                }
            }
        }
        state.error?.takeIf { state.scheme != null }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun SchemeDetails(scheme: Scheme, hindi: Boolean) {
    Text("${scheme.governmentLevel} government — ${scheme.status}")
    Text(if (scheme.isPersonalized) {
        if (hindi) when(scheme.eligibilityStatus) { "MET" -> "पात्रता की शर्तें पूरी हैं"; "NOT_MET" -> "पात्रता की शर्तें पूरी नहीं हैं"; else -> "पात्रता की पुष्टि नहीं हुई" } else eligibilityLabel(scheme.eligibilityStatus)
    } else if (hindi) "व्यक्तिगत पात्रता अभी जाँची नहीं गई है।" else "Personal eligibility has not been checked.")
    Text(scheme.description)
    Text(
        "Benefits: ${scheme.benefitItems.joinToString("; ").ifBlank { scheme.benefits.ifBlank { "Not listed" } }}"
    )
    SchemeAssessmentSection(scheme, isHindi = hindi)
}
