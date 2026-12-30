package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

internal data class RecommendationFormState(
    val state: String = "", val district: String = "", val category: String = "",
    val categories: List<String> = emptyList(), val fields: List<EligibilityField> = emptyList(),
    val answers: Map<String, String> = emptyMap(), val canShowMore: Boolean = false,
    val invalid: Boolean = false, val busy: Boolean = false, val error: String? = null,
    val importMessage: String? = null, val need: String = "", val occupation: String = ""
)

internal data class RecommendationFormActions(
    val onState: (String) -> Unit, val onDistrict: (String) -> Unit, val onCategory: (String) -> Unit,
    val onAnswer: (String, String) -> Unit, val onShowMore: () -> Unit, val onImport: () -> Unit,
    val onSubmit: () -> Unit, val onClear: () -> Unit,
    val onNeed: (String) -> Unit = {}, val onOccupation: (String) -> Unit = {}
)

@Composable
internal fun ProfileRecommendationLoading(hindi: Boolean, failed: Boolean, back: () -> Unit, retry: () -> Unit) {
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding()) {
        SchemePageHeader(if (hindi) "मेरे लिए योजनाएँ" else "Schemes for me", "", hindi, back)
        Box(Modifier.padding(16.dp)) {
            if (failed) {
                SchemeNotice(if (hindi) "अभी सुझाव उपलब्ध नहीं हैं।" else "Recommendations are currently unavailable.",
                    if (hindi) "दोबारा प्रयास करें" else "Retry", onClick = retry)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = CivicGreen, strokeWidth = 2.dp)
                    Text(if (hindi) "प्रश्न लोड हो रहे हैं…" else "Loading optional questions…", color = CivicMuted)
                }
            }
        }
    }
}

@Composable
internal fun ProfileRecommendationForm(
    state: RecommendationFormState, hindi: Boolean, back: () -> Unit, actions: RecommendationFormActions
) {
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding().imePadding()) {
        SchemePageHeader(if (hindi) "मेरे लिए योजनाएँ" else "Schemes for me", "", hindi, back)
        LazyColumn(
            modifier = Modifier.weight(1f).testTag("recommendation_form"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DetailHero(
                    if (hindi) "अपने लिए योजनाओं की तुलना करें" else "Compare schemes for you", null,
                    if (hindi) "एक बार जानकारी दें और कई योजनाओं की जाँची गई शर्तें देखें। खाली उत्तर अज्ञात रहते हैं।"
                    else "Answer once to compare reviewed schemes. Missing answers stay unknown.", hindi
                )
            }
            item {
                DetailNotice(if (hindi) "उत्तर वैकल्पिक हैं और जाँच के समय सर्वर पर भेजे जाते हैं। यह फ़ॉर्म उत्तर फ़ोन पर सहेजता नहीं है। यह अंतिम सरकारी पात्रता निर्णय नहीं है।"
                    else "Answers are optional and sent only when you check. This screen does not save them on your device. Results are not official eligibility decisions.")
            }
            item { RecommendationSearchCard(state, hindi, actions) }
            item { RecommendationLocationCard(state, hindi, actions) }
            item { RecommendationCategoryCard(state, hindi, actions.onCategory) }
            if (state.fields.isNotEmpty()) item {
                Text(if (hindi) "आपकी जानकारी (वैकल्पिक)" else "Your answers (optional)",
                    color = CivicDeep, style = MaterialTheme.typography.titleLarge)
            }
            items(state.fields, key = { it.name }) { field ->
                Surface(
                    Modifier.fillMaxWidth().testTag("recommendation_field_" + field.name),
                    shape = RoundedCornerShape(20.dp), color = Color.White
                ) {
                    Column(Modifier.padding(16.dp)) {
                        EligibilityInput(field, state.answers[field.name].orEmpty(), hindi, !state.busy) {
                            actions.onAnswer(field.name, it)
                        }
                    }
                }
            }
            item { RecommendationFormFooter(state, hindi, actions) }
        }
    }
}

@Composable
private fun RecommendationLocationCard(state: RecommendationFormState, hindi: Boolean, actions: RecommendationFormActions) {
    val focus = LocalFocusManager.current
    DetailSection(if (hindi) "आपका स्थान" else "Your location", "home") {
        val optional = if (hindi) "वैकल्पिक" else "Optional"
        OutlinedTextField(state.state, actions.onState, enabled = !state.busy, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("recommendation_state"),
            label = { Text(if (hindi) "राज्य" else "State") }, placeholder = { Text(optional) },
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus(force = true) }))
        OutlinedTextField(state.district, actions.onDistrict, enabled = !state.busy, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("recommendation_district"),
            label = { Text(if (hindi) "जिला" else "District") }, placeholder = { Text(optional) },
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus(force = true) }))
        FilledTonalButton(onClick = { focus.clearFocus(force = true); actions.onImport() }, enabled = !state.busy, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = HomeNavMint, contentColor = CivicDeep)) {
            CivicIcon("leaf", CivicGreen, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (hindi) "सहेजी किसान जानकारी लें" else "Use saved farmer details")
        }
        state.importMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CivicMuted) }
    }
}

@Composable
private fun RecommendationCategoryCard(state: RecommendationFormState, hindi: Boolean, onCategory: (String) -> Unit) {
    DetailSection(if (hindi) "रुचि की श्रेणी" else "Category of interest", "schemes") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("") + state.categories) { value ->
                FilterChip(selected = state.category == value, enabled = !state.busy,
                    modifier = Modifier.testTag("recommendation_category_" + value.ifBlank { "all" }),
                    onClick = { onCategory(value) },
                    label = { Text(schemeCategoryText(value.ifBlank { if (hindi) "सभी" else "All" }, hindi).replace('_', ' ')) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = CivicPaper,
                        selectedContainerColor = CivicGreen, selectedLabelColor = Color.White))
            }
        }
    }
}

@Composable
private fun RecommendationFormFooter(state: RecommendationFormState, hindi: Boolean, actions: RecommendationFormActions) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.canShowMore) {
            OutlinedButton(onClick = actions.onShowMore, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (hindi) "और प्रश्न दिखाएँ" else "Show more optional questions")
            }
        }
        if (state.invalid) {
            DetailNotice(if (hindi) "कृपया अमान्य संख्याएँ सुधारें या खाली छोड़ें।"
                else "Review invalid numeric answers or leave them blank.", negative = true)
        }
        state.error?.let { DetailNotice(it, negative = true) }
        Button(enabled = !state.busy && !state.invalid, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            onClick = actions.onSubmit, colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
            Text(if (hindi) "मेरे लिए योजनाएँ खोजें" else "Find schemes for me", modifier = Modifier.weight(1f))
            if (state.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = CivicGreen)
            else CivicIcon("arrow", CivicDeep, Modifier.size(20.dp))
        }
        TextButton(enabled = !state.busy, onClick = actions.onClear, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (hindi) "उत्तर हटाएँ" else "Clear answers")
        }
    }
}

@Composable
private fun RecommendationSearchCard(state: RecommendationFormState, hindi: Boolean, actions: RecommendationFormActions) {
    val focus = LocalFocusManager.current
    DetailSection(if (hindi) "आपकी ज़रूरत" else "What do you need?", "schemes") {
        OutlinedTextField(state.need, actions.onNeed, enabled = !state.busy, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("recommendation_need"),
            label = { Text(if (hindi) "वैकल्पिक खोज" else "Optional search") },
            placeholder = { Text(if (hindi) "जैसे, फसल खराब हो गई" else "e.g. My crop was damaged") },
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus(force = true) }))
        Text(if (hindi) "खोज के शब्द Gemini को भेजे जा सकते हैं। निजी जानकारी न लिखें।"
            else "Search text may go to Gemini. Leave out personal details.",
            style = MaterialTheme.typography.bodySmall, color = CivicMuted)
        Text(if (hindi) "काम या पढ़ाई (वैकल्पिक)" else "Work or study (optional)", color = CivicDeep)
        val roles = listOf("" to if (hindi) "कोई भी" else "Any",
            "farmer" to if (hindi) "किसान" else "Farmer",
            "student" to if (hindi) "विद्यार्थी" else "Student",
            "vendor" to if (hindi) "रेहड़ी विक्रेता" else "Street vendor",
            "artisan" to if (hindi) "कारीगर" else "Artisan",
            "worker" to if (hindi) "श्रमिक" else "Worker",
            "entrepreneur" to if (hindi) "उद्यमी" else "Entrepreneur")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(roles) { (key, title) ->
                FilterChip(selected = state.occupation == key, enabled = !state.busy,
                    modifier = Modifier.testTag("recommendation_role_" + key.ifBlank { "any" }),
                    onClick = { actions.onOccupation(key) }, label = { Text(title) })
            }
        }
        Text(if (hindi) "इससे सिर्फ़ सुझावों का क्रम बदलता है।" else "This only changes the order of suggestions.",
            style = MaterialTheme.typography.bodySmall, color = CivicMuted)
    }
}
