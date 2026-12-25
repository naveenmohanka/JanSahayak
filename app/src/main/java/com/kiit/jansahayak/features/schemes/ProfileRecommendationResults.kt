package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.remote.dto.RecommendationResultDto
import com.kiit.jansahayak.data.remote.dto.RecommendationRowDto
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto

internal fun recommendationLabel(outcome: String, hindi: Boolean): String = when (outcome) {
    "ELIGIBLE" -> if (hindi) "जाँची गई शर्तें पूरी" else "Evaluated conditions met"
    "UNKNOWN" -> if (hindi) "और जानकारी चाहिए" else "More information needed"
    "NO_RULES" -> if (hindi) "पात्रता नियम उपलब्ध नहीं" else "Automatic rules unavailable"
    "NOT_ELIGIBLE" -> if (hindi) "जाँची गई शर्तें पूरी नहीं" else "Evaluated conditions not met"
    else -> if (hindi) "अज्ञात" else "Unknown"
}

@Composable
internal fun ProfileRecommendationResults(
    result: RecommendationResultDto, hindi: Boolean,
    edit: () -> Unit, open: (NormalizedSchemeDto) -> Unit
) {
    val statuses = listOf("ELIGIBLE", "UNKNOWN", "NO_RULES", "NOT_ELIGIBLE")
    var showNotMet by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        TextButton(onClick = edit) { Text(if (hindi) "← उत्तर बदलें" else "← Edit answers") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(if (hindi) "आपके सुझाव" else "Your recommendations",
                    style = MaterialTheme.typography.headlineSmall)
                Text(if (hindi) "${result.considered} सत्यापित सूची रिकॉर्ड देखे गए।"
                    else "${result.considered} curated scheme records considered.")
                Text(if (hindi) "यह सरकारी पात्रता निर्णय नहीं है। पूरी खोज सूची अलग उपलब्ध है।"
                    else "Preliminary assessment of curated schemes only. Discovery listings are in the full catalogue; these results are not an official eligibility decision.")
                if (result.outsideLocation > 0) Text(
                    if (hindi) "${result.outsideLocation} आपके क्षेत्र में लागू नहीं हैं।"
                    else "${result.outsideLocation} excluded by known geographic scope.")
                statuses.forEach { status ->
                    Text("${recommendationLabel(status, hindi)}: ${result.counts[status] ?: 0}")
                }
                if (result.items.isEmpty()) Text(if (hindi) "कोई परिणाम नहीं। उत्तर बदलें।"
                    else "No results for these filters. Edit your answers.")
            }
            statuses.forEach { status ->
                val rows = result.items.filter { it.outcome == status }
                if (rows.isNotEmpty()) {
                    item {
                        Text(recommendationLabel(status, hindi), style = MaterialTheme.typography.titleMedium)
                        if (status == "NOT_ELIGIBLE") TextButton(onClick = { showNotMet = !showNotMet }) {
                            Text(if (showNotMet) {
                                if (hindi) "छिपाएँ" else "Hide"
                            } else {
                                if (hindi) "दिखाएँ" else "Show"
                            })
                        }
                    }
                    if (status != "NOT_ELIGIBLE" || showNotMet) items(rows, key = { it.scheme.id }) {
                        RecommendationCard(it, hindi) { open(it.scheme) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(row: RecommendationRowDto, hindi: Boolean, open: () -> Unit) {
    OutlinedCard(onClick = open, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(row.scheme.name, style = MaterialTheme.typography.titleMedium)
            Text(row.explanation, style = MaterialTheme.typography.bodyMedium)
            if (row.missing.isNotEmpty()) {
                Text(if (hindi) "आवश्यक जानकारी: " else "Missing information: ",
                    style = MaterialTheme.typography.titleSmall)
                Text(row.missing.joinToString { it.replace('_', ' ') }, style = MaterialTheme.typography.bodySmall)
            }
            if (row.geography == "UNKNOWN") Text(if (hindi) "लागू क्षेत्र की पुष्टि आवश्यक" else "Geographic applicability unconfirmed")
            Text(if (hindi) "विवरण देखें" else "View details", color = MaterialTheme.colorScheme.primary)
        }
    }
}
