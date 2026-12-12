
package com.kiit.jansahayak.features.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.features.dashboard.viewmodel.DashboardViewModel

private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)
private val WarmIvory = Color(0xFFF7EBDD)
private val Terracotta = Color(0xFFE78B62)
private val DarkCharcoal = Color(0xFF252B27)
private val SoftWhite = Color(0xFFFFFFFF)
private val MutedText = Color(0xFF68736C)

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

    val totalMembers = households.sumOf { it.members }

    Scaffold(
        containerColor = WarmIvory,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = ForestGreen,
                contentColor = SoftWhite
            ) {
                Text("+", fontSize = 28.sp)
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 16.dp,
                bottom = 90.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // Brand Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ForestGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🏡", fontSize = 24.sp)
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                "JanSahayak",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = ForestGreen
                            )
                            Text(
                                "Mitra Companion",
                                fontSize = 12.sp,
                                color = MutedText
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = SageGreen
                    ) {
                        Text(
                            "● Offline Ready",
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 8.dp
                            ),
                            color = ForestGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Welcome Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SoftWhite
                    ),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "Namaste, Mitra! 👋",
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkCharcoal
                        )

                        Text(
                            "Let's make government benefits accessible to every family.",
                            fontSize = 14.sp,
                            color = MutedText,
                            lineHeight = 21.sp
                        )

                        // Temporary illustration area
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(135.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            SageGreen,
                                            Color(0xFFFBE5D9)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("🌾  🏡  🌳", fontSize = 42.sp)
                                Text(
                                    "Building stronger communities together",
                                    fontSize = 12.sp,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Statistics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DashboardStat(
                                title = "Households",
                                value = households.size.toString(),
                                background = SageGreen,
                                modifier = Modifier.weight(1f)
                            )

                            DashboardStat(
                                title = "Members",
                                value = totalMembers.toString(),
                                background = WarmIvory,
                                modifier = Modifier.weight(1f)
                            )

                            DashboardStat(
                                title = "Schemes Found",
                                value = "9",
                                background = Color(0xFFFBE5D9),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = { showDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestGreen
                            )
                        ) {
                            Text(
                                "+  Add New Household",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Household Section Heading
            item {
                Column {
                    Text(
                        "Your Households",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkCharcoal
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        "Tap a family to view members and scheme readiness.",
                        fontSize = 13.sp,
                        color = MutedText
                    )
                }
            }

            // Empty State
            if (households.isEmpty()) {
                item {
                    Text(
                        "No households added yet. Add your first household!",
                        color = MutedText,
                        fontSize = 14.sp
                    )
                }
            }

            // Household Cards
            items(households) { household ->

                HouseholdDashboardCard(
                    name = household.name,
                    location = household.location,
                    members = household.members,
                    onClick = {
                        onHouseholdClick(
                            household.name,
                            household.location,
                            household.members
                        )
                    }
                )
            }
        }
    }

    // Add Household Dialog
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    "Add New Household",
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold
                )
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
                    Text("Add Household", color = ForestGreen)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false }
                ) {
                    Text("Cancel")
                }
            },
            containerColor = SoftWhite
        )
    }
}

@Composable
private fun DashboardStat(
    title: String,
    value: String,
    background: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            title,
            fontSize = 11.sp,
            color = DarkCharcoal,
            lineHeight = 14.sp
        )

        Text(
            value,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = ForestGreen
        )
    }
}

@Composable
private fun HouseholdDashboardCard(
    name: String,
    location: String,
    members: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = SoftWhite
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SageGreen),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    name.take(1).uppercase(),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = ForestGreen
                )
            }

            Spacer(modifier = Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkCharcoal
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    "$location  ·  $members members",
                    fontSize = 12.sp,
                    color = MutedText
                )
            }

            Text(
                "›",
                fontSize = 29.sp,
                color = ForestGreen
            )
        }
    }
}
