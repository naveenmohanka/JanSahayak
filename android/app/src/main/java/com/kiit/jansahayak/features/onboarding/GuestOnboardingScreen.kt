package com.kiit.jansahayak.features.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.schemes.DetailNotice
import com.kiit.jansahayak.features.schemes.DetailSection
import com.kiit.jansahayak.features.schemes.schemePageBrush
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun GuestOnboardingScreen(
    selectedLanguage: String,
    onBack: () -> Unit,
    onContinue: suspend () -> Unit
) {
    val hindi = selectedLanguage.equals("Hindi", true) || selectedLanguage in setOf("हिंदी", "हिन्दी")
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    GuestOnboardingContent(hindi, isSaving, saveFailed, onBack) {
        if (!isSaving) {
            isSaving = true
            saveFailed = false
            scope.launch {
                try {
                    onContinue()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    saveFailed = true
                } finally {
                    isSaving = false
                }
            }
        }
    }
}

@Composable
internal fun GuestOnboardingContent(
    hindi: Boolean, isSaving: Boolean, saveFailed: Boolean, onBack: () -> Unit, onContinue: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize()) {
            OnboardingBrand(hindi, onBack, enabled = !isSaving)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp).testTag("guest_onboarding_content"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OnboardingHero(
                    if (hindi) "अतिथि के रूप में शुरू करें" else "Get started as a guest",
                    if (hindi) "मोबाइल नंबर या OTP की आवश्यकता नहीं" else "No phone number or OTP required"
                )
                DetailSection(if (hindi) "आप क्या कर सकते हैं" else "What you can do", "schemes") {
                    GuestFeature("search", if (hindi) "सरकारी योजनाएँ खोजें" else "Discover government schemes")
                    GuestFeature("profile", if (hindi) "अपनी पात्रता जाँचें" else "Check your eligibility")
                    GuestFeature("home", if (hindi) "परिवार की जानकारी इस डिवाइस पर रखें" else "Keep household information on this device")
                }
                DetailSection(if (hindi) "गोपनीयता और सुरक्षा" else "Privacy & safety", "shield") {
                    Text(if (hindi) "इस संस्करण में मोबाइल सत्यापन उपलब्ध नहीं है। अतिथि के रूप में जारी रखने के लिए मोबाइल नंबर या OTP की आवश्यकता नहीं है।"
                        else "Mobile verification is not available in this version. No phone number or OTP is needed to continue.")
                    Text(if (hindi) "योजना की खोज और मित्र चैट की जानकारी जनसहायक सेवा को भेजी जाती है। मित्र जवाब बनाने के लिए Google Gemini इस्तेमाल करता है।"
                        else "Scheme discovery and Mitra chat information is sent to the JanSahayak service. Mitra uses Google Gemini for replies.")
                    DetailNotice(if (hindi) "चैट में आधार, बैंक विवरण, पासवर्ड या OTP न डालें।"
                        else "Do not share Aadhaar, bank details, passwords or OTPs in chat.")
                }
            }
            Surface(color = HomeCream) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (saveFailed) DetailNotice(
                        if (hindi) "सेटअप सहेजा नहीं जा सका। पुनः प्रयास करें।" else "Could not save setup. Please try again.",
                        negative = true
                    )
                    OnboardingContinue(if (hindi) "अतिथि के रूप में जारी रखें" else "Continue as guest",
                        onContinue, Modifier.testTag("guest_continue"), enabled = !isSaving, loading = isSaving)
                }
            }
        }
    }
}

@Composable
private fun GuestFeature(icon: String, text: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CivicIcon(icon, CivicGreen, Modifier.size(20.dp))
        Text(text, modifier = Modifier.weight(1f), color = CivicInk, style = MaterialTheme.typography.bodyMedium)
    }
}
