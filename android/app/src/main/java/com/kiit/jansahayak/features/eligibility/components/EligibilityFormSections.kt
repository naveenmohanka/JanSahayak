package com.kiit.jansahayak.features.eligibility.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.eligibility.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kiit.jansahayak.features.schemes.*
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun LocationFormSection(state: EligibilityUiState, hindi: Boolean, actions: EligibilityFormActions) {
    DetailSection(if (hindi) "स्थान" else "Location", "home") {
        Text(if (hindi) "राज्य और जिले के नाम अंग्रेज़ी में लिखें।"
            else "Enter state and district names in English for location matching.",
            style = MaterialTheme.typography.bodySmall, color = CivicMuted)
        EligibilityFormField(if (hindi) "राज्य *" else "State *", state.state, actions.state,
            eligibilityErrorText(state.stateError, hindi), enabled = !state.isLoading, tag = "eligibility_state")
        EligibilityFormField(if (hindi) "जिला *" else "District *", state.district, actions.district,
            eligibilityErrorText(state.districtError, hindi), enabled = !state.isLoading, tag = "eligibility_district")
        EligibilityFormField(if (hindi) "पंचायत (वैकल्पिक)" else "Panchayat (Optional)",
            state.panchayat, actions.panchayat, enabled = !state.isLoading)
    }
}

@Composable
internal fun HouseholdFormSection(state: EligibilityUiState, hindi: Boolean, actions: EligibilityFormActions) {
    DetailSection(if (hindi) "व्यक्तिगत और पारिवारिक जानकारी" else "Personal & household details", "profile") {
        EligibilityFormField(if (hindi) "वार्षिक पारिवारिक आय (वैकल्पिक)" else "Annual household income (optional)",
            state.income, actions.income, eligibilityErrorText(state.incomeError, hindi),
            KeyboardType.Decimal, !state.isLoading)
        EligibilityFormField(if (hindi) "व्यवसाय (वैकल्पिक)" else "Occupation (Optional)",
            state.occupation, actions.occupation, enabled = !state.isLoading)
    }
}

@Composable
internal fun IssueFormSection(state: EligibilityUiState, hindi: Boolean, actions: EligibilityFormActions) {
    DetailSection(if (hindi) "योजना की श्रेणी" else "Scheme category", "schemes") {
        EligibilityFormField(if (hindi) "योजना की श्रेणी *" else "Issue or Need *", state.issue,
            actions.issue, eligibilityErrorText(state.issueError, hindi),
            enabled = !state.isLoading, tag = "eligibility_issue")
        FilterChip(selected = canonicalIssueCategory(state.issue) == "agriculture",
            onClick = { actions.issue("agriculture") }, enabled = !state.isLoading,
            label = { Text(if (hindi) "कृषि / किसान योजनाएँ" else "Agriculture / farmer schemes") },
            leadingIcon = { CivicIcon("leaf", CivicGreen, Modifier.size(18.dp)) },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HomeNavMint,
                selectedLabelColor = CivicDeep))
    }
}

@Composable
internal fun FarmerFormSection(state: EligibilityUiState, hindi: Boolean, actions: EligibilityFormActions) {
    DetailSection(if (hindi) "किसान की जानकारी" else "Farmer information", "leaf") {
        if (!state.farmerProfileLoaded && state.farmerProfileError == null) {
            Text(if (hindi) "जानकारी लोड हो रही है…" else "Loading saved farmer information…",
                color = CivicMuted)
        }
        state.farmerProfileError?.let {
            Text(eligibilityErrorText(it, hindi) ?: it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = actions.retryFarmer, enabled = !state.isLoading) {
                Text(if (hindi) "दोबारा प्रयास करें" else "Retry")
            }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
            value = state.includeFarmerProfile, enabled = state.farmerProfileLoaded && !state.isLoading,
            role = Role.Checkbox, onValueChange = actions.includeFarmer),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Checkbox(checked = state.includeFarmerProfile, onCheckedChange = null,
                enabled = state.farmerProfileLoaded && !state.isLoading)
            Text(if (hindi) "कृषि योजनाओं के लिए किसान की जानकारी शामिल करें"
                else "Include farmer information for this scheme search", modifier = Modifier.weight(1f))
        }
        if (state.includeFarmerProfile && state.farmerProfileLoaded) {
            FarmerProfileEditor(state.farmerProfile, actions.farmer, !state.isLoading, hindi)
        }
    }
}

@Composable
internal fun EligibilityFormField(
    label: String, value: String, onChange: (String) -> Unit,
    error: String? = null, keyboard: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true, tag: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = CivicDeep)
        OutlinedTextField(value = value, onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }
                .then(if (tag != null) Modifier.testTag(tag) else Modifier),
            singleLine = true, enabled = enabled, isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CivicGreen,
                unfocusedBorderColor = CivicLine, focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White),
            supportingText = error?.let { { Text(it) } })
    }
}

@Composable
internal fun EligibilitySubmitButton(label: String, busy: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("eligibility_submit"),
        colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = CivicDeep)
        } else {
            Text(label, modifier = Modifier.weight(1f))
            CivicIcon("arrow", CivicDeep, Modifier.size(22.dp))
        }
    }
}
