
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

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)
private val SageGreen = Color(0xFFE8F0D9)

internal enum class ProfileAction {
    LANGUAGE,
    SUPPORT,
    PRIVACY,
    ABOUT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    onHouseholdClick: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel(),
    guestMode: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()
    val hindi = uiState.language.equals("Hindi", true)
    fun t(en: String, hi: String) = if (hindi) hi else en

    val showEditDialogState = remember { mutableStateOf(false) }
    var showEditDialog by showEditDialogState
    val nameState = remember { mutableStateOf("") }
    var name by nameState
    val mobileState = remember { mutableStateOf("") }
    var mobile by mobileState
    val addressState = remember { mutableStateOf("") }
    var address by addressState
    val activeActionState = remember { mutableStateOf<ProfileAction?>(null) }
    var activeAction by activeActionState
    val settingsErrorState = remember { mutableStateOf(false) }
    var settingsError by settingsErrorState
    var showLogoutConfirmation by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WarmIvory,
        topBar = {
            TopAppBar(
                title = { Text(t("My Profile", "मेरी प्रोफ़ाइल"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(t("← Back", "← वापस"), color = ForestGreen)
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
                        uiState.name.ifBlank { t("Your Name", "आपका नाम") },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ForestGreen
                    )
                    Text(
                        uiState.mobileNumber.takeIf { it.isNotBlank() }?.let { "$it " + t("(unverified)", "(असत्यापित)") } ?: t("Phone number not added", "मोबाइल नंबर नहीं जोड़ा गया"),
                        color = Color.DarkGray,
                        fontSize = 14.sp
                    )
                    if (guestMode) {
                        Spacer(Modifier.height(8.dp))
                        Text(t("Guest mode", "अतिथि मोड"), color = ForestGreen, fontSize = 14.sp)
                    }
                    TextButton(onClick = {
                        name = uiState.name
                        mobile = uiState.mobileNumber
                        address = uiState.address
                        showEditDialog = true
                    }) {
                        Text(t("Edit Profile", "प्रोफ़ाइल बदलें"), color = ForestGreen)
                    }
                }
            }

            ProfileSectionTitle(t("Personal Information", "व्यक्तिगत जानकारी"))
            ProfileCard {
                ProfileRow(t("Name", "नाम"), uiState.name, hindi)
                ProfileDivider()
                ProfileRow(t("Mobile Number (unverified)", "मोबाइल नंबर (असत्यापित)"), uiState.mobileNumber, hindi)
                ProfileDivider()
                ProfileRow(t("Address", "पता"), uiState.address, hindi)
            }

            ProfileSectionTitle(t("My Household", "मेरा परिवार"))
            ProfileCard(onClick = onHouseholdClick) {
                Text(
                    t("Household Details", "परिवार का विवरण"),
                    color = ForestGreen,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    t("View family members and household information", "परिवार के सदस्यों और घर की जानकारी देखें"),
                    color = Color.DarkGray,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(t("View details  →", "विवरण देखें  →"), color = ForestGreen)
            }

            ProfileSectionTitle(t("Preferences & Support", "सेटिंग्स और सहायता"))
            ProfileCard {
                val options = listOf(
                    ProfileAction.LANGUAGE to t("Language Preferences", "भाषा चुनें"),
                    ProfileAction.SUPPORT to t("Help & Support", "सहायता"),
                    ProfileAction.PRIVACY to t("Privacy & Security", "गोपनीयता और सुरक्षा"),
                    ProfileAction.ABOUT to t("About JanSahayak", "जनसहायक के बारे में")
                )
                options.forEachIndexed { index, (action, label) ->
                    ProfileOption(label) {
                        settingsError = false
                        activeAction = action
                    }
                    if (index < options.lastIndex) ProfileDivider()
                }
            }
            if (!guestMode) {
                OutlinedButton(
                    onClick = { showLogoutConfirmation = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(t("Logout", "लॉग आउट")) }
            }
        }
    }

    if (!guestMode && showLogoutConfirmation) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmation = false },
            title = { Text(t("Logout?", "लॉग आउट करें?")) },
            text = { Text(t(
                "You will need to verify your phone again. Local profile, household and saved schemes will be deleted from this device.",
                "दोबारा फोन सत्यापन करना होगा। इस डिवाइस की प्रोफ़ाइल, परिवार और सहेजी योजनाओं का डेटा मिट जाएगा।"
            )) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirmation = false
                    onLogout()
                }) { Text(t("Logout", "लॉग आउट")) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmation = false }) {
                    Text(t("Cancel", "रद्द करें"))
                }
            }
        )
    }

    ProfileDialogs(
        viewModel = viewModel,
        uiState = uiState,
        hindi = hindi,
        showEditDialogState = showEditDialogState,
        nameState = nameState,
        mobileState = mobileState,
        addressState = addressState,
        activeActionState = activeActionState,
        settingsErrorState = settingsErrorState
    )
}
