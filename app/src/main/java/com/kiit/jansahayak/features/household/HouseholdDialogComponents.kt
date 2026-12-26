package com.kiit.jansahayak.features.household

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.theme.*



@Composable
internal fun HouseholdDeleteDialog(
    memberName: String?,
    save: HouseholdSaveState,
    hindi: Boolean,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    fun label(en: String, hi: String) = if (hindi) hi else en
    AlertDialog(
            containerColor = Color.White, titleContentColor = CivicDeep, textContentColor = CivicInk,
            shape = RoundedCornerShape(24.dp),
        onDismissRequest = { if (!save.isSaving) onDismiss() },
        title = { Text(label("Remove family member?", "सदस्य हटाएँ?")) },
        text = {
            Column {
                Text(label("Remove this member from the local household?", "क्या इस सदस्य को परिवार से हटाना है?"))
                memberName?.let { Text(it, fontWeight = FontWeight.Bold) }
                SaveFeedback(save, hindi)
            }
        },
        confirmButton = {
            TextButton(enabled = !save.isSaving, onClick = onRemove) {
                Text(label("Remove", "हटाएँ"), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(enabled = !save.isSaving, onClick = onDismiss) {
                Text(label("Cancel", "रद्द करें"))
            }
        }
    )
}

@Composable
internal fun HouseholdField(label: String, value: String, enabled: Boolean,
                           keyboardType: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CivicGreen,
            unfocusedBorderColor = CivicLine, focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White)
    )
}

@Composable
internal fun SaveFeedback(save: HouseholdSaveState, hindi: Boolean) {
    if (save.isSaving) Text(if (hindi) "सहेजा जा रहा है…" else "Saving…")
    save.error?.let {
        val translated = when (it) {
            "Please enter the household name and location." -> "परिवार का नाम और स्थान भरें।"
            "Please enter the member name and relationship." -> "सदस्य का नाम और रिश्ता भरें।"
            "Enter a whole-number age from 0 to 130, or leave it blank." -> "0 से 130 के बीच पूरी उम्र भरें या खाली छोड़ें।"
            "Enter a valid non-negative annual income, or leave it blank." -> "शून्य या उससे अधिक वार्षिक आय भरें या खाली छोड़ें।"
            "Please save your household before adding members." -> "पहले परिवार का विवरण सहेजें।"
            "This family member is no longer available." -> "यह सदस्य अब उपलब्ध नहीं है।"
            else -> "जानकारी सहेजी नहीं जा सकी। फिर कोशिश करें।"
        }
        Text(if (hindi) translated else it, color = MaterialTheme.colorScheme.error)
    }
    save.notice?.let {
        val translated = when (it) {
            "Household saved." -> "परिवार सहेजा गया।"
            "Family member saved." -> "सदस्य सहेजा गया।"
            "Family member removed." -> "सदस्य हटा दिया गया।"
            else -> "जानकारी सहेजी गई।"
        }
        Text(if (hindi) translated else it, color = CivicGreen)
    }
}
