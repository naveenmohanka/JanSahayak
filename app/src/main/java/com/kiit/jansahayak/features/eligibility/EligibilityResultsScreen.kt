
package com.kiit.jansahayak.features.eligibility

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import com.kiit.jansahayak.features.eligibility.components.SchemeAssessmentSection
import com.kiit.jansahayak.features.eligibility.components.OfficialLink

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun EligibilityResultsScreen(
    uiState: EligibilityResultUiState,
    onBack: () -> Unit,
    onSchemeClick: ((String) -> Unit)? = null,
    selectedLanguage: String = "English"
) {
    val hindi = selectedLanguage.equals("Hindi", true)
    Column(
        Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text(if (hindi) "← वापस" else "← Back", color = ForestGreen)
        }

        Text(
            if (hindi) "योजनाओं के परिणाम" else "Scheme Results",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = ForestGreen
        )

        Text(
            if (hindi) "आपकी जानकारी से मेल खाने वाली योजनाएँ" else "Schemes matching your submitted details",
            color = Color.DarkGray,
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
        )

        when {
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = ForestGreen
                )
                Text(if (hindi) "योजनाएँ खोजी जा रही हैं…" else "Finding relevant schemes...")
            }

            uiState.errorMessage != null -> {
                StatusCard(
                    if (hindi) "कुछ समस्या आई" else "Something went wrong",
                    eligibilityErrorText(uiState.errorMessage, hindi) ?: uiState.errorMessage
                )
            }

            uiState.results.isEmpty() -> {
                EmptyResultsCard(hindi)
            }

            else -> {
                Text(
                    if (hindi) "पात्रता परिणाम प्रारंभिक संकेत हैं, सरकारी मंज़ूरी नहीं।" else "Eligibility results are preliminary indicators, not final government approval.",
                    color = Color(0xFF9A5B20),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                uiState.results.forEach { result ->
                    ResultCard(result, onBack, onSchemeClick, hindi)
                }
            }
        }
        if (!uiState.isLoading && uiState.errorMessage == null && uiState.excludedSchemes.isNotEmpty()) {
            Text(if (hindi) "शामिल न की गई अन्य योजनाएँ" else "Other schemes not included", style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp))
            uiState.excludedSchemes.forEach {
                StatusCard(it.name, it.exclusionReason)
                OfficialLink(it.officialSource, if (hindi) "आधिकारिक जानकारी" else "Official information")
            }
        }
    }
}

@Composable
private fun EmptyResultsCard(hindi: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (hindi) "मेल खाने वाली योजना नहीं मिली" else "No matching schemes found",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = ForestGreen
            )

            Text(
                if (hindi) "दी गई जानकारी से मेल खाने वाली सक्रिय योजना नहीं मिली। वापस जाकर जानकारी जाँच सकते हैं।" else "We could not find any active schemes matching the details submitted. You can go back and review your information.",
                color = Color.DarkGray,
                modifier = Modifier.padding(top = 10.dp),
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(16.dp))

            Text(
                if (hindi) "पात्रता का कोई निर्णय अभी नहीं हुआ है।" else "No eligibility decision has been made yet.",
                color = Color(0xFF9A5B20),
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun StatusCard(title: String, message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                title,
                color = ForestGreen,
                fontWeight = FontWeight.Bold
            )
            Text(
                message,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun ResultCard(result: EligibilityResult, onBack: () -> Unit, onSchemeClick: ((String) -> Unit)?, hindi: Boolean) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                result.schemeName,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = ForestGreen
            )

            Text(result.category, color = Color.DarkGray)

            Spacer(Modifier.height(10.dp))

            Text(
                when (result.status) {
                    EligibilityStatus.ELIGIBLE ->
                        if (hindi) "पात्रता की शर्तें पूरी हैं" else "Eligibility conditions met"
                    EligibilityStatus.NOT_ELIGIBLE ->
                        if (hindi) "पात्रता की शर्तें पूरी नहीं हैं" else "Eligibility conditions not met"
                    EligibilityStatus.UNKNOWN ->
                        if (hindi) "पात्रता की पुष्टि नहीं हुई" else "Eligibility not confirmed"
                },
                color = when (result.status) {
                    EligibilityStatus.ELIGIBLE -> ForestGreen
                    EligibilityStatus.NOT_ELIGIBLE -> Color(0xFF922C2C)
                    EligibilityStatus.UNKNOWN -> Color(0xFF805211)
                },
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(when (result.status) {
                        EligibilityStatus.ELIGIBLE -> SageGreen
                        EligibilityStatus.NOT_ELIGIBLE -> Color(0xFFF9E1E1)
                        EligibilityStatus.UNKNOWN -> Color(0xFFFFE8C5)
                    }, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )

            Text(
                if (hindi) "लाभ" else "Benefits",
                fontWeight = FontWeight.Bold,
                color = ForestGreen
            )
            Text(result.benefits)

            if (result.scheme != null) {
                SchemeAssessmentSection(result.scheme, showApplicationDetails = false, isHindi = hindi)
                if (result.status == EligibilityStatus.UNKNOWN) {
                    TextButton(onClick = onBack) { Text(if (hindi) "उत्तर बदलें" else "Update answers") }
                }
                if (onSchemeClick != null) {
                    Button(onClick = { onSchemeClick(result.id) }) { Text(if (hindi) "दस्तावेज़ और आवेदन प्रक्रिया देखें" else "View documents and application steps") }
                }
            } else {
                ResultList(if (hindi) "शर्तें" else "Conditions", result.conditions)
                ResultList(if (hindi) "आवश्यक दस्तावेज़" else "Required Documents", result.documents)
                OfficialLink(result.officialUrl, if (hindi) "आधिकारिक जानकारी" else "Official information")
            }
        }
    }
}

@Composable
private fun ResultList(title: String, items: List<String>) {
    if (items.isNotEmpty()) {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            color = ForestGreen,
            modifier = Modifier.padding(top = 10.dp)
        )

        items.forEach {
            Text(
                "• $it",
                modifier = Modifier.padding(start = 6.dp, top = 3.dp)
            )
        }
    }
}
