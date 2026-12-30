package com.kiit.jansahayak.features.eligibility

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto
import com.kiit.jansahayak.features.schemes.*
import com.kiit.jansahayak.features.eligibility.components.*
import com.kiit.jansahayak.ui.components.mitraButtonDiameter
import com.kiit.jansahayak.ui.theme.*

@Composable
fun EligibilityScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    viewModel: EligibilityViewModel = viewModel(),
    selectedLanguage: String = "English",
    onPrescreen: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hindi = selectedLanguage.equals("Hindi", true) || selectedLanguage in listOf("हिंदी", "हिन्दी")
    LaunchedEffect(state.hasSearched) {
        if (state.hasSearched) {
            onContinue()
            viewModel.markResultsNavigationHandled()
        }
    }
    EligibilityFormContent(state, hindi, onBack, EligibilityFormActions(
        state = viewModel::onStateChanged, district = viewModel::onDistrictChanged,
        panchayat = viewModel::onPanchayatChanged, income = viewModel::onIncomeChanged,
        occupation = viewModel::onOccupationChanged, issue = viewModel::onIssueChanged,
        includeFarmer = viewModel::onIncludeFarmerProfileChanged,
        farmer = viewModel::onFarmerProfileChanged, retryFarmer = viewModel::loadFarmerProfile,
        discover = viewModel::discoverSchemes
    ), onPrescreen)
}

internal data class EligibilityFormActions(
    val state: (String) -> Unit,
    val district: (String) -> Unit,
    val panchayat: (String) -> Unit,
    val income: (String) -> Unit,
    val occupation: (String) -> Unit,
    val issue: (String) -> Unit,
    val includeFarmer: (Boolean) -> Unit,
    val farmer: (FarmerProfileDto) -> Unit,
    val retryFarmer: () -> Unit,
    val discover: () -> Unit
)

@Composable
internal fun EligibilityFormContent(
    state: EligibilityUiState, hindi: Boolean, onBack: () -> Unit, actions: EligibilityFormActions,
    onPrescreen: (() -> Unit)? = null
) {
    val bottomSpace = mitraButtonDiameter() + 24.dp +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(schemePageBrush()).imePadding()) {
        SchemePageHeader(if (hindi) "पात्रता जाँच" else "Eligibility check", "", hindi, onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomSpace)
            .testTag("eligibility_form"),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            DetailHero(
                if (hindi) "अपने लिए सही योजना खोजें" else "Find schemes for you", null,
                if (hindi) "संबंधित योजनाएँ खोजने के लिए अपनी जानकारी दर्ज करें।"
                else "Enter your details to discover relevant schemes.", hindi
            )
            if (onPrescreen != null) OutlinedButton(onClick = onPrescreen, modifier = Modifier.fillMaxWidth()) {
                Text(if (hindi) "बिहार योजना पूर्व-जाँच" else "Bihar scheme pre-screen")
            }
            Text(if (hindi) "* आवश्यक जानकारी" else "* Required fields",
                color = CivicMuted, style = MaterialTheme.typography.bodySmall)
            LocationFormSection(state, hindi, actions)
            HouseholdFormSection(state, hindi, actions)
            IssueFormSection(state, hindi, actions)
            FarmerFormSection(state, hindi, actions)
            state.validationError?.let {
                DetailNotice(eligibilityErrorText(it, hindi) ?: it, negative = true)
            }
            state.error?.let {
                DetailNotice(eligibilityErrorText(it, hindi) ?: it, negative = true)
            }
            Text(if (hindi) "आपकी जानकारी योजना खोजने के लिए सर्वर पर भेजी जाएगी।"
                else "Your submitted details are sent to the server to find relevant schemes.",
                style = MaterialTheme.typography.bodySmall, color = CivicMuted)
            EligibilitySubmitButton(if (hindi) "योजनाएँ खोजें" else "Discover Schemes",
                state.isLoading, actions.discover)
        }
    }
}
