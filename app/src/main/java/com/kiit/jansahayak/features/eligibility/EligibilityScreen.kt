
package com.kiit.jansahayak.features.eligibility

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.features.eligibility.components.FarmerProfileEditor

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)

@Composable
fun EligibilityScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    viewModel: EligibilityViewModel = viewModel(),
    selectedLanguage: String = "English"
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isHindi = selectedLanguage.equals("Hindi", true) || selectedLanguage == "हिंदी" || selectedLanguage == "हिन्दी"

    LaunchedEffect(state.hasSearched) {
        if (state.hasSearched) {
            onContinue()
            viewModel.markResultsNavigationHandled()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = ForestGreen)
        }

        Text(
            "Check Your Eligibility",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = ForestGreen
        )

        Text(
            "Enter your details to discover relevant schemes.",
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp),
            color = Color.DarkGray
        )

        SectionTitle("Location")

        EligibilityField(
            "State *",
            state.state,
            viewModel::onStateChanged,
            state.stateError
        )

        EligibilityField(
            "District *",
            state.district,
            viewModel::onDistrictChanged,
            state.districtError
        )

        EligibilityField(
            "Panchayat (Optional)",
            state.panchayat,
            viewModel::onPanchayatChanged
        )

        SectionTitle("Personal & Household Details")

        EligibilityField(
            "Annual Household Income (Optional)",
            state.income,
            viewModel::onIncomeChanged,
            state.incomeError,
            KeyboardType.Decimal
        )

        EligibilityField(
            "Occupation (Optional)",
            state.occupation,
            viewModel::onOccupationChanged
        )

        SectionTitle("Scheme-related Information")

        EligibilityField(
            "Issue or Need *",
            state.issue,
            viewModel::onIssueChanged,
            state.issueError
        )

        SectionTitle(if (isHindi) "किसान की जानकारी" else "Farmer information")
        if (!state.farmerProfileLoaded && state.farmerProfileError == null) {
            Text(if (isHindi) "जानकारी लोड हो रही है…" else "Loading saved farmer information…")
        }
        state.farmerProfileError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::loadFarmerProfile, enabled = !state.isLoading) { Text("Retry") }
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(
                checked = state.includeFarmerProfile,
                onCheckedChange = viewModel::onIncludeFarmerProfileChanged,
                enabled = state.farmerProfileLoaded && !state.isLoading
            )
            Text(if (isHindi) "कृषि योजनाओं के लिए किसान की जानकारी शामिल करें"
                 else "Include farmer information for this scheme search")
        }
        if (state.includeFarmerProfile && state.farmerProfileLoaded) {
            FarmerProfileEditor(
                profile = state.farmerProfile,
                onChange = viewModel::onFarmerProfileChanged,
                enabled = !state.isLoading,
                isHindi = isHindi
            )
        }

        state.validationError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = viewModel::discoverSchemes,
            enabled = !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ForestGreen
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White
                )
            } else {
                Text("Discover Schemes")
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = ForestGreen,
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

@Composable
private fun EligibilityField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        singleLine = true,
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType
        ),
        supportingText = error?.let {
            { Text(it) }
        }
    )
}
