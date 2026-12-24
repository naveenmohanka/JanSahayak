
package com.kiit.jansahayak.features.profile

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.ui.platform.LocalContext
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
    val hindi = uiState.language.equals("Hindi", true)
    val context = LocalContext.current
    fun t(en: String, hi: String) = if (hindi) hi else en

    var showEditDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var activeAction by remember { mutableStateOf<ProfileAction?>(null) }
    var settingsError by remember { mutableStateOf(false) }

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
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(t("Edit Profile", "प्रोफ़ाइल बदलें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(t("Full Name", "पूरा नाम")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text(t("Mobile Number (optional, unverified)", "मोबाइल नंबर (वैकल्पिक, असत्यापित)")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(t("Address", "पता")) }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateProfile(name, mobile, address)
                    showEditDialog = false
                }) {
                    Text(t("Save", "सहेजें"), color = ForestGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEditDialog = false
                }) {
                    Text(t("Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (activeAction == ProfileAction.LANGUAGE) {
        AlertDialog(
            onDismissRequest = { activeAction = null },
            title = { Text(t("Language Preferences", "भाषा चुनें")) },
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
                            Text(if (language == "Hindi") "हिन्दी" else "English", color = ForestGreen)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeAction = null }) {
                    Text(t("Done", "हो गया"), color = ForestGreen)
                }
            }
        )
    } else {
        val information = when (activeAction) {
            ProfileAction.SUPPORT -> t(
                "Open a scheme's official information and documents from its details screen. Eligibility is guidance, not government approval. For an application, contact the authority listed on the official scheme portal. JanSahayak does not currently provide a dedicated support contact.",
                "योजना का विवरण खोलकर आधिकारिक जानकारी और दस्तावेज़ देखें। पात्रता केवल मार्गदर्शन है, सरकारी मंज़ूरी नहीं। आवेदन के लिए आधिकारिक योजना पोर्टल पर दिए विभाग से संपर्क करें। जनसहायक का अलग सहायता संपर्क अभी उपलब्ध नहीं है।"
            )
            ProfileAction.PRIVACY -> t(
                "Profile, household, saved farmer answers and saved schemes are stored on this device. Eligibility inputs and Mitra messages are sent to the JanSahayak service when used; Mitra uses Google Gemini to generate replies. When you use voice, Android speech services may process audio or reply text. Do not enter Aadhaar numbers, bank details, passwords or OTPs in chat. Android settings let you manage microphone permission or clear local app storage. Clearing storage deletes local data and restarts onboarding; it does not delete any information previously sent to a service. A formal privacy policy is not yet available.",
                "प्रोफ़ाइल, परिवार, किसान के सहेजे गए जवाब और योजनाएँ इस डिवाइस में रहती हैं। पात्रता की जानकारी और मित्र चैट उपयोग करने पर जनसहायक सेवा को भेजी जाती हैं; मित्र जवाब बनाने के लिए Google Gemini इस्तेमाल करता है। आवाज़ का उपयोग करने पर Android की वाणी सेवाएँ ऑडियो या जवाब का पाठ प्रोसेस कर सकती हैं। चैट में आधार नंबर, बैंक विवरण, पासवर्ड या OTP न डालें। Android सेटिंग्स से माइक्रोफ़ोन अनुमति बदलें या स्थानीय ऐप डेटा मिटाएँ। डेटा मिटाने से स्थानीय जानकारी हटेगी और शुरुआती सेटअप फिर करना होगा; पहले सेवा को भेजी गई जानकारी नहीं मिटेगी। औपचारिक गोपनीयता नीति अभी उपलब्ध नहीं है।"
            )
            ProfileAction.ABOUT -> t(
                "JanSahayak helps people discover government schemes and understand eligibility. It is not a government approval service. Version ${BuildConfig.VERSION_NAME}.",
                "जनसहायक सरकारी योजनाएँ खोजने और पात्रता समझने में मदद करता है। यह सरकारी मंज़ूरी देने वाली सेवा नहीं है। संस्करण ${BuildConfig.VERSION_NAME}।"
            )
            else -> null
        }

        information?.let { message ->
            AlertDialog(
                onDismissRequest = { activeAction = null },
                title = {
                    Text(
                        when (activeAction) {
                            ProfileAction.SUPPORT -> t("Help & Support", "सहायता")
                            ProfileAction.PRIVACY -> t("Privacy & Security", "गोपनीयता और सुरक्षा")
                            else -> t("About JanSahayak", "जनसहायक के बारे में")
                        }
                    )
                },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(message)
                        if (settingsError) Text(
                            t("Settings could not be opened. Open Android Settings → Apps → JanSahayak.", "सेटिंग्स नहीं खुलीं। Android सेटिंग्स → ऐप्स → जनसहायक खोलें।"),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                confirmButton = {
                    if (activeAction == ProfileAction.PRIVACY) {
                        TextButton(onClick = {
                            try {
                                context.startActivity(appDetailsSettingsIntent(context.packageName))
                                activeAction = null
                            } catch (_: ActivityNotFoundException) {
                                settingsError = true
                            } catch (_: SecurityException) {
                                settingsError = true
                            }
                        }) { Text(t("Open app settings", "ऐप सेटिंग्स खोलें"), color = ForestGreen) }
                    } else {
                        TextButton(onClick = { activeAction = null }) {
                            Text(t("Close", "बंद करें"), color = ForestGreen)
                        }
                    }
                },
                dismissButton = {
                    if (activeAction == ProfileAction.PRIVACY) {
                        TextButton(onClick = { activeAction = null }) { Text(t("Close", "बंद करें")) }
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
private fun ProfileRow(label: String, value: String, hindi: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = ForestGreen, fontWeight = FontWeight.SemiBold)
        Text(
            value.ifBlank { if (hindi) "अभी नहीं जोड़ा गया" else "Not added yet" },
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

/** Open Android's user-controlled permissions and storage page, never erase automatically. */
internal fun appDetailsSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
