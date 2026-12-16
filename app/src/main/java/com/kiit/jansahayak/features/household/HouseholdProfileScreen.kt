
package com.kiit.jansahayak.features.household

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)
private val WarmIvory = Color(0xFFF7EBDD)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseholdProfileScreen(
    name: String,
    location: String,
    members: Int,
    onBackClick: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var memberName by remember { mutableStateOf("") }
    var memberRelation by remember { mutableStateOf("") }

    val hasHousehold = name.isNotBlank() ||
            location.isNotBlank() || members > 0

    Scaffold(
        containerColor = WarmIvory,
        topBar = {
            TopAppBar(
                title = {
                    Text("Household Details", fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    TextButton(onClick = onBackClick) {
                        Text("← Back", color = ForestGreen)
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SageGreen
                )
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        "My Household",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    )

                    Spacer(Modifier.height(12.dp))

                    if (hasHousehold) {
                        Text(
                            name.ifBlank { "Household name not added" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ForestGreen
                        )
                        Text(
                            location.ifBlank { "Location not added" },
                            color = Color.DarkGray
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("$members Family Members")
                    } else {
                        Text(
                            "No household information available yet.",
                            color = Color.DarkGray
                        )
                        Text(
                            "Your household details will appear here " +
                                    "when they are added."
                        )
                    }
                }
            }

            Text(
                "Family Members",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = ForestGreen
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "No family members to display",
                        fontWeight = FontWeight.SemiBold,
                        color = ForestGreen
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Family member profiles will appear here " +
                                "when available.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }

            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestGreen
                )
            ) {
                Text("＋ Add Family Member")
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Family Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it },
                        label = { Text("Member Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = memberRelation,
                        onValueChange = { memberRelation = it },
                        label = { Text("Relationship") },
                        singleLine = true
                    )
                    Text(
                        "This is a UI preview. Details are not saved yet.",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    memberName = ""
                    memberRelation = ""
                }) {
                    Text("Done", color = ForestGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
