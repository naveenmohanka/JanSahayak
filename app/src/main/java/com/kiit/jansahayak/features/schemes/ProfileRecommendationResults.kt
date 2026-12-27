package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.remote.dto.RecommendationResultDto
import com.kiit.jansahayak.data.remote.dto.RecommendationRowDto
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

internal fun recommendationLabel(outcome: String, hindi: Boolean): String = when (outcome) {
    "ELIGIBLE" -> if (hindi) "जाँची गई शर्तें पूरी" else "Evaluated conditions met"
    "UNKNOWN" -> if (hindi) "और जानकारी चाहिए" else "More information needed"
    "NO_RULES" -> if (hindi) "पात्रता नियम उपलब्ध नहीं" else "Automatic rules unavailable"
    "NOT_ELIGIBLE" -> if (hindi) "जाँची गई शर्तें पूरी नहीं" else "Evaluated conditions not met"
    else -> if (hindi) "अज्ञात" else "Unknown"
}

private val recommendationStatuses = listOf("ELIGIBLE", "UNKNOWN", "NO_RULES", "NOT_ELIGIBLE")

@Composable
internal fun ProfileRecommendationResults(
    result: RecommendationResultDto, hindi: Boolean,
    edit: () -> Unit, open: (NormalizedSchemeDto) -> Unit
) {
    var showNotMet by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding()) {
        SchemePageHeader(if (hindi) "आपके सुझाव" else "Your recommendations", "", hindi, edit)
        LazyColumn(Modifier.weight(1f).testTag("recommendation_results"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { RecommendationSummary(result, hindi, edit) }
            if (result.items.isEmpty()) item {
                SchemeNotice(if (hindi) "कोई परिणाम नहीं। उत्तर बदलें।"
                    else "No results for these filters. Edit your answers.",
                    if (hindi) "उत्तर बदलें" else "Review answers", onClick = edit)
            }
            recommendationStatuses.forEach { status ->
                val rows = result.items.filter { it.outcome == status }
                if (rows.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(recommendationLabel(status, hindi),
                                style = MaterialTheme.typography.titleLarge, color = CivicDeep)
                            if (status == "NOT_ELIGIBLE") {
                                OutlinedButton(onClick = { showNotMet = !showNotMet },
                                    modifier = Modifier.testTag("recommendation_toggle_not_met")) {
                                    Text(if (showNotMet) {
                                        if (hindi) "छिपाएँ" else "Hide"
                                    } else {
                                        if (hindi) "दिखाएँ" else "Show"
                                    })
                                }
                            }
                        }
                    }
                    if (status != "NOT_ELIGIBLE" || showNotMet) {
                        items(rows, key = { it.scheme.id }) { row ->
                            RecommendationCard(row, hindi) { open(row.scheme) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationSummary(result: RecommendationResultDto, hindi: Boolean, edit: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailHero(
            if (hindi) "${result.considered} सूची रिकॉर्ड" else "${result.considered} scheme records",
            null, if (hindi) "चुनी हुई योजनाओं की प्रारंभिक जाँच" else "Curated scheme records considered", hindi
        )
        result.searchMode?.let { SearchModeNotice(it, result.searchTruncated, hindi) }
        DetailNotice(if (hindi) "यह चुनी हुई योजनाओं की प्रारंभिक जाँच है, सरकारी पात्रता निर्णय नहीं। पूरी खोज सूची अलग उपलब्ध है।"
            else "Preliminary assessment of curated schemes only. Application status and eligibility are separate; these results are not an official decision.")
        DetailSection(if (hindi) "परिणाम का सारांश" else "Assessment summary", "schemes") {
            recommendationStatuses.forEach { status ->
                val (background, tint) = outcomeColors(status)
                Surface(color = background, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(recommendationLabel(status, hindi), modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium, color = tint)
                        Text((result.counts[status] ?: 0).toString(), color = tint,
                            style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            if (result.outsideLocation > 0) Text(
                if (hindi) "${result.outsideLocation} ज्ञात भौगोलिक क्षेत्र के आधार पर शामिल नहीं की गईं।"
                else "${result.outsideLocation} excluded by known geographic scope.",
                color = CivicMuted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = edit, modifier = Modifier.fillMaxWidth()) {
                CivicIcon("edit", CivicGreen, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (hindi) "उत्तर बदलें" else "Edit answers")
            }
        }
    }
}

private fun outcomeColors(outcome: String): Pair<Color, Color> = when (outcome) {
    "ELIGIBLE" -> CivicMint to CivicDeep
    "UNKNOWN" -> HomeCream to Color(0xFF80520B)
    "NOT_ELIGIBLE" -> Color(0xFFFFE2E1) to Color(0xFF873D3D)
    else -> CivicPaper to CivicMuted
}

@Composable
private fun RecommendationCard(row: RecommendationRowDto, hindi: Boolean, open: () -> Unit) {
    ElevatedCard(onClick = open, modifier = Modifier.fillMaxWidth().testTag("recommendation_card_" + row.scheme.id),
        shape = RoundedCornerShape(22.dp), colors = CardDefaults.elevatedCardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            row.scheme.category?.takeIf { it.isNotBlank() }?.let { SchemeCategoryLabel(it, hindi) }
            Text(row.scheme.name, style = MaterialTheme.typography.titleLarge, color = CivicDeep)
            ApplicationLifecycleBadge(row.scheme.applicationLifecycle?.toDomain(), hindi)
            val (background, tint) = outcomeColors(row.outcome)
            Surface(shape = RoundedCornerShape(12.dp), color = background) {
                Text(recommendationLabel(row.outcome, hindi), Modifier.padding(10.dp),
                    color = tint, style = MaterialTheme.typography.labelLarge)
            }
            Text(row.explanation, style = MaterialTheme.typography.bodyMedium, color = CivicInk)
            if (row.missing.isNotEmpty()) {
                Text(if (hindi) "आवश्यक जानकारी" else "Missing information",
                    color = CivicDeep, style = MaterialTheme.typography.titleSmall)
                DetailBullets(row.missing.map { eligibilityFieldLabel(it, hindi) }, "")
            }
            if (row.geography == "UNKNOWN") DetailNotice(
                if (hindi) "लागू क्षेत्र की पुष्टि आवश्यक" else "Geographic applicability unconfirmed")
            HorizontalDivider(color = CivicLine)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (hindi) "विवरण देखें" else "View details", modifier = Modifier.weight(1f),
                    color = CivicGreen, style = MaterialTheme.typography.labelLarge)
                CivicIcon("arrow", CivicGreen, Modifier.size(20.dp))
            }
        }
    }
}
