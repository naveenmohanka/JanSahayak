package com.kiit.jansahayak.features.prescreen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.BuildConfig
import com.kiit.jansahayak.data.remote.api.BiharPrescreenApi
import com.kiit.jansahayak.data.remote.dto.*
import com.kiit.jansahayak.features.schemes.*
import com.kiit.jansahayak.ui.theme.CivicMuted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

@Composable
internal fun PrivateQuestionnaire(api: BiharPrescreenApi, rule: BiharPrescreenRuleDto, hindi: Boolean) {
    // Deliberately remember, never rememberSaveable, ViewModel, Room or Mitra history.
    val answers = remember(rule.id) { mutableStateMapOf<String, String>() }
    val sensitive = needsConsent(rule)
    var consent by remember(rule.id) { mutableStateOf(false) }
    var busy by remember(rule.id) { mutableStateOf(false) }
    var error by remember(rule.id) { mutableStateOf<String?>(null) }
    var result by remember(rule.id) { mutableStateOf<BiharPrescreenResultDto?>(null) }
    val scope = rememberCoroutineScope()
    val secureTransport = BuildConfig.API_BASE_URL.startsWith("https://")
    DetailSection(if (hindi) "प्रारंभिक पात्रता जाँच" else "Preliminary eligibility check", "profile") {
        Text(if (hindi) "उत्तर केवल इस जाँच के लिए सर्वर को भेजे जाते हैं। इन्हें मित्र चैट में नहीं भेजा जाता।"
            else "Answers are sent only for this check. They are not added to Mitra chat or saved to your profile.",
            color = CivicMuted)
        if (!secureTransport) {
            DetailNotice(if (hindi) "निजी उत्तरों के लिए सुरक्षित HTTPS आवश्यक है।" else "Secure HTTPS is required before submitting answers.")
            return@DetailSection
        }
        if (sensitive) Row {
            Checkbox(checked = consent, enabled = !busy, onCheckedChange = {
                consent = it
                answers.clear()
                result = null
                error = null
            })
            Text(if (hindi) "इस योजना की जाँच हेतु संवेदनशील उत्तर भेजने की सहमति देता/देती हूँ।"
                else "I explicitly consent to sending sensitive answers for this scheme check only.")
        }
        if (!sensitive || consent) {
            rule.fields.orEmpty().filter { it.automatic }.forEach { field ->
                AnswerField(field, answers[field.key].orEmpty(), hindi, !busy) { value ->
                    answers[field.key] = value
                    result = null
                    error = null
                }
            }
            Button(enabled = !busy, onClick = {
                val request = runCatching { buildPrescreenRequest(rule, answers, consent) }.getOrNull()
                if (request == null) {
                    error = if (hindi) "उत्तर जाँचें और फिर कोशिश करें।" else "Check the answer formats and try again."
                } else {
                    busy = true; error = null; result = null
                    scope.launch {
                        try { result = api.evaluate(rule.id, request) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: HttpException) {
                            error = if (hindi) "जाँच अभी उपलब्ध नहीं है या उत्तर अमान्य हैं।"
                                else "Screening is unavailable or the answers are invalid."
                        }
                        catch (_: Exception) {
                            error = if (hindi) "जाँच पूरी नहीं हो सकी।" else "Could not complete the check."
                        }
                        finally { busy = false }
                    }
                }
            }) { Text(if (hindi) "जाँच करें" else "Check answers") }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let { DetailNotice(it, negative = true) }
        result?.let { response ->
            DetailNotice(statusLabel(response.status, hindi))
            Text(if (hindi) "यह सरकारी मंज़ूरी नहीं है। आवेदन की स्थिति की पुष्टि विभाग से करें।"
                else "This is not government approval. Confirm application availability with the department.", color = CivicMuted)
            val labels = rule.fields.orEmpty().associate { it.key to it.label }
            response.missing.orEmpty().forEach { Text(labels[it] ?: it) }
            response.reviewReasons.orEmpty().forEach { Text(it, color = CivicMuted) }
            response.sources.orEmpty().forEach { OfficialCatalogueLink(it.url, it.name ?: "Official source", hindi) }
        }
    }
}

@Composable
private fun AnswerField(field: BiharPrescreenFieldDto, value: String, hindi: Boolean, enabled: Boolean, update: (String) -> Unit) {
    Text(field.label, color = CivicMuted)
    when (field.type) {
        "boolean", "enum" -> {
            val values = if (field.type == "boolean") listOf("true", "false") else field.options.orEmpty()
            var expanded by remember(field.key) { mutableStateOf(false) }
            val label: (String) -> String = { code ->
                when (code) {
                    "true" -> if (hindi) "हाँ" else "Yes"
                    "false" -> if (hindi) "नहीं" else "No"
                    "OTHER" -> if (hindi) "अन्य" else "Other"
                    "" -> if (hindi) "नहीं बताया" else "Not answered"
                    else -> code.replace('_', ' ')
                }
            }
            Box {
                OutlinedButton(enabled = enabled, onClick = { expanded = true }) { Text(label(value)) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    (listOf("") + values).forEach { option ->
                        DropdownMenuItem(text = { Text(label(option)) }, onClick = { expanded = false; update(option) })
                    }
                }
            }
        }
        "number", "string" -> OutlinedTextField(
            value = value, onValueChange = { if (it.length <= 200) update(it) },
            enabled = enabled, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType =
                if (field.type == "number") KeyboardType.Decimal else KeyboardType.Text),
            placeholder = { Text(if (hindi) "वैकल्पिक" else "Optional") }
        )
    }
    Spacer(Modifier.height(6.dp))
}
