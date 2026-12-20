
package com.kiit.jansahayak.features.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.kiit.jansahayak.features.dashboard.components.StatCard

private val PrimaryGreen = Color(0xFF167D52)
private val BackgroundColor = Color(0xFFF7F9F7)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen() {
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
                        text = "Welcome, Mitra!",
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
                        value = "0",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Total Members",
                        value = "0",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Column {
                    Text(
                        text = "Household Management",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Manage household details from your Profile.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }

            item {
                Text(
                    text = "This dashboard is currently a preview.",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }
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
        Surface(color = BackgroundColor) {
            DashboardScreen()
        }
    }
}
