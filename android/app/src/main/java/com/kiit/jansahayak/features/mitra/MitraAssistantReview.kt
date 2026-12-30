package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun AssistantReview(draft: AssistantDraft, hi: Boolean, busy: Boolean,
    edit: (AssistantDraft) -> Unit, confirm: () -> Unit) {
    var editing by remember { mutableStateOf(false) }
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (hi) "अपनी जानकारी जाँचें" else "Review your details",
                style = MaterialTheme.typography.titleLarge, color = CivicDeep)
            if (editing) {
                var state by remember(draft) { mutableStateOf(draft.state.orEmpty()) }
                var district by remember(draft) { mutableStateOf(draft.district.orEmpty()) }
                var issue by remember(draft) { mutableStateOf(draft.issue.orEmpty()) }
                var panchayat by remember(draft) { mutableStateOf(draft.panchayat.orEmpty()) }
                var occupation by remember(draft) { mutableStateOf(draft.occupation.orEmpty()) }
                var income by remember(draft) { mutableStateOf(draft.income?.toString().orEmpty()) }
                ReviewField(state, if (hi) "राज्य" else "State") { state = it }
                ReviewField(district, if (hi) "जिला" else "District") { district = it }
                ReviewField(issue, if (hi) "आवश्यकता" else "Need") { issue = it }
                ReviewField(panchayat, if (hi) "पंचायत (वैकल्पिक)" else "Panchayat (optional)") { panchayat = it }
                ReviewField(occupation, if (hi) "व्यवसाय (वैकल्पिक)" else "Occupation (optional)") { occupation = it }
                ReviewField(income, if (hi) "वार्षिक आय (वैकल्पिक)" else "Annual income (optional)") { income = it }
                val number = income.toDoubleOrNull()
                val updated = AssistantDraft(state, district, issue, panchayat, number, occupation)
                Button(onClick = { edit(updated); editing = false },
                    enabled = !busy && updated.request() != null && (income.isBlank() || number != null)) {
                    Text(if (hi) "बदलाव सहेजें" else "Save changes")
                }
                TextButton(onClick = { editing = false }) { Text(if (hi) "रद्द करें" else "Cancel") }
            } else {
                Text("${if (hi) "आवश्यकता" else "Need"}: ${draft.issue}")
                Text("${if (hi) "राज्य" else "State"}: ${draft.state}")
                Text("${if (hi) "जिला" else "District"}: ${draft.district}")
                draft.panchayat?.takeIf { it.isNotBlank() }?.let { Text("${if (hi) "पंचायत" else "Panchayat"}: $it") }
                draft.occupation?.takeIf { it.isNotBlank() }?.let { Text("${if (hi) "व्यवसाय" else "Occupation"}: $it") }
                draft.income?.let { Text("${if (hi) "वार्षिक आय" else "Annual income"}: ₹$it") }
                TextButton(onClick = { editing = true }, enabled = !busy) { Text(if (hi) "बदलें" else "Edit details") }
                Button(onClick = confirm, enabled = !busy && draft.request() != null,
                    modifier = Modifier.fillMaxWidth().testTag("mitra_confirm_search"),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicGreen)) {
                    Text(if (hi) "पुष्टि करें और खोजें" else "Confirm and find schemes")
                }
            }
        }
    }
}

@Composable
private fun ReviewField(value: String, label: String, change: (String) -> Unit) {
    OutlinedTextField(value, { change(it.take(100)) }, label = { Text(label) }, singleLine = true,
        modifier = Modifier.fillMaxWidth())
}
