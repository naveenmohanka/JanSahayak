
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

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun EligibilityResultsScreen(
    uiState: EligibilityResultUiState,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = ForestGreen)
        }

        Text(
            "Scheme Results",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = ForestGreen
        )

        Text(
            "Schemes matching your submitted details",
            color = Color.DarkGray,
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
        )

        when {
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = ForestGreen
                )
                Text("Finding relevant schemes...")
            }

            uiState.errorMessage != null -> {
                StatusCard(
                    "Something went wrong",
                    uiState.errorMessage
                )
            }

            uiState.results.isEmpty() -> {
                EmptyResultsCard()
            }

            else -> {
                Text(
                    "Eligibility results are preliminary indicators, not final government approval.",
                    color = Color(0xFF9A5B20),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                uiState.results.forEach { result ->
                    ResultCard(result)
                }
            }
        }
    }
}

@Composable
private fun EmptyResultsCard() {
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
                "No matching schemes found",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = ForestGreen
            )

            Text(
                "We could not find any active schemes matching the details submitted. You can go back and review your information.",
                color = Color.DarkGray,
                modifier = Modifier.padding(top = 10.dp),
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "No eligibility decision has been made yet.",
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
private fun ResultCard(result: EligibilityResult) {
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
                        "Eligibility conditions met"
                    EligibilityStatus.NOT_ELIGIBLE ->
                        "Eligibility conditions not met"
                    EligibilityStatus.UNKNOWN ->
                        "Eligibility not confirmed"
                },
                color = ForestGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(SageGreen, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )

            Text(
                "Benefits",
                fontWeight = FontWeight.Bold,
                color = ForestGreen
            )
            Text(result.benefits)

            ResultList("Conditions", result.conditions)
            ResultList("Required Documents", result.documents)

            if (result.officialUrl.isNotBlank()) {
                Text(
                    "Official information: ${result.officialUrl}",
                    color = ForestGreen,
                    modifier = Modifier.padding(top = 12.dp)
                )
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
