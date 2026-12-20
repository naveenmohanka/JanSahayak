
package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.eligibility.components.eligibilityLabel

@Composable
fun SchemeDetailScreen(
    schemeId: String,
    onBack: () -> Unit,
    viewModel: SchemeDetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(schemeId) {
        viewModel.load(schemeId)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF7EBDD))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Scheme Details", color = Color(0xFF174B37))

        when {
            state.isLoading -> Text("Loading scheme details...")

            state.scheme == null -> Text("Scheme details are not available.")

            else -> {
                SchemeDetails(state.scheme!!)

                Button(onClick = { viewModel.toggleSaved() }) {
                    Text(
                        if (state.isSaved) "Remove from Saved"
                        else "Save Scheme"
                    )
                }
            }
        }

        Button(onClick = onBack) {
            Text("Back")
        }
    }
}

@Composable
private fun SchemeDetails(scheme: Scheme) {
    Text(scheme.name, color = Color(0xFF174B37))
    Text("${scheme.governmentLevel} government - ${scheme.status}")
    Text(eligibilityLabel(scheme.eligibilityStatus))
    Text(scheme.description)

    Text(
        "Benefits: ${
            scheme.benefitItems.joinToString("; ")
                .ifBlank { scheme.benefits.ifBlank { "Not listed" } }
        }"
    )

    Text(
        "Required documents: ${
            scheme.requiredDocuments.joinToString(", ").ifBlank { "Not listed" }
        }"
    )

    scheme.conditionResults.forEach {
        Text("${it.description}: ${eligibilityLabel(it.status)}")
    }

    Text("Last verified: ${scheme.lastVerified?.ifBlank { "Not available" } ?: "Not available"}")
    Text("Official source: ${scheme.officialUrl.ifBlank { "Not available" }}")

    Text(
        scheme.finalGovernmentDecision.ifBlank {
            "Final approval is determined by the concerned government authority, not by JanSahayak."
        }
    )
}
