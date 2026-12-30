package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.kiit.jansahayak.data.model.governmentSchemeUrl
import com.kiit.jansahayak.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Reader

/** A dated public reference, separate from live recommendations and personal profiles. */
internal data class StudentEntry(
    val id: String, val name: String, val reason: String, val benefit: String,
    val questions: List<String>, val review: String, val docs: List<String>,
    val note: String, val steps: String, val source: String, val checklist: String,
    val portal: String, val checked: String
)

internal fun readStudentEntries(reader: Reader): List<StudentEntry> =
    Gson().fromJson(reader, Array<StudentEntry>::class.java).filter { entry ->
        listOf(entry.source, entry.checklist, entry.portal).all {
            it.startsWith("https://") && governmentSchemeUrl(it) != null
        } && entry.questions.isNotEmpty() && entry.docs.isNotEmpty()
    }

// Select a topic only. No residence, caste, gender or eligibility is inferred from text.
internal fun studentTopics(message: String, state: String? = null): List<String> {
    val text = message.lowercase()
    fun mentions(vararg words: String) = words.any { text.contains(it) }
    if (!mentions("bihar", "बिहार", "bscc") && state?.lowercase() !in listOf("bihar", "बिहार")) return emptyList()
    val codes = when {
        mentions("bscc", "credit card", "education loan", "student loan", "college", "tuition",
            "fees", "फीस", "फ़ीस", "कॉलेज", "शिक्षा ऋण", "क्रेडिट कार्ड") -> listOf("BSCC")
        mentions("kaushal", "kushal", "kyp", "skill", "कुशल", "कौशल") -> listOf("KYP")
        mentions("medhav", "मेधाव", "मेधावृ") -> listOf("MEDHA")
        mentions("matric", "10th", "class 10", "मैट्रिक", "दसवीं", "10वीं") -> listOf("MATRIC", "KYP")
        mentions("12th", "class 12", "intermediate", "इंटर", "12वीं", "बारहवीं") -> listOf("KANYA12", "MEDHA")
        mentions("scholarship", "छात्रवृत्ति", "स्कॉलरशिप") -> listOf("MATRIC", "KANYA12", "MEDHA")
        mentions("student", "education", "padhai", "पढ़ाई", "छात्र", "शिक्षा") ->
            listOf("BSCC", "MATRIC", "KANYA12", "MEDHA", "KYP")
        else -> emptyList()
    }
    return codes.map { "BR-$it-001" }
}

@Composable
internal fun StudentGuide(hi: Boolean, topics: List<String>? = null) {
    val assets = LocalContext.current.assets
    val entries by produceState<List<StudentEntry>?>(null, assets) {
        value = withContext(Dispatchers.IO) {
            runCatching { assets.open("bihar_students.json").bufferedReader().use(::readStudentEntries) }
                .getOrDefault(emptyList())
        }
    }
    val rows = entries ?: return
    val selected = topics?.mapNotNull { id -> rows.find { it.id == id } } ?: rows
    if (selected.isEmpty()) return
    var open by rememberSaveable(topics) { mutableStateOf(topics?.singleOrNull()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("student_guide")) {
        Text(if (hi) "बिहार • छात्र सहायता • फ़ोन पर उपलब्ध" else "Bihar student support · On this phone",
            style = MaterialTheme.typography.titleMedium, color = CivicDeep)
        Text(if (hi) "विषय से मिलान • पात्रता अज्ञात" else "Topic matches · Eligibility unknown",
            style = MaterialTheme.typography.bodyMedium, color = CivicMuted)
        selected.forEach { entry ->
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.name, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                    Text(entry.reason, color = CivicInk)
                    Text(if (hi) "स्रोत जाँच • ${entry.checked}" else "Source checked · ${entry.checked}",
                        color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { open = entry.id.takeUnless { it == open } },
                        modifier = Modifier.testTag("student_${entry.id}")) {
                        Text(if (open == entry.id) {
                            if (hi) "कम देखें" else "Show less"
                        } else if (hi) "शर्तें और दस्तावेज़" else "Check criteria and documents")
                    }
                    if (open == entry.id) key(entry.id) { StudentDetails(entry, hi) }
                }
            }
        }
    }
}

@Composable
private fun StudentDetails(row: StudentEntry, hi: Boolean) {
    Text(row.benefit, color = CivicInk)
    Text(if (hi) "अपनी जानकारी से मिलाएँ" else "Check your situation", color = CivicDeep,
        style = MaterialTheme.typography.titleSmall)
    row.questions.forEach { question ->
        var answer by remember(question) { mutableStateOf<Boolean?>(null) }
        Text(question, color = CivicInk)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(true, false, null).forEach { choice ->
                val label = when (choice) {
                    true -> if (hi) "हाँ" else "Yes"
                    false -> if (hi) "नहीं" else "No"
                    null -> if (hi) "पता नहीं" else "Unsure"
                }
                FilterChip(answer == choice, { answer = choice }, label = { Text(label) })
            }
        }
        Text(when (answer) {
            true -> if (hi) "यह शर्त मिलती है" else "Matches this condition"
            false -> if (hi) "यह शर्त नहीं मिलती" else "Does not match this condition"
            null -> if (hi) "अज्ञात" else "Unknown"
        }, color = CivicDeep)
    }
    Text(row.review, color = CivicInk)
    Text(if (hi) "अंतिम पात्रता अज्ञात है। विभाग पुष्टि करेगा।" else
        "Overall eligibility unknown. The department must confirm.", color = CivicDeep)
    GuideLink(row.source, if (hi) "आधिकारिक शर्तें" else "Official criteria", hi)
    Text(if (hi) "दस्तावेज़ • वर्तमान सूची की पुष्टि करें" else
        "Documents · Confirm the current checklist", style = MaterialTheme.typography.titleSmall, color = CivicDeep)
    Text(row.docs.joinToString("\n") { "• $it" }, color = CivicInk)
    GuideLink(row.checklist, if (hi) "दस्तावेज़ का स्रोत" else "Document source", hi)
    Text(row.note, color = CivicMuted)
    Text(row.steps, color = CivicInk)
    if (row.portal != row.source) GuideLink(row.portal, if (hi) "सरकारी पोर्टल" else "Official portal", hi)
}
