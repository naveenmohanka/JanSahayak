package com.kiit.jansahayak.features.household

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.model.FamilyMember
import com.kiit.jansahayak.data.model.FamilyMemberDraft

private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)
private val WarmIvory = Color(0xFFF7EBDD)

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

    Scaffold(
        containerColor = WarmIvory,
        topBar = {
            TopAppBar(
                title = { Text(label("Household Details", "परिवार का विवरण"), fontWeight = FontWeight.Bold, color = ForestGreen) },
                navigationIcon = {
                    TextButton(onClick = onBackClick, enabled = !save.isSaving) {
                        Text(label("← Back", "← वापस"), color = ForestGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WarmIvory)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(color = ForestGreen, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(label("Loading saved household…", "सहेजी गई जानकारी लोड हो रही है…"))
            } else if (state.error != null) {
                Text(label("Unable to load household information.", "परिवार की जानकारी लोड नहीं हो सकी।"),
                    color = MaterialTheme.colorScheme.error)
                Button(onClick = viewModel::retry) { Text(label("Retry", "फिर कोशिश करें")) }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SageGreen)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(label("My Household", "मेरा परिवार"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ForestGreen)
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
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                        ) { Text(label("Save Household", "परिवार सहेजें")) }
                    }
                }
                if (!dialogOpen) {
                    SaveFeedback(save, hindi)
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // The Room-backed list is authoritative, not a stale navigation count.
                        Text(label("Family Members", "परिवार के सदस्य") + " (${state.members.size})",
                            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ForestGreen)
                        if (state.members.isEmpty()) {
                            Text(label("No family members added yet.", "अभी कोई सदस्य नहीं जोड़ा गया है।"), color = Color.Gray)
                        }
                        state.members.forEach { member ->
                            key(member.id) {
                                Card(colors = CardDefaults.cardColors(containerColor = SageGreen)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(member.name, fontWeight = FontWeight.Bold, color = ForestGreen)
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
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                        ) { Text(label("+ Add Family Member", "+ सदस्य जोड़ें")) }
                        if (state.household == null) {
                            Text(label("Save your household before adding members.", "सदस्य जोड़ने से पहले परिवार का विवरण सहेजें।"),
                                color = Color.Gray, fontSize = 13.sp)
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
        val member = state.members.firstOrNull { it.id == id }
        AlertDialog(
            onDismissRequest = { if (!save.isSaving) { removingId = null; viewModel.clearFeedback() } },
            title = { Text(label("Remove family member?", "सदस्य हटाएँ?")) },
            text = {
                Column {
                    Text(label("Remove this member from the local household?", "क्या इस सदस्य को परिवार से हटाना है?"))
                    member?.let { Text(it.name, fontWeight = FontWeight.Bold) }
                    SaveFeedback(save, hindi)
                }
            },
            confirmButton = {
                TextButton(enabled = !save.isSaving, onClick = { viewModel.deleteFamilyMember(id) { removingId = null } }) {
                    Text(label("Remove", "हटाएँ"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(enabled = !save.isSaving, onClick = { removingId = null; viewModel.clearFeedback() }) {
                    Text(label("Cancel", "रद्द करें"))
                }
            }
        )
    }
}

@Composable
private fun HouseholdField(label: String, value: String, enabled: Boolean,
                           keyboardType: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

@Composable
private fun SaveFeedback(save: HouseholdSaveState, hindi: Boolean) {
    if (save.isSaving) Text(if (hindi) "सहेजा जा रहा है…" else "Saving…")
    save.error?.let {
        val translated = when (it) {
            "Please enter the household name and location." -> "परिवार का नाम और स्थान भरें।"
            "Please enter the member name and relationship." -> "सदस्य का नाम और रिश्ता भरें।"
            "Enter a whole-number age from 0 to 130, or leave it blank." -> "0 से 130 के बीच पूरी उम्र भरें या खाली छोड़ें।"
            "Enter a valid non-negative annual income, or leave it blank." -> "शून्य या उससे अधिक वार्षिक आय भरें या खाली छोड़ें।"
            "Please save your household before adding members." -> "पहले परिवार का विवरण सहेजें।"
            "This family member is no longer available." -> "यह सदस्य अब उपलब्ध नहीं है।"
            else -> "जानकारी सहेजी नहीं जा सकी। फिर कोशिश करें।"
        }
        Text(if (hindi) translated else it, color = MaterialTheme.colorScheme.error)
    }
    save.notice?.let {
        val translated = when (it) {
            "Household saved." -> "परिवार सहेजा गया।"
            "Family member saved." -> "सदस्य सहेजा गया।"
            "Family member removed." -> "सदस्य हटा दिया गया।"
            else -> "जानकारी सहेजी गई।"
        }
        Text(if (hindi) translated else it, color = ForestGreen)
    }
}
