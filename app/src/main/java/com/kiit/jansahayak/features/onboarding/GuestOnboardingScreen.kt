package com.kiit.jansahayak.features.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)

@Composable
fun GuestOnboardingScreen(
    selectedLanguage: String,
    onBack: () -> Unit,
    onContinue: suspend () -> Unit
) {
    val isHindi = selectedLanguage.equals("Hindi", true) ||
        selectedLanguage == "हिंदी" || selectedLanguage == "हिन्दी"
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        TextButton(onClick = onBack, enabled = !isSaving) {
            Text(if (isHindi) "← वापस जाएँ" else "← Back", color = ForestGreen)
        }
        Text("JanSahayak", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = ForestGreen)
        Spacer(Modifier.height(8.dp))
        Text(
            if (isHindi) "अतिथि के रूप में शुरू करें" else "Get started as a guest",
            fontSize = 27.sp, fontWeight = FontWeight.Bold, color = ForestGreen
        )
        Text(
            if (isHindi) "योजनाएँ खोजें, पात्रता जाँचें और परिवार की जानकारी इस डिवाइस पर रखें।"
            else "Find schemes, check eligibility and keep household information on this device.",
            color = Color.DarkGray,
            fontSize = 16.sp
        )
        Text(
            if (isHindi) "इस संस्करण में मोबाइल सत्यापन उपलब्ध नहीं है। अतिथि के रूप में जारी रखने के लिए मोबाइल नंबर या OTP की आवश्यकता नहीं है। योजना की खोज और मित्र चैट की जानकारी जनसहायक सेवा को भेजी जाती है। मित्र जवाब बनाने के लिए Google Gemini इस्तेमाल करता है। चैट में आधार, बैंक विवरण, पासवर्ड या OTP न डालें।"
            else "Mobile verification is not available in this version. No phone number or OTP is needed to continue. Scheme discovery and Mitra chat information is sent to the JanSahayak service. Mitra uses Google Gemini for replies. Do not share Aadhaar, bank details, passwords or OTPs in chat.",
            color = Color.DarkGray
        )
        if (saveFailed) {
            Text(
                if (isHindi) "सेटअप सहेजा नहीं जा सका। पुनः प्रयास करें।"
                else "Could not save setup. Please try again.",
                color = MaterialTheme.colorScheme.error
            )
        }
        Button(
            onClick = {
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
            },
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
        ) {
            if (isSaving) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White)
            else Text(if (isHindi) "अतिथि के रूप में जारी रखें" else "Continue as guest")
        }
    }
}
