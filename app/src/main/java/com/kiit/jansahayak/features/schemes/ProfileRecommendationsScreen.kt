package com.kiit.jansahayak.features.schemes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.remote.api.NormalizedCatalogueApi
import com.kiit.jansahayak.data.remote.dto.RecommendationFieldsDto
import com.kiit.jansahayak.data.remote.dto.RecommendationRequestDto
import com.kiit.jansahayak.data.remote.dto.RecommendationResultDto
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val locationDependentFields = setOf("farmer_grows_notified_crop", "farm_is_in_notified_area", "farmer_has_insurable_interest")
private val commonFields = setOf("age", "gender", "monthly_income", "annual_family_income", "residence_type")

internal fun profileFields(contract: RecommendationFieldsDto, category: String): List<EligibilityField> =
    contract.fields.filter { category.isBlank() || category in it.categories }
        .map { EligibilityField(it.name, it.kind, it.guidance) }

internal fun savedFarmerAnswers(json: JsonObject, fields: List<EligibilityField>): Map<String, String> {
    // Notification-specific answers depend on crop, season and area and must be reconfirmed.
    return buildMap {
        fields.filter { it.kind == "boolean" && it.name !in locationDependentFields }.forEach { field ->
            val value = json.get(field.name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
            if (value?.isBoolean == true) put(field.name, value.asBoolean.toString())
        }
    }
}

@Composable
internal fun ProfileRecommendationsScreen(hindi: Boolean, api: NormalizedCatalogueApi, back: () -> Unit) {
    var contract by remember { mutableStateOf<RecommendationFieldsDto?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var showAll by remember { mutableStateOf(false) }
    val answers = remember { mutableStateMapOf<String, String>() }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var importMessage by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<RecommendationResultDto?>(null) }
    var selected by remember { mutableStateOf<NormalizedSchemeDto?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(attempt) {
        loadError = false
        try {
            contract = api.recommendationFields()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            loadError = true
        }
    }
    BackHandler {
        when {
            selected != null -> selected = null
            result != null -> result = null
            else -> back()
        }
    }
    selected?.let {
        NormalizedSchemeDetail(it, hindi, api, answers.toMap()) { selected = null }
        return
    }
    result?.let {
        ProfileRecommendationResults(it, hindi, { result = null; showAll = true }) { selected = it }
        return
    }
    val schema = contract
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(16.dp)) {
        TextButton(onClick = back) { Text(if (hindi) "← वापस" else "← Back") }
        if (schema == null) {
            if (loadError) {
                Text(if (hindi) "अभी सुझाव उपलब्ध नहीं हैं।" else "Recommendations are currently unavailable.")
                TextButton(onClick = { attempt++ }) { Text(if (hindi) "दोबारा प्रयास करें" else "Retry") }
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            return
        }
        val fields = profileFields(schema, category)
        val displayed = fields.filter { showAll || category.isNotBlank() || it.name in commonFields }
        val invalid = fields.any {
            it.kind == "number" && !answers[it.name].isNullOrBlank() &&
                answers[it.name]?.toDoubleOrNull()?.let { n -> n.isFinite() && n >= 0 && n <= 1e15 } != true
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(if (hindi) "मेरे लिए योजनाएँ" else "Schemes for me", style = MaterialTheme.typography.headlineSmall)
                Text(if (hindi) "एक बार जानकारी दें और कई योजनाओं की जाँची गई शर्तें देखें।"
                    else "Answer once to compare reviewed schemes. Missing answers stay unknown.")
                Text(if (hindi) "उत्तर वैकल्पिक हैं और जाँच के लिए सर्वर पर भेजे जाते हैं। यह अंतिम सरकारी निर्णय नहीं है।"
                    else "Answers are optional and sent only when you check. This screen does not save them on your device. Results are not official eligibility decisions.")
                OutlinedTextField(state, {
                    if (!state.trim().equals(it.trim(), true)) locationDependentFields.forEach { key -> answers.remove(key) }
                    state = it.take(100)
                }, enabled = !busy,
                    label = { Text(if (hindi) "राज्य" else "State") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(district, {
                    if (!district.trim().equals(it.trim(), true)) locationDependentFields.forEach { key -> answers.remove(key) }
                    district = it.take(100)
                }, enabled = !busy,
                    label = { Text(if (hindi) "जिला" else "District") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val saved = AppContainer.profilePreferencesRepository.farmerProfile.first()
                            if (saved == null) {
                                importMessage = if (hindi) "किसान जानकारी नहीं मिली।" else "No saved farmer details found."
                            } else {
                                locationDependentFields.forEach { answers.remove(it) }
                                state = saved.state.orEmpty().take(100)
                                district = saved.district.orEmpty().take(100)
                                answers.putAll(savedFarmerAnswers(Gson().toJsonTree(saved).asJsonObject, profileFields(schema, "")))
                                importMessage = if (hindi) "जानकारी जोड़ी गई। जाँच से पहले समीक्षा करें।"
                                    else "Saved farmer answers copied. Review them before checking; crop notification answers require reconfirmation."
                                showAll = true
                                category = ""
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            importMessage = if (hindi) "जानकारी नहीं मिल सकी।" else "Could not load saved farmer details."
                        } finally { busy = false }
                    }
                }) { Text(if (hindi) "सहेजी किसान जानकारी लें" else "Use saved farmer details") }
                importMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Text(if (hindi) "रुचि की श्रेणी" else "Category of interest", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(listOf("") + schema.categories) { value ->
                        FilterChip(selected = category == value, enabled = !busy,
                            onClick = { category = value },
                            label = { Text(value.ifBlank { if (hindi) "सभी" else "All" }.replace('_', ' ')) })
                    }
                }
            }
            items(displayed, key = { it.name }) { field ->
                EligibilityInput(field, answers[field.name].orEmpty(), hindi, !busy) {
                    answers[field.name] = it.take(100)
                }
            }
            item {
                if (category.isBlank() && fields.size > displayed.size) {
                    TextButton(onClick = { showAll = true }, enabled = !busy) {
                        Text(if (hindi) "और प्रश्न दिखाएँ" else "Show more optional questions")
                    }
                }
                Button(enabled = !busy && !invalid, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            result = api.recommendations(RecommendationRequestDto(
                                state.trim().ifBlank { null }, district.trim().ifBlank { null },
                                category.ifBlank { null }, profileFromAnswers(fields, answers)
                            ))
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            error = if (hindi) "सुझाव नहीं मिल सके। दोबारा प्रयास करें।"
                                else "Could not load recommendations. Please try again."
                        } finally { busy = false }
                    }
                }) { Text(if (hindi) "मेरे लिए योजनाएँ खोजें" else "Find schemes for me") }
                TextButton(enabled = !busy, onClick = {
                    answers.clear(); state = ""; district = ""; category = ""; showAll = false; importMessage = null
                }) { Text(if (hindi) "उत्तर हटाएँ" else "Clear answers") }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
