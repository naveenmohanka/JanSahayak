
package com.kiit.jansahayak.features.household

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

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
    viewModel: HouseholdViewModel = viewModel()
) {
    val household by viewModel.household.collectAsState()
    val familyMembers by viewModel.familyMembers.collectAsState()

    var householdName by remember { mutableStateOf("") }
    var householdLocation by remember { mutableStateOf("") }
    var memberName by remember { mutableStateOf("") }
    var memberRelation by remember { mutableStateOf("") }

    var showAddDialog by remember { mutableStateOf(false) }
    var householdFieldsInitialized by remember {
        mutableStateOf(false)
    }

    var isSavingMember by remember { mutableStateOf(false) }
    var memberError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(household) {
        if (!householdFieldsInitialized && household != null) {
            householdName = household!!.name
            householdLocation = household!!.location
            householdFieldsInitialized = true
        }
    }

    Scaffold(
        containerColor = WarmIvory,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Household Details",
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBackClick) {
                        Text(
                            "← Back",
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WarmIvory
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SageGreen
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "My Household",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    )

                    OutlinedTextField(
                        value = householdName,
                        onValueChange = { householdName = it },
                        label = { Text("Household Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = householdLocation,
                        onValueChange = { householdLocation = it },
                        label = { Text("Location") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            viewModel.saveHousehold(
                                householdName,
                                householdLocation
                            )
                        },
                        enabled = householdName.isNotBlank() &&
                                householdLocation.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen
                        )
                    ) {
                        Text("Save Household")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Family Members (${familyMembers.size})",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    )

                    if (familyMembers.isEmpty()) {
                        Text(
                            "No family members added yet.",
                            color = Color.Gray
                        )
                    } else {
                        familyMembers.forEach { member ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = SageGreen
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement =
                                        Arrangement.SpaceBetween,
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            member.name,
                                            fontWeight = FontWeight.Bold,
                                            color = ForestGreen
                                        )
                                        Text(member.relationship)
                                    }

                                    TextButton(
                                        onClick = {
                                            viewModel.deleteFamilyMember(
                                                member.id
                                            )
                                        }
                                    ) {
                                        Text(
                                            "Remove",
                                            color = Color.Red
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            memberError = null
                            showAddDialog = true
                        },
                        enabled = household != null,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen
                        )
                    ) {
                        Text("+ Add Family Member")
                    }

                    if (household == null) {
                        Text(
                            "Save your household details before adding family members.",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSavingMember) {
                    showAddDialog = false
                    memberError = null
                }
            },
            title = {
                Text("Add Family Member")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = memberName,
                        onValueChange = {
                            memberName = it
                            memberError = null
                        },
                        label = { Text("Member Name") },
                        singleLine = true,
                        enabled = !isSavingMember
                    )

                    OutlinedTextField(
                        value = memberRelation,
                        onValueChange = {
                            memberRelation = it
                            memberError = null
                        },
                        label = { Text("Relationship") },
                        singleLine = true,
                        enabled = !isSavingMember
                    )

                    memberError?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = memberName.isNotBlank() &&
                            memberRelation.isNotBlank() &&
                            !isSavingMember,
                    onClick = {
                        isSavingMember = true
                        memberError = null

                        viewModel.addFamilyMember(
                            memberName,
                            memberRelation
                        ) { result ->
                            isSavingMember = false

                            result.onSuccess {
                                memberName = ""
                                memberRelation = ""
                                showAddDialog = false
                            }.onFailure { error ->
                                memberError = error.message
                                    ?: "Unable to save family member."
                            }
                        }
                    }
                ) {
                    if (isSavingMember) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Save", color = ForestGreen)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingMember,
                    onClick = {
                        showAddDialog = false
                        memberError = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
