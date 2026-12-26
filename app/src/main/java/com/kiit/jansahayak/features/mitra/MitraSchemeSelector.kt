package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraSchemeSelector(state: MitraUiState, language: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val hindi = language == "Hindi"
    val selected = state.availableSchemes.firstOrNull { it.id == state.selectedSchemeId }
    Surface(
        onClick = { expanded = true },
        enabled = state.availableSchemes.isNotEmpty() && !state.isLoading,
        shape = RoundedCornerShape(18.dp), color = Color.White,
        border = BorderStroke(1.dp, CivicLine),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth().testTag("mitra_scheme_selector")
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = CivicMint) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    CivicIcon("schemes", CivicGreen)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(if (hindi) "चुनी गई योजना" else "Scheme",
                    color = CivicMuted, style = MaterialTheme.typography.labelMedium)
                Text(selected?.name ?: if (hindi) "योजना चुनें" else "Select a scheme",
                    color = CivicDeep, style = MaterialTheme.typography.titleSmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            CivicIcon("search", CivicGreen, Modifier.size(22.dp))
        }
    }

    if (expanded && !state.isLoading && state.availableSchemes.isNotEmpty()) {
        MitraSchemeDialog(state.availableSchemes, state.selectedSchemeId, hindi,
            onDismiss = { expanded = false }, onSelect = { id ->
                onSelect(id)
                expanded = false
            })
    }
}

@Composable
private fun MitraSchemeDialog(
    schemes: List<Scheme>, selectedId: String, hindi: Boolean,
    onDismiss: () -> Unit, onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = schemes.filter { it.name.contains(query.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color.White,
        title = { Text(if (hindi) "योजना चुनें" else "Choose a scheme", color = CivicDeep) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("mitra_scheme_search"),
                    label = { Text(if (hindi) "योजना खोजें" else "Search schemes") },
                    shape = RoundedCornerShape(14.dp)
                )
                if (filtered.isEmpty()) {
                    Text(if (hindi) "कोई योजना नहीं मिली।" else "No matching schemes.", color = CivicMuted)
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered) { scheme ->
                            val selected = scheme.id == selectedId
                            Surface(onClick = { onSelect(scheme.id) },
                                shape = RoundedCornerShape(12.dp), color = if (selected) CivicMint else CivicPaper,
                                modifier = Modifier.fillMaxWidth().testTag("mitra_scheme_" + scheme.id)) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(scheme.name, modifier = Modifier.weight(1f), color = CivicDeep)
                                    if (selected) Text("✓", color = CivicGreen)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (hindi) "बंद करें" else "Close") } }
    )
}
