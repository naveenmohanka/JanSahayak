package com.kiit.jansahayak.features.profile

import android.content.ActivityNotFoundException
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.kiit.jansahayak.features.schemes.DetailNotice
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import com.kiit.jansahayak.ui.theme.*
import com.kiit.jansahayak.BuildConfig



@Composable
internal fun ProfileDialogs(
    viewModel: ProfileViewModel,
    uiState: ProfileUiState,
    hindi: Boolean,
    showEditDialogState: MutableState<Boolean>,
    nameState: MutableState<String>,
    mobileState: MutableState<String>,
    addressState: MutableState<String>,
    activeActionState: MutableState<ProfileAction?>,
    settingsErrorState: MutableState<Boolean>
) {
    val context = LocalContext.current
    fun t(en: String, hi: String) = if (hindi) hi else en
    var showEditDialog by showEditDialogState
    var name by nameState
    var mobile by mobileState
    var address by addressState
    var activeAction by activeActionState
    var settingsError by settingsErrorState
    if (showEditDialog) {
        AlertDialog(
            containerColor = Color.White, titleContentColor = CivicDeep, textContentColor = CivicInk,
            shape = RoundedCornerShape(24.dp),
            onDismissRequest = { if (!uiState.isSaving) showEditDialog = false },
            title = { Text(t("Edit Profile", "प्रोफ़ाइल बदलें")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(t("Full Name", "पूरा नाम")) },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), enabled = !uiState.isSaving,
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text(t("Mobile Number (optional, unverified)", "मोबाइल नंबर (वैकल्पिक, असत्यापित)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), enabled = !uiState.isSaving,
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(t("Address", "पता")) },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), enabled = !uiState.isSaving
                    )
                    if (uiState.saveFailed) DetailNotice(t("Could not save profile. Please try again.",
                        "प्रोफ़ाइल सहेजी नहीं गई। फिर प्रयास करें।"), negative = true)
                }
            },
            confirmButton = {
                TextButton(enabled = !uiState.isSaving, onClick = {
                    viewModel.updateProfile(name, mobile, address) { showEditDialog = false }
                }) {
                    if (uiState.isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(t("Save", "सहेजें"), color = CivicGreen)
                }
            },
            dismissButton = {
                TextButton(enabled = !uiState.isSaving, onClick = {
                    showEditDialog = false
                }) {
                    Text(t("Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (activeAction == ProfileAction.LANGUAGE) {
        AlertDialog(
            containerColor = Color.White, titleContentColor = CivicDeep, textContentColor = CivicInk,
            shape = RoundedCornerShape(24.dp),
            onDismissRequest = { if (!uiState.isSaving) activeAction = null },
            title = { Text(t("Language Preferences", "भाषा चुनें")) },
            text = {
                Column(Modifier.selectableGroup()) {
                    listOf("English", "Hindi").forEach { language ->
                        val selected = if (language == "Hindi") hindi else !hindi
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(selected = selected, enabled = !uiState.isSaving,
                                    role = Role.RadioButton,
                                    onClick = { viewModel.updateLanguage(language) { activeAction = null } })
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(selected = selected, onClick = null, enabled = !uiState.isSaving)
                            Text(if (language == "Hindi") "हिन्दी" else "English", color = CivicGreen)
                        }
                    }
                    if (uiState.isSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (uiState.saveFailed) DetailNotice(t("Could not save language. Please try again.",
                        "भाषा सहेजी नहीं गई। फिर प्रयास करें।"), negative = true)
                }
            },
            confirmButton = {
                TextButton(enabled = !uiState.isSaving, onClick = { activeAction = null }) {
                    Text(t("Done", "हो गया"), color = CivicGreen)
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
                "Profile, household, saved farmer answers and saved schemes are stored on this device. Eligibility inputs and Mitra messages are sent to the JanSahayak service when used; Mitra uses Google Gemini to generate replies. When you use voice, Android speech services may process audio or reply text. Do not enter Aadhaar numbers, bank details, passwords or OTPs in chat. Android settings let you manage microphone permission or clear local app storage. Clearing storage deletes local app data and resets preferences; it does not delete any information previously sent to a service. A formal privacy policy is not yet available.",
                "प्रोफ़ाइल, परिवार, किसान के सहेजे गए जवाब और योजनाएँ इस डिवाइस में रहती हैं। पात्रता की जानकारी और मित्र चैट उपयोग करने पर जनसहायक सेवा को भेजी जाती हैं; मित्र जवाब बनाने के लिए Google Gemini इस्तेमाल करता है। आवाज़ का उपयोग करने पर Android की वाणी सेवाएँ ऑडियो या जवाब का पाठ प्रोसेस कर सकती हैं। चैट में आधार नंबर, बैंक विवरण, पासवर्ड या OTP न डालें। Android सेटिंग्स से माइक्रोफ़ोन अनुमति बदलें या स्थानीय ऐप डेटा मिटाएँ। डेटा मिटाने से स्थानीय जानकारी हटेगी और सेटिंग्स रीसेट होंगी; पहले सेवा को भेजी गई जानकारी नहीं मिटेगी। औपचारिक गोपनीयता नीति अभी उपलब्ध नहीं है।"
            )
            ProfileAction.ABOUT -> t(
                "JanSahayak helps people discover government schemes and understand eligibility. It is not a government approval service. Version ${BuildConfig.VERSION_NAME}.",
                "जनसहायक सरकारी योजनाएँ खोजने और पात्रता समझने में मदद करता है। यह सरकारी मंज़ूरी देने वाली सेवा नहीं है। संस्करण ${BuildConfig.VERSION_NAME}।"
            )
            else -> null
        }

        information?.let { message ->
            AlertDialog(
            containerColor = Color.White, titleContentColor = CivicDeep, textContentColor = CivicInk,
            shape = RoundedCornerShape(24.dp),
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
                        }) { Text(t("Open app settings", "ऐप सेटिंग्स खोलें"), color = CivicGreen) }
                    } else {
                        TextButton(onClick = { activeAction = null }) {
                            Text(t("Close", "बंद करें"), color = CivicGreen)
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
