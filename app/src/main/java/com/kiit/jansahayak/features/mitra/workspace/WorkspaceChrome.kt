package com.kiit.jansahayak.features.mitra.workspace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.mitra.MitraControlOutline
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun WorkspaceHeader(hi: Boolean, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HomeCream).testTag("workspace_header")
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = CircleShape, color = Color.White) {
            IconButton(onClick = onClose, modifier = Modifier.semantics {
                contentDescription = if (hi) "मित्र पर वापस" else "Back to Mitra"
            }) { CivicIcon("back", CivicGreen) }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            Text(if (hi) "मित्र परिवार योजनाकार" else "Mitra family planner",
                color = CivicDeep, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
internal fun WorkspaceTabs(hi: Boolean, section: String, navigate: (String) -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = Color.White,
        border = BorderStroke(1.dp, CivicLine), modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(4.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val options = listOf("family" to if (hi) "परिवार" else "Family",
                "tasks" to if (hi) "डैशबोर्ड" else "Dashboard",
                "memory" to if (hi) "स्मृति" else "Memory")
            options.forEach { (key, label) ->
                val selected = section == key
                Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (selected) CivicGreen else Color.White)
                    .selectable(selected = selected, role = Role.Tab, onClick = { navigate(key) })
                    .testTag("workspace_tab_$key").padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center) {
                    Text(label, color = if (selected) Color.White else CivicDeep,
                        style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun WorkspaceField(
    value: String, onChange: (String) -> Unit, label: String,
    modifier: Modifier = Modifier, singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(value = value, onValueChange = onChange, modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        singleLine = singleLine, maxLines = if (singleLine) 1 else 3, keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CivicGreen,
            unfocusedBorderColor = MitraControlOutline, focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White, focusedLabelColor = CivicGreen,
            unfocusedLabelColor = CivicMuted))
}

@Composable
internal fun WorkspaceLocationCard(
    hi: Boolean, state: String, district: String, stateChange: (String) -> Unit,
    districtChange: (String) -> Unit
) {
    Surface(shape = RoundedCornerShape(20.dp), color = Color.White,
        border = BorderStroke(1.dp, CivicLine), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (hi) "हर सदस्य के लिए योजना बनाएँ" else "Plan for each family member",
                style = MaterialTheme.typography.titleLarge, color = CivicDeep)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                CivicIcon("shield", CivicGreen, Modifier.size(18.dp))
                Text(if (hi) "हर व्यक्ति की ज़रूरत लिखें। वैकल्पिक जानकारी सर्वर पर और खोज की ज़रूरत Gemini को भेजी जा सकती है।"
                    else "Enter a need for each person. Optional details go to the server. Search needs may be sent to Gemini.",
                    style = MaterialTheme.typography.bodySmall, color = CivicMuted, modifier = Modifier.weight(1f))
            }
            WorkspaceField(state, stateChange, if (hi) "राज्य" else "State",
                Modifier.testTag("workspace_state"))
            WorkspaceField(district, districtChange, if (hi) "जिला (वैकल्पिक)" else "District (optional)",
                Modifier.testTag("workspace_district"))
        }
    }
}
