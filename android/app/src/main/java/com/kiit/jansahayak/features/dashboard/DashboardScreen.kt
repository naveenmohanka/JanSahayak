package com.kiit.jansahayak.features.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.model.Household
import com.kiit.jansahayak.features.dashboard.components.HouseholdCard
import com.kiit.jansahayak.features.dashboard.components.StatCard
import com.kiit.jansahayak.features.dashboard.viewmodel.DashboardUiState
import com.kiit.jansahayak.features.dashboard.viewmodel.DashboardViewModel
import com.kiit.jansahayak.features.home.components.HomeBottomNavigation

private val PrimaryGreen = Color(0xFF167D52)
private val BackgroundColor = Color(0xFFF7F9F7)

@Composable
fun DashboardScreen(
    selectedLanguage: String,
    onNavigate: (String) -> Unit,
    onManageHousehold: () -> Unit,
    viewModel: DashboardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DashboardContent(
        state = state,
        selectedLanguage = selectedLanguage,
        onNavigate = onNavigate,
        onManageHousehold = onManageHousehold,
        onRetry = viewModel::retry
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardContent(
    state: DashboardUiState,
    selectedLanguage: String,
    onNavigate: (String) -> Unit,
    onManageHousehold: () -> Unit,
    onRetry: () -> Unit
) {
    Scaffold(
        containerColor = BackgroundColor,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("JanSahayak", fontWeight = FontWeight.Bold,
                            fontSize = 21.sp, color = PrimaryGreen)
                        Text("Mitra Dashboard", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            HomeBottomNavigation(
                selectedLanguage = selectedLanguage,
                selectedRoute = "dashboard",
                onNavigate = onNavigate
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column {
                    Text("Welcome, Mitra!", fontSize = 25.sp,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Let's help families discover their benefits.",
                        color = Color.Gray, fontSize = 14.sp)
                }
            }

            when (state) {
                DashboardUiState.Loading -> item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryGreen)
                    }
                }
                is DashboardUiState.Error -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onRetry) { Text("Retry") }
                    }
                }
                is DashboardUiState.Content -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard(
                                title = "Households",
                                value = if (state.household == null) "0" else "1",
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Family Members",
                                value = state.familyMemberCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Household Management", fontSize = 19.sp,
                                fontWeight = FontWeight.Bold)
                            val household = state.household
                            if (household == null) {
                                Text("No household has been saved yet.",
                                    color = Color.Gray, fontSize = 14.sp)
                                Button(onClick = onManageHousehold) {
                                    Text("Set up household")
                                }
                            } else {
                                HouseholdCard(
                                    household = Household(
                                        name = household.name,
                                        members = state.familyMemberCount,
                                        location = household.location
                                    ),
                                    onClick = onManageHousehold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "JanSahayak Dashboard")
@Composable
private fun DashboardPreview() {
    MaterialTheme {
        Surface(color = BackgroundColor) {
            DashboardContent(
                state = DashboardUiState.Content(null, 0),
                selectedLanguage = "English",
                onNavigate = {},
                onManageHousehold = {},
                onRetry = {}
            )
        }
    }
}
