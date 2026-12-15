package com.kiit.jansahayak.features.eligibility.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.model.Scheme

@Composable
fun DiscoveredSchemeCard(scheme: Scheme) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(scheme.name, style = MaterialTheme.typography.titleMedium)
            Text("${scheme.governmentLevel.replaceFirstChar(Char::uppercase)} government - ${scheme.status}")
            Text(eligibilityLabel(scheme.eligibilityStatus), style = MaterialTheme.typography.titleSmall)
            Text(scheme.description)
            Text("Benefits", style = MaterialTheme.typography.labelLarge)
            Text(
                scheme.benefitItems.takeIf { it.isNotEmpty() }
                    ?.joinToString("\n") { "- $it" }
                    ?: "Benefits are not listed in the catalogue."
            )
            Text("Required documents", style = MaterialTheme.typography.labelLarge)
            Text(scheme.requiredDocuments.takeIf { it.isNotEmpty() }
                ?.joinToString(", ") ?: "No document list is available.")
            scheme.conditionResults.forEach { condition ->
                Text("${condition.description}: ${eligibilityLabel(condition.status)}")
            }
            Text("Last verified: ${scheme.lastVerified}")
            Text("Official source: ${scheme.officialUrl}", color = Color(0xFF174B37))
            Text(scheme.finalGovernmentDecision, style = MaterialTheme.typography.bodySmall)
        }
    }
}

fun eligibilityLabel(status: String): String = when (status.uppercase()) {
    "MET" -> "Conditions met"
    "NOT_MET" -> "Conditions not met"
    else -> "Eligibility could not be determined"
}
