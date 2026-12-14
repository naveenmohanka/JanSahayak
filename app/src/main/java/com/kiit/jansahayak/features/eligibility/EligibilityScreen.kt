package com.kiit.jansahayak.features.eligibility

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.features.eligibility.components.DiscoveredSchemeCard

private val WarmIvory = Color(0xFFF7EBDD)

@Composable
fun EligibilityScreen(onBack: () -> Unit, viewModel: EligibilityViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().background(WarmIvory).verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Check Your Eligibility", style = MaterialTheme.typography.headlineSmall)
        Text("Enter your location and issue to find matching schemes.")
        OutlinedTextField(state.state, viewModel::onStateChanged, label = { Text("State *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(state.district, viewModel::onDistrictChanged, label = { Text("District *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(state.panchayat, viewModel::onPanchayatChanged, label = { Text("Panchayat (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(state.issue, viewModel::onIssueChanged, label = { Text("Issue, e.g. agriculture *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(
            state.income,
            viewModel::onIncomeChanged,
            label = { Text("Annual income (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(state.occupation, viewModel::onOccupationChanged, label = { Text("Occupation (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

        Button(onClick = viewModel::discoverSchemes, enabled = !state.isLoading, modifier = Modifier.fillMaxWidth()) {
            Text("Discover schemes")
        }
        if (state.isLoading) CircularProgressIndicator(color = ForestGreen)
        state.validationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (state.hasSearched) {
            Spacer(Modifier.height(4.dp))
            if (state.schemes.isEmpty()) {
                Text("No active matching schemes were found.", style = MaterialTheme.typography.titleMedium)
            } else {
                Text("${state.schemes.size} active scheme${if (state.schemes.size == 1) "" else "s"} found", style = MaterialTheme.typography.titleMedium)
                state.schemes.forEach { scheme -> DiscoveredSchemeCard(scheme) }
            }
        }
        Button(onClick = onBack) { Text("Back") }
    }
}

private val ForestGreen = Color(0xFF174B37)
