
package com.kiit.jansahayak.features.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.features.dashboard.components.HouseholdCard
import com.kiit.jansahayak.features.dashboard.components.StatCard
import com.kiit.jansahayak.features.dashboard.viewmodel.DashboardViewModel

private val PrimaryGreen = Color(0xFF167D52)
private val BackgroundColor = Color(0xFFF7F9F7)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel = viewModel(),
    onHouseholdClick: (String, String, Int) -> Unit = { _, _, _ -> }
) {

    val households by dashboardViewModel.households.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var householdName by remember { mutableStateOf("") }
    var householdLocation by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "JanSahayak",
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            color = PrimaryGreen
                        )

                        Text(
                            text = "Mitra Dashboard",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = PrimaryGreen,
                contentColor = Color.White
            ) {
                Text("+", fontSize = 28.sp)
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            item {
                Column {
                    Text(
                        text = "Namaste, Mitra! 👋",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "Let's help families discover their benefits.",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Households",
                        value = households.size.toString(),
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        title = "Total Members",
                        value = households.sumOf { it.members }.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Column {
                    Text(
                        text = "Your Households",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Manage the families you are helping.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }

            if (households.isEmpty()) {
                item {
                    Text(
                        text = "No households added yet.",
                        color = Color.Gray
                    )
                }
            }

            items(households) { household ->

                HouseholdCard(
                    household = household,
                    onClick = {
                        onHouseholdClick(
                            household.name,
                            household.location,
                            household.members
                        )
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(65.dp))
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text("Add New Household")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = householdName,
                        onValueChange = { householdName = it },
                        label = { Text("Household Name") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = householdLocation,
                        onValueChange = { householdLocation = it },
                        label = { Text("Village / District") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (
                            householdName.isNotBlank() &&
                            householdLocation.isNotBlank()
                        ) {
                            dashboardViewModel.addHousehold(
                                householdName,
                                householdLocation
                            )

                            householdName = ""
                            householdLocation = ""
                            showDialog = false
                        }
                    }
                ) {
                    Text(
                        text = "Add Household",
                        color = PrimaryGreen
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    name = "JanSahayak Dashboard"
)
@Composable
fun DashboardPreview() {
    MaterialTheme {
        Surface(
            color = BackgroundColor
        ) {
            DashboardScreen(
                onHouseholdClick = { _, _, _ -> }
            )
        }
    }
}

