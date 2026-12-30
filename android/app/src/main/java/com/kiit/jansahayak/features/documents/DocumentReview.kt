package com.kiit.jansahayak.features.documents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun DocumentRow(need: DocumentNeed, index: Int, checked: Boolean, hi: Boolean, change: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = if (checked) CivicMint else Color.White) {
        Row(Modifier.fillMaxWidth().testTag("document_row_$index")
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = change)
            .padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = CivicGreen))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(need.name, style = MaterialTheme.typography.titleSmall, color = CivicDeep)
                val requirement = when (need.mandatory) {
                    true -> if (hi) "आवश्यक" else "Required"
                    false -> if (hi) "अनिवार्य नहीं" else "Not mandatory"
                    null -> if (hi) "लागू होने की शर्तें जाँचें" else "Check whether this applies"
                }
                Text(requirement, style = MaterialTheme.typography.labelMedium, color = CivicGreen)
                need.note?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = CivicMuted)
                }
            }
        }
    }
}

@Composable
internal fun DocumentScanPanel(
    result: ScanResult?, needs: List<DocumentNeed>, ready: IntArray, hi: Boolean,
    pick: () -> Unit, confirm: (Int) -> Unit, dismiss: () -> Unit
) {
    fun t(en: String, hindi: String) = if (hi) hindi else en
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            when (result?.state) {
                ScanState.READING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = CivicGreen)
                    Text(t("Reading on this phone…", "फ़ोन पर पढ़ रहे हैं…"), color = CivicDeep)
                }
                ScanState.SUGGESTION -> {
                    val index = requireNotNull(result.position)
                    Text(t("Possible match", "संभावित मिलान"), color = CivicGreen)
                    Text(needs[index].name, color = CivicDeep, style = MaterialTheme.typography.titleMedium)
                    if (index in ready) {
                        Text(t("Already marked ready.", "पहले से तैयार है।"), color = CivicMuted)
                    } else {
                        Text(t("Does this document meet the listed requirement?", "क्या यह दस्तावेज़ दी गई शर्त पूरी करता है?"))
                        Button(onClick = { confirm(index) }, modifier = Modifier.testTag("document_confirm"),
                            colors = ButtonDefaults.buttonColors(containerColor = CivicGreen)) {
                            Text(t("Yes, mark ready", "हाँ, तैयार है"))
                        }
                    }
                    TextButton(onClick = dismiss) { Text(t("Dismiss", "हटाएँ")) }
                }
                ScanState.AMBIGUOUS -> Text(t("Several possible matches. Try one document at a time or check manually.",
                    "कई मिलान संभव हैं। एक बार में एक दस्तावेज़ चुनें या खुद जाँचें।"))
                ScanState.UNCLEAR -> Text(t("No clear match. Try a sharper photo of the heading or check manually.",
                    "स्पष्ट मिलान नहीं मिला। शीर्षक की साफ़ फ़ोटो चुनें या खुद जाँचें।"))
                ScanState.UNLISTED -> Text(t("This document type doesn't match a listed item. Check possible alternatives with the authority.",
                    "इस तरह का दस्तावेज़ सूची से नहीं मिला। विभाग से अन्य विकल्पों की पुष्टि करें।"))
                ScanState.ERROR -> Text(t("Couldn't read that photo. Try another image up to 12 MB or use the checklist.",
                    "फ़ोटो पढ़ी नहीं गई। 12 MB तक की दूसरी फ़ोटो चुनें या सूची में खुद टिक करें।"))
                null -> Text(t("Match a photo to this list", "फ़ोटो का सूची से मिलान करें"),
                    style = MaterialTheme.typography.titleMedium, color = CivicDeep)
            }
            if (result?.state != ScanState.READING) {
                Text(t("Choose just the heading if possible. Cover personal numbers. A match cannot verify validity or eligibility.",
                    "हो सके तो केवल शीर्षक की फ़ोटो चुनें। निजी नंबर ढक दें। मिलान से वैधता या पात्रता प्रमाणित नहीं होती।"),
                    color = CivicInk, style = MaterialTheme.typography.bodyMedium)
                Text(t("JanSahayak reads the photo on this phone without uploading or saving it. Google ML Kit receives usage and performance metrics.",
                    "जनसहायक फ़ोटो को इसी फ़ोन पर पढ़ता है, सेव या अपलोड नहीं करता। Google ML Kit को उपयोग और प्रदर्शन के आँकड़े मिलते हैं।"),
                    color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                Button(onClick = pick, modifier = Modifier.fillMaxWidth().testTag("document_photo"),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicGreen, contentColor = Color.White)) {
                    Text(if (result == null) t("Choose photo", "फ़ोटो चुनें") else t("Choose another photo", "दूसरी फ़ोटो चुनें"))
                }
            }
        }
    }
}
