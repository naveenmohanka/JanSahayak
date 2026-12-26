package com.kiit.jansahayak.features.schemes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import com.kiit.jansahayak.ui.theme.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.gson.JsonObject
import com.kiit.jansahayak.data.remote.api.NormalizedCatalogueApi
import com.kiit.jansahayak.data.remote.dto.NormalizedEligibilityDto
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class EligibilityField(
    val name: String, val kind: String, val guidance: List<String>
)

internal fun eligibilityFields(item: NormalizedSchemeDto): List<EligibilityField> {
    val grouped = item.groups.flatMap { group ->
        group.get("conditions")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.mapNotNull { it.takeIf { x -> x.isJsonObject }?.asJsonObject }.orEmpty()
    }
    return (item.conditions + grouped).filter {
        it.stringField("field").isNotBlank() &&
            it.stringField("evaluation_mode") in listOf("", "automatic") &&
            it.stringField("rule_type") != "informational" &&
            it.get("value")?.isJsonPrimitive == true
    }.groupBy { it.stringField("field") }.mapNotNull { (name, rules) ->
        val kinds = rules.map {
            val value = it.get("value").asJsonPrimitive
            when {
                value.isBoolean -> "boolean"
                value.isNumber -> "number"
                else -> "text"
            }
        }.distinct()
        if (kinds.size != 1) null else EligibilityField(
            name, kinds.first(), rules.map { it.stringField("description") }
                .filter { it.isNotBlank() }.distinct()
        )
    }
}

internal fun profileFromAnswers(
    fields: List<EligibilityField>, answers: Map<String, String>
): Map<String, Any> = buildMap {
    fields.forEach { field ->
        val answer = answers[field.name]?.trim().orEmpty()
        val value: Any? = when (field.kind) {
            "boolean" -> when (answer) {
                "true" -> true
                "false" -> false
                else -> null
            }
            "number" -> answer.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
            else -> answer.takeIf { it.isNotBlank() }?.lowercase()
        }
        if (value != null) put(field.name, value)
    }
}

@Composable
internal fun NormalizedEligibilityForm(
    item: NormalizedSchemeDto, hindi: Boolean, api: NormalizedCatalogueApi,
    initialAnswers: Map<String, String> = emptyMap(), back: () -> Unit
) {
    BackHandler(onBack = back)
    val fields = remember(item) { eligibilityFields(item) }
    val answers = remember(item.id) { mutableStateMapOf<String, String>().apply { putAll(initialAnswers) } }
    var result by remember(item.id) { mutableStateOf<NormalizedEligibilityDto?>(null) }
    var busy by remember(item.id) { mutableStateOf(false) }
    var error by remember(item.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val invalid = fields.any {
        it.kind == "number" && !answers[it.name].isNullOrBlank() &&
            answers[it.name]?.toDoubleOrNull()?.let { n -> n.isFinite() && n >= 0 } != true
    }
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding().imePadding()) {
        SchemePageHeader(if (hindi) "पात्रता जाँच" else "Eligibility check", "", hindi, back)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                DetailHero(item.name, item.category, "", hindi)
            }
            item {
                DetailSection(if (hindi) "आपकी जानकारी" else "Your answers", "profile") {
                    Text(if (hindi) "उत्तर देना वैकल्पिक है। अनिश्चित होने पर खाली छोड़ें। उत्तर जाँच के लिए सर्वर पर भेजे जाते हैं। यह फ़ॉर्म उत्तर फ़ोन पर सहेजता नहीं है।"
                        else "Answers are optional. Leave uncertain fields unanswered. Your answers are sent to the server when you check; this form does not save them on your device.")
                    DetailNotice(if (hindi) "यह अंतिम सरकारी निर्णय नहीं है।" else "This is guidance, not an official eligibility or approval decision.")
                }
            }
            items(fields, key = { it.name }) { field ->
                val answer = answers[field.name].orEmpty()
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White) {
                    Column(Modifier.padding(16.dp)) {
                        EligibilityInput(field, answer, hindi, !busy) {
                            answers[field.name] = it
                            result = null
                            error = false
                        }
                    }
                }
            }
            item {
                Button(onClick = {
                    busy = true
                    result = null
                    error = false
                    scope.launch {
                        try {
                            result = api.normalizedEligibility(item.id, profileFromAnswers(fields, answers))
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            error = true
                        } finally {
                            busy = false
                        }
                    }
                }, enabled = !busy && !invalid, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
                    Text(if (hindi) "पात्रता जाँचें" else "Check eligibility")
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (error) DetailNotice(if (hindi) "जाँच उपलब्ध नहीं है। पुनः प्रयास करें।"
                    else "Eligibility check unavailable. Please try again.", negative = true)
            }
            result?.let { value -> item { EligibilitySummary(value, hindi) } }
        }
    }
}

@Composable
internal fun EligibilityInput(
    field: EligibilityField, answer: String, hindi: Boolean, enabled: Boolean, setAnswer: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(eligibilityFieldLabel(field.name, hindi),
            style = MaterialTheme.typography.titleSmall)
        field.guidance.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        val options = when {
            field.kind == "boolean" -> listOf(
                "" to if (hindi) "पता नहीं" else "Unknown",
                "true" to if (hindi) "हाँ" else "Yes",
                "false" to if (hindi) "नहीं" else "No"
            )
            field.name == "gender" -> listOf(
                "" to if (hindi) "पता नहीं" else "Unknown",
                "female" to if (hindi) "महिला" else "Female",
                "male" to if (hindi) "पुरुष" else "Male",
                "other" to if (hindi) "अन्य" else "Other")
            field.name == "residence_type" -> listOf(
                "" to if (hindi) "पता नहीं" else "Unknown",
                "rural" to if (hindi) "ग्रामीण" else "Rural",
                "urban" to if (hindi) "शहरी" else "Urban")
            else -> emptyList()
        }
        if (options.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(options) { (value, label) ->
                    FilterChip(selected = answer == value, onClick = { setAnswer(value) },
                        enabled = enabled, label = { Text(label) })
                }
            }
        } else {
            val numeric = field.kind == "number"
            OutlinedTextField(value = answer, onValueChange = setAnswer,
                modifier = Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                shape = RoundedCornerShape(16.dp),
                isError = numeric && answer.isNotBlank() &&
                    answer.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } != true,
                keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
                placeholder = { Text(if (hindi) "वैकल्पिक" else "Optional") })
        }
    }
}

@Composable
private fun EligibilitySummary(value: NormalizedEligibilityDto, hindi: Boolean) {
    DetailSection(if (hindi) "पात्रता परिणाम" else "Eligibility result", "profile") {
            DetailNotice(when (value.outcome) {
                "ELIGIBLE" -> if (hindi) "जाँची गई शर्तें पूरी हैं" else "Evaluated eligibility conditions met"
                "NOT_ELIGIBLE" -> if (hindi) "कुछ शर्तें पूरी नहीं हैं" else "Eligibility conditions not met"
                else -> if (hindi) "अधिक जानकारी चाहिए" else "More information needed"
            }, positive = value.outcome == "ELIGIBLE", negative = value.outcome == "NOT_ELIGIBLE")
            Text(value.explanation)
            conditionList(value.matched, if (hindi) "मेल खाने वाली शर्तें" else "Matched conditions")
            conditionList(value.unmatched, if (hindi) "मेल न खाने वाली शर्तें" else "Unmatched conditions")
            if (value.missing.isNotEmpty()) {
                Text(if (hindi) "अनुपलब्ध जानकारी" else "Missing information")
                value.missing.forEach { Text("• " + eligibilityFieldLabel(it, hindi)) }
            }
            value.sources.distinctBy { it.stringField("url") }.forEach {
                val url = it.stringField("url")
                OfficialCatalogueLink(url, it.stringField("source_name").ifBlank { url }, hindi)
            }
    }
}

@Composable
private fun conditionList(conditions: List<JsonObject>, label: String) {
    if (conditions.isEmpty()) return
    Text(label, style = MaterialTheme.typography.titleSmall)
    conditions.forEach {
        Text("• " + it.stringField("description").ifBlank { it.stringField("field").replace('_', ' ') })
    }
}
