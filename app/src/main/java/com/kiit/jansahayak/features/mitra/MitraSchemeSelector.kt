package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF125A46)
private val SageGreen = Color(0xFFE8F0D9)
private val WarmIvory = Color(0xFFF7EBDD)

@Composable
internal fun MitraSchemeSelector(
    state: MitraUiState,
    language: String,
    viewModel: MitraViewModel
) {
    var expanded by remember { mutableStateOf(false) }
            // Scheme selector
            Box(
                Modifier
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .fillMaxWidth()
            ) {
                Surface(
                    onClick = { expanded = true },
                    enabled = state.availableSchemes.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 11.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.kiit.jansahayak.ui.components.CivicIcon("schemes", ForestGreen)

                        Spacer(Modifier.width(12.dp))

                        val selected = state.availableSchemes.firstOrNull {
                            it.id == state.selectedSchemeId
                        }

                        Text(
                            selected?.name
                                ?: if (language == "Hindi") {
                                    "योजना चुनें या खोजें"
                                } else {
                                    "Discover or select a scheme"
                                },
                            modifier = Modifier.weight(1f),
                            color = Color(0xFF242424),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text("⌄", color = ForestGreen, fontSize = 20.sp)
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    state.availableSchemes.forEach { scheme ->
                        DropdownMenuItem(
                            text = { Text(scheme.name) },
                            onClick = {
                                viewModel.selectScheme(scheme.id)
                                expanded = false
                            }
                        )
                    }
                }
            }

            if (state.availableSchemes.isEmpty()) {
                Text(
                    if (language == "Hindi") {
                        "बातचीत शुरू करने के लिए पहले योजनाएँ खोजें।"
                    } else {
                        "Discover schemes first to start a conversation with Mitra."
                    },
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 6.dp
                    ),
                    color = Color.DarkGray,
                    fontSize = 12.sp
                )
            }


}
