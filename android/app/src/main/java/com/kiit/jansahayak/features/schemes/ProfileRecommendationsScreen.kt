package com.kiit.jansahayak.features.schemes

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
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
internal fun ProfileRecommendationsScreen(hindi: Boolean, api: NormalizedCatalogueApi, initialNeed: String = "", back: () -> Unit) {
    var contract by remember { mutableStateOf<RecommendationFieldsDto?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf(false) }
    var need by remember { mutableStateOf(initialNeed.take(200)) }
    var occupation by remember { mutableStateOf("") }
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
    if (schema == null) {
        ProfileRecommendationLoading(hindi, loadError, back) { attempt++ }
        return
    }
    val fields = profileFields(schema, category)
    val displayed = fields.filter { showAll || category.isNotBlank() || it.name in commonFields }
    val invalid = fields.any {
        it.kind == "number" && !answers[it.name].isNullOrBlank() &&
            answers[it.name]?.toDoubleOrNull()?.let { n -> n.isFinite() && n >= 0 && n <= 1e15 } != true
    }
    ProfileRecommendationForm(
        state = RecommendationFormState(
            state, district, category, schema.categories, displayed, answers.toMap(),
            canShowMore = category.isBlank() && fields.size > displayed.size,
            invalid = invalid, busy = busy, error = error, importMessage = importMessage,
            need = need, occupation = occupation
        ),
        hindi = hindi, back = back,
        actions = RecommendationFormActions(
            onNeed = { need = it.take(200) },
            onOccupation = { occupation = it },
            onState = {
                if (!state.trim().equals(it.trim(), true)) locationDependentFields.forEach { key -> answers.remove(key) }
                state = it.take(100)
            },
            onDistrict = {
                if (!district.trim().equals(it.trim(), true)) locationDependentFields.forEach { key -> answers.remove(key) }
                district = it.take(100)
            },
            onCategory = { category = it },
            onAnswer = { field, answer -> answers[field] = answer.take(100) },
            onShowMore = { showAll = true },
            onImport = {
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
            },
            onSubmit = {
                busy = true
                error = null
                scope.launch {
                    try {
                        result = api.recommendations(RecommendationRequestDto(
                            state.trim().ifBlank { null }, district.trim().ifBlank { null },
                            category.ifBlank { null }, profileFromAnswers(fields, answers),
                            q = need.trim().ifBlank { null }, occupation = occupation.ifBlank { null }
                        ))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        error = if (hindi) "सुझाव नहीं मिल सके। दोबारा प्रयास करें।"
                            else "Could not load recommendations. Please try again."
                    } finally { busy = false }
                }
            },
            onClear = {
                need = ""; occupation = ""
                answers.clear(); state = ""; district = ""; category = ""; showAll = false; importMessage = null
            }
        )
    )
}
