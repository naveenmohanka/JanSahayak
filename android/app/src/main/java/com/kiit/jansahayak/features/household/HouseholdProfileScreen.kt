package com.kiit.jansahayak.features.household

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.model.FamilyMember
import com.kiit.jansahayak.data.model.FamilyMemberDraft

import com.kiit.jansahayak.features.schemes.SchemePageHeader
import com.kiit.jansahayak.features.schemes.DetailNotice
import com.kiit.jansahayak.features.schemes.schemePageBrush
import com.kiit.jansahayak.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseholdProfileScreen(
    name: String,
    location: String,
    members: Int,
    onBackClick: () -> Unit,
    viewModel: HouseholdViewModel = viewModel(),
    selectedLanguage: String = "English"
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val save by viewModel.saveState.collectAsStateWithLifecycle()
    val hindi = selectedLanguage.equals("Hindi", ignoreCase = true) ||
        selectedLanguage in setOf("हिन्दी", "हिंदी")
    fun label(en: String, hi: String) = if (hindi) hi else en

    var householdName by rememberSaveable { mutableStateOf(name) }
    var householdLocation by rememberSaveable { mutableStateOf(location) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var showMemberDialog by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var removingId by rememberSaveable { mutableStateOf<String?>(null) }

    // Save the individual values across activity recreation, without defaulting
    // optional answers to 0 or any gender/occupation.
    var memberName by rememberSaveable { mutableStateOf("") }
    var relation by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("") }
    var occupation by rememberSaveable { mutableStateOf("") }
    var income by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.isLoading, state.household) {
        if (!initialized && !state.isLoading && state.error == null) {
            state.household?.let {
                householdName = it.name
                householdLocation = it.location
            }
            initialized = true
        }
    }
    LaunchedEffect(save.notice) {
        if (save.notice == "Family member saved.") showMemberDialog = false
        if (save.notice == "Family member removed.") removingId = null
    }

    fun startEditing(member: FamilyMember?) {
        viewModel.clearFeedback()
        editingId = member?.id
        val draft = member?.let { FamilyMemberDraft.from(it) } ?: FamilyMemberDraft()
        memberName = draft.name
        relation = draft.relationship
        age = draft.age
        gender = draft.gender
        occupation = draft.occupation
        income = draft.annualIncome
        showMemberDialog = true
    }

    val enabled = !state.isLoading && state.error == null && !save.isSaving
    val dialogOpen = showMemberDialog || removingId != null

    Column(Modifier.fillMaxSize().background(schemePageBrush()).imePadding()) {
        SchemePageHeader(label("Household Details", "परिवार का विवरण"), "", hindi) {
            if (!save.isSaving) onBackClick()
        }
        Column(
            Modifier.fillMaxSize().testTag("household_content")
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(color = CivicGreen, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(label("Loading saved household…", "सहेजी गई जानकारी लोड हो रही है…"))
            } else if (state.error != null) {
                DetailNotice(label("Unable to load household information.", "परिवार की जानकारी लोड नहीं हो सकी।"), negative = true)
                Button(onClick = viewModel::retry) { Text(label("Retry", "फिर कोशिश करें")) }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(label("My Household", "मेरा परिवार"), style = MaterialTheme.typography.titleLarge, color = CivicDeep)
                        HouseholdField(label("Household Name", "परिवार का नाम"), householdName, enabled) {
                            householdName = it
                            viewModel.clearFeedback()
                        }
                        HouseholdField(label("Location", "स्थान"), householdLocation, enabled) {
                            householdLocation = it
                            viewModel.clearFeedback()
                        }
                        Button(
                            onClick = { viewModel.saveHousehold(householdName, householdLocation) },
                            enabled = enabled && householdName.isNotBlank() && householdLocation.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)
                        ) { Text(label("Save Household", "परिवार सहेजें")) }
                    }
                }
                if (!dialogOpen) {
                    SaveFeedback(save, hindi)
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // The Room-backed list is authoritative, not a stale navigation count.
                        Text(label("Family Members", "परिवार के सदस्य") + " (${state.members.size})",
                            style = MaterialTheme.typography.titleLarge, color = CivicDeep)
                        if (state.members.isEmpty()) {
                            Text(label("No family members added yet.", "अभी कोई सदस्य नहीं जोड़ा गया है।"), color = CivicMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        state.members.forEach { member ->
                            key(member.id) {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CivicMint)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(member.name, fontWeight = FontWeight.Bold, color = CivicGreen)
                                        Text(member.relationship)
                                        member.age?.let { Text(label("Age: ", "उम्र: ") + it) }
                                        member.occupation?.let { Text(label("Occupation: ", "व्यवसाय: ") + it) }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { startEditing(member) }, enabled = enabled) {
                                                Text(label("Edit", "बदलें"))
                                            }
                                            TextButton(onClick = {
                                                viewModel.clearFeedback()
                                                removingId = member.id
                                            }, enabled = enabled) {
                                                Text(label("Remove", "हटाएँ"), color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { startEditing(null) },
                            enabled = enabled && state.household != null,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = CivicGreen)
                        ) { Text(label("+ Add Family Member", "+ सदस्य जोड़ें")) }
                        if (state.household == null) {
                            Text(label("Save your household before adding members.", "सदस्य जोड़ने से पहले परिवार का विवरण सहेजें।"),
                                color = CivicMuted, fontSize = 13.sp)
                        }
                        Text(
                            label("Optional member details are stored on this device. Farmer eligibility answers are collected separately.",
                                "सदस्यों के वैकल्पिक विवरण इस फ़ोन पर सहेजे जाते हैं। किसान की पात्रता के सवाल अलग से पूछे जाते हैं।"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    if (showMemberDialog) {
        AlertDialog(
            containerColor = Color.White, titleContentColor = CivicDeep, textContentColor = CivicInk,
            shape = RoundedCornerShape(24.dp),
            onDismissRequest = { if (!save.isSaving) { showMemberDialog = false; viewModel.clearFeedback() } },
            title = { Text(if (editingId == null) label("Add Family Member", "सदस्य जोड़ें") else label("Edit Family Member", "सदस्य का विवरण बदलें")) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HouseholdField(label("Member Name *", "नाम *"), memberName, !save.isSaving) { memberName = it; viewModel.clearFeedback() }
                    HouseholdField(label("Relationship *", "रिश्ता *"), relation, !save.isSaving) { relation = it; viewModel.clearFeedback() }
                    HouseholdField(label("Age (optional)", "उम्र (वैकल्पिक)"), age, !save.isSaving, KeyboardType.Number) { age = it; viewModel.clearFeedback() }
                    HouseholdField(label("Gender (optional)", "लिंग (वैकल्पिक)"), gender, !save.isSaving) { gender = it; viewModel.clearFeedback() }
                    HouseholdField(label("Occupation (optional)", "व्यवसाय (वैकल्पिक)"), occupation, !save.isSaving) { occupation = it; viewModel.clearFeedback() }
                    HouseholdField(label("Annual income in ₹ (optional)", "वार्षिक आय ₹ में (वैकल्पिक)"), income, !save.isSaving, KeyboardType.Decimal) {
                        income = it
                        viewModel.clearFeedback()
                    }
                    SaveFeedback(save, hindi)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !save.isSaving && memberName.isNotBlank() && relation.isNotBlank(),
                    onClick = {
                        viewModel.saveMember(
                            FamilyMemberDraft(memberName, relation, age, gender, occupation, income),
                            editingId,
                            onSaved = { showMemberDialog = false }
                        )
                    }
                ) {
                    if (save.isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(label("Save", "सहेजें"))
                }
            },
            dismissButton = {
                TextButton(enabled = !save.isSaving, onClick = { showMemberDialog = false; viewModel.clearFeedback() }) {
                    Text(label("Cancel", "रद्द करें"))
                }
            }
        )
    }

    removingId?.let { id ->
        HouseholdDeleteDialog(
            memberName = state.members.firstOrNull { it.id == id }?.name,
            save = save,
            hindi = hindi,
            onRemove = { viewModel.deleteFamilyMember(id) { removingId = null } },
            onDismiss = { removingId = null; viewModel.clearFeedback() }
        )
    }
}
