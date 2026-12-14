
package com.kiit.jansahayak.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)
private val SageGreen = Color(0xFFE8F0D9)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    Scaffold(
        containerColor = WarmIvory,
        topBar = {
            TopAppBar(
                title = {
                    Text("My Profile", fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Profile Header
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = SageGreen
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ForestGreen,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "U",
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "User Name",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    )
                    Text(
                        "Phone number",
                        color = Color.DarkGray,
                        fontSize = 14.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            "Profile",
                            color = ForestGreen,
                            modifier = Modifier.padding(
                                horizontal = 18.dp,
                                vertical = 6.dp
                            ),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Personal Information
            ProfileSectionTitle("Personal Information")

            ProfileCard {
                ProfileRow("Name", "User Name")
                ProfileDivider()
                ProfileRow("Mobile Number", "Phone number")
                ProfileDivider()
                ProfileRow("Address", "Add your address")
            }

            // Household
            ProfileSectionTitle("My Household")

            ProfileCard {
                ProfileRow(
                    "Household Details",
                    "View family members and household information"
                )
            }

            // Preferences and Support
            ProfileSectionTitle("Preferences & Support")

            ProfileCard {
                val options = listOf(
                    "Language Preferences",
                    "Notifications",
                    "Help & Support",
                    "Privacy & Security",
                    "About JanSahayak"
                )

                options.forEachIndexed { index, item ->
                    ProfileOption(item)
                    if (index != options.lastIndex) {
                        ProfileDivider()
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ProfileSectionTitle(title: String) {
    Text(
        title,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = ForestGreen
    )
}

@Composable
private fun ProfileCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            label,
            color = ForestGreen,
            fontWeight = FontWeight.SemiBold
        )
        Text(value, color = Color.DarkGray, fontSize = 14.sp)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ProfileOption(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = ForestGreen,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.weight(1f))
        Text("›", color = ForestGreen, fontSize = 24.sp)
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(
        color = Color(0xFFE8E8E8),
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 10.dp)
    )
}
