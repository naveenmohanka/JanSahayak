
package com.kiit.jansahayak.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.kiit.jansahayak.BuildConfig

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)
private val SageGreen = Color(0xFFE8F0D9)

private enum class ProfileAction {
    LANGUAGE,
    NOTIFICATIONS,
    SUPPORT,
    PRIVACY,
    ABOUT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onHouseholdClick: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var showEditDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var activeAction by remember { mutableStateOf<ProfileAction?>(null) }

    Scaffold(
        containerColor = WarmIvory,
        topBar = {
            TopAppBar(
                title = { Text("My Profile", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(SageGreen),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ForestGreen,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                uiState.name.firstOrNull()?.uppercase()
                                    ?: "U",
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        uiState.name.ifBlank { "Your Name" },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    )
                    Text(
                        uiState.mobileNumber.takeIf { it.isNotBlank() }?.let { "$it (unverified)" } ?: "Phone number not added",
                        color = Color.DarkGray,
                        fontSize = 14.sp
                    )
                    TextButton(onClick = {
                        name = uiState.name
                        mobile = uiState.mobileNumber
                        address = uiState.address
                        showEditDialog = true
                    }) {
                        Text("Edit Profile", color = ForestGreen)
                    }
                }
            }

            ProfileSectionTitle("Personal Information")
            ProfileCard {
                ProfileRow("Name", uiState.name)
                ProfileDivider()
                ProfileRow("Mobile Number (unverified)", uiState.mobileNumber)
                ProfileDivider()
                ProfileRow("Address", uiState.address)
            }

            ProfileSectionTitle("My Household")
            ProfileCard(onClick = onHouseholdClick) {
                Text(
                    "Household Details",
                    color = ForestGreen,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "View family members and household information",
                    color = Color.DarkGray,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(8.dp))
                Text("View details  →", color = ForestGreen)
            }

            ProfileSectionTitle("Preferences & Support")
            ProfileCard {
                listOf(
                    "Language Preferences",
                    "Notifications",
                    "Help & Support",
                    "Privacy & Security",
                    "About JanSahayak"
                ).forEachIndexed { index, item ->
                    ProfileOption(item) {
                        activeAction = when (item) {
                            "Language Preferences" -> ProfileAction.LANGUAGE
                            "Notifications" -> ProfileAction.NOTIFICATIONS
                            "Help & Support" -> ProfileAction.SUPPORT
                            "Privacy & Security" -> ProfileAction.PRIVACY
                            else -> ProfileAction.ABOUT
                        }
                    }
                    if (index != 4) ProfileDivider()
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text("Mobile Number (optional, unverified)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateProfile(name, mobile, address)
                    showEditDialog = false
                }) {
                    Text("Save", color = ForestGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEditDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (activeAction == ProfileAction.LANGUAGE) {
        AlertDialog(
            onDismissRequest = { activeAction = null },
            title = { Text("Language Preferences") },
            text = {
                Column {
                    listOf("English", "Hindi").forEach { language ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateLanguage(language)
                                    activeAction = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.language == language,
                                onClick = {
                                    viewModel.updateLanguage(language)
                                    activeAction = null
                                }
                            )
                            Text(language, color = ForestGreen)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeAction = null }) {
                    Text("Done", color = ForestGreen)
                }
            }
        )
    } else {
        val information = when (activeAction) {
            ProfileAction.NOTIFICATIONS -> "Notifications are not available in this build. This feature is coming soon."
            ProfileAction.SUPPORT -> "Support contact details are not configured in this build. Help & Support is coming soon."
            ProfileAction.PRIVACY -> "Profile, household, and saved-scheme data are stored on this device. Eligibility requests and Mitra messages are sent to the configured JanSahayak service when you use those features. A formal privacy policy and in-app data controls are not available in this build."
            ProfileAction.ABOUT -> "JanSahayak helps people discover government schemes and understand eligibility. Version ${BuildConfig.VERSION_NAME}."
            else -> null
        }

        information?.let { message ->
            AlertDialog(
                onDismissRequest = { activeAction = null },
                title = {
                    Text(
                        when (activeAction) {
                            ProfileAction.NOTIFICATIONS -> "Notifications"
                            ProfileAction.SUPPORT -> "Help & Support"
                            ProfileAction.PRIVACY -> "Privacy & Security"
                            else -> "About JanSahayak"
                        }
                    )
                },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { activeAction = null }) {
                        Text("Close", color = ForestGreen)
                    }
                }
            )
        }
    }
}

@Composable
private fun ProfileSectionTitle(title: String) {
    Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold,
        color = ForestGreen)
}

@Composable
private fun ProfileCard(
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() }
            else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = ForestGreen, fontWeight = FontWeight.SemiBold)
        Text(
            value.ifBlank { "Not added yet" },
            color = Color.DarkGray,
            fontSize = 14.sp
        )
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ProfileOption(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = ForestGreen, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        Text("›", color = ForestGreen, fontSize = 24.sp)
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(
        color = Color(0xFFE8E8E8),
        modifier = Modifier.padding(vertical = 10.dp)
    )
}
